package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.example.R
import com.example.security.AppLockManager
import com.example.security.BiometricAvailability
import com.example.ui.theme.LocalZixColors
import com.example.ui.theme.ZixDangerRed
import kotlinx.coroutines.delay

@Composable
fun AppLockOverlay(
    biometricEnabled: Boolean,
    lockoutUntilMs: Long,
    onVerifyPin: (String, (Boolean, String?) -> Unit) -> Unit,
    onBiometricUnlocked: () -> Unit
) {
    // Prevent system back from bypassing lock screen
    BackHandler(enabled = true) {}

    val c = LocalZixColors.current
    val context = LocalContext.current
    val biometricStatus = remember(context) { AppLockManager.biometricAvailability(context) }
    val canUseBiometric = biometricEnabled && biometricStatus == BiometricAvailability.AVAILABLE

    var enteredPin by remember { mutableStateOf("") }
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
        if (isLockedOut || isVerifying || enteredPin.length >= 4) return
        errorMessage = null
        val next = enteredPin + digit
        enteredPin = next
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
            .background(c.bg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp)
            .testTag("app_lock_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(30.dp))
                .background(c.card)
                .border(0.9.dp, c.gb, RoundedCornerShape(30.dp))
                .padding(horizontal = 24.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(contentAlignment = Alignment.BottomEnd) {
                Image(
                    painter = painterResource(id = R.drawable.zixgram_logo_mark),
                    contentDescription = "Zixgram",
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
                text = "Zixgram נעול",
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

            // 4-row numeric keypad (LTR digit ordering)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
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
                                    testTag = "pin_key_$d"
                                )
                            }
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (canUseBiometric) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(c.acs)
                                    .clickable(enabled = !isLockedOut) { launchBiometric() }
                                    .testTag("pin_key_biometric"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Fingerprint,
                                    contentDescription = "טביעת אצבע",
                                    tint = c.ac,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.size(64.dp))
                        }

                        KeypadDigitButton(
                            label = "0",
                            enabled = !isLockedOut && !isVerifying,
                            onClick = { onDigitPress('0') },
                            testTag = "pin_key_0"
                        )

                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(c.acs.copy(alpha = 0.65f))
                                .clickable(enabled = !isLockedOut && enteredPin.isNotEmpty()) {
                                    if (enteredPin.isNotEmpty()) {
                                        enteredPin = enteredPin.dropLast(1)
                                    }
                                }
                                .testTag("pin_key_backspace"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                contentDescription = "מחק ספרה",
                                tint = c.ink,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            if (canUseBiometric && !isLockedOut) {
                TextButton(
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

@Composable
private fun KeypadDigitButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val c = LocalZixColors.current
    Box(
        modifier = Modifier
            .size(64.dp)
            .clip(CircleShape)
            .background(if (enabled) c.acs else c.acs.copy(alpha = 0.35f))
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (enabled) c.ink else c.mut,
            fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
