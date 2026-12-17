package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.tdlib.ContactUi
import com.example.ui.components.GlassCircleButton
import com.example.ui.components.ZixAvatar
import com.example.ui.theme.LocalZixColors

@Composable
fun ContactsScreen(
    contacts: List<ContactUi>,
    searchQuery: String,
    searchExpanded: Boolean,
    glassEnabled: Boolean,
    onToggleSearch: () -> Unit,
    onSearchChange: (String) -> Unit,
    onContactClick: (Long) -> Unit,
    onBackToChats: () -> Unit
) {
    BackHandler { onBackToChats() }

    val c = LocalZixColors.current
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 14.dp,
            end = 14.dp,
            top = statusTop,
            bottom = navBottom + 104.dp
        )
    ) {
        item(key = "contacts_header", contentType = "header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "אנשי קשר",
                    color = c.ink,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                GlassCircleButton(
                    icon = Icons.Rounded.Search,
                    contentDescription = "חיפוש אנשי קשר",
                    onClick = onToggleSearch,
                    glassEnabled = glassEnabled,
                    modifier = Modifier.testTag("contacts_search_toggle")
                )
            }
        }

        item(key = "contacts_search", contentType = "search") {
            AnimatedVisibility(visible = searchExpanded) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                        .height(46.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(c.card.copy(alpha = if (c.isDark) 0.80f else 0.92f))
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = c.mut,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "חיפוש אנשי קשר",
                                color = c.mut,
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = c.ink),
                            cursorBrush = SolidColor(c.ac),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("contacts_search_input")
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "נקה",
                                tint = c.mut,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        if (contacts.isEmpty()) {
            item(key = "contacts_empty", contentType = "empty") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(c.card.copy(alpha = if (c.isDark) 0.80f else 0.92f))
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "לא נמצאו אנשי קשר",
                        color = c.mut,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
        } else {
            itemsIndexed(
                items = contacts,
                key = { _, item -> item.userId },
                contentType = { _, _ -> "contact_row" }
            ) { index, contact ->
                val shape = when {
                    contacts.size == 1 -> RoundedCornerShape(26.dp)
                    index == 0 -> RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
                    index == contacts.lastIndex -> RoundedCornerShape(bottomStart = 26.dp, bottomEnd = 26.dp)
                    else -> RoundedCornerShape(0.dp)
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(c.card.copy(alpha = if (c.isDark) 0.80f else 0.92f))
                        .clickable { onContactClick(contact.userId) }
                        .testTag("contact_item_${contact.userId}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ZixAvatar(
                            title = contact.fullName,
                            initials = contact.initials,
                            avatarPath = contact.avatarPath,
                            colorIndex = contact.avatarColorIndex,
                            size = 52.dp,
                            fontSizeSp = 20
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = contact.fullName,
                                color = c.ink,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = contact.statusText,
                                color = if (contact.isOnline) c.ac else c.mut,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (index < contacts.lastIndex) {
                        HorizontalDivider(color = c.line, thickness = 1.dp)
                    }
                }
            }
        }
    }
}
