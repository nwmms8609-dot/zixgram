package com.example.data.firebase

import android.app.Activity
import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.BuildConfig
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.UUID

class ZixFirebaseRepository(context: Context) {

    private val appContext = context.applicationContext

    private val firebaseApp: FirebaseApp? by lazy {
        runCatching {
            FirebaseApp.getApps(appContext).firstOrNull() ?: FirebaseApp.initializeApp(appContext)
        }.onFailure {
            Log.w(TAG, "FirebaseApp initialization failed", it)
        }.getOrNull()
    }

    private val auth: FirebaseAuth? by lazy {
        if (firebaseApp == null) null else runCatching { FirebaseAuth.getInstance(firebaseApp!!) }.getOrNull()
    }

    private val databaseId: String by lazy {
        appContext.getString(R.string.firestore_database_id)
    }

    private val firestore: FirebaseFirestore? by lazy {
        val app = firebaseApp ?: return@lazy null
        runCatching { FirebaseFirestore.getInstance(app, databaseId) }.getOrNull()
    }

    private val storage: FirebaseStorage? by lazy {
        val app = firebaseApp ?: return@lazy null
        runCatching { FirebaseStorage.getInstance(app) }.getOrNull()
    }

    private val messaging: FirebaseMessaging? by lazy {
        if (firebaseApp == null) null else runCatching { FirebaseMessaging.getInstance() }.getOrNull()
    }

    private val _connectionStatus = MutableStateFlow(
        FirebaseConnectionStatus(
            isConnected = false,
            databaseId = runCatching { appContext.getString(R.string.firestore_database_id) }.getOrDefault(""),
            projectId = firebaseApp?.options?.projectId.orEmpty().ifBlank { "gen-lang-client-0185136916" },
            detail = "ממתין לבדיקת חיבור מול שרת Firebase"
        )
    )
    val connectionStatus: StateFlow<FirebaseConnectionStatus> = _connectionStatus

    val authStateFlow: Flow<FirebaseUser?> = callbackFlow {
        val a = auth
        if (a == null) {
            trySend(null)
            awaitClose { }
            return@callbackFlow
        }
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser)
        }
        trySend(a.currentUser)
        a.addAuthStateListener(listener)
        awaitClose { a.removeAuthStateListener(listener) }
    }

    fun currentFirebaseUser(): FirebaseUser? = auth?.currentUser

    private fun resolveWebClientId(): String? =
        runCatching { appContext.getString(R.string.default_web_client_id) }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }

    suspend fun trySilentGoogleSignIn(): Result<FirebaseUser> {
        val a = auth ?: return Result.failure(IllegalStateException("Firebase אינו מוגדר"))
        a.currentUser?.let { return Result.success(it) }
        val webClientId = resolveWebClientId()
            ?: return Result.failure(IllegalStateException("חסר default_web_client_id ב-google-services.json"))
        return try {
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(true)
                .setServerClientId(webClientId)
                .setAutoSelectEnabled(true)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
            val credentialManager = CredentialManager.create(appContext)
            val result = credentialManager.getCredential(appContext, request)
            val cred = result.credential
            if (cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val googleCred = GoogleIdTokenCredential.createFrom(cred.data)
                val authRes = a.signInWithCredential(GoogleAuthProvider.getCredential(googleCred.idToken, null)).await()
                val user = authRes.user ?: return Result.failure(IllegalStateException("האימות הושלם ללא משתמש"))
                Result.success(user)
            } else {
                Result.failure(IllegalStateException("סוג אישור Google לא נתמך"))
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    suspend fun signInWithGoogleInteractive(activity: Activity): Result<FirebaseUser> {
        val a = auth ?: return Result.failure(IllegalStateException("Firebase Auth אינו זמין"))
        val webClientId = resolveWebClientId()
            ?: return Result.failure(IllegalStateException("חסר default_web_client_id בהגדרות Firebase"))
        return try {
            val signInOption = GetSignInWithGoogleOption.Builder(webClientId).build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(signInOption)
                .build()
            val credentialManager = CredentialManager.create(activity)
            val result = credentialManager.getCredential(activity, request)
            val cred = result.credential
            if (cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val googleCred = GoogleIdTokenCredential.createFrom(cred.data)
                val authRes = a.signInWithCredential(GoogleAuthProvider.getCredential(googleCred.idToken, null)).await()
                val user = authRes.user ?: return Result.failure(IllegalStateException("שגיאה בקבלת משתמש Google"))
                Result.success(user)
            } else {
                Result.failure(IllegalStateException("אישור Google לא תקין"))
            }
        } catch (ce: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In cancelled by user or signing certificate mismatch", ce)
            Result.failure(IllegalStateException("התחברות Google בוטלה על ידי המשתמש"))
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Result.failure(IllegalStateException("שגיאה בהתחברות Google: ${t.localizedMessage ?: t.message}", t))
        }
    }

    suspend fun fetchFcmToken(): String {
        val m = messaging ?: return ""
        return try {
            withTimeoutOrNull(5_000L) {
                m.token.await().orEmpty()
            }.orEmpty()
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            ""
        }
    }

    suspend fun pingFirebaseConnection(): FirebaseConnectionStatus {
        val fs = firestore
        val projectId = firebaseApp?.options?.projectId.orEmpty().ifBlank { "gen-lang-client-0185136916" }
        if (fs == null) {
            val offline = FirebaseConnectionStatus(
                isConnected = false,
                databaseId = databaseId,
                projectId = projectId,
                detail = "Firebase אינו מאותחל (חסר google-services.json תקף)",
                checkedAtMs = System.currentTimeMillis()
            )
            _connectionStatus.value = offline
            return offline
        }
        return try {
            val snap = withTimeoutOrNull(8_000L) {
                fs.collection("app_config").document("contact_links").get(Source.SERVER).await()
            }
            val status = if (snap != null) {
                FirebaseConnectionStatus(
                    isConnected = true,
                    databaseId = databaseId,
                    projectId = projectId,
                    detail = "מחובר לשרת Firestore ($projectId)",
                    checkedAtMs = System.currentTimeMillis()
                )
            } else {
                FirebaseConnectionStatus(
                    isConnected = false,
                    databaseId = databaseId,
                    projectId = projectId,
                    detail = "תם הזמן לבדיקת חיבור מול שרת Firebase",
                    checkedAtMs = System.currentTimeMillis()
                )
            }
            _connectionStatus.value = status
            status
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            val errMsg = handleFirestoreError(t, OperationType.GET, "app_config/contact_links")
            val status = FirebaseConnectionStatus(
                isConnected = false,
                databaseId = databaseId,
                projectId = projectId,
                detail = errMsg,
                checkedAtMs = System.currentTimeMillis()
            )
            _connectionStatus.value = status
            status
        }
    }

    private fun markConnectedFromServerIfFresh(isFromCache: Boolean) {
        if (!isFromCache) {
            val prev = _connectionStatus.value
            if (!prev.isConnected) {
                _connectionStatus.value = prev.copy(
                    isConnected = true,
                    detail = "מחובר לשרת Firestore (${prev.projectId})",
                    checkedAtMs = System.currentTimeMillis()
                )
            }
        }
    }

    fun observeAnnouncements(): Flow<List<AnnouncementDoc>> = callbackFlow {
        val fs = firestore
        if (fs == null) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val reg = fs.collection("announcements")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    close(err)
                    return@addSnapshotListener
                }
                if (snap != null) {
                    markConnectedFromServerIfFresh(snap.metadata.isFromCache)
                    val items = snap.documents.map { doc -> parseAnnouncement(doc) }
                        .sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                    trySend(items)
                }
            }
        awaitClose { reg.remove() }
    }

    fun observeContactLinks(): Flow<List<ContactLinkItem>> = callbackFlow {
        val fs = firestore
        if (fs == null) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val reg = fs.collection("app_config").document("contact_links")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    close(err)
                    return@addSnapshotListener
                }
                if (snap != null) {
                    markConnectedFromServerIfFresh(snap.metadata.isFromCache)
                    if (!snap.exists()) {
                        trySend(emptyList())
                    } else {
                        val rawList = snap.get("links") as? List<*> ?: emptyList<Any?>()
                        val parsed = rawList.mapNotNull { entry ->
                            val map = entry as? Map<*, *> ?: return@mapNotNull null
                            ContactLinkItem(
                                id = (map["id"] as? String).orEmpty(),
                                label = (map["label"] as? String).orEmpty(),
                                url = (map["url"] as? String).orEmpty(),
                                enabled = (map["enabled"] as? Boolean) ?: true
                            )
                        }
                        trySend(parsed)
                    }
                }
            }
        awaitClose { reg.remove() }
    }

    fun observeUpdates(): Flow<List<AppUpdateDoc>> = callbackFlow {
        val fs = firestore
        if (fs == null) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val reg = fs.collection("updates")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    close(err)
                    return@addSnapshotListener
                }
                if (snap != null) {
                    markConnectedFromServerIfFresh(snap.metadata.isFromCache)
                    val items = snap.documents.map { doc -> parseUpdateDoc(doc) }
                        .sortedByDescending { it.versionCode }
                    trySend(items)
                }
            }
        awaitClose { reg.remove() }
    }

    fun observeAlertsForUser(uid: String): Flow<List<AdminAlertDoc>> {
        val fs = firestore ?: return callbackFlow {
            trySend(emptyList())
            awaitClose { }
        }
        val allFlow = callbackFlow<List<AdminAlertDoc>> {
            val reg = fs.collection("alerts")
                .whereEqualTo("targetAll", true)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        close(err)
                        return@addSnapshotListener
                    }
                    if (snap != null) {
                        trySend(snap.documents.map { parseAlertDoc(it) })
                    }
                }
            awaitClose { reg.remove() }
        }
        val mineFlow = callbackFlow<List<AdminAlertDoc>> {
            val reg = fs.collection("alerts")
                .whereArrayContains("targetUids", uid)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        close(err)
                        return@addSnapshotListener
                    }
                    if (snap != null) {
                        trySend(snap.documents.map { parseAlertDoc(it) })
                    }
                }
            awaitClose { reg.remove() }
        }
        return combine(allFlow, mineFlow) { a, b ->
            (a + b).distinctBy { it.id }
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
    }

    fun observeAllUsersForAdmin(): Flow<List<UserReportDoc>> = callbackFlow {
        val fs = firestore
        if (fs == null) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val reg = fs.collection("users")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    close(err)
                    return@addSnapshotListener
                }
                if (snap != null) {
                    markConnectedFromServerIfFresh(snap.metadata.isFromCache)
                    val items = snap.documents.map { parseUserDoc(it) }
                        .sortedByDescending { it.lastSeen?.seconds ?: 0L }
                    trySend(items)
                }
            }
        awaitClose { reg.remove() }
    }

    suspend fun reportUserOnline(
        telegramUserId: Long,
        displayName: String,
        username: String,
        pushToken: String,
        emailForUpdates: String
    ): Result<Unit> {
        val fs = firestore ?: return Result.failure(IllegalStateException("Firestore אינו זמין"))
        val user = auth?.currentUser ?: return Result.failure(IllegalStateException("נדרשת התחברות עם Google"))
        val uid = user.uid
        val docRef = fs.collection("users").document(uid)
        return try {
            val existing = docRef.get().await()
            val payload = buildMap<String, Any?> {
                put("uid", uid)
                put("telegramUserId", telegramUserId)
                put("displayName", displayName.trim().take(120))
                put("username", username.trim().take(64))
                put("appVersion", BuildConfig.VERSION_NAME)
                put("versionCode", BuildConfig.VERSION_CODE.toLong())
                put("pushToken", pushToken.take(512))
                put("emailForUpdates", emailForUpdates.trim().take(160))
                put("lastSeen", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
                if (!existing.exists()) {
                    put("createdAt", FieldValue.serverTimestamp())
                }
            }.filterValues { it != null }.mapValues { it.value!! }

            if (!existing.exists()) {
                docRef.set(payload).await()
            } else {
                docRef.update(payload).await()
            }
            markConnectedFromServerIfFresh(isFromCache = false)
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            handleFirestoreError(t, OperationType.WRITE, "users/$uid")
            Result.failure(t)
        }
    }

    suspend fun deleteOwnUserReport(): Result<Unit> {
        val fs = firestore ?: return Result.failure(IllegalStateException("Firestore אינו זמין"))
        val uid = auth?.currentUser?.uid
            ?: return Result.failure(IllegalStateException("אין משתמש מחובר למחיקת הדיווח"))
        return try {
            fs.collection("users").document(uid).delete().await()
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            handleFirestoreError(t, OperationType.DELETE, "users/$uid")
            Result.failure(t)
        }
    }

    suspend fun checkIsServerAdmin(uid: String): Result<Boolean> {
        val fs = firestore ?: return Result.failure(IllegalStateException("Firestore אינו זמין"))
        val currentUser = auth?.currentUser
        if (currentUser != null &&
            currentUser.uid == uid &&
            currentUser.isEmailVerified &&
            currentUser.email.equals(ZixFirebaseRulesHelper.ADMIN_EMAIL, ignoreCase = true)
        ) {
            return Result.success(true)
        }
        return try {
            val doc = fs.collection("admins").document(uid).get().await()
            markConnectedFromServerIfFresh(doc.metadata.isFromCache)
            Result.success(doc.exists())
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            handleFirestoreError(t, OperationType.GET, "admins/$uid")
            Result.failure(t)
        }
    }

    suspend fun uploadFileToStorage(
        folder: String,
        fileName: String,
        fileUri: Uri,
        contentType: String,
        onProgress: (Float) -> Unit,
        cancelSignal: MutableStateFlow<Boolean>? = null
    ): Result<Pair<String, String>> = withContext(Dispatchers.IO) {
        val st = storage ?: return@withContext Result.failure(IllegalStateException("Firebase Storage אינו מאותחל"))
        val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "file_${System.currentTimeMillis()}" }
        val storagePath = "$folder/$safeName"
        try {
            val ref = st.reference.child(storagePath)
            val metadata = com.google.firebase.storage.StorageMetadata.Builder()
                .setContentType(contentType)
                .build()
            val task = ref.putFile(fileUri, metadata)
            task.addOnProgressListener { snap ->
                if (cancelSignal?.value == true) {
                    task.cancel()
                    return@addOnProgressListener
                }
                val total = snap.totalByteCount
                if (total > 0L) {
                    onProgress((snap.bytesTransferred.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                }
            }
            task.await()
            val url = ref.downloadUrl.await().toString()
            Result.success(url to storagePath)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    suspend fun saveAnnouncement(ann: AnnouncementDoc): Result<Unit> {
        val fs = firestore ?: return Result.failure(IllegalStateException("Firestore אינו זמין"))
        val isCreate = ann.id.isBlank()
        val docId = ann.id.ifBlank { UUID.randomUUID().toString() }
        val path = "announcements/$docId"
        return try {
            val docRef = fs.collection("announcements").document(docId)
            val data = ann.toFirestoreMap(isCreate = isCreate)
            if (isCreate) {
                docRef.set(data).await()
            } else {
                docRef.update(data).await()
            }
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            handleFirestoreError(t, if (isCreate) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(t)
        }
    }

    suspend fun toggleAnnouncementEnabled(id: String, enabled: Boolean): Result<Unit> {
        val fs = firestore ?: return Result.failure(IllegalStateException("Firestore אינו זמין"))
        val path = "announcements/$id"
        return try {
            fs.collection("announcements").document(id)
                .update(
                    mapOf(
                        "enabled" to enabled,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            handleFirestoreError(t, OperationType.UPDATE, path)
            Result.failure(t)
        }
    }

    suspend fun deleteAnnouncement(id: String): Result<Unit> {
        val fs = firestore ?: return Result.failure(IllegalStateException("Firestore אינו זמין"))
        val path = "announcements/$id"
        return try {
            fs.collection("announcements").document(id).delete().await()
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            handleFirestoreError(t, OperationType.DELETE, path)
            Result.failure(t)
        }
    }

    suspend fun sendAdminAlert(
        title: String,
        body: String,
        targetAll: Boolean,
        selectedUsers: List<UserReportDoc>,
        sendEmail: Boolean
    ): Result<String> {
        val fs = firestore ?: return Result.failure(IllegalStateException("Firestore אינו זמין"))
        val alertId = UUID.randomUUID().toString()
        val targetUids = if (targetAll) emptyList() else selectedUsers.map { it.uid }.filter { it.isNotBlank() }.distinct()
        val path = "alerts/$alertId"
        return try {
            val payload = buildMap<String, Any?> {
                put("title", title.trim().take(140))
                put("body", body.trim().take(1200))
                put("targetAll", targetAll)
                put("targetUids", targetUids.take(500))
                put("sendEmail", sendEmail)
                put("createdAt", FieldValue.serverTimestamp())
            }.filterValues { it != null }.mapValues { it.value!! }
            fs.collection("alerts").document(alertId).set(payload).await()
            val emailNote = if (sendEmail) " (שליחת מייל משרת חיצוני לא מחוברת; ההתראה תוצג באפליקציה)" else ""
            Result.success("ההתראה נשמרה ב-Firestore ותוצג למשתמשים באפליקציה$emailNote")
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            handleFirestoreError(t, OperationType.CREATE, path)
            Result.failure(t)
        }
    }

    suspend fun saveContactLinks(links: List<ContactLinkItem>): Result<Unit> {
        val fs = firestore ?: return Result.failure(IllegalStateException("Firestore אינו זמין"))
        val path = "app_config/contact_links"
        return try {
            val payload = mapOf(
                "links" to links.take(30).map { it.toMap() },
                "updatedAt" to FieldValue.serverTimestamp()
            )
            fs.collection("app_config").document("contact_links").set(payload).await()
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            handleFirestoreError(t, OperationType.WRITE, path)
            Result.failure(t)
        }
    }

    suspend fun publishAppUpdate(
        versionCode: Long,
        versionName: String,
        releaseNotes: String,
        apkUrl: String,
        storagePath: String,
        fileSizeBytes: Long,
        mandatory: Boolean
    ): Result<Unit> {
        val fs = firestore ?: return Result.failure(IllegalStateException("Firestore אינו זמין"))
        val updateId = "v_${versionCode}_${System.currentTimeMillis()}"
        val path = "updates/$updateId"
        return try {
            val payload = buildMap<String, Any?> {
                put("versionCode", versionCode)
                put("versionName", versionName.trim().take(40))
                put("releaseNotes", releaseNotes.trim().take(2000))
                put("apkUrl", apkUrl.trim().take(1000))
                put("storagePath", storagePath.trim().take(400))
                put("fileSizeBytes", fileSizeBytes.coerceAtLeast(0L))
                put("mandatory", mandatory)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }.filterValues { it != null }.mapValues { it.value!! }
            fs.collection("updates").document(updateId).set(payload).await()
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            handleFirestoreError(t, OperationType.CREATE, path)
            Result.failure(t)
        }
    }

    suspend fun deleteAppUpdate(update: AppUpdateDoc): Result<Unit> {
        val fs = firestore ?: return Result.failure(IllegalStateException("Firestore אינו זמין"))
        val path = "updates/${update.id}"
        return try {
            fs.collection("updates").document(update.id).delete().await()
            if (update.storagePath.isNotBlank()) {
                runCatching { storage?.reference?.child(update.storagePath)?.delete()?.await() }
            }
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            handleFirestoreError(t, OperationType.DELETE, path)
            Result.failure(t)
        }
    }

    private fun parseAnnouncement(doc: DocumentSnapshot): AnnouncementDoc {
        val est = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
        return AnnouncementDoc(
            id = doc.id,
            title = doc.getString("title").orEmpty(),
            text = doc.getString("text").orEmpty(),
            imageUrl = doc.getString("imageUrl").orEmpty(),
            link = doc.getString("link").orEmpty(),
            buttonLabel = doc.getString("buttonLabel").orEmpty(),
            buttonLink = doc.getString("buttonLink").orEmpty(),
            enabled = doc.getBoolean("enabled") ?: true,
            showChatBanner = doc.getBoolean("showChatBanner") ?: false,
            showStartupPopup = doc.getBoolean("showStartupPopup") ?: false,
            showFirstLaunchIntro = doc.getBoolean("showFirstLaunchIntro") ?: false,
            showInAbout = doc.getBoolean("showInAbout") ?: false,
            startAtMs = doc.getLong("startAtMs") ?: 0L,
            endAtMs = doc.getLong("endAtMs") ?: 0L,
            targetAll = doc.getBoolean("targetAll") ?: true,
            targetUserIds = (doc.get("targetUserIds") as? List<*>)?.mapNotNull { (it as? Number)?.toLong() } ?: emptyList(),
            createdAt = doc.getTimestamp("createdAt", est),
            updatedAt = doc.getTimestamp("updatedAt", est)
        )
    }

    private fun parseUpdateDoc(doc: DocumentSnapshot): AppUpdateDoc {
        val est = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
        return AppUpdateDoc(
            id = doc.id,
            versionCode = doc.getLong("versionCode") ?: 0L,
            versionName = doc.getString("versionName").orEmpty(),
            releaseNotes = doc.getString("releaseNotes").orEmpty(),
            apkUrl = doc.getString("apkUrl").orEmpty(),
            storagePath = doc.getString("storagePath").orEmpty(),
            fileSizeBytes = doc.getLong("fileSizeBytes") ?: 0L,
            mandatory = doc.getBoolean("mandatory") ?: false,
            createdAt = doc.getTimestamp("createdAt", est),
            updatedAt = doc.getTimestamp("updatedAt", est)
        )
    }

    private fun parseUserDoc(doc: DocumentSnapshot): UserReportDoc {
        val est = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
        return UserReportDoc(
            uid = doc.id,
            telegramUserId = doc.getLong("telegramUserId") ?: 0L,
            displayName = doc.getString("displayName").orEmpty(),
            username = doc.getString("username").orEmpty(),
            appVersion = doc.getString("appVersion").orEmpty(),
            versionCode = doc.getLong("versionCode") ?: 0L,
            pushToken = doc.getString("pushToken").orEmpty(),
            emailForUpdates = doc.getString("emailForUpdates").orEmpty(),
            lastSeen = doc.getTimestamp("lastSeen", est),
            createdAt = doc.getTimestamp("createdAt", est),
            updatedAt = doc.getTimestamp("updatedAt", est)
        )
    }

    private fun parseAlertDoc(doc: DocumentSnapshot): AdminAlertDoc {
        val est = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
        return AdminAlertDoc(
            id = doc.id,
            title = doc.getString("title").orEmpty(),
            body = doc.getString("body").orEmpty(),
            targetAll = doc.getBoolean("targetAll") ?: true,
            targetUids = (doc.get("targetUids") as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
            sendEmail = doc.getBoolean("sendEmail") ?: false,
            createdAt = doc.getTimestamp("createdAt", est)
        )
    }

    companion object {
        private const val TAG = "ZixFirebaseRepo"
    }
}
