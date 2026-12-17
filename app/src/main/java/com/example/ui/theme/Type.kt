package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val HeeboFontFamily = FontFamily(
    Font(R.font.heebo, FontWeight.Normal),
    Font(R.font.heebo, FontWeight.Medium),
    Font(R.font.heebo, FontWeight.Bold)
)

fun buildZixTypography(scaleFactor: Float = 1f): Typography = Typography(
    headlineLarge = TextStyle(
        fontFamily = HeeboFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = (26f * scaleFactor).sp,
        lineHeight = (32f * scaleFactor).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = HeeboFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = (22f * scaleFactor).sp,
        lineHeight = (28f * scaleFactor).sp
    ),
    titleLarge = TextStyle(
        fontFamily = HeeboFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = (20f * scaleFactor).sp,
        lineHeight = (26f * scaleFactor).sp
    ),
    titleMedium = TextStyle(
        fontFamily = HeeboFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = (16f * scaleFactor).sp,
        lineHeight = (22f * scaleFactor).sp
    ),
    bodyLarge = TextStyle(
        fontFamily = HeeboFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = (16f * scaleFactor).sp,
        lineHeight = (22f * scaleFactor).sp
    ),
    bodyMedium = TextStyle(
        fontFamily = HeeboFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = (14f * scaleFactor).sp,
        lineHeight = (20f * scaleFactor).sp
    ),
    labelMedium = TextStyle(
        fontFamily = HeeboFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = (13f * scaleFactor).sp,
        lineHeight = (18f * scaleFactor).sp
    ),
    labelSmall = TextStyle(
        fontFamily = HeeboFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = (12f * scaleFactor).sp,
        lineHeight = (16f * scaleFactor).sp
    )
)
