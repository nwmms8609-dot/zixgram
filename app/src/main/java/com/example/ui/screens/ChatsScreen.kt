package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.VectorConverter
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.toDpSize
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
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
import com.example.ui.components.ZixAnim
import com.example.ui.components.zixPressScale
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
    animationsEnabled: Boolean = true
) {
    val c = LocalZixColors.current
    var menuExpanded by remember { mutableStateOf(false) }
    var actionTargetChat by remember { mutableStateOf<ChatSummary?>(null) }
    var folderPickerChat by remember { mutableStateOf<ChatSummary?>(null) }
    var deleteConfirmChat by remember { mutableStateOf<ChatSummary?>(null) }
    var previewPublicChatId by remember { mutableStateOf<Long?>(null) }

    // Gentle fade of the chat rows when the folder/filter changes (Telegram
    // cross-fades the list). Alpha-only on the rows, so the LazyColumn scroll
    // state and item keys are untouched.
    val listAlpha = remember { Animatable(1f) }
    var previousFilter by remember { mutableStateOf<ChatListFilter?>(null) }
    LaunchedEffect(selectedFilter) {
        if (previousFilter == null || previousFilter == selectedFilter || !animationsEnabled) {
            listAlpha.snapTo(1f)
        } else {
            listAlpha.snapTo(0.35f)
            listAlpha.animateTo(1f, tween(ZixAnim.TabDurationMs, easing = ZixAnim.Decelerate))
        }
        previousFilter = selectedFilter
    }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 0.dp,
            end = 0.dp,
            top = statusTop,
            bottom = navBottom + 104.dp
        )
    ) {
        item(key = "header", contentType = "header") {
          CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(top = 12.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "2ixgram",
                        color = c.ink,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp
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
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassCircleButton(
                        icon = Icons.Rounded.QrCode2,
                        contentDescription = "קישור מכשיר",
                        onClick = onQrClick,
                        glassEnabled = glassEnabled,
                        showBackground = false,
                        modifier = Modifier.testTag("chats_qr_button")
                    )
                    Box {
                        GlassCircleButton(
                            icon = Icons.Rounded.MoreVert,
                            contentDescription = "תפריט",
                            onClick = { menuExpanded = true },
                            glassEnabled = glassEnabled,
                            showBackground = false,
                            modifier = Modifier.testTag("chats_more_button")
                        )
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            if (hasSavedMessages) {
                                DropdownMenuItem(
                                    text = { Text("הודעות שמורות") },
                                    onClick = {
                                        menuExpanded = false
                                        onOpenSavedMessages()
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("החלף ערכת נושא") },
                                onClick = {
                                    menuExpanded = false
                                    onToggleTheme()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("רענן צ’אטים") },
                                onClick = {
                                    menuExpanded = false
                                    onLoadMore()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("התנתקות", color = ZixDangerRed) },
                                onClick = {
                                    menuExpanded = false
                                    onLogOutClick()
                                }
                            )
                        }
                    }
                }
            }
          }
        }

        // Search input
        item(key = "search_bar", contentType = "search") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 10.dp)
                    .height(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(c.card)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = c.mut,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = "חיפוש צ’אטים והודעות...",
                            color = c.mut,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = c.ink),
                        cursorBrush = SolidColor(c.ac),
                        modifier = Modifier
                            .fillMaxWidth()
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
                    IconButton(onClick = { onSearchChange("") }, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "נקה חיפוש",
                            tint = c.mut,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Folders & Filter row: a pill indicator slides between tabs
        // (Telegram-style) instead of each chip painting its own background.
        item(key = "filters_row", contentType = "filters") {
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
                add(FilterTab("f_unread", "לא נקראו", selectedFilter is ChatListFilter.Unread, "filter_unread_chats") {
                    onSelectFilter(ChatListFilter.Unread)
                })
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
            val selectedTabKey = tabs.firstOrNull { it.selected }?.key

            // Measured chip bounds (relative to the pill container) so the
            // indicator can slide to the selected chip at its real size.
            var containerCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
            val chipRects = remember { mutableStateMapOf<String, IntRect>() }
            val targetRect = selectedTabKey?.let { chipRects[it] }
            val pillOffset = remember { Animatable(IntOffset.Zero, IntOffset.VectorConverter) }
            val pillSize = remember { Animatable(IntSize.Zero, IntSize.VectorConverter) }
            var lastPillKey by remember { mutableStateOf<String?>(null) }
            LaunchedEffect(selectedTabKey, targetRect) {
                val rect = targetRect ?: return@LaunchedEffect
                val animate = animationsEnabled && lastPillKey != null && lastPillKey != selectedTabKey
                lastPillKey = selectedTabKey
                if (animate) {
                    // Slide + resize together; if the row scrolls mid-slide
                    // this effect restarts and snaps to the chip instead.
                    val spec = tween<IntOffset>(ZixAnim.TabDurationMs, easing = ZixAnim.Decelerate)
                    pillOffset.animateTo(rect.topLeft, spec)
                    pillSize.snapTo(rect.size)
                } else {
                    pillOffset.snapTo(rect.topLeft)
                    pillSize.snapTo(rect.size)
                }
            }
            // Keep the pill width in sync while sliding (animateTo above only
            // moves the offset; resize in parallel).
            LaunchedEffect(selectedTabKey, targetRect) {
                val rect = targetRect ?: return@LaunchedEffect
                if (animationsEnabled && pillSize.value != IntSize.Zero && pillSize.value != rect.size) {
                    pillSize.animateTo(
                        rect.size,
                        tween(ZixAnim.TabDurationMs, easing = ZixAnim.Decelerate)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 8.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(c.card)
                    .onGloballyPositioned { if (containerCoords?.isAttached != true) containerCoords = it }
            ) {
                if (targetRect != null && pillSize.value != IntSize.Zero) {
                    val density = LocalDensity.current
                    Box(
                        modifier = Modifier
                            .offset { pillOffset.value }
                            .size(with(density) { androidx.compose.ui.geometry.Size(pillSize.value.width.toFloat(), pillSize.value.height.toFloat()).toDpSize() })
                            .clip(RoundedCornerShape(18.dp))
                            .background(c.acs)
                    )
                }
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(tabs, key = { it.key }, contentType = { "filter_chip" }) { tab ->
                        FilterChipTab(
                            title = tab.title,
                            selected = tab.selected,
                            animationsEnabled = animationsEnabled,
                            onClick = tab.onClick,
                            modifier = Modifier
                                .testTag(tab.testTag)
                                .onGloballyPositioned { coords ->
                                    val container = containerCoords ?: return@onGloballyPositioned
                                    if (!coords.isAttached || !container.isAttached) return@onGloballyPositioned
                                    val box = container.localBoundingBoxOf(coords)
                                    val rect = IntRect(
                                        box.left.toInt(), box.top.toInt(),
                                        box.right.toInt(), box.bottom.toInt()
                                    )
                                    if (chipRects[tab.key] != rect) chipRects[tab.key] = rect
                                }
                        )
                    }
                }
            }
        }

        if (bannerAnnouncement != null && searchQuery.isBlank()) {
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
                    IconButton(
                        onClick = { onDismissBanner(bannerAnnouncement.id) }
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "סגור הודעה", tint = c.mut, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        if (searchQuery.isBlank() && selectedFilter is ChatListFilter.All) {
            item(key = "zix_ai_pinned", contentType = "zix_ai") {
                ZixAiPinnedRow(onClick = onOpenZixAi)
            }
        }

        if (chats.isEmpty() && searchQuery.isBlank()) {
            item(key = "empty_chats", contentType = "empty") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { alpha = listAlpha.value }
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(color = c.ac, modifier = Modifier.size(28.dp))
                    } else {
                        val emptyText = when (selectedFilter) {
                            is ChatListFilter.All -> "אין צ’אטים להצגה"
                            is ChatListFilter.Unread -> "כל הצ’אטים נקראו"
                            is ChatListFilter.Archive -> "הארכיון ריק"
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
                    onLongClick = { actionTargetChat = chat },
                    modifier = Modifier.graphicsLayer { alpha = listAlpha.value }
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
                        onLongClick = { actionTargetChat = gChat }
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
                    TextButton(
                        onClick = {
                            val cid = previewPub.chatId
                            onJoinPublicChat(cid)
                            previewPublicChatId = null
                            onChatClick(cid)
                        },
                        modifier = Modifier.testTag("public_preview_join_button")
                    ) {
                        Text("הצטרף", color = c.ac, fontWeight = FontWeight.Bold)
                    }
                } else {
                    TextButton(
                        onClick = {
                            val cid = previewPub.chatId
                            previewPublicChatId = null
                            onChatClick(cid)
                        },
                        modifier = Modifier.testTag("public_preview_open_button")
                    ) {
                        Text("פתח צ’אט", color = c.ac, fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                Row {
                    if (!previewPub.isMember) {
                        TextButton(
                            onClick = {
                                val cid = previewPub.chatId
                                previewPublicChatId = null
                                onChatClick(cid)
                            }
                        ) {
                            Text("תצוגה מקדימה", color = c.mut)
                        }
                    }
                    TextButton(onClick = { previewPublicChatId = null }) {
                        Text("סגור", color = c.mut)
                    }
                }
            }
        )
    }

    // Long-press action dialog for a chat
    actionTargetChat?.let { target ->
        val isUnread = target.unreadCount > 0 || target.isMarkedAsUnread
        AlertDialog(
            onDismissRequest = { actionTargetChat = null },
            containerColor = c.card,
            shape = RoundedCornerShape(28.dp),
            title = {
                Text(
                    text = target.title,
                    color = c.ink,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    ChatContextActionRow(
                        icon = Icons.Rounded.PushPin,
                        label = if (target.isPinned) "בטל נעיצת צ’אט" else "נעץ צ’אט",
                        onClick = {
                            onPinChat(target)
                            actionTargetChat = null
                        }
                    )
                    ChatContextActionRow(
                        icon = if (target.isMuted) Icons.Rounded.NotificationsActive else Icons.AutoMirrored.Rounded.VolumeOff,
                        label = if (target.isMuted) "בטל השתקה" else "השתק התראות",
                        onClick = {
                            onMuteChat(target)
                            actionTargetChat = null
                        }
                    )
                    ChatContextActionRow(
                        icon = if (isUnread) Icons.Rounded.MarkChatRead else Icons.Rounded.MarkChatUnread,
                        label = if (isUnread) "סמן כנקרא" else "סמן כלא נקרא",
                        onClick = {
                            onToggleReadChat(target)
                            actionTargetChat = null
                        }
                    )
                    ChatContextActionRow(
                        icon = if (target.isArchived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                        label = if (target.isArchived) "הוצא מהארכיון" else "העבר לארכיון",
                        onClick = {
                            onArchiveChat(target)
                            actionTargetChat = null
                        }
                    )
                    ChatContextActionRow(
                        icon = Icons.Rounded.CreateNewFolder,
                        label = "הוסף לתיקייה",
                        onClick = {
                            actionTargetChat = null
                            folderPickerChat = target
                        }
                    )
                    ChatContextActionRow(
                        icon = Icons.Rounded.DeleteOutline,
                        label = "מחק צ’אט",
                        tint = ZixDangerRed,
                        onClick = {
                            actionTargetChat = null
                            deleteConfirmChat = target
                        }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { actionTargetChat = null }) {
                    Text("סגור", color = c.ac)
                }
            }
        )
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
                TextButton(onClick = { folderPickerChat = null }) {
                    Text("סגור", color = c.ac)
                }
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
                            Checkbox(
                                checked = deleteForAll,
                                onCheckedChange = { deleteForAll = it },
                                colors = CheckboxDefaults.colors(checkedColor = ZixDangerRed)
                            )
                            Text("מחק גם עבור הצד השני", color = c.ink, fontSize = 14.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteChat(target.id, deleteForAll)
                        deleteConfirmChat = null
                    }
                ) {
                    Text("מחק", color = ZixDangerRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmChat = null }) {
                    Text("ביטול", color = c.ac)
                }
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ZixAvatar(
                title = chat.title,
                initials = chat.initials,
                avatarPath = chat.avatarPath,
                colorIndex = chat.avatarColorIndex,
                size = 52.dp,
                fontSizeSp = 20
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = chat.title,
                        color = c.ink,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (chat.isMuted) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeOff,
                            contentDescription = "מושתק",
                            tint = c.mut,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Text(
                    text = chat.lastMessagePreview.ifBlank { "אין הודעות עדיין" },
                    color = c.mut,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (chat.isPinned) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = "נעוץ",
                            tint = c.mut,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Text(
                        text = chat.formattedTime,
                        color = c.mut,
                        fontSize = 12.sp
                    )
                }
                if (chat.unreadCount > 0 || chat.isMarkedAsUnread) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (chat.isMuted) (if (c.isDark) ZixMutedBadgeDark else c.mut) else (if (c.isDark) ZixUnreadBadge else c.ac))
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (chat.unreadCount > 0) chat.unreadCount.toString() else "•",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
        if (showDivider) {
            HorizontalDivider(
                color = c.line,
                thickness = 1.dp,
                modifier = Modifier.padding(start = 76.dp)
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
    val textColor by animateColorAsState(
        targetValue = if (selected) (if (c.isDark) ZixSelectedTextDark else c.ac) else c.mut,
        animationSpec = if (animationsEnabled) {
            tween(ZixAnim.TabDurationMs, easing = ZixAnim.Decelerate)
        } else {
            tween(0)
        },
        label = "filterChipTextColor"
    )
    Box(
        modifier = modifier
            .height(36.dp)
            .zixPressScale(chipInteraction, pressedScale = 0.96f)
            .clip(RoundedCornerShape(18.dp))
            .clickable(
                interactionSource = chipInteraction,
                indication = zixRipple(
                    if (c.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)
                ),
                onClick = onClick
            )
            .padding(horizontal = 15.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            color = textColor,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            fontSize = 13.5.sp,
            maxLines = 1
        )
    }
}

/**
 * Pinned Zix AI chat at the top of the chat list, flat like a pinned
 * Telegram chat row (no card, no gradient).
 */
@Composable
private fun ZixAiPinnedRow(onClick: () -> Unit) {
    val c = LocalZixColors.current
    val rowInteraction = remember { MutableInteractionSource() }
    Box(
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
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(androidx.compose.foundation.shape.CircleShape)
                    .background(Color(0xFF2AABEE)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = "Zix AI",
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = "Zix AI",
                        color = c.ink,
                        fontSize = 16.sp,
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
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Text(
                    text = "סיכום • תרגום • עזרה בכתיבה • שאלות",
                    color = c.mut,
                    fontSize = 13.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Rounded.PushPin,
                contentDescription = "מוצמד",
                tint = c.mut,
                modifier = Modifier.size(14.dp)
            )
        }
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
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ZixAvatar(
                title = item.title,
                initials = item.initials,
                avatarPath = item.avatarPath,
                colorIndex = item.avatarColorIndex,
                size = 48.dp,
                fontSizeSp = 17
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = item.title,
                        color = c.ink,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.SemiBold,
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
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (showDivider) {
            HorizontalDivider(
                color = c.line,
                thickness = 1.dp,
                modifier = Modifier.padding(start = 72.dp)
            )
        }
    }
}
