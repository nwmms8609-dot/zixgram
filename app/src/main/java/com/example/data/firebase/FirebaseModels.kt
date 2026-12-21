package com.example.data.firebase

import androidx.annotation.Keep
import androidx.compose.runtime.Immutable
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
@Immutable
data class AnnouncementDoc(
    @DocumentId val id: String = "",
    val title: String = "",
    val text: String = "",
    val imageUrl: String = "",
    val link: String = "",
    val buttonLabel: String = "",
    val buttonLink: String = "",
    val enabled: Boolean = true,
    val showChatBanner: Boolean = false,
    val showStartupPopup: Boolean = false,
    val showFirstLaunchIntro: Boolean = false,
    val showInAbout: Boolean = false,
    val startAtMs: Long = 0L,
    val endAtMs: Long = 0L,
    val targetAll: Boolean = true,
    val targetUserIds: List<Long> = emptyList(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toFirestoreMap(isCreate: Boolean): Map<String, Any> = buildMap<String, Any?> {
        put("title", title.trim().take(160))
        put("text", text.trim().take(2000))
        put("imageUrl", imageUrl.trim().take(1000))
        put("link", link.trim().take(1000))
        put("buttonLabel", buttonLabel.trim().take(80))
        put("buttonLink", buttonLink.trim().take(1000))
        put("enabled", enabled)
        put("showChatBanner", showChatBanner)
        put("showStartupPopup", showStartupPopup)
        put("showFirstLaunchIntro", showFirstLaunchIntro)
        put("showInAbout", showInAbout)
        put("startAtMs", startAtMs)
        put("endAtMs", endAtMs)
        put("targetAll", targetAll)
        put("targetUserIds", targetUserIds.distinct().take(500))
        if (isCreate) {
            put("createdAt", FieldValue.serverTimestamp())
        }
        put("updatedAt", FieldValue.serverTimestamp())
    }.filterValues { it != null }.mapValues { it.value!! }
}

@Keep
@IgnoreExtraProperties
@Immutable
data class ContactLinkItem(
    val id: String = "",
    val label: String = "",
    val url: String = "",
    val enabled: Boolean = true
) {
    fun toMap(): Map<String, Any> = mapOf(
        "id" to id.ifBlank { java.util.UUID.randomUUID().toString() }.take(80),
        "label" to label.trim().take(100),
        "url" to url.trim().take(500),
        "enabled" to enabled
    )
}

@Keep
@IgnoreExtraProperties
@Immutable
data class AppUpdateDoc(
    @DocumentId val id: String = "",
    val versionCode: Long = 0L,
    val versionName: String = "",
    val releaseNotes: String = "",
    val apkUrl: String = "",
    val storagePath: String = "",
    val fileSizeBytes: Long = 0L,
    val mandatory: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
@Immutable
data class UserReportDoc(
    @DocumentId val uid: String = "",
    val telegramUserId: Long = 0L,
    val displayName: String = "",
    val username: String = "",
    val appVersion: String = "",
    val versionCode: Long = 0L,
    val pushToken: String = "",
    val emailForUpdates: String = "",
    val lastSeen: Timestamp? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
@Immutable
data class AdminAlertDoc(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val targetAll: Boolean = true,
    val targetUids: List<String> = emptyList(),
    val sendEmail: Boolean = false,
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
@Immutable
data class ZixAiBotProfile(
    val name: String = "Zix AI",
    val bio: String = "העוזר החכם של 2ixgram — סיכום, תרגום, כתיבה ושאלות.",
    val personality: String = "",
    val buttonLabel: String = "",
    val buttonUrl: String = ""
) {
    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "name" to name.trim().ifBlank { "Zix AI" }.take(60),
        "bio" to bio.trim().take(500),
        "personality" to personality.trim().take(2000),
        "buttonLabel" to buttonLabel.trim().take(60),
        "buttonUrl" to buttonUrl.trim().take(1000),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Immutable
data class FirebaseConnectionStatus(
    val isConnected: Boolean = false,
    val databaseId: String = "",
    val projectId: String = "gen-lang-client-0185136916",
    val detail: String = "טרם נבדק מול השרת",
    val checkedAtMs: Long = 0L
)

object ZixFirebaseRulesHelper {
    const val LOCAL_ADMIN_PHONE_DIGITS = "972555620854"
    const val ADMIN_EMAIL = "nlwy03421@gmail.com"
    const val ONLINE_THRESHOLD_MS = 120_000L

    fun normalizePhoneDigits(phone: String): String {
        val digits = phone.filter { it.isDigit() }
        if (digits.isEmpty()) return ""
        return when {
            digits.startsWith("0") -> "972" + digits.drop(1)
            else -> digits
        }
    }

    fun isLocalAdminPhone(phone: String?): Boolean {
        if (phone.isNullOrBlank()) return false
        return normalizePhoneDigits(phone) == LOCAL_ADMIN_PHONE_DIGITS
    }

    /**
     * Mandatory quick Google connection (4.7): only a real Google
     * account with an email satisfies it. An anonymous Firebase
     * session (used by the silver layer) does not, and neither does
     * no session at all.
     */
    fun isGoogleAccountConnected(email: String?, isAnonymous: Boolean): Boolean =
        !isAnonymous && !email.isNullOrBlank() && email.contains("@")

    fun isUserOnline(lastSeen: Timestamp?, nowMs: Long = System.currentTimeMillis()): Boolean {
        val ts = lastSeen ?: return false
        val diff = nowMs - ts.toDate().time
        return diff in -60_000L..ONLINE_THRESHOLD_MS
    }

    fun isAnnouncementActiveForUser(
        ann: AnnouncementDoc,
        userId: Long,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        if (!ann.enabled) return false
        if (ann.startAtMs > 0L && nowMs < ann.startAtMs) return false
        if (ann.endAtMs > 0L && nowMs > ann.endAtMs) return false
        return ann.targetAll || (userId > 0L && ann.targetUserIds.contains(userId))
    }

    fun selectLatestUpdate(updates: List<AppUpdateDoc>): AppUpdateDoc? {
        return updates.maxWithOrNull(
            compareBy<AppUpdateDoc> { it.versionCode }
                .thenBy { it.updatedAt?.seconds ?: 0L }
                .thenBy { it.createdAt?.seconds ?: 0L }
        )
    }

    /**
     * An update is offered only when its versionCode is strictly
     * higher than the installed build. Equal (already installed the
     * published update) or lower means: no prompt, ever — this is
     * what stops the mandatory-update screen from coming back after
     * the user installs the new version.
     */
    fun isNewerUpdateAvailable(update: AppUpdateDoc?, currentVersionCode: Int): Boolean {
        if (update == null) return false
        return update.versionCode > currentVersionCode.toLong()
    }

    fun isMandatoryUpdateBlocked(update: AppUpdateDoc?, currentVersionCode: Int): Boolean =
        update != null && update.mandatory &&
            isNewerUpdateAvailable(update, currentVersionCode)

    /**
     * True when ANY published mandatory update is newer than the
     * installed build — even if an even newer optional update exists.
     * Checking only the single latest doc let a newer optional release
     * hide an older mandatory one, so the user could dismiss the
     * prompt and stay below the mandatory floor. The blocking screen
     * still offers the latest doc (installing it satisfies the floor).
     */
    fun hasMandatoryUpdateBlocked(
        updates: List<AppUpdateDoc>,
        currentVersionCode: Int
    ): Boolean = updates.any { isMandatoryUpdateBlocked(it, currentVersionCode) }

    /**
     * Optional (non-mandatory) update prompt shown at app start.
     * Before 4.9 such an update was only visible under
     * About -> Check for update, so users never saw it. It is shown
     * when the published versionCode is strictly newer and the user
     * has not already tapped "later" for that exact versionCode;
     * a newer release after that prompts again.
     */
    fun isOptionalUpdatePromptVisible(
        update: AppUpdateDoc?,
        currentVersionCode: Int,
        dismissedVersionCode: Long
    ): Boolean =
        update != null && !update.mandatory &&
            isNewerUpdateAvailable(update, currentVersionCode) &&
            update.versionCode != dismissedVersionCode

    enum class PublishUpdateCheck { OK, INVALID_CODE, OLDER_THAN_INSTALLED, APK_MISMATCH }

    /**
     * Publishing from the admin panel. Equal to the admin's installed
     * build is allowed: the admin is publishing the current release
     * for everyone else — users below it get the (mandatory) prompt,
     * users already on it see nothing (strictly-greater check above),
     * so no loop. Lower than the admin's build is blocked: it would
     * never be offered to current users, Android cannot downgrade,
     * and a stale mandatory doc is exactly what caused the old
     * stuck-update screen. A typed code that differs from the APK
     * that was read stays blocked — that mismatch is what makes the
     * prompt come back after installing.
     */
    fun checkPublishUpdate(
        versionCode: Long,
        installedVersionCode: Int,
        readApkVersionCode: Long?
    ): PublishUpdateCheck = when {
        versionCode <= 0L -> PublishUpdateCheck.INVALID_CODE
        readApkVersionCode != null && readApkVersionCode != versionCode ->
            PublishUpdateCheck.APK_MISMATCH
        versionCode < installedVersionCode.toLong() ->
            PublishUpdateCheck.OLDER_THAN_INSTALLED
        else -> PublishUpdateCheck.OK
    }
}
