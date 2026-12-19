package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.tdlib.ChatEventUi
import com.example.data.tdlib.ChatInfoUi
import com.example.data.tdlib.ChatInviteLinkUi
import com.example.data.tdlib.ChatJoinRequestUi
import com.example.data.tdlib.ChatPermissionsUi
import com.example.data.tdlib.ChatStatsUi
import com.example.data.tdlib.ForumTopicUi
import com.example.data.tdlib.ReactionsMode
import com.example.data.tdlib.SuitableChatUi
import com.example.ui.components.ZixAvatar
import com.example.ui.components.ZixGlassButton
import com.example.ui.components.ZixGlassButtonStyle
import com.example.ui.components.ZixGlassChip
import com.example.ui.components.ZixGlassIconButton
import com.example.ui.components.ZixGlassRadioButton
import com.example.ui.theme.LocalZixColors
import com.example.ui.theme.ZixDangerRed

@Composable
fun EditGroupInfoDialog(
    info: ChatInfoUi,
    onDismiss: () -> Unit,
    onSave: (title: String, desc: String) -> Unit,
    onRemovePhoto: () -> Unit
) {
    val c = LocalZixColors.current
    var title by remember(info.title) { mutableStateOf(info.title) }
    var desc by remember(info.description) { mutableStateOf(info.description) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.card,
        title = { Text("עריכת פרטים", color = c.ink, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("שם") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("תיאור") },
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                if (!info.avatarPath.isNullOrBlank()) {
                    ZixGlassButton(
                        text = "הסר תמונת פרופיל",
                        onClick = {
                            onRemovePhoto()
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        style = ZixGlassButtonStyle.Destructive,
                        useBackdrop = false
                    )
                }
            }
        },
        confirmButton = {
            ZixGlassButton(
                text = "שמור",
                onClick = {
                    onSave(title, desc)
                    onDismiss()
                },
                style = ZixGlassButtonStyle.Accent,
                useBackdrop = false
            )
        },
        dismissButton = {
            ZixGlassButton(
                text = "ביטול",
                onClick = onDismiss,
                useBackdrop = false
            )
        }
    )
}

@Composable
fun EditUsernameTypeDialog(
    currentUsername: String,
    onDismiss: () -> Unit,
    onSaveUsername: (String) -> Unit
) {
    val c = LocalZixColors.current
    var isPublic by remember(currentUsername) { mutableStateOf(currentUsername.isNotBlank()) }
    var username by remember(currentUsername) { mutableStateOf(currentUsername) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.card,
        title = { Text("סוג ציבורי / פרטי", color = c.ink, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { isPublic = true }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ZixGlassRadioButton(selected = isPublic, onClick = { isPublic = true })
                    Text("ציבורי (עם קישור t.me/username)", color = c.ink, fontSize = 14.sp)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { isPublic = false }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ZixGlassRadioButton(selected = !isPublic, onClick = { isPublic = false })
                    Text("פרטי (הצטרפות בהזמנה בלבד)", color = c.ink, fontSize = 14.sp)
                }
                if (isPublic) {
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it.filter { ch -> ch.isLetterOrDigit() || ch == '_' } },
                        label = { Text("קישור קבוע") },
                        prefix = { Text("t.me/") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            ZixGlassButton(
                text = "שמור",
                onClick = {
                    onSaveUsername(if (isPublic) username else "")
                    onDismiss()
                },
                style = ZixGlassButtonStyle.Accent,
                useBackdrop = false
            )
        },
        dismissButton = {
            ZixGlassButton(
                text = "ביטול",
                onClick = onDismiss,
                useBackdrop = false
            )
        }
    )
}

@Composable
fun ChatPermissionsDialog(
    initial: ChatPermissionsUi,
    onDismiss: () -> Unit,
    onSave: (ChatPermissionsUi) -> Unit
) {
    val c = LocalZixColors.current
    var perms by remember(initial) { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.card,
        title = { Text("הרשאות חברים בקבוצה", color = c.ink, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                PermissionsSwitchList(perms = perms, includeAdminLikePerms = true) { perms = it }
            }
        },
        confirmButton = {
            ZixGlassButton(
                text = "שמור",
                onClick = {
                    onSave(perms)
                    onDismiss()
                },
                style = ZixGlassButtonStyle.Accent,
                useBackdrop = false
            )
        },
        dismissButton = {
            ZixGlassButton(
                text = "ביטול",
                onClick = onDismiss,
                useBackdrop = false
            )
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReactionsConfigDialog(
    currentMode: ReactionsMode,
    currentEmojis: List<String>,
    onDismiss: () -> Unit,
    onSave: (ReactionsMode, List<String>) -> Unit
) {
    val c = LocalZixColors.current
    var mode by remember(currentMode) { mutableStateOf(currentMode) }
    val allPresets = remember { listOf("👍", "❤️", "🔥", "👏", "😁", "🎉", "🤩", "😢", "🙏", "👌", "🤯", "💯") }
    var selected by remember(currentEmojis) {
        mutableStateOf(if (currentEmojis.isNotEmpty()) currentEmojis.toSet() else setOf("👍", "❤️", "🔥"))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.card,
        title = { Text("תגובות זמינות", color = c.ink, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ReactionsMode.entries.forEach { m ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { mode = m }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ZixGlassRadioButton(selected = mode == m, onClick = { mode = m })
                        Text(m.label, color = c.ink, fontSize = 14.sp)
                    }
                }
                if (mode == ReactionsMode.SOME) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        allPresets.forEach { e ->
                            val isSel = selected.contains(e)
                            ZixGlassChip(
                                text = e,
                                selected = isSel,
                                onClick = {
                                    selected = if (isSel && selected.size > 1) selected - e else selected + e
                                },
                                useBackdrop = false
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            ZixGlassButton(
                text = "שמור",
                onClick = {
                    onSave(mode, selected.toList())
                    onDismiss()
                },
                style = ZixGlassButtonStyle.Accent,
                useBackdrop = false
            )
        },
        dismissButton = {
            ZixGlassButton(
                text = "ביטול",
                onClick = onDismiss,
                useBackdrop = false
            )
        }
    )
}

@Composable
fun InviteLinksDialog(
    links: List<ChatInviteLinkUi>,
    revokedLinks: List<ChatInviteLinkUi>,
    onDismiss: () -> Unit,
    onCreateLink: (name: String, expireHours: Int, memberLimit: Int, requiresApproval: Boolean) -> Unit,
    onRevokeLink: (String) -> Unit,
    onCopied: (String) -> Unit
) {
    val c = LocalZixColors.current
    val clipboard = LocalClipboardManager.current
    var showCreate by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.card,
        title = { Text("קישורי הזמנה", color = c.ink, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ZixGlassButton(
                    text = "+ צור קישור חדש",
                    onClick = { showCreate = true },
                    modifier = Modifier.fillMaxWidth(),
                    useBackdrop = false
                )
                LazyColumn(modifier = Modifier.heightIn(max = 300.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(links, key = { index, link -> "invite_${link.inviteLink}_$index" }) { _, l ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(c.bg)
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = l.name.ifBlank { if (l.isPrimary) "קישור ראשי" else "קישור הזמנה" },
                                    color = c.ink,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp
                                )
                                Text(
                                    text = l.inviteLink,
                                    color = c.ac,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "הצטרפו: ${l.memberCount}" +
                                        (if (l.memberLimit > 0) " / ${l.memberLimit}" else "") +
                                        (if (l.createsJoinRequest) " • דורש אישור" else ""),
                                    color = c.mut,
                                    fontSize = 11.5.sp
                                )
                            }
                            ZixGlassIconButton(
                                icon = Icons.Rounded.ContentCopy,
                                contentDescription = "העתק",
                                onClick = {
                                    clipboard.setText(AnnotatedString(l.inviteLink))
                                    onCopied("הקישור הועתק")
                                },
                                tint = c.ac,
                                useBackdrop = false
                            )
                            if (!l.isPrimary) {
                                ZixGlassIconButton(
                                    icon = Icons.Rounded.DeleteOutline,
                                    contentDescription = "בטל",
                                    onClick = { onRevokeLink(l.inviteLink) },
                                    tint = ZixDangerRed,
                                    useBackdrop = false
                                )
                            }
                        }
                    }
                    if (revokedLinks.isNotEmpty()) {
                        item {
                            Text("קישורים שבוטלו (${revokedLinks.size})", color = c.mut, fontSize = 12.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            ZixGlassButton(
                text = "סגור",
                onClick = onDismiss,
                style = ZixGlassButtonStyle.Accent,
                useBackdrop = false
            )
        }
    )

    if (showCreate) {
        var name by remember { mutableStateOf("") }
        var limitText by remember { mutableStateOf("") }
        var expireHours by remember { mutableIntStateOf(0) }
        var requiresApproval by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showCreate = false },
            containerColor = c.card,
            title = { Text("יצירת קישור הזמנה", color = c.ink, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("שם הקישור (רשות)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = limitText,
                        onValueChange = { limitText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("מגבלת משתמשים (0 = ללא)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("תוקף הקישור:", color = c.mut, fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0 to "ללא", 1 to "שעה", 24 to "יום", 168 to "שבוע").forEach { (h, lbl) ->
                            ZixGlassChip(
                                text = lbl,
                                selected = expireHours == h,
                                onClick = { expireHours = h },
                                useBackdrop = false
                            )
                        }
                    }
                    AdminSwitchRow("דרוש אישור מנהל לפני הצטרפות", requiresApproval) {
                        requiresApproval = it
                    }
                }
            },
            confirmButton = {
                ZixGlassButton(
                    text = "צור קישור",
                    onClick = {
                        val exp = if (expireHours <= 0) 0 else ((System.currentTimeMillis() / 1000L) + expireHours * 3600L).toInt()
                        val lim = if (requiresApproval) 0 else (limitText.toIntOrNull() ?: 0)
                        showCreate = false
                        onCreateLink(name, exp, lim, requiresApproval)
                    },
                    style = ZixGlassButtonStyle.Accent,
                    useBackdrop = false
                )
            },
            dismissButton = {
                ZixGlassButton(
                    text = "ביטול",
                    onClick = { showCreate = false },
                    useBackdrop = false
                )
            }
        )
    }
}

@Composable
fun JoinRequestsDialog(
    requests: List<ChatJoinRequestUi>,
    onDismiss: () -> Unit,
    onProcessOne: (Long, Boolean) -> Unit,
    onProcessAll: (Boolean) -> Unit
) {
    val c = LocalZixColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.card,
        title = { Text("בקשות הצטרפות (${requests.size})", color = c.ink, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (requests.size > 1) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ZixGlassButton(
                            text = "אשר הכל",
                            onClick = { onProcessAll(true) },
                            modifier = Modifier.weight(1f),
                            style = ZixGlassButtonStyle.Accent,
                            useBackdrop = false
                        )
                        ZixGlassButton(
                            text = "דחה הכל",
                            onClick = { onProcessAll(false) },
                            modifier = Modifier.weight(1f),
                            style = ZixGlassButtonStyle.Destructive,
                            useBackdrop = false
                        )
                    }
                }
                if (requests.isEmpty()) {
                    Text("אין בקשות הצטרפות ממתינות.", color = c.mut)
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 320.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(requests, key = { it.userId }) { req ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ZixAvatar(
                                    title = req.name,
                                    initials = req.initials,
                                    avatarPath = req.avatarPath,
                                    colorIndex = req.colorIndex,
                                    size = 38.dp,
                                    fontSizeSp = 14
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(req.name, color = c.ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    if (req.bio.isNotBlank()) {
                                        Text(req.bio, color = c.mut, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                ZixGlassIconButton(
                                    icon = Icons.Rounded.Check,
                                    contentDescription = "אשר",
                                    onClick = { onProcessOne(req.userId, true) },
                                    tint = c.ac,
                                    useBackdrop = false
                                )
                                ZixGlassIconButton(
                                    icon = Icons.Rounded.Close,
                                    contentDescription = "דחה",
                                    onClick = { onProcessOne(req.userId, false) },
                                    tint = ZixDangerRed,
                                    useBackdrop = false
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            ZixGlassButton(
                text = "סגור",
                onClick = onDismiss,
                style = ZixGlassButtonStyle.Accent,
                useBackdrop = false
            )
        }
    )
}

@Composable
fun DiscussionGroupDialog(
    currentLinkedId: Long,
    suitableChats: List<SuitableChatUi>,
    onDismiss: () -> Unit,
    onSelectChat: (Long) -> Unit
) {
    val c = LocalZixColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.card,
        title = { Text("קבוצת דיון לערוץ", color = c.ink, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (currentLinkedId != 0L) {
                    ZixGlassButton(
                        text = "בטל קישור קבוצת דיון",
                        onClick = {
                            onSelectChat(0L)
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        style = ZixGlassButtonStyle.Destructive,
                        useBackdrop = false
                    )
                }
                if (suitableChats.isEmpty()) {
                    Text("לא נמצאו קבוצות זמינות שבבעלותך. צור קבוצה חדשה והפוך אותה לקבוצת דיון.", color = c.mut, fontSize = 13.sp)
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 260.dp)) {
                        items(suitableChats, key = { it.chatId }) { ch ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        onSelectChat(ch.chatId)
                                        onDismiss()
                                    }
                                    .padding(vertical = 10.dp, horizontal = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(ch.title, color = c.ink, fontWeight = FontWeight.Medium)
                                if (ch.chatId == currentLinkedId) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = c.ac)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            ZixGlassButton(
                text = "סגור",
                onClick = onDismiss,
                style = ZixGlassButtonStyle.Accent,
                useBackdrop = false
            )
        }
    )
}

@Composable
fun EventLogDialog(
    events: List<ChatEventUi>,
    onRefresh: (query: String, onlyAdmins: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val c = LocalZixColors.current
    var query by remember { mutableStateOf("") }
    var onlyAdminActions by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.card,
        title = { Text("פעולות אחרונות (יומן)", color = c.ink, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = {
                        query = it
                        onRefresh(query, onlyAdminActions)
                    },
                    label = { Text("סינון פעולות") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                AdminSwitchRow("הצג פעולות מנהלים בלבד", onlyAdminActions) {
                    onlyAdminActions = it
                    onRefresh(query, it)
                }
                if (events.isEmpty()) {
                    Text("אין פעולות ביומן ב-48 השעות האחרונות.", color = c.mut, fontSize = 13.sp)
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 300.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(events, key = { it.id }) { ev ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(c.bg)
                                    .padding(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(ev.actorName, color = c.ac, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                    Text(ev.formattedTime, color = c.mut, fontSize = 11.5.sp)
                                }
                                Text(ev.summary, color = c.ink, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            ZixGlassButton(
                text = "סגור",
                onClick = onDismiss,
                style = ZixGlassButtonStyle.Accent,
                useBackdrop = false
            )
        }
    )
}

@Composable
fun ChatStatisticsDialog(
    stats: ChatStatsUi?,
    onDismiss: () -> Unit
) {
    val c = LocalZixColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.card,
        title = { Text("סטטיסטיקות", color = c.ink, fontWeight = FontWeight.Bold) },
        text = {
            if (stats == null) {
                Text("טוען סטטיסטיקות או שאין עדיין מספיק נתונים...", color = c.mut)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("תקופה: ${stats.periodText}", color = c.mut, fontSize = 12.5.sp)
                    stats.metrics.forEach { (k, v) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(k, color = c.ink, fontSize = 14.sp)
                            Text(v, color = c.ac, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                        HorizontalDivider(color = c.line)
                    }
                    if (stats.note.isNotBlank()) {
                        Text(stats.note, color = c.mut, fontSize = 12.5.sp)
                    }
                }
            }
        },
        confirmButton = {
            ZixGlassButton(
                text = "סגור",
                onClick = onDismiss,
                style = ZixGlassButtonStyle.Accent,
                useBackdrop = false
            )
        }
    )
}

@Composable
fun ForumTopicsDialog(
    topics: List<ForumTopicUi>,
    canManageTopics: Boolean,
    onCreateTopic: (String) -> Unit,
    onToggleClosed: (Int, Boolean) -> Unit,
    onDeleteTopic: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val c = LocalZixColors.current
    var newTopicName by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.card,
        title = { Text("נושאים בקבוצה (Topics)", color = c.ink, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (canManageTopics) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = newTopicName,
                            onValueChange = { newTopicName = it },
                            label = { Text("נושא חדש") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        ZixGlassButton(
                            text = "הוסף",
                            onClick = {
                                onCreateTopic(newTopicName)
                                newTopicName = ""
                            },
                            enabled = newTopicName.isNotBlank(),
                            style = ZixGlassButtonStyle.Accent,
                            useBackdrop = false
                        )
                    }
                }
                if (topics.isEmpty()) {
                    Text("אין נושאים עדיין.", color = c.mut)
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 280.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(topics, key = { it.topicId }) { t ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(c.bg)
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(t.name, color = c.ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text(
                                        text = if (t.isClosed) "סגור" else "פתוח" + if (t.unreadCount > 0) " • ${t.unreadCount} לא נקראו" else "",
                                        color = c.mut,
                                        fontSize = 11.5.sp
                                    )
                                }
                                if (canManageTopics && !t.isGeneral) {
                                    ZixGlassButton(
                                        text = if (t.isClosed) "פתח" else "סגור",
                                        onClick = { onToggleClosed(t.topicId, !t.isClosed) },
                                        style = ZixGlassButtonStyle.Accent,
                                        useBackdrop = false
                                    )
                                    ZixGlassIconButton(
                                        icon = Icons.Rounded.DeleteOutline,
                                        contentDescription = "מחק",
                                        onClick = { onDeleteTopic(t.topicId) },
                                        tint = ZixDangerRed,
                                        useBackdrop = false
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            ZixGlassButton(
                text = "סגור",
                onClick = onDismiss,
                style = ZixGlassButtonStyle.Accent,
                useBackdrop = false
            )
        }
    )
}
