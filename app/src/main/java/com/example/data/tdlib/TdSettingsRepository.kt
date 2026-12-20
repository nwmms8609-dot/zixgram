package com.example.data.tdlib

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.drinkless.tdlib.TdApi

class TdSettingsRepository(private val tdRepo: TdLibRepository) {

    // Profile enhancements
    fun setUsername(username: String, onDone: (String?) -> Unit) {
        val clean = username.trim().removePrefix("@")
        tdRepo.sendTd(TdApi.SetUsername(clean)) { res ->
            if (res is TdApi.Ok) tdRepo.loadMe()
            tdRepo.scope.launch(Dispatchers.Main) {
                onDone(if (res is TdApi.Error) tdRepo.formatTdError(res) else null)
            }
        }
    }

    fun setBirthdate(day: Int, month: Int, year: Int, onDone: (String?) -> Unit) {
        val bd = if (day in 1..31 && month in 1..12) {
            TdApi.Birthdate(day, month, year)
        } else null
        tdRepo.sendTd(TdApi.SetBirthdate(bd)) { res ->
            if (res is TdApi.Ok) tdRepo.loadMe()
            tdRepo.scope.launch(Dispatchers.Main) {
                onDone(if (res is TdApi.Error) tdRepo.formatTdError(res) else null)
            }
        }
    }

    fun requestPhoneNumberChangeCode(newPhone: String, onResult: (String?) -> Unit) {
        val settings = TdApi.PhoneNumberAuthenticationSettings(false, false, false, false, false, null, null)
        tdRepo.sendTd(TdApi.SendPhoneNumberCode(newPhone.trim(), settings, TdApi.PhoneNumberCodeTypeChange())) { res ->
            tdRepo.scope.launch(Dispatchers.Main) {
                onResult(if (res is TdApi.Error) tdRepo.formatTdError(res) else null)
            }
        }
    }

    fun verifyPhoneNumberChangeCode(code: String, onDone: (String?) -> Unit) {
        tdRepo.sendTd(TdApi.CheckPhoneNumberCode(code.trim())) { res ->
            if (res is TdApi.Ok) tdRepo.loadMe()
            tdRepo.scope.launch(Dispatchers.Main) {
                onDone(if (res is TdApi.Error) tdRepo.formatTdError(res) else null)
            }
        }
    }

    // Privacy & Security
    private fun toTdPrivacySetting(scope: PrivacyScopeType): TdApi.UserPrivacySetting = when (scope) {
        PrivacyScopeType.PHONE_NUMBER -> TdApi.UserPrivacySettingShowPhoneNumber()
        PrivacyScopeType.LAST_SEEN -> TdApi.UserPrivacySettingShowStatus()
        PrivacyScopeType.PROFILE_PHOTO -> TdApi.UserPrivacySettingShowProfilePhoto()
        PrivacyScopeType.CALLS -> TdApi.UserPrivacySettingAllowCalls()
        PrivacyScopeType.FORWARDS -> TdApi.UserPrivacySettingShowLinkInForwardedMessages()
        PrivacyScopeType.GROUPS -> TdApi.UserPrivacySettingAllowChatInvites()
        PrivacyScopeType.VOICE_MESSAGES -> TdApi.UserPrivacySettingAllowPrivateVoiceAndVideoNoteMessages()
    }

    fun loadAllPrivacyRules(onLoaded: (Map<PrivacyScopeType, PrivacyRuleChoice>) -> Unit) {
        val result = mutableMapOf<PrivacyScopeType, PrivacyRuleChoice>()
        val allScopes = PrivacyScopeType.entries
        var remaining = allScopes.size
        allScopes.forEach { scopeType ->
            tdRepo.sendTd(TdApi.GetUserPrivacySettingRules(toTdPrivacySetting(scopeType))) { obj ->
                val choice = if (obj is TdApi.UserPrivacySettingRules) {
                    val rules = obj.rules.orEmpty()
                    when {
                        rules.any { it is TdApi.UserPrivacySettingRuleAllowAll } -> PrivacyRuleChoice.ALL
                        rules.any { it is TdApi.UserPrivacySettingRuleAllowContacts } -> PrivacyRuleChoice.CONTACTS
                        else -> PrivacyRuleChoice.NOBODY
                    }
                } else PrivacyRuleChoice.CONTACTS
                synchronized(result) {
                    result[scopeType] = choice
                    remaining--
                    if (remaining <= 0) {
                        tdRepo.scope.launch(Dispatchers.Main) { onLoaded(result.toMap()) }
                    }
                }
            }
        }
    }

    fun setPrivacyRule(scopeType: PrivacyScopeType, choice: PrivacyRuleChoice, onDone: (String?) -> Unit) {
        val tdRule: TdApi.UserPrivacySettingRule = when (choice) {
            PrivacyRuleChoice.ALL -> TdApi.UserPrivacySettingRuleAllowAll()
            PrivacyRuleChoice.CONTACTS -> TdApi.UserPrivacySettingRuleAllowContacts()
            PrivacyRuleChoice.NOBODY -> TdApi.UserPrivacySettingRuleRestrictAll()
        }
        tdRepo.sendTd(
            TdApi.SetUserPrivacySettingRules(
                toTdPrivacySetting(scopeType),
                TdApi.UserPrivacySettingRules(arrayOf(tdRule))
            )
        ) { res ->
            tdRepo.scope.launch(Dispatchers.Main) {
                onDone(if (res is TdApi.Error) tdRepo.formatTdError(res) else null)
            }
        }
    }

    fun loadBlockedSenders(onLoaded: (List<BlockedSenderUi>) -> Unit) {
        tdRepo.sendTd(TdApi.GetBlockedMessageSenders(TdApi.BlockListMain(), 0, 50)) { res ->
            if (res !is TdApi.MessageSenders) {
                tdRepo.scope.launch(Dispatchers.Main) { onLoaded(emptyList()) }
                return@sendTd
            }
            val list = res.senders?.map { sender ->
                when (sender) {
                    is TdApi.MessageSenderUser -> {
                        val user = tdRepo.usersMap[sender.userId]
                        val name = if (user != null) {
                            listOf(user.firstName.orEmpty(), user.lastName.orEmpty()).filter { it.isNotBlank() }.joinToString(" ").ifBlank { "משתמש ${sender.userId}" }
                        } else "משתמש ${sender.userId}"
                        BlockedSenderUi(true, sender.userId, name, user?.phoneNumber.orEmpty())
                    }
                    is TdApi.MessageSenderChat -> {
                        val chat = tdRepo.chatsMap[sender.chatId]
                        BlockedSenderUi(false, sender.chatId, chat?.title ?: "צ’אט ${sender.chatId}", "")
                    }
                    else -> BlockedSenderUi(true, 0L, "חסום", "")
                }
            }.orEmpty()
            tdRepo.scope.launch(Dispatchers.Main) { onLoaded(list) }
        }
    }

    fun setSenderBlocked(isUser: Boolean, id: Long, blocked: Boolean, onDone: (String?) -> Unit) {
        val sender: TdApi.MessageSender = if (isUser) TdApi.MessageSenderUser(id) else TdApi.MessageSenderChat(id)
        val blockList = if (blocked) TdApi.BlockListMain() else null
        tdRepo.sendTd(TdApi.SetMessageSenderBlockList(sender, blockList)) { res ->
            tdRepo.scope.launch(Dispatchers.Main) {
                onDone(if (res is TdApi.Error) tdRepo.formatTdError(res) else null)
            }
        }
    }

    fun loadPasswordState(onLoaded: (TwoStepStateUi?, String?) -> Unit) {
        tdRepo.sendTd(TdApi.GetPasswordState()) { res ->
            tdRepo.scope.launch(Dispatchers.Main) {
                when (res) {
                    is TdApi.PasswordState -> onLoaded(
                        TwoStepStateUi(
                            hasPassword = res.hasPassword,
                            passwordHint = res.passwordHint.orEmpty(),
                            hasRecoveryEmail = res.hasRecoveryEmailAddress,
                            pendingResetDate = res.pendingResetDate
                        ),
                        null
                    )
                    is TdApi.Error -> onLoaded(null, tdRepo.formatTdError(res))
                    else -> onLoaded(null, "שגיאה בקריאת מצב סיסמה")
                }
            }
        }
    }

    fun updateTwoStepPassword(
        oldPassword: String,
        newPassword: String,
        newHint: String,
        recoveryEmail: String,
        onDone: (TwoStepStateUi?, String?) -> Unit
    ) {
        val setEmail = recoveryEmail.trim().isNotEmpty()
        tdRepo.sendTd(
            TdApi.SetPassword(
                oldPassword,
                newPassword,
                newHint,
                setEmail,
                recoveryEmail.trim()
            )
        ) { res ->
            tdRepo.scope.launch(Dispatchers.Main) {
                when (res) {
                    is TdApi.PasswordState -> onDone(
                        TwoStepStateUi(
                            hasPassword = res.hasPassword,
                            passwordHint = res.passwordHint.orEmpty(),
                            hasRecoveryEmail = res.hasRecoveryEmailAddress,
                            pendingResetDate = res.pendingResetDate
                        ),
                        null
                    )
                    is TdApi.Error -> onDone(null, tdRepo.formatTdError(res))
                    else -> onDone(null, "עדכון הסיסמה נכשל")
                }
            }
        }
    }

    fun loadAutoDeleteTime(onLoaded: (Int) -> Unit) {
        tdRepo.sendTd(TdApi.GetDefaultMessageAutoDeleteTime()) { res ->
            val sec = (res as? TdApi.MessageAutoDeleteTime)?.time ?: 0
            tdRepo.scope.launch(Dispatchers.Main) { onLoaded(sec) }
        }
    }

    fun setAutoDeleteTime(seconds: Int, onDone: (String?) -> Unit) {
        tdRepo.sendTd(TdApi.SetDefaultMessageAutoDeleteTime(TdApi.MessageAutoDeleteTime(seconds))) { res ->
            tdRepo.scope.launch(Dispatchers.Main) {
                onDone(if (res is TdApi.Error) tdRepo.formatTdError(res) else null)
            }
        }
    }

    // Devices & Sessions
    fun loadActiveSessions(onLoaded: (List<DeviceSessionUi>, Int, String?) -> Unit) {
        tdRepo.sendTd(TdApi.GetActiveSessions()) { res ->
            tdRepo.scope.launch(Dispatchers.Main) {
                when (res) {
                    is TdApi.Sessions -> {
                        val list = res.sessions?.map { s ->
                            DeviceSessionUi(
                                id = s.id,
                                isCurrent = s.isCurrent,
                                applicationName = s.applicationName.orEmpty(),
                                applicationVersion = s.applicationVersion.orEmpty(),
                                deviceModel = s.deviceModel.orEmpty().ifBlank { "מכשיר" },
                                platform = s.platform.orEmpty(),
                                systemVersion = s.systemVersion.orEmpty(),
                                location = s.location.orEmpty(),
                                ipAddress = s.ipAddress.orEmpty(),
                                lastActiveFormatted = if (s.isCurrent) "מחובר עכשיו" else TdMessageFormatter.formatChatTime(s.lastActiveDate),
                                isUnconfirmed = s.isUnconfirmed
                            )
                        }.orEmpty()
                        onLoaded(list, res.inactiveSessionTtlDays, null)
                    }
                    is TdApi.Error -> onLoaded(emptyList(), 0, tdRepo.formatTdError(res))
                    else -> onLoaded(emptyList(), 0, "שגיאה בטעינת מכשירים")
                }
            }
        }
    }

    fun terminateSession(sessionId: Long, onDone: (String?) -> Unit) {
        tdRepo.sendTd(TdApi.TerminateSession(sessionId)) { res ->
            tdRepo.scope.launch(Dispatchers.Main) {
                onDone(if (res is TdApi.Error) tdRepo.formatTdError(res) else null)
            }
        }
    }

    fun terminateAllOtherSessions(onDone: (String?) -> Unit) {
        tdRepo.sendTd(TdApi.TerminateAllOtherSessions()) { res ->
            tdRepo.scope.launch(Dispatchers.Main) {
                onDone(if (res is TdApi.Error) tdRepo.formatTdError(res) else null)
            }
        }
    }

    fun confirmQrLoginLink(link: String, onDone: (String?, String?) -> Unit) {
        val clean = link.trim()
        if (!clean.startsWith("tg://login", ignoreCase = true)) {
            onDone(null, "קוד ה-QR שנסרק אינו קישור התחברות תקין (tg://login?...)")
            return
        }
        tdRepo.sendTd(TdApi.ConfirmQrCodeAuthentication(clean)) { res ->
            tdRepo.scope.launch(Dispatchers.Main) {
                when (res) {
                    is TdApi.Session -> onDone("מכשיר חדש אושר בהצלחה: ${res.deviceModel.orEmpty()}", null)
                    is TdApi.Error -> onDone(null, tdRepo.formatTdError(res))
                    else -> onDone(null, "אישור המכשיר נכשל")
                }
            }
        }
    }

    // Notifications
    private fun toTdNotificationScope(type: NotificationScopeType): TdApi.NotificationSettingsScope = when (type) {
        NotificationScopeType.PRIVATE -> TdApi.NotificationSettingsScopePrivateChats()
        NotificationScopeType.GROUPS -> TdApi.NotificationSettingsScopeGroupChats()
        NotificationScopeType.CHANNELS -> TdApi.NotificationSettingsScopeChannelChats()
    }

    fun loadNotificationSettings(
        onLoaded: (Map<NotificationScopeType, ScopeNotificationUi>, List<ChatNotificationExceptionUi>) -> Unit
    ) {
        val scopesMap = mutableMapOf<NotificationScopeType, ScopeNotificationUi>()
        val exceptions = mutableListOf<ChatNotificationExceptionUi>()
        var remaining = NotificationScopeType.entries.size + 1

        fun maybeFinish() {
            if (remaining <= 0) {
                tdRepo.scope.launch(Dispatchers.Main) {
                    onLoaded(scopesMap.toMap(), exceptions.toList())
                }
            }
        }

        NotificationScopeType.entries.forEach { scopeType ->
            tdRepo.sendTd(TdApi.GetScopeNotificationSettings(toTdNotificationScope(scopeType))) { res ->
                if (res is TdApi.ScopeNotificationSettings) {
                    synchronized(scopesMap) {
                        scopesMap[scopeType] = ScopeNotificationUi(
                            isMuted = res.muteFor > 0,
                            showPreview = res.showPreview,
                            muteStories = res.muteStories,
                            disablePinned = res.disablePinnedMessageNotifications,
                            disableMentions = res.disableMentionNotifications
                        )
                    }
                }
                synchronized(scopesMap) {
                    remaining--
                    maybeFinish()
                }
            }
        }

        tdRepo.sendTd(TdApi.GetChatNotificationSettingsExceptions(null, false)) { res ->
            if (res is TdApi.Chats) {
                res.chatIds?.take(30)?.forEach { cid ->
                    val chat = tdRepo.chatsMap[cid]
                    if (chat != null) {
                        val ns = chat.notificationSettings
                        exceptions.add(
                            ChatNotificationExceptionUi(
                                chatId = cid,
                                title = chat.title.orEmpty().ifBlank { "צ’אט" },
                                isMuted = (ns?.muteFor ?: 0) > 0,
                                showPreview = ns?.showPreview ?: true
                            )
                        )
                    }
                }
            }
            synchronized(scopesMap) {
                remaining--
                maybeFinish()
            }
        }
    }

    fun saveScopeNotificationSettings(
        scopeType: NotificationScopeType,
        ui: ScopeNotificationUi,
        onDone: (String?) -> Unit
    ) {
        val tdSettings = TdApi.ScopeNotificationSettings(
            if (ui.isMuted) Int.MAX_VALUE else 0,
            0L,
            ui.showPreview,
            false,
            ui.muteStories,
            0L,
            true,
            ui.disablePinned,
            ui.disableMentions
        )
        tdRepo.sendTd(TdApi.SetScopeNotificationSettings(toTdNotificationScope(scopeType), tdSettings)) { res ->
            tdRepo.scope.launch(Dispatchers.Main) {
                onDone(if (res is TdApi.Error) tdRepo.formatTdError(res) else null)
            }
        }
    }

    fun resetChatNotificationToDefault(chatId: Long, onDone: (String?) -> Unit) {
        val defaults = TdApi.ChatNotificationSettings(
            true, 0, true, 0L, true, true, true, false, true, 0L, true, true, true, false, true, false
        )
        tdRepo.sendTd(TdApi.SetChatNotificationSettings(chatId, defaults)) { res ->
            tdRepo.scope.launch(Dispatchers.Main) {
                onDone(if (res is TdApi.Error) tdRepo.formatTdError(res) else null)
            }
        }
    }

    // Storage & Network
    fun loadStorageStatistics(onLoaded: (StorageStatsUi?, String?) -> Unit) {
        tdRepo.sendTd(TdApi.GetStorageStatistics(25)) { res ->
            tdRepo.scope.launch(Dispatchers.Main) {
                if (res is TdApi.StorageStatistics) {
                    val catTotals = mutableMapOf<StorageFileCategory, Pair<Long, Int>>()
                    val byChat = res.byChat?.map { bc ->
                        bc.byFileType?.forEach { ft ->
                            val cat = mapFileType(ft.fileType)
                            if (cat != null) {
                                val prev = catTotals[cat] ?: (0L to 0)
                                catTotals[cat] = (prev.first + ft.size) to (prev.second + ft.count)
                            }
                        }
                        ChatStorageUi(
                            chatId = bc.chatId,
                            title = tdRepo.chatsMap[bc.chatId]?.title ?: "צ’אט ${bc.chatId}",
                            sizeBytes = bc.size,
                            count = bc.count
                        )
                    }.orEmpty().sortedByDescending { it.sizeBytes }
                    val byType = catTotals.entries.map { (cat, pair) ->
                        FileTypeStorageUi(cat, pair.first, pair.second)
                    }.sortedByDescending { it.sizeBytes }
                    onLoaded(StorageStatsUi(res.size, res.count, byType, byChat), null)
                } else if (res is TdApi.Error) {
                    onLoaded(null, tdRepo.formatTdError(res))
                } else {
                    onLoaded(null, "לא ניתן לטעון נתוני אחסון")
                }
            }
        }
    }

    private fun mapFileType(ft: TdApi.FileType?): StorageFileCategory? = when (ft) {
        is TdApi.FileTypePhoto -> StorageFileCategory.PHOTO
        is TdApi.FileTypeVideo -> StorageFileCategory.VIDEO
        is TdApi.FileTypeDocument -> StorageFileCategory.DOCUMENT
        is TdApi.FileTypeVoiceNote -> StorageFileCategory.VOICE_NOTE
        is TdApi.FileTypeAudio -> StorageFileCategory.AUDIO
        is TdApi.FileTypeSticker -> StorageFileCategory.STICKER
        is TdApi.FileTypeAnimation -> StorageFileCategory.ANIMATION
        else -> null
    }

    private fun toTdFileType(cat: StorageFileCategory): TdApi.FileType = when (cat) {
        StorageFileCategory.PHOTO -> TdApi.FileTypePhoto()
        StorageFileCategory.VIDEO -> TdApi.FileTypeVideo()
        StorageFileCategory.DOCUMENT -> TdApi.FileTypeDocument()
        StorageFileCategory.VOICE_NOTE -> TdApi.FileTypeVoiceNote()
        StorageFileCategory.AUDIO -> TdApi.FileTypeAudio()
        StorageFileCategory.STICKER -> TdApi.FileTypeSticker()
        StorageFileCategory.ANIMATION -> TdApi.FileTypeAnimation()
    }

    fun clearCache(category: StorageFileCategory?, onDone: (String?) -> Unit) {
        val types = if (category != null) arrayOf(toTdFileType(category)) else arrayOf(
            TdApi.FileTypePhoto(),
            TdApi.FileTypeVideo(),
            TdApi.FileTypeDocument(),
            TdApi.FileTypeAudio(),
            TdApi.FileTypeVoiceNote(),
            TdApi.FileTypeSticker(),
            TdApi.FileTypeAnimation()
        )
        tdRepo.sendTd(TdApi.OptimizeStorage(0L, 0, 0, 0, types, null, null, false, 20)) { res ->
            tdRepo.scope.launch(Dispatchers.Main) {
                onDone(if (res is TdApi.Error) tdRepo.formatTdError(res) else null)
            }
        }
    }

    fun applyCacheSizeLimit(maxBytes: Long, onDone: (String?) -> Unit) {
        tdRepo.sendTd(TdApi.OptimizeStorage(maxBytes, 0, 0, 0, null, null, null, false, 20)) { res ->
            tdRepo.scope.launch(Dispatchers.Main) {
                onDone(if (res is TdApi.Error) tdRepo.formatTdError(res) else null)
            }
        }
    }

    fun loadAutoDownloadPresets(onLoaded: (AutoDownloadAllUi) -> Unit) {
        tdRepo.sendTd(TdApi.GetAutoDownloadSettingsPresets()) { res ->
            val ui = if (res is TdApi.AutoDownloadSettingsPresets) {
                AutoDownloadAllUi(
                    mobile = AutoDownloadRuleUi(
                        isEnabled = res.medium?.isAutoDownloadEnabled ?: true,
                        maxPhotoSizeBytes = res.medium?.maxPhotoFileSize ?: 10_485_760,
                        maxVideoSizeBytes = res.medium?.maxVideoFileSize ?: 10_485_760L,
                        maxOtherSizeBytes = res.medium?.maxOtherFileSize ?: 2_097_152L
                    ),
                    wifi = AutoDownloadRuleUi(
                        isEnabled = res.high?.isAutoDownloadEnabled ?: true,
                        maxPhotoSizeBytes = res.high?.maxPhotoFileSize ?: 10_485_760,
                        maxVideoSizeBytes = res.high?.maxVideoFileSize ?: 15_728_640L,
                        maxOtherSizeBytes = res.high?.maxOtherFileSize ?: 5_242_880L
                    ),
                    roaming = AutoDownloadRuleUi(
                        isEnabled = res.low?.isAutoDownloadEnabled ?: false,
                        maxPhotoSizeBytes = res.low?.maxPhotoFileSize ?: 1_048_576,
                        maxVideoSizeBytes = res.low?.maxVideoFileSize ?: 0L,
                        maxOtherSizeBytes = res.low?.maxOtherFileSize ?: 0L
                    )
                )
            } else AutoDownloadAllUi()
            tdRepo.scope.launch(Dispatchers.Main) { onLoaded(ui) }
        }
    }

    fun saveAutoDownloadRule(networkIndex: Int, rule: AutoDownloadRuleUi, dataSaver: Boolean, onDone: (String?) -> Unit) {
        val netType: TdApi.NetworkType = when (networkIndex) {
            0 -> TdApi.NetworkTypeMobile()
            1 -> TdApi.NetworkTypeWiFi()
            else -> TdApi.NetworkTypeMobileRoaming()
        }
        val settings = TdApi.AutoDownloadSettings(
            rule.isEnabled,
            rule.maxPhotoSizeBytes,
            rule.maxVideoSizeBytes,
            rule.maxOtherSizeBytes,
            50,
            !dataSaver && rule.isEnabled,
            !dataSaver && rule.isEnabled,
            false,
            dataSaver
        )
        tdRepo.sendTd(TdApi.SetAutoDownloadSettings(settings, netType)) { res ->
            tdRepo.scope.launch(Dispatchers.Main) {
                onDone(if (res is TdApi.Error) tdRepo.formatTdError(res) else null)
            }
        }
    }

    fun loadNetworkStatistics(onLoaded: (NetworkUsageUi) -> Unit) {
        tdRepo.sendTd(TdApi.GetNetworkStatistics(false)) { res ->
            val ui = if (res is TdApi.NetworkStatistics) {
                var sent = 0L
                var recv = 0L
                var wifi = 0L
                var mobile = 0L
                res.entries?.forEach { entry ->
                    when (entry) {
                        is TdApi.NetworkStatisticsEntryFile -> {
                            sent += entry.sentBytes
                            recv += entry.receivedBytes
                            if (entry.networkType is TdApi.NetworkTypeWiFi) wifi += entry.sentBytes + entry.receivedBytes
                            else mobile += entry.sentBytes + entry.receivedBytes
                        }
                        is TdApi.NetworkStatisticsEntryCall -> {
                            sent += entry.sentBytes
                            recv += entry.receivedBytes
                            if (entry.networkType is TdApi.NetworkTypeWiFi) wifi += entry.sentBytes + entry.receivedBytes
                            else mobile += entry.sentBytes + entry.receivedBytes
                        }
                    }
                }
                NetworkUsageUi(
                    sinceDateFormatted = TdMessageFormatter.formatDateSeparator(res.sinceDate).second,
                    totalSentBytes = sent,
                    totalReceivedBytes = recv,
                    wifiBytes = wifi,
                    mobileBytes = mobile
                )
            } else NetworkUsageUi()
            tdRepo.scope.launch(Dispatchers.Main) { onLoaded(ui) }
        }
    }

    // Chat Folders
    fun loadFolderDetail(folderId: Int, onLoaded: (FolderDetailUi?) -> Unit) {
        tdRepo.sendTd(TdApi.GetChatFolder(folderId)) { res ->
            val ui = if (res is TdApi.ChatFolder) {
                FolderDetailUi(
                    id = folderId,
                    title = res.name?.text?.text.orEmpty(),
                    includeContacts = res.includeContacts,
                    includeNonContacts = res.includeNonContacts,
                    includeGroups = res.includeGroups,
                    includeChannels = res.includeChannels,
                    includeBots = res.includeBots,
                    excludeMuted = res.excludeMuted,
                    excludeRead = res.excludeRead,
                    excludeArchived = res.excludeArchived,
                    includedChatIds = res.includedChatIds?.toList().orEmpty(),
                    excludedChatIds = res.excludedChatIds?.toList().orEmpty()
                )
            } else null
            tdRepo.scope.launch(Dispatchers.Main) { onLoaded(ui) }
        }
    }

    fun saveFolder(detail: FolderDetailUi, onDone: (String?) -> Unit) {
        // Telegram rejects a folder identical to the main chat list
        // ("Folder must be different from the main chat list"): a new
        // folder saved with only a name has no criteria at all. Give
        // it a real, narrower scope instead of failing.
        val includesEverything = detail.includeContacts && detail.includeNonContacts &&
            detail.includeGroups && detail.includeChannels && detail.includeBots &&
            !detail.excludeMuted && !detail.excludeRead &&
            detail.includedChatIds.isEmpty() && detail.excludedChatIds.isEmpty()
        val hasCriteria = detail.includeContacts || detail.includeNonContacts ||
            detail.includeGroups || detail.includeChannels || detail.includeBots ||
            detail.excludeMuted || detail.excludeRead ||
            detail.includedChatIds.isNotEmpty() || detail.excludedChatIds.isNotEmpty()
        val effective = when {
            includesEverything -> detail.copy(
                includeNonContacts = false,
                includeBots = false
            )
            !hasCriteria -> detail.copy(
                includeContacts = true,
                includeGroups = true,
                includeChannels = true
            )
            else -> detail
        }
        val tdFolder = TdApi.ChatFolder(
            TdApi.ChatFolderName(TdApi.FormattedText(effective.title.trim().take(12), null), true),
            TdApi.ChatFolderIcon(""),
            -1,
            false,
            longArrayOf(),
            effective.includedChatIds.toLongArray(),
            effective.excludedChatIds.toLongArray(),
            effective.excludeMuted,
            effective.excludeRead,
            effective.excludeArchived,
            effective.includeContacts,
            effective.includeNonContacts,
            effective.includeBots,
            effective.includeGroups,
            effective.includeChannels
        )
        val fn: TdApi.Function<*> = if (detail.id <= 0) {
            TdApi.CreateChatFolder(tdFolder)
        } else {
            TdApi.EditChatFolder(detail.id, tdFolder)
        }
        tdRepo.sendTd(fn) { res ->
            tdRepo.scope.launch(Dispatchers.Main) {
                onDone(
                    if (res is TdApi.Error) {
                        if (res.message?.contains("different from the main chat list") == true) {
                            "התיקייה זהה לרשימת הצ’אטים הראשית — בחרו לפחות סוג צ’אט אחד או צ’אטים לכלול"
                        } else {
                            tdRepo.formatTdError(res)
                        }
                    } else null
                )
            }
        }
    }

    fun deleteFolder(folderId: Int, onDone: (String?) -> Unit) {
        tdRepo.sendTd(TdApi.DeleteChatFolder(folderId, longArrayOf())) { res ->
            tdRepo.scope.launch(Dispatchers.Main) {
                onDone(if (res is TdApi.Error) tdRepo.formatTdError(res) else null)
            }
        }
    }

    fun reorderFolders(folderIds: List<Int>, onDone: (String?) -> Unit) {
        tdRepo.sendTd(TdApi.ReorderChatFolders(folderIds.toIntArray(), 0)) { res ->
            tdRepo.scope.launch(Dispatchers.Main) {
                onDone(if (res is TdApi.Error) tdRepo.formatTdError(res) else null)
            }
        }
    }

    // Languages
    fun loadLanguagePacks(onLoaded: (List<LanguagePackUi>) -> Unit) {
        tdRepo.sendTd(TdApi.GetLocalizationTargetInfo(false)) { res ->
            val list = if (res is TdApi.LocalizationTargetInfo) {
                res.languagePacks?.map { p ->
                    LanguagePackUi(
                        id = p.id.orEmpty(),
                        name = p.name.orEmpty(),
                        nativeName = p.nativeName.orEmpty().ifBlank { p.name.orEmpty() },
                        isOfficial = p.isOfficial,
                        isRtl = p.isRtl,
                        isInstalled = p.isInstalled
                    )
                }.orEmpty()
            } else emptyList()
            tdRepo.scope.launch(Dispatchers.Main) { onLoaded(list) }
        }
    }

    fun setLanguagePackId(langId: String, onDone: (String?) -> Unit) {
        tdRepo.sendTd(TdApi.SetOption("language_pack_id", TdApi.OptionValueString(langId))) { res ->
            tdRepo.scope.launch(Dispatchers.Main) {
                onDone(if (res is TdApi.Error) tdRepo.formatTdError(res) else null)
            }
        }
    }
}
