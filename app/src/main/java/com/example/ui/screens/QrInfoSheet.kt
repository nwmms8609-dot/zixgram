package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.tdlib.ProfileUi
import com.example.ui.components.QrCodeCard
import com.example.ui.components.ZixAnim
import com.example.ui.theme.LocalZixColors

@Composable
fun QrInfoSheet(
    visible: Boolean,
    profile: ProfileUi,
    glassEnabled: Boolean,
    onOpenScanner: () -> Unit = {},
    onDismiss: () -> Unit,
    animationsEnabled: Boolean = true
) {
    BackHandler(enabled = visible) { onDismiss() }

    val c = LocalZixColors.current
    val qrTarget = if (profile.username.isNotBlank()) {
        "https://t.me/${profile.username}"
    } else if (profile.phone.isNotBlank()) {
        "tel:${profile.phone}"
    } else {
        "zixgram://user/${profile.userId}"
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(ZixAnim.SheetDurationMs, easing = ZixAnim.Decelerate)),
            exit = fadeOut(tween(ZixAnim.SheetDurationMs * 3 / 4, easing = ZixAnim.Decelerate))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x590A1423))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
            )
        }

        AnimatedVisibility(
            visible = visible,
            enter = ZixAnim.sheetEnter(animationsEnabled),
            exit = ZixAnim.sheetExit(animationsEnabled),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            val sheetShape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
            Column(
                modifier = Modifier
                    .widthIn(max = 480.dp)
                    .fillMaxWidth()
                    .clip(sheetShape)
                    .background(c.card)
                    .border(1.dp, c.line, sheetShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .navigationBarsPadding()
                    .padding(horizontal = 22.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .width(40.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(c.line)
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "כרטיס 2ixgram וחיבור",
                    color = c.ink,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (profile.username.isNotBlank()) {
                        "סרקו את הקוד לפתיחת פרופיל (@${profile.username}), או סרקו קוד ממכשיר שולחני לקישור."
                    } else {
                        "המכשיר מחובר לחשבון הטלגרם הפעיל."
                    },
                    color = c.mut,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(14.dp))
                QrCodeCard(content = qrTarget, sizeDp = 200.dp)
                Spacer(modifier = Modifier.height(14.dp))
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onOpenScanner()
                    },
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .testTag("qr_sheet_open_scanner_button")
                ) {
                    Text("קשר מכשיר שולחני (סריקת QR)", color = c.ac, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(22.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = c.ac,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .testTag("qr_sheet_close_button")
                ) {
                    Text("סגור", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
