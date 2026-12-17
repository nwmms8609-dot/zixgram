package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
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
    themeMode: ThemeMode = ThemeMode.SYSTEM,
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
            surface = zixColors.card,
            onSurface = zixColors.ink,
            surfaceVariant = zixColors.gl,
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
            surface = zixColors.card,
            onSurface = zixColors.ink,
            surfaceVariant = zixColors.gl,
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
            content = content
        )
    }
}
