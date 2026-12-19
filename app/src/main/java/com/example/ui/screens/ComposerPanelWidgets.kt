package com.example.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.GifBox
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.LooksOne
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ScheduleSend
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ZixImageRequests
import com.example.data.tdlib.ChatPermissionsUi
import com.example.data.tdlib.ContactUi
import com.example.data.tdlib.PendingAttachmentKind
import com.example.data.tdlib.QueuedAttachment
import com.example.data.tdlib.SavedGifUi
import com.example.data.tdlib.StickerSetUi
import com.example.data.tdlib.StickerUi
import com.example.data.tdlib.TdMessageFormatter
import com.example.ui.components.ZixAvatar
import com.example.ui.components.zixRipple
import com.example.ui.components.ZixBackdropState
import com.example.ui.components.zixGlass
import com.example.ui.theme.LocalZixColors
import com.example.ui.theme.ZixSelectedTextDark
import com.example.ui.theme.ZixAccentBlue
import com.example.ui.theme.ZixAmber
import com.example.ui.theme.ZixIndigo
import com.example.ui.theme.ZixPurple
import com.example.ui.theme.ZixSuccessGreen
import com.example.ui.theme.ZixTeal
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val builtInEmojis = listOf(
    "😀", "😂", "🥹", "😍", "🥰", "😎", "🤩", "🤔",
    "😅", "😭", "🙏", "👍", "👎", "👏", "🔥", "❤️",
    "💔", "🎉", "✨", "💯", "👌", "🤝", "🫶", "🚀",
    "⚡", "☕", "🍕", "🎵", "📸", "📍", "✅", "❌"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttachMenuBottomSheet(
    permissions: ChatPermissionsUi = ChatPermissionsUi(),
    onDismiss: () -> Unit,
    onPickGallery: () -> Unit,
    onTakePhoto: () -> Unit,
    onRecordVideoNote: () -> Unit,
    onPickFile: () -> Unit,
    onSendLocation: () -> Unit,
    onPickContact: () -> Unit
) {
    val c = LocalZixColors.current
    val allowGallery = permissions.canSendPhotos || permissions.canSendVideos || permissions.canSendDocuments
    val allowCamera = permissions.canSendPhotos
    val allowVideoNote = permissions.canSendVideoNotes
    val allowFile = permissions.canSendDocuments || permissions.canSendAudios
    val allowBasic = permissions.canSendBasicMessages

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = c.card.copy(alpha = 0.92f),
        scrimColor = Color.Black.copy(alpha = 0.45f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "צירוף מדיה ותוכן",
                color = c.ink,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            if (allowGallery || allowCamera || allowVideoNote) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    if (allowGallery) {
                        AttachOptionTile(Icons.Rounded.Image, "גלריה", ZixAccentBlue, "attach_gallery") {
                            onDismiss()
                            onPickGallery()
                        }
                    }
                    if (allowCamera) {
                        AttachOptionTile(Icons.Rounded.CameraAlt, "מצלמה", ZixAmber, "attach_camera") {
                            onDismiss()
                            onTakePhoto()
                        }
                    }
                    if (allowVideoNote) {
                        AttachOptionTile(Icons.Rounded.Videocam, "וידאו עגול", ZixPurple, "attach_videonote") {
                            onDismiss()
                            onRecordVideoNote()
                        }
                    }
                }
            }
            if (allowFile || allowBasic) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    if (allowFile) {
                        AttachOptionTile(Icons.Rounded.Description, "קובץ", ZixIndigo, "attach_file") {
                            onDismiss()
                            onPickFile()
                        }
                    }
                    if (allowBasic) {
                        AttachOptionTile(Icons.Rounded.LocationOn, "מיקום", ZixSuccessGreen, "attach_location") {
                            onDismiss()
                            onSendLocation()
                        }
                        AttachOptionTile(Icons.Rounded.Person, "איש קשר", ZixTeal, "attach_contact") {
                            onDismiss()
                            onPickContact()
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun AttachOptionTile(
    icon: ImageVector,
    label: String,
    color: Color,
    tag: String,
    onClick: () -> Unit
) {
    val c = LocalZixColors.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = zixRipple(c.ink.copy(alpha = 0.10f)), onClick = onClick)
            .padding(10.dp)
            .testTag(tag)
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(color),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(26.dp))
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(text = label, color = c.ink, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AttachmentSendDialog(
    attachment: QueuedAttachment,
    isPrivateChat: Boolean = false,
    onDismiss: () -> Unit,
    onConfirmSend: (caption: String, sendAsFile: Boolean, silent: Boolean, scheduleEpochSec: Int, viewOnceTimerSec: Int?) -> Unit
) {
    val c = LocalZixColors.current
    val context = LocalContext.current
    var caption by remember { mutableStateOf("") }
    var sendAsFile by remember { mutableStateOf(attachment.kind == PendingAttachmentKind.DOCUMENT) }
    var silent by remember { mutableStateOf(false) }
    var isViewOnce by remember { mutableStateOf(false) }
    var timerSec by remember { mutableIntStateOf(0) } // 0 = immediate view-once, >0 = timer
    var schedulePresetIdx by remember { mutableIntStateOf(0) }
    var customEpochSec by remember { mutableIntStateOf(0) }
    val supportsViewOnce = isPrivateChat && (
        attachment.kind == PendingAttachmentKind.PHOTO ||
            attachment.kind == PendingAttachmentKind.VIDEO ||
            attachment.kind == PendingAttachmentKind.VIDEO_NOTE
        )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.card.copy(alpha = 0.92f),
        title = {
            Text(
                text = when (attachment.kind) {
                    PendingAttachmentKind.PHOTO -> "שליחת תמונה"
                    PendingAttachmentKind.VIDEO -> "שליחת סרטון"
                    PendingAttachmentKind.VIDEO_NOTE -> "שליחת הודעת וידאו עגולה"
                    PendingAttachmentKind.AUDIO -> "שליחת שמע"
                    PendingAttachmentKind.DOCUMENT -> "שליחת קובץ"
                },
                color = c.ink,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val photoThumbReq = remember(attachment.localPath, attachment.kind) {
                    if (attachment.kind == PendingAttachmentKind.PHOTO) {
                        ZixImageRequests.thumbnail(context, attachment.localPath, 640)
                    } else null
                }
                if (photoThumbReq != null) {
                    AsyncImage(
                        model = photoThumbReq,
                        contentDescription = attachment.displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(c.acs)
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (attachment.kind == PendingAttachmentKind.VIDEO_NOTE) Icons.Rounded.Videocam else Icons.Rounded.Description,
                            contentDescription = null,
                            tint = c.ac
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (attachment.kind == PendingAttachmentKind.VIDEO_NOTE) {
                                    "הודעת וידאו עגולה (${TdMessageFormatter.formatDuration(attachment.durationSec)})"
                                } else {
                                    attachment.displayName
                                },
                                color = c.ink,
                                fontSize = 13.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (attachment.fileSize > 0L) {
                                Text(
                                    text = TdMessageFormatter.formatFileSize(attachment.fileSize),
                                    color = c.mut,
                                    fontSize = 11.5.sp
                                )
                            }
                        }
                    }
                }

                if (attachment.kind != PendingAttachmentKind.VIDEO_NOTE) {
                    OutlinedTextField(
                        value = caption,
                        onValueChange = { caption = it },
                        label = { Text("כיתוב להודעה (רשות)") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if ((attachment.kind == PendingAttachmentKind.PHOTO || attachment.kind == PendingAttachmentKind.VIDEO || attachment.kind == PendingAttachmentKind.AUDIO) && !isViewOnce) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { sendAsFile = !sendAsFile },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = sendAsFile,
                            onCheckedChange = { sendAsFile = it },
                            colors = CheckboxDefaults.colors(checkedColor = c.ac)
                        )
                        Text("שלח כקובץ (ללא דחיסה)", color = c.ink, fontSize = 14.sp)
                    }
                }

                if (supportsViewOnce) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isViewOnce) c.ac.copy(alpha = 0.14f) else Color.Transparent)
                            .clickable {
                                isViewOnce = !isViewOnce
                                if (isViewOnce) sendAsFile = false
                            }
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = isViewOnce,
                            onCheckedChange = {
                                isViewOnce = it
                                if (it) sendAsFile = false
                            },
                            colors = CheckboxDefaults.colors(checkedColor = c.ac),
                            modifier = Modifier.testTag("media_view_once_checkbox")
                        )
                        Icon(
                            imageVector = Icons.Rounded.LooksOne,
                            contentDescription = null,
                            tint = c.ac,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("חד-פעמי (ייעלם לאחר צפייה)", color = c.ink, fontSize = 13.5.sp)
                    }
                    if (isViewOnce && (attachment.kind == PendingAttachmentKind.PHOTO || attachment.kind == PendingAttachmentKind.VIDEO)) {
                        val timerOptions = listOf(0 to "מיידי (1x)", 3 to "3 שנ׳", 10 to "10 שנ׳", 30 to "30 שנ׳", 60 to "1 דק׳")
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            timerOptions.forEach { (sec, label) ->
                                FilterChip(
                                    selected = timerSec == sec,
                                    onClick = { timerSec = sec },
                                    label = { Text(label, fontSize = 11.5.sp) }
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { silent = !silent },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = silent,
                        onCheckedChange = { silent = it },
                        colors = CheckboxDefaults.colors(checkedColor = c.ac)
                    )
                    Text("שלח בשקט (ללא צליל התראה)", color = c.ink, fontSize = 14.sp)
                }

                ScheduleSelectorBlock(
                    selectedIdx = schedulePresetIdx,
                    customEpochSec = customEpochSec,
                    onSelectPreset = { schedulePresetIdx = it },
                    onPickCustom = {
                        pickCustomScheduleEpoch(context) { epoch ->
                            customEpochSec = epoch
                            schedulePresetIdx = 4
                        }
                    }
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val scheduleSec = if (schedulePresetIdx == 4) customEpochSec else computeScheduleEpoch(schedulePresetIdx)
                    val voSec = if (supportsViewOnce && isViewOnce) timerSec else null
                    onConfirmSend(caption, sendAsFile, silent, scheduleSec, voSec)
                }
            ) {
                Text("שלח", color = c.ac, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("ביטול", color = c.mut)
            }
        }
    )
}

@Composable
fun TextSendOptionsDialog(
    title: String = "אפשרויות שליחה",
    onDismiss: () -> Unit,
    onSendWithOptions: (silent: Boolean, scheduleEpochSec: Int) -> Unit
) {
    val c = LocalZixColors.current
    val context = LocalContext.current
    var silent by remember { mutableStateOf(false) }
    var scheduleIdx by remember { mutableIntStateOf(0) }
    var customEpochSec by remember { mutableIntStateOf(0) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.card.copy(alpha = 0.92f),
        title = { Text(title, color = c.ink, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { silent = !silent },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = silent,
                        onCheckedChange = { silent = it },
                        colors = CheckboxDefaults.colors(checkedColor = c.ac)
                    )
                    Text("שלח בשקט (ללא צליל התראה)", color = c.ink, fontSize = 14.sp)
                }
                ScheduleSelectorBlock(
                    selectedIdx = scheduleIdx,
                    customEpochSec = customEpochSec,
                    onSelectPreset = { scheduleIdx = it },
                    onPickCustom = {
                        pickCustomScheduleEpoch(context) { epoch ->
                            customEpochSec = epoch
                            scheduleIdx = 4
                        }
                    }
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val sec = if (scheduleIdx == 4) customEpochSec else computeScheduleEpoch(scheduleIdx)
                    onSendWithOptions(silent, sec)
                }
            ) {
                Icon(Icons.Rounded.ScheduleSend, contentDescription = null, tint = c.ac, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("שלח", color = c.ac, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("ביטול", color = c.mut) }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScheduleSelectorBlock(
    selectedIdx: Int,
    customEpochSec: Int,
    onSelectPreset: (Int) -> Unit,
    onPickCustom: () -> Unit
) {
    val c = LocalZixColors.current
    Text("תזמון שליחה", color = c.mut, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf("מיידי", "בעוד 10 דק׳", "בעוד שעה", "מחר 09:00").forEachIndexed { idx, label ->
            FilterChip(
                selected = selectedIdx == idx,
                onClick = { onSelectPreset(idx) },
                label = { Text(label, fontSize = 12.sp) }
            )
        }
        val customLabel = if (selectedIdx == 4 && customEpochSec > 0) {
            SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date(customEpochSec * 1000L))
        } else {
            "בחר תאריך ושעה..."
        }
        FilterChip(
            selected = selectedIdx == 4,
            onClick = onPickCustom,
            label = { Text(customLabel, fontSize = 12.sp) }
        )
    }
}

private fun pickCustomScheduleEpoch(
    context: android.content.Context,
    onPicked: (Int) -> Unit
) {
    val cal = Calendar.getInstance().apply { add(Calendar.MINUTE, 15) }
    DatePickerDialog(
        context,
        { _, year, month, dayOfMonth ->
            TimePickerDialog(
                context,
                { _, hour, minute ->
                    val chosen = Calendar.getInstance().apply {
                        set(year, month, dayOfMonth, hour, minute, 0)
                    }
                    val minEpoch = (System.currentTimeMillis() / 1000L + 60L).toInt()
                    onPicked((chosen.timeInMillis / 1000L).toInt().coerceAtLeast(minEpoch))
                },
                cal.get(Calendar.HOUR_OF_DAY),
                cal.get(Calendar.MINUTE),
                true
            ).show()
        },
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH),
        cal.get(Calendar.DAY_OF_MONTH)
    ).apply {
        datePicker.minDate = System.currentTimeMillis() - 1000L
    }.show()
}

@Composable
fun VoiceAmplitudeBars(
    bars: List<Int>,
    progressFraction: Float = 1f,
    activeColor: Color,
    inactiveColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val count = 28
        val step = size.width / count
        for (i in 0 until count) {
            val sample = if (bars.isEmpty()) {
                4
            } else {
                val src = (i * bars.size / count).coerceIn(0, bars.lastIndex)
                bars[src].coerceIn(2, 31)
            }
            val frac = sample / 31f
            val h = (size.height * (0.18f + frac * 0.78f)).coerceAtLeast(4f)
            val x = i * step + step / 2f
            val yTop = (size.height - h) / 2f
            val played = (i.toFloat() / count) <= progressFraction
            drawLine(
                color = if (played) activeColor else inactiveColor,
                start = Offset(x, yTop),
                end = Offset(x, yTop + h),
                strokeWidth = (step * 0.5f).coerceAtLeast(2.5f),
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun ContactPickerDialog(
    contacts: List<ContactUi>,
    onDismiss: () -> Unit,
    onSelectContact: (ContactUi) -> Unit
) {
    val c = LocalZixColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.card.copy(alpha = 0.92f),
        title = { Text("שיתוף איש קשר", color = c.ink, fontWeight = FontWeight.Bold) },
        text = {
            if (contacts.isEmpty()) {
                Text("לא נמצאו אנשי קשר זמינים", color = c.mut)
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 340.dp)) {
                    items(contacts, key = { it.userId }, contentType = { "contact" }) { contact ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = zixRipple(c.ink.copy(alpha = 0.10f))) { onSelectContact(contact) }
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ZixAvatar(
                                title = contact.fullName,
                                initials = contact.initials,
                                avatarPath = contact.avatarPath,
                                colorIndex = contact.avatarColorIndex,
                                size = 38.dp,
                                fontSizeSp = 15
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(contact.fullName, color = c.ink, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
                                if (contact.phone.isNotBlank()) {
                                    Text(contact.phone, color = c.mut, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("סגור", color = c.ac) }
        }
    )
}

@Composable
fun EmojiStickerGifPanel(
    stickerSets: List<StickerSetUi>,
    savedGifs: List<SavedGifUi>,
    allowTextEmoji: Boolean = true,
    allowStickersAndGifs: Boolean = true,
    initialTab: Int? = null,
    initialStickerSetIdx: Int = 0,
    onPickEmoji: (String) -> Unit,
    onPickSticker: (StickerUi) -> Unit,
    onPickGif: (SavedGifUi) -> Unit,
    backdrop: ZixBackdropState? = null
) {
    val c = LocalZixColors.current
    var activeTab by remember(allowTextEmoji, allowStickersAndGifs, initialTab) {
        mutableIntStateOf(
            initialTab ?: if (allowTextEmoji) 0 else if (allowStickersAndGifs) 1 else 0
        )
    } // 0=Emoji, 1=Stickers, 2=GIFs
    var selectedSetIdx by remember(initialStickerSetIdx, stickerSets.size) {
        mutableIntStateOf(initialStickerSetIdx.coerceIn(0, (stickerSets.size - 1).coerceAtLeast(0)))
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(250.dp)
            .zixGlass(
                shape = RoundedCornerShape(24.dp),
                tint = if (c.isDark) Color(0xFF1C2733).copy(alpha = 0.58f)
                else Color.White.copy(alpha = 0.52f),
                useBackdrop = true,
                backdrop = backdrop,
                sheenAlpha = if (c.isDark) 0.14f else 0.35f,
                rimAlpha = if (c.isDark) 0.34f else 0.65f
            )
            .padding(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (allowTextEmoji) {
                PanelTabPill(Icons.Rounded.EmojiEmotions, "אמוג׳י", activeTab == 0) { activeTab = 0 }
            }
            if (allowStickersAndGifs) {
                PanelTabPill(Icons.Rounded.AlternateEmail, "מדבקות", activeTab == 1) { activeTab = 1 }
                PanelTabPill(Icons.Rounded.GifBox, "GIFs", activeTab == 2) { activeTab = 2 }
            }
        }

        when (activeTab) {
            0 -> {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(8),
                    contentPadding = PaddingValues(4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(builtInEmojis, key = { it }) { emoji ->
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = zixRipple(c.ink.copy(alpha = 0.10f))) { onPickEmoji(emoji) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = emoji, fontSize = 24.sp)
                        }
                    }
                }
            }
            1 -> {
                if (stickerSets.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        Text("אין חבילות מדבקות מותקנות", color = c.mut, fontSize = 13.5.sp)
                    }
                } else {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(bottom = 6.dp)
                    ) {
                        items(stickerSets.indices.toList(), key = { it }, contentType = { "sticker_set" }) { idx ->
                            val set = stickerSets[idx]
                            val sel = idx == selectedSetIdx
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (sel) c.acs else Color.Transparent)
                                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = zixRipple(c.ink.copy(alpha = 0.10f))) { selectedSetIdx = idx }
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = set.title,
                                    color = if (sel) (if (c.isDark) ZixSelectedTextDark else c.ac) else c.mut,
                                    fontSize = 12.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    val activeStickers = stickerSets.getOrNull(selectedSetIdx)?.stickers.orEmpty()
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(4),
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(activeStickers, key = { it.id }, contentType = { "sticker" }) { st ->
                            val context = LocalContext.current
                            val stickerReq = remember(st.localPath, st.thumbPath) {
                                val path = st.localPath?.takeIf { it.isNotBlank() }
                                    ?: st.thumbPath?.takeIf { it.isNotBlank() }
                                if (path != null && (path.endsWith(".webp", true) || path.endsWith(".png", true))) {
                                    ZixImageRequests.thumbnail(context, path, 160)
                                } else null
                            }
                            Box(
                                modifier = Modifier
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(c.bg)
                                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = zixRipple(c.ink.copy(alpha = 0.10f))) { onPickSticker(st) },
                                contentAlignment = Alignment.Center
                            ) {
                                if (stickerReq != null) {
                                    AsyncImage(
                                        model = stickerReq,
                                        contentDescription = st.emoji,
                                        modifier = Modifier.size(60.dp)
                                    )
                                } else {
                                    Text(text = st.emoji.ifBlank { "🎨" }, fontSize = 32.sp)
                                }
                            }
                        }
                    }
                }
            }
            2 -> {
                if (savedGifs.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        Text("אין קובצי GIF שמורים בחשבון", color = c.mut, fontSize = 13.5.sp)
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        itemsIndexed(savedGifs, key = { index, gif -> "gif_${gif.fileId}_$index" }, contentType = { _, _ -> "gif" }) { _, gif ->
                            val context = LocalContext.current
                            val thumbReq = remember(gif.thumbPath) {
                                val p = gif.thumbPath?.takeIf { it.isNotBlank() }
                                if (p != null) ZixImageRequests.thumbnail(context, p, 240) else null
                            }
                            Box(
                                modifier = Modifier
                                    .aspectRatio(1.2f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(c.bg)
                                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = zixRipple(c.ink.copy(alpha = 0.10f))) { onPickGif(gif) },
                                contentAlignment = Alignment.Center
                            ) {
                                if (thumbReq != null) {
                                    AsyncImage(
                                        model = thumbReq,
                                        contentDescription = "GIF",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                } else {
                                    Text("GIF", color = c.ac, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PanelTabPill(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val c = LocalZixColors.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) c.acs else Color.Transparent)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = zixRipple(c.ink.copy(alpha = 0.10f)), onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        val pillColor = if (selected) (if (c.isDark) ZixSelectedTextDark else c.ac) else c.mut
        Icon(icon, contentDescription = null, tint = pillColor, modifier = Modifier.size(16.dp))
        Text(label, color = pillColor, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
    }
}

private fun computeScheduleEpoch(presetIdx: Int): Int {
    val nowSec = (System.currentTimeMillis() / 1000L).toInt()
    return when (presetIdx) {
        1 -> nowSec + 600
        2 -> nowSec + 3600
        3 -> {
            val cal = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, 1)
                set(Calendar.HOUR_OF_DAY, 9)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
            }
            (cal.timeInMillis / 1000L).toInt()
        }
        else -> 0
    }
}
