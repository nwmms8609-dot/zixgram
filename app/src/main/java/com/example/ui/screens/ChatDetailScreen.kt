package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.CancellationSignal
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.media3.datasource.DataSource
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Forward
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LooksOne
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.State
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.prefs.ZixBackgroundScope
import com.example.data.prefs.ZixBackgroundType
import com.example.data.prefs.ZixSendButtonStyle
import com.example.data.tdlib.ActiveChatPresenceUi
import com.example.data.tdlib.ChatAccessStateUi
import com.example.data.features.ZixReminders
import com.example.data.features.zixCheckSpam
import com.example.data.features.zixTomorrowMorningMs
import com.example.data.tdlib.ChatMessageUi
import com.example.data.tdlib.ChatSummary
import com.example.data.tdlib.ContactUi
import com.example.data.tdlib.ForumTopicListItemUi
import com.example.data.tdlib.MediaKind
import com.example.data.tdlib.MediaPreviewUi
import com.example.data.tdlib.MemberRole
import com.example.data.tdlib.MessageActionCapabilities
import com.example.data.tdlib.PendingAttachmentKind
import com.example.data.tdlib.PollOptionUi
import com.example.data.tdlib.QueuedAttachment
import com.example.data.tdlib.ReportPromptUi
import com.example.data.tdlib.SavedGifUi
import com.example.data.tdlib.StickerSetUi
import com.example.data.tdlib.StickerUi
import com.example.data.tdlib.TdMediaRepository
import com.example.data.tdlib.TdMediaSaver
import com.example.data.tdlib.TdMessageFormatter
import com.example.data.translate.MessageTranslationUiState
import com.example.media.AudioPlaybackUiState
import com.example.media.RecordedVoiceResult
import com.example.media.VoiceRecorderHelper
import com.example.ui.components.GlassCircleButton
import com.example.ui.components.ZixGlassButton
import com.example.ui.components.ZixGlassButtonStyle
import com.example.ui.components.ZixGlassIconButton
import com.example.ui.components.ZixGlassMenuItem
import com.example.ui.components.ZixMorphAnchor
import com.example.ui.components.ZixGlassMenuOverlay
import com.example.ui.components.rememberZixBackdropState
import com.example.ui.components.zixBackdropSource
import com.example.ui.components.zixGlass
import com.example.ui.components.ZixGlassRecipe
import com.example.ui.components.zixGlassContainerColor
import com.example.ui.components.ZixAvatar
import com.example.ui.components.ZixAnim
import com.example.ui.components.ZixBackgroundLayer
import com.example.ui.components.zixRipple
import com.example.ui.theme.LocalZixColors
import com.example.ui.theme.ZixChatThemePresets
import com.example.ui.theme.ZixChatWallpaperPresets
import com.example.ui.theme.ZixDangerRed
import com.example.ui.theme.ZixDangerRedLight
import com.example.ui.theme.ZixSuccessGreen
import com.example.ui.theme.ZixSuccessGreenLight
import com.example.ui.theme.chatThemePresetFor
import com.example.ui.theme.zixReadableOnLight
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChatDetailScreen(
    chatSummary: ChatSummary?,
    fallbackTitle: String,
    messages: List<ChatMessageUi>,
    allChats: List<ChatSummary>,
    contacts: List<ContactUi>,
    stickerSets: List<StickerSetUi>,
    savedGifs: List<SavedGifUi>,
    audioPlayback: State<AudioPlaybackUiState>,
    pinnedMessage: ChatMessageUi?,
    chatSearchResults: List<ChatMessageUi>,
    isLoadingMessages: Boolean,
    glassEnabled: Boolean,
    roundedBubbles: Boolean,
    wallpaperId: Int = 0,
    customWallpaperPath: String = "",
    backgroundType: ZixBackgroundType = ZixBackgroundType.NONE,
    backgroundScope: ZixBackgroundScope = ZixBackgroundScope.CHATS_ONLY,
    backgroundVideoPath: String = "",
    liveWallpaperPresetId: Int = 0,
    powerSavingMode: Boolean = false,
    perChatWallpaperPath: String = "",
    animatedBubbleThemes: Boolean = true,
    perChatAccentEnabled: Boolean = true,
    sendButtonStyle: ZixSendButtonStyle = ZixSendButtonStyle.CLASSIC,
    stickerQuickSwitchEnabled: Boolean = true,
    perChatBackgroundEnabled: Boolean = true,
    compactBubbleDensity: Boolean = false,
    chat3dEnabled: Boolean = false,
    animationsEnabled: Boolean = true,
    chatThemeColorIndex: Int? = null,
    activeChatPresence: ActiveChatPresenceUi = ActiveChatPresenceUi(),
    fontSizeScale: Float = 1.0f,
    sendByEnter: Boolean = false,
    streamVideos: Boolean = true,
    streamingDataSourceFactory: DataSource.Factory? = null,
    connectionState: String = "ConnectionStateReady",
    chatAccess: ChatAccessStateUi = ChatAccessStateUi(),
    activeForumTopic: ForumTopicListItemUi? = null,
    onBack: () -> Unit,
    onLoadStickersAndGifs: () -> Unit,
    onSendMessage: (String, Long?, Boolean, Int) -> Unit,
    onSendAttachment: (QueuedAttachment, String, Boolean, Boolean, Int, Long?, Int?) -> Unit,
    onSendVoiceNote: (RecordedVoiceResult, Long?, Boolean, Boolean, Int) -> Unit,
    onSendLocation: (Double, Double, Long?) -> Unit,
    onSendContact: (ContactUi, Long?) -> Unit,
    onSendSticker: (StickerUi, Long?) -> Unit,
    onSendGif: (SavedGifUi, Long?) -> Unit,
    onTogglePlayVoice: (Long, MediaPreviewUi) -> Unit,
    onTogglePreviewAudio: (String) -> Unit,
    onStopPreviewAudio: () -> Unit,
    onCyclePlaybackSpeed: () -> Unit,
    onOpenViewOnce: (Long) -> Unit = {},
    onFinishViewOnce: (Long) -> Unit = {},
    onEditMessage: (Long, String, Boolean) -> Unit,
    onForwardMessages: (Long, LongArray, Boolean) -> Unit,
    onDeleteMessages: (LongArray, Boolean) -> Unit,
    onPinOrUnpinMessage: (Long, Boolean) -> Unit,
    onReact: (Long, String, Boolean) -> Unit,
    onGetMessageProperties: (Long, (MessageActionCapabilities) -> Unit) -> Unit,
    onReportMessages: (ByteArray, LongArray, String, (ReportPromptUi) -> Unit) -> Unit,
    onDownloadFile: (Int) -> Unit,
    onRetrySend: (Long) -> Unit = {},
    onCancelUpload: (Long, Int) -> Unit = { _, _ -> },
    onSaveMedia: (MediaPreviewUi) -> Unit,
    onSearchInsideChat: (String) -> Unit,
    onClearChatSearch: () -> Unit,
    onOpenChatInfo: () -> Unit = {},
    canCall: Boolean = false,
    onStartVoiceCall: () -> Unit = {},
    onOpenForumTopics: () -> Unit = {},
    onOpenComments: (Long) -> Unit = {},
    onJoinChat: () -> Unit = {},
    onToggleMute: (Boolean) -> Unit = {},
    onOpenLinkedChat: (Long) -> Unit = {},
    onSetChatThemeColor: (Int?) -> Unit = {},
    onSetGlobalWallpaper: (Int) -> Unit = {},
    onPickCustomWallpaperUri: (Uri) -> Unit = {},
    onPickPerChatWallpaperUri: (Uri) -> Unit = {},
    onClearPerChatWallpaper: () -> Unit = {},
    translationStates: Map<com.example.data.translate.TranslationStateKey, MessageTranslationUiState> = emptyMap(),
    autoTranslateEnabledForChat: Boolean = false,
    hasPerChatTranslateOverride: Boolean = false,
    onTranslateMessage: (ChatMessageUi) -> Unit = {},
    onToggleTranslationVisibility: (Long, Long) -> Unit = { _, _ -> },
    onAutoTranslateVisible: (List<ChatMessageUi>) -> Unit = {},
    onToggleChatAutoTranslate: (Boolean?) -> Unit = {},
    onSummarizeChat: () -> Unit = {},
    onTranslateChat: () -> Unit = {},
    onVotePoll: (Long, Int, List<PollOptionUi>, Boolean) -> Unit = { _, _, _, _ -> },
    voiceTranscripts: Map<Long, String?> = emptyMap(),
    onTranscribeVoice: (Long, String?, String) -> Unit = { _, _, _ -> },
    onShowMessage: (String) -> Unit,
    onLoadOlder: () -> Unit,
    initialTargetMessageId: Long? = null,
    onLoadMessageContext: (Long, () -> Unit) -> Unit = { _, onReady -> onReady() }
) {
    val c = LocalZixColors.current
    val context = LocalContext.current
    val density = LocalDensity.current
    val clipboard = LocalClipboardManager.current
    val listState = rememberLazyListState()
    // 6.3 3D chat: gentle parallax from the accelerometer, off by default.
    var tiltX by remember { mutableFloatStateOf(0f) }
    var tiltY by remember { mutableFloatStateOf(0f) }
    var reminderForMessage by remember { mutableStateOf<ChatMessageUi?>(null) }
    if (chat3dEnabled) {
        DisposableEffect(Unit) {
            val sensorManager = context.getSystemService(Context.SENSOR_SERVICE)
                as? android.hardware.SensorManager
            val sensor = sensorManager?.getDefaultSensor(android.hardware.Sensor.TYPE_ACCELEROMETER)
            val listener = object : android.hardware.SensorEventListener {
                override fun onSensorChanged(event: android.hardware.SensorEvent?) {
                    val values = event?.values ?: return
                    tiltX = (values[0] / 9.8f).coerceIn(-1f, 1f)
                    tiltY = (values[1] / 9.8f).coerceIn(-1f, 1f)
                }
                override fun onAccuracyChanged(sensor: android.hardware.Sensor?, accuracy: Int) = Unit
            }
            if (sensor != null) {
                sensorManager.registerListener(
                    listener, sensor, android.hardware.SensorManager.SENSOR_DELAY_UI
                )
            }
            onDispose { sensorManager?.unregisterListener(listener) }
        }
    }
    val coroutineScope = rememberCoroutineScope()

    // New-message enter animation: remember the newest message id that
    // was already there when the chat opened. Only messages newer than
    // that baseline animate in (fade + small slide from below); history
    // loading and scrolling never replay it (entered ids are remembered).
    val chatAnimKey = chatSummary?.id ?: fallbackTitle
    var initialMaxMessageId by remember(chatAnimKey) { mutableStateOf<Long?>(null) }
    var enteredMessageIds by remember(chatAnimKey) { mutableStateOf<Set<Long>>(emptySet()) }
    var lastNewestMessageId by remember(chatAnimKey) { mutableStateOf<Long?>(null) }
    LaunchedEffect(chatAnimKey, messages.isEmpty(), isLoadingMessages) {
        if (initialMaxMessageId == null) {
            initialMaxMessageId = when {
                messages.isNotEmpty() -> messages.maxOf { it.id }
                !isLoadingMessages -> Long.MIN_VALUE
                else -> null
            }
        }
    }
    val newestMessage = messages.firstOrNull()
    LaunchedEffect(chatAnimKey, newestMessage?.id) {
        val newest = newestMessage ?: return@LaunchedEffect
        val prevNewestId = lastNewestMessageId
        lastNewestMessageId = newest.id
        // Smooth-scroll to the bottom for a genuinely new message, but
        // only when the user sent it or is already near the bottom --
        // never yank them away while reading history.
        if (prevNewestId != null && newest.id > prevNewestId &&
            (newest.isOutgoing || listState.firstVisibleItemIndex <= 2)
        ) {
            if (animationsEnabled) {
                listState.animateScrollToItem(0)
            } else {
                listState.scrollToItem(0)
            }
        }
    }

    // Draft lives in a state holder the screen itself never reads
    // during composition: only ComposerTextField reads it, so each
    // keystroke recomposes that small field instead of the whole
    // chat screen. The screen reads only the derived blank/not-
    // blank flag (send vs mic), which flips once per draft.
    // TextFieldValue (not String) keeps the cursor/selection put
    // when editing in the middle of a message.
    val draftState = rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue())
    }
    val draftHasText by remember {
        derivedStateOf { draftState.value.text.isNotBlank() }
    }
    var selectedMessageIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var replyingTo by remember { mutableStateOf<ChatMessageUi?>(null) }
    var editingMessage by remember { mutableStateOf<ChatMessageUi?>(null) }
    var highlightedMessageId by remember { mutableStateOf<Long?>(null) }
    var pendingJumpMessageId by remember(initialTargetMessageId) { mutableStateOf(initialTargetMessageId) }

    var actionMenuMessage by remember { mutableStateOf<ChatMessageUi?>(null) }
    var actionMenuCaps by remember { mutableStateOf<MessageActionCapabilities?>(null) }
    var forwardMessageIds by remember { mutableStateOf<LongArray?>(null) }
    var deleteConfirmIds by remember { mutableStateOf<Pair<LongArray, Boolean>?>(null) }
    var reportPrompt by remember { mutableStateOf<ReportPromptUi?>(null) }

    var searchExpanded by remember { mutableStateOf(false) }
    var inChatSearchQuery by remember { mutableStateOf("") }
    var activeSearchIdx by remember { mutableIntStateOf(0) }
    var showChatMenu by remember { mutableStateOf(false) }
    // AI disclosure gate: true = translate, false = summarize,
    // null = no pending action. Chat text leaves the device only
    // after the user confirms the disclosure dialog below.
    var pendingChatAiTranslate by remember { mutableStateOf<Boolean?>(null) }
    var showThemeColorPicker by remember { mutableStateOf(false) }
    var showWallpaperPicker by remember { mutableStateOf(false) }

    // Phase 3 & Design Panel UI state
    var showAttachSheet by remember { mutableStateOf(false) }
    var showContactPicker by remember { mutableStateOf(false) }
    var showEmojiPanel by remember { mutableStateOf(false) }
    var emojiPanelInitialTab by remember { mutableStateOf<Int?>(null) }
    var emojiPanelInitialSetIdx by remember { mutableIntStateOf(0) }
    var showTextSendOptions by remember { mutableStateOf(false) }
    var queuedAttachment by remember { mutableStateOf<QueuedAttachment?>(null) }
    var viewerMessageId by remember { mutableStateOf<Long?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var pendingVideoUri by remember { mutableStateOf<Uri?>(null) }

    // Voice recorder & preview state
    val voiceRecorder = remember { VoiceRecorderHelper(context) }
    var isRecordingVoice by remember { mutableStateOf(false) }
    var isRecordingLocked by remember { mutableStateOf(false) }
    var isRecordingPaused by remember { mutableStateOf(false) }
    var recordingSeconds by remember { mutableIntStateOf(0) }
    var liveWaveformBars by remember { mutableStateOf<List<Int>>(emptyList()) }
    var recordedVoicePreview by remember { mutableStateOf<RecordedVoiceResult?>(null) }
    var voiceViewOnce by remember { mutableStateOf(false) }
    var showVoiceSendOptions by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            voiceRecorder.stopAndDelete()
            recordedVoicePreview?.let { runCatching { File(it.filePath).delete() } }
        }
    }

    LaunchedEffect(isRecordingVoice, isRecordingPaused) {
        if (isRecordingVoice) {
            while (isRecordingVoice) {
                delay(75)
                if (!isRecordingPaused) {
                    voiceRecorder.sampleAmplitude()
                    liveWaveformBars = voiceRecorder.recentSamples(28)
                    recordingSeconds = voiceRecorder.activeElapsedSeconds()
                }
            }
        } else {
            liveWaveformBars = emptyList()
        }
    }

    // Launchers
    val pickGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val prepared = withContext(Dispatchers.IO) {
                    TdMediaRepository.prepareQueuedAttachment(context, uri)
                }
                if (prepared != null) queuedAttachment = prepared
                else onShowMessage("לא ניתן לטעון את המדיה שנבחרה")
            }
        }
    }

    val pickCustomWallpaperLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPickCustomWallpaperUri(uri)
        }
    }

    val pickPerChatWallpaperLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPickPerChatWallpaperUri(uri)
        }
    }

    val pickDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val prepared = withContext(Dispatchers.IO) {
                    val mime = context.contentResolver.getType(uri).orEmpty()
                    val kind = if (mime.startsWith("audio/")) PendingAttachmentKind.AUDIO else PendingAttachmentKind.DOCUMENT
                    TdMediaRepository.prepareQueuedAttachment(context, uri, kind)
                }
                if (prepared != null) queuedAttachment = prepared
                else onShowMessage("לא ניתן לטעון את הקובץ")
            }
        }
    }

    val takePhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        pendingCameraUri = null
        if (success && uri != null) {
            coroutineScope.launch {
                val prepared = withContext(Dispatchers.IO) {
                    TdMediaRepository.prepareQueuedAttachment(context, uri, PendingAttachmentKind.PHOTO)
                }
                if (prepared != null) queuedAttachment = prepared
            }
        }
    }

    val captureVideoNoteLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CaptureVideo()
    ) { success ->
        val uri = pendingVideoUri
        pendingVideoUri = null
        if (success && uri != null) {
            coroutineScope.launch {
                val prepared = withContext(Dispatchers.IO) {
                    TdMediaRepository.prepareQueuedAttachment(context, uri, PendingAttachmentKind.VIDEO_NOTE)
                }
                if (prepared != null) queuedAttachment = prepared
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val file = TdMediaSaver.cameraCaptureFile(context, "zix_cam", "jpg")
            val uri = TdMediaSaver.uriForFile(context, file)
            pendingCameraUri = uri
            takePhotoLauncher.launch(uri)
        } else {
            onShowMessage("נדרשת הרשאת מצלמה לצילום תמונה")
        }
    }

    val videoNotePermissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val ok = perms[Manifest.permission.CAMERA] == true && perms[Manifest.permission.RECORD_AUDIO] == true
        if (ok) {
            val file = TdMediaSaver.cameraCaptureFile(context, "zix_vnote", "mp4")
            val uri = TdMediaSaver.uriForFile(context, file)
            pendingVideoUri = uri
            captureVideoNoteLauncher.launch(uri)
        } else {
            onShowMessage("נדרשות הרשאות מצלמה ומיקרופון להודעת וידאו")
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            fetchAndSendLocation(context, replyingTo?.id, onSendLocation, onShowMessage)
            replyingTo = null
        } else {
            onShowMessage("נדרשת הרשאת מיקום כדי לשלוח מיקום")
        }
    }

    val recordAudioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onShowMessage("המיקרופון מוכן — לחצו ממושכות להקלטה")
        } else {
            onShowMessage("נדרשת הרשאת מיקרופון להקלטת הודעה קולית")
        }
    }

    // Same just-in-time mic permission pattern as voice notes, but a
    // granted permission dials immediately instead of just arming the mic.
    val callPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onStartVoiceCall()
        } else {
            onShowMessage("נדרשת הרשאת מיקרופון לשיחה")
        }
    }

    BackHandler(enabled = viewerMessageId == null) {
        when {
            recordedVoicePreview != null -> {
                onStopPreviewAudio()
                recordedVoicePreview?.let { runCatching { File(it.filePath).delete() } }
                recordedVoicePreview = null
                voiceViewOnce = false
            }
            isRecordingVoice -> {
                isRecordingVoice = false
                isRecordingLocked = false
                isRecordingPaused = false
                voiceRecorder.stopAndDelete()
            }
            showEmojiPanel -> showEmojiPanel = false
            selectedMessageIds.isNotEmpty() -> selectedMessageIds = emptySet()
            searchExpanded -> {
                searchExpanded = false
                inChatSearchQuery = ""
                onClearChatSearch()
            }
            editingMessage != null -> {
                editingMessage = null
                draftState.value = TextFieldValue()
            }
            replyingTo != null -> replyingTo = null
            else -> onBack()
        }
    }

    LaunchedEffect(highlightedMessageId) {
        if (highlightedMessageId != null) {
            delay(1800)
            highlightedMessageId = null
        }
    }

    LaunchedEffect(autoTranslateEnabledForChat, messages) {
        if (autoTranslateEnabledForChat && messages.isNotEmpty()) {
            onAutoTranslateVisible(messages)
        }
    }

    LaunchedEffect(pendingJumpMessageId, messages) {
        val targetId = pendingJumpMessageId ?: return@LaunchedEffect
        val idx = messages.indexOfFirst { it.id == targetId }
        if (idx >= 0) {
            pendingJumpMessageId = null
            highlightedMessageId = targetId
            listState.animateScrollToItem(idx)
        }
    }

    LaunchedEffect(chatSearchResults) {
        activeSearchIdx = 0
        val firstMatch = chatSearchResults.firstOrNull()
        if (firstMatch != null) {
            val idx = messages.indexOfFirst { it.id == firstMatch.id }
            if (idx >= 0) {
                highlightedMessageId = firstMatch.id
                listState.animateScrollToItem(idx)
            } else {
                pendingJumpMessageId = firstMatch.id
                onLoadMessageContext(firstMatch.id) { pendingJumpMessageId = firstMatch.id }
            }
        }
    }

    fun jumpToMessage(messageId: Long) {
        val idx = messages.indexOfFirst { it.id == messageId }
        if (idx >= 0) {
            highlightedMessageId = messageId
            coroutineScope.launch { listState.animateScrollToItem(idx) }
        } else {
            pendingJumpMessageId = messageId
            onLoadMessageContext(messageId) { pendingJumpMessageId = messageId }
        }
    }

    var slowModeRemainingSec by remember(
        chatAccess.chatId,
        chatAccess.slowModeRemainingInitialSec,
        chatAccess.slowModeMeasuredAtMs,
        chatAccess.slowModeDelaySec
    ) {
        mutableIntStateOf(
            if (chatAccess.slowModeDelaySec > 0 &&
                chatAccess.memberRole != MemberRole.CREATOR &&
                chatAccess.memberRole != MemberRole.ADMIN
            ) {
                val elapsed = ((System.currentTimeMillis() - chatAccess.slowModeMeasuredAtMs) / 1000L)
                    .toInt()
                    .coerceAtLeast(0)
                (chatAccess.slowModeRemainingInitialSec - elapsed).coerceAtLeast(0)
            } else {
                0
            }
        )
    }

    LaunchedEffect(
        chatAccess.chatId,
        chatAccess.slowModeMeasuredAtMs,
        chatAccess.slowModeRemainingInitialSec,
        chatAccess.slowModeDelaySec,
        chatAccess.memberRole
    ) {
        if (chatAccess.slowModeDelaySec > 0 &&
            chatAccess.memberRole != MemberRole.CREATOR &&
            chatAccess.memberRole != MemberRole.ADMIN
        ) {
            while (true) {
                val elapsed = ((System.currentTimeMillis() - chatAccess.slowModeMeasuredAtMs) / 1000L)
                    .toInt()
                    .coerceAtLeast(0)
                val rem = (chatAccess.slowModeRemainingInitialSec - elapsed).coerceAtLeast(0)
                slowModeRemainingSec = rem
                if (rem <= 0) break
                delay(1000)
            }
        } else {
            slowModeRemainingSec = 0
        }
    }

    val isSlowModeExempt = chatAccess.isPrivateOrSecret ||
        chatAccess.memberRole == MemberRole.CREATOR ||
        chatAccess.memberRole == MemberRole.ADMIN
    val slowModeBlocked = !isSlowModeExempt && slowModeRemainingSec > 0
    val canReactInChat = chatAccess.isPrivateOrSecret ||
        (chatAccess.isMember && (chatAccess.memberRole == MemberRole.CREATOR ||
            chatAccess.memberRole == MemberRole.ADMIN ||
            chatAccess.effectivePermissions.canReactToMessages))
    val hasSlowModeBanner = !isSlowModeExempt &&
        chatAccess.slowModeDelaySec > 0 &&
        chatAccess.isMember &&
        !(chatAccess.isChannel && !chatAccess.canPostInChannel) &&
        chatAccess.effectivePermissions.hasAnyComposerPermission

    val title = chatSummary?.title ?: fallbackTitle
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val topExtraPadding = (if (pinnedMessage != null && !searchExpanded) 48.dp else 0.dp) +
        (if (searchExpanded) 52.dp else 0.dp)
    val bottomExtraPadding = (if (replyingTo != null || editingMessage != null) 54.dp else 0.dp) +
        (if (hasSlowModeBanner) 36.dp else 0.dp) +
        (if (isRecordingVoice || recordedVoicePreview != null) 16.dp else 0.dp) +
        (if (showEmojiPanel) 260.dp else 0.dp)

    // In light mode the preset accent is darkened to a readable
    // variant: it is the outgoing bubble fill behind white text,
    // the typing/topic label and the send/mic fill, and the bright
    // presets (blue 2.6:1, amber/emerald similar) fail all three.
    // Dark mode and the settings swatches keep the original colour.
    val activeThemePreset = remember(chatThemeColorIndex, perChatAccentEnabled, c.isDark) {
        val preset = chatThemePresetFor(if (perChatAccentEnabled) chatThemeColorIndex else null)
        if (c.isDark) preset else preset.copy(accent = zixReadableOnLight(preset.accent))
    }
    val hasCustomWallpaper = remember(customWallpaperPath) {
        customWallpaperPath.isNotBlank() && File(customWallpaperPath).exists()
    }
    val hasPerChatOverride = remember(perChatWallpaperPath, perChatBackgroundEnabled) {
        perChatBackgroundEnabled && perChatWallpaperPath.isNotBlank() && File(perChatWallpaperPath).exists()
    }

    // Liquid glass: messages are the backdrop source; the floating
    // header, composer, emoji panel and scroll button blur them.
    val chatBackdrop = rememberZixBackdropState()
    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (backgroundScope == ZixBackgroundScope.WHOLE_APP && !hasPerChatOverride) {
                    Modifier
                } else {
                    Modifier.background(c.bg)
                }
            )
            .imePadding()
    ) {
        if (hasPerChatOverride) {
            ZixBackgroundLayer(
                backgroundType = ZixBackgroundType.IMAGE,
                wallpaperPresetId = -1,
                customImagePath = perChatWallpaperPath,
                customVideoPath = "",
                livePresetId = 0,
                powerSavingMode = powerSavingMode,
                showStaticPattern = false
            )
        } else if (backgroundScope == ZixBackgroundScope.CHATS_ONLY) {
            ZixBackgroundLayer(
                backgroundType = backgroundType,
                wallpaperPresetId = wallpaperId,
                customImagePath = customWallpaperPath,
                customVideoPath = backgroundVideoPath,
                livePresetId = liveWallpaperPresetId,
                powerSavingMode = powerSavingMode,
                showStaticPattern = true
            )
        }

        if (messages.isEmpty() && isLoadingMessages) {
            CircularProgressIndicator(
                color = activeThemePreset.accent,
                modifier = Modifier.align(Alignment.Center)
            )
        } else if (messages.isEmpty()) {
            Text(
                text = "אין הודעות בצ’אט זה עדיין",
                color = c.mut,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.align(Alignment.Center)
            )
        } else {
            val currentMessageCount by rememberUpdatedState(messages.size)
            val nearTopOfHistory by remember {
                derivedStateOf {
                    val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                    currentMessageCount >= 15 && lastVisible >= currentMessageCount - 6
                }
            }
            LaunchedEffect(nearTopOfHistory, isLoadingMessages) {
                if (nearTopOfHistory && !isLoadingMessages) {
                    onLoadOlder()
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .zixBackdropSource(chatBackdrop),
                reverseLayout = true,
                contentPadding = PaddingValues(
                    start = 14.dp,
                    end = 14.dp,
                    top = statusTop + 82.dp + topExtraPadding,
                    bottom = navBottom + 86.dp + bottomExtraPadding
                ),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                itemsIndexed(
                    items = messages,
                    key = { _, item -> item.id },
                    contentType = { _, item -> item.media?.kind?.name ?: "TEXT" }
                ) { index, msg ->
                    val prevOlder = messages.getOrNull(index + 1)
                    val nextNewer = if (index > 0) messages[index - 1] else null
                    val showDateHeader = prevOlder == null || msg.dateDayKey != prevOlder.dateDayKey
                    val groupedWithPrev = !showDateHeader &&
                        prevOlder != null &&
                        prevOlder.senderId == msg.senderId &&
                        prevOlder.isOutgoing == msg.isOutgoing &&
                        (msg.dateSec - prevOlder.dateSec) in 0..180
                    val groupedWithNext = nextNewer != null &&
                        nextNewer.dateDayKey == msg.dateDayKey &&
                        nextNewer.senderId == msg.senderId &&
                        nextNewer.isOutgoing == msg.isOutgoing &&
                        (nextNewer.dateSec - msg.dateSec) in 0..180
                    // Only the bubble that's actually playing sees the
                    // 120ms position ticks; derivedStateOf keeps every
                    // other row from even being invalidated.
                    val audioForMessage by remember(msg.id) {
                        derivedStateOf {
                            audioPlayback.value
                                .takeIf { it.activeMessageId == msg.id }
                                ?: AudioPlaybackUiState()
                        }
                    }
                    val isFreshMessage = initialMaxMessageId != null &&
                        msg.id > (initialMaxMessageId ?: Long.MAX_VALUE)
                    val bubbleContent: @Composable () -> Unit = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (chat3dEnabled) {
                                    Modifier.graphicsLayer {
                                        rotationY = tiltX * 4f
                                        rotationX = (tiltY - 0.5f) * 3f
                                        cameraDistance = 18f * density.density
                                        shadowElevation = 6f
                                    }
                                } else {
                                    Modifier
                                }
                            )
                    ) {
                        if (showDateHeader) {
                            DateSeparatorPill(label = msg.dateGroupLabel)
                        }
                        MessageBubbleRow(
                            message = msg,
                            roundedBubbles = roundedBubbles,
                            fontSizeScale = fontSizeScale,
                            isSelectionMode = selectedMessageIds.isNotEmpty(),
                            isSelected = selectedMessageIds.contains(msg.id),
                            isHighlighted = highlightedMessageId == msg.id,
                            audioPlayback = audioForMessage,
                            themePreset = activeThemePreset,
                            groupedWithPrev = groupedWithPrev,
                            groupedWithNext = groupedWithNext,
                            onSwipeReply = {
                                editingMessage = null
                                replyingTo = msg
                            },
                            onClick = {
                                if (selectedMessageIds.isNotEmpty()) {
                                    selectedMessageIds = if (selectedMessageIds.contains(msg.id)) {
                                        selectedMessageIds - msg.id
                                    } else {
                                        selectedMessageIds + msg.id
                                    }
                                }
                            },
                            onLongClick = {
                                if (selectedMessageIds.isNotEmpty()) {
                                    selectedMessageIds = selectedMessageIds + msg.id
                                } else {
                                    onGetMessageProperties(msg.id) { caps ->
                                        actionMenuCaps = caps
                                        actionMenuMessage = msg
                                    }
                                }
                            },
                            onReplyClick = { replyId -> jumpToMessage(replyId) },
                            onReactionClick = { emoji, chosen ->
                                onReact(msg.id, emoji, chosen)
                            },
                            onMediaClick = { media ->
                                when (media.kind) {
                                    MediaKind.PHOTO, MediaKind.VIDEO, MediaKind.ANIMATION, MediaKind.VIDEO_NOTE -> {
                                        viewerMessageId = msg.id
                                    }
                                    MediaKind.VOICE, MediaKind.AUDIO -> {
                                        if (media.isSecretOrViewOnce && media.isDownloaded) {
                                            onOpenViewOnce(msg.id)
                                        }
                                        onTogglePlayVoice(msg.id, media)
                                    }
                                    MediaKind.DOCUMENT -> {
                                        val local = media.localPath
                                        if (media.isDownloaded && !local.isNullOrBlank()) {
                                            TdMediaSaver.openFileExternally(context, local, media.mimeType)
                                        } else if (media.fileId > 0) {
                                            onDownloadFile(media.fileId)
                                        }
                                    }
                                    MediaKind.LOCATION -> {
                                        val geoUri = Uri.parse("geo:${media.latitude},${media.longitude}?q=${media.latitude},${media.longitude}")
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, geoUri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                        }.onFailure { onShowMessage("לא נמצאה אפליקציית מפות") }
                                    }
                                    MediaKind.CONTACT -> {
                                        if (media.contactPhone.isNotBlank()) {
                                            val tel = Uri.parse("tel:${media.contactPhone}")
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_DIAL, tel).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                            }
                                        }
                                    }
                                    MediaKind.STICKER -> Unit
                                }
                            },
                            onCyclePlaybackSpeed = onCyclePlaybackSpeed,
                            onRetrySend = { onRetrySend(msg.id) },
                            onDeleteFailed = { onDeleteMessages(longArrayOf(msg.id), false) },
                            onCancelUpload = { fileId -> onCancelUpload(msg.id, fileId) },
                            canReact = canReactInChat,
                            showCommentsFooter = chatAccess.isChannel &&
                                (chatAccess.linkedChatId != 0L || msg.hasCommentThread) &&
                                !msg.isSending &&
                                !msg.isFailed,
                            onOpenComments = { onOpenComments(msg.id) },
                            translationState = translationStates[
                                com.example.data.translate.TranslationStateKey(msg.chatId, msg.id)
                            ],
                            onToggleTranslation = {
                                onToggleTranslationVisibility(msg.chatId, msg.id)
                            },
                            onVotePoll = { optIdx ->
                                msg.poll?.let { p ->
                                    onVotePoll(msg.id, optIdx, p.options, p.allowsMultipleAnswers)
                                }
                            },
                            animatedBubbleThemes = animatedBubbleThemes,
                            compactDensity = compactBubbleDensity,
                            animationsEnabled = animationsEnabled,
                            voiceTranscript = voiceTranscripts[msg.id],
                            voiceTranscriptRequested = voiceTranscripts.containsKey(msg.id),
                            onTranscribeVoice = {
                                onTranscribeVoice(
                                    msg.id,
                                    msg.media?.localPath,
                                    msg.media?.mimeType.orEmpty()
                                )
                            }
                        )
                        if (!msg.isOutgoing) {
                            val spam = remember(msg.id, msg.text) { zixCheckSpam(msg.text) }
                            if (spam.isSuspicious) {
                                Text(
                                    text = "⚠️ הודעה חשודה: " + spam.reasons.firstOrNull().orEmpty(),
                                    color = ZixDangerRed,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    }
                    if (isFreshMessage) {
                        AnimatedVisibility(
                            visible = enteredMessageIds.contains(msg.id),
                            enter = ZixAnim.messageEnter(animationsEnabled),
                            exit = ExitTransition.None
                        ) { bubbleContent() }
                        LaunchedEffect(msg.id) {
                            if (!enteredMessageIds.contains(msg.id)) {
                                enteredMessageIds = enteredMessageIds + msg.id
                            }
                        }
                    } else {
                        bubbleContent()
                    }
                }
                item(key = "load_older_button", contentType = "load_more") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "טען הודעות קודמות",
                            color = c.ac,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(c.acs)
                                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = zixRipple(c.ink.copy(alpha = 0.10f)), onClick = onLoadOlder)
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Top header bar (Multi-Select OR Chat Header + Search + Pinned Banner)
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (selectedMessageIds.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(c.card)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassCircleButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = "בטל בחירה",
                        onClick = { selectedMessageIds = emptySet() },
                        glassEnabled = glassEnabled,
                        backdrop = chatBackdrop,
                        buttonSize = 34.dp,
                        modifier = Modifier.testTag("multiselect_close_button")
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "${selectedMessageIds.size} נבחרו",
                        color = c.ink,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    if (!chatAccess.hasProtectedContent) {
                        ZixGlassIconButton(
                            icon = Icons.Rounded.ContentCopy,
                            contentDescription = "העתק",
                            tint = c.ink,
                            useBackdrop = true,
                            onClick = {
                                val selectedTexts = messages
                                    .filter { selectedMessageIds.contains(it.id) && it.text.isNotBlank() }
                                    .reversed()
                                    .joinToString("\n\n") { it.text }
                                if (selectedTexts.isNotBlank()) {
                                    clipboard.setText(AnnotatedString(selectedTexts))
                                    onShowMessage("הטקסט הועתק (${selectedMessageIds.size} הודעות)")
                                }
                                selectedMessageIds = emptySet()
                            },
                            modifier = Modifier.testTag("multiselect_copy_button")
                        )
                        ZixGlassIconButton(
                            icon = Icons.AutoMirrored.Rounded.Forward,
                            contentDescription = "העבר",
                            tint = c.ink,
                            useBackdrop = true,
                            onClick = {
                                forwardMessageIds = selectedMessageIds.toLongArray()
                                selectedMessageIds = emptySet()
                            },
                            modifier = Modifier.testTag("multiselect_forward_button")
                        )
                    }
                    ZixGlassIconButton(
                        icon = Icons.Rounded.DeleteOutline,
                        contentDescription = "מחק",
                        tint = ZixDangerRed,
                        useBackdrop = true,
                        onClick = {
                            val ids = selectedMessageIds.toLongArray()
                            val canAll = messages.filter { selectedMessageIds.contains(it.id) }.all { it.isOutgoing }
                            deleteConfirmIds = ids to canAll
                            selectedMessageIds = emptySet()
                        },
                        modifier = Modifier.testTag("multiselect_delete_button")
                    )
                }
            } else {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(12.dp, RoundedCornerShape(22.dp), ambientColor = c.sh, spotColor = c.sh)
                        .zixGlass(
                            shape = RoundedCornerShape(22.dp),
                            tint = zixGlassContainerColor(c.isDark),
                            useBackdrop = true,
                            backdrop = chatBackdrop,
                            sheenAlpha = if (c.isDark) 0.26f else 0.40f,
                            rimAlpha = if (c.isDark) 0.62f else 0.75f,
                            scrimAlpha = 0f,
                            readableLightTint = !c.isDark
                        )
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassCircleButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "חזרה",
                        onClick = onBack,
                        glassEnabled = glassEnabled,
                        backdrop = chatBackdrop,
                        buttonSize = 34.dp,
                        modifier = Modifier.testTag("chat_back_button")
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = zixRipple(c.ink.copy(alpha = 0.10f)), onClick = onOpenChatInfo)
                            .padding(vertical = 2.dp, horizontal = 2.dp)
                            .testTag("chat_header_info_button"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ZixAvatar(
                            title = title,
                            initials = chatSummary?.initials ?: title.take(1).ifBlank { "ז" },
                            avatarPath = chatSummary?.avatarPath,
                            colorIndex = chatSummary?.avatarColorIndex ?: 0,
                            size = 34.dp,
                            fontSizeSp = 14
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                color = c.ink,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val statusLabel = when (connectionState) {
                                "ConnectionStateWaitingForNetwork" -> "ממתין לרשת..."
                                "ConnectionStateConnecting" -> "מתחבר..."
                                "ConnectionStateConnectingToProxy" -> "מתחבר לפרוקסי..."
                                "ConnectionStateUpdating" -> "מעדכן הודעות..."
                                else -> null
                            }
                            val topicLabel = activeForumTopic?.let { "# ${it.name}" }
                            val isShowingPresence = topicLabel == null && statusLabel == null &&
                                activeChatPresence.chatId == (chatSummary?.id ?: 0L) &&
                                activeChatPresence.isPrivateChat

                            if (isShowingPresence && activeChatPresence.isTyping) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    TypingDotsIndicator(color = activeThemePreset.accent)
                                    Text(
                                        text = activeChatPresence.typingLabel.ifBlank { "מקליד..." },
                                        color = activeThemePreset.accent,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            } else if (isShowingPresence && activeChatPresence.isOnline) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(ZixSuccessGreen)
                                    )
                                    Text(
                                        text = "מחובר",
                                        color = if (c.isDark) ZixSuccessGreen else ZixSuccessGreenLight,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                }
                            } else {
                                val fallbackSubtitle = when {
                                    statusLabel != null -> statusLabel
                                    isShowingPresence && activeChatPresence.statusText.isNotBlank() ->
                                        activeChatPresence.statusText
                                    chatAccess.isChannel && chatAccess.memberCount > 0 -> "${chatAccess.memberCount} מנויים"
                                    chatAccess.isChannel -> "ערוץ"
                                    (chatAccess.isSupergroup || chatAccess.isBasicGroup) && chatAccess.memberCount > 0 ->
                                        "${chatAccess.memberCount} חברים"
                                    (chatAccess.isSupergroup || chatAccess.isBasicGroup) -> "קבוצה"
                                    else -> "הקש לפרטי הצ’אט"
                                }
                                Text(
                                    text = topicLabel ?: fallbackSubtitle,
                                    color = if (connectionState == "ConnectionStateWaitingForNetwork" && topicLabel == null) {
                                        if (c.isDark) ZixDangerRed else ZixDangerRedLight
                                    } else if (topicLabel != null) activeThemePreset.accent else c.mut,
                                    fontSize = 12.sp,
                                    fontWeight = if (topicLabel != null) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    if (chatAccess.isForum) {
                        GlassCircleButton(
                            icon = Icons.Rounded.Forum,
                            contentDescription = "נושאי פורום",
                            onClick = onOpenForumTopics,
                            glassEnabled = glassEnabled,
                        backdrop = chatBackdrop,
                            buttonSize = 34.dp,
                        modifier = Modifier.testTag("chat_forum_topics_button")
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    if (canCall) {
                        GlassCircleButton(
                            icon = Icons.Rounded.Call,
                            contentDescription = "שיחת קול",
                            onClick = {
                                val hasPerm = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasPerm) {
                                    onStartVoiceCall()
                                } else {
                                    callPermissionLauncher.launch(
                                        Manifest.permission.RECORD_AUDIO
                                    )
                                }
                            },
                            glassEnabled = glassEnabled,
                        backdrop = chatBackdrop,
                            buttonSize = 34.dp,
                        modifier = Modifier.testTag("chat_call_button")
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    GlassCircleButton(
                        icon = if (searchExpanded) Icons.Rounded.Close else Icons.Rounded.Search,
                        contentDescription = "חיפוש בצ’אט",
                        onClick = {
                            searchExpanded = !searchExpanded
                            if (!searchExpanded) {
                                inChatSearchQuery = ""
                                onClearChatSearch()
                            }
                        },
                        glassEnabled = glassEnabled,
                        backdrop = chatBackdrop,
                        buttonSize = 34.dp,
                        modifier = Modifier.testTag("chat_search_toggle")
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Box {
                        GlassCircleButton(
                            icon = Icons.Rounded.MoreVert,
                            contentDescription = "אפשרויות צ׳אט",
                            onClick = { showChatMenu = true },
                            glassEnabled = glassEnabled,
                        backdrop = chatBackdrop,
                            buttonSize = 34.dp,
                        modifier = Modifier.testTag("chat_header_menu_button")
                        )
                    }
                }
                }

                if (searchExpanded) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .zixGlass(
                                shape = RoundedCornerShape(22.dp),
                                tint = zixGlassContainerColor(c.isDark),
                                useBackdrop = true,
                                backdrop = chatBackdrop,
                                sheenAlpha = if (c.isDark) 0.14f else 0.35f,
                                rimAlpha = if (c.isDark) 0.34f else 0.65f,
                                readableLightTint = !c.isDark
                            )
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            if (inChatSearchQuery.isEmpty()) {
                                Text("חיפוש הודעות בצ’אט...", color = c.mut, fontSize = 14.sp)
                            }
                            BasicTextField(
                                value = inChatSearchQuery,
                                onValueChange = {
                                    inChatSearchQuery = it
                                    onSearchInsideChat(it)
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(onSearch = { onSearchInsideChat(inChatSearchQuery) }),
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = c.ink),
                                cursorBrush = SolidColor(c.ac),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("in_chat_search_input")
                            )
                        }
                        if (inChatSearchQuery.isNotEmpty()) {
                            ZixGlassIconButton(
                                icon = Icons.Rounded.Close,
                                contentDescription = "נקה חיפוש",
                                tint = c.mut,
                                useBackdrop = true,
                                onClick = {
                                    inChatSearchQuery = ""
                                    onClearChatSearch()
                                }
                            )
                        }
                        if (chatSearchResults.isNotEmpty()) {
                            Text(
                                text = "${activeSearchIdx + 1}/${chatSearchResults.size}",
                                color = c.mut,
                                fontSize = 12.sp
                            )
                            ZixGlassIconButton(
                                icon = Icons.Rounded.KeyboardArrowUp,
                                contentDescription = "הקודם",
                                tint = c.ink,
                                useBackdrop = true,
                                onClick = {
                                    activeSearchIdx = (activeSearchIdx + 1) % chatSearchResults.size
                                    jumpToMessage(chatSearchResults[activeSearchIdx].id)
                                }
                            )
                            ZixGlassIconButton(
                                icon = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "הבא",
                                tint = c.ink,
                                useBackdrop = true,
                                onClick = {
                                    activeSearchIdx = (activeSearchIdx - 1 + chatSearchResults.size) % chatSearchResults.size
                                    jumpToMessage(chatSearchResults[activeSearchIdx].id)
                                }
                            )
                        }
                    }
                } else if (pinnedMessage != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(c.card)
                            .border(1.dp, c.line, RoundedCornerShape(18.dp))
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = zixRipple(c.ink.copy(alpha = 0.10f))) { jumpToMessage(pinnedMessage.id) }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                            .testTag("pinned_message_banner"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = null,
                            tint = c.ac,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("הודעה נעוצה", color = c.ac, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = pinnedMessage.text.ifBlank { "מדיה" },
                                color = c.ink,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        ZixGlassIconButton(
                            icon = Icons.Rounded.Close,
                            contentDescription = "בטל נעיצה",
                            tint = c.mut,
                            useBackdrop = true,
                            onClick = { onPinOrUnpinMessage(pinnedMessage.id, true) }
                        )
                    }
                }
            }
        }

        val showScrollToBottom by remember(messages) {
            derivedStateOf { messages.isNotEmpty() && listState.firstVisibleItemIndex > 2 }
        }
        AnimatedVisibility(
            visible = showScrollToBottom,
            enter = ZixAnim.popupEnter(animationsEnabled),
            exit = ZixAnim.popupExit(animationsEnabled),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 16.dp, bottom = 84.dp + bottomExtraPadding)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .shadow(10.dp, CircleShape, ambientColor = c.sh, spotColor = c.sh)
                    .zixGlass(
                        shape = CircleShape,
                        tint = zixGlassContainerColor(c.isDark),
                        useBackdrop = true,
                        backdrop = chatBackdrop
                    )
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = zixRipple(c.ink.copy(alpha = 0.10f))) {
                        coroutineScope.launch {
                            if (animationsEnabled) {
                                listState.animateScrollToItem(0)
                            } else {
                                listState.scrollToItem(0)
                            }
                        }
                    }
                    .testTag("chat_scroll_to_bottom"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "גלילה לסוף הצ׳אט",
                    tint = c.ac
                )
            }
        }

        // Bottom composer + Reply/Edit + Emoji/Stickers/GIFs + Voice recording
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val activeEdit = editingMessage
            val activeReply = replyingTo
            if (activeEdit != null || activeReply != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .zixGlass(
                            shape = RoundedCornerShape(18.dp),
                            tint = zixGlassContainerColor(c.isDark),
                            useBackdrop = true,
                            backdrop = chatBackdrop
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (activeEdit != null) Icons.Rounded.Edit else Icons.AutoMirrored.Rounded.Reply,
                        contentDescription = null,
                        tint = c.ac,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (activeEdit != null) {
                                "עריכת הודעה"
                            } else {
                                "תגובה ל-${activeReply?.senderName.orEmpty().ifBlank { title }}"
                            },
                            color = c.ac,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = (activeEdit?.text ?: activeReply?.text).orEmpty().ifBlank { "מדיה" },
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
                        useBackdrop = true,
                        onClick = {
                            if (activeEdit != null) {
                                editingMessage = null
                                draftState.value = TextFieldValue()
                            } else {
                                replyingTo = null
                            }
                        }
                    )
                }
            }

            val perms = chatAccess.effectivePermissions
            val canComposeText = perms.canSendBasicMessages || editingMessage != null
            val canSendVoice = perms.canSendVoiceNotes
            val canOpenEmojiPanel = perms.canSendBasicMessages || perms.canSendOtherMessages
            val canAttachAny = perms.canSendPhotos ||
                perms.canSendVideos ||
                perms.canSendDocuments ||
                perms.canSendAudios ||
                perms.canSendVideoNotes ||
                perms.canSendBasicMessages

            when {
                chatAccess.memberRole == MemberRole.BANNED -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(c.card)
                            .border(1.dp, ZixDangerRed.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("chat_banned_banner"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Block,
                            contentDescription = null,
                            tint = ZixDangerRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "נחסמת מצ׳אט זה",
                            color = ZixDangerRed,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                !chatAccess.isMember -> {
                    val joinLabel = when {
                        chatAccess.isChannel -> "הצטרף לערוץ"
                        chatAccess.joinByRequest -> "בקש להצטרף לקבוצה"
                        else -> "הצטרף לקבוצה"
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(16.dp))
                            .background(c.ac)
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = zixRipple(Color.White.copy(alpha = 0.16f)), onClick = onJoinChat)
                            .padding(horizontal = 18.dp, vertical = 14.dp)
                            .testTag("chat_join_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = joinLabel,
                            color = Color.White,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                chatAccess.isChannel && !chatAccess.canPostInChannel -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(c.card)
                            .border(1.dp, c.line, RoundedCornerShape(16.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(20.dp))
                                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = zixRipple(c.ink.copy(alpha = 0.10f))) { onToggleMute(!chatAccess.isMuted) }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("channel_mute_toggle"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (chatAccess.isMuted) Icons.Rounded.Notifications else Icons.Rounded.NotificationsOff,
                                contentDescription = if (chatAccess.isMuted) "בטל השתקה" else "השתק",
                                tint = c.ac,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (chatAccess.isMuted) "בטל השתקה" else "השתק",
                                color = c.ac,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (chatAccess.linkedChatId != 0L) {
                            Row(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(c.acs)
                                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = zixRipple(c.ink.copy(alpha = 0.10f))) { onOpenLinkedChat(chatAccess.linkedChatId) }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                                    .testTag("channel_discussion_button"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Forum,
                                    contentDescription = "קבוצת דיון",
                                    tint = c.ac,
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = "לדיון",
                                    color = c.ac,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                !perms.hasAnyComposerPermission -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(c.card)
                            .border(1.dp, c.line, RoundedCornerShape(16.dp))
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("chat_restricted_banner"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = c.mut,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (chatAccess.memberRole == MemberRole.RESTRICTED) {
                                "השליחה חסומה עבורך בקבוצה זו"
                            } else {
                                "רק מנהלים יכולים לשלוח הודעות"
                            },
                            color = c.mut,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                else -> {
                    if (hasSlowModeBanner) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(c.card.copy(alpha = 0.94f))
                                .border(
                                    1.dp,
                                    if (slowModeBlocked) c.ac.copy(alpha = 0.45f) else c.line,
                                    RoundedCornerShape(16.dp)
                                )
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag("slow_mode_banner"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (slowModeBlocked) {
                                    "מצב איטי פעיל — המתן לשליחה הבאה"
                                } else {
                                    "מצב איטי: הודעה אחת כל ${TdMessageFormatter.formatDuration(chatAccess.slowModeDelaySec)}"
                                },
                                color = if (slowModeBlocked) c.ac else c.mut,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                            if (slowModeBlocked) {
                                Text(
                                    text = TdMessageFormatter.formatDuration(slowModeRemainingSec),
                                    color = c.ac,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    val isPrivate = chatSummary?.isPrivateChat == true
                    val currentPreview = recordedVoicePreview
                    if (isRecordingVoice) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(c.card)
                                .border(1.dp, ZixDangerRed.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FiberManualRecord,
                                    contentDescription = "מקליט",
                                    tint = if (isRecordingPaused) c.mut else ZixDangerRed,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = TdMessageFormatter.formatDuration(recordingSeconds),
                                    color = c.ink,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                if (isRecordingPaused) {
                                    Text(
                                        text = "מושהה",
                                        color = ZixDangerRed,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                VoiceAmplitudeBars(
                                    bars = liveWaveformBars,
                                    progressFraction = 1f,
                                    activeColor = if (isRecordingPaused) c.mut else c.ac,
                                    inactiveColor = c.line,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(26.dp)
                                )
                                if (!isRecordingLocked) {
                                    Text(
                                        text = "שמאלה לביטול • למעלה לנעילה",
                                        color = c.mut,
                                        fontSize = 11.5.sp,
                                        maxLines = 1
                                    )
                                }
                            }

                            if (isRecordingLocked) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    ZixGlassIconButton(
                                        icon = Icons.Rounded.DeleteOutline,
                                        contentDescription = "מחק הקלטה",
                                        tint = ZixDangerRed,
                                        useBackdrop = true,
                                        backdrop = chatBackdrop,
                                        onClick = {
                                            isRecordingVoice = false
                                            isRecordingLocked = false
                                            isRecordingPaused = false
                                            voiceRecorder.stopAndDelete()
                                            onShowMessage("ההקלטה בוטלה")
                                        },
                                        modifier = Modifier.testTag("recording_delete_button")
                                    )

                                    ZixGlassIconButton(
                                        icon = if (isRecordingPaused) Icons.Rounded.Mic else Icons.Rounded.Pause,
                                        contentDescription = if (isRecordingPaused) "המשך הקלטה" else "השהה הקלטה",
                                        tint = c.ink,
                                        useBackdrop = true,
                                        backdrop = chatBackdrop,
                                        onClick = {
                                            if (isRecordingPaused) {
                                                if (voiceRecorder.resumeRecording()) isRecordingPaused = false
                                            } else {
                                                if (voiceRecorder.pauseRecording()) isRecordingPaused = true
                                            }
                                        },
                                        modifier = Modifier.testTag("recording_pause_resume_button")
                                    )

                                    ZixGlassIconButton(
                                        icon = Icons.Rounded.Stop,
                                        contentDescription = "עצור לתצוגה מקדימה",
                                        tint = c.ink,
                                        useBackdrop = true,
                                        backdrop = chatBackdrop,
                                        onClick = {
                                            isRecordingVoice = false
                                            isRecordingLocked = false
                                            isRecordingPaused = false
                                            val rec = voiceRecorder.stopAndBuild()
                                            if (rec != null) {
                                                voiceViewOnce = false
                                                recordedVoicePreview = rec
                                            } else {
                                                onShowMessage("ההקלטה קצרה מדי")
                                            }
                                        },
                                        modifier = Modifier.testTag("recording_stop_preview_button")
                                    )

                                    if (isPrivate) {
                                        Box(
                                            modifier = Modifier
                                                .zixGlass(
                                                    shape = RoundedCornerShape(14.dp),
                                                    tint = (if (voiceViewOnce) c.ac else c.acs).copy(alpha = 0.92f),
                                                    useBackdrop = true,
                                                    backdrop = chatBackdrop,
                                                    recipe = ZixGlassRecipe.Button,
                                                    dark = c.isDark
                                                )
                                                .clickable { voiceViewOnce = !voiceViewOnce }
                                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                                .testTag("recording_view_once_toggle")
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.LooksOne,
                                                    contentDescription = "צפייה חד-פעמית",
                                                    tint = if (voiceViewOnce) Color.White else c.ink,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = "חד-פעמי",
                                                    color = if (voiceViewOnce) Color.White else c.ink,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            }
                                        }
                                    }

                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(44.dp)
                                            .zixGlass(
                                                shape = CircleShape,
                                                tint = (if (slowModeBlocked) c.acs else c.ac).copy(alpha = 0.92f),
                                                useBackdrop = true,
                                                backdrop = chatBackdrop,
                                                recipe = ZixGlassRecipe.Button,
                                                dark = c.isDark
                                            )
                                            .combinedClickable(
                                                onClick = {
                                                    if (slowModeBlocked) {
                                                        onShowMessage("מצב איטי פעיל — המתן ${TdMessageFormatter.formatDuration(slowModeRemainingSec)}")
                                                        return@combinedClickable
                                                    }
                                                    isRecordingVoice = false
                                                    isRecordingLocked = false
                                                    isRecordingPaused = false
                                                    val rec = voiceRecorder.stopAndBuild()
                                                    if (rec != null) {
                                                        val rid = replyingTo?.id
                                                        replyingTo = null
                                                        val vo = voiceViewOnce
                                                        voiceViewOnce = false
                                                        onSendVoiceNote(rec, rid, vo, false, 0)
                                                    }
                                                },
                                                onLongClick = {
                                                    isRecordingVoice = false
                                                    isRecordingLocked = false
                                                    isRecordingPaused = false
                                                    val rec = voiceRecorder.stopAndBuild()
                                                    if (rec != null) {
                                                        recordedVoicePreview = rec
                                                        showVoiceSendOptions = true
                                                    }
                                                }
                                            )
                                            .testTag("recording_send_button"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "שלח הקלטה", tint = if (slowModeBlocked) c.mut else Color.White)
                                    }
                                }
                            }
                        }
                    } else if (currentPreview != null) {
                        val previewPlayback = audioPlayback.value
                        val isPreviewActive = previewPlayback.activeMessageId == -999L
                        val isPreviewPlaying = isPreviewActive && previewPlayback.isPlaying
                        val progress = if (isPreviewActive && previewPlayback.durationMs > 0) {
                            (previewPlayback.positionMs.toFloat() / previewPlayback.durationMs.toFloat()).coerceIn(0f, 1f)
                        } else 0f
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(c.card)
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ZixGlassIconButton(
                                icon = Icons.Rounded.DeleteOutline,
                                contentDescription = "מחק תצוגה מקדימה",
                                tint = ZixDangerRed,
                                useBackdrop = true,
                                        backdrop = chatBackdrop,
                                onClick = {
                                    onStopPreviewAudio()
                                    runCatching { File(currentPreview.filePath).delete() }
                                    recordedVoicePreview = null
                                    voiceViewOnce = false
                                },
                                modifier = Modifier.testTag("voice_preview_delete_button")
                            )

                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(38.dp)
                                    .zixGlass(
                                        shape = CircleShape,
                                        tint = c.acs.copy(alpha = 0.92f),
                                        useBackdrop = true,
                                        backdrop = chatBackdrop,
                                        recipe = ZixGlassRecipe.Button,
                                        dark = c.isDark
                                    )
                                    .clickable { onTogglePreviewAudio(currentPreview.filePath) }
                                    .testTag("voice_preview_play_pause_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isPreviewPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isPreviewPlaying) "השהה" else "נגן תצוגה מקדימה",
                                    tint = c.ac
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                VoiceAmplitudeBars(
                                    bars = currentPreview.previewBars,
                                    progressFraction = progress,
                                    activeColor = c.ac,
                                    inactiveColor = c.mut.copy(alpha = 0.35f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(24.dp)
                                )
                                val durStr = if (isPreviewActive) {
                                    "${TdMessageFormatter.formatDuration(previewPlayback.positionMs / 1000)} / ${TdMessageFormatter.formatDuration(currentPreview.durationSec)}"
                                } else {
                                    TdMessageFormatter.formatDuration(currentPreview.durationSec)
                                }
                                Text(text = durStr, color = c.mut, fontSize = 11.sp)
                            }

                            if (isPrivate) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (voiceViewOnce) c.ac else c.acs)
                                        .clickable { voiceViewOnce = !voiceViewOnce }
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                        .testTag("voice_preview_view_once_button")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.LooksOne,
                                            contentDescription = "צפייה חד-פעמית",
                                            tint = if (voiceViewOnce) Color.White else c.ink,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "1x",
                                            color = if (voiceViewOnce) Color.White else c.ink,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(if (slowModeBlocked) c.acs else c.ac)
                                    .combinedClickable(
                                        onClick = {
                                            if (slowModeBlocked) {
                                                onShowMessage("מצב איטי פעיל — המתן ${TdMessageFormatter.formatDuration(slowModeRemainingSec)}")
                                                return@combinedClickable
                                            }
                                            onStopPreviewAudio()
                                            val rid = replyingTo?.id
                                            val vo = voiceViewOnce
                                            replyingTo = null
                                            recordedVoicePreview = null
                                            voiceViewOnce = false
                                            onSendVoiceNote(currentPreview, rid, vo, false, 0)
                                        },
                                        onLongClick = { showVoiceSendOptions = true }
                                    )
                                    .testTag("voice_preview_send_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.ArrowUpward, contentDescription = "שלח הודעה קולית", tint = if (slowModeBlocked) c.mut else Color.White)
                            }
                        }
                    } else {
                        val cancelPx = with(density) { 88.dp.toPx() }
                        val lockPx = with(density) { 64.dp.toPx() }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .shadow(12.dp, RoundedCornerShape(26.dp), ambientColor = c.sh, spotColor = c.sh)
                                .zixGlass(
                                    shape = RoundedCornerShape(26.dp),
                                    tint = zixGlassContainerColor(c.isDark),
                                    useBackdrop = true,
                                    backdrop = chatBackdrop,
                                    sheenAlpha = if (c.isDark) 0.14f else 0.35f,
                                    rimAlpha = if (c.isDark) 0.34f else 0.65f,
                                    readableLightTint = !c.isDark
                                )
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (canOpenEmojiPanel) {
                                ZixGlassIconButton(
                                    icon = if (showEmojiPanel) Icons.Rounded.Keyboard else Icons.Rounded.EmojiEmotions,
                                    contentDescription = "אמוג׳י ומדבקות",
                                    tint = c.mut,
                                    useBackdrop = true,
                                    onClick = {
                                        emojiPanelInitialTab = null
                                        showEmojiPanel = !showEmojiPanel
                                        if (showEmojiPanel) onLoadStickersAndGifs()
                                    },
                                    modifier = Modifier.testTag("composer_emoji_button")
                                )
                            }
                            ComposerTextField(
                                draftState = draftState,
                                enabled = canComposeText,
                                placeholder = when {
                                    activeEdit != null -> "ערוך הודעה..."
                                    !canComposeText -> "הודעות טקסט חסומות"
                                    else -> "הודעה"
                                },
                                sendByEnter = sendByEnter,
                                onSendByEnter = {
                                    val textToSend = draftState.value.text
                                    if (textToSend.isNotBlank()) {
                                        if (activeEdit == null && slowModeBlocked) {
                                            onShowMessage("מצב איטי פעיל — המתן ${TdMessageFormatter.formatDuration(slowModeRemainingSec)}")
                                        } else if (activeEdit != null) {
                                            val isCaption = activeEdit.media != null
                                            draftState.value = TextFieldValue()
                                            editingMessage = null
                                            onEditMessage(activeEdit.id, textToSend, isCaption)
                                        } else {
                                            val replyId = replyingTo?.id
                                            draftState.value = TextFieldValue()
                                            replyingTo = null
                                            onSendMessage(textToSend, replyId, false, 0)
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 4.dp, vertical = 8.dp)
                            )
                            if (canAttachAny) {
                                ZixGlassIconButton(
                                    icon = Icons.Rounded.AttachFile,
                                    contentDescription = "צירוף מדיה או קובץ",
                                    tint = c.mut,
                                    useBackdrop = true,
                                    onClick = { showAttachSheet = true },
                                    modifier = Modifier.testTag("composer_attach_button")
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            val showSendMode = draftHasText || activeEdit != null
                            AnimatedContent(
                                targetState = showSendMode,
                                transitionSpec = {
                                    if (animationsEnabled) {
                                        (fadeIn(tween(160, easing = ZixAnim.Decelerate)) +
                                            scaleIn(tween(160, easing = ZixAnim.Decelerate), initialScale = 0.7f)) togetherWith
                                            (fadeOut(tween(120, easing = ZixAnim.Decelerate)) +
                                                scaleOut(tween(120, easing = ZixAnim.Decelerate), targetScale = 0.7f))
                                    } else {
                                        EnterTransition.None togetherWith ExitTransition.None
                                    }
                                },
                                label = "composerSendMicMorph"
                            ) { isSendMode ->
                                if (isSendMode) {
                                    val sendActive = draftHasText && (activeEdit != null || !slowModeBlocked)
                                    // One-shot spring pop when the send button
                                    // becomes active — no infinite pulse loop.
                                    var sendPopped by remember(sendActive) { mutableStateOf(false) }
                                    LaunchedEffect(sendActive) { if (sendActive) sendPopped = true }
                                    val pulseScale by animateFloatAsState(
                                        targetValue = if (!animationsEnabled || sendPopped) 1f else 0.82f,
                                        animationSpec = if (animationsEnabled) {
                                            spring(
                                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                                stiffness = Spring.StiffnessMedium
                                            )
                                        } else {
                                            tween(0)
                                        },
                                        label = "sendButtonPop"
                                    )
                                    // Small rotate-in as mic morphs to send.
                                    val sendIconRotation = remember {
                                        Animatable(if (animationsEnabled) -30f else 0f)
                                    }
                                    LaunchedEffect(Unit) {
                                        if (animationsEnabled) {
                                            sendIconRotation.animateTo(
                                                0f,
                                                tween(160, easing = ZixAnim.Decelerate)
                                            )
                                        }
                                    }
                                    val sendIcon = when {
                                        activeEdit != null -> Icons.Rounded.Check
                                        sendButtonStyle == ZixSendButtonStyle.ROCKET -> Icons.Rounded.RocketLaunch
                                        sendButtonStyle == ZixSendButtonStyle.WAVE -> Icons.Rounded.Waves
                                        sendButtonStyle == ZixSendButtonStyle.PULSE -> Icons.AutoMirrored.Rounded.Send
                                        else -> Icons.Rounded.ArrowUpward
                                    }
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(44.dp)
                                            .graphicsLayer {
                                                scaleX = pulseScale
                                                scaleY = pulseScale
                                            }
                                            .zixGlass(
                                                shape = CircleShape,
                                                tint = (if (sendActive) activeThemePreset.accent else c.acs)
                                                    .copy(alpha = 0.92f),
                                                useBackdrop = true,
                                                backdrop = chatBackdrop,
                                                recipe = ZixGlassRecipe.Button,
                                                sheenAlpha = 0.35f,
                                                rimAlpha = 0.55f,
                                                dark = c.isDark
                                            )
                                            .combinedClickable(
                                                interactionSource = remember { MutableInteractionSource() }, indication = zixRipple(Color.White.copy(alpha = 0.16f)),
                                                enabled = draftHasText,
                                                onClick = {
                                                    if (activeEdit == null && slowModeBlocked) {
                                                        onShowMessage("מצב איטי פעיל — המתן ${TdMessageFormatter.formatDuration(slowModeRemainingSec)}")
                                                        return@combinedClickable
                                                    }
                                                    val textToSend = draftState.value.text
                                                    if (activeEdit != null) {
                                                        val isCaption = activeEdit.media != null
                                                        draftState.value = TextFieldValue()
                                                        editingMessage = null
                                                        onEditMessage(activeEdit.id, textToSend, isCaption)
                                                    } else {
                                                        val replyId = replyingTo?.id
                                                        draftState.value = TextFieldValue()
                                                        replyingTo = null
                                                        onSendMessage(textToSend, replyId, false, 0)
                                                    }
                                                },
                                                onLongClick = {
                                                    if (activeEdit == null && draftHasText) {
                                                        showTextSendOptions = true
                                                    }
                                                }
                                            )
                                            .testTag("chat_send_button"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (activeEdit == null && slowModeBlocked) {
                                            Text(
                                                text = TdMessageFormatter.formatDuration(slowModeRemainingSec),
                                                color = activeThemePreset.accent,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        } else {
                                            Icon(
                                                imageVector = sendIcon,
                                                contentDescription = if (activeEdit != null) "שמור עריכה" else "שלח",
                                                tint = if (draftHasText) Color.White else activeThemePreset.accent,
                                                modifier = Modifier
                                                    .size(21.dp)
                                                    .graphicsLayer {
                                                        rotationZ = sendIconRotation.value
                                                    }
                                            )
                                        }
                                    }
                                } else if (canSendVoice) {
                                    val micIconRotation = remember {
                                        Animatable(if (animationsEnabled) 30f else 0f)
                                    }
                                    LaunchedEffect(Unit) {
                                        if (animationsEnabled) {
                                            micIconRotation.animateTo(
                                                0f,
                                                tween(160, easing = ZixAnim.Decelerate)
                                            )
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(44.dp)
                                            .zixGlass(
                                                shape = CircleShape,
                                                tint = activeThemePreset.accent.copy(alpha = 0.92f),
                                                useBackdrop = true,
                                                backdrop = chatBackdrop,
                                                recipe = ZixGlassRecipe.Button,
                                                sheenAlpha = 0.35f,
                                                rimAlpha = 0.55f,
                                                dark = c.isDark
                                            )
                                            .pointerInput(slowModeBlocked) {
                                                awaitEachGesture {
                                                    val down = awaitFirstDown(requireUnconsumed = false)
                                                    if (slowModeBlocked) {
                                                        onShowMessage("מצב איטי פעיל — המתן ${TdMessageFormatter.formatDuration(slowModeRemainingSec)}")
                                                        return@awaitEachGesture
                                                    }
                                                    val hasPerm = ContextCompat.checkSelfPermission(
                                                        context,
                                                        Manifest.permission.RECORD_AUDIO
                                                    ) == PackageManager.PERMISSION_GRANTED
                                                    if (!hasPerm) {
                                                        recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                                        return@awaitEachGesture
                                                    }
                                                    val startRes = voiceRecorder.startRecording()
                                                    if (startRes.isFailure) {
                                                        val errMsg = startRes.exceptionOrNull()?.message ?: "לא ניתן להתחיל הקלטה במכשיר זה"
                                                        onShowMessage("שגיאה בהקלטה: $errMsg")
                                                        return@awaitEachGesture
                                                    }
                                                    val recStartMs = System.currentTimeMillis()
                                                    isRecordingLocked = false
                                                    isRecordingPaused = false
                                                    recordingSeconds = 0
                                                    voiceViewOnce = false
                                                    isRecordingVoice = true
                                                    var totalDx = 0f
                                                    var totalDy = 0f
                                                    var cancelled = false
                                                    var locked = false
                                                    while (true) {
                                                        val event = awaitPointerEvent()
                                                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                                        if (!change.pressed) break
                                                        val delta = change.position - change.previousPosition
                                                        totalDx += delta.x
                                                        totalDy += delta.y
                                                        change.consume()
                                                        if (totalDx < -cancelPx) {
                                                            cancelled = true
                                                            break
                                                        }
                                                        if (totalDy < -lockPx) {
                                                            locked = true
                                                            isRecordingLocked = true
                                                            break
                                                        }
                                                    }
                                                    if (cancelled) {
                                                        isRecordingVoice = false
                                                        isRecordingLocked = false
                                                        isRecordingPaused = false
                                                        voiceRecorder.stopAndDelete()
                                                        onShowMessage("ההקלטה בוטלה")
                                                    } else if (!locked) {
                                                        val heldMs = System.currentTimeMillis() - recStartMs
                                                        if (heldMs < 320L && abs(totalDx) < cancelPx * 0.45f && abs(totalDy) < lockPx * 0.45f) {
                                                            isRecordingLocked = true
                                                        } else {
                                                            isRecordingVoice = false
                                                            isRecordingPaused = false
                                                            val rec = voiceRecorder.stopAndBuild()
                                                            if (rec != null) {
                                                                val rid = replyingTo?.id
                                                                replyingTo = null
                                                                onSendVoiceNote(rec, rid, false, false, 0)
                                                            } else {
                                                                onShowMessage("ההקלטה קצרה מדי — החזיקו או הקישו לנעילה")
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                            .testTag("composer_mic_button"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Mic,
                                            contentDescription = "הקלט הודעה קולית",
                                            tint = Color.White,
                                            modifier = Modifier
                                                .size(21.dp)
                                                .graphicsLayer {
                                                    rotationZ = micIconRotation.value
                                                }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (stickerQuickSwitchEnabled && isPrivate && perms.canSendOtherMessages && stickerSets.isNotEmpty() && !showEmojiPanel) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sticker_quick_switch_bar")
                        ) {
                            itemsIndexed(stickerSets.take(8)) { idx, set ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(c.card)
                                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = zixRipple(c.ink.copy(alpha = 0.10f))) {
                                            emojiPanelInitialTab = 1
                                            emojiPanelInitialSetIdx = idx
                                            showEmojiPanel = true
                                            onLoadStickersAndGifs()
                                        }
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = set.title,
                                        color = c.ink,
                                        fontSize = 11.5.sp,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = showEmojiPanel && canOpenEmojiPanel,
                        enter = ZixAnim.sheetEnter(animationsEnabled),
                        exit = ZixAnim.sheetExit(animationsEnabled)
                    ) {
                        EmojiStickerGifPanel(
                            backdrop = chatBackdrop,
                            stickerSets = stickerSets,
                            savedGifs = savedGifs,
                            allowTextEmoji = perms.canSendBasicMessages,
                            allowStickersAndGifs = perms.canSendOtherMessages,
                            initialTab = emojiPanelInitialTab,
                            initialStickerSetIdx = emojiPanelInitialSetIdx,
                            onPickEmoji = { emoji ->
                                val draft = draftState.value
                                val start = draft.selection.min
                                val end = draft.selection.max
                                draftState.value = TextFieldValue(
                                    text = draft.text.replaceRange(start, end, emoji),
                                    selection = TextRange(start + emoji.length)
                                )
                            },
                            onPickSticker = { sticker ->
                                if (slowModeBlocked) {
                                    onShowMessage("מצב איטי פעיל — המתן ${TdMessageFormatter.formatDuration(slowModeRemainingSec)}")
                                } else {
                                    val rid = replyingTo?.id
                                    replyingTo = null
                                    onSendSticker(sticker, rid)
                                }
                            },
                            onPickGif = { gif ->
                                if (slowModeBlocked) {
                                    onShowMessage("מצב איטי פעיל — המתן ${TdMessageFormatter.formatDuration(slowModeRemainingSec)}")
                                } else {
                                    val rid = replyingTo?.id
                                    replyingTo = null
                                    onSendGif(gif, rid)
                                }
                            }
                        )
                    }
                }
            }
        }

        // Full-screen Media Viewer overlay
        viewerMessageId?.let { activeId ->
            val mediaMessages = remember(messages) {
                messages.filter {
                    val k = it.media?.kind
                    !it.isExpiredMedia && (k == MediaKind.PHOTO || k == MediaKind.VIDEO || k == MediaKind.ANIMATION || k == MediaKind.VIDEO_NOTE)
                }.reversed()
            }
            MediaViewerOverlay(
                mediaMessages = mediaMessages,
                initialMessageId = activeId,
                streamVideos = streamVideos,
                streamingDataSourceFactory = streamingDataSourceFactory,
                hasProtectedContent = chatAccess.hasProtectedContent,
                onDismiss = { viewerMessageId = null },
                onRequestDownload = onDownloadFile,
                onSaveMedia = onSaveMedia,
                onOpenViewOnce = onOpenViewOnce,
                onFinishViewOnce = onFinishViewOnce
            )
        }
    }

        // Three-dot menu as an in-window overlay (not a Popup),
        // so Kyant refracts the messages behind it with real
        // glass edges instead of the flat grey Popup panel.
        ZixGlassMenuOverlay(
            expanded = showChatMenu,
            onDismiss = { showChatMenu = false },
            backdrop = chatBackdrop,
            alignment = Alignment.TopStart,
            topPadding = statusTop + 72.dp
        ) {
            ZixGlassMenuItem(
                text = "סכם צ׳אט",
                onClick = {
                    showChatMenu = false
                    pendingChatAiTranslate = false
                },
                modifier = Modifier.testTag("chat_menu_ai_summarize")
            )
            ZixGlassMenuItem(
                text = "תרגם צ׳אט",
                onClick = {
                    showChatMenu = false
                    pendingChatAiTranslate = true
                },
                modifier = Modifier.testTag("chat_menu_ai_translate")
            )
            ZixGlassMenuItem(
                text = if (autoTranslateEnabledForChat) "כבה תרגום אוטומטי בצ׳אט" else "תרגום אוטומטי לצ׳אט זה",
                icon = Icons.Rounded.Translate,
                onClick = {
                    showChatMenu = false
                    onToggleChatAutoTranslate(!autoTranslateEnabledForChat)
                },
                modifier = Modifier.testTag("chat_menu_auto_translate")
            )
            if (hasPerChatTranslateOverride) {
                ZixGlassMenuItem(
                    text = "אפס תרגום צ׳אט לברירת מחדל",
                    tint = c.mut,
                    onClick = {
                        showChatMenu = false
                        onToggleChatAutoTranslate(null)
                    }
                )
            }
            if (perChatAccentEnabled) {
                ZixGlassMenuItem(
                    text = "צבע ערכת נושא לצ׳אט",
                    icon = Icons.Rounded.Palette,
                    onClick = {
                        showChatMenu = false
                        showThemeColorPicker = true
                    },
                    modifier = Modifier.testTag("chat_menu_theme_color")
                )
            }
            if (perChatBackgroundEnabled) {
                ZixGlassMenuItem(
                    text = "רקע אישי לצ׳אט זה",
                    icon = Icons.Rounded.Wallpaper,
                    onClick = {
                        showChatMenu = false
                        pickPerChatWallpaperLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.testTag("chat_menu_per_chat_bg")
                )
                if (hasPerChatOverride) {
                    ZixGlassMenuItem(
                        text = "הסר רקע אישי לצ׳אט",
                        tint = ZixDangerRed,
                        onClick = {
                            showChatMenu = false
                            onClearPerChatWallpaper()
                        }
                    )
                }
            }
            ZixGlassMenuItem(
                text = "טפט צ׳אט",
                icon = Icons.Rounded.Wallpaper,
                onClick = {
                    showChatMenu = false
                    showWallpaperPicker = true
                },
                modifier = Modifier.testTag("chat_menu_wallpaper")
            )
        }

    if (showAttachSheet) {
        AttachMenuBottomSheet(
            permissions = chatAccess.effectivePermissions,
            backdrop = chatBackdrop,
            onDismiss = { showAttachSheet = false },
            onPickGallery = {
                pickGalleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
            },
            onTakePhoto = {
                val hasCam = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                if (hasCam) {
                    val file = TdMediaSaver.cameraCaptureFile(context, "zix_cam", "jpg")
                    val uri = TdMediaSaver.uriForFile(context, file)
                    pendingCameraUri = uri
                    takePhotoLauncher.launch(uri)
                } else {
                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                }
            },
            onRecordVideoNote = {
                val hasCam = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                if (hasCam && hasMic) {
                    val file = TdMediaSaver.cameraCaptureFile(context, "zix_vnote", "mp4")
                    val uri = TdMediaSaver.uriForFile(context, file)
                    pendingVideoUri = uri
                    captureVideoNoteLauncher.launch(uri)
                } else {
                    videoNotePermissionsLauncher.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO))
                }
            },
            onPickFile = { pickDocumentLauncher.launch(arrayOf("*/*")) },
            onSendLocation = {
                val hasLoc = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                if (hasLoc) {
                    fetchAndSendLocation(context, replyingTo?.id, onSendLocation, onShowMessage)
                    replyingTo = null
                } else {
                    locationPermissionLauncher.launch(
                        arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                    )
                }
            },
            onPickContact = { showContactPicker = true }
        )
    }

    queuedAttachment?.let { queued ->
        AttachmentSendDialog(
            attachment = queued,
            isPrivateChat = chatSummary?.isPrivateChat == true,
            onDismiss = { queuedAttachment = null },
            onConfirmSend = { caption, sendAsFile, silent, scheduleSec, viewOnceTimerSec ->
                if (slowModeBlocked) {
                    onShowMessage("מצב איטי פעיל — המתן ${TdMessageFormatter.formatDuration(slowModeRemainingSec)}")
                    return@AttachmentSendDialog
                }
                val rid = replyingTo?.id
                replyingTo = null
                queuedAttachment = null
                onSendAttachment(queued, caption, sendAsFile, silent, scheduleSec, rid, viewOnceTimerSec)
            }
        )
    }

    if (showTextSendOptions) {
        TextSendOptionsDialog(
            onDismiss = { showTextSendOptions = false },
            onSendWithOptions = { silent, scheduleSec ->
                val text = draftState.value.text
                val rid = replyingTo?.id
                showTextSendOptions = false
                draftState.value = TextFieldValue()
                replyingTo = null
                onSendMessage(text, rid, silent, scheduleSec)
            }
        )
    }

    if (showVoiceSendOptions) {
        val pendingVoice = recordedVoicePreview
        if (pendingVoice != null) {
            TextSendOptionsDialog(
                title = "אפשרויות שליחת הקלטה",
                onDismiss = { showVoiceSendOptions = false },
                onSendWithOptions = { silent, scheduleSec ->
                    onStopPreviewAudio()
                    val rid = replyingTo?.id
                    val vo = voiceViewOnce
                    showVoiceSendOptions = false
                    recordedVoicePreview = null
                    voiceViewOnce = false
                    replyingTo = null
                    onSendVoiceNote(pendingVoice, rid, vo, silent, scheduleSec)
                }
            )
        } else {
            showVoiceSendOptions = false
        }
    }

    if (showContactPicker) {
        ContactPickerDialog(
            contacts = contacts,
            onDismiss = { showContactPicker = false },
            onSelectContact = { contact ->
                val rid = replyingTo?.id
                showContactPicker = false
                replyingTo = null
                onSendContact(contact, rid)
            }
        )
    }

    val menuMsg = actionMenuMessage
    val menuCaps = actionMenuCaps
    if (menuMsg != null && menuCaps != null) {
        MessageActionDialog(
            message = menuMsg,
            capabilities = menuCaps,
            hasProtectedContent = chatAccess.hasProtectedContent,
            canReact = canReactInChat,
            translationState = translationStates[
                com.example.data.translate.TranslationStateKey(menuMsg.chatId, menuMsg.id)
            ],
            animationsEnabled = animationsEnabled,
            onDismiss = {
                actionMenuMessage = null
                actionMenuCaps = null
            },
            onReact = { emoji ->
                val alreadyChosen = menuMsg.reactions.any { it.emoji == emoji && it.isChosen }
                onReact(menuMsg.id, emoji, alreadyChosen)
            },
            onReply = {
                editingMessage = null
                replyingTo = menuMsg
            },
            onTranslate = { onTranslateMessage(menuMsg) },
            onToggleHideTranslation = {
                onToggleTranslationVisibility(menuMsg.chatId, menuMsg.id)
            },
            onCopy = {
                clipboard.setText(AnnotatedString(menuMsg.text))
                onShowMessage("הטקסט הועתק")
            },
            onForward = { forwardMessageIds = longArrayOf(menuMsg.id) },
            onEdit = {
                replyingTo = null
                editingMessage = menuMsg
                draftState.value = TextFieldValue(menuMsg.text, TextRange(menuMsg.text.length))
            },
            onPinToggle = { onPinOrUnpinMessage(menuMsg.id, menuMsg.isPinned) },
            onDelete = { deleteConfirmIds = longArrayOf(menuMsg.id) to menuCaps.canDeleteForAll },
            onSelectMultiple = { selectedMessageIds = setOf(menuMsg.id) },
            onShare = {
                TdMediaSaver.shareTextOrMedia(
                    context = context,
                    text = menuMsg.text,
                    localFilePath = menuMsg.media?.localPath,
                    mimeType = menuMsg.media?.mimeType
                )
            },
            onSaveMedia = { menuMsg.media?.let(onSaveMedia) },
            onReminder = { reminderForMessage = menuMsg },
            onReport = {
                onReportMessages(byteArrayOf(), longArrayOf(menuMsg.id), "") { nextPrompt ->
                    reportPrompt = nextPrompt
                }
            }
        )
    }

    reminderForMessage?.let { remMsg ->
        AlertDialog(
            onDismissRequest = { reminderForMessage = null },
            containerColor = c.card,
            title = { Text("⏰ תזכורת מהודעה", color = c.ink, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        remMsg.text.ifBlank { remMsg.caption }.ifBlank { "הודעה" },
                        color = c.mut, fontSize = 13.5.sp, maxLines = 3
                    )
                    listOf(
                        "בעוד שעה" to System.currentTimeMillis() + 3_600_000L,
                        "בעוד 3 שעות" to System.currentTimeMillis() + 3 * 3_600_000L,
                        "מחר ב-09:00" to zixTomorrowMorningMs()
                    ).forEach { (label, atMs) ->
                        ZixGlassButton(
                            text = label,
                            onClick = {
                                ZixReminders.add(
                                    context = context,
                                    chatId = remMsg.chatId,
                                    chatTitle = title,
                                    text = remMsg.text.ifBlank { remMsg.caption }
                                        .ifBlank { "הודעה" },
                                    atMs = atMs
                                )
                                reminderForMessage = null
                                onShowMessage("התזכורת נקבעה: $label")
                            },
                            style = ZixGlassButtonStyle.Accent,
                            useBackdrop = false,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                ZixGlassButton(
                    text = "ביטול",
                    onClick = { reminderForMessage = null },
                    useBackdrop = false
                )
            }
        )
    }

    forwardMessageIds?.let { ids ->
        ForwardChatPickerDialog(
            chats = allChats,
            onDismiss = { forwardMessageIds = null },
            onSelectChat = { targetChat, sendCopy ->
                forwardMessageIds = null
                onForwardMessages(targetChat.id, ids, sendCopy)
            }
        )
    }

    deleteConfirmIds?.let { (ids, canDeleteAll) ->
        DeleteMessagesConfirmDialog(
            count = ids.size,
            canDeleteForAll = canDeleteAll,
            onDismiss = { deleteConfirmIds = null },
            onConfirm = { revoke ->
                deleteConfirmIds = null
                onDeleteMessages(ids, revoke)
            }
        )
    }

    reportPrompt?.let { prompt ->
        ReportMessagesDialog(
            prompt = prompt,
            onDismiss = { reportPrompt = null },
            onSubmitOption = { optionId, note ->
                reportPrompt = null
                onReportMessages(optionId, prompt.messageIds, note) { nextPrompt ->
                    reportPrompt = nextPrompt
                }
            }
        )
    }

    pendingChatAiTranslate?.let { translate ->
        AlertDialog(
            onDismissRequest = { pendingChatAiTranslate = null },
            containerColor = c.card,
            title = {
                Text(
                    if (translate) "תרגום צ׳אט עם AI" else "סיכום צ׳אט עם AI",
                    color = c.ink,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "טקסט ההודעות האחרונות בצ׳אט (בלי תמונות וקבצים) יישלח " +
                        "לספק AI חיצוני לצורך ה" + (if (translate) "תרגום" else "סיכום") + ": " +
                        "קודם ל-Gemini של Google, ואם הוא לא זמין — לספקים חינמיים " +
                        "אחרים (OVH, LLM7, Kilo או Pollinations).\n\n" +
                        "אל תשלח צ׳אט עם מידע רגיש שאינך רוצה שייצא מהמכשיר.",
                    color = c.ink,
                    fontSize = 14.5.sp,
                    lineHeight = 21.sp
                )
            },
            confirmButton = {
                ZixGlassButton(
                    text = "שלח",
                    onClick = {
                        pendingChatAiTranslate = null
                        if (translate) onTranslateChat() else onSummarizeChat()
                    },
                    useBackdrop = false
                )
            },
            dismissButton = {
                ZixGlassButton(
                    text = "ביטול",
                    onClick = { pendingChatAiTranslate = null },
                    useBackdrop = false
                )
            }
        )
    }

    if (showThemeColorPicker) {
        AlertDialog(
            onDismissRequest = { showThemeColorPicker = false },
            containerColor = c.card,
            title = { Text("צבע ערכת נושא לצ׳אט", color = c.ink, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ZixChatThemePresets.forEach { preset ->
                        val selected = (chatThemeColorIndex ?: 0) == preset.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) preset.accent.copy(alpha = 0.14f) else c.acs.copy(alpha = 0.45f))
                                .border(
                                    if (selected) 1.5.dp else 0.7.dp,
                                    if (selected) preset.accent else c.line,
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    onSetChatThemeColor(if (preset.id == 0) null else preset.id)
                                    showThemeColorPicker = false
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(preset.accent)
                            )
                            Text(
                                text = preset.label,
                                color = c.ink,
                                fontSize = 14.5.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
                            if (selected) {
                                Icon(Icons.Rounded.Check, contentDescription = "נבחר", tint = preset.accent)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                ZixGlassButton(
                    text = "סגור",
                    onClick = { showThemeColorPicker = false },
                    useBackdrop = false
                )
            }
        )
    }

    if (showWallpaperPicker) {
        AlertDialog(
            onDismissRequest = { showWallpaperPicker = false },
            containerColor = c.card,
            title = { Text("טפט צ׳אט", color = c.ink, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ZixChatWallpaperPresets.forEach { preset ->
                        val isSelected = !hasCustomWallpaper && wallpaperId == preset.id
                        val cols = if (c.isDark) preset.darkColors else preset.lightColors
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isSelected) c.acs else Color.Transparent)
                                .border(
                                    if (isSelected) 1.5.dp else 0.8.dp,
                                    if (isSelected) c.ac else c.line,
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    onSetGlobalWallpaper(preset.id)
                                    showWallpaperPicker = false
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(cols.firstOrNull() ?: c.card)
                            )
                            Text(
                                text = preset.label,
                                color = c.ink,
                                fontSize = 14.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
                            if (isSelected) {
                                Icon(Icons.Rounded.Check, contentDescription = "נבחר", tint = c.ac)
                            }
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(c.acs)
                            .clickable {
                                showWallpaperPicker = false
                                pickCustomWallpaperLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                            .padding(horizontal = 12.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Wallpaper, contentDescription = null, tint = c.ac)
                        Text(
                            text = "בחר תמונה מהגלריה",
                            color = c.ac,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            },
            confirmButton = {
                ZixGlassButton(
                    text = "סגור",
                    onClick = { showWallpaperPicker = false },
                    useBackdrop = false
                )
            }
        )
    }
}

@Composable
private fun TypingDotsIndicator(color: Color) {
    val transition = rememberInfiniteTransition(label = "typingDots")
    val a0 by transition.animateFloat(
        initialValue = 0.28f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
        label = "dot0"
    )
    val a1 by transition.animateFloat(
        initialValue = 0.28f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(420, delayMillis = 140), RepeatMode.Reverse),
        label = "dot1"
    )
    val a2 by transition.animateFloat(
        initialValue = 0.28f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(420, delayMillis = 280), RepeatMode.Reverse),
        label = "dot2"
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        listOf(a0, a1, a2).forEach { alphaVal ->
            Box(
                modifier = Modifier
                    .size(4.5.dp)
                    .graphicsLayer {
                        alpha = alphaVal
                        translationY = -(alphaVal - 0.5f) * 3f
                    }
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

@SuppressLint("MissingPermission")
private fun fetchAndSendLocation(
    context: Context,
    replyToMessageId: Long?,
    onSendLocation: (Double, Double, Long?) -> Unit,
    onError: (String) -> Unit
) {
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    if (lm == null) {
        onError("שירותי המיקום אינם זמינים")
        return
    }
    val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
    val cached: Location? = providers.firstNotNullOfOrNull { provider ->
        runCatching {
            if (lm.isProviderEnabled(provider)) lm.getLastKnownLocation(provider) else null
        }.getOrNull()
    }
    if (cached != null) {
        onSendLocation(cached.latitude, cached.longitude, replyToMessageId)
        return
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val activeProvider = providers.firstOrNull { p -> runCatching { lm.isProviderEnabled(p) }.getOrDefault(false) }
        if (activeProvider != null) {
            onError("מאתר מיקום...")
            lm.getCurrentLocation(activeProvider, CancellationSignal(), context.mainExecutor) { loc ->
                if (loc != null) onSendLocation(loc.latitude, loc.longitude, replyToMessageId)
                else onError("לא ניתן לקבל את המיקום הנוכחי")
            }
            return
        }
    }
    onError("לא נמצא מיקום זמין — יש להפעיל GPS בהגדרות המכשיר")
}

/**
 * The composer text field, isolated from the chat screen: it is
 * the only composable that reads the draft state, so typing
 * recomposes this field alone. [onSendByEnter] is refreshed via
 * rememberUpdatedState; the parent recreates it whenever the
 * values it captures (edit target, reply target, slow mode)
 * change, because those are read in the parent's composition.
 */
@Composable
private fun ComposerTextField(
    draftState: MutableState<TextFieldValue>,
    enabled: Boolean,
    placeholder: String,
    sendByEnter: Boolean,
    onSendByEnter: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalZixColors.current
    val currentOnSendByEnter by rememberUpdatedState(onSendByEnter)
    Box(
        modifier = modifier,
        contentAlignment = Alignment.CenterStart
    ) {
        if (draftState.value.text.isEmpty()) {
            Text(
                text = placeholder,
                color = c.mut,
                style = MaterialTheme.typography.bodyLarge
            )
        }
        BasicTextField(
            value = draftState.value,
            onValueChange = { if (enabled) draftState.value = it },
            enabled = enabled,
            maxLines = 4,
            keyboardOptions = KeyboardOptions(
                imeAction = if (sendByEnter) ImeAction.Send else ImeAction.Default
            ),
            keyboardActions = KeyboardActions(
                onSend = { if (sendByEnter) currentOnSendByEnter() }
            ),
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = c.ink),
            cursorBrush = SolidColor(c.ac),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("chat_message_input")
        )
    }
}
