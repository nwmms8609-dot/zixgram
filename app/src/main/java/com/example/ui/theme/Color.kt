package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val ZixAccentBlue = Color(0xFF3B8DE0)
val ZixAccentBlueDeep = Color(0xFF2F7FD6)
val ZixAccentBlueBright = Color(0xFF5BB0F0)

val ZixBgLight = Color(0xFFE8ECF1)
val ZixCardLight = Color(0xFFFFFFFF)
val ZixInkLight = Color(0xFF141A22)
val ZixMutLight = Color(0xFF6A7584)
val ZixGlassLight = Color(0x85FFFFFF)
val ZixGlassBorderLight = Color(0xCCFFFFFF)
val ZixShadowLight = Color(0x29142846)
val ZixSnowLight = Color(0x593B8DE0)
val ZixLineLight = Color(0x12142846)

val ZixBgDark = Color(0xFF0C1118)
val ZixCardDark = Color(0xFF161D28)
val ZixInkDark = Color(0xFFEEF2F7)
val ZixMutDark = Color(0xFF8B97A8)
val ZixGlassDark = Color(0x80222E40)
val ZixGlassBorderDark = Color(0x29FFFFFF)
val ZixShadowDark = Color(0x8C000000)
val ZixSnowDark = Color(0x73FFFFFF)
val ZixLineDark = Color(0x12FFFFFF)

val ZixDangerRed = Color(0xFFDC4D5C)
val ZixSuccessGreen = Color(0xFF3DAE5A)
val ZixAmber = Color(0xFFE09A2C)
val ZixPurple = Color(0xFF8A62D6)
val ZixTeal = Color(0xFF2AA8A0)
val ZixIndigo = Color(0xFF4B62D6)

val ZixAvatarPalette = listOf(
    Color(0xFFE0734A),
    Color(0xFF3B8DE0),
    Color(0xFF8A62D6),
    Color(0xFF2AA37A),
    Color(0xFFD65A8A),
    Color(0xFFD89A20),
    Color(0xFF5A6AD6)
)

@Immutable
data class ZixColors(
    val bg: Color,
    val card: Color,
    val ink: Color,
    val mut: Color,
    val ac: Color,
    val acs: Color,
    val gl: Color,
    val gb: Color,
    val sh: Color,
    val snow: Color,
    val line: Color,
    val isDark: Boolean
)

val ZixDarkGlassBubble = Color(0xE01A2538)
val ZixDarkGlassBubbleBorder = Color(0x28FFFFFF)

@Immutable
data class ChatThemePreset(
    val id: Int,
    val label: String,
    val accent: Color,
    val gradientStart: Color,
    val gradientEnd: Color
)

val ZixChatThemePresets = listOf(
    ChatThemePreset(0, "כחול Zix", ZixAccentBlue, ZixAccentBlueDeep, ZixAccentBlueBright),
    ChatThemePreset(1, "אמרלד", Color(0xFF1E9B7D), Color(0xFF148F77), Color(0xFF38C9A7)),
    ChatThemePreset(2, "סגול ניאון", Color(0xFF7B5BF2), Color(0xFF6D4AFF), Color(0xFF9E82FF)),
    ChatThemePreset(3, "ורד שקיעה", Color(0xFFE05776), Color(0xFFD84B6E), Color(0xFFF5836B)),
    ChatThemePreset(4, "ענבר", Color(0xFFD97D28), Color(0xFFC96A1B), Color(0xFFF2A44D)),
    ChatThemePreset(5, "טורקיז", Color(0xFF1D95B0), Color(0xFF0C7C98), Color(0xFF4CC2DB))
)

fun chatThemePresetFor(id: Int?): ChatThemePreset =
    ZixChatThemePresets.firstOrNull { it.id == id } ?: ZixChatThemePresets.first()

@Immutable
data class ChatWallpaperPreset(
    val id: Int,
    val label: String,
    val darkColors: List<Color>,
    val lightColors: List<Color>
)

val ZixChatWallpaperPresets = listOf(
    ChatWallpaperPreset(0, "ברירת מחדל", listOf(ZixBgDark, Color(0xFF101826)), listOf(ZixBgLight, Color(0xFFDFE6F0))),
    ChatWallpaperPreset(1, "לילה עמוק", listOf(Color(0xFF0A1424), Color(0xFF152942)), listOf(Color(0xFF152942), Color(0xFF233F63))),
    ChatWallpaperPreset(2, "אמרלד", listOf(Color(0xFF0B2220), Color(0xFF123B35)), listOf(Color(0xFF143C36), Color(0xFF1E564E))),
    ChatWallpaperPreset(3, "שקיעה חמה", listOf(Color(0xFF2B1626), Color(0xFF422229)), listOf(Color(0xFF4B243A), Color(0xFF6A313D))),
    ChatWallpaperPreset(4, "אבן בהיר", listOf(Color(0xFF2A323E), Color(0xFF3A4454)), listOf(Color(0xFFE9EFF6), Color(0xFFDCE6F2))),
    ChatWallpaperPreset(5, "אורורה", listOf(Color(0xFF14112B), Color(0xFF232B52)), listOf(Color(0xFF232B52), Color(0xFF39467A)))
)

fun lightZixColors(accent: Color = ZixAccentBlue): ZixColors = ZixColors(
    bg = ZixBgLight,
    card = ZixCardLight,
    ink = ZixInkLight,
    mut = ZixMutLight,
    ac = accent,
    acs = accent.copy(alpha = 0.15f),
    gl = ZixGlassLight,
    gb = ZixGlassBorderLight,
    sh = ZixShadowLight,
    snow = ZixSnowLight,
    line = ZixLineLight,
    isDark = false
)

fun darkZixColors(accent: Color = ZixAccentBlue): ZixColors = ZixColors(
    bg = ZixBgDark,
    card = ZixCardDark,
    ink = ZixInkDark,
    mut = ZixMutDark,
    ac = accent,
    acs = accent.copy(alpha = 0.15f),
    gl = ZixGlassDark,
    gb = ZixGlassBorderDark,
    sh = ZixShadowDark,
    snow = ZixSnowDark,
    line = ZixLineDark,
    isDark = true
)

val LocalZixColors = staticCompositionLocalOf { lightZixColors() }
