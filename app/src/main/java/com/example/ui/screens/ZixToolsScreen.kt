package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.data.features.DeletedMessageUi
import com.example.data.tdlib.ChatMessageUi
import com.example.data.tdlib.ChatSummary
import com.example.data.prefs.ZixPrefsState
import com.example.ui.components.ZixGlassButton
import com.example.ui.components.ZixGlassButtonStyle
import com.example.ui.theme.LocalZixColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 6.2 tools: settings backup/restore, deleted-message archive,
 *  quick account switch, battery saver. */
@Composable
fun ZixToolsSubScreen(
    prefs: ZixPrefsState,
    glassEnabled: Boolean,
    deletedMessages: List<DeletedMessageUi>,
    accountSlots: List<Int>,
    activeAccountSlot: Int,
    accountName: (Int) -> String,
    onBack: () -> Unit,
    onExportBackup: (onReady: (String) -> Unit) -> Unit,
    onImportBackup: (String) -> Unit,
    onRefreshDeleted: () -> Unit,
    onClearDeleted: () -> Unit,
    onSwitchAccount: (Int) -> Unit,
    onAddAccount: () -> Unit,
    onSetPowerSaving: (Boolean) -> Unit,
    onSubmitFeedback: (stars: Int, text: String, screenshotBase64: String) -> Unit = { _, _, _ -> },
    // 6.3 hub wiring (defaults keep other call sites compiling).
    chats: List<ChatSummary> = emptyList(),
    activeMessages: List<ChatMessageUi> = emptyList(),
    activeChatId: Long = 0L,
    activeChatTitle: String = "",
    onSetChat3d: (Boolean) -> Unit = {},
    onOpenChat: (Long) -> Unit = {},
    onSendText: (Long, String) -> Unit = { _, _ -> },
    onSendPhoto: (Long, String, Int, Int) -> Unit = { _, _, _, _ -> },
    onSendStickerFile: (Long, String) -> Unit = { _, _ -> },
    onDownloadFile: (Int) -> Unit = {},
    onShowMessage: (String) -> Unit = {},
    onCloudBackup: () -> Unit = {},
    onCloudRestore: () -> Unit = {},
    scheduledMessages: List<Pair<Long, String>> = emptyList(),
    onRefreshScheduled: () -> Unit = {},
    onCancelScheduled: (Long) -> Unit = {}
) {
    val c = LocalZixColors.current
    val context = LocalContext.current
    var pendingBackup by remember { mutableStateOf<String?>(null) }

    val createDoc = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val json = pendingBackup
        pendingBackup = null
        if (uri != null && json != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use {
                    it.write(json.toByteArray(Charsets.UTF_8))
                }
            }
        }
    }
    val openDoc = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val raw = runCatching {
                context.contentResolver.openInputStream(uri)
                    ?.bufferedReader()?.readText().orEmpty()
            }.getOrDefault("")
            onImportBackup(raw)
        }
    }

    LaunchedEffect(Unit) { onRefreshDeleted() }

    // 6.2 rating: capture this screen before the dialog opens.
    val view = androidx.compose.ui.platform.LocalView.current
    var feedbackShot by remember {
        mutableStateOf<android.graphics.Bitmap?>(null)
    }
    var showFeedback by remember { mutableStateOf(false) }
    if (showFeedback) {
        FeedbackDialog(
            screenshot = feedbackShot,
            onDismiss = { showFeedback = false },
            onSubmit = { stars, text, shot ->
                showFeedback = false
                onSubmitFeedback(stars, text, shot)
            }
        )
    }

    SettingsSubScreenScaffold(
        title = "כלים וגיבוי",
        glassEnabled = glassEnabled,
        onBack = onBack
    ) {
        item {
            Zix63HubCards(
                chats = chats,
                activeMessages = activeMessages,
                activeChatId = activeChatId,
                activeChatTitle = activeChatTitle,
                chat3dEnabled = prefs.chat3dEnabled,
                onSetChat3d = onSetChat3d,
                onOpenChat = onOpenChat,
                onSendText = onSendText,
                onSendPhoto = onSendPhoto,
                onSendStickerFile = onSendStickerFile,
                onDownloadFile = onDownloadFile,
                onShowMessage = onShowMessage
            )
        }

        item {
            SettingsGroupCard(title = "דירוג ודיווח") {
                Text(
                    "דרג את האפליקציה או דווח על בעיה. יצורף צילום של המסך הנוכחי, ואפשר לטשטש פרטים לפני שליחה.",
                    color = c.mut, fontSize = 13.sp
                )
                ZixGlassButton(
                    text = "⭐ דרג / דווח על בעיה",
                    onClick = {
                        feedbackShot = captureAppScreen(view)
                        showFeedback = true
                    },
                    style = ZixGlassButtonStyle.Accent,
                    useBackdrop = false,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item {
            SettingsGroupCard(title = "גיבוי ושחזור הגדרות") {
                Text(
                    "שומר את כל ההגדרות לקובץ (בלי סיסמת נעילה). אפשר לשחזר במכשיר אחר.",
                    color = c.mut, fontSize = 13.sp
                )
                ZixGlassButton(
                    text = "גבה הגדרות לקובץ",
                    onClick = {
                        onExportBackup { json ->
                            pendingBackup = json
                            createDoc.launch("2ixgram-backup.json")
                        }
                    },
                    style = ZixGlassButtonStyle.Accent,
                    useBackdrop = false,
                    modifier = Modifier.fillMaxWidth()
                )
                ZixGlassButton(
                    text = "☁️ גבה לענן (הודעות שמורות)",
                    onClick = onCloudBackup,
                    style = ZixGlassButtonStyle.Accent,
                    useBackdrop = false,
                    modifier = Modifier.fillMaxWidth()
                )
                ZixGlassButton(
                    text = "☁️ שחזר מהענן",
                    onClick = onCloudRestore,
                    useBackdrop = false,
                    modifier = Modifier.fillMaxWidth()
                )
                ZixGlassButton(
                    text = "שחזר הגדרות מקובץ",
                    onClick = { openDoc.launch(arrayOf("application/json", "*/*")) },
                    useBackdrop = false,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item {
            SettingsGroupCard(title = "⏰ הודעות מתוזמנות בצ'אט הפעיל") {
                Text(
                    "לתזמן: לחיצה ארוכה על כפתור השליחה בצ'אט. כאן רואים ומבטלים מתוזמנות של הצ'אט הפתוח.",
                    color = c.mut, fontSize = 13.sp
                )
                ZixGlassButton(
                    text = "רענן רשימה",
                    onClick = onRefreshScheduled,
                    useBackdrop = false,
                    modifier = Modifier.fillMaxWidth()
                )
                if (scheduledMessages.isEmpty()) {
                    Text("אין הודעות מתוזמנות בצ'אט הפעיל", color = c.mut, fontSize = 13.sp)
                }
                scheduledMessages.forEach { (mid, label) ->
                    Text(label, color = c.ink, fontSize = 14.sp)
                    ZixGlassButton(
                        text = "בטל הודעה זו",
                        onClick = { onCancelScheduled(mid) },
                        useBackdrop = false,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        item {
            SettingsGroupCard(title = "מעבר מהיר בין חשבונות") {
                accountSlots.forEach { slot ->
                    Text(
                        text = if (slot == activeAccountSlot) {
                            "${accountName(slot)} — פעיל עכשיו"
                        } else {
                            accountName(slot)
                        },
                        color = c.ink, fontSize = 15.sp, fontWeight = FontWeight.Medium
                    )
                    if (slot != activeAccountSlot) {
                        ZixGlassButton(
                            text = "החלף לחשבון הזה",
                            onClick = { onSwitchAccount(slot) },
                            useBackdrop = false,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                ZixGlassButton(
                    text = "הוסף חשבון נוסף",
                    onClick = onAddAccount,
                    useBackdrop = false,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "ההחלפה מפעילה את האפליקציה מחדש, החשבון הנוכחי נשאר מחובר.",
                    color = c.mut, fontSize = 12.sp
                )
            }
        }

        item {
            SettingsGroupCard(title = "חיסכון בסוללה וביצועים") {
                SettingsToggleRow(
                    title = "מצב חיסכון בסוללה",
                    subtitle = "מכבה אנימציות, שלג וניגון אוטומטי של וידאו ו-GIF",
                    checked = prefs.powerSavingMode,
                    onCheckedChange = onSetPowerSaving
                )
            }
        }

        item {
            SettingsGroupCard(title = "הודעות שנמחקו (${deletedMessages.size})") {
                Text(
                    "הודעות שנמחקו בזמן שהאפליקציה פעלה נשמרות כאן במכשיר בלבד.",
                    color = c.mut, fontSize = 13.sp
                )
                if (deletedMessages.isEmpty()) {
                    Text("אין הודעות מחוקות שמורות.", color = c.mut, fontSize = 13.5.sp)
                } else {
                    val fmt = SimpleDateFormat("dd/MM HH:mm", Locale.getDefault())
                    deletedMessages.take(50).forEachIndexed { idx, item ->
                        Text(
                            "${item.chatTitle} • ${fmt.format(Date(item.deletedAtMs))}",
                            color = c.ac, fontSize = 12.5.sp, fontWeight = FontWeight.Bold
                        )
                        Text(item.preview, color = c.ink, fontSize = 14.sp)
                        if (idx < minOf(deletedMessages.size, 50) - 1) {
                            HorizontalDivider(color = c.line)
                        }
                    }
                    ZixGlassButton(
                        text = "נקה את הרשימה",
                        onClick = onClearDeleted,
                        useBackdrop = false,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
