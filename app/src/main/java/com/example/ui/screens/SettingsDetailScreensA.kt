package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.prefs.ZixFeaturesCatalog
import com.example.data.prefs.ZixPrefsState
import androidx.compose.material3.LinearProgressIndicator
import com.example.data.tdlib.BlockedSenderUi
import com.example.data.tdlib.ContactUi
import com.example.data.tdlib.DeviceSessionUi
import com.example.data.tdlib.PhotoUploadUiState
import com.example.data.tdlib.PrivacyRuleChoice
import com.example.data.tdlib.PrivacyScopeType
import com.example.data.tdlib.ProfileUi
import com.example.data.tdlib.TwoStepStateUi
import com.example.security.AppLockManager
import com.example.security.BiometricAvailability
import com.example.ui.components.GlassCircleButton
import com.example.ui.components.LocalZixBackdrop
import com.example.ui.components.LocalZixGlassSettings
import com.example.ui.components.ZixGlassButton
import com.example.ui.components.ZixGlassButtonStyle
import com.example.ui.components.ZixGlassCapsule
import com.example.ui.components.ZixGlassDialog
import com.example.ui.components.ZixGlassIconButton
import com.example.ui.components.ZixGlassRadioButton
import com.example.ui.components.ZixGlassSegmented
import com.example.ui.components.ZixGlassSettings
import com.example.ui.components.ZixGlassSlider
import com.example.ui.components.ZixGlassSwitch
import com.example.ui.components.rememberZixBackdropState
import com.example.ui.components.zixBackdropSource
import com.example.ui.components.ImageCropOverlay
import com.example.ui.components.ZixAvatar
import com.example.ui.theme.LocalZixColors
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.ZixDangerRed

@Composable
fun SettingsSubScreenScaffold(
    title: String,
    glassEnabled: Boolean,
    onBack: () -> Unit,
    trailingAction: (@Composable () -> Unit)? = null,
    animatedGlowBackground: Boolean = false,
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit
) {
    BackHandler { onBack() }
    val c = LocalZixColors.current
    // Whole-screen HyperOS-style glow (About, Noam 2026-12-22): the same
    // animated gradient as the 6.0 card glow, now behind every card on
    // the screen, from the first card to below the last text.
    val glowBrush = if (animatedGlowBackground) rememberAnimatedGlowBrush() else null
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(if (glowBrush != null) Modifier.background(glowBrush) else Modifier)
    ) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 14.dp,
            end = 14.dp,
            top = statusTop + 10.dp,
            bottom = navBottom + 28.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
          CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                GlassCircleButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "חזרה",
                    onClick = onBack,
                    glassEnabled = glassEnabled,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .testTag("settings_sub_back")
                )
                Text(
                    text = title,
                    color = c.ink,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 56.dp)
                )
                Box(modifier = Modifier.align(Alignment.CenterEnd)) {
                    trailingAction?.invoke()
                }
            }
          }
        }
        content()
    }
    }
}

/** HyperOS-style animated glow gradient: purple -> pink -> blue -> teal,
 *  12s cycle, pastel in light mode and deep jewel tones in dark mode so
 *  existing text stays readable. Shared by the card glow and the
 *  whole-screen About background. */
@Composable
fun rememberAnimatedGlowBrush(): Brush {
    val c = LocalZixColors.current
    val transition = rememberInfiniteTransition(label = "aboutGlow")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aboutGlowPhase"
    )
    val palette = if (c.isDark) listOf(
        Color(0xFF3B1D5E), Color(0xFF5E1D4E), Color(0xFF16365E), Color(0xFF0E4A4A)
    ) else listOf(
        Color(0xFFF6C6E8), Color(0xFFC9C2F5), Color(0xFFBFE3F7), Color(0xFFC8F0E4)
    )
    val n = palette.size
    val pos = phase * n
    val i = pos.toInt().coerceIn(0, n - 1)
    val f = pos - i
    return Brush.linearGradient(
        colors = listOf(
            lerp(palette[i], palette[(i + 1) % n], f),
            lerp(palette[(i + 1) % n], palette[(i + 2) % n], f),
            lerp(palette[(i + 2) % n], palette[(i + 3) % n], f)
        )
    )
}

@Composable
fun SettingsGroupCard(
    title: String? = null,
    animatedGlow: Boolean = false,
    cardAlpha: Float = 1f,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = LocalZixColors.current
    // HyperOS-style glow (Noam's reference videos, 2026-12-22): a soft
    // gradient that slowly drifts purple -> pink -> blue -> teal behind
    // the card content. The About screen now puts this glow behind the
    // whole screen (see SettingsSubScreenScaffold) with translucent
    // cards; every other card keeps the flat card color. Pastel in light mode
    // and deep jewel tones in dark mode keep the existing text readable.
    val glowBrush = if (animatedGlow) rememberAnimatedGlowBrush() else null
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(c.card.copy(alpha = cardAlpha))
            .then(if (glowBrush != null) Modifier.background(glowBrush) else Modifier)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (!title.isNullOrBlank()) {
            Text(
                text = title,
                color = c.ac,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
        content()
    }
}

@Composable
fun SettingsToggleRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalZixColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = c.ink, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            if (!subtitle.isNullOrBlank()) {
                Text(text = subtitle, color = c.mut, fontSize = 12.5.sp)
            }
        }
        ZixGlassSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    valueText: String = "",
    tint: Color = LocalZixColors.current.ac,
    onClick: () -> Unit
) {
    val c = LocalZixColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(21.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = c.ink, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            if (valueText.isNotBlank()) {
                Text(text = valueText, color = c.mut, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
fun AccountSettingsSubScreen(
    profile: ProfileUi,
    photoUploadState: PhotoUploadUiState,
    profileEditError: String?,
    glassEnabled: Boolean,
    onBack: () -> Unit,
    onUpdateProfile: (String, String, String) -> Unit,
    onUpdateUsername: (String) -> Unit,
    onUpdateBirthdate: (Int, Int, Int) -> Unit,
    onUploadCroppedPhoto: (String) -> Unit,
    onDeletePhoto: () -> Unit,
    onClearErrors: () -> Unit,
    onShowError: (String) -> Unit,
    onRequestPhoneChangeCode: (String, (String?) -> Unit) -> Unit,
    onVerifyPhoneChangeCode: (String, (String?) -> Unit) -> Unit
) {
    val c = LocalZixColors.current
    var firstName by remember(profile.firstName) { mutableStateOf(profile.firstName) }
    var lastName by remember(profile.lastName) { mutableStateOf(profile.lastName) }
    var username by remember(profile.username) { mutableStateOf(profile.username) }
    var bio by remember(profile.bio) { mutableStateOf(profile.bio) }
    var bDay by remember(profile.birthDay) { mutableStateOf(if (profile.birthDay > 0) profile.birthDay.toString() else "") }
    var bMonth by remember(profile.birthMonth) { mutableStateOf(if (profile.birthMonth > 0) profile.birthMonth.toString() else "") }
    var bYear by remember(profile.birthYear) { mutableStateOf(if (profile.birthYear > 0) profile.birthYear.toString() else "") }

    var showPhoneChangeDialog by remember { mutableStateOf(false) }
    var pendingCropUri by remember { mutableStateOf<Uri?>(null) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            onClearErrors()
            pendingCropUri = uri
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        SettingsSubScreenScaffold(
            title = "חשבון ופרופיל",
            glassEnabled = glassEnabled,
            onBack = onBack
        ) {
            item {
                SettingsGroupCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ZixAvatar(
                            title = profile.fullName,
                            initials = profile.initials,
                            avatarPath = profile.avatarPath,
                            colorIndex = 1,
                            size = 64.dp,
                            fontSizeSp = 24
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(profile.fullName.ifBlank { "החשבון שלי" }, color = c.ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            Text(profile.phone.ifBlank { "ללא מספר" }, color = c.mut, fontSize = 13.5.sp)
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp), horizontalAlignment = Alignment.End) {
                            ZixGlassButton(
                                text = "תמונה",
                                icon = Icons.Rounded.CameraAlt,
                                onClick = {
                                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }
                            )
                            if (!profile.avatarPath.isNullOrBlank()) {
                                ZixGlassButton(
                                    text = "הסר תמונה",
                                    onClick = onDeletePhoto,
                                    style = ZixGlassButtonStyle.Destructive
                                )
                            }
                        }
                    }

                    if (photoUploadState.isUploading) {
                        LinearProgressIndicator(
                            progress = { photoUploadState.progress.coerceIn(0.05f, 1f) },
                            color = c.ac,
                            trackColor = c.acs,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                        Text(
                            text = "מעלה תמונה (${(photoUploadState.progress * 100).toInt()}%)...",
                            color = c.mut,
                            fontSize = 12.sp
                        )
                    }

                    val visibleError = photoUploadState.errorMessage ?: profileEditError
                    if (!visibleError.isNullOrBlank()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(ZixDangerRed.copy(alpha = 0.12f))
                                .clickable { onClearErrors() }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(visibleError, color = ZixDangerRed, fontSize = 12.5.sp, modifier = Modifier.weight(1f))
                            Text("סגור", color = ZixDangerRed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

        item {
            SettingsGroupCard(title = "פרטים אישיים") {
                OutlinedTextField(
                    value = firstName,
                    onValueChange = { firstName = it },
                    label = { Text("שם פרטי") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = lastName,
                    onValueChange = { lastName = it },
                    label = { Text("שם משפחה") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it },
                    label = { Text("אודות / ביו") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                ZixGlassButton(
                    text = "שמור שם וביו",
                    onClick = { onUpdateProfile(firstName, lastName, bio) },
                    modifier = Modifier.fillMaxWidth(),
                    style = ZixGlassButtonStyle.Accent
                )
            }
        }

        item {
            SettingsGroupCard(title = "שם משתמש") {
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("שם משתמש (באנגלית)") },
                    prefix = { Text("@") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                ZixGlassButton(
                    text = "עדכן שם משתמש",
                    onClick = { onUpdateUsername(username) },
                    modifier = Modifier.fillMaxWidth(),
                    style = ZixGlassButtonStyle.Accent
                )
            }
        }

        item {
            SettingsGroupCard(title = "תאריך לידה") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = bDay,
                        onValueChange = { bDay = it.filter { ch -> ch.isDigit() }.take(2) },
                        label = { Text("יום") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = bMonth,
                        onValueChange = { bMonth = it.filter { ch -> ch.isDigit() }.take(2) },
                        label = { Text("חודש") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = bYear,
                        onValueChange = { bYear = it.filter { ch -> ch.isDigit() }.take(4) },
                        label = { Text("שנה") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1.3f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ZixGlassButton(
                        text = "שמור תאריך לידה",
                        onClick = {
                            onUpdateBirthdate(bDay.toIntOrNull() ?: 0, bMonth.toIntOrNull() ?: 0, bYear.toIntOrNull() ?: 0)
                        },
                        modifier = Modifier.weight(1f),
                        style = ZixGlassButtonStyle.Accent
                    )
                    ZixGlassButton(
                        text = "הסר",
                        onClick = {
                            bDay = ""; bMonth = ""; bYear = ""
                            onUpdateBirthdate(0, 0, 0)
                        }
                    )
                }
            }
        }

        item {
            SettingsGroupCard(title = "מספר טלפון") {
                Text(
                    text = "מספר נוכחי: ${profile.phone.ifBlank { "לא ידוע" }}",
                    color = c.ink,
                    fontSize = 14.5.sp
                )
                ZixGlassButton(
                    text = "החלף מספר טלפון",
                    onClick = { showPhoneChangeDialog = true },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (showPhoneChangeDialog) {
        var stepCode by remember { mutableStateOf(false) }
        var newPhone by remember { mutableStateOf("") }
        var code by remember { mutableStateOf("") }
        var errorMsg by remember { mutableStateOf<String?>(null) }
        var busy by remember { mutableStateOf(false) }

        ZixGlassDialog(onDismiss = { showPhoneChangeDialog = false }) {
            Text("החלפת מספר טלפון", color = c.ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!stepCode) {
                        Text("הזן מספר חדש בפורמט בינלאומי (למשל +972501234567):", color = c.mut, fontSize = 13.sp)
                        OutlinedTextField(
                            value = newPhone,
                            onValueChange = { newPhone = it },
                            label = { Text("מספר חדש") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Text("הזן את קוד האימות שנשלח אל $newPhone:", color = c.mut, fontSize = 13.sp)
                        OutlinedTextField(
                            value = code,
                            onValueChange = { code = it },
                            label = { Text("קוד אימות") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                errorMsg?.let { Text(it, color = ZixDangerRed, fontSize = 12.5.sp) }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ZixGlassButton(
                    text = "ביטול",
                    onClick = { showPhoneChangeDialog = false },
                    modifier = Modifier.weight(1f),
                    useBackdrop = false
                )
                ZixGlassButton(
                    text = if (stepCode) "אמת מספר" else "שלח קוד",
                    enabled = !busy,
                    onClick = {
                        busy = true
                        errorMsg = null
                        if (!stepCode) {
                            onRequestPhoneChangeCode(newPhone) { err ->
                                busy = false
                                if (err == null) stepCode = true else errorMsg = err
                            }
                        } else {
                            onVerifyPhoneChangeCode(code) { err ->
                                busy = false
                                if (err == null) showPhoneChangeDialog = false else errorMsg = err
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
                    style = ZixGlassButtonStyle.Accent,
                    useBackdrop = false
                )
            }
        }
    }

        pendingCropUri?.let { uri ->
            ImageCropOverlay(
                sourceUri = uri,
                title = "חיתוך תמונת פרופיל",
                circularMask = true,
                onCancel = { pendingCropUri = null },
                onCropped = { path ->
                    pendingCropUri = null
                    onUploadCroppedPhoto(path)
                },
                onError = { msg ->
                    pendingCropUri = null
                    onShowError(msg)
                }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChatAppearanceSubScreen(
    prefs: ZixPrefsState,
    glassEnabled: Boolean,
    onBack: () -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onToggleFeature: (Int, Boolean) -> Unit,
    onSetWallpaper: (Int) -> Unit,
    onPickWallpaperUri: (Uri) -> Unit = {},
    onSetFontScale: (Float) -> Unit,
    onSetAnimations: (Boolean) -> Unit,
    onSetInAppBrowser: (Boolean) -> Unit,
    onSetSendByEnter: (Boolean) -> Unit,
    onOpenZixDesignPanel: () -> Unit = {},
    // Liquid-glass tuning, wired like GlassLabScreen: values are read
    // from prefs.glass* and every change is persisted by the caller
    // (MainActivity passes viewModel::setGlass*).
    onSetGlassIntensity: (Float) -> Unit = {},
    onSetGlassRefraction: (Float) -> Unit = {},
    onSetGlassBlur: (Float) -> Unit = {},
    onSetGlassRim: (Float) -> Unit = {},
    onSetGlassClear: (Boolean) -> Unit = {},
    onSetGlassPerformance: (Boolean) -> Unit = {}
) {
    val c = LocalZixColors.current
    val autoNight = prefs.featureStates.getOrElse(ZixFeaturesCatalog.IDX_AUTO_NIGHT) { true }
    val customAccent = prefs.featureStates.getOrElse(ZixFeaturesCatalog.IDX_CUSTOM_ACCENT) { true }
    val roundedBubbles = prefs.featureStates.getOrElse(ZixFeaturesCatalog.IDX_ROUNDED_BUBBLES) { true }
    var fontScale by remember(prefs.chatFontSizeScale) { mutableFloatStateOf(prefs.chatFontSizeScale) }
    val pickWallpaperLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onPickWallpaperUri(uri)
    }

    SettingsSubScreenScaffold(
        title = "הגדרות הצ’אט ונראות",
        glassEnabled = glassEnabled,
        onBack = onBack
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(c.card)
                    .clickable(onClick = onOpenZixDesignPanel)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .testTag("open_zix_design_panel_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(c.ac),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Image,
                        contentDescription = null,
                        tint = Color.White
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "עיצובים של Zix",
                            color = c.ink,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        ZixByBadge()
                    }
                    Text(
                        text = "רקעי וידאו, טפט חי, בועות מונפשות ועיצוב פרטי מתקדם",
                        color = c.mut,
                        fontSize = 12.5.sp
                    )
                }
            }
        }

        item {
            SettingsGroupCard(title = "ערכת נושא ומצב לילה") {
                listOf(
                    ThemeMode.SYSTEM to "אוטומטי (לפי המערכת)",
                    ThemeMode.LIGHT to "מצב בהיר",
                    ThemeMode.DARK to "מצב כהה"
                ).forEach { (mode, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectThemeMode(mode) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ZixGlassRadioButton(selected = prefs.themeMode == mode, onClick = { onSelectThemeMode(mode) })
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = label, color = c.ink, fontSize = 14.5.sp)
                    }
                }
                SettingsToggleRow(
                    title = "מצב לילה אוטומטי",
                    subtitle = "מעקב אוטומטי אחר מצב כהה של המכשיר במצב מערכת",
                    checked = autoNight,
                    onCheckedChange = { onToggleFeature(ZixFeaturesCatalog.IDX_AUTO_NIGHT, it) }
                )
                SettingsToggleRow(
                    title = "צבע הדגשה כחול של Zix",
                    subtitle = "כבוי משתמש באינדיגו",
                    checked = customAccent,
                    onCheckedChange = { onToggleFeature(ZixFeaturesCatalog.IDX_CUSTOM_ACCENT, it) }
                )
            }
        }

        item {
            LiquidGlassAppearanceCard(
                prefs = prefs,
                onSetGlassIntensity = onSetGlassIntensity,
                onSetGlassRefraction = onSetGlassRefraction,
                onSetGlassBlur = onSetGlassBlur,
                onSetGlassRim = onSetGlassRim,
                onSetGlassClear = onSetGlassClear,
                onSetGlassPerformance = onSetGlassPerformance
            )
        }

        item {
            SettingsGroupCard(title = "טפט צ’אט") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    com.example.ui.theme.ZixChatWallpaperPresets.forEach { preset ->
                        val sel = prefs.chatWallpaperId == preset.id
                        val colors = if (c.isDark) preset.darkColors else preset.lightColors
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSetWallpaper(preset.id) }
                                .padding(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.firstOrNull() ?: c.card)
                                    .border(if (sel) 2.5.dp else 1.dp, if (sel) c.ac else c.line, RoundedCornerShape(14.dp))
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(preset.label, color = if (sel) c.ac else c.mut, fontSize = 11.5.sp)
                        }
                    }
                    val customSelected = prefs.chatWallpaperId == -1 && prefs.customWallpaperPath.isNotBlank()
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                pickWallpaperLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                            .padding(4.dp)
                            .testTag("pick_custom_wallpaper_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(c.acs)
                                .border(if (customSelected) 2.5.dp else 1.dp, if (customSelected) c.ac else c.line, RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (customSelected) {
                                AsyncImage(
                                    model = prefs.customWallpaperPath,
                                    contentDescription = "טפט מותאם",
                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(Icons.Rounded.Image, contentDescription = "בחר תמונה", tint = c.ac)
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("תמונה שלי", color = if (customSelected) c.ac else c.mut, fontSize = 11.5.sp)
                    }
                }
            }
        }

        item {
            SettingsGroupCard(title = "גודל טקסט ובועות") {
                Text(
                    text = "גודל טקסט בצ’אט: ${(fontScale * 100).toInt()}%",
                    color = c.ink,
                    fontSize = (15f * fontScale).sp
                )
                ZixGlassSlider(
                    value = fontScale,
                    onValueChange = { fontScale = it },
                    onValueChangeFinished = { onSetFontScale(fontScale) },
                    valueRange = 0.85f..1.35f
                )
                SettingsToggleRow(
                    title = "פינות בועות מעוגלות",
                    subtitle = "כבוי מציג בועות במראה קומפקטי וחד יותר",
                    checked = roundedBubbles,
                    onCheckedChange = { onToggleFeature(ZixFeaturesCatalog.IDX_ROUNDED_BUBBLES, it) }
                )
            }
        }

        item {
            SettingsGroupCard(title = "התנהגות והנפשות") {
                SettingsToggleRow(
                    title = "הנפשות ומעברים",
                    checked = prefs.animationsEnabled,
                    onCheckedChange = onSetAnimations
                )
                SettingsToggleRow(
                    title = "דפדפן פנימי לקישורים",
                    subtitle = "פתיחת קישורים ישירות דרך מערכת הדפדפן",
                    checked = prefs.inAppBrowser,
                    onCheckedChange = onSetInAppBrowser
                )
                SettingsToggleRow(
                    title = "שליחה באמצעות מקש Enter",
                    subtitle = "לחיצה על Enter במקלדת שולחת את ההודעה",
                    checked = prefs.sendByEnter,
                    onCheckedChange = onSetSendByEnter
                )
            }
        }
    }
}

@Composable
fun PrivacySecuritySubScreen(
    privacyRules: Map<PrivacyScopeType, PrivacyRuleChoice>,
    blockedSenders: List<BlockedSenderUi>,
    twoStepState: TwoStepStateUi,
    autoDeleteSeconds: Int,
    hasPasscode: Boolean,
    biometricLockEnabled: Boolean,
    lockTimeoutSec: Int,
    hideInRecents: Boolean,
    contacts: List<ContactUi>,
    reportingConsentEnabled: Boolean = false,
    reportingEmail: String = "",
    firebaseSignedInEmail: String? = null,
    isReportingBusy: Boolean = false,
    glassEnabled: Boolean,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onSetPrivacyRule: (PrivacyScopeType, PrivacyRuleChoice) -> Unit,
    onUnblockSender: (BlockedSenderUi) -> Unit,
    onBlockUser: (Long) -> Unit,
    onUpdateTwoStep: (String, String, String, String, (String?) -> Unit) -> Unit,
    onSetAutoDeleteSeconds: (Int) -> Unit,
    onSetupOrUpdatePasscode: (currentPin: String?, newPin: String, onResult: (String?) -> Unit) -> Unit,
    onSetBiometricLock: (Boolean) -> Unit,
    onSetLockTimeoutSec: (Int) -> Unit,
    onSetHideInRecents: (Boolean) -> Unit,
    onLockNow: () -> Unit,
    onOpenDevices: () -> Unit,
    onToggleReportingConsent: (enabled: Boolean, email: String) -> Unit = { _, _ -> },
    onSaveReportingEmail: (email: String) -> Unit = {},
    onDeleteServerTelemetry: () -> Unit = {},
    ghostReadMode: Boolean = false,
    onSetGhostReadMode: (Boolean) -> Unit = {}
) {
    val c = LocalZixColors.current
    val context = LocalContext.current
    val biometricAvailability = remember(context) { AppLockManager.biometricAvailability(context) }
    var reportingEmailDraft by remember(reportingEmail) { mutableStateOf(reportingEmail) }
    LaunchedEffect(Unit) { onRefresh() }

    var editingPrivacyScope by remember { mutableStateOf<PrivacyScopeType?>(null) }
    var showBlockedDialog by remember { mutableStateOf(false) }
    var showAutoDeleteDialog by remember { mutableStateOf(false) }
    var showPasscodeDialog by remember { mutableStateOf(false) }
    var showLockTimeoutDialog by remember { mutableStateOf(false) }
    var showTwoStepDialog by remember { mutableStateOf(false) }

    SettingsSubScreenScaffold(
        title = "פרטיות ואבטחה",
        glassEnabled = glassEnabled,
        onBack = onBack
    ) {
        item {
            SettingsGroupCard(title = "נעילת אפליקציה ואבטחה") {
                SettingsActionRow(
                    icon = Icons.Rounded.Pin,
                    title = "קוד נעילה לאפליקציה (PIN 4 ספרות)",
                    valueText = if (hasPasscode) "פעיל (מוצפן)" else "כבוי",
                    onClick = { showPasscodeDialog = true }
                )

                if (hasPasscode) {
                    HorizontalDivider(color = c.line)
                    if (biometricAvailability == BiometricAvailability.AVAILABLE) {
                        SettingsToggleRow(
                            title = "שחרור נעילה באמצעות טביעת אצבע",
                            subtitle = "פתיחה מהירה בעזרת חיישן ביומטרי (עם חזרה ל-PIN)",
                            checked = biometricLockEnabled,
                            onCheckedChange = onSetBiometricLock,
                            modifier = Modifier.testTag("biometric_lock_toggle")
                        )
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                                .testTag("biometric_unavailable_notice"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Fingerprint,
                                contentDescription = null,
                                tint = c.mut,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "טביעת אצבע אינה זמינה",
                                    color = c.ink,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = AppLockManager.biometricUnavailableReason(biometricAvailability),
                                    color = c.mut,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = c.line)
                    SettingsActionRow(
                        icon = Icons.Rounded.Timer,
                        title = "נעילה אוטומטית ברקע",
                        valueText = AppLockManager.formatTimeoutLabel(lockTimeoutSec),
                        onClick = { showLockTimeoutDialog = true }
                    )

                    HorizontalDivider(color = c.line)
                    SettingsToggleRow(
                        title = "הסתר תוכן באפליקציות אחרונות",
                        subtitle = "חוסם תצוגה מקדימה וצילומי מסך במעבר בין אפליקציות",
                        checked = hideInRecents,
                        onCheckedChange = onSetHideInRecents,
                        modifier = Modifier.testTag("hide_in_recents_toggle")
                    )

                    HorizontalDivider(color = c.line)
                    SettingsActionRow(
                        icon = Icons.Rounded.Lock,
                        title = "נעל את האפליקציה עכשיו",
                        valueText = "נעל מיידית",
                        onClick = onLockNow
                    )
                }

                HorizontalDivider(color = c.line)
                SettingsToggleRow(
                    title = "קריאה בלי לסמן כנקרא",
                    subtitle = "פתיחת צ׳אט לא תסמן הודעות כנקראו לצד השני",
                    checked = ghostReadMode,
                    onCheckedChange = onSetGhostReadMode,
                    modifier = Modifier.testTag("ghost_read_toggle")
                )
                HorizontalDivider(color = c.line)
                SettingsActionRow(
                    icon = Icons.Rounded.Security,
                    title = "אימות דו-שלבי (סיסמת ענן)",
                    valueText = if (twoStepState.hasPassword) "פעיל (רמז: ${twoStepState.passwordHint.ifBlank { "אין" }})" else "כבוי",
                    onClick = { showTwoStepDialog = true }
                )
                HorizontalDivider(color = c.line)
                SettingsActionRow(
                    icon = Icons.Rounded.VisibilityOff,
                    title = "מחיקה אוטומטית של הודעות",
                    valueText = formatAutoDeleteLabel(autoDeleteSeconds),
                    onClick = { showAutoDeleteDialog = true }
                )
                HorizontalDivider(color = c.line)
                SettingsActionRow(
                    icon = Icons.Rounded.Block,
                    title = "משתמשים חסומים",
                    valueText = "${blockedSenders.size} חסומים",
                    onClick = { showBlockedDialog = true }
                )
                HorizontalDivider(color = c.line)
                SettingsActionRow(
                    icon = Icons.Rounded.Devices,
                    title = "מכשירים מחוברים וסריקת QR",
                    valueText = "ניהול חיבורים פעילים",
                    onClick = onOpenDevices
                )
            }
        }

        item {
            SettingsGroupCard(title = "מי יכול לראות ולפנות אליי (TDLib)") {
                PrivacyScopeType.entries.forEachIndexed { idx, scope ->
                    val currentChoice = privacyRules[scope] ?: PrivacyRuleChoice.CONTACTS
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { editingPrivacyScope = scope }
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(scope.label, color = c.ink, fontSize = 14.5.sp, modifier = Modifier.weight(1f))
                        Text(currentChoice.label, color = c.ac, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                    }
                    if (idx < PrivacyScopeType.entries.lastIndex) {
                        HorizontalDivider(color = c.line)
                    }
                }
            }
        }

        item {
            SettingsGroupCard(title = "חיבור גוגל ועדכונים ל-Zix") {
                Text(
                    text = "חיבור גוגל מהיר הוא חובה לשימוש באפליקציה, כדי שנוכל לתת עדכונים, לשפר את האפליקציה ולהתקשר איתכם כמו שצריך. נשלחים רק מזהה טלגרם, שם, שם משתמש, מייל Google, גרסת אפליקציה, זמן חיבור אחרון ואסימון התראות. הודעות, אנשי קשר ומספרי טלפון לא נשלחים לעולם.",
                    color = c.mut,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp
                )
                if (!firebaseSignedInEmail.isNullOrBlank()) {
                    Text(
                        text = "מחובר לענן כ: $firebaseSignedInEmail",
                        color = c.ac,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                OutlinedTextField(
                    value = reportingEmailDraft,
                    onValueChange = { reportingEmailDraft = it },
                    label = { Text("מייל לעדכונים (אופציונלי)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("privacy_reporting_email_input")
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ZixGlassButton(
                        text = "שמור מייל",
                        enabled = !isReportingBusy,
                        onClick = { onSaveReportingEmail(reportingEmailDraft) },
                        modifier = Modifier.weight(1f),
                        style = ZixGlassButtonStyle.Accent
                    )
                    if (!firebaseSignedInEmail.isNullOrBlank()) {
                        ZixGlassButton(
                            text = "מחק דיווח מהשרת",
                            enabled = !isReportingBusy,
                            onClick = onDeleteServerTelemetry,
                            modifier = Modifier.weight(1f),
                            style = ZixGlassButtonStyle.Destructive
                        )
                    }
                }
            }
        }
    }

    editingPrivacyScope?.let { scope ->
        val current = privacyRules[scope] ?: PrivacyRuleChoice.CONTACTS
        ZixGlassDialog(onDismiss = { editingPrivacyScope = null }) {
            Text(scope.label, color = c.ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            Column {
                    PrivacyRuleChoice.entries.forEach { choice ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    editingPrivacyScope = null
                                    onSetPrivacyRule(scope, choice)
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ZixGlassRadioButton(selected = choice == current, onClick = {
                                editingPrivacyScope = null
                                onSetPrivacyRule(scope, choice)
                            })
                            Text(choice.label, color = c.ink, fontSize = 15.sp)
                        }
                    }
            }
            Spacer(modifier = Modifier.height(16.dp))
            ZixGlassButton(
                text = "סגור",
                onClick = { editingPrivacyScope = null },
                modifier = Modifier.fillMaxWidth(),
                style = ZixGlassButtonStyle.Accent,
                useBackdrop = false
            )
        }
    }

    if (showAutoDeleteDialog) {
        val options = listOf(0 to "כבוי", 86400 to "יום אחד", 604800 to "שבוע אחד", 2592000 to "חודש אחד", 31536000 to "שנה אחת")
        ZixGlassDialog(onDismiss = { showAutoDeleteDialog = false }) {
            Text("מחיקה אוטומטית כברירת מחדל", color = c.ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            Column {
                    options.forEach { (sec, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    showAutoDeleteDialog = false
                                    onSetAutoDeleteSeconds(sec)
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ZixGlassRadioButton(selected = autoDeleteSeconds == sec, onClick = {
                                showAutoDeleteDialog = false
                                onSetAutoDeleteSeconds(sec)
                            })
                            Text(label, color = c.ink, fontSize = 15.sp)
                        }
                    }
            }
            Spacer(modifier = Modifier.height(16.dp))
            ZixGlassButton(
                text = "סגור",
                onClick = { showAutoDeleteDialog = false },
                modifier = Modifier.fillMaxWidth(),
                style = ZixGlassButtonStyle.Accent,
                useBackdrop = false
            )
        }
    }

    if (showPasscodeDialog) {
        var currentPin by remember { mutableStateOf("") }
        var newPin by remember { mutableStateOf("") }
        var confirmPin by remember { mutableStateOf("") }
        var pinError by remember { mutableStateOf<String?>(null) }
        var busy by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { if (!busy) showPasscodeDialog = false },
            containerColor = c.card,
            title = {
                Text(
                    text = if (hasPasscode) "ניהול קוד נעילה" else "הגדרת קוד נעילה",
                    color = c.ink,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (hasPasscode) {
                            "הזן את הקוד הנוכחי כדי להחליף לקוד בן 4 ספרות או לבטל את הנעילה."
                        } else {
                            "בחר קוד בן 4 ספרות. הקוד נשמר במכשיר בצורה מגובבת ומאובטחת."
                        },
                        color = c.mut,
                        fontSize = 13.sp
                    )
                    if (hasPasscode) {
                        OutlinedTextField(
                            value = currentPin,
                            onValueChange = {
                                pinError = null
                                currentPin = it.filter { ch -> ch.isDigit() }.take(4)
                            },
                            label = { Text("קוד נוכחי (4 ספרות)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("passcode_setup_current_input")
                        )
                    }
                    OutlinedTextField(
                        value = newPin,
                        onValueChange = {
                            pinError = null
                            newPin = it.filter { ch -> ch.isDigit() }.take(4)
                        },
                        label = { Text(if (hasPasscode) "קוד חדש (4 ספרות)" else "קוד PIN (4 ספרות)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("passcode_setup_new_input")
                    )
                    OutlinedTextField(
                        value = confirmPin,
                        onValueChange = {
                            pinError = null
                            confirmPin = it.filter { ch -> ch.isDigit() }.take(4)
                        },
                        label = { Text("אימות קוד חדש") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("passcode_setup_confirm_input")
                    )
                    pinError?.let { err ->
                        Text(text = err, color = ZixDangerRed, fontSize = 12.5.sp)
                    }
                }
            },
            confirmButton = {
                ZixGlassButton(
                    text = if (hasPasscode) "עדכן קוד" else "הפעל קוד",
                    enabled = !busy && newPin.length == 4 && (!hasPasscode || currentPin.length == 4),
                    onClick = {
                        if (newPin != confirmPin) {
                            pinError = "הקודים החדשים אינם תואמים"
                        } else {
                            busy = true
                            onSetupOrUpdatePasscode(if (hasPasscode) currentPin else null, newPin) { err ->
                                busy = false
                                if (err == null) showPasscodeDialog = false else pinError = err
                            }
                        }
                    },
                    style = ZixGlassButtonStyle.Accent,
                    useBackdrop = false
                )
            },
            dismissButton = {
                if (hasPasscode) {
                    ZixGlassButton(
                        text = "בטל נעילה",
                        enabled = !busy && currentPin.length == 4,
                        onClick = {
                            busy = true
                            onSetupOrUpdatePasscode(currentPin, "") { err ->
                                busy = false
                                if (err == null) showPasscodeDialog = false else pinError = err
                            }
                        },
                        style = ZixGlassButtonStyle.Destructive,
                        useBackdrop = false
                    )
                } else {
                    ZixGlassButton(
                        text = "ביטול",
                        onClick = { showPasscodeDialog = false },
                        useBackdrop = false
                    )
                }
            }
        )
    }

    if (showLockTimeoutDialog) {
        ZixGlassDialog(onDismiss = { showLockTimeoutDialog = false }) {
            Text("נעילה אוטומטית ברקע", color = c.ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            Column {
                    AppLockManager.TIMEOUT_OPTIONS.forEach { (sec, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onSetLockTimeoutSec(sec)
                                    showLockTimeoutDialog = false
                                }
                                .padding(vertical = 6.dp)
                                .testTag("lock_timeout_option_$sec"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ZixGlassRadioButton(
                                selected = lockTimeoutSec == sec,
                                onClick = {
                                    onSetLockTimeoutSec(sec)
                                    showLockTimeoutDialog = false
                                }
                            )
                            Text(label, color = c.ink, fontSize = 14.5.sp)
                        }
                    }
            }
            Spacer(modifier = Modifier.height(16.dp))
            ZixGlassButton(
                text = "סגור",
                onClick = { showLockTimeoutDialog = false },
                modifier = Modifier.fillMaxWidth(),
                style = ZixGlassButtonStyle.Accent,
                useBackdrop = false
            )
        }
    }

    if (showTwoStepDialog) {
        var oldPass by remember { mutableStateOf("") }
        var newPass by remember { mutableStateOf("") }
        var hint by remember { mutableStateOf(twoStepState.passwordHint) }
        var email by remember { mutableStateOf("") }
        var errMsg by remember { mutableStateOf<String?>(null) }

        ZixGlassDialog(onDismiss = { showTwoStepDialog = false }) {
            Text("אימות דו-שלבי (TDLib)", color = c.ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (twoStepState.hasPassword) {
                        OutlinedTextField(
                            value = oldPass,
                            onValueChange = { oldPass = it },
                            label = { Text("סיסמה נוכחית") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    OutlinedTextField(
                        value = newPass,
                        onValueChange = { newPass = it },
                        label = { Text(if (twoStepState.hasPassword) "סיסמה חדשה (ריק להסרה)" else "סיסמה חדשה") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = hint,
                        onValueChange = { hint = it },
                        label = { Text("רמז לסיסמה (רשות)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("דוא״ל לשחזור (רשות)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                errMsg?.let { Text(it, color = ZixDangerRed, fontSize = 12.5.sp) }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ZixGlassButton(
                    text = "ביטול",
                    onClick = { showTwoStepDialog = false },
                    modifier = Modifier.weight(1f),
                    useBackdrop = false
                )
                ZixGlassButton(
                    text = "שמור",
                    onClick = {
                        onUpdateTwoStep(oldPass, newPass, hint, email) { err ->
                            if (err == null) showTwoStepDialog = false else errMsg = err
                        }
                    },
                    modifier = Modifier.weight(1f),
                    style = ZixGlassButtonStyle.Accent,
                    useBackdrop = false
                )
            }
        }
    }

    if (showBlockedDialog) {
        var blockPickerOpen by remember { mutableStateOf(false) }
        ZixGlassDialog(onDismiss = { showBlockedDialog = false }) {
            Text("משתמשים חסומים (${blockedSenders.size})", color = c.ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ZixGlassButton(
                        text = "חסום איש קשר",
                        onClick = { blockPickerOpen = true },
                        modifier = Modifier.fillMaxWidth(),
                        useBackdrop = false
                    )
                    if (blockedSenders.isEmpty()) {
                        Text("אין משתמשים חסומים", color = c.mut)
                    } else {
                        blockedSenders.take(15).forEach { b ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(b.title, color = c.ink, fontSize = 14.sp, modifier = Modifier.weight(1f))
                                ZixGlassButton(
                                    text = "שחרר",
                                    onClick = { onUnblockSender(b) },
                                    useBackdrop = false
                                )
                            }
                        }
                    }
            }
            Spacer(modifier = Modifier.height(16.dp))
            ZixGlassButton(
                text = "סגור",
                onClick = { showBlockedDialog = false },
                modifier = Modifier.fillMaxWidth(),
                style = ZixGlassButtonStyle.Accent,
                useBackdrop = false
            )
        }
        if (blockPickerOpen) {
            ContactPickerDialog(
                contacts = contacts,
                onDismiss = { blockPickerOpen = false },
                onSelectContact = { contact ->
                    blockPickerOpen = false
                    onBlockUser(contact.userId)
                }
            )
        }
    }
}

@Composable
fun DevicesSessionsSubScreen(
    sessions: List<DeviceSessionUi>,
    inactiveTtlDays: Int,
    isLoading: Boolean,
    glassEnabled: Boolean,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onOpenQrScanner: () -> Unit,
    onTerminateSession: (Long) -> Unit,
    onTerminateAllOthers: () -> Unit
) {
    val c = LocalZixColors.current
    LaunchedEffect(Unit) { onRefresh() }

    val currentSession = sessions.firstOrNull { it.isCurrent }
    val otherSessions = sessions.filter { !it.isCurrent }

    SettingsSubScreenScaffold(
        title = "מכשירים מחוברים",
        glassEnabled = glassEnabled,
        onBack = onBack
    ) {
        item {
            ZixGlassButton(
                text = "קשר מכשיר שולחני (סריקת QR)",
                icon = Icons.Rounded.QrCodeScanner,
                onClick = onOpenQrScanner,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("devices_scan_qr_button"),
                style = ZixGlassButtonStyle.Accent
            )
        }

        if (isLoading && sessions.isEmpty()) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = c.ac)
                }
            }
        }

        currentSession?.let { cur ->
            item {
                SettingsGroupCard(title = "המכשיר הנוכחי") {
                    Text("${cur.applicationName} ${cur.applicationVersion}", color = c.ink, fontSize = 15.5.sp, fontWeight = FontWeight.Bold)
                    Text("${cur.deviceModel} • ${cur.platform} ${cur.systemVersion}", color = c.mut, fontSize = 13.sp)
                    if (cur.location.isNotBlank()) {
                        Text("${cur.location} • ${cur.ipAddress}", color = c.mut, fontSize = 12.sp)
                    }
                }
            }
        }

        if (otherSessions.isNotEmpty()) {
            item {
                ZixGlassButton(
                    text = "נתק את כל שאר המכשירים (${otherSessions.size})",
                    onClick = onTerminateAllOthers,
                    modifier = Modifier.fillMaxWidth(),
                    style = ZixGlassButtonStyle.Destructive
                )
            }
            items(otherSessions, key = { it.id }) { s ->
                SettingsGroupCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${s.applicationName} ${s.applicationVersion}", color = c.ink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text("${s.deviceModel} • ${s.platform} ${s.systemVersion}", color = c.mut, fontSize = 13.sp)
                            Text("${s.location.ifBlank { s.ipAddress }} • ${s.lastActiveFormatted}", color = c.mut, fontSize = 12.sp)
                        }
                        ZixGlassButton(
                            text = "נתק",
                            onClick = { onTerminateSession(s.id) },
                            style = ZixGlassButtonStyle.Destructive
                        )
                    }
                }
            }
        } else if (!isLoading) {
            item {
                SettingsGroupCard {
                    Text("אין מכשירים אחרים מחוברים לחשבון.", color = c.mut, fontSize = 14.sp)
                }
            }
        }

        if (inactiveTtlDays > 0) {
            item {
                Text(
                    text = "חיבורים לא פעילים מנותקים אוטומטית לאחר $inactiveTtlDays ימים.",
                    color = c.mut,
                    fontSize = 12.5.sp,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
            }
        }
    }
}

private fun formatAutoDeleteLabel(seconds: Int): String = when {
    seconds <= 0 -> "כבוי"
    seconds < 86400 -> "${seconds / 3600} שעות"
    seconds == 86400 -> "יום אחד"
    seconds == 604800 -> "שבוע אחד"
    seconds >= 31536000 -> "שנה אחת"
    seconds >= 2592000 -> "חודש אחד"
    else -> "${seconds / 86400} ימים"
}

/**
 * "זכוכית נוזלית" section of ChatAppearanceSubScreen, wired exactly
 * like GlassLabScreen: values come from ZixPrefsState.glass* and
 * every change goes through the granular callbacks (persisted by
 * ZixPreferencesRepository.setGlass* via the ViewModel). Local state
 * mirrors prefs so the preview reacts instantly while dragging; the
 * preview re-provides [LocalZixGlassSettings] + a recorded backdrop,
 * so capsule / circle / slider refract the colourful gradient with
 * the values being tuned, before the app root even recomposes.
 */
@Composable
private fun LiquidGlassAppearanceCard(
    prefs: ZixPrefsState,
    onSetGlassIntensity: (Float) -> Unit,
    onSetGlassRefraction: (Float) -> Unit,
    onSetGlassBlur: (Float) -> Unit,
    onSetGlassRim: (Float) -> Unit,
    onSetGlassClear: (Boolean) -> Unit,
    onSetGlassPerformance: (Boolean) -> Unit
) {
    val c = LocalZixColors.current
    var intensity by remember(prefs.glassIntensity) { mutableFloatStateOf(prefs.glassIntensity) }
    var refraction by remember(prefs.glassRefraction) { mutableFloatStateOf(prefs.glassRefraction) }
    var blur by remember(prefs.glassBlur) { mutableFloatStateOf(prefs.glassBlur) }
    var rim by remember(prefs.glassRim) { mutableFloatStateOf(prefs.glassRim) }
    var clear by remember(prefs.glassClear) { mutableStateOf(prefs.glassClear) }
    var performance by remember(prefs.glassPerformance) { mutableStateOf(prefs.glassPerformance) }
    var previewValue by remember { mutableFloatStateOf(0.6f) }
    val backdrop = rememberZixBackdropState()

    SettingsGroupCard(title = "זכוכית נוזלית") {
        Text(
            text = "כוונון הזכוכית בכל האפליקציה — התצוגה המקדימה מתעדכנת מיד",
            color = c.mut,
            fontSize = 12.5.sp
        )

        // Live preview: colourful gradient recorded as the backdrop,
        // glass capsule + circle + slider floating over it.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
                .clip(RoundedCornerShape(20.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zixBackdropSource(backdrop)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF1D4ED8),
                                Color(0xFF7C3AED),
                                Color(0xFFDB2777),
                                Color(0xFFF59E0B)
                            )
                        )
                    )
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        color = Color(0xFF22D3EE).copy(alpha = 0.55f),
                        radius = size.minDimension * 0.55f,
                        center = Offset(size.width * 0.10f, size.height * 0.15f)
                    )
                    drawCircle(
                        color = Color(0xFFFACC15).copy(alpha = 0.55f),
                        radius = size.minDimension * 0.45f,
                        center = Offset(size.width * 0.92f, size.height * 0.30f)
                    )
                    drawCircle(
                        color = Color(0xFF34D399).copy(alpha = 0.55f),
                        radius = size.minDimension * 0.60f,
                        center = Offset(size.width * 0.22f, size.height * 0.95f)
                    )
                    drawCircle(
                        color = Color(0xFFF472B6).copy(alpha = 0.55f),
                        radius = size.minDimension * 0.40f,
                        center = Offset(size.width * 0.88f, size.height * 0.92f)
                    )
                }
            }
            CompositionLocalProvider(
                LocalZixBackdrop provides backdrop,
                LocalZixGlassSettings provides ZixGlassSettings(
                    intensity = intensity,
                    refraction = refraction,
                    blur = blur,
                    rim = rim,
                    clear = clear,
                    performance = performance
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ZixGlassCapsule(
                            modifier = Modifier.weight(1f),
                            backdrop = backdrop
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "זכוכית נוזלית",
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        ZixGlassIconButton(
                            icon = Icons.Rounded.Favorite,
                            contentDescription = "תצוגה מקדימה של זכוכית",
                            onClick = {},
                            backdrop = backdrop
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    ZixGlassSlider(
                        value = previewValue,
                        onValueChange = { previewValue = it },
                        backdrop = backdrop
                    )
                }
            }
        }

        // Preview locally while dragging; persist only on drag end so
        // every finger move is not a DataStore write + root recompose.
        LiquidGlassSliderRow(
            label = "עוצמה כללית",
            value = intensity,
            onValueChange = { intensity = it },
            onValueChangeFinished = { onSetGlassIntensity(intensity) }
        )
        LiquidGlassSliderRow(
            label = "שבירת אור",
            value = refraction,
            onValueChange = { refraction = it },
            onValueChangeFinished = { onSetGlassRefraction(refraction) }
        )
        LiquidGlassSliderRow(
            label = "טשטוש",
            value = blur,
            onValueChange = { blur = it },
            onValueChangeFinished = { onSetGlassBlur(blur) }
        )
        LiquidGlassSliderRow(
            label = "הברקת שוליים",
            value = rim,
            onValueChange = { rim = it },
            onValueChangeFinished = { onSetGlassRim(rim) }
        )

        Text(
            text = "סוג זכוכית",
            color = c.ink,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium
        )
        ZixGlassSegmented(
            options = listOf("Regular", "Clear"),
            selectedIndex = if (clear) 1 else 0,
            onSelect = {
                clear = it == 1
                onSetGlassClear(it == 1)
            }
        )
        SettingsToggleRow(
            title = "מצב ביצועים (Performance)",
            subtitle = "בלי דגימת רקע — גוון ושפה בלבד, הכי זול",
            checked = performance,
            onCheckedChange = {
                performance = it
                onSetGlassPerformance(it)
            }
        )
    }
}

@Composable
private fun LiquidGlassSliderRow(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: (() -> Unit)? = null
) {
    val c = LocalZixColors.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            color = c.ink,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "${(value * 100).toInt()}%",
            color = c.mut,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
    ZixGlassSlider(
        value = value,
        onValueChange = onValueChange,
        valueRange = 0f..1.5f,
        onValueChangeFinished = onValueChangeFinished
    )
}
