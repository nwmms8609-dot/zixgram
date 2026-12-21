package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MarkChatRead
import androidx.compose.material.icons.rounded.MarkChatUnread
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.firebase.AnnouncementDoc
import com.example.data.tdlib.ChatFolderTab
import com.example.data.tdlib.ChatSummary
import com.example.data.tdlib.GlobalSearchMessageUi
import com.example.data.tdlib.PublicChatSearchResultUi
import com.example.ui.ChatListFilter
import com.example.ui.components.GlassCircleButton
import com.example.ui.components.LiquidGlassSurface
import com.kyant.capsule.ContinuousCapsule
import com.example.ui.components.ZixGlassButton
import com.example.ui.components.ZixGlassButtonStyle
import com.example.ui.components.ZixGlassCheckbox
import com.example.ui.components.ZixGlassIconButton
import com.example.ui.components.ZixGlassMenuItem
import com.example.ui.components.ZixMorphAnchor
import com.example.ui.components.ZixGlassMenuOverlay
import com.example.ui.components.zixGlass
import com.example.ui.components.LocalZixBackdrop
import com.example.ui.components.ZixGlassRecipe
import com.example.ui.components.rememberZixBackdropState
import com.example.ui.components.zixBackdropSource
import com.example.ui.components.zixGlassContainerColor
import com.example.ui.components.zixExpandedTouchHeight
import com.example.ui.components.zixPressScale
import com.example.ui.components.ZixAnim
import com.example.ui.components.zixRipple
import com.example.ui.components.ZixAvatar
import com.example.ui.theme.LocalZixColors
import com.example.ui.theme.ZixDangerRed
import com.example.ui.theme.ZixMutedBadgeDark
import com.example.ui.theme.ZixSelectedTextDark
import com.example.ui.theme.ZixUnreadBadge

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChatsScreen(
    chats: List<ChatSummary>,
    archivedCount: Int,
    chatFolders: List<ChatFolderTab>,
    selectedFilter: ChatListFilter,
    searchQuery: String,
    globalChatResults: List<ChatSummary>,
    publicChatResults: List<PublicChatSearchResultUi> = emptyList(),
    publicSearchError: String? = null,
    globalMessageResults: List<GlobalSearchMessageUi>,
    isLoading: Boolean,
    isSearching: Boolean,
    connectionState: String = "ConnectionStateReady",
    glassEnabled: Boolean,
    bannerAnnouncement: AnnouncementDoc? = null,
    onDismissBanner: (String) -> Unit = {},
    onOpenAnnouncementLink: (String) -> Unit = {},
    onSearchChange: (String) -> Unit,
    onSelectFilter: (ChatListFilter) -> Unit,
    onChatClick: (Long) -> Unit,
    onJoinPublicChat: (Long) -> Unit = {},
    onPinChat: (ChatSummary) -> Unit,
    onMuteChat: (ChatSummary) -> Unit,
    onToggleReadChat: (ChatSummary) -> Unit,
    onArchiveChat: (ChatSummary) -> Unit,
    onAddChatToFolder: (Long, ChatFolderTab) -> Unit,
    onDeleteChat: (Long, Boolean) -> Unit,
    onQrClick: () -> Unit,
    onLoadMore: () -> Unit,
    onToggleTheme: () -> Unit,
    onLogOutClick: () -> Unit,
    hasSavedMessages: Boolean = false,
    onOpenSavedMessages: () -> Unit = {},
    onGlobalMessageClick: (Long, Long) -> Unit = { chatId, _ -> onChatClick(chatId) },
    onOpenZixAi: () -> Unit = {},
    onOpenDownloads: () -> Unit = {},
    animationsEnabled: Boolean = true,
    // Locally hidden chats (prefs.hiddenChatIds): the "מוסתרים" tab shows
    // only when there is at least one (or it is already selected), and the
    // long-press menu labels its action הסתר/הצג by membership in the set.
    hiddenCount: Int = 0,
    hiddenChatIds: Set<Long> = emptySet(),
    onToggleHiddenChat: (ChatSummary) -> Unit = {},
    lockedChatIds: Set<Long> = emptySet(),
    onToggleChatLocked: (ChatSummary) -> Unit = {}
) {
    val c = LocalZixColors.current
    var menuExpanded by remember { mutableStateOf(false) }
    var actionTargetChat by remember { mutableStateOf<ChatSummary?>(null) }
    var actionMenuExpanded by remember { mutableStateOf(false) }
    var folderPickerChat by remember { mutableStateOf<ChatSummary?>(null) }
    var deleteConfirmChat by remember { mutableStateOf<ChatSummary?>(null) }
    var previewPublicChatId by remember { mutableStateOf<Long?>(null) }
    // Telegram-style: no permanent search bar; tapping the search icon in
    // the header swaps the header for a search field + cancel.
    var searchActive by remember { mutableStateOf(searchQuery.isNotBlank()) }
    val searchFocusRequester = remember { FocusRequester() }
    LaunchedEffect(searchActive) {
        if (searchActive) {
            try { searchFocusRequester.requestFocus() } catch (_: IllegalStateException) { }
        }
    }

    // Folder/filter changes swap the list instantly, like Telegram: no
    // cross-fade, so two lists never overlap in transparency.

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val chatsBackdrop = rememberZixBackdropState()

    // Load the next batch of chats when scrolling near the end of
    // the loaded list (the repository prefetches ~200 at startup;
    // without this, chats beyond that were unreachable except by
    // manual refresh). Main-list filters only: archive/folder
    // lists load separately. Keyed on chats.size as well so a
    // landed batch re-checks while still near the end; when the
    // server has no more, size stops changing and this settles.
    val chatsListState = rememberLazyListState()
    val nearChatsEnd by remember {
        derivedStateOf {
            val lastVisible = chatsListState.layoutInfo.visibleItemsInfo
                .lastOrNull()?.index ?: 0
            val total = chatsListState.layoutInfo.totalItemsCount
            total > 0 && lastVisible >= total - 12
        }
    }
    val mainListFilter = selectedFilter is ChatListFilter.All ||
        selectedFilter is ChatListFilter.People ||
        selectedFilter is ChatListFilter.Groups ||
        selectedFilter is ChatListFilter.Channels ||
        selectedFilter is ChatListFilter.Unread
    LaunchedEffect(nearChatsEnd, chats.size, mainListFilter, searchQuery) {
        if (nearChatsEnd && mainListFilter && searchQuery.isBlank() &&
            !searchActive && chats.isNotEmpty()
        ) {
            onLoadMore()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
    LazyColumn(
        state = chatsListState,
        modifier = Modifier.fillMaxSize().zixBackdropSource(chatsBackdrop),
        contentPadding = PaddingValues(
            start = 0.dp,
            end = 0.dp,
            top = statusTop + if (searchActive) 68.dp else 122.dp,
            bottom = navBottom + 116.dp
        )
    ) {

        if (bannerAnnouncement != null && searchQuery.isBlank() && !searchActive) {
            item(key = "zix_announcement_banner", contentType = "banner") {
                val actionUrl = bannerAnnouncement.buttonLink.ifBlank { bannerAnnouncement.link }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 10.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(c.card)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = zixRipple(if (c.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)),
                            enabled = actionUrl.isNotBlank()
                        ) { onOpenAnnouncementLink(actionUrl) }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("chats_zix_banner"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (bannerAnnouncement.imageUrl.isNotBlank()) {
                        AsyncImage(
                            model = bannerAnnouncement.imageUrl,
                            contentDescription = bannerAnnouncement.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = bannerAnnouncement.title,
                            color = c.ink,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (bannerAnnouncement.text.isNotBlank()) {
                            Text(
                                text = bannerAnnouncement.text,
                                color = c.mut,
                                fontSize = 12.5.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (bannerAnnouncement.buttonLabel.isNotBlank() && actionUrl.isNotBlank()) {
                            Text(
                                text = bannerAnnouncement.buttonLabel,
                                color = c.ac,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    ZixGlassIconButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = "סגור הודעה",
                        tint = c.mut,
                        useBackdrop = false,
                        onClick = { onDismissBanner(bannerAnnouncement.id) }
                    )
                }
            }
        }

        if (searchQuery.isBlank() && !searchActive && selectedFilter is ChatListFilter.All) {
            item(key = "zix_ai_pinned", contentType = "zix_ai") {
                ZixAiPinnedRow(onClick = onOpenZixAi)
            }
        }

        if (chats.isEmpty() && searchQuery.isBlank() && !searchActive) {
            item(key = "empty_chats", contentType = "empty") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(color = c.ac, modifier = Modifier.size(28.dp))
                    } else {
                        val emptyText = when (selectedFilter) {
                            is ChatListFilter.All -> "אין צ’אטים להצגה"
                            is ChatListFilter.People -> "אין צ’אטים עם אנשים"
                            is ChatListFilter.Groups -> "אין קבוצות להצגה"
                            is ChatListFilter.Channels -> "אין ערוצים להצגה"
                            is ChatListFilter.Unread -> "כל הצ’אטים נקראו"
                            is ChatListFilter.Archive -> "הארכיון ריק"
                            is ChatListFilter.Hidden -> "אין צ’אטים מוסתרים"
                            is ChatListFilter.Folder -> "אין צ’אטים בתיקייה ${selectedFilter.title}"
                        }
                        Text(
                            text = emptyText,
                            color = c.mut,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            }
        } else if (chats.isNotEmpty()) {
            itemsIndexed(
                items = chats,
                key = { _, item -> item.id },
                contentType = { _, _ -> "chat_row" }
            ) { index, chat ->
                ChatRowCard(
                    chat = chat,
                    showDivider = index < chats.lastIndex,
                    onClick = { onChatClick(chat.id) },
                    onLongClick = { actionTargetChat = chat; actionMenuExpanded = true },
                    modifier = Modifier
                )
            }
        }

        // Global search results when searching
        if (searchQuery.trim().length >= 2) {
            if (globalChatResults.isNotEmpty()) {
                item(key = "global_chats_header", contentType = "section_header") {
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "צ’אטים ומשתמשים נוספים",
                        color = c.mut,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }
                itemsIndexed(
                    items = globalChatResults,
                    key = { _, item -> "g_${item.id}" },
                    contentType = { _, _ -> "global_chat" }
                ) { index, gChat ->
                    ChatRowCard(
                        chat = gChat,
                        showDivider = index < globalChatResults.lastIndex,
                        onClick = { onChatClick(gChat.id) },
                        onLongClick = { actionTargetChat = gChat; actionMenuExpanded = true }
                    )
                }
            }
            if (globalMessageResults.isNotEmpty()) {
                item(key = "global_msgs_header", contentType = "section_header") {
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "הודעות שנמצאו",
                        color = c.mut,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }
                itemsIndexed(
                    items = globalMessageResults,
                    key = { _, m -> "gm_${m.chatId}_${m.messageId}" },
                    contentType = { _, _ -> "global_msg" }
                ) { index, msg ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = zixRipple(if (c.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f))
                            ) { onGlobalMessageClick(msg.chatId, msg.messageId) }
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = msg.chatTitle,
                                color = c.ink,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(text = msg.formattedTime, color = c.mut, fontSize = 12.sp)
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = msg.preview,
                            color = c.mut,
                            fontSize = 13.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (index < globalMessageResults.lastIndex) {
                            Spacer(modifier = Modifier.height(8.dp))
                            HorizontalDivider(color = c.line, thickness = 1.dp)
                        }
                    }
                }
            }
            if (publicChatResults.isNotEmpty() || !publicSearchError.isNullOrBlank()) {
                item(key = "public_chats_header", contentType = "section_header") {
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "ערוצים וקבוצות בטלגרם",
                        color = c.mut,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .testTag("public_chats_section_header")
                    )
                }
                if (!publicSearchError.isNullOrBlank() && publicChatResults.isEmpty()) {
                    item(key = "public_chats_error", contentType = "public_error") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("public_chats_error_card"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = publicSearchError,
                                color = ZixDangerRed,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
                itemsIndexed(
                    items = publicChatResults,
                    key = { _, item -> "pub_${item.chatId}" },
                    contentType = { _, _ -> "public_chat" }
                ) { index, pub ->
                    PublicChatResultRow(
                        item = pub,
                        showDivider = index < publicChatResults.lastIndex,
                        onClick = { previewPublicChatId = pub.chatId }
                    )
                }
            }
            if (chats.isEmpty() && globalChatResults.isEmpty() && publicChatResults.isEmpty() && publicSearchError.isNullOrBlank() && globalMessageResults.isEmpty() && !isSearching) {
                item(key = "empty_search_results", contentType = "empty") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "לא נמצאו תוצאות עבור \"$searchQuery\"",
                            color = c.mut,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            }
        }
    }

    val previewPub = previewPublicChatId?.let { id ->
        publicChatResults.firstOrNull { it.chatId == id }
    }
    if (previewPub != null) {
        AlertDialog(
            onDismissRequest = { previewPublicChatId = null },
            containerColor = c.card,
            shape = RoundedCornerShape(28.dp),
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ZixAvatar(
                        title = previewPub.title,
                        initials = previewPub.initials,
                        avatarPath = previewPub.avatarPath,
                        colorIndex = previewPub.avatarColorIndex,
                        size = 48.dp,
                        fontSizeSp = 18
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = previewPub.title,
                            color = c.ink,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        val metaParts = buildList {
                            if (previewPub.username.isNotBlank()) add("\u2066@${previewPub.username}\u2069")
                            if (previewPub.memberCount > 0) {
                                add(if (previewPub.isChannel) "${previewPub.memberCount} מנויים" else "${previewPub.memberCount} חברים")
                            }
                            add(if (previewPub.isChannel) "ערוץ ציבורי" else "קבוצה ציבורית")
                        }
                        Text(
                            text = metaParts.joinToString(" • "),
                            color = c.ac,
                            fontSize = 12.5.sp
                        )
                    }
                }
            },
            text = {
                Text(
                    text = previewPub.description.ifBlank {
                        if (previewPub.isChannel) "ערוץ ציבורי בטלגרם. ניתן להצטרף או להציץ לתוכן לפני ההצטרפות."
                        else "קבוצה ציבורית בטלגרם. ניתן להצטרף ולהשתתף בדיון."
                    },
                    color = c.mut,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                if (!previewPub.isMember) {
                    ZixGlassButton(
                        text = "הצטרף",
                        onClick = {
                            val cid = previewPub.chatId
                            onJoinPublicChat(cid)
                            previewPublicChatId = null
                            onChatClick(cid)
                        },
                        modifier = Modifier.testTag("public_preview_join_button"),
                        style = ZixGlassButtonStyle.Accent,
                        useBackdrop = false
                    )
                } else {
                    ZixGlassButton(
                        text = "פתח צ’אט",
                        onClick = {
                            val cid = previewPub.chatId
                            previewPublicChatId = null
                            onChatClick(cid)
                        },
                        modifier = Modifier.testTag("public_preview_open_button"),
                        style = ZixGlassButtonStyle.Accent,
                        useBackdrop = false
                    )
                }
            },
            dismissButton = {
                Row {
                    if (!previewPub.isMember) {
                        ZixGlassButton(
                            text = "תצוגה מקדימה",
                            onClick = {
                                val cid = previewPub.chatId
                                previewPublicChatId = null
                                onChatClick(cid)
                            },
                            useBackdrop = false
                        )
                    }
                    ZixGlassButton(
                        text = "סגור",
                        onClick = { previewPublicChatId = null },
                        useBackdrop = false
                    )
                }
            }
        )
    }


    // Floating glass header + filters: siblings of the list (the
    // Kyant backdrop source), so their buttons/pill refract the
    // chats scrolling underneath — same engine as the bottom nav.
    CompositionLocalProvider(LocalZixBackdrop provides chatsBackdrop) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = statusTop)
        ) {
          // Search island morph: the search glass inflates from the
          // header icon side into the full field on the iOS search
          // spring, and collapses back into it on cancel.
          AnimatedContent(
            targetState = searchActive,
            transitionSpec = {
                (scaleIn(
                    animationSpec = spring(dampingRatio = 0.85f, stiffness = 247f),
                    initialScale = 0.72f,
                    transformOrigin = TransformOrigin(0.92f, 0.5f)
                ) + fadeIn(tween(180))) togetherWith
                    (scaleOut(
                        animationSpec = spring(dampingRatio = 0.9f, stiffness = 322f),
                        targetScale = 0.86f,
                        transformOrigin = TransformOrigin(0.92f, 0.5f)
                    ) + fadeOut(tween(140)))
            },
            label = "chatsSearchMorph"
          ) { searchMode ->
            if (searchMode) {
                // Search mode (Telegram): field + cancel replace the header.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .padding(top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .zixGlass(
                                shape = RoundedCornerShape(22.dp),
                                useBackdrop = true,
                                backdrop = chatsBackdrop,
                                recipe = ZixGlassRecipe.Button,
                                tint = zixGlassContainerColor(c.isDark),
                                sheenAlpha = if (c.isDark) 0.14f else 0.35f,
                                rimAlpha = if (c.isDark) 0.34f else 0.65f,
                                readableLightTint = !c.isDark
                            )
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = c.mut,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "חיפוש",
                                    color = c.mut,
                                    fontSize = 16.sp,
                                    maxLines = 1
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = onSearchChange,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(color = c.ink, fontSize = 16.sp),
                                cursorBrush = SolidColor(c.ac),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(searchFocusRequester)
                                    .testTag("chats_search_input")
                            )
                        }
                        if (isSearching) {
                            CircularProgressIndicator(
                                color = c.ac,
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        if (searchQuery.isNotEmpty()) {
                            ZixGlassIconButton(
                                icon = Icons.Rounded.Close,
                                contentDescription = "נקה חיפוש",
                                tint = c.mut,
                                useBackdrop = true,
                                backdrop = chatsBackdrop,
                                onClick = { onSearchChange("") }
                            )
                        }
                    }
                    ZixGlassButton(
                        text = "ביטול",
                        onClick = {
                            onSearchChange("")
                            searchActive = false
                        },
                        modifier = Modifier.testTag("chats_search_cancel"),
                        useBackdrop = true,
                        backdrop = chatsBackdrop
                    )
                }
            } else {
              CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                        .padding(top = 10.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "2ixgram",
                            color = c.ink,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.5).sp,
                            maxLines = 1
                        )
                        val badgeLabel = when (connectionState) {
                            "ConnectionStateWaitingForNetwork" -> "ממתין לרשת..."
                            "ConnectionStateConnecting" -> "מתחבר..."
                            "ConnectionStateConnectingToProxy" -> "מתחבר לפרוקסי..."
                            "ConnectionStateUpdating" -> "מעדכן..."
                            else -> null
                        }
                        if (badgeLabel != null) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(c.acs)
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = badgeLabel,
                                    color = if (connectionState == "ConnectionStateWaitingForNetwork") ZixDangerRed else c.ac,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    // Bare icons, no circle backgrounds (Telegram header).
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        GlassCircleButton(
                            icon = Icons.Rounded.Search,
                            contentDescription = "חיפוש",
                            onClick = { searchActive = true },
                            glassEnabled = glassEnabled,
                            backdrop = chatsBackdrop,
                            modifier = Modifier.testTag("chats_search_button")
                        )
                        GlassCircleButton(
                            icon = Icons.Rounded.QrCode2,
                            contentDescription = "קישור מכשיר",
                            onClick = onQrClick,
                            glassEnabled = glassEnabled,
                            backdrop = chatsBackdrop,
                            modifier = Modifier.testTag("chats_qr_button")
                        )
                        Box {
                            GlassCircleButton(
                                icon = Icons.Rounded.MoreVert,
                                contentDescription = "תפריט",
                                onClick = { menuExpanded = true },
                                glassEnabled = glassEnabled,
                            backdrop = chatsBackdrop,
                                    modifier = Modifier.testTag("chats_more_button")
                            )
                        }
                    }
                }
              }
            }
          }

            if (!searchActive) {
            class FilterTab(
                val key: String,
                val title: String,
                val selected: Boolean,
                val testTag: String,
                val onClick: () -> Unit
            )
            val tabs = buildList {
                add(FilterTab("f_all", "כל הצ’אטים", selectedFilter is ChatListFilter.All, "filter_all_chats") {
                    onSelectFilter(ChatListFilter.All)
                })
                add(FilterTab("f_people", "אנשים", selectedFilter is ChatListFilter.People, "filter_people_chats") {
                    onSelectFilter(ChatListFilter.People)
                })
                add(FilterTab("f_groups", "קבוצות", selectedFilter is ChatListFilter.Groups, "filter_groups_chats") {
                    onSelectFilter(ChatListFilter.Groups)
                })
                add(FilterTab("f_channels", "ערוצים", selectedFilter is ChatListFilter.Channels, "filter_channels_chats") {
                    onSelectFilter(ChatListFilter.Channels)
                })
                add(FilterTab("f_unread", "לא נקראו", selectedFilter is ChatListFilter.Unread, "filter_unread_chats") {
                    onSelectFilter(ChatListFilter.Unread)
                })
                if (hiddenCount > 0 || selectedFilter is ChatListFilter.Hidden) {
                    add(
                        FilterTab(
                            "f_hidden",
                            if (hiddenCount > 0) "מוסתרים ($hiddenCount)" else "מוסתרים",
                            selectedFilter is ChatListFilter.Hidden,
                            "filter_hidden_chats"
                        ) { onSelectFilter(ChatListFilter.Hidden) }
                    )
                }
                if (archivedCount > 0 || selectedFilter is ChatListFilter.Archive) {
                    add(
                        FilterTab(
                            "f_archive",
                            if (archivedCount > 0) "ארכיון ($archivedCount)" else "ארכיון",
                            selectedFilter is ChatListFilter.Archive,
                            "filter_archive_chats"
                        ) { onSelectFilter(ChatListFilter.Archive) }
                    )
                }
                chatFolders.forEach { folder ->
                    add(
                        FilterTab(
                            "f_folder_${folder.id}",
                            folder.title,
                            (selectedFilter as? ChatListFilter.Folder)?.folderId == folder.id,
                            "filter_folder_${folder.id}"
                        ) { onSelectFilter(ChatListFilter.Folder(folder.id, folder.title)) }
                    )
                }
            }
            // Exactly like the bottom navigation: one real Kyant
            // glass capsule (TabBar recipe) refracting the chats
            // underneath, with only the selected tab carrying the
            // lens bubble. No glass-on-glass chips.
            LiquidGlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .padding(bottom = 8.dp),
                shape = ContinuousCapsule,
                glassEnabled = glassEnabled,
                translucent = true,
                backdrop = chatsBackdrop,
                recipe = ZixGlassRecipe.TabBar
            ) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(tabs, key = { it.key }, contentType = { "filter_chip" }) { tab ->
                        FilterChipTab(
                            title = tab.title,
                            selected = tab.selected,
                            animationsEnabled = animationsEnabled,
                            onClick = tab.onClick,
                            modifier = Modifier.testTag(tab.testTag)
                        )
                    }
                }
            }
            }
        }
    }
        // In-window overlay so Kyant refracts the chats behind it.
        ZixGlassMenuOverlay(
            expanded = menuExpanded,
            onDismiss = { menuExpanded = false },
            backdrop = chatsBackdrop,
            alignment = Alignment.TopStart,
            topPadding = statusTop + 62.dp
        ) {
            if (hasSavedMessages) {
                ZixGlassMenuItem(text = "הודעות שמורות",
                    onClick = {
                        menuExpanded = false
                        onOpenSavedMessages()
                    }
                )
            }
            ZixGlassMenuItem(text = "החלף ערכת נושא",
                onClick = {
                    menuExpanded = false
                    onToggleTheme()
                }
            )
            ZixGlassMenuItem(text = "מנהל הורדות",
                onClick = {
                    menuExpanded = false
                    onOpenDownloads()
                }
            )
            ZixGlassMenuItem(text = "רענן צ’אטים",
                onClick = {
                    menuExpanded = false
                    onLoadMore()
                }
            )
            ZixGlassMenuItem(text = "התנתקות", tint = ZixDangerRed,
                onClick = {
                    menuExpanded = false
                    onLogOutClick()
                }
            )
        }
    }

    // Long-press menu: in-window Kyant glass overlay (real
    // refraction of the chats behind it), not a flat AlertDialog.
    actionTargetChat?.let { target ->
        val isUnread = target.unreadCount > 0 || target.isMarkedAsUnread
        val targetLocked = target.id in lockedChatIds
        ZixGlassMenuOverlay(
            expanded = actionMenuExpanded,
            onDismiss = { actionMenuExpanded = false },
            onClosed = { actionTargetChat = null },
            backdrop = chatsBackdrop,
            alignment = Alignment.Center,
            topPadding = 0.dp,
            minWidth = 300.dp,
            maxWidth = 360.dp
        ) {
            Text(
                text = target.title,
                color = c.ink,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
            )
            ChatContextActionRow(
                icon = Icons.Rounded.PushPin,
                label = if (target.isPinned) "בטל נעיצת צ’אט" else "נעץ צ’אט",
                onClick = { onPinChat(target); actionMenuExpanded = false }
            )
            ChatContextActionRow(
                icon = if (target.isMuted) Icons.Rounded.NotificationsActive else Icons.AutoMirrored.Rounded.VolumeOff,
                label = if (target.isMuted) "בטל השתקה" else "השתק התראות",
                onClick = { onMuteChat(target); actionMenuExpanded = false }
            )
            ChatContextActionRow(
                icon = if (isUnread) Icons.Rounded.MarkChatRead else Icons.Rounded.MarkChatUnread,
                label = if (isUnread) "סמן כנקרא" else "סמן כלא נקרא",
                onClick = { onToggleReadChat(target); actionMenuExpanded = false }
            )
            ChatContextActionRow(
                icon = if (target.isArchived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                label = if (target.isArchived) "הוצא מהארכיון" else "העבר לארכיון",
                onClick = { onArchiveChat(target); actionMenuExpanded = false }
            )
            ChatContextActionRow(
                icon = if (targetLocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                label = if (targetLocked) "בטל נעילת צ’אט" else "נעל צ’אט (קוד / טביעת אצבע)",
                onClick = { onToggleChatLocked(target); actionMenuExpanded = false }
            )
            val targetHidden = target.id in hiddenChatIds ||
                selectedFilter is ChatListFilter.Hidden
            ChatContextActionRow(
                icon = if (targetHidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                label = if (targetHidden) "הצג צ’אט" else "הסתר צ’אט",
                onClick = { onToggleHiddenChat(target); actionMenuExpanded = false }
            )
            ChatContextActionRow(
                icon = Icons.Rounded.CreateNewFolder,
                label = "הוסף לתיקייה",
                onClick = { actionMenuExpanded = false; folderPickerChat = target }
            )
            ChatContextActionRow(
                icon = Icons.Rounded.DeleteOutline,
                label = "מחק צ’אט",
                tint = ZixDangerRed,
                onClick = { actionMenuExpanded = false; deleteConfirmChat = target }
            )
        }
    }

    // Folder picker dialog
    folderPickerChat?.let { target ->
        AlertDialog(
            onDismissRequest = { folderPickerChat = null },
            containerColor = c.card,
            shape = RoundedCornerShape(28.dp),
            title = { Text("הוסף לתיקייה", color = c.ink, fontWeight = FontWeight.Bold) },
            text = {
                if (chatFolders.isEmpty()) {
                    Text(
                        text = "אין תיקיות צ’אטים מוגדרות כרגע. ניתן ליצור תיקייה במסך הגדרות ← תיקיות צ’אטים.",
                        color = c.mut
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        chatFolders.forEach { folder ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = zixRipple(if (c.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f))
                                    ) {
                                        onAddChatToFolder(target.id, folder)
                                        folderPickerChat = null
                                    }
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = folder.title, color = c.ink, fontSize = 15.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                ZixGlassButton(
                    text = "סגור",
                    onClick = { folderPickerChat = null },
                    useBackdrop = false
                )
            }
        )
    }

    // Delete chat confirmation dialog
    deleteConfirmChat?.let { target ->
        var deleteForAll by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { deleteConfirmChat = null },
            containerColor = c.card,
            shape = RoundedCornerShape(28.dp),
            title = { Text("מחיקת צ’אט", color = c.ink, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "האם למחוק את היסטוריית הצ’אט עם ${target.title}?",
                        color = c.mut
                    )
                    if (target.canDeleteForAll) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = zixRipple(if (c.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f))
                                ) { deleteForAll = !deleteForAll }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ZixGlassCheckbox(
                                checked = deleteForAll,
                                onCheckedChange = { deleteForAll = it }
                            )
                            Text("מחק גם עבור הצד השני", color = c.ink, fontSize = 14.sp)
                        }
                    }
                }
            },
            confirmButton = {
                ZixGlassButton(
                    text = "מחק",
                    onClick = {
                        onDeleteChat(target.id, deleteForAll)
                        deleteConfirmChat = null
                    },
                    style = ZixGlassButtonStyle.Destructive,
                    useBackdrop = false
                )
            },
            dismissButton = {
                ZixGlassButton(
                    text = "ביטול",
                    onClick = { deleteConfirmChat = null },
                    useBackdrop = false
                )
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChatRowCard(
    chat: ChatSummary,
    showDivider: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalZixColors.current
    val rowInteraction = remember(chat.id) { MutableInteractionSource() }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(
                interactionSource = rowInteraction,
                indication = zixRipple(if (c.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)),
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("chat_item_${chat.id}")
    ) {
        // Telegram chat row: ~72dp tall, 54dp round avatar at the start
        // (right in RTL), name + preview, time/unread column at the end.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(70.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ZixAvatar(
                title = chat.title,
                initials = chat.initials,
                avatarPath = chat.avatarPath,
                colorIndex = chat.avatarColorIndex,
                size = 50.dp,
                fontSizeSp = 19
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = chat.title,
                        color = c.ink,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (chat.isMuted) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeOff,
                            contentDescription = "מושתק",
                            tint = c.mut,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
                Text(
                    text = chat.lastMessagePreview.ifBlank { "אין הודעות עדיין" },
                    color = c.mut,
                    fontSize = 14.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(
                modifier = Modifier.height(44.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = chat.formattedTime,
                    color = c.mut,
                    fontSize = 12.5.sp,
                    maxLines = 1
                )
                if (chat.unreadCount > 0 || chat.isMarkedAsUnread) {
                    // Small pill badge, sized to its content only.
                    Box(
                        modifier = Modifier
                            .height(20.dp)
                            .widthIn(min = 20.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (chat.isMuted) {
                                    if (c.isDark) ZixMutedBadgeDark else c.mut
                                } else {
                                    if (c.isDark) ZixUnreadBadge else c.ac
                                }
                            )
                            .padding(horizontal = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (chat.unreadCount > 0) chat.unreadCount.toString() else "•",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                } else if (chat.isPinned) {
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = "נעוץ",
                        tint = c.mut,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
        if (showDivider) {
            HorizontalDivider(
                color = c.line,
                thickness = 1.dp,
                modifier = Modifier.padding(start = 78.dp)
            )
        }
    }
}

@Composable
private fun FilterChipTab(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    animationsEnabled: Boolean = true
) {
    val c = LocalZixColors.current
    val chipInteraction = remember(title) { MutableInteractionSource() }
    // Like the bottom nav: the capsule is the glass, unselected
    // tabs are plain text on it, the selected tab is the lens
    // bubble. Glass-on-glass chips read as fake grey pills.
    val textColor by animateColorAsState(
        targetValue = if (selected) c.ac else c.ink,
        animationSpec = if (animationsEnabled) {
            tween(ZixAnim.TabDurationMs, easing = ZixAnim.Decelerate)
        } else {
            tween(0)
        },
        label = "filterChipTextColor"
    )
    // Visual chip stays 34dp; the clickable area is 44dp tall,
    // overflowing into the capsule's 6dp padding top and bottom.
    Box(modifier = modifier.zixExpandedTouchHeight(34.dp)) {
        Box(
            modifier = Modifier
                .height(44.dp)
                .clickable(
                    interactionSource = chipInteraction,
                    indication = null,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .height(34.dp)
                    .zixPressScale(chipInteraction)
                    .then(
                        if (selected) {
                            Modifier.zixGlass(
                                shape = ContinuousCapsule,
                                useBackdrop = true,
                                recipe = ZixGlassRecipe.Indicator,
                                tint = c.ac.copy(alpha = if (c.isDark) 0.14f else 0.10f),
                                sheenAlpha = 0.30f,
                                rimAlpha = 0.55f,
                                scrimAlpha = if (c.isDark) 0.24f else 0.08f,
                                dark = c.isDark
                            )
                        } else {
                            Modifier
                        }
                    )
                    .padding(horizontal = 13.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = title,
                    color = textColor,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 13.5.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Pinned Zix AI chat at the top of the chat list, in the same flat
 * Telegram chat-row style as the regular rows (72dp, 54dp avatar).
 */
@Composable
private fun ZixAiPinnedRow(onClick: () -> Unit) {
    val c = LocalZixColors.current
    val rowInteraction = remember { MutableInteractionSource() }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = rowInteraction,
                indication = zixRipple(if (c.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)),
                onClick = onClick
            )
            .testTag("zix_ai_pinned_row")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(70.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(androidx.compose.foundation.shape.CircleShape)
                    .background(Color(0xFF2AABEE)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = "Zix AI",
                    tint = Color.White,
                    modifier = Modifier.size(27.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = "Zix AI",
                        color = c.ink,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(c.acs)
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = "AI",
                            color = c.ac,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
                Text(
                    text = "סיכום • תרגום • עזרה בכתיבה • שאלות",
                    color = c.mut,
                    fontSize = 14.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(
                modifier = Modifier.height(44.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Spacer(modifier = Modifier.height(17.dp))
                Icon(
                    imageVector = Icons.Rounded.PushPin,
                    contentDescription = "מוצמד",
                    tint = c.mut,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        HorizontalDivider(
            color = c.line,
            thickness = 1.dp,
            modifier = Modifier.padding(start = 78.dp)
        )
    }
}

@Composable
private fun ChatContextActionRow(
    icon: ImageVector,
    label: String,
    tint: Color = LocalZixColors.current.ink,
    onClick: () -> Unit
) {
    val c = LocalZixColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = zixRipple(if (c.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)),
                onClick = onClick
            )
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Text(text = label, color = tint, fontSize = 15.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun PublicChatResultRow(
    item: PublicChatSearchResultUi,
    showDivider: Boolean,
    onClick: () -> Unit
) {
    val c = LocalZixColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = zixRipple(if (c.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)),
                onClick = onClick
            )
            .testTag("public_chat_row_${item.chatId}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(70.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ZixAvatar(
                title = item.title,
                initials = item.initials,
                avatarPath = item.avatarPath,
                colorIndex = item.avatarColorIndex,
                size = 50.dp,
                fontSizeSp = 19
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = item.title,
                        color = c.ink,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(c.acs)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (item.isChannel) "ערוץ" else "קבוצה",
                            color = c.ac,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                val subtitle = buildList {
                    if (item.username.isNotBlank()) add("\u2066@${item.username}\u2069")
                    if (item.memberCount > 0) {
                        add(if (item.isChannel) "${item.memberCount} מנויים" else "${item.memberCount} חברים")
                    }
                }.ifEmpty { listOf("צ’אט ציבורי") }.joinToString(" • ")
                Text(
                    text = subtitle,
                    color = c.mut,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (showDivider) {
            HorizontalDivider(
                color = c.line,
                thickness = 1.dp,
                modifier = Modifier.padding(start = 78.dp)
            )
        }
    }
}
