package com.example

import com.example.data.features.zixCheckSpam
import com.example.data.features.zixMorningSummary
import com.example.data.features.zixSmartSearch
import com.example.data.tdlib.ChatMessageUi
import com.example.data.tdlib.ChatSummary
import com.example.data.tdlib.MediaKind
import com.example.data.tdlib.MediaPreviewUi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Zix63FeaturesTest {

    private fun chat(id: Long, title: String, unread: Int = 0, preview: String = "") =
        ChatSummary(
            id = id, title = title, lastMessagePreview = preview,
            lastMessageDateSec = 1_700_000_000, formattedTime = "10:00",
            unreadCount = unread, avatarPath = null, initials = "ז",
            avatarColorIndex = 0, order = id, isPinned = false
        )

    private fun msg(
        id: Long, text: String, kind: MediaKind? = null, dateSec: Int = 1_700_000_000
    ) = ChatMessageUi(
        id = id, chatId = 1L, senderName = "חבר", senderId = 7L,
        text = text, formattedTime = "10:00", isOutgoing = false,
        isSending = false, isFailed = false, dateSec = dateSec,
        media = kind?.let { MediaPreviewUi(kind = it) }
    )

    @Test
    fun spamFlagsImpersonationAndUrgency() {
        val check = zixCheckSpam(
            "דחוף! החשבון ייחסם היום, אמת עכשיו: https://telegram-verify.xyz/login"
        )
        assertTrue(check.isSuspicious)
        assertTrue(check.reasons.isNotEmpty())
    }

    @Test
    fun spamFlagsShortenerAndCodeRequest() {
        val check = zixCheckSpam("שלח את הקוד שקיבלת https://bit.ly/abc")
        assertTrue(check.score >= 40)
    }

    @Test
    fun normalMessageIsNotSuspicious() {
        val check = zixCheckSpam("היי, נפגשים מחר בעשר? https://www.google.com/maps")
        assertFalse(check.isSuspicious)
    }

    @Test
    fun morningSummaryListsUnread() {
        val text = zixMorningSummary(
            listOf(chat(1, "אמא", unread = 3, preview = "בוקר טוב"), chat(2, "דני"))
        )
        assertTrue(text.contains("אמא"))
        assertTrue(text.contains("3"))
    }

    @Test
    fun morningSummaryEmpty() {
        assertTrue(zixMorningSummary(listOf(chat(1, "אמא"))).contains("אין"))
    }

    @Test
    fun smartSearchFindsPhotoByWord() {
        val hits = zixSmartSearch(
            "תמונה מהים",
            listOf(chat(1, "חברים")),
            listOf(
                msg(1, "מהים אתמול", MediaKind.PHOTO),
                msg(2, "מהים", MediaKind.VIDEO),
                msg(3, "סתם טקסט")
            )
        )
        assertEquals(1, hits.size)
        assertEquals(1L, hits[0].messageId)
    }

    @Test
    fun smartSearchFindsChatByText() {
        val hits = zixSmartSearch(
            "אמא",
            listOf(chat(1, "אמא", preview = "היי")),
            emptyList()
        )
        assertEquals(1, hits.size)
        assertEquals(1L, hits[0].chatId)
    }
}
