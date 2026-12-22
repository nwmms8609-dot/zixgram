package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SettingsBrightness
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.firebase.ZixFirebaseRulesHelper
import com.example.data.tdlib.ProfileUi
import com.example.ui.SettingsSection
import com.example.ui.components.ZixGlassIconButton
import com.example.ui.components.GlassCircleButton
import com.example.ui.components.ZixAnim
import com.example.ui.components.ZixAvatar
import com.example.ui.components.zixRipple
import com.example.ui.theme.LocalZixColors
import com.example.ui.theme.ZixSelectedTextDark
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.ZixAccentBlue
import com.example.ui.theme.ZixAmber
import com.example.ui.theme.ZixDangerRed
import com.example.ui.theme.ZixIndigo
import com.example.ui.theme.ZixPurple
import com.example.ui.theme.ZixSuccessGreen
import com.example.ui.theme.ZixTeal

private data class SettingRowItem(
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val iconBg: Color,
    val testTag: String,
    val onClick: () -> Unit
)

@Composable
fun SettingsScreen(
    profile: ProfileUi,
    glassEnabled: Boolean,
    onOpenSection: (SettingsSection) -> Unit,
    onOpenProfile: () -> Unit,
    onOpenFeatures: () -> Unit,
    onOpenQr: () -> Unit,
    onLogOutClick: () -> Unit,
    onBackToChats: () -> Unit,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    onSelectThemeMode: ((ThemeMode) -> Unit)? = null,
    onOpenSavedMessages: (() -> Unit)? = null,
    animationsEnabled: Boolean = true
) {
    BackHandler { onBackToChats() }

    val c = LocalZixColors.current
    var searchExpanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val isLocalAdmin = remember(profile.phone) {
        ZixFirebaseRulesHelper.isLocalAdminPhone(profile.phone)
    }

    val settingRows = remember(onOpenSection, onOpenProfile, onOpenFeatures, onOpenSavedMessages, isLocalAdmin, profile.userId) {
        buildList {
            if (isLocalAdmin) {
                add(
                    SettingRowItem(
                        icon = Icons.Rounded.AdminPanelSettings,
                        title = "פאנל ניהול Zix",
                        subtitle = "הכרזות, משתמשים, התראות, קישורים ועדכונים",
                        iconBg = ZixDangerRed,
                        testTag = "setting_admin_panel",
                        onClick = { onOpenSection(SettingsSection.ADMIN_PANEL) }
                    )
                )
            }
            if (onOpenSavedMessages != null && profile.userId > 0L) {
                add(
                    SettingRowItem(
                        icon = Icons.Rounded.Bookmark,
                        title = "הודעות שמורות",
                        subtitle = "האחסון האישי שלך בטלגרם",
                        iconBg = ZixAccentBlue,
                        testTag = "setting_saved_messages",
                        onClick = onOpenSavedMessages
                    )
                )
            }
            addAll(
                listOf(
                    SettingRowItem(
                        icon = Icons.Rounded.Person,
                        title = "חשבון ופרופיל",
                        subtitle = "שם, שם משתמש, תאריך לידה, החלפת מספר",
                        iconBg = ZixAccentBlue,
                        testTag = "setting_account",
                        onClick = { onOpenSection(SettingsSection.ACCOUNT) }
                    ),
                    SettingRowItem(
                        icon = Icons.Rounded.ChatBubble,
                        title = "הגדרות הצ’אט",
                        subtitle = "ערכת נושא, טפט, גודל טקסט, פינות בועה",
                        iconBg = ZixAmber,
                        testTag = "setting_chat_theme",
                        onClick = { onOpenSection(SettingsSection.CHAT_APPEARANCE) }
                    ),
                    SettingRowItem(
                        icon = Icons.Rounded.Lock,
                        title = "פרטיות ואבטחה",
                        subtitle = "כללי פרטיות, חסומים, קוד נעילה, אימות דו-שלבי",
                        iconBg = ZixSuccessGreen,
                        testTag = "setting_privacy",
                        onClick = { onOpenSection(SettingsSection.PRIVACY) }
                    ),
                    SettingRowItem(
                        icon = Icons.Rounded.Devices,
                        title = "מכשירים מחוברים",
                        subtitle = "סשנים פעילים וקישור מכשיר ב-QR",
                        iconBg = ZixTeal,
                        testTag = "setting_devices",
                        onClick = { onOpenSection(SettingsSection.DEVICES) }
                    ),
                    SettingRowItem(
                        icon = Icons.Rounded.Notifications,
                        title = "התראות וצלילים",
                        subtitle = "צ’אטים, קבוצות, ערוצים, חריגים ורטט",
                        iconBg = ZixDangerRed,
                        testTag = "setting_notifications",
                        onClick = { onOpenSection(SettingsSection.NOTIFICATIONS) }
                    ),
                    SettingRowItem(
                        icon = Icons.Rounded.DataUsage,
                        title = "נתונים ואחסון",
                        subtitle = "ניקוי מטמון, הורדה אוטומטית, סטטיסטיקת רשת",
                        iconBg = ZixIndigo,
                        testTag = "setting_storage",
                        onClick = { onOpenSection(SettingsSection.STORAGE) }
                    ),
                    SettingRowItem(
                        icon = Icons.Rounded.Folder,
                        title = "תיקיות צ’אטים",
                        subtitle = "יצירה, עריכה, סידור ומחיקה של תיקיות",
                        iconBg = ZixAccentBlue,
                        testTag = "setting_folders",
                        onClick = { onOpenSection(SettingsSection.FOLDERS) }
                    ),
                    SettingRowItem(
                        icon = Icons.Rounded.Language,
                        title = "שפה",
                        subtitle = "חבילות שפה מ-TDLib וממשק RTL",
                        iconBg = ZixPurple,
                        testTag = "setting_language",
                        onClick = { onOpenSection(SettingsSection.LANGUAGE) }
                    ),
                    SettingRowItem(
                        icon = Icons.Rounded.EmojiEmotions,
                        title = "מדבקות ואמוג׳י",
                        subtitle = "חבילות מותקנות והצעות לפי אמוג׳י",
                        iconBg = ZixAmber,
                        testTag = "setting_stickers",
                        onClick = { onOpenSection(SettingsSection.STICKERS) }
                    ),
                    SettingRowItem(
                        icon = Icons.Rounded.BatterySaver,
                        title = "חיסכון בסוללה",
                        subtitle = "כיבוי אנימציות, שלג וניגון אוטומטי",
                        iconBg = ZixSuccessGreen,
                        testTag = "setting_power",
                        onClick = { onOpenSection(SettingsSection.POWER) }
                    ),
                    SettingRowItem(
                        icon = Icons.AutoMirrored.Rounded.HelpOutline,
                        title = "עזרה ושאלות נפוצות",
                        subtitle = "שאלות נפוצות ומדריכי שימוש",
                        iconBg = ZixIndigo,
                        testTag = "setting_help",
                        onClick = { onOpenSection(SettingsSection.HELP) }
                    ),
                    SettingRowItem(
                        icon = Icons.Rounded.Folder,
                        title = "כלים וגיבוי",
                        subtitle = "גיבוי הגדרות, הודעות שנמחקו, מעבר חשבונות",
                        iconBg = ZixTeal,
                        testTag = "setting_tools",
                        onClick = { onOpenSection(SettingsSection.TOOLS) }
                    ),
                    SettingRowItem(
                        icon = Icons.Rounded.Info,
                        title = "אודות 2ixgram",
                        subtitle = "גרסה, תנאי שימוש, פרטיות, רישיונות ושיתוף",
                        iconBg = ZixAccentBlue,
                        testTag = "setting_about",
                        onClick = { onOpenSection(SettingsSection.ABOUT) }
                    ),
                    SettingRowItem(
                        icon = Icons.Rounded.AccountBalanceWallet,
                        title = "ארנק Zix",
                        subtitle = "הרשמה חינם • הדגמה בלבד",
                        iconBg = ZixTeal,
                        testTag = "setting_wallet",
                        onClick = onOpenProfile
                    ),
                    SettingRowItem(
                        icon = Icons.Rounded.Star,
                        title = "פיצ’רים",
                        subtitle = "51 תוספות • by Zix",
                        iconBg = ZixPurple,
                        testTag = "setting_features",
                        onClick = onOpenFeatures
                    )
                )
            )
        }
    }

    val displayedRows = remember(settingRows, searchQuery) {
        if (searchQuery.isBlank()) settingRows
        else settingRows.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
                it.subtitle.contains(searchQuery, ignoreCase = true)
        }
    }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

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
                    text = "הגדרות",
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
                        icon = if (searchExpanded) Icons.Rounded.Close else Icons.Rounded.Search,
                        contentDescription = "חיפוש בהגדרות",
                        onClick = {
                            searchExpanded = !searchExpanded
                            if (!searchExpanded) searchQuery = ""
                        },
                        glassEnabled = glassEnabled,
                        modifier = Modifier.testTag("settings_search_button")
                    )
                    GlassCircleButton(
                        icon = Icons.Rounded.QrCode2,
                        contentDescription = "קוד QR של החשבון",
                        onClick = onOpenQr,
                        glassEnabled = glassEnabled,
                        modifier = Modifier.testTag("settings_qr_button")
                    )
                }
            }
          }
        }

        item {
            AnimatedVisibility(
                visible = searchExpanded,
                enter = if (animationsEnabled) {
                    expandVertically(tween(ZixAnim.TabDurationMs, easing = ZixAnim.Decelerate)) +
                        fadeIn(tween(ZixAnim.TabDurationMs, easing = ZixAnim.Decelerate))
                } else {
                    EnterTransition.None
                },
                exit = if (animationsEnabled) {
                    shrinkVertically(tween(ZixAnim.TabDurationMs, easing = ZixAnim.Decelerate)) +
                        fadeOut(tween(ZixAnim.TabDurationMs, easing = ZixAnim.Decelerate))
                } else {
                    ExitTransition.None
                }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                        .height(46.dp)
                        .clip(RoundedCornerShape(23.dp))
                        .background(if (c.isDark) Color(0xFF17212B) else c.card)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = c.mut, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (searchQuery.isEmpty()) {
                            Text("חיפוש בהגדרות...", color = c.mut, style = MaterialTheme.typography.bodyLarge)
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = c.ink),
                            cursorBrush = SolidColor(c.ac),
                            modifier = Modifier.fillMaxWidth().testTag("settings_search_input")
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        ZixGlassIconButton(
                            icon = Icons.Rounded.Close,
                            contentDescription = "נקה",
                            onClick = { searchQuery = "" },
                            tint = c.mut,
                            useBackdrop = false
                        )
                    }
                }
            }
        }

        // Account card
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(c.card)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = zixRipple(if (c.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f))
                    ) { onOpenSection(SettingsSection.ACCOUNT) }
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .testTag("settings_account_card"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ZixAvatar(
                    title = profile.fullName,
                    initials = profile.initials,
                    avatarPath = profile.avatarPath,
                    colorIndex = 1,
                    size = 54.dp,
                    fontSizeSp = 20
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = profile.fullName.ifBlank { "החשבון שלי" },
                        color = c.ink,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = listOfNotNull(
                            profile.phone.takeIf { it.isNotBlank() },
                            profile.username.takeIf { it.isNotBlank() }?.let { "\u2066@$it\u2069" }
                        ).ifEmpty { listOf("מחובר") }.joinToString(" • "),
                        color = c.mut,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (onSelectThemeMode != null && searchQuery.isBlank()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(c.card)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val modes = listOf(
                        Triple(ThemeMode.LIGHT, "בהיר", Icons.Rounded.LightMode to "settings_theme_light"),
                        Triple(ThemeMode.DARK, "כהה", Icons.Rounded.DarkMode to "settings_theme_dark"),
                        Triple(ThemeMode.SYSTEM, "מערכת", Icons.Rounded.SettingsBrightness to "settings_theme_system")
                    )
                    modes.forEach { (mode, label, iconAndTag) ->
                        val selected = themeMode == mode
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (selected) (if (c.isDark) Color(0xFF2B5278) else c.acs) else Color.Transparent)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = zixRipple(if (c.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f))
                                ) { onSelectThemeMode(mode) }
                                .testTag(iconAndTag.second),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = iconAndTag.first,
                                contentDescription = label,
                                tint = if (selected) (if (c.isDark) ZixSelectedTextDark else c.ac) else c.mut,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = label,
                                color = if (selected) (if (c.isDark) ZixSelectedTextDark else c.ac) else c.mut,
                                fontSize = 13.5.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        // Settings rows card
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(c.card)
            ) {
                displayedRows.forEachIndexed { index, item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = zixRipple(if (c.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)),
                                onClick = item.onClick
                            )
                            .padding(horizontal = 14.dp, vertical = 11.dp)
                            .testTag(item.testTag),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(item.iconBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                color = c.ink,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = item.subtitle,
                                color = c.mut,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (index < displayedRows.lastIndex) {
                        HorizontalDivider(
                            color = c.bg,
                            thickness = 1.dp,
                            modifier = Modifier.padding(start = 60.dp)
                        )
                    }
                }
            }
        }

        // Log out card
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(c.card)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = zixRipple(if (c.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)),
                        onClick = onLogOutClick
                    )
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .testTag("settings_logout_button"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(ZixDangerRed.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        tint = ZixDangerRed,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "התנתקות מהחשבון",
                        color = ZixDangerRed,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "סיום החיבור הנוכחי במכשיר זה",
                        color = c.mut,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}
