package com.example.ui.screens

import android.app.Activity
import android.content.pm.ActivityInfo
import android.net.Uri
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import coil.compose.AsyncImage
import com.example.data.tdlib.ChatMessageUi
import com.example.data.tdlib.MediaKind
import com.example.data.tdlib.MediaPreviewUi
import com.example.data.tdlib.TdMediaSaver
import com.example.data.tdlib.TdMessageFormatter
import com.example.media.TdLibStreamingDataSource
import com.example.ui.components.ZixGlassButton
import com.example.ui.components.ZixGlassButtonStyle
import com.example.ui.components.ZixGlassIconButton
import kotlinx.coroutines.delay
import java.io.File

@OptIn(ExperimentalFoundationApi::class, UnstableApi::class)
@Composable
fun MediaViewerOverlay(
    mediaMessages: List<ChatMessageUi>,
    initialMessageId: Long,
    streamVideos: Boolean = true,
    hasProtectedContent: Boolean = false,
    streamingDataSourceFactory: DataSource.Factory? = null,
    onDismiss: () -> Unit,
    onRequestDownload: (Int) -> Unit,
    onSaveMedia: (MediaPreviewUi) -> Unit,
    onOpenViewOnce: (Long) -> Unit = {},
    onFinishViewOnce: (Long) -> Unit = {}
) {
    val activeInitialMsg = mediaMessages.firstOrNull { it.id == initialMessageId }
    val isInitialViewOnce = activeInitialMsg?.media?.isSecretOrViewOnce == true

    val handleClose: () -> Unit = {
        if (isInitialViewOnce && activeInitialMsg != null) {
            onFinishViewOnce(activeInitialMsg.id)
        }
        onDismiss()
    }


    LaunchedEffect(mediaMessages.isEmpty()) {
        if (mediaMessages.isEmpty()) {
            onDismiss()
        }
    }
    if (mediaMessages.isEmpty()) {
        return
    }

    val context = LocalContext.current
    val effectiveMessages = remember(mediaMessages, initialMessageId, isInitialViewOnce) {
        if (isInitialViewOnce && activeInitialMsg != null) listOf(activeInitialMsg) else mediaMessages
    }
    val initialIndex = effectiveMessages.indexOfFirst { it.id == initialMessageId }.coerceAtLeast(0)
    val pagerState = rememberPagerState(initialPage = initialIndex) { effectiveMessages.size }
    val currentMessage = effectiveMessages.getOrNull(pagerState.currentPage)
    val currentMedia = currentMessage?.media
    val isViewOnce = currentMedia?.isSecretOrViewOnce == true

    var countdownSec by remember(currentMessage?.id, currentMedia?.selfDestructTimeSec) {
        mutableIntStateOf(currentMedia?.selfDestructTimeSec ?: 0)
    }

    // 6.3 real fullscreen video: rotate, hide system bars + app UI,
    // floating exit button, back exits fullscreen first.
    var isFullscreen by rememberSaveable { mutableStateOf(false) }
    val activity = context as? Activity
    val isVideoCurrent = currentMedia?.kind == MediaKind.VIDEO ||
        currentMedia?.kind == MediaKind.ANIMATION ||
        currentMedia?.kind == MediaKind.VIDEO_NOTE
    fun applyFullscreen(enabled: Boolean) {
        val act = activity ?: return
        val window = act.window
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        if (enabled) {
            val portraitVideo = (currentMedia?.height ?: 0) > (currentMedia?.width ?: 0) &&
                (currentMedia?.width ?: 0) > 0
            act.requestedOrientation = if (portraitVideo) {
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
            } else {
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            }
            controller.hide(WindowInsetsCompat.Type.systemBars())
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        } else {
            act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }
    LaunchedEffect(isFullscreen) { applyFullscreen(isFullscreen) }
    BackHandler {
        if (isFullscreen) isFullscreen = false else handleClose()
    }
    DisposableEffect(Unit) {
        onDispose {
            // Always restore orientation/system bars when leaving viewer.
            val act = activity
            if (act != null) {
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                val window = act.window
                WindowCompat.getInsetsController(window, window.decorView)
                    .show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    LaunchedEffect(pagerState.currentPage, currentMedia?.fileId, currentMedia?.isDownloaded, streamVideos) {
        if (currentMedia != null && !currentMedia.isDownloaded && currentMedia.fileId > 0) {
            val isVideoKind = currentMedia.kind == MediaKind.VIDEO ||
                currentMedia.kind == MediaKind.ANIMATION ||
                currentMedia.kind == MediaKind.VIDEO_NOTE
            val canStreamVideo = isVideoKind && streamVideos && streamingDataSourceFactory != null && !isViewOnce
            if (!canStreamVideo) {
                onRequestDownload(currentMedia.fileId)
            }
        }
    }

    LaunchedEffect(currentMessage?.id, isViewOnce, currentMedia?.isDownloaded) {
        if (currentMessage != null && isViewOnce && currentMedia?.isDownloaded == true) {
            onOpenViewOnce(currentMessage.id)
            val timer = currentMedia.selfDestructTimeSec
            if (timer > 0 && !currentMessage.isOutgoing) {
                countdownSec = timer
                while (countdownSec > 0) {
                    delay(1000)
                    countdownSec -= 1
                }
                onFinishViewOnce(currentMessage.id)
                onDismiss()
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = !isViewOnce,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val msg = effectiveMessages[page]
            val media = msg.media
            val localFile = media?.localPath?.takeIf { it.isNotBlank() }
            val isCurrentPage = pagerState.currentPage == page

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                when (media?.kind) {
                    MediaKind.PHOTO -> {
                        val pathToShow = localFile ?: if (!isViewOnce) media.thumbnailPath?.takeIf { it.isNotBlank() } else null
                        if (pathToShow != null) {
                            ZoomablePhoto(path = pathToShow, contentDescription = msg.caption.ifBlank { "תמונה" })
                        } else {
                            DownloadProgressPlaceholder(media)
                        }
                    }
                    MediaKind.VIDEO, MediaKind.ANIMATION, MediaKind.VIDEO_NOTE -> {
                        val shouldStream = localFile == null &&
                            streamVideos &&
                            streamingDataSourceFactory != null &&
                            media.fileId > 0 &&
                            !media.isSecretOrViewOnce

                        if (localFile != null || shouldStream) {
                            ExoPlayerVideoStage(
                                messageId = msg.id,
                                media = media,
                                initialLocalPath = localFile,
                                streamingFactory = streamingDataSourceFactory,
                                isCurrentPage = isCurrentPage,
                                isViewOnce = media.isSecretOrViewOnce,
                                onFullscreenToggle = { isFullscreen = !isFullscreen },
                                onFallbackDownload = { onRequestDownload(media.fileId) }
                            )
                        } else {
                            DownloadProgressPlaceholder(media)
                        }
                    }
                    else -> {
                        Text("אין תצוגה מקדימה זמינה", color = Color.White.copy(alpha = 0.75f))
                    }
                }
            }
        }

        // Top controls bar (hidden in fullscreen)
        if (!isFullscreen) Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.55f))
                .statusBarsPadding()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ZixGlassIconButton(
                icon = Icons.Rounded.Close,
                contentDescription = "סגור",
                onClick = handleClose,
                modifier = Modifier.testTag("media_viewer_close"),
                useBackdrop = false
            )
            Spacer(modifier = Modifier.width(6.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = currentMessage?.senderName.orEmpty().ifBlank { "מדיה" },
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val statusSub = when {
                    isViewOnce && countdownSec > 0 -> "השמדה בעוד $countdownSec שנ׳"
                    isViewOnce -> "מדיה לצפייה חד-פעמית"
                    currentMedia != null && !currentMedia.isDownloaded &&
                        (currentMedia.kind == MediaKind.VIDEO || currentMedia.kind == MediaKind.ANIMATION || currentMedia.kind == MediaKind.VIDEO_NOTE) &&
                        streamVideos -> {
                        val sizePart = if (currentMedia.fileSize > 0) " • ${TdMessageFormatter.formatFileSize(currentMedia.fileSize)}" else ""
                        "הזרמה חיה (Media3)$sizePart"
                    }
                    else -> "${pagerState.currentPage + 1} מתוך ${effectiveMessages.size} • ${currentMessage?.formattedTime.orEmpty()}"
                }
                Text(
                    text = statusSub,
                    color = Color.White.copy(alpha = 0.75f),
                    fontSize = 12.sp
                )
            }
            if (isViewOnce) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFFF5722).copy(alpha = 0.85f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Text(
                        text = if (countdownSec > 0) "${countdownSec}s" else "1x",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else if (currentMedia != null) {
                if (!currentMedia.isDownloaded && currentMedia.fileId > 0) {
                    ZixGlassIconButton(
                        icon = Icons.Rounded.Download,
                        contentDescription = "הורד קובץ מלא",
                        onClick = { onRequestDownload(currentMedia.fileId) },
                        modifier = Modifier.testTag("media_viewer_download"),
                        useBackdrop = false
                    )
                }
                if (isVideoCurrent) {
                    ZixGlassIconButton(
                        icon = Icons.Rounded.Fullscreen,
                        contentDescription = "מסך מלא",
                        onClick = { isFullscreen = true },
                        modifier = Modifier.testTag("media_viewer_fullscreen"),
                        useBackdrop = false
                    )
                }
                if (!hasProtectedContent) {
                    ZixGlassIconButton(
                        icon = Icons.Rounded.SaveAlt,
                        contentDescription = "שמור למכשיר",
                        onClick = { onSaveMedia(currentMedia) },
                        modifier = Modifier.testTag("media_viewer_save"),
                        useBackdrop = false
                    )
                    ZixGlassIconButton(
                        icon = Icons.Rounded.Share,
                        contentDescription = "שתף",
                        onClick = {
                            TdMediaSaver.shareTextOrMedia(
                                context = context,
                                text = currentMessage.text,
                                localFilePath = currentMedia.localPath,
                                mimeType = currentMedia.mimeType
                            )
                        },
                        modifier = Modifier.testTag("media_viewer_share"),
                        useBackdrop = false
                    )
                }
            }
        }

        if (isFullscreen) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(16.dp)
            ) {
                ZixGlassIconButton(
                    icon = Icons.Rounded.FullscreenExit,
                    contentDescription = "יציאה ממסך מלא",
                    onClick = { isFullscreen = false },
                    modifier = Modifier.testTag("media_viewer_fullscreen_exit"),
                    useBackdrop = false
                )
            }
        }

        if (!isFullscreen && !currentMessage?.caption.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.55f))
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Text(
                    text = currentMessage?.caption.orEmpty(),
                    color = Color.White,
                    fontSize = 14.sp
                )
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun ExoPlayerVideoStage(
    messageId: Long,
    media: MediaPreviewUi,
    initialLocalPath: String?,
    streamingFactory: DataSource.Factory?,
    isCurrentPage: Boolean,
    isViewOnce: Boolean,
    onFullscreenToggle: () -> Unit = {},
    onFallbackDownload: () -> Unit
) {
    val context = LocalContext.current
    val isRound = media.kind == MediaKind.VIDEO_NOTE
    val isLoopingAnim = media.kind == MediaKind.ANIMATION

    // Lock the playback source per message open so completed streaming doesn't tear down the player mid-watch
    val sourceUri = remember(messageId) {
        if (!initialLocalPath.isNullOrBlank()) {
            Uri.fromFile(File(initialLocalPath))
        } else {
            TdLibStreamingDataSource.buildUri(media.fileId, media.fileSize)
        }
    }
    val useCustomStreaming = remember(messageId) {
        initialLocalPath.isNullOrBlank() && streamingFactory != null
    }

    var isBuffering by remember(messageId) { mutableStateOf(true) }
    var playbackError by remember(messageId) { mutableStateOf<String?>(null) }
    var playbackSpeed by remember(messageId) { mutableFloatStateOf(1.0f) }

    val exoPlayer = remember(messageId) {
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                2_000,   // minBufferMs
                18_000,  // maxBufferMs
                600,     // bufferForPlaybackMs (fast start!)
                1_500    // bufferForPlaybackAfterRebufferMs
            )
            .build()

        val mediaSourceFactory = if (useCustomStreaming && streamingFactory != null) {
            ProgressiveMediaSource.Factory(streamingFactory)
        } else {
            DefaultMediaSourceFactory(context)
        }

        ExoPlayer.Builder(context)
            .setLoadControl(loadControl)
            .setMediaSourceFactory(mediaSourceFactory)
            .build()
            .apply {
                repeatMode = if (isLoopingAnim) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
                setMediaItem(MediaItem.fromUri(sourceUri))
                prepare()
            }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                playbackError = error.localizedMessage ?: "שגיאה בהזרמת הווידאו"
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    LaunchedEffect(isCurrentPage) {
        exoPlayer.playWhenReady = isCurrentPage
    }

    LaunchedEffect(media.localPath, playbackError) {
        val path = media.localPath
        if (playbackError != null && !path.isNullOrBlank() && File(path).exists()) {
            playbackError = null
            isBuffering = true
            exoPlayer.setMediaItem(MediaItem.fromUri(Uri.fromFile(File(path))))
            exoPlayer.prepare()
            exoPlayer.playWhenReady = isCurrentPage
        }
    }

    val containerModifier = if (isRound) {
        Modifier
            .size(296.dp)
            .clip(CircleShape)
            .background(Color.Black)
    } else {
        Modifier.fillMaxSize()
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Box(modifier = containerModifier, contentAlignment = Alignment.Center) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        player = exoPlayer
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                        useController = !isLoopingAnim && !isRound
                        controllerShowTimeoutMs = 2600
                        setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
                        setFullscreenButtonClickListener { onFullscreenToggle() }
                    }
                },
                update = { view ->
                    if (view.player !== exoPlayer) {
                        view.player = exoPlayer
                    }
                    view.setFullscreenButtonClickListener { onFullscreenToggle() }
                },
                modifier = Modifier.fillMaxSize()
            )

            if (isBuffering && playbackError == null) {
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.Black.copy(alpha = 0.65f))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(32.dp))
                    Text(
                        text = if (useCustomStreaming && !media.isDownloaded) "טוען שידור חי..." else "טוען...",
                        color = Color.White,
                        fontSize = 12.5.sp
                    )
                }
            }

            playbackError?.let { err ->
                Column(
                    modifier = Modifier
                        .padding(24.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.Black.copy(alpha = 0.8f))
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(err, color = Color.White, fontSize = 13.5.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ZixGlassButton(
                            onClick = {
                                playbackError = null
                                isBuffering = true
                                val retryUri = media.localPath?.takeIf { it.isNotBlank() && File(it).exists() }
                                    ?.let { Uri.fromFile(File(it)) } ?: sourceUri
                                exoPlayer.setMediaItem(MediaItem.fromUri(retryUri))
                                exoPlayer.prepare()
                                exoPlayer.playWhenReady = isCurrentPage
                            },
                            style = ZixGlassButtonStyle.Clear,
                            useBackdrop = false
                        ) {
                            Text("נסה שוב", color = Color.White)
                        }
                        if (!media.isDownloaded && media.fileId > 0) {
                            ZixGlassButton(
                                text = "הורד קובץ ונגן",
                                onClick = {
                                    playbackError = null
                                    isBuffering = true
                                    onFallbackDownload()
                                },
                                style = ZixGlassButtonStyle.Accent,
                                useBackdrop = false
                            )
                        }
                    }
                }
            }
        }

        // Playback speed pill (hidden for loops & view-once)
        if (!isLoopingAnim && !isViewOnce) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 64.dp, end = 16.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.Black.copy(alpha = 0.6f))
                    .clickable {
                        val next = when (playbackSpeed) {
                            1.0f -> 1.25f
                            1.25f -> 1.5f
                            1.5f -> 2.0f
                            else -> 1.0f
                        }
                        playbackSpeed = next
                        exoPlayer.setPlaybackSpeed(next)
                    }
                    .padding(horizontal = 10.dp, vertical = 5.dp)
                    .testTag("video_speed_button")
            ) {
                val label = if (playbackSpeed == 1.0f) "1x" else "${playbackSpeed}x"
                Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ZoomablePhoto(path: String, contentDescription: String) {
    var scale by remember(path) { mutableFloatStateOf(1f) }
    var offset by remember(path) { mutableStateOf(Offset.Zero) }

    AsyncImage(
        model = File(path),
        contentDescription = contentDescription,
        contentScale = ContentScale.Fit,
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(path) {
                detectTapGestures(
                    onDoubleTap = {
                        if (scale > 1.2f) {
                            scale = 1f
                            offset = Offset.Zero
                        } else {
                            scale = 2.4f
                        }
                    }
                )
            }
            .pointerInput(path) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val nextScale = (scale * zoom).coerceIn(1f, 4f)
                    scale = nextScale
                    if (nextScale > 1f) {
                        offset = Offset(
                            x = (offset.x + pan.x).coerceIn(-600f, 600f),
                            y = (offset.y + pan.y).coerceIn(-600f, 600f)
                        )
                    } else {
                        offset = Offset.Zero
                    }
                }
            }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationX = offset.x
                translationY = offset.y
            }
    )
}

@Composable
private fun DownloadProgressPlaceholder(media: MediaPreviewUi) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (media.fileSize > 0 && media.downloadedSize > 0) {
            CircularProgressIndicator(
                progress = { (media.downloadedSize.toFloat() / media.fileSize.toFloat()).coerceIn(0f, 1f) },
                color = Color.White
            )
            Text(
                text = "${TdMessageFormatter.formatFileSize(media.downloadedSize)} / ${TdMessageFormatter.formatFileSize(media.fileSize)}",
                color = Color.White,
                fontSize = 13.sp
            )
        } else {
            CircularProgressIndicator(color = Color.White)
            Text("מוריד מדיה...", color = Color.White, fontSize = 13.sp)
        }
    }
}
