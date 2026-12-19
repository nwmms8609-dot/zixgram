package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

@Composable
fun ZixTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    accentColor: Color = ZixAccentBlue,
    largeText: Boolean = false,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val zixColors = if (darkTheme) darkZixColors(accentColor) else lightZixColors(accentColor)

    val m3ColorScheme = if (darkTheme) {
        darkColorScheme(
            primary = zixColors.ac,
            onPrimary = Color.White,
            primaryContainer = zixColors.acs,
            onPrimaryContainer = zixColors.ac,
            background = zixColors.bg,
            onBackground = zixColors.ink,
            surface = zixColors.card.copy(alpha = 0.92f),
            onSurface = zixColors.ink,
            surfaceVariant = zixColors.gl,
            surfaceContainer = zixColors.card.copy(alpha = 0.90f),
            surfaceContainerHigh = zixColors.card.copy(alpha = 0.94f),
            surfaceContainerHighest = zixColors.card.copy(alpha = 0.96f),
            onSurfaceVariant = zixColors.mut,
            outline = zixColors.line,
            error = ZixDangerRed
        )
    } else {
        lightColorScheme(
            primary = zixColors.ac,
            onPrimary = Color.White,
            primaryContainer = zixColors.acs,
            onPrimaryContainer = zixColors.ac,
            background = zixColors.bg,
            onBackground = zixColors.ink,
            surface = zixColors.card.copy(alpha = 0.92f),
            onSurface = zixColors.ink,
            surfaceVariant = zixColors.gl,
            surfaceContainer = zixColors.card.copy(alpha = 0.90f),
            surfaceContainerHigh = zixColors.card.copy(alpha = 0.94f),
            surfaceContainerHighest = zixColors.card.copy(alpha = 0.96f),
            onSurfaceVariant = zixColors.mut,
            outline = zixColors.line,
            error = ZixDangerRed
        )
    }

    val typography = buildZixTypography(scaleFactor = if (largeText) 1.1f else 1.0f)

    CompositionLocalProvider(
        LocalZixColors provides zixColors,
        LocalLayoutDirection provides LayoutDirection.Rtl
    ) {
        MaterialTheme(
            colorScheme = m3ColorScheme,
            typography = typography,
            // Liquid glass: big continuous-feeling corners everywhere —
            // buttons, menus, dialogs and sheets all round like iOS.
            shapes = Shapes(
                extraSmall = RoundedCornerShape(12.dp),
                small = RoundedCornerShape(16.dp),
                medium = RoundedCornerShape(20.dp),
                large = RoundedCornerShape(28.dp),
                extraLarge = RoundedCornerShape(32.dp)
            ),
            content = content
        )
    }
}
