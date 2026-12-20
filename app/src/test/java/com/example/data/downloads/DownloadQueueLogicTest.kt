package com.example.data.downloads

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pure queue/progress rules for managed downloads (triplet 1). */
class DownloadQueueLogicTest {

    private fun download(
        fileId: Int,
        status: DownloadStatus = DownloadStatus.QUEUED,
        priority: DownloadPriority = DownloadPriority.NORMAL,
        sequence: Long = fileId.toLong(),
        totalBytes: Long = 1_000L,
        downloadedBytes: Long = 0L,
        downloadedPrefixBytes: Long = 0L
    ) = ManagedDownload(
        fileId = fileId,
        fileName = "file$fileId.bin",
        totalBytes = totalBytes,
        downloadedBytes = downloadedBytes,
        downloadedPrefixBytes = downloadedPrefixBytes,
        status = status,
        priority = priority,
        sequence = sequence
    )

    @Test
    fun `at most two downloads start in parallel`() {
        val queued = (1..5).map { download(it) }
        val toStart = DownloadQueueLogic.nextToStart(queued)
        assertEquals(2, toStart.size)
        assertEquals(listOf(1, 2), toStart.map { it.fileId })
    }

    @Test
    fun `running downloads consume queue slots`() {
        val downloads = listOf(
            download(1, status = DownloadStatus.DOWNLOADING),
            download(2, status = DownloadStatus.DOWNLOADING),
            download(3)
        )
        assertTrue(DownloadQueueLogic.nextToStart(downloads).isEmpty())

        val oneRunning = listOf(
            download(1, status = DownloadStatus.DOWNLOADING),
            download(2),
            download(3)
        )
        assertEquals(
            listOf(2),
            DownloadQueueLogic.nextToStart(oneRunning).map { it.fileId }
        )
    }

    @Test
    fun `higher priority jumps the queue, FIFO inside a priority`() {
        val downloads = listOf(
            download(1, priority = DownloadPriority.LOW, sequence = 1),
            download(2, priority = DownloadPriority.NORMAL, sequence = 2),
            download(3, priority = DownloadPriority.HIGH, sequence = 3),
            download(4, priority = DownloadPriority.HIGH, sequence = 4)
        )
        assertEquals(
            listOf(3, 4),
            DownloadQueueLogic.nextToStart(downloads).map { it.fileId }
        )
    }

    @Test
    fun `paused and finished downloads never auto-start`() {
        val downloads = listOf(
            download(1, status = DownloadStatus.PAUSED),
            download(2, status = DownloadStatus.COMPLETED),
            download(3, status = DownloadStatus.FAILED)
        )
        assertTrue(DownloadQueueLogic.nextToStart(downloads).isEmpty())
    }

    @Test
    fun `resume offset is the downloaded prefix clamped to the file`() {
        assertEquals(
            400L,
            DownloadQueueLogic.resumeOffset(
                download(1, downloadedBytes = 700, downloadedPrefixBytes = 400)
            )
        )
        assertEquals(
            1_000L,
            DownloadQueueLogic.resumeOffset(
                download(1, downloadedPrefixBytes = 5_000)
            )
        )
        assertEquals(0L, DownloadQueueLogic.resumeOffset(download(1)))
        // Unknown total: trust the prefix as-is.
        assertEquals(
            250L,
            DownloadQueueLogic.resumeOffset(
                download(1, totalBytes = 0, downloadedPrefixBytes = 250)
            )
        )
    }

    @Test
    fun `progress fraction is clamped and safe for unknown size`() {
        assertEquals(0f, DownloadQueueLogic.progressFraction(0, 0))
        assertEquals(0f, DownloadQueueLogic.progressFraction(500, 0))
        assertEquals(0.5f, DownloadQueueLogic.progressFraction(500, 1_000), 0.001f)
        assertEquals(1f, DownloadQueueLogic.progressFraction(2_000, 1_000))
    }

    @Test
    fun `applyProgress is monotonic and never resurrects a paused download`() {
        val paused = download(
            1,
            status = DownloadStatus.PAUSED,
            downloadedBytes = 600,
            downloadedPrefixBytes = 600
        )
        // Stale smaller update arriving after the pause/cancel.
        val after = DownloadQueueLogic.applyProgress(
            download = paused,
            downloadedBytes = 100,
            downloadedPrefixBytes = 100,
            totalBytes = 1_000,
            localPath = null,
            isCompleted = false,
            nowMs = 10L
        )
        assertEquals(DownloadStatus.PAUSED, after.status)
        assertEquals(600L, after.downloadedBytes)
        assertEquals(600L, after.downloadedPrefixBytes)

        val progressed = DownloadQueueLogic.applyProgress(
            download = after,
            downloadedBytes = 800,
            downloadedPrefixBytes = 750,
            totalBytes = 0, // unknown total keeps the known one
            localPath = "/tmp/file1.bin",
            isCompleted = false,
            nowMs = 20L
        )
        assertEquals(1_000L, progressed.totalBytes)
        assertEquals(800L, progressed.downloadedBytes)
        assertEquals(750L, progressed.downloadedPrefixBytes)
        assertEquals("/tmp/file1.bin", progressed.localPath)
    }

    @Test
    fun `completion fills the size and clears the error`() {
        val failed = download(1, status = DownloadStatus.DOWNLOADING)
            .copy(errorMessage = "boom")
        val done = DownloadQueueLogic.applyProgress(
            download = failed,
            downloadedBytes = 999,
            downloadedPrefixBytes = 999,
            totalBytes = 1_000,
            localPath = "/tmp/file1.bin",
            isCompleted = true,
            nowMs = 30L
        )
        assertEquals(DownloadStatus.COMPLETED, done.status)
        assertEquals(1_000L, done.downloadedBytes)
        assertEquals(1_000L, done.downloadedPrefixBytes)
        assertEquals(1f, done.progressFraction)
        assertEquals(null, done.errorMessage)
    }

    @Test
    fun `display order is active, queued, paused, failed, completed`() {
        val downloads = listOf(
            download(1, status = DownloadStatus.COMPLETED),
            download(2, status = DownloadStatus.PAUSED),
            download(3, status = DownloadStatus.QUEUED),
            download(4, status = DownloadStatus.DOWNLOADING),
            download(5, status = DownloadStatus.FAILED)
        )
        assertEquals(
            listOf(4, 3, 2, 5, 1),
            DownloadQueueLogic.sortForDisplay(downloads).map { it.fileId }
        )
    }

    @Test
    fun `priority cycles low normal high low`() {
        assertEquals(DownloadPriority.NORMAL, DownloadPriority.LOW.next())
        assertEquals(DownloadPriority.HIGH, DownloadPriority.NORMAL.next())
        assertEquals(DownloadPriority.LOW, DownloadPriority.HIGH.next())
        assertTrue(DownloadPriority.HIGH.tdPriority in 1..32)
    }

    @Test
    fun `formatBytes uses short units`() {
        assertEquals("0 B", DownloadQueueLogic.formatBytes(0))
        assertEquals("512 B", DownloadQueueLogic.formatBytes(512))
        assertEquals("1.0 KB", DownloadQueueLogic.formatBytes(1_024))
        assertEquals("1.5 MB", DownloadQueueLogic.formatBytes(1_572_864))
        assertEquals("2.0 GB", DownloadQueueLogic.formatBytes(2_147_483_648L))
    }
}
