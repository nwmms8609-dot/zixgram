package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Forward
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.LooksOne
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ZixImageRequests
import com.example.data.tdlib.ChatMessageUi
import com.example.data.features.zixCheckSpam
import com.example.data.tdlib.ChatSummary
import com.example.data.tdlib.MediaKind
import com.example.data.tdlib.MediaPreviewUi
import com.example.data.tdlib.MessageActionCapabilities
import com.example.data.tdlib.PollUi
import com.example.data.tdlib.ReportPromptUi
import com.example.data.tdlib.TdMessageFormatter
import com.example.data.translate.MessageTranslationUiState
import com.example.data.translate.ZixTranslationManager
import com.example.media.AudioPlaybackUiState
import com.example.ui.components.ZixAnim
import com.example.ui.components.ZixGlassButton
import com.example.ui.components.ZixGlassButtonStyle
import com.example.ui.components.ZixGlassCheckbox
import com.example.ui.components.ZixGlassDialog
import com.example.ui.components.zixGlass
import com.example.ui.components.ZixAvatar
import com.example.ui.components.zixRipple
import com.example.ui.theme.ChatThemePreset
import com.example.ui.theme.LocalZixColors
import com.example.ui.theme.ZixChatThemePresets
import com.example.ui.theme.ZixDangerRed
import com.example.ui.theme.ZixDarkGlassBubble
import com.example.ui.theme.ZixAvatarPalette
import kotlinx.coroutines.launch
import kotlin.math.abs

private val quickReactionEmojis = listOf("👍", "❤️", "🔥", "😂", "😮", "😢", "👏", "🙏")

@Composable
fun DateSeparatorPill(label: String) {
    val c = LocalZixColors.current
    if (label.isBlank()) return
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(
                    if (c.isDark) Color(0xCC1C2733) else Color.White.copy(alpha = 0.84f)
                )
                .padding(horizontal = 13.dp, vertical = 4.dp)
        ) {
            Text(
                text = label,
                color = if (c.isDark) c.ink.copy(alpha = 0.85f) else c.mut,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun MessageBubbleRow(
    message: ChatMessageUi,
    roundedBubbles: Boolean,
    fontSizeScale: Float = 1.0f,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    isHighlighted: Boolean,
    audioPlayback: AudioPlaybackUiState = AudioPlaybackUiState(),
    themePreset: ChatThemePreset = ZixChatThemePresets.first(),
    groupedWithPrev: Boolean = false,
    groupedWithNext: Boolean = false,
    onSwipeReply: () -> Unit = {},
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onReplyClick: (Long) -> Unit,
    onReactionClick: (String, Boolean) -> Unit,
    onMediaClick: (MediaPreviewUi) -> Unit,
    onCyclePlaybackSpeed: () -> Unit = {},
    onRetrySend: () -> Unit = {},
    onDeleteFailed: () -> Unit = {},
    onCancelUpload: (Int) -> Unit = {},
    canReact: Boolean = true,
    showCommentsFooter: Boolean = false,
    onOpenComments: () -> Unit = {},
    translationState: MessageTranslationUiState? = null,
    onToggleTranslation: () -> Unit = {},
    onVotePoll: (Int) -> Unit = {},
    animatedBubbleThemes: Boolean = false,
    compactDensity: Boolean = false,
    animationsEnabled: Boolean = true,
    voiceTranscript: String? = null,
    voiceTranscriptRequested: Boolean = false,
    onTranscribeVoice: () -> Unit = {}
) {
    val c = LocalZixColors.current
    val scope = rememberCoroutineScope()
    var showQuickReactionsBar by remember(message.id) { mutableStateOf(false) }

    val mainRadius = if (roundedBubbles) 16.dp else 10.dp
    val tailRadius = if (!groupedWithNext) {
        if (roundedBubbles) 6.dp else 3.dp
    } else {
        if (roundedBubbles) 12.dp else 9.dp
    }
    val bubbleShape = if (message.isOutgoing) {
        RoundedCornerShape(
            topStart = mainRadius,
            topEnd = if (groupedWithPrev) 12.dp else mainRadius,
            bottomStart = tailRadius,
            bottomEnd = mainRadius
        )
    } else {
        RoundedCornerShape(
            topStart = if (groupedWithPrev) 12.dp else mainRadius,
            topEnd = mainRadius,
            bottomStart = mainRadius,
            bottomEnd = tailRadius
        )
    }

    // No per-message pop animation: a LaunchedEffect + two Animatables
    // on every visible row made fast scrolling stutter.

    // Reply swipe gesture (horizontal translation only, 60fps)
    val swipeOffsetPx = remember(message.id) { Animatable(0f) }

    val rowBg = when {
        isSelected -> themePreset.accent.copy(alpha = 0.16f)
        isHighlighted -> themePreset.accent.copy(alpha = 0.24f)
        else -> Color.Transparent
    }

    val isSticker = message.media?.kind == MediaKind.STICKER
    // Flat Telegram bubble colors: outgoing dark blue (#2B5278 for the
    // default theme), incoming #182533 in dark / white in light.
    // No gradient, no border, no shadow — cheap to draw while scrolling.
    val outgoingColor = if (c.isDark) themePreset.gradientEnd else themePreset.accent
    val incomingColor = if (c.isDark) ZixDarkGlassBubble else Color.White

    Column(modifier = Modifier.fillMaxWidth()) {
        // Telegram-style anchored popup: fast scale + fade in/out.
        AnimatedVisibility(
            visible = showQuickReactionsBar && canReact,
            enter = ZixAnim.popupEnter(animationsEnabled),
            exit = ZixAnim.popupExit(animationsEnabled),
            modifier = Modifier.align(if (message.isOutgoing) Alignment.Start else Alignment.End)
        ) {
            Row(
                modifier = Modifier
                    .padding(bottom = 4.dp, start = 6.dp, end = 6.dp)
                    .zixGlass(
                        shape = RoundedCornerShape(20.dp),
                        tint = if (c.isDark) Color(0xFF1C2733).copy(alpha = 0.78f)
                        else Color.White.copy(alpha = 0.75f),
                        sheenAlpha = if (c.isDark) 0.16f else 0.35f,
                        rimAlpha = if (c.isDark) 0.38f else 0.65f
                    )
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                quickReactionEmojis.take(7).forEach { emoji ->
                    val alreadyChosen = message.reactions.any { it.emoji == emoji && it.isChosen }
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(if (alreadyChosen) themePreset.accent.copy(alpha = 0.22f) else Color.Transparent)
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = zixRipple(c.ink.copy(alpha = 0.10f))) {
                                onReactionClick(emoji, alreadyChosen)
                                showQuickReactionsBar = false
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = emoji, fontSize = 18.sp)
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(rowBg)
        ) {
            // Reading the drag offset in composition recomposed the whole
            // bubble on every pointer frame. Composition only needs to
            // know whether the reply icon exists; its alpha/scale read the
            // offset inside graphicsLayer, which is a draw-phase read.
            val showSwipeReplyIcon by remember(message.id) {
                derivedStateOf { abs(swipeOffsetPx.value) > 3.6f }
            }
            if (showSwipeReplyIcon) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 10.dp)
                        .size(32.dp)
                        .graphicsLayer {
                            // Full size/opacity exactly at the reply
                            // threshold, with a slight overshoot feel.
                            val swipeProgress =
                                (abs(swipeOffsetPx.value) / 74f).coerceIn(0f, 1f)
                            alpha = swipeProgress
                            scaleX = 0.5f + 0.6f * swipeProgress
                            scaleY = 0.5f + 0.6f * swipeProgress
                        }
                        .clip(CircleShape)
                        .background(themePreset.accent.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Reply,
                        contentDescription = "השב",
                        tint = themePreset.accent,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        translationX = swipeOffsetPx.value
                    }
                    .then(
                        if (!isSelectionMode) {
                            Modifier.pointerInput(message.id, animationsEnabled) {
                                var triggered = false
                                var rawOffset = 0f
                                // Follows the finger 1:1 up to the reply
                                // threshold, then rubber-band resistance;
                                // release springs back like Telegram.
                                fun settleSwipe() {
                                    rawOffset = 0f
                                    scope.launch {
                                        if (animationsEnabled) {
                                            swipeOffsetPx.animateTo(
                                                0f,
                                                spring(
                                                    dampingRatio = Spring.DampingRatioLowBouncy,
                                                    stiffness = Spring.StiffnessMedium
                                                )
                                            )
                                        } else {
                                            swipeOffsetPx.snapTo(0f)
                                        }
                                    }
                                }
                                detectHorizontalDragGestures(
                                    onDragStart = {
                                        triggered = false
                                        rawOffset = swipeOffsetPx.value
                                        scope.launch { swipeOffsetPx.stop() }
                                    },
                                    onHorizontalDrag = { change, dragAmount ->
                                        change.consume()
                                        rawOffset += dragAmount
                                        val absRaw = abs(rawOffset)
                                        val effective = if (absRaw <= 74f) {
                                            rawOffset
                                        } else {
                                            val sign = if (rawOffset >= 0f) 1f else -1f
                                            sign * (74f + (absRaw - 74f) * 0.35f)
                                                .coerceAtMost(110f)
                                        }
                                        scope.launch { swipeOffsetPx.snapTo(effective) }
                                        if (!triggered && absRaw >= 74f) {
                                            triggered = true
                                        }
                                    },
                                    onDragEnd = {
                                        if (triggered) onSwipeReply()
                                        settleSwipe()
                                    },
                                    onDragCancel = { settleSwipe() }
                                )
                            }
                        } else Modifier
                    )
                    .combinedClickable(
                        interactionSource = remember { MutableInteractionSource() }, indication = zixRipple(c.ink.copy(alpha = 0.10f)),
                        onClick = {
                            if (showQuickReactionsBar) {
                                showQuickReactionsBar = false
                            } else {
                                onClick()
                            }
                        },
                        onLongClick = onLongClick,
                        onDoubleClick = {
                            if (!isSelectionMode && canReact) {
                                showQuickReactionsBar = !showQuickReactionsBar
                            }
                        }
                    )
                    .padding(
                        horizontal = 2.dp,
                        vertical = when {
                            compactDensity && groupedWithNext -> 0.5.dp
                            compactDensity -> 1.5.dp
                            groupedWithNext -> 1.dp
                            else -> 3.dp
                        }
                    )
                    .testTag("message_row_${message.id}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (message.isOutgoing) Arrangement.Start else Arrangement.End
            ) {
                if (isSelectionMode) {
                    Icon(
                        imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = if (isSelected) "נבחר" else "לא נבחר",
                        tint = if (isSelected) themePreset.accent else c.mut,
                        modifier = Modifier
                            .padding(horizontal = 6.dp)
                            .size(22.dp)
                    )
                }

                val bubbleBgMod = when {
                    isSticker -> Modifier.background(Color.Transparent)
                    message.isOutgoing -> Modifier.zixGlass(
                        shape = bubbleShape,
                        tint = outgoingColor.copy(alpha = 0.92f),
                        sheenAlpha = 0.20f,
                        rimAlpha = 0.40f
                    )
                    else -> Modifier.zixGlass(
                        shape = bubbleShape,
                        tint = incomingColor.copy(alpha = if (c.isDark) 0.88f else 0.82f),
                        sheenAlpha = if (c.isDark) 0.12f else 0.35f,
                        rimAlpha = if (c.isDark) 0.28f else 0.60f
                    )
                }

                Column(
                    modifier = Modifier
                        .widthIn(min = 76.dp, max = 304.dp)
                        .clip(bubbleShape)
                        .then(bubbleBgMod)
                        .padding(
                            horizontal = if (compactDensity) 11.dp else 13.dp,
                            vertical = if (compactDensity) 6.dp else 9.dp
                        )
                ) {
                    if (!message.isOutgoing && !groupedWithPrev && message.senderName.isNotBlank() && !isSticker) {
                        Text(
                            text = message.senderName,
                            color = ZixAvatarPalette[
                                ((message.senderId % ZixAvatarPalette.size) + ZixAvatarPalette.size)
                                    .toInt() % ZixAvatarPalette.size
                            ],
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                    }

            if (!message.forwardedFrom.isNullOrBlank()) {
                Text(
                    text = "הועבר מ-${message.forwardedFrom}",
                    color = if (message.isOutgoing) Color.White.copy(alpha = 0.85f) else c.ac,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
            }

            if (message.replyToMessageId != null && !message.replyPreviewText.isNullOrBlank()) {
                val replyBg = if (message.isOutgoing) Color.White.copy(alpha = 0.16f) else c.acs
                val replyBar = if (message.isOutgoing) Color.White else c.ac
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 5.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(replyBg)
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = zixRipple(c.ink.copy(alpha = 0.10f))) { onReplyClick(message.replyToMessageId) }
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(28.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(replyBar)
                    )
                    Spacer(modifier = Modifier.width(7.dp))
                    Column {
                        Text(
                            text = message.replySenderName.orEmpty().ifBlank { "תגובה" },
                            color = if (message.isOutgoing) Color.White else c.ac,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = message.replyPreviewText,
                            color = if (message.isOutgoing) Color.White.copy(alpha = 0.86f) else c.mut,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (message.isExpiredMedia) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (message.isOutgoing) Color.White.copy(alpha = 0.14f) else c.acs)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        tint = if (message.isOutgoing) Color.White.copy(alpha = 0.85f) else c.mut,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = message.expiredMediaLabel.ifBlank { "מדיה חד-פעמית פגה" },
                        color = if (message.isOutgoing) Color.White.copy(alpha = 0.88f) else c.mut,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            } else {
                message.media?.let { media ->
                    MediaBubbleContent(
                        media = media,
                        messageId = message.id,
                        isOutgoing = message.isOutgoing,
                        audioPlayback = audioPlayback,
                        onClick = { onMediaClick(media) },
                        onCyclePlaybackSpeed = onCyclePlaybackSpeed,
                        onCancelUpload = { onCancelUpload(media.fileId) },
                        voiceTranscript = voiceTranscript,
                        voiceTranscriptRequested = voiceTranscriptRequested,
                        onTranscribeVoice = onTranscribeVoice
                    )
                    if (message.text.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }

                if (message.text.isNotBlank() && !isSticker) {
                    Text(
                        text = message.text,
                        color = if (message.isOutgoing) Color.White else c.ink,
                        fontSize = (15f * fontSizeScale).sp,
                        lineHeight = (20f * fontSizeScale).sp
                    )
                }

                message.poll?.let { poll ->
                    if (message.text.isNotBlank() || message.media != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                    PollBubbleContent(
                        poll = poll,
                        translatedPollQuestion = (translationState as? MessageTranslationUiState.Translated)
                            ?.takeIf { it.showTranslation }
                            ?.translatedPollQuestion
                            .orEmpty(),
                        translatedPollOptions = (translationState as? MessageTranslationUiState.Translated)
                            ?.takeIf { it.showTranslation }
                            ?.translatedPollOptions
                            .orEmpty(),
                        isOutgoing = message.isOutgoing,
                        fontSizeScale = fontSizeScale,
                        onVoteOption = onVotePoll
                    )
                }

                if (translationState != null && !isSticker) {
                    MessageTranslationSection(
                        state = translationState,
                        isPoll = message.poll != null,
                        isOutgoing = message.isOutgoing,
                        fontSizeScale = fontSizeScale,
                        onToggleShow = onToggleTranslation
                    )
                }
            }

            message.linkPreview?.let { lp ->
                Spacer(modifier = Modifier.height(6.dp))
                val lpBg = if (message.isOutgoing) Color.White.copy(alpha = 0.16f) else c.acs.copy(alpha = 0.65f)
                val lpBorder = if (message.isOutgoing) Color.White.copy(alpha = 0.22f) else c.line
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(lpBg)
                        .border(0.7.dp, lpBorder, RoundedCornerShape(14.dp))
                        .padding(9.dp)
                ) {
                    if (lp.siteName.isNotBlank()) {
                        Text(
                            text = lp.siteName,
                            color = if (message.isOutgoing) Color.White else c.ac,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (lp.title.isNotBlank()) {
                        Text(
                            text = lp.title,
                            color = if (message.isOutgoing) Color.White else c.ink,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (lp.description.isNotBlank()) {
                        Text(
                            text = lp.description,
                            color = if (message.isOutgoing) Color.White.copy(alpha = 0.82f) else c.mut,
                            fontSize = 12.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    val context = LocalContext.current
                    val lpThumbReq = remember(lp.thumbnailPath) {
                        val p = lp.thumbnailPath?.takeIf { it.isNotBlank() }
                        if (p != null) {
                            ZixImageRequests.thumbnail(context, p, 480)
                        } else null
                    }
                    if (lpThumbReq != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        AsyncImage(
                            model = lpThumbReq,
                            contentDescription = lp.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(110.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                    }
                }
            }

            if (message.reactions.isNotEmpty()) {
                Spacer(modifier = Modifier.height(5.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    message.reactions.forEach { reaction ->
                        val chipInteraction = remember(reaction.emoji) { MutableInteractionSource() }
                        val pillBg = when {
                            reaction.isChosen && message.isOutgoing -> Color.White.copy(alpha = 0.28f)
                            reaction.isChosen -> c.ac.copy(alpha = 0.22f)
                            message.isOutgoing -> Color.White.copy(alpha = 0.14f)
                            else -> c.acs
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(pillBg)
                                .then(
                                    if (canReact) {
                                        Modifier.clickable(interactionSource = chipInteraction, indication = zixRipple(c.ink.copy(alpha = 0.10f))) { onReactionClick(reaction.emoji, reaction.isChosen) }
                                    } else {
                                        Modifier
                                    }
                                )
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(text = reaction.emoji, fontSize = 13.sp)
                            Text(
                                text = reaction.count.toString(),
                                color = if (message.isOutgoing && !isSticker) Color.White else c.ink,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(3.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (message.isPinned) {
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = "נעוץ",
                        tint = if (message.isOutgoing && !isSticker) Color.White.copy(alpha = 0.8f) else c.mut,
                        modifier = Modifier.size(11.dp)
                    )
                }
                if (message.isEdited) {
                    Text(
                        text = "נערך",
                        color = if (message.isOutgoing && !isSticker) Color.White.copy(alpha = 0.78f) else c.mut,
                        fontSize = 10.5.sp
                    )
                }
                Text(
                    text = message.formattedTime,
                    color = if (message.isOutgoing && !isSticker) Color.White.copy(alpha = 0.78f) else c.mut,
                    fontSize = 11.sp
                )
                if (message.isOutgoing) {
                    when {
                        message.isFailed -> Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = "נכשל",
                            tint = ZixDangerRed,
                            modifier = Modifier.size(13.dp)
                        )
                        message.isSending -> Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = "שולח",
                            tint = Color.White.copy(alpha = 0.8f),
                            modifier = Modifier.size(12.dp)
                        )
                        message.isRead -> Icon(
                            imageVector = Icons.Rounded.DoneAll,
                            contentDescription = "נקרא",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        else -> Icon(
                            imageVector = Icons.Rounded.Done,
                            contentDescription = "נשלח",
                            tint = Color.White.copy(alpha = 0.82f),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            if (message.isFailed) {
                Spacer(modifier = Modifier.height(5.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (message.isOutgoing) Color.Black.copy(alpha = 0.24f) else ZixDangerRed.copy(alpha = 0.12f)
                        )
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = message.sendErrorText ?: "השליחה נכשלה",
                        color = if (message.isOutgoing) Color(0xFFFFD6D6) else ZixDangerRed,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (message.isOutgoing) Color.White.copy(alpha = 0.22f) else c.ac.copy(alpha = 0.15f))
                                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = zixRipple(c.ink.copy(alpha = 0.10f)), onClick = onRetrySend)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                .testTag("failed_retry_button_${message.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "נסה שוב",
                                tint = if (message.isOutgoing) Color.White else c.ac,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "נסה שוב",
                                color = if (message.isOutgoing) Color.White else c.ac,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(ZixDangerRed.copy(alpha = 0.28f))
                                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = zixRipple(c.ink.copy(alpha = 0.10f)), onClick = onDeleteFailed)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                .testTag("failed_delete_button_${message.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "מחק",
                                tint = Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "מחק",
                                color = Color.White,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            if (showCommentsFooter) {
                Spacer(modifier = Modifier.height(6.dp))
                HorizontalDivider(
                    color = if (message.isOutgoing && !isSticker) Color.White.copy(alpha = 0.2f) else c.line,
                    thickness = 0.6.dp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (message.isOutgoing && !isSticker) Color.White.copy(alpha = 0.14f) else c.acs.copy(alpha = 0.7f)
                        )
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = zixRipple(c.ink.copy(alpha = 0.10f)), onClick = onOpenComments)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("message_comments_button_${message.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Forum,
                        contentDescription = "תגובות",
                        tint = if (message.isOutgoing && !isSticker) Color.White else c.ac,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = if (message.commentCount > 0) "${message.commentCount} תגובות" else "השאר תגובה",
                        color = if (message.isOutgoing && !isSticker) Color.White else c.ac,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
                }
            }
        }
    }
}

@Composable
private fun MediaBubbleContent(
    media: MediaPreviewUi,
    messageId: Long,
    isOutgoing: Boolean,
    audioPlayback: AudioPlaybackUiState,
    onClick: () -> Unit,
    onCyclePlaybackSpeed: () -> Unit,
    onCancelUpload: () -> Unit = {},
    voiceTranscript: String? = null,
    voiceTranscriptRequested: Boolean = false,
    onTranscribeVoice: () -> Unit = {}
) {
    val c = LocalZixColors.current
    val fg = if (isOutgoing) Color.White else c.ink
    val subFg = if (isOutgoing) Color.White.copy(alpha = 0.78f) else c.mut

    when (media.kind) {
        MediaKind.PHOTO, MediaKind.VIDEO, MediaKind.ANIMATION -> {
            if (media.isSecretOrViewOnce) {
                val badgeText = if (media.selfDestructTimeSec > 0) {
                    "${media.selfDestructTimeSec} שנ׳"
                } else {
                    "חד-פעמי"
                }
                val titleLabel = when (media.kind) {
                    MediaKind.VIDEO -> "סרטון לצפייה חד-פעמית"
                    else -> "תמונה לצפייה חד-פעמית"
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (isOutgoing) Color.White.copy(alpha = 0.16f) else c.acs
                        )
                        .border(
                            1.dp,
                            if (isOutgoing) Color.White.copy(alpha = 0.28f) else c.ac.copy(alpha = 0.35f),
                            RoundedCornerShape(16.dp)
                        )
                        .clickable(onClick = onClick)
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(if (isOutgoing) Color.White else c.ac),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (media.selfDestructTimeSec > 0) Icons.Rounded.Timer else Icons.Rounded.LooksOne,
                            contentDescription = "צפייה חד-פעמית",
                            tint = if (isOutgoing) c.ac else Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = titleLabel,
                            color = fg,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isOutgoing) "$badgeText • נשלח מוסתר" else "$badgeText • הקש לצפייה",
                            color = subFg,
                            fontSize = 12.sp
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        tint = if (isOutgoing) Color.White.copy(alpha = 0.85f) else c.ac,
                        modifier = Modifier.size(20.dp)
                    )
                }
            } else {
                val context = LocalContext.current
                val imgReq = remember(media.localPath, media.thumbnailPath) {
                    val p = media.localPath?.takeIf { it.isNotBlank() }
                        ?: media.thumbnailPath?.takeIf { it.isNotBlank() }
                    if (p != null) ZixImageRequests.thumbnail(context, p, 560) else null
                }
                val mediaAspect = remember(media.width, media.height) {
                    if (media.width > 0 && media.height > 0) {
                        (media.width.toFloat() / media.height.toFloat()).coerceIn(0.65f, 1.7f)
                    } else {
                        1.25f
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(mediaAspect)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black.copy(alpha = 0.18f))
                        .clickable(onClick = onClick),
                    contentAlignment = Alignment.Center
                ) {
                    if (imgReq != null) {
                        AsyncImage(
                            model = imgReq,
                            contentDescription = "תצוגה מקדימה",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            if (media.isDownloading) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(28.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Rounded.Download, contentDescription = "הורד", tint = Color.White, modifier = Modifier.size(30.dp))
                            }
                            if (media.fileSize > 0) {
                                Text(
                                    text = TdMessageFormatter.formatFileSize(media.fileSize),
                                    color = Color.White,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                    if (media.kind == MediaKind.VIDEO || media.kind == MediaKind.ANIMATION) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.55f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "נגן",
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        if (media.durationSec > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(8.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.Black.copy(alpha = 0.6f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = TdMessageFormatter.formatDuration(media.durationSec),
                                    color = Color.White,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                    if (media.isUploading) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .background(Color.Black.copy(alpha = 0.62f))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "מעלה ${(media.uploadProgress * 100).toInt()}%",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                LinearProgressIndicator(
                                    progress = { media.uploadProgress.coerceIn(0.05f, 1f) },
                                    color = Color.White,
                                    trackColor = Color.White.copy(alpha = 0.3f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(3.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.22f))
                                    .clickable(onClick = onCancelUpload),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "בטל העלאה",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
        MediaKind.STICKER -> {
            val context = LocalContext.current
            val stickerReq = remember(media.localPath, media.thumbnailPath) {
                val p = media.localPath?.takeIf { it.isNotBlank() }
                    ?: media.thumbnailPath?.takeIf { it.isNotBlank() }
                if (p != null && (p.endsWith(".webp", true) || p.endsWith(".png", true))) {
                    ZixImageRequests.thumbnail(context, p, 256)
                } else null
            }
            if (stickerReq != null) {
                AsyncImage(
                    model = stickerReq,
                    contentDescription = "מדבקה ${media.emoji}",
                    modifier = Modifier
                        .size(128.dp)
                        .clickable(onClick = onClick)
                )
            } else {
                Text(text = media.emoji.ifBlank { "🎨" }, fontSize = 54.sp)
            }
        }
        MediaKind.VOICE, MediaKind.AUDIO -> {
            val isThisActive = audioPlayback.activeMessageId == messageId
            val isThisPlaying = isThisActive && audioPlayback.isPlaying
            val progressFraction = if (isThisActive && audioPlayback.durationMs > 0) {
                (audioPlayback.positionMs.toFloat() / audioPlayback.durationMs.toFloat()).coerceIn(0f, 1f)
            } else 0f
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isOutgoing) Color.White.copy(alpha = 0.14f) else c.acs)
                    .clickable(onClick = onClick)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(if (isOutgoing) Color.White else c.ac),
                    contentAlignment = Alignment.Center
                ) {
                    if (media.isUploading) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clickable(onClick = onCancelUpload),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                progress = { media.uploadProgress.coerceIn(0.08f, 1f) },
                                color = if (isOutgoing) c.ac else Color.White,
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "בטל העלאה",
                                tint = if (isOutgoing) c.ac else Color.White,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    } else if (media.isDownloading) {
                        CircularProgressIndicator(
                            color = if (isOutgoing) c.ac else Color.White,
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = when {
                                isThisPlaying -> Icons.Rounded.Pause
                                media.kind == MediaKind.AUDIO -> Icons.Rounded.MusicNote
                                else -> Icons.Rounded.PlayArrow
                            },
                            contentDescription = if (isThisPlaying) "השהה" else "נגן",
                            tint = if (isOutgoing) c.ac else Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    if (media.kind == MediaKind.AUDIO && media.fileName.isNotBlank()) {
                        Text(
                            text = media.fileName,
                            color = fg,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        WaveformBarsPreview(
                            waveform = media.waveform,
                            progressFraction = progressFraction,
                            activeColor = fg,
                            inactiveColor = fg.copy(alpha = 0.4f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(22.dp)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val timeStr = if (isThisActive) {
                            "${TdMessageFormatter.formatDuration(audioPlayback.positionMs / 1000)} / ${TdMessageFormatter.formatDuration(media.durationSec)}"
                        } else {
                            TdMessageFormatter.formatDuration(media.durationSec)
                        }
                        Text(text = timeStr, color = subFg, fontSize = 11.5.sp)
                        if (media.isSecretOrViewOnce) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isOutgoing) Color.White.copy(alpha = 0.24f) else c.ac.copy(alpha = 0.18f))
                                    .padding(horizontal = 6.dp, vertical = 1.dp)
                            ) {
                                Text(text = "1x חד-פעמי", color = fg, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        if (isThisActive) {
                            val speedLabel = when {
                                audioPlayback.speed >= 1.9f -> "2x"
                                audioPlayback.speed >= 1.4f -> "1.5x"
                                else -> "1x"
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isOutgoing) Color.White.copy(alpha = 0.26f) else c.ac.copy(alpha = 0.18f))
                                    .clickable(onClick = onCyclePlaybackSpeed)
                                    .padding(horizontal = 6.dp, vertical = 1.dp)
                            ) {
                                Text(text = speedLabel, color = fg, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
            // 6.2 voice transcription (free Gemini tier).
            if (media.kind == MediaKind.VOICE && !media.isSecretOrViewOnce) {
                if (!voiceTranscriptRequested) {
                    Text(
                        text = "תמלל הודעה קולית",
                        color = fg,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (isOutgoing) Color.White.copy(alpha = 0.22f)
                                else c.ac.copy(alpha = 0.16f)
                            )
                            .clickable(onClick = onTranscribeVoice)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                } else {
                    Text(
                        text = voiceTranscript ?: "מתמלל…",
                        color = fg,
                        fontSize = 13.5.sp,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
        }
        MediaKind.VIDEO_NOTE -> {
            if (media.isSecretOrViewOnce) {
                Box(
                    modifier = Modifier
                        .size(160.dp)
                        .clip(CircleShape)
                        .background(if (isOutgoing) Color.White.copy(alpha = 0.18f) else c.acs)
                        .border(2.dp, if (isOutgoing) Color.White.copy(alpha = 0.4f) else c.ac, CircleShape)
                        .clickable(onClick = onClick),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LooksOne,
                            contentDescription = "הודעת וידאו חד-פעמית",
                            tint = fg,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = if (isOutgoing) "וידאו עגול 1x" else "הקש לצפייה (1x)",
                            color = fg,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = TdMessageFormatter.formatDuration(media.durationSec),
                            color = subFg,
                            fontSize = 11.sp
                        )
                    }
                }
            } else {
                val context = LocalContext.current
                val thumbReq = remember(media.thumbnailPath) {
                    val p = media.thumbnailPath?.takeIf { it.isNotBlank() }
                    if (p != null) ZixImageRequests.thumbnail(context, p, 320) else null
                }
                Box(
                    modifier = Modifier
                        .size(160.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.25f))
                        .clickable(onClick = onClick),
                    contentAlignment = Alignment.Center
                ) {
                    if (thumbReq != null) {
                        AsyncImage(
                            model = thumbReq,
                            contentDescription = "הודעת וידאו",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "נגן",
                        tint = Color.White,
                        modifier = Modifier.size(38.dp)
                    )
                    Text(
                        text = TdMessageFormatter.formatDuration(media.durationSec),
                        color = Color.White,
                        fontSize = 11.sp,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 8.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.Black.copy(alpha = 0.55f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
        MediaKind.DOCUMENT -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isOutgoing) Color.White.copy(alpha = 0.14f) else c.acs)
                    .clickable(onClick = onClick)
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(if (isOutgoing) Color.White else c.ac),
                    contentAlignment = Alignment.Center
                ) {
                    if (media.isDownloading) {
                        CircularProgressIndicator(
                            color = if (isOutgoing) c.ac else Color.White,
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = if (media.isDownloaded) Icons.Rounded.Description else Icons.Rounded.Download,
                            contentDescription = "קובץ",
                            tint = if (isOutgoing) c.ac else Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = media.fileName.ifBlank { "קובץ" },
                        color = fg,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val progressText = when {
                        media.isUploading && media.fileSize > 0 ->
                            "מעלה ${(media.uploadProgress * 100).toInt()}% • ${TdMessageFormatter.formatFileSize(media.uploadedSize)} / ${TdMessageFormatter.formatFileSize(media.fileSize)}"
                        media.isUploading -> "מעלה קובץ (${(media.uploadProgress * 100).toInt()}%)..."
                        media.isDownloading && media.fileSize > 0 ->
                            "${TdMessageFormatter.formatFileSize(media.downloadedSize)} / ${TdMessageFormatter.formatFileSize(media.fileSize)}"
                        media.isDownloaded -> "הקש לפתיחה • ${TdMessageFormatter.formatFileSize(media.fileSize)}"
                        else -> TdMessageFormatter.formatFileSize(media.fileSize)
                    }
                    Text(text = progressText, color = subFg, fontSize = 11.5.sp)
                    if (media.isUploading) {
                        Spacer(modifier = Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { media.uploadProgress.coerceIn(0.04f, 1f) },
                            color = fg,
                            trackColor = fg.copy(alpha = 0.25f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                        )
                    }
                }
                if (media.isUploading) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.22f))
                            .clickable(onClick = onCancelUpload)
                            .testTag("cancel_upload_$messageId"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "בטל העלאה",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
        MediaKind.LOCATION -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isOutgoing) Color.White.copy(alpha = 0.14f) else c.acs)
                    .clickable(onClick = onClick)
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = fg, modifier = Modifier.size(24.dp))
                Column {
                    Text("מיקום משותף", color = fg, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = String.format(java.util.Locale.US, "%.4f, %.4f", media.latitude, media.longitude),
                        color = subFg,
                        fontSize = 12.sp
                    )
                }
            }
        }
        MediaKind.CONTACT -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isOutgoing) Color.White.copy(alpha = 0.14f) else c.acs)
                    .clickable(onClick = onClick)
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Rounded.Person, contentDescription = null, tint = fg, modifier = Modifier.size(24.dp))
                Column {
                    Text(media.contactName, color = fg, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    if (media.contactPhone.isNotBlank()) {
                        Text(media.contactPhone, color = subFg, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun WaveformBarsPreview(
    waveform: ByteArray?,
    progressFraction: Float,
    activeColor: Color,
    inactiveColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val barCount = 24
        val step = size.width / barCount
        val bytes = waveform
        for (i in 0 until barCount) {
            val raw = if (bytes != null && bytes.isNotEmpty()) {
                val b = bytes[(i * bytes.size / barCount).coerceIn(0, bytes.lastIndex)].toInt() and 0xFF
                b / 255f
            } else {
                0.25f + ((i * 37) % 10) / 14f
            }
            val h = (size.height * (0.25f + raw * 0.72f)).coerceAtLeast(4f)
            val x = i * step + step / 2f
            val yTop = (size.height - h) / 2f
            val isPlayed = (i.toFloat() / barCount) < progressFraction
            drawLine(
                color = if (isPlayed) activeColor else inactiveColor,
                start = Offset(x, yTop),
                end = Offset(x, yTop + h),
                strokeWidth = (step * 0.45f).coerceAtLeast(2.5f),
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun PollBubbleContent(
    poll: PollUi,
    translatedPollQuestion: String,
    translatedPollOptions: List<String>,
    isOutgoing: Boolean,
    fontSizeScale: Float,
    onVoteOption: (Int) -> Unit
) {
    val c = LocalZixColors.current
    val fg = if (isOutgoing) Color.White else c.ink
    val subFg = if (isOutgoing) Color.White.copy(alpha = 0.8f) else c.mut
    val hasVotedAny = poll.options.any { it.isChosen }
    val showResults = hasVotedAny || poll.isClosed

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = poll.question,
            color = fg,
            fontSize = (15f * fontSizeScale).sp,
            fontWeight = FontWeight.Bold,
            lineHeight = (20f * fontSizeScale).sp
        )
        if (translatedPollQuestion.isNotBlank()) {
            Text(
                text = translatedPollQuestion,
                color = subFg,
                fontSize = (13.5f * fontSizeScale).sp,
                fontWeight = FontWeight.Medium
            )
        }
        Text(
            text = buildString {
                append(if (poll.isAnonymous) "סקר אנונימי" else "סקר גלוי")
                if (poll.allowsMultipleAnswers) append(" • בחירה מרובה")
                if (poll.isClosed) append(" • סגור")
            },
            color = subFg,
            fontSize = 11.sp
        )
        poll.options.forEachIndexed { idx, opt ->
            val optBg = when {
                opt.isChosen && isOutgoing -> Color.White.copy(alpha = 0.28f)
                opt.isChosen -> c.ac.copy(alpha = 0.18f)
                isOutgoing -> Color.White.copy(alpha = 0.13f)
                else -> c.acs.copy(alpha = 0.65f)
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(optBg)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = zixRipple(c.ink.copy(alpha = 0.10f)), enabled = !poll.isClosed) { onVoteOption(idx) }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (opt.isChosen) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (opt.isChosen) fg else subFg,
                            modifier = Modifier.size(16.dp)
                        )
                        Column {
                            Text(
                                text = opt.text,
                                color = fg,
                                fontSize = (13.5f * fontSizeScale).sp,
                                fontWeight = if (opt.isChosen) FontWeight.Bold else FontWeight.Medium
                            )
                            val trOpt = translatedPollOptions.getOrNull(idx).orEmpty()
                            if (trOpt.isNotBlank()) {
                                Text(
                                    text = trOpt,
                                    color = subFg,
                                    fontSize = (12f * fontSizeScale).sp
                                )
                            }
                        }
                    }
                    if (showResults) {
                        Text(
                            text = "${opt.votePercentage}%",
                            color = fg,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                if (showResults) {
                    LinearProgressIndicator(
                        progress = { (opt.votePercentage / 100f).coerceIn(0.02f, 1f) },
                        color = if (isOutgoing) Color.White else c.ac,
                        trackColor = if (isOutgoing) Color.White.copy(alpha = 0.22f) else c.line,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                    )
                }
            }
        }
        Text(
            text = "${poll.totalVoterCount} הצבעות",
            color = subFg,
            fontSize = 11.sp
        )
    }
}

@Composable
private fun MessageTranslationSection(
    state: MessageTranslationUiState,
    isPoll: Boolean,
    isOutgoing: Boolean,
    fontSizeScale: Float,
    onToggleShow: () -> Unit
) {
    val c = LocalZixColors.current
    val fg = if (isOutgoing) Color.White else c.ink
    val subFg = if (isOutgoing) Color.White.copy(alpha = 0.82f) else c.ac
    val dividerColor = if (isOutgoing) Color.White.copy(alpha = 0.24f) else c.line

    Spacer(modifier = Modifier.height(6.dp))
    HorizontalDivider(color = dividerColor, thickness = 0.7.dp)
    Spacer(modifier = Modifier.height(5.dp))

    when (state) {
        is MessageTranslationUiState.Detecting -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CircularProgressIndicator(
                    color = subFg,
                    modifier = Modifier.size(13.dp),
                    strokeWidth = 1.6.dp
                )
                Text("מזהה שפה...", color = subFg, fontSize = 11.5.sp)
            }
        }
        is MessageTranslationUiState.DownloadingModel -> {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "מוריד מודל תרגום מ-${state.sourceLanguageName} (חד-פעמי)...",
                    color = subFg,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium
                )
                LinearProgressIndicator(
                    color = if (isOutgoing) Color.White else c.ac,
                    trackColor = dividerColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                )
            }
        }
        is MessageTranslationUiState.Translating -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CircularProgressIndicator(
                    color = subFg,
                    modifier = Modifier.size(13.dp),
                    strokeWidth = 1.6.dp
                )
                Text("מתרגם מ-${state.sourceLanguageName}...", color = subFg, fontSize = 11.5.sp)
            }
        }
        is MessageTranslationUiState.AlreadyTargetLanguage -> {
            Text(
                text = "כבר ב${state.targetLanguageName}",
                color = subFg,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium
            )
        }
        is MessageTranslationUiState.Error -> {
            Text(
                text = state.message,
                color = if (isOutgoing) Color(0xFFFFD6D6) else ZixDangerRed,
                fontSize = 11.5.sp
            )
        }
        is MessageTranslationUiState.Translated -> {
            if (!state.showTranslation) {
                Text(
                    text = "הצג תרגום (${state.sourceLanguageName})",
                    color = subFg,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onToggleShow)
                        .padding(vertical = 2.dp)
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (state.isOnDevice) {
                                "תורגם מ-${state.sourceLanguageName} (במכשיר)"
                            } else {
                                "תורגם מ-${state.sourceLanguageName}"
                            },
                            color = subFg,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "הצג מקור / הסתר תרגום",
                            color = subFg,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable(onClick = onToggleShow)
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                    if (state.translatedText.isNotBlank() && (!isPoll || state.translatedText.isNotBlank())) {
                        Text(
                            text = state.translatedText,
                            color = fg,
                            fontSize = (14.5f * fontSizeScale).sp,
                            lineHeight = (19.5f * fontSizeScale).sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MessageActionDialog(
    message: ChatMessageUi,
    capabilities: MessageActionCapabilities,
    hasProtectedContent: Boolean = false,
    canReact: Boolean = true,
    translationState: MessageTranslationUiState? = null,
    animationsEnabled: Boolean = true,
    onDismiss: () -> Unit,
    onReact: (String) -> Unit,
    onReply: () -> Unit,
    onTranslate: () -> Unit = {},
    onToggleHideTranslation: () -> Unit = {},
    onCopy: () -> Unit,
    onForward: () -> Unit,
    onEdit: () -> Unit,
    onPinToggle: () -> Unit,
    onDelete: () -> Unit,
    onSelectMultiple: () -> Unit,
    onShare: () -> Unit,
    onSaveMedia: () -> Unit,
    onReminder: () -> Unit = {},
    onReport: () -> Unit
) {
    val c = LocalZixColors.current
    // Long-press context menu as a liquid-glass bubble: it inflates
    // from the message side on the iOS menu spring, items focus from
    // 1.2x blurred to sharp, and closing shrinks it back before the
    // chosen action runs (so follow-up dialogs never overlap it).
    var closing by remember { mutableStateOf(false) }
    var closeSignal by remember { mutableStateOf(0) }
    var pendingAction by remember { mutableStateOf<() -> Unit>({}) }
    fun close(action: () -> Unit = {}) {
        if (closing) return
        closing = true
        pendingAction = action
        if (!animationsEnabled) {
            action()
            onDismiss()
            return
        }
        closeSignal++
    }
    ZixGlassDialog(
        onDismiss = {
            pendingAction()
            onDismiss()
        },
        closeSignal = closeSignal,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp, vertical = 18.dp)
    ) {
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                if (canReact) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        quickReactionEmojis.forEach { emoji ->
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(c.acs)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = zixRipple(c.ink.copy(alpha = 0.10f))
                                    ) { close { onReact(emoji) } },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = emoji, fontSize = 18.sp)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }
                Column(
                    modifier = Modifier
                        .heightIn(max = 430.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    val spamCheck = remember(message.id, message.text) {
                        zixCheckSpam(message.text)
                    }
                    if (!message.isOutgoing && spamCheck.isSuspicious) {
                        Text(
                            text = "⚠️ הודעה חשודה (ציון ${spamCheck.score}/100):\n" +
                                spamCheck.reasons.joinToString("\n") { "• $it" },
                            color = ZixDangerRed,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                    if (capabilities.canReply) {
                        MsgActionItem(Icons.AutoMirrored.Rounded.Reply, "השב") { close { onReply() } }
                    }
                    MsgActionItem(Icons.Rounded.Notifications, "תזכורת מהודעה") {
                        close { onReminder() }
                    }
                    if (ZixTranslationManager.hasTranslatableContent(message)) {
                        val isTranslatedShown = (translationState as? MessageTranslationUiState.Translated)?.showTranslation == true
                        if (isTranslatedShown) {
                            MsgActionItem(Icons.Rounded.VisibilityOff, "הסתר תרגום") {
                                close { onToggleHideTranslation() }
                            }
                        } else {
                            MsgActionItem(Icons.Rounded.Translate, "תרגם") {
                                close { onTranslate() }
                            }
                        }
                    }
                    if (capabilities.canCopy && !hasProtectedContent && message.text.isNotBlank()) {
                        MsgActionItem(Icons.Rounded.ContentCopy, "העתק טקסט") { close { onCopy() } }
                    }
                    if (capabilities.canForward && !hasProtectedContent) {
                        MsgActionItem(Icons.AutoMirrored.Rounded.Forward, "העבר") { close { onForward() } }
                    }
                    if (capabilities.canEdit) {
                        MsgActionItem(Icons.Rounded.Edit, "ערוך") { close { onEdit() } }
                    }
                    if (capabilities.canPin) {
                        MsgActionItem(
                            Icons.Rounded.PushPin,
                            if (message.isPinned) "בטל נעיצה" else "נעץ הודעה"
                        ) { close { onPinToggle() } }
                    }
                    MsgActionItem(Icons.Rounded.SelectAll, "בחר מרובים") { close { onSelectMultiple() } }
                    if (!hasProtectedContent) {
                        MsgActionItem(Icons.Rounded.Share, "שתף") { close { onShare() } }
                    }
                    if (capabilities.canSaveMedia && !hasProtectedContent) {
                        MsgActionItem(Icons.Rounded.SaveAlt, "שמור מדיה למכשיר") { close { onSaveMedia() } }
                    }
                    if (capabilities.canReport) {
                        MsgActionItem(Icons.Rounded.Flag, "דווח") { close { onReport() } }
                    }
                    if (capabilities.canDeleteForSelf) {
                        MsgActionItem(Icons.Rounded.DeleteOutline, "מחק", tint = ZixDangerRed) {
                            close { onDelete() }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    ZixGlassButton(
                        text = "ביטול",
                        onClick = { close() },
                        useBackdrop = false
                    )
                }
            }
    }
}

@Composable
private fun MsgActionItem(
    icon: ImageVector,
    label: String,
    tint: Color = LocalZixColors.current.ink,
    onClick: () -> Unit
) {
    val c = LocalZixColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = zixRipple(c.ink.copy(alpha = 0.10f)), onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(19.dp))
        Text(text = label, color = tint, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun ForwardChatPickerDialog(
    chats: List<ChatSummary>,
    onDismiss: () -> Unit,
    onSelectChat: (ChatSummary, Boolean) -> Unit
) {
    val c = LocalZixColors.current
    var sendWithoutSenderName by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.card,
        title = { Text("העברה לצ’אט", color = c.ink, fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.heightIn(max = 360.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { sendWithoutSenderName = !sendWithoutSenderName }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ZixGlassCheckbox(
                        checked = sendWithoutSenderName,
                        onCheckedChange = { sendWithoutSenderName = it }
                    )
                    Column {
                        Text("העבר בלי שם השולח", color = c.ink, fontSize = 13.5.sp)
                        Text(
                            "יישלח העתק בלי שם המקור, כמו הודעה ששלחת בעצמך",
                            color = c.mut,
                            fontSize = 11.5.sp
                        )
                    }
                }
                HorizontalDivider(color = c.line, modifier = Modifier.padding(vertical = 4.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(chats, key = { it.id }) { chat ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = zixRipple(c.ink.copy(alpha = 0.10f))) { onSelectChat(chat, sendWithoutSenderName) }
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ZixAvatar(
                                title = chat.title,
                                initials = chat.initials,
                                avatarPath = chat.avatarPath,
                                colorIndex = chat.avatarColorIndex,
                                size = 36.dp,
                                fontSizeSp = 14
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = chat.title,
                                color = c.ink,
                                fontSize = 15.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            ZixGlassButton(
                text = "ביטול",
                onClick = onDismiss,
                useBackdrop = false
            )
        }
    )
}

@Composable
fun DeleteMessagesConfirmDialog(
    count: Int,
    canDeleteForAll: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Boolean) -> Unit
) {
    val c = LocalZixColors.current
    var revoke by remember { mutableStateOf(canDeleteForAll) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.card,
        title = { Text("מחיקת הודעות", color = c.ink, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (count == 1) "למחוק את ההודעה?" else "למחוק $count הודעות נבחרות?",
                    color = c.mut
                )
                if (canDeleteForAll) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { revoke = !revoke }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ZixGlassCheckbox(
                            checked = revoke,
                            onCheckedChange = { revoke = it }
                        )
                        Text("מחק עבור כולם", color = c.ink, fontSize = 14.sp)
                    }
                }
            }
        },
        confirmButton = {
            ZixGlassButton(
                text = "מחק",
                onClick = { onConfirm(revoke) },
                style = ZixGlassButtonStyle.Destructive,
                useBackdrop = false
            )
        },
        dismissButton = {
            ZixGlassButton(
                text = "ביטול",
                onClick = onDismiss,
                useBackdrop = false
            )
        }
    )
}

@Composable
fun ReportMessagesDialog(
    prompt: ReportPromptUi,
    onDismiss: () -> Unit,
    onSubmitOption: (ByteArray, String) -> Unit
) {
    val c = LocalZixColors.current
    var extraNote by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.card,
        title = { Text(prompt.title, color = c.ink, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                prompt.options.forEach { opt ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(c.acs)
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = zixRipple(c.ink.copy(alpha = 0.10f))) { onSubmitOption(opt.id, extraNote) }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(text = opt.text, color = c.ink, fontSize = 14.sp)
                    }
                }
                OutlinedTextField(
                    value = extraNote,
                    onValueChange = { extraNote = it },
                    label = { Text("פירוט נוסף (רשות)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            ZixGlassButton(
                text = "סגור",
                onClick = onDismiss,
                useBackdrop = false
            )
        }
    )
}
