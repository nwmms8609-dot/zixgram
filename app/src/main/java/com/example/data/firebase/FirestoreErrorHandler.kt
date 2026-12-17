package com.example.data.firebase

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException

enum class OperationType {
    GET,
    LIST,
    CREATE,
    UPDATE,
    DELETE,
    WRITE
}

fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?
): String {
    val auth = runCatching { FirebaseAuth.getInstance() }.getOrNull()
    val user = auth?.currentUser
    val fsEx = generateSequence(exception) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
    val codeStr = fsEx?.code?.name ?: exception::class.simpleName ?: "UNKNOWN"
    val rawMessage = fsEx?.message ?: exception.localizedMessage ?: exception.message ?: "Unknown error"

    val diagnosticPayload = buildString {
        append("{")
        append("\"error\":\"").append(rawMessage.replace("\"", "'")).append("\",")
        append("\"code\":\"").append(codeStr).append("\",")
        append("\"operationType\":\"").append(operationType.name.lowercase()).append("\",")
        append("\"path\":\"").append((path ?: "").replace("\"", "'")).append("\",")
        append("\"hasUser\":").append(user != null).append(",")
        append("\"uid\":\"").append(user?.uid.orEmpty()).append("\"")
        append("}")
    }
    Log.e("ZixFirestoreError", diagnosticPayload, exception)
    return friendlyFirestoreErrorHebrew(exception)
}

fun friendlyFirestoreErrorHebrew(t: Throwable): String {
    val fsEx = generateSequence(t) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
    return when (fsEx?.code) {
        FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            "אין הרשאת גישה בשרת (PERMISSION_DENIED). התחבר כחשבון מנהל מאושר או הפעל דיווח."
        FirebaseFirestoreException.Code.UNAUTHENTICATED ->
            "נדרשת התחברות עם Google לפני גישה לנתוני Firebase."
        FirebaseFirestoreException.Code.UNAVAILABLE ->
            "שירות הענן אינו זמין כרגע (UNAVAILABLE). בדוק חיבור לאינטרנט ונסה שוב."
        FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
            "החיבור לשרת חרג מזמן ההמתנה (DEADLINE_EXCEEDED). נסה שוב."
        FirebaseFirestoreException.Code.NOT_FOUND ->
            "המסמך המבוקש לא נמצא במסד הנתונים (NOT_FOUND)."
        FirebaseFirestoreException.Code.FAILED_PRECONDITION ->
            "חסר אינדקס או תנאי מוקדם ב-Firestore (FAILED_PRECONDITION)."
        else -> {
            val msg = fsEx?.localizedMessage ?: t.localizedMessage ?: t.message ?: "שגיאה לא צפויה"
            "שגיאת Firebase: $msg"
        }
    }
}
