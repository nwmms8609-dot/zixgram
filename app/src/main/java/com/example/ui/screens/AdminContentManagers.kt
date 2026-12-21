package com.example.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.data.firebase.AnnouncementDoc
import com.example.data.firebase.AppUpdateDoc
import com.example.data.firebase.ContactLinkItem
import com.example.data.firebase.UserReportDoc
import com.example.data.firebase.ZixFirebaseRulesHelper
import com.example.data.tdlib.TdMessageFormatter
import com.example.ui.components.ZixGlassButton
import com.example.ui.components.ZixGlassButtonStyle
import com.example.ui.components.ZixGlassCheckbox
import com.example.ui.components.ZixGlassIconButton
import com.example.ui.components.ZixGlassSwitch
import com.example.ui.theme.LocalZixColors
import com.example.ui.theme.ZixDangerRed
import com.example.updates.ApkMetadataReader
import kotlinx.coroutines.launch
import java.util.UUID

@Composable
fun AnnouncementPopupPreviewDialog(
    title: String,
    text: String,
    imageUrl: String,
    buttonLabel: String,
    onDismiss: () -> Unit,
    onButtonClick: (() -> Unit)?
) {
    val c = LocalZixColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.card,
        title = {
            Text(
                text = title.ifBlank { "עדכון מצוות Zix" },
                color = c.ink,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (imageUrl.isNotBlank()) {
                    AsyncImage(
                        model = imageUrl,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                }
                if (text.isNotBlank()) {
                    Text(
                        text = text,
                        color = c.ink,
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )
                }
            }
        },
        confirmButton = {
            if (onButtonClick != null && buttonLabel.isNotBlank()) {
                ZixGlassButton(
                    text = buttonLabel,
                    onClick = onButtonClick,
                    style = ZixGlassButtonStyle.Accent,
                    useBackdrop = false
                )
            } else {
                ZixGlassButton(
                    text = "סגור",
                    onClick = onDismiss,
                    style = ZixGlassButtonStyle.Accent,
                    useBackdrop = false
                )
            }
        },
        dismissButton = if (onButtonClick != null && buttonLabel.isNotBlank()) {
            {
                ZixGlassButton(
                    text = "סגור",
                    onClick = onDismiss,
                    useBackdrop = false
                )
            }
        } else null
    )
}

@Composable
fun AdminAnnouncementsManager(
    announcements: List<AnnouncementDoc>,
    isBusy: Boolean,
    imageUploadProgress: Float?,
    onUploadImage: (Uri, (String) -> Unit) -> Unit,
    onSaveAnnouncement: (AnnouncementDoc) -> Unit,
    onToggleEnabled: (String, Boolean) -> Unit,
    onDeleteAnnouncement: (String) -> Unit
) {
    val c = LocalZixColors.current
    var editing by remember { mutableStateOf<AnnouncementDoc?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ZixGlassButton(
            text = "הכרזה חדשה",
            onClick = { editing = AnnouncementDoc() },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_new_announcement_button"),
            enabled = !isBusy,
            style = ZixGlassButtonStyle.Accent,
            icon = Icons.Rounded.Add
        )

        if (announcements.isEmpty()) {
            SettingsGroupCard {
                Text("אין הכרזות קיימות ב-Firestore.", color = c.mut, fontSize = 13.5.sp)
            }
        } else {
            announcements.forEach { ann ->
                SettingsGroupCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = ann.title.ifBlank { "(ללא כותרת)" },
                                color = c.ink,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = buildList {
                                    if (ann.showChatBanner) add("באנר בצ׳אטים")
                                    if (ann.showStartupPopup) add("פופאפ")
                                    if (ann.showFirstLaunchIntro) add("פתיחה ראשונה")
                                    if (ann.showInAbout) add("אודות")
                                }.ifEmpty { listOf("ללא מיקום מסומן") }.joinToString(" • "),
                                color = c.mut,
                                fontSize = 11.5.sp
                            )
                        }
                        ZixGlassSwitch(
                            checked = ann.enabled,
                            onCheckedChange = { onToggleEnabled(ann.id, it) },
                            enabled = !isBusy
                        )
                        ZixGlassIconButton(
                            icon = Icons.Rounded.Edit,
                            contentDescription = "ערוך",
                            onClick = { editing = ann },
                            enabled = !isBusy,
                            tint = c.ac
                        )
                        ZixGlassIconButton(
                            icon = Icons.Rounded.DeleteOutline,
                            contentDescription = "מחק",
                            onClick = { onDeleteAnnouncement(ann.id) },
                            enabled = !isBusy,
                            tint = ZixDangerRed
                        )
                    }
                    if (ann.text.isNotBlank()) {
                        Text(ann.text, color = c.ink, fontSize = 13.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }

    editing?.let { initial ->
        var title by remember(initial) { mutableStateOf(initial.title) }
        var text by remember(initial) { mutableStateOf(initial.text) }
        var imageUrl by remember(initial) { mutableStateOf(initial.imageUrl) }
        var buttonLabel by remember(initial) { mutableStateOf(initial.buttonLabel) }
        var buttonLink by remember(initial) { mutableStateOf(initial.buttonLink.ifBlank { initial.link }) }
        var enabled by remember(initial) { mutableStateOf(initial.enabled) }
        var showBanner by remember(initial) { mutableStateOf(initial.showChatBanner) }
        var showPopup by remember(initial) { mutableStateOf(initial.showStartupPopup) }
        var showIntro by remember(initial) { mutableStateOf(initial.showFirstLaunchIntro) }
        var showAbout by remember(initial) { mutableStateOf(initial.showInAbout) }

        val pickImg = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            if (uri != null) {
                onUploadImage(uri) { url -> imageUrl = url }
            }
        }

        AlertDialog(
            onDismissRequest = { if (!isBusy) editing = null },
            containerColor = c.card,
            title = {
                Text(
                    text = if (initial.id.isBlank()) "יצירת הכרזה" else "עריכת הכרזה",
                    color = c.ink,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("כותרת") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        label = { Text("תוכן ההכרזה") },
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = imageUrl,
                        onValueChange = { imageUrl = it },
                        label = { Text("קישור לתמונה (או העלה מהגלריה)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    ZixGlassButton(
                        text = "העלה תמונה ל-Firebase Storage",
                        onClick = {
                            pickImg.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isBusy,
                        icon = Icons.Rounded.Image,
                        useBackdrop = false
                    )
                    if (imageUploadProgress != null) {
                        LinearProgressIndicator(
                            progress = { imageUploadProgress },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    OutlinedTextField(
                        value = buttonLabel,
                        onValueChange = { buttonLabel = it },
                        label = { Text("טקסט כפתור (אופציונלי)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = buttonLink,
                        onValueChange = { buttonLink = it },
                        label = { Text("קישור לכפתור (URL)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    SettingsToggleRow("הכרזה פעילה", checked = enabled, onCheckedChange = { enabled = it })
                    SettingsToggleRow("באנר ברשימת הצ׳אטים", checked = showBanner, onCheckedChange = { showBanner = it })
                    SettingsToggleRow("פופאפ בפתיחה", checked = showPopup, onCheckedChange = { showPopup = it })
                    SettingsToggleRow("הודעת ברוכים הבאים ראשונה", checked = showIntro, onCheckedChange = { showIntro = it })
                    SettingsToggleRow("הצג במסך אודות", checked = showAbout, onCheckedChange = { showAbout = it })
                }
            },
            confirmButton = {
                ZixGlassButton(
                    text = "שמור",
                    onClick = {
                        onSaveAnnouncement(
                            initial.copy(
                                title = title.trim(),
                                text = text.trim(),
                                imageUrl = imageUrl.trim(),
                                link = buttonLink.trim(),
                                buttonLabel = buttonLabel.trim(),
                                buttonLink = buttonLink.trim(),
                                enabled = enabled,
                                showChatBanner = showBanner,
                                showStartupPopup = showPopup,
                                showFirstLaunchIntro = showIntro,
                                showInAbout = showAbout
                            )
                        )
                        editing = null
                    },
                    enabled = !isBusy && title.isNotBlank(),
                    style = ZixGlassButtonStyle.Accent,
                    useBackdrop = false
                )
            },
            dismissButton = {
                ZixGlassButton(
                    text = "ביטול",
                    onClick = { editing = null },
                    enabled = !isBusy,
                    useBackdrop = false
                )
            }
        )
    }
}

@Composable
fun AdminAlertsManager(
    users: List<UserReportDoc>,
    isBusy: Boolean,
    onSendAlert: (title: String, body: String, targetAll: Boolean, selectedUsers: List<UserReportDoc>, sendEmail: Boolean) -> Unit
) {
    val c = LocalZixColors.current
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var targetAll by remember { mutableStateOf(true) }
    var sendEmail by remember { mutableStateOf(false) }
    val selectedUids = remember { mutableStateListOf<String>() }

    SettingsGroupCard(title = "שליחת התראה למשתמשים (alerts)") {
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("כותרת ההתראה") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_alert_title_input")
        )
        OutlinedTextField(
            value = body,
            onValueChange = { body = it },
            label = { Text("תוכן ההתראה") },
            maxLines = 4,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_alert_body_input")
        )
        SettingsToggleRow(
            title = "שלח לכל המשתמשים",
            checked = targetAll,
            onCheckedChange = { targetAll = it }
        )
        if (!targetAll) {
            if (users.isEmpty()) {
                Text("אין משתמשים רשומים לבחירה.", color = c.mut, fontSize = 12.5.sp)
            } else {
                users.take(25).forEach { u ->
                    val checked = selectedUids.contains(u.uid)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (checked) selectedUids.remove(u.uid) else selectedUids.add(u.uid)
                            },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ZixGlassCheckbox(
                            checked = checked,
                            onCheckedChange = {
                                if (it) {
                                    if (!selectedUids.contains(u.uid)) selectedUids.add(u.uid)
                                } else {
                                    selectedUids.remove(u.uid)
                                }
                            }
                        )
                        Text(
                            text = "${u.displayName.ifBlank { u.uid.take(8) }} (${u.telegramUserId})",
                            color = c.ink,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
        SettingsToggleRow(
            title = "סמן דגל מייל לעדכון (לבעלי מייל שמור)",
            checked = sendEmail,
            onCheckedChange = { sendEmail = it }
        )
        ZixGlassButton(
            text = "שלח התראה",
            onClick = {
                val chosen = users.filter { selectedUids.contains(it.uid) }
                onSendAlert(title.trim(), body.trim(), targetAll, chosen, sendEmail)
                title = ""
                body = ""
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_send_alert_button"),
            enabled = !isBusy && title.isNotBlank() && body.isNotBlank() && (targetAll || selectedUids.isNotEmpty()),
            style = ZixGlassButtonStyle.Accent,
            icon = Icons.Rounded.Send
        )
    }
}

@Composable
fun AdminContactLinksManager(
    initialLinks: List<ContactLinkItem>,
    isBusy: Boolean,
    onSaveLinks: (List<ContactLinkItem>) -> Unit
) {
    val c = LocalZixColors.current
    val draftLinks = remember(initialLinks) {
        mutableStateListOf<ContactLinkItem>().apply { addAll(initialLinks) }
    }
    var newLabel by remember { mutableStateOf("") }
    var newUrl by remember { mutableStateOf("") }

    SettingsGroupCard(title = "קישורי יצירת קשר במסך אודות (app_config/contact_links)") {
        if (draftLinks.isEmpty()) {
            Text("אין קישורים מוגדרים כרגע.", color = c.mut, fontSize = 13.sp)
        } else {
            draftLinks.forEachIndexed { idx, link ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(link.label, color = c.ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text(link.url, color = c.mut, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    ZixGlassSwitch(
                        checked = link.enabled,
                        onCheckedChange = { enabled ->
                            draftLinks[idx] = link.copy(enabled = enabled)
                        }
                    )
                    ZixGlassIconButton(
                        icon = Icons.Rounded.DeleteOutline,
                        contentDescription = "הסר",
                        onClick = { draftLinks.removeAt(idx) },
                        tint = ZixDangerRed
                    )
                }
                if (idx < draftLinks.lastIndex) HorizontalDivider(color = c.line)
            }
        }

        HorizontalDivider(color = c.line, modifier = Modifier.padding(vertical = 4.dp))
        OutlinedTextField(
            value = newLabel,
            onValueChange = { newLabel = it },
            label = { Text("שם הקישור (למשל: ערוץ העדכונים)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = newUrl,
            onValueChange = { newUrl = it },
            label = { Text("כתובת URL") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            ZixGlassButton(
                text = "הוסף לרשימה",
                onClick = {
                    draftLinks.add(
                        ContactLinkItem(
                            id = UUID.randomUUID().toString(),
                            label = newLabel.trim(),
                            url = newUrl.trim(),
                            enabled = true
                        )
                    )
                    newLabel = ""
                    newUrl = ""
                },
                modifier = Modifier.weight(1f),
                enabled = newLabel.isNotBlank() && newUrl.isNotBlank()
            )
            ZixGlassButton(
                text = "שמור בשרת",
                onClick = { onSaveLinks(draftLinks.toList()) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("admin_save_links_button"),
                enabled = !isBusy,
                style = ZixGlassButtonStyle.Accent
            )
        }
    }
}

@Composable
fun AdminUpdatesManager(
    updates: List<AppUpdateDoc>,
    isBusy: Boolean,
    apkUploadProgress: Float?,
    onPublishUpdate: (
        apkUri: Uri?,
        apkFileName: String,
        apkSizeBytes: Long,
        fallbackApkUrl: String,
        versionCode: Long,
        versionName: String,
        releaseNotes: String,
        mandatory: Boolean,
        onDone: (Boolean) -> Unit
    ) -> Unit,
    onCancelUpload: () -> Unit,
    onDeleteUpdate: (AppUpdateDoc) -> Unit,
    onEditUpdate: (
        update: AppUpdateDoc,
        releaseNotes: String,
        mandatory: Boolean,
        apkUrl: String,
        onDone: (Boolean) -> Unit
    ) -> Unit = { _, _, _, _, done -> done(false) },
    onShowMessage: (String) -> Unit
) {
    val c = LocalZixColors.current
    val context = LocalContext.current
    // Editing an already-published update (description/mandatory/link).
    var editingUpdate by remember { mutableStateOf<AppUpdateDoc?>(null) }
    var editNotes by remember { mutableStateOf("") }
    var editMandatory by remember { mutableStateOf(false) }
    var editApkUrl by remember { mutableStateOf("") }
    var editCheckingUrl by remember { mutableStateOf(false) }
    // Default to the installed build: publishing the current release
    // for other users is the normal case, not an error.
    var versionCodeStr by remember { mutableStateOf(BuildConfig.VERSION_CODE.toString()) }
    var versionName by remember { mutableStateOf(BuildConfig.VERSION_NAME) }
    var releaseNotes by remember { mutableStateOf("") }
    var fallbackApkUrl by remember { mutableStateOf("") }
    var mandatory by remember { mutableStateOf(false) }
    var pickedApkUri by remember { mutableStateOf<Uri?>(null) }
    var pickedApkName by remember { mutableStateOf("") }
    var pickedApkSize by remember { mutableStateOf(0L) }
    var readingApkInfo by remember { mutableStateOf(false) }
    var readApkVersionCode by remember { mutableStateOf<Long?>(null) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    fun applyApkMetadata(meta: com.example.updates.ApkMetadata) {
        versionCodeStr = meta.versionCode.toString()
        if (meta.versionName.isNotBlank()) versionName = meta.versionName
        readApkVersionCode = meta.versionCode
        onShowMessage("נקרא מה-APK: גרסה ${meta.versionName} (קוד ${meta.versionCode})")
    }

    val apkPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pickedApkUri = uri
            var name = "zixgram_update.apk"
            var size = 0L
            runCatching {
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIdx >= 0) name = cursor.getString(nameIdx) ?: name
                        if (sizeIdx >= 0) size = cursor.getLong(sizeIdx)
                    }
                }
            }
            pickedApkName = name
            pickedApkSize = size
            readingApkInfo = true
            scope.launch {
                runCatching { ApkMetadataReader.readFromUri(context, uri) }
                    .onSuccess { applyApkMetadata(it) }
                    .onFailure { onShowMessage("לא הצלחתי לקרוא גרסה מהקובץ: ${it.message}") }
                readingApkInfo = false
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SettingsGroupCard(title = "פרסום גרסת עדכון חדשה (updates)") {
            OutlinedTextField(
                value = versionCodeStr,
                onValueChange = { versionCodeStr = it.filter { ch -> ch.isDigit() } },
                label = { Text("קוד גרסה (versionCode)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = versionName,
                onValueChange = { versionName = it },
                label = { Text("שם גרסה (למשל ${BuildConfig.VERSION_NAME})") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = releaseNotes,
                onValueChange = { releaseNotes = it },
                label = { Text("מה חדש בגרסה?") },
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )
            ZixGlassButton(
                onClick = { apkPicker.launch(arrayOf("application/vnd.android.package-archive", "*/*")) },
                modifier = Modifier.fillMaxWidth(),
                enabled = !isBusy
            ) {
                Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = c.ink)
                Text(
                    text = if (pickedApkUri != null) {
                        "נבחר: $pickedApkName (${TdMessageFormatter.formatFileSize(pickedApkSize)})"
                    } else {
                        "בחר קובץ APK להעלאה ל-Storage"
                    },
                    color = c.ink
                )
            }
            OutlinedTextField(
                value = fallbackApkUrl,
                onValueChange = {
                    // A changed link is a different APK: the version
                    // read from the old link no longer proves anything.
                    if (it != fallbackApkUrl) readApkVersionCode = null
                    fallbackApkUrl = it
                },
                label = { Text("או קישור ישיר ל-APK (אם לא נבחר קובץ)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            ZixGlassButton(
                text = if (readingApkInfo) "קורא פרטי עדכון…" else "קרא פרטי עדכון אוטומטית",
                onClick = {
                    readingApkInfo = true
                    scope.launch {
                        runCatching {
                            when {
                                pickedApkUri != null ->
                                    ApkMetadataReader.readFromUri(context, pickedApkUri!!)
                                fallbackApkUrl.isNotBlank() ->
                                    ApkMetadataReader.readFromUrl(context, fallbackApkUrl.trim())
                                else -> throw IllegalStateException("הדבק קישור APK או בחר קובץ קודם")
                            }
                        }.onSuccess { applyApkMetadata(it) }
                            .onFailure { onShowMessage("קריאת פרטי העדכון נכשלה: ${it.message}") }
                        readingApkInfo = false
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_read_update_info_button"),
                enabled = !isBusy && !readingApkInfo &&
                    (pickedApkUri != null || fallbackApkUrl.isNotBlank())
            )
            SettingsToggleRow(
                title = "עדכון חובה (חוסם שימוש עד לעדכון)",
                checked = mandatory,
                onCheckedChange = { mandatory = it }
            )
            if (apkUploadProgress != null) {
                LinearProgressIndicator(
                    progress = { apkUploadProgress },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "מעלה APK: ${(apkUploadProgress * 100).toInt()}%",
                        color = c.ac,
                        fontSize = 12.5.sp
                    )
                    ZixGlassButton(
                        text = "בטל העלאה",
                        onClick = onCancelUpload,
                        style = ZixGlassButtonStyle.Destructive
                    )
                }
            }
            ZixGlassButton(
                text = "פרסם גרסה",
                onClick = {
                    val vc = versionCodeStr.toLongOrNull()
                    if (vc == null) {
                        onShowMessage("יש להזין versionCode תקין")
                        return@ZixGlassButton
                    }
                    // Never publish from hand-typed numbers alone: a
                    // typed code that does not match the real APK is
                    // what makes the mandatory prompt come back after
                    // installing. Read the APK (file or link) first.
                    if (readApkVersionCode == null) {
                        onShowMessage(
                            "קודם לחץ \"קרא פרטי עדכון אוטומטית\" כדי לקרוא את הגרסה מה-APK עצמו — לא מפרסמים מגרסה מוקלדת ידנית"
                        )
                        return@ZixGlassButton
                    }
                    // Equal to the installed build is fine: users below
                    // it get the prompt, users already on it (the admin
                    // included) see nothing. Only older is blocked.
                    when (ZixFirebaseRulesHelper.checkPublishUpdate(
                        vc, BuildConfig.VERSION_CODE, readApkVersionCode
                    )) {
                        ZixFirebaseRulesHelper.PublishUpdateCheck.INVALID_CODE -> {
                            onShowMessage("יש להזין versionCode תקין")
                            return@ZixGlassButton
                        }
                        ZixFirebaseRulesHelper.PublishUpdateCheck.OLDER_THAN_INSTALLED -> {
                            onShowMessage(
                                "קוד הגרסה ($vc) נמוך מהמותקן אצלך (${BuildConfig.VERSION_CODE}) — " +
                                    "עדכון ישן לא יוצג למשתמשים עדכניים ואי אפשר לשנמך. " +
                                    "פרסם את הגרסה הנוכחית (${BuildConfig.VERSION_CODE}) או חדשה ממנה."
                            )
                            return@ZixGlassButton
                        }
                        ZixFirebaseRulesHelper.PublishUpdateCheck.APK_MISMATCH -> {
                            onShowMessage(
                                "קוד הגרסה שהוזן ($vc) לא תואם ל-APK שנקרא ($readApkVersionCode) — " +
                                    "אחרי התקנה בקשת העדכון תחזור. תקן ל-$readApkVersionCode."
                            )
                            return@ZixGlassButton
                        }
                        ZixFirebaseRulesHelper.PublishUpdateCheck.OK -> Unit
                    }
                    onPublishUpdate(
                        pickedApkUri,
                        pickedApkName,
                        pickedApkSize,
                        fallbackApkUrl.trim(),
                        vc,
                        versionName.trim(),
                        releaseNotes.trim(),
                        mandatory
                    ) { ok ->
                        if (ok) {
                            pickedApkUri = null
                            pickedApkName = ""
                            pickedApkSize = 0L
                            releaseNotes = ""
                            fallbackApkUrl = ""
                            readApkVersionCode = null
                            versionCodeStr = vc.toString()
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_publish_update_button"),
                enabled = !isBusy && versionName.isNotBlank() && (pickedApkUri != null || fallbackApkUrl.isNotBlank()),
                style = ZixGlassButtonStyle.Accent
            )
        }

        if (updates.isNotEmpty()) {
            SettingsGroupCard(title = "גרסאות שפורסמו (${updates.size})") {
                updates.forEachIndexed { idx, upd ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "v${upd.versionName} (${upd.versionCode})" + if (upd.mandatory) " • חובה" else "",
                                color = if (upd.mandatory) ZixDangerRed else c.ink,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            if (upd.releaseNotes.isNotBlank()) {
                                Text(upd.releaseNotes, color = c.mut, fontSize = 12.sp, maxLines = 2)
                            }
                        }
                        ZixGlassIconButton(
                            icon = Icons.Rounded.Edit,
                            contentDescription = "ערוך עדכון",
                            onClick = {
                                editingUpdate = upd
                                editNotes = upd.releaseNotes
                                editMandatory = upd.mandatory
                                editApkUrl = upd.apkUrl
                            },
                            enabled = !isBusy,
                            tint = c.ac
                        )
                        ZixGlassIconButton(
                            icon = Icons.Rounded.DeleteOutline,
                            contentDescription = "מחק גרסה",
                            onClick = { onDeleteUpdate(upd) },
                            enabled = !isBusy,
                            tint = ZixDangerRed
                        )
                    }
                    if (idx < updates.lastIndex) HorizontalDivider(color = c.line)
                }
            }
        }

        editingUpdate?.let { upd ->
            SettingsGroupCard(title = "עריכת עדכון v${upd.versionName} (${upd.versionCode})") {
                OutlinedTextField(
                    value = editNotes,
                    onValueChange = { editNotes = it },
                    label = { Text("תיאור העדכון (מה חדש?)") },
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = editApkUrl,
                    onValueChange = { editApkUrl = it },
                    label = { Text("קישור הורדה ל-APK") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                SettingsToggleRow(
                    title = "עדכון חובה (חוסם שימוש עד לעדכון)",
                    checked = editMandatory,
                    onCheckedChange = { editMandatory = it }
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ZixGlassButton(
                        text = if (editCheckingUrl) "בודק קישור…" else "שמור עריכה",
                        onClick = {
                            if (editApkUrl.isBlank()) {
                                onShowMessage("קישור ההורדה לא יכול להיות ריק")
                                return@ZixGlassButton
                            }
                            val newUrl = editApkUrl.trim()
                            if (newUrl == upd.apkUrl) {
                                onEditUpdate(upd, editNotes.trim(), editMandatory, newUrl) { ok ->
                                    if (ok) editingUpdate = null
                                }
                                return@ZixGlassButton
                            }
                            // A changed link must be re-read: saving a
                            // link to a different version than the doc
                            // claims re-creates the update loop.
                            editCheckingUrl = true
                            scope.launch {
                                val meta = runCatching {
                                    ApkMetadataReader.readFromUrl(context, newUrl)
                                }
                                editCheckingUrl = false
                                meta.onSuccess { m ->
                                    when {
                                        m.packageName != context.packageName ->
                                            onShowMessage("הקישור אינו APK של 2ixgram — לא נשמר")
                                        m.versionCode != upd.versionCode ->
                                            onShowMessage(
                                                "הקישור מוביל לגרסה ${m.versionCode} אבל העדכון רשום כ-${upd.versionCode} — לא נשמר"
                                            )
                                        else -> onEditUpdate(
                                            upd, editNotes.trim(), editMandatory, newUrl
                                        ) { ok -> if (ok) editingUpdate = null }
                                    }
                                }.onFailure {
                                    onShowMessage("קריאת ה-APK מהקישור נכשלה: ${it.message} — לא נשמר")
                                }
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_save_update_edit_button"),
                        enabled = !isBusy && !editCheckingUrl,
                        style = ZixGlassButtonStyle.Accent
                    )
                    ZixGlassButton(
                        text = "בטל",
                        onClick = { editingUpdate = null },
                        modifier = Modifier.weight(1f),
                        enabled = !isBusy
                    )
                }
            }
        }
    }
}
