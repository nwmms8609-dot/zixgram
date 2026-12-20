package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.data.prefs.ZixFeaturesCatalog
import com.example.data.prefs.ZixPrefsState
import com.example.data.tdlib.AutoDownloadAllUi
import com.example.data.tdlib.AutoDownloadRuleUi
import com.example.data.tdlib.ChatFolderTab
import com.example.data.tdlib.ChatNotificationExceptionUi
import com.example.data.tdlib.ChatSummary
import com.example.data.tdlib.FolderDetailUi
import com.example.data.tdlib.LanguagePackUi
import com.example.data.tdlib.LoginDiagnostics
import com.example.data.tdlib.NetworkUsageUi
import com.example.data.tdlib.NotificationScopeType
import com.example.data.tdlib.ScopeNotificationUi
import com.example.data.tdlib.StickerSetUi
import com.example.data.tdlib.StorageFileCategory
import com.example.data.tdlib.StorageStatsUi
import com.example.data.tdlib.TdMessageFormatter
import com.example.ui.components.GlassCircleButton
import com.example.ui.components.ZixGlassButton
import com.example.ui.components.ZixGlassButtonStyle
import com.example.ui.components.ZixGlassCheckbox
import com.example.ui.components.ZixGlassChip
import com.example.ui.components.ZixGlassDialog
import com.example.ui.components.ZixGlassIconButton
import com.example.ui.components.ZixGlassRadioButton
import com.example.ui.theme.LocalZixColors
import com.example.ui.theme.ZixDangerRed

@Composable
fun NotificationsSettingsSubScreen(
    scopeSettings: Map<NotificationScopeType, ScopeNotificationUi>,
    exceptions: List<ChatNotificationExceptionUi>,
    prefs: ZixPrefsState,
    glassEnabled: Boolean,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onSaveScope: (NotificationScopeType, ScopeNotificationUi) -> Unit,
    onResetChatException: (Long) -> Unit,
    onUpdateInAppPrefs: (sounds: Boolean, vibration: Boolean, previews: Boolean) -> Unit
) {
    val c = LocalZixColors.current
    LaunchedEffect(Unit) { onRefresh() }

    SettingsSubScreenScaffold(
        title = "התראות וצלילים",
        glassEnabled = glassEnabled,
        onBack = onBack
    ) {
        NotificationScopeType.entries.forEach { scopeType ->
            val current = scopeSettings[scopeType] ?: ScopeNotificationUi()
            item(key = "notif_${scopeType.name}") {
                SettingsGroupCard(title = scopeType.label) {
                    SettingsToggleRow(
                        title = "קבל התראות מ${scopeType.label}",
                        checked = !current.isMuted,
                        onCheckedChange = { enabled ->
                            onSaveScope(scopeType, current.copy(isMuted = !enabled))
                        }
                    )
                    SettingsToggleRow(
                        title = "תצוגה מקדימה של הודעות",
                        checked = current.showPreview,
                        onCheckedChange = { preview ->
                            onSaveScope(scopeType, current.copy(showPreview = preview))
                        }
                    )
                    if (scopeType != NotificationScopeType.PRIVATE) {
                        SettingsToggleRow(
                            title = "השתק התראות על אזכורים (@)",
                            checked = current.disableMentions,
                            onCheckedChange = { m ->
                                onSaveScope(scopeType, current.copy(disableMentions = m))
                            }
                        )
                    }
                    SettingsToggleRow(
                        title = "השתק הודעות נעוצות",
                        checked = current.disablePinned,
                        onCheckedChange = { p ->
                            onSaveScope(scopeType, current.copy(disablePinned = p))
                        }
                    )
                }
            }
        }

        item {
            SettingsGroupCard(title = "התראות בתוך האפליקציה") {
                SettingsToggleRow(
                    title = "צלילים בתוך 2ixgram",
                    checked = prefs.inAppSounds,
                    onCheckedChange = { onUpdateInAppPrefs(it, prefs.inAppVibration, prefs.inAppPreviews) }
                )
                SettingsToggleRow(
                    title = "רטט בתוך 2ixgram",
                    checked = prefs.inAppVibration,
                    onCheckedChange = { onUpdateInAppPrefs(prefs.inAppSounds, it, prefs.inAppPreviews) }
                )
                SettingsToggleRow(
                    title = "תצוגה מקדימה בהתראות",
                    checked = prefs.inAppPreviews,
                    onCheckedChange = { onUpdateInAppPrefs(prefs.inAppSounds, prefs.inAppVibration, it) }
                )
            }
        }

        item {
            SettingsGroupCard(title = "חריגים לפי צ’אט (${exceptions.size})") {
                if (exceptions.isEmpty()) {
                    Text("אין צ’אטים עם הגדרות התראה מותאמות אישית.", color = c.mut, fontSize = 13.5.sp)
                } else {
                    exceptions.forEachIndexed { idx, ex ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ex.title, color = c.ink, fontSize = 14.5.sp)
                                Text(if (ex.isMuted) "מושתק" else "פעיל", color = c.mut, fontSize = 12.sp)
                            }
                            ZixGlassButton(
                                text = "אפס לברירת מחדל",
                                onClick = { onResetChatException(ex.chatId) }
                            )
                        }
                        if (idx < exceptions.lastIndex) HorizontalDivider(color = c.line)
                    }
                }
            }
        }
    }
}

@kotlin.OptIn(ExperimentalLayoutApi::class)
@Composable
fun StorageDataSubScreen(
    storageStats: StorageStatsUi?,
    autoDownload: AutoDownloadAllUi,
    networkUsage: NetworkUsageUi,
    prefs: ZixPrefsState,
    isLoading: Boolean,
    glassEnabled: Boolean,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onClearCache: (StorageFileCategory?) -> Unit,
    onSaveAutoDownload: (Int, AutoDownloadRuleUi, Boolean) -> Unit,
    onUpdateMediaPrefs: (autoGifs: Boolean, autoVideos: Boolean, dataSaver: Boolean) -> Unit,
    onSetStreamVideos: (Boolean) -> Unit,
    onSetCacheLimitMb: (Int) -> Unit
) {
    val c = LocalZixColors.current
    LaunchedEffect(Unit) { onRefresh() }

    SettingsSubScreenScaffold(
        title = "נתונים ואחסון",
        glassEnabled = glassEnabled,
        onBack = onBack
    ) {
        item {
            SettingsGroupCard(title = "שימוש באחסון מקומי (TDLib)") {
                if (isLoading && storageStats == null) {
                    CircularProgressIndicator(color = c.ac, modifier = Modifier.size(26.dp))
                } else {
                    val total = storageStats?.totalBytes ?: 0L
                    Text(
                        text = "סה״כ בשימוש: ${TdMessageFormatter.formatFileSize(total)} (${storageStats?.totalCount ?: 0} קבצים)",
                        color = c.ink,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    storageStats?.byFileType?.forEach { ft ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(ft.category.label, color = c.ink, fontSize = 14.sp)
                                Text("${TdMessageFormatter.formatFileSize(ft.sizeBytes)} • ${ft.count} קבצים", color = c.mut, fontSize = 12.sp)
                            }
                            ZixGlassButton(
                                text = "נקה",
                                onClick = { onClearCache(ft.category) }
                            )
                        }
                    }
                    ZixGlassButton(
                        text = "נקה את כל המטמון",
                        onClick = { onClearCache(null) },
                        modifier = Modifier.fillMaxWidth(),
                        style = ZixGlassButtonStyle.Accent
                    )
                }
            }
        }

        if (storageStats != null && storageStats.byChat.isNotEmpty()) {
            item {
                SettingsGroupCard(title = "צ’אטים מובילים בנפח") {
                    storageStats.byChat.take(8).forEachIndexed { idx, cs ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(cs.title, color = c.ink, fontSize = 14.sp, modifier = Modifier.weight(1f))
                            Text(TdMessageFormatter.formatFileSize(cs.sizeBytes), color = c.mut, fontSize = 13.sp)
                        }
                        if (idx < minOf(7, storageStats.byChat.lastIndex)) HorizontalDivider(color = c.line)
                    }
                }
            }
        }

        item {
            SettingsGroupCard(title = "מגבלת גודל מטמון מקומי") {
                val limitOptions = listOf(512 to "512 MB", 1024 to "1 GB", 2048 to "2 GB", 4096 to "4 GB")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    limitOptions.forEach { (mb, label) ->
                        ZixGlassChip(
                            text = label,
                            selected = prefs.cacheLimitMb == mb,
                            onClick = { onSetCacheLimitMb(mb) }
                        )
                    }
                }
            }
        }

        item {
            SettingsGroupCard(title = "הורדה אוטומטית של מדיה") {
                SettingsToggleRow(
                    title = "ברשת סלולרית",
                    subtitle = if (autoDownload.mobile.isEnabled) "סרטונים עד ${TdMessageFormatter.formatFileSize(autoDownload.mobile.maxVideoSizeBytes)}" else "כבוי",
                    checked = autoDownload.mobile.isEnabled,
                    onCheckedChange = { onSaveAutoDownload(0, autoDownload.mobile.copy(isEnabled = it), prefs.dataSaver) }
                )
                if (autoDownload.mobile.isEnabled) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(5, 10, 25, 50).forEach { mb ->
                            val bytes = mb.toLong() * 1024L * 1024L
                            ZixGlassChip(
                                text = "${mb}MB",
                                selected = autoDownload.mobile.maxVideoSizeBytes == bytes,
                                onClick = { onSaveAutoDownload(0, autoDownload.mobile.copy(maxVideoSizeBytes = bytes), prefs.dataSaver) }
                            )
                        }
                    }
                }
                SettingsToggleRow(
                    title = "בחיבור Wi-Fi",
                    subtitle = if (autoDownload.wifi.isEnabled) "סרטונים עד ${TdMessageFormatter.formatFileSize(autoDownload.wifi.maxVideoSizeBytes)}" else "כבוי",
                    checked = autoDownload.wifi.isEnabled,
                    onCheckedChange = { onSaveAutoDownload(1, autoDownload.wifi.copy(isEnabled = it), prefs.dataSaver) }
                )
                if (autoDownload.wifi.isEnabled) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(10, 25, 50, 100).forEach { mb ->
                            val bytes = mb.toLong() * 1024L * 1024L
                            ZixGlassChip(
                                text = "${mb}MB",
                                selected = autoDownload.wifi.maxVideoSizeBytes == bytes,
                                onClick = { onSaveAutoDownload(1, autoDownload.wifi.copy(maxVideoSizeBytes = bytes), prefs.dataSaver) }
                            )
                        }
                    }
                }
                SettingsToggleRow(
                    title = "בנדידה (Roaming)",
                    checked = autoDownload.roaming.isEnabled,
                    onCheckedChange = { onSaveAutoDownload(2, autoDownload.roaming.copy(isEnabled = it), prefs.dataSaver) }
                )
            }
        }

        item {
            SettingsGroupCard(title = "הזרמת וידאו וניגון אוטומטי") {
                SettingsToggleRow(
                    title = "הזרמת סרטונים (Streaming)",
                    subtitle = "ניגון מידי ב-Media3 תוך טעינה הדרגתית ללא המתנה להורדה מלאה",
                    checked = prefs.streamVideos,
                    onCheckedChange = onSetStreamVideos
                )
                SettingsToggleRow(
                    title = "מצב חיסכון בנתונים",
                    subtitle = "הפחתת טעינת מראש ודחיסת מדיה",
                    checked = prefs.dataSaver,
                    onCheckedChange = { saver ->
                        onUpdateMediaPrefs(prefs.autoPlayGifs, prefs.autoPlayVideos, saver)
                        onSaveAutoDownload(0, autoDownload.mobile, saver)
                    }
                )
                SettingsToggleRow(
                    title = "ניגון אוטומטי של קובצי GIF",
                    checked = prefs.autoPlayGifs,
                    onCheckedChange = { onUpdateMediaPrefs(it, prefs.autoPlayVideos, prefs.dataSaver) }
                )
                SettingsToggleRow(
                    title = "ניגון אוטומטי של סרטונים",
                    checked = prefs.autoPlayVideos,
                    onCheckedChange = { onUpdateMediaPrefs(prefs.autoPlayGifs, it, prefs.dataSaver) }
                )
            }
        }

        item {
            SettingsGroupCard(title = "שימוש ברשת") {
                Text("נשלח: ${TdMessageFormatter.formatFileSize(networkUsage.totalSentBytes)}", color = c.ink, fontSize = 14.sp)
                Text("התקבל: ${TdMessageFormatter.formatFileSize(networkUsage.totalReceivedBytes)}", color = c.ink, fontSize = 14.sp)
                Text("Wi-Fi: ${TdMessageFormatter.formatFileSize(networkUsage.wifiBytes)} • סלולר: ${TdMessageFormatter.formatFileSize(networkUsage.mobileBytes)}", color = c.mut, fontSize = 12.5.sp)
            }
        }
    }
}

@Composable
fun ChatFoldersSubScreen(
    folders: List<ChatFolderTab>,
    allChats: List<ChatSummary>,
    glassEnabled: Boolean,
    onBack: () -> Unit,
    onLoadFolderDetail: (Int, (FolderDetailUi?) -> Unit) -> Unit,
    onSaveFolder: (FolderDetailUi) -> Unit,
    onDeleteFolder: (Int) -> Unit,
    onReorderFolders: (List<Int>) -> Unit
) {
    val c = LocalZixColors.current
    var editingFolder by remember { mutableStateOf<FolderDetailUi?>(null) }

    SettingsSubScreenScaffold(
        title = "תיקיות צ’אטים",
        glassEnabled = glassEnabled,
        onBack = onBack,
        trailingAction = {
            GlassCircleButton(
                icon = Icons.Rounded.Add,
                contentDescription = "צור תיקייה",
                onClick = { editingFolder = FolderDetailUi(id = 0, title = "") },
                glassEnabled = glassEnabled,
                modifier = Modifier.testTag("folder_add_button")
            )
        }
    ) {
        if (folders.isEmpty()) {
            item {
                SettingsGroupCard {
                    Text(
                        text = "אין תיקיות מותאמות עדיין. לחצו + כדי ליצור תיקיית צ’אטים חדשה ב-TDLib.",
                        color = c.mut,
                        fontSize = 14.sp
                    )
                }
            }
        } else {
            item {
                SettingsGroupCard(title = "תיקיות קיימות (סדר תצוגה)") {
                    folders.forEachIndexed { idx, f ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(f.title, color = c.ink, fontSize = 15.5.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                            if (idx > 0) {
                                ZixGlassIconButton(
                                    icon = Icons.Rounded.ArrowUpward,
                                    contentDescription = "העלה",
                                    tint = c.mut,
                                    onClick = {
                                        val mutable = folders.map { it.id }.toMutableList()
                                        val moved = mutable.removeAt(idx)
                                        mutable.add(idx - 1, moved)
                                        onReorderFolders(mutable)
                                    }
                                )
                            }
                            if (idx < folders.lastIndex) {
                                ZixGlassIconButton(
                                    icon = Icons.Rounded.ArrowDownward,
                                    contentDescription = "הורד",
                                    tint = c.mut,
                                    onClick = {
                                        val mutable = folders.map { it.id }.toMutableList()
                                        val moved = mutable.removeAt(idx)
                                        mutable.add(idx + 1, moved)
                                        onReorderFolders(mutable)
                                    }
                                )
                            }
                            ZixGlassIconButton(
                                icon = Icons.Rounded.Edit,
                                contentDescription = "ערוך",
                                tint = c.ac,
                                onClick = { onLoadFolderDetail(f.id) { loaded -> editingFolder = loaded ?: FolderDetailUi(f.id, f.title) } }
                            )
                            ZixGlassIconButton(
                                icon = Icons.Rounded.DeleteOutline,
                                contentDescription = "מחק",
                                tint = ZixDangerRed,
                                onClick = { onDeleteFolder(f.id) }
                            )
                        }
                        if (idx < folders.lastIndex) HorizontalDivider(color = c.line)
                    }
                }
            }
        }
    }

    editingFolder?.let { initial ->
        var title by remember(initial) { mutableStateOf(initial.title) }
        var incContacts by remember(initial) { mutableStateOf(initial.includeContacts) }
        var incNonContacts by remember(initial) { mutableStateOf(initial.includeNonContacts) }
        var incGroups by remember(initial) { mutableStateOf(initial.includeGroups) }
        var incChannels by remember(initial) { mutableStateOf(initial.includeChannels) }
        var incBots by remember(initial) { mutableStateOf(initial.includeBots) }
        var excMuted by remember(initial) { mutableStateOf(initial.excludeMuted) }
        var excRead by remember(initial) { mutableStateOf(initial.excludeRead) }
        var includedChats by remember(initial) { mutableStateOf(initial.includedChatIds.toSet()) }

        ZixGlassDialog(onDismiss = { editingFolder = null }) {
            Text(if (initial.id == 0) "תיקייה חדשה" else "עריכת תיקייה", color = c.ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(12.dp))
            LazyColumn(modifier = Modifier.heightIn(max = 380.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    item {
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it.take(12) },
                            label = { Text("שם תיקייה (עד 12 תווים)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item { SettingsToggleRow("אנשי קשר", checked = incContacts, onCheckedChange = { incContacts = it }) }
                    item { SettingsToggleRow("שאינם אנשי קשר", checked = incNonContacts, onCheckedChange = { incNonContacts = it }) }
                    item { SettingsToggleRow("קבוצות", checked = incGroups, onCheckedChange = { incGroups = it }) }
                    item { SettingsToggleRow("ערוצים", checked = incChannels, onCheckedChange = { incChannels = it }) }
                    item { SettingsToggleRow("בוטים", checked = incBots, onCheckedChange = { incBots = it }) }
                    item { SettingsToggleRow("החרג צ’אטים מושתקים", checked = excMuted, onCheckedChange = { excMuted = it }) }
                    item { SettingsToggleRow("החרג צ’אטים שנקראו", checked = excRead, onCheckedChange = { excRead = it }) }
                    item {
                        Text("צ’אטים כלולים ידנית:", color = c.ac, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp))
                    }
                    items(allChats.take(25), key = { it.id }) { ch ->
                        val checked = includedChats.contains(ch.id)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    includedChats = if (checked) includedChats - ch.id else includedChats + ch.id
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ZixGlassCheckbox(checked = checked, onCheckedChange = {
                                includedChats = if (it) includedChats + ch.id else includedChats - ch.id
                            })
                            Text(ch.title, color = c.ink, fontSize = 13.5.sp, maxLines = 1)
                        }
                    }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ZixGlassButton(
                    text = "ביטול",
                    onClick = { editingFolder = null },
                    modifier = Modifier.weight(1f),
                    useBackdrop = false
                )
                ZixGlassButton(
                    text = "שמור",
                    enabled = title.isNotBlank(),
                    onClick = {
                        onSaveFolder(
                            initial.copy(
                                title = title.trim(),
                                includeContacts = incContacts,
                                includeNonContacts = incNonContacts,
                                includeGroups = incGroups,
                                includeChannels = incChannels,
                                includeBots = incBots,
                                excludeMuted = excMuted,
                                excludeRead = excRead,
                                includedChatIds = includedChats.toList()
                            )
                        )
                        editingFolder = null
                    },
                    modifier = Modifier.weight(1f),
                    style = ZixGlassButtonStyle.Accent,
                    useBackdrop = false
                )
            }
        }
    }
}

@kotlin.OptIn(ExperimentalLayoutApi::class)
@Composable
fun LanguageSettingsSubScreen(
    languages: List<LanguagePackUi>,
    selectedLangId: String,
    autoTranslateForeign: Boolean,
    doNotTranslateLanguages: Set<String>,
    glassEnabled: Boolean,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onSelectLanguage: (LanguagePackUi) -> Unit,
    onSetAutoTranslateForeign: (Boolean) -> Unit,
    onToggleDoNotTranslate: (String) -> Unit
) {
    val c = LocalZixColors.current
    LaunchedEffect(Unit) { onRefresh() }

    SettingsSubScreenScaffold(
        title = "שפה ותרגום",
        glassEnabled = glassEnabled,
        onBack = onBack
    ) {
        item {
            SettingsGroupCard {
                Text(
                    text = "ממשק 2ixgram כתוב בעברית מלאה (RTL). בחירת שפה כאן קובעת גם את שפת היעד לתרגום הודעות וגם את חבילת השפה של TDLib.",
                    color = c.mut,
                    fontSize = 13.sp
                )
            }
        }
        item {
            SettingsGroupCard(title = "תרגום הודעות") {
                SettingsToggleRow(
                    title = "תרגום אוטומטי להודעות בשפה זרה",
                    subtitle = "מתרגם אוטומטית הודעות בשפה שונה משפת האפליקציה (ניתן לשנות גם בכל צ׳אט בנפרד)",
                    checked = autoTranslateForeign,
                    onCheckedChange = onSetAutoTranslateForeign
                )
                HorizontalDivider(color = c.line, modifier = Modifier.padding(vertical = 4.dp))
                Text(
                    text = "שפות לא לתרגם אוטומטית",
                    color = c.ink,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "הודעות בשפות שסומנו כאן לא יתורגמו אוטומטית.",
                    color = c.mut,
                    fontSize = 12.sp
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 6.dp)
                ) {
                    com.example.data.translate.ZixTranslationManager.commonSelectableLanguages.forEach { (code, name) ->
                        val excluded = doNotTranslateLanguages.contains(code)
                        ZixGlassChip(
                            text = name,
                            selected = excluded,
                            onClick = { onToggleDoNotTranslate(code) },
                            icon = if (excluded) Icons.Rounded.Check else null,
                            modifier = Modifier.testTag("do_not_translate_chip_$code")
                        )
                    }
                }
            }
        }
        if (languages.isEmpty()) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = c.ac)
                }
            }
        } else {
            item {
                SettingsGroupCard(title = "חבילות שפה זמינות (${languages.size})") {
                    languages.forEachIndexed { idx, lang ->
                        val isSel = lang.id == selectedLangId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectLanguage(lang) }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ZixGlassRadioButton(selected = isSel, onClick = { onSelectLanguage(lang) })
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(lang.nativeName, color = c.ink, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                                Text("${lang.name} • ${lang.id}", color = c.mut, fontSize = 12.sp)
                            }
                            if (isSel) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = c.ac)
                            }
                        }
                        if (idx < languages.lastIndex) HorizontalDivider(color = c.line)
                    }
                }
            }
        }
    }
}

@Composable
fun StickersPowerHelpSubScreen(
    mode: String, // "STICKERS", "POWER", "HELP"
    prefs: ZixPrefsState,
    stickerSets: List<StickerSetUi>,
    diagnostics: LoginDiagnostics,
    glassEnabled: Boolean,
    onBack: () -> Unit,
    onLoadStickers: () -> Unit,
    onSetPowerSaving: (Boolean) -> Unit,
    onToggleFeature: (Int, Boolean) -> Unit,
    onSetAnimations: (Boolean) -> Unit,
    onUpdateMediaPrefs: (Boolean, Boolean, Boolean) -> Unit,
    onOpenAbout: () -> Unit = {}
) {
    val c = LocalZixColors.current
    LaunchedEffect(mode) {
        if (mode == "STICKERS") onLoadStickers()
    }

    val title = when (mode) {
        "STICKERS" -> "מדבקות ואמוג׳י"
        "POWER" -> "חיסכון בסוללה"
        else -> "עזרה ומידע על 2ixgram"
    }

    SettingsSubScreenScaffold(
        title = title,
        glassEnabled = glassEnabled,
        onBack = onBack
    ) {
        when (mode) {
            "STICKERS" -> {
                item {
                    SettingsGroupCard(title = "חבילות מדבקות מותקנות (${stickerSets.size})") {
                        if (stickerSets.isEmpty()) {
                            Text("אין חבילות מדבקות מותקנות או שהן נטענות כעת.", color = c.mut, fontSize = 14.sp)
                        } else {
                            stickerSets.forEachIndexed { idx, set ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(set.title, color = c.ink, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                                    Text("${set.stickers.size} מדבקות", color = c.mut, fontSize = 13.sp)
                                }
                                if (idx < stickerSets.lastIndex) HorizontalDivider(color = c.line)
                            }
                        }
                    }
                }
                item {
                    val favEnabled = prefs.featureStates.getOrElse(24) { true }
                    SettingsGroupCard(title = "הגדרות מדבקות") {
                        SettingsToggleRow(
                            title = "הצע מדבקות לפי אמוג׳י",
                            checked = favEnabled,
                            onCheckedChange = { onToggleFeature(24, it) }
                        )
                    }
                }
            }
            "POWER" -> {
                item {
                    SettingsGroupCard(title = "מצב חיסכון בסוללה") {
                        SettingsToggleRow(
                            title = "הפעל חיסכון בסוללה",
                            subtitle = "מכבה אנימציות, אפקט שלג ברקע וניגון אוטומטי של וידאו ו-GIF",
                            checked = prefs.powerSavingMode,
                            onCheckedChange = onSetPowerSaving
                        )
                    }
                }
                item {
                    val snowEnabled = prefs.featureStates.getOrElse(ZixFeaturesCatalog.IDX_SNOW) { false }
                    val glassLook = prefs.featureStates.getOrElse(ZixFeaturesCatalog.IDX_GLASS_LOOK) { true }
                    SettingsGroupCard(title = "שליטה פרטנית") {
                        SettingsToggleRow("שלג מונפש ברקע", checked = snowEnabled, onCheckedChange = { onToggleFeature(ZixFeaturesCatalog.IDX_SNOW, it) })
                        SettingsToggleRow("אפקט זכוכית צף", checked = glassLook, onCheckedChange = { onToggleFeature(ZixFeaturesCatalog.IDX_GLASS_LOOK, it) })
                        SettingsToggleRow("הנפשות בממשק", checked = prefs.animationsEnabled, onCheckedChange = onSetAnimations)
                        SettingsToggleRow(
                            "ניגון אוטומטי של GIF וסרטונים",
                            checked = prefs.autoPlayGifs || prefs.autoPlayVideos,
                            onCheckedChange = { onUpdateMediaPrefs(it, it, prefs.dataSaver) }
                        )
                    }
                }
            }
            else -> {
                item {
                    var versionTapCount by remember { mutableStateOf(0) }
                    var showDiagnosticsDialog by remember { mutableStateOf(false) }

                    SettingsGroupCard(title = "אודות 2ixgram") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    val next = versionTapCount + 1
                                    if (next >= 7) {
                                        versionTapCount = 0
                                        showDiagnosticsDialog = true
                                    } else {
                                        versionTapCount = next
                                    }
                                }
                                .padding(vertical = 2.dp)
                                .testTag("about_zixgram_header")
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.zixgram_logo_mark),
                                contentDescription = "סמל 2ixgram",
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "2ixgram",
                                    color = c.ink,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "גרסה ${BuildConfig.VERSION_NAME} • מהיר ומאובטח",
                                    color = c.ac,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                        Text(
                            text = "2ixgram — אפליקציית מסרים מהירה ומאובטחת לניהול שיחות, ערוצים, קבוצות ומדיה.",
                            color = c.ink,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "הודעות, אימות דו-שלבי, הצפנה והתראות מנוהלים ישירות מול שרתי טלגרם ללא שרתי ביניים.",
                            color = c.mut,
                            fontSize = 13.sp
                        )
                        ZixGlassButton(
                            text = "פתח מסך אודות, תנאי שימוש ורישיונות",
                            onClick = onOpenAbout,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("help_open_about_button"),
                            style = ZixGlassButtonStyle.Accent
                        )
                    }

                    if (showDiagnosticsDialog) {
                        ZixGlassDialog(onDismiss = { showDiagnosticsDialog = false }) {
                            Text(
                                text = "אבחון מערכת",
                                color = c.ink,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("diagnostics_hidden_dialog")
                                    ) {
                                        Text("Build: ${diagnostics.buildType.ifBlank { "unknown" }}", color = c.ink, fontSize = 12.5.sp)
                                        Text("Credentials: ${diagnostics.credentialsStatus}", color = c.ink, fontSize = 12.5.sp)
                                        Text("Auth State: ${diagnostics.tdAuthState}", color = c.ink, fontSize = 12.5.sp)
                                        Text("Connection: ${diagnostics.tdConnectionState}", color = c.ink, fontSize = 12.5.sp)
                                        diagnostics.lastQrErrorRaw?.let {
                                            Text("QR Raw: $it", color = ZixDangerRed, fontSize = 12.sp)
                                        } ?: diagnostics.lastQrError?.let {
                                            Text("QR Error: $it", color = ZixDangerRed, fontSize = 12.sp)
                                        }
                                        diagnostics.lastPhoneErrorRaw?.let {
                                            Text("Phone Raw: $it", color = ZixDangerRed, fontSize = 12.sp)
                                        } ?: diagnostics.lastPhoneError?.let {
                                            Text("Phone Error: $it", color = ZixDangerRed, fontSize = 12.sp)
                                        }
                                        if (diagnostics.authLogs.isNotEmpty()) {
                                            HorizontalDivider(color = c.line, modifier = Modifier.padding(vertical = 4.dp))
                                            Text(
                                                text = "Auth Log (${diagnostics.authLogs.size}):",
                                                color = c.ac,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(max = 220.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(c.bg.copy(alpha = 0.6f))
                                                    .padding(8.dp)
                                                    .verticalScroll(rememberScrollState())
                                                    .testTag("about_auth_logs_list"),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                diagnostics.authLogs.asReversed().forEach { line ->
                                                    Text(
                                                        text = line,
                                                        color = c.ink,
                                                        fontSize = 10.5.sp,
                                                        fontFamily = FontFamily.Monospace,
                                                        lineHeight = 13.sp
                                                    )
                                                }
                                            }
                                        }
                                    }
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            ZixGlassButton(
                                text = "סגור",
                                onClick = { showDiagnosticsDialog = false },
                                modifier = Modifier.fillMaxWidth(),
                                style = ZixGlassButtonStyle.Accent,
                                useBackdrop = false
                            )
                        }
                    }
                }
                item {
                    SettingsGroupCard(title = "שאלות נפוצות") {
                        Text("• איך מקשרים מכשיר נוסף? הגדרות ← מכשירים מחוברים ← קשר מכשיר שולחני.", color = c.mut, fontSize = 13.5.sp)
                        Text("• איך מקליטים הודעה קולית? לחיצה ממושכת על כפתור המיקרופון בתחתית הצ’אט; החלקה למעלה נועלת.", color = c.mut, fontSize = 13.5.sp)
                        Text("• איך שולחים מדיה לצפייה חד-פעמית? לחיצה על כפתור 1x ליד תיבת הכיתוב לפני השליחה.", color = c.mut, fontSize = 13.5.sp)
                    }
                }
            }
        }
    }
}
