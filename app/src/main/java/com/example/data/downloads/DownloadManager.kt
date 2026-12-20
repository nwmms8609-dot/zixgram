package com.example.data.downloads

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * State machine for user-initiated downloads (triplet 1).
 *
 * Owns the list + queue (at most [DownloadQueueLogic.MAX_PARALLEL]
 * downloading at once, higher priority first, FIFO inside a priority)
 * and delegates the actual transfer to two callbacks supplied by
 * [com.example.data.tdlib.TdLibRepository]:
 *
 * - [startDownload] `(fileId, tdPriority, offsetBytes)` -> TDLib
 *   `DownloadFile(fileId, tdPriority, offsetBytes, 0, false)`. The offset
 *   is the already-downloaded contiguous prefix, so a resume continues
 *   where the pause stopped instead of starting over.
 * - [cancelDownload] `(fileId)` -> TDLib
 *   `CancelDownloadFile(fileId, false)` (pause; bytes stay on disk).
 *
 * Progress comes back through [onFileProgress] (fed from TDLib
 * UpdateFile). All public methods are thread-safe; callbacks are invoked
 * outside the internal lock.
 *
 * Only downloads registered through [enqueue] are managed. Automatic
 * thumbnail/avatar/small-file downloads elsewhere in the app are
 * untouched and never appear here.
 */
class DownloadManager(
    private val startDownload: (fileId: Int, tdPriority: Int, offsetBytes: Long) -> Unit,
    private val cancelDownload: (fileId: Int) -> Unit,
    private val nowMs: () -> Long = { System.currentTimeMillis() }
) {
    private val lock = Any()
    private var nextSequence = 1L

    private val _downloads = MutableStateFlow<List<ManagedDownload>>(emptyList())

    /** All managed downloads, in display order (see sortForDisplay). */
    val downloads: StateFlow<List<ManagedDownload>> = _downloads.asStateFlow()

    fun snapshot(): List<ManagedDownload> = _downloads.value

    fun get(fileId: Int): ManagedDownload? =
        _downloads.value.firstOrNull { it.fileId == fileId }

    /**
     * Register a user download and start it when a slot is free.
     *
     * Re-enqueueing an existing file never duplicates it: a queued/active
     * one is returned as-is (missing name/chat info is filled in), a
     * paused/failed one is resumed, a completed one is returned done.
     * [alreadyDownloadedBytes]/[alreadyDownloadedPrefixBytes]/[localPath]
     * seed the entry from the current TDLib file snapshot so a partially
     * downloaded file resumes from its prefix.
     */
    fun enqueue(
        fileId: Int,
        fileName: String,
        chatId: Long = 0L,
        chatTitle: String = "",
        mimeType: String = "",
        totalBytes: Long = 0L,
        priority: DownloadPriority = DownloadPriority.NORMAL,
        alreadyDownloadedBytes: Long = 0L,
        alreadyDownloadedPrefixBytes: Long = 0L,
        localPath: String? = null,
        alreadyCompleted: Boolean = false
    ): ManagedDownload? {
        if (fileId <= 0) return null
        val actions = mutableListOf<() -> Unit>()
        val result: ManagedDownload
        synchronized(lock) {
            val current = _downloads.value.toMutableList()
            val existingIndex = current.indexOfFirst { it.fileId == fileId }
            if (existingIndex >= 0) {
                var existing = current[existingIndex]
                existing = existing.copy(
                    fileName = existing.fileName.ifBlank { fileName },
                    chatId = if (existing.chatId == 0L) chatId else existing.chatId,
                    chatTitle = existing.chatTitle.ifBlank { chatTitle },
                    mimeType = existing.mimeType.ifBlank { mimeType },
                    totalBytes = maxOf(existing.totalBytes, totalBytes),
                    downloadedBytes = maxOf(existing.downloadedBytes, alreadyDownloadedBytes),
                    downloadedPrefixBytes = maxOf(
                        existing.downloadedPrefixBytes, alreadyDownloadedPrefixBytes
                    ),
                    localPath = existing.localPath ?: localPath?.takeIf { it.isNotBlank() }
                )
                existing = when {
                    alreadyCompleted -> DownloadQueueLogic.applyProgress(
                        existing, existing.downloadedBytes, existing.downloadedPrefixBytes,
                        existing.totalBytes, localPath, isCompleted = true, nowMs = nowMs()
                    )
                    existing.status == DownloadStatus.PAUSED ||
                        existing.status == DownloadStatus.FAILED ||
                        existing.status == DownloadStatus.CANCELLED ->
                        existing.copy(
                            status = DownloadStatus.QUEUED,
                            errorMessage = null,
                            updatedAtMs = nowMs()
                        )
                    else -> existing
                }
                current[existingIndex] = existing
                result = existing
            } else {
                val now = nowMs()
                var created = ManagedDownload(
                    fileId = fileId,
                    fileName = fileName.ifBlank { "קובץ $fileId" },
                    chatId = chatId,
                    chatTitle = chatTitle,
                    mimeType = mimeType,
                    totalBytes = totalBytes.coerceAtLeast(0L),
                    downloadedBytes = alreadyDownloadedBytes.coerceAtLeast(0L),
                    downloadedPrefixBytes = alreadyDownloadedPrefixBytes.coerceAtLeast(0L),
                    status = DownloadStatus.QUEUED,
                    priority = priority,
                    localPath = localPath?.takeIf { it.isNotBlank() },
                    enqueuedAtMs = now,
                    updatedAtMs = now,
                    sequence = nextSequence++
                )
                if (alreadyCompleted) {
                    created = DownloadQueueLogic.applyProgress(
                        created, created.downloadedBytes, created.downloadedPrefixBytes,
                        created.totalBytes, localPath, isCompleted = true, nowMs = now
                    )
                }
                current.add(created)
                result = created
            }
            publishLocked(current, actions)
        }
        actions.forEach { it.invoke() }
        // Re-read: pumping the queue may have flipped QUEUED -> DOWNLOADING.
        return get(fileId) ?: result
    }

    /**
     * Pause a queued/downloading download. A downloading one is cancelled
     * in TDLib (bytes already on disk are kept) and its slot goes to the
     * next queued download.
     */
    fun pause(fileId: Int): Boolean {
        val actions = mutableListOf<() -> Unit>()
        var changed = false
        synchronized(lock) {
            val current = _downloads.value.toMutableList()
            val index = current.indexOfFirst { it.fileId == fileId }
            if (index < 0) return false
            val download = current[index]
            if (download.status != DownloadStatus.DOWNLOADING &&
                download.status != DownloadStatus.QUEUED
            ) return false
            val wasDownloading = download.status == DownloadStatus.DOWNLOADING
            current[index] = download.copy(
                status = DownloadStatus.PAUSED,
                updatedAtMs = nowMs()
            )
            changed = true
            if (wasDownloading) actions.add { cancelDownload(fileId) }
            publishLocked(current, actions)
        }
        actions.forEach { it.invoke() }
        return changed
    }

    /** Resume a paused/failed download from its downloaded prefix. */
    fun resume(fileId: Int): Boolean {
        val actions = mutableListOf<() -> Unit>()
        synchronized(lock) {
            val current = _downloads.value.toMutableList()
            val index = current.indexOfFirst { it.fileId == fileId }
            if (index < 0) return false
            val download = current[index]
            if (download.status != DownloadStatus.PAUSED &&
                download.status != DownloadStatus.FAILED &&
                download.status != DownloadStatus.CANCELLED
            ) return false
            current[index] = download.copy(
                status = DownloadStatus.QUEUED,
                errorMessage = null,
                updatedAtMs = nowMs()
            )
            publishLocked(current, actions)
        }
        actions.forEach { it.invoke() }
        return true
    }

    /**
     * Change priority. Queued downloads are re-ordered for the next free
     * slot; a downloading one re-issues DownloadFile with the new TDLib
     * priority from its current prefix (TDLib updates the priority of the
     * in-flight download). Raising a queued download does not preempt a
     * running one.
     */
    fun setPriority(fileId: Int, priority: DownloadPriority): Boolean {
        val actions = mutableListOf<() -> Unit>()
        synchronized(lock) {
            val current = _downloads.value.toMutableList()
            val index = current.indexOfFirst { it.fileId == fileId }
            if (index < 0) return false
            val download = current[index]
            if (download.priority == priority) return true
            val updated = download.copy(priority = priority, updatedAtMs = nowMs())
            current[index] = updated
            if (updated.status == DownloadStatus.DOWNLOADING) {
                val offset = updated.resumeOffsetBytes
                actions.add { startDownload(fileId, priority.tdPriority, offset) }
            }
            publishLocked(current, actions)
        }
        actions.forEach { it.invoke() }
        return true
    }

    /** Tap-to-cycle priority (LOW -> NORMAL -> HIGH -> LOW). */
    fun cyclePriority(fileId: Int): Boolean {
        val current = get(fileId) ?: return false
        return setPriority(fileId, current.priority.next())
    }

    /**
     * Remove a download from the list. A downloading one is cancelled in
     * TDLib first and its slot is reused; the partial/full file on disk
     * is left alone (TDLib cache management owns it).
     */
    fun remove(fileId: Int): Boolean {
        val actions = mutableListOf<() -> Unit>()
        synchronized(lock) {
            val current = _downloads.value.toMutableList()
            val index = current.indexOfFirst { it.fileId == fileId }
            if (index < 0) return false
            val wasDownloading = current[index].status == DownloadStatus.DOWNLOADING
            current.removeAt(index)
            if (wasDownloading) actions.add { cancelDownload(fileId) }
            publishLocked(current, actions)
        }
        actions.forEach { it.invoke() }
        return true
    }

    /** Drop all completed entries (files on disk are untouched). */
    fun clearCompleted() {
        synchronized(lock) {
            val kept = _downloads.value.filter { it.status != DownloadStatus.COMPLETED }
            if (kept.size != _downloads.value.size) {
                _downloads.value = DownloadQueueLogic.sortForDisplay(kept)
            }
        }
    }

    /**
     * Feed one TDLib UpdateFile report. Unknown file ids are ignored, so
     * automatic downloads never leak into the managed list. Completion
     * frees a slot and starts the next queued download.
     */
    fun onFileProgress(
        fileId: Int,
        downloadedBytes: Long,
        downloadedPrefixBytes: Long,
        totalBytes: Long,
        localPath: String?,
        isCompleted: Boolean
    ) {
        val actions = mutableListOf<() -> Unit>()
        synchronized(lock) {
            val current = _downloads.value.toMutableList()
            val index = current.indexOfFirst { it.fileId == fileId }
            if (index < 0) return
            val before = current[index]
            val after = DownloadQueueLogic.applyProgress(
                download = before,
                downloadedBytes = downloadedBytes,
                downloadedPrefixBytes = downloadedPrefixBytes,
                totalBytes = totalBytes,
                localPath = localPath,
                isCompleted = isCompleted,
                nowMs = nowMs()
            )
            if (after == before) return
            current[index] = after
            publishLocked(current, actions)
        }
        actions.forEach { it.invoke() }
    }

    /** Mark a download failed (TDLib error) and free its slot. */
    fun onDownloadError(fileId: Int, message: String) {
        val actions = mutableListOf<() -> Unit>()
        synchronized(lock) {
            val current = _downloads.value.toMutableList()
            val index = current.indexOfFirst { it.fileId == fileId }
            if (index < 0) return
            val download = current[index]
            if (download.status == DownloadStatus.COMPLETED) return
            current[index] = download.copy(
                status = DownloadStatus.FAILED,
                errorMessage = message.ifBlank { "ההורדה נכשלה" },
                updatedAtMs = nowMs()
            )
            publishLocked(current, actions)
        }
        actions.forEach { it.invoke() }
    }

    /**
     * Publish [current] and start as many queued downloads as there are
     * free slots, appending their start callbacks to [actions] (run by
     * the caller after the lock is released).
     */
    private fun publishLocked(
        current: MutableList<ManagedDownload>,
        actions: MutableList<() -> Unit>
    ) {
        val toStart = DownloadQueueLogic.nextToStart(current)
        if (toStart.isNotEmpty()) {
            val startIds = toStart.map { it.fileId }.toSet()
            for (i in current.indices) {
                val download = current[i]
                if (download.fileId in startIds) {
                    val started = download.copy(
                        status = DownloadStatus.DOWNLOADING,
                        errorMessage = null,
                        updatedAtMs = nowMs()
                    )
                    current[i] = started
                    val offset = started.resumeOffsetBytes
                    val tdPriority = started.priority.tdPriority
                    actions.add { startDownload(started.fileId, tdPriority, offset) }
                }
            }
        }
        _downloads.value = DownloadQueueLogic.sortForDisplay(current)
    }
}
