package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val ZixAccentBlue = Color(0xFF2AABEE)
val ZixAccentBlueDeep = Color(0xFF229ED9)
val ZixAccentBlueBright = Color(0xFF2AABEE)

// Telegram-like flat palette (dark is the primary look, like the
// reference screenshots): blue-black background, flat #17212B cards,
// no bright glass borders, no glow, no colorful gradients.
val ZixBgLight = Color(0xFFF0F2F5)
val ZixCardLight = Color(0xFFFFFFFF)
val ZixInkLight = Color(0xFF000000)
// Darkened from #707579 (4.15:1 on the light bg) so secondary
// text clears 4.5:1 in light mode; dark mode keeps ZixMutDark.
val ZixMutLight = Color(0xFF5F6468)
val ZixGlassLight = Color(0xF2FFFFFF)
val ZixGlassBorderLight = Color(0xFFE6E8EB)
val ZixShadowLight = Color(0x14000000)
val ZixSnowLight = Color(0x0D2AABEE)
val ZixLineLight = Color(0xFFE6E8EB)

val ZixBgDark = Color(0xFF0E1621)
val ZixCardDark = Color(0xFF17212B)
val ZixInkDark = Color(0xFFFFFFFF)
val ZixMutDark = Color(0xFF7F91A4)
// Only floating bars (bottom nav, chat header) use this slightly
// translucent variant; regular surfaces are flat opaque ZixCardDark.
val ZixGlassDark = Color(0xEB1C2733)
val ZixGlassBorderDark = Color(0x14FFFFFF)
val ZixShadowDark = Color(0x33000000)
val ZixSnowDark = Color(0x14FFFFFF)
val ZixLineDark = Color(0xFF17212B)

// Flat Telegram dark accents: selected folder/nav pill and outgoing
// bubble are the same muted dark blue; buttons/badges use bright blue.
val ZixSelectedPillDark = Color(0xFF2B5278)
val ZixOutgoingBubbleDark = Color(0xFF2B5278)
val ZixIncomingBubbleDark = Color(0xFF182533)
val ZixBlueButton = Color(0xFF3390EC)
val ZixUnreadBadge = Color(0xFF4082BC)
val ZixMutedBadgeDark = Color(0xFF3E4C5C)
val ZixSelectedTextDark = Color(0xFF6AB3F3)

val ZixDangerRed = Color(0xFFDC4D5C)
val ZixSuccessGreen = Color(0xFF3DAE5A)
// Light-mode text variants: the bright versions are ~4:1 / 2.8:1
// as small text on white; these clear 4.5:1. Fills/dots keep the
// bright colours above.
val ZixDangerRedLight = Color(0xFFBB414E)
val ZixSuccessGreenLight = Color(0xFF2C7D41)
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

val ZixDarkGlassBubble = ZixIncomingBubbleDark
val ZixDarkGlassBubbleBorder = Color.Transparent

@Immutable
data class ChatThemePreset(
    val id: Int,
    val label: String,
    val accent: Color,
    val gradientStart: Color,
    val gradientEnd: Color
)

val ZixChatThemePresets = listOf(
    ChatThemePreset(0, "כחול Zix", ZixAccentBlue, ZixOutgoingBubbleDark, ZixOutgoingBubbleDark),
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

/**
 * Light-mode readable variant of an accent colour. The bright
 * accents (Telegram blue #2AABEE is 2.6:1, amber/emerald presets
 * similar) fail as small text on white and behind white text on
 * filled bubbles/buttons/chips. Darken in small steps until the
 * colour clears 4.5:1 against white; colours that already pass
 * (indigo) are returned unchanged. Dark mode never calls this.
 */
fun zixReadableOnLight(color: Color): Color {
    fun luminance(c: Color): Double {
        fun channel(v: Float): Double {
            val s = v.toDouble()
            return if (s <= 0.03928) s / 12.92
            else Math.pow((s + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * channel(c.red) +
            0.7152 * channel(c.green) +
            0.0722 * channel(c.blue)
    }
    var result = color
    repeat(16) {
        // Contrast against white: (1.0 + 0.05) / (L + 0.05).
        if (1.05 / (luminance(result) + 0.05) >= 4.5) return result
        result = Color(
            red = result.red * 0.92f,
            green = result.green * 0.92f,
            blue = result.blue * 0.92f,
            alpha = result.alpha
        )
    }
    return result
}

fun lightZixColors(accent: Color = ZixAccentBlue): ZixColors = ZixColors(
    bg = ZixBgLight,
    card = ZixCardLight,
    ink = ZixInkLight,
    mut = ZixMutLight,
    ac = zixReadableOnLight(accent),
    acs = zixReadableOnLight(accent).copy(alpha = 0.18f),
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
    acs = if (accent == ZixAccentBlue) ZixSelectedPillDark else accent.copy(alpha = 0.24f),
    gl = ZixGlassDark,
    gb = ZixGlassBorderDark,
    sh = ZixShadowDark,
    snow = ZixSnowDark,
    line = ZixLineDark,
    isDark = true
)

val LocalZixColors = staticCompositionLocalOf { lightZixColors() }
