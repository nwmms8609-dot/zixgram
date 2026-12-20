package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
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
import androidx.compose.ui.window.Dialog
import com.example.data.firebase.AppUpdateDoc
import com.example.data.tdlib.TdMessageFormatter
import com.example.ui.components.ZixGlassButton
import com.example.ui.components.ZixGlassButtonStyle
import com.example.ui.theme.LocalZixColors
import com.example.ui.theme.ZixDangerRed
import com.example.ui.theme.ZixSuccessGreen
import com.example.updates.UpdateDownloadState

/**
 * Optional (non-mandatory) update prompt shown at app start (4.9).
 *
 * Before this, a `mandatory=false` update was only visible under
 * About -> Check for update, so users never saw it. "Later" (or
 * dismissing the dialog) is remembered for this exact versionCode
 * by the caller; the next release prompts again. Mandatory updates
 * keep using the blocking [MandatoryUpdateOverlay] and never reach
 * this dialog.
 */
@Composable
fun OptionalUpdateDialog(
    update: AppUpdateDoc,
    downloadState: UpdateDownloadState,
    onUpdateNow: () -> Unit,
    onLater: () -> Unit,
    onCancelDownload: () -> Unit,
    onRetryPendingInstall: (String) -> Unit,
    onOpenUnknownSourcesSettings: () -> Unit,
    onOpenExternalLink: (String) -> Unit
) {
    val c = LocalZixColors.current
    val busy = downloadState is UpdateDownloadState.Downloading ||
        downloadState is UpdateDownloadState.Installing
    Dialog(onDismissRequest = { if (!busy) onLater() }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(c.card)
                .border(1.dp, c.line, RoundedCornerShape(28.dp))
                .padding(22.dp)
                .testTag("optional_update_dialog"),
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
                text = "גרסה חדשה זמינה ל-2ixgram",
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
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .heightIn(max = 220.dp)
                        .verticalScroll(rememberScrollState())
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
                    ZixGlassButton(
                        onClick = onCancelDownload,
                        style = ZixGlassButtonStyle.Regular,
                        useBackdrop = false
                    ) {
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
                        ZixGlassButton(
                            onClick = onOpenUnknownSourcesSettings,
                            modifier = Modifier.weight(1f),
                            style = ZixGlassButtonStyle.Regular,
                            useBackdrop = false
                        ) {
                            Text("פתח הגדרות", color = c.ink, fontSize = 12.5.sp)
                        }
                        ZixGlassButton(
                            onClick = { onRetryPendingInstall(downloadState.apkFilePath) },
                            modifier = Modifier.weight(1f),
                            style = ZixGlassButtonStyle.Accent,
                            useBackdrop = false
                        ) {
                            Text("התקן עכשיו", color = Color.White, fontSize = 12.5.sp)
                        }
                    }
                    ZixGlassButton(
                        text = "אחר כך",
                        onClick = onLater,
                        style = ZixGlassButtonStyle.Regular,
                        useBackdrop = false
                    )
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
                    ZixGlassButton(
                        text = "סגור",
                        onClick = onLater,
                        style = ZixGlassButtonStyle.Regular,
                        useBackdrop = false
                    )
                }
                is UpdateDownloadState.Error -> {
                    Text(
                        text = downloadState.message,
                        color = ZixDangerRed,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ZixGlassButton(
                            text = "אחר כך",
                            onClick = onLater,
                            modifier = Modifier.weight(1f).height(48.dp),
                            style = ZixGlassButtonStyle.Regular,
                            useBackdrop = false
                        )
                        ZixGlassButton(
                            text = "נסה שוב",
                            onClick = onUpdateNow,
                            modifier = Modifier.weight(1f).height(48.dp),
                            style = ZixGlassButtonStyle.Accent,
                            useBackdrop = false
                        )
                    }
                    if (update.apkUrl.isNotBlank()) {
                        ZixGlassButton(
                            text = "פתח קישור ישיר בדפדפן",
                            onClick = { onOpenExternalLink(update.apkUrl) },
                            style = ZixGlassButtonStyle.Regular,
                            useBackdrop = false
                        )
                    }
                }
                UpdateDownloadState.Idle -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ZixGlassButton(
                            text = "אחר כך",
                            onClick = onLater,
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("optional_update_later_button"),
                            style = ZixGlassButtonStyle.Regular,
                            useBackdrop = false
                        )
                        ZixGlassButton(
                            text = "עדכן עכשיו",
                            onClick = onUpdateNow,
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("optional_update_now_button"),
                            style = ZixGlassButtonStyle.Accent,
                            useBackdrop = false
                        )
                    }
                    if (update.apkUrl.isNotBlank()) {
                        ZixGlassButton(
                            text = "פתח קישור הורדה בדפדפן",
                            onClick = { onOpenExternalLink(update.apkUrl) },
                            style = ZixGlassButtonStyle.Regular,
                            useBackdrop = false
                        )
                    }
                }
            }
        }
    }
}
