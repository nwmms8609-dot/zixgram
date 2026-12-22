package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.provider.MediaStore
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.features.FriendLocation
import com.example.data.features.ZIX_PHOTO_FILTERS
import com.example.data.features.ZixReminders
import com.example.data.features.zixAiMorningSummary
import com.example.data.features.zixChatBackupText
import com.example.data.features.zixCheckSpam
import com.example.data.features.zixCopyMediaOrganized
import com.example.data.features.zixCropBitmap
import com.example.data.features.zixDrawStrokes
import com.example.data.features.zixDrawTextOverlay
import com.example.data.features.zixApplyFilter
import com.example.data.features.zixLoadBitmap
import com.example.data.features.zixMakeStickerBitmap
import com.example.data.features.zixMorningSummary
import com.example.data.features.zixRotateBitmap
import com.example.data.features.zixSaveBitmapToCache
import com.example.data.features.zixSaveStickerWebp
import com.example.data.features.zixSharedLocations
import com.example.data.features.zixSmartSearch
import com.example.data.features.zixSuggestStyleReply
import com.example.data.features.zixTranslateImageFile
import com.example.data.tdlib.ChatMessageUi
import com.example.data.tdlib.ChatSummary
import com.example.data.tdlib.TdMediaSaver
import com.example.ui.components.ZixGlassButton
import com.example.ui.components.ZixGlassButtonStyle
import com.example.ui.theme.LocalZixColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 6.3 hub: friends map, photo editor, 3D chat toggle, AI in your style,
 * morning summary, reminders, smart search, organized media, driving
 * mode, image translation, chat backup, spam check, split view and
 * sticker maker. Honest limits are written on each card.
 */
@Composable
fun Zix63HubCards(
    chats: List<ChatSummary>,
    activeMessages: List<ChatMessageUi>,
    activeChatId: Long,
    activeChatTitle: String,
    chat3dEnabled: Boolean,
    onSetChat3d: (Boolean) -> Unit,
    onOpenChat: (Long) -> Unit,
    onSendText: (Long, String) -> Unit,
    onSendPhoto: (Long, String, Int, Int) -> Unit,
    onSendStickerFile: (Long, String) -> Unit,
    onDownloadFile: (Int) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val c = LocalZixColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current

    var showMap by remember { mutableStateOf(false) }
    var showEditor by remember { mutableStateOf(false) }
    var showSticker by remember { mutableStateOf(false) }
    var showTranslateImage by remember { mutableStateOf(false) }
    var showSplit by remember { mutableStateOf(false) }
    var showDriving by remember { mutableStateOf(false) }

    // ------------------------------------------------------------ map
    if (showMap) {
        FriendsMapDialog(
            locations = remember(activeMessages) { zixSharedLocations(activeMessages) },
            onDismiss = { showMap = false },
            onOpenChat = { showMap = false; onOpenChat(it) }
        )
    }
    if (showEditor) {
        PhotoEditorDialog(
            chats = chats,
            onDismiss = { showEditor = false },
            onSendPhoto = onSendPhoto,
            onShowMessage = onShowMessage
        )
    }
    if (showSticker) {
        StickerMakerDialog(
            chats = chats,
            onDismiss = { showSticker = false },
            onSendStickerFile = onSendStickerFile,
            onShowMessage = onShowMessage
        )
    }
    if (showTranslateImage) {
        TranslateImageDialog(onDismiss = { showTranslateImage = false })
    }
    if (showSplit) {
        SplitViewDialog(
            chats = chats,
            activeMessages = activeMessages,
            activeChatTitle = activeChatTitle,
            onDismiss = { showSplit = false },
            onOpenChat = { showSplit = false; onOpenChat(it) }
        )
    }
    if (showDriving) {
        DrivingModeDialog(
            chats = chats,
            onDismiss = { showDriving = false },
            onSendText = onSendText,
            onShowMessage = onShowMessage
        )
    }

    // ------------------------------------------------------- morning brief
    var morningText by remember(chats) { mutableStateOf(zixMorningSummary(chats)) }
    var morningBusy by remember { mutableStateOf(false) }

    // ---------------------------------------------------------- AI style
    var styleText by remember { mutableStateOf("") }
    var styleBusy by remember { mutableStateOf(false) }

    // -------------------------------------------------------- smart search
    var searchQuery by remember { mutableStateOf("") }
    var searchHits by remember { mutableStateOf<List<com.example.data.features.SmartSearchHit>>(emptyList()) }
    var searched by remember { mutableStateOf(false) }

    // --------------------------------------------------------------- spam
    var spamInput by remember { mutableStateOf("") }
    var spamResult by remember { mutableStateOf<String?>(null) }

    // ------------------------------------------------------------- backup
    var pendingBackup by remember { mutableStateOf<String?>(null) }
    val createBackupDoc = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        val text = pendingBackup
        pendingBackup = null
        if (uri != null && text != null) {
            val ok = runCatching {
                context.contentResolver.openOutputStream(uri)?.use {
                    it.write(text.toByteArray(Charsets.UTF_8))
                }
                true
            }.getOrDefault(false)
            onShowMessage(if (ok) "הגיבוי נשמר" else "שמירת הגיבוי נכשלה")
        }
    }

    // ------------------------------------------------------------ reminders
    var reminders by remember { mutableStateOf(ZixReminders.list(context)) }
    val reminderFmt = remember { SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    SettingsGroupCard(title = "✨ חידושי 6.3") {
        Text(
            "מפת חברים, עריכת תמונה, צ'אט תלת־ממדי, AI בסגנון שלך ועוד. " +
                "סרטון במסך מלא: פתחו סרטון ולחצו על כפתור המסך המלא.",
            color = c.mut, fontSize = 13.sp
        )
        SettingsToggleRow(
            title = "צ'אט תלת־ממדי",
            subtitle = "עומק ופרלקס לבועות עם הטיית הטלפון. אפשר לכבות בכל רגע",
            checked = chat3dEnabled,
            onCheckedChange = onSetChat3d
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ZixGlassButton(
                text = "🗺 מפת חברים",
                onClick = { showMap = true },
                useBackdrop = false,
                modifier = Modifier.weight(1f)
            )
            ZixGlassButton(
                text = "🎨 עריכת תמונה",
                onClick = { showEditor = true },
                useBackdrop = false,
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ZixGlassButton(
                text = "🏷 סטיקר מתמונה",
                onClick = { showSticker = true },
                useBackdrop = false,
                modifier = Modifier.weight(1f)
            )
            ZixGlassButton(
                text = "🔤 תרגום תמונה",
                onClick = { showTranslateImage = true },
                useBackdrop = false,
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ZixGlassButton(
                text = "🚗 מצב נהיגה",
                onClick = { showDriving = true },
                useBackdrop = false,
                modifier = Modifier.weight(1f)
            )
            ZixGlassButton(
                text = "◫ פיצול מסך",
                onClick = { showSplit = true },
                useBackdrop = false,
                modifier = Modifier.weight(1f)
            )
        }
    }

    SettingsGroupCard(title = "☀️ סיכום בוקר — מה פספסת") {
        Text(morningText, color = c.ink, fontSize = 13.5.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ZixGlassButton(
                text = "רענן",
                onClick = { morningText = zixMorningSummary(chats) },
                useBackdrop = false,
                modifier = Modifier.weight(1f)
            )
            ZixGlassButton(
                text = if (morningBusy) "מסכם…" else "סיכום חכם עם AI",
                onClick = {
                    if (!morningBusy) {
                        morningBusy = true
                        scope.launch {
                            val ai = zixAiMorningSummary(zixMorningSummary(chats))
                            morningBusy = false
                            if (ai.isNullOrBlank()) {
                                onShowMessage("ה-AI לא זמין כרגע, הסיכום המקומי נשאר")
                            } else {
                                morningText = ai
                            }
                        }
                    }
                },
                style = ZixGlassButtonStyle.Accent,
                useBackdrop = false,
                modifier = Modifier.weight(1f)
            )
        }
    }

    SettingsGroupCard(title = "✍️ AI בסגנון שלך") {
        Text(
            if (activeMessages.isEmpty()) {
                "פתחו צ'אט קודם, ואז חזרו לכאן — ההצעה נלמדת מההודעות שלכם בצ'אט הפעיל."
            } else {
                "הצעת תשובה לצ'אט \"$activeChatTitle\" בסגנון הכתיבה שלכם. " +
                    "שום דבר לא נשלח בלי אישור שלכם."
            },
            color = c.mut, fontSize = 13.sp
        )
        ZixGlassButton(
            text = if (styleBusy) "חושב בסגנון שלך…" else "הצע תשובה בסגנון שלי",
            onClick = {
                if (!styleBusy && activeMessages.isNotEmpty()) {
                    styleBusy = true
                    scope.launch {
                        styleText = zixSuggestStyleReply(activeMessages)
                        styleBusy = false
                    }
                }
            },
            style = ZixGlassButtonStyle.Accent,
            useBackdrop = false,
            modifier = Modifier.fillMaxWidth()
        )
        if (styleText.isNotBlank()) {
            OutlinedTextField(
                value = styleText,
                onValueChange = { styleText = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("ההצעה — אפשר לערוך") }
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ZixGlassButton(
                    text = "שלח לצ'אט",
                    onClick = {
                        if (activeChatId != 0L && styleText.isNotBlank()) {
                            onSendText(activeChatId, styleText.trim())
                            onShowMessage("נשלח לצ'אט $activeChatTitle")
                            styleText = ""
                        }
                    },
                    style = ZixGlassButtonStyle.Accent,
                    useBackdrop = false,
                    modifier = Modifier.weight(1f)
                )
                ZixGlassButton(
                    text = "העתק",
                    onClick = {
                        clipboard.setText(AnnotatedString(styleText))
                        onShowMessage("הועתק")
                    },
                    useBackdrop = false,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    SettingsGroupCard(title = "🔎 חיפוש חכם") {
        Text(
            "נסו: \"תמונה מהים אתמול\", \"סרטון השבוע\", \"קולית\". " +
                "מחפש בצ'אטים ובהודעות הטעונות של הצ'אט הפעיל.",
            color = c.mut, fontSize = 13.sp
        )
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("מה לחפש?") },
            singleLine = true
        )
        ZixGlassButton(
            text = "חפש",
            onClick = {
                searchHits = zixSmartSearch(searchQuery, chats, activeMessages)
                searched = true
            },
            style = ZixGlassButtonStyle.Accent,
            useBackdrop = false,
            modifier = Modifier.fillMaxWidth()
        )
        if (searched && searchHits.isEmpty()) {
            Text("לא נמצא כלום בהודעות הטעונות. נסו חיפוש רגיל ברשימת הצ'אטים.", color = c.mut, fontSize = 13.sp)
        }
        searchHits.take(20).forEach { hit ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onOpenChat(hit.chatId) }
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Text(
                    "${hit.kindLabel} • ${hit.title}",
                    color = c.ac, fontSize = 12.5.sp, fontWeight = FontWeight.Bold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Text(
                    hit.preview, color = c.ink, fontSize = 13.5.sp,
                    maxLines = 2, overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    SettingsGroupCard(title = "⏰ תזכורות מהודעות") {
        Text(
            "לחיצה ארוכה על הודעה ← \"תזכורת\". התזכורת תקפוץ כהתראה " +
                "(ייתכן איחור של כמה דקות כשהטלפון ישן).",
            color = c.mut, fontSize = 13.sp
        )
        if (reminders.isEmpty()) {
            Text("אין תזכורות פעילות.", color = c.mut, fontSize = 13.5.sp)
        }
        reminders.forEach { reminder ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "${reminder.chatTitle} • ${reminderFmt.format(Date(reminder.atMs))}",
                        color = c.ac, fontSize = 12.5.sp, fontWeight = FontWeight.Bold
                    )
                    Text(
                        reminder.text, color = c.ink, fontSize = 13.5.sp,
                        maxLines = 2, overflow = TextOverflow.Ellipsis
                    )
                }
                ZixGlassButton(
                    text = "בטל",
                    onClick = {
                        ZixReminders.cancel(context, reminder.id)
                        reminders = ZixReminders.list(context)
                    },
                    useBackdrop = false
                )
            }
        }
    }

    SettingsGroupCard(title = "🗂 מדיה מסודרת וגיבוי צ'אט") {
        Text(
            if (activeMessages.isEmpty()) {
                "פתחו צ'אט קודם — הפעולות עובדות על הצ'אט הפעיל."
            } else {
                "צ'אט פעיל: $activeChatTitle. מדיה שהורדה תועתק ל-" +
                    "Download/2ixgram/$activeChatTitle לפי תאריך."
            },
            color = c.mut, fontSize = 13.sp
        )
        ZixGlassButton(
            text = "הורד מדיה חסרה בצ'אט",
            onClick = {
                val missing = activeMessages.mapNotNull { it.media }
                    .filter { !it.isDownloaded && it.fileId > 0 }
                missing.forEach { onDownloadFile(it.fileId) }
                onShowMessage(
                    if (missing.isEmpty()) "כל המדיה הטעונה כבר הורדה"
                    else "מוריד ${missing.size} קבצים…"
                )
            },
            useBackdrop = false,
            modifier = Modifier.fillMaxWidth()
        )
        ZixGlassButton(
            text = "העתק מדיה מסודרת לפי תאריך",
            onClick = {
                scope.launch {
                    val count = withContext(Dispatchers.IO) {
                        zixCopyMediaOrganized(context, activeChatTitle, activeMessages)
                    }
                    onShowMessage(
                        if (count > 0) "הועתקו $count קבצים ל-Download/2ixgram"
                        else "אין מדיה מורדת בצ'אט הטעון"
                    )
                }
            },
            style = ZixGlassButtonStyle.Accent,
            useBackdrop = false,
            modifier = Modifier.fillMaxWidth()
        )
        ZixGlassButton(
            text = "גבה את הצ'אט לקובץ טקסט",
            onClick = {
                if (activeMessages.isNotEmpty()) {
                    pendingBackup = zixChatBackupText(activeChatTitle, activeMessages)
                    createBackupDoc.launch("2ixgram-chat-backup.txt")
                } else {
                    onShowMessage("פתחו צ'אט קודם")
                }
            },
            useBackdrop = false,
            modifier = Modifier.fillMaxWidth()
        )
    }

    SettingsGroupCard(title = "🛡 בדיקת ספאם וקישורים") {
        Text(
            "הדביקו הודעה חשודה ובדקו אותה מקומית, בלי לשלוח אותה לשום מקום. " +
                "גם בצ'אט עצמו תופיע אזהרה מתחת להודעה חשודה.",
            color = c.mut, fontSize = 13.sp
        )
        OutlinedTextField(
            value = spamInput,
            onValueChange = { spamInput = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("הודעה לבדיקה") },
            minLines = 2
        )
        ZixGlassButton(
            text = "בדוק",
            onClick = {
                val check = zixCheckSpam(spamInput)
                spamResult = when {
                    spamInput.isBlank() -> "הדביקו קודם הודעה"
                    check.isSuspicious ->
                        "⚠️ חשוד (ציון ${check.score}/100):\n" +
                            check.reasons.joinToString("\n") { "• $it" }
                    check.score > 0 ->
                        "יש סימנים קלים (ציון ${check.score}/100):\n" +
                            check.reasons.joinToString("\n") { "• $it" }
                    else -> "✅ לא נמצאו סימני הונאה מוכרים. עדיין להיזהר מקישורים."
                }
            },
            style = ZixGlassButtonStyle.Accent,
            useBackdrop = false,
            modifier = Modifier.fillMaxWidth()
        )
        spamResult?.let { Text(it, color = c.ink, fontSize = 13.5.sp) }
    }
    }
}

@Composable
private fun ChatPickerRow(
    chats: List<ChatSummary>,
    selectedChatId: Long,
    onSelect: (Long) -> Unit
) {
    val c = LocalZixColors.current
    val candidates = remember(chats) {
        chats.filter { it.isPrivateChat }.ifEmpty { chats }.take(12)
    }
    if (candidates.isEmpty()) {
        Text("אין צ'אטים לבחירה", color = c.mut, fontSize = 13.sp)
        return
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        candidates.forEach { chat ->
            val selected = chat.id == selectedChatId
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (selected) c.ac else c.acs)
                    .clickable { onSelect(chat.id) }
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text(
                    chat.title,
                    color = if (selected) Color.White else c.ink,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun FriendsMapDialog(
    locations: List<FriendLocation>,
    onDismiss: () -> Unit,
    onOpenChat: (Long) -> Unit
) {
    val c = LocalZixColors.current
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.card,
        title = { Text("🗺 מפת חברים", color = c.ink, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "רק מיקומים שחברים שיתפו בעצמם בטלגרם ונטענו בצ'אט הפעיל. " +
                        "אין מעקב ברקע ואין מיקום נסתר.",
                    color = c.mut, fontSize = 13.sp
                )
                if (locations.isEmpty()) {
                    Text(
                        "אין מיקומים משותפים בהודעות הטעונות. פתחו צ'אט שבו חבר שיתף מיקום ונסו שוב.",
                        color = c.ink, fontSize = 14.sp
                    )
                } else {
                    val minLat = locations.minOf { it.latitude }
                    val maxLat = locations.maxOf { it.latitude }
                    val minLon = locations.minOf { it.longitude }
                    val maxLon = locations.maxOf { it.longitude }
                    val latSpan = (maxLat - minLat).takeIf { it > 0.0001 } ?: 0.01
                    val lonSpan = (maxLon - minLon).takeIf { it > 0.0001 } ?: 0.01
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(c.acs.copy(alpha = 0.5f))
                    ) {
                        val gridColor = c.line
                        for (i in 1..3) {
                            drawLine(
                                gridColor,
                                Offset(size.width * i / 4f, 0f),
                                Offset(size.width * i / 4f, size.height),
                                strokeWidth = 1f
                            )
                            drawLine(
                                gridColor,
                                Offset(0f, size.height * i / 4f),
                                Offset(size.width, size.height * i / 4f),
                                strokeWidth = 1f
                            )
                        }
                        locations.forEach { loc ->
                            val x = ((loc.longitude - minLon) / lonSpan).toFloat()
                                .coerceIn(0.05f, 0.95f) * size.width
                            val y = (1f - ((loc.latitude - minLat) / latSpan).toFloat()
                                .coerceIn(0.05f, 0.95f)) * size.height
                            drawCircle(c.ac.copy(alpha = 0.25f), radius = 26f, center = Offset(x, y))
                            drawCircle(c.ac, radius = 10f, center = Offset(x, y))
                            drawCircle(Color.White, radius = 4f, center = Offset(x, y))
                        }
                    }
                    val fmt = SimpleDateFormat("dd/MM HH:mm", Locale.getDefault())
                    locations.forEach { loc ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onOpenChat(loc.chatId) }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Text(
                                "📍 ${loc.senderName} • ${fmt.format(Date(loc.dateSec * 1000L))}",
                                color = c.ink, fontSize = 14.sp, fontWeight = FontWeight.Medium
                            )
                            Text(
                                "${loc.latitude}, ${loc.longitude} — הקישו לפתיחת הצ'אט",
                                color = c.mut, fontSize = 12.sp
                            )
                        }
                        ZixGlassButton(
                            text = "פתח במפות",
                            onClick = {
                                val uri = Uri.parse(
                                    "geo:${loc.latitude},${loc.longitude}" +
                                        "?q=${loc.latitude},${loc.longitude}(${Uri.encode(loc.senderName)})"
                                )
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, uri)
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }
                            },
                            useBackdrop = false,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        },
        confirmButton = {
            ZixGlassButton(text = "סגור", onClick = onDismiss, useBackdrop = false)
        }
    )
}

@Composable
private fun PhotoEditorDialog(
    chats: List<ChatSummary>,
    onDismiss: () -> Unit,
    onSendPhoto: (Long, String, Int, Int) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val c = LocalZixColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var filter by remember { mutableStateOf("רגיל") }
    var overlayText by remember { mutableStateOf("") }
    var drawMode by remember { mutableStateOf(false) }
    val strokes = remember { mutableStateListOf<List<Pair<Float, Float>>>() }
    var selectedChatId by remember(chats) {
        mutableStateOf(chats.firstOrNull { it.isPrivateChat }?.id ?: chats.firstOrNull()?.id ?: 0L)
    }

    val pickImage = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                bitmap = withContext(Dispatchers.IO) { zixLoadBitmap(context, uri) }
                strokes.clear()
                filter = "רגיל"
                if (bitmap == null) onShowMessage("לא הצלחנו לפתוח את התמונה")
            }
        }
    }

    fun editedBitmap(): Bitmap? {
        var bmp = bitmap ?: return null
        bmp = zixApplyFilter(bmp, filter)
        bmp = zixDrawStrokes(bmp, strokes.toList())
        bmp = zixDrawTextOverlay(bmp, overlayText)
        return bmp
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.card,
        title = { Text("🎨 עריכת תמונה", color = c.ink, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 560.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "חיתוך, סיבוב, פילטרים, ציור וטקסט — הכול במכשיר. " +
                        "מחיקת אדם/החלפת רקע ב-AI לא כלולה כי אין שירות חינמי אמין לזה.",
                    color = c.mut, fontSize = 12.5.sp
                )
                ZixGlassButton(
                    text = if (bitmap == null) "בחר תמונה" else "בחר תמונה אחרת",
                    onClick = { pickImage.launch("image/*") },
                    style = ZixGlassButtonStyle.Accent,
                    useBackdrop = false,
                    modifier = Modifier.fillMaxWidth()
                )
                val bmp = bitmap
                if (bmp != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.Black)
                    ) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "תמונה לעריכה",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (drawMode) {
                            Canvas(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .pointerInput(Unit) {
                                        detectDragGestures(
                                            onDragStart = { offset ->
                                                strokes.add(
                                                    listOf(
                                                        offset.x / size.width to
                                                            offset.y / size.height
                                                    )
                                                )
                                            },
                                            onDrag = { change, _ ->
                                                val last = strokes.lastOrNull()
                                                if (last != null) {
                                                    strokes[strokes.lastIndex] = last +
                                                        (change.position.x / size.width to
                                                            change.position.y / size.height)
                                                }
                                            }
                                        )
                                    }
                            ) {
                                strokes.forEach { stroke ->
                                    for (i in 1 until stroke.size) {
                                        drawLine(
                                            Color.Red,
                                            Offset(stroke[i - 1].first * size.width, stroke[i - 1].second * size.height),
                                            Offset(stroke[i].first * size.width, stroke[i].second * size.height),
                                            strokeWidth = 6f
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ZixGlassButton(
                            text = "↻ סובב",
                            onClick = { bitmap = zixRotateBitmap(bmp, 90f) },
                            useBackdrop = false
                        )
                        ZixGlassButton(
                            text = "⬜ ריבוע",
                            onClick = { bitmap = zixCropBitmap(bmp, 1f, 1f) },
                            useBackdrop = false
                        )
                        ZixGlassButton(
                            text = "▭ 4:3",
                            onClick = { bitmap = zixCropBitmap(bmp, 4f, 3f) },
                            useBackdrop = false
                        )
                        ZixGlassButton(
                            text = "▯ 3:4",
                            onClick = { bitmap = zixCropBitmap(bmp, 3f, 4f) },
                            useBackdrop = false
                        )
                        ZixGlassButton(
                            text = if (drawMode) "✏️ ציור פעיל" else "✏️ צייר",
                            onClick = { drawMode = !drawMode },
                            useBackdrop = false
                        )
                        if (strokes.isNotEmpty()) {
                            ZixGlassButton(
                                text = "נקה ציור",
                                onClick = { strokes.clear() },
                                useBackdrop = false
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ZIX_PHOTO_FILTERS.forEach { name ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (filter == name) c.ac else c.acs)
                                    .clickable { filter = name }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    name,
                                    color = if (filter == name) Color.White else c.ink,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = overlayText,
                        onValueChange = { overlayText = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("טקסט על התמונה (אופציונלי)") },
                        singleLine = true
                    )
                    Text("לשלוח לצ'אט:", color = c.mut, fontSize = 12.5.sp)
                    ChatPickerRow(chats, selectedChatId) { selectedChatId = it }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ZixGlassButton(
                            text = "שלח לצ'אט",
                            onClick = {
                                val edited = editedBitmap()
                                if (edited != null && selectedChatId != 0L) {
                                    scope.launch {
                                        val file = withContext(Dispatchers.IO) {
                                            zixSaveBitmapToCache(
                                                context, edited,
                                                "zix_edit_${System.currentTimeMillis()}.jpg"
                                            )
                                        }
                                        if (file != null) {
                                            onSendPhoto(
                                                selectedChatId, file.absolutePath,
                                                edited.width, edited.height
                                            )
                                            onShowMessage("התמונה הערוכה נשלחה")
                                            onDismiss()
                                        } else {
                                            onShowMessage("שמירת התמונה נכשלה")
                                        }
                                    }
                                }
                            },
                            style = ZixGlassButtonStyle.Accent,
                            useBackdrop = false,
                            modifier = Modifier.weight(1f)
                        )
                        ZixGlassButton(
                            text = "שתף",
                            onClick = {
                                val edited = editedBitmap()
                                if (edited != null) {
                                    scope.launch {
                                        val file = withContext(Dispatchers.IO) {
                                            zixSaveBitmapToCache(
                                                context, edited,
                                                "zix_edit_${System.currentTimeMillis()}.jpg"
                                            )
                                        }
                                        if (file != null) {
                                            TdMediaSaver.shareTextOrMedia(
                                                context, "", file.absolutePath, "image/jpeg"
                                            )
                                        }
                                    }
                                }
                            },
                            useBackdrop = false,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        },
        confirmButton = {
            ZixGlassButton(text = "סגור", onClick = onDismiss, useBackdrop = false)
        }
    )
}

@Composable
private fun StickerMakerDialog(
    chats: List<ChatSummary>,
    onDismiss: () -> Unit,
    onSendStickerFile: (Long, String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val c = LocalZixColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var sticker by remember { mutableStateOf<Bitmap?>(null) }
    var busy by remember { mutableStateOf(false) }
    var selectedChatId by remember(chats) {
        mutableStateOf(chats.firstOrNull { it.isPrivateChat }?.id ?: chats.firstOrNull()?.id ?: 0L)
    }
    val pickImage = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            busy = true
            scope.launch {
                sticker = withContext(Dispatchers.IO) {
                    zixLoadBitmap(context, uri, 1024)?.let { zixMakeStickerBitmap(it) }
                }
                busy = false
                if (sticker == null) onShowMessage("לא הצלחנו לפתוח את התמונה")
            }
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.card,
        title = { Text("🏷 סטיקר מתמונה", color = c.ink, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "הרקע מוסר במכשיר לפי צבע הרקע. עובד הכי טוב על רקע חלק " +
                        "(קיר, שמיים). על רקע עמוס ההסרה חלקית.",
                    color = c.mut, fontSize = 12.5.sp
                )
                ZixGlassButton(
                    text = if (busy) "חותך רקע…" else "בחר תמונה",
                    onClick = { if (!busy) pickImage.launch("image/*") },
                    style = ZixGlassButtonStyle.Accent,
                    useBackdrop = false,
                    modifier = Modifier.fillMaxWidth()
                )
                sticker?.let { bmp ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(c.acs.copy(alpha = 0.6f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "סטיקר",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Text("לשלוח כסטיקר לצ'אט:", color = c.mut, fontSize = 12.5.sp)
                    ChatPickerRow(chats, selectedChatId) { selectedChatId = it }
                    ZixGlassButton(
                        text = "שלח כסטיקר",
                        onClick = {
                            if (selectedChatId != 0L) {
                                scope.launch {
                                    val file = withContext(Dispatchers.IO) {
                                        zixSaveStickerWebp(context, bmp)
                                    }
                                    if (file != null) {
                                        onSendStickerFile(selectedChatId, file.absolutePath)
                                        onShowMessage("הסטיקר נשלח")
                                        onDismiss()
                                    } else {
                                        onShowMessage("שמירת הסטיקר נכשלה")
                                    }
                                }
                            }
                        },
                        style = ZixGlassButtonStyle.Accent,
                        useBackdrop = false,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            ZixGlassButton(text = "סגור", onClick = onDismiss, useBackdrop = false)
        }
    )
}

@Composable
private fun TranslateImageDialog(onDismiss: () -> Unit) {
    val c = LocalZixColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var result by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val pickImage = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            busy = true
            result = null
            scope.launch {
                val out = withContext(Dispatchers.IO) {
                    val bmp = zixLoadBitmap(context, uri, 1600)
                    val file = bmp?.let {
                        zixSaveBitmapToCache(context, it, "zix_ocr_${System.currentTimeMillis()}.jpg")
                    }
                    file?.let { zixTranslateImageFile(it.absolutePath, "image/jpeg") }
                }
                busy = false
                result = out ?: "התרגום לא זמין כרגע (מכסת AI חינמית או רשת). נסו שוב מאוחר יותר."
            }
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.card,
        title = { Text("🔤 תרגום תמונה", color = c.ink, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "בחרו תמונה עם טקסט (שלט, צילום מסך) ותקבלו את המקור והתרגום לעברית. " +
                        "התמונה נשלחת ל-Gemini החינמי לצורך הקריאה.",
                    color = c.mut, fontSize = 12.5.sp
                )
                ZixGlassButton(
                    text = if (busy) "קורא ומתרגם…" else "בחר תמונה",
                    onClick = { if (!busy) pickImage.launch("image/*") },
                    style = ZixGlassButtonStyle.Accent,
                    useBackdrop = false,
                    modifier = Modifier.fillMaxWidth()
                )
                result?.let { Text(it, color = c.ink, fontSize = 14.sp) }
            }
        },
        confirmButton = {
            ZixGlassButton(text = "סגור", onClick = onDismiss, useBackdrop = false)
        }
    )
}

@Composable
private fun SplitViewDialog(
    chats: List<ChatSummary>,
    activeMessages: List<ChatMessageUi>,
    activeChatTitle: String,
    onDismiss: () -> Unit,
    onOpenChat: (Long) -> Unit
) {
    val c = LocalZixColors.current
    var selected by remember(chats) { mutableStateOf(chats.firstOrNull()) }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(c.bg)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "◫ פיצול מסך",
                    color = c.ink, fontSize = 18.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                ZixGlassButton(text = "סגור", onClick = onDismiss, useBackdrop = false)
            }
            Text(
                "משמאל רשימת צ'אטים, מימין הצ'אט הפעיל. הקשה על צ'אט פותחת אותו במסך מלא.",
                color = c.mut, fontSize = 12.5.sp
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(16.dp))
                        .background(c.card)
                        .verticalScroll(rememberScrollState())
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    chats.take(40).forEach { chat ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (selected?.id == chat.id) c.acs else Color.Transparent
                                )
                                .clickable { selected = chat }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Text(
                                chat.title, color = c.ink, fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                chat.lastMessagePreview, color = c.mut, fontSize = 11.5.sp,
                                maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(1.3f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(16.dp))
                        .background(c.card)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        selected?.title ?: activeChatTitle,
                        color = c.ink, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    selected?.let { chat ->
                        Text(
                            chat.lastMessagePreview, color = c.mut, fontSize = 13.sp,
                            maxLines = 3, overflow = TextOverflow.Ellipsis
                        )
                        if (chat.unreadCount > 0) {
                            Text(
                                "${chat.unreadCount} לא נקראו",
                                color = c.ac, fontSize = 12.5.sp, fontWeight = FontWeight.Bold
                            )
                        }
                        ZixGlassButton(
                            text = "פתח צ'אט",
                            onClick = { onOpenChat(chat.id) },
                            style = ZixGlassButtonStyle.Accent,
                            useBackdrop = false,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    HorizontalDivider(color = c.line)
                    Text(
                        "הודעות אחרונות בצ'אט הפעיל ($activeChatTitle):",
                        color = c.mut, fontSize = 12.sp
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (activeMessages.isEmpty()) {
                            Text("אין צ'אט פעיל טעון.", color = c.mut, fontSize = 13.sp)
                        }
                        activeMessages.take(30).reversed().forEach { msg ->
                            Text(
                                (if (msg.isOutgoing) "אני: " else "${msg.senderName}: ") +
                                    msg.text.ifBlank { msg.caption }.ifBlank { "מדיה" },
                                color = c.ink, fontSize = 12.5.sp,
                                maxLines = 2, overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DrivingModeDialog(
    chats: List<ChatSummary>,
    onDismiss: () -> Unit,
    onSendText: (Long, String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val c = LocalZixColors.current
    val context = LocalContext.current
    var replyText by remember { mutableStateOf("") }
    var selectedChatId by remember(chats) {
        mutableStateOf(
            chats.firstOrNull { it.unreadCount > 0 }?.id
                ?: chats.firstOrNull { it.isPrivateChat }?.id
                ?: chats.firstOrNull()?.id ?: 0L
        )
    }
    var ttsReady by remember { mutableStateOf(false) }
    val tts = remember {
        TextToSpeech(context) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            runCatching { tts.stop(); tts.shutdown() }
        }
    }
    val speechLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) replyText = spoken
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.card,
        title = { Text("🚗 מצב נהיגה", color = c.ink, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "האפליקציה מקריאה מה פספסתם, ואפשר להכתיב תשובה בקול. " +
                        "השליחה רק אחרי אישור שלכם. אל תיגעו בטלפון בנהיגה.",
                    color = c.mut, fontSize = 12.5.sp
                )
                Text(zixMorningSummary(chats), color = c.ink, fontSize = 13.5.sp)
                ZixGlassButton(
                    text = "🔊 הקרא לי",
                    onClick = {
                        runCatching {
                            tts.language = Locale("he", "IL")
                            tts.speak(
                                zixMorningSummary(chats),
                                TextToSpeech.QUEUE_FLUSH, null, "zix-driving"
                            )
                        }.onFailure { onShowMessage("הקראה לא זמינה במכשיר") }
                        if (!ttsReady) onShowMessage("מנוע ההקראה מתחמם, נסו שוב")
                    },
                    style = ZixGlassButtonStyle.Accent,
                    useBackdrop = false,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("תשובה קולית לצ'אט:", color = c.mut, fontSize = 12.5.sp)
                ChatPickerRow(chats, selectedChatId) { selectedChatId = it }
                ZixGlassButton(
                    text = "🎤 הכתב תשובה",
                    onClick = {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(
                                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                            )
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "he-IL")
                            putExtra(RecognizerIntent.EXTRA_PROMPT, "דברו עכשיו")
                        }
                        runCatching { speechLauncher.launch(intent) }
                            .onFailure { onShowMessage("זיהוי דיבור לא זמין במכשיר") }
                    },
                    useBackdrop = false,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = replyText,
                    onValueChange = { replyText = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("התשובה — אפשר לערוך לפני שליחה") }
                )
                ZixGlassButton(
                    text = "שלח תשובה",
                    onClick = {
                        if (selectedChatId != 0L && replyText.isNotBlank()) {
                            onSendText(selectedChatId, replyText.trim())
                            onShowMessage("התשובה נשלחה")
                            replyText = ""
                        }
                    },
                    style = ZixGlassButtonStyle.Accent,
                    useBackdrop = false,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            ZixGlassButton(text = "סגור", onClick = onDismiss, useBackdrop = false)
        }
    )
}
