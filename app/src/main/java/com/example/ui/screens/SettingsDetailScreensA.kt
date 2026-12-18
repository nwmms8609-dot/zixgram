package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.ui.components.ImageCropOverlay
import com.example.ui.components.ZixAvatar
import com.example.ui.theme.LocalZixColors
import com.example.ui.theme.ZixBlueButton
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.ZixAccentBlue
import com.example.ui.theme.ZixDangerRed

@Composable
fun SettingsSubScreenScaffold(
    title: String,
    glassEnabled: Boolean,
    onBack: () -> Unit,
    trailingAction: (@Composable () -> Unit)? = null,
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit
) {
    BackHandler { onBack() }
    val c = LocalZixColors.current
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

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

@Composable
fun SettingsGroupCard(
    title: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = LocalZixColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(c.card)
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
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = c.ac)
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
                            OutlinedButton(
                                onClick = {
                                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }
                            ) {
                                Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("תמונה", fontSize = 13.sp)
                            }
                            if (!profile.avatarPath.isNullOrBlank()) {
                                TextButton(onClick = onDeletePhoto) {
                                    Text("הסר תמונה", color = ZixDangerRed, fontSize = 12.sp)
                                }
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
                Button(
                    onClick = { onUpdateProfile(firstName, lastName, bio) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ZixBlueButton),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("שמור שם וביו", color = Color.White)
                }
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
                Button(
                    onClick = { onUpdateUsername(username) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ZixBlueButton),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("עדכן שם משתמש", color = Color.White)
                }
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
                    Button(
                        onClick = {
                            onUpdateBirthdate(bDay.toIntOrNull() ?: 0, bMonth.toIntOrNull() ?: 0, bYear.toIntOrNull() ?: 0)
                        },
                        shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ZixBlueButton),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("שמור תאריך לידה", color = Color.White)
                    }
                    OutlinedButton(
                        onClick = {
                            bDay = ""; bMonth = ""; bYear = ""
                            onUpdateBirthdate(0, 0, 0)
                        }
                    ) {
                        Text("הסר")
                    }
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
                OutlinedButton(
                    onClick = { showPhoneChangeDialog = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("החלף מספר טלפון")
                }
            }
        }
    }

    if (showPhoneChangeDialog) {
        var stepCode by remember { mutableStateOf(false) }
        var newPhone by remember { mutableStateOf("") }
        var code by remember { mutableStateOf("") }
        var errorMsg by remember { mutableStateOf<String?>(null) }
        var busy by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showPhoneChangeDialog = false },
            containerColor = c.card,
            title = { Text("החלפת מספר טלפון", color = c.ink, fontWeight = FontWeight.Bold) },
            text = {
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
            },
            confirmButton = {
                TextButton(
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
                    }
                ) {
                    Text(if (stepCode) "אמת מספר" else "שלח קוד", color = c.ac, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPhoneChangeDialog = false }) { Text("ביטול", color = c.mut) }
            }
        )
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
    onOpenZixDesignPanel: () -> Unit = {}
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
                        RadioButton(selected = prefs.themeMode == mode, onClick = { onSelectThemeMode(mode) })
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
                Slider(
                    value = fontScale,
                    onValueChange = { fontScale = it },
                    onValueChangeFinished = { onSetFontScale(fontScale) },
                    valueRange = 0.85f..1.35f,
                    colors = SliderDefaults.colors(thumbColor = c.ac, activeTrackColor = c.ac)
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
    onDeleteServerTelemetry: () -> Unit = {}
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
            SettingsGroupCard(title = "דיווח שימוש ועדכונים ל-Zix") {
                SettingsToggleRow(
                    title = "שתף מידע בסיסי עם צוות Zix",
                    subtitle = "שולח רק מזהה טלגרם, שם, שם משתמש, גרסת אפליקציה, זמן חיבור אחרון ואסימון התראות. הודעות, אנשי קשר ומספרי טלפון לא נשלחים לעולם.",
                    checked = reportingConsentEnabled,
                    onCheckedChange = { enabled ->
                        if (!isReportingBusy) {
                            onToggleReportingConsent(enabled, reportingEmailDraft)
                        }
                    },
                    modifier = Modifier.testTag("privacy_reporting_toggle")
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
                    Button(
                        enabled = !isReportingBusy,
                        onClick = { onSaveReportingEmail(reportingEmailDraft) },
                        shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ZixBlueButton),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("שמור מייל", color = Color.White)
                    }
                    if (!firebaseSignedInEmail.isNullOrBlank()) {
                        OutlinedButton(
                            enabled = !isReportingBusy,
                            onClick = onDeleteServerTelemetry,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("מחק דיווח מהשרת", color = ZixDangerRed)
                        }
                    }
                }
            }
        }
    }

    editingPrivacyScope?.let { scope ->
        val current = privacyRules[scope] ?: PrivacyRuleChoice.CONTACTS
        AlertDialog(
            onDismissRequest = { editingPrivacyScope = null },
            containerColor = c.card,
            title = { Text(scope.label, color = c.ink, fontWeight = FontWeight.Bold) },
            text = {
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
                            RadioButton(selected = choice == current, onClick = {
                                editingPrivacyScope = null
                                onSetPrivacyRule(scope, choice)
                            })
                            Text(choice.label, color = c.ink, fontSize = 15.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { editingPrivacyScope = null }) { Text("סגור", color = c.ac) }
            }
        )
    }

    if (showAutoDeleteDialog) {
        val options = listOf(0 to "כבוי", 86400 to "יום אחד", 604800 to "שבוע אחד", 2592000 to "חודש אחד", 31536000 to "שנה אחת")
        AlertDialog(
            onDismissRequest = { showAutoDeleteDialog = false },
            containerColor = c.card,
            title = { Text("מחיקה אוטומטית כברירת מחדל", color = c.ink, fontWeight = FontWeight.Bold) },
            text = {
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
                            RadioButton(selected = autoDeleteSeconds == sec, onClick = {
                                showAutoDeleteDialog = false
                                onSetAutoDeleteSeconds(sec)
                            })
                            Text(label, color = c.ink, fontSize = 15.sp)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showAutoDeleteDialog = false }) { Text("סגור", color = c.ac) } }
        )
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
                TextButton(
                    enabled = !busy && newPin.length == 4 && (!hasPasscode || currentPin.length == 4),
                    onClick = {
                        if (newPin != confirmPin) {
                            pinError = "הקודים החדשים אינם תואמים"
                            return@TextButton
                        }
                        busy = true
                        onSetupOrUpdatePasscode(if (hasPasscode) currentPin else null, newPin) { err ->
                            busy = false
                            if (err == null) showPasscodeDialog = false else pinError = err
                        }
                    }
                ) {
                    Text(if (hasPasscode) "עדכן קוד" else "הפעל קוד", color = c.ac, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                if (hasPasscode) {
                    TextButton(
                        enabled = !busy && currentPin.length == 4,
                        onClick = {
                            busy = true
                            onSetupOrUpdatePasscode(currentPin, "") { err ->
                                busy = false
                                if (err == null) showPasscodeDialog = false else pinError = err
                            }
                        }
                    ) {
                        Text("בטל נעילה", color = ZixDangerRed)
                    }
                } else {
                    TextButton(onClick = { showPasscodeDialog = false }) { Text("ביטול", color = c.mut) }
                }
            }
        )
    }

    if (showLockTimeoutDialog) {
        AlertDialog(
            onDismissRequest = { showLockTimeoutDialog = false },
            containerColor = c.card,
            title = { Text("נעילה אוטומטית ברקע", color = c.ink, fontWeight = FontWeight.Bold) },
            text = {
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
                            RadioButton(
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
            },
            confirmButton = {
                TextButton(onClick = { showLockTimeoutDialog = false }) { Text("סגור", color = c.ac) }
            }
        )
    }

    if (showTwoStepDialog) {
        var oldPass by remember { mutableStateOf("") }
        var newPass by remember { mutableStateOf("") }
        var hint by remember { mutableStateOf(twoStepState.passwordHint) }
        var email by remember { mutableStateOf("") }
        var errMsg by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showTwoStepDialog = false },
            containerColor = c.card,
            title = { Text("אימות דו-שלבי (TDLib)", color = c.ink, fontWeight = FontWeight.Bold) },
            text = {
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
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onUpdateTwoStep(oldPass, newPass, hint, email) { err ->
                            if (err == null) showTwoStepDialog = false else errMsg = err
                        }
                    }
                ) { Text("שמור", color = c.ac, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showTwoStepDialog = false }) { Text("ביטול", color = c.mut) } }
        )
    }

    if (showBlockedDialog) {
        var blockPickerOpen by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showBlockedDialog = false },
            containerColor = c.card,
            title = { Text("משתמשים חסומים (${blockedSenders.size})", color = c.ink, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { blockPickerOpen = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("חסום איש קשר")
                    }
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
                                TextButton(onClick = { onUnblockSender(b) }) {
                                    Text("שחרר", color = c.ac)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showBlockedDialog = false }) { Text("סגור", color = c.ac) } }
        )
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
            Button(
                onClick = onOpenQrScanner,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ZixBlueButton),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("devices_scan_qr_button")
            ) {
                Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, tint = Color.White)
                Spacer(modifier = Modifier.width(8.dp))
                Text("קשר מכשיר שולחני (סריקת QR)", color = Color.White, fontWeight = FontWeight.Bold)
            }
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
                OutlinedButton(
                    onClick = onTerminateAllOthers,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("נתק את כל שאר המכשירים (${otherSessions.size})", color = ZixDangerRed)
                }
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
                        TextButton(onClick = { onTerminateSession(s.id) }) {
                            Text("נתק", color = ZixDangerRed, fontWeight = FontWeight.Bold)
                        }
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
