package com.example.media

import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.BaseDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import com.example.data.tdlib.TdLibRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.drinkless.tdlib.TdApi
import java.io.EOFException
import java.io.File
import java.io.IOException
import java.io.InterruptedIOException
import java.io.RandomAccessFile
import kotlin.math.min

@OptIn(UnstableApi::class)
class TdLibStreamingDataSource(
    private val tdRepo: TdLibRepository
) : BaseDataSource(/* isNetwork = */ true) {

    class Factory(private val tdRepo: TdLibRepository) : DataSource.Factory {
        override fun createDataSource(): DataSource = TdLibStreamingDataSource(tdRepo)
    }

    companion object {
        private const val SCHEME = "zixtd"
        private const val HOST = "file"
        private const val STREAM_CHUNK_BYTES = 4L * 1024L * 1024L // 4 MB sliding window from read head
        private const val PREFETCH_THRESHOLD_BYTES = 512L * 1024L

        fun buildUri(fileId: Int, expectedSize: Long): Uri =
            Uri.Builder()
                .scheme(SCHEME)
                .authority(HOST)
                .appendPath(fileId.toString())
                .appendQueryParameter("size", expectedSize.coerceAtLeast(0L).toString())
                .build()
    }

    private var activeUri: Uri? = null
    private var fileId: Int = 0
    private var totalSize: Long = 0L
    private var position: Long = 0L
    private var remainingRequested: Long = C.LENGTH_UNSET.toLong()
    private var opened: Boolean = false
    @Volatile
    private var closed: Boolean = false
    private var raf: RandomAccessFile? = null
    private var openedPath: String? = null
    private var lastRequestedOffset: Long = -1L
    private var lastRequestTimeMs: Long = 0L

    override fun open(dataSpec: DataSpec): Long {
        closed = false
        transferInitializing(dataSpec)
        val specUri = dataSpec.uri
        activeUri = specUri

        val parsedId = specUri.lastPathSegment?.toIntOrNull()
            ?: throw IOException("Invalid TDLib streaming URI: $specUri")
        if (parsedId <= 0) throw IOException("Invalid TDLib fileId: $parsedId")
        fileId = parsedId

        val uriSize = specUri.getQueryParameter("size")?.toLongOrNull() ?: 0L
        val snapshot = tdRepo.getFileSnapshot(fileId) ?: runBlocking { tdRepo.queryFile(fileId) }
        totalSize = maxOf(
            uriSize,
            snapshot?.size ?: 0L,
            snapshot?.expectedSize ?: 0L
        )
        position = dataSpec.position.coerceAtLeast(0L)
        lastRequestedOffset = -1L
        lastRequestTimeMs = 0L

        if (totalSize > 0L && position > totalSize) {
            throw EOFException("Position $position past total size $totalSize")
        }

        ensureChunkRequested(position, force = true)

        val resolvedLength = if (dataSpec.length != C.LENGTH_UNSET.toLong()) {
            dataSpec.length
        } else if (totalSize > 0L) {
            totalSize - position
        } else {
            C.LENGTH_UNSET.toLong()
        }
        remainingRequested = resolvedLength

        opened = true
        transferStarted(dataSpec)
        return resolvedLength
    }

    override fun read(buffer: ByteArray, offset: Int, readLength: Int): Int {
        if (readLength == 0) return 0
        if (closed) throw InterruptedIOException("Streaming source closed")
        if (remainingRequested == 0L) return C.RESULT_END_OF_INPUT
        if (totalSize > 0L && position >= totalSize) return C.RESULT_END_OF_INPUT

        val cappedLength = if (remainingRequested > 0L) {
            min(readLength.toLong(), remainingRequested).toInt()
        } else {
            readLength
        }

        var stallTicks = 0
        var lastAvailableBytes = -1L

        while (true) {
            if (closed || Thread.currentThread().isInterrupted) {
                throw InterruptedIOException("Streaming read interrupted")
            }

            val file = tdRepo.getFileSnapshot(fileId)
            if (file != null) {
                val updatedTotal = maxOf(totalSize, file.size, file.expectedSize)
                if (updatedTotal > 0L) totalSize = updatedTotal
            }
            if (totalSize > 0L && position >= totalSize) {
                return C.RESULT_END_OF_INPUT
            }

            val local = file?.local
            val localPath = local?.path
            val availableEnd = computeAvailableEnd(local, localPath)

            if (availableEnd > position && !localPath.isNullOrBlank()) {
                val handle = openRafIfNeeded(localPath)
                handle.seek(position)
                val maxReadable = min(cappedLength.toLong(), availableEnd - position).toInt()
                val bytesRead = if (maxReadable > 0) handle.read(buffer, offset, maxReadable) else -1
                if (bytesRead > 0) {
                    position += bytesRead
                    if (remainingRequested > 0L) {
                        remainingRequested -= bytesRead
                    }
                    bytesTransferred(bytesRead)

                    // Extend download window from current position (never ahead of position!)
                    if (local?.isDownloadingCompleted != true &&
                        availableEnd - position < PREFETCH_THRESHOLD_BYTES &&
                        (totalSize <= 0L || availableEnd < totalSize)
                    ) {
                        ensureChunkRequested(position, force = false)
                    }
                    return bytesRead
                }
            }

            if (local?.isDownloadingCompleted == true && !localPath.isNullOrBlank()) {
                val diskLen = File(localPath).length()
                if (position >= diskLen) {
                    return C.RESULT_END_OF_INPUT
                }
            }

            // Not enough bytes downloaded yet at `position`: request chunk and await TDLib UpdateFile
            ensureChunkRequested(position, force = availableEnd == lastAvailableBytes && stallTicks % 6 == 0)
            if (availableEnd == lastAvailableBytes) {
                stallTicks++
            } else {
                lastAvailableBytes = availableEnd
                stallTicks = 0
            }
            if (stallTicks > 60) {
                throw IOException("Timed out waiting for TDLib stream bytes at offset $position (fileId=$fileId)")
            }

            try {
                runBlocking {
                    withTimeoutOrNull(450L) {
                        tdRepo.fileUpdateFlow.first { it.id == fileId || closed }
                    }
                }
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
                throw InterruptedIOException("Interrupted while buffering stream")
            }
        }
    }

    private fun computeAvailableEnd(local: TdApi.LocalFile?, localPath: String?): Long {
        if (local == null || localPath.isNullOrBlank()) return 0L
        val diskFile = File(localPath)
        if (!diskFile.exists()) return 0L
        val diskLen = diskFile.length()

        if (local.isDownloadingCompleted) {
            return if (totalSize > 0L) min(diskLen, totalSize) else diskLen
        }
        val dlOffset = local.downloadOffset
        val dlPrefix = local.downloadedPrefixSize
        if (dlPrefix > 0L && position >= dlOffset && position < dlOffset + dlPrefix) {
            return min(diskLen, dlOffset + dlPrefix)
        }
        return 0L
    }

    private fun ensureChunkRequested(pos: Long, force: Boolean) {
        val local = tdRepo.getFileSnapshot(fileId)?.local
        if (local?.isDownloadingCompleted == true) return
        val dlOffset = local?.downloadOffset ?: 0L
        val dlPrefix = local?.downloadedPrefixSize ?: 0L
        val alreadyBufferedEnough = dlPrefix > 0L &&
            pos >= dlOffset &&
            pos < dlOffset + dlPrefix - PREFETCH_THRESHOLD_BYTES
        if (alreadyBufferedEnough && !force) return

        val aligned = pos.coerceAtLeast(0L)
        val now = System.currentTimeMillis()
        if (!force && lastRequestedOffset == aligned && local?.isDownloadingActive == true) return
        if (!force && now - lastRequestTimeMs < 250L && dlOffset <= aligned && aligned < dlOffset + dlPrefix) return

        lastRequestedOffset = aligned
        lastRequestTimeMs = now
        val limit = if (totalSize > 0L && aligned + STREAM_CHUNK_BYTES >= totalSize) {
            0L // Let TDLib grab final segment cleanly
        } else {
            STREAM_CHUNK_BYTES
        }
        tdRepo.requestDownloadRange(fileId, aligned, limit, priority = 32)
    }

    private fun openRafIfNeeded(path: String): RandomAccessFile {
        val existing = raf
        if (existing != null && openedPath == path) return existing
        runCatching { existing?.close() }
        val openedRaf = RandomAccessFile(File(path), "r")
        raf = openedRaf
        openedPath = path
        return openedRaf
    }

    override fun getUri(): Uri? = activeUri

    override fun close() {
        closed = true
        activeUri = null
        runCatching { raf?.close() }
        raf = null
        openedPath = null
        if (opened) {
            opened = false
            transferEnded()
        }
    }
}
