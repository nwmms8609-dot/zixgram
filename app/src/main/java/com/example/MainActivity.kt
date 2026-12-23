package com.example

import android.app.Activity
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.firebase.ZixFirebaseRulesHelper
import com.example.data.prefs.ZixBackgroundScope
import com.example.data.prefs.ZixFeaturesCatalog
import com.example.data.tdlib.AuthUiState
import com.example.ui.SettingsSection
import com.example.ui.ZixScreen
import com.example.ui.ZixTab
import com.example.ui.ZixViewModel
import com.example.ui.components.SnowOverlay
import com.example.ui.components.ZixSplashOverlay
import com.example.ui.components.ZixAnim
import com.example.ui.components.ZixBackgroundLayer
import com.example.ui.components.LocalZixBackdrop
import com.example.ui.components.LocalZixGlassSettings
import com.example.ui.components.ZixGlassSettings
import com.example.ui.screens.GlassLabScreen
import com.example.ui.components.ZixGlassButton
import com.example.ui.components.ZixGlassButtonStyle
import com.example.ui.components.ZixGlassDialog
import com.example.ui.components.ZixGlassIconButton
import com.example.ui.components.ZixLiquidBottomBar
import com.example.ui.components.rememberZixBackdropState
import com.example.ui.components.zixBackdropSource
import com.example.ui.screens.AboutZixgramSubScreen
import com.example.ui.screens.ZixToolsSubScreen
import com.example.ui.screens.AccountSettingsSubScreen
import com.example.ui.screens.AdminPanelSubScreen
import com.example.ui.screens.AnnouncementPopupPreviewDialog
import com.example.ui.screens.AppLockOverlay
import com.example.ui.screens.CallScreen
import com.example.ui.screens.ChannelCommentsScreen
import com.example.ui.screens.ChatAppearanceSubScreen
import com.example.ui.screens.ChatDetailScreen
import com.example.ui.screens.ChatFoldersSubScreen
import com.example.ui.screens.ChatInfoScreen
import com.example.ui.screens.ChatsScreen
import com.example.ui.screens.ContactsScreen
import com.example.ui.screens.DevicesSessionsSubScreen
import com.example.ui.screens.FeaturesScreen
import com.example.ui.screens.ForumTopicsScreen
import com.example.ui.screens.LanguageSettingsSubScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.MandatoryUpdateOverlay
import com.example.ui.screens.OptionalUpdateDialog
import com.example.ui.screens.NotificationsSettingsSubScreen
import com.example.ui.screens.PrivacySecuritySubScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.QrDesktopScannerOverlay
import com.example.ui.screens.GoogleGateScreen
import com.example.ui.screens.SilverGateScreen
import com.example.data.silver.SilverLogic
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import com.example.ui.screens.QrInfoSheet
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StickersPowerHelpSubScreen
import com.example.ui.screens.StorageDataSubScreen
import com.example.ui.screens.ZixAiChatScreen
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.ZixDesignPanelSubScreen
import com.example.ui.theme.LocalZixColors
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.ZixAccentBlue
import com.example.ui.theme.ZixIndigo
import com.example.ui.theme.ZixTheme

class MainActivity : FragmentActivity() {
    // Referral deep link (zixgram://ref/CODE or the site ?ref=CODE),
    // handed to the ViewModel once composition starts / on new intent.
    var pendingSilverLink by mutableStateOf<String?>(null)
        private set

    /** Clears the referral link after it was handed to the ViewModel, so
     *  the same link tapped again later is delivered again. */
    fun consumePendingSilverLink() {
        pendingSilverLink = null
    }

    override fun onResume() {
        super.onResume()
        com.example.data.features.ZixMessageNotifications.appInForeground = true
    }

    override fun onPause() {
        com.example.data.features.ZixMessageNotifications.appInForeground = false
        super.onPause()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 6.2 reliable notifications: ask once for the runtime permission.
        if (android.os.Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(
                arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 6201
            )
        }
        pendingSilverLink = intent?.dataString
        enableEdgeToEdge()
        setContent {
            Box(modifier = Modifier.fillMaxSize()) {
                ZixApp()
                ZixSplashOverlay()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingSilverLink = intent.dataString
    }
}

@Composable
fun ZixApp(viewModel: ZixViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val stickerSets by viewModel.stickerSets.collectAsStateWithLifecycle()
    val savedGifs by viewModel.savedGifs.collectAsStateWithLifecycle()
    // Deliberately NOT delegated with `by`: the playback position changes
    // every 120ms, and reading it here recomposed the entire screen tree
    // on every tick. Screens receive the State and read it per message.
    val audioPlaybackState = viewModel.audioPlaybackState.collectAsStateWithLifecycle()

    val privacyRules by viewModel.privacyRules.collectAsStateWithLifecycle()
    val blockedSenders by viewModel.blockedSenders.collectAsStateWithLifecycle()
    val twoStepState by viewModel.twoStepState.collectAsStateWithLifecycle()
    val autoDeleteSeconds by viewModel.autoDeleteSeconds.collectAsStateWithLifecycle()
    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    val inactiveSessionTtlDays by viewModel.inactiveSessionTtlDays.collectAsStateWithLifecycle()
    val isLoadingSessions by viewModel.isLoadingSessions.collectAsStateWithLifecycle()
    val notificationScopes by viewModel.notificationScopes.collectAsStateWithLifecycle()
    val notificationExceptions by viewModel.notificationExceptions.collectAsStateWithLifecycle()
    val storageStats by viewModel.storageStats.collectAsStateWithLifecycle()
    val isLoadingStorage by viewModel.isLoadingStorage.collectAsStateWithLifecycle()
    val autoDownload by viewModel.autoDownload.collectAsStateWithLifecycle()
    val networkUsage by viewModel.networkUsage.collectAsStateWithLifecycle()
    val languages by viewModel.languages.collectAsStateWithLifecycle()
    val showQrScanner by viewModel.showQrScanner.collectAsStateWithLifecycle()
    val passcodeUnlocked by viewModel.passcodeUnlocked.collectAsStateWithLifecycle()
    val callState by viewModel.callState.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val chatAiState by viewModel.chatAiState.collectAsStateWithLifecycle()
    val pendingLockedChatId by viewModel.pendingLockedChatId.collectAsStateWithLifecycle()
    val zixAiBotProfile by viewModel.zixAiBotProfile.collectAsStateWithLifecycle()

    val chatInfo by viewModel.chatInfo.collectAsStateWithLifecycle()
    val chatMembers by viewModel.chatMembers.collectAsStateWithLifecycle()
    val chatInviteLinks by viewModel.chatInviteLinks.collectAsStateWithLifecycle()
    val chatRevokedLinks by viewModel.chatRevokedLinks.collectAsStateWithLifecycle()
    val chatJoinRequests by viewModel.chatJoinRequests.collectAsStateWithLifecycle()
    val chatEventLog by viewModel.chatEventLog.collectAsStateWithLifecycle()
    val chatForumTopics by viewModel.chatForumTopics.collectAsStateWithLifecycle()
    val suitableDiscussions by viewModel.suitableDiscussionChats.collectAsStateWithLifecycle()
    val chatStats by viewModel.chatStats.collectAsStateWithLifecycle()
    val isLoadingChatInfo by viewModel.isLoadingChatInfo.collectAsStateWithLifecycle()
    val activeForumTopics by viewModel.activeForumTopics.collectAsStateWithLifecycle()
    val isLoadingForumTopics by viewModel.isLoadingForumTopics.collectAsStateWithLifecycle()
    val activeForumTopic by viewModel.activeForumTopic.collectAsStateWithLifecycle()
    val channelComments by viewModel.channelComments.collectAsStateWithLifecycle()
    val photoUploadState by viewModel.photoUploadState.collectAsStateWithLifecycle()
    val profileEditError by viewModel.profileEditError.collectAsStateWithLifecycle()
    val translationStates by viewModel.translationStates.collectAsStateWithLifecycle()
    val activeChatPresence by viewModel.activeChatPresence.collectAsStateWithLifecycle()
    val firebaseUser by viewModel.firebaseUser.collectAsStateWithLifecycle()
    val firebaseConnectionStatus by viewModel.firebaseConnectionStatus.collectAsStateWithLifecycle()
    val consentActionBusy by viewModel.consentActionBusy.collectAsStateWithLifecycle()
    val consentActionError by viewModel.consentActionError.collectAsStateWithLifecycle()
    val announcements by viewModel.announcements.collectAsStateWithLifecycle()
    val contactLinks by viewModel.contactLinks.collectAsStateWithLifecycle()
    val appUpdates by viewModel.appUpdates.collectAsStateWithLifecycle()
    val updatesLoadError by viewModel.updatesLoadError.collectAsStateWithLifecycle()
    val activeAlerts by viewModel.activeAlerts.collectAsStateWithLifecycle()
    val isServerAdminVerified by viewModel.isServerAdminVerified.collectAsStateWithLifecycle()
    val isAdminVerifying by viewModel.isAdminVerifying.collectAsStateWithLifecycle()
    val adminErrorMessage by viewModel.adminErrorMessage.collectAsStateWithLifecycle()
    val adminBusy by viewModel.adminBusy.collectAsStateWithLifecycle()
    val adminImageUploadProgress by viewModel.adminImageUploadProgress.collectAsStateWithLifecycle()
    val adminApkUploadProgress by viewModel.adminApkUploadProgress.collectAsStateWithLifecycle()
    val adminUsers by viewModel.adminUsers.collectAsStateWithLifecycle()
    val updateDownloadState by viewModel.updateDownloadState.collectAsStateWithLifecycle()
    val dismissedOptionalUpdateVersionCode by viewModel.dismissedOptionalUpdateVersionCode.collectAsStateWithLifecycle()
    val silverState by viewModel.silverState.collectAsStateWithLifecycle()
    val adminSilverPayments by viewModel.adminSilverPayments.collectAsStateWithLifecycle()
    val adminSilverReferrals by viewModel.adminSilverReferrals.collectAsStateWithLifecycle()
    val adminSilverUsers by viewModel.adminSilverUsers.collectAsStateWithLifecycle()
    val silverPaymentConfig by viewModel.silverPaymentConfig.collectAsStateWithLifecycle()
    val googleGateBusy by viewModel.googleGateBusy.collectAsStateWithLifecycle()
    val googleGateError by viewModel.googleGateError.collectAsStateWithLifecycle()
    val googleConnected = ZixFirebaseRulesHelper.isGoogleAccountConnected(
        firebaseUser?.email, firebaseUser?.isAnonymous ?: true
    )
    // Already-connected Google account (e.g. admin, or returning user):
    // register with email for the admin panel without another tap.
    LaunchedEffect(firebaseUser?.uid, state.authState is AuthUiState.Ready) {
        if (googleConnected && state.authState is AuthUiState.Ready) {
            viewModel.onGoogleAccountReady()
        }
    }
    val appContext = LocalContext.current
    val activity = appContext as? Activity
    val clipboardManager = LocalClipboardManager.current

    val pendingSilverLink = (activity as? MainActivity)?.pendingSilverLink
    LaunchedEffect(pendingSilverLink) {
        if (!pendingSilverLink.isNullOrBlank()) {
            viewModel.onSilverDeepLink(pendingSilverLink)
            (activity as? MainActivity)?.consumePendingSilverLink()
        }
    }

    val openExternalUrl: (String) -> Unit = { url ->
        runCatching {
            val trimmed = url.trim()
            require(trimmed.isNotBlank()) { "empty url" }
            val normalized = if (
                trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true) ||
                trimmed.startsWith("tg://", ignoreCase = true) ||
                trimmed.startsWith("mailto:", ignoreCase = true) ||
                trimmed.startsWith("tel:", ignoreCase = true)
            ) trimmed else "https://$trimmed"
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            appContext.startActivity(intent)
        }.onFailure {
            viewModel.showDemoMessage("לא ניתן לפתוח את הקישור")
        }
    }

    val latestUpdate = remember(appUpdates) {
        ZixFirebaseRulesHelper.selectLatestUpdate(appUpdates)
    }
    // Any mandatory doc newer than the installed build blocks, even
    // when a newer optional doc is the latest one (see helper).
    val isMandatoryUpdateBlocked = remember(appUpdates) {
        ZixFirebaseRulesHelper.hasMandatoryUpdateBlocked(appUpdates, BuildConfig.VERSION_CODE)
    }
    val isOptionalUpdatePromptVisible = remember(
        latestUpdate, dismissedOptionalUpdateVersionCode
    ) {
        ZixFirebaseRulesHelper.isOptionalUpdatePromptVisible(
            latestUpdate, BuildConfig.VERSION_CODE, dismissedOptionalUpdateVersionCode
        )
    }
    val activeAnnouncements = remember(announcements, state.profile.userId, state.prefs.dismissedAnnouncementIds) {
        val nowMs = System.currentTimeMillis()
        announcements.filter { ann ->
            ZixFirebaseRulesHelper.isAnnouncementActiveForUser(ann, state.profile.userId, nowMs)
        }
    }
    val chatBannerAnnouncement = remember(activeAnnouncements, state.prefs.dismissedAnnouncementIds) {
        activeAnnouncements.firstOrNull {
            it.showChatBanner && !state.prefs.dismissedAnnouncementIds.contains(it.id)
        }
    }
    val aboutAnnouncements = remember(activeAnnouncements) {
        activeAnnouncements.filter { it.showInAbout }
    }
    val firstLaunchIntroAnnouncement = remember(
        activeAnnouncements,
        state.prefs.firstLaunchIntroShown,
        state.prefs.dismissedAnnouncementIds
    ) {
        if (state.prefs.firstLaunchIntroShown) null
        else activeAnnouncements.firstOrNull {
            it.showFirstLaunchIntro && !state.prefs.dismissedAnnouncementIds.contains(it.id)
        }
    }
    val startupPopupAnnouncement = remember(activeAnnouncements, state.prefs.dismissedAnnouncementIds) {
        activeAnnouncements.firstOrNull {
            it.showStartupPopup && !state.prefs.dismissedAnnouncementIds.contains(it.id)
        }
    }
    val nextPendingAlert = remember(activeAlerts, state.prefs.dismissedAlertIds) {
        activeAlerts.firstOrNull { !state.prefs.dismissedAlertIds.contains(it.id) }
    }

    // filteredChats/Contacts/Features are computed getters: without this
    // every recomposition of the root (any TDLib update, any announcement,
    // any snackbar) rebuilt the list and handed the screen a brand-new
    // instance, which defeats Compose skipping for the whole list.
    val filteredChats = remember(
        state.chats,
        state.archivedChats,
        state.selectedChatFilter,
        state.chatsSearchQuery,
        state.prefs.hiddenChatIds
    ) { state.filteredChats }
    val filteredContacts = remember(state.contacts, state.contactsSearchQuery) {
        state.filteredContacts
    }
    val filteredFeatures = remember(state.prefs.featureStates, state.featuresSearchQuery) {
        state.filteredFeatures
    }

    val featureStates = state.prefs.featureStates
    val glassEnabled = featureStates.getOrElse(ZixFeaturesCatalog.IDX_GLASS_LOOK) { true }
    var showGlassLab by remember { mutableStateOf(false) }
    val blurTransitions = featureStates.getOrElse(ZixFeaturesCatalog.IDX_BLUR_TRANSITIONS) { false }
    val floatingNav = featureStates.getOrElse(ZixFeaturesCatalog.IDX_FLOATING_NAV) { true }
    val snowEnabled = featureStates.getOrElse(ZixFeaturesCatalog.IDX_SNOW) { false }
    val customAccent = featureStates.getOrElse(ZixFeaturesCatalog.IDX_CUSTOM_ACCENT) { true }
    val largeText = featureStates.getOrElse(ZixFeaturesCatalog.IDX_LARGE_TEXT) { false }
    val roundedBubbles = featureStates.getOrElse(ZixFeaturesCatalog.IDX_ROUNDED_BUBBLES) { true }
    val autoNight = featureStates.getOrElse(ZixFeaturesCatalog.IDX_AUTO_NIGHT) { true }
    val walletEnabled = featureStates.getOrElse(ZixFeaturesCatalog.IDX_ZIX_WALLET) { false }

    val effectiveThemeMode = when {
        state.prefs.themeMode != ThemeMode.SYSTEM -> state.prefs.themeMode
        autoNight -> ThemeMode.SYSTEM
        else -> ThemeMode.DARK
    }

    val accentColor = if (customAccent) ZixAccentBlue else ZixIndigo

    ZixTheme(
        themeMode = effectiveThemeMode,
        accentColor = accentColor,
        largeText = largeText
    ) {
      CompositionLocalProvider(
        LocalZixGlassSettings provides ZixGlassSettings(
            intensity = state.prefs.glassIntensity,
            refraction = state.prefs.glassRefraction,
            blur = state.prefs.glassBlur,
            rim = state.prefs.glassRim,
            clear = state.prefs.glassClear,
            performance = state.prefs.glassPerformance || !glassEnabled
        )
      ) {
        val c = LocalZixColors.current
        val view = LocalView.current
        val shouldHideSecure = state.prefs.hasPasscode &&
            (state.prefs.hideInRecents || !passcodeUnlocked)
        if (!view.isInEditMode) {
            // Was a SideEffect, so enableEdgeToEdge + a fresh insets pass
            // ran on every recomposition of the root. Nothing here depends
            // on more than the theme and the passcode flag.
            LaunchedEffect(c.isDark, shouldHideSecure) {
                val activity = view.context as? ComponentActivity
                val darkBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                val lightBarStyle = SystemBarStyle.light(
                    AndroidColor.TRANSPARENT,
                    AndroidColor.TRANSPARENT
                )
                activity?.enableEdgeToEdge(
                    statusBarStyle = if (c.isDark) darkBarStyle else lightBarStyle,
                    navigationBarStyle = if (c.isDark) darkBarStyle else lightBarStyle
                )
                (view.context as? Activity)?.window?.let { win ->
                    WindowCompat.setDecorFitsSystemWindows(win, false)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        win.isNavigationBarContrastEnforced = false
                        win.isStatusBarContrastEnforced = false
                    }
                    WindowCompat.getInsetsController(win, view).apply {
                        isAppearanceLightStatusBars = !c.isDark
                        isAppearanceLightNavigationBars = !c.isDark
                    }
                    if (shouldHideSecure) {
                        win.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    } else {
                        win.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    }
                }
            }
        }
        val lifecycleOwner = LocalLifecycleOwner.current
        DisposableEffect(lifecycleOwner) {
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_STOP -> viewModel.onAppMovedToBackground()
                    Lifecycle.Event.ON_START -> viewModel.onAppReturnedToForeground()
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        }
        val snackbarHostState = remember { SnackbarHostState() }
        var showLogoutConfirm by remember { mutableStateOf(false) }

        // One-time 4.0 notice: the real Telegram voice-call engine made
        // the app much heavier, and the user asked to explain that once,
        // in plain Hebrew, on first open after updating. Flag lives in
        // SharedPreferences so it never shows twice.
        val versionNoticePrefs = remember {
            appContext.getSharedPreferences("zix_version_notices", android.content.Context.MODE_PRIVATE)
        }
        var showV4SizeNotice by remember {
            mutableStateOf(!versionNoticePrefs.getBoolean("v4_voice_engine_size_notice_shown", false))
        }
        val dismissV4SizeNotice: () -> Unit = {
            versionNoticePrefs.edit()
                .putBoolean("v4_voice_engine_size_notice_shown", true)
                .apply()
            showV4SizeNotice = false
        }

        LaunchedEffect(state.snackbarMessage) {
            val msg = state.snackbarMessage
            if (!msg.isNullOrBlank()) {
                snackbarHostState.showSnackbar(msg)
                viewModel.clearSnackbar()
            }
        }

        val toggleThemeQuick: () -> Unit = {
            val next = if (c.isDark) ThemeMode.LIGHT else ThemeMode.DARK
            viewModel.setThemeMode(next)
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(c.bg)
        ) {
            if (state.authState is AuthUiState.Ready && state.prefs.backgroundScope == ZixBackgroundScope.WHOLE_APP) {
                ZixBackgroundLayer(
                    backgroundType = state.prefs.backgroundType,
                    wallpaperPresetId = state.prefs.chatWallpaperId,
                    customImagePath = state.prefs.customWallpaperPath,
                    customVideoPath = state.prefs.backgroundVideoPath,
                    livePresetId = state.prefs.liveWallpaperPresetId,
                    powerSavingMode = state.prefs.powerSavingMode,
                    showStaticPattern = false
                )
            }
            // Centered max-width 480.dp container for tablet/landscape responsiveness
            Box(
                modifier = Modifier
                    .widthIn(max = 480.dp)
                    .fillMaxSize()
                    .align(Alignment.Center)
            ) {
                if (state.authState !is AuthUiState.Ready) {
                    LoginScreen(
                        authState = state.authState,
                        diagnostics = state.loginDiagnostics,
                        glassEnabled = glassEnabled,
                        onRequestQr = viewModel::requestQrLogin,
                        onSwitchToPhone = viewModel::switchToPhoneLogin,
                        onSubmitPhone = viewModel::submitPhoneNumber,
                        onSubmitCode = viewModel::submitAuthCode,
                        onResendCode = viewModel::resendAuthCode,
                        onSubmitEmail = viewModel::submitEmailAddress,
                        onSubmitEmailCode = viewModel::submitEmailCode,
                        onGoogleEmailToken = viewModel::submitGoogleEmailIdToken,
                        onFetchGoogleClientId = viewModel::fetchGoogleIdClientId,
                        onResetEmail = viewModel::resetEmailAddress,
                        onSubmitPassword = viewModel::submitPassword,
                        onRegisterUser = viewModel::registerUser,
                        onReportAuthError = viewModel::reportClientAuthError,
                        onClearAuthError = viewModel::clearAuthError
                    )
                } else if (!googleConnected) {
                    // Mandatory quick Google connection (4.7): everyone
                    // who enters the app — existing, referred and new —
                    // connects Google first; without it the app cannot
                    // be used. The email registers them in Firestore
                    // for the admin panel.
                    GoogleGateScreen(
                        busy = googleGateBusy,
                        errorMessage = googleGateError,
                        onConnectGoogle = { viewModel.connectGoogleMandatory(activity) }
                    )
                } else if (silverState.loading && !silverState.granted) {
                    // Still checking saved access (local grant / admin /
                    // subscriber phone / Firestore): never flash the
                    // pay/share gate at someone who already has access.
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator()
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "בודק את הגישה שלך...",
                                fontSize = 15.sp
                            )
                        }
                    }
                } else if (!silverState.granted) {
                    // Silver gate: logged into Telegram but no access yet
                    // (new user who has not paid / invited 3 friends).
                    // Existing users and the admin are granted in the
                    // ViewModel and never see this.
                    SilverGateScreen(
                        state = silverState,
                        initialPhone = state.profile.phone,
                        onRegister = viewModel::registerSilver,
                        onShare = {
                            val link = SilverLogic.referralLink(
                                silverState.code, silverState.displayName
                            )
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "הצטרפו אליי ל-2ixgram, גרסת הכסף של טלגרם: $link"
                                )
                            }
                            runCatching {
                                appContext.startActivity(
                                    Intent.createChooser(shareIntent, "שתף לחברים")
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        },
                        onCopyLink = {
                            clipboardManager.setText(
                                AnnotatedString(
                                    SilverLogic.referralLink(
                                        silverState.code, silverState.displayName
                                    )
                                )
                            )
                            viewModel.showDemoMessage("הקישור הועתק")
                        },
                        onEnterCode = viewModel::enterSilverReferralCode,
                        onRequestPayment = viewModel::requestSilverPayment,
                        onRefresh = viewModel::refreshSilverAccess,
                        onCheckPaidPhone = viewModel::checkSilverPaidPhone,
                        onAdminSignIn = { viewModel.signInGoogleForAdmin(activity) }
                    )
                } else {
                    // Liquid glass: the screen content is the backdrop
                    // source; only the floating bottom bar (a sibling,
                    // below) receives it and blurs what scrolls under it.
                    val navBackdrop = rememberZixBackdropState()
                    AnimatedContent(
                        targetState = state.currentScreen,
                        transitionSpec = {
                            // Telegram-style navigation (from Noam's screen
                            // recording): push slides the new, fully opaque
                            // screen in from the left (RTL) over a
                            // parallax-drifting previous screen; pop mirrors
                            // it. Bottom-tab switches are an instant swap
                            // (no crossfade/scale — that kept both tab
                            // screens visible and translucent at once, with
                            // their text mixed together).
                            val enabled = state.prefs.animationsEnabled
                            val from = initialState
                            val to = targetState
                            when {
                                from is ZixScreen.MainTab && to is ZixScreen.MainTab ->
                                    ContentTransform(
                                        ZixAnim.tabEnter(enabled),
                                        ZixAnim.tabExit(enabled),
                                        // New tab on top, opaque, from the
                                        // first frame — never under the old.
                                        targetContentZIndex = 1f
                                    )
                                zixIsPush(from, to) -> ContentTransform(
                                    ZixAnim.pushEnter(enabled),
                                    ZixAnim.pushExit(enabled),
                                    targetContentZIndex = 1f
                                )
                                else -> ContentTransform(
                                    ZixAnim.popEnter(enabled),
                                    ZixAnim.popExit(enabled),
                                    targetContentZIndex = 0f
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .zixBackdropSource(navBackdrop),
                        label = "zixScreenTransition"
                    ) { screen ->
                        // Every screen (tabs included) gets a fully
                        // opaque background, so an incoming screen never
                        // shows the previous one through it; pushed
                        // screens also get Telegram's sliding edge shadow.
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .shadow(
                                    elevation = if (screen is ZixScreen.MainTab) 0.dp else 18.dp
                                )
                                .background(
                                    androidx.compose.ui.graphics.Brush.verticalGradient(
                                        if (c.isDark) {
                                            listOf(
                                                androidx.compose.ui.graphics.Color(0xFF12202F),
                                                c.bg,
                                                androidx.compose.ui.graphics.Color(0xFF0A121C)
                                            )
                                        } else {
                                            listOf(
                                                androidx.compose.ui.graphics.Color(0xFFEAF1F8),
                                                c.bg,
                                                androidx.compose.ui.graphics.Color(0xFFE2EAF3)
                                            )
                                        }
                                    )
                                )
                        ) {
                            when (screen) {
                                is ZixScreen.MainTab -> when (screen.tab) {
                                    ZixTab.CHATS -> ChatsScreen(
                                        chats = filteredChats,
                                        archivedCount = state.archivedChats.size,
                                        chatFolders = state.chatFolders,
                                        selectedFilter = state.selectedChatFilter,
                                        searchQuery = state.chatsSearchQuery,
                                        globalChatResults = state.globalChatResults,
                                        publicChatResults = state.publicChatResults,
                                        publicSearchError = state.publicSearchError,
                                        globalMessageResults = state.globalMessageResults,
                                        isLoading = state.isLoadingChats,
                                        isSearching = state.isSearching,
                                        connectionState = state.loginDiagnostics.tdConnectionState,
                                        glassEnabled = glassEnabled,
                                        bannerAnnouncement = chatBannerAnnouncement,
                                        onDismissBanner = viewModel::markAnnouncementDismissed,
                                        onOpenAnnouncementLink = openExternalUrl,
                                        onSearchChange = viewModel::setChatsSearchQuery,
                                        onSelectFilter = viewModel::setChatListFilter,
                                        onChatClick = { id -> viewModel.openChat(id) },
                                        onJoinPublicChat = viewModel::joinChat,
                                        onPinChat = viewModel::toggleChatPinned,
                                        onMuteChat = viewModel::toggleChatMuted,
                                        onToggleReadChat = viewModel::toggleChatReadUnread,
                                        onArchiveChat = viewModel::toggleChatArchived,
                                        onAddChatToFolder = viewModel::addChatToFolder,
                                        onDeleteChat = viewModel::deleteChat,
                                        onQrClick = viewModel::toggleQrSheet,
                                        onLoadMore = viewModel::loadMoreChats,
                                        onToggleTheme = toggleThemeQuick,
                                        onLogOutClick = { showLogoutConfirm = true },
                                        hasSavedMessages = state.profile.userId > 0L,
                                        onOpenSavedMessages = viewModel::openSavedMessages,
                                        onGlobalMessageClick = { cid, mid -> viewModel.openChat(cid, mid) },
                                        onOpenZixAi = viewModel::openZixAi,
                                        onOpenDownloads = viewModel::openDownloads,
                                        hiddenCount = state.hiddenChatCount,
                                        hiddenChatIds = state.prefs.hiddenChatIds,
                                        onToggleHiddenChat = viewModel::toggleHiddenChat,
                                        lockedChatIds = state.prefs.lockedChatIds,
                                        onToggleChatLocked = viewModel::toggleChatLocked,
                                        animationsEnabled = state.prefs.animationsEnabled
                                    )
                                    ZixTab.CONTACTS -> ContactsScreen(
                                        contacts = filteredContacts,
                                        searchQuery = state.contactsSearchQuery,
                                        searchExpanded = state.contactsSearchExpanded,
                                        glassEnabled = glassEnabled,
                                        onToggleSearch = viewModel::toggleContactsSearchExpanded,
                                        onSearchChange = viewModel::setContactsSearchQuery,
                                        onContactClick = viewModel::openContactChat,
                                        onBackToChats = { viewModel.selectTab(ZixTab.CHATS) },
                                        animationsEnabled = state.prefs.animationsEnabled
                                    )
                                    ZixTab.SETTINGS -> SettingsScreen(
                                        profile = state.profile,
                                        glassEnabled = glassEnabled,
                                        onOpenSection = viewModel::openSettingsSection,
                                        onOpenProfile = { viewModel.selectTab(ZixTab.PROFILE) },
                                        onOpenFeatures = viewModel::openFeatures,
                                        onOpenQr = viewModel::toggleQrSheet,
                                        onLogOutClick = { showLogoutConfirm = true },
                                        onBackToChats = { viewModel.selectTab(ZixTab.CHATS) },
                                        themeMode = state.prefs.themeMode,
                                        onSelectThemeMode = viewModel::setThemeMode,
                                        onOpenSavedMessages = if (state.profile.userId > 0L) viewModel::openSavedMessages else null,
                                        animationsEnabled = state.prefs.animationsEnabled
                                    )
                                    ZixTab.PROFILE -> ProfileScreen(
                                        profile = state.profile,
                                        photoUploadState = photoUploadState,
                                        profileEditError = profileEditError,
                                        walletEnabled = walletEnabled,
                                        walletRegistered = state.prefs.walletRegistered,
                                        isWalletCreating = state.isWalletCreating,
                                        glassEnabled = glassEnabled,
                                        onOpenSettings = { viewModel.selectTab(ZixTab.SETTINGS) },
                                        onOpenQr = viewModel::toggleQrSheet,
                                        onRegisterWallet = viewModel::registerDemoWallet,
                                        onDemoWalletAction = viewModel::showDemoMessage,
                                        onUpdateProfile = viewModel::updateProfile,
                                        onUploadCroppedPhoto = viewModel::updateProfilePhotoCropped,
                                        onDeletePhoto = viewModel::deleteProfilePhoto,
                                        onClearErrors = viewModel::clearEditErrors,
                                        onShowError = viewModel::showDemoMessage,
                                        onToggleTheme = toggleThemeQuick,
                                        onLogOutClick = { showLogoutConfirm = true },
                                        onBackToChats = { viewModel.selectTab(ZixTab.CHATS) },
                                        activeAccountSlot = viewModel.activeAccountSlot,
                                        knownAccountSlots = viewModel.knownAccountSlots,
                                        onAddAccount = viewModel::addAccount,
                                        onSwitchAccount = viewModel::switchAccountSlot,
                                        animationsEnabled = state.prefs.animationsEnabled
                                    )
                                }

                                ZixScreen.ZixAi -> ZixAiChatScreen(
                                    onBack = viewModel::closeZixAi,
                                    botProfile = zixAiBotProfile
                                )

                                ZixScreen.Downloads -> DownloadsScreen(
                                    downloads = downloads,
                                    onBack = viewModel::closeDownloads,
                                    onPause = viewModel::pauseDownload,
                                    onResume = viewModel::resumeDownload,
                                    onCyclePriority = viewModel::cycleDownloadPriority,
                                    onSaveToDevice = viewModel::saveDownloadToDevice,
                                    onRemove = viewModel::removeDownload,
                                    onClearCompleted = viewModel::clearCompletedDownloads
                                )

                                ZixScreen.Features -> FeaturesScreen(
                                    features = filteredFeatures,
                                    searchQuery = state.featuresSearchQuery,
                                    glassEnabled = glassEnabled,
                                    onSearchChange = viewModel::setFeaturesSearchQuery,
                                    onToggleFeature = viewModel::toggleFeature,
                                    onBack = viewModel::closeFeatures
                                )

                                is ZixScreen.SettingsDetail -> when (screen.section) {
                                    SettingsSection.ACCOUNT -> AccountSettingsSubScreen(
                                        profile = state.profile,
                                        photoUploadState = photoUploadState,
                                        profileEditError = profileEditError,
                                        glassEnabled = glassEnabled,
                                        onBack = viewModel::closeSettingsSection,
                                        onUpdateProfile = viewModel::updateProfile,
                                        onUpdateUsername = viewModel::updateUsername,
                                        onUpdateBirthdate = viewModel::updateBirthdate,
                                        onUploadCroppedPhoto = viewModel::updateProfilePhotoCropped,
                                        onDeletePhoto = viewModel::deleteProfilePhoto,
                                        onClearErrors = viewModel::clearEditErrors,
                                        onShowError = viewModel::showDemoMessage,
                                        onRequestPhoneChangeCode = viewModel::requestPhoneNumberChangeCode,
                                        onVerifyPhoneChangeCode = viewModel::verifyPhoneNumberChangeCode
                                    )
                                    SettingsSection.CHAT_APPEARANCE -> ChatAppearanceSubScreen(
                                        prefs = state.prefs,
                                        glassEnabled = glassEnabled,
                                        onBack = viewModel::closeSettingsSection,
                                        onSelectThemeMode = viewModel::setThemeMode,
                                        onToggleFeature = viewModel::toggleFeature,
                                        onSetWallpaper = viewModel::setChatWallpaper,
                                        onPickWallpaperUri = { uri -> viewModel.setCustomWallpaperFromUri(appContext, uri) },
                                        onSetFontScale = viewModel::setChatFontScale,
                                        onSetAnimations = viewModel::setAnimationsEnabled,
                                        onSetInAppBrowser = viewModel::setInAppBrowser,
                                        onSetSendByEnter = viewModel::setSendByEnter,
                                        onOpenZixDesignPanel = { viewModel.openSettingsSection(SettingsSection.ZIX_DESIGN) },
                                        onSetGlassIntensity = viewModel::setGlassIntensity,
                                        onSetGlassRefraction = viewModel::setGlassRefraction,
                                        onSetGlassBlur = viewModel::setGlassBlur,
                                        onSetGlassRim = viewModel::setGlassRim,
                                        onSetGlassClear = viewModel::setGlassClear,
                                        onSetGlassPerformance = viewModel::setGlassPerformance
                                    )
                                    SettingsSection.ZIX_DESIGN -> ZixDesignPanelSubScreen(
                                        prefs = state.prefs,
                                        glassEnabled = glassEnabled,
                                        onBack = { viewModel.openSettingsSection(SettingsSection.CHAT_APPEARANCE) },
                                        onSetBackgroundType = viewModel::setBackgroundType,
                                        onSetBackgroundScope = viewModel::setBackgroundScope,
                                        onSetWallpaperPreset = viewModel::setChatWallpaper,
                                        onSetLivePreset = viewModel::setLiveWallpaperPresetId,
                                        onPickImageUri = { uri -> viewModel.setCustomWallpaperFromUri(appContext, uri) },
                                        onPickVideoUri = { uri -> viewModel.setCustomBackgroundVideoFromUri(appContext, uri) },
                                        onSetAnimatedBubbleThemes = viewModel::setAnimatedBubbleThemes,
                                        onSetPerChatAccentEnabled = viewModel::setPerChatAccentEnabled,
                                        onSetSendButtonStyle = viewModel::setSendButtonStyle,
                                        onSetStickerQuickSwitchEnabled = viewModel::setStickerQuickSwitchEnabled,
                                        onSetPerChatBackgroundEnabled = viewModel::setPerChatBackgroundEnabled,
                                        onSetCompactBubbleDensity = viewModel::setCompactBubbleDensity
                                    )
                                    SettingsSection.PRIVACY -> PrivacySecuritySubScreen(
                                        privacyRules = privacyRules,
                                        blockedSenders = blockedSenders,
                                        twoStepState = twoStepState,
                                        autoDeleteSeconds = autoDeleteSeconds,
                                        hasPasscode = state.prefs.hasPasscode,
                                        biometricLockEnabled = state.prefs.biometricLockEnabled,
                                        lockTimeoutSec = state.prefs.lockTimeoutSec,
                                        hideInRecents = state.prefs.hideInRecents,
                                        contacts = state.contacts,
                                        reportingConsentEnabled = state.prefs.reportingConsentEnabled,
                                        reportingEmail = state.prefs.reportingEmail,
                                        firebaseSignedInEmail = firebaseUser?.email ?: firebaseUser?.uid,
                                        isReportingBusy = consentActionBusy,
                                        glassEnabled = glassEnabled,
                                        onBack = viewModel::closeSettingsSection,
                                        onRefresh = viewModel::refreshPrivacySection,
                                        onSetPrivacyRule = viewModel::setPrivacyRule,
                                        onUnblockSender = viewModel::unblockSender,
                                        onBlockUser = viewModel::blockUser,
                                        onUpdateTwoStep = viewModel::updateTwoStepPassword,
                                        onSetAutoDeleteSeconds = viewModel::setAutoDeleteTime,
                                        onSetupOrUpdatePasscode = viewModel::setupOrUpdatePasscode,
                                        onSetBiometricLock = viewModel::setBiometricLockEnabled,
                                        onSetLockTimeoutSec = viewModel::setLockTimeoutSec,
                                        onSetHideInRecents = viewModel::setHideInRecents,
                                        ghostReadMode = state.prefs.ghostReadMode,
                                        onSetGhostReadMode = viewModel::setGhostReadMode,
                                        onLockNow = viewModel::lockNow,
                                        onOpenDevices = { viewModel.openSettingsSection(SettingsSection.DEVICES) },
                                        onToggleReportingConsent = { enabled, email ->
                                            viewModel.toggleReportingConsentFromSettings(activity, enabled, email)
                                        },
                                        onSaveReportingEmail = viewModel::saveReportingEmail,
                                        onDeleteServerTelemetry = viewModel::deleteServerTelemetry
                                    )
                                    SettingsSection.DEVICES -> DevicesSessionsSubScreen(
                                        sessions = sessions,
                                        inactiveTtlDays = inactiveSessionTtlDays,
                                        isLoading = isLoadingSessions,
                                        glassEnabled = glassEnabled,
                                        onBack = viewModel::closeSettingsSection,
                                        onRefresh = viewModel::refreshDevices,
                                        onOpenQrScanner = viewModel::openQrScanner,
                                        onTerminateSession = viewModel::terminateSession,
                                        onTerminateAllOthers = viewModel::terminateAllOtherSessions
                                    )
                                    SettingsSection.NOTIFICATIONS -> NotificationsSettingsSubScreen(
                                        scopeSettings = notificationScopes,
                                        exceptions = notificationExceptions,
                                        prefs = state.prefs,
                                        glassEnabled = glassEnabled,
                                        onBack = viewModel::closeSettingsSection,
                                        onRefresh = viewModel::refreshNotifications,
                                        onSaveScope = viewModel::saveScopeNotification,
                                        onResetChatException = viewModel::resetChatNotificationException,
                                        onUpdateInAppPrefs = viewModel::setNotificationPrefs
                                    )
                                    SettingsSection.STORAGE -> StorageDataSubScreen(
                                        storageStats = storageStats,
                                        autoDownload = autoDownload,
                                        networkUsage = networkUsage,
                                        prefs = state.prefs,
                                        isLoading = isLoadingStorage,
                                        glassEnabled = glassEnabled,
                                        onBack = viewModel::closeSettingsSection,
                                        onRefresh = viewModel::refreshStorageAndData,
                                        onClearCache = viewModel::clearStorageCache,
                                        onSaveAutoDownload = viewModel::saveAutoDownloadRule,
                                        onUpdateMediaPrefs = viewModel::setStorageMediaPrefs,
                                        onSetStreamVideos = viewModel::setStreamVideos,
                                        onSetCacheLimitMb = viewModel::setCacheLimitMb
                                    )
                                    SettingsSection.FOLDERS -> ChatFoldersSubScreen(
                                        folders = state.chatFolders,
                                        allChats = state.chats,
                                        glassEnabled = glassEnabled,
                                        onBack = viewModel::closeSettingsSection,
                                        onLoadFolderDetail = viewModel::loadFolderDetail,
                                        onSaveFolder = viewModel::saveFolder,
                                        onDeleteFolder = viewModel::deleteFolder,
                                        onReorderFolders = viewModel::reorderFolders
                                    )
                                    SettingsSection.LANGUAGE -> LanguageSettingsSubScreen(
                                        languages = languages,
                                        selectedLangId = state.prefs.selectedLanguageId,
                                        autoTranslateForeign = state.prefs.autoTranslateForeign,
                                        doNotTranslateLanguages = state.prefs.doNotTranslateLanguages,
                                        glassEnabled = glassEnabled,
                                        onBack = viewModel::closeSettingsSection,
                                        onRefresh = viewModel::refreshLanguages,
                                        onSelectLanguage = viewModel::selectLanguagePack,
                                        onSetAutoTranslateForeign = viewModel::setAutoTranslateForeign,
                                        onToggleDoNotTranslate = viewModel::toggleDoNotTranslateLanguage
                                    )
                                    SettingsSection.STICKERS, SettingsSection.POWER, SettingsSection.HELP -> StickersPowerHelpSubScreen(
                                        mode = screen.section.name,
                                        prefs = state.prefs,
                                        stickerSets = stickerSets,
                                        diagnostics = state.loginDiagnostics,
                                        glassEnabled = glassEnabled,
                                        onBack = viewModel::closeSettingsSection,
                                        onLoadStickers = viewModel::loadStickersAndGifs,
                                        onSetPowerSaving = viewModel::setPowerSavingMode,
                                        onToggleFeature = viewModel::toggleFeature,
                                        onSetAnimations = viewModel::setAnimationsEnabled,
                                        onUpdateMediaPrefs = viewModel::setStorageMediaPrefs,
                                        onOpenAbout = { viewModel.openSettingsSection(SettingsSection.ABOUT) }
                                    )
                                    SettingsSection.TOOLS -> {
                                        val deleted by viewModel.deletedMessages
                                            .collectAsStateWithLifecycle()
                                        ZixToolsSubScreen(
                                            prefs = state.prefs,
                                            glassEnabled = glassEnabled,
                                            deletedMessages = deleted,
                                            accountSlots = viewModel.knownAccountSlots,
                                            activeAccountSlot = viewModel.activeAccountSlot,
                                            accountName = viewModel::accountSlotName,
                                            onBack = viewModel::closeSettingsSection,
                                            onExportBackup = viewModel::exportSettingsBackup,
                                            onImportBackup = viewModel::importSettingsBackup,
                                            onCloudBackup = viewModel::cloudBackupSettings,
                                            onCloudRestore = viewModel::cloudRestoreSettings,
                                            scheduledMessages = viewModel.scheduledMessages.collectAsStateWithLifecycle().value,
                                            onRefreshScheduled = viewModel::refreshScheduledMessages,
                                            onCancelScheduled = viewModel::cancelScheduledMessage,
                                            onRefreshDeleted = viewModel::refreshDeletedMessages,
                                            onClearDeleted = viewModel::clearDeletedMessages,
                                            onSwitchAccount = viewModel::switchAccountSlot,
                                            onAddAccount = viewModel::addAccount,
                                            onSetPowerSaving = viewModel::setPowerSavingMode,
                                            onSubmitFeedback = viewModel::submitFeedback,
                                            chats = state.chats,
                                            activeMessages = state.activeMessages,
                                            activeChatId = state.activeMessages.firstOrNull()?.chatId ?: 0L,
                                            activeChatTitle = state.activeMessages.firstOrNull()
                                                ?.let { viewModel.getChatTitle(it.chatId) } ?: "",
                                            onSetChat3d = viewModel::setChat3dEnabled,
                                            onOpenChat = { chatId -> viewModel.openChat(chatId) },
                                            onSendText = { chatId, text ->
                                                viewModel.sendTextMessage(chatId, text)
                                            },
                                            onSendPhoto = { chatId, path, w, h ->
                                                viewModel.sendQueuedAttachment(
                                                    chatId = chatId,
                                                    attachment = com.example.data.tdlib.QueuedAttachment(
                                                        kind = com.example.data.tdlib.PendingAttachmentKind.PHOTO,
                                                        localPath = path,
                                                        displayName = "zix-edit.jpg",
                                                        mimeType = "image/jpeg",
                                                        width = w,
                                                        height = h
                                                    ),
                                                    caption = "",
                                                    sendAsFile = false,
                                                    silent = false,
                                                    scheduleEpochSec = 0,
                                                    replyToMessageId = null
                                                )
                                            },
                                            onSendStickerFile = viewModel::sendStickerFile,
                                            onDownloadFile = viewModel::downloadFile,
                                            onShowMessage = viewModel::showDemoMessage
                                        )
                                    }
                                    SettingsSection.ABOUT -> AboutZixgramSubScreen(
                                        diagnostics = state.loginDiagnostics,
                                        glassEnabled = glassEnabled,
                                        contactLinks = contactLinks,
                                        latestUpdate = latestUpdate,
                                        updatesLoadError = updatesLoadError,
                                        aboutAnnouncements = aboutAnnouncements,
                                        updateDownloadState = updateDownloadState,
                                        onStartUpdateDownload = viewModel::downloadAndInstallUpdate,
                                        onCancelUpdateDownload = viewModel::cancelUpdateDownload,
                                        onRetryPendingInstall = viewModel::retryPendingApkInstall,
                                        onOpenUnknownSourcesSettings = { viewModel.openUnknownSourcesSettings(appContext) },
                                        onBack = viewModel::closeSettingsSection,
                                        onShowMessage = viewModel::showDemoMessage,
                                        onOpenGlassLab = { showGlassLab = true }
                                    )
                                    SettingsSection.ADMIN_PANEL -> AdminPanelSubScreen(
                                        firebaseUid = firebaseUser?.uid,
                                        firebaseEmail = firebaseUser?.email,
                                        firebaseConnectionStatus = firebaseConnectionStatus,
                                        isServerAdminVerified = isServerAdminVerified,
                                        isAdminVerifying = isAdminVerifying,
                                        adminErrorMessage = adminErrorMessage,
                                        isBusy = adminBusy,
                                        imageUploadProgress = adminImageUploadProgress,
                                        apkUploadProgress = adminApkUploadProgress,
                                        announcements = announcements,
                                        users = adminUsers,
                                        contactLinks = contactLinks,
                                        updates = appUpdates,
                                        glassEnabled = glassEnabled,
                                        onBack = viewModel::closeSettingsSection,
                                        onSignInGoogleAdmin = { viewModel.signInGoogleForAdmin(activity) },
                                        onVerifyAdminAccess = viewModel::verifyServerAdmin,
                                        onCheckFirebaseConnection = viewModel::checkFirebaseConnection,
                                        onUploadAnnouncementImage = viewModel::uploadAnnouncementImage,
                                        onSaveAnnouncement = viewModel::saveAnnouncement,
                                        onToggleAnnouncementEnabled = viewModel::toggleAnnouncementEnabled,
                                        onDeleteAnnouncement = viewModel::deleteAnnouncement,
                                        onSendAlert = viewModel::sendAdminAlert,
                                        onSaveContactLinks = viewModel::saveContactLinks,
                                        onPublishUpdate = viewModel::publishAppUpdate,
                                        onCancelApkUpload = viewModel::cancelAdminApkUpload,
                                        onDeleteUpdate = viewModel::deleteAppUpdate,
                                        onEditUpdate = viewModel::editAppUpdate,
                                        onShowMessage = viewModel::showDemoMessage,
                                        silverPayments = adminSilverPayments,
                                        silverReferrals = adminSilverReferrals,
                                        silverUsers = adminSilverUsers,
                                        silverPaymentConfig = silverPaymentConfig,
                                        onDecideSilverPayment = viewModel::decideSilverPayment,
                                        onSaveSilverPaymentConfig = viewModel::saveSilverPaymentConfig,
                                        zixAiBotProfile = zixAiBotProfile,
                                        onSaveZixAiBotProfile = viewModel::saveZixAiBotProfile
                                    )
                                }

                                is ZixScreen.ForumTopics -> ForumTopicsScreen(
                                    chatSummary = viewModel.getChatSummary(screen.chatId),
                                    fallbackTitle = viewModel.getChatTitle(screen.chatId),
                                    chatAccess = state.activeChatAccess,
                                    topics = activeForumTopics,
                                    isLoading = isLoadingForumTopics,
                                    glassEnabled = glassEnabled,
                                    onBack = { viewModel.selectTab(ZixTab.CHATS) },
                                    onSearchTopics = { q -> viewModel.searchForumTopics(screen.chatId, q) },
                                    onSelectTopic = { topic -> viewModel.openForumTopic(screen.chatId, topic) },
                                    onViewAllMessages = { viewModel.openForumTopic(screen.chatId, null) },
                                    onOpenChatInfo = { viewModel.openChatInfo(screen.chatId) },
                                    onCreateTopic = { name -> viewModel.createForumTopicAndRefresh(screen.chatId, name) }
                                )

                                is ZixScreen.ChannelComments -> ChannelCommentsScreen(
                                    thread = channelComments,
                                    channelTitle = viewModel.getChatTitle(screen.channelChatId),
                                    roundedBubbles = roundedBubbles,
                                    fontSizeScale = state.prefs.chatFontSizeScale,
                                    sendByEnter = state.prefs.sendByEnter,
                                    glassEnabled = glassEnabled,
                                    audioPlayback = audioPlaybackState,
                                    onBack = { viewModel.closeChannelComments(screen.channelChatId) },
                                    onSendComment = viewModel::sendChannelComment,
                                    onReact = { msgId, emoji, chosen ->
                                        val targetId = channelComments.discussionChatId
                                        if (targetId != 0L) viewModel.toggleMessageReaction(targetId, msgId, emoji, chosen)
                                    },
                                    onLoadOlder = viewModel::loadOlderChannelComments,
                                    onRetry = { viewModel.openChannelComments(screen.channelChatId, screen.postMessageId) }
                                )

                                is ZixScreen.ChatDetail -> ChatDetailScreen(
                                    // Reuse the published summary when we have
                                    // one; getChatSummary() remaps the chat
                                    // (dates, preview, avatar) on every
                                    // recomposition and returns a new object.
                                    chatSummary = remember(screen.chatId, state.chats, state.archivedChats) {
                                        state.chats.firstOrNull { it.id == screen.chatId }
                                            ?: state.archivedChats.firstOrNull { it.id == screen.chatId }
                                            ?: viewModel.getChatSummary(screen.chatId)
                                    },
                                    fallbackTitle = viewModel.getChatTitle(screen.chatId),
                                    messages = state.activeMessages,
                                    allChats = state.chats,
                                    contacts = state.contacts,
                                    stickerSets = stickerSets,
                                    savedGifs = savedGifs,
                                    audioPlayback = audioPlaybackState,
                                    pinnedMessage = state.pinnedMessage,
                                    chatSearchResults = state.chatSearchResults,
                                    isLoadingMessages = state.isLoadingMessages,
                                    glassEnabled = glassEnabled,
                                    animationsEnabled = state.prefs.animationsEnabled,
                                    roundedBubbles = roundedBubbles,
                                    wallpaperId = state.prefs.chatWallpaperId,
                                    customWallpaperPath = state.prefs.customWallpaperPath,
                                    backgroundType = state.prefs.backgroundType,
                                    backgroundScope = state.prefs.backgroundScope,
                                    backgroundVideoPath = state.prefs.backgroundVideoPath,
                                    liveWallpaperPresetId = state.prefs.liveWallpaperPresetId,
                                    powerSavingMode = state.prefs.powerSavingMode,
                                    perChatWallpaperPath = state.prefs.perChatBackgrounds[screen.chatId].orEmpty(),
                                    animatedBubbleThemes = state.prefs.animatedBubbleThemes,
                                    perChatAccentEnabled = state.prefs.perChatAccentEnabled,
                                    sendButtonStyle = state.prefs.sendButtonStyle,
                                    stickerQuickSwitchEnabled = state.prefs.stickerQuickSwitchEnabled,
                                    perChatBackgroundEnabled = state.prefs.perChatBackgroundEnabled,
                                    compactBubbleDensity = state.prefs.compactBubbleDensity,
                                    chat3dEnabled = state.prefs.chat3dEnabled,
                                    chatThemeColorIndex = state.prefs.chatThemeColors[screen.chatId],
                                    activeChatPresence = activeChatPresence,
                                    fontSizeScale = state.prefs.chatFontSizeScale,
                                    sendByEnter = state.prefs.sendByEnter,
                                    streamVideos = state.prefs.streamVideos,
                                    streamingDataSourceFactory = viewModel.streamingDataSourceFactory,
                                    connectionState = state.loginDiagnostics.tdConnectionState,
                                    chatAccess = state.activeChatAccess,
                                    activeForumTopic = activeForumTopic,
                                    onBack = viewModel::closeChat,
                                    onLoadStickersAndGifs = viewModel::loadStickersAndGifs,
                                    onSendMessage = { text, replyId, silent, scheduleSec ->
                                        viewModel.sendTextMessage(
                                            chatId = screen.chatId,
                                            text = text,
                                            replyToMessageId = replyId,
                                            disableNotification = silent,
                                            scheduleEpochSec = scheduleSec
                                        )
                                    },
                                    onSendAttachment = { att, caption, asFile, silent, scheduleSec, replyId, viewOnceTimerSec ->
                                        viewModel.sendQueuedAttachment(
                                            chatId = screen.chatId,
                                            attachment = att,
                                            caption = caption,
                                            sendAsFile = asFile,
                                            silent = silent,
                                            scheduleEpochSec = scheduleSec,
                                            replyToMessageId = replyId,
                                            viewOnceTimerSec = viewOnceTimerSec
                                        )
                                    },
                                    onSendVoiceNote = { voice, replyId, isViewOnce, silent, scheduleSec ->
                                        viewModel.sendVoiceNote(
                                            chatId = screen.chatId,
                                            voice = voice,
                                            replyToMessageId = replyId,
                                            isViewOnce = isViewOnce,
                                            silent = silent,
                                            scheduleEpochSec = scheduleSec
                                        )
                                    },
                                    onSendLocation = { lat, lon, replyId ->
                                        viewModel.sendLocation(screen.chatId, lat, lon, replyId)
                                    },
                                    onSendContact = { contact, replyId ->
                                        viewModel.sendContact(screen.chatId, contact, replyId)
                                    },
                                    onSendSticker = { sticker, replyId ->
                                        viewModel.sendSticker(screen.chatId, sticker, replyId)
                                    },
                                    onSendGif = { gif, replyId ->
                                        viewModel.sendSavedGif(screen.chatId, gif, replyId)
                                    },
                                    onTogglePlayVoice = viewModel::toggleVoicePlayback,
                                    onTogglePreviewAudio = viewModel::toggleVoicePreview,
                                    onStopPreviewAudio = viewModel::stopAudioPlayback,
                                    onCyclePlaybackSpeed = viewModel::cyclePlaybackSpeed,
                                    onOpenViewOnce = { msgId ->
                                        viewModel.openViewOnceContent(screen.chatId, msgId)
                                    },
                                    onFinishViewOnce = { msgId ->
                                        viewModel.markViewOnceViewerClosed(screen.chatId, msgId)
                                    },
                                    onEditMessage = { msgId, newText, isCaption ->
                                        viewModel.editMessage(screen.chatId, msgId, newText, isCaption)
                                    },
                                    onForwardMessages = { toChatId, ids, sendCopy ->
                                        viewModel.forwardMessages(screen.chatId, toChatId, ids, sendCopy)
                                    },
                                    onDeleteMessages = { ids, revoke ->
                                        viewModel.deleteMessages(screen.chatId, ids, revoke)
                                    },
                                    onPinOrUnpinMessage = { msgId, unpin ->
                                        viewModel.pinOrUnpinMessage(screen.chatId, msgId, unpin)
                                    },
                                    onReact = { msgId, emoji, chosen ->
                                        viewModel.toggleMessageReaction(screen.chatId, msgId, emoji, chosen)
                                    },
                                    onGetMessageProperties = { msgId, onLoaded ->
                                        viewModel.getMessageProperties(screen.chatId, msgId, onLoaded)
                                    },
                                    onReportMessages = { optionId, ids, note, onPrompt ->
                                        viewModel.reportMessages(screen.chatId, optionId, ids, note, onPrompt)
                                    },
                                    onDownloadFile = viewModel::downloadFile,
                                    onRetrySend = { msgId ->
                                        viewModel.resendFailedMessage(screen.chatId, msgId)
                                    },
                                    onCancelUpload = { msgId, fileId ->
                                        viewModel.cancelMessageUpload(screen.chatId, msgId, fileId)
                                    },
                                    onSaveMedia = viewModel::saveMediaToDevice,
                                    onSearchInsideChat = { query ->
                                        viewModel.searchInsideChat(screen.chatId, query)
                                    },
                                    onClearChatSearch = viewModel::clearChatSearch,
                                    onOpenChatInfo = { viewModel.openChatInfo(screen.chatId) },
                                    canCall = remember(screen.chatId, state.chats, state.archivedChats) {
                                        viewModel.canCallChat(screen.chatId)
                                    },
                                    onStartVoiceCall = { viewModel.startVoiceCall(screen.chatId) },
                                    onOpenForumTopics = { viewModel.openForumTopicsList(screen.chatId) },
                                    onOpenComments = { postMsgId -> viewModel.openChannelComments(screen.chatId, postMsgId) },
                                    onJoinChat = { viewModel.joinChat(screen.chatId) },
                                    onToggleMute = { mute -> viewModel.toggleChatMutedById(screen.chatId, mute) },
                                    onOpenLinkedChat = { linkedId -> viewModel.openChat(linkedId) },
                                    onSetChatThemeColor = { idx -> viewModel.setChatThemeColor(screen.chatId, idx) },
                                    onSetGlobalWallpaper = viewModel::setChatWallpaper,
                                    onPickCustomWallpaperUri = { uri -> viewModel.setCustomWallpaperFromUri(appContext, uri) },
                                    onPickPerChatWallpaperUri = { uri -> viewModel.setPerChatWallpaperFromUri(appContext, screen.chatId, uri) },
                                    onClearPerChatWallpaper = { viewModel.clearPerChatWallpaper(screen.chatId) },
                                    translationStates = translationStates,
                                    autoTranslateEnabledForChat = state.prefs.autoTranslatePerChat[screen.chatId] ?: state.prefs.autoTranslateForeign,
                                    hasPerChatTranslateOverride = state.prefs.autoTranslatePerChat.containsKey(screen.chatId),
                                    onTranslateMessage = viewModel::translateMessage,
                                    onToggleTranslationVisibility = viewModel::toggleTranslationVisibility,
                                    onAutoTranslateVisible = { msgs -> viewModel.autoTranslateMessages(screen.chatId, msgs) },
                                    onToggleChatAutoTranslate = { enabled -> viewModel.setChatAutoTranslateOverride(screen.chatId, enabled) },
                                    onSummarizeChat = { viewModel.runChatAi(screen.chatId, translate = false) },
                                    onTranslateChat = { viewModel.runChatAi(screen.chatId, translate = true) },
                                    onVotePoll = { msgId, optIdx, opts, multi ->
                                        viewModel.votePoll(screen.chatId, msgId, optIdx, opts, multi)
                                    },
                                    voiceTranscripts = viewModel.voiceTranscripts
                                        .collectAsStateWithLifecycle().value,
                                    onTranscribeVoice = viewModel::transcribeVoice,
                                    onShowMessage = viewModel::showDemoMessage,
                                    onLoadOlder = { viewModel.loadOlderMessages(screen.chatId) },
                                    initialTargetMessageId = screen.targetMessageId,
                                    onLoadMessageContext = { msgId, onReady ->
                                        viewModel.loadMessageContext(screen.chatId, msgId, onReady)
                                    }
                                )

                                is ZixScreen.ChatInfo -> ChatInfoScreen(
                                    info = chatInfo,
                                    members = chatMembers,
                                    inviteLinks = chatInviteLinks,
                                    revokedInviteLinks = chatRevokedLinks,
                                    joinRequests = chatJoinRequests,
                                    eventLog = chatEventLog,
                                    forumTopics = chatForumTopics,
                                    suitableDiscussionChats = suitableDiscussions,
                                    chatStats = chatStats,
                                    contacts = state.contacts,
                                    photoUploadState = photoUploadState,
                                    isLoading = isLoadingChatInfo,
                                    glassEnabled = glassEnabled,
                                    onBack = { viewModel.closeChatInfo(screen.chatId) },
                                    onRefresh = { viewModel.refreshChatInfo(screen.chatId) },
                                    onToggleMute = { mute -> viewModel.toggleChatMutedById(screen.chatId, mute) },
                                    onEditTitleAndDesc = { t, d -> viewModel.updateChatTitleAndDescription(screen.chatId, t, d) },
                                    onUploadCroppedPhoto = { path -> viewModel.updateChatPhotoCropped(screen.chatId, path) },
                                    onClearPhotoUploadError = viewModel::clearEditErrors,
                                    onRemovePhoto = { viewModel.removeChatPhoto(screen.chatId) },
                                    onSaveUsername = { uname ->
                                        val sgId = chatInfo?.supergroupId ?: 0L
                                        if (sgId > 0L) viewModel.updateSupergroupUsername(screen.chatId, sgId, uname)
                                    },
                                    onSavePermissions = { perms -> viewModel.updateChatPermissions(screen.chatId, perms) },
                                    onSetSlowMode = { sec -> viewModel.updateChatSlowMode(screen.chatId, sec) },
                                    onToggleHistoryAvailable = { vis ->
                                        val sgId = chatInfo?.supergroupId ?: 0L
                                        if (sgId > 0L) viewModel.toggleChatHistoryAvailable(screen.chatId, sgId, vis)
                                    },
                                    onSetAutoDeleteTime = { sec -> viewModel.updateChatAutoDeleteTime(screen.chatId, sec) },
                                    onToggleProtectedContent = { prot -> viewModel.toggleChatProtectedContent(screen.chatId, prot) },
                                    onSaveReactions = { mode, emojis -> viewModel.updateChatReactions(screen.chatId, mode, emojis) },
                                    onToggleForum = { forum ->
                                        val sgId = chatInfo?.supergroupId ?: 0L
                                        if (sgId > 0L) viewModel.toggleChatForum(screen.chatId, sgId, forum)
                                    },
                                    onToggleSignMessages = { sign, showSender ->
                                        val sgId = chatInfo?.supergroupId ?: 0L
                                        if (sgId > 0L) viewModel.toggleChannelSignMessages(screen.chatId, sgId, sign, showSender)
                                    },
                                    onToggleJoinSettings = { joinToSend, joinByReq ->
                                        val sgId = chatInfo?.supergroupId ?: 0L
                                        if (sgId > 0L) viewModel.toggleSupergroupJoinSettings(screen.chatId, sgId, joinToSend, joinByReq)
                                    },
                                    onToggleHiddenMembers = { hidden ->
                                        val sgId = chatInfo?.supergroupId ?: 0L
                                        if (sgId > 0L) viewModel.toggleSupergroupHiddenMembers(screen.chatId, sgId, hidden)
                                    },
                                    onLoadSuitableDiscussions = viewModel::loadSuitableDiscussionChats,
                                    onSetDiscussionGroup = { discId -> viewModel.setChannelDiscussionGroup(screen.chatId, discId) },
                                    onUpgradeToSupergroup = { viewModel.upgradeChatToSupergroup(screen.chatId) },
                                    onFilterMembers = { tab, q ->
                                        chatInfo?.let { viewModel.filterChatMembers(it, tab, q) }
                                    },
                                    onAddMember = { uid -> viewModel.addMemberToChat(screen.chatId, uid) },
                                    onOpenPrivateChat = viewModel::openContactChat,
                                    onPromoteAdmin = { uid, rights, tag -> viewModel.promoteOrUpdateAdmin(screen.chatId, uid, rights, tag) },
                                    onSetMemberTag = { uid, tag -> viewModel.setChatMemberTag(screen.chatId, uid, tag) },
                                    onDemoteOrUnban = { uid -> viewModel.demoteOrUnbanMember(screen.chatId, uid) },
                                    onRestrictMember = { uid, perms, until -> viewModel.restrictChatMember(screen.chatId, uid, perms, until) },
                                    onBanMember = { uid -> viewModel.banChatMember(screen.chatId, uid) },
                                    onTransferOwnership = { uid, pwd -> viewModel.transferChatOwnership(screen.chatId, uid, pwd) },
                                    onLoadInviteLinks = { viewModel.loadInviteLinks(screen.chatId) },
                                    onCreateInviteLink = { name, exp, lim, req ->
                                        viewModel.createInviteLink(screen.chatId, name, exp, lim, req)
                                    },
                                    onRevokeInviteLink = { link -> viewModel.revokeInviteLink(screen.chatId, link) },
                                    onLoadJoinRequests = { viewModel.loadJoinRequests(screen.chatId) },
                                    onProcessJoinRequest = { uid, app -> viewModel.processJoinRequest(screen.chatId, uid, app) },
                                    onProcessAllJoinRequests = { app -> viewModel.processAllJoinRequests(screen.chatId, app) },
                                    onLoadEventLog = { q, adm -> viewModel.loadEventLog(screen.chatId, q, adm) },
                                    onLoadStatistics = { isDark -> viewModel.loadChatStatistics(screen.chatId, isDark) },
                                    onLoadTopics = { viewModel.loadForumTopics(screen.chatId) },
                                    onCreateTopic = { name -> viewModel.createForumTopic(screen.chatId, name) },
                                    onToggleTopicClosed = { tid, closed -> viewModel.toggleForumTopicClosed(screen.chatId, tid, closed) },
                                    onDeleteTopic = { tid -> viewModel.deleteForumTopic(screen.chatId, tid) },
                                    onLeaveChat = { viewModel.leaveChat(screen.chatId) },
                                    onDeleteChat = { viewModel.deleteGroupOrChannel(screen.chatId) },
                                    canCall = remember(screen.chatId, chatInfo) {
                                        viewModel.canCallChat(screen.chatId)
                                    },
                                    onStartVoiceCall = { viewModel.startVoiceCall(screen.chatId) },
                                    onShowMessage = viewModel::showDemoMessage
                                )
                            }
                        }
                    }

                    // Show floating liquid-glass nav bar on main tabs & Features (hidden inside ChatDetail, ForumTopics, ChannelComments, ChatInfo, SettingsDetail)
                    AnimatedVisibility(
                        visible = state.currentScreen is ZixScreen.MainTab ||
                            state.currentScreen is ZixScreen.Features,
                        enter = ZixAnim.sheetEnter(state.prefs.animationsEnabled),
                        exit = ZixAnim.sheetExit(state.prefs.animationsEnabled),
                        modifier = Modifier.align(Alignment.BottomCenter)
                    ) {
                      CompositionLocalProvider(LocalZixBackdrop provides navBackdrop) {
                        ZixLiquidBottomBar(
                            activeTab = state.activeNavTab,
                            unreadCount = state.totalUnreadCount,
                            glassEnabled = glassEnabled,
                            floatingEnabled = floatingNav,
                            onSelectTab = viewModel::selectTab
                        )
                      }
                    }
                }
            }

            chatAiState?.let { ai ->
                AlertDialog(
                    onDismissRequest = viewModel::dismissChatAi,
                    title = { Text(ai.title) },
                    text = {
                        Column(
                            modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())
                        ) {
                            Text(
                                text = ai.result ?: ai.progress,
                                fontSize = 14.sp
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "התוכן נשלח לספק AI חינמי חיצוני לצורך הסיכום/התרגום.",
                                fontSize = 11.5.sp
                            )
                        }
                    },
                    confirmButton = {
                        ZixGlassButton(
                            text = if (ai.running) "בטל" else "סגור",
                            onClick = viewModel::dismissChatAi,
                            useBackdrop = false
                        )
                    }
                )
            }

            // Falling snow overlay matching .sn
            SnowOverlay(enabled = snowEnabled && state.prefs.animationsEnabled && !state.prefs.powerSavingMode)

            // QR Info Sheet & Desktop QR Scanner
            if (state.authState is AuthUiState.Ready) {
                QrInfoSheet(
                    visible = state.showQrSheet,
                    profile = state.profile,
                    glassEnabled = glassEnabled,
                    onOpenScanner = viewModel::openQrScanner,
                    onDismiss = viewModel::dismissQrSheet,
                    animationsEnabled = state.prefs.animationsEnabled
                )
                if (showQrScanner) {
                    QrDesktopScannerOverlay(
                        onDismiss = viewModel::closeQrScanner,
                        onConfirmQrLink = viewModel::confirmDesktopQr
                    )
                }
                if (pendingLockedChatId != null && state.prefs.hasPasscode) {
                    AppLockOverlay(
                        biometricEnabled = true,
                        lockoutUntilMs = state.prefs.pinLockoutUntilMs,
                        onVerifyPin = viewModel::verifyLockedChatPin,
                        onBiometricUnlocked = viewModel::unlockLockedChatViaBiometric,
                        title = "הצ’אט נעול",
                        onCancel = viewModel::cancelLockedChatOpen
                    )
                } else if (state.prefs.hasPasscode && !passcodeUnlocked) {
                    AppLockOverlay(
                        biometricEnabled = state.prefs.biometricLockEnabled,
                        lockoutUntilMs = state.prefs.pinLockoutUntilMs,
                        onVerifyPin = viewModel::verifyPasscodeAttempt,
                        onBiometricUnlocked = viewModel::unlockViaBiometric
                    )
                } else if (isMandatoryUpdateBlocked && latestUpdate != null) {
                    MandatoryUpdateOverlay(
                        update = latestUpdate,
                        downloadState = updateDownloadState,
                        onStartDownload = { viewModel.downloadAndInstallUpdate(latestUpdate) },
                        onCancelDownload = viewModel::cancelUpdateDownload,
                        onRetryPendingInstall = viewModel::retryPendingApkInstall,
                        onOpenUnknownSourcesSettings = { viewModel.openUnknownSourcesSettings(appContext) },
                        onOpenExternalLink = openExternalUrl
                    )
                } else if (!isMandatoryUpdateBlocked && isOptionalUpdatePromptVisible && latestUpdate != null) {
                    OptionalUpdateDialog(
                        update = latestUpdate,
                        downloadState = updateDownloadState,
                        onUpdateNow = { viewModel.downloadAndInstallUpdate(latestUpdate) },
                        onLater = { viewModel.dismissOptionalUpdate(latestUpdate.versionCode) },
                        onCancelDownload = viewModel::cancelUpdateDownload,
                        onRetryPendingInstall = viewModel::retryPendingApkInstall,
                        onOpenUnknownSourcesSettings = { viewModel.openUnknownSourcesSettings(appContext) },
                        onOpenExternalLink = openExternalUrl
                    )
                } else if (firstLaunchIntroAnnouncement != null) {
                    val actionUrl = firstLaunchIntroAnnouncement.buttonLink.ifBlank { firstLaunchIntroAnnouncement.link }
                    AnnouncementPopupPreviewDialog(
                        title = firstLaunchIntroAnnouncement.title,
                        text = firstLaunchIntroAnnouncement.text,
                        imageUrl = firstLaunchIntroAnnouncement.imageUrl,
                        buttonLabel = firstLaunchIntroAnnouncement.buttonLabel.ifBlank {
                            if (actionUrl.isNotBlank()) "פתח" else ""
                        },
                        onDismiss = {
                            viewModel.markFirstLaunchIntroShown()
                            viewModel.markAnnouncementDismissed(firstLaunchIntroAnnouncement.id)
                        },
                        onButtonClick = if (actionUrl.isNotBlank()) {
                            {
                                openExternalUrl(actionUrl)
                                viewModel.markFirstLaunchIntroShown()
                                viewModel.markAnnouncementDismissed(firstLaunchIntroAnnouncement.id)
                            }
                        } else null
                    )
                } else if (startupPopupAnnouncement != null) {
                    val actionUrl = startupPopupAnnouncement.buttonLink.ifBlank { startupPopupAnnouncement.link }
                    AnnouncementPopupPreviewDialog(
                        title = startupPopupAnnouncement.title,
                        text = startupPopupAnnouncement.text,
                        imageUrl = startupPopupAnnouncement.imageUrl,
                        buttonLabel = startupPopupAnnouncement.buttonLabel.ifBlank {
                            if (actionUrl.isNotBlank()) "פתח" else ""
                        },
                        onDismiss = { viewModel.markAnnouncementDismissed(startupPopupAnnouncement.id) },
                        onButtonClick = if (actionUrl.isNotBlank()) {
                            {
                                openExternalUrl(actionUrl)
                                viewModel.markAnnouncementDismissed(startupPopupAnnouncement.id)
                            }
                        } else null
                    )
                } else if (nextPendingAlert != null) {
                    ZixGlassDialog(
                        title = nextPendingAlert.title,
                        confirmText = "הבנתי",
                        onConfirm = {},
                        onDismiss = { viewModel.markAlertDismissed(nextPendingAlert.id) },
                        text = nextPendingAlert.body
                    )
                }
            }

            // Mandatory update also before Telegram login: a user stuck
            // at the login/Google/silver gate must still be able to
            // install the fix instead of being locked out by the gate
            // the update was published to repair. (When logged in, the
            // overlay chain above already shows it, after the PIN lock.)
            if (state.authState !is AuthUiState.Ready &&
                isMandatoryUpdateBlocked && latestUpdate != null
            ) {
                MandatoryUpdateOverlay(
                    update = latestUpdate,
                    downloadState = updateDownloadState,
                    onStartDownload = { viewModel.downloadAndInstallUpdate(latestUpdate) },
                    onCancelDownload = viewModel::cancelUpdateDownload,
                    onRetryPendingInstall = viewModel::retryPendingApkInstall,
                    onOpenUnknownSourcesSettings = { viewModel.openUnknownSourcesSettings(appContext) },
                    onOpenExternalLink = openExternalUrl
                )
            }

            // Snackbar notifications
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 94.dp, start = 16.dp, end = 16.dp)
            ) { data ->
                Snackbar(
                    action = data.visuals.actionLabel?.let { label ->
                        val actionContent: @Composable () -> Unit = {
                            ZixGlassButton(
                                text = label,
                                onClick = { data.performAction() },
                                style = ZixGlassButtonStyle.Regular,
                                useBackdrop = false
                            )
                        }
                        actionContent
                    },
                    dismissAction = if (data.visuals.withDismissAction) {
                        val dismissContent: @Composable () -> Unit = {
                            ZixGlassIconButton(
                                icon = Icons.Rounded.Close,
                                contentDescription = "סגור",
                                onClick = { data.dismiss() },
                                tint = c.mut,
                                useBackdrop = false
                            )
                        }
                        dismissContent
                    } else {
                        null
                    },
                    containerColor = c.card,
                    contentColor = c.ink,
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text(data.visuals.message)
                }
            }

            if (showV4SizeNotice) {
                ZixGlassDialog(
                    title = "גרסה 4.0 — שיחות קול אמיתיות",
                    confirmText = "הבנתי",
                    onConfirm = {},
                    onDismiss = dismissV4SizeNotice,
                    text = "שמת לב שהאפליקציה שוקלת יותר מבעבר? " +
                        "זה בגלל שבגרסה 4.0 נוסף לתוכה מנוע שיחות הקול האמיתי של טלגרם, " +
                        "כדי שתוכל לדבר בשיחות קול מתוך 2ixgram בדיוק כמו בטלגרם הרגיל.\n\n" +
                        "המנוע הזה גדול, ולכן הקובץ כבד יותר. עבדנו להקטין אותו ככל האפשר, " +
                        "והשיחות עצמן לא תופסות מקום נוסף בטלפון."
                )
            }

            if (showLogoutConfirm) {
                ZixGlassDialog(
                    title = "התנתקות",
                    confirmText = "התנתק",
                    onConfirm = { viewModel.logOut() },
                    onDismiss = { showLogoutConfirm = false },
                    text = "האם להתנתק מהחשבון במכשיר זה?",
                    dismissText = "ביטול",
                    destructive = true
                )
            }

            if (showGlassLab) {
                GlassLabScreen(
                    settings = LocalZixGlassSettings.current,
                    onIntensityChange = viewModel::setGlassIntensity,
                    onRefractionChange = viewModel::setGlassRefraction,
                    onBlurChange = viewModel::setGlassBlur,
                    onRimChange = viewModel::setGlassRim,
                    onClearChange = viewModel::setGlassClear,
                    onPerformanceChange = viewModel::setGlassPerformance,
                    onBack = { showGlassLab = false },
                    activeTab = state.activeNavTab,
                    unreadCount = state.totalUnreadCount,
                    onSelectTab = viewModel::selectTab
                )
            }

            // Call screen is the top layer: an incoming call must cover
            // whatever screen is open.
            callState?.let { call ->
                CallScreen(
                    state = call,
                    onAccept = viewModel::acceptCurrentCall,
                    onDiscard = viewModel::discardCurrentCall,
                    onDismiss = viewModel::dismissEndedCall,
                    onSetMuted = viewModel::setCallMuted,
                    onSetSpeaker = viewModel::setCallSpeaker
                )
            }
        }
      }
    }
}


/**
 * Whether navigating [from] -> [to] is a forward push (new page slides
 * in over the old one) rather than a back pop. Bottom-tab switches are
 * handled separately before this is consulted.
 */
private fun zixIsPush(from: ZixScreen, to: ZixScreen): Boolean = when {
    from is ZixScreen.MainTab -> true
    to is ZixScreen.MainTab -> false
    from is ZixScreen.ChatDetail &&
        (to is ZixScreen.ChatInfo || to is ZixScreen.ChannelComments) -> true
    (from is ZixScreen.ChatInfo || from is ZixScreen.ChannelComments) &&
        to is ZixScreen.ChatDetail -> false
    from is ZixScreen.ForumTopics && to is ZixScreen.ChatDetail -> true
    from is ZixScreen.ChatDetail && to is ZixScreen.ForumTopics -> false
    from is ZixScreen.ChatInfo && to is ZixScreen.ForumTopics -> false
    from is ZixScreen.ForumTopics && to is ZixScreen.ChatInfo -> true
    from is ZixScreen.SettingsDetail && to is ZixScreen.SettingsDetail ->
        to.section == SettingsSection.ZIX_DESIGN
    else -> true
}
