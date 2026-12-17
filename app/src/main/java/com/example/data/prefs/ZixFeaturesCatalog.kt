package com.example.data.prefs

import androidx.compose.runtime.Immutable

@Immutable
data class ZixFeatureItem(
    val index: Int,
    val title: String,
    val defaultEnabled: Boolean
)

object ZixFeaturesCatalog {
    private val names = listOf(
        "מראה זכוכית",
        "טשטוש במעברים",
        "תפריט תחתון צף",
        "שלג ברקע",
        "ערכות נושא",
        "צבע הדגשה אישי",
        "חיפוש בהגדרות",
        "סימון כנקרא בהחלקה",
        "תיקיות צ’אטים",
        "ארכיון חכם",
        "הודעות מתוזמנות",
        "תרגום בלחיצה",
        "מצב רפאים",
        "נעילת צ’אט בטביעת אצבע",
        "מחיקה אוטומטית",
        "שמירת הודעות שנמחקו",
        "היסטוריית עריכות",
        "תגובות מהירות",
        "שליחה בשקט",
        "תצוגה מקדימה של קישורים",
        "גופן מותאם",
        "גודל טקסט",
        "בועות מעוגלות",
        "רקע צ’אט חי",
        "מדבקות מועדפות",
        "הורדת מדיה חכמה",
        "חיסכון בנתונים",
        "חיסכון בסוללה",
        "ניקוי מטמון",
        "גיבוי הגדרות",
        "כמה חשבונות",
        "מעבר חשבון מהיר",
        "סינון ספאם",
        "סימון חשוב",
        "תזכורת מהודעה",
        "סטטיסטיקת צ’אט",
        "חיפוש בתוך תמונות",
        "תמלול הודעות קוליות",
        "מהירות הפעלה קולית",
        "שמירה לענן אישי",
        "העברה בלי ציטוט",
        "העתקת טקסט מתמונה",
        "מצב קריאה",
        "מצב לילה אוטומטי",
        "ארנק Zix",
        "שליחת כסף בצ’אט",
        "בקשת תשלום",
        "קופת קבוצה",
        "היסטוריית תשלומים",
        "כרטיס מתנה",
        "קישור לקבלת תשלום"
    )

    const val IDX_GLASS_LOOK = 0
    const val IDX_BLUR_TRANSITIONS = 1
    const val IDX_FLOATING_NAV = 2
    const val IDX_SNOW = 3
    const val IDX_CUSTOM_ACCENT = 5
    const val IDX_LARGE_TEXT = 21
    const val IDX_ROUNDED_BUBBLES = 22
    const val IDX_AUTO_NIGHT = 43
    const val IDX_ZIX_WALLET = 44

    val all: List<ZixFeatureItem> = names.mapIndexed { index, title ->
        ZixFeatureItem(
            index = index,
            title = title,
            // Glass look, blur transitions, floating nav and snow are
            // opt-in: the default look is flat and Telegram-like.
            defaultEnabled = index < 44 && index !in setOf(
                IDX_GLASS_LOOK, IDX_BLUR_TRANSITIONS, IDX_FLOATING_NAV, IDX_SNOW
            )
        )
    }
}
