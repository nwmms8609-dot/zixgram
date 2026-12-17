package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.firebase.AppUpdateDoc
import com.example.data.tdlib.TdMessageFormatter
import com.example.ui.theme.LocalZixColors
import com.example.ui.theme.ZixDangerRed
import com.example.ui.theme.ZixSuccessGreen
import com.example.updates.UpdateDownloadState

@Composable
fun MandatoryUpdateOverlay(
    update: AppUpdateDoc,
    downloadState: UpdateDownloadState,
    onStartDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onRetryPendingInstall: (String) -> Unit,
    onOpenUnknownSourcesSettings: () -> Unit,
    onOpenExternalLink: (String) -> Unit
) {
    val c = LocalZixColors.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg.copy(alpha = 0.96f))
            .padding(24.dp)
            .testTag("mandatory_update_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(c.card)
                .border(1.dp, c.line, RoundedCornerShape(28.dp))
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(c.acs),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.SystemUpdate,
                    contentDescription = null,
                    tint = c.ac,
                    modifier = Modifier.size(34.dp)
                )
            }

            Text(
                text = "נדרש עדכון חובה ל-2ixgram",
                color = c.ink,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = "גרסה v${update.versionName} (בנייה ${update.versionCode})",
                color = c.ac,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            if (update.fileSizeBytes > 0L) {
                Text(
                    text = "גודל הורדה: ${TdMessageFormatter.formatFileSize(update.fileSizeBytes)}",
                    color = c.mut,
                    fontSize = 12.5.sp
                )
            }
            if (update.releaseNotes.isNotBlank()) {
                Text(
                    text = update.releaseNotes,
                    color = c.ink,
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp,
                    textAlign = TextAlign.Center
                )
            }

            when (downloadState) {
                is UpdateDownloadState.Downloading -> {
                    LinearProgressIndicator(
                        progress = { downloadState.progress },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "מוריד ${(downloadState.progress * 100).toInt()}% (${TdMessageFormatter.formatFileSize(downloadState.downloadedBytes)})",
                        color = c.ac,
                        fontSize = 13.sp
                    )
                    TextButton(onClick = onCancelDownload) {
                        Text("בטל הורדה", color = ZixDangerRed)
                    }
                }
                is UpdateDownloadState.NeedsInstallPermission -> {
                    Text(
                        text = "כדי להשלים את ההתקנה יש לאפשר \"התקנת יישומים לא מוכרים\" עבור 2ixgram.",
                        color = ZixDangerRed,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenUnknownSourcesSettings,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("פתח הגדרות", fontSize = 12.5.sp)
                        }
                        Button(
                            onClick = { onRetryPendingInstall(downloadState.apkFilePath) },
                            colors = ButtonDefaults.buttonColors(containerColor = c.ac),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("התקן עכשיו", color = Color.White, fontSize = 12.5.sp)
                        }
                    }
                }
                is UpdateDownloadState.Installing -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            color = c.ac,
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )
                        Text("מפעיל מתקין מערכת...", color = c.ac, fontSize = 13.5.sp)
                    }
                }
                is UpdateDownloadState.Success -> {
                    Text(
                        text = downloadState.message,
                        color = ZixSuccessGreen,
                        fontWeight = FontWeight.Bold
                    )
                }
                is UpdateDownloadState.Error -> {
                    Text(
                        text = downloadState.message,
                        color = ZixDangerRed,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = onStartDownload,
                        colors = ButtonDefaults.buttonColors(containerColor = c.ac),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("נסה שוב", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    if (update.apkUrl.isNotBlank()) {
                        TextButton(onClick = { onOpenExternalLink(update.apkUrl) }) {
                            Text("פתח קישור ישיר בדפדפן", color = c.ac)
                        }
                    }
                }
                UpdateDownloadState.Idle -> {
                    Button(
                        onClick = onStartDownload,
                        colors = ButtonDefaults.buttonColors(containerColor = c.ac),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("mandatory_update_download_button")
                    ) {
                        Text("הורד והתקן עכשיו", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    if (update.apkUrl.isNotBlank()) {
                        TextButton(onClick = { onOpenExternalLink(update.apkUrl) }) {
                            Text("פתח קישור הורדה בדפדפן", color = c.mut, fontSize = 12.5.sp)
                        }
                    }
                }
            }
        }
    }
}
