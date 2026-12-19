package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.ZixGlassButton
import com.example.ui.components.ZixGlassButtonStyle
import com.example.ui.theme.LocalZixColors
import com.example.ui.theme.ZixDangerRed

@Composable
fun ReportingConsentDialog(
    initialEmail: String,
    isBusy: Boolean,
    errorMessage: String?,
    onApprove: (email: String) -> Unit,
    onDecline: () -> Unit,
    @Suppress("UNUSED_PARAMETER") animationsEnabled: Boolean = true
) {
    val c = LocalZixColors.current
    var email by remember(initialEmail) { mutableStateOf(initialEmail) }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDecline() },
        containerColor = c.card,
        shape = RoundedCornerShape(28.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(c.acs),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PrivacyTip,
                        contentDescription = null,
                        tint = c.ac,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = "דיווח שימוש ועדכונים ל-Zix",
                    color = c.ink,
                    fontSize = 17.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "כדי לעזור לצוות Zix לשפר את האפליקציה ולשלוח עדכונים חשובים, 2ixgram מדווחת ל-Zix אך ורק את הפרטים הבאים:",
                    color = c.ink,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(c.acs.copy(alpha = 0.6f))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text("• מזהה משתמש בטלגרם (User ID)", color = c.ink, fontSize = 12.5.sp)
                    Text("• שם תצוגה ושם משתמש (@username)", color = c.ink, fontSize = 12.5.sp)
                    Text("• גרסת אפליקציה וזמן חיבור אחרון (lastSeen)", color = c.ink, fontSize = 12.5.sp)
                    Text("• אסימון התראות (Push Token)", color = c.ink, fontSize = 12.5.sp)
                }
                Text(
                    text = "תוכן הודעות, אנשי קשר ומספרי טלפון אינם מועלים ל-Zix לעולם. תוכל לשנות בחירה זו בכל עת תחת הגדרות ← פרטיות ואבטחה.",
                    color = c.mut,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("מייל לעדכונים (אופציונלי)") },
                    singleLine = true,
                    enabled = !isBusy,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("consent_email_input")
                )
                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage,
                        color = ZixDangerRed,
                        fontSize = 12.sp,
                        modifier = Modifier.testTag("consent_error_text")
                    )
                }
            }
        },
        confirmButton = {
            ZixGlassButton(
                onClick = { onApprove(email.trim()) },
                modifier = Modifier.testTag("consent_approve_button"),
                enabled = !isBusy,
                style = ZixGlassButtonStyle.Accent,
                useBackdrop = false
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        color = Color.White,
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text("אישור", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            ZixGlassButton(
                text = "לא עכשיו",
                onClick = onDecline,
                modifier = Modifier.testTag("consent_decline_button"),
                enabled = !isBusy,
                style = ZixGlassButtonStyle.Regular,
                useBackdrop = false
            )
        }
    )
}
