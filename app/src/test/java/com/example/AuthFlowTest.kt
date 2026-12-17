package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.tdlib.AuthUiState
import com.example.data.tdlib.LoginDiagnostics
import com.example.data.tdlib.TdClientGateway
import com.example.data.tdlib.TdLibRepository
import com.example.data.tdlib.TdMessageFormatter
import com.example.ui.screens.LoginScreen
import com.example.ui.theme.ZixTheme
import org.drinkless.tdlib.TdApi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

private class FakeTdClientGateway : TdClientGateway {
    var createCount = 0
    var activeClient = false
    var onUpdate: ((TdApi.Object?) -> Unit)? = null
    val sentFunctions = mutableListOf<TdApi.Function<*>>()
    private val pendingCallbacks = mutableListOf<Pair<TdApi.Function<*>, (TdApi.Object?) -> Unit>>()

    override fun createClient(
        onUpdate: (TdApi.Object?) -> Unit,
        onUpdateException: (Throwable) -> Unit,
        onDefaultException: (Throwable) -> Unit
    ) {
        createCount++
        activeClient = true
        this.onUpdate = onUpdate
    }

    override fun <R : TdApi.Object> send(function: TdApi.Function<R>, onResult: (TdApi.Object?) -> Unit) {
        sentFunctions.add(function)
        pendingCallbacks.add(function to onResult)
    }

    override fun hasClient(): Boolean = activeClient

    fun emitAuthState(state: TdApi.AuthorizationState) {
        onUpdate?.invoke(TdApi.UpdateAuthorizationState(state))
    }

    fun respondLatest(obj: TdApi.Object) {
        val last = pendingCallbacks.removeAt(pendingCallbacks.lastIndex)
        last.second.invoke(obj)
    }

    inline fun <reified T : TdApi.Function<*>> respondLastOf(obj: TdApi.Object): T {
        val idx = pendingCallbacks.indexOfLast { it.first is T }
        assertTrue("Expected pending call of type ${T::class.java.simpleName}", idx >= 0)
        val entry = pendingCallbacks.removeAt(idx)
        entry.second.invoke(obj)
        return entry.first as T
    }

    inline fun <reified T : TdApi.Function<*>> countSent(): Int = sentFunctions.count { it is T }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class AuthFlowTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun newRepo(
        gateway: FakeTdClientGateway,
        credentials: () -> Pair<Int, String> = { 234567 to "0123456789abcdef0123456789abcdef" }
    ): TdLibRepository {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        return TdLibRepository.createForTesting(ctx, gateway, credentials)
    }

    private fun bootstrapToWaitPhoneNumber(gateway: FakeTdClientGateway): TdApi.SetTdlibParameters {
        gateway.emitAuthState(TdApi.AuthorizationStateWaitTdlibParameters())
        val params = gateway.respondLastOf<TdApi.SetTdlibParameters>(TdApi.Ok())
        gateway.emitAuthState(TdApi.AuthorizationStateWaitPhoneNumber())
        return params
    }

    @Test
    fun `startup defaults to Phone and never auto requests QR`() {
        val gw = FakeTdClientGateway()
        val repo = newRepo(gw)
        val params = bootstrapToWaitPhoneNumber(gw)

        val expectedDbDir = File(ApplicationProvider.getApplicationContext<Context>().filesDir, "tdlib").absolutePath
        assertEquals(expectedDbDir, params.databaseDirectory)
        assertEquals(234567, params.apiId)
        assertEquals("0123456789abcdef0123456789abcdef", params.apiHash)

        assertEquals(0, gw.countSent<TdApi.RequestQrCodeAuthentication>())
        val state = repo.authState.value
        assertTrue("Expected WaitMethodChoice but was $state", state is AuthUiState.WaitMethodChoice)
        assertFalse((state as AuthUiState.WaitMethodChoice).isLoading)
    }

    @Test
    fun `phone normalization enforces digits only and leading 0 becomes 972`() {
        val gw = FakeTdClientGateway()
        val repo = newRepo(gw)
        bootstrapToWaitPhoneNumber(gw)

        assertEquals("972501234567", repo.normalizeInternationalPhone("050-123-4567"))
        assertEquals("972501234567", repo.normalizeInternationalPhone("+972 50 123 4567"))
        assertEquals("972501234567", repo.normalizeInternationalPhone("00972501234567"))
        assertEquals("972501234567", repo.normalizeInternationalPhone("+9720501234567"))
        assertEquals("14155550199", repo.normalizeInternationalPhone("+1 (415) 555-0199"))
        assertNull(repo.normalizeInternationalPhone("123"))
        assertNull(repo.normalizeInternationalPhone(""))

        repo.submitPhoneNumber("123")
        assertEquals(0, gw.countSent<TdApi.SetAuthenticationPhoneNumber>())
        val errState = repo.authState.value as AuthUiState.WaitMethodChoice
        assertNotNull(errState.errorMessage)
        assertEquals("TDLib 400: PHONE_NUMBER_INVALID", errState.errorRaw)
    }

    @Test
    fun `full flow phone code 2FA ready logout login again`() {
        val gw = FakeTdClientGateway()
        val repo = newRepo(gw)
        bootstrapToWaitPhoneNumber(gw)

        // 1. Submit Israeli local phone number -> normalized to digits-only 972...
        repo.submitPhoneNumber("050-123-4567")
        val phoneCall = gw.respondLastOf<TdApi.SetAuthenticationPhoneNumber>(TdApi.Ok())
        assertEquals("972501234567", phoneCall.phoneNumber)

        // 2. WaitCode (TelegramMessage -> Resend -> SMS)
        gw.emitAuthState(
            TdApi.AuthorizationStateWaitCode(
                TdApi.AuthenticationCodeInfo(
                    "+972501234567",
                    TdApi.AuthenticationCodeTypeTelegramMessage(5),
                    TdApi.AuthenticationCodeTypeSms(5),
                    60
                )
            )
        )
        val waitCode1 = repo.authState.value as AuthUiState.WaitCode
        assertTrue(waitCode1.deliveryHint.contains("טלגרם"))
        assertEquals(5, waitCode1.codeLength)
        assertEquals(60, waitCode1.timeoutSec)
        assertEquals("שלח קוד ב-SMS", waitCode1.nextTypeLabel)

        repo.resendAuthCode()
        gw.respondLastOf<TdApi.ResendAuthenticationCode>(TdApi.Ok())
        gw.emitAuthState(
            TdApi.AuthorizationStateWaitCode(
                TdApi.AuthenticationCodeInfo(
                    "+972501234567",
                    TdApi.AuthenticationCodeTypeSms(5),
                    TdApi.AuthenticationCodeTypeCall(5),
                    30
                )
            )
        )
        val waitCode2 = repo.authState.value as AuthUiState.WaitCode
        assertTrue(waitCode2.deliveryHint.contains("SMS"))
        assertEquals("קבל קוד בשיחה קולית", waitCode2.nextTypeLabel)

        // 3. Verify code -> 2FA WaitPassword
        repo.submitAuthCode("12345")
        val codeCall = gw.respondLastOf<TdApi.CheckAuthenticationCode>(TdApi.Ok())
        assertEquals("12345", codeCall.code)

        gw.emitAuthState(TdApi.AuthorizationStateWaitPassword("my-hint", true, false, "m***@gmail.com"))
        val waitPwd = repo.authState.value as AuthUiState.WaitPassword
        assertEquals("my-hint", waitPwd.passwordHint)
        assertEquals("m***@gmail.com", waitPwd.recoveryEmailPattern)

        // 4. Verify 2FA password -> Ready
        repo.submitPassword("super-secret")
        val pwdCall = gw.respondLastOf<TdApi.CheckAuthenticationPassword>(TdApi.Ok())
        assertEquals("super-secret", pwdCall.password)
        gw.emitAuthState(TdApi.AuthorizationStateReady())
        assertTrue(repo.authState.value is AuthUiState.Ready)

        // 5. Log out -> Closed -> Re-create client -> Login again -> Ready
        repo.logOut()
        assertTrue(repo.authState.value is AuthUiState.LoggingOut)
        gw.respondLastOf<TdApi.LogOut>(TdApi.Ok())
        gw.emitAuthState(TdApi.AuthorizationStateLoggingOut())
        gw.emitAuthState(TdApi.AuthorizationStateClosing())
        val initialCreateCount = gw.createCount
        gw.emitAuthState(TdApi.AuthorizationStateClosed())

        assertEquals(initialCreateCount + 1, gw.createCount)
        bootstrapToWaitPhoneNumber(gw)
        assertTrue(repo.authState.value is AuthUiState.WaitMethodChoice)

        repo.submitPhoneNumber("+972549998877")
        val secondPhoneCall = gw.respondLastOf<TdApi.SetAuthenticationPhoneNumber>(TdApi.Ok())
        assertEquals("972549998877", secondPhoneCall.phoneNumber)
        gw.emitAuthState(TdApi.AuthorizationStateReady())
        assertTrue(repo.authState.value is AuthUiState.Ready)
    }

    @Test
    fun `qr then phone closes tdlib client recreates with same db dir and waits for WaitPhoneNumber`() {
        val gw = FakeTdClientGateway()
        val repo = newRepo(gw)
        val firstParams = bootstrapToWaitPhoneNumber(gw)

        // User opens QR tab
        repo.requestQrLogin()
        assertEquals(1, gw.countSent<TdApi.RequestQrCodeAuthentication>())
        gw.respondLastOf<TdApi.RequestQrCodeAuthentication>(TdApi.Ok())
        gw.emitAuthState(TdApi.AuthorizationStateWaitOtherDeviceConfirmation("tg://login?token=abc"))
        assertTrue(repo.authState.value is AuthUiState.WaitQrConfirmation)

        // Switch back to Phone while in WaitOtherDeviceConfirmation -> loading state + Close()
        repo.switchToPhoneChoice()
        val resettingState = repo.authState.value as AuthUiState.WaitMethodChoice
        assertTrue(resettingState.isLoading)
        assertFalse(resettingState.statusMessage.isNullOrBlank())
        assertEquals(1, gw.countSent<TdApi.Close>())
        gw.respondLastOf<TdApi.Close>(TdApi.Ok())

        // TDLib emits Closing -> Closed -> new client is created
        val prevCreateCount = gw.createCount
        gw.emitAuthState(TdApi.AuthorizationStateClosing())
        gw.emitAuthState(TdApi.AuthorizationStateClosed())
        assertEquals(prevCreateCount + 1, gw.createCount)

        // New client initializes with same databaseDirectory and enters WaitPhoneNumber
        val secondParams = bootstrapToWaitPhoneNumber(gw)
        assertEquals(firstParams.databaseDirectory, secondParams.databaseDirectory)
        val readyForPhone = repo.authState.value as AuthUiState.WaitMethodChoice
        assertFalse(readyForPhone.isLoading)

        // Submitting phone number now succeeds
        repo.submitPhoneNumber("0527654321")
        val phoneReq = gw.respondLastOf<TdApi.SetAuthenticationPhoneNumber>(TdApi.Ok())
        assertEquals("972527654321", phoneReq.phoneNumber)
    }

    @Test
    fun `submitting phone directly during WaitOtherDeviceConfirmation resets client then sends queued number`() {
        val gw = FakeTdClientGateway()
        val repo = newRepo(gw)
        bootstrapToWaitPhoneNumber(gw)

        repo.requestQrLogin()
        gw.respondLastOf<TdApi.RequestQrCodeAuthentication>(TdApi.Ok())
        gw.emitAuthState(TdApi.AuthorizationStateWaitOtherDeviceConfirmation("tg://login?token=xyz"))

        // Directly tap submitPhoneNumber while TDLib is still in WaitOtherDeviceConfirmation
        repo.submitPhoneNumber("0529876543")
        val loadingState = repo.authState.value as AuthUiState.WaitMethodChoice
        assertTrue(loadingState.isLoading)
        assertEquals(1, gw.countSent<TdApi.Close>())
        gw.respondLastOf<TdApi.Close>(TdApi.Ok())
        gw.emitAuthState(TdApi.AuthorizationStateClosed())

        // WaitTdlibParameters -> WaitPhoneNumber automatically dispatches the queued phone number!
        bootstrapToWaitPhoneNumber(gw)
        assertEquals(1, gw.countSent<TdApi.SetAuthenticationPhoneNumber>())
        val sent = gw.respondLastOf<TdApi.SetAuthenticationPhoneNumber>(TdApi.Ok())
        assertEquals("972529876543", sent.phoneNumber)
    }

    @Test
    fun `phone then qr sends RequestQrCodeAuthentication only when user opens QR`() {
        val gw = FakeTdClientGateway()
        val repo = newRepo(gw)
        bootstrapToWaitPhoneNumber(gw)

        assertEquals(0, gw.countSent<TdApi.RequestQrCodeAuthentication>())
        repo.requestQrLogin()
        assertEquals(1, gw.countSent<TdApi.RequestQrCodeAuthentication>())
        gw.respondLastOf<TdApi.RequestQrCodeAuthentication>(TdApi.Ok())
        gw.emitAuthState(TdApi.AuthorizationStateWaitOtherDeviceConfirmation("tg://login?token=fromPhone"))
        val qrState = repo.authState.value as AuthUiState.WaitQrConfirmation
        assertEquals("tg://login?token=fromPhone", qrState.link)
    }

    @Test
    fun `email Google ID and registration states dispatch proper TDLib functions`() {
        val gw = FakeTdClientGateway()
        val repo = newRepo(gw)
        bootstrapToWaitPhoneNumber(gw)

        // WaitEmailAddress
        gw.emitAuthState(TdApi.AuthorizationStateWaitEmailAddress(false, true))
        val waitEmail = repo.authState.value as AuthUiState.WaitEmailAddress
        assertTrue(waitEmail.allowGoogleId)

        // Submit Google ID token directly from WaitEmailAddress
        repo.submitGoogleEmailIdToken("google-id-jwt-123")
        val googleCall = gw.respondLastOf<TdApi.CheckAuthenticationEmailCode>(TdApi.Ok())
        assertTrue(googleCall.code is TdApi.EmailAddressAuthenticationGoogleId)
        assertEquals("google-id-jwt-123", (googleCall.code as TdApi.EmailAddressAuthenticationGoogleId).token)

        // Manual email -> WaitEmailCode -> code -> reset
        repo.submitEmailAddress("user@example.com")
        val setEmail = gw.respondLastOf<TdApi.SetAuthenticationEmailAddress>(TdApi.Ok())
        assertEquals("user@example.com", setEmail.emailAddress)

        gw.emitAuthState(
            TdApi.AuthorizationStateWaitEmailCode(
                false,
                true,
                TdApi.EmailAddressAuthenticationCodeInfo("u***@example.com", 6),
                null
            )
        )
        val waitEmailCode = repo.authState.value as AuthUiState.WaitEmailCode
        assertEquals("u***@example.com", waitEmailCode.emailPattern)
        assertEquals(6, waitEmailCode.codeLength)

        repo.submitEmailCode("654321")
        val emailCodeCall = gw.respondLastOf<TdApi.CheckAuthenticationEmailCode>(TdApi.Ok())
        assertTrue(emailCodeCall.code is TdApi.EmailAddressAuthenticationCode)
        assertEquals("654321", (emailCodeCall.code as TdApi.EmailAddressAuthenticationCode).code)

        repo.resetEmailAddress()
        gw.respondLastOf<TdApi.ResetAuthenticationEmailAddress>(TdApi.Ok())

        // WaitRegistration -> RegisterUser
        gw.emitAuthState(TdApi.AuthorizationStateWaitRegistration(null))
        assertTrue(repo.authState.value is AuthUiState.WaitRegistration)
        repo.registerUser("דניאל", "כהן")
        val regCall = gw.respondLastOf<TdApi.RegisterUser>(TdApi.Ok())
        assertEquals("דניאל", regCall.firstName)
        assertEquals("כהן", regCall.lastName)
    }

    @Test
    fun `all required TDLib errors map to Hebrew text and preserve original code and message`() {
        val cases = listOf(
            Triple(400, "PHONE_NUMBER_INVALID", "אינו תקין"),
            Triple(400, "PHONE_NUMBER_BANNED", "נחסם"),
            Triple(400, "PHONE_NUMBER_FLOOD", "יותר מדי ניסיונות"),
            Triple(420, "FLOOD_WAIT_42", "42"),
            Triple(400, "PHONE_CODE_INVALID", "שגוי"),
            Triple(400, "PHONE_CODE_EXPIRED", "פג"),
            Triple(400, "PASSWORD_HASH_INVALID", "דו-שלבי"),
            Triple(400, "API_ID_INVALID", "API_ID")
        )
        for ((code, msg, expectedHebSnippet) in cases) {
            val (heb, raw) = TdMessageFormatter.formatAuthError(code, msg)
            assertTrue("Expected '$expectedHebSnippet' in '$heb' for $msg", heb.contains(expectedHebSnippet))
            assertEquals("TDLib $code: $msg", raw)
        }

        // Verify auth error surfaces on WaitMethodChoice and WaitCode and in diagnostics.authLogs
        val gw = FakeTdClientGateway()
        val repo = newRepo(gw)
        bootstrapToWaitPhoneNumber(gw)

        repo.submitPhoneNumber("+972501234567")
        gw.respondLastOf<TdApi.SetAuthenticationPhoneNumber>(TdApi.Error(420, "FLOOD_WAIT_73"))
        val phoneErr = repo.authState.value as AuthUiState.WaitMethodChoice
        assertTrue(phoneErr.errorMessage!!.contains("73"))
        assertEquals("TDLib 420: FLOOD_WAIT_73", phoneErr.errorRaw)
        assertTrue(repo.diagnostics.value.authLogs.any { it.contains("FLOOD_WAIT_73") })

        gw.emitAuthState(
            TdApi.AuthorizationStateWaitCode(
                TdApi.AuthenticationCodeInfo("+972501234567", TdApi.AuthenticationCodeTypeSms(5), null, 60)
            )
        )
        repo.submitAuthCode("00000")
        gw.respondLastOf<TdApi.CheckAuthenticationCode>(TdApi.Error(400, "PHONE_CODE_EXPIRED"))
        val codeErr = repo.authState.value as AuthUiState.WaitCode
        assertTrue(codeErr.errorMessage!!.contains("פג"))
        assertEquals("TDLib 400: PHONE_CODE_EXPIRED", codeErr.errorRaw)
        assertTrue(repo.diagnostics.value.authLogs.any { it.contains("PHONE_CODE_EXPIRED") })
    }

    @Test
    fun `loginScreen defaults to Phone tab shows errors under button Google ID and 7-tap debug logs`() {
        var qrRequested = 0
        composeRule.setContent {
            ZixTheme {
                LoginScreen(
                    authState = AuthUiState.WaitMethodChoice(
                        isLoading = false,
                        errorMessage = "מספר הטלפון אינו תקין.",
                        errorRaw = "TDLib 400: PHONE_NUMBER_INVALID"
                    ),
                    diagnostics = LoginDiagnostics(
                        buildType = "release",
                        credentialsStatus = "מוגדרים (release)",
                        tdAuthState = "AuthorizationStateWaitPhoneNumber",
                        authLogs = listOf(
                            "[12:00:00.000] initClient(db=tdlib)",
                            "[12:00:01.000] UpdateAuthorizationState -> AuthorizationStateWaitPhoneNumber"
                        )
                    ),
                    glassEnabled = true,
                    onRequestQr = { qrRequested++ },
                    onSwitchToPhone = {},
                    onSubmitPhone = {},
                    onSubmitCode = {},
                    onSubmitPassword = {}
                )
            }
        }
        composeRule.waitForIdle()

        // Phone tab default: phone input & button visible, QR NOT auto-requested
        assertEquals(0, qrRequested)
        composeRule.onNodeWithTag("phone_input").performClick()
        composeRule.onNodeWithTag("phone_input").assertIsDisplayed()
        composeRule.onNodeWithTag("submit_phone_button").assertIsDisplayed()
        composeRule.onNodeWithTag("phone_error_text").assertIsDisplayed()
        composeRule.onNodeWithTag("phone_error_text_raw").assertIsDisplayed()
        composeRule.onNodeWithText("TDLib 400: PHONE_NUMBER_INVALID").assertIsDisplayed()

        // 7 taps on logo header opens diagnostics dialog with authLogs
        repeat(7) {
            composeRule.onNodeWithTag("login_logo_header").performClick()
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("login_diagnostics_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("auth_logs_list").assertIsDisplayed()
    }

    @Test
    fun `loginScreen shows Continue with Google button when WaitEmailAddress allowGoogleId is true`() {
        composeRule.setContent {
            ZixTheme {
                LoginScreen(
                    authState = AuthUiState.WaitEmailAddress(
                        phoneNumber = "+972501234567",
                        allowGoogleId = true,
                        allowAppleId = false
                    ),
                    diagnostics = LoginDiagnostics(),
                    glassEnabled = true,
                    onRequestQr = {},
                    onSwitchToPhone = {},
                    onSubmitPhone = {},
                    onSubmitCode = {},
                    onSubmitPassword = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("auth_email_input").assertIsDisplayed()
        composeRule.onNodeWithTag("submit_email_button").assertIsDisplayed()
        composeRule.onNodeWithTag("auth_google_email_button").assertIsDisplayed()
        composeRule.onNodeWithText("המשך עם Google").assertIsDisplayed()
    }
}
