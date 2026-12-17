package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.prefs.ZixBackgroundScope
import com.example.data.prefs.ZixBackgroundType
import com.example.data.prefs.ZixPrefsState
import com.example.data.prefs.ZixSendButtonStyle
import com.example.ui.theme.LocalZixColors
import com.example.ui.theme.ZixAccentBlueBright
import com.example.ui.theme.ZixAccentBlueDeep
import com.example.ui.theme.ZixChatWallpaperPresets
import com.example.ui.theme.ZixPurple

@Composable
fun ZixByBadge(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Brush.linearGradient(listOf(ZixAccentBlueDeep, ZixPurple)))
            .padding(horizontal = 7.dp, vertical = 2.dp)
    ) {
        Text(
            text = "by Zix",
            color = Color.White,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ZixDesignPanelSubScreen(
    prefs: ZixPrefsState,
    glassEnabled: Boolean,
    onBack: () -> Unit,
    onSetBackgroundType: (ZixBackgroundType) -> Unit,
    onSetBackgroundScope: (ZixBackgroundScope) -> Unit,
    onSetWallpaperPreset: (Int) -> Unit,
    onSetLivePreset: (Int) -> Unit,
    onPickImageUri: (Uri) -> Unit,
    onPickVideoUri: (Uri) -> Unit,
    onSetAnimatedBubbleThemes: (Boolean) -> Unit,
    onSetPerChatAccentEnabled: (Boolean) -> Unit,
    onSetSendButtonStyle: (ZixSendButtonStyle) -> Unit,
    onSetStickerQuickSwitchEnabled: (Boolean) -> Unit,
    onSetPerChatBackgroundEnabled: (Boolean) -> Unit,
    onSetCompactBubbleDensity: (Boolean) -> Unit
) {
    val c = LocalZixColors.current
    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onPickImageUri(uri)
    }
    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onPickVideoUri(uri)
    }

    SettingsSubScreenScaffold(
        title = "עיצובים של Zix",
        glassEnabled = glassEnabled,
        onBack = onBack
    ) {
        item {
            SettingsGroupCard(title = "תחולת הרקע") {
                listOf(
                    ZixBackgroundScope.CHATS_ONLY to "רק בתוך הצ׳אטים",
                    ZixBackgroundScope.WHOLE_APP to "בכל האפליקציה (לשוניות + צ׳אטים)"
                ).forEach { (scopeOpt, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSetBackgroundScope(scopeOpt) }
                            .padding(vertical = 4.dp)
                            .testTag("zix_bg_scope_${scopeOpt.name}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = prefs.backgroundScope == scopeOpt,
                            onClick = { onSetBackgroundScope(scopeOpt) }
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(label, color = c.ink, fontSize = 14.sp)
                    }
                }
            }
        }

        item {
            SettingsGroupCard(title = "סוג רקע וטפטים") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        ZixBackgroundType.NONE to "קלאסי / צבע",
                        ZixBackgroundType.IMAGE to "תמונה",
                        ZixBackgroundType.VIDEO to "וידאו (720p מושתק)",
                        ZixBackgroundType.LIVE_ANIMATED to "רקע חי מונפש"
                    ).forEach { (type, label) ->
                        val selected = prefs.backgroundType == type
                        FilterChip(
                            selected = selected,
                            onClick = { onSetBackgroundType(type) },
                            label = { Text(label, fontSize = 12.5.sp) },
                            leadingIcon = if (selected) {
                                { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(15.dp)) }
                            } else null,
                            modifier = Modifier.testTag("zix_bg_type_${type.name}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                when (prefs.backgroundType) {
                    ZixBackgroundType.NONE -> {
                        Text("בחר ערכת רקע מובנית:", color = c.mut, fontSize = 12.5.sp)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ZixChatWallpaperPresets.forEach { preset ->
                                val sel = prefs.chatWallpaperId == preset.id
                                val colors = if (c.isDark) preset.darkColors else preset.lightColors
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onSetWallpaperPreset(preset.id) }
                                        .padding(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Brush.linearGradient(colors))
                                            .border(
                                                if (sel) 2.5.dp else 1.dp,
                                                if (sel) c.ac else c.line,
                                                RoundedCornerShape(12.dp)
                                            )
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(preset.label, color = if (sel) c.ac else c.mut, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                    ZixBackgroundType.IMAGE -> {
                        Button(
                            onClick = {
                                imagePicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = c.ac),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("zix_design_pick_image_button")
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (prefs.customWallpaperPath.isNotBlank()) "החלף תמונת רקע מהגלריה" else "בחר תמונת רקע מהגלריה",
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (prefs.customWallpaperPath.isNotBlank()) {
                            OutlinedButton(
                                onClick = { onSetWallpaperPreset(0) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("חזור לרקע ברירת מחדל", color = c.mut)
                            }
                        }
                    }
                    ZixBackgroundType.VIDEO -> {
                        Text(
                            text = "מנוגן אוטומטית בלופ מושתק (עד 720p), נעצר אוטומטית כשהאפליקציה ברקע או במצב חיסכון בסוללה.",
                            color = c.mut,
                            fontSize = 12.sp
                        )
                        Button(
                            onClick = {
                                videoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = c.ac),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("zix_design_pick_video_button")
                        ) {
                            Icon(Icons.Rounded.Videocam, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (prefs.backgroundVideoPath.isNotBlank()) "החלף סרטון רקע" else "בחר סרטון רקע מהגלריה",
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    ZixBackgroundType.LIVE_ANIMATED -> {
                        val livePresets = listOf(
                            0 to listOf(Color(0xFF153459), ZixAccentBlueBright),
                            1 to listOf(Color(0xFF331D5C), Color(0xFF7B5BF2)),
                            2 to listOf(Color(0xFF11473F), Color(0xFF219683)),
                            3 to listOf(Color(0xFF4D1E37), Color(0xFFB54969))
                        )
                        val liveNames = listOf("אוקיינוס", "נבולה", "אורורה", "קטיפה")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            livePresets.forEach { (id, cols) ->
                                val sel = prefs.liveWallpaperPresetId == id
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onSetLivePreset(id) }
                                        .padding(4.dp)
                                        .testTag("zix_live_preset_$id")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(54.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Brush.linearGradient(cols))
                                            .border(
                                                if (sel) 2.5.dp else 1.dp,
                                                if (sel) c.ac else c.line,
                                                RoundedCornerShape(14.dp)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = Color.White.copy(alpha = 0.85f),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(liveNames[id], color = if (sel) c.ac else c.mut, fontSize = 11.5.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            SettingsGroupCard(title = "שדרוגים בלעדיים לצ׳אט פרטי • by Zix") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ZixByBadge()
                    Text("התאמה מלאה ברמת הצ׳אט הפרטי", color = c.mut, fontSize = 12.sp)
                }

                SettingsToggleRow(
                    title = "בועות מונפשות עם גרדיאנט רך",
                    subtitle = "תנועת צבע עדינה ב-60fps בהודעות יוצאות",
                    checked = prefs.animatedBubbleThemes,
                    onCheckedChange = onSetAnimatedBubbleThemes,
                    modifier = Modifier.testTag("zix_feature_animated_bubbles")
                )
                SettingsToggleRow(
                    title = "צבע הדגשה אישי לכל צ׳אט",
                    subtitle = "בחירת צבע ייעודי דרך תפריט הצ׳אט",
                    checked = prefs.perChatAccentEnabled,
                    onCheckedChange = onSetPerChatAccentEnabled,
                    modifier = Modifier.testTag("zix_feature_per_chat_accent")
                )
                SettingsToggleRow(
                    title = "רקע אישי נפרד לכל צ׳אט",
                    subtitle = "הגדרת תמונה ייעודית מתפריט הצ׳אט",
                    checked = prefs.perChatBackgroundEnabled,
                    onCheckedChange = onSetPerChatBackgroundEnabled,
                    modifier = Modifier.testTag("zix_feature_per_chat_bg")
                )
                SettingsToggleRow(
                    title = "סרגל החלפה מהירה של מדבקות",
                    subtitle = "גישה ישירה לחבילות המדבקות מעל שורת ההקלדה",
                    checked = prefs.stickerQuickSwitchEnabled,
                    onCheckedChange = onSetStickerQuickSwitchEnabled,
                    modifier = Modifier.testTag("zix_feature_sticker_switch")
                )
                SettingsToggleRow(
                    title = "צפיפות בועות קומפקטית",
                    subtitle = "ריווח מצומצם להצגת יותר הודעות במסך אחד",
                    checked = prefs.compactBubbleDensity,
                    onCheckedChange = onSetCompactBubbleDensity,
                    modifier = Modifier.testTag("zix_feature_compact_density")
                )

                Text(
                    text = "סגנון כפתור שליחה מונפש (by Zix):",
                    color = c.ink,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 4.dp)
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ZixSendButtonStyle.entries.forEach { style ->
                        val selected = prefs.sendButtonStyle == style
                        FilterChip(
                            selected = selected,
                            onClick = { onSetSendButtonStyle(style) },
                            label = { Text(style.label, fontSize = 12.5.sp) },
                            modifier = Modifier.testTag("zix_send_style_${style.name}")
                        )
                    }
                }
            }
        }
    }
}
