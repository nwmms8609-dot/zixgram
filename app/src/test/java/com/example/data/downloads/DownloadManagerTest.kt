package com.example.data.downloads

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * DownloadManager state machine with fake start/cancel callbacks —
 * verifies the queue cap, pause/resume offsets and slot reuse without
 * TDLib (triplet 1).
 */
class DownloadManagerTest {

    private data class StartCall(val fileId: Int, val tdPriority: Int, val offset: Long)

    private val starts = mutableListOf<StartCall>()
    private val cancels = mutableListOf<Int>()
    private var clock = 1_000L

    private fun manager() = DownloadManager(
        startDownload = { fileId, tdPriority, offset ->
            starts.add(StartCall(fileId, tdPriority, offset))
        },
        cancelDownload = { fileId -> cancels.add(fileId) },
        nowMs = { clock }
    )

    @Test
    fun `enqueue starts at most two and queues the rest`() {
        val manager = manager()
        repeat(4) { i ->
            manager.enqueue(fileId = i + 1, fileName = "f${i + 1}", totalBytes = 100)
        }
        assertEquals(listOf(1, 2), starts.map { it.fileId })
        val byId = manager.snapshot().associateBy { it.fileId }
        assertEquals(DownloadStatus.DOWNLOADING, byId[1]?.status)
        assertEquals(DownloadStatus.DOWNLOADING, byId[2]?.status)
        assertEquals(DownloadStatus.QUEUED, byId[3]?.status)
        assertEquals(DownloadStatus.QUEUED, byId[4]?.status)
    }

    @Test
    fun `completion frees a slot for the next queued download`() {
        val manager = manager()
        repeat(3) { i -> manager.enqueue(i + 1, "f${i + 1}", totalBytes = 100) }
        manager.onFileProgress(
            fileId = 1,
            downloadedBytes = 100,
            downloadedPrefixBytes = 100,
            totalBytes = 100,
            localPath = "/tmp/f1",
            isCompleted = true
        )
        assertEquals(listOf(1, 2, 3), starts.map { it.fileId })
        assertEquals(DownloadStatus.COMPLETED, manager.get(1)?.status)
        assertEquals(DownloadStatus.DOWNLOADING, manager.get(3)?.status)
    }

    @Test
    fun `pause cancels in tdlib and resume continues from the prefix`() {
        val manager = manager()
        manager.enqueue(1, "big.mp4", chatId = 42, chatTitle = "צ'אט", totalBytes = 1_000)
        manager.onFileProgress(1, 600, 450, 1_000, "/tmp/big", isCompleted = false)

        assertTrue(manager.pause(1))
        assertEquals(listOf(1), cancels)
        assertEquals(DownloadStatus.PAUSED, manager.get(1)?.status)
        assertEquals(450L, manager.get(1)?.downloadedPrefixBytes)

        starts.clear()
        assertTrue(manager.resume(1))
        // Resume offset = contiguous prefix (450), not total bytes (600).
        assertEquals(listOf(StartCall(1, DownloadPriority.NORMAL.tdPriority, 450L)), starts)
        assertEquals(DownloadStatus.DOWNLOADING, manager.get(1)?.status)
    }

    @Test
    fun `pausing a running download starts the next queued one`() {
        val manager = manager()
        repeat(3) { i -> manager.enqueue(i + 1, "f${i + 1}", totalBytes = 100) }
        starts.clear()
        assertTrue(manager.pause(1))
        assertEquals(listOf(1), cancels)
        assertEquals(listOf(3), starts.map { it.fileId })
    }

    @Test
    fun `high priority queued download starts before normal ones`() {
        val manager = manager()
        manager.enqueue(1, "a", totalBytes = 100)
        manager.enqueue(2, "b", totalBytes = 100)
        manager.enqueue(3, "c", totalBytes = 100, priority = DownloadPriority.LOW)
        manager.enqueue(4, "d", totalBytes = 100, priority = DownloadPriority.HIGH)
        starts.clear()
        manager.onFileProgress(1, 100, 100, 100, "/tmp/a", isCompleted = true)
        assertEquals(listOf(4), starts.map { it.fileId })
        assertEquals(DownloadPriority.HIGH.tdPriority, starts.single().tdPriority)
    }

    @Test
    fun `raising priority of a running download reissues start with new priority`() {
        val manager = manager()
        manager.enqueue(1, "a", totalBytes = 1_000)
        manager.onFileProgress(1, 300, 300, 1_000, "/tmp/a", isCompleted = false)
        starts.clear()
        assertTrue(manager.setPriority(1, DownloadPriority.HIGH))
        assertEquals(
            listOf(StartCall(1, DownloadPriority.HIGH.tdPriority, 300L)),
            starts
        )
        assertTrue(cancels.isEmpty())
    }

    @Test
    fun `re-enqueue never duplicates and resumes a paused download`() {
        val manager = manager()
        manager.enqueue(1, "a", totalBytes = 100)
        manager.pause(1)
        val again = manager.enqueue(1, "a", chatTitle = "צ'אט", totalBytes = 100)
        assertNotNull(again)
        assertEquals(1, manager.snapshot().size)
        assertEquals(DownloadStatus.DOWNLOADING, manager.get(1)?.status)
        assertEquals("צ'אט", manager.get(1)?.chatTitle)
    }

    @Test
    fun `already completed file registers as completed without starting`() {
        val manager = manager()
        val entry = manager.enqueue(
            fileId = 7,
            fileName = "done.pdf",
            totalBytes = 500,
            alreadyDownloadedBytes = 500,
            alreadyDownloadedPrefixBytes = 500,
            localPath = "/tmp/done.pdf",
            alreadyCompleted = true
        )
        assertEquals(DownloadStatus.COMPLETED, entry?.status)
        assertTrue(starts.isEmpty())
    }

    @Test
    fun `error marks failed, frees the slot and can be retried`() {
        val manager = manager()
        repeat(3) { i -> manager.enqueue(i + 1, "f${i + 1}", totalBytes = 100) }
        starts.clear()
        manager.onDownloadError(1, "אין חיבור")
        assertEquals(DownloadStatus.FAILED, manager.get(1)?.status)
        assertEquals("אין חיבור", manager.get(1)?.errorMessage)
        assertEquals(listOf(3), starts.map { it.fileId })

        // Retry queues behind the two running downloads.
        assertTrue(manager.resume(1))
        assertEquals(DownloadStatus.QUEUED, manager.get(1)?.status)
        assertNull(manager.get(1)?.errorMessage)
    }

    @Test
    fun `remove cancels a running download and reuses its slot`() {
        val manager = manager()
        repeat(3) { i -> manager.enqueue(i + 1, "f${i + 1}", totalBytes = 100) }
        starts.clear()
        assertTrue(manager.remove(2))
        assertEquals(listOf(2), cancels)
        assertEquals(listOf(3), starts.map { it.fileId })
        assertNull(manager.get(2))
    }

    @Test
    fun `progress for unregistered files is ignored`() {
        val manager = manager()
        manager.onFileProgress(99, 10, 10, 100, "/tmp/x", isCompleted = false)
        assertTrue(manager.snapshot().isEmpty())
        assertTrue(starts.isEmpty())
    }

    @Test
    fun `clearCompleted keeps everything else`() {
        val manager = manager()
        manager.enqueue(1, "a", totalBytes = 100)
        manager.enqueue(2, "b", totalBytes = 100)
        manager.onFileProgress(1, 100, 100, 100, "/tmp/a", isCompleted = true)
        manager.clearCompleted()
        assertEquals(listOf(2), manager.snapshot().map { it.fileId })
    }
}
