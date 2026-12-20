package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.net.Uri
import androidx.compose.foundation.border
import androidx.compose.material3.LinearProgressIndicator
import com.example.data.tdlib.PhotoUploadUiState
import com.example.data.tdlib.ProfileUi
import com.example.ui.components.GlassCircleButton
import com.example.ui.components.ZixGlassButton
import com.example.ui.components.ZixGlassButtonStyle
import com.example.ui.components.ZixGlassMenuItem
import com.example.ui.components.ZixMorphAnchor
import com.example.ui.components.ZixMorphMenu
import com.example.ui.components.ImageCropOverlay
import com.example.ui.components.ZixAvatar
import com.example.ui.components.zixRipple
import com.example.ui.theme.LocalZixColors
import com.example.ui.theme.ZixAccentBlue
import com.example.ui.theme.ZixDangerRed
import com.example.ui.theme.ZixSuccessGreen
import com.example.ui.theme.ZixTeal

@Composable
fun ProfileScreen(
    profile: ProfileUi,
    photoUploadState: PhotoUploadUiState,
    profileEditError: String?,
    walletEnabled: Boolean,
    walletRegistered: Boolean,
    isWalletCreating: Boolean,
    glassEnabled: Boolean,
    onOpenSettings: () -> Unit,
    onOpenQr: () -> Unit,
    onRegisterWallet: () -> Unit,
    onDemoWalletAction: (String) -> Unit,
    onUpdateProfile: (String, String, String) -> Unit,
    onUploadCroppedPhoto: (String) -> Unit,
    onDeletePhoto: () -> Unit,
    onClearErrors: () -> Unit,
    onShowError: (String) -> Unit,
    onToggleTheme: () -> Unit,
    onLogOutClick: () -> Unit,
    onBackToChats: () -> Unit,
    activeAccountSlot: Int = 1,
    knownAccountSlots: List<Int> = listOf(1),
    onAddAccount: () -> Unit = {},
    onSwitchAccount: (Int) -> Unit = {},
    @Suppress("UNUSED_PARAMETER") animationsEnabled: Boolean = true
) {
    BackHandler { onBackToChats() }

    val c = LocalZixColors.current
    var menuExpanded by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var pendingCropUri by remember { mutableStateOf<Uri?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onClearErrors()
            pendingCropUri = uri
        }
    }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 14.dp,
            end = 14.dp,
            top = statusTop,
            bottom = navBottom + 116.dp
        )
    ) {
        item {
          CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "פרופיל",
                    color = c.ink,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 100.dp)
                )
                Row(
                    modifier = Modifier.align(Alignment.CenterEnd),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    GlassCircleButton(
                        icon = Icons.Rounded.QrCode2,
                        contentDescription = "קישור מכשיר",
                        onClick = onOpenQr,
                        glassEnabled = glassEnabled,
                    )
                    Box {
                        GlassCircleButton(
                            icon = Icons.Rounded.MoreVert,
                            contentDescription = "עוד",
                            onClick = { menuExpanded = true },
                            glassEnabled = glassEnabled,
                        )
                        ZixMorphMenu(
                            expanded = menuExpanded,
                            onDismiss = { menuExpanded = false },
                            anchor = ZixMorphAnchor.TopEnd
                        ) {
                            if (!profile.avatarPath.isNullOrBlank()) {
                                ZixGlassMenuItem(text = "הסר תמונת פרופיל", tint = ZixDangerRed,
                                    onClick = {
                                        menuExpanded = false
                                        onDeletePhoto()
                                    }
                                )
                            }
                            ZixGlassMenuItem(text = "החלף ערכת נושא",
                                onClick = {
                                    menuExpanded = false
                                    onToggleTheme()
                                }
                            )
                            ZixGlassMenuItem(text = "התנתקות", tint = ZixDangerRed,
                                onClick = {
                                    menuExpanded = false
                                    onLogOutClick()
                                }
                            )
                        }
                    }
                }
            }
          }
        }

        // Hero profile
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box {
                    ZixAvatar(
                        title = profile.fullName,
                        initials = profile.initials,
                        avatarPath = profile.avatarPath,
                        colorIndex = 1,
                        size = 128.dp,
                        fontSizeSp = 52,
                        isHeroGradient = true
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = profile.fullName.ifBlank { "השם שלך" },
                    color = c.ink,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
                val subtitle = buildList {
                    if (profile.phone.isNotBlank()) add(profile.phone)
                    if (profile.username.isNotBlank()) add("\u2066@${profile.username}\u2069")
                    if (isEmpty()) add("מחובר/ת")
                }.joinToString(" • ")
                Text(
                    text = subtitle,
                    color = c.mut,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                if (profile.bio.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = profile.bio,
                        color = c.mut,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                }
                if (photoUploadState.isUploading) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 36.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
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
                            text = "מעלה תמונת פרופיל (${(photoUploadState.progress * 100).toInt()}%)...",
                            color = c.mut,
                            fontSize = 12.sp
                        )
                    }
                }
                val visibleError = photoUploadState.errorMessage ?: profileEditError
                if (!visibleError.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(ZixDangerRed.copy(alpha = 0.12f))
                            .border(1.dp, ZixDangerRed.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = zixRipple(if (c.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f))
                            ) { onClearErrors() }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = visibleError,
                            color = ZixDangerRed,
                            fontSize = 12.5.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Text("סגור", color = ZixDangerRed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Info card (Telegram profile): dark rounded card with colored
        // icon rows for phone / username / bio, when present.
        if (profile.phone.isNotBlank() || profile.username.isNotBlank() || profile.bio.isNotBlank()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (c.isDark) Color(0xFF17212B) else c.card)
                        .padding(vertical = 4.dp)
                ) {
                    val infoRows = buildList {
                        if (profile.phone.isNotBlank()) {
                            add(Triple(Icons.Rounded.Phone, profile.phone, "מספר טלפון" to ZixSuccessGreen))
                        }
                        if (profile.username.isNotBlank()) {
                            add(Triple(Icons.Rounded.AlternateEmail, "\u2066@${profile.username}\u2069", "שם משתמש" to ZixAccentBlue))
                        }
                        if (profile.bio.isNotBlank()) {
                            add(Triple(Icons.Rounded.Info, profile.bio, "אודות" to ZixTeal))
                        }
                    }
                    infoRows.forEachIndexed { index, (icon, value, labelAndColor) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(labelAndColor.second),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = value,
                                    color = c.ink,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                                Text(
                                    text = labelAndColor.first,
                                    color = c.mut,
                                    fontSize = 13.sp,
                                    maxLines = 1
                                )
                            }
                        }
                        if (index < infoRows.lastIndex) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 60.dp)
                                    .height(1.dp)
                                    .background(c.bg)
                            )
                        }
                    }
                }
            }
        }

        // 3-column actions matching .tri
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TriActionCard(
                    icon = Icons.Rounded.Settings,
                    label = "הגדרות",
                    modifier = Modifier
                        .weight(1f)
                        .testTag("profile_settings_btn"),
                    onClick = onOpenSettings
                )
                TriActionCard(
                    icon = Icons.Rounded.Edit,
                    label = "ערוך פרטים",
                    modifier = Modifier
                        .weight(1f)
                        .testTag("profile_edit_btn"),
                    onClick = { showEditDialog = true }
                )
                TriActionCard(
                    icon = Icons.Rounded.Person,
                    label = "הגדר תמונה",
                    modifier = Modifier
                        .weight(1f)
                        .testTag("profile_photo_btn"),
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                )
            }
        }

        // Accounts: add another Telegram account (own TDLib slot)
        // and switch between signed-in accounts.
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(c.card)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "חשבונות",
                    color = c.ink,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                knownAccountSlots.forEach { slot ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = if (slot == activeAccountSlot) c.ac else c.mut,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (slot == activeAccountSlot) {
                                "חשבון $slot — פעיל עכשיו"
                            } else {
                                "חשבון $slot"
                            },
                            color = c.ink,
                            fontSize = 14.5.sp,
                            modifier = Modifier.weight(1f)
                        )
                        if (slot != activeAccountSlot) {
                            ZixGlassButton(
                                text = "החלף",
                                onClick = { onSwitchAccount(slot) },
                                useBackdrop = false,
                                modifier = Modifier.testTag("profile_switch_account_$slot")
                            )
                        }
                    }
                }
                ZixGlassButton(
                    text = "הוסף חשבון נוסף",
                    onClick = onAddAccount,
                    style = ZixGlassButtonStyle.Accent,
                    useBackdrop = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_add_account_btn")
                )
                Text(
                    text = "החשבון הנוכחי נשאר מחובר. ההחלפה מפעילה את האפליקציה מחדש.",
                    color = c.mut,
                    fontSize = 12.sp
                )
            }
        }

        // Demo Wallet card matching .card.wal
        if (walletEnabled || walletRegistered) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(c.card)
                        .padding(18.dp)
                        .testTag("profile_wallet_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ארנק Zix",
                            color = c.ink,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(c.acs)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "הדגמה בלבד",
                                color = c.ac,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    if (walletRegistered) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = "₪0.00",
                                color = c.ink,
                                fontSize = 38.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Right,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Text(
                            text = "מצב הדגמה בלבד — ללא תשלומים אמיתיים.",
                            color = c.mut,
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ZixGlassButton(
                                text = "שלח",
                                onClick = {
                                    onDemoWalletAction("מצב הדגמה בלבד: לא מבוצעים תשלומים אמיתיים בארנק Zix")
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .testTag("wallet_send_demo"),
                                style = ZixGlassButtonStyle.Regular,
                                useBackdrop = false
                            )
                            ZixGlassButton(
                                text = "קבל",
                                onClick = {
                                    onDemoWalletAction("מצב הדגמה בלבד: קישורי תשלום הם להמחשה בלבד")
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .testTag("wallet_receive_demo"),
                                style = ZixGlassButtonStyle.Regular,
                                useBackdrop = false
                            )
                        }
                    } else {
                        Text(
                            text = "שלחו וקבלו כסף ישירות מהצ’אט. ההרשמה חינם ולוקחת רגע (מצב הדגמה בלבד, ללא תשלומים אמיתיים).",
                            color = c.mut,
                            fontSize = 14.sp,
                            lineHeight = 20.sp
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        ZixGlassButton(
                            text = if (isWalletCreating) "מייצרים ארנק…" else "הרשמה בחינם",
                            onClick = onRegisterWallet,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("wallet_register_button"),
                            enabled = !isWalletCreating,
                            style = ZixGlassButtonStyle.Accent,
                            useBackdrop = false
                        )
                    }
                }
            }
        }
    }

    if (showEditDialog) {
        var firstName by remember(profile.firstName) { mutableStateOf(profile.firstName) }
        var lastName by remember(profile.lastName) { mutableStateOf(profile.lastName) }
        var bio by remember(profile.bio) { mutableStateOf(profile.bio) }
        var localError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            containerColor = c.card,
            shape = RoundedCornerShape(28.dp),
            title = { Text("עריכת פרופיל", color = c.ink, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = firstName,
                        onValueChange = {
                            firstName = it
                            localError = null
                        },
                        singleLine = true,
                        label = { Text("שם פרטי") }
                    )
                    OutlinedTextField(
                        value = lastName,
                        onValueChange = { lastName = it },
                        singleLine = true,
                        label = { Text("שם משפחה") }
                    )
                    OutlinedTextField(
                        value = bio,
                        onValueChange = { bio = it },
                        maxLines = 3,
                        label = { Text("אודות (Bio)") }
                    )
                    localError?.let {
                        Text(it, color = ZixDangerRed, fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                ZixGlassButton(
                    text = "שמור",
                    onClick = {
                        if (firstName.trim().isEmpty()) {
                            localError = "שם פרטי אינו יכול להיות ריק"
                        } else {
                            onUpdateProfile(firstName, lastName, bio)
                            showEditDialog = false
                        }
                    },
                    style = ZixGlassButtonStyle.Accent,
                    useBackdrop = false
                )
            },
            dismissButton = {
                ZixGlassButton(
                    text = "ביטול",
                    onClick = { showEditDialog = false },
                    style = ZixGlassButtonStyle.Regular,
                    useBackdrop = false
                )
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

@Composable
private fun TriActionCard(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val c = LocalZixColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(c.card)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = zixRipple(if (c.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)),
                onClick = onClick
            )
            .padding(vertical = 14.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = c.ac,
            modifier = Modifier.size(24.dp)
        )
        Text(
            text = label,
            color = c.ink,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
        )
    }
}
