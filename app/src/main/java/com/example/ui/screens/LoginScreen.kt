package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.example.R
import com.example.ui.components.ZixGlassButton
import com.example.ui.components.ZixGlassButtonStyle
import com.example.ui.components.ZixGlassChip
import com.example.ui.components.ZixGlassIconButton
import com.example.data.tdlib.AuthUiState
import com.example.data.tdlib.LoginDiagnostics
import com.example.ui.components.QrCodeCard
import com.example.ui.theme.LocalZixColors
import com.example.ui.theme.ZixDangerRed
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(
    authState: AuthUiState,
    diagnostics: LoginDiagnostics,
    glassEnabled: Boolean,
    onRequestQr: () -> Unit,
    onSwitchToPhone: () -> Unit,
    onSubmitPhone: (String) -> Unit,
    onSubmitCode: (String) -> Unit,
    onResendCode: () -> Unit = {},
    onSubmitEmail: (String) -> Unit = {},
    onSubmitEmailCode: (String) -> Unit = {},
    onGoogleEmailToken: (String) -> Unit = {},
    onFetchGoogleClientId: ((String?) -> Unit) -> Unit = { it(null) },
    onResetEmail: () -> Unit = {},
    onSubmitPassword: (String) -> Unit,
    onRegisterUser: (String, String) -> Unit = { _, _ -> },
    onReportAuthError: (String, String?) -> Unit = { _, _ -> },
    onClearAuthError: () -> Unit = {}
) {
    val c = LocalZixColors.current
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // Phone tab is always the default login tab; QR is never requested until user taps QR tab.
    var selectedModeIsQr by rememberSaveable { mutableStateOf(false) }
    var phoneInput by rememberSaveable { mutableStateOf("+972") }
    // Login code / email code / password are NOT saveable: saved state
    // survives process death as plain text in the instance-state bundle.
    var codeInput by remember { mutableStateOf("") }
    var emailInput by rememberSaveable { mutableStateOf("") }
    var emailCodeInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var firstNameInput by rememberSaveable { mutableStateOf("") }
    var lastNameInput by rememberSaveable { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var isGoogleSignInBusy by remember { mutableStateOf(false) }

    // QR refresh countdown & automatic refresh every 28s ONLY when QR tab is active
    var secondsLeft by remember { mutableIntStateOf(28) }
    val activeQrLink = (authState as? AuthUiState.WaitQrConfirmation)?.link
    LaunchedEffect(activeQrLink, selectedModeIsQr) {
        if (selectedModeIsQr && !activeQrLink.isNullOrBlank()) {
            secondsLeft = 28
            while (secondsLeft > 0) {
                delay(1000)
                secondsLeft--
            }
            if (selectedModeIsQr) {
                onRequestQr()
            }
        }
    }

    val startGoogleEmailSignIn: () -> Unit = {
        if (!isGoogleSignInBusy) {
            isGoogleSignInBusy = true
            onClearAuthError()
            onFetchGoogleClientId { tdClientId ->
                val resId = context.resources.getIdentifier(
                    "default_web_client_id",
                    "string",
                    context.packageName
                )
                val resClientId = if (resId != 0) {
                    context.getString(resId).takeIf { it.isNotBlank() }
                } else null
                val serverClientId = tdClientId ?: resClientId
                if (serverClientId.isNullOrBlank()) {
                    isGoogleSignInBusy = false
                    onReportAuthError(
                        "התחברות עם Google אינה זמינה בהתקנה זו. הזינו כתובת אימייל ידנית.",
                        "GOOGLE_CLIENT_ID_MISSING"
                    )
                    return@onFetchGoogleClientId
                }
                coroutineScope.launch {
                    try {
                        val googleOption = GetGoogleIdOption.Builder()
                            .setFilterByAuthorizedAccounts(false)
                            .setServerClientId(serverClientId)
                            .setAutoSelectEnabled(false)
                            .build()
                        val request = GetCredentialRequest.Builder()
                            .addCredentialOption(googleOption)
                            .build()
                        val response = CredentialManager.create(context).getCredential(
                            context = context,
                            request = request
                        )
                        val credential = response.credential
                        if (credential is CustomCredential &&
                            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                        ) {
                            val token = GoogleIdTokenCredential.createFrom(credential.data).idToken
                            onGoogleEmailToken(token)
                        } else {
                            onReportAuthError(
                                "לא התקבל אסימון זיהוי תקין מ-Google.",
                                "UNEXPECTED_CREDENTIAL: ${credential.type}"
                            )
                        }
                    } catch (t: Throwable) {
                        onReportAuthError(
                            "ההתחברות עם Google בוטלה או נכשלה. נסו אימייל ידני.",
                            "GOOGLE_SIGN_IN: ${t.message ?: t::class.java.simpleName}"
                        )
                    } finally {
                        isGoogleSignInBusy = false
                    }
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        var logoTapCount by remember { mutableIntStateOf(0) }
        var showDiagnosticsDialog by remember { mutableStateOf(false) }

        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .clickable {
                        val next = logoTapCount + 1
                        if (next >= 7) {
                            logoTapCount = 0
                            showDiagnosticsDialog = true
                        } else {
                            logoTapCount = next
                        }
                    }
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("login_logo_header")
            ) {
                Image(
                    painter = painterResource(id = R.drawable.zixgram_logo_mark),
                    contentDescription = "סמל 2ixgram",
                    modifier = Modifier
                        .size(76.dp)
                        .clip(RoundedCornerShape(18.dp))
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "2ixgram",
                    color = c.ac,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "התחברות מאובטחת לחשבון הטלגרם שלך",
                color = c.mut,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(14.dp))
            // Official silver-version site, reachable before login
            // (phone and QR modes alike).
            ZixGlassButton(
                text = "האתר הרשמי של גרסת הכסף",
                icon = Icons.Rounded.Language,
                style = ZixGlassButtonStyle.Regular,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("login_official_site_button"),
                onClick = {
                    runCatching {
                        context.startActivity(
                            android.content.Intent(
                                android.content.Intent.ACTION_VIEW,
                                android.net.Uri.parse(
                                    "https://nwmms8609-dot.github.io/zixgram/"
                                )
                            )
                        )
                    }
                }
            )
            Spacer(modifier = Modifier.height(20.dp))

            when (authState) {
                is AuthUiState.Initializing,
                is AuthUiState.LoggingOut -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(c.card)
                            .border(1.dp, c.line, RoundedCornerShape(20.dp))
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(color = c.ac)
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = if (authState is AuthUiState.LoggingOut) "מתנתק מהחשבון..." else "מאתחל חיבור מאובטח...",
                            color = c.ink,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }

                is AuthUiState.NativeError -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(c.card)
                            .border(1.dp, c.line, RoundedCornerShape(20.dp))
                            .padding(22.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "שגיאה בטעינת TDLib",
                                color = ZixDangerRed,
                                style = MaterialTheme.typography.titleLarge
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            AuthErrorBanner(
                                errorMessage = authState.message,
                                errorRaw = authState.rawError,
                                testTag = "native_error_text"
                            )
                        }
                    }
                }

                is AuthUiState.WaitMethodChoice,
                is AuthUiState.WaitQrConfirmation -> {
                    // Segmented switch between Phone (default) & QR
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(c.card)
                            .border(1.dp, c.line, RoundedCornerShape(20.dp))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp)
                        ) {
                            val qrActive = selectedModeIsQr
                            AuthMethodChip(
                                label = "מספר טלפון",
                                selected = !qrActive,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("auth_tab_phone"),
                                onClick = {
                                    selectedModeIsQr = false
                                    onSwitchToPhone()
                                }
                            )
                            AuthMethodChip(
                                label = "קוד QR",
                                selected = qrActive,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("auth_tab_qr"),
                                onClick = {
                                    selectedModeIsQr = true
                                    if (authState !is AuthUiState.WaitQrConfirmation) {
                                        onRequestQr()
                                    }
                                }
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(c.card)
                            .border(1.dp, c.line, RoundedCornerShape(20.dp))
                            .padding(22.dp)
                    ) {
                        if (selectedModeIsQr) {
                            val qrState = authState as? AuthUiState.WaitQrConfirmation
                            val methodState = authState as? AuthUiState.WaitMethodChoice
                            val isLoadingQr = methodState?.isLoading == true || qrState?.isRefreshing == true
                            val errMsg = qrState?.errorMessage ?: methodState?.errorMessage ?: diagnostics.lastQrError
                            val errRaw = qrState?.errorRaw ?: methodState?.errorRaw ?: diagnostics.lastQrErrorRaw
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.QrCode2,
                                    contentDescription = null,
                                    tint = c.ac,
                                    modifier = Modifier.size(32.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "קישור מכשיר",
                                    color = c.ink,
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "באפליקציה הרשמית: הגדרות ← מכשירים ← קישור מכשיר, וסרקו את הקוד.",
                                    color = c.mut,
                                    style = MaterialTheme.typography.bodyMedium,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(16.dp))

                                if (qrState != null && qrState.link.isNotBlank()) {
                                    QrCodeCard(content = qrState.link, sizeDp = 210.dp)
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = "הקוד מתרענן אוטומטית בעוד $secondsLeft שנ׳",
                                        color = c.mut,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                } else if (errMsg.isNullOrBlank()) {
                                    Box(
                                        modifier = Modifier.size(210.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            CircularProgressIndicator(color = c.ac)
                                            Spacer(modifier = Modifier.height(10.dp))
                                            Text(
                                                text = methodState?.statusMessage ?: "טוען קוד QR...",
                                                color = c.mut,
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))
                                ZixGlassButton(
                                    onClick = { onRequestQr() },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("refresh_qr_button"),
                                    enabled = !isLoadingQr,
                                    style = ZixGlassButtonStyle.Regular,
                                    useBackdrop = false
                                ) {
                                    if (isLoadingQr) {
                                        CircularProgressIndicator(
                                            color = c.ac,
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(modifier = Modifier.size(8.dp))
                                        Text("מבקש קוד...", color = c.ac, fontWeight = FontWeight.Bold)
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = null,
                                            tint = c.ac,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.size(6.dp))
                                        Text("רענן קוד QR", color = c.ac, fontWeight = FontWeight.Bold)
                                    }
                                }

                                if (!errMsg.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    AuthErrorBanner(
                                        errorMessage = errMsg,
                                        errorRaw = errRaw,
                                        testTag = "qr_error_text"
                                    )
                                }
                            }
                        } else {
                            val methodState = authState as? AuthUiState.WaitMethodChoice
                            val isLoading = methodState?.isLoading == true
                            val statusText = methodState?.statusMessage
                            val errMsg = methodState?.errorMessage ?: diagnostics.lastPhoneError
                            val errRaw = methodState?.errorRaw ?: diagnostics.lastPhoneErrorRaw
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Phone,
                                    contentDescription = null,
                                    tint = c.ac,
                                    modifier = Modifier.size(32.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "התחברות עם מספר טלפון",
                                    color = c.ink,
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "הזינו מספר טלפון עם קידומת בינלאומית (למשל +972) או מספר ישראלי המתחיל ב-0.",
                                    color = c.mut,
                                    style = MaterialTheme.typography.bodyMedium,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                                    ) {
                                        listOf("+972", "+1", "+44", "+33", "+49").forEach { prefix ->
                                            val isCur = phoneInput.trim().startsWith(prefix)
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(if (isCur) c.acs else c.bg)
                                                    .border(1.dp, if (isCur) c.ac else c.line, RoundedCornerShape(12.dp))
                                                    .clickable {
                                                        onClearAuthError()
                                                        val cleanDigits = phoneInput.filter { it.isDigit() }
                                                        val matchedExisting = listOf("972", "1", "44", "33", "49").firstOrNull { cleanDigits.startsWith(it) }
                                                        val localTail = if (matchedExisting != null) cleanDigits.drop(matchedExisting.length) else cleanDigits.trimStart('0')
                                                        phoneInput = prefix + localTail
                                                    }
                                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                                            ) {
                                                Text(
                                                    text = prefix,
                                                    color = if (isCur) c.ac else c.mut,
                                                    fontSize = 12.sp,
                                                    fontWeight = if (isCur) FontWeight.Bold else FontWeight.Medium
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    OutlinedTextField(
                                        value = phoneInput,
                                        onValueChange = {
                                            phoneInput = it
                                            onClearAuthError()
                                        },
                                        singleLine = true,
                                        label = { Text("מספר טלפון") },
                                        placeholder = { Text("+972501234567") },
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Phone,
                                            imeAction = ImeAction.Done
                                        ),
                                        keyboardActions = KeyboardActions(
                                            onDone = { if (!isLoading) onSubmitPhone(phoneInput) }
                                        ),
                                        shape = RoundedCornerShape(18.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = c.ac,
                                            unfocusedBorderColor = c.line,
                                            focusedTextColor = c.ink,
                                            unfocusedTextColor = c.ink,
                                            focusedLabelColor = c.ac,
                                            unfocusedLabelColor = c.mut
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("phone_input")
                                    )
                                }

                                Spacer(modifier = Modifier.height(16.dp))
                                ZixGlassButton(
                                    onClick = { onSubmitPhone(phoneInput) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("submit_phone_button"),
                                    enabled = !isLoading,
                                    style = ZixGlassButtonStyle.Accent,
                                    useBackdrop = false
                                ) {
                                    if (isLoading) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            CircularProgressIndicator(
                                                color = Color.White,
                                                modifier = Modifier.size(18.dp),
                                                strokeWidth = 2.dp
                                            )
                                            Text(
                                                text = statusText ?: "מכין חיבור...",
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1
                                            )
                                        }
                                    } else {
                                        Text("שלח קוד אימות", color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                }

                                if (!errMsg.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    AuthErrorBanner(
                                        errorMessage = errMsg,
                                        errorRaw = errRaw,
                                        testTag = "phone_error_text"
                                    )
                                }
                            }
                        }
                    }
                }

                is AuthUiState.WaitCode -> {
                    var resendLeftSec by remember(authState.phoneNumber, authState.deliveryHint) {
                        mutableIntStateOf(authState.timeoutSec.coerceAtLeast(0))
                    }
                    LaunchedEffect(authState.phoneNumber, authState.deliveryHint, authState.timeoutSec) {
                        resendLeftSec = authState.timeoutSec.coerceAtLeast(0)
                        while (resendLeftSec > 0) {
                            delay(1000)
                            resendLeftSec--
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(c.card)
                            .border(1.dp, c.line, RoundedCornerShape(20.dp))
                            .padding(22.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "הזנת קוד אימות",
                                color = c.ink,
                                style = MaterialTheme.typography.titleLarge
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = authState.deliveryHint,
                                color = c.mut,
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.testTag("code_delivery_hint")
                            )
                            if (authState.phoneNumber.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = authState.phoneNumber,
                                        color = c.ac,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                OutlinedTextField(
                                    value = codeInput,
                                    onValueChange = { raw ->
                                        val clean = raw.filter { it.isDigit() }.take(authState.codeLength.coerceAtLeast(5))
                                        codeInput = clean
                                        onClearAuthError()
                                    },
                                    singleLine = true,
                                    label = { Text("קוד (${authState.codeLength} ספרות)") },
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Number,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = { onSubmitCode(codeInput) }
                                    ),
                                    shape = RoundedCornerShape(18.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = c.ac,
                                        unfocusedBorderColor = c.line,
                                        focusedTextColor = c.ink,
                                        unfocusedTextColor = c.ink,
                                        focusedLabelColor = c.ac,
                                        unfocusedLabelColor = c.mut
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("auth_code_input")
                                )
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            ZixGlassButton(
                                onClick = { onSubmitCode(codeInput) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("submit_code_button"),
                                enabled = !authState.isLoading && codeInput.isNotBlank(),
                                style = ZixGlassButtonStyle.Accent,
                                useBackdrop = false
                            ) {
                                if (authState.isLoading) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Text("אמת קוד", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }

                            if (!authState.errorMessage.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                AuthErrorBanner(
                                    errorMessage = authState.errorMessage,
                                    errorRaw = authState.errorRaw,
                                    testTag = "code_error_text"
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ZixGlassButton(
                                    text = "שנה מספר",
                                    onClick = {
                                        codeInput = ""
                                        selectedModeIsQr = false
                                        onClearAuthError()
                                        onSwitchToPhone()
                                    },
                                    modifier = Modifier.testTag("change_phone_button"),
                                    style = ZixGlassButtonStyle.Regular,
                                    useBackdrop = false
                                )
                                if (authState.hasNextType || resendLeftSec > 0) {
                                    val resendTitle = authState.nextTypeLabel.ifBlank { "שלח קוד שוב" }
                                    ZixGlassButton(
                                        onClick = onResendCode,
                                        modifier = Modifier.testTag("resend_code_button"),
                                        enabled = !authState.isLoading && resendLeftSec == 0,
                                        style = ZixGlassButtonStyle.Regular,
                                        useBackdrop = false
                                    ) {
                                        Text(
                                            text = if (resendLeftSec > 0) "$resendTitle ($resendLeftSec שנ׳)" else resendTitle,
                                            color = if (resendLeftSec == 0) c.ac else c.mut
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                is AuthUiState.WaitEmailAddress -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(c.card)
                            .border(1.dp, c.line, RoundedCornerShape(20.dp))
                            .padding(22.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AlternateEmail,
                                contentDescription = null,
                                tint = c.ac,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "אימות כתובת אימייל",
                                color = c.ink,
                                style = MaterialTheme.typography.titleLarge
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "טלגרם מבקשת לאמת כתובת אימייל לקבלת קוד אימות והגנת החשבון.",
                                color = c.mut,
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                OutlinedTextField(
                                    value = emailInput,
                                    onValueChange = {
                                        emailInput = it
                                        onClearAuthError()
                                    },
                                    singleLine = true,
                                    label = { Text("כתובת אימייל") },
                                    placeholder = { Text("name@example.com") },
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Email,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = { onSubmitEmail(emailInput) }
                                    ),
                                    shape = RoundedCornerShape(18.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = c.ac,
                                        unfocusedBorderColor = c.line,
                                        focusedTextColor = c.ink,
                                        unfocusedTextColor = c.ink,
                                        focusedLabelColor = c.ac,
                                        unfocusedLabelColor = c.mut
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("auth_email_input")
                                )
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            ZixGlassButton(
                                onClick = { onSubmitEmail(emailInput) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("submit_email_button"),
                                enabled = !authState.isLoading && !isGoogleSignInBusy && emailInput.isNotBlank(),
                                style = ZixGlassButtonStyle.Accent,
                                useBackdrop = false
                            ) {
                                if (authState.isLoading && !isGoogleSignInBusy) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Text("שלח קוד לאימייל", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }

                            if (authState.allowGoogleId) {
                                Spacer(modifier = Modifier.height(10.dp))
                                ZixGlassButton(
                                    onClick = startGoogleEmailSignIn,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("auth_google_email_button"),
                                    enabled = !authState.isLoading && !isGoogleSignInBusy,
                                    style = ZixGlassButtonStyle.Regular,
                                    useBackdrop = false
                                ) {
                                    if (isGoogleSignInBusy) {
                                        CircularProgressIndicator(
                                            color = c.ac,
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(modifier = Modifier.size(8.dp))
                                        Text("מתחבר עם Google...", color = c.ink, fontWeight = FontWeight.Bold)
                                    } else {
                                        Text("המשך עם Google", color = c.ink, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            if (!authState.errorMessage.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                AuthErrorBanner(
                                    errorMessage = authState.errorMessage,
                                    errorRaw = authState.errorRaw,
                                    testTag = "email_error_text"
                                )
                            }

                            Spacer(modifier = Modifier.height(4.dp))
                            ZixGlassButton(
                                text = "החלף שיטת כניסה",
                                onClick = {
                                    emailInput = ""
                                    selectedModeIsQr = false
                                    onClearAuthError()
                                    onSwitchToPhone()
                                },
                                modifier = Modifier.testTag("email_back_to_phone"),
                                style = ZixGlassButtonStyle.Regular,
                                useBackdrop = false
                            )
                        }
                    }
                }

                is AuthUiState.WaitEmailCode -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(c.card)
                            .border(1.dp, c.line, RoundedCornerShape(20.dp))
                            .padding(22.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AlternateEmail,
                                contentDescription = null,
                                tint = c.ac,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "אימות קוד מהאימייל",
                                color = c.ink,
                                style = MaterialTheme.typography.titleLarge
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "הזינו את קוד האימות שנשלח אל ${authState.emailPattern}",
                                color = c.mut,
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                OutlinedTextField(
                                    value = emailCodeInput,
                                    onValueChange = { raw ->
                                        emailCodeInput = raw.filter { it.isDigit() }.take(authState.codeLength.coerceAtLeast(6))
                                        onClearAuthError()
                                    },
                                    singleLine = true,
                                    label = { Text("קוד מהאימייל (${authState.codeLength} ספרות)") },
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Number,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = { onSubmitEmailCode(emailCodeInput) }
                                    ),
                                    shape = RoundedCornerShape(18.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = c.ac,
                                        unfocusedBorderColor = c.line,
                                        focusedTextColor = c.ink,
                                        unfocusedTextColor = c.ink,
                                        focusedLabelColor = c.ac,
                                        unfocusedLabelColor = c.mut
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("auth_email_code_input")
                                )
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            ZixGlassButton(
                                onClick = { onSubmitEmailCode(emailCodeInput) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("submit_email_code_button"),
                                enabled = !authState.isLoading && !isGoogleSignInBusy && emailCodeInput.isNotBlank(),
                                style = ZixGlassButtonStyle.Accent,
                                useBackdrop = false
                            ) {
                                if (authState.isLoading && !isGoogleSignInBusy) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Text("אמת קוד אימייל", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }

                            if (authState.allowGoogleId) {
                                Spacer(modifier = Modifier.height(10.dp))
                                ZixGlassButton(
                                    onClick = startGoogleEmailSignIn,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("auth_google_email_button"),
                                    enabled = !authState.isLoading && !isGoogleSignInBusy,
                                    style = ZixGlassButtonStyle.Regular,
                                    useBackdrop = false
                                ) {
                                    Text("המשך עם Google", color = c.ink, fontWeight = FontWeight.Bold)
                                }
                            }

                            if (!authState.errorMessage.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                AuthErrorBanner(
                                    errorMessage = authState.errorMessage,
                                    errorRaw = authState.errorRaw,
                                    testTag = "email_code_error_text"
                                )
                            }

                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                ZixGlassButton(
                                    text = "החלף שיטת כניסה",
                                    onClick = {
                                        emailCodeInput = ""
                                        selectedModeIsQr = false
                                        onClearAuthError()
                                        onSwitchToPhone()
                                    },
                                    modifier = Modifier.testTag("email_code_back_to_phone"),
                                    style = ZixGlassButtonStyle.Regular,
                                    useBackdrop = false
                                )
                                ZixGlassButton(
                                    text = "אפס אימייל",
                                    onClick = {
                                        emailCodeInput = ""
                                        onResetEmail()
                                    },
                                    modifier = Modifier.testTag("reset_email_button"),
                                    enabled = !authState.isLoading,
                                    style = ZixGlassButtonStyle.Regular,
                                    useBackdrop = false
                                )
                            }
                        }
                    }
                }

                is AuthUiState.WaitPassword -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(c.card)
                            .border(1.dp, c.line, RoundedCornerShape(20.dp))
                            .padding(22.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = c.ac,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "אימות דו-שלבי",
                                color = c.ink,
                                style = MaterialTheme.typography.titleLarge
                            )
                            if (authState.passwordHint.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "רמז: ${authState.passwordHint}",
                                    color = c.mut,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            if (authState.hasRecoveryEmail && authState.recoveryEmailPattern.isNotBlank()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "אימייל לשחזור: ${authState.recoveryEmailPattern}",
                                    color = c.mut,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            OutlinedTextField(
                                value = passwordInput,
                                onValueChange = {
                                    passwordInput = it
                                    onClearAuthError()
                                },
                                singleLine = true,
                                label = { Text("סיסמת ענן") },
                                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    ZixGlassIconButton(
                                        icon = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = "הצג או הסתר סיסמה",
                                        onClick = { showPassword = !showPassword },
                                        tint = c.mut,
                                        useBackdrop = false
                                    )
                                },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Password,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = { onSubmitPassword(passwordInput) }
                                ),
                                shape = RoundedCornerShape(18.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = c.ac,
                                    unfocusedBorderColor = c.line,
                                    focusedTextColor = c.ink,
                                    unfocusedTextColor = c.ink,
                                    focusedLabelColor = c.ac,
                                    unfocusedLabelColor = c.mut
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("password_input")
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            ZixGlassButton(
                                onClick = { onSubmitPassword(passwordInput) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("submit_password_button"),
                                enabled = !authState.isLoading && passwordInput.isNotBlank(),
                                style = ZixGlassButtonStyle.Accent,
                                useBackdrop = false
                            ) {
                                if (authState.isLoading) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Text("כניסה לחשבון", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }

                            if (!authState.errorMessage.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                AuthErrorBanner(
                                    errorMessage = authState.errorMessage,
                                    errorRaw = authState.errorRaw,
                                    testTag = "password_error_text"
                                )
                            }

                            ZixGlassButton(
                                text = "החלף שיטת כניסה",
                                onClick = {
                                    passwordInput = ""
                                    codeInput = ""
                                    selectedModeIsQr = false
                                    onClearAuthError()
                                    onSwitchToPhone()
                                },
                                modifier = Modifier.testTag("password_back_to_phone"),
                                style = ZixGlassButtonStyle.Regular,
                                useBackdrop = false
                            )
                        }
                    }
                }

                is AuthUiState.WaitRegistration -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(c.card)
                            .border(1.dp, c.line, RoundedCornerShape(20.dp))
                            .padding(22.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PersonAdd,
                                contentDescription = null,
                                tint = c.ac,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "הרשמת משתמש חדש",
                                color = c.ink,
                                style = MaterialTheme.typography.titleLarge
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "הזינו שם פרטי ושם משפחה ליצירת חשבון חדש.",
                                color = c.mut,
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center
                            )
                            if (authState.termsText.isNotBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = authState.termsText,
                                    color = c.mut,
                                    style = MaterialTheme.typography.labelSmall,
                                    textAlign = TextAlign.Center,
                                    maxLines = 4
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedTextField(
                                value = firstNameInput,
                                onValueChange = {
                                    firstNameInput = it
                                    onClearAuthError()
                                },
                                singleLine = true,
                                label = { Text("שם פרטי") },
                                shape = RoundedCornerShape(18.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = c.ac,
                                    unfocusedBorderColor = c.line,
                                    focusedTextColor = c.ink,
                                    unfocusedTextColor = c.ink,
                                    focusedLabelColor = c.ac,
                                    unfocusedLabelColor = c.mut
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("reg_first_name_input")
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = lastNameInput,
                                onValueChange = { lastNameInput = it },
                                singleLine = true,
                                label = { Text("שם משפחה (אופציונלי)") },
                                shape = RoundedCornerShape(18.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = c.ac,
                                    unfocusedBorderColor = c.line,
                                    focusedTextColor = c.ink,
                                    unfocusedTextColor = c.ink,
                                    focusedLabelColor = c.ac,
                                    unfocusedLabelColor = c.mut
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("reg_last_name_input")
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            ZixGlassButton(
                                onClick = { onRegisterUser(firstNameInput, lastNameInput) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("submit_registration_button"),
                                enabled = !authState.isLoading && firstNameInput.isNotBlank(),
                                style = ZixGlassButtonStyle.Accent,
                                useBackdrop = false
                            ) {
                                if (authState.isLoading) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Text("הרשמה והמשך", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }

                            if (!authState.errorMessage.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                AuthErrorBanner(
                                    errorMessage = authState.errorMessage,
                                    errorRaw = authState.errorRaw,
                                    testTag = "registration_error_text"
                                )
                            }

                            ZixGlassButton(
                                text = "החלף שיטת כניסה",
                                onClick = {
                                    selectedModeIsQr = false
                                    onClearAuthError()
                                    onSwitchToPhone()
                                },
                                modifier = Modifier.testTag("registration_back_to_phone"),
                                style = ZixGlassButtonStyle.Regular,
                                useBackdrop = false
                            )
                        }
                    }
                }

                is AuthUiState.Ready -> Unit
            }

            if (showDiagnosticsDialog) {
                AlertDialog(
                    onDismissRequest = { showDiagnosticsDialog = false },
                    containerColor = c.card,
                    title = {
                        Text(
                            text = "אבחון מערכת",
                            color = c.ink,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    text = {
                        LoginDiagnosticsCard(diagnostics = diagnostics)
                    },
                    confirmButton = {
                        ZixGlassButton(
                            text = "סגור",
                            onClick = { showDiagnosticsDialog = false },
                            style = ZixGlassButtonStyle.Regular,
                            useBackdrop = false
                        )
                    },
                    modifier = Modifier.testTag("login_diagnostics_dialog")
                )
            }
        }
    }
}

@Composable
private fun AuthErrorBanner(
    errorMessage: String,
    errorRaw: String?,
    testTag: String
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(ZixDangerRed.copy(alpha = 0.12f))
            .padding(12.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = errorMessage,
                color = ZixDangerRed,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(testTag)
            )
            if (!errorRaw.isNullOrBlank()) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = errorRaw,
                        color = ZixDangerRed.copy(alpha = 0.85f),
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("${testTag}_raw")
                    )
                }
            }
        }
    }
}

@Composable
private fun LoginDiagnosticsCard(diagnostics: LoginDiagnostics) {
    val c = LocalZixColors.current
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(c.bg.copy(alpha = 0.7f))
                .padding(12.dp)
                .testTag("login_diagnostics_card")
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "TDLib Status (${diagnostics.buildType.ifBlank { "unknown" }})",
                    color = c.ac,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Auth: ${diagnostics.tdAuthState}",
                    color = c.ink,
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "Conn: ${diagnostics.tdConnectionState}",
                    color = c.mut,
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "Creds: ${diagnostics.credentialsStatus}",
                    color = c.mut,
                    style = MaterialTheme.typography.bodySmall
                )
                diagnostics.lastQrErrorRaw?.let { qrRaw ->
                    Text(
                        text = "QR Raw: $qrRaw",
                        color = ZixDangerRed,
                        style = MaterialTheme.typography.bodySmall
                    )
                } ?: diagnostics.lastQrError?.let { qrErr ->
                    Text(
                        text = "QR Error: $qrErr",
                        color = ZixDangerRed,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                diagnostics.lastPhoneErrorRaw?.let { phoneRaw ->
                    Text(
                        text = "Phone Raw: $phoneRaw",
                        color = ZixDangerRed,
                        style = MaterialTheme.typography.bodySmall
                    )
                } ?: diagnostics.lastPhoneError?.let { phoneErr ->
                    Text(
                        text = "Phone Error: $phoneErr",
                        color = ZixDangerRed,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                if (diagnostics.authLogs.isNotEmpty()) {
                    HorizontalDivider(color = c.line, modifier = Modifier.padding(vertical = 4.dp))
                    Text(
                        text = "Auth Log (${diagnostics.authLogs.size}):",
                        color = c.ac,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 200.dp)
                            .verticalScroll(rememberScrollState())
                            .testTag("auth_logs_list"),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        diagnostics.authLogs.asReversed().forEach { line ->
                            Text(
                                text = line,
                                color = c.ink,
                                fontSize = 10.5.sp,
                                fontFamily = FontFamily.Monospace,
                                lineHeight = 13.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthMethodChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    ZixGlassChip(
        text = label,
        selected = selected,
        onClick = onClick,
        modifier = modifier
    )
}
