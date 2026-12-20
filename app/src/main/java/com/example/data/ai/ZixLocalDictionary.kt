package com.example.data.ai

// Local, offline Hebrew<->English word dictionary and stop words.
// Extracted from ZixAiChatScreen so the screen's local engine and
// ZixAiEngine's honest offline fallback share one copy. This is a small
// word-by-word dictionary only — it is not a real translation engine.

internal val ZixStopWords = setOf(
    "אני", "אתה", "הוא", "היא", "אנחנו", "הם", "זה", "זו", "של", "על", "עם",
    "לא", "כן", "גם", "אבל", "כי", "אם", "מה", "מי", "איך", "למה", "יש", "אין",
    "היה", "היו", "להיות", "אחרי", "לפני", "בין", "אצל", "כמו", "יותר", "מאוד",
    "רק", "כל", "כבר", "עוד", "אז", "כדי", "אשר", "אותו", "אותה",
    "the", "and", "for", "with", "that", "this", "from", "are", "was", "were", "you", "your"
)

internal val ZixEnToHe = mapOf(
    "hello" to "שלום", "hi" to "היי", "thanks" to "תודה", "thank" to "תודה",
    "you" to "אתה", "please" to "בבקשה", "yes" to "כן", "no" to "לא",
    "good" to "טוב", "morning" to "בוקר", "night" to "לילה", "love" to "אהבה",
    "friend" to "חבר", "friends" to "חברים", "today" to "היום", "tomorrow" to "מחר",
    "yesterday" to "אתמול", "now" to "עכשיו", "later" to "אחר כך", "happy" to "שמח",
    "sad" to "עצוב", "beautiful" to "יפה", "song" to "שיר", "music" to "מוזיקה",
    "photo" to "תמונה", "video" to "סרטון", "message" to "הודעה", "chat" to "צ'אט",
    "group" to "קבוצה", "home" to "בית", "school" to "בית ספר", "work" to "עבודה",
    "food" to "אוכל", "water" to "מים", "coffee" to "קפה", "sun" to "שמש",
    "moon" to "ירח", "star" to "כוכב", "heart" to "לב", "smile" to "חיוך",
    "day" to "יום", "week" to "שבוע", "time" to "זמן", "what" to "מה",
    "where" to "איפה", "when" to "מתי", "why" to "למה", "how" to "איך",
    "who" to "מי", "i" to "אני", "we" to "אנחנו", "they" to "הם",
    "want" to "רוצה", "need" to "צריך", "help" to "עזרה", "write" to "לכתוב",
    "read" to "לקרוא", "see" to "לראות", "come" to "לבוא", "go" to "ללכת",
    "big" to "גדול", "small" to "קטן", "new" to "חדש", "great" to "מצוין",
    "amazing" to "מדהים", "congratulations" to "מזל טוב", "birthday" to "יום הולדת",
    "welcome" to "ברוך הבא", "sorry" to "סליחה", "ok" to "בסדר", "bye" to "להתראות",
    "very" to "מאוד", "much" to "הרבה", "my" to "שלי", "your" to "שלך",
    "is" to "הוא", "are" to "הם", "and" to "ו", "the" to "ה"
)

internal val ZixHeToEn: Map<String, String> =
    ZixEnToHe.entries.associate { (en, he) -> he to en }

internal data class ZixDictionaryTranslation(
    val text: String,
    val knownWords: Int,
    val unknownWords: Int
)

/** Word-by-word dictionary translation; unknown words stay as written. */
internal fun zixDictionaryTranslate(payload: String, toHebrew: Boolean): ZixDictionaryTranslation {
    val dictionary = if (toHebrew) ZixEnToHe else ZixHeToEn
    var known = 0
    var unknown = 0
    val translated = payload.split(Regex("\\s+")).joinToString(" ") { rawWord ->
        val clean = rawWord.trim('.', ',', '!', '?', ';', '"', '(', ')').lowercase()
        val hit = dictionary[clean]
        if (hit != null) {
            known += 1
            hit
        } else {
            if (clean.isNotEmpty()) unknown += 1
            rawWord
        }
    }
    return ZixDictionaryTranslation(translated, known, unknown)
}
