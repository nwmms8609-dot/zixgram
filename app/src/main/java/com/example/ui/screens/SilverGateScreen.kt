package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.silver.SilverLogic
import com.example.data.silver.SilverUiState
import com.example.ui.components.ZixGlassButton
import com.example.ui.components.ZixGlassButtonStyle
import com.example.ui.components.ZixGlassChip
import com.example.ui.theme.LocalZixColors

/**
 * Silver gate: shown instead of the app until the user either pays
 * [SilverLogic.PRICE_SHEKELS] shekels or gets [SilverLogic.NEEDED_REFERRALS]
 * friends to actually sign in through their personal link.
 *
 * Payment method values passed to [onRequestPayment] are "bit" / "paybox".
 */
@Composable
fun SilverGateScreen(
    state: SilverUiState,
    initialPhone: String,
    onRegister: (String) -> Unit,
    onShare: () -> Unit,
    onCopyLink: () -> Unit,
    onEnterCode: (String) -> Unit,
    onRequestPayment: (String, String) -> Unit,
    onCheckPaidPhone: (String) -> Unit = {},
    onRefresh: () -> Unit,
    onAdminSignIn: () -> Unit
) {
    val c = LocalZixColors.current
    var phone by remember(initialPhone) { mutableStateOf(initialPhone) }
    var friendCode by remember { mutableStateOf("") }
    var method by remember { mutableStateOf("bit") }
    var senderPhone by remember { mutableStateOf("") }
    var paidPhone by remember { mutableStateOf("") }
    val context = LocalContext.current
    val enabled = !state.busy && !state.loading

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "גרסת הכסף של 2ixgram",
            color = c.ink,
            fontSize = 28.sp,
            lineHeight = 34.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "זו גרסה סגורה. אפשר להיכנס בתשלום חד־פעמי של " +
                "${state.paymentConfig.amountShekels} ש\"ח, או בחינם: לשתף את הקישור האישי " +
                "לשלושה חברים שבאמת מתחברים לאפליקציה דרכו.",
            color = c.mut,
            fontSize = 16.sp,
            lineHeight = 23.sp
        )

        if (state.referredByName.isNotBlank()) {
            Text(
                text = "שלום, הגעת דרך הקישור של ${state.referredByName}",
                color = c.ac,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        if (state.granted) {
            SettingsGroupCard {
                Text(
                    text = "יש לך גישה לגרסת הכסף. אפשר להמשיך לאפליקציה.",
                    color = c.ink,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        if (state.loading) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(
                    color = c.ac,
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.dp
                )
                Text(
                    text = "בודק גישה…",
                    color = c.mut,
                    fontSize = 16.sp,
                    modifier = Modifier.padding(start = 12.dp)
                )
            }
        } else {
            if (state.code.isBlank()) {
                SettingsGroupCard(title = "קישור אישי בחינם") {
                    Text(
                        text = "רשום את מספר הטלפון שלך כדי לקבל קישור אישי לשיתוף. " +
                            "המספר נשמר ממוסך ומגובב בלבד, לא כטקסט גלוי.",
                        color = c.mut,
                        fontSize = 15.sp,
                        lineHeight = 21.sp
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("מספר טלפון") },
                        singleLine = true,
                        enabled = enabled,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth()
                    )
                    ZixGlassButton(
                        text = "רשום אותי וקבל קישור אישי",
                        onClick = { onRegister(phone.trim()) },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = enabled && phone.isNotBlank(),
                        style = ZixGlassButtonStyle.Accent,
                        useBackdrop = false
                    )
                }
            } else {
                SettingsGroupCard(title = "החברים שהתחברו דרכך") {
                    Text(
                        text = "${state.referralCount}/${state.needed}",
                        color = c.ink,
                        fontSize = 44.sp,
                        lineHeight = 50.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    val fraction = if (state.needed > 0) {
                        (state.referralCount.toFloat() / state.needed.toFloat()).coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(percent = 50))
                            .background(c.line)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction)
                                .height(10.dp)
                                .clip(RoundedCornerShape(percent = 50))
                                .background(c.ac)
                        )
                    }
                    Text(
                        text = "הקישור האישי שלך:",
                        color = c.mut,
                        fontSize = 14.sp
                    )
                    Text(
                        text = SilverLogic.referralLink(state.code, state.displayName),
                        color = c.ink,
                        fontSize = 15.sp,
                        lineHeight = 21.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ZixGlassButton(
                            text = "שתף לחברים",
                            onClick = onShare,
                            modifier = Modifier.weight(1f),
                            enabled = enabled,
                            style = ZixGlassButtonStyle.Accent,
                            icon = Icons.Rounded.Share,
                            useBackdrop = false
                        )
                        ZixGlassButton(
                            text = "העתק קישור",
                            onClick = onCopyLink,
                            modifier = Modifier.weight(1f),
                            enabled = enabled,
                            icon = Icons.Rounded.ContentCopy,
                            useBackdrop = false
                        )
                    }
                    Text(
                        text = "שים לב: לחיצה על שיתוף לא נספרת. חבר נספר רק כשהוא " +
                            "באמת מתחבר לאפליקציה דרך הקישור שלך.",
                        color = c.mut,
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )
                }
            }

            SettingsGroupCard(title = "כניסה בתשלום") {
                Text(
                    text = "תשלום חד־פעמי של ${state.paymentConfig.amountShekels} ש\"ח פותח את הגרסה מיד אחרי אישור.",
                    color = c.mut,
                    fontSize = 15.sp,
                    lineHeight = 21.sp
                )
                val payPhone = state.paymentConfig.bitPhone
                if (payPhone.isNotBlank()) {
                    Text(
                        text = "לחץ על המספר כדי לשלם בביט או בפייבוקס:",
                        color = c.mut,
                        fontSize = 15.sp
                    )
                    Text(
                        text = payPhone,
                        color = c.ac,
                        fontSize = 30.sp,
                        lineHeight = 36.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = enabled) {
                                openPaymentApp(context, method, payPhone, state.paymentConfig.amountShekels)
                            }
                            .padding(vertical = 6.dp)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ZixGlassChip(
                            text = "ביט",
                            selected = method == "bit",
                            onClick = { method = "bit" },
                            enabled = enabled,
                            useBackdrop = false
                        )
                        ZixGlassChip(
                            text = "פייבוקס",
                            selected = method == "paybox",
                            onClick = { method = "paybox" },
                            enabled = enabled,
                            useBackdrop = false
                        )
                    }
                    ZixGlassButton(
                        text = if (method == "paybox") "פתח פייבוקס לתשלום" else "פתח ביט לתשלום",
                        onClick = {
                            openPaymentApp(context, method, payPhone, state.paymentConfig.amountShekels)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = enabled,
                        style = ZixGlassButtonStyle.Accent,
                        useBackdrop = false
                    )
                    Text(
                        text = "המספר יועתק אוטומטית. באפליקציית התשלום הדבק אותו, " +
                            "העבר ${state.paymentConfig.amountShekels} ש\"ח, וחזור לכאן לשלוח בקשת אישור.",
                        color = c.mut,
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )
                    if (state.paymentConfig.note.isNotBlank()) {
                        Text(
                            text = state.paymentConfig.note,
                            color = c.mut,
                            fontSize = 14.sp,
                            lineHeight = 20.sp
                        )
                    }
                } else {
                    Text(
                        text = "פרטי התשלום יופיעו כאן בקרוב — אפשר לשלוח בקשה ונחזור אליך.",
                        color = c.mut,
                        fontSize = 15.sp,
                        lineHeight = 21.sp
                    )
                }
                if (state.pendingPayment) {
                    Text(
                        text = "הבקשה ממתינה לאישור נועם",
                        color = c.ac,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                } else {
                    OutlinedTextField(
                        value = senderPhone,
                        onValueChange = { senderPhone = it },
                        label = { Text("המספר שממנו שילמת") },
                        singleLine = true,
                        enabled = enabled,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth()
                    )
                    ZixGlassButton(
                        text = "שילמתי, שלח בקשת אישור",
                        onClick = { onRequestPayment(method, senderPhone.trim()) },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = enabled && SilverLogic.isValidPhone(SilverLogic.normalizePhone(senderPhone)),
                        style = ZixGlassButtonStyle.Accent,
                        useBackdrop = false
                    )
                }
            }

            SettingsGroupCard(title = "כבר שילמת?") {
                Text(
                    text = "אם שילמת ממספר אחר, הזן אותו כאן והגישה תיפתח " +
                        "בלי תשלום נוסף.",
                    color = c.mut,
                    fontSize = 15.sp,
                    lineHeight = 21.sp
                )
                OutlinedTextField(
                    value = paidPhone,
                    onValueChange = { paidPhone = it },
                    label = { Text("המספר שממנו שילמת") },
                    singleLine = true,
                    enabled = enabled,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
                ZixGlassButton(
                    text = "בדוק את המספר",
                    onClick = { onCheckPaidPhone(paidPhone.trim()) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = enabled &&
                        SilverLogic.isValidPhone(SilverLogic.normalizePhone(paidPhone)),
                    style = ZixGlassButtonStyle.Accent,
                    useBackdrop = false
                )
            }

            SettingsGroupCard(title = "הגעת דרך חבר?") {
                Text(
                    text = "אם הקישור לא עבד, אפשר להזין כאן את הקוד האישי של החבר ששלח אותך.",
                    color = c.mut,
                    fontSize = 15.sp,
                    lineHeight = 21.sp
                )
                OutlinedTextField(
                    value = friendCode,
                    onValueChange = { friendCode = it },
                    label = { Text("קוד של חבר") },
                    singleLine = true,
                    enabled = enabled,
                    modifier = Modifier.fillMaxWidth()
                )
                ZixGlassButton(
                    text = "הגעתי דרך חבר",
                    onClick = { onEnterCode(friendCode.trim()) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = enabled && friendCode.isNotBlank(),
                    useBackdrop = false
                )
            }
        }

        state.error?.takeIf { it.isNotBlank() }?.let { error ->
            Text(
                text = error,
                color = c.ac,
                fontSize = 15.sp,
                lineHeight = 21.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        state.message?.takeIf { it.isNotBlank() }?.let { message ->
            Text(
                text = message,
                color = c.ink,
                fontSize = 15.sp,
                lineHeight = 21.sp
            )
        }

        ZixGlassButton(
            text = "רענן",
            onClick = onRefresh,
            modifier = Modifier.fillMaxWidth(),
            enabled = !state.busy,
            icon = Icons.Rounded.Refresh,
            useBackdrop = false
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            ZixGlassChip(
                text = "אני המנהל",
                selected = false,
                onClick = onAdminSignIn,
                enabled = !state.busy,
                useBackdrop = false
            )
        }
    }
}

/**
 * Bit/PayBox publish no deep link that pre-fills phone+amount, so: copy the
 * number, open the chosen payment app, and fall back to its store page.
 */
private fun openPaymentApp(
    context: android.content.Context,
    method: String,
    phone: String,
    amountShekels: Int
) {
    // Copy through the system clipboard marked sensitive, so the
    // payment number is hidden from clipboard previews/history UI
    // on Android 13+ (EXTRA_IS_SENSITIVE).
    val clip = android.content.ClipData.newPlainText("payment number", phone).apply {
        description.extras = android.os.PersistableBundle().apply {
            putBoolean("android.content.extra.IS_SENSITIVE", true)
        }
    }
    val clipboardManager = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE)
        as? android.content.ClipboardManager
    clipboardManager?.setPrimaryClip(clip)
    val pkg = SilverLogic.paymentPackage(method)
    val appName = if (method == "paybox") "פייבוקס" else "ביט"
    Toast.makeText(
        context,
        "המספר הועתק — הדבק ב$appName והעבר $amountShekels ש\"ח",
        Toast.LENGTH_LONG
    ).show()
    val launch = context.packageManager.getLaunchIntentForPackage(pkg)
    val intent = launch ?: Intent(
        Intent.ACTION_VIEW,
        Uri.parse("market://details?id=$pkg")
    )
    try {
        context.startActivity(intent)
    } catch (e: Exception) {
        try {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$pkg"))
            )
        } catch (ignored: Exception) {
            Toast.makeText(context, "לא הצלחנו לפתוח את $appName", Toast.LENGTH_LONG).show()
        }
    }
}
