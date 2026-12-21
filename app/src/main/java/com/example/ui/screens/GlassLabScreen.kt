package com.example.ui.screens

import androidx.activity.compose.BackHandler
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Backspace
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ZixTab
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.LocalZixBackdrop
import com.example.ui.components.LocalZixGlassSettings
import com.example.ui.components.ZixGlassButton
import com.example.ui.components.ZixGlassButtonStyle
import com.example.ui.components.ZixGlassCapsule
import com.example.ui.components.ZixGlassBar
import com.example.ui.components.ZixGlassChip
import com.example.ui.components.ZixGlassDialog
import com.example.ui.components.ZixGlassFab
import com.example.ui.components.ZixGlassIconButton
import com.example.ui.components.ZixGlassKey
import com.example.ui.components.ZixGlassMenu
import com.example.ui.components.ZixGlassMenuDivider
import com.example.ui.components.ZixGlassMenuItem
import com.example.ui.components.ZixGlassSegmented
import com.example.ui.components.ZixGlassSettings
import com.example.ui.components.ZixGlassSheet
import com.example.ui.components.ZixGlassSlider
import com.example.ui.components.ZixGlassSwitch
import com.example.ui.components.ZixGlassSwitchRow
import com.example.ui.components.ZixGlassTabBar
import com.example.ui.components.ZixMorphAnchor
import com.example.ui.components.rememberZixBackdropState
import com.example.ui.components.zixBackdropSource
import com.example.ui.theme.LocalZixColors

/**
 * Glass Lab: live playground for the liquid-glass design system
 * (ZixGlassComponents.kt) plus the coverage audit table.
 *
 * The screen is controlled: the caller owns [settings] (normally
 * ZixPrefsState.glass* mapped to [ZixGlassSettings]) and persists
 * every change through the granular callbacks (normally the
 * ZixPreferencesRepository.setGlass* setters). The lab re-provides
 * [LocalZixGlassSettings] itself, so it reflects the sliders even
 * before the app root wires the provider.
 *
 * Everything floats over a recorded backdrop (colourful gradient +
 * blobs, or a dark variant) so refraction/blur/rim changes are
 * visible on real glass, not on a flat page.
 */
@Composable
fun GlassLabScreen(
    settings: ZixGlassSettings,
    onIntensityChange: (Float) -> Unit,
    onRefractionChange: (Float) -> Unit,
    onBlurChange: (Float) -> Unit,
    onRimChange: (Float) -> Unit,
    onClearChange: (Boolean) -> Unit,
    onPerformanceChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    activeTab: ZixTab = ZixTab.SETTINGS,
    unreadCount: Int = 0,
    onSelectTab: (ZixTab) -> Unit = {}
) {
    val c = LocalZixColors.current
    // System back closes the lab instead of leaving the app.
    if (onBack != null) {
        BackHandler { onBack() }
    }
    val backdrop = rememberZixBackdropState()
    var darkBackdrop by remember { mutableStateOf(false) }
    var page by remember { mutableStateOf(0) } // 0 = lab, 1 = coverage

    Box(modifier = modifier.fillMaxSize()) {
        // Colourful / dark backdrop the glass refracts.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .zixBackdropSource(backdrop)
                .background(
                    Brush.verticalGradient(
                        colors = if (darkBackdrop) {
                            listOf(
                                Color(0xFF05070D),
                                Color(0xFF0B1220),
                                Color(0xFF101A2E)
                            )
                        } else {
                            listOf(
                                Color(0xFF1D4ED8),
                                Color(0xFF7C3AED),
                                Color(0xFFDB2777),
                                Color(0xFFF59E0B)
                            )
                        }
                    )
                )
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val blobAlpha = if (darkBackdrop) 0.35f else 0.55f
                drawCircle(
                    color = Color(0xFF22D3EE).copy(alpha = blobAlpha),
                    radius = size.minDimension * 0.42f,
                    center = Offset(size.width * 0.12f, size.height * 0.16f)
                )
                drawCircle(
                    color = Color(0xFFFACC15).copy(alpha = blobAlpha),
                    radius = size.minDimension * 0.34f,
                    center = Offset(size.width * 0.92f, size.height * 0.38f)
                )
                drawCircle(
                    color = Color(0xFF34D399).copy(alpha = blobAlpha),
                    radius = size.minDimension * 0.46f,
                    center = Offset(size.width * 0.20f, size.height * 0.78f)
                )
                drawCircle(
                    color = Color(0xFFF472B6).copy(alpha = blobAlpha),
                    radius = size.minDimension * 0.30f,
                    center = Offset(size.width * 0.88f, size.height * 0.94f)
                )
            }
        }

        CompositionLocalProvider(
            LocalZixBackdrop provides backdrop,
            LocalZixGlassSettings provides settings
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp)
            ) {
                Spacer(Modifier.height(8.dp))
                ZixGlassBar(backdrop = backdrop) {
                    if (onBack != null) {
                        ZixGlassIconButton(
                            icon = Icons.Rounded.ArrowBack,
                            contentDescription = "חזרה",
                            onClick = onBack,
                            backdrop = backdrop
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Glass Lab",
                            color = c.ink,
                            fontSize = 20.sp,
                            lineHeight = 24.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "מערכת עיצוב הזכוכית של Zix",
                            color = c.mut,
                            fontSize = 13.sp,
                            lineHeight = 17.sp
                        )
                    }
                    ZixGlassChip(
                        text = if (darkBackdrop) "רקע צבעוני" else "רקע כהה",
                        selected = darkBackdrop,
                        onClick = { darkBackdrop = !darkBackdrop },
                        backdrop = backdrop
                    )
                }

                Spacer(Modifier.height(12.dp))
                ZixGlassSegmented(
                    options = listOf("מעבדה", "כיסוי"),
                    selectedIndex = page,
                    onSelect = { page = it },
                    backdrop = backdrop
                )
                Spacer(Modifier.height(12.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (page == 0) {
                        GlassLabControls(
                            settings = settings,
                            backdrop = backdrop,
                            onIntensityChange = onIntensityChange,
                            onRefractionChange = onRefractionChange,
                            onBlurChange = onBlurChange,
                            onRimChange = onRimChange,
                            onClearChange = onClearChange,
                            onPerformanceChange = onPerformanceChange
                        )
                        GlassLabGallery(
                            backdrop = backdrop,
                            activeTab = activeTab,
                            unreadCount = unreadCount,
                            onSelectTab = onSelectTab
                        )
                    } else {
                        GlassCoverageTable(backdrop = backdrop)
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}

/** Device capability + the four tuning sliders + variant switches. */
@Composable
private fun GlassLabControls(
    settings: ZixGlassSettings,
    backdrop: com.example.ui.components.ZixBackdropState,
    onIntensityChange: (Float) -> Unit,
    onRefractionChange: (Float) -> Unit,
    onBlurChange: (Float) -> Unit,
    onRimChange: (Float) -> Unit,
    onClearChange: (Boolean) -> Unit,
    onPerformanceChange: (Boolean) -> Unit
) {
    val c = LocalZixColors.current
    val sdk = Build.VERSION.SDK_INT
    val lensSupported = sdk >= Build.VERSION_CODES.TIRAMISU // API 33, AGSL lens
    val blurSupported = sdk >= Build.VERSION_CODES.S // API 31, RenderEffect blur

    LabSection(title = "מכשיר", backdrop = backdrop) {
        LabInfoRow("גרסת Android (SDK)", sdk.toString())
        LabInfoRow(
            "עדשת שבירה (lens, API 33+)",
            if (lensSupported) "נתמך" else "לא נתמך — חלופה רכה"
        )
        LabInfoRow(
            "טשטוש רקע (blur, API 31+)",
            if (blurSupported) "נתמך" else "לא נתמך — גוון בלבד"
        )
        LabInfoRow(
            "מצב נוכחי",
            buildString {
                append(if (settings.clear) "Clear" else "Regular")
                if (settings.performance) append(" · Performance")
            }
        )
    }

    LabSection(title = "כוונון זכוכית", backdrop = backdrop) {
        LabSliderRow(
            label = "עוצמה כללית",
            value = settings.intensity,
            onValueChange = onIntensityChange,
            backdrop = backdrop
        )
        LabSliderRow(
            label = "שבירה (refraction)",
            value = settings.refraction,
            onValueChange = onRefractionChange,
            backdrop = backdrop
        )
        LabSliderRow(
            label = "טשטוש (blur)",
            value = settings.blur,
            onValueChange = onBlurChange,
            backdrop = backdrop
        )
        LabSliderRow(
            label = "שפת אור (rim)",
            value = settings.rim,
            onValueChange = onRimChange,
            backdrop = backdrop
        )

        Spacer(Modifier.height(6.dp))
        Text(
            text = "סוג זכוכית",
            color = c.ink,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(Modifier.height(8.dp))
        ZixGlassSegmented(
            options = listOf("Regular", "Clear"),
            selectedIndex = if (settings.clear) 1 else 0,
            onSelect = { onClearChange(it == 1) },
            backdrop = backdrop
        )
        Spacer(Modifier.height(6.dp))
        ZixGlassSwitchRow(
            title = "מצב ביצועים (Performance)",
            subtitle = "בלי דגימת רקע — גוון ושפה בלבד, הכי זול",
            checked = settings.performance,
            onCheckedChange = onPerformanceChange
        )
        Spacer(Modifier.height(10.dp))
        ZixGlassButton(
            text = "איפוס לברירת מחדל",
            onClick = {
                onIntensityChange(1f)
                onRefractionChange(1f)
                onBlurChange(1f)
                onRimChange(1f)
                onClearChange(false)
                onPerformanceChange(false)
            },
            modifier = Modifier.fillMaxWidth(),
            backdrop = backdrop
        )
    }
}

@Composable
private fun LabSliderRow(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    backdrop: com.example.ui.components.ZixBackdropState
) {
    val c = LocalZixColors.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            color = c.ink,
            fontSize = 15.sp,
            lineHeight = 19.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "${(value * 100).toInt()}%",
            color = c.mut,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
    ZixGlassSlider(
        value = value,
        onValueChange = onValueChange,
        valueRange = 0f..1.5f,
        backdrop = backdrop
    )
}

@Composable
private fun LabInfoRow(label: String, value: String) {
    val c = LocalZixColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = c.mut,
            fontSize = 14.sp,
            lineHeight = 18.sp,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            color = c.ink,
            fontSize = 14.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.End
        )
    }
}

/** Titled glass card used for every lab section. */
@Composable
private fun LabSection(
    title: String,
    backdrop: com.example.ui.components.ZixBackdropState,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = LocalZixColors.current
    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        translucent = true,
        backdrop = backdrop
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp)
        ) {
            Text(
                text = title,
                color = c.ink,
                fontSize = 17.sp,
                lineHeight = 21.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

/** Every design-system component, live, over the backdrop. */
@Composable
private fun GlassLabGallery(
    backdrop: com.example.ui.components.ZixBackdropState,
    activeTab: ZixTab,
    unreadCount: Int,
    onSelectTab: (ZixTab) -> Unit
) {
    val c = LocalZixColors.current
    var demoSwitch by remember { mutableStateOf(true) }
    var demoSlider by remember { mutableStateOf(0.45f) }
    var demoChip by remember { mutableStateOf(1) }
    var demoSegment by remember { mutableStateOf(0) }
    var demoTab by remember(activeTab) { mutableStateOf(activeTab) }
    var menuExpanded by remember { mutableStateOf(false) }
    var sheetShown by remember { mutableStateOf(false) }
    var dialogShown by remember { mutableStateOf(false) }
    var pin by remember { mutableStateOf("") }
    var lastAction by remember { mutableStateOf("לחץ על רכיב כדי לנסות") }

    LabSection(title = "כפתורים", backdrop = backdrop) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ZixGlassButton(
                text = "רגיל",
                onClick = { lastAction = "כפתור רגיל" },
                backdrop = backdrop
            )
            ZixGlassButton(
                text = "מודגש",
                onClick = { lastAction = "כפתור מודגש" },
                style = ZixGlassButtonStyle.Accent,
                icon = Icons.Rounded.Star,
                backdrop = backdrop
            )
            ZixGlassButton(
                text = "מחיקה",
                onClick = { lastAction = "כפתור מחיקה" },
                style = ZixGlassButtonStyle.Destructive,
                backdrop = backdrop
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ZixGlassButton(
                text = "כבוי",
                onClick = {},
                enabled = false,
                backdrop = backdrop
            )
            ZixGlassButton(
                text = "שקוף",
                onClick = { lastAction = "כפתור Clear" },
                style = ZixGlassButtonStyle.Clear,
                backdrop = backdrop
            )
            ZixGlassIconButton(
                icon = Icons.Rounded.Favorite,
                contentDescription = "אהבתי",
                onClick = { lastAction = "כפתור אייקון" },
                selected = true,
                backdrop = backdrop
            )
            ZixGlassIconButton(
                icon = Icons.Rounded.Notifications,
                contentDescription = "התראות",
                onClick = { lastAction = "התראות" },
                badgeCount = 3,
                backdrop = backdrop
            )
            ZixGlassIconButton(
                icon = Icons.Rounded.Search,
                contentDescription = "חיפוש",
                onClick = { lastAction = "חיפוש" },
                backdrop = backdrop
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = lastAction,
            color = c.mut,
            fontSize = 13.sp
        )
    }

    LabSection(title = "קפסולה, צ׳יפים וסגמנט", backdrop = backdrop) {
        ZixGlassCapsule(backdrop = backdrop) {
            ZixGlassIconButton(
                icon = Icons.Rounded.Edit,
                contentDescription = "עריכה",
                onClick = { lastAction = "עריכה מהקפסולה" },
                backdrop = backdrop
            )
            ZixGlassIconButton(
                icon = Icons.Rounded.Share,
                contentDescription = "שיתוף",
                onClick = { lastAction = "שיתוף מהקפסולה" },
                backdrop = backdrop
            )
            ZixGlassIconButton(
                icon = Icons.Rounded.Delete,
                contentDescription = "מחיקה",
                onClick = { lastAction = "מחיקה מהקפסולה" },
                backdrop = backdrop
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("הכול", "לא נקראו", "קבוצות", "ערוצים").forEachIndexed { index, label ->
                ZixGlassChip(
                    text = label,
                    selected = demoChip == index,
                    onClick = { demoChip = index },
                    backdrop = backdrop
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        ZixGlassSegmented(
            options = listOf("יום", "שבוע", "חודש"),
            selectedIndex = demoSegment,
            onSelect = { demoSegment = it },
            backdrop = backdrop
        )
    }

    LabSection(title = "מתג וסליידר", backdrop = backdrop) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "מתג זכוכית",
                color = c.ink,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            ZixGlassSwitch(
                checked = demoSwitch,
                onCheckedChange = { demoSwitch = it }
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "סליידר עדשה",
                color = c.ink,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "${(demoSlider * 100).toInt()}%",
                color = c.mut,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        ZixGlassSlider(
            value = demoSlider,
            onValueChange = { demoSlider = it },
            backdrop = backdrop
        )
    }

    LabSection(title = "תפריט, גיליון ודיאלוג", backdrop = backdrop) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // The menu morphs out of this button; hide it while open.
            Box {
                if (!menuExpanded) {
                    ZixGlassIconButton(
                        icon = Icons.Rounded.MoreVert,
                        contentDescription = "תפריט",
                        onClick = { menuExpanded = true },
                        backdrop = backdrop
                    )
                } else {
                    Spacer(Modifier.size(44.dp))
                }
                Box(modifier = Modifier.align(Alignment.TopEnd)) {
                    ZixGlassMenu(
                        expanded = menuExpanded,
                        onDismiss = { menuExpanded = false },
                        anchor = ZixMorphAnchor.TopEnd
                    ) {
                        ZixGlassMenuItem(
                            text = "עריכה",
                            icon = Icons.Rounded.Edit,
                            onClick = {
                                menuExpanded = false
                                lastAction = "נבחרה עריכה מהתפריט"
                            }
                        )
                        ZixGlassMenuItem(
                            text = "שיתוף",
                            icon = Icons.Rounded.Share,
                            onClick = {
                                menuExpanded = false
                                lastAction = "נבחר שיתוף מהתפריט"
                            }
                        )
                        ZixGlassMenuDivider()
                        ZixGlassMenuItem(
                            text = "מחיקה",
                            icon = Icons.Rounded.Delete,
                            tint = Color(0xFFDC4D5C),
                            onClick = {
                                menuExpanded = false
                                lastAction = "נבחרה מחיקה מהתפריט"
                            }
                        )
                    }
                }
            }
            ZixGlassButton(
                text = "פתח גיליון",
                onClick = { sheetShown = true },
                backdrop = backdrop
            )
            ZixGlassButton(
                text = "פתח דיאלוג",
                onClick = { dialogShown = true },
                backdrop = backdrop
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = lastAction,
            color = c.mut,
            fontSize = 13.sp
        )
    }

    LabSection(title = "בר וטאבים", backdrop = backdrop) {
        ZixGlassBar(backdrop = backdrop) {
            ZixGlassIconButton(
                icon = Icons.Rounded.ArrowBack,
                contentDescription = "חזרה",
                onClick = { lastAction = "חזרה מהבר" },
                backdrop = backdrop
            )
            Text(
                text = "כותרת בר",
                color = c.ink,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
            ZixGlassIconButton(
                icon = Icons.Rounded.Settings,
                contentDescription = "הגדרות",
                onClick = { lastAction = "הגדרות מהבר" },
                backdrop = backdrop
            )
        }
        Spacer(Modifier.height(14.dp))
        // The real tab bar, draggable lens and all. Selecting a tab
        // here only moves the demo pill; it does not navigate.
        ZixGlassTabBar(
            activeTab = demoTab,
            unreadCount = unreadCount,
            onSelectTab = { tab ->
                demoTab = tab
                onSelectTab(tab)
            }
        )
    }

    LabSection(title = "כפתור צף (FAB)", backdrop = backdrop) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
        ) {
            Text(
                text = "הכפתור הצף מרחף מעל התוכן",
                color = c.mut,
                fontSize = 14.sp,
                modifier = Modifier.align(Alignment.TopStart)
            )
            ZixGlassFab(
                icon = Icons.Rounded.Add,
                contentDescription = "הודעה חדשה",
                label = "הודעה חדשה",
                onClick = { lastAction = "FAB מורחב" },
                backdrop = backdrop,
                modifier = Modifier.align(Alignment.BottomEnd)
            )
            ZixGlassFab(
                icon = Icons.Rounded.Edit,
                contentDescription = "כתיבה",
                onClick = { lastAction = "FAB עגול" },
                style = ZixGlassButtonStyle.Regular,
                backdrop = backdrop,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset(y = (-4).dp)
            )
        }
    }

    LabSection(title = "מקשי PIN", backdrop = backdrop) {
        Text(
            text = if (pin.isEmpty()) "הזן קוד לדוגמה" else "●".repeat(pin.length),
            color = c.ink,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(14.dp))
        val keyRows = listOf(
            listOf("1" to "", "2" to "ABC", "3" to "DEF"),
            listOf("4" to "GHI", "5" to "JKL", "6" to "MNO"),
            listOf("7" to "PQRS", "8" to "TUV", "9" to "WXYZ")
        )
        keyRows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                row.forEach { (digit, letters) ->
                    ZixGlassKey(
                        label = digit,
                        subLabel = letters,
                        size = 64.dp,
                        onClick = { if (pin.length < 6) pin += digit },
                        backdrop = backdrop
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Spacer(Modifier.size(64.dp))
            ZixGlassKey(
                label = "0",
                size = 64.dp,
                onClick = { if (pin.length < 6) pin += "0" },
                backdrop = backdrop
            )
            ZixGlassKey(
                label = "מחיקת ספרה",
                icon = Icons.Rounded.Backspace,
                size = 64.dp,
                onClick = { pin = pin.dropLast(1) },
                backdrop = backdrop
            )
        }
    }

    if (sheetShown) {
        ZixGlassSheet(onDismiss = { sheetShown = false }) {
            Text(
                text = "גיליון זכוכית",
                color = c.ink,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "גרור את הידית למטה, לחץ על הרקע או על הכפתור כדי לסגור.",
                color = c.mut,
                fontSize = 15.sp,
                lineHeight = 20.sp
            )
            Spacer(Modifier.height(18.dp))
            ZixGlassButton(
                text = "סגור",
                onClick = { sheetShown = false },
                modifier = Modifier.fillMaxWidth(),
                style = ZixGlassButtonStyle.Accent,
                useBackdrop = false
            )
        }
    }

    if (dialogShown) {
        ZixGlassDialog(
            title = "דיאלוג זכוכית",
            text = "הדיאלוג מתנפח מהמרכז ומתכווץ חזרה בסגירה.",
            confirmText = "אישור",
            dismissText = "ביטול",
            onConfirm = { lastAction = "אושר בדיאלוג" },
            onDismiss = { dialogShown = false }
        )
    }
}

/** One coverage-audit row: Material3 controls found in the audit and converted. */
private data class GlassCoverageRow(val screen: String, val found: Int, val converted: Int, val notConverted: Int)

// Static audit counts from GLASS_COVERAGE.md (2026-12-19): every
// Material3 control call site outside ui/components. All 253 were
// converted to the ZixGlass design system; complex AlertDialog
// shells (fields/lists inside) remain Material surfaces with glass
// buttons inside, and are not counted as controls here.
private val glassCoverageRows = listOf(
    GlassCoverageRow("Login", 18, 18, 0),
    GlassCoverageRow("Chats", 12, 12, 0),
    GlassCoverageRow("ChatDetail+msg+composer", 35, 35, 0),
    GlassCoverageRow("ChatInfo", 9, 9, 0),
    GlassCoverageRow("Contacts", 1, 1, 0),
    GlassCoverageRow("Profile", 5, 5, 0),
    GlassCoverageRow("Settings+detail+design", 56, 56, 0),
    GlassCoverageRow("Admin", 79, 79, 0),
    GlassCoverageRow("About", 9, 9, 0),
    GlassCoverageRow("MediaViewer", 6, 6, 0),
    GlassCoverageRow("AppLock", 1, 1, 0),
    GlassCoverageRow("Forum", 4, 4, 0),
    GlassCoverageRow("Main+overlays", 18, 18, 0)
)

/** Coverage page: how many tappable surfaces each screen still owes. */
@Composable
private fun GlassCoverageTable(
    backdrop: com.example.ui.components.ZixBackdropState
) {
    val c = LocalZixColors.current
    LabSection(title = "כיסוי זכוכית לפי מסך", backdrop = backdrop) {
        Text(
            text = "פקדי Material3 שנמצאו בסריקת הקוד מחוץ למערכת הזכוכית. " +
                "כולם הומרו; מעטפות דיאלוג מורכבות נשארו עם כפתורי זכוכית בפנים.",
            color = c.mut,
            fontSize = 13.sp,
            lineHeight = 18.sp
        )
        Spacer(Modifier.height(14.dp))

        CoverageTableRow(
            screen = "מסך",
            found = "נמצאו",
            converted = "הומרו",
            cheap = "זול",
            notConverted = "לא הומרו",
            header = true
        )
        glassCoverageRows.forEachIndexed { index, row ->
            CoverageTableRow(
                screen = row.screen,
                found = row.found.toString(),
                converted = row.converted.toString(),
                cheap = "—",
                notConverted = row.notConverted.toString(),
                zebra = index % 2 == 1
            )
        }
        CoverageTableRow(
            screen = "סה״כ",
            found = glassCoverageRows.sumOf { it.found }.toString(),
            converted = glassCoverageRows.sumOf { it.converted }.toString(),
            cheap = "—",
            notConverted = glassCoverageRows.sumOf { it.notConverted }.toString(),
            header = true
        )
    }
}

@Composable
private fun CoverageTableRow(
    screen: String,
    found: String,
    converted: String,
    cheap: String,
    notConverted: String,
    header: Boolean = false,
    zebra: Boolean = false
) {
    val c = LocalZixColors.current
    val textColor = if (header) c.ink else c.mut
    val weight = if (header) FontWeight.Bold else FontWeight.Medium
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(
                when {
                    header -> c.ac.copy(alpha = 0.16f)
                    zebra -> c.ink.copy(alpha = 0.05f)
                    else -> Color.Transparent
                }
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = screen,
            color = if (header) c.ink else c.ink,
            fontSize = 13.sp,
            fontWeight = weight,
            maxLines = 1,
            modifier = Modifier.weight(2.2f)
        )
        listOf(found, converted, cheap, notConverted).forEach { cell ->
            Text(
                text = cell,
                color = textColor,
                fontSize = 13.sp,
                fontWeight = weight,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
