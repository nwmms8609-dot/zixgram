package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.firebase.AnnouncementDoc
import com.example.data.firebase.AppUpdateDoc
import com.example.data.firebase.ContactLinkItem
import com.example.data.firebase.FirebaseConnectionStatus
import com.example.data.firebase.UserReportDoc
import com.example.data.firebase.ZixAiBotProfile
import com.example.data.firebase.ZixFirebaseRulesHelper
import com.example.ui.components.ZixGlassButton
import com.example.ui.components.ZixGlassButtonStyle
import com.example.ui.components.ZixGlassChip
import com.example.ui.components.ZixGlassIconButton
import com.example.ui.theme.LocalZixColors
import com.example.ui.theme.ZixDangerRed
import com.example.ui.theme.ZixSuccessGreen
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminPanelSubScreen(
    firebaseUid: String?,
    firebaseEmail: String?,
    firebaseConnectionStatus: FirebaseConnectionStatus = FirebaseConnectionStatus(),
    isServerAdminVerified: Boolean,
    isAdminVerifying: Boolean,
    adminErrorMessage: String?,
    isBusy: Boolean,
    imageUploadProgress: Float?,
    apkUploadProgress: Float?,
    announcements: List<AnnouncementDoc>,
    users: List<UserReportDoc>,
    contactLinks: List<ContactLinkItem>,
    updates: List<AppUpdateDoc>,
    glassEnabled: Boolean,
    onBack: () -> Unit,
    onSignInGoogleAdmin: () -> Unit,
    onVerifyAdminAccess: () -> Unit,
    onCheckFirebaseConnection: () -> Unit = {},
    onUploadAnnouncementImage: (Uri, (String) -> Unit) -> Unit,
    onSaveAnnouncement: (AnnouncementDoc) -> Unit,
    onToggleAnnouncementEnabled: (String, Boolean) -> Unit,
    onDeleteAnnouncement: (String) -> Unit,
    onSendAlert: (title: String, body: String, targetAll: Boolean, selectedUsers: List<UserReportDoc>, sendEmail: Boolean) -> Unit,
    onSaveContactLinks: (List<ContactLinkItem>) -> Unit,
    onPublishUpdate: (
        apkUri: Uri?,
        apkFileName: String,
        apkSizeBytes: Long,
        fallbackApkUrl: String,
        versionCode: Long,
        versionName: String,
        releaseNotes: String,
        mandatory: Boolean,
        onDone: (Boolean) -> Unit
    ) -> Unit,
    onCancelApkUpload: () -> Unit,
    onDeleteUpdate: (AppUpdateDoc) -> Unit,
    onEditUpdate: (
        update: AppUpdateDoc,
        releaseNotes: String,
        mandatory: Boolean,
        apkUrl: String,
        onDone: (Boolean) -> Unit
    ) -> Unit = { _, _, _, _, done -> done(false) },
    onShowMessage: (String) -> Unit,
    silverPayments: List<com.example.data.silver.SilverPaymentDoc> = emptyList(),
    silverReferrals: List<com.example.data.silver.SilverReferralDoc> = emptyList(),
    silverUsers: List<com.example.data.silver.SilverUserDoc> = emptyList(),
    silverPaymentConfig: com.example.data.silver.SilverPaymentConfig =
        com.example.data.silver.SilverPaymentConfig(),
    onDecideSilverPayment: (com.example.data.silver.SilverPaymentDoc, Boolean) -> Unit = { _, _ -> },
    onSaveSilverPaymentConfig: (com.example.data.silver.SilverPaymentConfig) -> Unit = {},
    zixAiBotProfile: ZixAiBotProfile = ZixAiBotProfile(),
    onSaveZixAiBotProfile: (ZixAiBotProfile) -> Unit = {}
) {
    val c = LocalZixColors.current
    var selectedTab by remember { mutableIntStateOf(0) }

    LaunchedEffect(firebaseUid) {
        onCheckFirebaseConnection()
        if (!firebaseUid.isNullOrBlank()) {
            onVerifyAdminAccess()
        }
    }

    SettingsSubScreenScaffold(
        title = "פאנל ניהול Zix",
        glassEnabled = glassEnabled,
        onBack = onBack
    ) {
        // Always-visible live Firebase telemetry & connection status card
        item {
            val isConn = firebaseConnectionStatus.isConnected
            val statusColor = if (isConn) ZixSuccessGreen else ZixDangerRed
            SettingsGroupCard(title = "סטטוס חיבור Firebase") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (isConn) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text(
                                text = "Firebase מחובר: ${if (isConn) "כן" else "לא"} (Firebase connected: ${if (isConn) "yes" else "no"})",
                                color = statusColor,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("admin_firebase_connected_status")
                            )
                            Text(
                                text = "משתמשים שנקראו: ${users.size}",
                                color = c.ink,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.testTag("admin_users_read_count")
                            )
                        }
                    }
                    ZixGlassIconButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = "רענן בדיקת חיבור",
                        onClick = onCheckFirebaseConnection,
                        tint = c.ac
                    )
                }
                Text(
                    text = "פרויקט: ${firebaseConnectionStatus.projectId} • מסד נתונים: ${firebaseConnectionStatus.databaseId.ifBlank { "default" }}",
                    color = c.mut,
                    fontSize = 11.5.sp
                )
                Text(
                    text = firebaseConnectionStatus.detail,
                    color = c.mut,
                    fontSize = 11.5.sp
                )
                if (!firebaseUid.isNullOrBlank()) {
                    Text(
                        text = "חשבון מחובר: ${firebaseEmail.orEmpty().ifBlank { firebaseUid }} • UID: $firebaseUid",
                        color = c.ac,
                        fontSize = 11.5.sp
                    )
                }
            }
        }

        // 6.2 automatic crash reports from users' devices.
        item {
            var crashes by remember { mutableStateOf<List<String>>(emptyList()) }
            var crashesLoaded by remember { mutableStateOf(false) }
            LaunchedEffect(isServerAdminVerified) {
                if (!isServerAdminVerified) return@LaunchedEffect
                com.google.firebase.firestore.FirebaseFirestore.getInstance()
                    .collection("crash_reports")
                    .orderBy(
                        "createdAtMs",
                        com.google.firebase.firestore.Query.Direction.DESCENDING
                    )
                    .limit(20)
                    .get()
                    .addOnSuccessListener { snap ->
                        crashes = snap.documents.map { doc ->
                            val v = doc.getString("versionName").orEmpty()
                            val device = doc.getString("device").orEmpty()
                            val first = doc.getString("stack").orEmpty()
                                .lineSequence().firstOrNull().orEmpty()
                            "גרסה $v • $device\n$first"
                        }
                        crashesLoaded = true
                    }
                    .addOnFailureListener { crashesLoaded = true }
            }
            SettingsGroupCard(title = "דיווחי קריסות (${crashes.size})") {
                if (!crashesLoaded) {
                    Text("טוען…", color = c.mut, fontSize = 13.sp)
                } else if (crashes.isEmpty()) {
                    Text("אין דיווחי קריסות. 🎉", color = c.mut, fontSize = 13.5.sp)
                } else {
                    crashes.forEachIndexed { idx, line ->
                        Text(line, color = c.ink, fontSize = 12.5.sp)
                        if (idx < crashes.lastIndex) HorizontalDivider(color = c.line)
                    }
                }
            }
        }

        // 6.2 ratings / bug reports with in-app screenshots.
        item {
            var feedback by remember {
                mutableStateOf<List<Triple<String, String, String>>>(emptyList())
            }
            var feedbackLoaded by remember { mutableStateOf(false) }
            LaunchedEffect(isServerAdminVerified) {
                if (!isServerAdminVerified) return@LaunchedEffect
                com.google.firebase.firestore.FirebaseFirestore.getInstance()
                    .collection("feedback")
                    .orderBy(
                        "updatedAtMs",
                        com.google.firebase.firestore.Query.Direction.DESCENDING
                    )
                    .limit(30)
                    .get()
                    .addOnSuccessListener { snap ->
                        feedback = snap.documents.map { doc ->
                            Triple(
                                "⭐".repeat((doc.getLong("stars") ?: 0L).toInt()),
                                doc.getString("text").orEmpty(),
                                doc.getString("screenshot").orEmpty()
                            )
                        }
                        feedbackLoaded = true
                    }
                    .addOnFailureListener { feedbackLoaded = true }
            }
            SettingsGroupCard(title = "דירוגים ודיווחים (${feedback.size})") {
                if (!feedbackLoaded) {
                    Text("טוען…", color = c.mut, fontSize = 13.sp)
                } else if (feedback.isEmpty()) {
                    Text("אין דירוגים עדיין.", color = c.mut, fontSize = 13.5.sp)
                } else {
                    feedback.forEachIndexed { idx, (stars, text, shot) ->
                        Text(stars, fontSize = 15.sp)
                        if (text.isNotBlank()) {
                            Text(text, color = c.ink, fontSize = 13.5.sp)
                        }
                        if (shot.isNotBlank()) {
                            val bmp = remember(shot) {
                                runCatching {
                                    val bytes = android.util.Base64.decode(
                                        shot, android.util.Base64.DEFAULT
                                    )
                                    android.graphics.BitmapFactory
                                        .decodeByteArray(bytes, 0, bytes.size)
                                }.getOrNull()
                            }
                            if (bmp != null) {
                                androidx.compose.foundation.Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "צילום מסך מהדיווח",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                )
                            }
                        }
                        if (idx < feedback.lastIndex) HorizontalDivider(color = c.line)
                    }
                }
            }
        }

        if (firebaseUid.isNullOrBlank() || !isServerAdminVerified) {
            item {
                SettingsGroupCard(title = "אימות מנהל בשרת (Google Sign-In + Firestore UID)") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = c.ac,
                            modifier = Modifier.size(26.dp)
                        )
                        Text(
                            text = if (firebaseUid.isNullOrBlank()) {
                                "יש להתחבר עם חשבון Google של המנהל (${ZixFirebaseRulesHelper.ADMIN_EMAIL}) כדי לאמת הרשאות מול כללי האבטחה ב-Firestore."
                            } else {
                                "מחובר בתור ${firebaseEmail ?: firebaseUid}, אך השרת טרם אישר הרשאת מנהל במסמך /admins/$firebaseUid או באימייל מאומת."
                            },
                            color = c.ink,
                            fontSize = 13.sp,
                            lineHeight = 19.sp
                        )
                    }
                    if (!adminErrorMessage.isNullOrBlank()) {
                        Text(
                            text = adminErrorMessage,
                            color = ZixDangerRed,
                            fontSize = 12.5.sp
                        )
                    }
                    if (isAdminVerifying) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(color = c.ac, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text("מאמת הרשאות מול השרת...", color = c.ac, fontSize = 13.sp)
                        }
                    } else {
                        ZixGlassButton(
                            text = if (firebaseUid.isNullOrBlank()) "התחבר עם Google כמנהל" else "החלף חשבון Google",
                            onClick = onSignInGoogleAdmin,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_google_signin_button"),
                            style = ZixGlassButtonStyle.Accent
                        )
                        if (!firebaseUid.isNullOrBlank()) {
                            ZixGlassButton(
                                text = "בדוק שוב הרשאות מנהל בשרת",
                                onClick = onVerifyAdminAccess,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        } else {
            item {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val tabs = listOf(
                        Triple(0, "הכרזות (${announcements.size})", Icons.Rounded.Campaign),
                        Triple(1, "משתמשים (${users.size})", Icons.Rounded.Group),
                        Triple(2, "התראות", Icons.Rounded.NotificationsActive),
                        Triple(3, "קישורים (${contactLinks.size})", Icons.Rounded.Link),
                        Triple(4, "עדכונים (${updates.size})", Icons.Rounded.SystemUpdateAlt),
                        Triple(
                            5,
                            "כסף (${silverPayments.count { it.status == "pending" }})",
                            Icons.Rounded.VerifiedUser
                        ),
                        Triple(6, "בוט Zix AI", Icons.Rounded.AutoAwesome)
                    )
                    tabs.forEach { (idx, label, icon) ->
                        ZixGlassChip(
                            text = label,
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            modifier = Modifier.testTag("admin_tab_$idx"),
                            icon = icon
                        )
                    }
                }
            }

            if (!adminErrorMessage.isNullOrBlank()) {
                item {
                    SettingsGroupCard {
                        Text(adminErrorMessage, color = ZixDangerRed, fontSize = 12.5.sp)
                    }
                }
            }

            when (selectedTab) {
                0 -> item {
                    AdminAnnouncementsManager(
                        announcements = announcements,
                        isBusy = isBusy,
                        imageUploadProgress = imageUploadProgress,
                        onUploadImage = onUploadAnnouncementImage,
                        onSaveAnnouncement = onSaveAnnouncement,
                        onToggleEnabled = onToggleAnnouncementEnabled,
                        onDeleteAnnouncement = onDeleteAnnouncement
                    )
                }
                1 -> item {
                    AdminUsersListCard(users = users)
                }
                2 -> item {
                    AdminAlertsManager(
                        users = users,
                        isBusy = isBusy,
                        onSendAlert = onSendAlert
                    )
                }
                3 -> item {
                    AdminContactLinksManager(
                        initialLinks = contactLinks,
                        isBusy = isBusy,
                        onSaveLinks = onSaveContactLinks
                    )
                }
                4 -> item {
                    AdminUpdatesManager(
                        updates = updates,
                        isBusy = isBusy,
                        apkUploadProgress = apkUploadProgress,
                        onPublishUpdate = onPublishUpdate,
                        onCancelUpload = onCancelApkUpload,
                        onDeleteUpdate = onDeleteUpdate,
                        onEditUpdate = onEditUpdate,
                        onShowMessage = onShowMessage
                    )
                }
                6 -> item {
                    AdminBotProfileManager(
                        profile = zixAiBotProfile,
                        isBusy = isBusy,
                        onSave = onSaveZixAiBotProfile
                    )
                }
                5 -> item {
                    AdminSilverManager(
                        payments = silverPayments,
                        referrals = silverReferrals,
                        users = silverUsers,
                        config = silverPaymentConfig,
                        isBusy = isBusy,
                        onDecide = onDecideSilverPayment,
                        onSaveConfig = onSaveSilverPaymentConfig
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminUsersListCard(users: List<UserReportDoc>) {
    val c = LocalZixColors.current
    val nowMs = remember(users) { System.currentTimeMillis() }
    val onlineCount = remember(users, nowMs) {
        users.count { ZixFirebaseRulesHelper.isUserOnline(it.lastSeen, nowMs) }
    }
    val fmt = remember { SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()) }

    SettingsGroupCard(title = "משתמשים מדווחים (${users.size}) • מחוברים כעת: $onlineCount") {
        if (users.isEmpty()) {
            Text(
                text = "אין משתמשים רשומים ב-Firestore עדיין. מ-4.7 כל מי שנכנס מחבר Google ומופיע כאן עם המייל שלו.",
                color = c.mut,
                fontSize = 13.sp
            )
        } else {
            users.forEachIndexed { idx, u ->
                val isOnline = ZixFirebaseRulesHelper.isUserOnline(u.lastSeen, nowMs)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (isOnline) ZixSuccessGreen else c.mut.copy(alpha = 0.4f))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = u.displayName.ifBlank { "משתמש ללא שם" } +
                                if (u.username.isNotBlank()) " (@${u.username})" else "",
                            color = c.ink,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        val seenStr = u.lastSeen?.toDate()?.let { fmt.format(Date(it.time)) } ?: "לא ידוע"
                        Text(
                            text = "TG: ${u.telegramUserId} • v${u.appVersion.ifBlank { "?" }} • נצפה: $seenStr",
                            color = c.mut,
                            fontSize = 11.5.sp
                        )
                        if (u.emailForUpdates.isNotBlank()) {
                            Text(
                                text = "מייל Google: ${u.emailForUpdates}",
                                color = c.ac,
                                fontSize = 11.5.sp
                            )
                        }
                    }
                    Text(
                        text = if (isOnline) "מחובר" else "לא מקוון",
                        color = if (isOnline) ZixSuccessGreen else c.mut,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (idx < users.lastIndex) HorizontalDivider(color = c.line)
            }
        }
    }
}


@Composable
private fun AdminBotProfileManager(
    profile: ZixAiBotProfile,
    isBusy: Boolean,
    onSave: (ZixAiBotProfile) -> Unit
) {
    val c = LocalZixColors.current
    var name by remember(profile) { mutableStateOf(profile.name) }
    var bio by remember(profile) { mutableStateOf(profile.bio) }
    var personality by remember(profile) { mutableStateOf(profile.personality) }
    var buttonLabel by remember(profile) { mutableStateOf(profile.buttonLabel) }
    var buttonUrl by remember(profile) { mutableStateOf(profile.buttonUrl) }

    SettingsGroupCard(title = "פרופיל בוט Zix AI") {
        Text(
            text = "השם והתיאור מופיעים בפרופיל הבוט בצ'אט. האישיות מתווספת להוראות הבוט בכל תשובה. הכפתור מופיע בפרופיל ופותח את הקישור.",
            color = c.mut,
            fontSize = 12.5.sp
        )
        OutlinedTextField(
            value = name,
            onValueChange = { name = it.take(60) },
            label = { Text("שם הבוט") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = bio,
            onValueChange = { bio = it.take(500) },
            label = { Text("תיאור בפרופיל") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = personality,
            onValueChange = { personality = it.take(2000) },
            label = { Text("אישיות הבוט (איך יענה)") },
            placeholder = { Text("למשל: ענה בקצרה ועם הומור, כמו חבר") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = buttonLabel,
            onValueChange = { buttonLabel = it.take(60) },
            label = { Text("טקסט כפתור בפרופיל") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = buttonUrl,
            onValueChange = { buttonUrl = it.take(1000) },
            label = { Text("קישור הכפתור (https://…)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        ZixGlassButton(
            text = "שמור פרופיל בוט",
            onClick = {
                onSave(
                    ZixAiBotProfile(
                        name = name.trim().ifBlank { "Zix AI" },
                        bio = bio.trim(),
                        personality = personality.trim(),
                        buttonLabel = buttonLabel.trim(),
                        buttonUrl = buttonUrl.trim()
                    )
                )
            },
            enabled = !isBusy,
            style = ZixGlassButtonStyle.Accent,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_bot_profile_save")
        )
    }
}
