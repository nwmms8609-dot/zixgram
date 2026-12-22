package com.example.data.features

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import androidx.core.app.NotificationCompat
import com.example.BuildConfig
import com.example.MainActivity
import com.example.R
import com.example.data.ai.zixAiRemoteReply
import com.example.data.tdlib.ChatMessageUi
import com.example.data.tdlib.ChatSummary
import com.example.data.tdlib.MediaKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

// 6.3 feature pack helpers. Everything here is local/free: reminders,
// spam/link checks, smart local search, morning summary, chat backup,
// organized media copies, photo editing, sticker background removal
// (corner flood-fill, best on a plain background), style replies and
// image OCR+translation through the existing free Gemini tier.
// Nothing here touches the Kyant glass engine.

// ---------------------------------------------------------------- reminders
data class ZixReminder(
    val id: Long,
    val chatId: Long,
    val chatTitle: String,
    val text: String,
    val atMs: Long
)

object ZixReminders {
    private const val PREFS = "zix_reminders"
    private const val KEY = "items"

    fun list(context: Context): List<ZixReminder> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY, "[]") ?: "[]"
        val arr = runCatching { JSONArray(raw) }.getOrDefault(JSONArray())
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            ZixReminder(
                id = o.optLong("id"),
                chatId = o.optLong("chatId"),
                chatTitle = o.optString("chat"),
                text = o.optString("text"),
                atMs = o.optLong("at")
            )
        }.sortedBy { it.atMs }
    }

    private fun save(context: Context, items: List<ZixReminder>) {
        val arr = JSONArray()
        items.forEach {
            arr.put(
                JSONObject().put("id", it.id).put("chatId", it.chatId)
                    .put("chat", it.chatTitle).put("text", it.text).put("at", it.atMs)
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY, arr.toString()).apply()
    }

    fun add(context: Context, chatId: Long, chatTitle: String, text: String, atMs: Long): ZixReminder {
        val reminder = ZixReminder(
            id = System.currentTimeMillis(),
            chatId = chatId,
            chatTitle = chatTitle,
            text = text.take(300),
            atMs = atMs
        )
        save(context, list(context) + reminder)
        schedule(context, reminder)
        return reminder
    }

    fun cancel(context: Context, id: Long) {
        save(context, list(context).filter { it.id != id })
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        alarm?.cancel(pendingIntent(context, id, "", ""))
    }

    fun remove(context: Context, id: Long) {
        save(context, list(context).filter { it.id != id })
    }

    private fun pendingIntent(context: Context, id: Long, title: String, text: String): PendingIntent {
        val intent = Intent(context, ZixReminderReceiver::class.java).apply {
            putExtra("reminder_id", id)
            putExtra("reminder_title", title)
            putExtra("reminder_text", text)
        }
        return PendingIntent.getBroadcast(
            context, (id % 100000).toInt(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun schedule(context: Context, reminder: ZixReminder) {
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        // Inexact on purpose: no exact-alarm permission, may drift a few
        // minutes when the phone is dozing. Honest trade-off, no fake promise.
        runCatching {
            alarm.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP, reminder.atMs,
                pendingIntent(context, reminder.id, reminder.chatTitle, reminder.text)
            )
        }
    }
}

class ZixReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra("reminder_id", 0L)
        val title = intent.getStringExtra("reminder_title").orEmpty()
        val text = intent.getStringExtra("reminder_text").orEmpty()
        ZixReminders.remove(context, id)
        val manager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel("zix_reminders", "תזכורות 2ixgram", NotificationManager.IMPORTANCE_HIGH)
                    .apply { description = "תזכורות מהודעות" }
            )
        }
        val open = PendingIntent.getActivity(
            context, 77001,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, "zix_reminders")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("תזכורת: ${title.ifBlank { "2ixgram" }}")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(open)
            .build()
        runCatching { manager.notify(77000 + (id % 1000).toInt(), notification) }
    }
}

/** Tomorrow at 09:00 local time, for the reminder choices. */
fun zixTomorrowMorningMs(): Long {
    val cal = Calendar.getInstance()
    cal.add(Calendar.DAY_OF_YEAR, 1)
    cal.set(Calendar.HOUR_OF_DAY, 9)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}

// ------------------------------------------------------------- spam / links
data class SpamCheck(val score: Int, val reasons: List<String>) {
    val isSuspicious: Boolean get() = score >= 40
}

private val ZIX_URL_REGEX = Regex("""(?i)\b(?:https?://|www\.)[^\s<>"']+""")
private val ZIX_SHORTENERS = setOf(
    "bit.ly", "tinyurl.com", "t.co", "goo.gl", "rb.gy", "cutt.ly",
    "is.gd", "shorturl.at", "tiny.cc", "rebrand.ly", "bl.ink"
)
private val ZIX_SUSPICIOUS_TLDS = setOf(
    "zip", "mov", "xyz", "top", "click", "loan", "work", "gq", "tk", "ml", "cf", "buzz", "rest"
)
private val ZIX_BRANDS = listOf(
    "telegram" to listOf("telegram.org", "t.me", "telegram.me"),
    "whatsapp" to listOf("whatsapp.com", "wa.me"),
    "paypal" to listOf("paypal.com"),
    "google" to listOf("google.com", "google.co.il", "goo.gl"),
    "apple" to listOf("apple.com", "icloud.com"),
    "microsoft" to listOf("microsoft.com", "live.com", "outlook.com"),
    "binance" to listOf("binance.com"),
    "bit" to listOf("bitpay.co.il")
)

/** Local heuristic spam/scam check. No network, no sending the text anywhere. */
fun zixCheckSpam(text: String): SpamCheck {
    if (text.isBlank()) return SpamCheck(0, emptyList())
    val lower = text.lowercase(Locale.ROOT)
    val reasons = mutableListOf<String>()
    var score = 0
    val urls = ZIX_URL_REGEX.findAll(text).map { it.value }.toList()

    if (urls.size >= 3) {
        score += 15
        reasons += "הרבה קישורים בהודעה אחת"
    }
    for (url in urls) {
        val host = url.substringAfter("://", url)
            .substringBefore('/').substringBefore('?').substringBefore('#')
            .substringAfter('@').lowercase(Locale.ROOT).removePrefix("www.")
        if (url.startsWith("http://", ignoreCase = true)) {
            score += 15
            reasons += "קישור לא מאובטח (http)"
        }
        if (host in ZIX_SHORTENERS) {
            score += 25
            reasons += "קישור מקוצר שמסתיר לאן הוא מוביל"
        }
        if (host.matches(Regex("""\d{1,3}(\.\d{1,3}){3}"""))) {
            score += 35
            reasons += "הקישור מוביל לכתובת IP במקום לאתר מוכר"
        }
        if (host.contains("xn--")) {
            score += 30
            reasons += "שם אתר מתחזה עם תווים מוסתרים"
        }
        val tld = host.substringAfterLast('.', "")
        if (tld in ZIX_SUSPICIOUS_TLDS) {
            score += 20
            reasons += "סיומת אתר חשודה (.$tld)"
        }
        if (url.contains('@') && url.substringBefore('@').contains("://")) {
            score += 25
            reasons += "הקישור מסתיר את היעד האמיתי אחרי @"
        }
        for ((brand, official) in ZIX_BRANDS) {
            if (host.contains(brand) && official.none { host == it || host.endsWith(".$it") }) {
                score += 40
                reasons += "האתר מתחזה ל-$brand אבל אינו האתר הרשמי"
            }
        }
        if (host.count { it == '-' } >= 3) {
            score += 10
            reasons += "שם אתר ארוך עם הרבה מקפים"
        }
    }

    val urgency = listOf(
        "דחוף", "מיידי", "החשבון ייחסם", "ייחסם היום", "תוך 24 שעות",
        "urgent", "account will be blocked", "verify now", "אמת עכשיו"
    )
    if (urls.isNotEmpty() && urgency.any { lower.contains(it) }) {
        score += 25
        reasons += "לחץ זמן + קישור, סימן קלאסי להונאה"
    }
    val money = listOf(
        "זכית", "פרס", "כסף חינם", "ביטקוין חינם", "השקעה מובטחת",
        "you won", "free money", "guaranteed profit", "double your"
    )
    if (money.any { lower.contains(it) }) {
        score += 25
        reasons += "הבטחת כסף/פרס"
    }
    val secret = listOf(
        "קוד אימות", "שלח את הקוד", "סיסמה", "verification code",
        "send the code", "seed phrase", "מפתח פרטי"
    )
    if (secret.any { lower.contains(it) }) {
        score += 30
        reasons += "מבקש קוד אימות או סיסמה — לעולם לא לשלוח"
    }
    return SpamCheck(score.coerceAtMost(100), reasons.distinct())
}

// ------------------------------------------------------------ morning brief
/** Local one-line-per-chat summary of what was missed. */
fun zixMorningSummary(chats: List<ChatSummary>): String {
    val unread = chats.filter { it.unreadCount > 0 }
        .sortedWith(compareByDescending<ChatSummary> { it.unreadCount }
            .thenByDescending { it.lastMessageDateSec })
    if (unread.isEmpty()) return "אין הודעות לא נקראות. הכול מעודכן ✅"
    val total = unread.sumOf { it.unreadCount }
    val sb = StringBuilder()
    sb.append("יש $total הודעות לא נקראות ב-${unread.size} צ'אטים:\n")
    unread.take(15).forEach { chat ->
        val preview = chat.lastMessagePreview.replace('\n', ' ').take(70)
        sb.append("• ${chat.title} (${chat.unreadCount}) — $preview\n")
    }
    if (unread.size > 15) sb.append("ועוד ${unread.size - 15} צ'אטים…")
    return sb.toString().trim()
}

// -------------------------------------------------------------- smart search
data class SmartSearchHit(
    val chatId: Long,
    val messageId: Long?,
    val title: String,
    val preview: String,
    val kindLabel: String,
    val score: Int
)

private val ZIX_KIND_WORDS: Map<String, Set<MediaKind>> = mapOf(
    "תמונה" to setOf(MediaKind.PHOTO),
    "תמונות" to setOf(MediaKind.PHOTO),
    "צילום" to setOf(MediaKind.PHOTO),
    "סרטון" to setOf(MediaKind.VIDEO, MediaKind.ANIMATION, MediaKind.VIDEO_NOTE),
    "וידאו" to setOf(MediaKind.VIDEO, MediaKind.ANIMATION, MediaKind.VIDEO_NOTE),
    "קולית" to setOf(MediaKind.VOICE),
    "הקלטה" to setOf(MediaKind.VOICE, MediaKind.AUDIO),
    "שיר" to setOf(MediaKind.AUDIO),
    "קובץ" to setOf(MediaKind.DOCUMENT),
    "מיקום" to setOf(MediaKind.LOCATION),
    "סטיקר" to setOf(MediaKind.STICKER),
    "photo" to setOf(MediaKind.PHOTO),
    "video" to setOf(MediaKind.VIDEO, MediaKind.ANIMATION),
    "voice" to setOf(MediaKind.VOICE),
    "file" to setOf(MediaKind.DOCUMENT)
)

fun zixKindLabel(kind: MediaKind?): String = when (kind) {
    MediaKind.PHOTO -> "🖼 תמונה"
    MediaKind.VIDEO -> "🎬 סרטון"
    MediaKind.ANIMATION -> "🎞 GIF"
    MediaKind.VIDEO_NOTE -> "⭕ סרטון עגול"
    MediaKind.VOICE -> "🎤 קולית"
    MediaKind.AUDIO -> "🎵 אודיו"
    MediaKind.DOCUMENT -> "📄 קובץ"
    MediaKind.LOCATION -> "📍 מיקום"
    MediaKind.STICKER -> "🏷 סטיקר"
    MediaKind.CONTACT -> "👤 איש קשר"
    null -> "💬 הודעה"
}

/**
 * Local smart search over the loaded chats and the currently loaded
 * messages. Understands media words (תמונה/סרטון/קולית…), date words
 * (היום/אתמול/השבוע) and plain text terms. It cannot see messages that
 * were never loaded — the global search in the chat list covers those.
 */
fun zixSmartSearch(
    query: String,
    chats: List<ChatSummary>,
    messages: List<ChatMessageUi>
): List<SmartSearchHit> {
    val clean = query.trim().lowercase(Locale.ROOT)
    if (clean.isBlank()) return emptyList()
    val words = clean.split(Regex("\\s+")).filter { it.isNotBlank() }
    val kinds = words.flatMap { ZIX_KIND_WORDS[it].orEmpty() }.toSet()
    val nowSec = System.currentTimeMillis() / 1000
    val dayStart = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis / 1000
    val fromSec: Long = when {
        words.any { it == "היום" || it == "today" } -> dayStart
        words.any { it == "אתמול" || it == "yesterday" } -> dayStart - 86_400
        words.any { it == "השבוע" || it == "שבוע" } -> nowSec - 7 * 86_400
        words.any { it == "החודש" || it == "חודש" } -> nowSec - 30 * 86_400
        else -> 0L
    }
    val stop = setOf("היום", "אתמול", "השבוע", "שבוע", "החודש", "חודש", "today", "yesterday") +
        ZIX_KIND_WORDS.keys
    val terms = words.filter { it !in stop && it.length > 1 }
    val chatTitles = chats.associate { it.id to it.title }

    val hits = mutableListOf<SmartSearchHit>()
    for (msg in messages) {
        if (fromSec > 0 && msg.dateSec < fromSec) continue
        val kind = msg.media?.kind
        if (kinds.isNotEmpty() && kind !in kinds) continue
        val hay = (msg.text + " " + msg.caption + " " + msg.senderName + " " +
            (chatTitles[msg.chatId] ?: "")).lowercase(Locale.ROOT)
        if (terms.isNotEmpty() && !terms.all { hay.contains(it) }) continue
        var score = 10
        if (kinds.isNotEmpty()) score += 20
        terms.forEach { if (hay.contains(it)) score += 5 }
        if (msg.media?.isDownloaded == true) score += 2
        hits += SmartSearchHit(
            chatId = msg.chatId,
            messageId = msg.id,
            title = chatTitles[msg.chatId] ?: msg.senderName,
            preview = (msg.text.ifBlank { msg.caption }).replace('\n', ' ')
                .ifBlank { zixKindLabel(kind) }.take(90),
            kindLabel = zixKindLabel(kind),
            score = score
        )
    }
    if (kinds.isEmpty()) {
        for (chat in chats) {
            val hay = (chat.title + " " + chat.lastMessagePreview).lowercase(Locale.ROOT)
            if (terms.isNotEmpty() && terms.all { hay.contains(it) }) {
                hits += SmartSearchHit(
                    chatId = chat.id, messageId = null, title = chat.title,
                    preview = chat.lastMessagePreview.replace('\n', ' ').take(90),
                    kindLabel = "💬 צ'אט", score = 8
                )
            }
        }
    }
    return hits.sortedByDescending { it.score }.take(60)
}

// --------------------------------------------------------------- chat backup
/** Plain-text backup of the loaded messages of one chat, oldest first. */
fun zixChatBackupText(chatTitle: String, messages: List<ChatMessageUi>): String {
    val fmt = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
    val sb = StringBuilder()
    sb.append("גיבוי צ'אט: $chatTitle\n")
    sb.append("נוצר ב-2ixgram ב-${fmt.format(Date())}\n")
    sb.append("הודעות טעונות: ${messages.size}\n")
    sb.append("----------------------------------------\n")
    messages.reversed().forEach { msg ->
        val whenText = fmt.format(Date(msg.dateSec * 1000L))
        val who = if (msg.isOutgoing) "אני" else msg.senderName
        val body = msg.text.ifBlank { msg.caption }
        sb.append("[$whenText] $who: ")
        if (body.isNotBlank()) sb.append(body)
        msg.media?.let { media ->
            if (body.isNotBlank()) sb.append(' ')
            sb.append("[${zixKindLabel(media.kind)}")
            if (media.fileName.isNotBlank()) sb.append(": ${media.fileName}")
            sb.append(']')
        }
        sb.append('\n')
    }
    return sb.toString()
}

// --------------------------------------------------------- organized media
private fun zixSafeFolder(name: String): String =
    name.replace(Regex("[\\\\/:*?\"<>|]"), "_").trim().ifBlank { "chat" }.take(40)

/**
 * Copies already-downloaded media of a chat into
 * Download/2ixgram/<chat>/<yyyy-MM-dd>/ (MediaStore on Android 10+).
 * Returns how many files were copied. Blocking: call on IO.
 */
fun zixCopyMediaOrganized(
    context: Context,
    chatTitle: String,
    messages: List<ChatMessageUi>
): Int {
    val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    var copied = 0
    for (msg in messages) {
        val media = msg.media ?: continue
        val path = media.localPath?.takeIf { it.isNotBlank() } ?: continue
        val src = File(path)
        if (!src.exists() || src.length() == 0L) continue
        val dateFolder = dateFmt.format(Date(msg.dateSec * 1000L))
        val ext = src.extension.ifBlank {
            when (media.kind) {
                MediaKind.PHOTO -> "jpg"
                MediaKind.VIDEO, MediaKind.ANIMATION, MediaKind.VIDEO_NOTE -> "mp4"
                MediaKind.VOICE -> "ogg"
                MediaKind.AUDIO -> "mp3"
                else -> "bin"
            }
        }
        val name = media.fileName.takeIf { it.isNotBlank() }
            ?: "zix_${msg.id}.$ext"
        val mime = media.mimeType.ifBlank { "application/octet-stream" }
        val ok = if (Build.VERSION.SDK_INT >= 29) {
            runCatching {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, name)
                    put(MediaStore.Downloads.MIME_TYPE, mime)
                    put(
                        MediaStore.Downloads.RELATIVE_PATH,
                        Environment.DIRECTORY_DOWNLOADS +
                            "/2ixgram/${zixSafeFolder(chatTitle)}/$dateFolder"
                    )
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val uri = context.contentResolver.insert(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI, values
                ) ?: return@runCatching false
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    src.inputStream().use { it.copyTo(out) }
                } ?: return@runCatching false
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                context.contentResolver.update(uri, values, null, null)
                true
            }.getOrDefault(false)
        } else {
            runCatching {
                val dir = File(
                    context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS),
                    "2ixgram/${zixSafeFolder(chatTitle)}/$dateFolder"
                )
                dir.mkdirs()
                src.copyTo(File(dir, name), overwrite = true)
                true
            }.getOrDefault(false)
        }
        if (ok) copied++
    }
    return copied
}

// ------------------------------------------------------------ photo editing
fun zixLoadBitmap(context: Context, uri: Uri, maxDim: Int = 2048): Bitmap? {
    return runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, bounds)
        }
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxDim) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, opts)
        }
    }.getOrNull()
}

fun zixLoadBitmapFile(path: String, maxDim: Int = 2048): Bitmap? {
    return runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxDim) sample *= 2
        BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
    }.getOrNull()
}

fun zixRotateBitmap(src: Bitmap, degrees: Float): Bitmap {
    val matrix = Matrix().apply { postRotate(degrees) }
    return Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true)
}

/** Center crop to a width:height aspect (e.g. 1f to 1f for square). */
fun zixCropBitmap(src: Bitmap, aspectW: Float, aspectH: Float): Bitmap {
    val target = aspectW / aspectH
    val current = src.width.toFloat() / src.height.toFloat()
    val w: Int
    val h: Int
    if (current > target) {
        h = src.height
        w = (h * target).toInt().coerceIn(1, src.width)
    } else {
        w = src.width
        h = (w / target).toInt().coerceIn(1, src.height)
    }
    val x = (src.width - w) / 2
    val y = (src.height - h) / 2
    return Bitmap.createBitmap(src, x, y, w, h)
}

val ZIX_PHOTO_FILTERS = listOf("רגיל", "שחור-לבן", "ספיה", "חי", "חם", "קר")

fun zixApplyFilter(src: Bitmap, filter: String): Bitmap {
    if (filter == "רגיל") return src
    val matrix = ColorMatrix()
    when (filter) {
        "שחור-לבן" -> matrix.setSaturation(0f)
        "ספיה" -> {
            matrix.setSaturation(0.25f)
            matrix.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        1.07f, 0f, 0f, 0f, 12f,
                        0f, 0.95f, 0f, 0f, 4f,
                        0f, 0f, 0.78f, 0f, -8f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
        "חי" -> matrix.setSaturation(1.55f)
        "חם" -> matrix.set(
            floatArrayOf(
                1.12f, 0f, 0f, 0f, 10f,
                0f, 1.02f, 0f, 0f, 2f,
                0f, 0f, 0.88f, 0f, -10f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        "קר" -> matrix.set(
            floatArrayOf(
                0.9f, 0f, 0f, 0f, -8f,
                0f, 1.0f, 0f, 0f, 0f,
                0f, 0f, 1.14f, 0f, 12f,
                0f, 0f, 0f, 1f, 0f
            )
        )
    }
    val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
    val paint = Paint().apply { colorFilter = ColorMatrixColorFilter(matrix) }
    Canvas(out).drawBitmap(src, 0f, 0f, paint)
    return out
}

/** Strokes are lists of normalized (0..1) points. */
fun zixDrawStrokes(
    src: Bitmap,
    strokes: List<List<Pair<Float, Float>>>,
    color: Int = Color.RED
): Bitmap {
    if (strokes.isEmpty()) return src
    val out = src.copy(Bitmap.Config.ARGB_8888, true)
    val canvas = Canvas(out)
    val paint = Paint().apply {
        this.color = color
        style = Paint.Style.STROKE
        strokeWidth = max(4f, src.width * 0.012f)
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        isAntiAlias = true
    }
    for (stroke in strokes) {
        for (i in 1 until stroke.size) {
            canvas.drawLine(
                stroke[i - 1].first * src.width, stroke[i - 1].second * src.height,
                stroke[i].first * src.width, stroke[i].second * src.height, paint
            )
        }
        if (stroke.size == 1) {
            canvas.drawPoint(stroke[0].first * src.width, stroke[0].second * src.height, paint)
        }
    }
    return out
}

fun zixDrawTextOverlay(src: Bitmap, text: String): Bitmap {
    if (text.isBlank()) return src
    val out = src.copy(Bitmap.Config.ARGB_8888, true)
    val canvas = Canvas(out)
    val textSize = max(28f, src.width * 0.07f)
    val paint = Paint().apply {
        color = Color.WHITE
        this.textSize = textSize
        isAntiAlias = true
        setShadowLayer(6f, 0f, 2f, Color.BLACK)
        textAlign = Paint.Align.CENTER
        typeface = android.graphics.Typeface.DEFAULT_BOLD
    }
    canvas.drawText(text.take(60), src.width / 2f, src.height - textSize * 0.7f, paint)
    return out
}

fun zixSaveBitmapToCache(
    context: Context,
    bitmap: Bitmap,
    name: String,
    format: Bitmap.CompressFormat = Bitmap.CompressFormat.JPEG,
    quality: Int = 92
): File? {
    return runCatching {
        val dir = File(context.cacheDir, "zix63").apply { mkdirs() }
        val file = File(dir, name)
        FileOutputStream(file).use { bitmap.compress(format, quality, it) }
        file
    }.getOrNull()
}

// ------------------------------------------------------------------ sticker
/**
 * Makes a sticker by flood-filling the background from the borders.
 * Works well on a plain/solid background; a busy background will only
 * be partly removed — the UI says so honestly. No paid service.
 */
fun zixMakeStickerBitmap(src: Bitmap): Bitmap {
    val scale = 512f / max(src.width, src.height).toFloat()
    val w = max(1, (src.width * scale).toInt())
    val h = max(1, (src.height * scale).toInt())
    val scaled = Bitmap.createScaledBitmap(src, w, h, true)
        .copy(Bitmap.Config.ARGB_8888, true)
    val pixels = IntArray(w * h)
    scaled.getPixels(pixels, 0, w, 0, 0, w, h)

    // Average border color = assumed background.
    var rSum = 0L; var gSum = 0L; var bSum = 0L; var count = 0L
    fun addBorder(x: Int, y: Int) {
        val p = pixels[y * w + x]
        rSum += Color.red(p); gSum += Color.green(p); bSum += Color.blue(p); count++
    }
    for (x in 0 until w) { addBorder(x, 0); addBorder(x, h - 1) }
    for (y in 0 until h) { addBorder(0, y); addBorder(w - 1, y) }
    val bgR = (rSum / max(1, count)).toInt()
    val bgG = (gSum / max(1, count)).toInt()
    val bgB = (bSum / max(1, count)).toInt()
    val tolerance = 52

    fun isBackground(p: Int): Boolean {
        return abs(Color.red(p) - bgR) <= tolerance &&
            abs(Color.green(p) - bgG) <= tolerance &&
            abs(Color.blue(p) - bgB) <= tolerance
    }

    val visited = BooleanArray(w * h)
    val queue = ArrayDeque<Int>()
    fun seed(x: Int, y: Int) {
        val idx = y * w + x
        if (!visited[idx] && isBackground(pixels[idx])) {
            visited[idx] = true
            queue.addLast(idx)
        }
    }
    for (x in 0 until w) { seed(x, 0); seed(x, h - 1) }
    for (y in 0 until h) { seed(0, y); seed(w - 1, y) }
    while (queue.isNotEmpty()) {
        val idx = queue.removeFirst()
        pixels[idx] = Color.TRANSPARENT
        val x = idx % w
        val y = idx / w
        if (x > 0) seed(x - 1, y)
        if (x < w - 1) seed(x + 1, y)
        if (y > 0) seed(x, y - 1)
        if (y < h - 1) seed(x, y + 1)
    }
    scaled.setPixels(pixels, 0, w, 0, 0, w, h)

    // Trim transparent borders.
    var minX = w; var minY = h; var maxX = -1; var maxY = -1
    for (y in 0 until h) for (x in 0 until w) {
        if (Color.alpha(pixels[y * w + x]) > 10) {
            if (x < minX) minX = x
            if (x > maxX) maxX = x
            if (y < minY) minY = y
            if (y > maxY) maxY = y
        }
    }
    val trimmed = if (maxX >= minX && maxY >= minY) {
        Bitmap.createBitmap(scaled, minX, minY, maxX - minX + 1, maxY - minY + 1)
    } else {
        scaled
    }

    // White outline: tinted silhouette drawn at small offsets behind.
    val pad = 14
    val outW = min(512, trimmed.width + pad * 2)
    val outH = min(512, trimmed.height + pad * 2)
    val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(out)
    val silhouette = trimmed.copy(Bitmap.Config.ARGB_8888, true)
    val silCanvas = Canvas(silhouette)
    val tint = Paint().apply {
        colorFilter = PorterDuffColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN)
    }
    silCanvas.drawBitmap(trimmed, 0f, 0f, tint)
    val r = 7f
    val offsets = listOf(
        -r to 0f, r to 0f, 0f to -r, 0f to r,
        -r to -r, r to -r, -r to r, r to r
    )
    for ((dx, dy) in offsets) {
        canvas.drawBitmap(silhouette, pad + dx, pad + dy, null)
    }
    canvas.drawBitmap(trimmed, pad.toFloat(), pad.toFloat(), null)
    return out
}

fun zixSaveStickerWebp(context: Context, bitmap: Bitmap): File? {
    val format = if (Build.VERSION.SDK_INT >= 30) {
        Bitmap.CompressFormat.WEBP_LOSSLESS
    } else {
        @Suppress("DEPRECATION") Bitmap.CompressFormat.WEBP
    }
    return zixSaveBitmapToCache(
        context, bitmap, "zix_sticker_${System.currentTimeMillis()}.webp", format, 95
    )
}

// --------------------------------------------------------- AI in your style
/**
 * Suggests a reply in the user's own style, learned from their recent
 * outgoing messages in this chat. The suggestion is only shown — the
 * user approves/edits before anything is sent. Falls back to a local
 * style-matched template when no free provider answers.
 */
suspend fun zixSuggestStyleReply(messages: List<ChatMessageUi>): String {
    val chronological = messages.reversed()
    val mine = chronological.filter { it.isOutgoing && it.text.isNotBlank() }
        .takeLast(30).map { it.text }
    val lastIncoming = chronological.lastOrNull { !it.isOutgoing && it.text.isNotBlank() }
    val contextLines = chronological.takeLast(12)
        .filter { it.text.isNotBlank() }
        .joinToString("\n") { (if (it.isOutgoing) "אני" else it.senderName) + ": " + it.text }

    val remote = withContext(Dispatchers.IO) {
        runCatching {
            zixAiRemoteReply(
                systemPrompt = "אתה כותב תשובה אחת קצרה בעברית בסגנון הכתיבה של המשתמש, " +
                    "לפי הדוגמאות שלו: אותו אורך, אותם אימוג'ים, אותו סלנג, בלי להיות רשמי. " +
                    "החזר רק את נוסח התשובה, בלי הסברים ובלי מרכאות.",
                turns = listOf(
                    "user" to "דוגמאות לכתיבה שלי:\n" +
                        mine.joinToString("\n") { "- $it" } +
                        "\n\nהשיחה האחרונה:\n$contextLines" +
                        "\n\nכתוב תשובה שלי להודעה האחרונה, בסגנון שלי."
                ),
                connectTimeoutMs = 10_000,
                readTimeoutMs = 35_000
            )
        }.getOrNull()
    }
    if (!remote.isNullOrBlank()) return remote.trim().removeSurrounding("\"")

    // Local fallback: match length/emoji habits honestly, no fake AI claim.
    val usesEmoji = mine.any { text -> text.any { it.code > 0x2500 } }
    val shortStyle = mine.isNotEmpty() && mine.map { it.length }.average() < 25
    val base = when {
        lastIncoming == null -> "היי, מה קורה?"
        lastIncoming.text.contains('?') -> if (shortStyle) "כן, בטח" else "כן בטח, אין בעיה"
        else -> if (shortStyle) "סבבה" else "סבבה, הבנתי"
    }
    return if (usesEmoji) "$base 😊" else base
}

/** Enhances the local morning summary with AI when a free provider answers. */
suspend fun zixAiMorningSummary(localSummary: String): String? {
    return withContext(Dispatchers.IO) {
        runCatching {
            zixAiRemoteReply(
                systemPrompt = "סכם בעברית קצרה וברורה מה המשתמש פספס, לפי הרשימה. " +
                    "שורה אחת לכל צ'אט חשוב, בלי להמציא פרטים שלא ברשימה.",
                turns = listOf("user" to localSummary),
                connectTimeoutMs = 10_000,
                readTimeoutMs = 35_000
            )
        }.getOrNull()
    }
}

// ---------------------------------------------------------- image translate
/**
 * OCR + translation of an image through the free Gemini tier (same key
 * as Zix AI / voice transcription, no billing). Returns null when the
 * key/quota/network is unavailable — the UI says so honestly.
 * Blocking: call on IO.
 */
fun zixTranslateImageFile(path: String, mimeType: String): String? {
    val key = BuildConfig.GEMINI_API_KEY.trim()
    if (key.isEmpty()) return null
    val file = File(path)
    if (!file.exists() || file.length() == 0L || file.length() > 8L * 1024 * 1024) return null
    val mime = mimeType.ifBlank { "image/jpeg" }
    val b64 = Base64.encodeToString(file.readBytes(), Base64.NO_WRAP)
    val body = JSONObject()
        .put(
            "contents", JSONArray().put(
                JSONObject().put(
                    "parts", JSONArray()
                        .put(
                            JSONObject().put(
                                "text",
                                "קרא את כל הטקסט בתמונה ותרגם אותו לעברית. " +
                                    "החזר קודם את הטקסט המקורי תחת הכותרת 'מקור:' ואז את התרגום תחת 'תרגום:'. " +
                                    "אם אין טקסט בתמונה, כתוב רק: לא נמצא טקסט בתמונה."
                            )
                        )
                        .put(
                            JSONObject().put(
                                "inlineData",
                                JSONObject().put("mimeType", mime).put("data", b64)
                            )
                        )
                )
            )
        )
    for (model in listOf("gemini-3.5-flash-lite", "gemini-3.8-flash")) {
        try {
            val conn = URL(
                "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent"
            ).openConnection() as HttpURLConnection
            conn.requestMethod = "POST"
            conn.connectTimeout = 15_000
            conn.readTimeout = 60_000
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/json")
            conn.setRequestProperty("x-goog-api-key", key)
            conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            if (conn.responseCode !in 200..299) continue
            val text = conn.inputStream.bufferedReader().readText()
            val parts = JSONObject(text)
                .optJSONArray("candidates")?.optJSONObject(0)
                ?.optJSONObject("content")?.optJSONArray("parts")
            val out = buildString {
                if (parts != null) for (i in 0 until parts.length()) {
                    append(parts.optJSONObject(i)?.optString("text").orEmpty())
                }
            }.trim()
            if (out.isNotBlank()) return out
        } catch (_: Exception) {
        }
    }
    return null
}

// ------------------------------------------------------------- friends map
data class FriendLocation(
    val senderName: String,
    val chatId: Long,
    val latitude: Double,
    val longitude: Double,
    val dateSec: Int
)

/**
 * Locations friends actually shared in the loaded messages (static or
 * live location messages). Nothing is tracked in the background and no
 * location is invented: if nobody shared, the list is empty.
 */
fun zixSharedLocations(messages: List<ChatMessageUi>): List<FriendLocation> {
    return messages
        .filter {
            it.media?.kind == MediaKind.LOCATION &&
                (it.media.latitude != 0.0 || it.media.longitude != 0.0)
        }
        .distinctBy { it.senderId to it.chatId }
        .map {
            FriendLocation(
                senderName = if (it.isOutgoing) "אני" else it.senderName,
                chatId = it.chatId,
                latitude = it.media!!.latitude,
                longitude = it.media.longitude,
                dateSec = it.dateSec
            )
        }
        .sortedByDescending { it.dateSec }
}
