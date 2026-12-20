package com.example

import com.example.data.tdlib.ChatSummary
import com.example.ui.ChatListFilter
import com.example.ui.filterChatList
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Triplet 3: People/Groups/Channels tabs + locally hidden chats.
 * Classification mirrors TdChatMapper: isPrivateChat for private/secret,
 * isBotOrChannelOrGroup carries the Hebrew type label.
 */
class ChatListFilterTest {

    private fun chat(
        id: Long,
        title: String = "chat$id",
        preview: String = "",
        unread: Int = 0,
        markedUnread: Boolean = false,
        archived: Boolean = false,
        folderIds: List<Int> = emptyList(),
        typeLabel: String = "",
        isPrivate: Boolean = false
    ) = ChatSummary(
        id = id,
        title = title,
        lastMessagePreview = preview,
        lastMessageDateSec = 0,
        formattedTime = "",
        unreadCount = unread,
        isMarkedAsUnread = markedUnread,
        isArchived = archived,
        avatarPath = null,
        initials = "צ",
        avatarColorIndex = 0,
        order = id,
        isPinned = false,
        folderIds = folderIds,
        isBotOrChannelOrGroup = typeLabel,
        isPrivateChat = isPrivate
    )

    private val person = chat(1, typeLabel = "צ’אט פרטי", isPrivate = true)
    private val secret = chat(2, typeLabel = "צ’אט סודי", isPrivate = true)
    private val group = chat(3, typeLabel = "קבוצה")
    private val channel = chat(4, typeLabel = "ערוץ")
    private val unknown = chat(5, typeLabel = "")
    private val all = listOf(person, secret, group, channel, unknown)

    private fun ids(
        filter: ChatListFilter,
        chats: List<ChatSummary> = all,
        archived: List<ChatSummary> = emptyList(),
        hidden: Set<Long> = emptySet(),
        query: String = ""
    ): List<Long> = filterChatList(chats, archived, filter, hidden, query).map { it.id }

    @Test
    fun peopleTabShowsPrivateAndSecretOnly() {
        assertEquals(listOf(1L, 2L), ids(ChatListFilter.People))
    }

    @Test
    fun groupsTabShowsGroupsOnly() {
        assertEquals(listOf(3L), ids(ChatListFilter.Groups))
    }

    @Test
    fun channelsTabShowsChannelsOnly() {
        assertEquals(listOf(4L), ids(ChatListFilter.Channels))
    }

    @Test
    fun unknownTypeAppearsOnlyInAll() {
        assertEquals(listOf(1L, 2L, 3L, 4L, 5L), ids(ChatListFilter.All))
    }

    @Test
    fun hiddenChatsRemovedFromEveryTabExceptHidden() {
        val hidden = setOf(1L, 3L)
        assertEquals(listOf(2L, 4L, 5L), ids(ChatListFilter.All, hidden = hidden))
        assertEquals(listOf(2L), ids(ChatListFilter.People, hidden = hidden))
        assertEquals(emptyList<Long>(), ids(ChatListFilter.Groups, hidden = hidden))
        assertEquals(listOf(4L), ids(ChatListFilter.Channels, hidden = hidden))
        assertEquals(listOf(1L, 3L), ids(ChatListFilter.Hidden, hidden = hidden))
    }

    @Test
    fun hiddenChatsRemovedFromUnreadArchiveAndFolder() {
        val unreadHidden = chat(6, unread = 2, typeLabel = "צ’אט פרטי", isPrivate = true)
        val unreadVisible = chat(7, markedUnread = true, typeLabel = "קבוצה")
        val folderHidden = chat(8, folderIds = listOf(9), typeLabel = "ערוץ")
        val folderVisible = chat(9, folderIds = listOf(9), typeLabel = "ערוץ")
        val archivedHidden = chat(10, archived = true, typeLabel = "קבוצה")
        val archivedVisible = chat(11, archived = true, typeLabel = "קבוצה")
        val chats = listOf(unreadHidden, unreadVisible, folderHidden, folderVisible)
        val archived = listOf(archivedHidden, archivedVisible)
        val hidden = setOf(6L, 8L, 10L)

        assertEquals(listOf(7L), ids(ChatListFilter.Unread, chats, archived, hidden))
        assertEquals(listOf(11L), ids(ChatListFilter.Archive, chats, archived, hidden))
        assertEquals(listOf(9L), ids(ChatListFilter.Folder(9, "תיקייה"), chats, archived, hidden))
    }

    @Test
    fun hiddenTabIncludesArchivedHiddenChatsWithoutDuplicates() {
        val archivedHidden = chat(10, archived = true, typeLabel = "קבוצה")
        // Same chat present in both lists (main + archive) must appear once.
        val chats = listOf(person, archivedHidden)
        val archived = listOf(archivedHidden)
        assertEquals(
            listOf(1L, 10L),
            ids(ChatListFilter.Hidden, chats, archived, hidden = setOf(1L, 10L))
        )
    }

    @Test
    fun hiddenTabEmptyWhenNothingHidden() {
        assertEquals(emptyList<Long>(), ids(ChatListFilter.Hidden))
    }

    @Test
    fun searchAppliesWithinTabAndHiddenTab() {
        val dana = chat(20, title = "דנה", typeLabel = "צ’אט פרטי", isPrivate = true)
        val groupDana = chat(21, title = "דנה קבוצה", typeLabel = "קבוצה")
        val chats = listOf(dana, groupDana)
        assertEquals(listOf(20L), ids(ChatListFilter.People, chats, query = "דנה"))
        assertEquals(
            listOf(21L),
            ids(ChatListFilter.Hidden, chats, hidden = setOf(20L, 21L), query = "קבוצה")
        )
    }
}
