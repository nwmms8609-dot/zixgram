package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.tdlib.CallPhase
import com.example.data.tdlib.CallUiState
import com.example.ui.components.ZixAvatar
import com.example.ui.theme.ZixAmber
import com.example.ui.theme.ZixBgDark
import com.example.ui.theme.ZixCardDark
import com.example.ui.theme.ZixDangerRed
import com.example.ui.theme.ZixMutDark
import com.example.ui.theme.ZixSuccessGreen
import kotlinx.coroutines.delay

/**
 * Full-screen Telegram-style call UI, shown as the top overlay whenever
 * there is a call (incoming or outgoing, from any screen).
 *
 * Honesty note: [CallUiState.audioAvailable] is true only when the
 * tgcalls engine actually started for this call, which happens at
 * CallStateReady after the peer answers. While ringing there is no
 * failure banner; the banner and inactive labels appear only when
 * the engine failed after Ready or is not packaged in this build.
 */
@Composable
fun CallScreen(
    state: CallUiState,
    onAccept: () -> Unit,
    onDiscard: () -> Unit,
    onDismiss: () -> Unit,
    onSetMuted: (Boolean) -> Unit = {},
    onSetSpeaker: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    var muted by remember(state.callId) { mutableStateOf(false) }
    var speakerOn by remember(state.callId) { mutableStateOf(false) }
    val isIncomingRinging = state.phase == CallPhase.RINGING && !state.isOutgoing
    val isFinished = state.phase == CallPhase.ENDED || state.phase == CallPhase.ERROR
    // The engine starts only at CallStateReady, after the peer
    // answers. While ringing/calling with a packaged engine, missing
    // audio is not a failure yet — no banner, no "inactive" labels.
    // Show the banner only when the engine failed after Ready, or
    // when this build has no engine at all (diagnostic set early).
    val showAudioBanner = !state.audioAvailable && !isFinished &&
        (state.phase == CallPhase.READY || state.audioDiagnostic != null)

    // Back must not navigate away under a live call (there is no
    // minimize-to-bar yet); on a finished call it closes the screen.
    BackHandler {
        if (isFinished) onDismiss()
    }

    var micDenied by remember(state.callId) { mutableStateOf(false) }
    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            micDenied = false
            onAccept()
        } else {
            micDenied = true
        }
    }
    val acceptWithMicPermission: () -> Unit = {
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            micDenied = false
            onAccept()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(ZixCardDark, ZixBgDark)
                )
            )
            .testTag("call_screen")
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxSize()
                .align(Alignment.Center)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 28.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(36.dp))

            CallAvatar(
                state = state,
                pulsing = state.phase == CallPhase.CALLING ||
                    state.phase == CallPhase.RINGING ||
                    state.phase == CallPhase.CONNECTING
            )

            Spacer(modifier = Modifier.height(26.dp))

            Text(
                text = state.peerName.ifBlank { "שיחה" },
                color = Color.White,
                fontSize = 27.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (state.isVideo) "שיחת וידאו" else "שיחה קולית",
                color = ZixMutDark,
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(12.dp))

            CallStatusLine(state = state)

            if (state.emojis.isNotEmpty()) {
                Spacer(modifier = Modifier.height(22.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    state.emojis.forEach { emoji ->
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.08f))
                                .border(
                                    width = 1.dp,
                                    color = Color.White.copy(alpha = 0.14f),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = emoji, fontSize = 24.sp)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "ודאו שהאמוג'י זהים אצל הצד השני",
                    color = ZixMutDark,
                    fontSize = 12.5.sp,
                    textAlign = TextAlign.Center
                )
            }

            // Live engine diagnostic (connection state, signaling
            // counts, mic/output) — small and quiet, but one
            // screenshot shows exactly where audio is stuck.
            val engineDiagnostic = state.engineDiagnostic
            if (engineDiagnostic != null && state.phase == CallPhase.READY) {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = engineDiagnostic,
                    color = ZixMutDark.copy(alpha = 0.85f),
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("call_engine_diagnostic")
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            if (showAudioBanner) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(ZixAmber.copy(alpha = 0.16f))
                        .border(
                            width = 1.dp,
                            color = ZixAmber.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(16.dp)
                        )
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                        .testTag("call_audio_unavailable_banner"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VolumeOff,
                        contentDescription = null,
                        tint = ZixAmber,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = (when {
                            state.phase == CallPhase.READY ->
                                "האודיו לא התחבר — לא תשמעו זה את זה."
                            isIncomingRinging ->
                                "האודיו לא מחובר בגרסה הזו — גם אם תענו, לא תשמעו זה את זה."
                            else ->
                                "האודיו לא מחובר בגרסה הזו — השיחה תצלצל, אבל לא תשמעו זה את זה."
                        }) + (state.audioDiagnostic?.let { " ($it)" } ?: ""),
                        color = Color.White,
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            if (micDenied && isIncomingRinging) {
                Text(
                    text = "נדרשת הרשאת מיקרופון כדי לענות — הקישו שוב על מענה ואשרו.",
                    color = ZixDangerRed,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(14.dp))
            }

            val errorText = state.errorMessage?.takeIf { it.isNotBlank() }
            if (errorText != null && state.phase == CallPhase.ERROR &&
                errorText != state.statusText
            ) {
                Text(
                    text = errorText,
                    color = ZixDangerRed,
                    fontSize = 13.5.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(14.dp))
            }

            when {
                isFinished -> {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(28.dp))
                            .background(Color.White.copy(alpha = 0.12f))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onDismiss
                            )
                            .padding(horizontal = 40.dp, vertical = 14.dp)
                            .testTag("call_dismiss_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "סגור",
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                isIncomingRinging -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.Top
                    ) {
                        // RTL: first item sits on the right, like
                        // Telegram's green answer button.
                        CallActionButton(
                            icon = Icons.Rounded.Call,
                            label = "מענה",
                            background = ZixSuccessGreen,
                            size = 72.dp,
                            testTag = "call_accept_button",
                            onClick = acceptWithMicPermission
                        )
                        CallActionButton(
                            icon = Icons.Rounded.CallEnd,
                            label = "דחייה",
                            background = ZixDangerRed,
                            size = 72.dp,
                            testTag = "call_decline_button",
                            onClick = onDiscard
                        )
                    }
                }

                else -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.Top
                    ) {
                        CallActionButton(
                            icon = Icons.Rounded.MicOff,
                            label = if (muted) "ביטול השתקה" else "השתקה",
                            background = if (muted) Color.White.copy(alpha = 0.35f)
                                else Color.White.copy(alpha = 0.14f),
                            enabled = state.audioAvailable,
                            showInactiveLabel = showAudioBanner,
                            testTag = "call_mute_button",
                            onClick = {
                                muted = !muted
                                onSetMuted(muted)
                            }
                        )
                        CallActionButton(
                            icon = Icons.Rounded.CallEnd,
                            label = "ניתוק",
                            background = ZixDangerRed,
                            enabled = state.phase != CallPhase.HANGING_UP,
                            size = 72.dp,
                            testTag = "call_hangup_button",
                            onClick = onDiscard
                        )
                        CallActionButton(
                            icon = Icons.Rounded.VolumeUp,
                            label = "רמקול",
                            background = if (speakerOn) Color.White.copy(alpha = 0.35f)
                                else Color.White.copy(alpha = 0.14f),
                            enabled = state.audioAvailable,
                            showInactiveLabel = showAudioBanner,
                            testTag = "call_speaker_button",
                            onClick = {
                                speakerOn = !speakerOn
                                onSetSpeaker(speakerOn)
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun CallAvatar(state: CallUiState, pulsing: Boolean) {
    Box(contentAlignment = Alignment.Center) {
        if (pulsing) {
            val transition = rememberInfiniteTransition(label = "callPulse")
            val pulseScale by transition.animateFloat(
                initialValue = 1f,
                targetValue = 1.38f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 1400),
                    repeatMode = RepeatMode.Restart
                ),
                label = "callPulseScale"
            )
            val pulseAlpha by transition.animateFloat(
                initialValue = 0.30f,
                targetValue = 0f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 1400),
                    repeatMode = RepeatMode.Restart
                ),
                label = "callPulseAlpha"
            )
            Box(
                modifier = Modifier
                    .size(132.dp)
                    .scale(pulseScale)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = pulseAlpha))
            )
        }
        ZixAvatar(
            title = state.peerName,
            initials = state.initials,
            avatarPath = state.avatarPath,
            colorIndex = state.avatarColorIndex,
            size = 132.dp,
            fontSizeSp = 52
        )
    }
}

@Composable
private fun CallStatusLine(state: CallUiState) {
    val startedAtMs = state.startedAtMs
    if (state.phase == CallPhase.READY && startedAtMs != null) {
        var nowMs by remember(state.callId, startedAtMs) {
            mutableLongStateOf(System.currentTimeMillis())
        }
        LaunchedEffect(state.callId, startedAtMs) {
            while (true) {
                nowMs = System.currentTimeMillis()
                delay(500L)
            }
        }
        if (state.statusText.isNotBlank()) {
            Text(
                text = state.statusText,
                color = ZixMutDark,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
        }
        Text(
            text = formatCallDuration(nowMs - startedAtMs),
            color = Color.White,
            fontSize = 19.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("call_timer")
        )
    } else {
        Text(
            text = state.statusText.ifBlank { defaultCallStatusText(state) },
            color = if (state.phase == CallPhase.ERROR) ZixDangerRed else ZixMutDark,
            fontSize = 15.5.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

private fun defaultCallStatusText(state: CallUiState): String = when (state.phase) {
    CallPhase.CALLING -> "מתקשר..."
    CallPhase.RINGING -> if (state.isOutgoing) "מצלצל..." else "שיחה נכנסת"
    CallPhase.CONNECTING -> "מתחבר..."
    CallPhase.READY -> "בשיחה"
    CallPhase.HANGING_UP -> "מנתק..."
    CallPhase.ENDED -> "השיחה הסתיימה"
    CallPhase.ERROR -> state.errorMessage?.takeIf { it.isNotBlank() } ?: "השיחה נכשלה"
}

private fun formatCallDuration(elapsedMs: Long): String {
    val totalSeconds = (elapsedMs.coerceAtLeast(0L) / 1000L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%02d:%02d".format(minutes, seconds)
    }
}

@Composable
private fun CallActionButton(
    icon: ImageVector,
    label: String,
    background: Color,
    enabled: Boolean = true,
    showInactiveLabel: Boolean = false,
    size: Dp = 64.dp,
    testTag: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(
                    if (enabled) background else Color.White.copy(alpha = 0.10f)
                )
                .clickable(
                    enabled = enabled,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClick
                )
                .testTag(testTag),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (enabled) Color.White else Color.White.copy(alpha = 0.38f),
                modifier = Modifier.size(30.dp)
            )
        }
        Text(
            text = label,
            color = Color.White.copy(alpha = if (enabled) 0.92f else 0.45f),
            fontSize = 13.sp,
            textAlign = TextAlign.Center
        )
        if (!enabled && showInactiveLabel) {
            Text(
                text = "לא פעיל",
                color = ZixAmber.copy(alpha = 0.85f),
                fontSize = 11.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}
