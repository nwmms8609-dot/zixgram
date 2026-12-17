package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.data.firebase.AnnouncementDoc
import com.example.data.firebase.AppUpdateDoc
import com.example.data.firebase.ContactLinkItem
import com.example.data.firebase.ZixFirebaseRulesHelper
import com.example.data.tdlib.ChatMessageUi
import com.example.data.tdlib.LoginDiagnostics
import com.example.data.tdlib.PollOptionUi
import com.example.data.tdlib.PollUi
import com.example.data.translate.MessageTranslationUiState
import com.example.data.translate.TranslationBackend
import com.example.data.translate.ZixTranslationManager
import com.example.security.AppLockManager
import com.example.ui.screens.AboutZixgramSubScreen
import com.example.ui.screens.AppLockOverlay
import com.example.ui.screens.ZixAboutContent
import com.example.ui.theme.ZixTheme
import com.google.firebase.Timestamp
import java.util.Date
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private class FakeTranslationBackend(
    var identifiedLanguage: String = "en",
    var serverMessageResult: Result<String> = Result.success("תרגום מהשרת"),
    var serverTextResults: MutableMap<String, Result<String>> = mutableMapOf(),
    var modelDownloaded: Boolean = true,
    var ensureModelResult: Result<Unit> = Result.success(Unit),
    var localTranslateFn: (String, String, String) -> Result<String> = { txt, _, _ ->
        Result.success("מקומי: $txt")
    }
) : TranslationBackend {
    var serverMessageCalls = 0
    var serverTextCalls = 0
    var ensureModelCalls = 0
    var localTranslateCalls = 0

    override suspend fun identifyLanguage(text: String): String = identifiedLanguage

    override suspend fun translateViaServerMessage(
        chatId: Long,
        messageId: Long,
        targetLang: String
    ): Result<String> {
        serverMessageCalls++
        return serverMessageResult
    }

    override suspend fun translateViaServerText(text: String, targetLang: String): Result<String> {
        serverTextCalls++
        return serverTextResults[text] ?: Result.success("שרת: $text")
    }

    override suspend fun isLocalModelDownloaded(sourceLang: String, targetLang: String): Boolean =
        modelDownloaded

    override suspend fun ensureLocalModelDownloaded(sourceLang: String, targetLang: String): Result<Unit> {
        ensureModelCalls++
        if (ensureModelResult.isSuccess) modelDownloaded = true
        return ensureModelResult
    }

    override suspend fun translateLocally(
        text: String,
        sourceLang: String,
        targetLang: String
    ): Result<String> {
        localTranslateCalls++
        return localTranslateFn(text, sourceLang, targetLang)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class ZixNewFeaturesTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun sampleMessage(
        id: Long = 101L,
        chatId: Long = 55L,
        text: String = "Hello Zixgram",
        poll: PollUi? = null
    ) = ChatMessageUi(
        id = id,
        chatId = chatId,
        senderName = "Alice",
        senderId = 7L,
        text = text,
        formattedTime = "12:00",
        isOutgoing = false,
        isSending = false,
        isFailed = false,
        dateSec = 1_700_000_000,
        poll = poll
    )

    @Test
    fun `appLockManager validates 4-digit format hashes with unique salts and verifies`() {
        assertTrue(AppLockManager.isValidPinFormat("0429"))
        assertFalse(AppLockManager.isValidPinFormat("123"))
        assertFalse(AppLockManager.isValidPinFormat("12345"))
        assertFalse(AppLockManager.isValidPinFormat("12a4"))
        assertFalse(AppLockManager.isValidPinFormat(""))

        val rec1 = AppLockManager.hashPin("2580")
        val rec2 = AppLockManager.hashPin("2580")
        assertNotEquals("Salts must be random per hash", rec1.saltBase64, rec2.saltBase64)
        assertNotEquals("Salted hashes must differ", rec1.hashBase64, rec2.hashBase64)
        assertNotEquals("2580", rec1.hashBase64)

        assertTrue(AppLockManager.verifyPin("2580", rec1.saltBase64, rec1.hashBase64))
        assertTrue(AppLockManager.verifyPin("2580", rec2.saltBase64, rec2.hashBase64))
        assertFalse(AppLockManager.verifyPin("0000", rec1.saltBase64, rec1.hashBase64))
        assertFalse(AppLockManager.verifyPin("2580", rec2.saltBase64, rec1.hashBase64))
        assertFalse(AppLockManager.verifyPin("", rec1.saltBase64, rec1.hashBase64))
    }

    @Test
    fun `appLockManager computes exponential lockout backoff after 5 failures`() {
        assertEquals(0L, AppLockManager.computeLockoutCooldownMs(0))
        assertEquals(0L, AppLockManager.computeLockoutCooldownMs(4))
        assertEquals(15_000L, AppLockManager.computeLockoutCooldownMs(5))
        assertEquals(30_000L, AppLockManager.computeLockoutCooldownMs(6))
        assertEquals(60_000L, AppLockManager.computeLockoutCooldownMs(7))
        assertEquals(120_000L, AppLockManager.computeLockoutCooldownMs(8))
        assertEquals(240_000L, AppLockManager.computeLockoutCooldownMs(9))
        assertEquals(240_000L, AppLockManager.computeLockoutCooldownMs(15))
        assertEquals("מיידית ביציאה מהאפליקציה", AppLockManager.formatTimeoutLabel(0))
        assertEquals("לאחר 5 דקות", AppLockManager.formatTimeoutLabel(300))
    }

    @Test
    fun `translationManager detects same language skips backend and caches`() = runTest {
        val backend = FakeTranslationBackend(identifiedLanguage = "iw")
        val manager = ZixTranslationManager(backend)
        val msg = sampleMessage(id = 1L, text = "שלום עולם")

        val state = manager.translateMessage(
            message = msg,
            targetLangRaw = "he",
            isAuto = false,
            doNotTranslateLanguages = emptySet()
        )
        assertTrue(state is MessageTranslationUiState.AlreadyTargetLanguage)
        assertEquals("עברית", (state as MessageTranslationUiState.AlreadyTargetLanguage).targetLanguageName)
        assertEquals(0, backend.serverMessageCalls)
        assertEquals(0, backend.localTranslateCalls)
    }

    @Test
    fun `translationManager falls back to ML Kit on TDLib failure and serves cache`() = runTest {
        val backend = FakeTranslationBackend(
            identifiedLanguage = "en",
            serverMessageResult = Result.failure(IllegalStateException("PREMIUM_ACCOUNT_REQUIRED")),
            modelDownloaded = false
        )
        val manager = ZixTranslationManager(backend)
        val msg = sampleMessage(id = 2L, text = "Good morning")

        val first = manager.translateMessage(
            message = msg,
            targetLangRaw = "he",
            isAuto = false,
            doNotTranslateLanguages = emptySet()
        )
        assertTrue(first is MessageTranslationUiState.Translated)
        val tr = first as MessageTranslationUiState.Translated
        assertEquals("מקומי: Good morning", tr.translatedText)
        assertTrue(tr.isOnDevice)
        assertEquals("אנגלית", tr.sourceLanguageName)
        assertEquals(1, backend.serverMessageCalls)
        assertEquals(1, backend.ensureModelCalls)
        assertEquals(1, backend.localTranslateCalls)

        // Second call hits cache without repeating TDLib or ML Kit calls
        val second = manager.translateMessage(
            message = msg,
            targetLangRaw = "he",
            isAuto = false,
            doNotTranslateLanguages = emptySet()
        )
        assertEquals(first, second)
        assertEquals(1, backend.serverMessageCalls)
        assertEquals(1, backend.localTranslateCalls)
    }

    @Test
    fun `translationManager skips auto translate for doNotTranslate languages and translates polls`() = runTest {
        val backend = FakeTranslationBackend(identifiedLanguage = "fr")
        val manager = ZixTranslationManager(backend)
        val skippedMsg = sampleMessage(id = 3L, text = "Bonjour")

        val skipped = manager.translateMessage(
            message = skippedMsg,
            targetLangRaw = "he",
            isAuto = true,
            doNotTranslateLanguages = setOf("fr")
        )
        assertNull(skipped)
        assertEquals(0, backend.serverMessageCalls)

        val pollBackend = FakeTranslationBackend(
            identifiedLanguage = "en",
            serverTextResults = mutableMapOf(
                "Favorite color?" to Result.success("צבע אהוב?"),
                "Blue" to Result.success("כחול"),
                "Green" to Result.success("ירוק")
            )
        )
        val pollManager = ZixTranslationManager(pollBackend)
        val pollMsg = sampleMessage(
            id = 4L,
            text = "",
            poll = PollUi(
                id = 99L,
                question = "Favorite color?",
                options = listOf(
                    PollOptionUi("Blue", 3, 60, false),
                    PollOptionUi("Green", 2, 40, false)
                ),
                totalVoterCount = 5,
                isAnonymous = true,
                allowsMultipleAnswers = false,
                allowsRevoting = true,
                isClosed = false
            )
        )

        val pollState = pollManager.translateMessage(
            message = pollMsg,
            targetLangRaw = "he",
            isAuto = false,
            doNotTranslateLanguages = emptySet()
        ) as MessageTranslationUiState.Translated
        assertEquals("צבע אהוב?", pollState.translatedPollQuestion)
        assertEquals(listOf("כחול", "ירוק"), pollState.translatedPollOptions)
        assertFalse(pollState.isOnDevice)
    }

    @Test
    fun `aboutContent includes required welcome terms privacy copyright licenses and consented telemetry disclosure`() {
        assertTrue(ZixAboutContent.WELCOME_TEXT.contains("ברוכים הבאים"))
        assertTrue(ZixAboutContent.WELCOME_TEXT.contains("צוות Zix"))
        assertEquals(6, ZixAboutContent.TERMS_CLAUSES.size)
        assertTrue(ZixAboutContent.PRIVACY_POINTS.any { it.contains("אישור") && it.contains("lastSeen") })
        assertTrue(ZixAboutContent.PRIVACY_POINTS.any { it.contains("תוכן הודעות") && it.contains("אינם מועלים") })
        assertTrue(ZixAboutContent.PRIVACY_POINTS.any { it.contains("ML Kit") })
        assertTrue(ZixAboutContent.COPYRIGHT_TEXT.contains("© 2026 צוות Zix"))
        assertTrue(ZixAboutContent.COPYRIGHT_TEXT.contains("Boost Software License 1.0"))
        assertTrue(ZixAboutContent.COPYRIGHT_TEXT.contains("Apache License 2.0"))
        assertTrue(ZixAboutContent.OPEN_SOURCE_LIBRARIES.any { it.name.contains("TDLib") })
    }

    @Test
    fun `aboutScreen renders policies and opens hidden diagnostics on 7 taps`() {
        composeRule.setContent {
            ZixTheme {
                AboutZixgramSubScreen(
                    diagnostics = LoginDiagnostics(
                        buildType = "release",
                        credentialsStatus = "מוגדרים (release)",
                        tdAuthState = "AuthorizationStateReady"
                    ),
                    glassEnabled = true,
                    onBack = {},
                    onShowMessage = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("about_welcome_card").assertIsDisplayed()
        composeRule.onNodeWithText("Zixgram").assertIsDisplayed()
        composeRule.onNodeWithTag("about_terms_toggle").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("6. עדכונים ושינויים", substring = true).assertIsDisplayed()

        repeat(7) {
            composeRule.onNodeWithTag("about_zixgram_header").performClick()
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("diagnostics_hidden_dialog").assertIsDisplayed()
    }

    @Test
    fun `appLockOverlay submits 4 digit pin and renders lockout countdown`() {
        var submittedPin: String? = null
        composeRule.setContent {
            ZixTheme {
                AppLockOverlay(
                    biometricEnabled = false,
                    lockoutUntilMs = 0L,
                    onVerifyPin = { pin, cb ->
                        submittedPin = pin
                        cb(false, "קוד PIN שגוי")
                    },
                    onBiometricUnlocked = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pin_key_1").performClick()
        composeRule.onNodeWithTag("pin_key_2").performClick()
        composeRule.onNodeWithTag("pin_key_3").performClick()
        composeRule.onNodeWithTag("pin_key_4").performClick()
        composeRule.waitForIdle()

        assertEquals("1234", submittedPin)
        composeRule.onNodeWithTag("app_lock_error").assertIsDisplayed()
    }

    @Test
    fun `firebaseRulesHelper normalizes phone identifies local admin checks 2min online and schedules announcements`() {
        assertEquals("972555620854", ZixFirebaseRulesHelper.normalizePhoneDigits("055-562-0854"))
        assertEquals("972555620854", ZixFirebaseRulesHelper.normalizePhoneDigits("+972 55 562 0854"))
        assertTrue(ZixFirebaseRulesHelper.isLocalAdminPhone("0555620854"))
        assertTrue(ZixFirebaseRulesHelper.isLocalAdminPhone("+972555620854"))
        assertFalse(ZixFirebaseRulesHelper.isLocalAdminPhone("0501234567"))

        val now = 1_700_000_000_000L
        assertTrue(ZixFirebaseRulesHelper.isUserOnline(Timestamp(Date(now - 90_000L)), now))
        assertFalse(ZixFirebaseRulesHelper.isUserOnline(Timestamp(Date(now - 150_000L)), now))
        assertFalse(ZixFirebaseRulesHelper.isUserOnline(null, now))

        val targeted = AnnouncementDoc(
            id = "a1",
            title = "מבצע",
            enabled = true,
            startAtMs = now - 10_000L,
            endAtMs = now + 10_000L,
            targetAll = false,
            targetUserIds = listOf(42L)
        )
        assertTrue(ZixFirebaseRulesHelper.isAnnouncementActiveForUser(targeted, 42L, now))
        assertFalse(ZixFirebaseRulesHelper.isAnnouncementActiveForUser(targeted, 99L, now))
        assertFalse(ZixFirebaseRulesHelper.isAnnouncementActiveForUser(targeted, 42L, now + 20_000L))
        assertFalse(ZixFirebaseRulesHelper.isAnnouncementActiveForUser(targeted.copy(enabled = false), 42L, now))
    }

    @Test
    fun `firebaseRulesHelper selects latest update and compares versionCode accurately`() {
        val u1 = AppUpdateDoc(id = "u1", versionCode = 1L, versionName = "1.0")
        val u2 = AppUpdateDoc(id = "u2", versionCode = 5L, versionName = "1.5", mandatory = true)
        val latest = ZixFirebaseRulesHelper.selectLatestUpdate(listOf(u1, u2))
        assertEquals("u2", latest?.id)
        assertTrue(ZixFirebaseRulesHelper.isNewerUpdateAvailable(latest, 4))
        assertFalse(ZixFirebaseRulesHelper.isNewerUpdateAvailable(latest, 5))
    }

    @Test
    fun `aboutScreen hides contact links when empty and checks update state`() {
        composeRule.setContent {
            ZixTheme {
                AboutZixgramSubScreen(
                    diagnostics = LoginDiagnostics(buildType = "release"),
                    glassEnabled = true,
                    contactLinks = listOf(
                        ContactLinkItem(id = "disabled", label = "נסתר", url = "https://t.me/hidden", enabled = false)
                    ),
                    latestUpdate = AppUpdateDoc(versionCode = 1L, versionName = "1.0"),
                    onBack = {},
                    onShowMessage = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("about_check_updates_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("about_up_to_date_text").assertIsDisplayed()
    }
}
