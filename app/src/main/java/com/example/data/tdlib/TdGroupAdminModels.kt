package com.example.data.tdlib

import androidx.compose.runtime.Immutable
import org.drinkless.tdlib.TdApi

enum class ChatKind {
    PRIVATE,
    SECRET,
    BASIC_GROUP,
    SUPERGROUP,
    CHANNEL
}

enum class MemberRole(val label: String) {
    CREATOR("בעלים"),
    ADMIN("מנהל"),
    MEMBER("חבר"),
    RESTRICTED("מוגבל"),
    BANNED("חסום"),
    LEFT("עזב")
}

enum class MemberFilterTab(val label: String) {
    ALL("חברים"),
    ADMINS("מנהלים"),
    RESTRICTED("מוגבלים"),
    BANNED("חסומים")
}

enum class ReactionsMode(val label: String) {
    ALL("כל האימוג'ים"),
    SOME("נבחרים בלבד"),
    NONE("ללא תגובות")
}

@Immutable
data class AdminRightsUi(
    val canManageChat: Boolean = true,
    val canChangeInfo: Boolean = false,
    val canPostMessages: Boolean = false,
    val canEditMessages: Boolean = false,
    val canDeleteMessages: Boolean = true,
    val canInviteUsers: Boolean = true,
    val canRestrictMembers: Boolean = true,
    val canPinMessages: Boolean = true,
    val canManageTopics: Boolean = false,
    val canPromoteMembers: Boolean = false,
    val canManageVideoChats: Boolean = true,
    val canPostStories: Boolean = false,
    val canEditStories: Boolean = false,
    val canDeleteStories: Boolean = false,
    val canManageDirectMessages: Boolean = false,
    val canManageTags: Boolean = false,
    val canSendWelcomeMessages: Boolean = false,
    val isAnonymous: Boolean = false
) {
    fun toTdRights(): TdApi.ChatAdministratorRights = TdApi.ChatAdministratorRights(
        canManageChat,
        canChangeInfo,
        canPostMessages,
        canEditMessages,
        canDeleteMessages,
        canInviteUsers,
        canRestrictMembers,
        canPinMessages,
        canManageTopics,
        canPromoteMembers,
        canManageVideoChats,
        canPostStories,
        canEditStories,
        canDeleteStories,
        canManageDirectMessages,
        canManageTags,
        canSendWelcomeMessages,
        isAnonymous
    )

    companion object {
        fun fromTd(r: TdApi.ChatAdministratorRights?): AdminRightsUi {
            if (r == null) return AdminRightsUi()
            return AdminRightsUi(
                canManageChat = r.canManageChat,
                canChangeInfo = r.canChangeInfo,
                canPostMessages = r.canPostMessages,
                canEditMessages = r.canEditMessages,
                canDeleteMessages = r.canDeleteMessages,
                canInviteUsers = r.canInviteUsers,
                canRestrictMembers = r.canRestrictMembers,
                canPinMessages = r.canPinMessages,
                canManageTopics = r.canManageTopics,
                canPromoteMembers = r.canPromoteMembers,
                canManageVideoChats = r.canManageVideoChats,
                canPostStories = r.canPostStories,
                canEditStories = r.canEditStories,
                canDeleteStories = r.canDeleteStories,
                canManageDirectMessages = r.canManageDirectMessages,
                canManageTags = r.canManageTags,
                canSendWelcomeMessages = r.canSendWelcomeMessages,
                isAnonymous = r.isAnonymous
            )
        }

        fun allCreator(): AdminRightsUi = AdminRightsUi(
            canManageChat = true,
            canChangeInfo = true,
            canPostMessages = true,
            canEditMessages = true,
            canDeleteMessages = true,
            canInviteUsers = true,
            canRestrictMembers = true,
            canPinMessages = true,
            canManageTopics = true,
            canPromoteMembers = true,
            canManageVideoChats = true,
            canPostStories = true,
            canEditStories = true,
            canDeleteStories = true,
            canManageDirectMessages = true,
            canManageTags = true,
            canSendWelcomeMessages = true,
            isAnonymous = false
        )
    }
}

@Immutable
data class ChatPermissionsUi(
    val canSendBasicMessages: Boolean = true,
    val canSendAudios: Boolean = true,
    val canSendDocuments: Boolean = true,
    val canSendPhotos: Boolean = true,
    val canSendVideos: Boolean = true,
    val canSendVideoNotes: Boolean = true,
    val canSendVoiceNotes: Boolean = true,
    val canSendPolls: Boolean = true,
    val canSendOtherMessages: Boolean = true,
    val canAddLinkPreviews: Boolean = true,
    val canReactToMessages: Boolean = true,
    val canEditTag: Boolean = true,
    val canChangeInfo: Boolean = false,
    val canInviteUsers: Boolean = true,
    val canPinMessages: Boolean = false,
    val canCreateTopics: Boolean = false
) {
    fun toTdPermissions(): TdApi.ChatPermissions = TdApi.ChatPermissions(
        canSendBasicMessages,
        canSendAudios,
        canSendDocuments,
        canSendPhotos,
        canSendVideos,
        canSendVideoNotes,
        canSendVoiceNotes,
        canSendPolls,
        canSendOtherMessages,
        canAddLinkPreviews,
        canReactToMessages,
        canEditTag,
        canChangeInfo,
        canInviteUsers,
        canPinMessages,
        canCreateTopics
    )

    companion object {
        fun fromTd(p: TdApi.ChatPermissions?): ChatPermissionsUi {
            if (p == null) return ChatPermissionsUi()
            return ChatPermissionsUi(
                canSendBasicMessages = p.canSendBasicMessages,
                canSendAudios = p.canSendAudios,
                canSendDocuments = p.canSendDocuments,
                canSendPhotos = p.canSendPhotos,
                canSendVideos = p.canSendVideos,
                canSendVideoNotes = p.canSendVideoNotes,
                canSendVoiceNotes = p.canSendVoiceNotes,
                canSendPolls = p.canSendPolls,
                canSendOtherMessages = p.canSendOtherMessages,
                canAddLinkPreviews = p.canAddLinkPreviews,
                canReactToMessages = p.canReactToMessages,
                canEditTag = p.canEditTag,
                canChangeInfo = p.canChangeInfo,
                canInviteUsers = p.canInviteUsers,
                canPinMessages = p.canPinMessages,
                canCreateTopics = p.canCreateTopics
            )
        }

        fun allMuted(): ChatPermissionsUi = ChatPermissionsUi(
            canSendBasicMessages = false,
            canSendAudios = false,
            canSendDocuments = false,
            canSendPhotos = false,
            canSendVideos = false,
            canSendVideoNotes = false,
            canSendVoiceNotes = false,
            canSendPolls = false,
            canSendOtherMessages = false,
            canAddLinkPreviews = false,
            canReactToMessages = false,
            canEditTag = false,
            canChangeInfo = false,
            canInviteUsers = false,
            canPinMessages = false,
            canCreateTopics = false
        )
    }

    val hasAnyComposerPermission: Boolean
        get() = canSendBasicMessages ||
            canSendPhotos ||
            canSendVideos ||
            canSendDocuments ||
            canSendAudios ||
            canSendVoiceNotes ||
            canSendVideoNotes ||
            canSendOtherMessages
}

@Immutable
data class ChatAccessStateUi(
    val chatId: Long = 0L,
    val isPrivateOrSecret: Boolean = true,
    val isChannel: Boolean = false,
    val isSupergroup: Boolean = false,
    val isBasicGroup: Boolean = false,
    val isForum: Boolean = false,
    val isMuted: Boolean = false,
    val memberRole: MemberRole = MemberRole.MEMBER,
    val isMember: Boolean = true,
    val canPostInChannel: Boolean = true,
    val effectivePermissions: ChatPermissionsUi = ChatPermissionsUi(),
    val slowModeDelaySec: Int = 0,
    val slowModeRemainingInitialSec: Int = 0,
    val slowModeMeasuredAtMs: Long = 0L,
    val hasProtectedContent: Boolean = false,
    val linkedChatId: Long = 0L,
    val linkedChatTitle: String = "",
    val memberCount: Int = 0,
    val joinToSendMessages: Boolean = false,
    val joinByRequest: Boolean = false
)

@Immutable
data class ChatMemberUi(
    val userId: Long,
    val name: String,
    val username: String = "",
    val avatarPath: String? = null,
    val initials: String = "ז",
    val colorIndex: Int = 0,
    val role: MemberRole = MemberRole.MEMBER,
    val tag: String = "",
    val isSelf: Boolean = false,
    val canBeEdited: Boolean = false,
    val adminRights: AdminRightsUi? = null,
    val restrictedPermissions: ChatPermissionsUi? = null,
    val untilDateSec: Int = 0
)

@Immutable
data class ChatInviteLinkUi(
    val inviteLink: String,
    val name: String,
    val creatorName: String,
    val expirationDateSec: Int,
    val memberLimit: Int,
    val memberCount: Int,
    val pendingJoinRequestCount: Int,
    val createsJoinRequest: Boolean,
    val isPrimary: Boolean,
    val isRevoked: Boolean
)

@Immutable
data class ChatJoinRequestUi(
    val userId: Long,
    val name: String,
    val username: String,
    val bio: String,
    val avatarPath: String? = null,
    val initials: String = "ז",
    val colorIndex: Int = 0,
    val dateSec: Int = 0
)

@Immutable
data class ChatEventUi(
    val id: Long,
    val formattedTime: String,
    val actorName: String,
    val summary: String
)

@Immutable
data class ChatStatsUi(
    val periodText: String,
    val metrics: List<Pair<String, String>>,
    val note: String = ""
)

@Immutable
data class ForumTopicUi(
    val topicId: Int,
    val name: String,
    val isClosed: Boolean,
    val isGeneral: Boolean,
    val unreadCount: Int,
    val isPinned: Boolean
)

@Immutable
data class SuitableChatUi(
    val chatId: Long,
    val title: String,
    val username: String
)

@Immutable
data class ChatInfoUi(
    val chatId: Long = 0L,
    val title: String = "",
    val description: String = "",
    val username: String = "",
    val avatarPath: String? = null,
    val initials: String = "ז",
    val colorIndex: Int = 0,
    val kind: ChatKind = ChatKind.PRIVATE,
    val privateUserId: Long = 0L,
    val privatePhone: String = "",
    val privateStatus: String = "",
    val supergroupId: Long = 0L,
    val basicGroupId: Long = 0L,
    val memberCount: Int = 0,
    val adminCount: Int = 0,
    val restrictedCount: Int = 0,
    val bannedCount: Int = 0,
    val pendingJoinRequestCount: Int = 0,
    val isMuted: Boolean = false,
    val myRole: MemberRole = MemberRole.MEMBER,
    val myAdminRights: AdminRightsUi? = null,
    val defaultPermissions: ChatPermissionsUi = ChatPermissionsUi(),
    val isPublic: Boolean = false,
    val slowModeDelaySec: Int = 0,
    val isAllHistoryAvailable: Boolean = true,
    val messageAutoDeleteTime: Int = 0,
    val hasProtectedContent: Boolean = false,
    val reactionsMode: ReactionsMode = ReactionsMode.ALL,
    val selectedReactionEmojis: List<String> = emptyList(),
    val isForum: Boolean = false,
    val signMessages: Boolean = false,
    val showMessageSender: Boolean = false,
    val joinToSendMessages: Boolean = false,
    val joinByRequest: Boolean = false,
    val hasHiddenMembers: Boolean = false,
    val canHideMembers: Boolean = false,
    val canGetMembers: Boolean = true,
    val canGetStatistics: Boolean = false,
    val linkedChatId: Long = 0L,
    val linkedChatTitle: String = "",
    val primaryInviteLink: String = "",
    val canDeleteForAll: Boolean = false
) {
    val isCreator: Boolean get() = myRole == MemberRole.CREATOR
    val isAdminOrCreator: Boolean get() = myRole == MemberRole.CREATOR || myRole == MemberRole.ADMIN
    val canChangeInfo: Boolean
        get() = when {
            kind == ChatKind.PRIVATE || kind == ChatKind.SECRET -> false
            isCreator -> true
            myRole == MemberRole.ADMIN -> myAdminRights?.canChangeInfo == true
            else -> defaultPermissions.canChangeInfo
        }
    val canInviteUsers: Boolean
        get() = when {
            kind == ChatKind.PRIVATE || kind == ChatKind.SECRET -> false
            isCreator -> true
            myRole == MemberRole.ADMIN -> myAdminRights?.canInviteUsers == true
            else -> defaultPermissions.canInviteUsers && kind != ChatKind.CHANNEL
        }
    val canRestrictMembers: Boolean
        get() = isCreator || (myRole == MemberRole.ADMIN && myAdminRights?.canRestrictMembers == true)
    val canPromoteMembers: Boolean
        get() = isCreator || (myRole == MemberRole.ADMIN && myAdminRights?.canPromoteMembers == true)
    val canManageTopics: Boolean
        get() = isCreator || (myRole == MemberRole.ADMIN && myAdminRights?.canManageTopics == true)
    val canManageChat: Boolean
        get() = isCreator || (myRole == MemberRole.ADMIN && myAdminRights?.canManageChat == true)
    val canUpgradeToSupergroup: Boolean
        get() = kind == ChatKind.BASIC_GROUP && isCreator
}
