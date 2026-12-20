package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.ZixGlassButton
import com.example.ui.components.ZixGlassButtonStyle
import com.example.ui.theme.LocalZixColors
import com.example.ui.theme.ZixDangerRed

/**
 * Mandatory quick Google connection. Shown after Telegram login to
 * everyone (existing, referred and new users alike) until a real
 * Google account with an email is connected; the app cannot be used
 * before that. The connected email registers the user in Firestore
 * so the admin panel can see them.
 */
@Composable
fun GoogleGateScreen(
    busy: Boolean,
    errorMessage: String?,
    onConnectGoogle: () -> Unit
) {
    val c = LocalZixColors.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "חיבור גוגל מהיר",
            color = c.ink,
            fontSize = 28.sp,
            lineHeight = 34.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "שלום, אנחנו מצטערים. החובה מעכשיו להוסיף חיבור גוגל מהיר, " +
                "כי אחרת לא נוכל לתת לכם עדכונים, לשפר את האפליקציה " +
                "ולהתקשר איתכם כמו שצריך. תודה.",
            color = c.mut,
            fontSize = 16.sp,
            lineHeight = 23.sp,
            modifier = Modifier.testTag("google_gate_reason")
        )
        if (!errorMessage.isNullOrBlank()) {
            Text(text = errorMessage, color = ZixDangerRed, fontSize = 13.5.sp)
        }
        if (busy) {
            CircularProgressIndicator(color = c.ac)
        }
        ZixGlassButton(
            text = if (busy) "מתחבר…" else "חיבור גוגל מהיר",
            onClick = onConnectGoogle,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("google_gate_connect_button"),
            enabled = !busy,
            style = ZixGlassButtonStyle.Accent
        )
    }
}
