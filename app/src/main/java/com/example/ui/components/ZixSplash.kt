package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Entry animation (Noam's reference videos, 2026-12-22): the app icon
 * expands smoothly from small to full presence over an iridescent
 * purple-pink-blue-teal glow (like the droplet wallpaper), then the
 * whole splash fades away revealing the main screen, which loads
 * behind it the whole time — so entry is not slowed down. Tap skips.
 * Total ~950ms. Does not touch the Kyant glass engine.
 */
@Composable
fun ZixSplashOverlay() {
    var visible by remember { mutableStateOf(true) }
    if (!visible) return
    val dark = isSystemInDarkTheme()
    val scale = remember { Animatable(0.35f) }
    val fade = remember { Animatable(1f) }
    LaunchedEffect(Unit) {
        launch {
            scale.animateTo(1f, tween(durationMillis = 620, easing = FastOutSlowInEasing))
        }
        delay(640)
        fade.animateTo(0f, tween(durationMillis = 310, easing = FastOutSlowInEasing))
        visible = false
    }
    val glow = Brush.radialGradient(
        colors = if (dark) listOf(
            Color(0xFF5E1D4E), Color(0xFF3B1D5E), Color(0xFF16365E), Color(0xFF0E1621)
        ) else listOf(
            Color(0xFFF6C6E8), Color(0xFFC9C2F5), Color(0xFFBFE3F7), Color(0xFFF4F7FA)
        )
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .alpha(fade.value)
            .background(glow)
            .pointerInput(Unit) { detectTapGestures { visible = false } },
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.zixgram_logo_mark),
            contentDescription = null,
            modifier = Modifier
                .size(132.dp)
                .scale(scale.value)
                .clip(RoundedCornerShape(30.dp))
        )
    }
}
