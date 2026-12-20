package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.example.R
import com.example.ui.components.ZixGlassButton
import com.example.ui.components.ZixGlassKey
import com.example.ui.components.ZixGlassRecipe
import com.example.ui.components.rememberZixBackdropState
import com.example.ui.components.zixBackdropSource
import com.example.ui.components.zixGlass
import com.example.security.AppLockManager
import com.example.security.BiometricAvailability
import com.example.ui.theme.LocalZixColors
import com.example.ui.theme.ZixDangerRed
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun AppLockOverlay(
    biometricEnabled: Boolean,
    lockoutUntilMs: Long,
    onVerifyPin: (String, (Boolean, String?) -> Unit) -> Unit,
    onBiometricUnlocked: () -> Unit,
    title: String = "2ixgram נעול",
    onCancel: (() -> Unit)? = null
) {
    // Prevent system back from bypassing lock screen; a per-chat
    // lock can be cancelled back to the chat list instead.
    BackHandler(enabled = true) { onCancel?.invoke() }

    val c = LocalZixColors.current
    val context = LocalContext.current
    val biometricStatus = remember(context) { AppLockManager.biometricAvailability(context) }
    val canUseBiometric = biometricEnabled && biometricStatus == BiometricAvailability.AVAILABLE

    val enteredPinState = remember { mutableStateOf("") }
    var enteredPin by enteredPinState
    // Real Kyant backdrop for the PIN keys: the colourful lock
    // background below is recorded and every key (and the drag
    // bubble) refracts it with the same engine as the nav bar.
    val lockBackdrop = rememberZixBackdropState()
    var dragBubble by remember { mutableStateOf<Pair<Float, Float>?>(null) }
    var dragBubbleLabel by remember { mutableStateOf("") }
    var dragStretch by remember { mutableStateOf(0f) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isVerifying by remember { mutableStateOf(false) }
    var promptLaunchedForLock by remember { mutableStateOf(false) }
    var remainingLockoutSec by remember(lockoutUntilMs) {
        val diff = lockoutUntilMs - System.currentTimeMillis()
        mutableIntStateOf(if (diff > 0L) ((diff + 999L) / 1000L).toInt() else 0)
    }

    LaunchedEffect(lockoutUntilMs) {
        while (true) {
            val diff = lockoutUntilMs - System.currentTimeMillis()
            val sec = if (diff > 0L) ((diff + 999L) / 1000L).toInt() else 0
            remainingLockoutSec = sec
            if (sec <= 0) break
            delay(500)
        }
    }

    val isLockedOut = remainingLockoutSec > 0

    fun launchBiometric() {
        val activity = context as? FragmentActivity ?: return
        if (isLockedOut) return
        AppLockManager.showBiometricPrompt(
            activity = activity,
            onSucceeded = onBiometricUnlocked,
            onUsePinFallback = {},
            onErrorMessage = { msg ->
                if (msg.isNotBlank()) errorMessage = msg
            }
        )
    }

    LaunchedEffect(canUseBiometric, isLockedOut) {
        if (canUseBiometric && !isLockedOut && !promptLaunchedForLock) {
            promptLaunchedForLock = true
            launchBiometric()
        }
    }

    fun onDigitPress(digit: Char) {
        if (isLockedOut || isVerifying || enteredPinState.value.length >= 4) return
        errorMessage = null
        val next = enteredPinState.value + digit
        enteredPinState.value = next
        if (next.length == 4) {
            isVerifying = true
            onVerifyPin(next) { success, err ->
                isVerifying = false
                if (!success) {
                    enteredPin = ""
                    errorMessage = err ?: "קוד PIN שגוי"
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("app_lock_overlay"),
        contentAlignment = Alignment.Center
    ) {
        // Colourful backdrop source the glass keys refract.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .zixBackdropSource(lockBackdrop)
                .background(
                    Brush.verticalGradient(
                        if (c.isDark) {
                            listOf(Color(0xFF12202F), c.bg, Color(0xFF0A121C))
                        } else {
                            listOf(Color(0xFFEAF1F8), c.bg, Color(0xFFE2EAF3))
                        }
                    )
                )
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 70.dp, y = (-70).dp)
                    .size(260.dp)
                    .clip(CircleShape)
                    .background(c.ac.copy(alpha = 0.35f))
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = (-80).dp, y = 80.dp)
                    .size(280.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF7B61FF).copy(alpha = 0.28f))
            )
            Image(
                painter = painterResource(id = R.drawable.zixgram_logo_mark),
                contentDescription = null,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(340.dp)
                    .graphicsLayer { alpha = 0.16f }
                    .clip(CircleShape)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
        Column(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(30.dp))
                .background(c.card.copy(alpha = if (c.isDark) 0.82f else 0.88f))
                .border(0.9.dp, c.gb, RoundedCornerShape(30.dp))
                .padding(horizontal = 24.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(contentAlignment = Alignment.BottomEnd) {
                Image(
                    painter = painterResource(id = R.drawable.zixgram_logo_mark),
                    contentDescription = "2ixgram",
                    modifier = Modifier
                        .size(62.dp)
                        .clip(RoundedCornerShape(16.dp))
                )
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(c.ac),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }

            Text(
                text = title,
                color = c.ink,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = if (isLockedOut) {
                    "יותר מדי ניסיונות שגויים — המתן $remainingLockoutSec שניות"
                } else {
                    "הזן קוד נעילה בן 4 ספרות"
                },
                color = if (isLockedOut) ZixDangerRed else c.mut,
                fontSize = 13.5.sp,
                fontWeight = if (isLockedOut) FontWeight.SemiBold else FontWeight.Normal
            )

            // 4-dot PIN indicator
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier
                        .padding(vertical = 6.dp)
                        .testTag("app_lock_dots")
                ) {
                    repeat(4) { idx ->
                        val filled = idx < enteredPin.length
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isLockedOut -> ZixDangerRed.copy(alpha = 0.25f)
                                        filled -> c.ac
                                        else -> c.acs
                                    }
                                )
                                .border(
                                    width = 1.2.dp,
                                    color = if (filled) c.ac else c.line,
                                    shape = CircleShape
                                )
                        )
                    }
                }
            }

            errorMessage?.let { msg ->
                if (!isLockedOut) {
                    Text(
                        text = msg,
                        color = ZixDangerRed,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.testTag("app_lock_error")
                    )
                }
            }

            // 4-row numeric keypad (LTR digit ordering). Keys are
            // real Kyant glass over the recorded lock background,
            // and a glass bubble follows/smears under the finger:
            // dragging across keys enters each digit once.
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
              Box {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val rows = listOf(
                        listOf('1', '2', '3'),
                        listOf('4', '5', '6'),
                        listOf('7', '8', '9')
                    )
                    rows.forEach { rowDigits ->
                        Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                            rowDigits.forEach { d ->
                                KeypadDigitButton(
                                    label = d.toString(),
                                    enabled = !isLockedOut && !isVerifying,
                                    onClick = { onDigitPress(d) },
                                    testTag = "pin_key_$d",
                                    backdrop = lockBackdrop
                                )
                            }
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (canUseBiometric) {
                            ZixGlassKey(
                                label = "טביעת אצבע",
                                onClick = { launchBiometric() },
                                enabled = !isLockedOut,
                                icon = Icons.Rounded.Fingerprint,
                                size = 64.dp,
                                useBackdrop = true,
                                backdrop = lockBackdrop,
                                modifier = Modifier.testTag("pin_key_biometric")
                            )
                        } else {
                            Spacer(modifier = Modifier.size(64.dp))
                        }

                        KeypadDigitButton(
                            label = "0",
                            enabled = !isLockedOut && !isVerifying,
                            onClick = { onDigitPress('0') },
                            testTag = "pin_key_0",
                            backdrop = lockBackdrop
                        )

                        ZixGlassKey(
                            label = "מחק ספרה",
                            onClick = { enteredPin = enteredPin.dropLast(1) },
                            enabled = !isLockedOut && enteredPin.isNotEmpty(),
                            icon = Icons.AutoMirrored.Rounded.Backspace,
                            size = 64.dp,
                            useBackdrop = true,
                            backdrop = lockBackdrop,
                            modifier = Modifier.testTag("pin_key_backspace")
                        )
                    }
                }
                // Drag/tap layer over the keypad (228x292dp grid:
                // 64dp keys, 18dp column gaps, 12dp row gaps).
                val density = LocalDensity.current
                Box(
                    modifier = Modifier
                        .size(width = 228.dp, height = 292.dp)
                        .pointerInput(isLockedOut, isVerifying, canUseBiometric) {
                            if (isLockedOut || isVerifying) return@pointerInput
                            val keyPx = with(density) { 64.dp.toPx() }
                            val colStep = with(density) { 82.dp.toPx() }
                            val rowStep = with(density) { 76.dp.toPx() }
                            var lastCell: Pair<Int, Int>? = null
                            fun cellAt(x: Float, y: Float): Pair<Int, Int>? {
                                val col = (x / colStep).toInt()
                                val row = (y / rowStep).toInt()
                                if (col !in 0..2 || row !in 0..3) return null
                                val localX = x - col * colStep
                                val localY = y - row * rowStep
                                if (localX > keyPx || localY > keyPx) return null
                                return col to row
                            }
                            fun labelFor(cell: Pair<Int, Int>): String = when (cell) {
                                0 to 3 -> if (canUseBiometric) "טביעת אצבע" else ""
                                1 to 3 -> "0"
                                2 to 3 -> "מחק"
                                else -> (cell.second * 3 + cell.first + 1).toString()
                            }
                            fun enter(cell: Pair<Int, Int>) {
                                if (cell == lastCell) return
                                lastCell = cell
                                dragBubbleLabel = labelFor(cell)
                                when (cell) {
                                    0 to 3 -> if (canUseBiometric) launchBiometric()
                                    2 to 3 -> enteredPinState.value = enteredPinState.value.dropLast(1)
                                    1 to 3 -> onDigitPress('0')
                                    else -> onDigitPress(
                                        ('1' + (cell.second * 3 + cell.first))
                                    )
                                }
                            }
                            awaitPointerEventScope {
                                while (true) {
                                    val downEvent = awaitPointerEvent()
                                    val down = downEvent.changes.firstOrNull { it.pressed }
                                        ?: continue
                                    dragBubble = down.position.x to down.position.y
                                    dragStretch = 0f
                                    lastCell = null
                                    cellAt(down.position.x, down.position.y)?.let { enter(it) }
                                    down.consume()
                                    var up = false
                                    while (!up) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == down.id }
                                            ?: break
                                        if (!change.pressed) {
                                            up = true
                                        } else {
                                            val delta = change.position - change.previousPosition
                                            dragBubble = change.position.x to change.position.y
                                            dragStretch = (delta.x / 28f).coerceIn(-0.45f, 0.45f)
                                            cellAt(change.position.x, change.position.y)
                                                ?.let { enter(it) }
                                        }
                                        change.consume()
                                    }
                                    dragBubble = null
                                    dragBubbleLabel = ""
                                    dragStretch = 0f
                                    lastCell = null
                                }
                            }
                        }
                        .testTag("pin_keypad_drag_layer")
                )
                // The smearing glass bubble under the finger.
                dragBubble?.let { (bx, by) ->
                    val density2 = LocalDensity.current
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (bx - with(density2) { 36.dp.toPx() }).roundToInt(),
                                    (by - with(density2) { 36.dp.toPx() }).roundToInt()
                                )
                            }
                            .size(72.dp)
                            .graphicsLayer {
                                scaleX = 1.12f + dragStretch
                                scaleY = 1.12f - dragStretch * 0.5f
                            }
                            .zixGlass(
                                shape = CircleShape,
                                tint = c.ac.copy(alpha = 0.55f),
                                useBackdrop = true,
                                backdrop = lockBackdrop,
                                recipe = ZixGlassRecipe.Indicator,
                                chromaticAberration = 1f,
                                dark = c.isDark
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (dragBubbleLabel.isNotEmpty()) {
                            Text(
                                text = dragBubbleLabel,
                                color = c.ink,
                                fontSize = if (dragBubbleLabel.length > 1) 13.sp else 28.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
              }
            }

            if (onCancel != null) {
                ZixGlassButton(
                    text = "ביטול",
                    onClick = onCancel,
                    modifier = Modifier.testTag("chat_lock_cancel_button")
                )
            }
            if (canUseBiometric && !isLockedOut) {
                ZixGlassButton(
                    onClick = { launchBiometric() },
                    modifier = Modifier.testTag("app_lock_biometric_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Fingerprint,
                        contentDescription = null,
                        tint = c.ac,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = "פתח עם טביעת אצבע",
                        color = c.ac,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        }
    }
}

@Composable
private fun KeypadDigitButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    testTag: String,
    backdrop: com.example.ui.components.ZixBackdropState? = null
) {
    ZixGlassKey(
        label = label,
        onClick = onClick,
        enabled = enabled,
        size = 64.dp,
        useBackdrop = backdrop != null,
        backdrop = backdrop,
        modifier = Modifier.testTag(testTag)
    )
}
