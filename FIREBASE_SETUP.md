# חיבור Firebase / מסד נתונים ל-2ixgram

## מצב בקוד (מוכן, לא צריך לשנות)
- תלויות Firebase כבר בפרויקט: Firestore, Auth, Storage, Messaging (BOM 35.1.0).
- פלאגין google-services מופעל; בנייה בלי הקובץ רק מזהירה (WARN), לא נכשלת.
- שם חבילה (applicationId): `com.aistudio.zix.ycqcqb`
- פרויקט Firebase: `gen-lang-client-0185136916`
- מסד Firestore (named database): `ai-studio-android-stylegua-784e2f90-f7ef-46fd-9230-e61708f549a5`
  (מוגדר ב-`app/src/main/res/values/firebase_applet_config.xml`, האפליקציה פותחת אותו במפורש)
- מנהל: `nlwy03421@gmail.com` (ADMIN_EMAIL בקוד)
- אוספים שהאפליקציה משתמשת בהם: app_config, announcements, updates, alerts, users, admins.

## מה שחסר — רק מהקונסול של Firebase (חשבון nlwy03421@gmail.com)
1. console.firebase.google.com → פרויקט gen-lang-client-0185136916.
2. Add app → Android → package name: com.aistudio.zix.ycqcqb → Register.
   - SHA-1: טביעת החתימה של מפתח החתימה הקבוע (DEBUG_KEYSTORE_B64 ב-GitHub Secrets).
     נדרש ל-Google Sign-In. אפשר להוסיף/לערוך גם אחרי הרישום בהגדרות האפליקציה.
     להוציא ב-CI: keytool -list -v -keystore debug.keystore -alias androiddebugkey -storepass android
3. הורד google-services.json ושמור כ-`app/google-services.json` במאגר.
   (הקובץ מכיל מזהי פרויקט, לא סיסמאות; מקובל לשמור אותו במאגר.)
4. Authentication → Sign-in method → הפעל Google.
5. Firestore Database → ודא שהמסד בשם שלמעלה קיים (אם לא: Create database עם אותו ID בדיוק).
6. כללי אבטחה: קריאה ציבורית ל-app_config/announcements/updates/alerts לפי הצורך,
   כתיבה רק למנהל המאומת (nlwy03421@gmail.com), users לפי UID.
7. Storage → הפעל אם רוצים העלאת APK/קבצים מהפאנל.
8. בנה מחדש: הפאנל אמור להראות Firebase מחובר ומשתמשים נקראים.

## גרסת הכסף — שיתוף/הפניות ותשלום (4.6)
אוספים חדשים ב-`firestore.rules` (בנוסף לקיימים, בלי לשנות אותם):
- `silver_users/{telegramUserId}` — קוד אישי, מונה הפניות, מצב גישה
  (`none`/`referrals`/`paid`/`grandfathered`/`admin`), טלפון כ-hash + ממוסך.
- `silver_codes/{code}` — מיפוי קוד הפניה לבעליו.
- `silver_referrals/{referrerId}_{friendId}` — רישום הפניה אחד לכל זוג.
- `silver_devices/{deviceHash}` — מכשיר ראשון שנראה, נגד ריבוי חשבונות מאותו מכשיר.
- `silver_payments/{id}` — בקשות תשלום (`bit`/`paybox`) במצב `pending`;
  רק מנהל קורא/מאשר/דוחה.
- `app_config/silver_payment` — סכום, טלפון ל-Bit, קישור PayBox והערה;
  קריאה ציבורית, כתיבה רק למנהל.

פרסום הכללים: אחרי כל שינוי ב-`firestore.rules` צריך לפרסם אותם למסד
הנקוב שלמעלה — או בהדבקה בקונסול (Firestore Database → Rules → Publish),
או מהמחשב עם Firebase CLI: `firebase deploy --only firestore:rules`
(ה-`firebase.json` במאגר כבר מצביע על המסד הנכון). עד הפרסום האפליקציה
תקבל PERMISSION_DENIED על אוספי הכסף.

מגבלה כנה והקשחה מומלצת: משתמשי טלגרם אינם מחוברי Firebase, ולכן
כתיבות הכסף מאומתות-צורה בלבד גם בלי Firebase Auth — הכללים מגבילים
צורת מסמך ומעברי מצב, אבל לא מוכיחים שהכותב הוא בעל חשבון הטלגרם.
מומלץ: להפעיל Anonymous Auth (Authentication → Sign-in method →
Anonymous) כדי שלכל מכשיר תהיה זהות Firebase, ולהוסיף App Check
(Play Integrity) כדי לחסום לקוחות שאינם האפליקציה. הקשחה מלאה של
הפניות/תשלומים דורשת Cloud Functions שמאמתות את התחברות הטלגרם בצד שרת.
