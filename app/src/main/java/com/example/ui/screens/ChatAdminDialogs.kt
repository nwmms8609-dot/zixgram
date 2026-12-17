package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.tdlib.AdminRightsUi
import com.example.data.tdlib.ChatInfoUi
import com.example.data.tdlib.ChatKind
import com.example.data.tdlib.ChatMemberUi
import com.example.data.tdlib.ChatPermissionsUi
import com.example.data.tdlib.ContactUi
import com.example.data.tdlib.MemberRole
import com.example.ui.components.ZixAvatar
import com.example.ui.theme.LocalZixColors
import com.example.ui.theme.ZixDangerRed

@Composable
fun MemberActionDialog(
    member: ChatMemberUi,
    chatInfo: ChatInfoUi,
    onDismiss: () -> Unit,
    onOpenPrivateChat: () -> Unit,
    onEditAdmin: () -> Unit,
    onEditTagOnly: () -> Unit,
    onDemoteAdmin: () -> Unit,
    onRestrictMember: () -> Unit,
    onBanMember: () -> Unit,
    onUnbanOrUnrestrict: () -> Unit,
    onTransferOwnership: () -> Unit
) {
    val c = LocalZixColors.current
    val canManageThis = !member.isSelf && member.role != MemberRole.CREATOR &&
        (chatInfo.isCreator || member.role != MemberRole.ADMIN || member.canBeEdited)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.card,
        title = {
            Column {
                Text(member.name, color = c.ink, fontWeight = FontWeight.Bold)
                val sub = buildList {
                    add(member.role.label)
                    if (member.tag.isNotBlank()) add(member.tag)
                    if (member.username.isNotBlank()) add("\u2066@${member.username}\u2069")
                }.joinToString(" • ")
                Text(sub, color = c.mut, fontSize = 12.5.sp)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = {
                    onDismiss()
                    onOpenPrivateChat()
                }) {
                    Text("פתח צ'אט פרטי", color = c.ac, modifier = Modifier.fillMaxWidth())
                }

                if (canManageThis && chatInfo.canPromoteMembers) {
                    TextButton(onClick = {
                        onDismiss()
                        onEditAdmin()
                    }) {
                        Text(
                            text = if (member.role == MemberRole.ADMIN) "ערוך הרשאות מנהל" else "מנה למנהל",
                            color = c.ink,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (member.role == MemberRole.ADMIN) {
                        TextButton(onClick = {
                            onDismiss()
                            onDemoteAdmin()
                        }) {
                            Text("הסר ניהול", color = ZixDangerRed, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }

                if (canManageThis && (chatInfo.isAdminOrCreator)) {
                    TextButton(onClick = {
                        onDismiss()
                        onEditTagOnly()
                    }) {
                        Text("ערוך תג / תפקיד", color = c.ink, modifier = Modifier.fillMaxWidth())
                    }
                }

                if (canManageThis && chatInfo.canRestrictMembers && member.role != MemberRole.ADMIN) {
                    if (chatInfo.kind != ChatKind.CHANNEL && member.role != MemberRole.BANNED) {
                        TextButton(onClick = {
                            onDismiss()
                            onRestrictMember()
                        }) {
                            Text("הגבל הרשאות חבר", color = c.ink, modifier = Modifier.fillMaxWidth())
                        }
                    }
                    if (member.role == MemberRole.BANNED || member.role == MemberRole.RESTRICTED) {
                        TextButton(onClick = {
                            onDismiss()
                            onUnbanOrUnrestrict()
                        }) {
                            Text("הסר חסימה / הגבלה", color = c.ac, modifier = Modifier.fillMaxWidth())
                        }
                    }
                    if (member.role != MemberRole.BANNED) {
                        TextButton(onClick = {
                            onDismiss()
                            onBanMember()
                        }) {
                            Text("הסר וחסום מהקבוצה", color = ZixDangerRed, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }

                if (chatInfo.isCreator && !member.isSelf && member.role != MemberRole.BANNED) {
                    HorizontalDivider(color = c.line)
                    TextButton(onClick = {
                        onDismiss()
                        onTransferOwnership()
                    }) {
                        Text("העבר בעלות למשתמש זה", color = ZixDangerRed, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth())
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
fun EditAdminRightsDialog(
    member: ChatMemberUi,
    isChannel: Boolean,
    isSupergroup: Boolean,
    onDismiss: () -> Unit,
    onSave: (AdminRightsUi, String) -> Unit
) {
    val c = LocalZixColors.current
    var rights by remember(member) { mutableStateOf(member.adminRights ?: AdminRightsUi()) }
    var tag by remember(member) { mutableStateOf(member.tag) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.card,
        title = { Text("הרשאות מנהל: ${member.name}", color = c.ink, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                OutlinedTextField(
                    value = tag,
                    onValueChange = { tag = it.take(16) },
                    label = { Text("תג מנהל מותאם (עד 16 תווים)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
                )
                AdminSwitchRow("שינוי פרטי צ'אט", rights.canChangeInfo) { rights = rights.copy(canChangeInfo = it) }
                if (isChannel) {
                    AdminSwitchRow("פרסום הודעות", rights.canPostMessages) { rights = rights.copy(canPostMessages = it) }
                    AdminSwitchRow("עריכת הודעות של אחרים", rights.canEditMessages) { rights = rights.copy(canEditMessages = it) }
                }
                AdminSwitchRow("מחיקת הודעות", rights.canDeleteMessages) { rights = rights.copy(canDeleteMessages = it) }
                AdminSwitchRow("חסימת / הגבלת משתמשים", rights.canRestrictMembers) { rights = rights.copy(canRestrictMembers = it) }
                AdminSwitchRow("הזמנת משתמשים באמצעות קישור", rights.canInviteUsers) { rights = rights.copy(canInviteUsers = it) }
                if (!isChannel) {
                    AdminSwitchRow("נעיצת הודעות", rights.canPinMessages) { rights = rights.copy(canPinMessages = it) }
                }
                if (isSupergroup) {
                    AdminSwitchRow("ניהול נושאים (Topics)", rights.canManageTopics) { rights = rights.copy(canManageTopics = it) }
                }
                AdminSwitchRow("ניהול צ'אטים קוליים ושידורים", rights.canManageVideoChats) { rights = rights.copy(canManageVideoChats = it) }
                AdminSwitchRow("פרסום סטוריז", rights.canPostStories) { rights = rights.copy(canPostStories = it) }
                AdminSwitchRow("עריכת סטוריז", rights.canEditStories) { rights = rights.copy(canEditStories = it) }
                AdminSwitchRow("מחיקת סטוריז", rights.canDeleteStories) { rights = rights.copy(canDeleteStories = it) }
                AdminSwitchRow("הוספת מנהלים חדשים", rights.canPromoteMembers) { rights = rights.copy(canPromoteMembers = it) }
                if (!isChannel) {
                    AdminSwitchRow("ניהול תגיות משתמשים", rights.canManageTags) { rights = rights.copy(canManageTags = it) }
                    AdminSwitchRow("אנונימיות (פרסום בשם הקבוצה)", rights.isAnonymous) { rights = rights.copy(isAnonymous = it) }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(rights, tag) }) {
                Text("שמור", color = c.ac, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("ביטול", color = c.mut) }
        }
    )
}

@Composable
fun EditMemberTagDialog(
    member: ChatMemberUi,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    val c = LocalZixColors.current
    var tag by remember(member) { mutableStateOf(member.tag) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.card,
        title = { Text("תג עבור ${member.name}", color = c.ink, fontWeight = FontWeight.Bold) },
        text = {
            OutlinedTextField(
                value = tag,
                onValueChange = { tag = it.take(16) },
                label = { Text("תג (ריק להסרה)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(tag) }) { Text("שמור", color = c.ac, fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("ביטול", color = c.mut) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RestrictMemberDialog(
    member: ChatMemberUi,
    defaultPerms: ChatPermissionsUi,
    onDismiss: () -> Unit,
    onSave: (ChatPermissionsUi, Int) -> Unit
) {
    val c = LocalZixColors.current
    var perms by remember(member) { mutableStateOf(member.restrictedPermissions ?: defaultPerms) }
    var durationHours by remember { mutableIntStateOf(24) }
    val durations = listOf(1 to "שעה", 24 to "יום", 168 to "שבוע", 0 to "לצמיתות")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.card,
        title = { Text("הגבלת חבר: ${member.name}", color = c.ink, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("משך ההגבלה:", color = c.mut, fontSize = 12.5.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    durations.forEach { (hrs, lbl) ->
                        FilterChip(
                            selected = durationHours == hrs,
                            onClick = { durationHours = hrs },
                            label = { Text(lbl, fontSize = 11.5.sp) }
                        )
                    }
                }
                OutlinedButton(onClick = { perms = ChatPermissionsUi.allMuted() }, modifier = Modifier.fillMaxWidth()) {
                    Text("השתק הכל")
                }
                PermissionsSwitchList(perms = perms, includeAdminLikePerms = false) { perms = it }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val until = if (durationHours <= 0) 0 else ((System.currentTimeMillis() / 1000L) + durationHours * 3600L).toInt()
                onSave(perms, until)
            }) {
                Text("החל הגבלות", color = c.ac, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("ביטול", color = c.mut) }
        }
    )
}

@Composable
fun TransferOwnershipDialog(
    member: ChatMemberUi,
    chatTitle: String,
    onDismiss: () -> Unit,
    onTransfer: (String) -> Unit
) {
    val c = LocalZixColors.current
    var password by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.card,
        title = { Text("העברת בעלות", color = ZixDangerRed, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "פעולה זו תעביר את הבעלות המלאה על \"$chatTitle\" אל ${member.name}. נדרשת סיסמת אימות דו-שלבי (2FA):",
                    color = c.ink,
                    fontSize = 13.5.sp
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("סיסמת 2FA") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = password.isNotBlank(),
                onClick = { onTransfer(password) }
            ) {
                Text("העבר בעלות", color = ZixDangerRed, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("ביטול", color = c.mut) }
        }
    )
}

@Composable
fun AddGroupMemberDialog(
    contacts: List<ContactUi>,
    onDismiss: () -> Unit,
    onAddUserId: (Long) -> Unit
) {
    val c = LocalZixColors.current
    var query by remember { mutableStateOf("") }
    var manualId by remember { mutableStateOf("") }
    val filtered = remember(contacts, query) {
        contacts.filter {
            query.isBlank() || it.fullName.contains(query, true) || it.username.contains(query, true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.card,
        title = { Text("הוספת חבר", color = c.ink, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("חיפוש באנשי קשר") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(modifier = Modifier.heightIn(max = 220.dp)) {
                    items(filtered, key = { it.userId }) { contact ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onAddUserId(contact.userId) }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ZixAvatar(
                                title = contact.fullName,
                                initials = contact.initials,
                                avatarPath = contact.avatarPath,
                                colorIndex = contact.avatarColorIndex,
                                size = 36.dp,
                                fontSizeSp = 14
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(contact.fullName, color = c.ink, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                                if (contact.username.isNotBlank()) {
                                    Text("\u2066@${contact.username}", color = c.mut, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = manualId,
                        onValueChange = { manualId = it.filter { ch -> ch.isDigit() } },
                        label = { Text("או מזהה משתמש (ID)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        enabled = manualId.toLongOrNull() != null,
                        onClick = { manualId.toLongOrNull()?.let(onAddUserId) }
                    ) {
                        Text("הוסף", color = c.ac, fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("סגור", color = c.mut) }
        }
    )
}

@Composable
fun AdminSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val c = LocalZixColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = c.ink, fontSize = 13.5.sp, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun PermissionsSwitchList(
    perms: ChatPermissionsUi,
    includeAdminLikePerms: Boolean,
    onChange: (ChatPermissionsUi) -> Unit
) {
    AdminSwitchRow("שליחת הודעות טקסט", perms.canSendBasicMessages) { onChange(perms.copy(canSendBasicMessages = it)) }
    AdminSwitchRow("שליחת תמונות", perms.canSendPhotos) { onChange(perms.copy(canSendPhotos = it)) }
    AdminSwitchRow("שליחת סרטונים", perms.canSendVideos) { onChange(perms.copy(canSendVideos = it)) }
    AdminSwitchRow("שליחת הודעות קוליות", perms.canSendVoiceNotes) { onChange(perms.copy(canSendVoiceNotes = it)) }
    AdminSwitchRow("שליחת הודעות וידאו", perms.canSendVideoNotes) { onChange(perms.copy(canSendVideoNotes = it)) }
    AdminSwitchRow("שליחת קבצי מוזיקה", perms.canSendAudios) { onChange(perms.copy(canSendAudios = it)) }
    AdminSwitchRow("שליחת קבצים ומסמכים", perms.canSendDocuments) { onChange(perms.copy(canSendDocuments = it)) }
    AdminSwitchRow("שליחת סטיקרים ו-GIF", perms.canSendOtherMessages) { onChange(perms.copy(canSendOtherMessages = it)) }
    AdminSwitchRow("שליחת סקרים", perms.canSendPolls) { onChange(perms.copy(canSendPolls = it)) }
    AdminSwitchRow("תצוגה מקדימה לקישורים", perms.canAddLinkPreviews) { onChange(perms.copy(canAddLinkPreviews = it)) }
    AdminSwitchRow("תגובות אימוג'י להודעות", perms.canReactToMessages) { onChange(perms.copy(canReactToMessages = it)) }
    AdminSwitchRow("הזמנת משתמשים", perms.canInviteUsers) { onChange(perms.copy(canInviteUsers = it)) }
    if (includeAdminLikePerms) {
        AdminSwitchRow("נעיצת הודעות", perms.canPinMessages) { onChange(perms.copy(canPinMessages = it)) }
        AdminSwitchRow("שינוי פרטי הקבוצה", perms.canChangeInfo) { onChange(perms.copy(canChangeInfo = it)) }
        AdminSwitchRow("פתיחת נושאים חדשים", perms.canCreateTopics) { onChange(perms.copy(canCreateTopics = it)) }
        AdminSwitchRow("עריכת תג עצמי", perms.canEditTag) { onChange(perms.copy(canEditTag = it)) }
    }
}
