package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.tdlib.ChannelCommentsThreadUi
import com.example.data.tdlib.ChatAccessStateUi
import com.example.data.tdlib.ChatMessageUi
import com.example.data.tdlib.ChatSummary
import com.example.data.tdlib.ForumTopicListItemUi
import com.example.data.tdlib.MemberRole
import com.example.media.AudioPlaybackUiState
import com.example.ui.components.GlassCircleButton
import com.example.ui.components.ZixGlassButton
import com.example.ui.components.ZixGlassButtonStyle
import com.example.ui.components.ZixGlassIconButton
import com.example.ui.components.ZixAvatar
import com.example.ui.theme.LocalZixColors

@Composable
fun ForumTopicsScreen(
    chatSummary: ChatSummary?,
    fallbackTitle: String,
    chatAccess: ChatAccessStateUi,
    topics: List<ForumTopicListItemUi>,
    isLoading: Boolean,
    glassEnabled: Boolean,
    onBack: () -> Unit,
    onSearchTopics: (String) -> Unit,
    onSelectTopic: (ForumTopicListItemUi) -> Unit,
    onViewAllMessages: () -> Unit,
    onOpenChatInfo: () -> Unit,
    onCreateTopic: (String) -> Unit
) {
    val c = LocalZixColors.current
    var searchExpanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var newTopicName by remember { mutableStateOf("") }

    BackHandler {
        if (searchExpanded) {
            searchExpanded = false
            searchQuery = ""
            onSearchTopics("")
        } else {
            onBack()
        }
    }

    val title = chatSummary?.title ?: fallbackTitle
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val canCreateTopic = chatAccess.memberRole == MemberRole.CREATOR ||
        chatAccess.memberRole == MemberRole.ADMIN ||
        chatAccess.effectivePermissions.canCreateTopics

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
    ) {
        if (isLoading && topics.isEmpty()) {
            CircularProgressIndicator(
                color = c.ac,
                modifier = Modifier.align(Alignment.Center)
            )
        } else if (topics.isEmpty()) {
            Text(
                text = if (searchQuery.isNotBlank()) "לא נמצאו נושאים תואמים" else "אין נושאים בפורום זה עדיין",
                color = c.mut,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.align(Alignment.Center)
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 14.dp,
                    end = 14.dp,
                    top = statusTop + if (searchExpanded) 134.dp else 82.dp,
                    bottom = navBottom + 28.dp
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(key = "forum_all_messages_banner", contentType = "action") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(c.card)
                            .border(1.dp, c.line, RoundedCornerShape(18.dp))
                            .clickable(onClick = onViewAllMessages)
                            .padding(horizontal = 14.dp, vertical = 11.dp)
                            .testTag("forum_view_all_messages"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(c.acs),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.List,
                                contentDescription = null,
                                tint = c.ac,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Text(
                            text = "צפה בהודעות כרצף אחד",
                            color = c.ink,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                items(
                    items = topics,
                    key = { it.topicId },
                    contentType = { "forum_topic" }
                ) { topic ->
                    val badgeColor = if (topic.iconColor != 0) {
                        Color(topic.iconColor.toLong() or 0xFF000000L)
                    } else {
                        c.ac
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(c.card)
                            .border(1.dp, c.line, RoundedCornerShape(20.dp))
                            .clickable { onSelectTopic(topic) }
                            .padding(horizontal = 12.dp, vertical = 11.dp)
                            .testTag("forum_topic_row_${topic.topicId}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(badgeColor.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (topic.isGeneral) Icons.Rounded.Forum else Icons.Rounded.Tag,
                                contentDescription = null,
                                tint = badgeColor,
                                modifier = Modifier.size(21.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = topic.name,
                                    color = c.ink,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (topic.isClosed) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = "סגור",
                                        tint = c.mut,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                                if (topic.isPinned) {
                                    Icon(
                                        imageVector = Icons.Rounded.PushPin,
                                        contentDescription = "נעוץ",
                                        tint = c.ac,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            val subtitleText = buildString {
                                if (topic.lastMessageSender.isNotBlank()) {
                                    append(topic.lastMessageSender)
                                    append(": ")
                                }
                                append(topic.lastMessagePreview.ifBlank { "אין הודעות עדיין" })
                            }
                            Text(
                                text = subtitleText,
                                color = c.mut,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (topic.formattedTime.isNotBlank()) {
                                Text(
                                    text = topic.formattedTime,
                                    color = c.mut,
                                    fontSize = 11.5.sp
                                )
                            }
                            if (topic.unreadCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(c.ac)
                                        .padding(horizontal = 7.dp, vertical = 2.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (topic.unreadCount > 999) "999+" else topic.unreadCount.toString(),
                                        color = Color.White,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Top header bar
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(c.card)
                    .border(1.dp, c.line, RoundedCornerShape(26.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassCircleButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "חזרה",
                    onClick = onBack,
                    glassEnabled = glassEnabled,
                    modifier = Modifier.testTag("forum_back_button")
                )
                Spacer(modifier = Modifier.width(10.dp))
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onOpenChatInfo)
                        .padding(vertical = 2.dp, horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ZixAvatar(
                        title = title,
                        initials = chatSummary?.initials ?: title.take(1).ifBlank { "ז" },
                        avatarPath = chatSummary?.avatarPath,
                        colorIndex = chatSummary?.avatarColorIndex ?: 0,
                        size = 40.dp,
                        fontSizeSp = 16
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            color = c.ink,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val memberSub = if (chatAccess.memberCount > 0) {
                            "${chatAccess.memberCount} חברים • נושאי פורום"
                        } else {
                            "נושאי פורום"
                        }
                        Text(
                            text = memberSub,
                            color = c.mut,
                            fontSize = 12.sp,
                            maxLines = 1
                        )
                    }
                }
                if (canCreateTopic) {
                    GlassCircleButton(
                        icon = Icons.Rounded.Add,
                        contentDescription = "נושא חדש",
                        onClick = { showCreateDialog = true },
                        glassEnabled = glassEnabled,
                        modifier = Modifier.testTag("forum_create_topic_button")
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                GlassCircleButton(
                    icon = if (searchExpanded) Icons.Rounded.Close else Icons.Rounded.Search,
                    contentDescription = "חיפוש נושא",
                    onClick = {
                        searchExpanded = !searchExpanded
                        if (!searchExpanded) {
                            searchQuery = ""
                            onSearchTopics("")
                        }
                    },
                    glassEnabled = glassEnabled,
                    modifier = Modifier.testTag("forum_search_toggle")
                )
            }

            if (searchExpanded) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(c.card)
                        .border(1.dp, c.line, RoundedCornerShape(20.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text("חיפוש נושא בפורום...", color = c.mut, fontSize = 14.sp)
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = {
                                searchQuery = it
                                onSearchTopics(it)
                            },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = c.ink),
                            cursorBrush = SolidColor(c.ac),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("forum_search_input")
                        )
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = c.card,
            title = { Text("נושא חדש", color = c.ink, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = newTopicName,
                    onValueChange = { newTopicName = it },
                    label = { Text("שם הנושא") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                ZixGlassButton(
                    text = "צור",
                    enabled = newTopicName.isNotBlank(),
                    onClick = {
                        val name = newTopicName.trim()
                        newTopicName = ""
                        showCreateDialog = false
                        onCreateTopic(name)
                    },
                    style = ZixGlassButtonStyle.Accent,
                    useBackdrop = false
                )
            },
            dismissButton = {
                ZixGlassButton(
                    text = "ביטול",
                    onClick = { showCreateDialog = false },
                    useBackdrop = false
                )
            }
        )
    }
}

@Composable
fun ChannelCommentsScreen(
    thread: ChannelCommentsThreadUi,
    channelTitle: String,
    roundedBubbles: Boolean,
    fontSizeScale: Float,
    sendByEnter: Boolean,
    glassEnabled: Boolean,
    audioPlayback: State<AudioPlaybackUiState>,
    onBack: () -> Unit,
    onSendComment: (String, Long?) -> Unit,
    onReact: (Long, String, Boolean) -> Unit,
    onLoadOlder: () -> Unit,
    onRetry: () -> Unit
) {
    val c = LocalZixColors.current
    val listState = rememberLazyListState()
    var draftText by rememberSaveable { mutableStateOf("") }
    var replyingTo by remember { mutableStateOf<ChatMessageUi?>(null) }

    BackHandler {
        if (replyingTo != null) {
            replyingTo = null
        } else {
            onBack()
        }
    }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
            .imePadding()
    ) {
        when {
            thread.errorMessage != null && thread.messages.isEmpty() -> {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = thread.errorMessage,
                        color = c.ink,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    ZixGlassButton(
                        text = "נסה שוב",
                        onClick = onRetry,
                        style = ZixGlassButtonStyle.Accent,
                        useBackdrop = true
                    )
                }
            }

            thread.isLoading && thread.messages.isEmpty() -> {
                CircularProgressIndicator(
                    color = c.ac,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            thread.messages.isEmpty() -> {
                Text(
                    text = "אין תגובות עדיין — היו הראשונים להגיב",
                    color = c.mut,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            else -> {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    reverseLayout = true,
                    contentPadding = PaddingValues(
                        start = 14.dp,
                        end = 14.dp,
                        top = statusTop + 92.dp,
                        bottom = navBottom + if (replyingTo != null) 134.dp else 84.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(
                        items = thread.messages,
                        key = { _, item -> item.id },
                        contentType = { _, item -> item.media?.kind?.name ?: "COMMENT_TEXT" }
                    ) { index, msg ->
                        val showDate = index == thread.messages.lastIndex ||
                            msg.dateDayKey != thread.messages[index + 1].dateDayKey
                        val audioForMessage by remember(msg.id) {
                            derivedStateOf {
                                audioPlayback.value
                                    .takeIf { it.activeMessageId == msg.id }
                                    ?: AudioPlaybackUiState()
                            }
                        }
                        Column(modifier = Modifier.fillMaxWidth()) {
                            if (showDate) {
                                DateSeparatorPill(label = msg.dateGroupLabel)
                            }
                            MessageBubbleRow(
                                message = msg,
                                roundedBubbles = roundedBubbles,
                                fontSizeScale = fontSizeScale,
                                isSelectionMode = false,
                                isSelected = false,
                                isHighlighted = false,
                                audioPlayback = audioForMessage,
                                onClick = { replyingTo = msg },
                                onLongClick = { replyingTo = msg },
                                onReplyClick = { },
                                onReactionClick = { emoji, chosen ->
                                    onReact(msg.id, emoji, chosen)
                                },
                                onMediaClick = { }
                            )
                        }
                    }

                    item(key = "comments_load_older", contentType = "load_more") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "טען תגובות קודמות",
                                color = c.ac,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(c.acs)
                                    .clickable(onClick = onLoadOlder)
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // Top header bar
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(c.card)
                    .border(1.dp, c.line, RoundedCornerShape(26.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassCircleButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "חזרה לערוץ",
                    onClick = onBack,
                    glassEnabled = glassEnabled,
                    modifier = Modifier.testTag("comments_back_button")
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    val countLabel = if (thread.messages.isNotEmpty()) {
                        "${thread.messages.size} תגובות"
                    } else {
                        "תגובות"
                    }
                    Text(
                        text = countLabel,
                        color = c.ink,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Text(
                        text = thread.postTitle.ifBlank { channelTitle },
                        color = c.mut,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Bottom comment composer
        if (thread.discussionChatId != 0L && thread.messageThreadId != 0L) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                replyingTo?.let { activeReply ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(c.card)
                            .border(1.dp, c.line, RoundedCornerShape(18.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Reply,
                            contentDescription = null,
                            tint = c.ac,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "תגובה ל-${activeReply.senderName.ifBlank { "משתתף" }}",
                                color = c.ac,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Text(
                                text = activeReply.text.ifBlank { "מדיה" },
                                color = c.mut,
                                fontSize = 12.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        ZixGlassIconButton(
                            icon = Icons.Rounded.Close,
                            contentDescription = "סגור",
                            tint = c.mut,
                            useBackdrop = false,
                            onClick = { replyingTo = null }
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp))
                        .background(c.card)
                        .border(1.dp, c.line, RoundedCornerShape(28.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp, vertical = 8.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (draftText.isEmpty()) {
                            Text("כתוב תגובה...", color = c.mut, style = MaterialTheme.typography.bodyLarge)
                        }
                        BasicTextField(
                            value = draftText,
                            onValueChange = { draftText = it },
                            maxLines = 4,
                            keyboardOptions = KeyboardOptions(
                                imeAction = if (sendByEnter) ImeAction.Send else ImeAction.Default
                            ),
                            keyboardActions = KeyboardActions(
                                onSend = {
                                    if (sendByEnter && draftText.isNotBlank()) {
                                        val txt = draftText
                                        val rid = replyingTo?.id
                                        draftText = ""
                                        replyingTo = null
                                        onSendComment(txt, rid)
                                    }
                                }
                            ),
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = c.ink),
                            cursorBrush = SolidColor(c.ac),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("comment_message_input")
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(if (draftText.isNotBlank()) c.ac else c.acs)
                            .clickable(enabled = draftText.isNotBlank()) {
                                val txt = draftText
                                val rid = replyingTo?.id
                                draftText = ""
                                replyingTo = null
                                onSendComment(txt, rid)
                            }
                            .testTag("comment_send_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowUpward,
                            contentDescription = "שלח תגובה",
                            tint = if (draftText.isNotBlank()) Color.White else c.ac,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }
        }
    }
}
