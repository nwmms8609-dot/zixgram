package com.example.data.tdlib

enum class PrivacyScopeType(val label: String) {
    PHONE_NUMBER("מספר טלפון"),
    LAST_SEEN("נראה לאחרונה ומחובר"),
    PROFILE_PHOTO("תמונת פרופיל"),
    CALLS("שיחות"),
    FORWARDS("העברת הודעות (קישור לחשבון)"),
    GROUPS("הוספה לקבוצות וערוצים"),
    VOICE_MESSAGES("הודעות קוליות ווידאו")
}

enum class PrivacyRuleChoice(val label: String) {
    ALL("כולם"),
    CONTACTS("אנשי קשר בלבד"),
    NOBODY("אף אחד")
}

data class BlockedSenderUi(
    val isUser: Boolean,
    val id: Long,
    val title: String,
    val subtitle: String
)

data class TwoStepStateUi(
    val hasPassword: Boolean = false,
    val passwordHint: String = "",
    val hasRecoveryEmail: Boolean = false,
    val pendingResetDate: Int = 0
)

data class DeviceSessionUi(
    val id: Long,
    val isCurrent: Boolean,
    val applicationName: String,
    val applicationVersion: String,
    val deviceModel: String,
    val platform: String,
    val systemVersion: String,
    val location: String,
    val ipAddress: String,
    val lastActiveFormatted: String,
    val isUnconfirmed: Boolean
)

enum class NotificationScopeType(val label: String) {
    PRIVATE("צ’אטים פרטיים"),
    GROUPS("קבוצות"),
    CHANNELS("ערוצים")
}

data class ScopeNotificationUi(
    val isMuted: Boolean = false,
    val showPreview: Boolean = true,
    val muteStories: Boolean = false,
    val disablePinned: Boolean = false,
    val disableMentions: Boolean = false
)

data class ChatNotificationExceptionUi(
    val chatId: Long,
    val title: String,
    val isMuted: Boolean,
    val showPreview: Boolean
)

enum class StorageFileCategory(val label: String) {
    PHOTO("תמונות"),
    VIDEO("סרטונים"),
    DOCUMENT("קבצים ומסמכים"),
    VOICE_NOTE("הודעות קוליות"),
    AUDIO("קבצי שמע"),
    STICKER("מדבקות"),
    ANIMATION("GIF ואנימציות")
}

data class FileTypeStorageUi(
    val category: StorageFileCategory,
    val sizeBytes: Long,
    val count: Int
)

data class ChatStorageUi(
    val chatId: Long,
    val title: String,
    val sizeBytes: Long,
    val count: Int
)

data class StorageStatsUi(
    val totalBytes: Long = 0L,
    val totalCount: Int = 0,
    val byFileType: List<FileTypeStorageUi> = emptyList(),
    val byChat: List<ChatStorageUi> = emptyList()
)

data class AutoDownloadRuleUi(
    val isEnabled: Boolean = true,
    val maxPhotoSizeBytes: Int = 10_485_760,
    val maxVideoSizeBytes: Long = 15_728_640L,
    val maxOtherSizeBytes: Long = 5_242_880L
)

data class AutoDownloadAllUi(
    val mobile: AutoDownloadRuleUi = AutoDownloadRuleUi(),
    val wifi: AutoDownloadRuleUi = AutoDownloadRuleUi(),
    val roaming: AutoDownloadRuleUi = AutoDownloadRuleUi(isEnabled = false)
)

data class NetworkUsageUi(
    val sinceDateFormatted: String = "",
    val totalSentBytes: Long = 0L,
    val totalReceivedBytes: Long = 0L,
    val wifiBytes: Long = 0L,
    val mobileBytes: Long = 0L
)

data class FolderDetailUi(
    val id: Int = 0,
    val title: String = "",
    val includeContacts: Boolean = true,
    val includeNonContacts: Boolean = false,
    val includeGroups: Boolean = true,
    val includeChannels: Boolean = true,
    val includeBots: Boolean = false,
    val excludeMuted: Boolean = false,
    val excludeRead: Boolean = false,
    val excludeArchived: Boolean = true,
    val includedChatIds: List<Long> = emptyList(),
    val excludedChatIds: List<Long> = emptyList()
)

data class LanguagePackUi(
    val id: String,
    val name: String,
    val nativeName: String,
    val isOfficial: Boolean,
    val isRtl: Boolean,
    val isInstalled: Boolean
)
