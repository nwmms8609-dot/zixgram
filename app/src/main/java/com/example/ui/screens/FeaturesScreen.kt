package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.prefs.ZixFeatureItem
import com.example.ui.components.GlassCircleButton
import com.example.ui.components.ZixSwitch
import com.example.ui.theme.LocalZixColors

@Composable
fun FeaturesScreen(
    features: List<Pair<ZixFeatureItem, Boolean>>,
    searchQuery: String,
    glassEnabled: Boolean,
    onSearchChange: (String) -> Unit,
    onToggleFeature: (Int, Boolean) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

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
        item(key = "features_header", contentType = "header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassCircleButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "חזרה להגדרות",
                    onClick = onBack,
                    glassEnabled = glassEnabled,
                    modifier = Modifier.testTag("features_back_button")
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "פיצ’רים",
                    color = c.ink,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Search bar matching .sch
        item(key = "features_search", contentType = "search") {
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
                            text = "חיפוש בפיצ’רים",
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
                            .testTag("features_search_input")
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

        if (features.isEmpty()) {
            item(key = "features_empty", contentType = "empty") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(c.card.copy(alpha = if (c.isDark) 0.80f else 0.92f))
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "לא נמצא פיצ’ר כזה",
                        color = c.ink,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        } else {
            itemsIndexed(
                items = features,
                key = { _, pair -> pair.first.index },
                contentType = { _, _ -> "feature_row" }
            ) { index, (feature, isOn) ->
                val shape = when {
                    features.size == 1 -> RoundedCornerShape(26.dp)
                    index == 0 -> RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
                    index == features.lastIndex -> RoundedCornerShape(bottomStart = 26.dp, bottomEnd = 26.dp)
                    else -> RoundedCornerShape(0.dp)
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(c.card.copy(alpha = if (c.isDark) 0.80f else 0.92f))
                        .clickable { onToggleFeature(feature.index, !isOn) }
                        .testTag("feature_row_${feature.index}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = feature.title,
                                color = c.ink,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(c.acs)
                                    .padding(horizontal = 7.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = "by Zix",
                                    color = c.ac,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        ZixSwitch(
                            checked = isOn,
                            onCheckedChange = { onToggleFeature(feature.index, it) },
                            modifier = Modifier.testTag("feature_switch_${feature.index}")
                        )
                    }
                    if (index < features.lastIndex) {
                        HorizontalDivider(color = c.line, thickness = 1.dp)
                    }
                }
            }
        }
    }
}
