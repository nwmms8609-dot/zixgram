package com.example.data.silver

import android.content.Context
import android.provider.Settings
import android.util.Log
import com.example.data.firebase.ZixFirebaseRepository
import com.example.data.firebase.retryFirestoreListener
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import java.security.SecureRandom
import kotlin.random.Random

/**
 * Firestore data layer for the silver version: referral codes, counted
 * referrals, 4-shekel payments and the admin views over them.
 *
 * Collections (field shapes are the shared contract with firestore.rules):
 *  - `silver_users/{telegramUserId}`   one doc per Telegram user
 *  - `silver_codes/{code}`             code -> owner lookup
 *  - `silver_referrals/{referrer}_{friend}`
 *  - `silver_devices/{deviceHash}`     one device claims one friend account
 *  - `silver_payments/{id}`            pending/approved/rejected payments
 *  - `silver_subscribers/{phoneHash}`  approved payer, keyed by the phone
 *    entered at registration/payment so access survives updates,
 *    reinstalls and account switches without paying again
 *  - `app_config/silver_payment`       one phone number for Bit/PayBox
 *
 * Documents are parsed by hand (no `toObject`) so R8 cannot break them,
 * same as [ZixFirebaseRepository]. Failures come back as [Result.failure]
 * with a Hebrew message safe to show; raw exception details are only logged.
 */
class SilverRepository(
    context: Context,
    private val firebaseRepo: ZixFirebaseRepository
) {

    private val appContext = context.applicationContext

    /** Expected, user-facing failure inside a transaction. */
    private class SilverException(message: String) : Exception(message)

    /** Internal control flow: generated code already taken, retry. */
    private class CodeTakenException : Exception()

    /** Internal control flow: user doc appeared while registering. */
    private class UserExistsException : Exception()

    // ---------------------------------------------------------------- actor

    /**
     * Best-effort anonymous sign-in so the rules have an actor. Failure is
     * deliberately ignored: the silver rules also accept shape-validated
     * writes without auth, so a disabled anonymous provider or a slow
     * network must not block registration/referrals. (That also means auth
     * here is *not* proof of who the Telegram user is — the rules only
     * validate document shape and transitions.)
     */
    suspend fun ensureActor() {
        try {
            withTimeoutOrNull(5_000L) { firebaseRepo.ensureAnonymousAuth() }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Log.w(TAG, "ensureActor failed; continuing without auth", t)
        }
    }

    /** Salted SHA-256 of ANDROID_ID, or "" when the id is unavailable. */
    fun deviceHash(): String {
        val androidId = runCatching {
            Settings.Secure.getString(
                appContext.contentResolver,
                Settings.Secure.ANDROID_ID
            )
        }.getOrNull()?.trim().orEmpty()
        if (androidId.isBlank()) return ""
        return SilverLogic.sha256Hex("zix-silver-device-v1:$androidId")
    }

    // ----------------------------------------------------------------- user

    /**
     * Like [fetchUser] but a network/server failure is a [Result.failure],
     * not "user does not exist" — the gate must not lock a payer out
     * (or mark the access decision as final) on a weak connection.
     */
    suspend fun fetchUserResult(tgId: Long): Result<SilverUserDoc?> {
        if (tgId <= 0L) return Result.success(null)
        val fs = firebaseRepo.firestoreOrNull()
            ?: return failure("השרת לא זמין כרגע")
        ensureActor()
        return try {
            val snap = fs.collection(USERS).document(tgId.toString()).get().await()
            Result.success(if (snap.exists()) parseUser(snap) else null)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Log.w(TAG, "fetchUser failed", t)
            Result.failure(t)
        }
    }

    suspend fun fetchUser(tgId: Long): SilverUserDoc? =
        fetchUserResult(tgId).getOrNull()

    /**
     * True when [phoneRaw] belongs to an approved subscriber
     * (`silver_subscribers/{phoneHash}` with a granted access). This is
     * what makes a paid phone recognised after an update, reinstall or
     * Telegram account switch, without entering or paying again.
     * [Result.failure] on network/server error — not "not a subscriber".
     */
    suspend fun isSubscriberPhoneResult(phoneRaw: String): Result<Boolean> {
        val hash = SilverLogic.phoneHash(SilverLogic.normalizePhone(phoneRaw))
        if (hash.isBlank()) return Result.success(false)
        val fs = firebaseRepo.firestoreOrNull()
            ?: return failure("השרת לא זמין כרגע")
        ensureActor()
        return try {
            val snap = fs.collection(SUBSCRIBERS).document(hash).get().await()
            Result.success(
                snap.exists() && SilverLogic.isAccessGranted(
                    SilverAccess.fromWire(snap.getString("access")), 0
                )
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Log.w(TAG, "isSubscriberPhone failed", t)
            Result.failure(t)
        }
    }

    suspend fun isSubscriberPhone(phoneRaw: String): Boolean =
        isSubscriberPhoneResult(phoneRaw).getOrDefault(false)

    fun observeUser(tgId: Long): Flow<SilverUserDoc?> = flow {
        ensureActor()
        emitAll(callbackFlow<SilverUserDoc?> {
            val fs = firebaseRepo.firestoreOrNull()
            if (fs == null || tgId <= 0L) {
                trySend(null)
                awaitClose { }
                return@callbackFlow
            }
            val reg = fs.collection(USERS).document(tgId.toString())
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        Log.w(TAG, "observeUser failed", err)
                        trySend(null)
                        close(err)
                        return@addSnapshotListener
                    }
                    trySend(if (snap != null && snap.exists()) parseUser(snap) else null)
                }
            awaitClose { reg.remove() }
        }.retryFirestoreListener())
    }

    /**
     * Creates the silver user (with a fresh unique referral code), or, when
     * the doc already exists, refreshes only name/phone and keeps the
     * stored access, referral count and code untouched.
     *
     * A blank [phoneRaw] is allowed (no phone stored / existing phone kept);
     * a non-blank invalid number fails.
     */
    suspend fun register(
        tgId: Long,
        displayName: String,
        username: String,
        phoneRaw: String,
        grandfathered: Boolean
    ): Result<SilverUserDoc> {
        if (tgId <= 0L) return failure("משתמש טלגרם לא תקין")
        val fs = firebaseRepo.firestoreOrNull()
            ?: return failure("השרת לא זמין כרגע. נסה שוב בעוד רגע")

        val cleanName = displayName.trim().take(120)
        val cleanUsername = username.trim().removePrefix("@").take(64)
        val normalizedPhone = SilverLogic.normalizePhone(phoneRaw)
        if (phoneRaw.isNotBlank() && normalizedPhone.isBlank()) {
            return failure("מספר הטלפון לא תקין")
        }
        val phoneHash = SilverLogic.phoneHash(normalizedPhone)
        val phoneMasked = SilverLogic.maskPhone(normalizedPhone)

        ensureActor()
        val userRef = fs.collection(USERS).document(tgId.toString())
        return try {
            val existing = userRef.get().await()
            if (existing.exists()) {
                val parsed = parseUser(existing)
                // A phone already registered as a paid subscriber keeps
                // access forever, even if this user doc still says none
                // (e.g. it was created before the payment was approved).
                val current = if (!SilverLogic.isAccessGranted(
                        parsed.access, parsed.referralCount
                    ) && isSubscriberPhone(normalizedPhone)
                ) parsed.copy(access = SilverAccess.PAID) else parsed
                val updates = mutableMapOf<String, Any>(
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanName.isNotBlank()) updates["displayName"] = cleanName
                if (normalizedPhone.isNotBlank()) {
                    updates["phoneHash"] = phoneHash
                    updates["phoneMasked"] = phoneMasked
                }
                userRef.update(updates).await()
                return Result.success(
                    current.copy(
                        displayName = cleanName.ifBlank { current.displayName },
                        phoneMasked = phoneMasked.ifBlank { current.phoneMasked }
                    )
                )
            }

            val access = when {
                grandfathered -> SilverAccess.GRANDFATHERED
                // Phone entered at registration is already a paid
                // subscriber: never ask this number to pay again.
                // (Locally granted; the create rule only allows
                // none/grandfathered on the server doc, and the
                // subscriber check re-grants on every launch.)
                isSubscriberPhone(normalizedPhone) -> SilverAccess.PAID
                else -> SilverAccess.NONE
            }
            repeat(MAX_CODE_ATTEMPTS) {
                val code = SilverLogic.generateCode(
                    Random(SecureRandom().nextLong())
                )
                val codeRef = fs.collection(CODES).document(code)
                val userPayload = mapOf<String, Any>(
                    "telegramUserId" to tgId,
                    "code" to code,
                    "displayName" to cleanName,
                    "username" to cleanUsername,
                    "phoneHash" to phoneHash,
                    "phoneMasked" to phoneMasked,
                    "referralCount" to 0,
                    "access" to if (access == SilverAccess.PAID) {
                        SilverAccess.NONE.wire
                    } else {
                        access.wire
                    },
                    "referredByCode" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                val codePayload = mapOf<String, Any>(
                    "telegramUserId" to tgId,
                    "displayName" to cleanName,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                try {
                    // Transaction so the code claim and the user doc land
                    // together and a code can never be claimed twice.
                    fs.runTransaction { tx ->
                        if (tx.get(codeRef).exists()) throw CodeTakenException()
                        if (tx.get(userRef).exists()) throw UserExistsException()
                        tx.set(userRef, userPayload)
                        tx.set(codeRef, codePayload)
                    }.await()
                    return Result.success(
                        SilverUserDoc(
                            telegramUserId = tgId,
                            code = code,
                            displayName = cleanName,
                            username = cleanUsername,
                            phoneMasked = phoneMasked,
                            referralCount = 0,
                            access = access,
                            referredByCode = ""
                        )
                    )
                } catch (taken: CodeTakenException) {
                    // Fall through and try another code.
                } catch (exists: UserExistsException) {
                    val raced = fetchUser(tgId)
                    if (raced != null) return Result.success(raced)
                    return failure("לא הצלחנו להשלים את הרישום. נסה שוב")
                }
            }
            failure("לא הצלחנו ליצור קוד שיתוף. נסה שוב")
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Log.w(TAG, "register failed", t)
            failure("לא הצלחנו להשלים את הרישום. בדוק חיבור ונסה שוב")
        }
    }

    /** code -> (owner telegram id, owner display name), or null. */
    suspend fun lookupCode(code: String): Pair<Long, String>? {
        val normalized = SilverLogic.normalizeCode(code)
        if (!SilverLogic.isValidCode(normalized)) return null
        val fs = firebaseRepo.firestoreOrNull() ?: return null
        ensureActor()
        return try {
            val snap = fs.collection(CODES).document(normalized).get().await()
            if (!snap.exists()) {
                null
            } else {
                val ownerId = snap.getLong("telegramUserId") ?: 0L
                if (ownerId <= 0L) null
                else ownerId to snap.getString("displayName").orEmpty()
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Log.w(TAG, "lookupCode failed", t)
            null
        }
    }

    // ------------------------------------------------------------- referral

    /**
     * Counts [friendTgId] as a referral of whoever owns [code].
     * On success returns the referrer's display name.
     *
     * One transaction: the referral doc, the device claim and the
     * referrer's counter move together or not at all. A friend can be
     * counted once per referrer, and one device can only ever claim one
     * friend account, which blocks alt-account farming on the same phone.
     */
    suspend fun countReferral(
        code: String,
        friendTgId: Long,
        friendDisplayName: String
    ): Result<String> {
        val normalized = SilverLogic.normalizeCode(code)
        if (!SilverLogic.isValidCode(normalized)) {
            return failure("קוד ההפניה לא תקין")
        }
        if (friendTgId <= 0L) return failure("משתמש טלגרם לא תקין")
        val fs = firebaseRepo.firestoreOrNull()
            ?: return failure("השרת לא זמין כרגע. נסה שוב בעוד רגע")

        ensureActor()
        val cleanFriendName = friendDisplayName.trim().take(120)
        val friendDeviceHash = deviceHash()
        return try {
            val referrerName = fs.runTransaction { tx ->
                // All reads first: Firestore transactions require it.
                val codeSnap = tx.get(fs.collection(CODES).document(normalized))
                if (!codeSnap.exists()) {
                    throw SilverException("קוד ההפניה לא נמצא")
                }
                val referrerId = codeSnap.getLong("telegramUserId") ?: 0L
                val referrerName = codeSnap.getString("displayName").orEmpty()
                if (referrerId <= 0L) throw SilverException("קוד ההפניה לא נמצא")
                if (referrerId == friendTgId) {
                    throw SilverException("אי אפשר להפנות את עצמך")
                }

                val referralRef = fs.collection(REFERRALS)
                    .document("${referrerId}_$friendTgId")
                val referralSnap = tx.get(referralRef)

                val deviceRef = if (friendDeviceHash.isBlank()) null
                else fs.collection(DEVICES).document(friendDeviceHash)
                val deviceSnap = deviceRef?.let { tx.get(it) }
                val deviceClaimedByOther = deviceSnap != null &&
                    deviceSnap.exists() &&
                    (deviceSnap.getLong("telegramUserId") ?: 0L) != friendTgId

                if (!SilverLogic.canCountReferral(
                        referrerId = referrerId,
                        friendId = friendTgId,
                        alreadyCounted = referralSnap.exists(),
                        deviceClaimedByOther = deviceClaimedByOther
                    )
                ) {
                    throw SilverException(
                        when {
                            referralSnap.exists() -> "ההפניה הזאת כבר נספרה"
                            deviceClaimedByOther ->
                                "המכשיר הזה כבר שימש להפניה של משתמש אחר"
                            else -> "אי אפשר לספור את ההפניה הזאת"
                        }
                    )
                }

                val referrerRef = fs.collection(USERS)
                    .document(referrerId.toString())
                val referrerSnap = tx.get(referrerRef)
                val friendRef = fs.collection(USERS)
                    .document(friendTgId.toString())
                val friendSnap = tx.get(friendRef)

                // Writes start here.
                tx.set(
                    referralRef,
                    mapOf<String, Any>(
                        "referrerTelegramUserId" to referrerId,
                        "friendTelegramUserId" to friendTgId,
                        "friendDisplayName" to cleanFriendName,
                        "friendDeviceHash" to friendDeviceHash,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                if (deviceRef != null && deviceSnap != null && !deviceSnap.exists()) {
                    tx.set(
                        deviceRef,
                        mapOf<String, Any>(
                            "telegramUserId" to friendTgId,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                if (referrerSnap.exists()) {
                    val newCount =
                        ((referrerSnap.getLong("referralCount") ?: 0L) + 1L)
                            .toInt()
                    // No updatedAt here: the rules' referral-increment
                    // transition pins every other field, updatedAt included.
                    val updates = mutableMapOf<String, Any>(
                        "referralCount" to newCount
                    )
                    val currentAccess = SilverAccess.fromWire(
                        referrerSnap.getString("access")
                    )
                    if (currentAccess == SilverAccess.NONE &&
                        newCount >= SilverLogic.NEEDED_REFERRALS
                    ) {
                        updates["access"] = SilverAccess.REFERRALS.wire
                    }
                    tx.update(referrerRef, updates)
                }
                if (friendSnap.exists() &&
                    friendSnap.getString("referredByCode").isNullOrBlank()
                ) {
                    tx.update(
                        friendRef,
                        mapOf<String, Any>(
                            "referredByCode" to normalized,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                referrerName
            }.await()
            Result.success(referrerName)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: SilverException) {
            failure(e.message ?: "אי אפשר לספור את ההפניה הזאת")
        } catch (t: Throwable) {
            Log.w(TAG, "countReferral failed", t)
            failure("לא הצלחנו לרשום את ההפניה. בדוק חיבור ונסה שוב")
        }
    }

    // -------------------------------------------------------------- payment

    /**
     * Records "I paid" for admin approval. If a pending payment already
     * exists for this user, succeeds without creating a duplicate.
     */
    suspend fun requestPayment(
        user: SilverUserDoc,
        method: String,
        senderPhoneRaw: String = ""
    ): Result<Unit> {
        val senderPhone = SilverLogic.normalizePhone(senderPhoneRaw)
        if (senderPhone.isBlank()) {
            return failure("רשום את מספר הטלפון שממנו שילמת, כדי שנוכל לבדוק ולאשר")
        }
        if (user.telegramUserId <= 0L) return failure("משתמש טלגרם לא תקין")
        val cleanMethod = when (val m = method.trim().lowercase()) {
            "", "bit" -> "bit"
            "paybox" -> "paybox"
            else -> return failure("אמצעי התשלום לא תקין")
        }
        val fs = firebaseRepo.firestoreOrNull()
            ?: return failure("השרת לא זמין כרגע. נסה שוב בעוד רגע")

        ensureActor()
        return try {
            // Best-effort de-dupe: silver_payments is listable only by the
            // admin in the rules, so for a regular user this query is
            // denied and we simply file the claim (the admin sees any
            // duplicate). When the query is allowed, no duplicate is made.
            val alreadyPending = try {
                !fs.collection(PAYMENTS)
                    .whereEqualTo("telegramUserId", user.telegramUserId)
                    .whereEqualTo("status", "pending")
                    .limit(1)
                    .get()
                    .await()
                    .isEmpty
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                Log.w(TAG, "pending-payment check not allowed; filing anyway", t)
                false
            }
            if (alreadyPending) return Result.success(Unit)

            fs.collection(PAYMENTS).document().set(
                mapOf<String, Any>(
                    "telegramUserId" to user.telegramUserId,
                    "displayName" to user.displayName.trim().take(120),
                    // Full sender number for the admin check. Stored in
                    // phoneMasked so already-published Firestore rules
                    // (exact field set, admin-only read) keep accepting it.
                    "phoneMasked" to senderPhone,
                    "method" to cleanMethod,
                    "amountShekels" to SilverLogic.PRICE_SHEKELS,
                    "status" to "pending",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Log.w(TAG, "requestPayment failed", t)
            failure("לא הצלחנו לרשום את התשלום. בדוק חיבור ונסה שוב")
        }
    }

    fun observePaymentConfig(): Flow<SilverPaymentConfig> = flow {
        ensureActor()
        emitAll(callbackFlow<SilverPaymentConfig> {
            val fs = firebaseRepo.firestoreOrNull()
            if (fs == null) {
                trySend(SilverPaymentConfig())
                awaitClose { }
                return@callbackFlow
            }
            val reg = fs.collection(APP_CONFIG).document(SILVER_PAYMENT_DOC)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        Log.w(TAG, "observePaymentConfig failed", err)
                        trySend(SilverPaymentConfig())
                        close(err)
                        return@addSnapshotListener
                    }
                    trySend(
                        if (snap != null && snap.exists()) parsePaymentConfig(snap)
                        else SilverPaymentConfig()
                    )
                }
            awaitClose { reg.remove() }
        }.retryFirestoreListener())
    }

    // ---------------------------------------------------------------- admin

    fun observePayments(): Flow<List<SilverPaymentDoc>> = flow {
        ensureActor()
        emitAll(callbackFlow<List<SilverPaymentDoc>> {
            val fs = firebaseRepo.firestoreOrNull()
            if (fs == null) {
                trySend(emptyList())
                awaitClose { }
                return@callbackFlow
            }
            val reg = fs.collection(PAYMENTS)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        Log.w(TAG, "observePayments failed", err)
                        trySend(emptyList())
                        close(err)
                        return@addSnapshotListener
                    }
                    val items = snap?.documents
                        ?.map { parsePayment(it) }
                        ?.sortedByDescending { it.createdAtMs }
                        .orEmpty()
                    trySend(items)
                }
            awaitClose { reg.remove() }
        }.retryFirestoreListener())
    }

    fun observeReferrals(): Flow<List<SilverReferralDoc>> = flow {
        ensureActor()
        emitAll(callbackFlow<List<SilverReferralDoc>> {
            val fs = firebaseRepo.firestoreOrNull()
            if (fs == null) {
                trySend(emptyList())
                awaitClose { }
                return@callbackFlow
            }
            val reg = fs.collection(REFERRALS)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        Log.w(TAG, "observeReferrals failed", err)
                        trySend(emptyList())
                        close(err)
                        return@addSnapshotListener
                    }
                    val items = snap?.documents
                        ?.map { parseReferral(it) }
                        ?.sortedByDescending { it.createdAtMs }
                        .orEmpty()
                    trySend(items)
                }
            awaitClose { reg.remove() }
        }.retryFirestoreListener())
    }

    fun observeSilverUsers(): Flow<List<SilverUserDoc>> = flow {
        ensureActor()
        emitAll(callbackFlow<List<SilverUserDoc>> {
            val fs = firebaseRepo.firestoreOrNull()
            if (fs == null) {
                trySend(emptyList())
                awaitClose { }
                return@callbackFlow
            }
            val reg = fs.collection(USERS)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        Log.w(TAG, "observeSilverUsers failed", err)
                        trySend(emptyList())
                        close(err)
                        return@addSnapshotListener
                    }
                    val items = snap?.documents
                        ?.map { parseUser(it) }
                        ?.sortedWith(
                            compareByDescending<SilverUserDoc> { it.referralCount }
                                .thenBy { it.displayName }
                        )
                        .orEmpty()
                    trySend(items)
                }
            awaitClose { reg.remove() }
        }.retryFirestoreListener())
    }

    /**
     * Approves or rejects a payment. Approval also flips the payer's
     * `silver_users` access to "paid" and (re)writes the subscriber
     * records, in the same batch. Idempotent: approving an already
     * approved payment only completes the subscriber records (payments
     * approved before subscriber records existed), and a missing
     * `silver_users` doc does not fail the whole approval — the rules
     * cannot create that doc with paid access, so the subscriber
     * record by phone is what opens the gate in that case.
     */
    suspend fun decidePayment(
        payment: SilverPaymentDoc,
        approve: Boolean
    ): Result<Unit> {
        if (payment.id.isBlank()) return failure("התשלום לא נמצא")
        val fs = firebaseRepo.firestoreOrNull()
            ?: return failure("השרת לא זמין כרגע. נסה שוב בעוד רגע")

        ensureActor()
        return try {
            val paymentRef = fs.collection(PAYMENTS).document(payment.id)
            val snap = paymentRef.get().await()
            if (!snap.exists()) return failure("התשלום לא נמצא")
            val status = snap.getString("status").orEmpty()
            if (!approve && status == "rejected") return Result.success(Unit)
            val tgId = snap.getLong("telegramUserId") ?: payment.telegramUserId

            val batch = fs.batch()
            if (status != if (approve) "approved" else "rejected") {
                batch.update(
                    paymentRef,
                    mapOf<String, Any>(
                        "status" to if (approve) "approved" else "rejected",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            if (approve) {
                if (tgId <= 0L) return failure("התשלום לא משויך למשתמש")
                val userRef = fs.collection(USERS).document(tgId.toString())
                val userSnap = userRef.get().await()
                if (userSnap.exists()) {
                    batch.update(
                        userRef,
                        mapOf<String, Any>(
                            "access" to SilverAccess.PAID.wire,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                // Register the payer as a subscriber keyed by phone
                // hash: the number entered at registration and the
                // number the payment was sent from. From now on this
                // phone is recognised on every entry/update/reinstall
                // and is never asked to pay again.
                val hashes = linkedSetOf<String>()
                userSnap.getString("phoneHash")?.takeIf { it.isNotBlank() }
                    ?.let { hashes.add(it) }
                val senderPhone = SilverLogic.normalizePhone(
                    snap.getString("phone").orEmpty()
                        .ifBlank { snap.getString("phoneMasked").orEmpty() }
                )
                SilverLogic.phoneHash(senderPhone).takeIf { it.isNotBlank() }
                    ?.let { hashes.add(it) }
                if (!userSnap.exists() && hashes.isEmpty()) {
                    return failure(
                        "אין מסמך משתמש ואין מספר טלפון מלא בתשלום — " +
                            "אי אפשר להשלים רשומת מנוי"
                    )
                }
                for (hash in hashes) {
                    val subRef = fs.collection(SUBSCRIBERS).document(hash)
                    val subExists = subRef.get().await().exists()
                    val payload = mutableMapOf<String, Any>(
                        "telegramUserId" to tgId,
                        "phoneHash" to hash,
                        "phoneMasked" to SilverLogic.maskPhone(senderPhone)
                            .ifBlank {
                                userSnap.getString("phoneMasked").orEmpty()
                            },
                        "access" to SilverAccess.PAID.wire,
                        "paymentId" to payment.id,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (!subExists) {
                        payload["createdAt"] = FieldValue.serverTimestamp()
                    }
                    batch.set(subRef, payload, com.google.firebase.firestore.SetOptions.merge())
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Log.w(TAG, "decidePayment failed", t)
            failure("לא הצלחנו לעדכן את התשלום. בדוק חיבור ונסה שוב")
        }
    }

    suspend fun savePaymentConfig(config: SilverPaymentConfig): Result<Unit> {
        if (config.amountShekels <= 0) return failure("סכום התשלום לא תקין")
        val fs = firebaseRepo.firestoreOrNull()
            ?: return failure("השרת לא זמין כרגע. נסה שוב בעוד רגע")

        ensureActor()
        return try {
            fs.collection(APP_CONFIG).document(SILVER_PAYMENT_DOC).set(
                mapOf<String, Any>(
                    "amountShekels" to config.amountShekels,
                    "bitPhone" to config.bitPhone.trim().take(20),
                    "payboxLink" to "", // legacy field, no longer used/shown
                    "note" to config.note.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Log.w(TAG, "savePaymentConfig failed", t)
            failure("לא הצלחנו לשמור את הגדרות התשלום. בדוק חיבור ונסה שוב")
        }
    }

    // -------------------------------------------------------------- parsing

    private fun parseUser(doc: DocumentSnapshot): SilverUserDoc = SilverUserDoc(
        telegramUserId = doc.getLong("telegramUserId")
            ?: doc.id.toLongOrNull() ?: 0L,
        code = doc.getString("code").orEmpty(),
        displayName = doc.getString("displayName").orEmpty(),
        username = doc.getString("username").orEmpty(),
        phoneMasked = doc.getString("phoneMasked").orEmpty(),
        referralCount = (doc.getLong("referralCount") ?: 0L).toInt(),
        access = SilverAccess.fromWire(doc.getString("access")),
        referredByCode = doc.getString("referredByCode").orEmpty()
    )

    private fun parsePayment(doc: DocumentSnapshot): SilverPaymentDoc =
        SilverPaymentDoc(
            id = doc.id,
            telegramUserId = doc.getLong("telegramUserId") ?: 0L,
            displayName = doc.getString("displayName").orEmpty(),
            phoneMasked = doc.getString("phoneMasked").orEmpty(),
            senderPhone = doc.getString("phone").orEmpty()
                .ifBlank { doc.getString("phoneMasked").orEmpty() },
            method = doc.getString("method").orEmpty().ifBlank { "bit" },
            amountShekels = (doc.getLong("amountShekels")
                ?: SilverLogic.PRICE_SHEKELS.toLong()).toInt(),
            status = doc.getString("status").orEmpty().ifBlank { "pending" },
            createdAtMs = timestampMs(doc, "createdAt")
        )

    private fun parseReferral(doc: DocumentSnapshot): SilverReferralDoc =
        SilverReferralDoc(
            id = doc.id,
            referrerTelegramUserId = doc.getLong("referrerTelegramUserId") ?: 0L,
            friendTelegramUserId = doc.getLong("friendTelegramUserId") ?: 0L,
            friendDisplayName = doc.getString("friendDisplayName").orEmpty(),
            createdAtMs = timestampMs(doc, "createdAt")
        )

    private fun parsePaymentConfig(doc: DocumentSnapshot): SilverPaymentConfig =
        SilverPaymentConfig(
            amountShekels = (doc.getLong("amountShekels")
                ?: SilverLogic.PRICE_SHEKELS.toLong()).toInt(),
            bitPhone = doc.getString("bitPhone").orEmpty(),
            payboxLink = doc.getString("payboxLink").orEmpty(),
            note = doc.getString("note").orEmpty()
        )

    private fun timestampMs(doc: DocumentSnapshot, field: String): Long =
        doc.getTimestamp(field, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?.toDate()?.time ?: 0L

    private fun <T> failure(message: String): Result<T> =
        Result.failure(IllegalStateException(message))

    companion object {
        private const val TAG = "SilverRepo"
        private const val MAX_CODE_ATTEMPTS = 5

        private const val USERS = "silver_users"
        private const val CODES = "silver_codes"
        private const val REFERRALS = "silver_referrals"
        private const val DEVICES = "silver_devices"
        private const val PAYMENTS = "silver_payments"
        private const val SUBSCRIBERS = "silver_subscribers"
        private const val APP_CONFIG = "app_config"
        private const val SILVER_PAYMENT_DOC = "silver_payment"
    }
}
