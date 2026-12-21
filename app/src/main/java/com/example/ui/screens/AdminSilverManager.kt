package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.silver.SilverAccess
import com.example.data.silver.SilverPaymentConfig
import com.example.data.silver.SilverPaymentDoc
import com.example.data.silver.SilverReferralDoc
import com.example.data.silver.SilverUserDoc
import com.example.ui.components.ZixGlassButton
import com.example.ui.components.ZixGlassButtonStyle
import com.example.ui.theme.LocalZixColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Admin panel section for the silver gate: payment details shown to users,
 * pending payment requests to approve/reject, already-approved payments
 * (to complete a missing subscriber record), recent referrals and the
 * silver user list.
 */
@Composable
fun AdminSilverManager(
    payments: List<SilverPaymentDoc>,
    referrals: List<SilverReferralDoc>,
    users: List<SilverUserDoc>,
    config: SilverPaymentConfig,
    isBusy: Boolean,
    onDecide: (SilverPaymentDoc, Boolean) -> Unit,
    onSaveConfig: (SilverPaymentConfig) -> Unit
) {
    val c = LocalZixColors.current
    val pendingPayments = payments.filter { it.status == "pending" }
    val approvedPayments = payments.filter { it.status == "approved" }
    var amount by remember(config) { mutableStateOf(config.amountShekels.toString()) }
    var bitPhone by remember(config) { mutableStateOf(config.bitPhone) }
    var note by remember(config) { mutableStateOf(config.note) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingsGroupCard(title = "פרטי תשלום לכסף") {
            OutlinedTextField(
                value = amount,
                onValueChange = { amount = it.filter { ch -> ch.isDigit() } },
                label = { Text("סכום בשקלים") },
                singleLine = true,
                enabled = !isBusy,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = bitPhone,
                onValueChange = { bitPhone = it },
                label = { Text("מספר טלפון לתשלום (ביט ופייבוקס)") },
                singleLine = true,
                enabled = !isBusy,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("הערה למשתמשים") },
                enabled = !isBusy,
                modifier = Modifier.fillMaxWidth()
            )
            ZixGlassButton(
                text = "שמור פרטי תשלום",
                onClick = {
                    onSaveConfig(
                        config.copy(
                            amountShekels = amount.toIntOrNull() ?: config.amountShekels,
                            bitPhone = bitPhone.trim(),
                            note = note.trim()
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !isBusy,
                style = ZixGlassButtonStyle.Accent,
                useBackdrop = false
            )
        }

        SettingsGroupCard(title = "ממתינים לאישור תשלום (${pendingPayments.size})") {
            if (pendingPayments.isEmpty()) {
                Text(
                    text = "אין בקשות תשלום ממתינות.",
                    color = c.mut,
                    fontSize = 15.sp
                )
            }
            pendingPayments.forEachIndexed { index, payment ->
                if (index > 0) {
                    HorizontalDivider(color = c.line)
                }
                Column(
                    modifier = Modifier.padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = payment.displayName.ifBlank { "משתמש ${payment.telegramUserId}" },
                        color = c.ink,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "טלפון ששילם: " + payment.senderPhone.ifBlank { payment.phoneMasked },
                        color = c.ink,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "בדוק שהמספר הזה שלח לך את הכסף, ואז אשר.",
                        color = c.mut,
                        fontSize = 13.sp
                    )
                    Text(
                        text = listOf(
                            silverMethodLabel(payment.method),
                            "${payment.amountShekels} ש\"ח",
                            payment.status,
                            silverDateLabel(payment.createdAtMs)
                        ).filter { it.isNotBlank() }.joinToString(" · "),
                        color = c.mut,
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ZixGlassButton(
                            text = "אשר",
                            onClick = { onDecide(payment, true) },
                            modifier = Modifier.weight(1f),
                            enabled = !isBusy,
                            style = ZixGlassButtonStyle.Accent,
                            useBackdrop = false
                        )
                        ZixGlassButton(
                            text = "דחה",
                            onClick = { onDecide(payment, false) },
                            modifier = Modifier.weight(1f),
                            enabled = !isBusy,
                            style = ZixGlassButtonStyle.Destructive,
                            useBackdrop = false
                        )
                    }
                }
            }
        }

        if (approvedPayments.isNotEmpty()) {
            SettingsGroupCard(title = "תשלומים שאושרו (${approvedPayments.size})") {
                Text(
                    text = "אם מי ששילם מתבקש לשלם שוב, לחץ \"השלם רשומת מנוי\" " +
                        "כדי שהמספר שלו יזוהה בכל כניסה.",
                    color = c.mut,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
                approvedPayments.forEachIndexed { index, payment ->
                    if (index > 0) {
                        HorizontalDivider(color = c.line)
                    }
                    Column(
                        modifier = Modifier.padding(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = payment.displayName.ifBlank {
                                "משתמש ${payment.telegramUserId}"
                            },
                            color = c.ink,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = listOf(
                                "טלפון ששילם: " +
                                    payment.senderPhone.ifBlank { payment.phoneMasked },
                                silverMethodLabel(payment.method),
                                "${payment.amountShekels} ש\"ח",
                                silverDateLabel(payment.createdAtMs)
                            ).filter { it.isNotBlank() }.joinToString(" · "),
                            color = c.mut,
                            fontSize = 14.sp,
                            lineHeight = 20.sp
                        )
                        ZixGlassButton(
                            text = "השלם רשומת מנוי",
                            onClick = { onDecide(payment, true) },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !isBusy,
                            useBackdrop = false
                        )
                    }
                }
            }
        }

        SettingsGroupCard(title = "הפניות אחרונות (${referrals.size})") {
            if (referrals.isEmpty()) {
                Text(
                    text = "עדיין אין הפניות.",
                    color = c.mut,
                    fontSize = 15.sp
                )
            }
            referrals.forEachIndexed { index, referral ->
                if (index > 0) {
                    HorizontalDivider(color = c.line)
                }
                val referrerName = users
                    .firstOrNull { it.telegramUserId == referral.referrerTelegramUserId }
                    ?.displayName
                    ?.takeIf { it.isNotBlank() }
                    ?: referral.referrerTelegramUserId.toString()
                val friendName = referral.friendDisplayName
                    .ifBlank { referral.friendTelegramUserId.toString() }
                Column(
                    modifier = Modifier.padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "$friendName ← $referrerName",
                        color = c.ink,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = listOf(
                            "חבר ${referral.friendTelegramUserId}",
                            "מפנה ${referral.referrerTelegramUserId}",
                            silverDateLabel(referral.createdAtMs)
                        ).filter { it.isNotBlank() }.joinToString(" · "),
                        color = c.mut,
                        fontSize = 13.sp
                    )
                }
            }
        }

        SettingsGroupCard(title = "משתמשי כסף (${users.size})") {
            if (users.isEmpty()) {
                Text(
                    text = "עדיין אין משתמשי כסף רשומים.",
                    color = c.mut,
                    fontSize = 15.sp
                )
            }
            users.forEachIndexed { index, user ->
                if (index > 0) {
                    HorizontalDivider(color = c.line)
                }
                Column(
                    modifier = Modifier.padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = user.displayName.ifBlank { "משתמש ${user.telegramUserId}" },
                        color = c.ink,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = listOf(
                            user.username.takeIf { it.isNotBlank() }?.let { "@$it" } ?: "",
                            user.phoneMasked,
                            if (user.code.isNotBlank()) "קוד ${user.code}" else "",
                            "חברים ${user.referralCount}",
                            silverAccessLabel(user.access),
                            if (user.referredByCode.isNotBlank()) {
                                "הגיע דרך ${user.referredByCode}"
                            } else {
                                ""
                            }
                        ).filter { it.isNotBlank() }.joinToString(" · "),
                        color = c.mut,
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )
                }
            }
        }
    }
}

private fun silverMethodLabel(method: String): String = when (method.lowercase()) {
    "bit" -> "ביט"
    "paybox" -> "פייבוקס"
    else -> method
}

private fun silverAccessLabel(access: SilverAccess): String = when (access) {
    SilverAccess.NONE -> "בלי גישה"
    SilverAccess.REFERRALS -> "גישה מחברים"
    SilverAccess.PAID -> "גישה מתשלום"
    SilverAccess.GRANDFATHERED -> "גישת ותיק"
    SilverAccess.ADMIN -> "מנהל"
    SilverAccess.REVOKED -> "גישה בוטלה"
}

private fun silverDateLabel(createdAtMs: Long): String {
    if (createdAtMs <= 0L) return ""
    return SimpleDateFormat("dd/MM HH:mm", Locale.US).format(Date(createdAtMs))
}
