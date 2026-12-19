# GLASS_COVERAGE — ביקורת כיסוי זכוכית נוזלית

נכון ל־2026-12-19, על עץ העבודה הנוכחי (כולל שינויים שטרם נדחפו).
שיטת הספירה: סריקה סטטית של אתרי־קריאה (`Name(` / `Name {`) בכל קבצי ה־Kotlin תחת
`app/src/main`, אחרי הסרת הערות, מחרוזות ושורות `import` — אזכור בהערה או במחרוזת לא נספר.
הספירות הן אתרי־קריאה בקוד, לא מספר מופעים על המסך (קריאה אחת בתוך `items(...)` של רשימה
יכולה להציג עשרות מופעים).

## סיכום

- **253 אתרי־קריאה של פקדי Material3 אסורים** מחוץ ל־`ui/components`, ב־26 קבצים
  (זהו ה־baseline ב־`app/glass-coverage-baseline.txt`):
  Button×37, IconButton×40, TextButton×113, OutlinedButton×24, Switch×4, Checkbox×9, RadioButton×11, Slider×1, FilterChip×14.
- **אפס שימוש** מחוץ ל־components ב־`FilledTonalButton`, `FloatingActionButton`,
  `AssistChip`, `SegmentedButton`, `NavigationBar` — אלה נאכפים כ־0 מוחלט מהיום.
- רוב החוב הוא `TextButton` (113 מתוך 253), כמעט כולו כפתורי אישור/ביטול בתוך
  `AlertDialog` (53 אתרי־קריאה) — מול `ZixGlassDialog`×2 בלבד עד כה (אחד במסך אמיתי, אחד ב־GlassLab).
- פקדים אינטראקטיביים נוספים מחוץ ל־components: `OutlinedTextField`×59,
  `BasicTextField`×9, `AlertDialog`×53,
  `DatePickerDialog`×1, `Snackbar`×1,
  ומודיפיירים: `clickable`×121, `combinedClickable`×5,
  `pointerInput`×4, `verticalScroll`×11.
  אין בכלל `DropdownMenuItem`/`ModalBottomSheet`/`Tab`/`NavigationBarItem` בשימוש
  (יש רק imports מתים שלהם ב־4 קבצים).
- שימוש בזכוכית מחוץ ל־components: GlassCircleButton×26, ZixGlassMenuItem×16, zixGlass×15, ZixGlassIconButton×10, zixGlassContainerColor×9, ZixGlassButton×9, zixBackdropSource×3, ZixMorphMenu×3, LiquidGlassSurface×3, ZixGlassSegmented×3, ZixGlassKey×3, ZixGlassDialog×2, ZixGlassBar×2, ZixGlassSlider×2, ZixGlassChip×2, ZixGlassFab×2, ZixLiquidBottomBar×1, zixPressScale×1, ZixMorphSheet×1, ZixSwitch×1, ZixGlassMenuDivider×1, ZixGlassCapsule×1, ZixGlassTabBar×1, ZixGlassSheet×1, ZixGlassMenu×1, ZixGlassSwitch×1, ZixGlassSwitchRow×1.
  (כל שימושי `ZixGlassButton/IconButton/Slider/Chip/Segmented/Fab/Switch` החדשים
  הם בתוך `GlassLabScreen` בלבד — הפרימיטיבים נבנו ב־`ZixGlassComponents` אך טרם
  אומצו במסכים אמיתיים.)
- ריכוזי החוב: דיאלוגי/מסכי אדמין ≈ 85 אתרי־קריאה, מסכי הגדרות פרטניים 48,
  התחברות 18, שאר המסכים 1–16 כל אחד.

## ספירות לכל קובץ

| קובץ | אזור | M3 אסורים (סה״כ) | פירוט M3 אסורים | דיאלוגים/שדות | מודיפיירים | זכוכית |
|---|---|---:|---|---|---|---|
| `MainActivity.kt` | app | 4 | TextButton×4 | AlertDialog×3, Snackbar×1 | — | ZixLiquidBottomBar×1, zixBackdropSource×1 |
| `ImageCropOverlay.kt` | components | 4 | Button×1, IconButton×2, Slider×1 | — | pointerInput×1 | — |
| `LiquidGlass.kt` | components | 0 | — | — | clickable×2, pointerInput×2, toggleable×1 | LiquidGlassSurface×2, zixBackdropSource×1, zixGlass×4, zixGlassContainerColor×2, zixPressScale×3 |
| `LiquidGlassCore.kt` | components | 1 | Button×1 | — | — | zixBackdropSource×1, zixGlass×1 |
| `LiquidGlassMorph.kt` | components | 0 | — | — | clickable×1, pointerInput×6 | zixGlass×1 |
| `ZixGlassComponents.kt` | components | 0 | — | — | clickable×7, pointerInput×3, selectable×1 | ZixGlassButton×3, ZixGlassDialog×1, ZixGlassSwitch×1, ZixLiquidBottomBar×1, ZixMorphMenu×1, ZixMorphSheet×1, ZixSwitch×1, zixGlass×4, zixGlassContainerColor×2 |
| `AboutZixgramSubScreen.kt` | screens | 9 | Button×3, TextButton×5, OutlinedButton×1 | AlertDialog×2 | clickable×4, verticalScroll×1 | — |
| `AdminContentManagers.kt` | screens | 20 | Button×6, IconButton×4, TextButton×4, OutlinedButton×3, Switch×2, Checkbox×1 | AlertDialog×2, OutlinedTextField×13 | clickable×1, verticalScroll×1 | — |
| `AdminPanelSubScreen.kt` | screens | 4 | Button×1, IconButton×1, OutlinedButton×1, FilterChip×1 | — | — | — |
| `AppLockOverlay.kt` | screens | 1 | TextButton×1 | — | clickable×3 | — |
| `CallScreen.kt` | screens | 0 | — | — | clickable×2 | — |
| `ChatAdminDialogs.kt` | screens | 22 | TextButton×19, OutlinedButton×1, Switch×1, FilterChip×1 | AlertDialog×6, OutlinedTextField×5 | clickable×2, verticalScroll×2 | — |
| `ChatAdminSubDialogs.kt` | screens | 33 | IconButton×5, TextButton×18, OutlinedButton×5, RadioButton×3, FilterChip×2 | AlertDialog×11, OutlinedTextField×7 | clickable×4, verticalScroll×1 | — |
| `ChatDetailScreen.kt` | screens | 16 | IconButton×14, TextButton×2 | AlertDialog×2, BasicTextField×2 | clickable×14, combinedClickable×3, pointerInput×1 | GlassCircleButton×6, ZixGlassMenuItem×6, ZixMorphMenu×1, zixBackdropSource×1, zixGlass×7, zixGlassContainerColor×5 |
| `ChatInfoScreen.kt` | screens | 9 | TextButton×6, RadioButton×2, FilterChip×1 | AlertDialog×4, OutlinedTextField×1 | clickable×6 | GlassCircleButton×3 |
| `ChatMessageWidgets.kt` | screens | 7 | TextButton×5, Checkbox×2 | AlertDialog×3, OutlinedTextField×1 | clickable×28, combinedClickable×1, pointerInput×1, verticalScroll×1 | ZixGlassDialog×1, zixGlass×3 |
| `ChatsScreen.kt` | screens | 12 | IconButton×2, TextButton×9, Checkbox×1 | AlertDialog×4, BasicTextField×1 | clickable×8, combinedClickable×1 | GlassCircleButton×3, ZixGlassMenuItem×4, ZixMorphMenu×1, zixGlass×3, zixGlassContainerColor×2, zixPressScale×1 |
| `ComposerPanelWidgets.kt` | screens | 12 | TextButton×5, Checkbox×4, FilterChip×3 | AlertDialog×3, DatePickerDialog×1, OutlinedTextField×1 | clickable×11 | ZixMorphSheet×1, zixGlass×1, zixGlassContainerColor×1 |
| `ContactsScreen.kt` | screens | 1 | IconButton×1 | BasicTextField×1 | clickable×1 | GlassCircleButton×1, zixGlass×1, zixGlassContainerColor×1 |
| `FeaturesScreen.kt` | screens | 1 | IconButton×1 | BasicTextField×1 | clickable×1 | GlassCircleButton×1, ZixSwitch×1 |
| `ForumTopicsAndCommentsScreens.kt` | screens | 4 | IconButton×1, TextButton×3 | AlertDialog×1, BasicTextField×2, OutlinedTextField×1 | clickable×5 | GlassCircleButton×4 |
| `GlassLabScreen.kt` | screens | 0 | — | — | verticalScroll×1 | LiquidGlassSurface×1, ZixGlassBar×2, ZixGlassButton×9, ZixGlassCapsule×1, ZixGlassChip×2, ZixGlassDialog×1, ZixGlassFab×2, ZixGlassIconButton×10, ZixGlassKey×3, ZixGlassMenu×1, ZixGlassMenuDivider×1, ZixGlassMenuItem×3, ZixGlassSegmented×3, ZixGlassSheet×1, ZixGlassSlider×2, ZixGlassSwitch×1, ZixGlassSwitchRow×1, ZixGlassTabBar×1, zixBackdropSource×1 |
| `LoginScreen.kt` | screens | 18 | Button×7, IconButton×1, TextButton×8, OutlinedButton×2 | AlertDialog×1, OutlinedTextField×7 | clickable×3, verticalScroll×2 | — |
| `MandatoryUpdateOverlay.kt` | screens | 7 | Button×3, TextButton×3, OutlinedButton×1 | — | — | — |
| `MediaViewerOverlay.kt` | screens | 6 | Button×2, IconButton×4 | — | clickable×1, pointerInput×2 | — |
| `ProfileScreen.kt` | screens | 5 | Button×3, TextButton×2 | AlertDialog×1, OutlinedTextField×3 | clickable×2 | GlassCircleButton×2, ZixGlassMenuItem×3, ZixMorphMenu×1 |
| `QrDesktopScannerOverlay.kt` | screens | 3 | Button×1, IconButton×1, OutlinedButton×1 | OutlinedTextField×1 | — | — |
| `QrInfoSheet.kt` | screens | 2 | Button×1, OutlinedButton×1 | — | clickable×2 | — |
| `ReportingConsentDialog.kt` | screens | 2 | Button×1, OutlinedButton×1 | AlertDialog×1, OutlinedTextField×1 | verticalScroll×1 | — |
| `SettingsDetailScreensA.kt` | screens | 31 | Button×5, TextButton×14, OutlinedButton×6, Switch×1, RadioButton×4, Slider×1 | AlertDialog×7, OutlinedTextField×17 | clickable×11 | GlassCircleButton×1 |
| `SettingsDetailScreensB.kt` | screens | 17 | Button×2, IconButton×4, TextButton×5, Checkbox×1, RadioButton×1, FilterChip×4 | AlertDialog×2, OutlinedTextField×1 | clickable×3, verticalScroll×1 | GlassCircleButton×1 |
| `SettingsScreen.kt` | screens | 1 | IconButton×1 | BasicTextField×1 | clickable×4 | GlassCircleButton×2 |
| `ZixAiChatScreen.kt` | screens | 0 | — | BasicTextField×1 | clickable×2 | GlassCircleButton×2, LiquidGlassSurface×2 |
| `ZixDesignPanelSubScreen.kt` | screens | 6 | Button×2, OutlinedButton×1, RadioButton×1, FilterChip×2 | — | clickable×3 | — |

קבצים בלי שום פקד אינטראקטיבי (לא בטבלה): כל שכבת ה־data/media/notifications/security,
`ZixViewModel`, `ZixgramApp`, קבצי ה־theme, ו־`ZixAnimations`/`ZixBackgroundLayer` ב־components.
בתוך components עצמם: `LiquidGlassCore` מכיל אזכור `Button(` אחד שהוא ערך enum
(`ZixGlassRecipe.Button`), לא פקד; אבל `ImageCropOverlay` כן משתמש ב־Material3 אמיתי
(Button×1, IconButton×2, Slider×1) — הוא מוחרג מהאכיפה כי הוא בתוך components,
אך בפועל אינו פרימיטיב זכוכית וראוי להמרה או להוצאה מהתיקייה.

## מה הומר לזכוכית מלאה

זכוכית מלאה = דגימת backdrop אמיתית (`useBackdrop = true`: vibrancy → blur → עדשת SDF)
או רכיב מורף/צף ייעודי מ־`ui/components`:

- **ניווט תחתון**: `ZixLiquidBottomBar` (ב־`MainActivity`) במקום `NavigationBar` —
  גלולת זכוכית עם אינדיקטור נגרר; אין `NavigationBar`/`NavigationBarItem` בקוד בכלל.
- **תפריטי מורף**: `ZixMorphMenu`×3 (צ׳אט, רשימת צ׳אטים, פרופיל) עם
  `ZixGlassMenuItem`×16 במקום `DropdownMenu`/`DropdownMenuItem`.
- **גיליון מורף**: `ZixMorphSheet`×1 בפאנל הצירוף (`ComposerPanelWidgets`)
  במקום `ModalBottomSheet`.
- **דיאלוג זכוכית**: `ZixGlassDialog`×2 מחוץ ל־components (`ChatMessageWidgets` + הדגמה ב־`GlassLabScreen`); ב־`ZixGlassComponents` נוספה גם גרסת אישור/ביטול מוכנה להחלפת דיאלוגי `AlertDialog` —
  53 `AlertDialog` עדיין Material.
- **כפתורי אייקון עגולים**: `GlassCircleButton`×26 בהדרים של צ׳אט/רשימה/אנשי קשר/
  הגדרות/פרופיל/פורום/Zix AI — אבל עדיין נשארו `IconButton`×40 שלא הומרו.
- **מתג**: `ZixSwitch` קיים, אך בשימוש פעם אחת בלבד (`FeaturesScreen`);
  `Switch` של Material עדיין ×4 (אדמין/הגדרות), ו־`ZixGlassSwitch` החדש טרם אומץ מחוץ ל־GlassLab.
- **משטחי `zixGlass` עם backdrop**: 6 אתרים מחוץ ל־components
  (`ChatDetailScreen`×5 — הדר/קומפוזר/פאנלים צפים, `ComposerPanelWidgets`×1),
  ועוד בתוך components עצמם (bottom bar, אינדיקטור).
- **שדות חיפוש/קומפוזר**: `BasicTextField`×9 בתוך מכולות זכוכית
  (רשימת צ׳אטים, אנשי קשר, הגדרות, פיצ׳רים, קומפוזר הצ׳אט, פורום, Zix AI) —
  במקום `TextField`/`SearchBar` של Material.
- **מסכים נקיים לגמרי מ־M3 אסור**: `ZixAiChatScreen` (זכוכית + clickable בלבד),
  `CallScreen` (כפתורי שיחה מותאמים עם clickable) ו־`GlassLabScreen` (מסך הדגמת הזכוכית).
  כמעט נקיים (IconButton יחיד לניקוי חיפוש): `ContactsScreen`, `FeaturesScreen`,
  `SettingsScreen`.

## וריאנט זול בתוך רשימות — מה ולמה

- **`zixGlass` בלי backdrop** (`useBackdrop = false`, ברירת המחדל): 9 אתרים מחוץ
  ל־components — בועות הודעה (`ChatMessageWidgets`×3), משטחי רשימת צ׳אטים
  (`ChatsScreen`×3), אנשי קשר ×1, צ׳אט ×2. זהו גוון שטוח + שפת־הארה (rim) בלבד,
  בלי הקלטת שכבת backdrop ובלי blur/עדשה לכל פריט.
- **שורות `clickable` שטוחות**: 121 אתרי `clickable` ו־5 `combinedClickable`,
  רובם שורות בתוך `LazyColumn`×20 / `LazyRow`×4 / `LazyVerticalGrid`×3
  (שורות צ׳אט, הודעות, הגדרות, אנשי קשר). שורה היא תוכן, לא משטח צף מעל תוכן —
  ב־iOS גם שורות רשימה אינן זכוכית; הזכוכית היא לניווט/כלים צפים.
- **למה לא זכוכית מלאה לכל שורה**: הקלטת backdrop היא שכבת־ציור מלאה לכל משטח;
  עשרות שורות נגללות עם blur+shader לכל אחת יהרגו את חלקות הגלילה
  (הקוד עצמו מתעד זאת: backdrop ניתן רק לאחים הצפים של המקור, אף פעם לא לתוכן
  עצמו; ובועות הודעה מצוירות בזול במכוון לגלילה). בנוסף, הגדרת
  `performance` של המשתמש מכבה דגימת backdrop לגמרי ומשאירה גוון+rim —
  אותו וריאנט זול, כמצב חיסכון.
- `Checkbox` בתוך בחירה מרובה ברשימה (`ChatsScreen`, `ChatMessageWidgets`,
  `ComposerPanelWidgets`) נשאר Material מאותה סיבה מעשית: אין עדיין
  פרימיטיב זכוכית ל־checkbox (בניגוד ל־slider/chip/segmented שנבנו ב־`ZixGlassComponents`
  אך טרם אומצו מחוץ ל־GlassLab), והוא יושב בתוך שורת תוכן, לא על משטח צף.

## מה לא הומר ולמה

| קטגוריה | היקף | למה עדיין לא |
|---|---:|---|
| דיאלוגי אדמין קבוצה (`ChatAdminDialogs`, `ChatAdminSubDialogs`) | 55 | דיאלוגי ניהול צפופים על `AlertDialog`; תבנית `ZixGlassDialog` לאישור/ביטול נבנתה אך טרם הוחלה על דיאלוגי שדות/רשימות. חריג אדמין מתועד ב־baseline. |
| מסכי/דיאלוגי אדמין ופאנל עיצוב (`AdminContentManagers`, `AdminPanelSubScreen`, `ZixDesignPanelSubScreen`) | 30 | כלי ניהול פנימיים, לא חוויית משתמש ראשית; חריג אדמין זמני. |
| מסכי הגדרות פרטניים (`SettingsDetailScreensA/B`) | 48 | טפסים ודיאלוגים (17+1 `OutlinedTextField`), `Switch`/`Slider`/`RadioButton` של הגדרות; פרימיטיבי `ZixGlassSwitch`/`ZixGlassSlider`/`ZixGlassSegmented` נבנו ב־`ZixGlassComponents` אך טרם אומצו כאן (רק ב־GlassLab). |
| התחברות (`LoginScreen`) | 18 | טפסי תוכן מלאי־מסך; כפתורי שליחה ודיאלוגים טרם עוצבו כזכוכית. |
| כפתורי אישור/ביטול בדיאלוגים בכל האפליקציה | `TextButton`×113, `AlertDialog`×53 | `ZixGlassDialog` (כולל גרסת אישור/ביטול) קיים אך הוחל פעם אחת במסך אמיתי; ההמרה היא עבודת דיאלוג־אחר־דיאלוג, לא החלפה גלובלית. |
| שדות טקסט בטפסים/דיאלוגים | `OutlinedTextField`×59 | אין פרימיטיב שדה־זכוכית לטפסים (רק `BasicTextField` בתוך מכולת חיפוש/קומפוזר). |
| בחירה בתוכן/רשימות | `Checkbox`×9, `RadioButton`×11, `FilterChip`×14 | `ZixGlassChip`/`ZixGlassSegmented` נבנו אך טרם אומצו, ול־checkbox/radio אין פרימיטיב; יושבים בתוך תוכן ורשימות (ראה וריאנט זול). |
| `IconButton` שנשארו בהדרים/פאנלים | 40 (מתוכם 14 ב־`ChatDetailScreen`) | `GlassCircleButton` וגם `ZixGlassIconButton` החדש קיימים; הראשון מוחל בהדרגה והשני טרם אומץ מחוץ ל־GlassLab; השאר ממתינים למעבר ידני מסך־מסך. |
| אוברליי תוכן: צופה מדיה, עדכון חובה, QR, נעילת אפליקציה, אודות, פרופיל | 6+7+5+1+9+5 | מסכי תוכן/הרשאה; כפתורים מעל מדיה או בטופס, טרם עוצבו כזכוכית. |
| `ImageCropOverlay` בתוך components | 4 | מוחרג מהאכיפה לפי מיקום, אך אינו זכוכית — לסמן כחוב. |

## אכיפה ב־Gradle

- משימה `:app:verifyGlassCoverage` ב־`app/build.gradle.kts`, מחוברת ל־`preBuild`,
  ולכן רצה לפני `assembleDebug` ו־`assembleRelease` (וגם בכל build אחר שעובר ב־preBuild).
- סורקת את כל קבצי ה־Kotlin תחת `app/src/main` **מחוץ** ל־`ui/components`,
  ומחפשת אתרי־קריאה של: Button, IconButton, TextButton, OutlinedButton,
  FilledTonalButton, FloatingActionButton, Switch, Checkbox, RadioButton, Slider,
  FilterChip, AssistChip, SegmentedButton, NavigationBar.
  הערות/מחרוזות/imports מוסרים לפני הספירה; גם קריאה בשם מלא
  (`androidx.compose.material3.Button(`) ו־import עם alias (`as M3Button`) נתפסים.
- נכשלת רק כשקובץ **חורג** מהספירה שלו ב־`app/glass-coverage-baseline.txt`
  (קובץ בלי שורה = baseline אפס לכל פקד). מדפיסה **רק הפרות חדשות**:
  קובץ, פקד, כמה בשימוש מול כמה מותר, וכמה חדשים, עם מספרי שורות.
  החוב הקיים (253) שקט.
- לכל שורת baseline יש `# reason:` — תוכן / רשימות / דיאלוגי אדמין.
  כשממירים פקד לזכוכית, מורידים את הספירה (או מוחקים שורה) באותו commit;
  העלאת ספירה היא חריג מכוון ומתועד, לא ברירת מחדל.
  חידוש ספירות תוך שמירת הסיבות:
  `./gradlew :app:verifyGlassCoverage -PglassUpdateBaseline=true`
- מגבלות ידועות: סריקה סטטית של אתרי־קריאה בלבד (לא תופסת יצירה דינמית/רפלקציה,
  וסופרת קריאה אחת ברשימה כ־1); הספירה היא לקובץ, לא למסך — העברת פקד בין
  קבצים באותו מסך עלולה להיראות כהפרה חדשה בקובץ היעד; ירידה מתחת ל־baseline
  לא מכשילה build (כדי לא לחסום המרות), ולכן חשוב להוריד את ה־baseline ידנית
  או בפקודת החידוש, אחרת אפשר יהיה להחזיר פקדים עד התקרה הישנה בשקט.

## 15 מסכים לאימות ידני בטלפון

1. **רשימת צ׳אטים** — bottom bar: גרירת הגלולה שמאל/ימין, מעבר טאבים, חיפוש (שדה זכוכית + ניקוי).
2. **צ׳אט פתוח** — הדר וקומפוזר צפים מעל הודעות נגללות: שבירה/טשטוש של הטקסט מאחור, כפתורי GlassCircleButton מול IconButton שנשארו.
3. **תפריט שלוש־נקודות בצ׳אט** — מורף מהכפתור לבועת תפריט ובחזרה, פריטי ZixGlassMenuItem.
4. **פאנל צירוף בקומפוזר** — גיליון המורף, Checkbox/FilterChip של סקרים ותזמון בתוכו.
5. **בועות הודעה + בחירה מרובה** — וריאנט זול בבועות, Checkbox בבחירה, דיאלוג מחיקה (ZixGlassDialog מול AlertDialog).
6. **אנשי קשר** — חיפוש זכוכית, שורות clickable, IconButton ניקוי שנשאר.
7. **הגדרות (ראשי)** — שורות, חיפוש, מעבר למסכי פרטים.
8. **הגדרות פרטניות A** — ערכת נושא/פרטיות/אחסון: RadioButton, Slider, Switch ודיאלוגים שעדיין Material.
9. **הגדרות פרטניות B** — תיקיות/שפה/חריגי צ׳אט: FilterChip, Checkbox, RadioButton.
10. **פרופיל** — כפתורי תוכן, תפריט מורף, דיאלוג עריכה.
11. **מידע צ׳אט** — FilterChip, דיאלוגי מצב־איטי/מחיקה־אוטומטית/עזיבה.
12. **דיאלוגי אדמין קבוצה** — הרשאות, קישורי הזמנה, בקשות הצטרפות (החריג הגדול ביותר).
13. **התחברות** — כל שלבי הטופס והדיאלוגים, כפתורי שליחה.
14. **צופה מדיה + סורק/מידע QR** — כפתורים מעל מדיה ומצלמה, גיליון QR.
15. **Zix AI + שיחת קול** — המסכים הנקיים: לוודא שהזכוכית שם היא הרפרנס לרמה המצופה בשאר המסכים.

## עדכון 2026-12-19 — ההמרה הושלמה

כל 253 אתרי־הקריאה מהביקורת שלמעלה הומרו לרכיבי `ZixGlass*`
(נוספו גם `ZixGlassCheckbox`/`ZixGlassRadioButton` לפרימיטיבים).
סריקה חוזרת: **אפס** פקדי Material3 מהרשימה האסורה מחוץ
ל־`ui/components`, וגם `ImageCropOverlay` בתוך components נקי.
ה־baseline ב־`app/glass-coverage-baseline.txt` אופס לאפס בלי חריגים,
כך שכל פקד Material3 גולמי חדש מכשיל את הבנייה ב־preBuild.

מה שעדיין אינו זכוכית, בכנות:

- 40 מעטפות `AlertDialog` מורכבות (שדות/רשימות/תמונה/מטריקות בפנים).
  כל הכפתורים, המתגים, הצ'יפים והרדיו בתוכן הם זכוכית; דיאלוגי
  אישור/ביטול פשוטים הומרו ל־`ZixGlassDialog`. דיאלוג ה־PIN בהגדרות
  נשאר מעטפת כי הסגירה שלו מוגנת (`if (!busy)`).
- שדות `OutlinedTextField` בטפסים ובדיאלוגים — אין עדיין פרימיטיב
  שדה־טקסט מזכוכית לטפסים. חיפוש וקומפוזר הם `BasicTextField`
  בתוך מכולת זכוכית.
- גוף ה־Snackbar (הפעולות שלו זכוכית), מחווני התקדמות ומפרידים.
- תוכן: בועות, שורות רשימה, כרטיסי הגדרות, אווטארים וטפטים —
  שטוחים בכוונה, כמו ב־iOS.
- וריאנט זול (`useBackdrop=false`, גוון+rim בלי דגימת backdrop)
  בתוך רשימות, דיאלוגים וכרטיסים, כדי לשמור על גלילה חלקה;
  משטחים צפים (ניווט, הדרים, קומפוזר, תפריטי מורף) עם עדשה מלאה.
