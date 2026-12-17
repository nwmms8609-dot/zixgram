package com.example.ui.components

import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.ZixImageRequests
import com.example.data.prefs.ZixBackgroundType
import com.example.ui.theme.LocalZixColors
import com.example.ui.theme.ZixChatWallpaperPresets
import java.io.File
import kotlin.math.cos
import kotlin.math.sin

@OptIn(UnstableApi::class)
@Composable
fun ZixBackgroundLayer(
    backgroundType: ZixBackgroundType,
    wallpaperPresetId: Int,
    customImagePath: String,
    customVideoPath: String,
    livePresetId: Int,
    powerSavingMode: Boolean,
    showStaticPattern: Boolean = false
) {
    val c = LocalZixColors.current
    val context = LocalContext.current

    val preset = remember(wallpaperPresetId) {
        ZixChatWallpaperPresets.firstOrNull { it.id == wallpaperPresetId }
            ?: ZixChatWallpaperPresets.first()
    }
    val presetColors = if (c.isDark) preset.darkColors else preset.lightColors

    Box(modifier = Modifier.fillMaxSize()) {
        when (backgroundType) {
            ZixBackgroundType.NONE -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(presetColors))
                )
            }
            ZixBackgroundType.IMAGE -> {
                val hasFile = customImagePath.isNotBlank() && File(customImagePath).exists()
                if (hasFile) {
                    val req = remember(customImagePath) {
                        ZixImageRequests.thumbnail(context, customImagePath, 1080)
                    }
                    AsyncImage(
                        model = req,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                if (c.isDark) Color.Black.copy(alpha = 0.28f)
                                else Color.White.copy(alpha = 0.14f)
                            )
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.linearGradient(presetColors))
                    )
                }
            }
            ZixBackgroundType.VIDEO -> {
                val videoFile = remember(customVideoPath) {
                    if (customVideoPath.isNotBlank()) File(customVideoPath) else null
                }
                if (videoFile != null && videoFile.exists() && !powerSavingMode) {
                    val lifecycleOwner = LocalLifecycleOwner.current
                    val player = remember(customVideoPath) {
                        val trackSelector = DefaultTrackSelector(context).apply {
                            setParameters(
                                buildUponParameters()
                                    .setMaxVideoSize(1280, 720)
                                    .setForceLowestBitrate(false)
                            )
                        }
                        ExoPlayer.Builder(context)
                            .setTrackSelector(trackSelector)
                            .build()
                            .apply {
                                repeatMode = Player.REPEAT_MODE_ALL
                                volume = 0f
                                setMediaItem(MediaItem.fromUri(Uri.fromFile(videoFile)))
                                prepare()
                                playWhenReady = true
                            }
                    }
                    DisposableEffect(lifecycleOwner, player) {
                        val obs = LifecycleEventObserver { _, event ->
                            when (event) {
                                Lifecycle.Event.ON_START -> player.playWhenReady = true
                                Lifecycle.Event.ON_STOP -> player.playWhenReady = false
                                else -> Unit
                            }
                        }
                        lifecycleOwner.lifecycle.addObserver(obs)
                        onDispose {
                            lifecycleOwner.lifecycle.removeObserver(obs)
                            player.release()
                        }
                    }
                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                useController = false
                                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                layoutParams = FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                this.player = player
                            }
                        },
                        update = { view ->
                            if (view.player !== player) view.player = player
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                if (c.isDark) Color.Black.copy(alpha = 0.25f)
                                else Color.White.copy(alpha = 0.12f)
                            )
                    )
                } else {
                    // Static fallback when no video exists or power saving is enabled
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.linearGradient(presetColors))
                    )
                }
            }
            ZixBackgroundType.LIVE_ANIMATED -> {
                LiveAnimatedWallpaperCanvas(
                    presetId = livePresetId,
                    isDark = c.isDark,
                    animate = !powerSavingMode
                )
            }
        }

        if (showStaticPattern && backgroundType == ZixBackgroundType.NONE) {
            val dotColor = if (c.isDark) Color.White.copy(alpha = 0.035f) else Color.Black.copy(alpha = 0.03f)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val step = 56f
                var y = 24f
                var row = 0
                while (y < size.height) {
                    var x = if (row % 2 == 0) 20f else 48f
                    while (x < size.width) {
                        drawCircle(color = dotColor, radius = 2.4f, center = Offset(x, y))
                        x += step
                    }
                    y += step
                    row++
                }
            }
        }
    }
}

@Composable
private fun LiveAnimatedWallpaperCanvas(
    presetId: Int,
    isDark: Boolean,
    animate: Boolean
) {
    val palette = when (presetId.coerceIn(0, 3)) {
        0 -> if (isDark) listOf(Color(0xFF0A1424), Color(0xFF153459), Color(0xFF2F7FD6))
        else listOf(Color(0xFFD8EBFA), Color(0xFFC4E1FA), Color(0xFF9ACCF7))
        1 -> if (isDark) listOf(Color(0xFF150E2B), Color(0xFF331D5C), Color(0xFF6B3FD9))
        else listOf(Color(0xFFE9E0FA), Color(0xFFD8C9FA), Color(0xFFBFA6F7))
        2 -> if (isDark) listOf(Color(0xFF09211E), Color(0xFF11473F), Color(0xFF219683))
        else listOf(Color(0xFFD7F4EE), Color(0xFFBCE8DF), Color(0xFF8CD6C7))
        else -> if (isDark) listOf(Color(0xFF27111E), Color(0xFF4D1E37), Color(0xFFB54969))
        else listOf(Color(0xFFFBE2EB), Color(0xFFF7CBD9), Color(0xFFF0A6BE))
    }
    val phase = if (animate) {
        val transition = rememberInfiniteTransition(label = "zixLiveBg")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * Math.PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 12_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "zixLiveBgPhase"
        ).value
    } else {
        0.5f
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(palette[0], palette[1]),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height)
            )
        )
        val cx1 = size.width * (0.3f + 0.14f * cos(phase))
        val cy1 = size.height * (0.28f + 0.10f * sin(phase))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(palette[2].copy(alpha = 0.42f), Color.Transparent),
                center = Offset(cx1, cy1),
                radius = size.minDimension * 0.65f
            ),
            radius = size.minDimension * 0.65f,
            center = Offset(cx1, cy1)
        )
        val cx2 = size.width * (0.72f + 0.12f * sin(phase))
        val cy2 = size.height * (0.72f + 0.12f * cos(phase))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(palette[2].copy(alpha = 0.34f), Color.Transparent),
                center = Offset(cx2, cy2),
                radius = size.minDimension * 0.6f
            ),
            radius = size.minDimension * 0.6f,
            center = Offset(cx2, cy2)
        )
        drawCircle(
            color = palette[2].copy(alpha = 0.14f),
            radius = size.minDimension * 0.44f,
            center = Offset(size.width * 0.5f, size.height * 0.5f),
            style = Stroke(width = 2f)
        )
    }
}
