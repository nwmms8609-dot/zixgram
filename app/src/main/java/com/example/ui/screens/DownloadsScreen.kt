package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.downloads.DownloadPriority
import com.example.data.downloads.DownloadQueueLogic
import com.example.data.downloads.DownloadStatus
import com.example.data.downloads.ManagedDownload
import com.example.ui.components.ZixGlassChip
import com.example.ui.components.ZixGlassIconButton
import com.example.ui.theme.LocalZixColors
import com.example.ui.theme.ZixDangerRed
import com.example.ui.theme.ZixSuccessGreen

/**
 * Managed downloads list (triplet 1): progress, pause/resume, priority
 * (tap the chip to cycle LOW -> NORMAL -> HIGH) and save-to-device for
 * completed files. Stateless — wire [downloads] from
 * TdLibRepository.downloads (via the ViewModel) and the callbacks to the
 * matching TdLibRepository managed-download functions.
 */
@Composable
fun DownloadsScreen(
    downloads: List<ManagedDownload>,
    onBack: () -> Unit,
    onPause: (Int) -> Unit,
    onResume: (Int) -> Unit,
    onCyclePriority: (Int) -> Unit,
    onSaveToDevice: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    onClearCompleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val c = LocalZixColors.current
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val activeCount = downloads.count { it.status == DownloadStatus.DOWNLOADING }
    val queuedCount = downloads.count { it.status == DownloadStatus.QUEUED }
    val hasCompleted = downloads.any { it.status == DownloadStatus.COMPLETED }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(c.bg)
            .padding(top = statusTop)
            .testTag("downloads_screen")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ZixGlassIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "חזרה",
                onClick = onBack
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "הורדות",
                    color = c.ink,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(
                    text = when {
                        downloads.isEmpty() -> "אין הורדות"
                        activeCount > 0 && queuedCount > 0 ->
                            "מוריד $activeCount · ממתין $queuedCount בתור"
                        activeCount > 0 -> "מוריד $activeCount"
                        queuedCount > 0 -> "ממתין $queuedCount בתור"
                        else -> "${downloads.size} קבצים"
                    },
                    color = c.mut,
                    fontSize = 13.sp,
                    maxLines = 1
                )
            }
            if (hasCompleted) {
                ZixGlassChip(
                    text = "נקה שהושלמו",
                    selected = false,
                    onClick = onClearCompleted
                )
            }
        }

        if (downloads.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = navBottom),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        tint = c.mut,
                        modifier = Modifier.size(52.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "אין הורדות עדיין",
                        color = c.ink,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "קבצים שתוריד מצ'אט יופיעו כאן,\nעם אפשרות להשהות ולהמשיך מאותו מקום",
                        color = c.mut,
                        fontSize = 14.sp
                    )
                }
            }
            return@Column
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 12.dp,
                end = 12.dp,
                top = 4.dp,
                bottom = navBottom + 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(downloads, key = { it.fileId }) { download ->
                DownloadRow(
                    download = download,
                    onPause = { onPause(download.fileId) },
                    onResume = { onResume(download.fileId) },
                    onCyclePriority = { onCyclePriority(download.fileId) },
                    onSaveToDevice = { onSaveToDevice(download.fileId) },
                    onRemove = { onRemove(download.fileId) }
                )
            }
        }
    }
}

@Composable
private fun DownloadRow(
    download: ManagedDownload,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCyclePriority: () -> Unit,
    onSaveToDevice: () -> Unit,
    onRemove: () -> Unit
) {
    val c = LocalZixColors.current
    val percent = (download.progressFraction * 100).toInt()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(c.card)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("download_row_${download.fileId}")
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(c.acs),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = downloadIcon(download),
                    contentDescription = null,
                    tint = c.ac,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = download.fileName.ifBlank { "קובץ" },
                    color = c.ink,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val subtitle = buildString {
                    if (download.chatTitle.isNotBlank()) append(download.chatTitle)
                    if (download.totalBytes > 0L) {
                        if (isNotEmpty()) append(" · ")
                        append(DownloadQueueLogic.formatBytes(download.downloadedBytes))
                        append(" / ")
                        append(DownloadQueueLogic.formatBytes(download.totalBytes))
                    }
                }
                if (subtitle.isNotEmpty()) {
                    Text(
                        text = subtitle,
                        color = c.mut,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = statusLabel(download, percent),
                    color = statusColor(download),
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            ZixGlassIconButton(
                icon = Icons.Rounded.Close,
                contentDescription = "הסר מהרשימה",
                onClick = onRemove
            )
        }

        if (download.status != DownloadStatus.COMPLETED) {
            Spacer(Modifier.height(10.dp))
            // Progress track (plain layout, not a Material control).
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(c.line)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(download.progressFraction.coerceIn(0f, 1f))
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(
                            if (download.status == DownloadStatus.FAILED) {
                                ZixDangerRed
                            } else {
                                c.ac
                            }
                        )
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when (download.status) {
                DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED -> {
                    ZixGlassChip(
                        text = "השהה",
                        selected = false,
                        onClick = onPause,
                        icon = Icons.Rounded.Pause
                    )
                }
                DownloadStatus.PAUSED, DownloadStatus.CANCELLED -> {
                    ZixGlassChip(
                        text = "המשך",
                        selected = true,
                        onClick = onResume,
                        icon = Icons.Rounded.PlayArrow
                    )
                }
                DownloadStatus.FAILED -> {
                    ZixGlassChip(
                        text = "נסה שוב",
                        selected = true,
                        onClick = onResume,
                        icon = Icons.Rounded.Refresh
                    )
                }
                DownloadStatus.COMPLETED -> {
                    ZixGlassChip(
                        text = "שמור למכשיר",
                        selected = true,
                        onClick = onSaveToDevice,
                        icon = Icons.Rounded.SaveAlt
                    )
                }
            }
            if (download.status != DownloadStatus.COMPLETED) {
                ZixGlassChip(
                    text = "עדיפות: ${download.priority.label}",
                    selected = download.priority == DownloadPriority.HIGH,
                    onClick = onCyclePriority
                )
            }
        }
    }
}

private fun downloadIcon(download: ManagedDownload): ImageVector = when {
    download.status == DownloadStatus.COMPLETED -> Icons.Rounded.CheckCircle
    download.mimeType.startsWith("image/") -> Icons.Rounded.Image
    download.mimeType.startsWith("video/") -> Icons.Rounded.Videocam
    download.mimeType.startsWith("audio/") -> Icons.Rounded.MusicNote
    else -> Icons.Rounded.Description
}

private fun statusLabel(download: ManagedDownload, percent: Int): String =
    when (download.status) {
        DownloadStatus.DOWNLOADING ->
            if (download.totalBytes > 0L) "מוריד… $percent%" else "מוריד…"
        DownloadStatus.QUEUED -> "ממתין בתור"
        DownloadStatus.PAUSED ->
            if (download.totalBytes > 0L) "מושהה · $percent%" else "מושהה"
        DownloadStatus.COMPLETED -> "הושלם"
        DownloadStatus.FAILED -> download.errorMessage?.takeIf { it.isNotBlank() }
            ?: "ההורדה נכשלה"
        DownloadStatus.CANCELLED -> "בוטל"
    }

@Composable
private fun statusColor(download: ManagedDownload): Color {
    val c = LocalZixColors.current
    return when (download.status) {
        DownloadStatus.COMPLETED -> ZixSuccessGreen
        DownloadStatus.FAILED -> ZixDangerRed
        DownloadStatus.DOWNLOADING -> c.ac
        else -> c.mut
    }
}
