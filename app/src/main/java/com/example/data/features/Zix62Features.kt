package com.example.data.features

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Base64
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.BuildConfig
import com.example.MainActivity
import com.example.R
import com.google.firebase.firestore.FirebaseFirestore
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

// 6.2 feature pack helpers: deleted-message archive, crash reporting,
// voice transcription (free Gemini tier), and local message notifications.
// Nothing here touches the Kyant glass engine.

// ---------------------------------------------------------------- deleted
data class DeletedMessageUi(
    val chatTitle: String,
    val preview: String,
    val deletedAtMs: Long
)

object DeletedMessagesStore {
    private const val PREFS = "zix_deleted_messages"
    private const val KEY = "items"
    private const val MAX = 200

    @Synchronized
    fun add(context: Context, chatTitle: String, preview: String) {
        if (preview.isBlank()) return
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val arr = try {
            JSONArray(prefs.getString(KEY, "[]"))
        } catch (_: Exception) {
            JSONArray()
        }
        val out = JSONArray()
        out.put(
            JSONObject()
                .put("chat", chatTitle)
                .put("text", preview.take(500))
                .put("at", System.currentTimeMillis())
        )
        for (i in 0 until minOf(arr.length(), MAX - 1)) out.put(arr.get(i))
        prefs.edit().putString(KEY, out.toString()).apply()
    }

    fun list(context: Context): List<DeletedMessageUi> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val arr = try {
            JSONArray(prefs.getString(KEY, "[]"))
        } catch (_: Exception) {
            JSONArray()
        }
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            DeletedMessageUi(
                chatTitle = o.optString("chat"),
                preview = o.optString("text"),
                deletedAtMs = o.optLong("at")
            )
        }
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().remove(KEY).apply()
    }
}

// ------------------------------------------------------------------ crash
object CrashReporter {
    private const val PREFS = "zix_crash"
    private const val KEY = "pending"

    /** Saves any crash locally; uploaded on next launch. No user data. */
    fun install(context: Context) {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try {
                val stack = error.stackTraceToString().take(4000)
                val payload = JSONObject()
                    .put("versionName", BuildConfig.VERSION_NAME)
                    .put("versionCode", BuildConfig.VERSION_CODE)
                    .put("device", "${Build.MANUFACTURER} ${Build.MODEL}")
                    .put("androidSdk", Build.VERSION.SDK_INT)
                    .put("thread", thread.name.take(80))
                    .put("stack", stack)
                    .put("createdAtMs", System.currentTimeMillis())
                context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .edit().putString(KEY, payload.toString()).commit()
            } catch (_: Exception) {
            }
            previous?.uncaughtException(thread, error)
        }
        uploadPending(context)
    }

    private fun uploadPending(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY, null) ?: return
        try {
            val o = JSONObject(raw)
            val data = hashMapOf<String, Any>(
                "versionName" to o.optString("versionName"),
                "versionCode" to o.optInt("versionCode"),
                "device" to o.optString("device"),
                "androidSdk" to o.optInt("androidSdk"),
                "thread" to o.optString("thread"),
                "stack" to o.optString("stack"),
                "createdAtMs" to o.optLong("createdAtMs")
            )
            FirebaseFirestore.getInstance()
                .collection("crash_reports")
                .add(data)
                .addOnSuccessListener { prefs.edit().remove(KEY).apply() }
        } catch (_: Exception) {
            prefs.edit().remove(KEY).apply()
        }
    }
}

// ------------------------------------------------------------ transcription
/**
 * Transcribes a voice-note file with the free Gemini tier key already
 * embedded for Zix AI (no billing). Returns null when unavailable
 * (no key, quota, network, file too large). Blocking: call on IO.
 */
fun transcribeVoiceFile(path: String, mimeType: String): String? {
    val key = BuildConfig.GEMINI_API_KEY.trim()
    if (key.isEmpty()) return null
    val file = File(path)
    if (!file.exists() || file.length() == 0L || file.length() > 8L * 1024 * 1024) return null
    val mime = mimeType.ifBlank { "audio/ogg" }
    val b64 = Base64.encodeToString(file.readBytes(), Base64.NO_WRAP)
    val body = JSONObject()
        .put(
            "contents", JSONArray().put(
                JSONObject().put(
                    "parts", JSONArray()
                        .put(JSONObject().put("text", "תמלל את ההודעה הקולית הזו בדיוק, באותה שפה. החזר רק את התמלול."))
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

// ------------------------------------------------------------- notifications
object ZixMessageNotifications {
    private const val CHANNEL_ID = "zix_messages"

    /** True while MainActivity is in the foreground. */
    @Volatile
    var appInForeground: Boolean = false

    fun show(context: Context, chatId: Long, title: String, body: String) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(
                context, android.Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) return
        val manager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "הודעות 2ixgram",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply { description = "הודעות חדשות בצ'אטים" }
            )
        }
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("open_chat_id", chatId)
        }
        val pending = PendingIntent.getActivity(
            context,
            (chatId % 100000).toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title.ifBlank { "2ixgram" })
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setContentIntent(pending)
            .build()
        manager.notify(9000 + (chatId % 1000).toInt(), notification)
    }
}
