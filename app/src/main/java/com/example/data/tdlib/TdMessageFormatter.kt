package com.example.data.tdlib

import org.drinkless.tdlib.TdApi
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object TdMessageFormatter {

    private val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
    private val dateFormat = SimpleDateFormat("dd/MM", Locale.getDefault())
    private val fullDateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())

    // Today/yesterday day keys, refreshed at most once a minute. The chat
    // and message mappers format every row on every publish, and
    // Calendar.getInstance() is far from free, so building two or three of
    // them per row added up. Labels already only change on a republish, so
    // a minute of slack around midnight changes nothing visible.
    @Volatile
    private var cachedDayKeys: Triple<Long, Int, Int>? = null

    private fun dayKeyOf(cal: Calendar): Int =
        cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR)

    private fun todayAndYesterdayKeys(): Pair<Int, Int> {
        val nowMs = System.currentTimeMillis()
        cachedDayKeys?.let { (atMs, today, yesterday) ->
            if (nowMs - atMs in 0L until 60_000L) return today to yesterday
        }
        val cal = Calendar.getInstance()
        val today = dayKeyOf(cal)
        cal.add(Calendar.DAY_OF_YEAR, -1)
        val yesterday = dayKeyOf(cal)
        cachedDayKeys = Triple(nowMs, today, yesterday)
        return today to yesterday
    }

    fun formatChatTime(epochSeconds: Int): String {
        if (epochSeconds <= 0) return ""
        val msgDate = Date(epochSeconds.toLong() * 1000L)
        val dayKey = dayKeyOf(Calendar.getInstance().apply { time = msgDate })
        val (today, yesterday) = todayAndYesterdayKeys()
        if (dayKey == today) return timeFormat.format(msgDate)
        if (dayKey == yesterday) return "אתמול"

        return dateFormat.format(msgDate)
    }

    fun formatDateSeparator(epochSeconds: Int): Pair<Int, String> {
        if (epochSeconds <= 0) return 0 to ""
        val msgDate = Date(epochSeconds.toLong() * 1000L)
        val dayKey = dayKeyOf(Calendar.getInstance().apply { time = msgDate })
        val (today, yesterday) = todayAndYesterdayKeys()
        if (dayKey == today) return dayKey to "היום"
        if (dayKey == yesterday) return dayKey to "אתמול"

        return dayKey to fullDateFormat.format(msgDate)
    }

    fun formatMessageTime(epochSeconds: Int): String {
        if (epochSeconds <= 0) return ""
        return timeFormat.format(Date(epochSeconds.toLong() * 1000L))
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return String.format(Locale.US, "%.0f KB", kb.coerceAtLeast(1.0))
        val mb = kb / 1024.0
        if (mb < 1024.0) return String.format(Locale.US, "%.1f MB", mb)
        return String.format(Locale.US, "%.2f GB", mb / 1024.0)
    }

    fun formatDuration(seconds: Int): String {
        val safe = seconds.coerceAtLeast(0)
        val min = safe / 60
        val sec = safe % 60
        return String.format(Locale.US, "%d:%02d", min, sec)
    }

    /**
     * [isOutgoing] is the direction of the message itself, when the caller
     * knows it (chat list / message bubble). It only affects call-history
     * entries, where direction changes the meaning ("שיחה שלא נענתה" vs
     * "שיחה יוצאת שלא נענתה"); null keeps the direction-less wording.
     */
    fun formatMessagePreview(
        content: TdApi.MessageContent?,
        isOutgoing: Boolean? = null
    ): String {
        return when (content) {
            is TdApi.MessageText -> content.text?.text.orEmpty()
            is TdApi.MessagePhoto -> {
                val cap = content.caption?.text.orEmpty()
                if (cap.isNotBlank()) "📷 $cap" else "📷 תמונה"
            }
            is TdApi.MessageVideo -> {
                val cap = content.caption?.text.orEmpty()
                if (cap.isNotBlank()) "🎬 $cap" else "🎬 וידאו"
            }
            is TdApi.MessageVoiceNote -> "🎤 הודעה קולית (${formatDuration(content.voiceNote?.duration ?: 0)})"
            is TdApi.MessageVideoNote -> "🎥 הודעת וידאו (${formatDuration(content.videoNote?.duration ?: 0)})"
            is TdApi.MessageAudio -> {
                val title = content.audio?.title?.ifBlank { content.audio?.fileName } ?: "קובץ שמע"
                "🎵 $title"
            }
            is TdApi.MessageDocument -> {
                val name = content.document?.fileName.orEmpty()
                if (name.isNotBlank()) "📄 $name" else "📄 קובץ"
            }
            is TdApi.MessageSticker -> "${content.sticker?.emoji.orEmpty()} מדבקה".trim()
            is TdApi.MessageAnimation -> "GIF"
            is TdApi.MessageLocation -> "📍 מיקום"
            is TdApi.MessageContact -> "👤 ${listOfNotNull(content.contact?.firstName, content.contact?.lastName).joinToString(" ").ifBlank { "איש קשר" }}"
            is TdApi.MessagePoll -> "📊 סקר: ${content.poll?.question?.text.orEmpty()}"
            is TdApi.MessageCall -> formatCallMessage(content, isOutgoing)
            is TdApi.MessageChatAddMembers -> "הצטרפות לקבוצה"
            is TdApi.MessageChatDeleteMember -> "עזיבת קבוצה"
            is TdApi.MessagePinMessage -> "📌 הודעה ננעצה"
            is TdApi.MessageExpiredPhoto -> "🔥 תמונה חד-פעמית פגה"
            is TdApi.MessageExpiredVideo -> "🔥 סרטון חד-פעמי פג"
            is TdApi.MessageExpiredVoiceNote -> "🔥 הודעה קולית חד-פעמית פגה"
            is TdApi.MessageExpiredVideoNote -> "🔥 הודעת וידאו חד-פעמית פגה"
            null -> ""
            else -> "הודעה"
        }
    }

    fun extractPlainText(
        content: TdApi.MessageContent?,
        isOutgoing: Boolean? = null
    ): String {
        return when (content) {
            is TdApi.MessageText -> content.text?.text.orEmpty()
            is TdApi.MessagePhoto -> content.caption?.text.orEmpty()
            is TdApi.MessageVideo -> content.caption?.text.orEmpty()
            is TdApi.MessageVoiceNote -> content.caption?.text.orEmpty()
            is TdApi.MessageAudio -> content.caption?.text.orEmpty()
            is TdApi.MessageDocument -> content.caption?.text.orEmpty()
            is TdApi.MessageAnimation -> content.caption?.text.orEmpty()
            else -> formatMessagePreview(content, isOutgoing)
        }
    }

    /**
     * Call-history entry: direction, duration and discard reason in Hebrew,
     * as far as MessageCall carries them. [isOutgoing] null = unknown
     * direction, so the wording stays neutral.
     */
    fun formatCallMessage(content: TdApi.MessageCall, isOutgoing: Boolean?): String {
        val noun = if (content.isVideo) "שיחת וידאו" else "שיחה"
        val definiteNoun = if (content.isVideo) "שיחת הווידאו" else "השיחה"
        val durationSec = content.duration.coerceAtLeast(0)
        val direction = when (isOutgoing) {
            true -> "יוצאת"
            false -> "נכנסת"
            null -> ""
        }
        val base = when (content.discardReason) {
            is TdApi.CallDiscardReasonMissed -> when (isOutgoing) {
                true -> "$noun יוצאת שלא נענתה"
                else -> "$noun שלא נענתה"
            }
            is TdApi.CallDiscardReasonDeclined -> when (isOutgoing) {
                true -> "$definiteNoun נדחתה"
                false -> "$noun נכנסת שנדחתה"
                null -> "$noun שנדחתה"
            }
            is TdApi.CallDiscardReasonDisconnected ->
                if (durationSec > 0) {
                    listOf(noun, direction).filter { it.isNotBlank() }
                        .joinToString(" ") + " שנותקה"
                } else {
                    "$definiteNoun נותקה"
                }
            else -> when {
                // Empty / HungUp: a real conversation shows its duration;
                // zero duration means it never connected.
                durationSec > 0 ->
                    listOf(noun, direction).filter { it.isNotBlank() }.joinToString(" ")
                isOutgoing == true -> "$noun יוצאת שבוטלה"
                isOutgoing == false -> "$noun שלא נענתה"
                else -> "$noun שהסתיימה"
            }
        }
        return if (durationSec > 0) {
            "📞 $base • ${formatDuration(durationSec)}"
        } else {
            "📞 $base"
        }
    }

    fun formatUserStatus(status: TdApi.UserStatus?): Pair<String, Boolean> {
        return when (status) {
            is TdApi.UserStatusOnline -> "מחובר/ת" to true
            is TdApi.UserStatusOffline -> {
                val wasOnline = status.wasOnline
                if (wasOnline > 0) {
                    "נראה/תה ב-${formatChatTime(wasOnline)}" to false
                } else {
                    "לא מחובר/ת" to false
                }
            }
            is TdApi.UserStatusRecently -> "נראה/תה לאחרונה" to false
            is TdApi.UserStatusLastWeek -> "נראה/תה השבוע" to false
            is TdApi.UserStatusLastMonth -> "נראה/תה החודש" to false
            else -> "לא מחובר/ת" to false
        }
    }

    fun formatCodeDeliveryHint(type: TdApi.AuthenticationCodeType?): String {
        return when (type) {
            is TdApi.AuthenticationCodeTypeTelegramMessage ->
                "קוד האימות נשלח בהודעה לאפליקציית טלגרם במכשיר אחר"
            is TdApi.AuthenticationCodeTypeSms ->
                "קוד האימות נשלח אליך בהודעת SMS"
            is TdApi.AuthenticationCodeTypeCall ->
                "תקבל/י שיחה קולית עם קוד האימות"
            is TdApi.AuthenticationCodeTypeFlashCall ->
                "תקבל/י שיחת בזק — הזינו את הספרות המתאימות (${type.pattern})"
            is TdApi.AuthenticationCodeTypeMissedCall ->
                "תקבל/י שיחה שלא נענתה — הזינו את ${type.length} הספרות האחרונות של המספר (${type.phoneNumberPrefix}...)"
            is TdApi.AuthenticationCodeTypeFragment ->
                "קוד האימות נשלח דרך Fragment (${type.url})"
            is TdApi.AuthenticationCodeTypeFirebaseAndroid ->
                "קוד האימות נשלח באימות SMS מאובטח"
            else ->
                "הזינו את קוד האימות שנשלח אליכם"
        }
    }

    fun formatNextCodeLabel(nextType: TdApi.AuthenticationCodeType?): String {
        return when (nextType) {
            is TdApi.AuthenticationCodeTypeSms -> "שלח קוד ב-SMS"
            is TdApi.AuthenticationCodeTypeCall -> "קבל קוד בשיחה קולית"
            is TdApi.AuthenticationCodeTypeFlashCall -> "קבל שיחת בזק"
            is TdApi.AuthenticationCodeTypeMissedCall -> "קבל שיחה שלא נענתה"
            is TdApi.AuthenticationCodeTypeTelegramMessage -> "שלח קוד בטלגרם"
            is TdApi.AuthenticationCodeTypeFragment -> "קבל קוד ב-Fragment"
            else -> "שלח קוד שוב"
        }
    }

    fun codeLengthOf(type: TdApi.AuthenticationCodeType?): Int {
        return when (type) {
            is TdApi.AuthenticationCodeTypeTelegramMessage -> type.length
            is TdApi.AuthenticationCodeTypeSms -> type.length
            is TdApi.AuthenticationCodeTypeCall -> type.length
            is TdApi.AuthenticationCodeTypeFlashCall -> 5
            is TdApi.AuthenticationCodeTypeMissedCall -> type.length
            is TdApi.AuthenticationCodeTypeFragment -> type.length
            is TdApi.AuthenticationCodeTypeFirebaseAndroid -> type.length
            else -> 5
        }
    }

    /**
     * Returns Pair(visibleHebrewMessage, smallOriginalCodeAndMessage) for every TDLib auth error.
     */
    fun formatAuthError(code: Int, rawMessage: String?): Pair<String, String> {
        val cleanMsg = rawMessage.orEmpty().trim()
        val upper = cleanMsg.uppercase(Locale.US)
        val rawTag = if (cleanMsg.isNotEmpty()) "TDLib $code: $cleanMsg" else "TDLib $code"

        val floodMatch = Regex("FLOOD_WAIT[_\\s]?(\\d+)").find(upper)
        val hebrew = when {
            upper.contains("PHONE_NUMBER_BANNED") ->
                "מספר טלפון זה נחסם לשימוש בטלגרם."
            upper.contains("PHONE_NUMBER_FLOOD") ->
                "יותר מדי ניסיונות עם מספר זה. נסו שוב מאוחר יותר."
            upper.contains("PHONE_NUMBER_INVALID") ->
                "מספר הטלפון אינו תקין. בדקו את הקידומת והספרות ונסו שוב."
            upper.contains("PHONE_NUMBER_APP_SIGNUP_FORBIDDEN") ->
                "לא ניתן להשלים הרשמה ראשונית למספר זה מכאן; נסו באפליקציה הרשמית."
            floodMatch != null -> {
                val sec = floodMatch.groupValues.getOrNull(1)?.toIntOrNull()
                if (sec != null && sec > 0) {
                    "יותר מדי ניסיונות. יש להמתין $sec שניות ונסות שוב."
                } else {
                    "יותר מדי ניסיונות. יש להמתין מספר שניות ונסות שוב."
                }
            }
            upper.contains("FLOOD_WAIT") ->
                "יותר מדי ניסיונות. יש להמתין מספר שניות ונסות שוב."
            upper.contains("PHONE_CODE_EXPIRED") ->
                "תוקף קוד האימות פג. שלחו קוד חדש או חזרו להזנת מספר."
            upper.contains("PHONE_CODE_INVALID") || upper.contains("PHONE_CODE_EMPTY") ->
                "קוד האימות שגוי. בדקו את הספרות ונסו שוב."
            upper.contains("PASSWORD_HASH_INVALID") ->
                "סיסמת האימות הדו-שלבי שגויה."
            upper.contains("API_ID_INVALID") || upper.contains("API_HASH_INVALID") ->
                "חסרים או שגויים מזהי החיבור לטלגרם (API_ID / API_HASH). כדי להתחבר צריך להגדיר אותם בהגדרות הפרויקט (Secrets) עם ערכים תקינים מ-my.telegram.org, ואז לבנות ולהתקין את האפליקציה מחדש."
            upper.contains("EMAIL_INVALID") ->
                "כתובת האימייל אינה תקינה."
            upper.contains("EMAIL_NOT_ALLOWED") ->
                "כתובת אימייל זו אינה מותרת."
            upper.contains("CODE_INVALID") ->
                "הקוד שהוזן שגוי."
            upper.contains("FIRSTNAME_INVALID") ->
                "יש להזין שם פרטי תקין."
            upper.contains("LASTNAME_INVALID") ->
                "שם המשפחה אינו תקין."
            upper.contains("NETWORK") || code == 0 ->
                "שגיאת תקשורת מול שרתי טלגרם. בדקו את החיבור לאינטרנט ונסו שוב."
            else ->
                "שגיאת התחברות (${cleanMsg.ifBlank { "קוד $code" }})."
        }
        return hebrew to rawTag
    }

    fun initialsOf(title: String): String {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return "ז"
        val first = trimmed.firstOrNull { !it.isWhitespace() } ?: 'ז'
        return first.uppercaseChar().toString()
    }

    fun colorIndexFor(id: Long, paletteSize: Int): Int {
        if (paletteSize <= 0) return 0
        return (abs(id) % paletteSize.toLong()).toInt()
    }
}
