package com.example.ui

import android.app.Activity
import android.app.Application
import android.content.Context
import android.net.Uri
import android.os.SystemClock
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.AdminAlertDoc
import com.example.data.firebase.AnnouncementDoc
import com.example.data.firebase.AppUpdateDoc
import com.example.data.firebase.ContactLinkItem
import com.example.data.firebase.FirebaseConnectionStatus
import com.example.data.firebase.UserReportDoc
import com.example.data.firebase.ZixAiBotProfile
import com.example.data.firebase.ZixFirebaseRepository
import com.example.data.firebase.ZixFirebaseRulesHelper
import com.example.data.firebase.friendlyFirestoreErrorHebrew
import com.example.data.prefs.ZixBackgroundScope
import com.example.data.prefs.ZixBackgroundType
import com.example.data.prefs.ZixFeatureItem
import com.example.data.prefs.ZixFeaturesCatalog
import com.example.data.prefs.ZixPreferencesRepository
import com.example.data.prefs.ZixPrefsState
import com.example.data.prefs.ZixSendButtonStyle
import com.example.data.tdlib.AuthUiState
import com.example.data.tdlib.AdminRightsUi
import com.example.data.tdlib.CallUiState
import com.example.data.tdlib.ChannelCommentsThreadUi
import com.example.data.tdlib.ChatAccessStateUi
import com.example.data.tdlib.ChatFolderTab
import com.example.data.tdlib.ChatInfoUi
import com.example.data.tdlib.ChatMessageUi
import com.example.data.tdlib.ChatPermissionsUi
import com.example.data.tdlib.ChatSummary
import com.example.data.tdlib.ContactUi
import com.example.data.tdlib.ForumTopicListItemUi
import com.example.data.tdlib.GlobalSearchMessageUi
import com.example.data.tdlib.LoginDiagnostics
import com.example.data.tdlib.MediaPreviewUi
import com.example.data.tdlib.MemberFilterTab
import com.example.data.tdlib.MessageActionCapabilities
import com.example.data.tdlib.PendingAttachmentKind
import com.example.data.tdlib.PhotoUploadUiState
import com.example.data.tdlib.ProfileUi
import com.example.data.tdlib.PublicChatSearchResultUi
import com.example.data.tdlib.QueuedAttachment
import com.example.data.tdlib.ReactionsMode
import com.example.data.tdlib.ReportPromptUi
import com.example.data.tdlib.SavedGifUi
import com.example.data.tdlib.StickerSetUi
import com.example.data.tdlib.StickerUi
import com.example.data.tdlib.AutoDownloadAllUi
import com.example.data.tdlib.AutoDownloadRuleUi
import com.example.data.tdlib.BlockedSenderUi
import com.example.data.tdlib.ChatNotificationExceptionUi
import com.example.data.tdlib.DeviceSessionUi
import com.example.data.tdlib.FolderDetailUi
import com.example.data.tdlib.LanguagePackUi
import com.example.data.tdlib.NetworkUsageUi
import com.example.data.tdlib.NotificationScopeType
import com.example.data.tdlib.PrivacyRuleChoice
import com.example.data.tdlib.PrivacyScopeType
import com.example.data.tdlib.ScopeNotificationUi
import com.example.data.tdlib.StorageFileCategory
import com.example.data.tdlib.StorageStatsUi
import com.example.data.tdlib.TdGroupAdminRepository
import com.example.data.tdlib.TdLibRepository
import com.example.data.tdlib.TdMediaRepository
import com.example.data.tdlib.TdSettingsRepository
import com.example.data.tdlib.TwoStepStateUi
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import com.example.media.AudioPlaybackManager
import com.example.media.AudioPlaybackUiState
import com.example.security.AppLockManager
import com.example.media.RecordedVoiceResult
import com.example.media.TdLibStreamingDataSource
import com.example.data.translate.DefaultTranslationBackend
import com.example.data.translate.MessageTranslationUiState
import com.example.data.translate.ZixTranslationManager
import com.example.ui.theme.ThemeMode
import com.example.updates.ApkUpdateInstaller
import com.example.updates.UpdateDownloadState
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import com.example.data.ai.ZixAiEngine
import com.example.data.downloads.ManagedDownload
import com.example.data.silver.SilverAccess
import com.example.data.silver.SilverLogic
import com.example.data.silver.SilverPaymentConfig
import com.example.data.silver.SilverPaymentDoc
import com.example.data.silver.SilverReferralDoc
import com.example.data.silver.SilverRepository
import com.example.data.silver.SilverUiState
import com.example.data.silver.SilverUserDoc
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

enum class ZixTab {
    PROFILE,
    SETTINGS,
    CONTACTS,
    CHATS
}

enum class SettingsSection {
    ACCOUNT,
    CHAT_APPEARANCE,
    ZIX_DESIGN,
    PRIVACY,
    DEVICES,
    NOTIFICATIONS,
    STORAGE,
    FOLDERS,
    LANGUAGE,
    STICKERS,
    POWER,
    HELP,
    ABOUT,
    TOOLS,
    ADMIN_PANEL
}

sealed interface ZixScreen {
    data class MainTab(val tab: ZixTab) : ZixScreen
    data object ZixAi : ZixScreen
    data object Downloads : ZixScreen
    data object Features : ZixScreen
    data class SettingsDetail(val section: SettingsSection) : ZixScreen
    data class ForumTopics(val chatId: Long) : ZixScreen
    data class ChatDetail(
        val chatId: Long,
        val fromForumTopics: Boolean = false,
        val targetMessageId: Long? = null
    ) : ZixScreen
    data class ChannelComments(val channelChatId: Long, val postMessageId: Long) : ZixScreen
    data class ChatInfo(
        val chatId: Long,
        val fromForumTopics: Boolean = false,
        val returnToForumTopicsList: Boolean = false
    ) : ZixScreen
}

sealed interface ChatListFilter {
    data object All : ChatListFilter
    /** Private chats only (people; secret chats included). */
    data object People : ChatListFilter
    /** Basic groups + supergroups that are not channels. */
    data object Groups : ChatListFilter
    /** Channels only. */
    data object Channels : ChatListFilter
    data object Unread : ChatListFilter
    data object Archive : ChatListFilter
    /** Chats the user hid locally (prefs.hiddenChatIds); shown only here. */
    data object Hidden : ChatListFilter
    data class Folder(val folderId: Int, val title: String) : ChatListFilter
}

// ChatSummary has no dedicated type enum: isPrivateChat covers private and
// secret chats, and isBotOrChannelOrGroup carries the Hebrew type label
// TdChatMapper assigned ("קבוצה" / "ערוץ" / "צ’אט פרטי" / "צ’אט סודי").
// A private chat with a bot is indistinguishable from a person here, so
// bots land under People; an unknown/blank label lands in neither Groups
// nor Channels.
internal fun ChatSummary.isGroupChat(): Boolean =
    !isPrivateChat && isBotOrChannelOrGroup.trim() == "קבוצה"

internal fun ChatSummary.isChannelChat(): Boolean =
    !isPrivateChat && isBotOrChannelOrGroup.trim() == "ערוץ"

/**
 * Pure chat-list filtering (unit-tested in ChatListFilterTest).
 *
 * Hidden chats ([hiddenChatIds] from prefs) are removed from every tab
 * except [ChatListFilter.Hidden], which shows exactly those chats —
 * including hidden archived ones, de-duplicated by id. The search query
 * applies on top of whichever tab is selected.
 */
internal fun filterChatList(
    chats: List<ChatSummary>,
    archivedChats: List<ChatSummary>,
    filter: ChatListFilter,
    hiddenChatIds: Set<Long>,
    searchQuery: String = ""
): List<ChatSummary> {
    val base = when (filter) {
        is ChatListFilter.All -> chats
        is ChatListFilter.People -> chats.filter { it.isPrivateChat }
        is ChatListFilter.Groups -> chats.filter { it.isGroupChat() }
        is ChatListFilter.Channels -> chats.filter { it.isChannelChat() }
        is ChatListFilter.Unread -> chats.filter { it.unreadCount > 0 || it.isMarkedAsUnread }
        is ChatListFilter.Archive -> archivedChats
        is ChatListFilter.Hidden ->
            (chats + archivedChats).distinctBy { it.id }.filter { it.id in hiddenChatIds }
        is ChatListFilter.Folder -> chats.filter { it.folderIds.contains(filter.folderId) }
    }
    val visible = if (filter is ChatListFilter.Hidden || hiddenChatIds.isEmpty()) {
        base
    } else {
        base.filter { it.id !in hiddenChatIds }
    }
    // No search: hand back the filtered list itself instead of a copy, so
    // the chat list keeps a stable identity.
    if (searchQuery.isBlank()) return visible
    return visible.filter { chat ->
        chat.title.contains(searchQuery, ignoreCase = true) ||
            chat.lastMessagePreview.contains(searchQuery, ignoreCase = true)
    }
}

data class ZixUiState(
    val authState: AuthUiState = AuthUiState.Initializing,
    val loginDiagnostics: LoginDiagnostics = LoginDiagnostics(),
    val currentScreen: ZixScreen = ZixScreen.MainTab(ZixTab.CHATS),
    val chats: List<ChatSummary> = emptyList(),
    val archivedChats: List<ChatSummary> = emptyList(),
    val chatFolders: List<ChatFolderTab> = emptyList(),
    val selectedChatFilter: ChatListFilter = ChatListFilter.All,
    val totalUnreadCount: Int = 0,
    val chatsSearchQuery: String = "",
    val isLoadingChats: Boolean = false,
    val globalChatResults: List<ChatSummary> = emptyList(),
    val publicChatResults: List<PublicChatSearchResultUi> = emptyList(),
    val publicSearchError: String? = null,
    val globalMessageResults: List<GlobalSearchMessageUi> = emptyList(),
    val isSearching: Boolean = false,
    val activeMessages: List<ChatMessageUi> = emptyList(),
    val pinnedMessage: ChatMessageUi? = null,
    val activeChatAccess: ChatAccessStateUi = ChatAccessStateUi(),
    val chatSearchResults: List<ChatMessageUi> = emptyList(),
    val isLoadingMessages: Boolean = false,
    val contacts: List<ContactUi> = emptyList(),
    val contactsSearchQuery: String = "",
    val contactsSearchExpanded: Boolean = false,
    val profile: ProfileUi = ProfileUi(),
    val featuresSearchQuery: String = "",
    val prefs: ZixPrefsState = ZixPrefsState(),
    val showQrSheet: Boolean = false,
    val isWalletCreating: Boolean = false,
    val snackbarMessage: String? = null
) {
    val activeNavTab: ZixTab
        get() = when (currentScreen) {
            is ZixScreen.MainTab -> currentScreen.tab
            is ZixScreen.Features, is ZixScreen.SettingsDetail -> ZixTab.SETTINGS
            is ZixScreen.ForumTopics, is ZixScreen.ChatDetail, is ZixScreen.ChannelComments, is ZixScreen.ChatInfo, ZixScreen.ZixAi, ZixScreen.Downloads -> ZixTab.CHATS
        }

    val filteredChats: List<ChatSummary>
        get() = filterChatList(
            chats = chats,
            archivedChats = archivedChats,
            filter = selectedChatFilter,
            hiddenChatIds = prefs.hiddenChatIds,
            searchQuery = chatsSearchQuery
        )

    /** Hidden chats that are actually loaded (main list or archive). */
    val hiddenChatCount: Int
        get() = if (prefs.hiddenChatIds.isEmpty()) {
            0
        } else {
            (chats + archivedChats).distinctBy { it.id }
                .count { it.id in prefs.hiddenChatIds }
        }

    val ghostReadMode: Boolean
        get() = prefs.ghostReadMode

    val filteredContacts: List<ContactUi>
        get() = if (contactsSearchQuery.isBlank()) {
            contacts
        } else {
            contacts.filter { contact ->
                contact.fullName.contains(contactsSearchQuery, ignoreCase = true) ||
                    contact.username.contains(contactsSearchQuery, ignoreCase = true)
            }
        }

    val filteredFeatures: List<Pair<ZixFeatureItem, Boolean>>
        get() = ZixFeaturesCatalog.all.mapNotNull { item ->
            if (featuresSearchQuery.isBlank() || item.title.contains(featuresSearchQuery, ignoreCase = true)) {
                val enabled = prefs.featureStates.getOrElse(item.index) { item.defaultEnabled }
                item to enabled
            } else {
                null
            }
        }
}

class ZixViewModel(application: Application) : AndroidViewModel(application) {

    internal val tdRepo = TdLibRepository.getInstance(application)
    val downloads: StateFlow<List<ManagedDownload>> = tdRepo.downloads
    data class ChatAiState(val title: String = "", val progress: String = "", val result: String? = null, val running: Boolean = false)
    private val _chatAiState = MutableStateFlow<ChatAiState?>(null)
    val chatAiState: StateFlow<ChatAiState?> = _chatAiState
    private var chatAiJob: kotlinx.coroutines.Job? = null
    internal val mediaRepo = TdMediaRepository(tdRepo)
    internal val settingsRepo = TdSettingsRepository(tdRepo)
    internal val groupAdminRepo = TdGroupAdminRepository(tdRepo)
    val audioPlayback = AudioPlaybackManager()
    @OptIn(UnstableApi::class)
    val streamingDataSourceFactory: DataSource.Factory by lazy { TdLibStreamingDataSource.Factory(tdRepo) }
    private val prefsRepo = ZixPreferencesRepository(application)
    internal val firebaseRepo = ZixFirebaseRepository(application)
    private val apkUpdater = ApkUpdateInstaller(application)
    val updateDownloadState: StateFlow<UpdateDownloadState> = apkUpdater.state

    // Optional-update prompt (4.9): "later" is remembered per
    // versionCode in SharedPreferences, so the same optional release
    // is not shown again, but the next one is.
    private val updatePrefs =
        application.getSharedPreferences("zix_updates", Context.MODE_PRIVATE)
    private val _dismissedOptionalUpdateVersionCode = MutableStateFlow(
        updatePrefs.getLong("dismissed_optional_update_version_code", 0L)
    )
    val dismissedOptionalUpdateVersionCode: StateFlow<Long> =
        _dismissedOptionalUpdateVersionCode

    fun dismissOptionalUpdate(versionCode: Long) {
        if (versionCode <= 0L) return
        updatePrefs.edit()
            .putLong("dismissed_optional_update_version_code", versionCode)
            .apply()
        _dismissedOptionalUpdateVersionCode.value = versionCode
    }
    // Per-chat lock (5.5): locked ids persist in prefs; a chat opened
    // after unlocking stays open for this app session only.
    private val unlockedChatIds = mutableSetOf<Long>()
    private val _pendingLockedChatId = MutableStateFlow<Long?>(null)
    val pendingLockedChatId: StateFlow<Long?> = _pendingLockedChatId
    private var pendingLockedTargetMessageId: Long? = null

    fun toggleChatLocked(chat: ChatSummary) {
        val prefs = uiState.value.prefs
        val currentlyLocked = chat.id in prefs.lockedChatIds
        if (!currentlyLocked && !prefs.hasPasscode) {
            snackbarMessage.value =
                "קודם הגדירו קוד נעילה בהגדרות ← פרטיות ואבטחה, ואז אפשר לנעול צ’אט"
            return
        }
        viewModelScope.launch { prefsRepo.setChatLocked(chat.id, !currentlyLocked) }
        if (!currentlyLocked) unlockedChatIds.remove(chat.id)
        snackbarMessage.value = if (!currentlyLocked) {
            "הצ’אט ננעל — ייפתח עם קוד או טביעת אצבע"
        } else {
            "נעילת הצ’אט בוטלה"
        }
    }

    private fun chatNeedsUnlock(chatId: Long): Boolean =
        chatId in uiState.value.prefs.lockedChatIds && chatId !in unlockedChatIds

    fun cancelLockedChatOpen() {
        _pendingLockedChatId.value = null
        pendingLockedTargetMessageId = null
    }

    fun verifyLockedChatPin(
        enteredPin: String,
        onResult: (success: Boolean, errorMessage: String?) -> Unit
    ) {
        verifyPasscodeAttempt(enteredPin) { success, err ->
            if (success) finishLockedChatOpen()
            onResult(success, err)
        }
    }

    fun unlockLockedChatViaBiometric() {
        unlockViaBiometric()
        finishLockedChatOpen()
    }

    private fun finishLockedChatOpen() {
        val chatId = _pendingLockedChatId.value ?: return
        val target = pendingLockedTargetMessageId
        _pendingLockedChatId.value = null
        pendingLockedTargetMessageId = null
        unlockedChatIds.add(chatId)
        openChat(chatId, target)
    }

    // Multi-account (5.5): each account slot has its own TDLib
    // database directory (slot 1 keeps the legacy "tdlib" dir).
    // Switching restarts the process so TDLib opens the other
    // account's database cleanly; the previous account stays signed
    // in on its slot.
    private val accountPrefs =
        application.getSharedPreferences("zix_accounts", Context.MODE_PRIVATE)
    val activeAccountSlot: Int
        get() = accountPrefs.getInt("active_slot", 1).coerceIn(1, 3)
    val knownAccountSlots: List<Int>
        get() = (1..3).filter { slot ->
            slot == activeAccountSlot || accountPrefs.getBoolean("slot_${slot}_used", slot == 1)
        }

    fun addAccount() {
        val free = (1..3).firstOrNull { it !in knownAccountSlots }
        if (free == null) {
            snackbarMessage.value = "אפשר עד 3 חשבונות במכשיר"
            return
        }
        switchAccountSlot(free)
    }

    fun switchAccountSlot(slot: Int) {
        if (slot == activeAccountSlot) return
        accountPrefs.edit()
            .putBoolean("slot_${activeAccountSlot}_used", true)
            .putBoolean("slot_${slot}_used", true)
            .putInt("active_slot", slot)
            .commit()
        restartAppProcess()
    }

    // 6.2 quick account switch: remember each slot's display name so
    // the switcher shows who is who instead of "חשבון 2".
    fun accountSlotName(slot: Int): String {
        if (slot == activeAccountSlot) {
            val p = tdRepo.profile.value
            val name = p.fullName.ifBlank { p.username }
            if (name.isNotBlank()) {
                accountPrefs.edit().putString("slot_${slot}_name", name).apply()
                return name
            }
        }
        return accountPrefs.getString("slot_${slot}_name", null)
            ?.takeIf { it.isNotBlank() } ?: "חשבון $slot"
    }

    // 6.2 backup / restore of settings (file chosen by the user).
    fun exportSettingsBackup(onReady: (String) -> Unit) {
        viewModelScope.launch {
            val json = runCatching { prefsRepo.exportBackupJson() }.getOrNull()
            if (json == null) {
                snackbarMessage.value = "הגיבוי נכשל"
            } else {
                onReady(json)
            }
        }
    }

    fun importSettingsBackup(raw: String) {
        viewModelScope.launch {
            val count = runCatching { prefsRepo.importBackupJson(raw) }
                .getOrDefault(-1)
            snackbarMessage.value = if (count >= 0) {
                "ההגדרות שוחזרו ($count הגדרות)"
            } else {
                "קובץ גיבוי לא תקין"
            }
        }
    }

    // 6.4 cloud backup via Saved Messages (Telegram cloud).
    fun cloudBackupSettings() {
        viewModelScope.launch {
            val json = runCatching { prefsRepo.exportBackupJson() }.getOrNull()
            val selfId = tdRepo.myUserId
            if (json == null || selfId == 0L) {
                snackbarMessage.value = "גיבוי הענן נכשל"
                return@launch
            }
            val ctx = getApplication<Application>()
            val out = File(ctx.cacheDir, "2ixgram-backup.json")
            runCatching { out.writeText(json) }
            mediaRepo.sendDocument(selfId, out.absolutePath, "גיבוי הגדרות 2ixgram", null, false, 0) { err ->
                snackbarMessage.value = if (err == null) "הגיבוי נשמר בענן (הודעות שמורות)" else "גיבוי הענן נכשל: $err"
            }
        }
    }

    fun cloudRestoreSettings() {
        tdRepo.fetchCloudBackupJson { json ->
            if (json.isNullOrBlank()) {
                snackbarMessage.value = "לא נמצא גיבוי בענן"
            } else {
                importSettingsBackup(json)
            }
        }
    }

    private val _scheduledMessages = MutableStateFlow<List<Pair<Long, String>>>(emptyList())
    val scheduledMessages: StateFlow<List<Pair<Long, String>>> = _scheduledMessages.asStateFlow()

    fun refreshScheduledMessages() {
        val cid = tdRepo.currentActiveChatId ?: 0L
        if (cid == 0L) { _scheduledMessages.value = emptyList(); return }
        tdRepo.loadScheduledMessages(cid) { _scheduledMessages.value = it }
    }

    fun cancelScheduledMessage(messageId: Long) {
        val cid = tdRepo.currentActiveChatId ?: return
        tdRepo.cancelScheduledMessage(cid, messageId) { refreshScheduledMessages() }
    }

    // 6.2 deleted-message archive (local).
    private val _deletedMessages =
        MutableStateFlow<List<com.example.data.features.DeletedMessageUi>>(emptyList())
    val deletedMessages: StateFlow<List<com.example.data.features.DeletedMessageUi>> =
        _deletedMessages.asStateFlow()

    fun refreshDeletedMessages() {
        _deletedMessages.value =
            com.example.data.features.DeletedMessagesStore.list(getApplication())
    }

    fun clearDeletedMessages() {
        com.example.data.features.DeletedMessagesStore.clear(getApplication())
        refreshDeletedMessages()
    }

    // 6.2 voice transcription state by message id (null = loading).
    private val _voiceTranscripts = MutableStateFlow<Map<Long, String?>>(emptyMap())
    val voiceTranscripts: StateFlow<Map<Long, String?>> = _voiceTranscripts.asStateFlow()

    fun transcribeVoice(messageId: Long, localPath: String?, mimeType: String) {
        if (localPath.isNullOrBlank()) {
            snackbarMessage.value = "ההודעה הקולית עוד לא ירדה למכשיר"
            return
        }
        if (_voiceTranscripts.value.containsKey(messageId)) return
        _voiceTranscripts.value = _voiceTranscripts.value + (messageId to null)
        viewModelScope.launch(Dispatchers.IO) {
            val text = com.example.data.features.transcribeVoiceFile(localPath, mimeType)
            _voiceTranscripts.value = _voiceTranscripts.value +
                (messageId to (text ?: "התמלול לא זמין כרגע (מכסה חינמית/רשת)"))
        }
    }

    // 6.2 rating / bug report: one document per user (anti-spam),
    // screenshot captured by the app itself, version + device attached.
    fun submitFeedback(stars: Int, text: String, screenshotBase64: String) {
        val uid = firebaseRepo.currentFirebaseUser()?.uid
        if (uid.isNullOrBlank()) {
            snackbarMessage.value = "צריך חיבור Google כדי לשלוח דירוג"
            return
        }
        val data = hashMapOf<String, Any>(
            "stars" to stars.coerceIn(1, 5),
            "text" to text.take(1000),
            "screenshot" to screenshotBase64.take(700_000),
            "versionName" to com.example.BuildConfig.VERSION_NAME,
            "versionCode" to com.example.BuildConfig.VERSION_CODE,
            "device" to "${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}",
            "updatedAtMs" to System.currentTimeMillis()
        )
        com.google.firebase.firestore.FirebaseFirestore.getInstance()
            .collection("feedback")
            .document(uid)
            .set(data)
            .addOnSuccessListener {
                snackbarMessage.value = "תודה! הדירוג נשלח לצוות Zix ⭐"
            }
            .addOnFailureListener {
                snackbarMessage.value = "השליחה נכשלה, נסה שוב"
            }
    }

    private fun restartAppProcess() {
        val context = getApplication<Application>()
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)
        intent?.addFlags(
            android.content.Intent.FLAG_ACTIVITY_NEW_TASK or
                android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK
        )
        if (intent != null) context.startActivity(intent)
        android.os.Process.killProcess(android.os.Process.myPid())
    }

    private val translationManager = ZixTranslationManager(
        DefaultTranslationBackend(
            serverMessageTranslator = tdRepo::translateMessageWithTdLib,
            serverTextTranslator = tdRepo::translateTextWithTdLib
        )
    )
    val translationStates: StateFlow<Map<com.example.data.translate.TranslationStateKey, MessageTranslationUiState>> =
        translationManager.states

    // Firebase Auth/Firestore first touch does disk IO; the ViewModel is
    // built on the main thread during the first composition, so keep that
    // work (and listener registration) on IO. The flows emit the current
    // value as soon as they're ready.
    val firebaseUser: StateFlow<FirebaseUser?> = firebaseRepo.authStateFlow
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val firebaseConnectionStatus: StateFlow<FirebaseConnectionStatus> = firebaseRepo.connectionStatus

    val announcements: StateFlow<List<AnnouncementDoc>> = firebaseRepo.observeAnnouncements()
        .retryWhen { err, attempt ->
            if (err is CancellationException || attempt >= 5) false
            else { delay(2_000L * (attempt + 1)); true }
        }
        .catch { err ->
            val fsErr = generateSequence(err) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsErr == null && err is CancellationException) throw err
            Log.w("ZixFirebase", "Error observing announcements", fsErr ?: err)
            emit(emptyList())
        }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val contactLinks: StateFlow<List<ContactLinkItem>> = firebaseRepo.observeContactLinks()
        .retryWhen { err, attempt ->
            if (err is CancellationException || attempt >= 5) false
            else { delay(2_000L * (attempt + 1)); true }
        }
        .catch { err ->
            val fsErr = generateSequence(err) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsErr == null && err is CancellationException) throw err
            Log.w("ZixFirebase", "Error observing contact links", fsErr ?: err)
            emit(emptyList())
        }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val zixAiBotProfile: StateFlow<ZixAiBotProfile> = firebaseRepo.observeZixAiBotProfile()
        .catch { emit(ZixAiBotProfile()) }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ZixAiBotProfile())

    fun saveZixAiBotProfile(profile: ZixAiBotProfile) {
        viewModelScope.launch {
            val result = firebaseRepo.saveZixAiBotProfile(profile)
            snackbarMessage.value = if (result.isSuccess) {
                "פרופיל הבוט נשמר"
            } else {
                "שמירת פרופיל הבוט נכשלה — בדוק הרשאת מנהל"
            }
        }
    }

    private val _updatesLoadError = MutableStateFlow(false)
    val updatesLoadError: StateFlow<Boolean> = _updatesLoadError

    val appUpdates: StateFlow<List<AppUpdateDoc>> = firebaseRepo.observeUpdates()
        .onEach { _updatesLoadError.value = false }
        .retryWhen { err, attempt ->
            if (err is CancellationException || attempt >= 5) false
            else { delay(2_000L * (attempt + 1)); true }
        }
        .catch { err ->
            val fsErr = generateSequence(err) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsErr == null && err is CancellationException) throw err
            Log.w("ZixFirebase", "Error observing updates", fsErr ?: err)
            _updatesLoadError.value = true
            emit(emptyList())
        }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    @kotlin.OptIn(ExperimentalCoroutinesApi::class)
    val activeAlerts: StateFlow<List<AdminAlertDoc>> = firebaseUser
        .flatMapLatest { user ->
            val uid = user?.uid
            if (uid.isNullOrBlank()) {
                flowOf(emptyList())
            } else {
                firebaseRepo.observeAlertsForUser(uid)
                    .catch { err ->
                        val fsErr = generateSequence(err) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                        if (fsErr == null && err is CancellationException) throw err
                        Log.w("ZixFirebase", "Error observing alerts", fsErr ?: err)
                        emit(emptyList())
                    }
            }
        }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _consentActionBusy = MutableStateFlow(false)
    val consentActionBusy: StateFlow<Boolean> = _consentActionBusy

    private val _consentActionError = MutableStateFlow<String?>(null)
    val consentActionError: StateFlow<String?> = _consentActionError

    // Mandatory quick Google connection (4.7): busy/error for the gate
    // screen. The gate itself is derived from the Firebase user in the
    // UI (real Google account with email, never anonymous).
    private val _googleGateBusy = MutableStateFlow(false)
    val googleGateBusy: StateFlow<Boolean> = _googleGateBusy
    private val _googleGateError = MutableStateFlow<String?>(null)
    val googleGateError: StateFlow<String?> = _googleGateError
    private var googleRegisteredUid: String = ""

    private val _isServerAdminVerified = MutableStateFlow(false)
    val isServerAdminVerified: StateFlow<Boolean> = _isServerAdminVerified

    private val _isAdminVerifying = MutableStateFlow(false)
    val isAdminVerifying: StateFlow<Boolean> = _isAdminVerifying

    private val _adminErrorMessage = MutableStateFlow<String?>(null)
    val adminErrorMessage: StateFlow<String?> = _adminErrorMessage

    private val _adminBusy = MutableStateFlow(false)
    val adminBusy: StateFlow<Boolean> = _adminBusy

    private val _adminImageUploadProgress = MutableStateFlow<Float?>(null)
    val adminImageUploadProgress: StateFlow<Float?> = _adminImageUploadProgress

    private val _adminApkUploadProgress = MutableStateFlow<Float?>(null)
    val adminApkUploadProgress: StateFlow<Float?> = _adminApkUploadProgress

    private val apkUploadCancelSignal = MutableStateFlow(false)

    @kotlin.OptIn(ExperimentalCoroutinesApi::class)
    val adminUsers: StateFlow<List<UserReportDoc>> = combine(
        firebaseUser,
        _isServerAdminVerified
    ) { user, verified -> user to verified }
        .flatMapLatest { (user, verified) ->
            if (user == null || !verified) {
                flowOf(emptyList())
            } else {
                firebaseRepo.observeAllUsersForAdmin()
                    .catch { err ->
                        val fsErr = generateSequence(err) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (fsErr == null && err is CancellationException) throw err
                        _adminErrorMessage.value = friendlyFirestoreErrorHebrew(fsErr ?: err)
                        emit(emptyList())
                    }
            }
        }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // ---- Silver (גרסת הכסף) access gate: pay 4₪ or invite 3 friends
    // who really log in. Existing users (restored TDLib session on first
    // 4.6 launch) and the verified admin are never locked out.
    internal val silverRepo = SilverRepository(application, firebaseRepo)
    private val silverPrefs = application.getSharedPreferences("zix_silver", Context.MODE_PRIVATE)

    private companion object {
        /** Revalidate a cached silver grant against the server monthly. */
        const val SILVER_GRANT_CACHE_TTL_MS: Long = 30L * 24 * 60 * 60 * 1000
    }
    private val _silverState = MutableStateFlow(SilverUiState())
    val silverState: StateFlow<SilverUiState> = _silverState
    private var silverFirstSettledAuthWasReady: Boolean? = null
    private var silverHandledTgId: Long = 0L
    private var silverHandledPhone: String = ""
    private var silverObserveJob: Job? = null
    private var silverEvalJob: Job? = null
    private var silverRetryJob: Job? = null
    private var silverRetryAttempt: Int = 0

    @kotlin.OptIn(ExperimentalCoroutinesApi::class)
    val adminSilverPayments: StateFlow<List<SilverPaymentDoc>> = combine(
        firebaseUser, _isServerAdminVerified
    ) { user, verified -> user to verified }
        .flatMapLatest { (user, verified) ->
            if (user == null || !verified) flowOf(emptyList())
            else silverRepo.observePayments().catch { emit(emptyList()) }
        }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    @kotlin.OptIn(ExperimentalCoroutinesApi::class)
    val adminSilverReferrals: StateFlow<List<SilverReferralDoc>> = combine(
        firebaseUser, _isServerAdminVerified
    ) { user, verified -> user to verified }
        .flatMapLatest { (user, verified) ->
            if (user == null || !verified) flowOf(emptyList())
            else silverRepo.observeReferrals().catch { emit(emptyList()) }
        }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    @kotlin.OptIn(ExperimentalCoroutinesApi::class)
    val adminSilverUsers: StateFlow<List<SilverUserDoc>> = combine(
        firebaseUser, _isServerAdminVerified
    ) { user, verified -> user to verified }
        .flatMapLatest { (user, verified) ->
            if (user == null || !verified) flowOf(emptyList())
            else silverRepo.observeSilverUsers().catch { emit(emptyList()) }
        }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val silverPaymentConfig: StateFlow<SilverPaymentConfig> = silverRepo.observePaymentConfig()
        .catch { emit(SilverPaymentConfig()) }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SilverPaymentConfig())

    private val _isForeground = MutableStateFlow(true)

    private val _stickerSets = MutableStateFlow<List<StickerSetUi>>(emptyList())
    val stickerSets: StateFlow<List<StickerSetUi>> = _stickerSets

    private val _savedGifs = MutableStateFlow<List<SavedGifUi>>(emptyList())
    val savedGifs: StateFlow<List<SavedGifUi>> = _savedGifs

    val audioPlaybackState: StateFlow<AudioPlaybackUiState> = audioPlayback.state

    // Voice/video call state (TDLib signalling; audio itself is not
    // wired up yet, see CallUiState.audioAvailable). Null = no call.
    val callState: StateFlow<CallUiState?> = tdRepo.callState

    fun canCallChat(chatId: Long): Boolean = tdRepo.canCallChat(chatId)

    fun startVoiceCall(chatId: Long) {
        tdRepo.startVoiceCall(chatId)
    }

    fun acceptCurrentCall() {
        tdRepo.acceptCurrentCall()
    }

    fun setCallMuted(muted: Boolean) {
        tdRepo.setCallMuted(muted)
    }

    fun setCallSpeaker(speakerOn: Boolean) {
        tdRepo.setCallSpeaker(speakerOn)
    }

    fun discardCurrentCall() {
        tdRepo.discardCurrentCall()
    }

    fun dismissEndedCall() {
        tdRepo.dismissEndedCall()
    }

    // Phase 4 state holders
    private val _privacyRules = MutableStateFlow<Map<PrivacyScopeType, PrivacyRuleChoice>>(emptyMap())
    val privacyRules: StateFlow<Map<PrivacyScopeType, PrivacyRuleChoice>> = _privacyRules

    private val _blockedSenders = MutableStateFlow<List<BlockedSenderUi>>(emptyList())
    val blockedSenders: StateFlow<List<BlockedSenderUi>> = _blockedSenders

    private val _twoStepState = MutableStateFlow(TwoStepStateUi())
    val twoStepState: StateFlow<TwoStepStateUi> = _twoStepState

    private val _autoDeleteSeconds = MutableStateFlow(0)
    val autoDeleteSeconds: StateFlow<Int> = _autoDeleteSeconds

    private val _sessions = MutableStateFlow<List<DeviceSessionUi>>(emptyList())
    val sessions: StateFlow<List<DeviceSessionUi>> = _sessions

    private val _inactiveSessionTtlDays = MutableStateFlow(0)
    val inactiveSessionTtlDays: StateFlow<Int> = _inactiveSessionTtlDays

    private val _isLoadingSessions = MutableStateFlow(false)
    val isLoadingSessions: StateFlow<Boolean> = _isLoadingSessions

    private val _notificationScopes = MutableStateFlow<Map<NotificationScopeType, ScopeNotificationUi>>(emptyMap())
    val notificationScopes: StateFlow<Map<NotificationScopeType, ScopeNotificationUi>> = _notificationScopes

    private val _notificationExceptions = MutableStateFlow<List<ChatNotificationExceptionUi>>(emptyList())
    val notificationExceptions: StateFlow<List<ChatNotificationExceptionUi>> = _notificationExceptions

    private val _storageStats = MutableStateFlow<StorageStatsUi?>(null)
    val storageStats: StateFlow<StorageStatsUi?> = _storageStats

    private val _isLoadingStorage = MutableStateFlow(false)
    val isLoadingStorage: StateFlow<Boolean> = _isLoadingStorage

    private val _autoDownload = MutableStateFlow(AutoDownloadAllUi())
    val autoDownload: StateFlow<AutoDownloadAllUi> = _autoDownload

    private val _networkUsage = MutableStateFlow(NetworkUsageUi())
    val networkUsage: StateFlow<NetworkUsageUi> = _networkUsage

    private val _languages = MutableStateFlow<List<LanguagePackUi>>(emptyList())
    val languages: StateFlow<List<LanguagePackUi>> = _languages

    private val _showQrScanner = MutableStateFlow(false)
    val showQrScanner: StateFlow<Boolean> = _showQrScanner

    private val _passcodeUnlocked = MutableStateFlow(false)
    val passcodeUnlocked: StateFlow<Boolean> = _passcodeUnlocked

    val chatInfo: StateFlow<ChatInfoUi?> = groupAdminRepo.chatInfo
    val chatMembers = groupAdminRepo.members
    val chatInviteLinks = groupAdminRepo.inviteLinks
    val chatRevokedLinks = groupAdminRepo.revokedInviteLinks
    val chatJoinRequests = groupAdminRepo.joinRequests
    val chatEventLog = groupAdminRepo.eventLog
    val chatForumTopics = groupAdminRepo.forumTopics
    val suitableDiscussionChats = groupAdminRepo.suitableDiscussionChats
    val chatStats = groupAdminRepo.chatStats
    val isLoadingChatInfo = groupAdminRepo.isLoading

    val activeForumTopics = tdRepo.activeForumTopics
    val isLoadingForumTopics = tdRepo.isLoadingForumTopics
    val activeForumTopic = tdRepo.activeForumTopic
    val activeChatPresence: StateFlow<com.example.data.tdlib.ActiveChatPresenceUi> = tdRepo.activeChatPresence
    val channelComments: StateFlow<ChannelCommentsThreadUi> = tdRepo.channelComments

    val photoUploadState: StateFlow<PhotoUploadUiState> = tdRepo.photoUploadState
    private val _profileEditError = MutableStateFlow<String?>(null)
    val profileEditError: StateFlow<String?> = _profileEditError

    private val currentScreen = MutableStateFlow<ZixScreen>(ZixScreen.MainTab(ZixTab.CHATS))
    private val selectedChatFilter = MutableStateFlow<ChatListFilter>(ChatListFilter.All)
    private val chatsSearchQuery = MutableStateFlow("")
    private val contactsSearchQuery = MutableStateFlow("")
    private val contactsSearchExpanded = MutableStateFlow(false)
    private val featuresSearchQuery = MutableStateFlow("")
    private val showQrSheet = MutableStateFlow(false)
    private val isWalletCreating = MutableStateFlow(false)
    private val snackbarMessage = MutableStateFlow<String?>(null)
    private var globalSearchJob: Job? = null

    private var lastBackgroundElapsedMs: Long = 0L
    private var backgroundLockArmed: Boolean = false

    private data class NavFilterTuple(
        val screen: ZixScreen,
        val chatFilter: ChatListFilter,
        val chatSearch: String,
        val contactSearch: String,
        val contactSearchExpanded: Boolean,
        val featureSearch: String,
        val qrSheet: Boolean,
        val walletCreating: Boolean,
        val snackbar: String?
    )

    private val uiInputsFlow = combine(
        currentScreen,
        selectedChatFilter,
        chatsSearchQuery,
        contactsSearchQuery,
        contactsSearchExpanded
    ) { screen, chatFilter, chatSearch, contactSearch, contactExpanded ->
        NavFilterTuple(
            screen = screen,
            chatFilter = chatFilter,
            chatSearch = chatSearch,
            contactSearch = contactSearch,
            contactSearchExpanded = contactExpanded,
            featureSearch = "",
            qrSheet = false,
            walletCreating = false,
            snackbar = null
        )
    }.combine(
        combine(
            featuresSearchQuery,
            showQrSheet,
            isWalletCreating,
            snackbarMessage
        ) { featureSearch, qr, walletCreating, snack ->
            arrayOf<Any?>(featureSearch, qr, walletCreating, snack)
        }
    ) { base, extra ->
        base.copy(
            featureSearch = extra[0] as String,
            qrSheet = extra[1] as Boolean,
            walletCreating = extra[2] as Boolean,
            snackbar = extra[3] as String?
        )
    }

    private val tdMainChatsFlow = combine(
        tdRepo.authState,
        tdRepo.chats,
        tdRepo.archivedChats,
        tdRepo.chatFolders,
        tdRepo.totalUnreadCount
    ) { auth, chats, archived, folders, unread ->
        arrayOf<Any?>(auth, chats, archived, folders, unread)
    }

    private data class TdExtraSnapshot(
        val contacts: List<ContactUi>,
        val profile: ProfileUi,
        val diagnostics: LoginDiagnostics,
        val globalChats: List<ChatSummary>,
        val globalMsgs: List<GlobalSearchMessageUi>,
        val isSearching: Boolean,
        val publicChats: List<PublicChatSearchResultUi>,
        val publicSearchError: String?
    )

    private val tdActiveChatFlow = combine(
        tdRepo.isLoadingChats,
        tdRepo.activeChatMessages,
        tdRepo.pinnedMessage,
        tdRepo.chatSearchResults,
        tdRepo.isLoadingMessages
    ) { loadingChats, msgs, pinned, chatSearch, loadingMsgs ->
        arrayOf<Any?>(loadingChats, msgs, pinned, chatSearch, loadingMsgs)
    }.combine(tdRepo.activeChatAccess) { arr, access ->
        arr + access
    }

    private val tdExtraBaseFlow = combine(
        tdRepo.contacts,
        tdRepo.profile,
        tdRepo.diagnostics,
        tdRepo.globalChatResults,
        tdRepo.globalMessageResults
    ) { contacts, profile, diagnostics, globalChats, globalMsgs ->
        TdExtraSnapshot(
            contacts = contacts,
            profile = profile,
            diagnostics = diagnostics,
            globalChats = globalChats,
            globalMsgs = globalMsgs,
            isSearching = false,
            publicChats = emptyList(),
            publicSearchError = null
        )
    }

    private val tdExtraFlow = combine(
        tdExtraBaseFlow,
        tdRepo.isSearching,
        tdRepo.publicChatResults,
        tdRepo.publicSearchError
    ) { base, searching, publicChats, publicErr ->
        base.copy(
            isSearching = searching,
            publicChats = publicChats,
            publicSearchError = publicErr
        )
    }

    private val tdStreamsFlow = combine(
        tdMainChatsFlow,
        tdActiveChatFlow,
        tdExtraFlow
    ) { mainArr, activeArr, extra ->
        Triple(mainArr, activeArr, extra)
    }

    val uiState: StateFlow<ZixUiState> = combine(
        uiInputsFlow,
        tdStreamsFlow,
        prefsRepo.prefsFlow
    ) { nav, tdTriple, prefs ->
        val (mainArr, activeArr, extra) = tdTriple
        @Suppress("UNCHECKED_CAST")
        ZixUiState(
            authState = mainArr[0] as AuthUiState,
            chats = mainArr[1] as List<ChatSummary>,
            archivedChats = mainArr[2] as List<ChatSummary>,
            chatFolders = mainArr[3] as List<ChatFolderTab>,
            totalUnreadCount = mainArr[4] as Int,
            selectedChatFilter = nav.chatFilter,
            currentScreen = nav.screen,
            chatsSearchQuery = nav.chatSearch,
            isLoadingChats = activeArr[0] as Boolean,
            activeMessages = activeArr[1] as List<ChatMessageUi>,
            pinnedMessage = activeArr[2] as ChatMessageUi?,
            chatSearchResults = activeArr[3] as List<ChatMessageUi>,
            isLoadingMessages = activeArr[4] as Boolean,
            activeChatAccess = activeArr[5] as ChatAccessStateUi,
            contacts = extra.contacts,
            profile = extra.profile,
            loginDiagnostics = extra.diagnostics,
            globalChatResults = extra.globalChats,
            publicChatResults = extra.publicChats,
            publicSearchError = extra.publicSearchError,
            globalMessageResults = extra.globalMsgs,
            isSearching = extra.isSearching,
            contactsSearchQuery = nav.contactSearch,
            contactsSearchExpanded = nav.contactSearchExpanded,
            featuresSearchQuery = nav.featureSearch,
            prefs = prefs,
            showQrSheet = nav.qrSheet,
            isWalletCreating = nav.walletCreating,
            snackbarMessage = nav.snackbar
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = ZixUiState()
    )

    init {
        viewModelScope.launch(Dispatchers.IO) {
            prefsRepo.migrateLegacyPlaintextPinIfNeeded()
        }
        viewModelScope.launch {
            // Ghost-read lives in prefs but is enforced by tdRepo; push the
            // persisted value in on start (and on any later prefs change)
            // so a restart does not silently turn it off in tdRepo.
            prefsRepo.prefsFlow
                .map { it.ghostReadMode }
                .distinctUntilChanged()
                .collect { tdRepo.setGhostReadMode(it) }
        }
        viewModelScope.launch {
            // Silver gate: remember whether the first settled auth state
            // was a restored session (existing user -> grandfathered) or a
            // fresh login flow (new user -> share/pay gate).
            tdRepo.authState.collect { auth ->
                if (silverFirstSettledAuthWasReady == null && auth !is AuthUiState.Initializing) {
                    silverFirstSettledAuthWasReady = auth is AuthUiState.Ready
                }
                if (auth is AuthUiState.Ready) {
                    evaluateSilverAccess()
                }
            }
        }
        viewModelScope.launch {
            // Profile (telegram id) can arrive after Ready; re-evaluate
            // when it does, and keep payment config in the gate state.
            combine(tdRepo.profile, silverPaymentConfig, _isServerAdminVerified) { profile, config, admin ->
                Triple(profile, config, admin)
            }.collect { (profile, config, admin) ->
                _silverState.value = _silverState.value.copy(paymentConfig = config)
                if (admin) {
                    _silverState.value = _silverState.value.copy(
                        loading = false, granted = true, access = SilverAccess.ADMIN
                    )
                }
                if (profile.userId > 0L && uiState.value.authState is AuthUiState.Ready) {
                    evaluateSilverAccess()
                }
            }
        }
        viewModelScope.launch {
            // The tick fires once per finished sticker/GIF download, and
            // opening the panel downloads dozens. Reloading every sticker
            // set from TDLib for each one was a storm of requests and list
            // replacements; wait for a short quiet moment instead.
            var pending: Job? = null
            tdRepo.fileDownloadTick.collect {
                pending?.cancel()
                pending = launch {
                    delay(500L)
                    if (_stickerSets.value.isNotEmpty() || _savedGifs.value.isNotEmpty()) {
                        loadStickersAndGifs()
                    }
                }
            }
        }
        viewModelScope.launch {
            // Group updates arrive in bursts (title, photo, permissions,
            // members...); one chat-info reload per burst is enough.
            var pending: Job? = null
            tdRepo.groupUpdateTick.collect {
                pending?.cancel()
                pending = launch {
                    delay(350L)
                    val cur = currentScreen.value
                    if (cur is ZixScreen.ChatInfo) {
                        groupAdminRepo.loadChatInfo(cur.chatId)
                    }
                }
            }
        }
        viewModelScope.launch {
            tdRepo.sendErrorEvents.collect { err ->
                snackbarMessage.value = err
            }
        }
        viewModelScope.launch {
            // Mandatory Google connection (4.7): once a real Google
            // account is connected, register/heartbeat the user in
            // Firestore with their email so they appear in the admin
            // panel. No silent sign-in here: connecting is the user's
            // explicit tap on the gate screen.
            while (isActive) {
                val state = uiState.value
                if (state.authState is AuthUiState.Ready &&
                    _isForeground.value &&
                    isGoogleConnected() &&
                    state.profile.userId > 0L
                ) {
                    sendUserHeartbeatInternal()
                }
                delay(60_000L)
            }
        }
    }

    override fun onCleared() {
        audioPlayback.release()
        apkUpdater.release()
        super.onCleared()
    }

    fun selectTab(tab: ZixTab) {
        when (val current = currentScreen.value) {
            is ZixScreen.ChatDetail -> tdRepo.closeChat(current.chatId)
            is ZixScreen.ChannelComments -> tdRepo.closeChannelComments()
            is ZixScreen.ChatInfo -> {
                tdRepo.closeChat(current.chatId)
                groupAdminRepo.clearState()
            }
            else -> Unit
        }
        currentScreen.value = ZixScreen.MainTab(tab)
    }

    fun openZixAi() {
        currentScreen.value = ZixScreen.ZixAi
    }

    fun closeZixAi() {
        currentScreen.value = ZixScreen.MainTab(ZixTab.CHATS)
    }

    fun openDownloads() { currentScreen.value = ZixScreen.Downloads }
    fun closeDownloads() { currentScreen.value = ZixScreen.MainTab(ZixTab.CHATS) }
    fun pauseDownload(fileId: Int) { tdRepo.pauseManagedDownload(fileId) }
    fun resumeDownload(fileId: Int) { tdRepo.resumeManagedDownload(fileId) }
    fun cycleDownloadPriority(fileId: Int) { tdRepo.cycleManagedDownloadPriority(fileId) }
    fun removeDownload(fileId: Int) { tdRepo.removeManagedDownload(fileId) }
    fun clearCompletedDownloads() { tdRepo.clearCompletedDownloads() }
    fun saveDownloadToDevice(fileId: Int) { tdRepo.saveManagedDownloadToDevice(fileId) { msg -> snackbarMessage.value = msg } }

    fun runChatAi(chatId: Long, translate: Boolean) {
        val title = tdRepo.getChatTitle(chatId)
        val pairs = uiState.value.activeMessages
            .sortedBy { it.dateSec }
            .map { msg ->
                val who = if (msg.isOutgoing) "אני" else msg.senderName.ifBlank { "משתתף" }
                val body = listOf(msg.text, msg.caption).filter { it.isNotBlank() }.joinToString(" ")
                    .ifBlank { msg.media?.let { "[מדיה]" } ?: "" }
                who to body
            }
            .filter { it.second.isNotBlank() }
            .takeLast(if (translate) ZixAiEngine.MAX_TRANSLATE_MESSAGES else ZixAiEngine.MAX_SUMMARIZE_MESSAGES)
        val label = if (translate) "תרגם צ׳אט" else "סכם צ׳אט"
        _chatAiState.value = ChatAiState(title = label, progress = "מתחיל…", running = true)
        chatAiJob?.cancel()
        chatAiJob = viewModelScope.launch {
            val result = withContext(kotlinx.coroutines.Dispatchers.IO) {
                if (translate) ZixAiEngine.translateChat(pairs, title) { st ->
                    _chatAiState.value = _chatAiState.value?.copy(progress = st)
                } else ZixAiEngine.summarizeChat(pairs, title) { st ->
                    _chatAiState.value = _chatAiState.value?.copy(progress = st)
                }
            }
            _chatAiState.value = ChatAiState(title = label, result = result.text, running = false)
        }
    }
    fun dismissChatAi() { chatAiJob?.cancel(); _chatAiState.value = null }

    fun openFeatures() {
        if (currentScreen.value is ZixScreen.Features) return
        currentScreen.value = ZixScreen.Features
    }

    fun closeFeatures() {
        currentScreen.value = ZixScreen.MainTab(ZixTab.SETTINGS)
    }

    fun openSettingsSection(section: SettingsSection) {
        val cur = currentScreen.value
        if (cur is ZixScreen.SettingsDetail && cur.section == section) return
        currentScreen.value = ZixScreen.SettingsDetail(section)
    }

    fun closeSettingsSection() {
        currentScreen.value = ZixScreen.MainTab(ZixTab.SETTINGS)
    }

    fun openChat(chatId: Long, targetMessageId: Long? = null) {
        // Double-tap guard: already in this chat/forum — don't clear and
        // reload it a second time. A target message still jumps.
        val cur = currentScreen.value
        if (targetMessageId == null &&
            ((cur is ZixScreen.ChatDetail && cur.chatId == chatId) ||
                (cur is ZixScreen.ForumTopics && cur.chatId == chatId))
        ) return
        if (chatNeedsUnlock(chatId)) {
            pendingLockedTargetMessageId = targetMessageId
            _pendingLockedChatId.value = chatId
            return
        }
        if (tdRepo.isChatForum(chatId)) {
            tdRepo.loadChatForumTopics(chatId)
            currentScreen.value = ZixScreen.ForumTopics(chatId)
        } else {
            tdRepo.openChat(chatId, targetMessageId = targetMessageId)
            currentScreen.value = ZixScreen.ChatDetail(chatId, targetMessageId = targetMessageId)
        }
    }

    fun loadMessageContext(chatId: Long, messageId: Long, onReady: () -> Unit = {}) {
        tdRepo.focusOrLoadMessage(chatId, messageId, onReady)
    }

    fun openForumTopicsList(chatId: Long) {
        val cur = currentScreen.value
        if (cur is ZixScreen.ChatDetail) {
            tdRepo.closeChat(cur.chatId)
        }
        tdRepo.loadChatForumTopics(chatId)
        currentScreen.value = ZixScreen.ForumTopics(chatId)
    }

    fun searchForumTopics(chatId: Long, query: String) {
        tdRepo.loadChatForumTopics(chatId, query)
    }

    fun openForumTopic(chatId: Long, topic: ForumTopicListItemUi?) {
        val cur = currentScreen.value
        if (cur is ZixScreen.ChatDetail && cur.chatId == chatId &&
            cur.fromForumTopics
        ) return
        tdRepo.openChat(chatId, topic)
        currentScreen.value = ZixScreen.ChatDetail(chatId, fromForumTopics = true)
    }

    fun createForumTopicAndRefresh(chatId: Long, name: String) {
        groupAdminRepo.createForumTopic(chatId, name) { err ->
            if (err != null) {
                snackbarMessage.value = err
            } else {
                snackbarMessage.value = "הנושא נוצר"
                tdRepo.loadChatForumTopics(chatId)
            }
        }
    }

    fun closeChat() {
        audioPlayback.stop()
        when (val current = currentScreen.value) {
            is ZixScreen.ChatDetail -> {
                tdRepo.closeChat(current.chatId)
                if (current.fromForumTopics) {
                    tdRepo.loadChatForumTopics(current.chatId)
                    currentScreen.value = ZixScreen.ForumTopics(current.chatId)
                    return
                }
            }
            is ZixScreen.ChannelComments -> {
                tdRepo.closeChannelComments()
                currentScreen.value = ZixScreen.ChatDetail(current.channelChatId)
                return
            }
            is ZixScreen.ChatInfo -> {
                tdRepo.closeChat(current.chatId)
                groupAdminRepo.clearState()
            }
            else -> Unit
        }
        currentScreen.value = ZixScreen.MainTab(ZixTab.CHATS)
    }

    fun openChannelComments(channelChatId: Long, postMessageId: Long) {
        tdRepo.openChannelComments(channelChatId, postMessageId)
        currentScreen.value = ZixScreen.ChannelComments(channelChatId, postMessageId)
    }

    fun closeChannelComments(channelChatId: Long) {
        tdRepo.closeChannelComments()
        currentScreen.value = ZixScreen.ChatDetail(channelChatId)
    }

    fun loadOlderChannelComments() = tdRepo.loadOlderChannelComments()

    fun sendChannelComment(text: String, replyToMessageId: Long? = null) {
        tdRepo.sendChannelComment(text, replyToMessageId) { err ->
            snackbarMessage.value = err
        }
    }

    fun openChatInfo(chatId: Long) {
        val current = currentScreen.value
        val fromTopics = (current as? ZixScreen.ChatDetail)?.fromForumTopics ?: false
        val fromTopicsList = current is ZixScreen.ForumTopics
        groupAdminRepo.loadChatInfo(chatId)
        currentScreen.value = ZixScreen.ChatInfo(
            chatId = chatId,
            fromForumTopics = fromTopics,
            returnToForumTopicsList = fromTopicsList
        )
    }

    fun closeChatInfo(chatId: Long) {
        val current = currentScreen.value as? ZixScreen.ChatInfo
        groupAdminRepo.clearState()
        if (current?.returnToForumTopicsList == true) {
            tdRepo.loadChatForumTopics(chatId)
            currentScreen.value = ZixScreen.ForumTopics(chatId)
        } else {
            currentScreen.value = ZixScreen.ChatDetail(
                chatId = chatId,
                fromForumTopics = current?.fromForumTopics == true
            )
        }
    }

    fun openContactChat(userId: Long) {
        tdRepo.openPrivateChatWithUser(userId) { chatId ->
            openChat(chatId)
        }
    }

    fun openSavedMessages() {
        val myId = uiState.value.profile.userId
        if (myId > 0L) {
            openContactChat(myId)
        } else {
            snackbarMessage.value = "פרופיל המשתמש עדיין נטען"
        }
    }

    fun loadMoreChats() = tdRepo.loadChats()
    fun loadOlderMessages(chatId: Long) = tdRepo.loadOlderMessages(chatId)
    fun joinChat(chatId: Long) {
        tdRepo.joinChat(chatId) { err ->
            snackbarMessage.value = err ?: "הצטרפת בהצלחה"
        }
    }
    fun getChatTitle(chatId: Long): String = tdRepo.getChatTitle(chatId)
    fun getChatSummary(chatId: Long): ChatSummary? = tdRepo.getChatSummary(chatId)

    fun setChatListFilter(filter: ChatListFilter) {
        selectedChatFilter.value = filter
        when (filter) {
            is ChatListFilter.Archive -> tdRepo.loadArchiveChats()
            // Hidden also surfaces hidden archived chats, so make sure the
            // archive list is loaded too.
            is ChatListFilter.Hidden -> tdRepo.loadArchiveChats()
            is ChatListFilter.Folder -> tdRepo.loadFolderChats(filter.folderId)
            else -> Unit
        }
    }

    fun setChatsSearchQuery(query: String) {
        chatsSearchQuery.value = query
        globalSearchJob?.cancel()
        if (query.trim().length >= 2) {
            globalSearchJob = viewModelScope.launch {
                delay(350)
                tdRepo.searchGlobal(query)
            }
        } else {
            tdRepo.searchGlobal("")
        }
    }

    // Message actions
    fun sendTextMessage(
        chatId: Long,
        text: String,
        replyToMessageId: Long? = null,
        disableNotification: Boolean = false,
        scheduleEpochSec: Int = 0
    ) {
        tdRepo.sendTextMessage(
            chatId = chatId,
            rawText = text,
            replyToMessageId = replyToMessageId,
            disableNotification = disableNotification,
            scheduleEpochSec = scheduleEpochSec,
            onError = { err -> snackbarMessage.value = err }
        )
    }

    fun editMessage(chatId: Long, messageId: Long, newText: String, isCaption: Boolean) {
        tdRepo.editMessageText(chatId, messageId, newText, isCaption) { err ->
            snackbarMessage.value = err ?: "ההודעה עודכנה"
        }
    }

    fun forwardMessages(fromChatId: Long, toChatId: Long, messageIds: LongArray, sendCopy: Boolean) {
        tdRepo.forwardMessages(fromChatId, toChatId, messageIds, sendCopy) { err ->
            snackbarMessage.value = err ?: "ההודעה הועברה ל-${getChatTitle(toChatId)}"
        }
    }

    fun deleteMessages(chatId: Long, messageIds: LongArray, revoke: Boolean) {
        tdRepo.deleteMessages(chatId, messageIds, revoke) { err ->
            snackbarMessage.value = err ?: "ההודעות נמחקו"
        }
    }

    fun pinOrUnpinMessage(chatId: Long, messageId: Long, unpin: Boolean) {
        tdRepo.pinOrUnpinMessage(chatId, messageId, unpin) { err ->
            snackbarMessage.value = err ?: if (unpin) "הנעיצה בוטלה" else "הודעה ננעצה"
        }
    }

    fun toggleMessageReaction(chatId: Long, messageId: Long, emoji: String, currentlyChosen: Boolean) {
        tdRepo.toggleMessageReaction(chatId, messageId, emoji, currentlyChosen) { err ->
            snackbarMessage.value = err
        }
    }

    fun getMessageProperties(chatId: Long, messageId: Long, onLoaded: (MessageActionCapabilities) -> Unit) {
        tdRepo.getMessageProperties(chatId, messageId, onLoaded)
    }

    fun reportMessages(
        chatId: Long,
        optionId: ByteArray,
        messageIds: LongArray,
        text: String,
        onPrompt: (ReportPromptUi) -> Unit
    ) {
        tdRepo.reportMessages(chatId, optionId, messageIds, text) { prompt, msg ->
            if (prompt != null) {
                onPrompt(prompt)
            } else if (msg != null) {
                snackbarMessage.value = msg
            }
        }
    }

    fun downloadFile(fileId: Int) {
        // User-initiated downloads go through the download manager
        // (queue, pause/resume, priority); fall back to a direct request.
        if (tdRepo.enqueueManagedDownload(fileId, "קובץ $fileId") == null) tdRepo.downloadFile(fileId)
    }

    fun resendFailedMessage(chatId: Long, messageId: Long) {
        tdRepo.resendFailedMessage(chatId, messageId) { err ->
            if (err != null) snackbarMessage.value = err
        }
    }

    fun cancelMessageUpload(chatId: Long, messageId: Long, fileId: Int) {
        tdRepo.cancelMessageUpload(chatId, messageId, fileId) { err ->
            snackbarMessage.value = err ?: "ההעלאה בוטלה"
        }
    }

    fun saveMediaToDevice(media: MediaPreviewUi) {
        tdRepo.saveMediaToDevice(media) { msg ->
            snackbarMessage.value = msg
        }
    }

    fun searchInsideChat(chatId: Long, query: String) = tdRepo.searchInsideChat(chatId, query)
    fun clearChatSearch() = tdRepo.clearChatSearch()

    // Translation & Polls
    fun translateMessage(message: ChatMessageUi) {
        val state = uiState.value
        val targetLang = state.prefs.selectedLanguageId.ifBlank { "he" }
        viewModelScope.launch {
            val res = translationManager.translateMessage(
                message = message,
                targetLangRaw = targetLang,
                isAuto = false,
                doNotTranslateLanguages = state.prefs.doNotTranslateLanguages
            )
            if (res is MessageTranslationUiState.AlreadyTargetLanguage) {
                snackbarMessage.value = "ההודעה כבר ב${res.targetLanguageName}"
            } else if (res is MessageTranslationUiState.Error) {
                snackbarMessage.value = res.message
            }
        }
    }

    fun autoTranslateMessages(chatId: Long, messages: List<ChatMessageUi>) {
        val state = uiState.value
        val enabled = state.prefs.autoTranslatePerChat[chatId] ?: state.prefs.autoTranslateForeign
        if (!enabled) return
        val targetLang = state.prefs.selectedLanguageId.ifBlank { "he" }
        val doNotTranslate = state.prefs.doNotTranslateLanguages
        val candidates = messages
            .asSequence()
            .filter { ZixTranslationManager.hasTranslatableContent(it) }
            .filter { translationManager.getCachedState(it, targetLang) == null }
            .take(15)
            .toList()
        if (candidates.isEmpty()) return
        viewModelScope.launch {
            candidates.forEach { msg ->
                translationManager.translateMessage(
                    message = msg,
                    targetLangRaw = targetLang,
                    isAuto = true,
                    doNotTranslateLanguages = doNotTranslate
                )
            }
        }
    }

    fun toggleTranslationVisibility(chatId: Long, messageId: Long) {
        translationManager.toggleShowTranslation(chatId, messageId)
    }

    fun setAutoTranslateForeign(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setAutoTranslateForeign(enabled) }
    }

    fun toggleDoNotTranslateLanguage(langCode: String) {
        viewModelScope.launch { prefsRepo.toggleDoNotTranslateLanguage(langCode) }
    }

    fun setChatAutoTranslateOverride(chatId: Long, enabled: Boolean?) {
        viewModelScope.launch { prefsRepo.setChatAutoTranslateOverride(chatId, enabled) }
    }

    fun votePoll(chatId: Long, messageId: Long, optionIndex: Int, currentOptions: List<com.example.data.tdlib.PollOptionUi>, allowsMultiple: Boolean) {
        val nextIds = if (allowsMultiple) {
            val existing = currentOptions.mapIndexedNotNull { idx, opt -> if (opt.isChosen) idx else null }.toMutableSet()
            if (existing.contains(optionIndex)) existing.remove(optionIndex) else existing.add(optionIndex)
            existing.toIntArray()
        } else {
            val clickedAlready = currentOptions.getOrNull(optionIndex)?.isChosen == true
            if (clickedAlready) intArrayOf() else intArrayOf(optionIndex)
        }
        tdRepo.votePoll(chatId, messageId, nextIds) { err ->
            if (err != null) snackbarMessage.value = err
        }
    }

    // Phase 3: Media, Voice, Stickers & GIFs
    fun loadStickersAndGifs() {
        mediaRepo.loadInstalledStickerSets { sets -> _stickerSets.value = sets }
        mediaRepo.loadSavedAnimations { anims -> _savedGifs.value = anims }
    }

    fun sendQueuedAttachment(
        chatId: Long,
        attachment: QueuedAttachment,
        caption: String,
        sendAsFile: Boolean,
        silent: Boolean,
        scheduleEpochSec: Int,
        replyToMessageId: Long?,
        viewOnceTimerSec: Int? = null
    ) {
        val isPrivate = getChatSummary(chatId)?.isPrivateChat == true
        val selfDestruct = if (isPrivate && viewOnceTimerSec != null) {
            if (viewOnceTimerSec <= 0) {
                org.drinkless.tdlib.TdApi.MessageSelfDestructTypeImmediately()
            } else {
                org.drinkless.tdlib.TdApi.MessageSelfDestructTypeTimer(viewOnceTimerSec)
            }
        } else null

        val effectiveKind = if (sendAsFile && attachment.kind != PendingAttachmentKind.VIDEO_NOTE && selfDestruct == null) {
            PendingAttachmentKind.DOCUMENT
        } else {
            attachment.kind
        }
        val onDone: (String?) -> Unit = { err ->
            if (err != null) snackbarMessage.value = err
        }
        when (effectiveKind) {
            PendingAttachmentKind.PHOTO -> mediaRepo.sendPhoto(
                chatId, attachment.localPath, caption, attachment.width, attachment.height,
                replyToMessageId, silent, scheduleEpochSec, selfDestruct, onDone
            )
            PendingAttachmentKind.VIDEO -> mediaRepo.sendVideo(
                chatId, attachment.localPath, caption, attachment.durationSec, attachment.width, attachment.height,
                replyToMessageId, silent, scheduleEpochSec, selfDestruct, onDone
            )
            PendingAttachmentKind.VIDEO_NOTE -> mediaRepo.sendVideoNote(
                chatId, attachment.localPath, attachment.durationSec.coerceAtLeast(1),
                minOf(attachment.width, attachment.height).takeIf { it > 0 } ?: 384,
                replyToMessageId, silent, scheduleEpochSec, selfDestruct, onDone
            )
            PendingAttachmentKind.AUDIO -> mediaRepo.sendAudio(
                chatId, attachment.localPath, caption, attachment.displayName,
                attachment.durationSec, replyToMessageId, silent, scheduleEpochSec, onDone
            )
            PendingAttachmentKind.DOCUMENT -> mediaRepo.sendDocument(
                chatId, attachment.localPath, caption, replyToMessageId, silent, scheduleEpochSec, onDone
            )
        }
    }

    fun openViewOnceContent(chatId: Long, messageId: Long) {
        tdRepo.openViewOnceContent(chatId, messageId)
    }

    fun markViewOnceViewerClosed(chatId: Long, messageId: Long) {
        tdRepo.markViewOnceViewerClosed(chatId, messageId)
    }

    fun sendVoiceNote(
        chatId: Long,
        voice: RecordedVoiceResult,
        replyToMessageId: Long?,
        isViewOnce: Boolean = false,
        silent: Boolean = false,
        scheduleEpochSec: Int = 0
    ) {
        val isPrivate = getChatSummary(chatId)?.isPrivateChat == true
        val selfDestruct = if (isViewOnce && isPrivate) {
            org.drinkless.tdlib.TdApi.MessageSelfDestructTypeImmediately()
        } else null
        tdRepo.registerTempUploadPath(voice.filePath)
        mediaRepo.sendVoiceNote(
            chatId = chatId,
            localPath = voice.filePath,
            durationSec = voice.durationSec,
            waveform = voice.waveform,
            replyToMessageId = replyToMessageId,
            silent = silent,
            scheduleEpochSec = scheduleEpochSec,
            selfDestructType = selfDestruct
        ) { err ->
            if (err != null) snackbarMessage.value = err
        }
    }

    fun sendLocation(chatId: Long, lat: Double, lon: Double, replyToMessageId: Long?) {
        mediaRepo.sendLocation(chatId, lat, lon, replyToMessageId) { err ->
            snackbarMessage.value = err ?: "המיקום נשלח"
        }
    }

    fun sendContact(chatId: Long, contact: ContactUi, replyToMessageId: Long?) {
        mediaRepo.sendContact(chatId, contact, replyToMessageId) { err ->
            snackbarMessage.value = err ?: "איש הקשר נשלח"
        }
    }

    fun sendSticker(chatId: Long, sticker: StickerUi, replyToMessageId: Long?) {
        if (sticker.fileId <= 0) return
        mediaRepo.sendSticker(chatId, sticker.fileId, sticker.emoji, replyToMessageId) { err ->
            if (err != null) snackbarMessage.value = err
        }
    }

    fun sendStickerFile(chatId: Long, localPath: String) {
        mediaRepo.sendStickerFile(chatId, localPath) { err ->
            if (err != null) snackbarMessage.value = err
        }
    }

    fun setChat3dEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setChat3dEnabled(enabled) }
    }

    fun sendSavedGif(chatId: Long, gif: SavedGifUi, replyToMessageId: Long?) {
        if (gif.fileId <= 0) return
        mediaRepo.sendSavedAnimation(chatId, gif, replyToMessageId) { err ->
            if (err != null) snackbarMessage.value = err
        }
    }

    fun toggleVoicePlayback(messageId: Long, media: MediaPreviewUi) {
        val local = media.localPath
        if (media.isDownloaded && !local.isNullOrBlank()) {
            audioPlayback.togglePlay(messageId, local) { err ->
                snackbarMessage.value = err
            }
        } else if (media.fileId > 0) {
            tdRepo.downloadFile(media.fileId, priority = 32)
            snackbarMessage.value = "מוריד קובץ שמע..."
        }
    }

    fun toggleVoicePreview(localPath: String) {
        audioPlayback.togglePlay(-999L, localPath) { err ->
            snackbarMessage.value = err
        }
    }

    fun stopAudioPlayback() {
        audioPlayback.stop()
    }

    fun cyclePlaybackSpeed() = audioPlayback.cycleSpeed()

    // Chat list actions
    fun toggleChatPinned(chat: ChatSummary) {
        tdRepo.toggleChatPinned(chat.id, !chat.isPinned) { err ->
            snackbarMessage.value = err ?: if (!chat.isPinned) "הצ’אט ננעץ" else "הנעיצה הוסרה"
        }
    }

    fun toggleChatMuted(chat: ChatSummary) {
        tdRepo.toggleChatMuted(chat.id, !chat.isMuted) { err ->
            snackbarMessage.value = err ?: if (!chat.isMuted) "הצ’אט הושתק" else "ההשתקה בוטלה"
        }
    }

    fun toggleChatReadUnread(chat: ChatSummary) {
        val currentlyUnread = chat.unreadCount > 0 || chat.isMarkedAsUnread
        tdRepo.toggleChatReadState(chat.id, currentlyUnread) { err ->
            snackbarMessage.value = err ?: if (currentlyUnread) "סומן כנקרא" else "סומן כלא נקרא"
        }
    }

    fun toggleChatArchived(chat: ChatSummary) {
        tdRepo.toggleChatArchived(chat.id, !chat.isArchived) { err ->
            snackbarMessage.value = err ?: if (!chat.isArchived) "הועבר לארכיון" else "הוחזר מהארכיון"
        }
    }

    /**
     * Hide/show a chat locally. Hiding only affects this app's chat list
     * (prefs.hiddenChatIds): the chat disappears from every tab except
     * "מוסתרים", where a long-press shows it again. Nothing changes on
     * Telegram's side.
     */
    fun toggleHiddenChat(chat: ChatSummary) {
        val currentlyHidden = chat.id in uiState.value.prefs.hiddenChatIds
        viewModelScope.launch {
            prefsRepo.setChatHidden(chat.id, !currentlyHidden)
        }
        snackbarMessage.value = if (!currentlyHidden) {
            "הצ’אט הוסתר — אפשר להציג אותו בטאב מוסתרים"
        } else {
            "הצ’אט הוצג שוב"
        }
    }

    /**
     * Ghost read: open/read chats without sending the read receipt.
     * Applied to tdRepo immediately and persisted in prefs; the init
     * collector re-applies the persisted value after a restart.
     */
    fun setGhostReadMode(enabled: Boolean) {
        tdRepo.setGhostReadMode(enabled)
        viewModelScope.launch {
            prefsRepo.setGhostReadMode(enabled)
        }
        snackbarMessage.value = if (enabled) {
            "קריאה שקטה הופעלה — הצד השני לא יראה שראית"
        } else {
            "קריאה שקטה כובתה"
        }
    }

    fun addChatToFolder(chatId: Long, folder: ChatFolderTab) {
        tdRepo.addChatToFolder(chatId, folder.id) { err ->
            snackbarMessage.value = err ?: "נוסף לתיקייה ${folder.title}"
        }
    }

    fun deleteChat(chatId: Long, revoke: Boolean) {
        tdRepo.deleteChatHistoryAndRemove(chatId, revoke) { err ->
            snackbarMessage.value = err ?: "הצ’אט נמחק"
        }
    }

    fun setContactsSearchQuery(query: String) {
        contactsSearchQuery.value = query
    }

    fun toggleContactsSearchExpanded() {
        contactsSearchExpanded.value = !contactsSearchExpanded.value
        if (!contactsSearchExpanded.value) contactsSearchQuery.value = ""
    }

    fun setFeaturesSearchQuery(query: String) {
        featuresSearchQuery.value = query
    }

    fun toggleFeature(index: Int, enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setFeatureEnabled(index, enabled)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            prefsRepo.setThemeMode(mode)
        }
    }

    fun toggleQrSheet() {
        showQrSheet.value = !showQrSheet.value
    }

    fun dismissQrSheet() {
        showQrSheet.value = false
    }

    fun registerDemoWallet() {
        if (isWalletCreating.value) return
        viewModelScope.launch {
            isWalletCreating.value = true
            delay(700)
            prefsRepo.setWalletRegistered(true)
            isWalletCreating.value = false
            snackbarMessage.value = "ארנק ההדגמה של Zix מוכן (₪0.00, הדגמה בלבד)"
        }
    }

    fun showDemoMessage(message: String) {
        snackbarMessage.value = message
    }

    fun clearSnackbar() {
        snackbarMessage.value = null
    }

    fun requestQrLogin() = tdRepo.requestQrLogin()
    fun switchToPhoneLogin() = tdRepo.switchToPhoneChoice()
    fun submitPhoneNumber(phone: String) = tdRepo.submitPhoneNumber(phone)
    fun submitAuthCode(code: String) = tdRepo.submitAuthCode(code)
    fun resendAuthCode() = tdRepo.resendAuthCode()
    fun submitEmailAddress(email: String) = tdRepo.submitEmailAddress(email)
    fun submitEmailCode(code: String) = tdRepo.submitEmailCode(code)
    fun submitGoogleEmailIdToken(idToken: String) = tdRepo.submitGoogleEmailIdToken(idToken)
    fun fetchGoogleIdClientId(onResult: (String?) -> Unit) = tdRepo.fetchGoogleIdClientId(onResult)
    fun resetEmailAddress() = tdRepo.resetEmailAddress()
    fun submitPassword(password: String) = tdRepo.submitPassword(password)
    fun registerUser(firstName: String, lastName: String) = tdRepo.registerUser(firstName, lastName)
    fun reportClientAuthError(hebrewMessage: String, rawError: String?) = tdRepo.reportClientAuthError(hebrewMessage, rawError)
    fun clearAuthError() = tdRepo.clearAuthError()

    fun logOut() {
        showQrSheet.value = false
        globalSearchJob?.cancel()
        chatsSearchQuery.value = ""
        contactsSearchQuery.value = ""
        audioPlayback.stop()
        when (val current = currentScreen.value) {
            is ZixScreen.ChatDetail -> tdRepo.closeChat(current.chatId)
            is ZixScreen.ChatInfo -> {
                tdRepo.closeChat(current.chatId)
                groupAdminRepo.clearState()
            }
            is ZixScreen.ChannelComments -> tdRepo.closeChannelComments()
            else -> Unit
        }
        currentScreen.value = ZixScreen.MainTab(ZixTab.CHATS)
        translationManager.clearAll()
        silverHandledTgId = 0L
        silverHandledPhone = ""
        silverRetryJob?.cancel()
        silverRetryAttempt = 0
        tdRepo.logOut()
    }

    fun clearEditErrors() {
        _profileEditError.value = null
        tdRepo.endPhotoUpload(null)
    }

    fun updateProfile(firstName: String, lastName: String, bio: String) {
        _profileEditError.value = null
        tdRepo.updateProfileDetails(firstName, lastName, bio) { err ->
            _profileEditError.value = err
            snackbarMessage.value = err ?: "פרטי הפרופיל עודכנו"
        }
    }

    fun updateProfilePhotoCropped(localPath: String) {
        _profileEditError.value = null
        tdRepo.updateProfilePhoto(localPath) { err ->
            snackbarMessage.value = err ?: "תמונת הפרופיל עודכנה"
        }
    }

    fun deleteProfilePhoto() {
        _profileEditError.value = null
        tdRepo.deleteCurrentProfilePhoto { err ->
            if (err != null) _profileEditError.value = err
            snackbarMessage.value = err ?: "תמונת הפרופיל הוסרה"
        }
    }

    fun updateProfilePhotoFromUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            val tempFile = withContext(Dispatchers.IO) {
                runCatching {
                    val out = File(context.cacheDir, "zix_profile_upload_${System.currentTimeMillis()}.jpg")
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        out.outputStream().use { output -> input.copyTo(output, bufferSize = 256 * 1024) }
                    }
                    out.absolutePath
                }.getOrNull()
            }
            if (tempFile == null) {
                snackbarMessage.value = "לא ניתן לקרוא את התמונה שנבחרה"
                return@launch
            }
            updateProfilePhotoCropped(tempFile)
        }
    }

    // Phase 4: Profile extras, Chat appearance, Privacy, Devices, Notifications, Storage, Folders, Language, Passcode
    fun updateUsername(username: String) {
        _profileEditError.value = null
        settingsRepo.setUsername(username) { err ->
            _profileEditError.value = err
            snackbarMessage.value = err ?: "שם המשתמש עודכן"
        }
    }

    fun updateBirthdate(day: Int, month: Int, year: Int) {
        _profileEditError.value = null
        settingsRepo.setBirthdate(day, month, year) { err ->
            _profileEditError.value = err
            snackbarMessage.value = err ?: if (day > 0) "תאריך הלידה עודכן" else "תאריך הלידה הוסר"
        }
    }

    fun requestPhoneNumberChangeCode(newPhone: String, onResult: (String?) -> Unit) =
        settingsRepo.requestPhoneNumberChangeCode(newPhone, onResult)

    fun verifyPhoneNumberChangeCode(code: String, onDone: (String?) -> Unit) =
        settingsRepo.verifyPhoneNumberChangeCode(code, onDone)

    fun setChatWallpaper(id: Int) {
        viewModelScope.launch {
            prefsRepo.setChatWallpaperId(id)
            if (id >= 0) {
                prefsRepo.setCustomWallpaperPath("")
                prefsRepo.setBackgroundType(ZixBackgroundType.NONE)
            }
        }
    }

    fun setCustomWallpaperFromUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            val savedPath = withContext(Dispatchers.IO) {
                runCatching {
                    val dir = File(context.filesDir, "wallpapers").apply { mkdirs() }
                    dir.listFiles()?.forEach { old -> old.delete() }
                    val out = File(dir, "custom_chat_wallpaper_${System.currentTimeMillis()}.jpg")
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        out.outputStream().use { output -> input.copyTo(output, bufferSize = 256 * 1024) }
                    }
                    if (out.exists() && out.length() > 0L) out.absolutePath else null
                }.getOrNull()
            }
            if (savedPath == null) {
                snackbarMessage.value = "לא ניתן לטעון את התמונה לטפט"
                return@launch
            }
            prefsRepo.setCustomWallpaperPath(savedPath)
            prefsRepo.setChatWallpaperId(-1)
            prefsRepo.setBackgroundType(ZixBackgroundType.IMAGE)
            snackbarMessage.value = "טפט הרקע עודכן"
        }
    }

    fun setBackgroundType(type: ZixBackgroundType) {
        viewModelScope.launch { prefsRepo.setBackgroundType(type) }
    }

    fun setBackgroundScope(scope: ZixBackgroundScope) {
        viewModelScope.launch { prefsRepo.setBackgroundScope(scope) }
    }

    fun setLiveWallpaperPresetId(presetId: Int) {
        viewModelScope.launch { prefsRepo.setLiveWallpaperPresetId(presetId) }
    }

    fun setCustomBackgroundVideoFromUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            val savedPath = withContext(Dispatchers.IO) {
                runCatching {
                    val dir = File(context.filesDir, "video_wallpapers").apply { mkdirs() }
                    dir.listFiles()?.forEach { old -> old.delete() }
                    val out = File(dir, "bg_video_${System.currentTimeMillis()}.mp4")
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        out.outputStream().use { output -> input.copyTo(output, bufferSize = 256 * 1024) }
                    }
                    if (out.exists() && out.length() > 0L) out.absolutePath else null
                }.getOrNull()
            }
            if (savedPath == null) {
                snackbarMessage.value = "לא ניתן לטעון את הסרטון לרקע"
                return@launch
            }
            prefsRepo.setBackgroundVideoPath(savedPath)
            snackbarMessage.value = "סרטון הרקע עודכן"
        }
    }

    fun setPerChatWallpaperFromUri(context: Context, chatId: Long, uri: Uri) {
        viewModelScope.launch {
            val savedPath = withContext(Dispatchers.IO) {
                runCatching {
                    val dir = File(context.filesDir, "per_chat_wallpapers").apply { mkdirs() }
                    dir.listFiles()?.filter { it.name.startsWith("chat_${chatId}_") }?.forEach { it.delete() }
                    val out = File(dir, "chat_${chatId}_${System.currentTimeMillis()}.jpg")
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        out.outputStream().use { output -> input.copyTo(output, bufferSize = 256 * 1024) }
                    }
                    if (out.exists() && out.length() > 0L) out.absolutePath else null
                }.getOrNull()
            }
            if (savedPath == null) {
                snackbarMessage.value = "לא ניתן לטעון תמונת רקע לצ׳אט"
                return@launch
            }
            prefsRepo.setPerChatBackground(chatId, savedPath)
            snackbarMessage.value = "רקע אישי לצ׳אט נשמר"
        }
    }

    fun clearPerChatWallpaper(chatId: Long) {
        viewModelScope.launch {
            prefsRepo.setPerChatBackground(chatId, null)
            snackbarMessage.value = "הרקע האישי לצ׳אט הוסר"
        }
    }

    fun setAnimatedBubbleThemes(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setAnimatedBubbleThemes(enabled) }
    }

    fun setPerChatAccentEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setPerChatAccentEnabled(enabled) }
    }

    fun setSendButtonStyle(style: ZixSendButtonStyle) {
        viewModelScope.launch { prefsRepo.setSendButtonStyle(style) }
    }

    fun setStickerQuickSwitchEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setStickerQuickSwitchEnabled(enabled) }
    }

    fun setPerChatBackgroundEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setPerChatBackgroundEnabled(enabled) }
    }

    fun setCompactBubbleDensity(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setCompactBubbleDensity(enabled) }
    }

    fun setChatThemeColor(chatId: Long, colorIdx: Int?) {
        viewModelScope.launch { prefsRepo.setChatThemeColor(chatId, colorIdx) }
    }

    fun setChatFontScale(scale: Float) {
        viewModelScope.launch { prefsRepo.setChatFontScale(scale) }
    }

    fun setAnimationsEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setAnimationsEnabled(enabled) }
    }

    fun setInAppBrowser(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setInAppBrowser(enabled) }
    }

    fun setSendByEnter(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setSendByEnter(enabled) }
    }

    fun setNotificationPrefs(sounds: Boolean, vibration: Boolean, previews: Boolean) {
        viewModelScope.launch { prefsRepo.setNotificationPrefs(sounds, vibration, previews) }
    }

    fun setStorageMediaPrefs(autoGifs: Boolean, autoVideos: Boolean, dataSaver: Boolean) {
        viewModelScope.launch { prefsRepo.setStorageMediaPrefs(autoGifs, autoVideos, dataSaver) }
    }

    fun setStreamVideos(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setStreamVideos(enabled) }
    }

    fun setCacheLimitMb(limitMb: Int) {
        viewModelScope.launch { prefsRepo.setCacheLimitMb(limitMb) }
        val maxBytes = limitMb.toLong() * 1024L * 1024L
        settingsRepo.applyCacheSizeLimit(maxBytes) { err ->
            snackbarMessage.value = err ?: "מגבלת מטמון עודכנה ל-$limitMb MB"
            refreshStorageAndData()
        }
    }

    fun setPowerSavingMode(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setPowerSavingMode(enabled) }
    }

    // Glass sliders fire on every finger move; writing DataStore (and
    // re-rendering the root) per move makes the drag itself stutter.
    // The screens preview locally and save on drag end; this debounce
    // also covers GlassLab, which writes through the same setters.
    private val glassWriteJobs = mutableMapOf<String, Job>()

    private fun debounceGlassWrite(key: String, write: suspend () -> Unit) {
        glassWriteJobs[key]?.cancel()
        glassWriteJobs[key] = viewModelScope.launch {
            delay(300L)
            write()
        }
    }

    fun setGlassIntensity(value: Float) =
        debounceGlassWrite("intensity") { prefsRepo.setGlassIntensity(value) }

    fun setGlassRefraction(value: Float) =
        debounceGlassWrite("refraction") { prefsRepo.setGlassRefraction(value) }

    fun setGlassBlur(value: Float) =
        debounceGlassWrite("blur") { prefsRepo.setGlassBlur(value) }

    fun setGlassRim(value: Float) =
        debounceGlassWrite("rim") { prefsRepo.setGlassRim(value) }

    fun setGlassClear(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setGlassClear(enabled) }
    }

    fun setGlassPerformance(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setGlassPerformance(enabled) }
    }

    fun onAppMovedToBackground() {
        _isForeground.value = false
        val prefs = uiState.value.prefs
        if (prefs.hasPasscode && _passcodeUnlocked.value) {
            lastBackgroundElapsedMs = SystemClock.elapsedRealtime()
            backgroundLockArmed = true
        }
    }

    fun onAppReturnedToForeground() {
        _isForeground.value = true
        viewModelScope.launch {
            val st = uiState.value
            if (st.authState is AuthUiState.Ready && isGoogleConnected()) {
                sendUserHeartbeatInternal()
            }
        }
        if (!backgroundLockArmed) return
        backgroundLockArmed = false
        val prefs = uiState.value.prefs
        if (!prefs.hasPasscode || !_passcodeUnlocked.value) return
        val elapsedMs = (SystemClock.elapsedRealtime() - lastBackgroundElapsedMs).coerceAtLeast(0L)
        if (elapsedMs >= prefs.lockTimeoutSec * 1000L) {
            _passcodeUnlocked.value = false
        }
    }

    // Phase 3: Consented telemetry & reporting
    private suspend fun sendUserHeartbeatInternal(): Result<Unit> {
        val state = uiState.value
        val profile = state.profile
        if (profile.userId <= 0L) return Result.success(Unit)
        val token = firebaseRepo.fetchFcmToken()
        return firebaseRepo.reportUserOnline(
            telegramUserId = profile.userId,
            displayName = profile.fullName.ifBlank { "משתמש 2ixgram" },
            username = profile.username,
            pushToken = token,
            emailForUpdates = firebaseRepo.currentFirebaseUser()?.email
                ?.takeIf { it.isNotBlank() } ?: state.prefs.reportingEmail
        )
    }

    fun isGoogleConnected(): Boolean {
        val user = firebaseRepo.currentFirebaseUser() ?: return false
        return ZixFirebaseRulesHelper.isGoogleAccountConnected(user.email, user.isAnonymous)
    }

    /**
     * The mandatory quick Google connection. Signs in interactively
     * (replacing any anonymous silver session), then registers the
     * user in Firestore with their Google email so the admin panel
     * lists them. Only after this may the silver gate / app open.
     */
    fun connectGoogleMandatory(activity: Activity?) {
        viewModelScope.launch {
            _googleGateBusy.value = true
            _googleGateError.value = null
            if (!isGoogleConnected()) {
                if (activity == null) {
                    _googleGateBusy.value = false
                    _googleGateError.value = "לא ניתן לפתוח התחברות Google כרגע."
                    return@launch
                }
                val res = firebaseRepo.signInWithGoogleInteractive(activity)
                if (res.isFailure) {
                    _googleGateBusy.value = false
                    _googleGateError.value = res.exceptionOrNull()?.message
                        ?: "החיבור לא הושלם. נסה שוב."
                    return@launch
                }
            }
            onGoogleAccountReady()
            _googleGateBusy.value = false
            if (!isGoogleConnected()) {
                _googleGateError.value = "החשבון שנבחר לא כולל מייל. בחר חשבון Google עם מייל."
            }
        }
    }

    /**
     * Called when a Google account is (already) connected and Telegram
     * is Ready: register the user with their email for the admin
     * panel, then let the silver gate evaluate (referral counting
     * also waits for this, so referred friends register too).
     */
    fun onGoogleAccountReady() {
        if (!isGoogleConnected()) return
        // The admin must never see the silver gate: verify admin
        // automatically on every entry (previously this only ran when
        // opening the admin panel, so the admin was asked to pay/share
        // on every launch and after every update). A previously
        // verified admin uid still signed in is trusted immediately
        // for the gate; server rules still guard every admin write.
        val currentUid = firebaseRepo.currentFirebaseUser()?.uid.orEmpty()
        if (currentUid.isNotBlank() &&
            silverPrefs.getString("admin_uid", "") == currentUid
        ) {
            _isServerAdminVerified.value = true
        }
        verifyServerAdmin()
        val uid = firebaseRepo.currentFirebaseUser()?.uid.orEmpty()
        viewModelScope.launch {
            val email = firebaseRepo.currentFirebaseUser()?.email.orEmpty()
            if (email.isNotBlank()) {
                prefsRepo.setReportingConsent(prompted = true, enabled = true, email = email)
            }
            if (uiState.value.profile.userId > 0L) {
                sendUserHeartbeatInternal()
            }
            if (googleRegisteredUid != uid) {
                googleRegisteredUid = uid
                silverHandledTgId = 0L
                if (uiState.value.authState is AuthUiState.Ready) {
                    evaluateSilverAccess()
                }
            }
        }
    }

    fun approveReportingConsent(activity: Activity?, email: String) {
        viewModelScope.launch {
            _consentActionBusy.value = true
            _consentActionError.value = null
            if (firebaseRepo.currentFirebaseUser() == null) {
                if (activity == null) {
                    _consentActionBusy.value = false
                    _consentActionError.value = "לא ניתן לפתוח התחברות Google כרגע."
                    return@launch
                }
                val signInRes = firebaseRepo.signInWithGoogleInteractive(activity)
                if (signInRes.isFailure) {
                    _consentActionBusy.value = false
                    _consentActionError.value = signInRes.exceptionOrNull()?.message
                        ?: "נדרשת התחברות עם Google כדי להפעיל דיווח."
                    return@launch
                }
            }
            val cleanEmail = email.trim().take(160)
            prefsRepo.setReportingConsent(prompted = true, enabled = true, email = cleanEmail)
            val profile = uiState.value.profile
            val token = firebaseRepo.fetchFcmToken()
            val reportRes = firebaseRepo.reportUserOnline(
                telegramUserId = profile.userId,
                displayName = profile.fullName.ifBlank { "משתמש 2ixgram" },
                username = profile.username,
                pushToken = token,
                emailForUpdates = cleanEmail
            )
            _consentActionBusy.value = false
            if (reportRes.isFailure) {
                val msg = reportRes.exceptionOrNull()?.let(::friendlyFirestoreErrorHebrew)
                    ?: "שגיאה בשליחת הדיווח לשרת"
                _consentActionError.value = msg
                snackbarMessage.value = msg
            } else {
                snackbarMessage.value = "ההעדפה נשמרה. הדיווח פעיל."
            }
        }
    }

    fun declineReportingConsent() {
        viewModelScope.launch {
            _consentActionError.value = null
            prefsRepo.setReportingConsent(prompted = true, enabled = false)
            snackbarMessage.value = "האפליקציה תמשיך לעבוד כרגיל ללא דיווח"
        }
    }

    fun toggleReportingConsentFromSettings(activity: Activity?, enabled: Boolean, email: String) {
        if (enabled) {
            approveReportingConsent(activity, email)
        } else {
            viewModelScope.launch {
                _consentActionBusy.value = true
                prefsRepo.setReportingConsent(prompted = true, enabled = false, email = email)
                _consentActionBusy.value = false
                snackbarMessage.value = "דיווח השימוש כובה"
            }
        }
    }

    fun saveReportingEmail(email: String) {
        viewModelScope.launch {
            val clean = email.trim().take(160)
            prefsRepo.setReportingEmail(clean)
            if (uiState.value.prefs.reportingConsentEnabled && firebaseRepo.currentFirebaseUser() != null) {
                val res = sendUserHeartbeatInternal()
                snackbarMessage.value = if (res.isSuccess) {
                    "מייל לעדכונים נשמר וסונכרן"
                } else {
                    res.exceptionOrNull()?.let(::friendlyFirestoreErrorHebrew) ?: "נשמר מקומית (שגיאת סנכרון)"
                }
            } else {
                snackbarMessage.value = "המייל נשמר בהעדפות המקומיות"
            }
        }
    }

    fun deleteServerTelemetry() {
        viewModelScope.launch {
            _consentActionBusy.value = true
            prefsRepo.setReportingConsent(prompted = true, enabled = false)
            val res = firebaseRepo.deleteOwnUserReport()
            _consentActionBusy.value = false
            snackbarMessage.value = if (res.isSuccess) {
                "נתוני הדיווח נמחקו משרת Zix"
            } else {
                res.exceptionOrNull()?.let(::friendlyFirestoreErrorHebrew) ?: "שגיאה במחיקת הדיווח"
            }
        }
    }

    fun markAnnouncementDismissed(id: String) {
        viewModelScope.launch { prefsRepo.markAnnouncementDismissed(id) }
    }

    fun markAlertDismissed(id: String) {
        viewModelScope.launch { prefsRepo.markAlertDismissed(id) }
    }

    fun markFirstLaunchIntroShown() {
        viewModelScope.launch { prefsRepo.markFirstLaunchIntroShown() }
    }

    // ---- Silver gate actions ----

    private fun silverDecidedIds(): MutableSet<String> =
        (silverPrefs.getStringSet("decided_tg_ids", emptySet()) ?: emptySet()).toMutableSet()

    /**
     * Locally remembered grants, one per Telegram account. The old
     * single-slot cache (granted_tg_id) was overwritten whenever
     * another account was granted, and a server doc saying "none"
     * revoked the cached grant in applySilverUser — together those
     * made paid/existing users see the pay/share gate again after
     * updates, restarts and account switches.
     */
    private fun silverGrantedIds(): MutableSet<String> {
        val ids = (silverPrefs.getStringSet("granted_tg_ids", emptySet())
            ?: emptySet()).toMutableSet()
        // Migrate the legacy single-slot grant.
        val legacy = silverPrefs.getLong("granted_tg_id", 0L)
        if (legacy > 0L) ids.add(legacy.toString())
        return ids
    }

    private fun silverCachedAccess(tgId: Long): SilverAccess {
        val perAccount = silverPrefs.getString("granted_access_$tgId", null)
        if (perAccount != null) return SilverAccess.fromWire(perAccount)
        if (silverPrefs.getLong("granted_tg_id", 0L) == tgId) {
            return SilverAccess.fromWire(
                silverPrefs.getString("granted_access", null)
            )
        }
        return SilverAccess.PAID
    }

    private fun silverHasCachedGrant(tgId: Long): Boolean =
        tgId > 0L && silverGrantedIds().contains(tgId.toString())

    /**
     * Cache expiry (finding 36): a cached grant is revalidated
     * against the server at least every [SILVER_GRANT_CACHE_TTL_MS].
     * Expiry alone NEVER locks anyone out — while revalidating (or
     * offline) the cached grant keeps working; it is only dropped
     * when the server positively answers that this account has no
     * access anymore, or explicitly says "revoked". Legacy grants
     * without a timestamp get stamped on first sight, so the TTL
     * starts at the upgrade, not in the past.
     */
    private fun silverCachedGrantExpired(tgId: Long): Boolean {
        if (!silverHasCachedGrant(tgId)) return false
        val grantedAt = silverPrefs.getLong("granted_at_$tgId", 0L)
        if (grantedAt <= 0L) {
            silverPrefs.edit()
                .putLong("granted_at_$tgId", System.currentTimeMillis())
                .apply()
            return false
        }
        return System.currentTimeMillis() - grantedAt > SILVER_GRANT_CACHE_TTL_MS
    }

    private fun silverClearCachedGrant(tgId: Long) {
        if (tgId <= 0L) return
        val ids = silverGrantedIds()
        ids.remove(tgId.toString())
        val editor = silverPrefs.edit()
            .putStringSet("granted_tg_ids", ids)
            .remove("granted_access_$tgId")
            .remove("granted_at_$tgId")
        if (silverPrefs.getLong("granted_tg_id", 0L) == tgId) {
            editor.remove("granted_tg_id").remove("granted_access")
        }
        editor.apply()
    }

    private fun silverCacheGrant(tgId: Long, access: SilverAccess) {
        if (tgId <= 0L) return
        val ids = silverGrantedIds()
        ids.add(tgId.toString())
        silverPrefs.edit()
            .putStringSet("granted_tg_ids", ids)
            .putString("granted_access_$tgId", access.wire)
            .putLong("granted_at_$tgId", System.currentTimeMillis())
            // Legacy keys kept for older builds.
            .putLong("granted_tg_id", tgId)
            .putString("granted_access", access.wire)
            .apply()
    }

    private fun evaluateSilverAccess() {
        val profile = uiState.value.profile
        val tgId = profile.userId
        if (tgId <= 0L) return
        // 4.7: the mandatory Google connection comes first, for
        // existing and referred users alike; referral counting and
        // the silver gate wait until it is done.
        if (!isGoogleConnected() && !_isServerAdminVerified.value) return
        if (_isServerAdminVerified.value) {
            silverCacheGrant(tgId, SilverAccess.ADMIN)
            _silverState.value = _silverState.value.copy(
                loading = false, granted = true, access = SilverAccess.ADMIN,
                displayName = profile.fullName
            )
            return
        }
        // Cached grant: a paid/grandfathered/referral user is never
        // locked out again — not by an update, a restart, an account
        // switch or a network hiccup. We still refresh from Firestore
        // below; a stale server "none" revokes the cache only after
        // the monthly revalidation TTL, and an explicit "revoked"
        // revokes it immediately (finding 36).
        val cachedGrant = silverHasCachedGrant(tgId)
        val cachedGrantExpired = silverCachedGrantExpired(tgId)
        if (cachedGrant) {
            _silverState.value = _silverState.value.copy(
                loading = false, granted = true,
                access = silverCachedAccess(tgId)
            )
        } else if (silverHandledTgId != tgId) {
            // Unknown account: show "checking", never the pay gate,
            // until Firestore/subscriber lookup has answered.
            _silverState.value = _silverState.value.copy(
                loading = true, granted = false, error = null
            )
        }
        // Re-run when the profile phone arrives/changes after the first
        // check: the subscriber lookup must not stay stuck on the empty
        // phone from before the profile finished loading.
        val normalizedPhone = SilverLogic.normalizePhone(profile.phone)
        if (silverHandledTgId == tgId && silverHandledPhone == normalizedPhone) return
        silverHandledTgId = tgId
        silverHandledPhone = normalizedPhone
        val decided = silverDecidedIds()
        val grandfather = SilverLogic.shouldGrandfather(
            firstObservedAuthWasReady = silverFirstSettledAuthWasReady == true,
            alreadyDecided = decided.contains(tgId.toString())
        )
        silverEvalJob?.cancel()
        silverEvalJob = viewModelScope.launch(Dispatchers.IO) {
            silverRepo.ensureActor()
            // A pending referral code counts only now, after a real
            // Telegram login succeeded — never on share-button tap.
            countPendingSilverReferral(tgId, profile.fullName)
            // A network failure is NOT "no such user / not a subscriber":
            // on failure the decision is not locked in and we retry,
            // instead of showing a payer the pay gate on a weak network.
            val existingRes = silverRepo.fetchUserResult(tgId)
            val existing = existingRes.getOrNull()
            // Paid subscriber recognised by the phone on the Telegram
            // profile: access opens without entering/paying again,
            // even if this account's silver doc still says "none".
            // Fresh cache: skip the subscriber lookup. Expired cache:
            // revalidate it too, so a payer whose doc still says
            // "none" is re-confirmed by phone instead of locked out.
            val subscriberRes = if (cachedGrant && !cachedGrantExpired) {
                Result.success(false)
            } else {
                silverRepo.isSubscriberPhoneResult(profile.phone)
            }
            val subscriber = subscriberRes.getOrDefault(false)
            val lookupFailed = existingRes.isFailure || subscriberRes.isFailure
            if (!lookupFailed) silverRetryAttempt = 0
            if (existing != null && existing.access == SilverAccess.REVOKED &&
                !_isServerAdminVerified.value
            ) {
                // Explicit server revocation: drop the local grant.
                silverClearCachedGrant(tgId)
                applySilverUser(existing, profile.fullName)
            } else if (subscriber) {
                silverCacheGrant(tgId, SilverAccess.PAID)
                if (existing != null) {
                    applySilverUser(
                        existing.copy(access = SilverAccess.PAID),
                        profile.fullName
                    )
                } else {
                    _silverState.value = _silverState.value.copy(
                        loading = false, granted = true,
                        access = SilverAccess.PAID,
                        displayName = profile.fullName,
                        message = "המספר שלך רשום כמנוי — הגישה פתוחה, בלי תשלום נוסף."
                    )
                }
            } else if (existing != null &&
                SilverLogic.isAccessGranted(existing.access, existing.referralCount)
            ) {
                applySilverUser(existing, profile.fullName)
            } else if (cachedGrantExpired && !lookupFailed && existing != null &&
                silverCachedAccess(tgId) != SilverAccess.ADMIN && !grandfather
            ) {
                // Monthly revalidation positively answered: this
                // account has no server access and the phone is not a
                // subscriber, so the cached grant finally expires.
                // (Offline / lookup failure keeps the grant — below.)
                silverClearCachedGrant(tgId)
                applySilverUser(existing, profile.fullName)
            } else if (lookupFailed && cachedGrant) {
                // Expired cache but no server answer: keep access,
                // revalidate again on the next trigger/launch.
                silverHandledTgId = 0L
                silverHandledPhone = ""
            } else if (lookupFailed && !grandfather && !cachedGrant) {
                // No answer from the server: stay on "checking", do not
                // mark the account decided, and retry automatically.
                silverHandledTgId = 0L
                silverHandledPhone = ""
                _silverState.value = _silverState.value.copy(
                    loading = true, granted = false,
                    displayName = profile.fullName,
                    error = "אין חיבור לשרת כרגע — בודק את הגישה שוב…"
                )
                scheduleSilverRetry(tgId)
            } else if (existing != null && !grandfather) {
                applySilverUser(existing, profile.fullName)
            } else if (grandfather) {
                // Existing user transition: grant immediately, register
                // silently (for a personal link) when we have a phone.
                decided.add(tgId.toString())
                silverPrefs.edit().putStringSet("decided_tg_ids", decided).apply()
                silverCacheGrant(tgId, SilverAccess.GRANDFATHERED)
                _silverState.value = _silverState.value.copy(
                    loading = false, granted = true,
                    access = SilverAccess.GRANDFATHERED,
                    displayName = profile.fullName,
                    message = "משתמש קיים — הגישה לגרסת הכסף פתוחה לך בלי תשלום."
                )
                if (SilverLogic.isValidPhone(SilverLogic.normalizePhone(profile.phone))) {
                    silverRepo.register(
                        tgId, profile.fullName, profile.username,
                        profile.phone, grandfathered = true
                    ).onSuccess { applySilverUser(it, profile.fullName) }
                }
            } else {
                decided.add(tgId.toString())
                silverPrefs.edit().putStringSet("decided_tg_ids", decided).apply()
                if (!cachedGrant && !_isServerAdminVerified.value) {
                    _silverState.value = _silverState.value.copy(
                        loading = false, granted = false,
                        displayName = profile.fullName,
                        referredByName = silverPrefs.getString("pending_ref_name", "").orEmpty()
                    )
                }
            }
            observeSilverUser(tgId, profile.fullName)
        }
    }

    private fun observeSilverUser(tgId: Long, fallbackName: String) {
        silverObserveJob?.cancel()
        silverObserveJob = viewModelScope.launch(Dispatchers.IO) {
            silverRepo.observeUser(tgId).catch { }.collect { user ->
                if (user != null) applySilverUser(user, fallbackName)
            }
        }
    }

    private fun applySilverUser(user: SilverUserDoc, fallbackName: String) {
        val serverGranted =
            SilverLogic.isAccessGranted(user.access, user.referralCount)
        // Explicit revocation is the one server answer that clears
        // the local grant immediately (refund / abuse). A plain
        // stale "none" still cannot bring the pay gate back inside
        // the cache TTL.
        val revoked = user.access == SilverAccess.REVOKED &&
            !_isServerAdminVerified.value
        if (revoked) silverClearCachedGrant(user.telegramUserId)
        val granted = !revoked && (serverGranted ||
            _isServerAdminVerified.value ||
            silverHasCachedGrant(user.telegramUserId))
        if (serverGranted) silverCacheGrant(user.telegramUserId, user.access)
        _silverState.value = _silverState.value.copy(
            loading = false,
            granted = granted,
            access = when {
                _isServerAdminVerified.value -> SilverAccess.ADMIN
                serverGranted -> user.access
                granted -> silverCachedAccess(user.telegramUserId)
                else -> user.access
            },
            code = user.code,
            referralCount = user.referralCount,
            phoneMasked = user.phoneMasked,
            displayName = user.displayName.ifBlank { fallbackName }
        )
    }

    private suspend fun countPendingSilverReferral(tgId: Long, friendName: String) {
        val code = silverPrefs.getString("pending_ref_code", "").orEmpty()
        if (code.isBlank()) return
        if (silverPrefs.getString("counted_ref_code", "") == code) return
        val res = silverRepo.countReferral(code, tgId, friendName)
        if (res.isSuccess) {
            silverPrefs.edit()
                .putString("counted_ref_code", code)
                .remove("pending_ref_code")
                .apply()
            _silverState.value = _silverState.value.copy(
                referredByName = res.getOrDefault(""),
                message = "ההתחברות שלך נספרה לחבר שהזמין אותך. תודה!"
            )
        }
        // On failure (already counted / same device / bad code) keep the
        // pending code only for a manual retry; do not block the gate.
    }

    fun onSilverDeepLink(url: String) {
        val code = SilverLogic.parseRefCode(url)
        if (code.isBlank()) return
        silverPrefs.edit().putString("pending_ref_code", code).apply()
        _silverState.value = _silverState.value.copy(
            message = "קוד החבר נשמר — הוא ייספר אחרי התחברות מוצלחת לטלגרם."
        )
        if (uiState.value.authState is AuthUiState.Ready) {
            silverHandledTgId = 0L
            evaluateSilverAccess()
        }
    }

    fun registerSilver(phoneRaw: String) {
        val profile = uiState.value.profile
        if (profile.userId <= 0L) return
        if (!SilverLogic.isValidPhone(SilverLogic.normalizePhone(phoneRaw))) {
            _silverState.value = _silverState.value.copy(error = "מספר הטלפון לא תקין")
            return
        }
        _silverState.value = _silverState.value.copy(busy = true, error = null)
        viewModelScope.launch(Dispatchers.IO) {
            silverRepo.ensureActor()
            val res = silverRepo.register(
                profile.userId, profile.fullName, profile.username,
                phoneRaw, grandfathered = false
            )
            _silverState.value = _silverState.value.copy(busy = false)
            res.onSuccess { user ->
                applySilverUser(user, profile.fullName)
                _silverState.value = _silverState.value.copy(
                    message = "נרשמת! שתף את הקישור האישי לשלושה חברים שיתחברו, או שלם 4 ש\"ח."
                )
            }.onFailure { err ->
                _silverState.value = _silverState.value.copy(
                    error = err.message ?: "הרישום נכשל, נסה שוב"
                )
            }
        }
    }

    fun enterSilverReferralCode(codeRaw: String) {
        val code = SilverLogic.parseRefCode(codeRaw)
        if (!SilverLogic.isValidCode(code)) {
            _silverState.value = _silverState.value.copy(error = "הקוד לא תקין")
            return
        }
        silverPrefs.edit().putString("pending_ref_code", code).apply()
        val profile = uiState.value.profile
        if (profile.userId <= 0L) return
        _silverState.value = _silverState.value.copy(busy = true, error = null)
        viewModelScope.launch(Dispatchers.IO) {
            silverRepo.ensureActor()
            countPendingSilverReferral(profile.userId, profile.fullName)
            _silverState.value = _silverState.value.copy(busy = false)
        }
    }

    fun requestSilverPayment(method: String, senderPhone: String = "") {
        val profile = uiState.value.profile
        val st = _silverState.value
        if (profile.userId <= 0L) return
        if (st.code.isBlank()) {
            _silverState.value = st.copy(error = "קודם רשום מספר טלפון כדי שנדע למי לאשר")
            return
        }
        _silverState.value = st.copy(busy = true, error = null)
        viewModelScope.launch(Dispatchers.IO) {
            silverRepo.ensureActor()
            val user = SilverUserDoc(
                telegramUserId = profile.userId,
                code = st.code,
                displayName = st.displayName.ifBlank { profile.fullName },
                username = profile.username,
                phoneMasked = st.phoneMasked,
                referralCount = st.referralCount,
                access = st.access
            )
            val res = silverRepo.requestPayment(user, method, senderPhone)
            _silverState.value = _silverState.value.copy(busy = false)
            res.onSuccess {
                _silverState.value = _silverState.value.copy(
                    pendingPayment = true,
                    message = "בקשת האישור נשלחה. אחרי שנועם יאשר את התשלום הגישה תיפתח אוטומטית."
                )
            }.onFailure { err ->
                _silverState.value = _silverState.value.copy(
                    error = err.message ?: "שליחת הבקשה נכשלה, נסה שוב"
                )
            }
        }
    }

    fun refreshSilverAccess() {
        silverHandledTgId = 0L
        silverHandledPhone = ""
        silverRetryAttempt = 0
        silverRetryJob?.cancel()
        _silverState.value = _silverState.value.copy(loading = true, error = null)
        evaluateSilverAccess()
    }

    private fun scheduleSilverRetry(tgId: Long) {
        silverRetryJob?.cancel()
        silverRetryAttempt += 1
        if (silverRetryAttempt > 5) {
            // Give up auto-retrying: show the gate with the error and the
            // manual refresh / paid-phone entry. Still not "decided".
            _silverState.value = _silverState.value.copy(
                loading = false,
                error = "לא הצלחנו לבדוק את הגישה. בדוק חיבור ולחץ רענן."
            )
            return
        }
        val delayMs = (4_000L * silverRetryAttempt).coerceAtMost(20_000L)
        silverRetryJob = viewModelScope.launch {
            delay(delayMs)
            if (uiState.value.profile.userId == tgId &&
                uiState.value.authState is AuthUiState.Ready &&
                !_silverState.value.granted
            ) {
                evaluateSilverAccess()
            }
        }
    }

    /**
     * "Already paid from another number?" — the subscriber check normally
     * runs on the Telegram profile phone only; this lets a payer enter
     * the number they actually paid from, at any time.
     */
    fun checkSilverPaidPhone(phoneRaw: String) {
        val profile = uiState.value.profile
        if (profile.userId <= 0L) return
        if (!SilverLogic.isValidPhone(SilverLogic.normalizePhone(phoneRaw))) {
            _silverState.value = _silverState.value.copy(error = "מספר הטלפון לא תקין")
            return
        }
        _silverState.value = _silverState.value.copy(busy = true, error = null)
        viewModelScope.launch(Dispatchers.IO) {
            silverRepo.ensureActor()
            val res = silverRepo.isSubscriberPhoneResult(phoneRaw)
            _silverState.value = _silverState.value.copy(busy = false)
            when {
                res.isFailure -> _silverState.value = _silverState.value.copy(
                    error = "אין חיבור לשרת כרגע — נסה שוב בעוד רגע"
                )
                res.getOrDefault(false) -> {
                    silverCacheGrant(profile.userId, SilverAccess.PAID)
                    _silverState.value = _silverState.value.copy(
                        loading = false, granted = true,
                        access = SilverAccess.PAID,
                        displayName = profile.fullName,
                        message = "המספר רשום כמנוי — הגישה פתוחה, בלי תשלום נוסף."
                    )
                }
                else -> _silverState.value = _silverState.value.copy(
                    error = "המספר הזה לא נמצא כמנוי. אם שילמת עכשיו, " +
                        "שלח בקשת אישור מהמספר ששילמת ממנו."
                )
            }
        }
    }

    fun decideSilverPayment(payment: SilverPaymentDoc, approve: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            _adminBusy.value = true
            val res = silverRepo.decidePayment(payment, approve)
            _adminBusy.value = false
            snackbarMessage.value = if (res.isSuccess) {
                when {
                    approve && payment.status == "approved" ->
                        "רשומת המנוי הושלמה"
                    approve -> "התשלום אושר והגישה נפתחה"
                    else -> "הבקשה נדחתה"
                }
            } else {
                res.exceptionOrNull()?.message ?: "הפעולה נכשלה"
            }
        }
    }

    fun saveSilverPaymentConfig(config: SilverPaymentConfig) {
        viewModelScope.launch(Dispatchers.IO) {
            _adminBusy.value = true
            val res = silverRepo.savePaymentConfig(config)
            _adminBusy.value = false
            snackbarMessage.value = if (res.isSuccess) "פרטי התשלום נשמרו"
            else res.exceptionOrNull()?.message ?: "השמירה נכשלה"
        }
    }

    // Phase 4: Zix Admin Panel actions (server-verified by Firebase UID in /admins/{uid})
    fun signInGoogleForAdmin(activity: Activity?) {
        viewModelScope.launch {
            _adminErrorMessage.value = null
            if (activity == null) {
                _adminErrorMessage.value = "לא ניתן לפתוח מסך התחברות Google."
                return@launch
            }
            _isAdminVerifying.value = true
            val res = firebaseRepo.signInWithGoogleInteractive(activity)
            _isAdminVerifying.value = false
            if (res.isFailure) {
                _adminErrorMessage.value = res.exceptionOrNull()?.message ?: "שגיאה בהתחברות Google"
            } else {
                verifyServerAdmin()
            }
        }
    }

    fun verifyServerAdmin() {
        if (_isAdminVerifying.value) return
        val uid = firebaseRepo.currentFirebaseUser()?.uid
        if (uid.isNullOrBlank()) {
            _isServerAdminVerified.value = false
            return
        }
        viewModelScope.launch {
            _isAdminVerifying.value = true
            _adminErrorMessage.value = null
            val res = firebaseRepo.checkIsServerAdmin(uid)
            _isAdminVerifying.value = false
            if (res.isSuccess) {
                val verified = res.getOrDefault(false)
                _isServerAdminVerified.value = verified
                if (verified) {
                    silverPrefs.edit().putString("admin_uid", uid).apply()
                    val tgId = uiState.value.profile.userId
                    if (tgId > 0L) silverCacheGrant(tgId, SilverAccess.ADMIN)
                    if (uiState.value.authState is AuthUiState.Ready) {
                        evaluateSilverAccess()
                    }
                } else if (silverPrefs.getString("admin_uid", "") == uid) {
                    silverPrefs.edit().remove("admin_uid").apply()
                }
            } else {
                // Network hiccup: keep a previously verified admin
                // (same uid) inside; server rules still guard writes.
                if (silverPrefs.getString("admin_uid", "") != uid) {
                    _isServerAdminVerified.value = false
                }
                _adminErrorMessage.value = res.exceptionOrNull()?.let(::friendlyFirestoreErrorHebrew)
                    ?: "שגיאה בבדיקת הרשאת מנהל בשרת"
            }
        }
    }

    fun checkFirebaseConnection() {
        viewModelScope.launch {
            firebaseRepo.pingFirebaseConnection()
        }
    }

    private fun friendlyStorageOrCloudError(err: Throwable): String {
        val raw = err.localizedMessage ?: err.message ?: ""
        return if (raw.contains("storage", ignoreCase = true) ||
            raw.contains("bucket", ignoreCase = true) ||
            raw.contains("403") ||
            raw.contains("404") ||
            raw.contains("does not exist", ignoreCase = true)
        ) {
            "שגיאה בהעלאה ל-Firebase Storage ($raw). ודא ש-Storage הופעל ב-Firebase Console ושהכללים מ-storage.rules הוטמעו, או הדבק קישור ישיר."
        } else {
            friendlyFirestoreErrorHebrew(err)
        }
    }

    fun uploadAnnouncementImage(uri: Uri, onUrl: (String) -> Unit) {
        viewModelScope.launch {
            _adminBusy.value = true
            _adminErrorMessage.value = null
            _adminImageUploadProgress.value = 0f
            val res = firebaseRepo.uploadFileToStorage(
                folder = "announcement_images",
                fileName = "ann_${System.currentTimeMillis()}.jpg",
                fileUri = uri,
                contentType = "image/jpeg",
                onProgress = { p -> _adminImageUploadProgress.value = p }
            )
            _adminBusy.value = false
            _adminImageUploadProgress.value = null
            if (res.isSuccess) {
                val url = res.getOrNull()?.first.orEmpty()
                if (url.isNotBlank()) onUrl(url)
                snackbarMessage.value = "התמונה הועלתה בהצלחה"
            } else {
                val msg = res.exceptionOrNull()?.let(::friendlyStorageOrCloudError) ?: "שגיאה בהעלאת התמונה"
                _adminErrorMessage.value = msg
                snackbarMessage.value = msg
            }
        }
    }

    fun saveAnnouncement(ann: AnnouncementDoc) {
        viewModelScope.launch {
            _adminBusy.value = true
            _adminErrorMessage.value = null
            val res = firebaseRepo.saveAnnouncement(ann)
            _adminBusy.value = false
            if (res.isSuccess) {
                snackbarMessage.value = "ההכרזה נשמרה"
            } else {
                val msg = res.exceptionOrNull()?.let(::friendlyFirestoreErrorHebrew) ?: "שגיאה בשמירת הכרזה"
                _adminErrorMessage.value = msg
                snackbarMessage.value = msg
            }
        }
    }

    fun toggleAnnouncementEnabled(id: String, enabled: Boolean) {
        viewModelScope.launch {
            _adminBusy.value = true
            _adminErrorMessage.value = null
            val res = firebaseRepo.toggleAnnouncementEnabled(id, enabled)
            _adminBusy.value = false
            if (res.isFailure) {
                val msg = res.exceptionOrNull()?.let(::friendlyFirestoreErrorHebrew) ?: "שגיאה בעדכון סטטוס הכרזה"
                _adminErrorMessage.value = msg
                snackbarMessage.value = msg
            }
        }
    }

    fun deleteAnnouncement(id: String) {
        viewModelScope.launch {
            _adminBusy.value = true
            _adminErrorMessage.value = null
            val res = firebaseRepo.deleteAnnouncement(id)
            _adminBusy.value = false
            if (res.isSuccess) {
                snackbarMessage.value = "ההכרזה נמחקה"
            } else {
                val msg = res.exceptionOrNull()?.let(::friendlyFirestoreErrorHebrew) ?: "שגיאה במחיקת הכרזה"
                _adminErrorMessage.value = msg
                snackbarMessage.value = msg
            }
        }
    }

    fun sendAdminAlert(
        title: String,
        body: String,
        targetAll: Boolean,
        selectedUsers: List<UserReportDoc>,
        sendEmail: Boolean
    ) {
        viewModelScope.launch {
            _adminBusy.value = true
            _adminErrorMessage.value = null
            val res = firebaseRepo.sendAdminAlert(title, body, targetAll, selectedUsers, sendEmail)
            _adminBusy.value = false
            if (res.isSuccess) {
                snackbarMessage.value = res.getOrDefault("ההתראה נשלחה")
            } else {
                val msg = res.exceptionOrNull()?.let(::friendlyFirestoreErrorHebrew) ?: "שגיאה בשליחת התראה"
                _adminErrorMessage.value = msg
                snackbarMessage.value = msg
            }
        }
    }

    fun saveContactLinks(links: List<ContactLinkItem>) {
        viewModelScope.launch {
            _adminBusy.value = true
            _adminErrorMessage.value = null
            val res = firebaseRepo.saveContactLinks(links)
            _adminBusy.value = false
            if (res.isSuccess) {
                snackbarMessage.value = "קישורי יצירת הקשר נשמרו"
            } else {
                val msg = res.exceptionOrNull()?.let(::friendlyFirestoreErrorHebrew) ?: "שגיאה בשמירת הקישורים"
                _adminErrorMessage.value = msg
                snackbarMessage.value = msg
            }
        }
    }

    fun publishAppUpdate(
        apkUri: Uri?,
        apkFileName: String,
        apkSizeBytes: Long,
        fallbackApkUrl: String,
        versionCode: Long,
        versionName: String,
        releaseNotes: String,
        mandatory: Boolean,
        onDone: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            _adminBusy.value = true
            _adminErrorMessage.value = null
            apkUploadCancelSignal.value = false

            var finalUrl = fallbackApkUrl.trim()
            var storagePath = ""

            if (apkUri != null) {
                _adminApkUploadProgress.value = 0f
                val uploadRes = firebaseRepo.uploadFileToStorage(
                    folder = "updates",
                    fileName = apkFileName.ifBlank { "zixgram_$versionName.apk" },
                    fileUri = apkUri,
                    contentType = "application/vnd.android.package-archive",
                    onProgress = { p -> _adminApkUploadProgress.value = p },
                    cancelSignal = apkUploadCancelSignal
                )
                _adminApkUploadProgress.value = null
                if (uploadRes.isFailure) {
                    _adminBusy.value = false
                    val msg = if (apkUploadCancelSignal.value) {
                        "העלאת ה-APK בוטלה"
                    } else {
                        uploadRes.exceptionOrNull()?.let(::friendlyStorageOrCloudError) ?: "שגיאה בהעלאת APK"
                    }
                    _adminErrorMessage.value = msg
                    snackbarMessage.value = msg
                    onDone(false)
                    return@launch
                }
                val pair = uploadRes.getOrNull()
                finalUrl = pair?.first.orEmpty()
                storagePath = pair?.second.orEmpty()
            }

            val pubRes = firebaseRepo.publishAppUpdate(
                versionCode = versionCode,
                versionName = versionName,
                releaseNotes = releaseNotes,
                apkUrl = finalUrl,
                storagePath = storagePath,
                fileSizeBytes = apkSizeBytes,
                mandatory = mandatory
            )
            _adminBusy.value = false
            if (pubRes.isSuccess) {
                snackbarMessage.value = "גרסה v$versionName פורסמה בהצלחה"
                onDone(true)
            } else {
                val msg = pubRes.exceptionOrNull()?.let(::friendlyFirestoreErrorHebrew) ?: "שגיאה בפרסום העדכון"
                _adminErrorMessage.value = msg
                snackbarMessage.value = msg
                onDone(false)
            }
        }
    }

    fun cancelAdminApkUpload() {
        apkUploadCancelSignal.value = true
    }

    fun editAppUpdate(
        update: AppUpdateDoc,
        releaseNotes: String,
        mandatory: Boolean,
        apkUrl: String,
        onDone: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            _adminBusy.value = true
            _adminErrorMessage.value = null
            val res = firebaseRepo.updateAppUpdate(update, releaseNotes, mandatory, apkUrl)
            _adminBusy.value = false
            if (res.isSuccess) {
                snackbarMessage.value = "העדכון v${update.versionName} עודכן"
                onDone(true)
            } else {
                val msg = res.exceptionOrNull()?.let(::friendlyFirestoreErrorHebrew)
                    ?: "שגיאה בעריכת העדכון"
                _adminErrorMessage.value = msg
                snackbarMessage.value = msg
                onDone(false)
            }
        }
    }

    fun deleteAppUpdate(update: AppUpdateDoc) {
        viewModelScope.launch {
            _adminBusy.value = true
            _adminErrorMessage.value = null
            val res = firebaseRepo.deleteAppUpdate(update)
            _adminBusy.value = false
            if (res.isSuccess) {
                snackbarMessage.value = "הגרסה נמחקה"
            } else {
                val msg = res.exceptionOrNull()?.let(::friendlyFirestoreErrorHebrew) ?: "שגיאה במחיקת גרסה"
                _adminErrorMessage.value = msg
                snackbarMessage.value = msg
            }
        }
    }

    // Phase 5: App APK Download & PackageInstaller integration
    fun downloadAndInstallUpdate(update: AppUpdateDoc) {
        viewModelScope.launch {
            apkUpdater.downloadAndInstall(update)
        }
    }

    fun cancelUpdateDownload() {
        apkUpdater.cancelDownload()
    }

    fun retryPendingApkInstall(apkPath: String) {
        viewModelScope.launch {
            apkUpdater.retryPendingInstall(apkPath)
        }
    }

    fun openUnknownSourcesSettings(context: Context) {
        runCatching {
            context.startActivity(apkUpdater.openUnknownSourcesSettingsIntent())
        }.onFailure {
            snackbarMessage.value = "לא ניתן לפתוח את הגדרות התקנת המקורות הלא ידועים במכשיר זה."
        }
    }

    fun lockNow() {
        if (uiState.value.prefs.hasPasscode) {
            _passcodeUnlocked.value = false
            backgroundLockArmed = false
        }
    }

    fun setupOrUpdatePasscode(
        currentPin: String?,
        newPin: String,
        onResult: (String?) -> Unit
    ) {
        viewModelScope.launch {
            val prefs = uiState.value.prefs
            if (prefs.hasPasscode) {
                val curOk = withContext(Dispatchers.Default) {
                    AppLockManager.verifyPin(
                        pin = currentPin.orEmpty(),
                        saltBase64 = prefs.pinSaltBase64,
                        expectedHashBase64 = prefs.pinHashBase64
                    )
                }
                if (!curOk) {
                    onResult("הקוד הנוכחי שגוי")
                    return@launch
                }
            }
            if (newPin.isEmpty()) {
                prefsRepo.clearPasscodePin()
                _passcodeUnlocked.value = true
                snackbarMessage.value = "קוד הנעילה בוטל"
                onResult(null)
                return@launch
            }
            if (!AppLockManager.isValidPinFormat(newPin)) {
                onResult("קוד הנעילה חייב להכיל בדיוק 4 ספרות")
                return@launch
            }
            val hashed = withContext(Dispatchers.Default) { AppLockManager.hashPin(newPin) }
            prefsRepo.setHashedPin(hashed.saltBase64, hashed.hashBase64)
            _passcodeUnlocked.value = true
            snackbarMessage.value = if (prefs.hasPasscode) "קוד הנעילה עודכן" else "קוד הנעילה הופעל"
            onResult(null)
        }
    }

    fun verifyPasscodeAttempt(
        enteredPin: String,
        onResult: (success: Boolean, errorMessage: String?) -> Unit
    ) {
        viewModelScope.launch {
            val prefs = uiState.value.prefs
            val nowMs = System.currentTimeMillis()
            if (nowMs < prefs.pinLockoutUntilMs) {
                val remSec = ((prefs.pinLockoutUntilMs - nowMs + 999L) / 1000L).coerceAtLeast(1L)
                onResult(false, "נחסם זמנית — נסה שוב בעוד $remSec שנ׳")
                return@launch
            }
            val ok = withContext(Dispatchers.Default) {
                AppLockManager.verifyPin(
                    pin = enteredPin,
                    saltBase64 = prefs.pinSaltBase64,
                    expectedHashBase64 = prefs.pinHashBase64
                )
            }
            if (ok) {
                prefsRepo.recordPinAttemptResult(0, 0L)
                _passcodeUnlocked.value = true
                onResult(true, null)
            } else {
                val nextFailed = prefs.pinFailedAttempts + 1
                val cooldownMs = AppLockManager.computeLockoutCooldownMs(nextFailed)
                val untilMs = if (cooldownMs > 0L) nowMs + cooldownMs else 0L
                prefsRepo.recordPinAttemptResult(nextFailed, untilMs)
                val msg = if (cooldownMs > 0L) {
                    "יותר מדי ניסיונות שגויים — המתן ${cooldownMs / 1000L} שנ׳"
                } else {
                    "קוד PIN שגוי (ניסיון $nextFailed מתוך 5)"
                }
                onResult(false, msg)
            }
        }
    }

    fun unlockViaBiometric() {
        viewModelScope.launch {
            prefsRepo.recordPinAttemptResult(0, 0L)
            _passcodeUnlocked.value = true
        }
    }

    fun setBiometricLockEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setBiometricLockEnabled(enabled) }
    }

    fun setLockTimeoutSec(seconds: Int) {
        viewModelScope.launch { prefsRepo.setLockTimeoutSec(seconds) }
    }

    fun setHideInRecents(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setHideInRecents(enabled) }
    }

    fun refreshPrivacySection() {
        settingsRepo.loadAllPrivacyRules { _privacyRules.value = it }
        settingsRepo.loadBlockedSenders { _blockedSenders.value = it }
        settingsRepo.loadPasswordState { st, err ->
            if (st != null) _twoStepState.value = st
            else if (err != null) snackbarMessage.value = err
        }
        settingsRepo.loadAutoDeleteTime { _autoDeleteSeconds.value = it }
    }

    fun setPrivacyRule(scope: PrivacyScopeType, choice: PrivacyRuleChoice) {
        settingsRepo.setPrivacyRule(scope, choice) { err ->
            if (err != null) snackbarMessage.value = err
            else {
                _privacyRules.value = _privacyRules.value + (scope to choice)
                snackbarMessage.value = "הגדרת הפרטיות עודכנה"
            }
        }
    }

    fun unblockSender(sender: BlockedSenderUi) {
        settingsRepo.setSenderBlocked(sender.isUser, sender.id, blocked = false) { err ->
            snackbarMessage.value = err ?: "${sender.title} שוחרר מחסימה"
            settingsRepo.loadBlockedSenders { _blockedSenders.value = it }
        }
    }

    fun blockUser(userId: Long) {
        settingsRepo.setSenderBlocked(isUser = true, id = userId, blocked = true) { err ->
            snackbarMessage.value = err ?: "המשתמש נחסם"
            settingsRepo.loadBlockedSenders { _blockedSenders.value = it }
        }
    }

    fun updateTwoStepPassword(
        oldPassword: String,
        newPassword: String,
        newHint: String,
        recoveryEmail: String,
        onDone: (String?) -> Unit
    ) {
        settingsRepo.updateTwoStepPassword(oldPassword, newPassword, newHint, recoveryEmail) { st, err ->
            if (st != null) {
                _twoStepState.value = st
                snackbarMessage.value = if (st.hasPassword) "סיסמת אימות דו-שלבי עודכנה" else "אימות דו-שלבי הוסר"
            }
            onDone(err)
        }
    }

    fun setAutoDeleteTime(seconds: Int) {
        settingsRepo.setAutoDeleteTime(seconds) { err ->
            if (err != null) snackbarMessage.value = err
            else {
                _autoDeleteSeconds.value = seconds
                snackbarMessage.value = "זמן מחיקה אוטומטית עודכן"
            }
        }
    }

    fun refreshDevices() {
        _isLoadingSessions.value = true
        settingsRepo.loadActiveSessions { list, ttl, err ->
            _isLoadingSessions.value = false
            _sessions.value = list
            _inactiveSessionTtlDays.value = ttl
            if (err != null) snackbarMessage.value = err
        }
    }

    fun terminateSession(sessionId: Long) {
        settingsRepo.terminateSession(sessionId) { err ->
            snackbarMessage.value = err ?: "החיבור נותק"
            refreshDevices()
        }
    }

    fun terminateAllOtherSessions() {
        settingsRepo.terminateAllOtherSessions { err ->
            snackbarMessage.value = err ?: "כל שאר המכשירים נותקו"
            refreshDevices()
        }
    }

    fun openQrScanner() { _showQrScanner.value = true }
    fun closeQrScanner() { _showQrScanner.value = false }

    fun confirmDesktopQr(link: String) {
        settingsRepo.confirmQrLoginLink(link) { okMsg, err ->
            _showQrScanner.value = false
            snackbarMessage.value = err ?: okMsg ?: "אושר"
            if (err == null) refreshDevices()
        }
    }

    fun refreshNotifications() {
        settingsRepo.loadNotificationSettings { scopes, exceptions ->
            _notificationScopes.value = scopes
            _notificationExceptions.value = exceptions
        }
    }

    fun saveScopeNotification(scopeType: NotificationScopeType, ui: ScopeNotificationUi) {
        settingsRepo.saveScopeNotificationSettings(scopeType, ui) { err ->
            if (err != null) snackbarMessage.value = err
            else {
                _notificationScopes.value = _notificationScopes.value + (scopeType to ui)
            }
        }
    }

    fun resetChatNotificationException(chatId: Long) {
        settingsRepo.resetChatNotificationToDefault(chatId) { err ->
            snackbarMessage.value = err ?: "הצ’אט אופס לברירת מחדל"
            refreshNotifications()
        }
    }

    fun refreshStorageAndData() {
        _isLoadingStorage.value = true
        settingsRepo.loadStorageStatistics { stats, err ->
            _isLoadingStorage.value = false
            if (stats != null) _storageStats.value = stats
            else if (err != null) snackbarMessage.value = err
        }
        settingsRepo.loadAutoDownloadPresets { _autoDownload.value = it }
        settingsRepo.loadNetworkStatistics { _networkUsage.value = it }
    }

    fun clearStorageCache(category: StorageFileCategory?) {
        settingsRepo.clearCache(category) { err ->
            snackbarMessage.value = err ?: "המטמון נוקה בהצלחה"
            refreshStorageAndData()
        }
    }

    fun saveAutoDownloadRule(networkIdx: Int, rule: AutoDownloadRuleUi, dataSaver: Boolean) {
        settingsRepo.saveAutoDownloadRule(networkIdx, rule, dataSaver) { err ->
            if (err != null) snackbarMessage.value = err
            else {
                val cur = _autoDownload.value
                _autoDownload.value = when (networkIdx) {
                    0 -> cur.copy(mobile = rule)
                    1 -> cur.copy(wifi = rule)
                    else -> cur.copy(roaming = rule)
                }
            }
        }
    }

    fun loadFolderDetail(folderId: Int, onLoaded: (FolderDetailUi?) -> Unit) =
        settingsRepo.loadFolderDetail(folderId, onLoaded)

    fun saveFolder(detail: FolderDetailUi) {
        settingsRepo.saveFolder(detail) { err ->
            snackbarMessage.value = err ?: "תיקיית הצ’אטים נשמרה"
        }
    }

    fun deleteFolder(folderId: Int) {
        settingsRepo.deleteFolder(folderId) { err ->
            snackbarMessage.value = err ?: "התיקייה נמחקה"
        }
    }

    fun reorderFolders(folderIds: List<Int>) {
        settingsRepo.reorderFolders(folderIds) { err ->
            if (err != null) snackbarMessage.value = err
        }
    }

    fun refreshLanguages() {
        settingsRepo.loadLanguagePacks { _languages.value = it }
    }

    fun selectLanguagePack(lang: LanguagePackUi) {
        viewModelScope.launch { prefsRepo.setSelectedLanguageId(lang.id) }
        settingsRepo.setLanguagePackId(lang.id) { err ->
            snackbarMessage.value = err ?: "נבחרה שפה: ${lang.nativeName}"
        }
    }

    // Item 5: Group & Channel Admin Tools
    fun refreshChatInfo(chatId: Long) = groupAdminRepo.loadChatInfo(chatId)

    fun toggleChatMutedById(chatId: Long, mute: Boolean) {
        tdRepo.toggleChatMuted(chatId, mute) { err ->
            snackbarMessage.value = err ?: if (mute) "ההתראות הושתקו" else "ההתראות הופעלו"
            groupAdminRepo.loadChatInfo(chatId)
        }
    }

    fun updateChatTitleAndDescription(chatId: Long, title: String, desc: String) {
        groupAdminRepo.setChatTitle(chatId, title) { err1 ->
            if (err1 != null) {
                snackbarMessage.value = err1
            } else {
                groupAdminRepo.setChatDescription(chatId, desc) { err2 ->
                    snackbarMessage.value = err2 ?: "הפרטים עודכנו"
                }
            }
        }
    }

    fun updateChatPhotoCropped(chatId: Long, localPath: String) {
        groupAdminRepo.setChatPhoto(chatId, localPath) { err ->
            snackbarMessage.value = err ?: "תמונת הקבוצה/ערוץ עודכנה"
        }
    }

    fun updateChatPhotoFromUri(context: Context, chatId: Long, uri: Uri) {
        viewModelScope.launch {
            val tempFile = withContext(Dispatchers.IO) {
                runCatching {
                    val out = File(context.cacheDir, "zix_chat_photo_${System.currentTimeMillis()}.jpg")
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        out.outputStream().use { output -> input.copyTo(output, bufferSize = 256 * 1024) }
                    }
                    out.absolutePath
                }.getOrNull()
            }
            if (tempFile == null) {
                snackbarMessage.value = "לא ניתן לקרוא את התמונה שנבחרה"
                return@launch
            }
            updateChatPhotoCropped(chatId, tempFile)
        }
    }

    fun removeChatPhoto(chatId: Long) {
        groupAdminRepo.setChatPhoto(chatId, null) { err ->
            snackbarMessage.value = err ?: "התמונה הוסרה"
        }
    }

    fun updateSupergroupUsername(chatId: Long, supergroupId: Long, username: String) {
        groupAdminRepo.setSupergroupUsername(chatId, supergroupId, username) { err ->
            snackbarMessage.value = err ?: if (username.isBlank()) "הפך לפרטי" else "קישור עודכן: @$username"
        }
    }

    fun updateChatPermissions(chatId: Long, perms: ChatPermissionsUi) {
        groupAdminRepo.setChatPermissions(chatId, perms) { err ->
            snackbarMessage.value = err ?: "הרשאות הקבוצה עודכנו"
        }
    }

    fun updateChatSlowMode(chatId: Long, seconds: Int) {
        groupAdminRepo.setSlowModeDelay(chatId, seconds) { err ->
            snackbarMessage.value = err ?: "מצב איטי עודכן"
        }
    }

    fun toggleChatHistoryAvailable(chatId: Long, supergroupId: Long, visible: Boolean) {
        groupAdminRepo.toggleAllHistoryAvailable(chatId, supergroupId, visible) { err ->
            snackbarMessage.value = err ?: "נראות היסטוריה עודכנה"
        }
    }

    fun updateChatAutoDeleteTime(chatId: Long, seconds: Int) {
        groupAdminRepo.setChatAutoDeleteTime(chatId, seconds) { err ->
            snackbarMessage.value = err ?: "מחיקה אוטומטית בצ'אט עודכנה"
        }
    }

    fun toggleChatProtectedContent(chatId: Long, protectedContent: Boolean) {
        groupAdminRepo.toggleProtectedContent(chatId, protectedContent) { err ->
            snackbarMessage.value = err ?: "הגדרת הגנת תוכן עודכנה"
        }
    }

    fun updateChatReactions(chatId: Long, mode: ReactionsMode, emojis: List<String>) {
        groupAdminRepo.setAvailableReactions(chatId, mode, emojis) { err ->
            snackbarMessage.value = err ?: "התגובות הזמינות עודכנו"
        }
    }

    fun toggleChatForum(chatId: Long, supergroupId: Long, isForum: Boolean) {
        groupAdminRepo.toggleIsForum(chatId, supergroupId, isForum) { err ->
            snackbarMessage.value = err ?: "מצב נושאים עודכן"
        }
    }

    fun toggleChannelSignMessages(chatId: Long, supergroupId: Long, sign: Boolean, showSender: Boolean) {
        groupAdminRepo.toggleSignMessages(chatId, supergroupId, sign, showSender) { err ->
            snackbarMessage.value = err ?: "הגדרת חתימת הודעות עודכנה"
        }
    }

    fun toggleSupergroupJoinSettings(chatId: Long, supergroupId: Long, joinToSend: Boolean, joinByRequest: Boolean) {
        groupAdminRepo.toggleJoinSettings(chatId, supergroupId, joinToSend, joinByRequest) { err ->
            snackbarMessage.value = err ?: "הגדרות הצטרפות עודכנו"
        }
    }

    fun toggleSupergroupHiddenMembers(chatId: Long, supergroupId: Long, hidden: Boolean) {
        groupAdminRepo.toggleHiddenMembers(chatId, supergroupId, hidden) { err ->
            snackbarMessage.value = err ?: "הסתרת רשימת חברים עודכנה"
        }
    }

    fun loadSuitableDiscussionChats() = groupAdminRepo.loadSuitableDiscussionChats()

    fun setChannelDiscussionGroup(channelChatId: Long, discussionChatId: Long) {
        groupAdminRepo.setDiscussionGroup(channelChatId, discussionChatId) { err ->
            snackbarMessage.value = err ?: if (discussionChatId == 0L) "קישור קבוצת הדיון הוסר" else "קבוצת הדיון קושרה"
        }
    }

    fun upgradeChatToSupergroup(chatId: Long) {
        groupAdminRepo.upgradeToSupergroup(chatId) { newId, err ->
            if (err != null) {
                snackbarMessage.value = err
            } else if (newId != null) {
                tdRepo.openChat(newId)
                currentScreen.value = ZixScreen.ChatInfo(newId)
                snackbarMessage.value = "הקבוצה שודרגה לסופר-קבוצה"
            }
        }
    }

    fun filterChatMembers(info: ChatInfoUi, tab: MemberFilterTab, query: String) =
        groupAdminRepo.loadMembers(info, tab, query)

    fun addMemberToChat(chatId: Long, userId: Long) {
        groupAdminRepo.addChatMember(chatId, userId) { err ->
            snackbarMessage.value = err ?: "החבר נוסף לקבוצה"
        }
    }

    fun promoteOrUpdateAdmin(chatId: Long, userId: Long, rights: AdminRightsUi, tag: String) {
        groupAdminRepo.promoteOrUpdateAdmin(chatId, userId, rights, tag) { err ->
            snackbarMessage.value = err ?: "הרשאות המנהל עודכנו"
        }
    }

    fun setChatMemberTag(chatId: Long, userId: Long, tag: String) {
        groupAdminRepo.setMemberTag(chatId, userId, tag) { err ->
            snackbarMessage.value = err ?: "התג עודכן"
        }
    }

    fun demoteOrUnbanMember(chatId: Long, userId: Long) {
        groupAdminRepo.demoteOrUnbanMember(chatId, userId) { err ->
            snackbarMessage.value = err ?: "סטטוס החבר עודכן"
        }
    }

    fun restrictChatMember(chatId: Long, userId: Long, perms: ChatPermissionsUi, untilEpochSec: Int) {
        groupAdminRepo.restrictMember(chatId, userId, perms, untilEpochSec) { err ->
            snackbarMessage.value = err ?: "ההגבלות הוחלו"
        }
    }

    fun banChatMember(chatId: Long, userId: Long) {
        groupAdminRepo.banMember(chatId, userId) { err ->
            snackbarMessage.value = err ?: "המשתמש נחסם והוסר"
        }
    }

    fun transferChatOwnership(chatId: Long, userId: Long, password: String) {
        groupAdminRepo.transferOwnership(chatId, userId, password) { err ->
            snackbarMessage.value = err ?: "הבעלות הועברה בהצלחה"
        }
    }

    fun loadInviteLinks(chatId: Long) = groupAdminRepo.loadInviteLinks(chatId)

    fun createInviteLink(chatId: Long, name: String, expireSec: Int, limit: Int, reqApproval: Boolean) {
        groupAdminRepo.createInviteLink(chatId, name, expireSec, limit, reqApproval) { err ->
            snackbarMessage.value = err ?: "קישור ההזמנה נוצר"
        }
    }

    fun revokeInviteLink(chatId: Long, link: String) {
        groupAdminRepo.revokeInviteLink(chatId, link) { err ->
            snackbarMessage.value = err ?: "הקישור בוטל"
        }
    }

    fun loadJoinRequests(chatId: Long) = groupAdminRepo.loadJoinRequests(chatId)

    fun processJoinRequest(chatId: Long, userId: Long, approve: Boolean) {
        groupAdminRepo.processJoinRequest(chatId, userId, approve) { err ->
            snackbarMessage.value = err ?: if (approve) "הבקשה אושרה" else "הבקשה נדחתה"
        }
    }

    fun processAllJoinRequests(chatId: Long, approve: Boolean) {
        groupAdminRepo.processAllJoinRequests(chatId, approve) { err ->
            snackbarMessage.value = err ?: if (approve) "כל הבקשות אושרו" else "כל הבקשות נדחו"
        }
    }

    fun loadEventLog(chatId: Long, query: String, onlyAdmins: Boolean) =
        groupAdminRepo.loadEventLog(chatId, query, onlyAdmins)

    fun loadChatStatistics(chatId: Long, isDark: Boolean) {
        groupAdminRepo.loadStatistics(chatId, isDark) { err ->
            snackbarMessage.value = err
        }
    }

    fun loadForumTopics(chatId: Long) = groupAdminRepo.loadForumTopics(chatId)

    fun createForumTopic(chatId: Long, name: String) {
        groupAdminRepo.createForumTopic(chatId, name) { err ->
            snackbarMessage.value = err ?: "הנושא נוצר"
        }
    }

    fun toggleForumTopicClosed(chatId: Long, topicId: Int, closed: Boolean) {
        groupAdminRepo.toggleForumTopicClosed(chatId, topicId, closed) { err ->
            snackbarMessage.value = err ?: if (closed) "הנושא נסגר" else "הנושא נפתח מחדש"
        }
    }

    fun deleteForumTopic(chatId: Long, topicId: Int) {
        groupAdminRepo.deleteForumTopic(chatId, topicId) { err ->
            snackbarMessage.value = err ?: "הנושא נמחק"
        }
    }

    fun leaveChat(chatId: Long) {
        groupAdminRepo.leaveChat(chatId) { err ->
            if (err != null) {
                snackbarMessage.value = err
            } else {
                closeChat()
                snackbarMessage.value = "עזבת את הצ'אט"
            }
        }
    }

    fun deleteGroupOrChannel(chatId: Long) {
        groupAdminRepo.deleteChat(chatId) { err ->
            if (err != null) {
                snackbarMessage.value = err
            } else {
                closeChat()
                snackbarMessage.value = "הצ'אט נמחק לצמיתות"
            }
        }
    }
}
