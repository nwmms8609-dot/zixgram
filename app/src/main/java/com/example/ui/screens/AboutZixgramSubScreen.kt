package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Copyright
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.R
import com.example.data.firebase.AnnouncementDoc
import com.example.data.firebase.AppUpdateDoc
import com.example.data.firebase.ContactLinkItem
import com.example.data.firebase.ZixFirebaseRulesHelper
import com.example.data.tdlib.LoginDiagnostics
import com.example.data.tdlib.TdMessageFormatter
import com.example.ui.components.ZixGlassButton
import com.example.ui.components.ZixGlassButtonStyle
import com.example.ui.theme.LocalZixColors
import com.example.ui.theme.ZixDangerRed
import com.example.ui.theme.ZixSuccessGreen
import com.example.updates.UpdateDownloadState

object ZixAboutContent {
    const val WELCOME_TEXT =
        "ברוכים הבאים\nהאפליקציה הזו לא רשמית ונבנתה על ידי צוות Zix. אנחנו מפתחים כבר עשרות אפליקציות, וזו האפליקציה שתמיד, אבל תמיד, נעדכן אותה!"

    val WHATS_NEW_INTRO =
        "גרסה ${BuildConfig.VERSION_NAME} מוסיפה חבילת חידושים גדולה בהגדרות > כלים וגיבוי, ומסך מלא אמיתי לסרטונים — בלי לגעת בזכוכית."

    val WHATS_NEW_POINTS = listOf(
        "• סרטון במסך מלא: פתחו סרטון ולחצו על כפתור המסך המלא — המסך מסתובב, הממשק נעלם, וחזרה יוצאת ממסך מלא.",
        "• מפת חברים: מיקומים שחברים שיתפו בעצמם בטלגרם, במפה וברשימה. אין מעקב ברקע.",
        "• עריכת תמונה בצ'אט: חיתוך, סיבוב, פילטרים, ציור וטקסט לפני שליחה.",
        "• צ'אט תלת־ממדי: עומק ופרלקס עם הטיית הטלפון, עם כיבוי בהגדרות > כלים וגיבוי.",
        "• AI בסגנון שלך: הצעת תשובה בסגנון הכתיבה שלכם, נשלחת רק באישורכם.",
        "• סיכום בוקר: מה פספסתם בכל הצ'אטים, שורה לכל צ'אט, עם סיכום חכם אופציונלי.",
        "• תזכורת מהודעה: לחיצה ארוכה על הודעה ← תזכורת, והיא תקפוץ כהתראה.",
        "• חיפוש חכם: \"תמונה מהים אתמול\", \"סרטון השבוע\" ועוד, בהודעות הטעונות.",
        "• מדיה מסודרת: העתקת מדיה שהורדה ל-Download/2ixgram לפי צ'אט ותאריך, וגיבוי צ'אט לקובץ טקסט.",
        "• מצב נהיגה: הקראת מה שפספסתם והכתבת תשובה בקול, שליחה רק באישור.",
        "• תרגום תמונה: קריאת טקסט מתמונה ותרגום לעברית.",
        "• הגנת ספאם: אזהרה מתחת להודעה חשודה ובודק קישורים מקומי בכלים.",
        "• פיצול מסך: רשימת צ'אטים לצד הצ'אט הפעיל, וסטיקר מתמונה עם הסרת רקע במכשיר (הכי טוב על רקע חלק).",
        "• דירוג ודיווח: כפתור 'דרג / דווח על בעיה' בהגדרות > כלים וגיבוי, עם צילום מסך מהאפליקציה וטשטוש פרטים.",
        "• כלים וגיבוי (בהגדרות): גיבוי כל ההגדרות לקובץ ושחזור ממנו, בלי סיסמת נעילה.",
        "• התראות אמינות: הודעה חדשה מקפיצה התראה גם כשהאפליקציה ברקע, חוץ מצ'אטים מושתקים.",
        "• חיפוש חזק: החיפוש מוצא גם תמונות וסרטונים לפי כיתוב או שם קובץ.",
        "• תמלול הודעות קוליות לטקסט בלחיצה על 'תמלל הודעה קולית' מתחת להודעה.",
        "• הודעות שנמחקו נשמרות במכשיר ומופיעות במסך כלים וגיבוי.",
        "• מעבר מהיר בין חשבונות עם שמות החשבונות, ודיווח קריסות אוטומטי לצוות Zix.",
        "• חיסכון בסוללה וביצועים: מצב חיסכון מכבה אנימציות וניגון אוטומטי.",
        "• אנימציית כניסה: הלוגו מתרחב חלק על זוהר צבעוני ואז נחשף המסך הראשי, בלי להאט את הכניסה.",
        "• זוהר מונפש: כל מסך האודות זוהר בגרדיאנט רך שמשנה צבעים לאט — סגול, ורוד, כחול וטורקיז — מאחורי כל הכרטיסים, במצב בהיר וכהה.",
        "• מצב בהיר קריא יותר: ניווט, סינון, כותרת צ׳אט, חיפוש ושורת הקלדה מעובים מעל תמונות, וצבעים בניגודיות טובה יותר.",
        "• חלקות: הקלדה כבר לא מרנדרת את כל הצ׳אט, תמונות נטענות חכם יותר, ורשימת צ׳אטים טוענת המשך בגלילה.",
        "• שער כסף: רשת חלשה כבר לא נועלת מי ששילם, יש תמיד ׳כבר שילמת?׳ עם הזנת טלפון, ואישור תשלום לא נכפל.",
        "• אבטחה: גיבוי לא כולל סשן וקוד נעילה, הורדת עדכון מאומתת (חתימה וגרסה), ובנייה נכשלת אם מפתח החתימה חסר.",
        "• באגים: צ׳אט מוסתר נעלם מהרשימה מיד, תרגום לא קופץ לצ׳אט אחר, ומגן לחיצה כפולה בניווט.",
        "• פרטיות AI: גילוי לפני שליחת תוכן צ׳אט לספקים חיצוניים ושורת גילוי קבועה ב-Zix AI.",
        "• מצב בהיר: תפריט לחיצה ארוכה על צ׳אט עבה וקריא, הטקסט לא מתערבב עם הצ׳אטים מאחור.",
        "• מעברים חלקים ומהירים יותר: שלוש נקודות, תפריטים ומעבר בין צ׳אטים לא נתקעים.",
        "• זכוכית אמיתית גם למתגים, כפתורי בחירה וצ׳קבוקסים בהגדרות.",
        "• חזרה מצ׳אט Zix AI עם כפתור הניווט של הטלפון חוזרת לרשימת הצ׳אטים, לא יוצאת מהאפליקציה.",
        "• זכוכית אמיתית גם לכפתורי הקלטה, ומספרי קוד הנעילה בזכוכית עם בועה שנגררת ונמרחת תחת האצבע.",
        "• גישה שניתנה נשמרת: תשלום מאושר, שלושה חברים, משתמש קיים או מנהל — הגישה לא תתבקש שוב אחרי עדכון, כניסה מחדש או החלפת חשבון.",
        "• מנוי לפי מספר טלפון: אחרי אישור תשלום המספר שהוקש בהתחלה נרשם כמנוי במערכת, והאפליקציה מזהה אותו אוטומטית בלי להקיש או לשלם שוב.",
        "• במסך ההתחברות נוסף כפתור לאתר הרשמי של גרסת הכסף.",
        "• שורת הסינון למעלה בצ׳אטים בנויה עכשיו בדיוק כמו הניווט התחתון: קפסולת זכוכית Kyant אחת עם בועת עדשה לטאב הנבחר, ותפריט לחיצה ארוכה על צ׳אט נפתח בזכוכית אמיתית.",
        "• נעילת צ׳אט: בלחיצה ארוכה אפשר לנעול צ׳אט עם קוד או טביעת אצבע.",
        "• חשבונות: בפרופיל אפשר להוסיף חשבון טלגרם נוסף ולהחליף בין חשבונות.",
        "• תיקון יצירת תיקיית צ׳אטים, וגרסה נכונה במסך העזרה.",
        "• פרופיל בוט Zix AI: לחיצה על הבוט בצ׳אט פותחת פרופיל עם תיאור וכפתור, והמנהל יכול לשנות שם, תיאור ואישיות בפאנל הניהול.",
        "• סרגל הצ׳אט למעלה קטן ונוח יותר לעין.",
        "• עיצוב צ׳אטים מרווח וברור יותר: שורות פחות צפופות, אווטאר קטן יותר וכפתורים קטנים.",
        "• מנהל הורדות: תור הורדות עם השהה והמשך מאיפה שעצר, עדיפות לקובץ ושמירה למכשיר (מתפריט הצ׳אטים).",
        "• פרטיות: קריאה בלי לסמן כנקרא, צ׳אטים מוסתרים בטאב נפרד, ונעילה בטביעת אצבע או קוד.",
        "• Zix AI משודרג: סיכום ותרגום של צ׳אט שלם מתפריט הצ׳אט, עם גיבוי מקומי כשאין חיבור.",
        "• ארגון: טאבים נפרדים לאנשים, קבוצות וערוצים, והעברה בלי שם השולח.",
        "• שיתוף כסף: קישור אישי עם מונה חברים (0/3), ספירה רק אחרי התחברות אמיתית של חבר, ותשלום 4 ש\"ח עם אישור ידני.",
        "• חיבור גוגל מהיר: חובה לכולם, גם למשתמשים קיימים וגם למי שהגיע מקישור של חבר; המייל נרשם כדי שנוכל לעדכן אתכם.",
        "• פאנל ניהול: רשימת משתמשים עם מייל Google, ועריכת עדכונים שפורסמו (תיאור, חובה וקישור) או מחיקתם.",
        "• עדכון חדש בפתיחה: כשיש גרסה חדשה שלא חובה להתקין, יופיע חלון עם מה חדש וכפתורי \"עדכן עכשיו\" ו\"אחר כך\". אם בחרתם אחר כך, החלון לא יחזור לאותה גרסה.",
        "• תשלום כסף פשוט: לוחצים על מספר הטלפון, הוא מועתק ונפתח ביט או פייבוקס להעברה, ואז שולחים בקשת אישור עם המספר שממנו שילמתם."
    )

    const val WHATS_NEW_NEXT =
        "ומה הלאה? נמשיך ללטש את השיחות והאנימציות לפי טלגרם המקורי — צעד אחר צעד, בלי להבטיח הכול בבת אחת."

    val TERMS_CLAUSES = listOf(
        "1. אופי האפליקציה: 2ixgram היא לקוח טלגרם לא רשמי שנבנה על ידי צוות Zix ומתחבר ישירות לשרתי Telegram באמצעות ספריית TDLib הרשמית. האפליקציה אינה קשורה ל-Telegram Messenger Inc. ואינה מופעלת מטעמה.",
        "2. שימוש מותר ואחריות המשתמש: השימוש באפליקציה כפוף לתנאי השימוש של Telegram ולחוק החל. המשתמש נושא באחריות בלעדית לכל תוכן, מדיה או קובץ שהוא שולח או משתף דרכה.",
        "3. היעדר אחריות (AS IS): האפליקציה מסופקת כמות שהיא (\"AS IS\") ללא התחייבות לזמינות רציפה, היעדר תקלות או התאמה למטרה מסוימת.",
        "4. ארנק Zix ותכונות הדגמה: ארנק Zix ורכיבי ניסיון מסוימים באפליקציה הם להדגמה בלבד ואינם מהווים שירות פיננסי אמיתי, ארנק קריפטו פעיל או שמירת כספים.",
        "5. שירותי צד שלישי: תקשורת הצ’אטים והאימות מתבצעת ישירות מול שרתי Telegram. תרגום הודעות אופציונלי במכשיר עשוי להשתמש במודלים של Google ML Kit.",
        "6. עדכונים ושינויים: צוות Zix רשאי לעדכן את האפליקציה ואת תנאי השימוש מעת לעת; המשך השימוש באפליקציה מהווה הסכמה לתנאים המעודכנים."
    )

    val PRIVACY_POINTS = listOf(
        "• חיבור ישיר לשרתי Telegram: 2ixgram מתחברת ישירות לשרתי Telegram דרך TDLib. תוכן הודעות ואנשי קשר אינם מועלים לשרתי Zix לעולם. במערכת השיתוף של גרסת הכסף נשמרים ב-Firestore מספר טלפון ממוסך ומגובב, שם תצוגה, קוד הפניה ומונה חברים; בבקשת אישור תשלום נשמר גם המספר המלא שממנו שילמתם, כדי שהמנהל יוכל לבדוק את ההעברה ולאשר (נגיש למנהל בלבד).",
        "• חיבור גוגל מהיר חובה: כדי להשתמש באפליקציה מחברים חשבון Google, והאפליקציה רושמת ב-Zix אך ורק מזהה משתמש בטלגרם, שם תצוגה, שם משתמש, מייל Google, גרסת אפליקציה, זמן חיבור אחרון (lastSeen) ואסימון התראות (FCM), כדי לתת עדכונים ולשפר את האפליקציה.",
        "• שמירה מקומית במכשיר: הגדרות העיצוב, המטמון של TDLib וקוד הנעילה (מגובב מקומית עם מלח אקראי) נשמרים במכשירך בלבד.",
        "• תרגום הודעות (ML Kit): תרגום הודעות מנסה תחילה את TDLib, ואם נדרשת חלופה מקומית — מודל התרגום של Google ML Kit יורד פעם אחת למכשיר ולאחר מכן התרגום מתבצע מקומית."
    )

    const val COPYRIGHT_TEXT =
        "© 2026 צוות Zix\n" +
            "שם האפליקציה 2ixgram וסמליה שייכים ליוצרי 2ixgram.\n" +
            "Telegram והלוגו של Telegram הם סימנים מסחריים של Telegram Messenger Inc.\n" +
            "כולל TDLib ברישיון Boost Software License 1.0.\n" +
            "ספריות Android Jetpack, Media3 ו-Coil משמשות ברישיון Apache License 2.0."

    data class OpenSourceLib(val name: String, val license: String, val description: String)

    val OPEN_SOURCE_LIBRARIES = listOf(
        OpenSourceLib(
            name = "TDLib (Telegram Database Library)",
            license = "Boost Software License 1.0",
            description = "מנוע התקשורת, ההצפנה והאחסון הרשמי לחיבור ישיר מול שרתי Telegram."
        ),
        OpenSourceLib(
            name = "Android Jetpack (Compose, Material 3, Lifecycle, DataStore, Credentials, Biometric, CameraX)",
            license = "Apache License 2.0",
            description = "תשתית ממשק המשתמש, ניהול מחזור חיים, אחסון העדפות, זיהוי ביומטרי וצילום."
        ),
        OpenSourceLib(
            name = "AndroidX Media3 (ExoPlayer)",
            license = "Apache License 2.0",
            description = "ניגון וידאו והזרמת מדיה בצ’אטים."
        ),
        OpenSourceLib(
            name = "Coil (Coroutine Image Loader)",
            license = "Apache License 2.0",
            description = "טעינה וניהול מטמון יעיל של תמונות ותמונות פרופיל."
        ),
        OpenSourceLib(
            name = "ZXing Core",
            license = "Apache License 2.0",
            description = "יצירה וקריאה של קודי QR לקישור מכשירים."
        ),
        OpenSourceLib(
            name = "Kotlinx Coroutines & Serialization",
            license = "Apache License 2.0",
            description = "עיבוד אסינכרוני מבוסס Coroutines ו-Flow."
        ),
        OpenSourceLib(
            name = "Google ML Kit (Language Identification & On-Device Translation)",
            license = "Google ML Kit Terms of Service / Apache 2.0 components",
            description = "זיהוי שפה ותרגום מקומי על המכשיר בעת שימוש בגיבוי התרגום."
        )
    )
}

@Composable
fun AboutZixgramSubScreen(
    diagnostics: LoginDiagnostics,
    glassEnabled: Boolean,
    contactLinks: List<ContactLinkItem> = emptyList(),
    latestUpdate: AppUpdateDoc? = null,
    updatesLoadError: Boolean = false,
    aboutAnnouncements: List<AnnouncementDoc> = emptyList(),
    updateDownloadState: UpdateDownloadState = UpdateDownloadState.Idle,
    onStartUpdateDownload: (AppUpdateDoc) -> Unit = {},
    onCancelUpdateDownload: () -> Unit = {},
    onRetryPendingInstall: (String) -> Unit = {},
    onOpenUnknownSourcesSettings: () -> Unit = {},
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit,
    onOpenGlassLab: () -> Unit = {}
) {
    val c = LocalZixColors.current
    val context = LocalContext.current

    var versionTapCount by remember { mutableIntStateOf(0) }
    var showDiagnosticsDialog by remember { mutableStateOf(false) }
    var showUpdateDialog by remember { mutableStateOf(false) }

    var expandTerms by remember { mutableStateOf(false) }
    var expandPrivacy by remember { mutableStateOf(false) }
    var expandCopyright by remember { mutableStateOf(false) }
    var expandLicenses by remember { mutableStateOf(false) }

    val enabledContactLinks = remember(contactLinks) {
        contactLinks.filter { it.enabled && it.label.isNotBlank() && it.url.isNotBlank() }
    }
    val hasNewerUpdate = remember(latestUpdate) {
        ZixFirebaseRulesHelper.isNewerUpdateAvailable(latestUpdate, BuildConfig.VERSION_CODE)
    }

    val openUrl: (String) -> Unit = { url ->
        runCatching {
            val trimmed = url.trim()
            val normalized = if (
                trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true) ||
                trimmed.startsWith("tg://", ignoreCase = true) ||
                trimmed.startsWith("mailto:", ignoreCase = true) ||
                trimmed.startsWith("tel:", ignoreCase = true)
            ) trimmed else "https://$trimmed"
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }.onFailure {
            onShowMessage("לא ניתן לפתוח את הקישור: $url")
        }
    }

    SettingsSubScreenScaffold(
        title = "אודות 2ixgram",
        glassEnabled = glassEnabled,
        onBack = onBack,
        animatedGlowBackground = true
    ) {
        // 1. Welcome Hero Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(c.card.copy(alpha = 0.72f))
                    .padding(18.dp)
                    .testTag("about_welcome_card")
            ) {
                Text(
                    text = ZixAboutContent.WELCOME_TEXT,
                    color = c.ink,
                    fontSize = 14.5.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // Dynamic About announcements configured in Zix Admin Panel
        if (aboutAnnouncements.isNotEmpty()) {
            items(aboutAnnouncements.size) { idx ->
                val ann = aboutAnnouncements[idx]
                SettingsGroupCard(title = ann.title, cardAlpha = 0.72f) {
                    if (ann.imageUrl.isNotBlank()) {
                        AsyncImage(
                            model = ann.imageUrl,
                            contentDescription = ann.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                    }
                    if (ann.text.isNotBlank()) {
                        Text(ann.text, color = c.ink, fontSize = 13.5.sp, lineHeight = 20.sp)
                    }
                    val actionUrl = ann.buttonLink.ifBlank { ann.link }
                    if (actionUrl.isNotBlank()) {
                        ZixGlassButton(
                            onClick = { openUrl(actionUrl) },
                            modifier = Modifier.fillMaxWidth(),
                            style = ZixGlassButtonStyle.Accent,
                            useBackdrop = false
                        ) {
                            Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(ann.buttonLabel.ifBlank { "לפרטים נוספים" }, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 2. App Identity, Version (7-tap Diagnostics), Check Updates
        item {
            SettingsGroupCard(title = "פרטי האפליקציה", cardAlpha = 0.72f) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            val next = versionTapCount + 1
                            if (next >= 7) {
                                versionTapCount = 0
                                showDiagnosticsDialog = true
                            } else {
                                versionTapCount = next
                            }
                        }
                        .padding(vertical = 4.dp)
                        .testTag("about_zixgram_header")
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.zixgram_logo_mark),
                        contentDescription = "סמל 2ixgram",
                        modifier = Modifier
                            .size(62.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "2ixgram",
                            color = c.ink,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                        var versionTaps by remember { mutableIntStateOf(0) }
                        Text(
                            text = "גרסה ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                            color = c.ac,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .testTag("about_version_text")
                                .clickable {
                                    // Hidden Glass Lab: 7 taps on version.
                                    versionTaps++
                                    if (versionTaps >= 7) {
                                        versionTaps = 0
                                        onOpenGlassLab()
                                    }
                                }
                        )
                        Text(
                            text = "לקוח טלגרם לא רשמי מבית צוות Zix",
                            color = c.mut,
                            fontSize = 12.sp
                        )
                    }
                }

                HorizontalDivider(color = c.line, thickness = 0.8.dp)

                AboutActionRow(
                    icon = Icons.Rounded.SystemUpdateAlt,
                    title = "בדוק עדכון תוכנה",
                    subtitle = if (hasNewerUpdate && latestUpdate != null) {
                        "זמינה גרסה חדשה: v${latestUpdate.versionName}"
                    } else {
                        if (updatesLoadError) "גרסה נוכחית: ${BuildConfig.VERSION_NAME} (לא הצלחנו לבדוק עדכונים)"
                        else "גרסה נוכחית: ${BuildConfig.VERSION_NAME} (האפליקציה מעודכנת)"
                    },
                    testTag = "about_check_updates_button",
                    onClick = { showUpdateDialog = true }
                )
            }
        }

        // 3. What's New in This Version
        item {
            SettingsGroupCard(title = "מה חדש בגרסה ${BuildConfig.VERSION_NAME}", cardAlpha = 0.72f) {
                Text(
                    text = ZixAboutContent.WHATS_NEW_INTRO,
                    color = c.ink,
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.testTag("about_whats_new")
                )
                ZixAboutContent.WHATS_NEW_POINTS.forEach { point ->
                    Text(
                        text = point,
                        color = c.mut,
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                }
                Text(
                    text = ZixAboutContent.WHATS_NEW_NEXT,
                    color = c.ink,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            }
        }

        // 4. Policies & Legal Expandable Sections
        item {
            SettingsGroupCard(title = "מידע משפטי ומדיניות", cardAlpha = 0.72f) {
                ExpandablePolicyRow(
                    icon = Icons.Rounded.Description,
                    title = "תנאי שימוש",
                    subtitle = "6 סעיפים עיקריים",
                    expanded = expandTerms,
                    testTag = "about_terms_toggle",
                    onToggle = { expandTerms = !expandTerms }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ZixAboutContent.TERMS_CLAUSES.forEach { clause ->
                            Text(
                                text = clause,
                                color = c.mut,
                                fontSize = 13.sp,
                                lineHeight = 19.sp
                            )
                        }
                    }
                }

                HorizontalDivider(color = c.line, thickness = 0.8.dp)

                ExpandablePolicyRow(
                    icon = Icons.Rounded.PrivacyTip,
                    title = "פרטיות",
                    subtitle = "אחסון מקומי, 0 אנליטיקה וגילוי ML Kit",
                    expanded = expandPrivacy,
                    testTag = "about_privacy_toggle",
                    onToggle = { expandPrivacy = !expandPrivacy }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ZixAboutContent.PRIVACY_POINTS.forEach { point ->
                            Text(
                                text = point,
                                color = c.mut,
                                fontSize = 13.sp,
                                lineHeight = 19.sp
                            )
                        }
                    }
                }

                HorizontalDivider(color = c.line, thickness = 0.8.dp)

                ExpandablePolicyRow(
                    icon = Icons.Rounded.Copyright,
                    title = "זכויות יוצרים",
                    subtitle = "© 2026 צוות Zix",
                    expanded = expandCopyright,
                    testTag = "about_copyright_toggle",
                    onToggle = { expandCopyright = !expandCopyright }
                ) {
                    Text(
                        text = ZixAboutContent.COPYRIGHT_TEXT,
                        color = c.mut,
                        fontSize = 13.sp,
                        lineHeight = 20.sp
                    )
                }

                HorizontalDivider(color = c.line, thickness = 0.8.dp)

                ExpandablePolicyRow(
                    icon = Icons.Rounded.Code,
                    title = "רישיונות קוד פתוח",
                    subtitle = "${ZixAboutContent.OPEN_SOURCE_LIBRARIES.size} ספריות בשימוש",
                    expanded = expandLicenses,
                    testTag = "about_licenses_toggle",
                    onToggle = { expandLicenses = !expandLicenses }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ZixAboutContent.OPEN_SOURCE_LIBRARIES.forEach { lib ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(c.acs.copy(alpha = 0.55f))
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = lib.name,
                                    color = c.ink,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = lib.license,
                                    color = c.ac,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = lib.description,
                                    color = c.mut,
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. Dynamic Contact Links (hidden completely if empty) & Share App
        item {
            SettingsGroupCard(title = if (enabledContactLinks.isNotEmpty()) "יצירת קשר ושיתוף" else "שיתוף", cardAlpha = 0.72f) {
                if (enabledContactLinks.isNotEmpty()) {
                    enabledContactLinks.forEachIndexed { idx, linkItem ->
                        AboutActionRow(
                            icon = Icons.Rounded.Link,
                            title = linkItem.label,
                            subtitle = linkItem.url,
                            testTag = "about_contact_link_${idx}",
                            onClick = { openUrl(linkItem.url) }
                        )
                        HorizontalDivider(color = c.line, thickness = 0.8.dp)
                    }
                }

                AboutActionRow(
                    icon = Icons.Rounded.Share,
                    title = "שתף את האפליקציה",
                    subtitle = "שלח קישור והמלצה על 2ixgram לחברים",
                    testTag = "about_share_button",
                    onClick = {
                        val shareText = "נסו את 2ixgram (גרסה ${BuildConfig.VERSION_NAME}) — לקוח טלגרם מהיר, מעוצב ומאובטח מבית צוות Zix!"
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "2ixgram")
                            putExtra(Intent.EXTRA_TEXT, shareText)
                        }
                        runCatching {
                            context.startActivity(
                                Intent.createChooser(intent, "שתף את 2ixgram")
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }.onFailure {
                            onShowMessage("לא נמצאה אפליקציית שיתוף במכשיר")
                        }
                    }
                )
            }
        }
    }

    if (showUpdateDialog) {
        AlertDialog(
            onDismissRequest = { showUpdateDialog = false },
            containerColor = c.card,
            title = { Text("בדוק עדכון תוכנה", color = c.ink, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (hasNewerUpdate && latestUpdate != null) {
                        Text(
                            text = "גרסה חדשה זמינה: v${latestUpdate.versionName} (בנייה ${latestUpdate.versionCode})",
                            color = c.ac,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (latestUpdate.fileSizeBytes > 0L) {
                            Text(
                                text = "גודל קובץ: ${TdMessageFormatter.formatFileSize(latestUpdate.fileSizeBytes)}",
                                color = c.mut,
                                fontSize = 12.5.sp
                            )
                        }
                        if (latestUpdate.releaseNotes.isNotBlank()) {
                            Text(
                                text = latestUpdate.releaseNotes,
                                color = c.ink,
                                fontSize = 13.5.sp,
                                lineHeight = 19.sp
                            )
                        }
                        Text(
                            text = "שים לב: התקנה מעל גרסה קיימת מתבצעת רק כאשר שני הקבצים חתומים באותו מפתח (keystore).",
                            color = c.mut,
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp
                        )
                        when (updateDownloadState) {
                            is UpdateDownloadState.Downloading -> {
                                LinearProgressIndicator(
                                    progress = { updateDownloadState.progress },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text(
                                    text = "מוריד ${(updateDownloadState.progress * 100).toInt()}% (${TdMessageFormatter.formatFileSize(updateDownloadState.downloadedBytes)})",
                                    color = c.ac,
                                    fontSize = 12.5.sp
                                )
                                ZixGlassButton(
                                    onClick = onCancelUpdateDownload,
                                    style = ZixGlassButtonStyle.Regular,
                                    useBackdrop = false
                                ) {
                                    Text("השהה / בטל הורדה", color = ZixDangerRed)
                                }
                            }
                            is UpdateDownloadState.NeedsInstallPermission -> {
                                Text(
                                    text = "נדרשת הרשאת \"התקנת יישומים לא מוכרים\" עבור 2ixgram במכשיר.",
                                    color = ZixDangerRed,
                                    fontSize = 12.5.sp
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ZixGlassButton(
                                        onClick = onOpenUnknownSourcesSettings,
                                        modifier = Modifier.weight(1f),
                                        style = ZixGlassButtonStyle.Regular,
                                        useBackdrop = false
                                    ) {
                                        Text("פתח הגדרות", color = c.ink, fontSize = 12.sp)
                                    }
                                    ZixGlassButton(
                                        onClick = { onRetryPendingInstall(updateDownloadState.apkFilePath) },
                                        modifier = Modifier.weight(1f),
                                        style = ZixGlassButtonStyle.Accent,
                                        useBackdrop = false
                                    ) {
                                        Text("המשך התקנה", color = Color.White, fontSize = 12.sp)
                                    }
                                }
                            }
                            is UpdateDownloadState.Installing -> {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = c.ac)
                                    Text("מכין התקנה באמצעות PackageInstaller...", color = c.ac, fontSize = 12.5.sp)
                                }
                            }
                            is UpdateDownloadState.Success -> {
                                Text(updateDownloadState.message, color = ZixSuccessGreen, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                            is UpdateDownloadState.Error -> {
                                Text(updateDownloadState.message, color = ZixDangerRed, fontSize = 12.5.sp)
                                if (latestUpdate.apkUrl.isNotBlank()) {
                                    ZixGlassButton(
                                        text = "פתח הורדה בדפדפן",
                                        onClick = { openUrl(latestUpdate.apkUrl) },
                                        style = ZixGlassButtonStyle.Regular,
                                        useBackdrop = false
                                    )
                                }
                            }
                            UpdateDownloadState.Idle -> Unit
                        }
                    } else {
                        Text(
                            text = if (updatesLoadError)
                                "לא הצלחנו לבדוק עדכונים מול השרת. נסה שוב בעוד רגע.\nגרסה מותקנת: ${BuildConfig.VERSION_NAME} (בנייה ${BuildConfig.VERSION_CODE})"
                            else
                                "האפליקציה מעודכנת\nגרסה מותקנת: ${BuildConfig.VERSION_NAME} (בנייה ${BuildConfig.VERSION_CODE})",
                            color = if (updatesLoadError) ZixDangerRed else ZixSuccessGreen,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 21.sp,
                            modifier = Modifier.testTag("about_up_to_date_text")
                        )
                    }
                }
            },
            confirmButton = {
                if (hasNewerUpdate && latestUpdate != null && updateDownloadState !is UpdateDownloadState.Downloading && updateDownloadState !is UpdateDownloadState.Installing) {
                    ZixGlassButton(
                        text = "הורד והתקן",
                        onClick = { onStartUpdateDownload(latestUpdate) },
                        modifier = Modifier.testTag("about_download_install_button"),
                        style = ZixGlassButtonStyle.Accent,
                        useBackdrop = false
                    )
                } else {
                    ZixGlassButton(
                        text = "סגור",
                        onClick = { showUpdateDialog = false },
                        style = ZixGlassButtonStyle.Regular,
                        useBackdrop = false
                    )
                }
            },
            dismissButton = if (hasNewerUpdate && latestUpdate != null) {
                {
                    ZixGlassButton(
                        text = "אחר כך",
                        onClick = { showUpdateDialog = false },
                        style = ZixGlassButtonStyle.Regular,
                        useBackdrop = false
                    )
                }
            } else null
        )
    }

    if (showDiagnosticsDialog) {
        AlertDialog(
            onDismissRequest = { showDiagnosticsDialog = false },
            containerColor = c.card,
            title = {
                Text(
                    text = "אבחון מערכת",
                    color = c.ink,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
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
            },
            confirmButton = {
                ZixGlassButton(
                    text = "סגור",
                    onClick = { showDiagnosticsDialog = false },
                    style = ZixGlassButtonStyle.Regular,
                    useBackdrop = false
                )
            }
        )
    }
}

@Composable
private fun ExpandablePolicyRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    expanded: Boolean,
    testTag: String,
    onToggle: () -> Unit,
    content: @Composable () -> Unit
) {
    val c = LocalZixColors.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onToggle)
                .padding(vertical = 6.dp)
                .testTag(testTag),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = c.ac, modifier = Modifier.size(21.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, color = c.ink, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                Text(text = subtitle, color = c.mut, fontSize = 12.sp)
            }
            Icon(
                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = if (expanded) "כווץ" else "הרחב",
                tint = c.mut
            )
        }
        AnimatedVisibility(visible = expanded) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 6.dp)
            ) {
                content()
            }
        }
    }
}

@Composable
private fun AboutActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit
) {
    val c = LocalZixColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = c.ac, modifier = Modifier.size(21.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = c.ink, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
            Text(text = subtitle, color = c.mut, fontSize = 12.sp)
        }
        Icon(
            imageVector = Icons.Rounded.Info,
            contentDescription = null,
            tint = c.mut.copy(alpha = 0.6f),
            modifier = Modifier.size(16.dp)
        )
    }
}
