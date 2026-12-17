package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val ZixAccentBlue = Color(0xFF2AABEE)
val ZixAccentBlueDeep = Color(0xFF229ED9)
val ZixAccentBlueBright = Color(0xFF2AABEE)

val ZixBgLight = Color(0xFFFFFFFF)
val ZixCardLight = Color(0xFFFFFFFF)
val ZixInkLight = Color(0xFF000000)
val ZixMutLight = Color(0xFF707579)
val ZixGlassLight = Color(0xFFFFFFFF)
val ZixGlassBorderLight = Color(0xFFE6E8EB)
val ZixShadowLight = Color(0x14000000)
val ZixSnowLight = Color(0x142AABEE)
val ZixLineLight = Color(0xFFE6E8EB)

val ZixBgDark = Color(0xFF0E1621)
val ZixCardDark = Color(0xFF17212B)
val ZixInkDark = Color(0xFFF5F5F5)
val ZixMutDark = Color(0xFF7F91A4)
val ZixGlassDark = Color(0xFF17212B)
val ZixGlassBorderDark = Color(0xFF242F3D)
val ZixShadowDark = Color(0x8C000000)
val ZixSnowDark = Color(0x1AFFFFFF)
val ZixLineDark = Color(0xFF242F3D)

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

val ZixDarkGlassBubble = Color(0xFF182533)
val ZixDarkGlassBubbleBorder = Color(0xFF242F3D)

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
    ChatThemePreset(1, "אמרלד", Color(0xFF0E9F6E), Color(0xFF0E9F6E), Color(0xFF0E9F6E)),
    ChatThemePreset(2, "סגול", Color(0xFF8774E1), Color(0xFF8774E1), Color(0xFF8774E1)),
    ChatThemePreset(3, "ורד", Color(0xFFD9577B), Color(0xFFD9577B), Color(0xFFD9577B)),
    ChatThemePreset(4, "ענבר", Color(0xFFE08A2E), Color(0xFFE08A2E), Color(0xFFE08A2E)),
    ChatThemePreset(5, "טורקיז", Color(0xFF1C9DB4), Color(0xFF1C9DB4), Color(0xFF1C9DB4))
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
    ChatWallpaperPreset(0, "ברירת מחדל", listOf(Color(0xFF0E1621), Color(0xFF0E1621)), listOf(Color(0xFFDCE6F0), Color(0xFFDCE6F0))),
    ChatWallpaperPreset(1, "לילה עמוק", listOf(Color(0xFF0B141D), Color(0xFF0B141D)), listOf(Color(0xFF1B2A3A), Color(0xFF1B2A3A))),
    ChatWallpaperPreset(2, "אמרלד", listOf(Color(0xFF0E1F1C), Color(0xFF0E1F1C)), listOf(Color(0xFFDCEDE6), Color(0xFFDCEDE6))),
    ChatWallpaperPreset(3, "חם", listOf(Color(0xFF21161B), Color(0xFF21161B)), listOf(Color(0xFFF0E2DC), Color(0xFFF0E2DC))),
    ChatWallpaperPreset(4, "אבן בהיר", listOf(Color(0xFF242F3D), Color(0xFF242F3D)), listOf(Color(0xFFE9EFF6), Color(0xFFE9EFF6))),
    ChatWallpaperPreset(5, "סגול כהה", listOf(Color(0xFF17141F), Color(0xFF17141F)), listOf(Color(0xFFE6E1F2), Color(0xFFE6E1F2)))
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
