package com.example.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.example.data.tdlib.TdMessageFormatter
import com.example.ui.theme.LocalZixColors
import com.example.ui.theme.ZixDangerRed
import com.example.ui.theme.ZixSuccessGreen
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
                Button(
                    onClick = onButtonClick,
                    colors = ButtonDefaults.buttonColors(containerColor = c.ac)
                ) {
                    Text(buttonLabel, color = Color.White, fontWeight = FontWeight.Bold)
                }
            } else {
                TextButton(onClick = onDismiss) {
                    Text("סגור", color = c.ac, fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = if (onButtonClick != null && buttonLabel.isNotBlank()) {
            {
                TextButton(onClick = onDismiss) {
                    Text("סגור", color = c.mut)
                }
            }
        } else null
    )
}

@OptIn(ExperimentalLayoutApi::class)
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
        Button(
            enabled = !isBusy,
            onClick = { editing = AnnouncementDoc() },
            colors = ButtonDefaults.buttonColors(containerColor = c.ac),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_new_announcement_button")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White)
            Spacer(modifier = Modifier.width(6.dp))
            Text("הכרזה חדשה", color = Color.White, fontWeight = FontWeight.Bold)
        }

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
                        Switch(
                            checked = ann.enabled,
                            enabled = !isBusy,
                            onCheckedChange = { onToggleEnabled(ann.id, it) }
                        )
                        IconButton(onClick = { editing = ann }, enabled = !isBusy) {
                            Icon(Icons.Rounded.Edit, contentDescription = "ערוך", tint = c.ac)
                        }
                        IconButton(onClick = { onDeleteAnnouncement(ann.id) }, enabled = !isBusy) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "מחק", tint = ZixDangerRed)
                        }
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
                    OutlinedButton(
                        enabled = !isBusy,
                        onClick = {
                            pickImg.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("העלה תמונה ל-Firebase Storage")
                    }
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
                Button(
                    enabled = !isBusy && title.isNotBlank(),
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
                    colors = ButtonDefaults.buttonColors(containerColor = c.ac)
                ) {
                    Text("שמור", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(enabled = !isBusy, onClick = { editing = null }) {
                    Text("ביטול", color = c.mut)
                }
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
                        Checkbox(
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
        Button(
            enabled = !isBusy && title.isNotBlank() && body.isNotBlank() && (targetAll || selectedUids.isNotEmpty()),
            onClick = {
                val chosen = users.filter { selectedUids.contains(it.uid) }
                onSendAlert(title.trim(), body.trim(), targetAll, chosen, sendEmail)
                title = ""
                body = ""
            },
            colors = ButtonDefaults.buttonColors(containerColor = c.ac),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_send_alert_button")
        ) {
            Icon(Icons.Rounded.Send, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("שלח התראה", color = Color.White, fontWeight = FontWeight.Bold)
        }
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
                    Switch(
                        checked = link.enabled,
                        onCheckedChange = { enabled ->
                            draftLinks[idx] = link.copy(enabled = enabled)
                        }
                    )
                    IconButton(onClick = { draftLinks.removeAt(idx) }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "הסר", tint = ZixDangerRed)
                    }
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
            OutlinedButton(
                enabled = newLabel.isNotBlank() && newUrl.isNotBlank(),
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
                modifier = Modifier.weight(1f)
            ) {
                Text("הוסף לרשימה")
            }
            Button(
                enabled = !isBusy,
                onClick = { onSaveLinks(draftLinks.toList()) },
                colors = ButtonDefaults.buttonColors(containerColor = c.ac),
                modifier = Modifier
                    .weight(1f)
                    .testTag("admin_save_links_button")
            ) {
                Text("שמור בשרת", color = Color.White, fontWeight = FontWeight.Bold)
            }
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
    onShowMessage: (String) -> Unit
) {
    val c = LocalZixColors.current
    val context = LocalContext.current
    var versionCodeStr by remember { mutableStateOf((BuildConfig.VERSION_CODE + 1).toString()) }
    var versionName by remember { mutableStateOf("1.2.0") }
    var releaseNotes by remember { mutableStateOf("") }
    var fallbackApkUrl by remember { mutableStateOf("") }
    var mandatory by remember { mutableStateOf(false) }
    var pickedApkUri by remember { mutableStateOf<Uri?>(null) }
    var pickedApkName by remember { mutableStateOf("") }
    var pickedApkSize by remember { mutableStateOf(0L) }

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
                label = { Text("שם גרסה (למשל 1.2.0)") },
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
            OutlinedButton(
                enabled = !isBusy,
                onClick = { apkPicker.launch(arrayOf("application/vnd.android.package-archive", "*/*")) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.UploadFile, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (pickedApkUri != null) {
                        "נבחר: $pickedApkName (${TdMessageFormatter.formatFileSize(pickedApkSize)})"
                    } else {
                        "בחר קובץ APK להעלאה ל-Storage"
                    }
                )
            }
            OutlinedTextField(
                value = fallbackApkUrl,
                onValueChange = { fallbackApkUrl = it },
                label = { Text("או קישור ישיר ל-APK (אם לא נבחר קובץ)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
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
                    TextButton(onClick = onCancelUpload) {
                        Text("בטל העלאה", color = ZixDangerRed)
                    }
                }
            }
            Button(
                enabled = !isBusy && versionName.isNotBlank() && (pickedApkUri != null || fallbackApkUrl.isNotBlank()),
                onClick = {
                    val vc = versionCodeStr.toLongOrNull()
                    if (vc == null || vc <= 0L) {
                        onShowMessage("יש להזין versionCode תקין")
                        return@Button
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
                            versionCodeStr = (vc + 1).toString()
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = c.ac),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_publish_update_button")
            ) {
                Text("פרסם גרסה", color = Color.White, fontWeight = FontWeight.Bold)
            }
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
                        IconButton(enabled = !isBusy, onClick = { onDeleteUpdate(upd) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "מחק גרסה", tint = ZixDangerRed)
                        }
                    }
                    if (idx < updates.lastIndex) HorizontalDivider(color = c.line)
                }
            }
        }
    }
}
