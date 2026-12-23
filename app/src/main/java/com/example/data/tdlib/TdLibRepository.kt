package com.example.data.tdlib

import android.content.Context
import android.os.Build
import android.util.Log
import com.example.BuildConfig
import com.example.data.downloads.DownloadManager
import com.example.data.features.DeletedMessagesStore
import com.example.data.features.ZixMessageNotifications
import com.example.data.downloads.DownloadPriority
import com.example.data.downloads.ManagedDownload
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import org.drinkless.tdlib.Client
import org.drinkless.tdlib.TdApi
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.coroutines.resume
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

internal interface TdClientGateway {
    fun createClient(
        onUpdate: (TdApi.Object?) -> Unit,
        onUpdateException: (Throwable) -> Unit,
        onDefaultException: (Throwable) -> Unit
    )
    fun <R : TdApi.Object> send(function: TdApi.Function<R>, onResult: (TdApi.Object?) -> Unit)
    fun hasClient(): Boolean
}

private class RealTdClientGateway : TdClientGateway {
    @Volatile
    private var realClient: Client? = null

    override fun createClient(
        onUpdate: (TdApi.Object?) -> Unit,
        onUpdateException: (Throwable) -> Unit,
        onDefaultException: (Throwable) -> Unit
    ) {
        Client.setLogMessageHandler(1) { _, _ -> }
        realClient = Client.create(
            { obj -> onUpdate(obj) },
            { ex -> onUpdateException(ex) },
            { ex -> onDefaultException(ex) }
        )
    }

    override fun <R : TdApi.Object> send(function: TdApi.Function<R>, onResult: (TdApi.Object?) -> Unit) {
        val c = realClient
        if (c == null) {
            onResult(TdApi.Error(500, "TDLib client not initialized"))
            return
        }
        c.send(function) { obj -> onResult(obj) }
    }

    override fun hasClient(): Boolean = realClient != null
}

@OptIn(ExperimentalCoroutinesApi::class)
class TdLibRepository private constructor(
    internal val appContext: Context,
    private val clientGateway: TdClientGateway = RealTdClientGateway(),
    private val credentialOverride: (() -> Pair<Int, String>)? = null
) {

    internal val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mappingDispatcher = Dispatchers.Default.limitedParallelism(1)

    // Always delegate to the gateway: when the native client is not ready
    // yet, gateway.send reports an error to the callback instead of the
    // call being silently swallowed (which left loading states stuck).
    private val client: TdClientGateway
        get() = clientGateway
    internal val chatsMap = ConcurrentHashMap<Long, TdApi.Chat>()
    internal val usersMap = ConcurrentHashMap<Long, TdApi.User>()
    internal val supergroupsMap = ConcurrentHashMap<Long, TdApi.Supergroup>()
    internal val supergroupFullInfoMap = ConcurrentHashMap<Long, TdApi.SupergroupFullInfo>()
    internal val basicGroupsMap = ConcurrentHashMap<Long, TdApi.BasicGroup>()
    internal val myChatMembersMap = ConcurrentHashMap<Long, TdApi.ChatMember>()
    internal val filesMap = ConcurrentHashMap<Int, TdApi.File>()
    private val downloadedFiles = ConcurrentHashMap<Int, String>()
    internal val activeMessagesMap = ConcurrentHashMap<Long, TdApi.Message>()
    // 6.2: recent incoming/outgoing messages by (chatId, messageId),
    // used to archive deletions and bounded to ~600 entries.
    private val recentSeenMessages =
        ConcurrentHashMap<Pair<Long, Long>, TdApi.Message>()
    internal val failedMessageErrors = ConcurrentHashMap<Long, String>()
    internal val pendingTempUploadPaths = ConcurrentHashMap<String, Boolean>()
    private val activeMessageFileIds = ConcurrentHashMap.newKeySet<Int>()
    private val chatAvatarFileIds = ConcurrentHashMap.newKeySet<Int>()
    private val contactAvatarFileIds = ConcurrentHashMap.newKeySet<Int>()
    private val stickerOrGifFileIds = ConcurrentHashMap.newKeySet<Int>()
    private val pendingRepliedPrefetches = ConcurrentHashMap.newKeySet<Long>()
    private val openedViewOnceMessageIds = ConcurrentHashMap.newKeySet<Long>()

    // Bounded in-memory LRU cache of recent chats' parsed/raw TDLib messages (8 chats x 160 msgs)
    private val recentChatMessagesCache = object : LinkedHashMap<Long, LinkedHashMap<Long, TdApi.Message>>(10, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Long, LinkedHashMap<Long, TdApi.Message>>?): Boolean {
            return size > 8
        }
    }
    // Last automatic DownloadFile request per file id (see
    // requestFileDownloadIfSmall) and throttles for file-progress updates.
    private val autoDownloadRequestedAtMs = ConcurrentHashMap<Int, Long>()
    @Volatile
    private var lastFileProgressPublishMs: Long = 0L
    @Volatile
    private var lastUploadProgressPublishMs: Long = 0L
    // Previously published UI models, only touched on mappingDispatcher
    // (single thread). Reusing the old instance when nothing changed keeps
    // list identity stable so Compose can skip unchanged rows by reference.
    private var lastChatSummariesById: Map<Long, ChatSummary> = emptyMap()
    private var lastMessageUiChatId: Long? = null
    private var lastMessageUiById: Map<Long, ChatMessageUi> = emptyMap()
    private val chatsDirty = AtomicBoolean(false)
    private val messagesDirty = AtomicBoolean(false)
    private val contactsDirty = AtomicBoolean(false)
    private val isFetchingOlder = AtomicBoolean(false)
    private val activeCommentsMap = ConcurrentHashMap<Long, TdApi.Message>()
    private val commentsDirty = AtomicBoolean(false)

    @Volatile
    private var activeChatId: Long? = null
    internal val currentActiveChatId: Long? get() = activeChatId

    @Volatile
    private var activeForumTopicId: Int? = null

    @Volatile
    private var currentPhoneNumber: String = ""

    @Volatile
    internal var myUserId: Long = 0L

    private val loadChatsInFlight = AtomicBoolean(false)

    @Volatile
    private var tdAuthState: TdApi.AuthorizationState? = null

    @Volatile
    private var tdlibParametersAccepted: Boolean = false

    @Volatile
    private var pendingQrAfterReset: Boolean = false

    @Volatile
    private var pendingPhoneAfterReset: String? = null

    @Volatile
    private var qrRequestInFlight: Boolean = false

    @Volatile
    private var userSelectedPhoneMode: Boolean = true

    @Volatile
    private var clientResetInFlight: Boolean = false

    @Volatile
    private var unexpectedStateRetried: Boolean = false

    private val authLogBuffer = ArrayDeque<String>(85)
    private val authLogFormat = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)

    private val _authState = MutableStateFlow<AuthUiState>(AuthUiState.Initializing)
    val authState: StateFlow<AuthUiState> = _authState.asStateFlow()

    private val _diagnostics = MutableStateFlow(
        LoginDiagnostics(buildType = BuildConfig.BUILD_TYPE)
    )
    val diagnostics: StateFlow<LoginDiagnostics> = _diagnostics.asStateFlow()

    private val _chats = MutableStateFlow<List<ChatSummary>>(emptyList())
    val chats: StateFlow<List<ChatSummary>> = _chats.asStateFlow()

    private val _archivedChats = MutableStateFlow<List<ChatSummary>>(emptyList())
    val archivedChats: StateFlow<List<ChatSummary>> = _archivedChats.asStateFlow()

    private val _chatFolders = MutableStateFlow<List<ChatFolderTab>>(emptyList())
    val chatFolders: StateFlow<List<ChatFolderTab>> = _chatFolders.asStateFlow()

    private val _totalUnreadCount = MutableStateFlow(0)
    val totalUnreadCount: StateFlow<Int> = _totalUnreadCount.asStateFlow()

    private val _activeChatMessages = MutableStateFlow<List<ChatMessageUi>>(emptyList())
    val activeChatMessages: StateFlow<List<ChatMessageUi>> = _activeChatMessages.asStateFlow()

    private val _pinnedMessage = MutableStateFlow<ChatMessageUi?>(null)
    val pinnedMessage: StateFlow<ChatMessageUi?> = _pinnedMessage.asStateFlow()

    private val _activeChatAccess = MutableStateFlow(ChatAccessStateUi())
    val activeChatAccess: StateFlow<ChatAccessStateUi> = _activeChatAccess.asStateFlow()

    private val _activeChatPresence = MutableStateFlow(ActiveChatPresenceUi())
    val activeChatPresence: StateFlow<ActiveChatPresenceUi> = _activeChatPresence.asStateFlow()

    private val activeTypingActions = ConcurrentHashMap<Long, Pair<String, Long>>()

    private val _activeForumTopics = MutableStateFlow<List<ForumTopicListItemUi>>(emptyList())
    val activeForumTopics: StateFlow<List<ForumTopicListItemUi>> = _activeForumTopics.asStateFlow()

    private val _isLoadingForumTopics = MutableStateFlow(false)
    val isLoadingForumTopics: StateFlow<Boolean> = _isLoadingForumTopics.asStateFlow()

    private val _activeForumTopic = MutableStateFlow<ForumTopicListItemUi?>(null)
    val activeForumTopic: StateFlow<ForumTopicListItemUi?> = _activeForumTopic.asStateFlow()

    private val _channelComments = MutableStateFlow(ChannelCommentsThreadUi())
    val channelComments: StateFlow<ChannelCommentsThreadUi> = _channelComments.asStateFlow()

    private val _chatSearchResults = MutableStateFlow<List<ChatMessageUi>>(emptyList())
    val chatSearchResults: StateFlow<List<ChatMessageUi>> = _chatSearchResults.asStateFlow()

    private val _globalChatResults = MutableStateFlow<List<ChatSummary>>(emptyList())
    val globalChatResults: StateFlow<List<ChatSummary>> = _globalChatResults.asStateFlow()

    private val _publicChatResults = MutableStateFlow<List<PublicChatSearchResultUi>>(emptyList())
    val publicChatResults: StateFlow<List<PublicChatSearchResultUi>> = _publicChatResults.asStateFlow()

    private val _publicSearchError = MutableStateFlow<String?>(null)
    val publicSearchError: StateFlow<String?> = _publicSearchError.asStateFlow()

    private val searchGeneration = AtomicInteger(0)

    private val _globalMessageResults = MutableStateFlow<List<GlobalSearchMessageUi>>(emptyList())
    val globalMessageResults: StateFlow<List<GlobalSearchMessageUi>> = _globalMessageResults.asStateFlow()

    private val _contacts = MutableStateFlow<List<ContactUi>>(emptyList())
    val contacts: StateFlow<List<ContactUi>> = _contacts.asStateFlow()

    private val _profile = MutableStateFlow(ProfileUi())
    val profile: StateFlow<ProfileUi> = _profile.asStateFlow()

    private val _isLoadingChats = MutableStateFlow(false)
    val isLoadingChats: StateFlow<Boolean> = _isLoadingChats.asStateFlow()

    private val _isLoadingMessages = MutableStateFlow(false)
    val isLoadingMessages: StateFlow<Boolean> = _isLoadingMessages.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    private val _fileDownloadTick = MutableStateFlow(0)
    val fileDownloadTick: StateFlow<Int> = _fileDownloadTick.asStateFlow()

    private val _fileUpdateFlow = MutableSharedFlow<TdApi.File>(extraBufferCapacity = 128)
    val fileUpdateFlow: SharedFlow<TdApi.File> = _fileUpdateFlow.asSharedFlow()

    // --- Privacy: ghost read (triplet 1) ---
    // When on, automatic mark-as-read (opening a chat, loading history,
    // a new message arriving in the open chat) is skipped, so the other
    // side gets no read receipt. An explicit user action
    // (toggleChatReadState) still marks read. Persisted in
    // ZixPreferencesRepository.ghostReadMode; the ViewModel mirrors it
    // here via setGhostReadMode.
    private val _ghostReadMode = MutableStateFlow(false)
    val ghostReadMode: StateFlow<Boolean> = _ghostReadMode.asStateFlow()

    fun setGhostReadMode(enabled: Boolean) {
        _ghostReadMode.value = enabled
    }

    fun isGhostReadMode(): Boolean = _ghostReadMode.value

    // --- Managed downloads (triplet 1) ---
    // Only downloads registered via enqueueManagedDownload appear here;
    // automatic thumbnail/avatar/small-file downloads are untouched.
    // Queue: at most 2 in parallel, priority first, FIFO inside a
    // priority. Pause = CancelDownloadFile (bytes stay on disk),
    // resume = DownloadFile from the downloaded contiguous prefix.
    private val downloadManager = DownloadManager(
        startDownload = ::startManagedDownload,
        cancelDownload = { fileId ->
            client.send(TdApi.CancelDownloadFile(fileId, false)) { }
        }
    )

    private fun startManagedDownload(fileId: Int, tdPriority: Int, offsetBytes: Long) {
        client.send(
            TdApi.DownloadFile(fileId, tdPriority.coerceIn(1, 32), offsetBytes, 0, false)
        ) { res ->
            if (res is TdApi.Error) {
                downloadManager.onDownloadError(fileId, formatTdError(res))
            }
        }
    }

    /** Managed user downloads, in display order. */
    val downloads: StateFlow<List<ManagedDownload>> = downloadManager.downloads

    private val _sendErrorEvents = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val sendErrorEvents: SharedFlow<String> = _sendErrorEvents.asSharedFlow()

    private val _groupUpdateTick = MutableStateFlow(0)
    val groupUpdateTick: StateFlow<Int> = _groupUpdateTick.asStateFlow()

    private val _photoUploadState = MutableStateFlow(PhotoUploadUiState())
    val photoUploadState: StateFlow<PhotoUploadUiState> = _photoUploadState.asStateFlow()

    // --- Voice calls (TDLib signaling only; no VoIP media engine yet) ---
    // All transitions are serialized on callLock: TDLib updates arrive on
    // its own thread while start/accept/discard come from the UI thread.
    private val callLock = Any()
    private val _callState = MutableStateFlow<CallUiState?>(null)
    val callState: StateFlow<CallUiState?> = _callState.asStateFlow()

    // Guarded by callLock. Auto-clears an ENDED/ERROR call screen.
    private var callDismissJob: Job? = null
    // Guarded by callLock. Null until a real tgcalls bridge exists and
    // its native library is packaged; see ZixVoipEngine.kt.
    private var voipEngine: ZixVoipEngine? = null
    private var voipCallId: Int = 0
    private var lastVoipFailureReason: String? = null
    private var voipRunning: Boolean = false
    // Engine connection failed after Ready (CallState.FAILED): audio
    // must stop claiming to be available even though start() succeeded.
    private var voipFailed: Boolean = false
    private var voipDiagnostic: String? = null
    private var signalingSendErrors: Int = 0
    private val pendingCallSignaling = mutableListOf<Pair<Int, ByteArray>>()
    private val callTonePlayer = CallTonePlayer(appContext)
    private val callPeerLoadInFlight = ConcurrentHashMap.newKeySet<Long>()
    // Last known UserFullInfo.canBeCalled per user (from UpdateUserFullInfo).
    private val canBeCalledMap = ConcurrentHashMap<Long, Boolean>()

    @Volatile
    private var activeUploadFilePath: String? = null

    init {
        if (clientGateway is RealTdClientGateway) {
            // Client.create loads libtdjni and opens the TDLib database;
            // doing that in the constructor blocked the first frame because
            // the ViewModel is created on the main thread. The UI already
            // shows Initializing until the first auth update arrives, and
            // gateway.send reports an error instead of crashing if anything
            // races ahead of the native client.
            scope.launch { initClient() }
            // Ringback while the peer really rings, ringtone+vibration
            // for incoming; both stop on answer/end. See CallTonePlayer.
            scope.launch { _callState.collect { callTonePlayer.sync(it) } }
        } else {
            initClient()
        }
    }

    internal fun <R : TdApi.Object> sendTd(
        function: TdApi.Function<R>,
        onResult: (TdApi.Object?) -> Unit = {}
    ) {
        clientGateway.send(function, onResult)
    }

    private fun resolveCredentials(): Pair<Int, String> {
        credentialOverride?.let { return it.invoke() }
        val rawId = BuildConfig.TELEGRAM_API_ID.trim().removeSurrounding("\"").removeSurrounding("'").replace("\\s".toRegex(), "")
            .takeIf { it.isNotEmpty() && it != "0" }
            ?: BuildConfig.ENV_TELEGRAM_API_ID.trim().removeSurrounding("\"").removeSurrounding("'").replace("\\s".toRegex(), "")
        val rawHash = BuildConfig.TELEGRAM_API_HASH.trim().removeSurrounding("\"").removeSurrounding("'").replace("\\s".toRegex(), "")
            .takeIf { it.isNotEmpty() && it != "YOUR_TELEGRAM_API_HASH" }
            ?: BuildConfig.ENV_TELEGRAM_API_HASH.trim().removeSurrounding("\"").removeSurrounding("'").replace("\\s".toRegex(), "")
        val apiId = rawId.toIntOrNull() ?: 0
        return apiId to rawHash
    }

    private fun updateDiagnostics(transform: (LoginDiagnostics) -> LoginDiagnostics) {
        _diagnostics.value = transform(_diagnostics.value)
    }

    internal fun appendAuthLog(entry: String) {
        val ts = synchronized(authLogFormat) { authLogFormat.format(Date()) }
        val line = "[$ts] $entry"
        val snapshot = synchronized(authLogBuffer) {
            if (authLogBuffer.size >= 80) authLogBuffer.removeFirst()
            authLogBuffer.addLast(line)
            authLogBuffer.toList()
        }
        updateDiagnostics { it.copy(authLogs = snapshot) }
    }

    private fun tdlibBaseDir(): File {
        // Multi-account: slot 1 keeps the legacy "tdlib" database so
        // existing installs stay signed in; slots 2/3 get their own.
        val slot = appContext
            .getSharedPreferences("zix_accounts", android.content.Context.MODE_PRIVATE)
            .getInt("active_slot", 1).coerceIn(1, 3)
        return File(appContext.filesDir, if (slot == 1) "tdlib" else "tdlib_account$slot")
    }

    private fun initClient() {
        tdAuthState = null
        tdlibParametersAccepted = false
        qrRequestInFlight = false
        clientResetInFlight = false
        val (apiId, apiHash) = resolveCredentials()
        val hasValidId = apiId > 0
        val hasValidHash = apiHash.isNotEmpty() && apiHash != "YOUR_TELEGRAM_API_HASH"
        val credStatus = when {
            hasValidId && hasValidHash -> "מוגדרים (${BuildConfig.BUILD_TYPE})"
            !hasValidId && !hasValidHash -> "חסרים API_ID ו-API_HASH (${BuildConfig.BUILD_TYPE})"
            !hasValidId -> "חסר API_ID (${BuildConfig.BUILD_TYPE})"
            else -> "חסר API_HASH (${BuildConfig.BUILD_TYPE})"
        }
        appendAuthLog("initClient(db=${tdlibBaseDir().name}, creds=$credStatus)")
        updateDiagnostics {
            it.copy(
                buildType = BuildConfig.BUILD_TYPE,
                credentialsStatus = credStatus,
                tdAuthState = "Initializing"
            )
        }

        if (!hasValidId || !hasValidHash) {
            val (heb, raw) = TdMessageFormatter.formatAuthError(400, "API_ID_INVALID")
            appendAuthLog("initClient FAILED: $raw")
            _authState.value = AuthUiState.NativeError(
                message = heb,
                rawError = raw
            )
            return
        }

        try {
            clientGateway.createClient(
                onUpdate = { update -> handleUpdate(update) },
                onUpdateException = { ex ->
                    val errText = "TDLib Update Exception: ${ex.message ?: ex::class.java.simpleName}"
                    appendAuthLog("UpdateException: $errText")
                    updateDiagnostics {
                        it.copy(
                            lastQrError = it.lastQrError ?: errText,
                            lastPhoneError = it.lastPhoneError ?: errText,
                            lastPhoneErrorRaw = it.lastPhoneErrorRaw ?: errText
                        )
                    }
                },
                onDefaultException = { ex ->
                    val errText = "TDLib Exception: ${ex.message ?: ex::class.java.simpleName}"
                    appendAuthLog("DefaultException: $errText")
                    updateDiagnostics {
                        it.copy(
                            lastQrError = it.lastQrError ?: errText,
                            lastPhoneError = it.lastPhoneError ?: errText,
                            lastPhoneErrorRaw = it.lastPhoneErrorRaw ?: errText
                        )
                    }
                }
            )
            clientGateway.send(TdApi.SetLogVerbosityLevel(1)) { }
        } catch (t: Throwable) {
            appendAuthLog("NativeLoadFailed: ${t.message ?: t::class.java.simpleName}")
            updateDiagnostics { it.copy(tdAuthState = "NativeLoadFailed") }
            _authState.value = AuthUiState.NativeError(
                message = "הרצת הספרייה המקורית (libtdjni) נכשלה בסביבה זו.",
                rawError = "${t::class.java.simpleName}: ${t.message.orEmpty()}"
            )
        }
    }

    private fun handleUpdate(obj: TdApi.Object?) {
        when (obj) {
            is TdApi.UpdateAuthorizationState -> handleAuthorizationState(obj.authorizationState)
            is TdApi.UpdateConnectionState -> {
                val connName = obj.state?.let { it::class.java.simpleName } ?: "Unknown"
                updateDiagnostics { it.copy(tdConnectionState = connName) }
            }
            is TdApi.UpdateChatFolders -> {
                val list = obj.chatFolders?.map { f ->
                    ChatFolderTab(
                        id = f.id,
                        title = f.name?.text?.text?.ifBlank { "תיקייה" } ?: "תיקייה"
                    )
                }.orEmpty()
                _chatFolders.value = list
            }
            is TdApi.UpdateNewChat -> {
                chatsMap[obj.chat.id] = obj.chat
                prefetchChatAvatar(obj.chat)
                publishChats()
            }
            is TdApi.UpdateChatTitle -> {
                chatsMap[obj.chatId]?.let { chat ->
                    chat.title = obj.title
                    publishChats()
                    _groupUpdateTick.value = _groupUpdateTick.value + 1
                }
            }
            is TdApi.UpdateChatPhoto -> {
                chatsMap[obj.chatId]?.let { chat ->
                    chat.photo = obj.photo
                    prefetchChatAvatar(chat)
                    publishChats()
                    _groupUpdateTick.value = _groupUpdateTick.value + 1
                }
            }
            is TdApi.UpdateChatPermissions -> {
                chatsMap[obj.chatId]?.let { chat ->
                    chat.permissions = obj.permissions
                    _groupUpdateTick.value = _groupUpdateTick.value + 1
                }
                if (obj.chatId == activeChatId) recomputeActiveChatAccess(obj.chatId)
            }
            is TdApi.UpdateChatHasProtectedContent -> {
                chatsMap[obj.chatId]?.let { chat ->
                    chat.hasProtectedContent = obj.hasProtectedContent
                    _groupUpdateTick.value = _groupUpdateTick.value + 1
                }
                if (obj.chatId == activeChatId) recomputeActiveChatAccess(obj.chatId)
            }
            is TdApi.UpdateChatMember -> {
                val member = obj.newChatMember
                val sender = member?.memberId as? TdApi.MessageSenderUser
                if (member != null && sender != null && sender.userId == myUserId) {
                    myChatMembersMap[obj.chatId] = member
                    if (obj.chatId == activeChatId) recomputeActiveChatAccess(obj.chatId)
                }
                _groupUpdateTick.value = _groupUpdateTick.value + 1
            }
            is TdApi.UpdateSupergroup -> {
                supergroupsMap[obj.supergroup.id] = obj.supergroup
                publishChats()
                activeChatId?.let { cid ->
                    val type = chatsMap[cid]?.type as? TdApi.ChatTypeSupergroup
                    if (type?.supergroupId == obj.supergroup.id) recomputeActiveChatAccess(cid)
                }
                _groupUpdateTick.value = _groupUpdateTick.value + 1
            }
            is TdApi.UpdateSupergroupFullInfo -> {
                supergroupFullInfoMap[obj.supergroupId] = obj.supergroupFullInfo
                activeChatId?.let { cid ->
                    val type = chatsMap[cid]?.type as? TdApi.ChatTypeSupergroup
                    if (type?.supergroupId == obj.supergroupId) recomputeActiveChatAccess(cid)
                }
                _groupUpdateTick.value = _groupUpdateTick.value + 1
            }
            is TdApi.UpdateBasicGroup -> {
                basicGroupsMap[obj.basicGroup.id] = obj.basicGroup
                activeChatId?.let { cid ->
                    val type = chatsMap[cid]?.type as? TdApi.ChatTypeBasicGroup
                    if (type?.basicGroupId == obj.basicGroup.id) recomputeActiveChatAccess(cid)
                }
                _groupUpdateTick.value = _groupUpdateTick.value + 1
            }
            is TdApi.UpdateBasicGroupFullInfo -> {
                _groupUpdateTick.value = _groupUpdateTick.value + 1
            }
            is TdApi.UpdateChatLastMessage -> {
                chatsMap[obj.chatId]?.let { chat ->
                    chat.lastMessage = obj.lastMessage
                    if (obj.positions != null) {
                        chat.positions = obj.positions
                    }
                    publishChats()
                }
            }
            is TdApi.UpdateChatPosition -> {
                chatsMap[obj.chatId]?.let { chat ->
                    updateChatPositions(chat, obj.position)
                    publishChats()
                }
            }
            is TdApi.UpdateChatReadInbox -> {
                chatsMap[obj.chatId]?.let { chat ->
                    chat.lastReadInboxMessageId = obj.lastReadInboxMessageId
                    chat.unreadCount = obj.unreadCount
                    publishChats()
                }
            }
            is TdApi.UpdateChatReadOutbox -> {
                chatsMap[obj.chatId]?.let { chat ->
                    chat.lastReadOutboxMessageId = obj.lastReadOutboxMessageId
                    publishChats()
                    if (obj.chatId == activeChatId) {
                        publishActiveMessages()
                    }
                }
            }
            is TdApi.UpdateChatIsMarkedAsUnread -> {
                chatsMap[obj.chatId]?.let { chat ->
                    chat.isMarkedAsUnread = obj.isMarkedAsUnread
                    publishChats()
                }
            }
            is TdApi.UpdateChatNotificationSettings -> {
                chatsMap[obj.chatId]?.let { chat ->
                    chat.notificationSettings = obj.notificationSettings
                    publishChats()
                }
                if (obj.chatId == activeChatId) recomputeActiveChatAccess(obj.chatId)
            }
            is TdApi.UpdateNewMessage -> {
                val msg = obj.message
                // 6.2: remember recent messages so a later deletion can
                // be archived locally, and notify about new incoming
                // messages when the app/chat is not in front.
                recentSeenMessages[msg.chatId to msg.id] = msg
                if (recentSeenMessages.size > 600) {
                    recentSeenMessages.keys.take(200).forEach { recentSeenMessages.remove(it) }
                }
                if (!msg.isOutgoing && msg.chatId != activeChatId) {
                    val chat = chatsMap[msg.chatId]
                    val muted = (chat?.notificationSettings?.muteFor ?: 0) > 0
                    if (!muted && !ZixMessageNotifications.appInForeground) {
                        ZixMessageNotifications.show(
                            appContext,
                            msg.chatId,
                            chat?.title.orEmpty(),
                            TdMessageFormatter.formatMessagePreview(msg.content)
                        )
                    }
                }
                if (msg.chatId == activeChatId) {
                    val topicFilter = activeForumTopicId
                    val msgTopicId = (msg.topicId as? TdApi.MessageTopicForum)?.forumTopicId
                    if (topicFilter == null || msgTopicId == topicFilter) {
                        activeMessagesMap[msg.id] = msg
                        ensureRepliedMessageLoaded(msg)
                        publishActiveMessages()
                        markMessagesRead(msg.chatId, longArrayOf(msg.id))
                    }
                }
                val curComments = _channelComments.value
                val msgThreadId = (msg.topicId as? TdApi.MessageTopicThread)?.messageThreadId ?: 0L
                if (curComments.discussionChatId != 0L &&
                    msg.chatId == curComments.discussionChatId &&
                    msgThreadId == curComments.messageThreadId
                ) {
                    activeCommentsMap[msg.id] = msg
                    ensureSenderUserLoaded(msg.senderId)
                    publishChannelComments()
                }
            }
            is TdApi.UpdateMessageContent -> {
                if (obj.chatId == activeChatId) {
                    activeMessagesMap[obj.messageId]?.let { existing ->
                        existing.content = obj.newContent
                        publishActiveMessages()
                    }
                }
                if (obj.chatId == _channelComments.value.discussionChatId) {
                    activeCommentsMap[obj.messageId]?.let { existing ->
                        existing.content = obj.newContent
                        publishChannelComments()
                    }
                }
            }
            is TdApi.UpdateMessageContentOpened -> {
                if (obj.chatId == activeChatId) {
                    activeMessagesMap[obj.messageId]?.let { existing ->
                        if (!existing.isOutgoing && existing.selfDestructType is TdApi.MessageSelfDestructTypeImmediately) {
                            openedViewOnceMessageIds.add(obj.messageId)
                        }
                    }
                    publishActiveMessages()
                }
            }
            is TdApi.UpdateMessageEdited -> {
                if (obj.chatId == activeChatId) {
                    activeMessagesMap[obj.messageId]?.let { existing ->
                        existing.editDate = obj.editDate
                        publishActiveMessages()
                    }
                }
                if (obj.chatId == _channelComments.value.discussionChatId) {
                    activeCommentsMap[obj.messageId]?.let { existing ->
                        existing.editDate = obj.editDate
                        publishChannelComments()
                    }
                }
            }
            is TdApi.UpdateMessageInteractionInfo -> {
                if (obj.chatId == activeChatId) {
                    activeMessagesMap[obj.messageId]?.let { existing ->
                        existing.interactionInfo = obj.interactionInfo
                        publishActiveMessages()
                    }
                }
                if (obj.chatId == _channelComments.value.discussionChatId) {
                    activeCommentsMap[obj.messageId]?.let { existing ->
                        existing.interactionInfo = obj.interactionInfo
                        publishChannelComments()
                    }
                }
            }
            is TdApi.UpdateMessageIsPinned -> {
                if (obj.chatId == activeChatId) {
                    activeMessagesMap[obj.messageId]?.let { existing ->
                        existing.isPinned = obj.isPinned
                        publishActiveMessages()
                    }
                    loadPinnedMessage(obj.chatId)
                }
            }
            is TdApi.UpdateMessageSendSucceeded -> {
                val msg = obj.message
                failedMessageErrors.remove(obj.oldMessageId)
                failedMessageErrors.remove(msg.id)
                cleanupTempFileForMessage(msg)
                if (msg.chatId == activeChatId) {
                    val topicFilter = activeForumTopicId
                    val msgTopicId = (msg.topicId as? TdApi.MessageTopicForum)?.forumTopicId
                    if (topicFilter == null || msgTopicId == topicFilter) {
                        activeMessagesMap.remove(obj.oldMessageId)
                        activeMessagesMap[msg.id] = msg
                        publishActiveMessages()
                    }
                }
                val curComments = _channelComments.value
                val msgThreadId = (msg.topicId as? TdApi.MessageTopicThread)?.messageThreadId ?: 0L
                if (curComments.discussionChatId != 0L &&
                    msg.chatId == curComments.discussionChatId &&
                    msgThreadId == curComments.messageThreadId
                ) {
                    activeCommentsMap.remove(obj.oldMessageId)
                    activeCommentsMap[msg.id] = msg
                    publishChannelComments()
                }
            }
            is TdApi.UpdateMessageSendFailed -> {
                val msg = obj.message
                val errText = obj.error?.let { formatTdError(it) } ?: "שליחת ההודעה נכשלה"
                failedMessageErrors.remove(obj.oldMessageId)
                if (msg != null) {
                    failedMessageErrors[msg.id] = errText
                    if (msg.chatId == activeChatId) {
                        activeMessagesMap.remove(obj.oldMessageId)
                        activeMessagesMap[msg.id] = msg
                        publishActiveMessages()
                    }
                    if (msg.chatId == _channelComments.value.discussionChatId) {
                        activeCommentsMap.remove(obj.oldMessageId)
                        activeCommentsMap[msg.id] = msg
                        publishChannelComments()
                    }
                }
                _sendErrorEvents.tryEmit(errText)
            }
            is TdApi.UpdateDeleteMessages -> {
                // 6.2 deleted-message archive (local only).
                if (!obj.fromCache) {
                    val title = chatsMap[obj.chatId]?.title.orEmpty()
                    obj.messageIds.forEach { mid ->
                        val known = activeMessagesMap[mid]
                            ?: recentSeenMessages[obj.chatId to mid]
                        if (known != null && !known.isOutgoing) {
                            DeletedMessagesStore.add(
                                appContext, title,
                                TdMessageFormatter.formatMessagePreview(known.content)
                            )
                        }
                        recentSeenMessages.remove(obj.chatId to mid)
                    }
                }
                if (obj.chatId == activeChatId && !obj.fromCache) {
                    obj.messageIds.forEach { activeMessagesMap.remove(it) }
                    publishActiveMessages()
                }
                if (obj.chatId == _channelComments.value.discussionChatId && !obj.fromCache) {
                    obj.messageIds.forEach { activeCommentsMap.remove(it) }
                    publishChannelComments()
                }
            }
            is TdApi.UpdateUser -> {
                val user = obj.user
                val wasContact = usersMap[user.id]?.isContact == true
                usersMap[user.id] = user
                prefetchUserAvatar(user)
                if (_callState.value?.userId == user.id) refreshCallPeerInfo(user.id)
                if (user.id == myUserId) {
                    publishProfile(user, _profile.value.bio)
                }
                // TDLib sends UpdateUser for every user it knows about.
                // Remapping contacts and the whole open chat for a user who
                // is in neither was constant background work plus a full
                // uiState emission (and root recomposition) each time.
                if (user.isContact || wasContact) {
                    publishContacts()
                }
                val cid = activeChatId
                if (cid != null && activeMessagesMap.values.any { msg ->
                        msg.chatId == cid &&
                            (msg.senderId as? TdApi.MessageSenderUser)?.userId == user.id
                    }
                ) {
                    publishActiveMessages()
                }
            }
            is TdApi.UpdateUserFullInfo -> {
                obj.userFullInfo?.let { canBeCalledMap[obj.userId] = it.canBeCalled }
                if (obj.userId == myUserId) {
                    val user = usersMap[myUserId]
                    val full = obj.userFullInfo
                    if (user != null && full != null) {
                        val bday = full.birthdate
                        val bdayText = if (bday != null) "${bday.day}/${bday.month}/${bday.year}" else ""
                        publishProfile(
                            user = user,
                            bio = full.bio?.text.orEmpty(),
                            birthdateText = bdayText,
                            birthDay = bday?.day ?: 0,
                            birthMonth = bday?.month ?: 0,
                            birthYear = bday?.year ?: 0
                        )
                    }
                }
            }
            is TdApi.UpdateUserStatus -> {
                usersMap[obj.userId]?.let { user ->
                    user.status = obj.status
                    // Online/offline churn is the most frequent update of
                    // all; non-contacts don't appear in the contacts list.
                    if (user.isContact) publishContacts()
                    activeChatId?.let { cid -> publishActiveChatPresence(cid) }
                }
            }
            is TdApi.UpdateChatAction -> {
                if (obj.chatId == activeChatId) {
                    val senderId = when (val s = obj.senderId) {
                        is TdApi.MessageSenderUser -> s.userId
                        is TdApi.MessageSenderChat -> s.chatId
                        else -> 0L
                    }
                    if (senderId != myUserId) {
                        val actionLabel = when (obj.action) {
                            is TdApi.ChatActionTyping -> "מקליד/ה"
                            is TdApi.ChatActionRecordingVoiceNote -> "מקליט/ה הודעה קולית"
                            is TdApi.ChatActionRecordingVideoNote -> "מקליט/ה הודעת וידאו"
                            is TdApi.ChatActionUploadingPhoto -> "שולח/ת תמונה"
                            is TdApi.ChatActionUploadingVideo -> "שולח/ת וידאו"
                            is TdApi.ChatActionUploadingDocument -> "שולח/ת קובץ"
                            else -> null
                        }
                        if (actionLabel == null || obj.action is TdApi.ChatActionCancel) {
                            activeTypingActions.remove(senderId)
                        } else {
                            val expiresAt = System.currentTimeMillis() + 5_500L
                            activeTypingActions[senderId] = actionLabel to expiresAt
                            val capturedChatId = obj.chatId
                            scope.launch {
                                kotlinx.coroutines.delay(5_600L)
                                val entry = activeTypingActions[senderId]
                                if (entry != null && System.currentTimeMillis() >= entry.second) {
                                    activeTypingActions.remove(senderId)
                                    if (activeChatId == capturedChatId) {
                                        publishActiveChatPresence(capturedChatId)
                                    }
                                }
                            }
                        }
                        publishActiveChatPresence(obj.chatId)
                    }
                }
            }
            is TdApi.UpdateFile -> {
                val file = obj.file
                filesMap[file.id] = file
                _fileUpdateFlow.tryEmit(file)
                // Managed downloads: no-op for unregistered (automatic)
                // files. Completion frees a queue slot for the next one.
                downloadManager.onFileProgress(
                    fileId = file.id,
                    downloadedBytes = file.local?.downloadedSize ?: 0L,
                    downloadedPrefixBytes = file.local?.downloadedPrefixSize ?: 0L,
                    totalBytes = maxOf(file.size, file.expectedSize),
                    localPath = file.local?.path,
                    isCompleted = file.local?.isDownloadingCompleted == true &&
                        !file.local?.path.isNullOrBlank()
                )
                val path = file.local?.path
                val trackPath = activeUploadFilePath
                if (trackPath != null && (path == trackPath || file.remote?.isUploadingActive == true)) {
                    val remote = file.remote
                    if (remote != null) {
                        val total = maxOf(file.size, file.expectedSize, 1L)
                        val frac = if (remote.isUploadingCompleted) 1f else (remote.uploadedSize.toFloat() / total.toFloat()).coerceIn(0f, 0.98f)
                        // UpdateFile fires many times a second during an
                        // upload and this state is collected at the app root;
                        // a progress bar doesn't need more than ~5 updates/s.
                        val nowMs = System.currentTimeMillis()
                        if (remote.isUploadingCompleted || nowMs - lastUploadProgressPublishMs >= 200L) {
                            lastUploadProgressPublishMs = nowMs
                            _photoUploadState.value = PhotoUploadUiState(
                                isUploading = !remote.isUploadingCompleted,
                                progress = frac,
                                errorMessage = null
                            )
                        }
                    }
                }
                if (file.local?.isDownloadingCompleted == true && !path.isNullOrEmpty()) {
                    downloadedFiles[file.id] = path
                    if (stickerOrGifFileIds.contains(file.id)) {
                        _fileDownloadTick.value = _fileDownloadTick.value + 1
                    }
                    if (chatAvatarFileIds.contains(file.id)) {
                        publishChats()
                    }
                    if (contactAvatarFileIds.contains(file.id)) {
                        publishContacts()
                    }
                    _callState.value?.let { call ->
                        if (chatAvatarFileIds.contains(file.id) ||
                            contactAvatarFileIds.contains(file.id)
                        ) {
                            refreshCallPeerInfo(call.userId)
                        }
                    }
                    usersMap[myUserId]?.let { me ->
                        if (me.profilePhoto?.small?.id == file.id || me.profilePhoto?.big?.id == file.id) {
                            publishProfile(me, _profile.value.bio)
                        }
                    }
                }
                if (activeChatId != null && (
                        activeMessageFileIds.contains(file.id) ||
                            file.remote?.isUploadingActive == true ||
                            file.remote?.isUploadingCompleted == true
                        )
                ) {
                    // Completion is published immediately so media appears
                    // the moment it lands. Pure progress ticks are throttled:
                    // remapping every message in the chat (and recomposing
                    // the screen) on each of TDLib's many progress updates
                    // per second was the main jank while media downloaded.
                    // Note: remote.isUploadingCompleted is also true for
                    // ordinary received media, so "nothing in flight" is
                    // the reliable sign that this isn't a progress tick.
                    val finished = file.local?.isDownloadingActive != true &&
                        file.remote?.isUploadingActive != true
                    val nowMs = System.currentTimeMillis()
                    if (finished || nowMs - lastFileProgressPublishMs >= 300L) {
                        lastFileProgressPublishMs = nowMs
                        publishActiveMessages()
                    }
                }
            }
            is TdApi.UpdateCall -> handleCallUpdate(obj.call)
            is TdApi.UpdateNewCallSignalingData -> {
                // Feed the VoIP engine when one is running; otherwise keep
                // a small buffer, because signaling can arrive just before
                // CallStateReady starts the engine. With no engine at all
                // the payload is eventually dropped and audio stays off.
                // Only sizes are logged, never the payload itself.
                val data = obj.data
                if (data != null && data.isNotEmpty()) {
                    synchronized(callLock) {
                        val engine = voipEngine
                        if (engine != null && voipRunning && voipCallId == obj.callId) {
                            runCatching { engine.receiveSignalingData(obj.callId, data) }
                                .onFailure { Log.w("ZixCall", "VoIP signaling failed", it) }
                        } else {
                            pendingCallSignaling += obj.callId to data
                            while (pendingCallSignaling.size > 64) {
                                pendingCallSignaling.removeAt(0)
                            }
                            Log.d(
                                "ZixCall",
                                "call signaling buffered: callId=${obj.callId} " +
                                    "bytes=${data.size} engine=${engine != null}"
                            )
                        }
                    }
                }
            }
        }
    }

    private fun handleAuthorizationState(state: TdApi.AuthorizationState?) {
        tdAuthState = state
        val stateName = state?.let { it::class.java.simpleName } ?: "null"
        appendAuthLog("UpdateAuthState -> $stateName (phoneMode=$userSelectedPhoneMode, pendingPhone=${pendingPhoneAfterReset != null}, pendingQr=$pendingQrAfterReset)")
        updateDiagnostics { it.copy(tdAuthState = stateName) }

        when (state) {
            is TdApi.AuthorizationStateWaitTdlibParameters -> {
                tdlibParametersAccepted = false
                qrRequestInFlight = false
                val (apiId, apiHash) = resolveCredentials()
                if (apiId <= 0 || apiHash.isEmpty() || apiHash == "YOUR_TELEGRAM_API_HASH") {
                    val (heb, raw) = TdMessageFormatter.formatAuthError(400, "API_ID_INVALID")
                    appendAuthLog("SetTdlibParameters aborted: $raw")
                    _authState.value = AuthUiState.NativeError(heb, raw)
                    return
                }
                val baseDir = tdlibBaseDir()
                val filesDir = File(baseDir, "files")
                baseDir.mkdirs()
                filesDir.mkdirs()

                val params = TdApi.SetTdlibParameters(
                    false,
                    baseDir.absolutePath,
                    filesDir.absolutePath,
                    byteArrayOf(),
                    true,
                    true,
                    true,
                    true,
                    apiId,
                    apiHash,
                    "he",
                    (Build.MODEL ?: "").ifBlank { "Android" },
                    (Build.VERSION.RELEASE ?: "").ifBlank { "14" },
                    "1.0"
                )
                client.send(params) { result ->
                    if (result is TdApi.Ok) {
                        appendAuthLog("SetTdlibParameters -> Ok")
                        tdlibParametersAccepted = true
                        applyFastTransferOptions()
                    } else if (result is TdApi.Error) {
                        tdlibParametersAccepted = false
                        val (heb, raw) = TdMessageFormatter.formatAuthError(result.code, result.message)
                        appendAuthLog("SetTdlibParameters -> Error($raw)")
                        updateDiagnostics {
                            it.copy(
                                lastQrError = heb,
                                lastQrErrorRaw = raw,
                                lastPhoneError = heb,
                                lastPhoneErrorRaw = raw
                            )
                        }
                        _authState.value = AuthUiState.NativeError(heb, raw)
                    }
                }
            }
            is TdApi.AuthorizationStateWaitPhoneNumber -> {
                tdlibParametersAccepted = true
                qrRequestInFlight = false
                clientResetInFlight = false
                val queuedPhone = pendingPhoneAfterReset
                val queuedQr = pendingQrAfterReset && !userSelectedPhoneMode
                pendingPhoneAfterReset = null
                pendingQrAfterReset = false

                when {
                    queuedPhone != null -> {
                        _authState.value = AuthUiState.WaitMethodChoice(
                            isLoading = true,
                            statusMessage = "שולח מספר טלפון לאימות..."
                        )
                        sendPhoneNumberInternal(queuedPhone)
                    }
                    queuedQr -> sendQrRequestInternal()
                    else -> {
                        val existingErr = if (userSelectedPhoneMode) _diagnostics.value.lastPhoneError else _diagnostics.value.lastQrError
                        val existingRaw = if (userSelectedPhoneMode) _diagnostics.value.lastPhoneErrorRaw else _diagnostics.value.lastQrErrorRaw
                        _authState.value = AuthUiState.WaitMethodChoice(
                            isLoading = false,
                            statusMessage = null,
                            errorMessage = existingErr,
                            errorRaw = existingRaw
                        )
                    }
                }
            }
            is TdApi.AuthorizationStateWaitOtherDeviceConfirmation -> {
                tdlibParametersAccepted = true
                qrRequestInFlight = false
                pendingQrAfterReset = false
                if (userSelectedPhoneMode) {
                    _authState.value = AuthUiState.WaitMethodChoice(
                        isLoading = true,
                        statusMessage = if (pendingPhoneAfterReset != null) {
                            "סוגר מצב QR ושולח מספר..."
                        } else {
                            "מכין התחברות עם מספר טלפון..."
                        },
                        errorMessage = _diagnostics.value.lastPhoneError,
                        errorRaw = _diagnostics.value.lastPhoneErrorRaw
                    )
                    if (!clientResetInFlight) {
                        closeClientForReset(forPhone = true)
                    }
                    return
                }
                updateDiagnostics { it.copy(lastQrError = null, lastQrErrorRaw = null) }
                _authState.value = AuthUiState.WaitQrConfirmation(
                    link = state.link,
                    generatedAtMillis = System.currentTimeMillis()
                )
            }
            is TdApi.AuthorizationStateWaitCode -> {
                tdlibParametersAccepted = true
                qrRequestInFlight = false
                clientResetInFlight = false
                unexpectedStateRetried = false
                updateDiagnostics { it.copy(lastPhoneError = null, lastPhoneErrorRaw = null) }
                val codeInfo = state.codeInfo
                val codeType = codeInfo?.type
                _authState.value = AuthUiState.WaitCode(
                    phoneNumber = codeInfo?.phoneNumber?.takeIf { it.isNotBlank() } ?: currentPhoneNumber,
                    codeLength = TdMessageFormatter.codeLengthOf(codeType),
                    deliveryHint = TdMessageFormatter.formatCodeDeliveryHint(codeType),
                    timeoutSec = codeInfo?.timeout ?: 0,
                    hasNextType = codeInfo?.nextType != null,
                    nextTypeLabel = TdMessageFormatter.formatNextCodeLabel(codeInfo?.nextType)
                )
            }
            is TdApi.AuthorizationStateWaitEmailAddress -> {
                tdlibParametersAccepted = true
                qrRequestInFlight = false
                clientResetInFlight = false
                unexpectedStateRetried = false
                updateDiagnostics { it.copy(lastPhoneError = null, lastPhoneErrorRaw = null) }
                _authState.value = AuthUiState.WaitEmailAddress(
                    phoneNumber = currentPhoneNumber,
                    allowGoogleId = state.allowGoogleId,
                    allowAppleId = state.allowAppleId
                )
            }
            is TdApi.AuthorizationStateWaitEmailCode -> {
                tdlibParametersAccepted = true
                qrRequestInFlight = false
                clientResetInFlight = false
                unexpectedStateRetried = false
                updateDiagnostics { it.copy(lastPhoneError = null, lastPhoneErrorRaw = null) }
                val info = state.codeInfo
                val resetWait = when (val rs = state.emailAddressResetState) {
                    is TdApi.EmailAddressResetStateAvailable -> rs.waitPeriod
                    else -> 0
                }
                val resetIn = when (val rs = state.emailAddressResetState) {
                    is TdApi.EmailAddressResetStatePending -> rs.resetIn
                    else -> 0
                }
                _authState.value = AuthUiState.WaitEmailCode(
                    phoneNumber = currentPhoneNumber,
                    emailPattern = info?.emailAddressPattern.orEmpty(),
                    codeLength = (info?.length ?: 6).coerceAtLeast(4),
                    allowGoogleId = state.allowGoogleId,
                    allowAppleId = state.allowAppleId,
                    resetWaitPeriodSec = resetWait,
                    resetInSec = resetIn
                )
            }
            is TdApi.AuthorizationStateWaitPassword -> {
                tdlibParametersAccepted = true
                qrRequestInFlight = false
                clientResetInFlight = false
                unexpectedStateRetried = false
                _authState.value = AuthUiState.WaitPassword(
                    passwordHint = state.passwordHint.orEmpty(),
                    hasRecoveryEmail = state.hasRecoveryEmailAddress,
                    recoveryEmailPattern = state.recoveryEmailAddressPattern.orEmpty()
                )
            }
            is TdApi.AuthorizationStateWaitRegistration -> {
                tdlibParametersAccepted = true
                qrRequestInFlight = false
                clientResetInFlight = false
                unexpectedStateRetried = false
                val tos = state.termsOfService
                _authState.value = AuthUiState.WaitRegistration(
                    termsText = tos?.text?.text.orEmpty(),
                    minUserAge = tos?.minUserAge ?: 0
                )
            }
            is TdApi.AuthorizationStateReady -> {
                tdlibParametersAccepted = true
                qrRequestInFlight = false
                clientResetInFlight = false
                unexpectedStateRetried = false
                pendingQrAfterReset = false
                pendingPhoneAfterReset = null
                _authState.value = AuthUiState.Ready
                loadMe()
                loadChats()
                loadArchiveChats()
                loadContacts()
            }
            is TdApi.AuthorizationStateLoggingOut -> {
                _authState.value = AuthUiState.LoggingOut
            }
            is TdApi.AuthorizationStateClosing -> {
                if (userSelectedPhoneMode && _authState.value !is AuthUiState.LoggingOut) {
                    _authState.value = AuthUiState.WaitMethodChoice(
                        isLoading = true,
                        statusMessage = if (pendingPhoneAfterReset != null) {
                            "סוגר מצב QR ושולח מספר..."
                        } else {
                            "מאתחל חיבור..."
                        }
                    )
                }
            }
            is TdApi.AuthorizationStateClosed -> {
                tdlibParametersAccepted = false
                qrRequestInFlight = false
                clientResetInFlight = false
                chatsMap.clear()
                usersMap.clear()
                supergroupsMap.clear()
                supergroupFullInfoMap.clear()
                basicGroupsMap.clear()
                myChatMembersMap.clear()
                filesMap.clear()
                activeMessagesMap.clear()
                synchronized(recentChatMessagesCache) { recentChatMessagesCache.clear() }
                downloadedFiles.clear()
                pendingRepliedPrefetches.clear()
                openedViewOnceMessageIds.clear()
                activeChatId = null
                myUserId = 0L
                synchronized(callLock) {
                    callDismissJob?.cancel()
                    callDismissJob = null
                    _callState.value = null
                }
                canBeCalledMap.clear()
                _chats.value = emptyList()
                _archivedChats.value = emptyList()
                _chatFolders.value = emptyList()
                _totalUnreadCount.value = 0
                _contacts.value = emptyList()
                _activeChatMessages.value = emptyList()
                _pinnedMessage.value = null
                _activeChatAccess.value = ChatAccessStateUi()
                _profile.value = ProfileUi()
                if (pendingPhoneAfterReset != null || userSelectedPhoneMode) {
                    _authState.value = AuthUiState.WaitMethodChoice(
                        isLoading = true,
                        statusMessage = if (pendingPhoneAfterReset != null) {
                            "מתחבר מחדש ושולח מספר..."
                        } else {
                            "מאתחל חיבור..."
                        }
                    )
                } else if (!pendingQrAfterReset) {
                    _authState.value = AuthUiState.Initializing
                }
                initClient()
            }
        }
    }

    private fun closeClientForReset(forPhone: Boolean) {
        if (clientResetInFlight) {
            appendAuthLog("closeClientForReset skipped (already in flight)")
            return
        }
        val activeClient = client
        if (activeClient == null) {
            appendAuthLog("closeClientForReset: client was null, calling initClient()")
            initClient()
            return
        }
        clientResetInFlight = true
        appendAuthLog("Close() -> sending (forPhone=$forPhone)")
        activeClient.send(TdApi.Close()) { res ->
            if (res is TdApi.Ok) {
                appendAuthLog("Close() -> Ok")
            } else if (res is TdApi.Error) {
                clientResetInFlight = false
                val (heb, raw) = TdMessageFormatter.formatAuthError(res.code, res.message)
                appendAuthLog("Close() -> Error($raw)")
                if (forPhone) {
                    pendingPhoneAfterReset = null
                    updateDiagnostics { it.copy(lastPhoneError = heb, lastPhoneErrorRaw = raw) }
                    _authState.value = AuthUiState.WaitMethodChoice(
                        isLoading = false,
                        errorMessage = heb,
                        errorRaw = raw
                    )
                } else {
                    pendingQrAfterReset = false
                    updateDiagnostics { it.copy(lastQrError = heb, lastQrErrorRaw = raw) }
                    _authState.value = AuthUiState.WaitMethodChoice(
                        isLoading = false,
                        errorMessage = heb,
                        errorRaw = raw
                    )
                }
            }
        }
    }

    fun requestQrLogin() {
        userSelectedPhoneMode = false
        pendingPhoneAfterReset = null
        updateDiagnostics { it.copy(lastQrError = null, lastQrErrorRaw = null) }
        val current = _authState.value
        if (current is AuthUiState.WaitMethodChoice) {
            _authState.value = current.copy(isLoading = true, statusMessage = "מבקש קוד QR...", errorMessage = null, errorRaw = null)
        } else if (current is AuthUiState.WaitQrConfirmation) {
            _authState.value = current.copy(isRefreshing = true, errorMessage = null, errorRaw = null)
        }

        val state = tdAuthState
        appendAuthLog("requestQrLogin() in state=${state?.let { it::class.java.simpleName }}")
        when {
            !clientResetInFlight && tdlibParametersAccepted &&
                (state is TdApi.AuthorizationStateWaitPhoneNumber || state is TdApi.AuthorizationStateWaitOtherDeviceConfirmation) -> {
                sendQrRequestInternal()
            }
            state is TdApi.AuthorizationStateWaitCode ||
                state is TdApi.AuthorizationStateWaitEmailAddress ||
                state is TdApi.AuthorizationStateWaitEmailCode ||
                state is TdApi.AuthorizationStateWaitPassword ||
                state is TdApi.AuthorizationStateWaitRegistration -> {
                pendingQrAfterReset = true
                closeClientForReset(forPhone = false)
            }
            else -> {
                pendingQrAfterReset = true
                if (client == null) initClient()
            }
        }
    }

    private fun sendQrRequestInternal() {
        qrRequestInFlight = true
        appendAuthLog("RequestQrCodeAuthentication -> sending")
        client.send(TdApi.RequestQrCodeAuthentication(longArrayOf())) { result ->
            qrRequestInFlight = false
            if (result is TdApi.Ok) {
                appendAuthLog("RequestQrCodeAuthentication -> Ok")
            } else if (result is TdApi.Error) {
                val (heb, raw) = TdMessageFormatter.formatAuthError(result.code, result.message)
                appendAuthLog("RequestQrCodeAuthentication -> Error($raw)")
                updateDiagnostics { it.copy(lastQrError = heb, lastQrErrorRaw = raw) }
                val now = _authState.value
                _authState.value = when (now) {
                    is AuthUiState.WaitQrConfirmation -> now.copy(isRefreshing = false, errorMessage = heb, errorRaw = raw)
                    is AuthUiState.WaitMethodChoice -> now.copy(isLoading = false, statusMessage = null, errorMessage = heb, errorRaw = raw)
                    else -> AuthUiState.WaitMethodChoice(isLoading = false, errorMessage = heb, errorRaw = raw)
                }
            }
        }
    }

    fun clearAuthError() {
        updateDiagnostics { it.copy(lastPhoneError = null, lastPhoneErrorRaw = null, lastQrError = null, lastQrErrorRaw = null) }
        when (val now = _authState.value) {
            is AuthUiState.WaitMethodChoice -> if (now.errorMessage != null || now.errorRaw != null) {
                _authState.value = now.copy(errorMessage = null, errorRaw = null)
            }
            is AuthUiState.WaitQrConfirmation -> if (now.errorMessage != null || now.errorRaw != null) {
                _authState.value = now.copy(errorMessage = null, errorRaw = null)
            }
            is AuthUiState.WaitCode -> if (now.errorMessage != null || now.errorRaw != null) {
                _authState.value = now.copy(errorMessage = null, errorRaw = null)
            }
            is AuthUiState.WaitEmailAddress -> if (now.errorMessage != null || now.errorRaw != null) {
                _authState.value = now.copy(errorMessage = null, errorRaw = null)
            }
            is AuthUiState.WaitEmailCode -> if (now.errorMessage != null || now.errorRaw != null) {
                _authState.value = now.copy(errorMessage = null, errorRaw = null)
            }
            is AuthUiState.WaitPassword -> if (now.errorMessage != null || now.errorRaw != null) {
                _authState.value = now.copy(errorMessage = null, errorRaw = null)
            }
            is AuthUiState.WaitRegistration -> if (now.errorMessage != null || now.errorRaw != null) {
                _authState.value = now.copy(errorMessage = null, errorRaw = null)
            }
            else -> Unit
        }
    }

    fun reportClientAuthError(hebrewMessage: String, rawError: String?) {
        appendAuthLog("ClientAuthError: $rawError")
        when (val now = _authState.value) {
            is AuthUiState.WaitEmailAddress -> _authState.value = now.copy(isLoading = false, errorMessage = hebrewMessage, errorRaw = rawError)
            is AuthUiState.WaitEmailCode -> _authState.value = now.copy(isLoading = false, errorMessage = hebrewMessage, errorRaw = rawError)
            is AuthUiState.WaitMethodChoice -> _authState.value = now.copy(isLoading = false, errorMessage = hebrewMessage, errorRaw = rawError)
            else -> Unit
        }
    }

    fun switchToPhoneChoice() {
        userSelectedPhoneMode = true
        pendingQrAfterReset = false
        pendingPhoneAfterReset = null
        unexpectedStateRetried = false
        val state = tdAuthState
        appendAuthLog("switchToPhoneChoice() from state=${state?.let { it::class.java.simpleName }}")
        val needsReset = qrRequestInFlight ||
            state is TdApi.AuthorizationStateWaitOtherDeviceConfirmation ||
            state is TdApi.AuthorizationStateWaitCode ||
            state is TdApi.AuthorizationStateWaitEmailAddress ||
            state is TdApi.AuthorizationStateWaitEmailCode ||
            state is TdApi.AuthorizationStateWaitPassword ||
            state is TdApi.AuthorizationStateWaitRegistration ||
            state is TdApi.AuthorizationStateClosing ||
            state is TdApi.AuthorizationStateClosed
        val phoneErr = _diagnostics.value.lastPhoneError
        val phoneRaw = _diagnostics.value.lastPhoneErrorRaw
        if (needsReset) {
            _authState.value = AuthUiState.WaitMethodChoice(
                isLoading = true,
                statusMessage = "סוגר חיבור קודם ומכין כניסה עם מספר טלפון...",
                errorMessage = phoneErr,
                errorRaw = phoneRaw
            )
            if (state !is TdApi.AuthorizationStateClosing && state !is TdApi.AuthorizationStateClosed) {
                closeClientForReset(forPhone = true)
            } else if (client == null) {
                initClient()
            }
        } else {
            val readyForPhone = tdlibParametersAccepted && state is TdApi.AuthorizationStateWaitPhoneNumber
            _authState.value = AuthUiState.WaitMethodChoice(
                isLoading = !readyForPhone,
                statusMessage = if (readyForPhone) null else "מאתחל חיבור...",
                errorMessage = phoneErr,
                errorRaw = phoneRaw
            )
        }
    }

    /**
     * Normalizes to digits only with country code (no leading '+').
     * A leading '0' becomes '972'. Returns null if invalid length (<7 or >15).
     */
    internal fun normalizeInternationalPhone(raw: String): String? {
        val digitsBuilder = StringBuilder()
        for (ch in raw) {
            if (ch.isDigit()) {
                val d = Character.digit(ch, 10)
                if (d in 0..9) digitsBuilder.append(d)
            }
        }
        var digits = digitsBuilder.toString()
        if (digits.isEmpty()) return null
        digits = when {
            digits.startsWith("00") -> digits.drop(2)
            digits.startsWith("0") -> "972" + digits.drop(1)
            else -> digits
        }
        if (digits.startsWith("9720") && digits.length in 12..14) {
            digits = "972" + digits.drop(4)
        }
        return if (digits.matches("^\\d{7,15}$".toRegex())) digits else null
    }

    fun submitPhoneNumber(rawPhone: String) {
        userSelectedPhoneMode = true
        val normalized = normalizeInternationalPhone(rawPhone)
        if (normalized == null) {
            val (heb, raw) = TdMessageFormatter.formatAuthError(400, "PHONE_NUMBER_INVALID")
            appendAuthLog("submitPhoneNumber validation failed -> $raw")
            updateDiagnostics { it.copy(lastPhoneError = heb, lastPhoneErrorRaw = raw) }
            _authState.value = AuthUiState.WaitMethodChoice(
                isLoading = false,
                statusMessage = null,
                errorMessage = heb,
                errorRaw = raw
            )
            return
        }

        currentPhoneNumber = "+$normalized"
        unexpectedStateRetried = false
        updateDiagnostics { it.copy(lastPhoneError = null, lastPhoneErrorRaw = null) }

        val state = tdAuthState
        appendAuthLog("submitPhoneNumber(len=${normalized.length}, suffix=*${normalized.takeLast(4)}) in state=${state?.let { it::class.java.simpleName }}")
        when {
            !clientResetInFlight && !qrRequestInFlight && tdlibParametersAccepted && state is TdApi.AuthorizationStateWaitPhoneNumber -> {
                _authState.value = AuthUiState.WaitMethodChoice(
                    isLoading = true,
                    statusMessage = "שולח מספר טלפון לאימות..."
                )
                sendPhoneNumberInternal(normalized)
            }
            qrRequestInFlight ||
                state is TdApi.AuthorizationStateWaitOtherDeviceConfirmation ||
                state is TdApi.AuthorizationStateWaitCode ||
                state is TdApi.AuthorizationStateWaitEmailAddress ||
                state is TdApi.AuthorizationStateWaitEmailCode ||
                state is TdApi.AuthorizationStateWaitPassword ||
                state is TdApi.AuthorizationStateWaitRegistration -> {
                _authState.value = AuthUiState.WaitMethodChoice(
                    isLoading = true,
                    statusMessage = "סוגר מצב QR ושולח מספר..."
                )
                pendingPhoneAfterReset = normalized
                pendingQrAfterReset = false
                closeClientForReset(forPhone = true)
            }
            else -> {
                _authState.value = AuthUiState.WaitMethodChoice(
                    isLoading = true,
                    statusMessage = "ממתין לאתחול TDLib..."
                )
                pendingPhoneAfterReset = normalized
                pendingQrAfterReset = false
                if (client == null) initClient()
            }
        }
    }

    private fun sendPhoneNumberInternal(normalizedDigits: String) {
        val settings = TdApi.PhoneNumberAuthenticationSettings(
            false,
            false,
            false,
            false,
            false,
            null,
            null
        )
        appendAuthLog("SetAuthenticationPhoneNumber(digits=*${normalizedDigits.takeLast(4)}, len=${normalizedDigits.length}) -> sending")
        client.send(TdApi.SetAuthenticationPhoneNumber(normalizedDigits, settings)) { result ->
            if (result is TdApi.Ok) {
                appendAuthLog("SetAuthenticationPhoneNumber -> Ok")
            } else if (result is TdApi.Error) {
                val rawErr = result.message.orEmpty()
                val (heb, raw) = TdMessageFormatter.formatAuthError(result.code, result.message)
                appendAuthLog("SetAuthenticationPhoneNumber -> Error($raw)")
                if (result.code == 400 && rawErr.contains("unexpected", ignoreCase = true) && !unexpectedStateRetried) {
                    unexpectedStateRetried = true
                    pendingPhoneAfterReset = normalizedDigits
                    pendingQrAfterReset = false
                    _authState.value = AuthUiState.WaitMethodChoice(
                        isLoading = true,
                        statusMessage = "מאפס מצב התחברות ומנסה שוב..."
                    )
                    closeClientForReset(forPhone = true)
                    return@send
                }
                updateDiagnostics { it.copy(lastPhoneError = heb, lastPhoneErrorRaw = raw) }
                _authState.value = AuthUiState.WaitMethodChoice(
                    isLoading = false,
                    statusMessage = null,
                    errorMessage = heb,
                    errorRaw = raw
                )
            }
        }
    }

    fun submitAuthCode(rawCode: String) {
        val code = rawCode.trim().filter { it.isDigit() }
        val current = _authState.value as? AuthUiState.WaitCode ?: return
        if (code.isEmpty()) {
            val (heb, raw) = TdMessageFormatter.formatAuthError(400, "PHONE_CODE_EMPTY")
            _authState.value = current.copy(errorMessage = heb, errorRaw = raw)
            return
        }
        _authState.value = current.copy(isLoading = true, errorMessage = null, errorRaw = null)
        appendAuthLog("CheckAuthenticationCode(len=${code.length}) -> sending")
        client.send(TdApi.CheckAuthenticationCode(code)) { result ->
            if (result is TdApi.Ok) {
                appendAuthLog("CheckAuthenticationCode -> Ok")
            } else if (result is TdApi.Error) {
                val (heb, raw) = TdMessageFormatter.formatAuthError(result.code, result.message)
                appendAuthLog("CheckAuthenticationCode -> Error($raw)")
                val latest = _authState.value as? AuthUiState.WaitCode ?: return@send
                _authState.value = latest.copy(isLoading = false, errorMessage = heb, errorRaw = raw)
            }
        }
    }

    fun resendAuthCode() {
        val current = _authState.value as? AuthUiState.WaitCode ?: return
        _authState.value = current.copy(isLoading = true, errorMessage = null, errorRaw = null)
        appendAuthLog("ResendAuthenticationCode -> sending")
        client.send(TdApi.ResendAuthenticationCode(null)) { result ->
            val latest = _authState.value as? AuthUiState.WaitCode ?: return@send
            if (result is TdApi.Ok) {
                appendAuthLog("ResendAuthenticationCode -> Ok")
                _authState.value = latest.copy(isLoading = false)
            } else if (result is TdApi.Error) {
                val (heb, raw) = TdMessageFormatter.formatAuthError(result.code, result.message)
                appendAuthLog("ResendAuthenticationCode -> Error($raw)")
                _authState.value = latest.copy(isLoading = false, errorMessage = heb, errorRaw = raw)
            }
        }
    }

    fun submitEmailAddress(rawEmail: String) {
        val email = rawEmail.trim()
        val current = _authState.value as? AuthUiState.WaitEmailAddress ?: return
        if (email.isEmpty() || !email.contains("@")) {
            val (heb, raw) = TdMessageFormatter.formatAuthError(400, "EMAIL_INVALID")
            _authState.value = current.copy(errorMessage = heb, errorRaw = raw)
            return
        }
        _authState.value = current.copy(isLoading = true, errorMessage = null, errorRaw = null)
        appendAuthLog("SetAuthenticationEmailAddress -> sending")
        client.send(TdApi.SetAuthenticationEmailAddress(email)) { result ->
            if (result is TdApi.Ok) {
                appendAuthLog("SetAuthenticationEmailAddress -> Ok")
            } else if (result is TdApi.Error) {
                val (heb, raw) = TdMessageFormatter.formatAuthError(result.code, result.message)
                appendAuthLog("SetAuthenticationEmailAddress -> Error($raw)")
                val latest = _authState.value as? AuthUiState.WaitEmailAddress ?: return@send
                _authState.value = latest.copy(isLoading = false, errorMessage = heb, errorRaw = raw)
            }
        }
    }

    fun submitEmailCode(rawCode: String) {
        val code = rawCode.trim()
        val current = _authState.value as? AuthUiState.WaitEmailCode ?: return
        if (code.isEmpty()) {
            val (heb, raw) = TdMessageFormatter.formatAuthError(400, "CODE_INVALID")
            _authState.value = current.copy(errorMessage = heb, errorRaw = raw)
            return
        }
        _authState.value = current.copy(isLoading = true, errorMessage = null, errorRaw = null)
        appendAuthLog("CheckAuthenticationEmailCode(code) -> sending")
        client.send(TdApi.CheckAuthenticationEmailCode(TdApi.EmailAddressAuthenticationCode(code))) { result ->
            if (result is TdApi.Ok) {
                appendAuthLog("CheckAuthenticationEmailCode -> Ok")
            } else if (result is TdApi.Error) {
                val (heb, raw) = TdMessageFormatter.formatAuthError(result.code, result.message)
                appendAuthLog("CheckAuthenticationEmailCode -> Error($raw)")
                val latest = _authState.value as? AuthUiState.WaitEmailCode ?: return@send
                _authState.value = latest.copy(isLoading = false, errorMessage = heb, errorRaw = raw)
            }
        }
    }

    fun submitGoogleEmailIdToken(idToken: String) {
        val now = _authState.value
        when (now) {
            is AuthUiState.WaitEmailAddress -> _authState.value = now.copy(isLoading = true, errorMessage = null, errorRaw = null)
            is AuthUiState.WaitEmailCode -> _authState.value = now.copy(isLoading = true, errorMessage = null, errorRaw = null)
            else -> return
        }
        appendAuthLog("CheckAuthenticationEmailCode(GoogleId) -> sending")
        client.send(TdApi.CheckAuthenticationEmailCode(TdApi.EmailAddressAuthenticationGoogleId(idToken))) { result ->
            if (result is TdApi.Ok) {
                appendAuthLog("CheckAuthenticationEmailCode(GoogleId) -> Ok")
            } else if (result is TdApi.Error) {
                val (heb, raw) = TdMessageFormatter.formatAuthError(result.code, result.message)
                appendAuthLog("CheckAuthenticationEmailCode(GoogleId) -> Error($raw)")
                when (val latest = _authState.value) {
                    is AuthUiState.WaitEmailAddress -> _authState.value = latest.copy(isLoading = false, errorMessage = heb, errorRaw = raw)
                    is AuthUiState.WaitEmailCode -> _authState.value = latest.copy(isLoading = false, errorMessage = heb, errorRaw = raw)
                    else -> Unit
                }
            }
        }
    }

    fun fetchGoogleIdClientId(onResult: (String?) -> Unit) {
        val c = client
        if (c == null) {
            onResult(null)
            return
        }
        c.send(TdApi.GetOption("authentication_google_id_client_id")) { opt1 ->
            val v1 = (opt1 as? TdApi.OptionValueString)?.value?.takeIf { it.isNotBlank() }
            if (v1 != null) {
                onResult(v1)
            } else {
                c.send(TdApi.GetOption("google_id_client_id")) { opt2 ->
                    val v2 = (opt2 as? TdApi.OptionValueString)?.value?.takeIf { it.isNotBlank() }
                    onResult(v2)
                }
            }
        }
    }

    fun resetEmailAddress() {
        val current = _authState.value as? AuthUiState.WaitEmailCode ?: return
        _authState.value = current.copy(isLoading = true, errorMessage = null, errorRaw = null)
        appendAuthLog("ResetAuthenticationEmailAddress -> sending")
        client.send(TdApi.ResetAuthenticationEmailAddress()) { result ->
            if (result is TdApi.Ok) {
                appendAuthLog("ResetAuthenticationEmailAddress -> Ok")
            } else if (result is TdApi.Error) {
                val (heb, raw) = TdMessageFormatter.formatAuthError(result.code, result.message)
                appendAuthLog("ResetAuthenticationEmailAddress -> Error($raw)")
                val latest = _authState.value as? AuthUiState.WaitEmailCode ?: return@send
                _authState.value = latest.copy(isLoading = false, errorMessage = heb, errorRaw = raw)
            }
        }
    }

    fun submitPassword(password: String) {
        val current = _authState.value as? AuthUiState.WaitPassword ?: return
        if (password.isEmpty()) {
            _authState.value = current.copy(
                errorMessage = "יש להזין את סיסמת האימות הדו-שלבי",
                errorRaw = "VALIDATION: PASSWORD_EMPTY"
            )
            return
        }
        _authState.value = current.copy(isLoading = true, errorMessage = null, errorRaw = null)
        appendAuthLog("CheckAuthenticationPassword -> sending")
        client.send(TdApi.CheckAuthenticationPassword(password)) { result ->
            if (result is TdApi.Ok) {
                appendAuthLog("CheckAuthenticationPassword -> Ok")
            } else if (result is TdApi.Error) {
                val (heb, raw) = TdMessageFormatter.formatAuthError(result.code, result.message)
                appendAuthLog("CheckAuthenticationPassword -> Error($raw)")
                val latest = _authState.value as? AuthUiState.WaitPassword ?: return@send
                _authState.value = latest.copy(isLoading = false, errorMessage = heb, errorRaw = raw)
            }
        }
    }

    fun registerUser(firstName: String, lastName: String) {
        val current = _authState.value as? AuthUiState.WaitRegistration ?: return
        val cleanFirst = firstName.trim()
        if (cleanFirst.isEmpty()) {
            val (heb, raw) = TdMessageFormatter.formatAuthError(400, "FIRSTNAME_INVALID")
            _authState.value = current.copy(errorMessage = heb, errorRaw = raw)
            return
        }
        _authState.value = current.copy(isLoading = true, errorMessage = null, errorRaw = null)
        appendAuthLog("RegisterUser -> sending")
        client.send(TdApi.RegisterUser(cleanFirst, lastName.trim(), false)) { result ->
            if (result is TdApi.Ok) {
                appendAuthLog("RegisterUser -> Ok")
            } else if (result is TdApi.Error) {
                val (heb, raw) = TdMessageFormatter.formatAuthError(result.code, result.message)
                appendAuthLog("RegisterUser -> Error($raw)")
                val latest = _authState.value as? AuthUiState.WaitRegistration ?: return@send
                _authState.value = latest.copy(isLoading = false, errorMessage = heb, errorRaw = raw)
            }
        }
    }

    fun logOut() {
        userSelectedPhoneMode = true
        pendingPhoneAfterReset = null
        pendingQrAfterReset = false
        unexpectedStateRetried = false
        updateDiagnostics {
            it.copy(
                lastPhoneError = null,
                lastPhoneErrorRaw = null,
                lastQrError = null,
                lastQrErrorRaw = null
            )
        }
        _authState.value = AuthUiState.LoggingOut
        appendAuthLog("LogOut() -> sending")
        client.send(TdApi.LogOut()) { result ->
            if (result is TdApi.Ok) {
                appendAuthLog("LogOut() -> Ok")
            } else if (result is TdApi.Error) {
                val (_, raw) = TdMessageFormatter.formatAuthError(result.code, result.message)
                appendAuthLog("LogOut() -> Error($raw)")
            }
        }
    }

    /**
     * Loads the next batch of main-list chats. Startup prefetches
     * automatically up to ~200 chats; beyond that each call loads
     * exactly one more batch, driven by scrolling near the end of
     * the list (ChatsScreen), so accounts with more than 200 chats
     * can reach the rest without loading everything up front.
     * Concurrent calls collapse into the one already in flight.
     */
    fun loadChats(limit: Int = 60) {
        if (!loadChatsInFlight.compareAndSet(false, true)) return
        val countBefore = chatsMap.size
        _isLoadingChats.value = true
        client.send(TdApi.LoadChats(TdApi.ChatListMain(), limit)) { result ->
            loadChatsInFlight.set(false)
            _isLoadingChats.value = false
            if (result is TdApi.Ok) {
                val countNow = chatsMap.size
                if (countNow > countBefore && countNow < 200) {
                    loadChats(limit)
                }
            }
        }
    }

    fun loadArchiveChats(limit: Int = 40) {
        client.send(TdApi.LoadChats(TdApi.ChatListArchive(), limit)) { }
    }

    fun loadFolderChats(folderId: Int, limit: Int = 40) {
        client.send(TdApi.LoadChats(TdApi.ChatListFolder(folderId), limit)) { }
    }

    fun loadContacts() {
        client.send(TdApi.GetContacts()) { result ->
            if (result is TdApi.Users) {
                result.userIds.forEach { userId ->
                    client.send(TdApi.GetUser(userId)) { userObj ->
                        if (userObj is TdApi.User) {
                            usersMap[userObj.id] = userObj
                            prefetchUserAvatar(userObj)
                            publishContacts()
                        }
                    }
                }
            }
        }
    }

    fun loadMe() {
        client.send(TdApi.GetMe()) { result ->
            if (result is TdApi.User) {
                myUserId = result.id
                usersMap[result.id] = result
                prefetchUserAvatar(result)
                publishProfile(result, _profile.value.bio)
                client.send(TdApi.GetUserFullInfo(result.id)) { fullObj ->
                    if (fullObj is TdApi.UserFullInfo) {
                        val bday = fullObj.birthdate
                        val bdayText = if (bday != null) {
                            "${bday.day}/${bday.month}/${bday.year}"
                        } else ""
                        publishProfile(
                            user = result,
                            bio = fullObj.bio?.text.orEmpty(),
                            birthdateText = bdayText,
                            birthDay = bday?.day ?: 0,
                            birthMonth = bday?.month ?: 0,
                            birthYear = bday?.year ?: 0
                        )
                    }
                }
            }
        }
    }

    fun isChatForum(chatId: Long): Boolean {
        val sgType = chatsMap[chatId]?.type as? TdApi.ChatTypeSupergroup ?: return false
        return supergroupsMap[sgType.supergroupId]?.isForum == true
    }

    internal fun activeSendTopic(chatId: Long): TdApi.MessageTopic? {
        val tid = activeForumTopicId
        return if (chatId == activeChatId && tid != null && tid != 0) {
            TdApi.MessageTopicForum(tid)
        } else {
            null
        }
    }

    fun loadChatForumTopics(chatId: Long, query: String = "") {
        _isLoadingForumTopics.value = true
        recomputeActiveChatAccess(chatId)
        refreshActiveChatAccess(chatId)
        client.send(TdApi.GetForumTopics(chatId, query, 0, 0L, 0, 100)) { obj ->
            _isLoadingForumTopics.value = false
            if (obj is TdApi.ForumTopics) {
                val list = obj.topics?.mapNotNull { t ->
                    val info = t.info ?: return@mapNotNull null
                    val lastMsg = t.lastMessage
                    if (lastMsg != null) ensureSenderUserLoaded(lastMsg.senderId)
                    val senderName = if (lastMsg != null) {
                        resolveSenderNameSnapshot(lastMsg.senderId)
                    } else ""
                    val preview = if (lastMsg != null) {
                        TdMessageFormatter.formatMessagePreview(lastMsg.content)
                    } else ""
                    val formattedTime = if (lastMsg != null && lastMsg.date > 0) {
                        TdMessageFormatter.formatChatTime(lastMsg.date)
                    } else ""
                    ForumTopicListItemUi(
                        topicId = info.forumTopicId,
                        name = info.name.orEmpty().ifBlank { if (info.isGeneral) "כללי" else "נושא" },
                        isGeneral = info.isGeneral,
                        isClosed = info.isClosed,
                        isPinned = t.isPinned,
                        unreadCount = t.unreadCount,
                        lastMessagePreview = preview,
                        lastMessageSender = senderName,
                        formattedTime = formattedTime,
                        iconColor = info.icon?.color ?: 0x6FB9F0
                    )
                }.orEmpty()
                _activeForumTopics.value = list
            }
        }
    }

    private fun resolveSenderNameSnapshot(sender: TdApi.MessageSender?): String {
        return when (sender) {
            is TdApi.MessageSenderUser -> {
                val u = usersMap[sender.userId]
                if (u != null) {
                    listOf(u.firstName.orEmpty(), u.lastName.orEmpty())
                        .filter { it.isNotBlank() }
                        .joinToString(" ")
                        .ifBlank { u.usernames?.editableUsername ?: "משתמש" }
                } else ""
            }
            is TdApi.MessageSenderChat -> chatsMap[sender.chatId]?.title.orEmpty()
            else -> ""
        }
    }

    fun openChat(
        chatId: Long,
        forumTopic: ForumTopicListItemUi? = null,
        targetMessageId: Long? = null
    ) {
        activeChatId = chatId
        activeForumTopicId = forumTopic?.topicId
        _activeForumTopic.value = forumTopic
        activeMessagesMap.clear()
        pendingRepliedPrefetches.clear()

        if (forumTopic == null) {
            val cached = synchronized(recentChatMessagesCache) {
                recentChatMessagesCache[chatId]?.values?.toList().orEmpty()
            }
            if (cached.isNotEmpty()) {
                cached.forEach { activeMessagesMap[it.id] = it }
                publishActiveMessages()
                _isLoadingMessages.value = false
            } else {
                _activeChatMessages.value = emptyList()
                _isLoadingMessages.value = true
            }
        } else {
            _activeChatMessages.value = emptyList()
            _isLoadingMessages.value = true
        }
        _pinnedMessage.value = null
        _chatSearchResults.value = emptyList()
        recomputeActiveChatAccess(chatId)
        refreshActiveChatAccess(chatId)

        client.send(TdApi.OpenChat(chatId)) { }
        if (forumTopic != null) {
            fetchForumTopicHistory(chatId, forumTopic.topicId, fromMessageId = 0L, remainingFetches = 2)
        } else {
            fetchChatHistory(chatId, fromMessageId = 0L, remainingFetches = 2)
            loadPinnedMessage(chatId)
            if (targetMessageId != null && targetMessageId > 0L) {
                focusOrLoadMessage(chatId, targetMessageId)
            }
        }
    }

    fun closeChat(chatId: Long) {
        if (activeChatId == chatId) {
            saveActiveChatToCache(chatId)
            activeChatId = null
            activeForumTopicId = null
            _activeForumTopic.value = null
            activeMessagesMap.clear()
            activeMessageFileIds.clear()
            pendingRepliedPrefetches.clear()
            activeTypingActions.clear()
            isFetchingOlder.set(false)
            _activeChatMessages.value = emptyList()
            _pinnedMessage.value = null
            _chatSearchResults.value = emptyList()
            _activeChatAccess.value = ChatAccessStateUi()
            _activeChatPresence.value = ActiveChatPresenceUi()
        }
        client.send(TdApi.CloseChat(chatId)) { }
    }

    fun refreshActiveChatAccess(chatId: Long) {
        client.send(TdApi.GetChat(chatId)) { obj ->
            val chat = obj as? TdApi.Chat ?: return@send
            chatsMap[chat.id] = chat
            recomputeActiveChatAccess(chat.id)

            if (myUserId > 0L) {
                client.send(TdApi.GetChatMember(chatId, TdApi.MessageSenderUser(myUserId))) { mObj ->
                    if (mObj is TdApi.ChatMember) {
                        myChatMembersMap[chatId] = mObj
                        if (chatId == activeChatId) recomputeActiveChatAccess(chatId)
                    }
                }
            }
            when (val type = chat.type) {
                is TdApi.ChatTypeSupergroup -> {
                    client.send(TdApi.GetSupergroup(type.supergroupId)) { sgObj ->
                        if (sgObj is TdApi.Supergroup) {
                            supergroupsMap[sgObj.id] = sgObj
                            if (chatId == activeChatId) recomputeActiveChatAccess(chatId)
                        }
                    }
                    client.send(TdApi.GetSupergroupFullInfo(type.supergroupId)) { fullObj ->
                        if (fullObj is TdApi.SupergroupFullInfo) {
                            supergroupFullInfoMap[type.supergroupId] = fullObj
                            if (fullObj.linkedChatId != 0L && !chatsMap.containsKey(fullObj.linkedChatId)) {
                                client.send(TdApi.GetChat(fullObj.linkedChatId)) { lc ->
                                    if (lc is TdApi.Chat) {
                                        chatsMap[lc.id] = lc
                                        if (chatId == activeChatId) recomputeActiveChatAccess(chatId)
                                    }
                                }
                            }
                            if (chatId == activeChatId) recomputeActiveChatAccess(chatId)
                        }
                    }
                }
                is TdApi.ChatTypeBasicGroup -> {
                    client.send(TdApi.GetBasicGroup(type.basicGroupId)) { bgObj ->
                        if (bgObj is TdApi.BasicGroup) {
                            basicGroupsMap[bgObj.id] = bgObj
                            if (chatId == activeChatId) recomputeActiveChatAccess(chatId)
                        }
                    }
                }
                else -> Unit
            }
        }
    }

    private fun recomputeActiveChatAccess(chatId: Long) {
        if (chatId != activeChatId) return
        val chat = chatsMap[chatId]
        if (chat == null) {
            _activeChatAccess.value = ChatAccessStateUi(chatId = chatId)
            return
        }
        val isMuted = (chat.notificationSettings?.muteFor ?: 0) > 0
        val protectedContent = chat.hasProtectedContent

        when (val type = chat.type) {
            is TdApi.ChatTypePrivate, is TdApi.ChatTypeSecret -> {
                val peerUserId = when (type) {
                    is TdApi.ChatTypePrivate -> type.userId
                    is TdApi.ChatTypeSecret -> type.userId
                    else -> 0L
                }
                if (peerUserId > 0L && !usersMap.containsKey(peerUserId)) {
                    client.send(TdApi.GetUser(peerUserId)) { uObj ->
                        if (uObj is TdApi.User) {
                            usersMap[uObj.id] = uObj
                            publishActiveChatPresence(chatId)
                        }
                    }
                }
                _activeChatAccess.value = ChatAccessStateUi(
                    chatId = chatId,
                    isPrivateOrSecret = true,
                    isMuted = isMuted,
                    hasProtectedContent = protectedContent
                )
                publishActiveChatPresence(chatId)
            }
            is TdApi.ChatTypeBasicGroup -> {
                val bg = basicGroupsMap[type.basicGroupId]
                val status = myChatMembersMap[chatId]?.status ?: bg?.status
                val (role, isMember, perms) = resolveMemberPermissions(chat.permissions, status, isChannel = false)
                _activeChatAccess.value = ChatAccessStateUi(
                    chatId = chatId,
                    isPrivateOrSecret = false,
                    isBasicGroup = true,
                    isMuted = isMuted,
                    memberRole = role,
                    isMember = isMember,
                    canPostInChannel = false,
                    effectivePermissions = perms,
                    hasProtectedContent = protectedContent,
                    memberCount = bg?.memberCount ?: 0
                )
            }
            is TdApi.ChatTypeSupergroup -> {
                val sg = supergroupsMap[type.supergroupId]
                val full = supergroupFullInfoMap[type.supergroupId]
                val isChannel = type.isChannel || sg?.isChannel == true
                val status = myChatMembersMap[chatId]?.status ?: sg?.status
                val (role, isMember, groupPerms) = resolveMemberPermissions(chat.permissions, status, isChannel)
                val canPostInChannel = if (isChannel) {
                    status is TdApi.ChatMemberStatusCreator ||
                        (status is TdApi.ChatMemberStatusAdministrator && status.rights?.canPostMessages == true)
                } else true
                val effectivePerms = if (isChannel) {
                    if (canPostInChannel) ChatPermissionsUi() else ChatPermissionsUi.allMuted()
                } else {
                    groupPerms
                }
                val bypassSlowMode = role == MemberRole.CREATOR || role == MemberRole.ADMIN
                val slowDelay = if (bypassSlowMode) 0 else (full?.slowModeDelay ?: 0)
                val slowRem = if (bypassSlowMode) 0 else kotlin.math.ceil(full?.slowModeDelayExpiresIn ?: 0.0).toInt().coerceAtLeast(0)
                val linkedId = full?.linkedChatId ?: 0L
                val linkedTitle = if (linkedId != 0L) chatsMap[linkedId]?.title.orEmpty() else ""

                _activeChatAccess.value = ChatAccessStateUi(
                    chatId = chatId,
                    isPrivateOrSecret = false,
                    isChannel = isChannel,
                    isSupergroup = !isChannel,
                    isForum = sg?.isForum == true,
                    isMuted = isMuted,
                    memberRole = role,
                    isMember = isMember,
                    canPostInChannel = canPostInChannel,
                    effectivePermissions = effectivePerms,
                    slowModeDelaySec = slowDelay,
                    slowModeRemainingInitialSec = slowRem,
                    slowModeMeasuredAtMs = System.currentTimeMillis(),
                    hasProtectedContent = protectedContent,
                    linkedChatId = linkedId,
                    linkedChatTitle = linkedTitle,
                    memberCount = full?.memberCount ?: sg?.memberCount ?: 0,
                    joinToSendMessages = sg?.joinToSendMessages == true,
                    joinByRequest = sg?.joinByRequest == true
                )
            }
            else -> {
                _activeChatAccess.value = ChatAccessStateUi(
                    chatId = chatId,
                    isPrivateOrSecret = true,
                    isMuted = isMuted,
                    hasProtectedContent = protectedContent
                )
                publishActiveChatPresence(chatId)
            }
        }
        publishActiveChatPresence(chatId)
    }

    private fun publishActiveChatPresence(chatId: Long) {
        if (chatId != activeChatId) return
        val chat = chatsMap[chatId] ?: return
        val now = System.currentTimeMillis()
        val activeActions = activeTypingActions.entries.filter { it.value.second > now }
        val isTyping = activeActions.isNotEmpty()
        val typingLabel = activeActions.firstOrNull()?.value?.first.orEmpty()

        val peerUserId = when (val t = chat.type) {
            is TdApi.ChatTypePrivate -> t.userId
            is TdApi.ChatTypeSecret -> t.userId
            else -> 0L
        }
        val isPrivate = peerUserId > 0L
        val (statusText, isOnline) = if (isPrivate) {
            val u = usersMap[peerUserId]
            if (u != null) TdMessageFormatter.formatUserStatus(u.status) else ("" to false)
        } else {
            "" to false
        }
        _activeChatPresence.value = ActiveChatPresenceUi(
            chatId = chatId,
            isPrivateChat = isPrivate,
            isOnline = isOnline,
            statusText = statusText,
            isTyping = isTyping,
            typingLabel = typingLabel
        )
    }

    private fun resolveMemberPermissions(
        chatPerms: TdApi.ChatPermissions?,
        status: TdApi.ChatMemberStatus?,
        isChannel: Boolean
    ): Triple<MemberRole, Boolean, ChatPermissionsUi> {
        val base = ChatPermissionsUi.fromTd(chatPerms)
        return when (status) {
            is TdApi.ChatMemberStatusCreator -> Triple(MemberRole.CREATOR, true, ChatPermissionsUi())
            is TdApi.ChatMemberStatusAdministrator -> Triple(MemberRole.ADMIN, true, ChatPermissionsUi())
            is TdApi.ChatMemberStatusBanned -> Triple(MemberRole.BANNED, false, ChatPermissionsUi.allMuted())
            is TdApi.ChatMemberStatusLeft -> Triple(MemberRole.LEFT, false, ChatPermissionsUi.allMuted())
            is TdApi.ChatMemberStatusRestricted -> {
                if (!status.isMember) {
                    Triple(MemberRole.LEFT, false, ChatPermissionsUi.allMuted())
                } else {
                    val rp = ChatPermissionsUi.fromTd(status.permissions)
                    val merged = ChatPermissionsUi(
                        canSendBasicMessages = base.canSendBasicMessages && rp.canSendBasicMessages,
                        canSendAudios = base.canSendAudios && rp.canSendAudios,
                        canSendDocuments = base.canSendDocuments && rp.canSendDocuments,
                        canSendPhotos = base.canSendPhotos && rp.canSendPhotos,
                        canSendVideos = base.canSendVideos && rp.canSendVideos,
                        canSendVideoNotes = base.canSendVideoNotes && rp.canSendVideoNotes,
                        canSendVoiceNotes = base.canSendVoiceNotes && rp.canSendVoiceNotes,
                        canSendPolls = base.canSendPolls && rp.canSendPolls,
                        canSendOtherMessages = base.canSendOtherMessages && rp.canSendOtherMessages,
                        canAddLinkPreviews = base.canAddLinkPreviews && rp.canAddLinkPreviews,
                        canReactToMessages = base.canReactToMessages && rp.canReactToMessages,
                        canEditTag = base.canEditTag && rp.canEditTag,
                        canChangeInfo = base.canChangeInfo && rp.canChangeInfo,
                        canInviteUsers = base.canInviteUsers && rp.canInviteUsers,
                        canPinMessages = base.canPinMessages && rp.canPinMessages,
                        canCreateTopics = base.canCreateTopics && rp.canCreateTopics
                    )
                    Triple(MemberRole.RESTRICTED, true, if (isChannel) ChatPermissionsUi.allMuted() else merged)
                }
            }
            else -> Triple(MemberRole.MEMBER, true, if (isChannel) ChatPermissionsUi.allMuted() else base)
        }
    }

    fun joinChat(chatId: Long, onDone: (String?) -> Unit) {
        client.send(TdApi.JoinChat(chatId)) { res ->
            if (res is TdApi.Ok) {
                refreshActiveChatAccess(chatId)
                fetchChatHistory(chatId, fromMessageId = 0L, remainingFetches = 1)
                _publicChatResults.value = _publicChatResults.value.map { item ->
                    if (item.chatId == chatId) item.copy(isMember = true) else item
                }
            }
            scope.launch(Dispatchers.Main) {
                onDone(if (res is TdApi.Error) formatTdError(res) else null)
            }
        }
    }

    internal fun noteMessageSentForSlowMode(chatId: Long) {
        val current = _activeChatAccess.value
        if (current.chatId == chatId && current.slowModeDelaySec > 0 &&
            current.memberRole != MemberRole.CREATOR && current.memberRole != MemberRole.ADMIN
        ) {
            _activeChatAccess.value = current.copy(
                slowModeRemainingInitialSec = current.slowModeDelaySec,
                slowModeMeasuredAtMs = System.currentTimeMillis()
            )
        }
    }

    private fun saveActiveChatToCache(chatId: Long) {
        if (activeForumTopicId != null) return
        val snapshot = activeMessagesMap.values
            .filter { it.chatId == chatId }
            .sortedWith(compareByDescending<TdApi.Message> { it.date }.thenByDescending { it.id })
            .take(160)
        if (snapshot.isEmpty()) return
        synchronized(recentChatMessagesCache) {
            val map = LinkedHashMap<Long, TdApi.Message>(snapshot.size)
            snapshot.forEach { map[it.id] = it }
            recentChatMessagesCache[chatId] = map
        }
    }

    fun loadPinnedMessage(chatId: Long) {
        client.send(TdApi.GetChatPinnedMessage(chatId)) { obj ->
            if (chatId != activeChatId) return@send
            if (obj is TdApi.Message) {
                val outboxRead = chatsMap[chatId]?.lastReadOutboxMessageId ?: 0L
                _pinnedMessage.value = TdChatMapper.toChatMessageUi(
                    msg = obj,
                    chatLastReadOutboxMessageId = outboxRead,
                    usersMap = usersMap,
                    chatsMap = chatsMap,
                    messagesMap = activeMessagesMap,
                    resolveFile = ::resolveFile,
                    requestDownloadIfThumb = ::requestFileDownloadIfSmall
                )
            } else {
                _pinnedMessage.value = null
            }
        }
    }

    fun loadOlderMessages(chatId: Long) {
        val oldestId = activeMessagesMap.values
            .minWithOrNull(compareBy<TdApi.Message> { it.date }.thenBy { it.id })
            ?.id ?: 0L
        if (oldestId == 0L) return
        if (!isFetchingOlder.compareAndSet(false, true)) return
        _isLoadingMessages.value = true
        val topicId = activeForumTopicId
        if (topicId != null) {
            fetchForumTopicHistory(chatId, topicId, fromMessageId = oldestId, remainingFetches = 1)
        } else {
            fetchChatHistory(chatId, fromMessageId = oldestId, remainingFetches = 1)
        }
    }

    fun focusOrLoadMessage(chatId: Long, messageId: Long, onReady: () -> Unit = {}) {
        if (chatId != activeChatId || messageId <= 0L) return
        if (activeMessagesMap.containsKey(messageId)) {
            scope.launch(Dispatchers.Main) { onReady() }
            return
        }
        val topicId = activeForumTopicId
        val fn = if (topicId != null) {
            TdApi.GetForumTopicHistory(chatId, topicId, messageId, -15, 35)
        } else {
            TdApi.GetChatHistory(chatId, messageId, -15, 35, false)
        }
        client.send(fn) { result ->
            if (chatId != activeChatId) return@send
            if (result is TdApi.Messages) {
                val msgs = result.messages ?: emptyArray()
                msgs.forEach { msg ->
                    activeMessagesMap[msg.id] = msg
                    ensureSenderUserLoaded(msg.senderId)
                    ensureRepliedMessageLoaded(msg)
                }
                publishActiveMessages()
                scope.launch(Dispatchers.Main) {
                    delay(90)
                    if (chatId == activeChatId) onReady()
                }
            }
        }
    }

    private fun fetchForumTopicHistory(
        chatId: Long,
        topicId: Int,
        fromMessageId: Long,
        remainingFetches: Int
    ) {
        client.send(TdApi.GetForumTopicHistory(chatId, topicId, fromMessageId, 0, 35)) { result ->
            if (chatId != activeChatId || topicId != activeForumTopicId) {
                isFetchingOlder.set(false)
                return@send
            }
            if (result is TdApi.Messages) {
                val msgs = result.messages ?: emptyArray()
                msgs.forEach { msg ->
                    activeMessagesMap[msg.id] = msg
                    ensureSenderUserLoaded(msg.senderId)
                    ensureRepliedMessageLoaded(msg)
                }
                publishActiveMessages()
                val idsToRead = msgs.filter { !it.isOutgoing }.map { it.id }.toLongArray()
                if (idsToRead.isNotEmpty()) {
                    markMessagesRead(chatId, idsToRead)
                }
                if (msgs.isNotEmpty() && remainingFetches > 1 && activeMessagesMap.size < 25) {
                    val nextFromId = msgs.last().id
                    fetchForumTopicHistory(chatId, topicId, nextFromId, remainingFetches - 1)
                } else {
                    isFetchingOlder.set(false)
                    _isLoadingMessages.value = false
                }
            } else {
                isFetchingOlder.set(false)
                _isLoadingMessages.value = false
            }
        }
    }

    private fun fetchChatHistory(chatId: Long, fromMessageId: Long, remainingFetches: Int) {
        client.send(TdApi.GetChatHistory(chatId, fromMessageId, 0, 35, false)) { result ->
            if (chatId != activeChatId || activeForumTopicId != null) {
                isFetchingOlder.set(false)
                return@send
            }
            if (result is TdApi.Messages) {
                val msgs = result.messages ?: emptyArray()
                msgs.forEach { msg ->
                    activeMessagesMap[msg.id] = msg
                    ensureSenderUserLoaded(msg.senderId)
                    ensureRepliedMessageLoaded(msg)
                }
                saveActiveChatToCache(chatId)
                publishActiveMessages()
                val idsToRead = msgs.filter { !it.isOutgoing }.map { it.id }.toLongArray()
                if (idsToRead.isNotEmpty()) {
                    markMessagesRead(chatId, idsToRead)
                }
                if (msgs.isNotEmpty() && remainingFetches > 1 && activeMessagesMap.size < 25) {
                    val nextFromId = msgs.last().id
                    fetchChatHistory(chatId, nextFromId, remainingFetches - 1)
                } else {
                    isFetchingOlder.set(false)
                    _isLoadingMessages.value = false
                }
            } else {
                isFetchingOlder.set(false)
                _isLoadingMessages.value = false
            }
        }
    }

    // Channel Comments
    fun openChannelComments(channelChatId: Long, postMessageId: Long) {
        activeCommentsMap.clear()
        val sourceMsg = activeMessagesMap[postMessageId]
        val postTitle = sourceMsg?.let { TdMessageFormatter.formatMessagePreview(it.content) }.orEmpty()
        _channelComments.value = ChannelCommentsThreadUi(
            channelChatId = channelChatId,
            channelPostId = postMessageId,
            postTitle = postTitle,
            isLoading = true
        )
        client.send(TdApi.GetMessageThread(channelChatId, postMessageId)) { threadObj ->
            if (_channelComments.value.channelChatId != channelChatId ||
                _channelComments.value.channelPostId != postMessageId
            ) return@send

            if (threadObj is TdApi.MessageThreadInfo) {
                val discId = threadObj.chatId
                val threadId = threadObj.messageThreadId
                threadObj.messages?.forEach { m ->
                    activeCommentsMap[m.id] = m
                    ensureSenderUserLoaded(m.senderId)
                }
                if (discId != 0L && discId != activeChatId) {
                    client.send(TdApi.OpenChat(discId)) { }
                }
                _channelComments.value = _channelComments.value.copy(
                    discussionChatId = discId,
                    messageThreadId = threadId,
                    errorMessage = null
                )
                publishChannelComments()
                fetchChannelCommentsHistory(channelChatId, postMessageId, fromMessageId = 0L)
            } else if (threadObj is TdApi.Error) {
                _channelComments.value = _channelComments.value.copy(
                    isLoading = false,
                    errorMessage = formatTdError(threadObj)
                )
            } else {
                _channelComments.value = _channelComments.value.copy(
                    isLoading = false,
                    errorMessage = "לא ניתן לטעון תגובות לפוסט זה"
                )
            }
        }
    }

    fun loadOlderChannelComments() {
        val cur = _channelComments.value
        if (cur.channelChatId == 0L || cur.channelPostId == 0L || cur.isLoading) return
        val oldestId = activeCommentsMap.values
            .minWithOrNull(compareBy<TdApi.Message> { it.date }.thenBy { it.id })
            ?.id ?: 0L
        if (oldestId == 0L) return
        _channelComments.value = cur.copy(isLoading = true)
        fetchChannelCommentsHistory(cur.channelChatId, cur.channelPostId, fromMessageId = oldestId)
    }

    private fun fetchChannelCommentsHistory(
        channelChatId: Long,
        postMessageId: Long,
        fromMessageId: Long
    ) {
        client.send(TdApi.GetMessageThreadHistory(channelChatId, postMessageId, fromMessageId, 0, 40)) { res ->
            val cur = _channelComments.value
            if (cur.channelChatId != channelChatId || cur.channelPostId != postMessageId) return@send
            if (res is TdApi.Messages) {
                res.messages?.forEach { m ->
                    activeCommentsMap[m.id] = m
                    ensureSenderUserLoaded(m.senderId)
                }
                _channelComments.value = _channelComments.value.copy(isLoading = false, errorMessage = null)
                publishChannelComments()
            } else {
                _channelComments.value = _channelComments.value.copy(isLoading = false)
            }
        }
    }

    fun sendChannelComment(
        rawText: String,
        replyToMessageId: Long? = null,
        onError: (String) -> Unit = {}
    ) {
        val text = rawText.trim()
        val cur = _channelComments.value
        if (text.isEmpty() || cur.discussionChatId == 0L || cur.messageThreadId == 0L) return
        val replyTo = replyToMessageId?.let { TdApi.InputMessageReplyToMessage(it, null, 0, "") }
        val topic = TdApi.MessageTopicThread(cur.messageThreadId)
        val content = TdApi.InputMessageText(TdApi.FormattedText(text, null), null, false)
        client.send(TdApi.SendMessage(cur.discussionChatId, topic, replyTo, null, null, content)) { res ->
            if (res is TdApi.Message) {
                activeCommentsMap[res.id] = res
                publishChannelComments()
            } else if (res is TdApi.Error) {
                scope.launch(Dispatchers.Main) { onError(formatTdError(res)) }
            }
        }
    }

    fun closeChannelComments() {
        val discId = _channelComments.value.discussionChatId
        if (discId != 0L && discId != activeChatId) {
            client.send(TdApi.CloseChat(discId)) { }
        }
        activeCommentsMap.clear()
        _channelComments.value = ChannelCommentsThreadUi()
    }

    private fun publishChannelComments() {
        if (commentsDirty.getAndSet(true)) return
        scope.launch(mappingDispatcher) {
            delay(60)
            commentsDirty.set(false)
            val cur = _channelComments.value
            if (cur.channelChatId == 0L || cur.channelPostId == 0L) return@launch
            val outboxRead = chatsMap[cur.discussionChatId]?.lastReadOutboxMessageId ?: 0L
            val rawMsgs = activeCommentsMap.values
                .sortedWith(compareByDescending<TdApi.Message> { it.date }.thenByDescending { it.id })
            val list = rawMsgs.map { msg ->
                TdChatMapper.toChatMessageUi(
                    msg = msg,
                    chatLastReadOutboxMessageId = outboxRead,
                    usersMap = usersMap,
                    chatsMap = chatsMap,
                    messagesMap = activeCommentsMap,
                    resolveFile = ::resolveFile,
                    requestDownloadIfThumb = ::requestFileDownloadIfSmall,
                    openedSelfDestructMessageIds = openedViewOnceMessageIds,
                    failedMessageErrors = failedMessageErrors
                )
            }
            _channelComments.value = _channelComments.value.copy(messages = list)
        }
    }

    private fun ensureRepliedMessageLoaded(msg: TdApi.Message) {
        val r = msg.replyTo as? TdApi.MessageReplyToMessage ?: return
        if (r.messageId <= 0L || activeMessagesMap.containsKey(r.messageId)) return
        if (!pendingRepliedPrefetches.add(r.messageId)) return
        client.send(TdApi.GetRepliedMessage(msg.chatId, msg.id)) { obj ->
            if (obj is TdApi.Message && msg.chatId == activeChatId) {
                activeMessagesMap[obj.id] = obj
                ensureSenderUserLoaded(obj.senderId)
                publishActiveMessages()
            }
        }
    }

    /**
     * Send the read receipt for [messageIds]. Automatic callers (chat
     * opened / history loaded / new message in the open chat) use the
     * default and are skipped entirely in ghost-read mode, so reading
     * sends no "seen". Only an explicit user action passes
     * [force] = true (toggleChatReadState) and always goes through.
     */
    private fun markMessagesRead(chatId: Long, messageIds: LongArray, force: Boolean = false) {
        if (messageIds.isEmpty()) return
        if (!force && _ghostReadMode.value) return
        client.send(TdApi.ViewMessages(chatId, messageIds, TdApi.MessageSourceChatHistory(), true)) { }
    }

    fun sendTextMessage(
        chatId: Long,
        rawText: String,
        replyToMessageId: Long? = null,
        disableNotification: Boolean = false,
        scheduleEpochSec: Int = 0,
        onError: (String) -> Unit = {}
    ) {
        val text = rawText.trim()
        if (text.isEmpty()) return
        val replyTo = replyToMessageId?.let { TdApi.InputMessageReplyToMessage(it, null, 0, "") }
        val scheduling = if (scheduleEpochSec > 0) TdApi.MessageSchedulingStateSendAtDate(scheduleEpochSec, 0) else null
        val options = if (disableNotification || scheduling != null) {
            TdApi.MessageSendOptions(null, disableNotification, false, false, false, 0L, false, scheduling, 0L, 0, false)
        } else null
        val content = TdApi.InputMessageText(TdApi.FormattedText(text, null), null, false)
        val topic = activeSendTopic(chatId)
        client.send(TdApi.SendMessage(chatId, topic, replyTo, options, null, content)) { res ->
            if (res is TdApi.Message) {
                onLocalMessageQueued(res)
                noteMessageSentForSlowMode(chatId)
            } else if (res is TdApi.Error) {
                scope.launch(Dispatchers.Main) { onError(formatTdError(res)) }
            }
        }
    }

    fun editMessageText(
        chatId: Long,
        messageId: Long,
        rawNewText: String,
        isCaption: Boolean,
        onDone: (String?) -> Unit
    ) {
        val text = rawNewText.trim()
        if (text.isEmpty() && !isCaption) {
            onDone("הטקסט אינו יכול להיות ריק")
            return
        }
        if (isCaption) {
            client.send(TdApi.EditMessageCaption(chatId, messageId, null, TdApi.FormattedText(text, null), false)) { res ->
                scope.launch(Dispatchers.Main) {
                    onDone(if (res is TdApi.Error) formatTdError(res) else null)
                }
            }
        } else {
            val content = TdApi.InputMessageText(TdApi.FormattedText(text, null), null, false)
            client.send(TdApi.EditMessageText(chatId, messageId, null, content)) { res ->
                scope.launch(Dispatchers.Main) {
                    onDone(if (res is TdApi.Error) formatTdError(res) else null)
                }
            }
        }
    }

    fun forwardMessages(
        fromChatId: Long,
        toChatId: Long,
        messageIds: LongArray,
        sendCopy: Boolean,
        onDone: (String?) -> Unit
    ) {
        if (messageIds.isEmpty()) return
        client.send(TdApi.ForwardMessages(toChatId, null, fromChatId, messageIds, null, sendCopy, false)) { res ->
            scope.launch(Dispatchers.Main) {
                onDone(if (res is TdApi.Error) formatTdError(res) else null)
            }
        }
    }

    fun deleteMessages(
        chatId: Long,
        messageIds: LongArray,
        revoke: Boolean,
        onDone: (String?) -> Unit
    ) {
        if (messageIds.isEmpty()) return
        client.send(TdApi.DeleteMessages(chatId, messageIds, revoke)) { res ->
            if (res is TdApi.Ok) {
                messageIds.forEach {
                    activeMessagesMap.remove(it)
                    failedMessageErrors.remove(it)
                }
                publishActiveMessages()
            }
            scope.launch(Dispatchers.Main) {
                onDone(if (res is TdApi.Error) formatTdError(res) else null)
            }
        }
    }

    fun resendFailedMessage(
        chatId: Long,
        messageId: Long,
        onDone: (String?) -> Unit
    ) {
        failedMessageErrors.remove(messageId)
        client.send(TdApi.ResendMessages(chatId, longArrayOf(messageId), null, 0L)) { res ->
            scope.launch(Dispatchers.Main) {
                onDone(if (res is TdApi.Error) formatTdError(res) else null)
            }
        }
    }

    fun cancelMessageUpload(
        chatId: Long,
        messageId: Long,
        fileId: Int,
        onDone: (String?) -> Unit
    ) {
        if (fileId > 0) {
            client.send(TdApi.CancelPreliminaryUploadFile(fileId)) { }
        }
        // The message is being deleted, so its temp upload copy can go too
        // (on send-failure we keep it, so retry still works).
        activeMessagesMap[messageId]?.let { cleanupTempFileForMessage(it) }
        deleteMessages(chatId, longArrayOf(messageId), revoke = false, onDone = onDone)
    }

    internal fun registerTempUploadPath(path: String) {
        if (path.isNotBlank()) pendingTempUploadPaths[path] = true
    }

    /**
     * TDLib options that speed up transfers. Unknown/unsupported options
     * simply return an error, which we ignore — safe across TDLib versions.
     * Note: TDLib downloads/uploads file parts in parallel internally;
     * there is no public "max parallel downloads" option, so the lever we
     * control is download priority (max 32) plus these options.
     */
    private fun applyFastTransferOptions() {
        val options = listOf(
            // Let TDLib clean old files so the cache never slows transfers.
            "enable_storage_optimizer" to TdApi.OptionValueBoolean(true),
            // Faster upload acknowledgement handling for large files.
            "use_quick_ack" to TdApi.OptionValueBoolean(true),
            // Do not throttle background updates while transferring.
            "ignore_background_updates" to TdApi.OptionValueBoolean(false)
        )
        options.forEach { (name, value) ->
            client.send(TdApi.SetOption(name, value)) { }
        }
    }

    /**
     * Start uploading a local file to Telegram servers right away at max
     * priority, so by the time the message is sent most bytes are already
     * there. No app-side size cap: Telegram itself allows up to 2GB
     * (4GB with Premium), and documents are sent uncompressed.
     */
    internal fun preliminaryUpload(localPath: String, kind: PendingAttachmentKind) {
        if (localPath.isBlank()) return
        val fileType: TdApi.FileType = when (kind) {
            PendingAttachmentKind.PHOTO -> TdApi.FileTypePhoto()
            PendingAttachmentKind.VIDEO, PendingAttachmentKind.VIDEO_NOTE -> TdApi.FileTypeVideo()
            PendingAttachmentKind.AUDIO -> TdApi.FileTypeAudio()
            else -> TdApi.FileTypeDocument()
        }
        client.send(
            TdApi.PreliminaryUploadFile(TdApi.InputFileLocal(localPath), fileType, 32)
        ) { }
    }

    internal fun onLocalMessageQueued(msg: TdApi.Message) {
        if (msg.chatId == activeChatId) {
            activeMessagesMap[msg.id] = msg
            publishActiveMessages()
        }
    }

    private fun cleanupTempFileForMessage(msg: TdApi.Message) {
        val localPath = when (val c = msg.content) {
            is TdApi.MessageDocument -> c.document?.document?.local?.path
            is TdApi.MessagePhoto -> c.photo?.sizes?.lastOrNull()?.photo?.local?.path
            is TdApi.MessageVideo -> c.video?.video?.local?.path
            is TdApi.MessageAudio -> c.audio?.audio?.local?.path
            is TdApi.MessageVoiceNote -> c.voiceNote?.voice?.local?.path
            is TdApi.MessageVideoNote -> c.videoNote?.video?.local?.path
            else -> null
        } ?: return
        if (pendingTempUploadPaths.remove(localPath) == true) {
            scope.launch(Dispatchers.IO) {
                runCatching {
                    val f = File(localPath)
                    if (f.exists()) f.delete()
                    val parent = f.parentFile
                    if (parent != null && parent.name.all { it.isDigit() } && parent.list()?.isEmpty() == true) {
                        parent.delete()
                    }
                }
            }
        }
    }

    fun pinOrUnpinMessage(
        chatId: Long,
        messageId: Long,
        unpin: Boolean,
        onDone: (String?) -> Unit
    ) {
        val fn = if (unpin) {
            TdApi.UnpinChatMessage(chatId, messageId)
        } else {
            TdApi.PinChatMessage(chatId, messageId, false, false)
        }
        client.send(fn) { res ->
            if (res is TdApi.Ok) loadPinnedMessage(chatId)
            scope.launch(Dispatchers.Main) {
                onDone(if (res is TdApi.Error) formatTdError(res) else null)
            }
        }
    }

    fun toggleMessageReaction(
        chatId: Long,
        messageId: Long,
        emoji: String,
        currentlyChosen: Boolean,
        onError: (String) -> Unit = {}
    ) {
        val activeMsg = activeMessagesMap[messageId]?.takeIf { it.chatId == chatId }
        val commentMsg = activeCommentsMap[messageId]?.takeIf { it.chatId == chatId }
        val prevActiveReactions = activeMsg?.interactionInfo?.reactions?.reactions
        val prevActiveInfo = activeMsg?.interactionInfo
        val prevCommentReactions = commentMsg?.interactionInfo?.reactions?.reactions
        val prevCommentInfo = commentMsg?.interactionInfo

        if (activeMsg != null) {
            applyOptimisticReaction(activeMsg, emoji, currentlyChosen)
            if (chatId == activeChatId) publishActiveMessages()
        }
        if (commentMsg != null) {
            applyOptimisticReaction(commentMsg, emoji, currentlyChosen)
            if (chatId == _channelComments.value.discussionChatId) publishChannelComments()
        }

        val type = TdApi.ReactionTypeEmoji(emoji)
        val fn = if (currentlyChosen) {
            TdApi.RemoveMessageReaction(chatId, messageId, type)
        } else {
            TdApi.AddMessageReaction(chatId, messageId, type, false, true)
        }
        client.send(fn) { res ->
            if (res is TdApi.Error) {
                if (activeMsg != null) {
                    activeMsg.interactionInfo = prevActiveInfo
                    prevActiveInfo?.reactions?.reactions = prevActiveReactions
                    if (chatId == activeChatId) publishActiveMessages()
                }
                if (commentMsg != null) {
                    commentMsg.interactionInfo = prevCommentInfo
                    prevCommentInfo?.reactions?.reactions = prevCommentReactions
                    if (chatId == _channelComments.value.discussionChatId) publishChannelComments()
                }
                scope.launch(Dispatchers.Main) { onError(formatTdError(res)) }
            }
        }
    }

    private fun applyOptimisticReaction(
        msg: TdApi.Message,
        emoji: String,
        currentlyChosen: Boolean
    ) {
        val prevInfo = msg.interactionInfo
        val existingList = prevInfo?.reactions?.reactions?.toMutableList() ?: mutableListOf()
        val idx = existingList.indexOfFirst { (it.type as? TdApi.ReactionTypeEmoji)?.emoji == emoji }
        if (currentlyChosen) {
            if (idx >= 0) {
                val cur = existingList[idx]
                val nextCount = (cur.totalCount - 1).coerceAtLeast(0)
                if (nextCount == 0) {
                    existingList.removeAt(idx)
                } else {
                    existingList[idx] = TdApi.MessageReaction().apply {
                        type = cur.type
                        totalCount = nextCount
                        isChosen = false
                    }
                }
            }
        } else {
            if (idx >= 0) {
                val cur = existingList[idx]
                existingList[idx] = TdApi.MessageReaction().apply {
                    type = cur.type
                    totalCount = cur.totalCount + if (cur.isChosen) 0 else 1
                    isChosen = true
                }
            } else {
                existingList.add(
                    TdApi.MessageReaction().apply {
                        type = TdApi.ReactionTypeEmoji(emoji)
                        totalCount = 1
                        isChosen = true
                    }
                )
            }
        }
        val nextReactionsObj = TdApi.MessageReactions().apply {
            reactions = existingList.toTypedArray()
        }
        msg.interactionInfo = TdApi.MessageInteractionInfo().apply {
            replyInfo = prevInfo?.replyInfo
            reactions = nextReactionsObj
        }
    }

    fun getMessageProperties(
        chatId: Long,
        messageId: Long,
        onLoaded: (MessageActionCapabilities) -> Unit
    ) {
        val msg = activeMessagesMap[messageId]
        val isSelfDestruct = msg?.selfDestructType != null ||
            (msg?.content as? TdApi.MessagePhoto)?.isSecret == true ||
            (msg?.content as? TdApi.MessageVideo)?.isSecret == true ||
            (msg?.content as? TdApi.MessageVideoNote)?.isSecret == true
        val hasMedia = msg?.content is TdApi.MessagePhoto ||
            msg?.content is TdApi.MessageVideo ||
            msg?.content is TdApi.MessageDocument ||
            msg?.content is TdApi.MessageAudio ||
            msg?.content is TdApi.MessageVoiceNote ||
            msg?.content is TdApi.MessageAnimation
        val isProtected = chatsMap[chatId]?.hasProtectedContent == true
        client.send(TdApi.GetMessageProperties(chatId, messageId)) { obj ->
            val caps = if (obj is TdApi.MessageProperties) {
                MessageActionCapabilities(
                    messageId = messageId,
                    canReply = obj.canBeReplied,
                    canCopy = obj.canBeCopied && !isProtected,
                    canForward = obj.canBeForwarded && !isSelfDestruct && !isProtected,
                    canEdit = obj.canBeEdited,
                    canPin = obj.canBePinned,
                    canDeleteForSelf = obj.canBeDeletedOnlyForSelf || obj.canBeDeletedForAllUsers,
                    canDeleteForAll = obj.canBeDeletedForAllUsers,
                    canSaveMedia = obj.canBeSaved && hasMedia && !isSelfDestruct && !isProtected,
                    canReport = obj.canReportChat
                )
            } else {
                MessageActionCapabilities(
                    messageId = messageId,
                    canCopy = !isProtected,
                    canForward = !isSelfDestruct && !isProtected,
                    canEdit = msg?.isOutgoing == true,
                    canDeleteForAll = msg?.isOutgoing == true,
                    canSaveMedia = hasMedia && !isSelfDestruct && !isProtected
                )
            }
            scope.launch(Dispatchers.Main) { onLoaded(caps) }
        }
    }

    fun openViewOnceContent(chatId: Long, messageId: Long) {
        client.send(TdApi.OpenMessageContent(chatId, messageId)) { }
    }

    fun markViewOnceViewerClosed(chatId: Long, messageId: Long) {
        val msg = activeMessagesMap[messageId] ?: return
        if (msg.isOutgoing) return
        val content = msg.content
        val isSelfDestruct = msg.selfDestructType != null ||
            (content is TdApi.MessagePhoto && content.isSecret) ||
            (content is TdApi.MessageVideo && content.isSecret) ||
            (content is TdApi.MessageVideoNote && content.isSecret)
        if (isSelfDestruct) {
            openedViewOnceMessageIds.add(messageId)
            if (chatId == activeChatId) {
                publishActiveMessages()
            }
        }
    }

    fun reportMessages(
        chatId: Long,
        optionId: ByteArray,
        messageIds: LongArray,
        text: String,
        onResult: (ReportPromptUi?, String?) -> Unit
    ) {
        client.send(TdApi.ReportChat(chatId, optionId, messageIds, text)) { res ->
            scope.launch(Dispatchers.Main) {
                when (res) {
                    is TdApi.ReportChatResultOk -> onResult(null, "הדיווח נשלח בהצלחה")
                    is TdApi.ReportChatResultOptionRequired -> {
                        val opts = res.options?.map { ReportOptionUi(it.id, it.text) }.orEmpty()
                        onResult(
                            ReportPromptUi(
                                chatId = chatId,
                                messageIds = messageIds,
                                title = res.title.ifBlank { "בחר סיבת דיווח" },
                                options = opts
                            ),
                            null
                        )
                    }
                    is TdApi.Error -> onResult(null, formatTdError(res))
                    else -> onResult(null, "הדיווח הושלם")
                }
            }
        }
    }

    fun downloadFile(fileId: Int, priority: Int = 32) {
        if (fileId <= 0) return
        // 32 is TDLib's maximum download priority — use it for user-initiated
        // downloads so files arrive as fast as the network allows.
        // NOTE: this legacy path is NOT registered in the download
        // manager; use enqueueManagedDownload for downloads the user
        // should see/pause/resume in DownloadsScreen.
        client.send(TdApi.DownloadFile(fileId, priority.coerceIn(1, 32), 0, 0, false)) { }
    }

    // --- Managed downloads: public API (triplet 1) ---

    /**
     * Register a user-initiated download (with its display name and the
     * chat it came from) and start it when a queue slot is free
     * (max 2 in parallel). A partially downloaded file resumes from its
     * downloaded prefix; an already-completed file is registered as
     * completed. Re-enqueueing the same file resumes it if paused/failed
     * and never duplicates the entry. Returns the entry, or null for an
     * invalid file id.
     */
    fun enqueueManagedDownload(
        fileId: Int,
        fileName: String,
        chatId: Long = 0L,
        chatTitle: String = "",
        mimeType: String = "",
        totalBytes: Long = 0L,
        priority: DownloadPriority = DownloadPriority.NORMAL
    ): ManagedDownload? {
        if (fileId <= 0) return null
        val known = filesMap[fileId]
        val local = known?.local
        val completed = local?.isDownloadingCompleted == true && !local.path.isNullOrBlank()
        return downloadManager.enqueue(
            fileId = fileId,
            fileName = fileName,
            chatId = chatId,
            chatTitle = chatTitle,
            mimeType = mimeType,
            totalBytes = maxOf(totalBytes, known?.size ?: 0L, known?.expectedSize ?: 0L),
            priority = priority,
            alreadyDownloadedBytes = local?.downloadedSize ?: 0L,
            alreadyDownloadedPrefixBytes = local?.downloadedPrefixSize ?: 0L,
            localPath = local?.path,
            alreadyCompleted = completed
        )
    }

    /** Convenience overload for a media item shown in a chat. */
    fun enqueueManagedDownload(
        media: MediaPreviewUi,
        chatId: Long = 0L,
        chatTitle: String = "",
        priority: DownloadPriority = DownloadPriority.NORMAL
    ): ManagedDownload? = enqueueManagedDownload(
        fileId = media.fileId,
        fileName = media.fileName,
        chatId = chatId,
        chatTitle = chatTitle,
        mimeType = media.mimeType,
        totalBytes = media.fileSize,
        priority = priority
    )

    /** Pause via CancelDownloadFile; downloaded bytes stay for resume. */
    fun pauseManagedDownload(fileId: Int): Boolean = downloadManager.pause(fileId)

    /** Resume via DownloadFile from the downloaded-prefix offset. */
    fun resumeManagedDownload(fileId: Int): Boolean = downloadManager.resume(fileId)

    fun setManagedDownloadPriority(fileId: Int, priority: DownloadPriority): Boolean =
        downloadManager.setPriority(fileId, priority)

    /** LOW -> NORMAL -> HIGH -> LOW. */
    fun cycleManagedDownloadPriority(fileId: Int): Boolean =
        downloadManager.cyclePriority(fileId)

    /** Remove from the list (cancels first if downloading). */
    fun removeManagedDownload(fileId: Int): Boolean = downloadManager.remove(fileId)

    fun clearCompletedDownloads() = downloadManager.clearCompleted()

    fun getManagedDownload(fileId: Int): ManagedDownload? = downloadManager.get(fileId)

    /**
     * Save a completed managed download to the gallery/Downloads via
     * [TdMediaSaver]. [onDone] receives a Hebrew result message on the
     * main thread.
     */
    fun saveManagedDownloadToDevice(fileId: Int, onDone: (String) -> Unit) {
        val download = downloadManager.get(fileId)
        val local = download?.localPath
        if (download == null || local.isNullOrBlank() || !File(local).exists()) {
            onDone("ההורדה טרם הושלמה")
            return
        }
        scope.launch {
            val res = TdMediaSaver.saveToGalleryOrDownloads(
                appContext,
                local,
                download.fileName,
                download.mimeType
            )
            val msg = res.getOrElse { it.message ?: "שגיאה בשמירה" }
            scope.launch(Dispatchers.Main) { onDone(msg) }
        }
    }

    fun getFileSnapshot(fileId: Int): TdApi.File? = filesMap[fileId]

    suspend fun queryFile(fileId: Int): TdApi.File? {
        if (fileId <= 0) return null
        filesMap[fileId]?.let { return it }
        return suspendCancellableCoroutine { cont ->
            sendTd(TdApi.GetFile(fileId)) { obj ->
                if (obj is TdApi.File) {
                    filesMap[obj.id] = obj
                    if (cont.isActive) cont.resume(obj)
                } else {
                    if (cont.isActive) cont.resume(null)
                }
            }
        }
    }

    fun requestDownloadRange(fileId: Int, offset: Long, limit: Long, priority: Int = 32) {
        if (fileId <= 0) return
        client.send(TdApi.DownloadFile(fileId, priority.coerceIn(1, 32), offset.coerceAtLeast(0L), limit.coerceAtLeast(0L), false)) { }
    }

    fun saveMediaToDevice(media: MediaPreviewUi, onDone: (String) -> Unit) {
        val local = media.localPath
        if (!local.isNullOrBlank() && File(local).exists()) {
            scope.launch {
                val res = TdMediaSaver.saveToGalleryOrDownloads(
                    appContext,
                    local,
                    media.fileName,
                    media.mimeType
                )
                val msg = res.getOrElse { it.message ?: "שגיאה בשמירה" }
                scope.launch(Dispatchers.Main) { onDone(msg) }
            }
            return
        }
        if (media.fileId <= 0) {
            onDone("אין קובץ זמין לשמירה")
            return
        }
        client.send(TdApi.DownloadFile(media.fileId, 32, 0, 0, true)) { res ->
            if (res is TdApi.File && res.local?.isDownloadingCompleted == true && !res.local?.path.isNullOrBlank()) {
                val saved = TdMediaSaver.saveToGalleryOrDownloads(
                    appContext,
                    res.local.path,
                    media.fileName,
                    media.mimeType
                )
                val msg = saved.getOrElse { it.message ?: "שגיאה בשמירה" }
                scope.launch(Dispatchers.Main) { onDone(msg) }
            } else if (res is TdApi.Error) {
                scope.launch(Dispatchers.Main) { onDone(formatTdError(res)) }
            } else {
                scope.launch(Dispatchers.Main) { onDone("הורדת הקובץ נכשלה") }
            }
        }
    }

    // Chat list actions
    fun toggleChatPinned(chatId: Long, pin: Boolean, onDone: (String?) -> Unit) {
        client.send(TdApi.ToggleChatIsPinned(TdApi.ChatListMain(), chatId, pin)) { res ->
            scope.launch(Dispatchers.Main) {
                onDone(if (res is TdApi.Error) formatTdError(res) else null)
            }
        }
    }

    fun toggleChatMuted(chatId: Long, mute: Boolean, onDone: (String?) -> Unit) {
        val existing = chatsMap[chatId]?.notificationSettings
        val updated = TdApi.ChatNotificationSettings(
            false,
            if (mute) Int.MAX_VALUE else 0,
            existing?.useDefaultSound ?: true,
            existing?.soundId ?: 0L,
            existing?.useDefaultShowPreview ?: true,
            existing?.showPreview ?: true,
            existing?.useDefaultMuteStories ?: true,
            existing?.muteStories ?: false,
            existing?.useDefaultStorySound ?: true,
            existing?.storySoundId ?: 0L,
            existing?.useDefaultShowStoryPoster ?: true,
            existing?.showStoryPoster ?: true,
            existing?.useDefaultDisablePinnedMessageNotifications ?: true,
            existing?.disablePinnedMessageNotifications ?: false,
            existing?.useDefaultDisableMentionNotifications ?: true,
            existing?.disableMentionNotifications ?: false
        )
        client.send(TdApi.SetChatNotificationSettings(chatId, updated)) { res ->
            scope.launch(Dispatchers.Main) {
                onDone(if (res is TdApi.Error) formatTdError(res) else null)
            }
        }
    }

    fun toggleChatReadState(chatId: Long, currentlyUnread: Boolean, onDone: (String?) -> Unit) {
        val chat = chatsMap[chatId]
        if (currentlyUnread) {
            val lastId = chat?.lastMessage?.id
            if (lastId != null && lastId > 0L) {
                // Explicit user action: mark read even in ghost-read mode.
                markMessagesRead(chatId, longArrayOf(lastId), force = true)
            }
            client.send(TdApi.ToggleChatIsMarkedAsUnread(chatId, false)) { res ->
                scope.launch(Dispatchers.Main) {
                    onDone(if (res is TdApi.Error) formatTdError(res) else null)
                }
            }
        } else {
            client.send(TdApi.ToggleChatIsMarkedAsUnread(chatId, true)) { res ->
                scope.launch(Dispatchers.Main) {
                    onDone(if (res is TdApi.Error) formatTdError(res) else null)
                }
            }
        }
    }

    fun toggleChatArchived(chatId: Long, archive: Boolean, onDone: (String?) -> Unit) {
        val list = if (archive) TdApi.ChatListArchive() else TdApi.ChatListMain()
        client.send(TdApi.AddChatToList(chatId, list)) { res ->
            scope.launch(Dispatchers.Main) {
                onDone(if (res is TdApi.Error) formatTdError(res) else null)
            }
        }
    }

    fun addChatToFolder(chatId: Long, folderId: Int, onDone: (String?) -> Unit) {
        client.send(TdApi.AddChatToList(chatId, TdApi.ChatListFolder(folderId))) { res ->
            scope.launch(Dispatchers.Main) {
                onDone(if (res is TdApi.Error) formatTdError(res) else null)
            }
        }
    }

    fun deleteChatHistoryAndRemove(chatId: Long, revoke: Boolean, onDone: (String?) -> Unit) {
        client.send(TdApi.DeleteChatHistory(chatId, true, revoke)) { res ->
            if (res is TdApi.Ok) {
                chatsMap.remove(chatId)
                publishChats()
            } else if (res is TdApi.Error) {
                // Some supergroups/channels require LeaveChat / DeleteChat
                client.send(TdApi.DeleteChat(chatId)) { delRes ->
                    if (delRes is TdApi.Ok) {
                        chatsMap.remove(chatId)
                        publishChats()
                    }
                    scope.launch(Dispatchers.Main) {
                        onDone(if (delRes is TdApi.Error) formatTdError(delRes) else null)
                    }
                }
                return@send
            }
            scope.launch(Dispatchers.Main) { onDone(null) }
        }
    }

    fun translateMessageWithTdLib(
        chatId: Long,
        messageId: Long,
        toLanguageCode: String,
        onResult: (translatedText: String?, errorMessage: String?) -> Unit
    ) {
        val c = client
        if (c == null) {
            onResult(null, "TDLib אינו מחובר")
            return
        }
        c.send(TdApi.TranslateMessageText(chatId, messageId, toLanguageCode, null)) { obj ->
            when (obj) {
                is TdApi.FormattedText -> onResult(obj.text.orEmpty(), null)
                is TdApi.Error -> onResult(null, formatTdError(obj))
                else -> onResult(null, "שגיאה בתרגום ההודעה")
            }
        }
    }

    fun translateTextWithTdLib(
        text: String,
        toLanguageCode: String,
        onResult: (translatedText: String?, errorMessage: String?) -> Unit
    ) {
        val c = client
        if (c == null) {
            onResult(null, "TDLib אינו מחובר")
            return
        }
        c.send(TdApi.TranslateText(TdApi.FormattedText(text, emptyArray()), toLanguageCode, null)) { obj ->
            when (obj) {
                is TdApi.FormattedText -> onResult(obj.text.orEmpty(), null)
                is TdApi.Error -> onResult(null, formatTdError(obj))
                else -> onResult(null, "שגיאה בתרגום הטקסט")
            }
        }
    }

    fun votePoll(
        chatId: Long,
        messageId: Long,
        optionIds: IntArray,
        onDone: (String?) -> Unit
    ) {
        client.send(TdApi.SetPollAnswer(chatId, messageId, optionIds)) { res ->
            scope.launch(Dispatchers.Main) {
                onDone(if (res is TdApi.Error) formatTdError(res) else null)
            }
        }
    }

    // Search
    fun searchInsideChat(chatId: Long, query: String) {
        val clean = query.trim()
        if (clean.isEmpty()) {
            _chatSearchResults.value = emptyList()
            return
        }
        _isSearching.value = true
        client.send(TdApi.SearchChatMessages(chatId, null, clean, null, 0L, 0, 40, null)) { obj ->
            _isSearching.value = false
            if (chatId != activeChatId) return@send
            if (obj is TdApi.FoundChatMessages) {
                val outboxRead = chatsMap[chatId]?.lastReadOutboxMessageId ?: 0L
                val list = obj.messages?.map { msg ->
                    activeMessagesMap.putIfAbsent(msg.id, msg)
                    TdChatMapper.toChatMessageUi(
                        msg = msg,
                        chatLastReadOutboxMessageId = outboxRead,
                        usersMap = usersMap,
                        chatsMap = chatsMap,
                        messagesMap = activeMessagesMap,
                        resolveFile = ::resolveFile,
                        requestDownloadIfThumb = ::requestFileDownloadIfSmall
                    )
                }.orEmpty()
                _chatSearchResults.value = list
                publishActiveMessages()
            }
        }
    }

    fun clearChatSearch() {
        _chatSearchResults.value = emptyList()
    }

    fun searchGlobal(query: String) {
        val clean = query.trim()
        val gen = searchGeneration.incrementAndGet()
        if (clean.length < 2) {
            _globalChatResults.value = emptyList()
            _publicChatResults.value = emptyList()
            _publicSearchError.value = null
            _globalMessageResults.value = emptyList()
            _isSearching.value = false
            return
        }
        _isSearching.value = true
        _publicSearchError.value = null

        val cleanPublicQuery = clean.removePrefix("@").trim()
        val looksLikeUsername = cleanPublicQuery.length >= 3 && cleanPublicQuery.matches(Regex("[A-Za-z0-9_]+"))
        val pendingCalls = AtomicInteger(if (looksLikeUsername) 5 else 4)
        fun markSearchPartDone() {
            if (pendingCalls.decrementAndGet() <= 0 && searchGeneration.get() == gen) {
                _isSearching.value = false
            }
        }

        val serverChats = ConcurrentHashMap<Long, ChatSummary>()
        val publicChatsMap = ConcurrentHashMap<Long, PublicChatSearchResultUi>()

        fun publishPublicResultsIfCurrent() {
            if (searchGeneration.get() == gen) {
                _publicChatResults.value = publicChatsMap.values.sortedByDescending { it.memberCount }
            }
        }

        fun enrichPublicChat(chat: TdApi.Chat) {
            chatsMap[chat.id] = chat
            prefetchChatAvatar(chat)
            val initials = TdMessageFormatter.initialsOf(chat.title)
            val colorIdx = TdMessageFormatter.colorIndexFor(chat.id, 7)
            val avatarPath = resolveFilePath(chat.photo?.small)
            when (val type = chat.type) {
                is TdApi.ChatTypeSupergroup -> {
                    val baseItem = PublicChatSearchResultUi(
                        chatId = chat.id,
                        title = chat.title.ifBlank { if (type.isChannel) "ערוץ" else "קבוצה" },
                        isChannel = type.isChannel,
                        avatarPath = avatarPath,
                        initials = initials,
                        avatarColorIndex = colorIdx
                    )
                    publicChatsMap[chat.id] = baseItem
                    publishPublicResultsIfCurrent()

                    client.send(TdApi.GetSupergroup(type.supergroupId)) { sgObj ->
                        if (searchGeneration.get() != gen) return@send
                        val sg = sgObj as? TdApi.Supergroup
                        val uname = sg?.usernames?.activeUsernames?.firstOrNull()
                            ?: sg?.usernames?.editableUsername.orEmpty()
                        val isMember = when (sg?.status) {
                            is TdApi.ChatMemberStatusCreator,
                            is TdApi.ChatMemberStatusAdministrator,
                            is TdApi.ChatMemberStatusMember,
                            is TdApi.ChatMemberStatusRestricted -> true
                            else -> false
                        }
                        val current = publicChatsMap[chat.id] ?: baseItem
                        publicChatsMap[chat.id] = current.copy(
                            username = uname.ifBlank { current.username },
                            memberCount = (sg?.memberCount ?: 0).coerceAtLeast(current.memberCount),
                            isMember = isMember,
                            avatarPath = resolveFilePath(chat.photo?.small) ?: current.avatarPath
                        )
                        publishPublicResultsIfCurrent()
                    }
                    client.send(TdApi.GetSupergroupFullInfo(type.supergroupId)) { fullObj ->
                        if (searchGeneration.get() != gen) return@send
                        val full = fullObj as? TdApi.SupergroupFullInfo ?: return@send
                        val current = publicChatsMap[chat.id] ?: baseItem
                        publicChatsMap[chat.id] = current.copy(
                            description = full.description.orEmpty().ifBlank { current.description },
                            memberCount = full.memberCount.coerceAtLeast(current.memberCount)
                        )
                        publishPublicResultsIfCurrent()
                    }
                }
                is TdApi.ChatTypeBasicGroup -> {
                    val baseItem = PublicChatSearchResultUi(
                        chatId = chat.id,
                        title = chat.title.ifBlank { "קבוצה" },
                        isChannel = false,
                        avatarPath = avatarPath,
                        initials = initials,
                        avatarColorIndex = colorIdx
                    )
                    publicChatsMap[chat.id] = baseItem
                    publishPublicResultsIfCurrent()
                    client.send(TdApi.GetBasicGroup(type.basicGroupId)) { bgObj ->
                        if (searchGeneration.get() != gen) return@send
                        val bg = bgObj as? TdApi.BasicGroup ?: return@send
                        val isMember = when (bg.status) {
                            is TdApi.ChatMemberStatusCreator,
                            is TdApi.ChatMemberStatusAdministrator,
                            is TdApi.ChatMemberStatusMember,
                            is TdApi.ChatMemberStatusRestricted -> true
                            else -> false
                        }
                        val current = publicChatsMap[chat.id] ?: baseItem
                        publicChatsMap[chat.id] = current.copy(
                            memberCount = bg.memberCount.coerceAtLeast(current.memberCount),
                            isMember = isMember
                        )
                        publishPublicResultsIfCurrent()
                    }
                }
                else -> {
                    TdChatMapper.toChatSummary(chat, ::resolveFilePath)?.let {
                        serverChats[chat.id] = it
                        if (searchGeneration.get() == gen) {
                            _globalChatResults.value = serverChats.values.toList()
                        }
                    }
                }
            }
        }

        client.send(TdApi.SearchChatsOnServer(clean, null, 20)) { res ->
            if (searchGeneration.get() == gen && res is TdApi.Chats) {
                res.chatIds.forEach { cid ->
                    chatsMap[cid]?.let { chat ->
                        TdChatMapper.toChatSummary(chat, ::resolveFilePath)?.let { serverChats[cid] = it }
                    } ?: run {
                        client.send(TdApi.GetChat(cid)) { chatObj ->
                            if (searchGeneration.get() == gen && chatObj is TdApi.Chat) {
                                chatsMap[chatObj.id] = chatObj
                                prefetchChatAvatar(chatObj)
                                TdChatMapper.toChatSummary(chatObj, ::resolveFilePath)?.let {
                                    serverChats[cid] = it
                                    _globalChatResults.value = serverChats.values.toList()
                                }
                            }
                        }
                    }
                }
                _globalChatResults.value = serverChats.values.toList()
            }
            markSearchPartDone()
        }

        if (cleanPublicQuery.length >= 2) {
            client.send(TdApi.SearchPublicChats(cleanPublicQuery, null)) { res ->
                if (searchGeneration.get() == gen) {
                    when (res) {
                        is TdApi.Chats -> {
                            _publicSearchError.value = null
                            if (res.chatIds.isEmpty()) {
                                publishPublicResultsIfCurrent()
                            } else {
                                res.chatIds.forEach { cid ->
                                    chatsMap[cid]?.let { existing ->
                                        enrichPublicChat(existing)
                                    } ?: client.send(TdApi.GetChat(cid)) { chatObj ->
                                        if (searchGeneration.get() == gen && chatObj is TdApi.Chat) {
                                            enrichPublicChat(chatObj)
                                        }
                                    }
                                }
                            }
                        }
                        is TdApi.Error -> {
                            if (publicChatsMap.isEmpty()) {
                                _publicSearchError.value = "שגיאה בחיפוש ערוצים וקבוצות: ${formatTdError(res)}"
                            }
                        }
                    }
                }
                markSearchPartDone()
            }
        } else {
            _publicChatResults.value = emptyList()
            markSearchPartDone()
        }

        if (looksLikeUsername) {
            client.send(TdApi.SearchPublicChat(cleanPublicQuery)) { res ->
                if (searchGeneration.get() == gen) {
                    when (res) {
                        is TdApi.Chat -> {
                            _publicSearchError.value = null
                            enrichPublicChat(res)
                        }
                        is TdApi.Error -> {
                            if (publicChatsMap.isEmpty() && _publicSearchError.value == null && res.code != 400) {
                                _publicSearchError.value = "שגיאה בחיפוש @$cleanPublicQuery: ${formatTdError(res)}"
                            }
                        }
                    }
                }
                markSearchPartDone()
            }
        }

        client.send(TdApi.SearchMessages(null, clean, "", 50, null, null, 0, 0)) { res ->
            if (searchGeneration.get() == gen && res is TdApi.FoundMessages) {
                val found = res.messages?.map { msg ->
                    val title = chatsMap[msg.chatId]?.title ?: "צ’אט"
                    GlobalSearchMessageUi(
                        chatId = msg.chatId,
                        messageId = msg.id,
                        chatTitle = title,
                        preview = TdMessageFormatter.formatMessagePreview(msg.content),
                        formattedTime = TdMessageFormatter.formatChatTime(msg.date)
                    )
                }.orEmpty()
                _globalMessageResults.value = found
            }
            markSearchPartDone()
        }

        // 6.2 media search: photos/videos matching the query (caption
        // or file name), merged under the text results.
        client.send(
            TdApi.SearchMessages(
                null, clean, "", 25,
                TdApi.SearchMessagesFilterPhotoAndVideo(), null, 0, 0
            )
        ) { res ->
            if (searchGeneration.get() == gen && res is TdApi.FoundMessages) {
                val media = res.messages?.map { msg ->
                    GlobalSearchMessageUi(
                        chatId = msg.chatId,
                        messageId = msg.id,
                        chatTitle = chatsMap[msg.chatId]?.title ?: "צ’אט",
                        preview = "🖼 " + TdMessageFormatter.formatMessagePreview(msg.content),
                        formattedTime = TdMessageFormatter.formatChatTime(msg.date)
                    )
                }.orEmpty()
                val existing = _globalMessageResults.value
                val seen = existing.map { it.chatId to it.messageId }.toSet()
                _globalMessageResults.value =
                    existing + media.filter { (it.chatId to it.messageId) !in seen }
            }
            markSearchPartDone()
        }
    }

    // 6.4 cloud backup: latest backup document in Saved Messages.
    fun fetchCloudBackupJson(onDone: (String?) -> Unit) {
        val selfId = myUserId
        if (selfId == 0L) { onDone(null); return }
        client.send(TdApi.SearchChatMessages(selfId, null, "2ixgram-backup", null, 0L, 0, 20, TdApi.SearchMessagesFilterDocument())) { obj ->
            val msgs = (obj as? TdApi.FoundChatMessages)?.messages.orEmpty()
            val doc = msgs.firstNotNullOfOrNull { m ->
                ((m.content as? TdApi.MessageDocument)?.document)?.takeIf {
                    it.fileName?.startsWith("2ixgram-backup") == true
                }
            }
            val file = doc?.document
            if (file == null) { onDone(null); return@send }
            client.send(TdApi.DownloadFile(file.id, 32, 0, 0, true)) { res ->
                val f = res as? TdApi.File
                val path = f?.local?.path
                val text = if (!path.isNullOrEmpty()) runCatching { File(path).readText() }.getOrNull() else null
                onDone(text)
            }
        }
    }

    // 6.4 scheduled messages of a chat (list + cancel).
    fun loadScheduledMessages(chatId: Long, onDone: (List<Pair<Long, String>>) -> Unit) {
        client.send(TdApi.GetChatScheduledMessages(chatId)) { obj ->
            val msgs = (obj as? TdApi.Messages)?.messages.orEmpty()
            onDone(msgs.map { m ->
                val whenSec = (m.schedulingState as? TdApi.MessageSchedulingStateSendAtDate)?.sendDate ?: 0
                val preview = TdMessageFormatter.formatMessagePreview(m.content)
                m.id to ((if (whenSec > 0) TdMessageFormatter.formatChatTime(whenSec) + " · " else "") + preview)
            })
        }
    }

    fun cancelScheduledMessage(chatId: Long, messageId: Long, onDone: () -> Unit) {
        client.send(TdApi.DeleteChatScheduledMessages(chatId, longArrayOf(messageId))) { onDone() }
    }

    fun openPrivateChatWithUser(userId: Long, onReady: (Long) -> Unit) {
        client.send(TdApi.CreatePrivateChat(userId, false)) { result ->
            if (result is TdApi.Chat) {
                chatsMap[result.id] = result
                prefetchChatAvatar(result)
                publishChats()
                scope.launch(Dispatchers.Main) {
                    onReady(result.id)
                }
            }
        }
    }

    fun updateProfileDetails(firstName: String, lastName: String, bio: String, onDone: (String?) -> Unit) {
        val cleanFirst = firstName.trim()
        if (cleanFirst.isEmpty()) {
            onDone("שם פרטי אינו יכול להיות ריק")
            return
        }
        client.send(TdApi.SetName(cleanFirst, lastName.trim())) { nameRes ->
            if (nameRes is TdApi.Error) {
                scope.launch(Dispatchers.Main) { onDone(formatTdError(nameRes)) }
                return@send
            }
            client.send(TdApi.SetBio(bio.trim())) { bioRes ->
                loadMe()
                scope.launch(Dispatchers.Main) {
                    if (bioRes is TdApi.Error) onDone(formatTdError(bioRes)) else onDone(null)
                }
            }
        }
    }

    internal fun beginPhotoUpload(localFilePath: String) {
        activeUploadFilePath = localFilePath
        _photoUploadState.value = PhotoUploadUiState(isUploading = true, progress = 0.08f, errorMessage = null)
    }

    internal fun endPhotoUpload(error: String?) {
        activeUploadFilePath = null
        _photoUploadState.value = PhotoUploadUiState(isUploading = false, progress = 0f, errorMessage = error)
    }

    fun updateProfilePhoto(localFilePath: String, onDone: (String?) -> Unit) {
        beginPhotoUpload(localFilePath)
        val photo = TdApi.InputChatPhotoStatic(TdApi.InputFileLocal(localFilePath))
        client.send(TdApi.SetProfilePhoto(photo, true)) { res ->
            if (res is TdApi.Ok) {
                endPhotoUpload(null)
                loadMe()
                scope.launch(Dispatchers.Main) { onDone(null) }
            } else if (res is TdApi.Error) {
                val err = formatTdError(res)
                endPhotoUpload(err)
                scope.launch(Dispatchers.Main) { onDone(err) }
            }
        }
    }

    fun deleteCurrentProfilePhoto(onDone: (String?) -> Unit) {
        val uid = myUserId
        if (uid <= 0L) {
            onDone("מזהה משתמש לא זמין")
            return
        }
        client.send(TdApi.GetUserProfilePhotos(uid, 0, 1)) { obj ->
            val firstId = (obj as? TdApi.ChatPhotos)?.photos?.firstOrNull()?.id
            if (firstId == null || firstId == 0L) {
                scope.launch(Dispatchers.Main) { onDone("אין תמונת פרופיל להסרה") }
                return@send
            }
            client.send(TdApi.DeleteProfilePhoto(firstId)) { res ->
                if (res is TdApi.Ok) {
                    loadMe()
                    scope.launch(Dispatchers.Main) { onDone(null) }
                } else if (res is TdApi.Error) {
                    scope.launch(Dispatchers.Main) { onDone(formatTdError(res)) }
                }
            }
        }
    }

    fun getChatTitle(chatId: Long): String = chatsMap[chatId]?.title ?: "צ’אט"

    fun getChatSummary(chatId: Long): ChatSummary? =
        chatsMap[chatId]?.let { TdChatMapper.toChatSummary(it, ::resolveFilePath, isChatForum(it.id)) }

    private fun ensureSenderUserLoaded(sender: TdApi.MessageSender?) {
        if (sender is TdApi.MessageSenderUser && !usersMap.containsKey(sender.userId)) {
            client.send(TdApi.GetUser(sender.userId)) { obj ->
                if (obj is TdApi.User) {
                    usersMap[obj.id] = obj
                    publishActiveMessages()
                }
            }
        }
    }

    private fun updateChatPositions(chat: TdApi.Chat, newPos: TdApi.ChatPosition?) {
        if (newPos == null) return
        val current = chat.positions?.toMutableList() ?: mutableListOf()
        current.removeAll { it.list != null && it.list::class.java == newPos.list?.javaClass }
        if (newPos.order != 0L) {
            current.add(newPos)
        }
        chat.positions = current.toTypedArray()
    }

    private fun prefetchChatAvatar(chat: TdApi.Chat) {
        val file = chat.photo?.small ?: return
        chatAvatarFileIds.add(file.id)
        requestFileDownloadIfSmall(file, isAvatar = true)
    }

    private fun prefetchUserAvatar(user: TdApi.User) {
        val file = user.profilePhoto?.small ?: return
        contactAvatarFileIds.add(file.id)
        requestFileDownloadIfSmall(file, isAvatar = true)
    }

    internal fun requestChatAvatarDownload(chat: TdApi.Chat) {
        chat.photo?.small?.let { chatAvatarFileIds.add(it.id); requestFileDownloadIfSmall(it, isAvatar = true) }
        chat.photo?.big?.let { chatAvatarFileIds.add(it.id); requestFileDownloadIfSmall(it, isAvatar = true) }
    }

    internal fun requestUserAvatarDownload(user: TdApi.User) {
        user.profilePhoto?.small?.let { contactAvatarFileIds.add(it.id); requestFileDownloadIfSmall(it, isAvatar = true) }
        user.profilePhoto?.big?.let { contactAvatarFileIds.add(it.id); requestFileDownloadIfSmall(it, isAvatar = true) }
    }

    internal fun registerStickerOrGifFileId(fileId: Int) {
        if (fileId > 0) stickerOrGifFileIds.add(fileId)
    }

    internal fun requestFileDownloadIfSmall(file: TdApi.File?, isAvatar: Boolean = false) {
        if (file == null) return
        // The mapper calls this on every publish with the File object frozen
        // inside the message/chat. Storing that stale object used to erase
        // the fresh download progress UpdateFile had just delivered (so the
        // bubble changed on every publish), and because the stale copy said
        // "not downloading", DownloadFile was re-sent to TDLib constantly.
        val known = filesMap.putIfAbsent(file.id, file) ?: file
        // Except when the incoming copy proves the file finished on disk
        // and our copy missed it: then the incoming copy wins.
        val latest = if (file.local?.isDownloadingCompleted == true &&
            known.local?.isDownloadingCompleted != true
        ) {
            filesMap[file.id] = file
            file
        } else {
            known
        }
        val path = latest.local?.path
        if (latest.local?.isDownloadingCompleted == true && !path.isNullOrEmpty()) {
            downloadedFiles[latest.id] = path
        } else if (latest.local?.canBeDownloaded == true && latest.local?.isDownloadingActive == false) {
            val size = latest.expectedSize
            if (size in 1L..2_500_000L || (isAvatar && size == 0L)) {
                // One automatic request per file; retry only after 30s so a
                // download that failed while offline can still recover.
                val nowMs = System.currentTimeMillis()
                val last = autoDownloadRequestedAtMs[latest.id] ?: 0L
                if (nowMs - last >= 30_000L) {
                    autoDownloadRequestedAtMs[latest.id] = nowMs
                    client.send(TdApi.DownloadFile(latest.id, 16, 0, 0, false)) { }
                }
            }
        }
    }

    private fun resolveFile(file: TdApi.File?): Pair<String?, TdApi.File?> {
        if (file == null) return null to null
        val latest = filesMap[file.id] ?: file
        downloadedFiles[file.id]?.let { return it to latest }
        val localPath = latest.local?.path
        return if (latest.local?.isDownloadingCompleted == true && !localPath.isNullOrEmpty() && File(localPath).exists()) {
            downloadedFiles[file.id] = localPath
            localPath to latest
        } else {
            null to latest
        }
    }

    internal fun resolveFilePath(file: TdApi.File?): String? = resolveFile(file).first

    private fun publishChats() {
        if (chatsDirty.getAndSet(true)) return
        scope.launch(mappingDispatcher) {
            delay(75)
            chatsDirty.set(false)
            val previous = lastChatSummariesById
            val allMapped = chatsMap.values.toList()
                .mapNotNull { TdChatMapper.toChatSummary(it, ::resolveFilePath, isChatForum(it.id)) }
                .map { summary -> previous[summary.id]?.takeIf { it == summary } ?: summary }
            lastChatSummariesById = allMapped.associateBy { it.id }
            val mainList = allMapped
                .filter { !it.isArchived }
                .sortedWith(
                    compareByDescending<ChatSummary> { it.isPinned }
                        .thenByDescending { it.order }
                        .thenByDescending { it.id }
                )
            val archiveList = allMapped
                .filter { it.isArchived }
                .sortedWith(
                    compareByDescending<ChatSummary> { it.isPinned }
                        .thenByDescending { it.order }
                        .thenByDescending { it.id }
                )
            _chats.value = mainList
            _archivedChats.value = archiveList
            _totalUnreadCount.value = mainList.sumOf { it.unreadCount }
        }
    }

    private fun publishActiveMessages() {
        if (messagesDirty.getAndSet(true)) return
        scope.launch(mappingDispatcher) {
            delay(60)
            messagesDirty.set(false)
            val chatId = activeChatId ?: return@launch
            val outboxRead = chatsMap[chatId]?.lastReadOutboxMessageId ?: 0L
            val rawMsgs = activeMessagesMap.values
                .filter { it.chatId == chatId }
                .sortedWith(compareByDescending<TdApi.Message> { it.date }.thenByDescending { it.id })
            // 6.2: seed deletion archive from loaded history.
            rawMsgs.forEach { recentSeenMessages[it.chatId to it.id] = it }
            val trackedFiles = HashSet<Int>(rawMsgs.size * 2)
            val previousUi = if (lastMessageUiChatId == chatId) lastMessageUiById else emptyMap()
            val list = rawMsgs.map { msg ->
                val ui = TdChatMapper.toChatMessageUi(
                    msg = msg,
                    chatLastReadOutboxMessageId = outboxRead,
                    usersMap = usersMap,
                    chatsMap = chatsMap,
                    messagesMap = activeMessagesMap,
                    resolveFile = ::resolveFile,
                    requestDownloadIfThumb = ::requestFileDownloadIfSmall,
                    openedSelfDestructMessageIds = openedViewOnceMessageIds,
                    failedMessageErrors = failedMessageErrors
                )
                ui.media?.fileId?.takeIf { it > 0 }?.let { trackedFiles.add(it) }
                previousUi[ui.id]?.takeIf { it == ui } ?: ui
            }
            lastMessageUiChatId = chatId
            lastMessageUiById = list.associateBy { it.id }
            activeMessageFileIds.clear()
            activeMessageFileIds.addAll(trackedFiles)
            if (chatId == activeChatId) {
                _activeChatMessages.value = list
                saveActiveChatToCache(chatId)
            }
        }
    }

    private fun publishContacts() {
        if (contactsDirty.getAndSet(true)) return
        scope.launch(mappingDispatcher) {
            // Presence/avatar churn only: 400ms still feels instant in the
            // contacts list, but it stops a steady stream of uiState
            // emissions while the user is looking at a chat.
            delay(400)
            contactsDirty.set(false)
            val list = usersMap.values.toList()
                .filter { it.isContact && it.id != myUserId }
                .map { user ->
                    val fullName = listOf(user.firstName.orEmpty(), user.lastName.orEmpty())
                        .filter { it.isNotBlank() }
                        .joinToString(" ")
                        .ifBlank { user.usernames?.editableUsername ?: "משתמש" }
                    val (statusText, isOnline) = TdMessageFormatter.formatUserStatus(user.status)
                    val username = user.usernames?.activeUsernames?.firstOrNull()
                        ?: user.usernames?.editableUsername.orEmpty()
                    ContactUi(
                        userId = user.id,
                        fullName = fullName,
                        phone = user.phoneNumber.orEmpty(),
                        username = username,
                        statusText = statusText,
                        isOnline = isOnline,
                        avatarPath = resolveFilePath(user.profilePhoto?.small),
                        initials = TdMessageFormatter.initialsOf(fullName),
                        avatarColorIndex = com.example.ui.theme.ZixAvatarPalette.let {
                            TdMessageFormatter.colorIndexFor(user.id, it.size)
                        }
                    )
                }
                .sortedWith(compareByDescending<ContactUi> { it.isOnline }.thenBy { it.fullName })
            _contacts.value = list
        }
    }

    private fun publishProfile(
        user: TdApi.User,
        bio: String,
        birthdateText: String = _profile.value.birthdateText,
        birthDay: Int = _profile.value.birthDay,
        birthMonth: Int = _profile.value.birthMonth,
        birthYear: Int = _profile.value.birthYear
    ) {
        val first = user.firstName.orEmpty()
        val last = user.lastName.orEmpty()
        val fullName = listOf(first, last).filter { it.isNotBlank() }.joinToString(" ").ifBlank { "השם שלך" }
        val username = user.usernames?.activeUsernames?.firstOrNull()
            ?: user.usernames?.editableUsername.orEmpty()
        val photoPath = resolveFilePath(user.profilePhoto?.big) ?: resolveFilePath(user.profilePhoto?.small)
        _profile.value = ProfileUi(
            userId = user.id,
            firstName = first,
            lastName = last,
            fullName = fullName,
            username = username,
            phone = user.phoneNumber.orEmpty(),
            bio = bio,
            birthdateText = birthdateText,
            birthDay = birthDay,
            birthMonth = birthMonth,
            birthYear = birthYear,
            avatarPath = photoPath,
            initials = TdMessageFormatter.initialsOf(fullName)
        )
    }

    // ------------------------------------------------------------------
    // Voice calls: TDLib signaling only.
    //
    // There is NO VoIP media engine (tgcalls) in the app yet, so a call can
    // ring, be accepted and even reach CallStateReady, but no audio flows
    // in either direction. CallUiState.audioAvailable stays false and the
    // UI must say so. The missing piece is a media engine consuming
    // UpdateNewCallSignalingData / SendCallSignalingData plus the
    // CallStateReady servers/config/encryptionKey.
    // ------------------------------------------------------------------

    private val activeCallPhases = setOf(
        CallPhase.CALLING,
        CallPhase.RINGING,
        CallPhase.CONNECTING,
        CallPhase.READY,
        CallPhase.HANGING_UP
    )

    private fun hasActiveCallLocked(): Boolean =
        _callState.value?.phase in activeCallPhases

    /**
     * Conservative call protocol. The layer range and library version mirror
     * current Telegram clients so signaling negotiates normally; they are
     * placeholders until a real VoIP engine (tgcalls) is integrated — until
     * then nothing actually speaks this protocol and no audio is carried.
     */
    private fun callProtocol(): TdApi.CallProtocol = TdApi.CallProtocol(
        true, // udpP2p
        true, // udpReflector
        65, // minLayer
        92, // maxLayer
        // Advertise the versions the packaged engine really supports;
        // a hardcoded guess can negotiate a version start() rejects.
        ZixVoipEngines.supportedVersions()
            .ifEmpty { listOf("3.0.0") }.toTypedArray()
    )

    /** True when [chatId] is a private chat we may start a voice call in. */
    fun canCallChat(chatId: Long): Boolean {
        val type = chatsMap[chatId]?.type as? TdApi.ChatTypePrivate ?: return false
        val userId = type.userId
        if (userId == 0L || userId == myUserId) return false
        val user = usersMap[userId]
        if (user != null &&
            (user.type is TdApi.UserTypeBot || user.type is TdApi.UserTypeDeleted)
        ) {
            return false
        }
        if (canBeCalledMap[userId] == false) return false
        return synchronized(callLock) { !hasActiveCallLocked() }
    }

    fun startVoiceCall(chatId: Long) {
        val type = chatsMap[chatId]?.type as? TdApi.ChatTypePrivate
        if (type == null) {
            _sendErrorEvents.tryEmit("אפשר להתקשר רק בצ'אט פרטי")
            return
        }
        val userId = type.userId
        if (userId == 0L || userId == myUserId) {
            _sendErrorEvents.tryEmit("אי אפשר להתקשר לעצמך")
            return
        }
        val knownUser = usersMap[userId]
        if (knownUser != null && knownUser.type is TdApi.UserTypeBot) {
            _sendErrorEvents.tryEmit("אי אפשר להתקשר לבוט")
            return
        }
        if (knownUser != null && knownUser.type is TdApi.UserTypeDeleted) {
            _sendErrorEvents.tryEmit("המשתמש נמחק, אי אפשר להתקשר אליו")
            return
        }
        if (canBeCalledMap[userId] == false) {
            _sendErrorEvents.tryEmit("המשתמש לא מאפשר שיחות ממך")
            return
        }
        synchronized(callLock) {
            if (hasActiveCallLocked()) {
                _sendErrorEvents.tryEmit("כבר יש שיחה פעילה")
                return
            }
            callDismissJob?.cancel()
            callDismissJob = null
            val peer = callPeerInfo(userId)
            // Placeholder with callId 0 until CreateCall returns / the
            // first UpdateCall arrives, so the UI can show "מתקשר…" at once
            // and a second tap cannot start another call.
            _callState.value = CallUiState(
                callId = 0,
                userId = userId,
                peerName = peer.name,
                avatarPath = peer.avatarPath,
                initials = peer.initials,
                avatarColorIndex = peer.colorIndex,
                isOutgoing = true,
                isVideo = false,
                phase = CallPhase.CALLING,
                statusText = "מתקשר…"
            )
        }
        ensureCallPeerLoaded(userId)
        when {
            knownUser == null -> {
                // Peer not cached: verify it is not a bot before calling.
                // On a lookup error, still try — CreateCall reports the
                // real problem and it is mapped to Hebrew below.
                client.send(TdApi.GetUser(userId)) { obj ->
                    if (obj is TdApi.User) {
                        usersMap[obj.id] = obj
                        prefetchUserAvatar(obj)
                        refreshCallPeerInfo(obj.id)
                        when (obj.type) {
                            is TdApi.UserTypeBot ->
                                failPendingOutgoingCall(userId, "אי אפשר להתקשר לבוט")
                            is TdApi.UserTypeDeleted ->
                                failPendingOutgoingCall(userId, "המשתמש נמחק, אי אפשר להתקשר אליו")
                            else -> createCallInternal(userId)
                        }
                    } else {
                        createCallInternal(userId)
                    }
                }
            }
            canBeCalledMap[userId] == null -> {
                // Privacy pre-check; on error, still try the call.
                client.send(TdApi.GetUserFullInfo(userId)) { obj ->
                    if (obj is TdApi.UserFullInfo) {
                        canBeCalledMap[userId] = obj.canBeCalled
                        if (!obj.canBeCalled) {
                            failPendingOutgoingCall(userId, "המשתמש לא מאפשר שיחות ממך")
                            return@send
                        }
                    }
                    createCallInternal(userId)
                }
            }
            else -> createCallInternal(userId)
        }
    }

    private fun createCallInternal(userId: Long) {
        synchronized(callLock) {
            val cur = _callState.value
            // The user may have cancelled (or another call replaced the
            // placeholder) while the pre-checks were in flight.
            if (cur == null || cur.callId != 0 || cur.userId != userId ||
                cur.phase != CallPhase.CALLING
            ) {
                return
            }
        }
        client.send(TdApi.CreateCall(userId, callProtocol(), false)) { res ->
            when (res) {
                is TdApi.CallId -> synchronized(callLock) {
                    val cur = _callState.value
                    when {
                        cur != null && cur.userId == userId && cur.callId == 0 &&
                            cur.phase in activeCallPhases ->
                            _callState.value = cur.copy(callId = res.id)
                        cur != null && cur.callId == res.id -> Unit // UpdateCall won the race
                        else -> {
                            // Cancelled/dismissed meanwhile, or replaced by
                            // another call: discard the just-created call so
                            // the peer does not keep ringing.
                            discardCallById(res.id, isVideo = false, durationSec = 0)
                        }
                    }
                }
                is TdApi.Error -> failPendingOutgoingCall(userId, formatCallError(res))
                else -> failPendingOutgoingCall(userId, "השיחה נכשלה")
            }
        }
    }

    /** Turns the outgoing placeholder into an ERROR screen. */
    private fun failPendingOutgoingCall(userId: Long, message: String) {
        synchronized(callLock) {
            val cur = _callState.value ?: return
            if (cur.userId != userId || cur.phase !in activeCallPhases) return
            _callState.value = cur.copy(
                phase = CallPhase.ERROR,
                statusText = "השיחה נכשלה",
                errorMessage = message
            )
            scheduleCallDismissLocked(6_000L)
        }
    }

    fun acceptCurrentCall() {
        val cur = synchronized(callLock) {
            val c = _callState.value
            if (c == null || c.phase != CallPhase.RINGING || c.isOutgoing) {
                return
            }
            _callState.value = c.copy(
                phase = CallPhase.CONNECTING,
                statusText = "מתחבר…"
            )
            c
        }
        client.send(TdApi.AcceptCall(cur.callId, callProtocol())) { res ->
            if (res is TdApi.Error) {
                synchronized(callLock) {
                    val now = _callState.value
                    if (now != null && now.callId == cur.callId &&
                        now.phase in activeCallPhases
                    ) {
                        _callState.value = now.copy(
                            phase = CallPhase.ERROR,
                            statusText = "השיחה נכשלה",
                            errorMessage = formatCallError(res)
                        )
                        scheduleCallDismissLocked(6_000L)
                    }
                }
            }
        }
    }

    /** Declines a ringing call or hangs up an ongoing one, per phase. */
    fun discardCurrentCall() {
        val cur = synchronized(callLock) { _callState.value } ?: return
        when (cur.phase) {
            CallPhase.ENDED, CallPhase.ERROR -> dismissEndedCall()
            CallPhase.HANGING_UP -> Unit // already discarding
            else -> {
                // Real duration only counts from READY (startedAtMs).
                val durationSec = cur.startedAtMs?.let {
                    ((System.currentTimeMillis() - it) / 1000L).toInt().coerceAtLeast(0)
                } ?: 0
                synchronized(callLock) {
                    val now = _callState.value
                    if (now == null || now.callId != cur.callId ||
                        now.userId != cur.userId || now.phase !in activeCallPhases
                    ) {
                        return
                    }
                    _callState.value = now.copy(
                        phase = CallPhase.HANGING_UP,
                        statusText = "מסיים שיחה…"
                    )
                }
                if (cur.callId == 0) {
                    // CreateCall has not returned yet (or pre-checks are
                    // still running): end locally now; createCallInternal /
                    // its callback discards the real call if one appears.
                    synchronized(callLock) {
                        val now = _callState.value
                        if (now != null && now.callId == 0 && now.userId == cur.userId &&
                            now.phase == CallPhase.HANGING_UP
                        ) {
                            _callState.value = now.copy(
                                phase = CallPhase.ENDED,
                                statusText = "השיחה הסתיימה"
                            )
                            scheduleCallDismissLocked(4_000L)
                        }
                    }
                    return
                }
                client.send(
                    TdApi.DiscardCall(
                        cur.callId,
                        false, // isDisconnected
                        "", // inviteLink (group calls only)
                        durationSec,
                        cur.isVideo,
                        0L // connectionId
                    )
                ) { res ->
                    if (res is TdApi.Error) {
                        // TDLib refused (e.g. already discarded): do not
                        // leave the UI stuck on "מסיים שיחה…".
                        synchronized(callLock) {
                            val now = _callState.value
                            if (now != null && now.callId == cur.callId &&
                                now.phase == CallPhase.HANGING_UP
                            ) {
                                _callState.value = now.copy(
                                    phase = CallPhase.ENDED,
                                    statusText = "השיחה הסתיימה"
                                )
                                scheduleCallDismissLocked(4_000L)
                            }
                        }
                    }
                }
            }
        }
    }

    /** Clears an ENDED/ERROR call screen; a no-op for an active call. */
    fun dismissEndedCall() {
        synchronized(callLock) {
            val cur = _callState.value ?: return
            if (cur.phase != CallPhase.ENDED && cur.phase != CallPhase.ERROR) return
            callDismissJob?.cancel()
            callDismissJob = null
            _callState.value = null
        }
    }

    private fun discardCallById(callId: Int, isVideo: Boolean, durationSec: Int) {
        client.send(
            TdApi.DiscardCall(callId, false, "", durationSec, isVideo, 0L)
        ) { }
    }

    private fun handleCallUpdate(call: TdApi.Call?) {
        if (call == null) return
        ensureCallPeerLoaded(call.userId)
        synchronized(callLock) {
            val cur = _callState.value
            val curActive = cur != null && cur.phase in activeCallPhases
            val sameCall = cur != null && (cur.callId == call.id ||
                (cur.callId == 0 && call.isOutgoing && cur.userId == call.userId))
            if (curActive && !sameCall) {
                // Busy with another call: auto-decline a new incoming one
                // and ignore updates belonging to any other call (including
                // the discarded update of the one just declined).
                if (!call.isOutgoing && call.state is TdApi.CallStatePending) {
                    discardCallById(call.id, call.isVideo, durationSec = 0)
                }
                return
            }
            if (!curActive &&
                (call.state is TdApi.CallStateDiscarded ||
                    call.state is TdApi.CallStateError)
            ) {
                // Terminal update with no live call screen (auto-declined
                // second call, call handled on another device, duplicate):
                // never pop an ended/error screen out of nowhere.
                return
            }
            if (!curActive && cur != null && cur.callId == 0 &&
                cur.phase == CallPhase.ENDED && call.isOutgoing &&
                cur.userId == call.userId
            ) {
                // The user cancelled the outgoing placeholder before
                // CreateCall returned; this is that call surfacing late.
                // Discard it instead of resurrecting the call screen.
                discardCallById(call.id, call.isVideo, durationSec = 0)
                return
            }
            val peer = callPeerInfo(call.userId)
            var startedAtMs = if (sameCall) cur?.startedAtMs else null
            var emojis = if (sameCall) cur?.emojis.orEmpty() else emptyList()
            var errorMessage: String? = null
            var audioAvailable = sameCall && voipRunning && !voipFailed &&
                voipCallId == call.id
            var engineDiagnostic = if (sameCall) cur?.engineDiagnostic else null
            // Keep a known failure reason across later updates of the
            // same call; before Ready, surface a reason only when this
            // build cannot carry audio at all (engine not packaged).
            // While ringing with a packaged engine there is no failure
            // yet: the engine starts at CallStateReady, after answer.
            var audioDiagnostic: String? = when {
                audioAvailable -> null
                sameCall && cur?.audioDiagnostic != null -> cur.audioDiagnostic
                else -> ZixVoipEngines.packagingFailureReason()
            }
            var (phase, statusText) = when (val st = call.state) {
                is TdApi.CallStatePending ->
                    if (call.isOutgoing) {
                        CallPhase.CALLING to "מתקשר…"
                    } else {
                        CallPhase.RINGING to "מצלצל…"
                    }
                is TdApi.CallStateExchangingKeys ->
                    CallPhase.CONNECTING to "מתחבר…"
                is TdApi.CallStateReady -> {
                    if (startedAtMs == null) {
                        startedAtMs = System.currentTimeMillis()
                    }
                    val readyEmojis = st.emojis?.filterNotNull().orEmpty()
                    if (readyEmojis.isNotEmpty()) emojis = readyEmojis
                    // Audio becomes real only if a tgcalls bridge exists,
                    // its native library loads, and start() succeeds.
                    audioAvailable = ensureVoipEngineLocked(call, st)
                    audioDiagnostic =
                        if (audioAvailable) null else lastVoipFailureReason
                    engineDiagnostic = voipDiagnostic
                    CallPhase.READY to "בשיחה"
                }
                is TdApi.CallStateHangingUp ->
                    CallPhase.HANGING_UP to "מסיים שיחה…"
                is TdApi.CallStateDiscarded ->
                    CallPhase.ENDED to discardedCallStatusText(st.reason, call.isOutgoing)
                is TdApi.CallStateError -> {
                    errorMessage = st.error?.let { formatCallError(it) } ?: "השיחה נכשלה"
                    CallPhase.ERROR to "השיחה נכשלה"
                }
                else -> CallPhase.CONNECTING to "מתחבר…"
            }
            // Never move the same call backwards: an optimistic accept /
            // hang-up (or a reached READY) must not be undone by a late
            // Pending/ExchangingKeys update.
            if (sameCall && cur != null && phase in activeCallPhases) {
                when {
                    cur.phase == CallPhase.HANGING_UP && phase != CallPhase.HANGING_UP -> {
                        phase = CallPhase.HANGING_UP
                        statusText = "מסיים שיחה…"
                    }
                    cur.phase == CallPhase.CONNECTING && phase == CallPhase.RINGING -> {
                        phase = CallPhase.CONNECTING
                        statusText = "מתחבר…"
                    }
                    cur.phase == CallPhase.READY && phase != CallPhase.READY &&
                        phase != CallPhase.HANGING_UP -> {
                        phase = CallPhase.READY
                        statusText = "בשיחה"
                    }
                }
            }
            if (phase == CallPhase.ENDED || phase == CallPhase.ERROR) {
                stopVoipEngineLocked()
                audioAvailable = false
                audioDiagnostic = null
                engineDiagnostic = null
            }
            if (phase == CallPhase.ENDED) {
                scheduleCallDismissLocked(4_000L)
            } else if (phase == CallPhase.ERROR) {
                scheduleCallDismissLocked(6_000L)
            } else {
                callDismissJob?.cancel()
                callDismissJob = null
            }
            _callState.value = CallUiState(
                callId = call.id,
                userId = call.userId,
                peerName = peer.name,
                avatarPath = peer.avatarPath,
                initials = peer.initials,
                avatarColorIndex = peer.colorIndex,
                isOutgoing = call.isOutgoing,
                isVideo = call.isVideo,
                phase = phase,
                statusText = statusText,
                startedAtMs = startedAtMs,
                emojis = emojis,
                errorMessage = errorMessage,
                audioAvailable = audioAvailable,
                audioDiagnostic = audioDiagnostic,
                engineDiagnostic = engineDiagnostic
            )
        }
    }

    /** Caller must hold callLock. True only when real media started. */
    private fun ensureVoipEngineLocked(
        call: TdApi.Call,
        ready: TdApi.CallStateReady
    ): Boolean {
        if (voipRunning && voipCallId == call.id) {
            // A duplicate Ready update must not resurrect audioAvailable
            // after the engine already reported FAILED for this call.
            if (voipFailed) {
                lastVoipFailureReason = "מנוע הקול נכשל להתחבר"
                return false
            }
            return true
        }
        // Snapshot signaling that arrived before Ready BEFORE stopping
        // the previous engine state: stopVoipEngineLocked clears the
        // buffer, and the peer's first (init) signaling packet can
        // legitimately arrive before our own CallStateReady — the peer
        // reaches Ready and starts its engine first, especially on
        // outgoing calls. Dropping that packet left the engine waiting
        // for init forever: call connected, no audio in either
        // direction. It is replayed into the new engine below, in
        // arrival order, and restored if start() fails so a later
        // duplicate Ready update can retry with it intact.
        val earlySignaling = pendingCallSignaling
            .filter { it.first == call.id }
            .map { it.second }
        stopVoipEngineLocked()
        val engine = ZixVoipEngines.create(appContext) ?: run {
            lastVoipFailureReason = "מנוע הקול לא נארז בגרסה הזו"
            Log.d(
                "ZixCall",
                "call ready without audio: tgcalls library present=" +
                    ZixVoipEngines.nativeLibraryPresent()
            )
            earlySignaling.forEach { pendingCallSignaling += call.id to it }
            return false
        }
        val started = runCatching {
            engine.start(
                callId = call.id,
                isOutgoing = call.isOutgoing,
                ready = ready,
                sendSignalingData = { data ->
                    client.send(TdApi.SendCallSignalingData(call.id, data)) { res ->
                        if (res is TdApi.Error) {
                            synchronized(callLock) {
                                signalingSendErrors++
                                Log.w(
                                    "ZixCall",
                                    "SendCallSignalingData error ${res.code}: ${res.message}"
                                )
                                publishVoipDiagnosticLocked(call.id)
                            }
                        }
                    }
                },
                onStateChanged = { engineState ->
                    Log.d("ZixCall", "VoIP engineState=$engineState callId=${call.id}")
                    synchronized(callLock) {
                        if (engineState ==
                            org.thunderdog.challegram.voip.annotation.CallState.FAILED &&
                            voipCallId == call.id
                        ) {
                            voipFailed = true
                            val cur = _callState.value
                            if (cur != null && cur.callId == call.id) {
                                _callState.value = cur.copy(
                                    audioAvailable = false,
                                    audioDiagnostic = "מנוע הקול נכשל להתחבר"
                                )
                            }
                        }
                    }
                },
                onDiagnosticChanged = { diagnostic ->
                    synchronized(callLock) {
                        voipDiagnostic = diagnostic
                        publishVoipDiagnosticLocked(call.id)
                    }
                }
            )
        }.onFailure {
            Log.w("ZixCall", "VoIP engine start failed", it)
            lastVoipFailureReason = "מנוע הקול נכשל: " +
                it.javaClass.simpleName + " " + (it.message ?: "")
        }.getOrDefault(false)
        if (!started) {
            lastVoipFailureReason = engine.failureReason
                ?: lastVoipFailureReason ?: "מנוע הקול לא התחיל"
            runCatching { engine.stop() }
            earlySignaling.forEach { pendingCallSignaling += call.id to it }
            return false
        }
        lastVoipFailureReason = null
        voipEngine = engine
        voipCallId = call.id
        voipRunning = true
        voipFailed = false
        signalingSendErrors = 0
        if (earlySignaling.isNotEmpty()) {
            Log.d(
                "ZixCall",
                "replaying ${earlySignaling.size} early signaling packets " +
                    "into engine callId=${call.id}"
            )
        }
        earlySignaling.forEach { data ->
            runCatching { engine.receiveSignalingData(call.id, data) }
                .onFailure { Log.w("ZixCall", "early signaling replay failed", it) }
        }
        return true
    }

    /** Caller must hold callLock. */
    private fun stopVoipEngineLocked() {
        voipEngine?.let { runCatching { it.stop() } }
        voipEngine = null
        voipCallId = 0
        voipRunning = false
        voipFailed = false
        voipDiagnostic = null
        signalingSendErrors = 0
        pendingCallSignaling.clear()
    }

    /** Caller must hold callLock. Pushes the live engine diagnostic to UI. */
    private fun publishVoipDiagnosticLocked(callId: Int) {
        val cur = _callState.value ?: return
        if (cur.callId != callId) return
        val base = voipDiagnostic ?: return
        val text = if (signalingSendErrors > 0) {
            "$base · שגיאות שליחת איתות $signalingSendErrors"
        } else {
            base
        }
        if (cur.engineDiagnostic != text) {
            _callState.value = cur.copy(engineDiagnostic = text)
        }
    }

    fun setCallMuted(muted: Boolean) {
        synchronized(callLock) {
            if (voipRunning) runCatching { voipEngine?.setMuted(muted) }
        }
    }

    fun setCallSpeaker(speakerOn: Boolean) {
        synchronized(callLock) {
            if (voipRunning) runCatching { voipEngine?.setSpeaker(speakerOn) }
        }
    }

    private fun discardedCallStatusText(
        reason: TdApi.CallDiscardReason?,
        isOutgoing: Boolean
    ): String = when (reason) {
        is TdApi.CallDiscardReasonDeclined -> "השיחה נדחתה"
        is TdApi.CallDiscardReasonMissed ->
            if (isOutgoing) "השיחה לא נענתה" else "שיחה שלא נענתה"
        is TdApi.CallDiscardReasonDisconnected -> "השיחה נותקה"
        else -> "השיחה הסתיימה" // Empty / HungUp / unknown
    }

    /** Caller must hold callLock. */
    private fun scheduleCallDismissLocked(delayMs: Long) {
        callDismissJob?.cancel()
        callDismissJob = scope.launch {
            delay(delayMs)
            synchronized(callLock) {
                val cur = _callState.value
                if (cur != null &&
                    (cur.phase == CallPhase.ENDED || cur.phase == CallPhase.ERROR)
                ) {
                    _callState.value = null
                    callDismissJob = null
                }
            }
        }
    }

    private data class CallPeerInfo(
        val name: String,
        val avatarPath: String?,
        val initials: String,
        val colorIndex: Int
    )

    private fun callPeerInfo(userId: Long): CallPeerInfo {
        val user = usersMap[userId]
        // In TDLib a private chat's id equals the peer's user id.
        val chat = chatsMap[userId]
        val name = listOf(user?.firstName.orEmpty(), user?.lastName.orEmpty())
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .ifBlank { user?.usernames?.editableUsername.orEmpty() }
            .ifBlank { chat?.title.orEmpty() }
            .ifBlank { "משתמש" }
        val avatarPath = resolveFilePath(user?.profilePhoto?.big)
            ?: resolveFilePath(user?.profilePhoto?.small)
            ?: resolveFilePath(chat?.photo?.small)
        return CallPeerInfo(
            name = name,
            avatarPath = avatarPath,
            initials = TdMessageFormatter.initialsOf(name),
            colorIndex = TdMessageFormatter.colorIndexFor(
                userId,
                com.example.ui.theme.ZixAvatarPalette.size
            )
        )
    }

    private fun ensureCallPeerLoaded(userId: Long) {
        val cached = usersMap[userId]
        if (cached != null) {
            prefetchUserAvatar(cached)
            return
        }
        if (!callPeerLoadInFlight.add(userId)) return
        client.send(TdApi.GetUser(userId)) { obj ->
            callPeerLoadInFlight.remove(userId)
            if (obj is TdApi.User) {
                usersMap[obj.id] = obj
                prefetchUserAvatar(obj)
                refreshCallPeerInfo(obj.id)
            }
        }
    }

    private fun refreshCallPeerInfo(userId: Long) {
        synchronized(callLock) {
            val cur = _callState.value ?: return
            if (cur.userId != userId) return
            val peer = callPeerInfo(userId)
            if (peer.name != cur.peerName || peer.avatarPath != cur.avatarPath ||
                peer.initials != cur.initials
            ) {
                _callState.value = cur.copy(
                    peerName = peer.name,
                    avatarPath = peer.avatarPath,
                    initials = peer.initials,
                    avatarColorIndex = peer.colorIndex
                )
            }
        }
    }

    private fun formatCallError(err: TdApi.Error): String {
        val msg = err.message.orEmpty()
        val upper = msg.uppercase(Locale.US)
        return when {
            upper.contains("USER_PRIVACY_RESTRICTED") ->
                "המשתמש לא מאפשר שיחות ממך"
            upper.contains("USER_IS_BOT") || upper.contains("BOT") ->
                "אי אפשר להתקשר לבוט"
            upper.contains("CALL_ALREADY_ACCEPTED") ->
                "השיחה כבר נענתה במכשיר אחר"
            upper.contains("CALL_ALREADY_DECLINED") ->
                "השיחה כבר נדחתה"
            upper.contains("PEER_ID_INVALID") || upper.contains("USER_ID_INVALID") ||
                upper.contains("CALL_PEER_INVALID") ->
                "אי אפשר להתקשר למשתמש זה"
            upper.contains("FLOOD_WAIT") ->
                "יותר מדי ניסיונות שיחה, נסו שוב מאוחר יותר"
            msg.isNotBlank() -> "השיחה נכשלה ($msg)"
            else -> "השיחה נכשלה"
        }
    }

    internal fun formatTdError(err: TdApi.Error): String {
        val (heb, raw) = TdMessageFormatter.formatAuthError(err.code, err.message)
        return "$heb ($raw)"
    }

    companion object {
        @Volatile
        private var instance: TdLibRepository? = null

        fun getInstance(context: Context): TdLibRepository {
            return instance ?: synchronized(this) {
                instance ?: TdLibRepository(context.applicationContext).also { instance = it }
            }
        }

        internal fun createForTesting(
            context: Context,
            gateway: TdClientGateway,
            credentials: () -> Pair<Int, String> = { 123456 to "test_api_hash_value" }
        ): TdLibRepository {
            return TdLibRepository(
                appContext = context.applicationContext,
                clientGateway = gateway,
                credentialOverride = credentials
            )
        }
    }
}
