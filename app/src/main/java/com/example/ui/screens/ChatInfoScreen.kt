package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.HowToReg
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Topic
import androidx.compose.material.icons.rounded.Upgrade
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.LinearProgressIndicator
import androidx.core.content.ContextCompat
import com.example.data.tdlib.AdminRightsUi
import com.example.data.tdlib.ChatEventUi
import com.example.data.tdlib.ChatInfoUi
import com.example.data.tdlib.ChatInviteLinkUi
import com.example.data.tdlib.ChatJoinRequestUi
import com.example.data.tdlib.ChatKind
import com.example.data.tdlib.ChatMemberUi
import com.example.data.tdlib.ChatPermissionsUi
import com.example.data.tdlib.ChatStatsUi
import com.example.data.tdlib.ContactUi
import com.example.data.tdlib.ForumTopicUi
import com.example.data.tdlib.MemberFilterTab
import com.example.data.tdlib.MemberRole
import com.example.data.tdlib.PhotoUploadUiState
import com.example.data.tdlib.ReactionsMode
import com.example.data.tdlib.SuitableChatUi
import com.example.ui.components.GlassCircleButton
import com.example.ui.components.ImageCropOverlay
import com.example.ui.components.ZixAvatar
import com.example.ui.theme.LocalZixColors
import com.example.ui.theme.ZixDangerRed

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChatInfoScreen(
    info: ChatInfoUi?,
    members: List<ChatMemberUi>,
    inviteLinks: List<ChatInviteLinkUi>,
    revokedInviteLinks: List<ChatInviteLinkUi>,
    joinRequests: List<ChatJoinRequestUi>,
    eventLog: List<ChatEventUi>,
    forumTopics: List<ForumTopicUi>,
    suitableDiscussionChats: List<SuitableChatUi>,
    chatStats: ChatStatsUi?,
    contacts: List<ContactUi>,
    photoUploadState: PhotoUploadUiState,
    isLoading: Boolean,
    glassEnabled: Boolean,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onToggleMute: (Boolean) -> Unit,
    onEditTitleAndDesc: (String, String) -> Unit,
    onUploadCroppedPhoto: (String) -> Unit,
    onClearPhotoUploadError: () -> Unit,
    onRemovePhoto: () -> Unit,
    onSaveUsername: (String) -> Unit,
    onSavePermissions: (ChatPermissionsUi) -> Unit,
    onSetSlowMode: (Int) -> Unit,
    onToggleHistoryAvailable: (Boolean) -> Unit,
    onSetAutoDeleteTime: (Int) -> Unit,
    onToggleProtectedContent: (Boolean) -> Unit,
    onSaveReactions: (ReactionsMode, List<String>) -> Unit,
    onToggleForum: (Boolean) -> Unit,
    onToggleSignMessages: (Boolean, Boolean) -> Unit,
    onToggleJoinSettings: (Boolean, Boolean) -> Unit,
    onToggleHiddenMembers: (Boolean) -> Unit,
    onLoadSuitableDiscussions: () -> Unit,
    onSetDiscussionGroup: (Long) -> Unit,
    onUpgradeToSupergroup: () -> Unit,
    onFilterMembers: (MemberFilterTab, String) -> Unit,
    onAddMember: (Long) -> Unit,
    onOpenPrivateChat: (Long) -> Unit,
    onPromoteAdmin: (Long, AdminRightsUi, String) -> Unit,
    onSetMemberTag: (Long, String) -> Unit,
    onDemoteOrUnban: (Long) -> Unit,
    onRestrictMember: (Long, ChatPermissionsUi, Int) -> Unit,
    onBanMember: (Long) -> Unit,
    onTransferOwnership: (Long, String) -> Unit,
    onLoadInviteLinks: () -> Unit,
    onCreateInviteLink: (String, Int, Int, Boolean) -> Unit,
    onRevokeInviteLink: (String) -> Unit,
    onLoadJoinRequests: () -> Unit,
    onProcessJoinRequest: (Long, Boolean) -> Unit,
    onProcessAllJoinRequests: (Boolean) -> Unit,
    onLoadEventLog: (String, Boolean) -> Unit,
    onLoadStatistics: (Boolean) -> Unit,
    onLoadTopics: () -> Unit,
    onCreateTopic: (String) -> Unit,
    onToggleTopicClosed: (Int, Boolean) -> Unit,
    onDeleteTopic: (Int) -> Unit,
    onLeaveChat: () -> Unit,
    onDeleteChat: () -> Unit,
    canCall: Boolean = false,
    onStartVoiceCall: () -> Unit = {},
    onShowMessage: (String) -> Unit
) {
    BackHandler { onBack() }

    val c = LocalZixColors.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var memberTab by remember { mutableStateOf(MemberFilterTab.ALL) }
    var memberQuery by remember { mutableStateOf("") }

    var showEditInfoDialog by remember { mutableStateOf(false) }
    var showUsernameDialog by remember { mutableStateOf(false) }
    var showPermissionsDialog by remember { mutableStateOf(false) }
    var showSlowModeDialog by remember { mutableStateOf(false) }
    var showAutoDeleteDialog by remember { mutableStateOf(false) }
    var showReactionsDialog by remember { mutableStateOf(false) }
    var showInviteLinksDialog by remember { mutableStateOf(false) }
    var showJoinRequestsDialog by remember { mutableStateOf(false) }
    var showDiscussionDialog by remember { mutableStateOf(false) }
    var showEventLogDialog by remember { mutableStateOf(false) }
    var showStatsDialog by remember { mutableStateOf(false) }
    var showTopicsDialog by remember { mutableStateOf(false) }
    var showAddMemberDialog by remember { mutableStateOf(false) }
    var showLeaveConfirm by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    var selectedMember by remember { mutableStateOf<ChatMemberUi?>(null) }
    var editingAdminMember by remember { mutableStateOf<ChatMemberUi?>(null) }
    var editingTagMember by remember { mutableStateOf<ChatMemberUi?>(null) }
    var restrictingMember by remember { mutableStateOf<ChatMemberUi?>(null) }
    var transferringMember by remember { mutableStateOf<ChatMemberUi?>(null) }
    var pendingCropUri by remember { mutableStateOf<Uri?>(null) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            onClearPhotoUploadError()
            pendingCropUri = uri
        }
    }

    // Just-in-time mic permission before dialing, same pattern as the
    // voice-note permission in ChatDetailScreen.
    val callPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onStartVoiceCall()
        } else {
            onShowMessage("נדרשת הרשאת מיקרופון לשיחה")
        }
    }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val isGroupOrChannel = info != null && (info.kind == ChatKind.BASIC_GROUP || info.kind == ChatKind.SUPERGROUP || info.kind == ChatKind.CHANNEL)

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 14.dp,
            end = 14.dp,
            top = statusTop + 10.dp,
            bottom = navBottom + 28.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassCircleButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "חזרה",
                    onClick = onBack,
                    glassEnabled = glassEnabled,
                    modifier = Modifier.testTag("chat_info_back")
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = when (info?.kind) {
                        ChatKind.CHANNEL -> "פרטי וניהול ערוץ"
                        ChatKind.SUPERGROUP, ChatKind.BASIC_GROUP -> "פרטי וניהול קבוצה"
                        else -> "פרטי צ'אט"
                    },
                    color = c.ink,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                if (info?.canChangeInfo == true) {
                    GlassCircleButton(
                        icon = Icons.Rounded.Edit,
                        contentDescription = "עריכה",
                        onClick = { showEditInfoDialog = true },
                        glassEnabled = glassEnabled,
                        modifier = Modifier.testTag("chat_info_edit")
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                GlassCircleButton(
                    icon = Icons.Rounded.Refresh,
                    contentDescription = "רענון",
                    onClick = onRefresh,
                    glassEnabled = glassEnabled
                )
            }
        }

        if (isLoading && info == null) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = c.ac)
                }
            }
            return@LazyColumn
        }

        if (info == null) return@LazyColumn

        // Hero Card
        item {
            SettingsGroupCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(enabled = info.canChangeInfo) {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                    ) {
                        ZixAvatar(
                            title = info.title,
                            initials = info.initials,
                            avatarPath = info.avatarPath,
                            colorIndex = info.colorIndex,
                            size = 74.dp,
                            fontSizeSp = 28
                        )
                        if (info.canChangeInfo) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(c.ac),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.CameraAlt, contentDescription = "שנה תמונה", tint = Color.White, modifier = Modifier.size(14.dp))
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(info.title, color = c.ink, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                        val subtitle = when (info.kind) {
                            ChatKind.CHANNEL -> "${info.memberCount} מנויים"
                            ChatKind.SUPERGROUP, ChatKind.BASIC_GROUP -> "${info.memberCount} חברים"
                            else -> info.privateStatus.ifBlank { "צ'אט פרטי" }
                        }
                        Text(subtitle, color = c.mut, fontSize = 13.5.sp)
                        if (info.username.isNotBlank()) {
                            Text("\u2066@${info.username}", color = c.ac, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                        if (info.privatePhone.isNotBlank()) {
                            Text(info.privatePhone, color = c.mut, fontSize = 12.5.sp)
                        }
                    }
                }

                if (info.description.isNotBlank()) {
                    HorizontalDivider(color = c.line)
                    Text(info.description, color = c.ink, fontSize = 14.sp)
                }

                if (photoUploadState.isUploading) {
                    HorizontalDivider(color = c.line)
                    LinearProgressIndicator(
                        progress = { photoUploadState.progress.coerceIn(0.05f, 1f) },
                        color = c.ac,
                        trackColor = c.acs,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                    )
                    Text(
                        text = "מעלה תמונה חדשה (${(photoUploadState.progress * 100).toInt()}%)...",
                        color = c.mut,
                        fontSize = 12.sp
                    )
                }

                photoUploadState.errorMessage?.let { err ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(ZixDangerRed.copy(alpha = 0.12f))
                            .clickable { onClearPhotoUploadError() }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(err, color = ZixDangerRed, fontSize = 12.5.sp, modifier = Modifier.weight(1f))
                        Text("סגור", color = ZixDangerRed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                val shareLink = when {
                    info.username.isNotBlank() -> "https://t.me/${info.username}"
                    info.primaryInviteLink.isNotBlank() -> info.primaryInviteLink
                    else -> ""
                }
                if (shareLink.isNotBlank()) {
                    HorizontalDivider(color = c.line)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                clipboard.setText(AnnotatedString(shareLink))
                                onShowMessage("הקישור הועתק")
                            }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("קישור", color = c.mut, fontSize = 11.5.sp)
                            Text(shareLink, color = c.ac, fontSize = 13.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Text("העתק", color = c.ac, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Quick Actions Card
        item {
            SettingsGroupCard {
                if (canCall) {
                    SettingsActionRow(
                        icon = Icons.Rounded.Call,
                        title = "שיחת קול",
                        valueText = "האודיו עדיין לא מחובר בגרסה זו",
                        onClick = {
                            val hasPerm = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasPerm) {
                                onStartVoiceCall()
                            } else {
                                callPermissionLauncher.launch(
                                    Manifest.permission.RECORD_AUDIO
                                )
                            }
                        }
                    )
                    HorizontalDivider(color = c.line)
                }
                SettingsActionRow(
                    icon = if (info.isMuted) Icons.Rounded.NotificationsOff else Icons.Rounded.Notifications,
                    title = if (info.isMuted) "בטל השתקת התראות" else "השתק התראות",
                    valueText = if (info.isMuted) "מושתק" else "פעיל",
                    onClick = { onToggleMute(!info.isMuted) }
                )
                if (info.canInviteUsers && info.kind != ChatKind.CHANNEL) {
                    HorizontalDivider(color = c.line)
                    SettingsActionRow(
                        icon = Icons.Rounded.Add,
                        title = "הוסף חברים",
                        valueText = "הזמן מאנשי הקשר",
                        onClick = { showAddMemberDialog = true }
                    )
                }
                if (info.canInviteUsers) {
                    HorizontalDivider(color = c.line)
                    SettingsActionRow(
                        icon = Icons.Rounded.Link,
                        title = "קישורי הזמנה",
                        valueText = "${inviteLinks.size} קישורים פעילים",
                        onClick = {
                            onLoadInviteLinks()
                            showInviteLinksDialog = true
                        }
                    )
                }
                if (info.isAdminOrCreator && (info.pendingJoinRequestCount > 0 || info.joinByRequest)) {
                    HorizontalDivider(color = c.line)
                    SettingsActionRow(
                        icon = Icons.Rounded.HowToReg,
                        title = "בקשות הצטרפות ממתינות",
                        valueText = "${info.pendingJoinRequestCount} בקשות",
                        onClick = {
                            onLoadJoinRequests()
                            showJoinRequestsDialog = true
                        }
                    )
                }
            }
        }

        // Admin Settings Section
        if (isGroupOrChannel && (info.isAdminOrCreator || info.canChangeInfo || info.canManageTopics || info.canGetStatistics)) {
            item {
                SettingsGroupCard(title = "כלי ניהול והגדרות") {
                    if (info.isCreator && info.supergroupId > 0L) {
                        SettingsActionRow(
                            icon = Icons.Rounded.Public,
                            title = if (info.kind == ChatKind.CHANNEL) "סוג ערוץ" else "סוג קבוצה",
                            valueText = if (info.isPublic) "ציבורי (@${info.username})" else "פרטי",
                            onClick = { showUsernameDialog = true }
                        )
                        HorizontalDivider(color = c.line)
                    }

                    if (info.kind != ChatKind.CHANNEL && (info.canRestrictMembers || info.canChangeInfo)) {
                        SettingsActionRow(
                            icon = Icons.Rounded.AdminPanelSettings,
                            title = "הרשאות חברים",
                            valueText = "הודעות, מדיה, קישורים, נעיצה...",
                            onClick = { showPermissionsDialog = true }
                        )
                        HorizontalDivider(color = c.line)
                    }

                    if (info.kind != ChatKind.CHANNEL && info.supergroupId > 0L && (info.canRestrictMembers || info.canChangeInfo)) {
                        SettingsActionRow(
                            icon = Icons.Rounded.Timer,
                            title = "מצב איטי (Slow Mode)",
                            valueText = formatSlowModeLabel(info.slowModeDelaySec),
                            onClick = { showSlowModeDialog = true }
                        )
                        HorizontalDivider(color = c.line)
                    }

                    if (info.canChangeInfo) {
                        SettingsActionRow(
                            icon = Icons.Rounded.DeleteOutline,
                            title = "מחיקה אוטומטית של הודעות",
                            valueText = formatChatAutoDeleteLabel(info.messageAutoDeleteTime),
                            onClick = { showAutoDeleteDialog = true }
                        )
                        HorizontalDivider(color = c.line)

                        SettingsActionRow(
                            icon = Icons.Rounded.History,
                            title = "תגובות זמינות",
                            valueText = info.reactionsMode.label,
                            onClick = { showReactionsDialog = true }
                        )
                    }

                    if (info.kind == ChatKind.SUPERGROUP && info.canChangeInfo) {
                        HorizontalDivider(color = c.line)
                        SettingsToggleRow(
                            title = "היסטוריית צ'אט למצטרפים חדשים",
                            subtitle = if (info.isAllHistoryAvailable) "גלויה" else "מוסתרת",
                            checked = info.isAllHistoryAvailable,
                            onCheckedChange = onToggleHistoryAvailable
                        )
                        SettingsToggleRow(
                            title = "חובה להצטרף כדי לשלוח הודעות",
                            checked = info.joinToSendMessages,
                            onCheckedChange = { onToggleJoinSettings(it, info.joinByRequest) }
                        )
                        SettingsToggleRow(
                            title = "אישור מנהל למצטרפים חדשים",
                            checked = info.joinByRequest,
                            onCheckedChange = { onToggleJoinSettings(info.joinToSendMessages, it) }
                        )
                        if (info.canHideMembers) {
                            SettingsToggleRow(
                                title = "הסתר רשימת חברים",
                                checked = info.hasHiddenMembers,
                                onCheckedChange = onToggleHiddenMembers
                            )
                        }
                    }

                    if (info.kind == ChatKind.CHANNEL && info.canChangeInfo) {
                        HorizontalDivider(color = c.line)
                        SettingsActionRow(
                            icon = Icons.Rounded.Forum,
                            title = "קבוצת דיון מקושרת",
                            valueText = if (info.linkedChatId != 0L) info.linkedChatTitle.ifBlank { "קבוצה מקושרת" } else "ללא קבוצת דיון",
                            onClick = {
                                onLoadSuitableDiscussions()
                                showDiscussionDialog = true
                            }
                        )
                        HorizontalDivider(color = c.line)
                        SettingsToggleRow(
                            title = "חתום הודעות בשם המנהל",
                            checked = info.signMessages,
                            onCheckedChange = { onToggleSignMessages(it, info.showMessageSender) }
                        )
                        if (info.signMessages) {
                            SettingsToggleRow(
                                title = "הצג פרופיל הכותב ליד החתימה",
                                checked = info.showMessageSender,
                                onCheckedChange = { onToggleSignMessages(info.signMessages, it) }
                            )
                        }
                    }

                    if (info.isCreator) {
                        HorizontalDivider(color = c.line)
                        SettingsToggleRow(
                            title = "הגנת תוכן (איסור העברה ושמירה)",
                            checked = info.hasProtectedContent,
                            onCheckedChange = onToggleProtectedContent
                        )
                    }

                    if (info.kind == ChatKind.SUPERGROUP && info.isCreator) {
                        SettingsToggleRow(
                            title = "נושאים בקבוצה (Topics / Forum)",
                            checked = info.isForum,
                            onCheckedChange = onToggleForum
                        )
                    }

                    if (info.isForum) {
                        HorizontalDivider(color = c.line)
                        SettingsActionRow(
                            icon = Icons.Rounded.Topic,
                            title = "ניהול נושאים (${forumTopics.size})",
                            valueText = "יצירה, סגירה ומחיקת נושאים",
                            onClick = {
                                onLoadTopics()
                                showTopicsDialog = true
                            }
                        )
                    }

                    if (info.canUpgradeToSupergroup) {
                        HorizontalDivider(color = c.line)
                        SettingsActionRow(
                            icon = Icons.Rounded.Upgrade,
                            title = "שדרג לסופר-קבוצה",
                            valueText = "פותח קישורים ציבוריים, נושאים ויומן פעולות",
                            onClick = onUpgradeToSupergroup
                        )
                    }

                    if (info.isAdminOrCreator && info.supergroupId > 0L) {
                        HorizontalDivider(color = c.line)
                        SettingsActionRow(
                            icon = Icons.Rounded.Shield,
                            title = "פעולות אחרונות (יומן ניהול)",
                            valueText = "צפייה בשינויים ומחיקות מ-48 שעות אחרונות",
                            onClick = {
                                onLoadEventLog("", false)
                                showEventLogDialog = true
                            }
                        )
                    }

                    if (info.canGetStatistics) {
                        HorizontalDivider(color = c.line)
                        SettingsActionRow(
                            icon = Icons.Rounded.Analytics,
                            title = "סטטיסטיקות",
                            valueText = "צמיחה, צפיות ומעורבות",
                            onClick = {
                                onLoadStatistics(c.isDark)
                                showStatsDialog = true
                            }
                        )
                    }
                }
            }
        }

        // Members Section
        if (isGroupOrChannel && info.canGetMembers) {
            item {
                SettingsGroupCard(title = "חברים ומנהלים (${info.memberCount})") {
                    if (info.supergroupId > 0L) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val tabs = buildList {
                                add(MemberFilterTab.ALL)
                                add(MemberFilterTab.ADMINS)
                                if (info.isAdminOrCreator) {
                                    add(MemberFilterTab.RESTRICTED)
                                    add(MemberFilterTab.BANNED)
                                }
                            }
                            tabs.forEach { tab ->
                                FilterChip(
                                    selected = memberTab == tab,
                                    onClick = {
                                        memberTab = tab
                                        onFilterMembers(tab, memberQuery)
                                    },
                                    label = { Text(tab.label, fontSize = 12.sp) }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = memberQuery,
                            onValueChange = {
                                memberQuery = it
                                onFilterMembers(memberTab, it)
                            },
                            label = { Text("חיפוש חבר...") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            items(members, key = { "${it.userId}_${it.role.name}" }) { member ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(c.card)
                        .border(1.dp, c.gb, RoundedCornerShape(18.dp))
                        .clickable { selectedMember = member }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ZixAvatar(
                        title = member.name,
                        initials = member.initials,
                        avatarPath = member.avatarPath,
                        colorIndex = member.colorIndex,
                        size = 42.dp,
                        fontSizeSp = 15
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(member.name, color = c.ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        val sub = buildList {
                            if (member.username.isNotBlank()) add("\u2066@${member.username}\u2069")
                            if (member.tag.isNotBlank()) add(member.tag)
                        }.joinToString(" • ")
                        if (sub.isNotBlank()) {
                            Text(sub, color = c.mut, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    if (member.role != MemberRole.MEMBER) {
                        val badgeColor = when (member.role) {
                            MemberRole.CREATOR, MemberRole.ADMIN -> c.ac
                            MemberRole.BANNED -> ZixDangerRed
                            else -> c.mut
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(badgeColor.copy(alpha = 0.14f))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(member.role.label, color = badgeColor, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Leave / Delete Danger Zone
        if (isGroupOrChannel) {
            item {
                SettingsGroupCard {
                    SettingsActionRow(
                        icon = Icons.AutoMirrored.Rounded.ExitToApp,
                        title = if (info.kind == ChatKind.CHANNEL) "עזוב ערוץ" else "עזוב קבוצה",
                        tint = ZixDangerRed,
                        onClick = { showLeaveConfirm = true }
                    )
                    if (info.isCreator || info.canDeleteForAll) {
                        HorizontalDivider(color = c.line)
                        SettingsActionRow(
                            icon = Icons.Rounded.DeleteOutline,
                            title = if (info.kind == ChatKind.CHANNEL) "מחק ערוץ לצמיתות" else "מחק קבוצה לצמיתות",
                            tint = ZixDangerRed,
                            onClick = { showDeleteConfirm = true }
                        )
                    }
                }
            }
        }
    }

    // Dialogs
    val curInfo = info
    if (curInfo != null) {
        if (showEditInfoDialog) {
            EditGroupInfoDialog(
                info = curInfo,
                onDismiss = { showEditInfoDialog = false },
                onSave = onEditTitleAndDesc,
                onRemovePhoto = onRemovePhoto
            )
        }
        if (showUsernameDialog) {
            EditUsernameTypeDialog(
                currentUsername = curInfo.username,
                onDismiss = { showUsernameDialog = false },
                onSaveUsername = onSaveUsername
            )
        }
        if (showPermissionsDialog) {
            ChatPermissionsDialog(
                initial = curInfo.defaultPermissions,
                onDismiss = { showPermissionsDialog = false },
                onSave = onSavePermissions
            )
        }
        if (showSlowModeDialog) {
            val options = listOf(0 to "כבוי", 10 to "10 שניות", 30 to "30 שניות", 60 to "דקה אחת", 300 to "5 דקות", 900 to "15 דקות", 3600 to "שעה אחת")
            AlertDialog(
                onDismissRequest = { showSlowModeDialog = false },
                containerColor = c.card,
                title = { Text("מצב איטי (Slow Mode)", color = c.ink, fontWeight = FontWeight.Bold) },
                text = {
                    Column {
                        options.forEach { (sec, lbl) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        showSlowModeDialog = false
                                        onSetSlowMode(sec)
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = curInfo.slowModeDelaySec == sec, onClick = {
                                    showSlowModeDialog = false
                                    onSetSlowMode(sec)
                                })
                                Text(lbl, color = c.ink)
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { showSlowModeDialog = false }) { Text("סגור", color = c.ac) } }
            )
        }
        if (showAutoDeleteDialog) {
            val options = listOf(0 to "כבוי", 86400 to "יום אחד", 604800 to "שבוע אחד", 2592000 to "חודש אחד")
            AlertDialog(
                onDismissRequest = { showAutoDeleteDialog = false },
                containerColor = c.card,
                title = { Text("מחיקה אוטומטית בצ'אט", color = c.ink, fontWeight = FontWeight.Bold) },
                text = {
                    Column {
                        options.forEach { (sec, lbl) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        showAutoDeleteDialog = false
                                        onSetAutoDeleteTime(sec)
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = curInfo.messageAutoDeleteTime == sec, onClick = {
                                    showAutoDeleteDialog = false
                                    onSetAutoDeleteTime(sec)
                                })
                                Text(lbl, color = c.ink)
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { showAutoDeleteDialog = false }) { Text("סגור", color = c.ac) } }
            )
        }
        if (showReactionsDialog) {
            ReactionsConfigDialog(
                currentMode = curInfo.reactionsMode,
                currentEmojis = curInfo.selectedReactionEmojis,
                onDismiss = { showReactionsDialog = false },
                onSave = onSaveReactions
            )
        }
        if (showInviteLinksDialog) {
            InviteLinksDialog(
                links = inviteLinks,
                revokedLinks = revokedInviteLinks,
                onDismiss = { showInviteLinksDialog = false },
                onCreateLink = onCreateInviteLink,
                onRevokeLink = onRevokeInviteLink,
                onCopied = onShowMessage
            )
        }
        if (showJoinRequestsDialog) {
            JoinRequestsDialog(
                requests = joinRequests,
                onDismiss = { showJoinRequestsDialog = false },
                onProcessOne = onProcessJoinRequest,
                onProcessAll = onProcessAllJoinRequests
            )
        }
        if (showDiscussionDialog) {
            DiscussionGroupDialog(
                currentLinkedId = curInfo.linkedChatId,
                suitableChats = suitableDiscussionChats,
                onDismiss = { showDiscussionDialog = false },
                onSelectChat = onSetDiscussionGroup
            )
        }
        if (showEventLogDialog) {
            EventLogDialog(
                events = eventLog,
                onRefresh = onLoadEventLog,
                onDismiss = { showEventLogDialog = false }
            )
        }
        if (showStatsDialog) {
            ChatStatisticsDialog(
                stats = chatStats,
                onDismiss = { showStatsDialog = false }
            )
        }
        if (showTopicsDialog) {
            ForumTopicsDialog(
                topics = forumTopics,
                canManageTopics = curInfo.canManageTopics,
                onCreateTopic = onCreateTopic,
                onToggleClosed = onToggleTopicClosed,
                onDeleteTopic = onDeleteTopic,
                onDismiss = { showTopicsDialog = false }
            )
        }
        if (showAddMemberDialog) {
            AddGroupMemberDialog(
                contacts = contacts,
                onDismiss = { showAddMemberDialog = false },
                onAddUserId = { uid ->
                    showAddMemberDialog = false
                    onAddMember(uid)
                }
            )
        }

        selectedMember?.let { member ->
            MemberActionDialog(
                member = member,
                chatInfo = curInfo,
                onDismiss = { selectedMember = null },
                onOpenPrivateChat = { onOpenPrivateChat(member.userId) },
                onEditAdmin = { editingAdminMember = member },
                onEditTagOnly = { editingTagMember = member },
                onDemoteAdmin = { onDemoteOrUnban(member.userId) },
                onRestrictMember = { restrictingMember = member },
                onBanMember = { onBanMember(member.userId) },
                onUnbanOrUnrestrict = { onDemoteOrUnban(member.userId) },
                onTransferOwnership = { transferringMember = member }
            )
        }

        editingAdminMember?.let { m ->
            EditAdminRightsDialog(
                member = m,
                isChannel = curInfo.kind == ChatKind.CHANNEL,
                isSupergroup = curInfo.kind == ChatKind.SUPERGROUP,
                onDismiss = { editingAdminMember = null },
                onSave = { rights, tag ->
                    editingAdminMember = null
                    onPromoteAdmin(m.userId, rights, tag)
                }
            )
        }

        editingTagMember?.let { m ->
            EditMemberTagDialog(
                member = m,
                onDismiss = { editingTagMember = null },
                onSave = { tag ->
                    editingTagMember = null
                    onSetMemberTag(m.userId, tag)
                }
            )
        }

        restrictingMember?.let { m ->
            RestrictMemberDialog(
                member = m,
                defaultPerms = curInfo.defaultPermissions,
                onDismiss = { restrictingMember = null },
                onSave = { perms, until ->
                    restrictingMember = null
                    onRestrictMember(m.userId, perms, until)
                }
            )
        }

        transferringMember?.let { m ->
            TransferOwnershipDialog(
                member = m,
                chatTitle = curInfo.title,
                onDismiss = { transferringMember = null },
                onTransfer = { pwd ->
                    transferringMember = null
                    onTransferOwnership(m.userId, pwd)
                }
            )
        }

        if (showLeaveConfirm) {
            AlertDialog(
                onDismissRequest = { showLeaveConfirm = false },
                containerColor = c.card,
                title = { Text("עזיבה", color = c.ink, fontWeight = FontWeight.Bold) },
                text = { Text("האם לעזוב את \"${curInfo.title}\"?", color = c.mut) },
                confirmButton = {
                    TextButton(onClick = {
                        showLeaveConfirm = false
                        onLeaveChat()
                    }) { Text("עזוב", color = ZixDangerRed, fontWeight = FontWeight.Bold) }
                },
                dismissButton = { TextButton(onClick = { showLeaveConfirm = false }) { Text("ביטול", color = c.mut) } }
            )
        }

        if (showDeleteConfirm) {
            AlertDialog(
                onDismissRequest = { showDeleteConfirm = false },
                containerColor = c.card,
                title = { Text("מחיקת צ'אט", color = ZixDangerRed, fontWeight = FontWeight.Bold) },
                text = { Text("פעולה זו תמחק את \"${curInfo.title}\" עבור כולם ולא ניתן לבטלה.", color = c.ink) },
                confirmButton = {
                    TextButton(onClick = {
                        showDeleteConfirm = false
                        onDeleteChat()
                    }) { Text("מחק לצמיתות", color = ZixDangerRed, fontWeight = FontWeight.Bold) }
                },
                dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("ביטול", color = c.mut) } }
            )
        }
    }

        pendingCropUri?.let { uri ->
            ImageCropOverlay(
                sourceUri = uri,
                title = "חיתוך תמונת צ'אט",
                circularMask = true,
                onCancel = { pendingCropUri = null },
                onCropped = { path ->
                    pendingCropUri = null
                    onUploadCroppedPhoto(path)
                },
                onError = { msg ->
                    pendingCropUri = null
                    onShowMessage(msg)
                }
            )
        }
    }
}

private fun formatSlowModeLabel(seconds: Int): String = when {
    seconds <= 0 -> "כבוי"
    seconds < 60 -> "$seconds שניות"
    seconds == 60 -> "דקה אחת"
    seconds < 3600 -> "${seconds / 60} דקות"
    else -> "שעה אחת"
}

private fun formatChatAutoDeleteLabel(seconds: Int): String = when {
    seconds <= 0 -> "כבוי"
    seconds == 86400 -> "יום אחד"
    seconds == 604800 -> "שבוע אחד"
    seconds >= 2592000 -> "${seconds / 2592000} חודשים"
    else -> "${seconds / 3600} שעות"
}
