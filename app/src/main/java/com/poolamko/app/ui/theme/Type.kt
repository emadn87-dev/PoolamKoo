package com.poolamko.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.poolamko.app.R

val Vazirmatn = FontFamily(
    Font(R.font.vazirmatn_regular, FontWeight.Normal),
    Font(R.font.vazirmatn_medium, FontWeight.Medium),
    Font(R.font.vazirmatn_bold, FontWeight.Bold),
)

private fun style(
    size: Int,
    weight: FontWeight,
    line: Int,
    spacing: Float = 0f,
) = TextStyle(
    fontFamily = Vazirmatn,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = spacing.sp,
)

val PoolamTypography = Typography(
    displayLarge = style(57, FontWeight.Bold, 64),
    displayMedium = style(45, FontWeight.Bold, 52),
    displaySmall = style(36, FontWeight.Bold, 44),
    headlineLarge = style(32, FontWeight.Bold, 40),
    headlineMedium = style(28, FontWeight.Bold, 36),
    headlineSmall = style(24, FontWeight.Bold, 32),
    titleLarge = style(22, FontWeight.Medium, 28),
    titleMedium = style(16, FontWeight.Medium, 24, 0.15f),
    titleSmall = style(14, FontWeight.Medium, 20, 0.1f),
    bodyLarge = style(16, FontWeight.Normal, 24, 0.5f),
    bodyMedium = style(14, FontWeight.Normal, 20, 0.25f),
    bodySmall = style(12, FontWeight.Normal, 16, 0.4f),
    labelLarge = style(14, FontWeight.Medium, 20, 0.1f),
    labelMedium = style(12, FontWeight.Medium, 16, 0.5f),
    labelSmall = style(11, FontWeight.Medium, 16, 0.5f),
)