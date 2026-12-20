package com.example.data.downloads

import androidx.compose.runtime.Immutable
import java.util.Locale

/**
 * Managed (user-initiated) downloads — triplet 1.
 *
 * This file is pure logic: no Android, no TDLib types. [DownloadManager]
 * owns the state machine and [com.example.data.tdlib.TdLibRepository]
 * translates its start/cancel callbacks into TDLib
 * DownloadFile/CancelDownloadFile calls and feeds UpdateFile progress back
 * in. Keeping the queue/progress rules here makes them unit-testable on
 * the JVM (see DownloadQueueLogicTest).
 */

enum class DownloadStatus {
    /** Waiting for a free slot (see [DownloadQueueLogic.MAX_PARALLEL]). */
    QUEUED,

    /** DownloadFile was sent and TDLib is (or should be) downloading. */
    DOWNLOADING,

    /** CancelDownloadFile was sent; downloaded bytes stay on disk. */
    PAUSED,

    /** Fully downloaded; [ManagedDownload.localPath] points at the file. */
    COMPLETED,

    /** TDLib reported an error; can be resumed/retried. */
    FAILED,

    /** Removed by the user while queued/downloading (kept only in tests). */
    CANCELLED
}

/** User-facing priority; [tdPriority] is TDLib's 1..32 download priority. */
enum class DownloadPriority(val tdPriority: Int, val label: String) {
    LOW(8, "נמוכה"),
    NORMAL(20, "רגילה"),
    HIGH(32, "גבוהה");

    /** LOW -> NORMAL -> HIGH -> LOW, for a tap-to-cycle UI control. */
    fun next(): DownloadPriority = when (this) {
        LOW -> NORMAL
        NORMAL -> HIGH
        HIGH -> LOW
    }
}

@Immutable
data class ManagedDownload(
    /** TDLib file id; the identity of a download (one entry per file). */
    val fileId: Int,
    val fileName: String,
    /** Chat the file came from; 0 when unknown. */
    val chatId: Long = 0L,
    val chatTitle: String = "",
    val mimeType: String = "",
    val totalBytes: Long = 0L,
    /** All bytes TDLib has locally (may include non-contiguous parts). */
    val downloadedBytes: Long = 0L,
    /**
     * Contiguous bytes from the start of the file
     * (TDLib `local.downloadedPrefixSize`). This — not [downloadedBytes] —
     * is the safe resume offset: everything before it is already on disk
     * in order.
     */
    val downloadedPrefixBytes: Long = 0L,
    val status: DownloadStatus = DownloadStatus.QUEUED,
    val priority: DownloadPriority = DownloadPriority.NORMAL,
    val localPath: String? = null,
    val errorMessage: String? = null,
    val enqueuedAtMs: Long = 0L,
    val updatedAtMs: Long = 0L,
    /** Monotonic enqueue order; FIFO tie-breaker inside one priority. */
    val sequence: Long = 0L
) {
    val progressFraction: Float
        get() = DownloadQueueLogic.progressFraction(downloadedBytes, totalBytes)

    val isActive: Boolean
        get() = status == DownloadStatus.DOWNLOADING

    val isFinished: Boolean
        get() = status == DownloadStatus.COMPLETED

    /** Offset a resume should pass to DownloadFile. */
    val resumeOffsetBytes: Long
        get() = DownloadQueueLogic.resumeOffset(this)
}

object DownloadQueueLogic {

    /** At most this many managed downloads run at the same time. */
    const val MAX_PARALLEL: Int = 2

    fun progressFraction(downloadedBytes: Long, totalBytes: Long): Float {
        if (totalBytes <= 0L) return 0f
        if (downloadedBytes <= 0L) return 0f
        return (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
    }

    /**
     * Where a (re)start should begin: the contiguous downloaded prefix,
     * clamped into the file. 0 for a fresh download or an unknown size
     * with nothing downloaded.
     */
    fun resumeOffset(download: ManagedDownload): Long {
        val prefix = download.downloadedPrefixBytes.coerceAtLeast(0L)
        return if (download.totalBytes > 0L) {
            prefix.coerceAtMost(download.totalBytes)
        } else {
            prefix
        }
    }

    /**
     * Which QUEUED downloads may start now, in start order: higher
     * priority first, then earlier [ManagedDownload.sequence] (FIFO).
     * Never returns more than the number of free slots, so at most
     * [maxParallel] downloads are DOWNLOADING after starting them.
     */
    fun nextToStart(
        downloads: List<ManagedDownload>,
        maxParallel: Int = MAX_PARALLEL
    ): List<ManagedDownload> {
        val active = downloads.count { it.status == DownloadStatus.DOWNLOADING }
        val freeSlots = (maxParallel - active).coerceAtLeast(0)
        if (freeSlots == 0) return emptyList()
        return downloads
            .filter { it.status == DownloadStatus.QUEUED }
            .sortedWith(
                compareByDescending<ManagedDownload> { it.priority.tdPriority }
                    .thenBy { it.sequence }
            )
            .take(freeSlots)
    }

    /**
     * Fold one TDLib UpdateFile progress report into [download].
     *
     * Rules:
     * - Byte counts are monotonic: a stale/out-of-order update never moves
     *   progress backwards (TDLib can deliver a final smaller-looking
     *   update right after a pause/cancel).
     * - [isCompleted] always wins and yields COMPLETED with full size.
     * - A late progress tick must not resurrect a PAUSED/QUEUED/FAILED
     *   download into DOWNLOADING — only an explicit start does that.
     * - Unknown (0) totals keep the previously known total.
     */
    fun applyProgress(
        download: ManagedDownload,
        downloadedBytes: Long,
        downloadedPrefixBytes: Long,
        totalBytes: Long,
        localPath: String?,
        isCompleted: Boolean,
        nowMs: Long
    ): ManagedDownload {
        val total = maxOf(download.totalBytes, totalBytes, 0L)
        val downloaded = maxOf(download.downloadedBytes, downloadedBytes, 0L)
            .let { if (total > 0L) it.coerceAtMost(total) else it }
        val prefix = maxOf(download.downloadedPrefixBytes, downloadedPrefixBytes, 0L)
            .let { if (total > 0L) it.coerceAtMost(total) else it }
        return if (isCompleted) {
            val full = if (total > 0L) total else maxOf(downloaded, prefix)
            download.copy(
                status = DownloadStatus.COMPLETED,
                totalBytes = full,
                downloadedBytes = full,
                downloadedPrefixBytes = full,
                localPath = localPath?.takeIf { it.isNotBlank() } ?: download.localPath,
                errorMessage = null,
                updatedAtMs = nowMs
            )
        } else {
            download.copy(
                totalBytes = total,
                downloadedBytes = downloaded,
                downloadedPrefixBytes = prefix,
                localPath = localPath?.takeIf { it.isNotBlank() } ?: download.localPath,
                updatedAtMs = nowMs
            )
        }
    }

    /**
     * Display order for the downloads screen: active first, then queued
     * (in the order they will start), then paused/failed, completed last;
     * newest first inside the finished group.
     */
    fun sortForDisplay(downloads: List<ManagedDownload>): List<ManagedDownload> {
        fun group(status: DownloadStatus): Int = when (status) {
            DownloadStatus.DOWNLOADING -> 0
            DownloadStatus.QUEUED -> 1
            DownloadStatus.PAUSED -> 2
            DownloadStatus.FAILED -> 3
            DownloadStatus.COMPLETED -> 4
            DownloadStatus.CANCELLED -> 5
        }
        return downloads.sortedWith(
            compareBy<ManagedDownload> { group(it.status) }
                .thenByDescending { it.priority.tdPriority }
                .thenBy { it.sequence }
        )
    }

    /** "0 B", "512 KB", "1.5 MB", "2.0 GB" — short label for the UI. */
    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        var value = bytes.toDouble()
        var unit = 0
        while (value >= 1024.0 && unit < units.lastIndex) {
            value /= 1024.0
            unit++
        }
        return if (unit == 0) {
            "$bytes B"
        } else {
            String.format(Locale.US, "%.1f %s", value, units[unit])
        }
    }
}
