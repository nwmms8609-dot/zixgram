package com.example.data.tdlib

import androidx.compose.runtime.Immutable

sealed interface AuthUiState {
    data object Initializing : AuthUiState
    data class WaitMethodChoice(
        val isLoading: Boolean = false,
        val statusMessage: String? = null,
        val errorMessage: String? = null,
        val errorRaw: String? = null
    ) : AuthUiState

    data class WaitQrConfirmation(
        val link: String,
        val generatedAtMillis: Long,
        val isRefreshing: Boolean = false,
        val errorMessage: String? = null,
        val errorRaw: String? = null
    ) : AuthUiState

    data class WaitCode(
        val phoneNumber: String,
        val codeLength: Int,
        val deliveryHint: String,
        val timeoutSec: Int = 0,
        val hasNextType: Boolean = false,
        val nextTypeLabel: String = "",
        val isLoading: Boolean = false,
        val errorMessage: String? = null,
        val errorRaw: String? = null
    ) : AuthUiState

    data class WaitEmailAddress(
        val phoneNumber: String,
        val allowGoogleId: Boolean = false,
        val allowAppleId: Boolean = false,
        val isLoading: Boolean = false,
        val errorMessage: String? = null,
        val errorRaw: String? = null
    ) : AuthUiState

    data class WaitEmailCode(
        val phoneNumber: String,
        val emailPattern: String,
        val codeLength: Int = 6,
        val allowGoogleId: Boolean = false,
        val allowAppleId: Boolean = false,
        val resetWaitPeriodSec: Int = 0,
        val resetInSec: Int = 0,
        val isLoading: Boolean = false,
        val errorMessage: String? = null,
        val errorRaw: String? = null
    ) : AuthUiState

    data class WaitPassword(
        val passwordHint: String,
        val hasRecoveryEmail: Boolean,
        val recoveryEmailPattern: String = "",
        val isLoading: Boolean = false,
        val errorMessage: String? = null,
        val errorRaw: String? = null
    ) : AuthUiState

    data class WaitRegistration(
        val termsText: String = "",
        val minUserAge: Int = 0,
        val isLoading: Boolean = false,
        val errorMessage: String? = null,
        val errorRaw: String? = null
    ) : AuthUiState

    data object Ready : AuthUiState
    data object LoggingOut : AuthUiState
    data class NativeError(
        val message: String,
        val rawError: String? = null
    ) : AuthUiState
}

@Immutable
data class LoginDiagnostics(
    val buildType: String = "",
    val credentialsStatus: String = "בודק...",
    val tdAuthState: String = "לא אותחל",
    val tdConnectionState: String = "לא ידוע",
    val lastQrError: String? = null,
    val lastQrErrorRaw: String? = null,
    val lastPhoneError: String? = null,
    val lastPhoneErrorRaw: String? = null,
    val authLogs: List<String> = emptyList()
)

@Immutable
data class ChatFolderTab(
    val id: Int,
    val title: String
)

@Immutable
data class ChatSummary(
    val id: Long,
    val title: String,
    val lastMessagePreview: String,
    val lastMessageDateSec: Int,
    val formattedTime: String,
    val unreadCount: Int,
    val isMarkedAsUnread: Boolean = false,
    val isMuted: Boolean = false,
    val isArchived: Boolean = false,
    val canDeleteForAll: Boolean = false,
    val lastReadOutboxMessageId: Long = 0L,
    val avatarPath: String?,
    val initials: String,
    val avatarColorIndex: Int,
    val order: Long,
    val isPinned: Boolean,
    val folderIds: List<Int> = emptyList(),
    val isBotOrChannelOrGroup: String = "",
    val isPrivateChat: Boolean = false,
    val isForum: Boolean = false
)

@Immutable
data class PublicChatSearchResultUi(
    val chatId: Long,
    val title: String,
    val username: String = "",
    val description: String = "",
    val memberCount: Int = 0,
    val isChannel: Boolean = false,
    val isMember: Boolean = false,
    val avatarPath: String? = null,
    val initials: String = "ז",
    val avatarColorIndex: Int = 0
)

enum class MediaKind {
    PHOTO,
    VIDEO,
    VOICE,
    VIDEO_NOTE,
    AUDIO,
    DOCUMENT,
    STICKER,
    ANIMATION,
    LOCATION,
    CONTACT
}

@Immutable
data class MediaPreviewUi(
    val kind: MediaKind,
    val fileId: Int = 0,
    val localPath: String? = null,
    val thumbnailPath: String? = null,
    val fileName: String = "",
    val mimeType: String = "",
    val fileSize: Long = 0L,
    val downloadedSize: Long = 0L,
    val isDownloading: Boolean = false,
    val isDownloaded: Boolean = false,
    val isUploading: Boolean = false,
    val uploadedSize: Long = 0L,
    val uploadProgress: Float = 0f,
    val durationSec: Int = 0,
    val waveform: ByteArray? = null,
    val emoji: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val contactName: String = "",
    val contactPhone: String = "",
    val width: Int = 0,
    val height: Int = 0,
    val isSecretOrViewOnce: Boolean = false,
    val selfDestructTimeSec: Int = 0,
    val selfDestructRemainingSec: Double = 0.0
)

@Immutable
data class LinkPreviewUi(
    val url: String,
    val displayUrl: String,
    val siteName: String,
    val title: String,
    val description: String,
    val thumbnailPath: String? = null
)

@Immutable
data class ReactionUi(
    val emoji: String,
    val count: Int,
    val isChosen: Boolean
)

@Immutable
data class PollOptionUi(
    val text: String,
    val voterCount: Int,
    val votePercentage: Int,
    val isChosen: Boolean,
    val isBeingChosen: Boolean = false
)

@Immutable
data class PollUi(
    val id: Long,
    val question: String,
    val options: List<PollOptionUi>,
    val totalVoterCount: Int,
    val isAnonymous: Boolean,
    val allowsMultipleAnswers: Boolean,
    val allowsRevoting: Boolean,
    val isClosed: Boolean
)

@Immutable
data class ChatMessageUi(
    val id: Long,
    val chatId: Long = 0L,
    val senderName: String,
    val senderId: Long,
    val text: String,
    val caption: String = "",
    val formattedTime: String,
    val dateGroupLabel: String = "",
    val dateDayKey: Int = 0,
    val isOutgoing: Boolean,
    val isSending: Boolean,
    val isFailed: Boolean,
    val sendErrorText: String? = null,
    val canRetry: Boolean = false,
    val isRead: Boolean = false,
    val isEdited: Boolean = false,
    val isPinned: Boolean = false,
    val dateSec: Int,
    val replyToMessageId: Long? = null,
    val replySenderName: String? = null,
    val replyPreviewText: String? = null,
    val forwardedFrom: String? = null,
    val linkPreview: LinkPreviewUi? = null,
    val media: MediaPreviewUi? = null,
    val poll: PollUi? = null,
    val reactions: List<ReactionUi> = emptyList(),
    val isExpiredMedia: Boolean = false,
    val expiredMediaLabel: String = "",
    val forumTopicId: Int = 0,
    val commentCount: Int = 0,
    val hasCommentThread: Boolean = false
)

@Immutable
data class ForumTopicListItemUi(
    val topicId: Int,
    val name: String,
    val isGeneral: Boolean = false,
    val isClosed: Boolean = false,
    val isPinned: Boolean = false,
    val unreadCount: Int = 0,
    val lastMessagePreview: String = "",
    val lastMessageSender: String = "",
    val formattedTime: String = "",
    val iconColor: Int = 0x6FB9F0
)

@Immutable
data class ChannelCommentsThreadUi(
    val channelChatId: Long = 0L,
    val channelPostId: Long = 0L,
    val discussionChatId: Long = 0L,
    val messageThreadId: Long = 0L,
    val postTitle: String = "",
    val messages: List<ChatMessageUi> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

@Immutable
data class ActiveChatPresenceUi(
    val chatId: Long = 0L,
    val isPrivateChat: Boolean = false,
    val isOnline: Boolean = false,
    val statusText: String = "",
    val isTyping: Boolean = false,
    val typingLabel: String = ""
)

@Immutable
data class MessageActionCapabilities(
    val messageId: Long,
    val canReply: Boolean = true,
    val canCopy: Boolean = true,
    val canForward: Boolean = true,
    val canEdit: Boolean = false,
    val canPin: Boolean = true,
    val canDeleteForSelf: Boolean = true,
    val canDeleteForAll: Boolean = false,
    val canSaveMedia: Boolean = false,
    val canReport: Boolean = true
)

@Immutable
data class ReportOptionUi(
    val id: ByteArray,
    val text: String
)

@Immutable
data class ReportPromptUi(
    val chatId: Long,
    val messageIds: LongArray,
    val title: String,
    val options: List<ReportOptionUi>
)

@Immutable
data class GlobalSearchMessageUi(
    val chatId: Long,
    val messageId: Long,
    val chatTitle: String,
    val preview: String,
    val formattedTime: String
)

@Immutable
data class ContactUi(
    val userId: Long,
    val fullName: String,
    val phone: String,
    val username: String,
    val statusText: String,
    val isOnline: Boolean,
    val avatarPath: String?,
    val initials: String,
    val avatarColorIndex: Int
)

@Immutable
data class ProfileUi(
    val userId: Long = 0L,
    val firstName: String = "",
    val lastName: String = "",
    val fullName: String = "",
    val username: String = "",
    val phone: String = "",
    val bio: String = "",
    val birthdateText: String = "",
    val birthDay: Int = 0,
    val birthMonth: Int = 0,
    val birthYear: Int = 0,
    val avatarPath: String? = null,
    val initials: String = "ז"
)

@Immutable
data class PhotoUploadUiState(
    val isUploading: Boolean = false,
    val progress: Float = 0f,
    val errorMessage: String? = null
)

@Immutable
data class StickerUi(
    val id: Long,
    val setId: Long,
    val emoji: String,
    val fileId: Int,
    val thumbFileId: Int,
    val localPath: String?,
    val thumbPath: String?
)

@Immutable
data class StickerSetUi(
    val id: Long,
    val title: String,
    val stickers: List<StickerUi>
)

@Immutable
data class SavedGifUi(
    val fileId: Int,
    val thumbFileId: Int,
    val localPath: String?,
    val thumbPath: String?,
    val mimeType: String,
    val width: Int,
    val height: Int,
    val durationSec: Int
)

enum class PendingAttachmentKind {
    PHOTO,
    VIDEO,
    VIDEO_NOTE,
    AUDIO,
    DOCUMENT
}

@Immutable
data class QueuedAttachment(
    val kind: PendingAttachmentKind,
    val localPath: String,
    val displayName: String,
    val mimeType: String,
    val fileSize: Long = 0L,
    val width: Int = 0,
    val height: Int = 0,
    val durationSec: Int = 0
)

