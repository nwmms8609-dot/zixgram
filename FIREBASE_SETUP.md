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
