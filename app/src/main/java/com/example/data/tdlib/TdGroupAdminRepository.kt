package com.example.data.tdlib

import com.example.ui.theme.ZixAvatarPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.drinkless.tdlib.TdApi

class TdGroupAdminRepository(private val tdRepo: TdLibRepository) {

    private val _chatInfo = MutableStateFlow<ChatInfoUi?>(null)
    val chatInfo: StateFlow<ChatInfoUi?> = _chatInfo.asStateFlow()

    private val _members = MutableStateFlow<List<ChatMemberUi>>(emptyList())
    val members: StateFlow<List<ChatMemberUi>> = _members.asStateFlow()

    private val _inviteLinks = MutableStateFlow<List<ChatInviteLinkUi>>(emptyList())
    val inviteLinks: StateFlow<List<ChatInviteLinkUi>> = _inviteLinks.asStateFlow()

    private val _revokedInviteLinks = MutableStateFlow<List<ChatInviteLinkUi>>(emptyList())
    val revokedInviteLinks: StateFlow<List<ChatInviteLinkUi>> = _revokedInviteLinks.asStateFlow()

    private val _joinRequests = MutableStateFlow<List<ChatJoinRequestUi>>(emptyList())
    val joinRequests: StateFlow<List<ChatJoinRequestUi>> = _joinRequests.asStateFlow()

    private val _eventLog = MutableStateFlow<List<ChatEventUi>>(emptyList())
    val eventLog: StateFlow<List<ChatEventUi>> = _eventLog.asStateFlow()

    private val _forumTopics = MutableStateFlow<List<ForumTopicUi>>(emptyList())
    val forumTopics: StateFlow<List<ForumTopicUi>> = _forumTopics.asStateFlow()

    private val _suitableDiscussionChats = MutableStateFlow<List<SuitableChatUi>>(emptyList())
    val suitableDiscussionChats: StateFlow<List<SuitableChatUi>> = _suitableDiscussionChats.asStateFlow()

    private val _chatStats = MutableStateFlow<ChatStatsUi?>(null)
    val chatStats: StateFlow<ChatStatsUi?> = _chatStats.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    init {
        // Avatar files often finish downloading AFTER loadChatInfo already
        // published avatarPath=null (only already-cached photos showed).
        // Refresh the open profile/members when a download completes.
        tdRepo.scope.launch {
            tdRepo.fileUpdateFlow.collect { file ->
                if (file.local?.isDownloadingCompleted != true) return@collect
                _chatInfo.value?.let { info ->
                    if (info.avatarPath == null) {
                        val chat = tdRepo.chatsMap[info.chatId]
                        val user = if (info.privateUserId != 0L) tdRepo.usersMap[info.privateUserId] else null
                        val path = tdRepo.resolveFilePath(chat?.photo?.big)
                            ?: tdRepo.resolveFilePath(chat?.photo?.small)
                            ?: user?.let { tdRepo.resolveFilePath(it.profilePhoto?.big) ?: tdRepo.resolveFilePath(it.profilePhoto?.small) }
                        if (path != null) _chatInfo.value = info.copy(avatarPath = path)
                    }
                }
                if (_members.value.any { it.avatarPath == null }) {
                    _members.value = _members.value.map { m ->
                        if (m.avatarPath != null) m else {
                            val u = tdRepo.usersMap[m.userId]
                            val path = u?.let { tdRepo.resolveFilePath(it.profilePhoto?.small) }
                            if (path != null) m.copy(avatarPath = path) else m
                        }
                    }
                }
            }
        }
    }

    private var currentMemberFilter: MemberFilterTab = MemberFilterTab.ALL
    private var currentMemberQuery: String = ""

    fun clearState() {
        _chatInfo.value = null
        _members.value = emptyList()
        _inviteLinks.value = emptyList()
        _revokedInviteLinks.value = emptyList()
        _joinRequests.value = emptyList()
        _eventLog.value = emptyList()
        _forumTopics.value = emptyList()
        _suitableDiscussionChats.value = emptyList()
        _chatStats.value = null
        _isLoading.value = false
    }

    fun loadChatInfo(chatId: Long) {
        _isLoading.value = true
        tdRepo.sendTd(TdApi.GetChat(chatId)) { obj ->
            val chat = obj as? TdApi.Chat
            if (chat == null) {
                _isLoading.value = false
                return@sendTd
            }
            tdRepo.chatsMap[chat.id] = chat
            tdRepo.requestChatAvatarDownload(chat)

            when (val type = chat.type) {
                is TdApi.ChatTypePrivate -> loadPrivateChatInfo(chat, type.userId)
                is TdApi.ChatTypeSecret -> loadPrivateChatInfo(chat, type.userId, isSecret = true)
                is TdApi.ChatTypeBasicGroup -> loadBasicGroupInfo(chat, type.basicGroupId)
                is TdApi.ChatTypeSupergroup -> loadSupergroupInfo(chat, type.supergroupId, type.isChannel)
                else -> _isLoading.value = false
            }
        }
    }

    private fun loadPrivateChatInfo(chat: TdApi.Chat, userId: Long, isSecret: Boolean = false) {
        tdRepo.sendTd(TdApi.GetUser(userId)) { userObj ->
            val user = userObj as? TdApi.User ?: tdRepo.usersMap[userId]
            if (user != null) {
                tdRepo.usersMap[user.id] = user
                tdRepo.requestUserAvatarDownload(user)
            }
            tdRepo.sendTd(TdApi.GetUserFullInfo(userId)) { fullObj ->
                val full = fullObj as? TdApi.UserFullInfo
                val username = user?.usernames?.activeUsernames?.firstOrNull()
                    ?: user?.usernames?.editableUsername.orEmpty()
                val statusText = user?.let { TdMessageFormatter.formatUserStatus(it.status).first }.orEmpty()
                val avatarPath = tdRepo.resolveFilePath(chat.photo?.big)
                    ?: tdRepo.resolveFilePath(chat.photo?.small)
                    ?: user?.let { tdRepo.resolveFilePath(it.profilePhoto?.big) ?: tdRepo.resolveFilePath(it.profilePhoto?.small) }
                val title = chat.title.orEmpty().ifBlank { "צ'אט פרטי" }
                _chatInfo.value = ChatInfoUi(
                    chatId = chat.id,
                    title = title,
                    description = full?.bio?.text.orEmpty(),
                    username = username,
                    avatarPath = avatarPath,
                    initials = TdMessageFormatter.initialsOf(title),
                    colorIndex = TdMessageFormatter.colorIndexFor(chat.id, ZixAvatarPalette.size),
                    kind = if (isSecret) ChatKind.SECRET else ChatKind.PRIVATE,
                    privateUserId = userId,
                    privatePhone = user?.phoneNumber.orEmpty(),
                    privateStatus = statusText,
                    isMuted = (chat.notificationSettings?.muteFor ?: 0) > 0,
                    messageAutoDeleteTime = chat.messageAutoDeleteTime,
                    hasProtectedContent = chat.hasProtectedContent,
                    canDeleteForAll = chat.canBeDeletedForAllUsers
                )
                _isLoading.value = false
            }
        }
    }

    private fun loadBasicGroupInfo(chat: TdApi.Chat, basicGroupId: Long) {
        tdRepo.sendTd(TdApi.GetBasicGroup(basicGroupId)) { bgObj ->
            val bg = bgObj as? TdApi.BasicGroup
            tdRepo.sendTd(TdApi.GetBasicGroupFullInfo(basicGroupId)) { fullObj ->
                val full = fullObj as? TdApi.BasicGroupFullInfo
                val (role, adminRights) = parseStatus(bg?.status)
                val (reactionsMode, selectedEmojis) = parseReactions(chat.availableReactions)
                val title = chat.title.orEmpty().ifBlank { "קבוצה" }
                val info = ChatInfoUi(
                    chatId = chat.id,
                    title = title,
                    description = full?.description.orEmpty(),
                    avatarPath = tdRepo.resolveFilePath(chat.photo?.big) ?: tdRepo.resolveFilePath(chat.photo?.small),
                    initials = TdMessageFormatter.initialsOf(title),
                    colorIndex = TdMessageFormatter.colorIndexFor(chat.id, ZixAvatarPalette.size),
                    kind = ChatKind.BASIC_GROUP,
                    basicGroupId = basicGroupId,
                    memberCount = bg?.memberCount ?: (full?.members?.size ?: 0),
                    isMuted = (chat.notificationSettings?.muteFor ?: 0) > 0,
                    myRole = role,
                    myAdminRights = adminRights,
                    defaultPermissions = ChatPermissionsUi.fromTd(chat.permissions),
                    messageAutoDeleteTime = chat.messageAutoDeleteTime,
                    hasProtectedContent = chat.hasProtectedContent,
                    reactionsMode = reactionsMode,
                    selectedReactionEmojis = selectedEmojis,
                    primaryInviteLink = full?.inviteLink?.inviteLink.orEmpty(),
                    canDeleteForAll = chat.canBeDeletedForAllUsers
                )
                _chatInfo.value = info
                val mappedMembers = full?.members?.mapNotNull { m -> mapMember(m) }.orEmpty()
                _members.value = mappedMembers
                fetchMissingUsersForMembers(mappedMembers) {
                    _members.value = full?.members?.mapNotNull { m -> mapMember(m) }.orEmpty()
                }
                if (info.canInviteUsers) {
                    loadInviteLinks(chat.id)
                }
                _isLoading.value = false
            }
        }
    }

    private fun loadSupergroupInfo(chat: TdApi.Chat, supergroupId: Long, isChannel: Boolean) {
        tdRepo.sendTd(TdApi.GetSupergroup(supergroupId)) { sgObj ->
            val sg = sgObj as? TdApi.Supergroup
            tdRepo.sendTd(TdApi.GetSupergroupFullInfo(supergroupId)) { fullObj ->
                val full = fullObj as? TdApi.SupergroupFullInfo
                val (role, adminRights) = parseStatus(sg?.status)
                val (reactionsMode, selectedEmojis) = parseReactions(chat.availableReactions)
                val username = sg?.usernames?.activeUsernames?.firstOrNull()
                    ?: sg?.usernames?.editableUsername.orEmpty()
                val linkedId = full?.linkedChatId ?: 0L
                val linkedTitle = if (linkedId != 0L) tdRepo.chatsMap[linkedId]?.title.orEmpty() else ""
                val title = chat.title.orEmpty().ifBlank { if (isChannel) "ערוץ" else "קבוצה" }

                val info = ChatInfoUi(
                    chatId = chat.id,
                    title = title,
                    description = full?.description.orEmpty(),
                    username = username,
                    avatarPath = tdRepo.resolveFilePath(chat.photo?.big) ?: tdRepo.resolveFilePath(chat.photo?.small),
                    initials = TdMessageFormatter.initialsOf(title),
                    colorIndex = TdMessageFormatter.colorIndexFor(chat.id, ZixAvatarPalette.size),
                    kind = if (isChannel) ChatKind.CHANNEL else ChatKind.SUPERGROUP,
                    supergroupId = supergroupId,
                    memberCount = full?.memberCount ?: sg?.memberCount ?: 0,
                    adminCount = full?.administratorCount ?: 0,
                    restrictedCount = full?.restrictedCount ?: 0,
                    bannedCount = full?.bannedCount ?: 0,
                    pendingJoinRequestCount = chat.pendingJoinRequests?.totalCount ?: 0,
                    isMuted = (chat.notificationSettings?.muteFor ?: 0) > 0,
                    myRole = role,
                    myAdminRights = adminRights,
                    defaultPermissions = ChatPermissionsUi.fromTd(chat.permissions),
                    isPublic = username.isNotBlank(),
                    slowModeDelaySec = full?.slowModeDelay ?: 0,
                    isAllHistoryAvailable = full?.isAllHistoryAvailable ?: true,
                    messageAutoDeleteTime = chat.messageAutoDeleteTime,
                    hasProtectedContent = chat.hasProtectedContent,
                    reactionsMode = reactionsMode,
                    selectedReactionEmojis = selectedEmojis,
                    isForum = sg?.isForum == true,
                    signMessages = sg?.signMessages == true,
                    showMessageSender = sg?.showMessageSender == true,
                    joinToSendMessages = sg?.joinToSendMessages == true,
                    joinByRequest = sg?.joinByRequest == true,
                    hasHiddenMembers = full?.hasHiddenMembers == true,
                    canHideMembers = full?.canHideMembers == true,
                    canGetMembers = full?.canGetMembers ?: true,
                    canGetStatistics = full?.canGetStatistics ?: false,
                    linkedChatId = linkedId,
                    linkedChatTitle = linkedTitle,
                    primaryInviteLink = full?.inviteLink?.inviteLink.orEmpty(),
                    canDeleteForAll = chat.canBeDeletedForAllUsers
                )
                _chatInfo.value = info
                if (linkedId != 0L && linkedTitle.isBlank()) {
                    tdRepo.sendTd(TdApi.GetChat(linkedId)) { linkedObj ->
                        if (linkedObj is TdApi.Chat) {
                            tdRepo.chatsMap[linkedObj.id] = linkedObj
                            _chatInfo.value = _chatInfo.value?.copy(linkedChatTitle = linkedObj.title.orEmpty())
                        }
                    }
                }
                if (info.canGetMembers) {
                    loadMembers(info, currentMemberFilter, currentMemberQuery)
                }
                if (info.canInviteUsers) {
                    loadInviteLinks(chat.id)
                    loadJoinRequests(chat.id)
                }
                if (info.isForum) {
                    loadForumTopics(chat.id)
                }
                _isLoading.value = false
            }
        }
    }

    fun loadMembers(info: ChatInfoUi, filter: MemberFilterTab, query: String) {
        currentMemberFilter = filter
        currentMemberQuery = query
        if (info.kind == ChatKind.BASIC_GROUP) {
            tdRepo.sendTd(TdApi.GetBasicGroupFullInfo(info.basicGroupId)) { fullObj ->
                val full = fullObj as? TdApi.BasicGroupFullInfo ?: return@sendTd
                val q = query.trim()
                val all = full.members?.mapNotNull { mapMember(it) }.orEmpty()
                val filtered = all.filter { m ->
                    val matchTab = when (filter) {
                        MemberFilterTab.ALL -> true
                        MemberFilterTab.ADMINS -> m.role == MemberRole.CREATOR || m.role == MemberRole.ADMIN
                        MemberFilterTab.RESTRICTED -> m.role == MemberRole.RESTRICTED
                        MemberFilterTab.BANNED -> m.role == MemberRole.BANNED
                    }
                    val matchQuery = q.isBlank() || m.name.contains(q, true) || m.username.contains(q, true)
                    matchTab && matchQuery
                }
                _members.value = filtered
            }
            return
        }

        val sgId = info.supergroupId
        if (sgId <= 0L) return
        val q = query.trim()
        val tdFilter: TdApi.SupergroupMembersFilter = when (filter) {
            MemberFilterTab.ALL -> if (q.isNotBlank()) TdApi.SupergroupMembersFilterSearch(q) else TdApi.SupergroupMembersFilterRecent()
            MemberFilterTab.ADMINS -> TdApi.SupergroupMembersFilterAdministrators()
            MemberFilterTab.RESTRICTED -> TdApi.SupergroupMembersFilterRestricted(q)
            MemberFilterTab.BANNED -> TdApi.SupergroupMembersFilterBanned(q)
        }
        tdRepo.sendTd(TdApi.GetSupergroupMembers(sgId, tdFilter, 0, 100)) { obj ->
            val res = obj as? TdApi.ChatMembers ?: return@sendTd
            val rawMembers = res.members ?: emptyArray()
            val mapped = rawMembers.mapNotNull { mapMember(it) }
                .let { list ->
                    if (filter == MemberFilterTab.ADMINS && q.isNotBlank()) {
                        list.filter { it.name.contains(q, true) || it.username.contains(q, true) }
                    } else list
                }
            _members.value = mapped
            fetchMissingUsersForMembers(mapped) {
                val refreshed = rawMembers.mapNotNull { mapMember(it) }
                    .let { list ->
                        if (filter == MemberFilterTab.ADMINS && q.isNotBlank()) {
                            list.filter { it.name.contains(q, true) || it.username.contains(q, true) }
                        } else list
                    }
                _members.value = refreshed
            }
        }
    }

    private fun fetchMissingUsersForMembers(members: List<ChatMemberUi>, onUpdated: () -> Unit) {
        val missingIds = members.map { it.userId }.filter { it > 0L && !tdRepo.usersMap.containsKey(it) }.distinct()
        if (missingIds.isEmpty()) return
        var remaining = missingIds.size
        missingIds.forEach { uid ->
            tdRepo.sendTd(TdApi.GetUser(uid)) { uObj ->
                if (uObj is TdApi.User) {
                    tdRepo.usersMap[uObj.id] = uObj
                    uObj.profilePhoto?.small?.let { tdRepo.requestFileDownloadIfSmall(it) }
                }
                remaining--
                if (remaining <= 0) {
                    onUpdated()
                }
            }
        }
    }

    private fun mapMember(m: TdApi.ChatMember): ChatMemberUi? {
        val sender = m.memberId as? TdApi.MessageSenderUser ?: return null
        val userId = sender.userId
        val user = tdRepo.usersMap[userId]
        val fullName = if (user != null) {
            listOf(user.firstName.orEmpty(), user.lastName.orEmpty())
                .filter { it.isNotBlank() }
                .joinToString(" ")
                .ifBlank { user.usernames?.editableUsername ?: "משתמש $userId" }
        } else {
            "משתמש $userId"
        }
        val username = user?.usernames?.activeUsernames?.firstOrNull()
            ?: user?.usernames?.editableUsername.orEmpty()
        val (role, rights) = parseStatus(m.status)
        val restrictedPerms = (m.status as? TdApi.ChatMemberStatusRestricted)?.let {
            ChatPermissionsUi.fromTd(it.permissions)
        }
        val untilDate = when (val st = m.status) {
            is TdApi.ChatMemberStatusRestricted -> st.restrictedUntilDate
            is TdApi.ChatMemberStatusBanned -> st.bannedUntilDate
            is TdApi.ChatMemberStatusMember -> st.memberUntilDate
            else -> 0
        }
        val canEdit = when (val st = m.status) {
            is TdApi.ChatMemberStatusAdministrator -> st.canBeEdited
            is TdApi.ChatMemberStatusCreator -> false
            else -> true
        }
        return ChatMemberUi(
            userId = userId,
            name = fullName,
            username = username,
            avatarPath = user?.also { tdRepo.requestUserAvatarDownload(it) }?.let { tdRepo.resolveFilePath(it.profilePhoto?.small) },
            initials = TdMessageFormatter.initialsOf(fullName),
            colorIndex = TdMessageFormatter.colorIndexFor(userId, ZixAvatarPalette.size),
            role = role,
            tag = m.tag.orEmpty(),
            isSelf = userId == tdRepo.myUserId,
            canBeEdited = canEdit,
            adminRights = rights,
            restrictedPermissions = restrictedPerms,
            untilDateSec = untilDate
        )
    }

    private fun parseStatus(status: TdApi.ChatMemberStatus?): Pair<MemberRole, AdminRightsUi?> = when (status) {
        is TdApi.ChatMemberStatusCreator -> MemberRole.CREATOR to AdminRightsUi.allCreator().copy(isAnonymous = status.isAnonymous)
        is TdApi.ChatMemberStatusAdministrator -> MemberRole.ADMIN to AdminRightsUi.fromTd(status.rights)
        is TdApi.ChatMemberStatusRestricted -> if (status.isMember) MemberRole.RESTRICTED to null else MemberRole.LEFT to null
        is TdApi.ChatMemberStatusBanned -> MemberRole.BANNED to null
        is TdApi.ChatMemberStatusLeft -> MemberRole.LEFT to null
        else -> MemberRole.MEMBER to null
    }

    private fun parseReactions(avail: TdApi.ChatAvailableReactions?): Pair<ReactionsMode, List<String>> = when (avail) {
        is TdApi.ChatAvailableReactionsAll -> ReactionsMode.ALL to emptyList()
        is TdApi.ChatAvailableReactionsSome -> {
            val emojis = avail.reactions?.mapNotNull { (it as? TdApi.ReactionTypeEmoji)?.emoji }.orEmpty()
            if (emojis.isEmpty()) ReactionsMode.NONE to emptyList() else ReactionsMode.SOME to emojis
        }
        else -> ReactionsMode.ALL to emptyList()
    }

    // Mutations
    fun setChatTitle(chatId: Long, newTitle: String, onDone: (String?) -> Unit) {
        val clean = newTitle.trim()
        if (clean.isEmpty()) {
            onDone("הכותרת אינה יכולה להיות ריקה")
            return
        }
        tdRepo.sendTd(TdApi.SetChatTitle(chatId, clean)) { res ->
            if (res is TdApi.Ok) loadChatInfo(chatId)
            tdRepo.scope.launch(Dispatchers.Main) {
                onDone(if (res is TdApi.Error) tdRepo.formatTdError(res) else null)
            }
        }
    }

    fun setChatDescription(chatId: Long, desc: String, onDone: (String?) -> Unit) {
        tdRepo.sendTd(TdApi.SetChatDescription(chatId, desc.trim())) { res ->
            if (res is TdApi.Ok) loadChatInfo(chatId)
            tdRepo.scope.launch(Dispatchers.Main) {
                onDone(if (res is TdApi.Error) tdRepo.formatTdError(res) else null)
            }
        }
    }

    fun setChatPhoto(chatId: Long, localPath: String?, onDone: (String?) -> Unit) {
        if (localPath != null) tdRepo.beginPhotoUpload(localPath)
        val inputPhoto = localPath?.let { TdApi.InputChatPhotoStatic(TdApi.InputFileLocal(it)) }
        tdRepo.sendTd(TdApi.SetChatPhoto(chatId, inputPhoto)) { res ->
            val err = if (res is TdApi.Error) tdRepo.formatTdError(res) else null
            if (localPath != null) tdRepo.endPhotoUpload(err)
            if (res is TdApi.Ok) loadChatInfo(chatId)
            tdRepo.scope.launch(Dispatchers.Main) {
                onDone(err)
            }
        }
    }

    fun setSupergroupUsername(chatId: Long, supergroupId: Long, username: String, onDone: (String?) -> Unit) {
        val clean = username.trim().removePrefix("@")
        tdRepo.sendTd(TdApi.SetSupergroupUsername(supergroupId, clean)) { res ->
            if (res is TdApi.Ok) loadChatInfo(chatId)
            tdRepo.scope.launch(Dispatchers.Main) {
                onDone(if (res is TdApi.Error) tdRepo.formatTdError(res) else null)
            }
        }
    }

    fun setChatPermissions(chatId: Long, perms: ChatPermissionsUi, onDone: (String?) -> Unit) {
        tdRepo.sendTd(TdApi.SetChatPermissions(chatId, perms.toTdPermissions())) { res ->
            if (res is TdApi.Ok) loadChatInfo(chatId)
            tdRepo.scope.launch(Dispatchers.Main) {
                onDone(if (res is TdApi.Error) tdRepo.formatTdError(res) else null)
            }
        }
    }

    fun setSlowModeDelay(chatId: Long, seconds: Int, onDone: (String?) -> Unit) {
        tdRepo.sendTd(TdApi.SetChatSlowModeDelay(chatId, seconds)) { res ->
            if (res is TdApi.Ok) loadChatInfo(chatId)
            tdRepo.scope.launch(Dispatchers.Main) {
                onDone(if (res is TdApi.Error) tdRepo.formatTdError(res) else null)
            }
        }
    }

    fun toggleAllHistoryAvailable(chatId: Long, supergroupId: Long, visible: Boolean, onDone: (String?) -> Unit) {
        tdRepo.sendTd(TdApi.ToggleSupergroupIsAllHistoryAvailable(supergroupId, visible)) { res ->
            if (res is TdApi.Ok) loadChatInfo(chatId)
            tdRepo.scope.launch(Dispatchers.Main) {
                onDone(if (res is TdApi.Error) tdRepo.formatTdError(res) else null)
            }
        }
    }

    fun setChatAutoDeleteTime(chatId: Long, seconds: Int, onDone: (String?) -> Unit) {
        tdRepo.sendTd(TdApi.SetChatMessageAutoDeleteTime(chatId, seconds)) { res ->
            if (res is TdApi.Ok) loadChatInfo(chatId)
            tdRepo.scope.launch(Dispatchers.Main) {
                onDone(if (res is TdApi.Error) tdRepo.formatTdError(res) else null)
            }
        }
    }

    fun toggleProtectedContent(chatId: Long, protectedContent: Boolean, onDone: (String?) -> Unit) {
        tdRepo.sendTd(TdApi.ToggleChatHasProtectedContent(chatId, protectedContent)) { res ->
            if (res is TdApi.Ok) loadChatInfo(chatId)
            tdRepo.scope.launch(Dispatchers.Main) {
                onDone(if (res is TdApi.Error) tdRepo.formatTdError(res) else null)
            }
        }
    }

    fun setAvailableReactions(chatId: Long, mode: ReactionsMode, emojis: List<String>, onDone: (String?) -> Unit) {
        val tdAvail: TdApi.ChatAvailableReactions = when (mode) {
            ReactionsMode.ALL -> TdApi.ChatAvailableReactionsAll(8)
            ReactionsMode.SOME -> {
                val arr = emojis.distinct().map { TdApi.ReactionTypeEmoji(it) }.toTypedArray()
                TdApi.ChatAvailableReactionsSome(arr, 8)
            }
            ReactionsMode.NONE -> TdApi.ChatAvailableReactionsSome(emptyArray(), 0)
        }
        tdRepo.sendTd(TdApi.SetChatAvailableReactions(chatId, tdAvail)) { res ->
            if (res is TdApi.Ok) loadChatInfo(chatId)
            tdRepo.scope.launch(Dispatchers.Main) {
                onDone(if (res is TdApi.Error) tdRepo.formatTdError(res) else null)
            }
        }
    }

    fun toggleIsForum(chatId: Long, supergroupId: Long, isForum: Boolean, onDone: (String?) -> Unit) {
        tdRepo.sendTd(TdApi.ToggleSupergroupIsForum(supergroupId, isForum, false)) { res ->
            if (res is TdApi.Ok) loadChatInfo(chatId)
            tdRepo.scope.launch(Dispatchers.Main) {
                onDone(if (res is TdApi.Error) tdRepo.formatTdError(res) else null)
            }
        }
    }

    fun toggleSignMessages(chatId: Long, supergroupId: Long, sign: Boolean, showSender: Boolean, onDone: (String?) -> Unit) {
        tdRepo.sendTd(TdApi.ToggleSupergroupSignMessages(supergroupId, sign, showSender)) { res ->
            if (res is TdApi.Ok) loadChatInfo(chatId)
            tdRepo.scope.launch(Dispatchers.Main) {
                onDone(if (res is TdApi.Error) tdRepo.formatTdError(res) else null)
            }
        }
    }

    fun toggleJoinSettings(chatId: Long, supergroupId: Long, joinToSend: Boolean, joinByRequest: Boolean, onDone: (String?) -> Unit) {
        tdRepo.sendTd(TdApi.ToggleSupergroupJoinToSendMessages(supergroupId, joinToSend)) { res1 ->
            if (res1 is TdApi.Error) {
                tdRepo.scope.launch(Dispatchers.Main) { onDone(tdRepo.formatTdError(res1)) }
                return@sendTd
            }
            tdRepo.sendTd(TdApi.ToggleSupergroupJoinByRequest(supergroupId, joinByRequest, 0L, false)) { res2 ->
                if (res2 is TdApi.Ok) loadChatInfo(chatId)
                tdRepo.scope.launch(Dispatchers.Main) {
                    onDone(if (res2 is TdApi.Error) tdRepo.formatTdError(res2) else null)
                }
            }
        }
    }

    fun toggleHiddenMembers(chatId: Long, supergroupId: Long, hidden: Boolean, onDone: (String?) -> Unit) {
        tdRepo.sendTd(TdApi.ToggleSupergroupHasHiddenMembers(supergroupId, hidden)) { res ->
            if (res is TdApi.Ok) loadChatInfo(chatId)
            tdRepo.scope.launch(Dispatchers.Main) {
                onDone(if (res is TdApi.Error) tdRepo.formatTdError(res) else null)
            }
        }
    }

    fun loadSuitableDiscussionChats() {
        tdRepo.sendTd(TdApi.GetSuitableDiscussionChats()) { obj ->
            if (obj is TdApi.Chats) {
                val ids = obj.chatIds ?: longArrayOf()
                if (ids.isEmpty()) {
                    _suitableDiscussionChats.value = emptyList()
                    return@sendTd
                }
                val collected = mutableListOf<SuitableChatUi>()
                var remaining = ids.size
                ids.forEach { cid ->
                    tdRepo.sendTd(TdApi.GetChat(cid)) { cObj ->
                        if (cObj is TdApi.Chat) {
                            tdRepo.chatsMap[cObj.id] = cObj
                            synchronized(collected) {
                                collected.add(SuitableChatUi(cObj.id, cObj.title.orEmpty(), ""))
                            }
                        }
                        remaining--
                        if (remaining <= 0) {
                            _suitableDiscussionChats.value = collected.toList()
                        }
                    }
                }
            }
        }
    }

    fun setDiscussionGroup(channelChatId: Long, discussionChatId: Long, onDone: (String?) -> Unit) {
        tdRepo.sendTd(TdApi.SetChatDiscussionGroup(channelChatId, discussionChatId)) { res ->
            if (res is TdApi.Ok) loadChatInfo(channelChatId)
            tdRepo.scope.launch(Dispatchers.Main) {
                onDone(if (res is TdApi.Error) tdRepo.formatTdError(res) else null)
            }
        }
    }

    fun upgradeToSupergroup(chatId: Long, onUpgraded: (Long?, String?) -> Unit) {
        tdRepo.sendTd(TdApi.UpgradeBasicGroupChatToSupergroupChat(chatId)) { res ->
            tdRepo.scope.launch(Dispatchers.Main) {
                when (res) {
                    is TdApi.Chat -> {
                        tdRepo.chatsMap[res.id] = res
                        loadChatInfo(res.id)
                        onUpgraded(res.id, null)
                    }
                    is TdApi.Error -> onUpgraded(null, tdRepo.formatTdError(res))
                    else -> onUpgraded(null, "השדרוג לסופר-קבוצה נכשל")
                }
            }
        }
    }

    // Members & Admins
    fun addChatMember(chatId: Long, userId: Long, onDone: (String?) -> Unit) {
        tdRepo.sendTd(TdApi.AddChatMember(chatId, userId, 50)) { res ->
            tdRepo.scope.launch(Dispatchers.Main) {
                when (res) {
                    is TdApi.FailedToAddMembers -> {
                        if (res.failedToAddMembers.isNullOrEmpty()) {
                            loadChatInfo(chatId)
                            onDone(null)
                        } else {
                            onDone("לא ניתן להוסיף את המשתמש (ייתכן שהגדרות הפרטיות שלו מונעות הזמנה)")
                        }
                    }
                    is TdApi.Error -> onDone(tdRepo.formatTdError(res))
                    else -> {
                        loadChatInfo(chatId)
                        onDone(null)
                    }
                }
            }
        }
    }

    fun promoteOrUpdateAdmin(chatId: Long, userId: Long, rights: AdminRightsUi, tag: String, onDone: (String?) -> Unit) {
        val status = TdApi.ChatMemberStatusAdministrator(true, rights.toTdRights())
        tdRepo.sendTd(TdApi.SetChatMemberStatus(chatId, TdApi.MessageSenderUser(userId), status)) { res ->
            if (res is TdApi.Error) {
                tdRepo.scope.launch(Dispatchers.Main) { onDone(tdRepo.formatTdError(res)) }
                return@sendTd
            }
            if (tag.isNotBlank()) {
                tdRepo.sendTd(TdApi.SetChatMemberTag(chatId, userId, tag.trim())) { _ ->
                    loadChatInfo(chatId)
                    tdRepo.scope.launch(Dispatchers.Main) { onDone(null) }
                }
            } else {
                loadChatInfo(chatId)
                tdRepo.scope.launch(Dispatchers.Main) { onDone(null) }
            }
        }
    }

    fun setMemberTag(chatId: Long, userId: Long, tag: String, onDone: (String?) -> Unit) {
        tdRepo.sendTd(TdApi.SetChatMemberTag(chatId, userId, tag.trim())) { res ->
            if (res is TdApi.Ok) loadChatInfo(chatId)
            tdRepo.scope.launch(Dispatchers.Main) {
                onDone(if (res is TdApi.Error) tdRepo.formatTdError(res) else null)
            }
        }
    }

    fun demoteOrUnbanMember(chatId: Long, userId: Long, onDone: (String?) -> Unit) {
        tdRepo.sendTd(TdApi.SetChatMemberStatus(chatId, TdApi.MessageSenderUser(userId), TdApi.ChatMemberStatusMember(0))) { res ->
            if (res is TdApi.Ok) loadChatInfo(chatId)
            tdRepo.scope.launch(Dispatchers.Main) {
                onDone(if (res is TdApi.Error) tdRepo.formatTdError(res) else null)
            }
        }
    }

    fun restrictMember(chatId: Long, userId: Long, perms: ChatPermissionsUi, untilEpochSec: Int, onDone: (String?) -> Unit) {
        val status = TdApi.ChatMemberStatusRestricted(true, untilEpochSec, perms.toTdPermissions())
        tdRepo.sendTd(TdApi.SetChatMemberStatus(chatId, TdApi.MessageSenderUser(userId), status)) { res ->
            if (res is TdApi.Ok) loadChatInfo(chatId)
            tdRepo.scope.launch(Dispatchers.Main) {
                onDone(if (res is TdApi.Error) tdRepo.formatTdError(res) else null)
            }
        }
    }

    fun banMember(chatId: Long, userId: Long, untilEpochSec: Int = 0, onDone: (String?) -> Unit) {
        val status = TdApi.ChatMemberStatusBanned(untilEpochSec)
        tdRepo.sendTd(TdApi.SetChatMemberStatus(chatId, TdApi.MessageSenderUser(userId), status)) { res ->
            if (res is TdApi.Ok) loadChatInfo(chatId)
            tdRepo.scope.launch(Dispatchers.Main) {
                onDone(if (res is TdApi.Error) tdRepo.formatTdError(res) else null)
            }
        }
    }

    fun transferOwnership(chatId: Long, userId: Long, password: String, onDone: (String?) -> Unit) {
        tdRepo.sendTd(TdApi.TransferChatOwnership(chatId, userId, password)) { res ->
            if (res is TdApi.Ok) loadChatInfo(chatId)
            tdRepo.scope.launch(Dispatchers.Main) {
                onDone(if (res is TdApi.Error) tdRepo.formatTdError(res) else null)
            }
        }
    }

    // Invite links & join requests
    fun loadInviteLinks(chatId: Long) {
        val creatorId = tdRepo.myUserId
        tdRepo.sendTd(TdApi.GetChatInviteLinks(chatId, creatorId, false, 0, "", 50)) { obj ->
            if (obj is TdApi.ChatInviteLinks) {
                _inviteLinks.value = obj.inviteLinks?.map(::mapInviteLink).orEmpty()
            }
        }
        tdRepo.sendTd(TdApi.GetChatInviteLinks(chatId, creatorId, true, 0, "", 50)) { obj ->
            if (obj is TdApi.ChatInviteLinks) {
                _revokedInviteLinks.value = obj.inviteLinks?.map(::mapInviteLink).orEmpty()
            }
        }
    }

    private fun mapInviteLink(l: TdApi.ChatInviteLink): ChatInviteLinkUi {
        val creator = tdRepo.usersMap[l.creatorUserId]?.let {
            listOf(it.firstName.orEmpty(), it.lastName.orEmpty()).filter { s -> s.isNotBlank() }.joinToString(" ")
        }.orEmpty()
        return ChatInviteLinkUi(
            inviteLink = l.inviteLink.orEmpty(),
            name = l.name.orEmpty(),
            creatorName = creator,
            expirationDateSec = l.expirationDate,
            memberLimit = l.memberLimit,
            memberCount = l.memberCount,
            pendingJoinRequestCount = l.pendingJoinRequestCount,
            createsJoinRequest = l.createsJoinRequest,
            isPrimary = l.isPrimary,
            isRevoked = l.isRevoked
        )
    }

    fun createInviteLink(
        chatId: Long,
        name: String,
        expirationDateSec: Int,
        memberLimit: Int,
        createsJoinRequest: Boolean,
        onDone: (String?) -> Unit
    ) {
        tdRepo.sendTd(TdApi.CreateChatInviteLink(chatId, name.trim(), expirationDateSec, memberLimit, createsJoinRequest)) { res ->
            if (res is TdApi.ChatInviteLink) loadInviteLinks(chatId)
            tdRepo.scope.launch(Dispatchers.Main) {
                onDone(if (res is TdApi.Error) tdRepo.formatTdError(res) else null)
            }
        }
    }

    fun revokeInviteLink(chatId: Long, inviteLink: String, onDone: (String?) -> Unit) {
        tdRepo.sendTd(TdApi.RevokeChatInviteLink(chatId, inviteLink)) { res ->
            if (res is TdApi.ChatInviteLinks) loadInviteLinks(chatId)
            tdRepo.scope.launch(Dispatchers.Main) {
                onDone(if (res is TdApi.Error) tdRepo.formatTdError(res) else null)
            }
        }
    }

    fun loadJoinRequests(chatId: Long) {
        tdRepo.sendTd(TdApi.GetChatJoinRequests(chatId, "", "", null, 50)) { obj ->
            if (obj is TdApi.ChatJoinRequests) {
                val reqs = obj.requests ?: emptyArray()
                val mapped = reqs.map { r ->
                    val u = tdRepo.usersMap[r.userId]
                    val name = if (u != null) {
                        listOf(u.firstName.orEmpty(), u.lastName.orEmpty()).filter { it.isNotBlank() }.joinToString(" ").ifBlank { "משתמש ${r.userId}" }
                    } else "משתמש ${r.userId}"
                    ChatJoinRequestUi(
                        userId = r.userId,
                        name = name,
                        username = u?.usernames?.activeUsernames?.firstOrNull().orEmpty(),
                        bio = r.bio.orEmpty(),
                        avatarPath = u?.let { tdRepo.resolveFilePath(it.profilePhoto?.small) },
                        initials = TdMessageFormatter.initialsOf(name),
                        colorIndex = TdMessageFormatter.colorIndexFor(r.userId, ZixAvatarPalette.size),
                        dateSec = r.date
                    )
                }
                _joinRequests.value = mapped
            }
        }
    }

    fun processJoinRequest(chatId: Long, userId: Long, approve: Boolean, onDone: (String?) -> Unit) {
        tdRepo.sendTd(TdApi.ProcessChatJoinRequest(chatId, userId, approve)) { res ->
            if (res is TdApi.Ok) {
                loadJoinRequests(chatId)
                loadChatInfo(chatId)
            }
            tdRepo.scope.launch(Dispatchers.Main) {
                onDone(if (res is TdApi.Error) tdRepo.formatTdError(res) else null)
            }
        }
    }

    fun processAllJoinRequests(chatId: Long, approve: Boolean, onDone: (String?) -> Unit) {
        tdRepo.sendTd(TdApi.ProcessChatJoinRequests(chatId, "", approve)) { res ->
            if (res is TdApi.Ok) {
                loadJoinRequests(chatId)
                loadChatInfo(chatId)
            }
            tdRepo.scope.launch(Dispatchers.Main) {
                onDone(if (res is TdApi.Error) tdRepo.formatTdError(res) else null)
            }
        }
    }

    // Event log (Recent actions)
    fun loadEventLog(chatId: Long, query: String, onlyAdminActions: Boolean) {
        val filters = if (onlyAdminActions) {
            TdApi.ChatEventLogFilters(
                false, false, true, false, false, false,
                true, true, true, true, true, true, false, true, false
            )
        } else {
            TdApi.ChatEventLogFilters(
                true, true, true, true, true, true,
                true, true, true, true, true, true, true, true, true
            )
        }
        tdRepo.sendTd(TdApi.GetChatEventLog(chatId, query.trim(), 0L, 50, filters, longArrayOf())) { obj ->
            if (obj is TdApi.ChatEvents) {
                _eventLog.value = obj.events?.map { ev ->
                    val actorName = when (val s = ev.memberId) {
                        is TdApi.MessageSenderUser -> tdRepo.usersMap[s.userId]?.let {
                            listOf(it.firstName.orEmpty(), it.lastName.orEmpty()).filter { p -> p.isNotBlank() }.joinToString(" ")
                        } ?: "משתמש ${s.userId}"
                        is TdApi.MessageSenderChat -> tdRepo.chatsMap[s.chatId]?.title ?: "צ'אט ${s.chatId}"
                        else -> "מערכת"
                    }
                    ChatEventUi(
                        id = ev.id,
                        formattedTime = TdMessageFormatter.formatChatTime(ev.date),
                        actorName = actorName,
                        summary = formatEventAction(ev.action)
                    )
                }.orEmpty()
            }
        }
    }

    private fun formatEventAction(action: TdApi.ChatEventAction?): String = when (action) {
        is TdApi.ChatEventTitleChanged -> "שינה כותרת ל-\"${action.newTitle}\""
        is TdApi.ChatEventDescriptionChanged -> "עדכן תיאור קבוצה/ערוץ"
        is TdApi.ChatEventUsernameChanged -> "שינה שם משתמש ל-@${action.newUsername}"
        is TdApi.ChatEventPermissionsChanged -> "שינה הרשאות חברים"
        is TdApi.ChatEventSlowModeDelayChanged -> "הגדיר מצב איטי: ${action.newSlowModeDelay} שנ'"
        is TdApi.ChatEventMessageAutoDeleteTimeChanged -> "עדכן מחיקה אוטומטית: ${action.newMessageAutoDeleteTime} שנ'"
        is TdApi.ChatEventMessageDeleted -> "מחק הודעה: ${TdMessageFormatter.formatMessagePreview(action.message?.content)}"
        is TdApi.ChatEventMessageEdited -> "ערך הודעה"
        is TdApi.ChatEventMessagePinned -> "נעץ הודעה"
        is TdApi.ChatEventMessageUnpinned -> "ביטל נעיצת הודעה"
        is TdApi.ChatEventMemberJoined -> "הצטרף לקבוצה"
        is TdApi.ChatEventMemberLeft -> "עזב את הקבוצה"
        is TdApi.ChatEventMemberJoinedByInviteLink -> "הצטרף דרך קישור הזמנה"
        is TdApi.ChatEventMemberPromoted -> "שינה הרשאות מנהל למשתמש ${action.userId}"
        is TdApi.ChatEventMemberRestricted -> "שינה הגבלות למשתמש"
        is TdApi.ChatEventInviteLinkEdited -> "ערך קישור הזמנה"
        is TdApi.ChatEventInviteLinkRevoked -> "ביטל קישור הזמנה"
        else -> action?.javaClass?.simpleName?.removePrefix("ChatEvent") ?: "פעולה"
    }

    // Statistics
    fun loadStatistics(chatId: Long, isDark: Boolean, onError: (String) -> Unit) {
        tdRepo.sendTd(TdApi.GetChatStatistics(chatId, isDark)) { obj ->
            when (obj) {
                is TdApi.ChatStatisticsSupergroup -> {
                    val metrics = listOf(
                        "חברים" to "${obj.memberCount.value.toInt()} (${formatPct(obj.memberCount.growthRatePercentage)})",
                        "הודעות" to "${obj.messageCount.value.toInt()} (${formatPct(obj.messageCount.growthRatePercentage)})",
                        "צופים" to "${obj.viewerCount.value.toInt()} (${formatPct(obj.viewerCount.growthRatePercentage)})",
                        "שולחים פעילים" to "${obj.senderCount.value.toInt()} (${formatPct(obj.senderCount.growthRatePercentage)})"
                    )
                    _chatStats.value = ChatStatsUi(
                        periodText = "${TdMessageFormatter.formatDateSeparator(obj.period.startDate).second} – ${TdMessageFormatter.formatDateSeparator(obj.period.endDate).second}",
                        metrics = metrics,
                        note = "שולחים מובילים: ${obj.topSenders?.size ?: 0} • מנהלים פעילים: ${obj.topAdministrators?.size ?: 0}"
                    )
                }
                is TdApi.ChatStatisticsChannel -> {
                    val metrics = listOf(
                        "מנויים" to "${obj.memberCount.value.toInt()} (${formatPct(obj.memberCount.growthRatePercentage)})",
                        "צפיות ממוצעות בפוסט" to "${obj.meanMessageViewCount.value.toInt()} (${formatPct(obj.meanMessageViewCount.growthRatePercentage)})",
                        "שיתופים ממוצעים" to "${obj.meanMessageShareCount.value.toInt()}",
                        "תגובות ממוצעות" to "${obj.meanMessageReactionCount.value.toInt()}",
                        "התראות פעילות" to "${obj.enabledNotificationsPercentage.toInt()}%"
                    )
                    _chatStats.value = ChatStatsUi(
                        periodText = "${TdMessageFormatter.formatDateSeparator(obj.period.startDate).second} – ${TdMessageFormatter.formatDateSeparator(obj.period.endDate).second}",
                        metrics = metrics,
                        note = "אינטראקציות אחרונות: ${obj.recentInteractions?.size ?: 0}"
                    )
                }
                is TdApi.Error -> tdRepo.scope.launch(Dispatchers.Main) { onError(tdRepo.formatTdError(obj)) }
            }
        }
    }

    private fun formatPct(pct: Double): String {
        val sign = if (pct > 0) "+" else ""
        return "$sign${String.format("%.1f", pct)}%"
    }

    // Forum topics
    fun loadForumTopics(chatId: Long) {
        tdRepo.sendTd(TdApi.GetForumTopics(chatId, "", 0, 0L, 0, 50)) { obj ->
            if (obj is TdApi.ForumTopics) {
                _forumTopics.value = obj.topics?.mapNotNull { t ->
                    val info = t.info ?: return@mapNotNull null
                    ForumTopicUi(
                        topicId = info.forumTopicId,
                        name = info.name.orEmpty().ifBlank { "נושא" },
                        isClosed = info.isClosed,
                        isGeneral = info.isGeneral,
                        unreadCount = t.unreadCount,
                        isPinned = t.isPinned
                    )
                }.orEmpty()
            }
        }
    }

    fun createForumTopic(chatId: Long, name: String, onDone: (String?) -> Unit) {
        val clean = name.trim()
        if (clean.isEmpty()) {
            onDone("שם הנושא אינו יכול להיות ריק")
            return
        }
        tdRepo.sendTd(TdApi.CreateForumTopic(chatId, clean, false, TdApi.ForumTopicIcon(0x6FB9F0, 0L))) { res ->
            if (res is TdApi.ForumTopicInfo) loadForumTopics(chatId)
            tdRepo.scope.launch(Dispatchers.Main) {
                onDone(if (res is TdApi.Error) tdRepo.formatTdError(res) else null)
            }
        }
    }

    fun toggleForumTopicClosed(chatId: Long, topicId: Int, closed: Boolean, onDone: (String?) -> Unit) {
        tdRepo.sendTd(TdApi.ToggleForumTopicIsClosed(chatId, topicId, closed)) { res ->
            if (res is TdApi.Ok) loadForumTopics(chatId)
            tdRepo.scope.launch(Dispatchers.Main) {
                onDone(if (res is TdApi.Error) tdRepo.formatTdError(res) else null)
            }
        }
    }

    fun deleteForumTopic(chatId: Long, topicId: Int, onDone: (String?) -> Unit) {
        tdRepo.sendTd(TdApi.DeleteForumTopic(chatId, topicId)) { res ->
            if (res is TdApi.Ok) loadForumTopics(chatId)
            tdRepo.scope.launch(Dispatchers.Main) {
                onDone(if (res is TdApi.Error) tdRepo.formatTdError(res) else null)
            }
        }
    }

    // Leave & Delete
    fun leaveChat(chatId: Long, onDone: (String?) -> Unit) {
        tdRepo.sendTd(TdApi.LeaveChat(chatId)) { res ->
            if (res is TdApi.Ok) tdRepo.chatsMap.remove(chatId)
            tdRepo.scope.launch(Dispatchers.Main) {
                onDone(if (res is TdApi.Error) tdRepo.formatTdError(res) else null)
            }
        }
    }

    fun deleteChat(chatId: Long, onDone: (String?) -> Unit) {
        tdRepo.sendTd(TdApi.DeleteChat(chatId)) { res ->
            if (res is TdApi.Ok) tdRepo.chatsMap.remove(chatId)
            tdRepo.scope.launch(Dispatchers.Main) {
                onDone(if (res is TdApi.Error) tdRepo.formatTdError(res) else null)
            }
        }
    }
}
