package com.poolamko.app.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.view.WindowCompat
import com.poolamko.app.domain.model.ThemeMode

data class PoolamColors(
    val income: Color,
    val expense: Color,
    val warning: Color,
    val info: Color,
    val balance: Color,
    val chart: List<Color>,
    val successContainer: Color,
    val dangerContainer: Color,
)

val LightPoolamColors = PoolamColors(
    income = IncomeGreen,
    expense = ExpenseRed,
    warning = WarningAmber,
    info = InfoBlue,
    balance = Emerald40,
    chart = ChartHuesLight,
    successContainer = Color(0xFFD7F5E6),
    dangerContainer = Color(0xFFFBE2E4),
)

val DarkPoolamColors = PoolamColors(
    income = IncomeGreenDark,
    expense = ExpenseRedDark,
    warning = WarningAmberDark,
    info = InfoBlueDark,
    balance = Emerald80,
    chart = ChartHuesDark,
    successContainer = Color(0xFF10382A),
    dangerContainer = Color(0xFF3D2124),
)

val LocalPoolamColors = staticCompositionLocalOf { LightPoolamColors }

private val LightColors = lightColorScheme(
    primary = Emerald40,
    onPrimary = Color.White,
    primaryContainer = Emerald90,
    onPrimaryContainer = Emerald10,
    secondary = Teal40,
    onSecondary = Color.White,
    secondaryContainer = Teal90,
    onSecondaryContainer = Teal10,
    tertiary = Gold40,
    onTertiary = Color.White,
    tertiaryContainer = Gold90,
    onTertiaryContainer = Gold10,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = Color(0xFF414942),
    outline = LightOutline,
    error = ExpenseRed,
    onError = Color.White,
    errorContainer = Color(0xFFFBE2E4),
    onErrorContainer = Color(0xFF410008),
)

private val DarkColors = darkColorScheme(
    primary = Emerald80,
    onPrimary = Emerald20,
    primaryContainer = Emerald30,
    onPrimaryContainer = Emerald90,
    secondary = Teal80,
    onSecondary = Teal20,
    secondaryContainer = Color(0xFF00504E),
    onSecondaryContainer = Teal90,
    tertiary = Gold80,
    onTertiary = Gold20,
    tertiaryContainer = Color(0xFF5C4700),
    onTertiaryContainer = Gold90,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = Color(0xFFC1C9C0),
    outline = DarkOutline,
    error = ExpenseRedDark,
    onError = Color(0xFF690014),
    errorContainer = Color(0xFF930020),
    onErrorContainer = Color(0xFFFFDADC),
)

@Composable
fun PoolamTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val dark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        dark -> DarkColors
        else -> LightColors
    }
    val poolamColors = if (dark) DarkPoolamColors else LightPoolamColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !dark
            WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !dark
        }
    }

    CompositionLocalProvider(
        LocalPoolamColors provides poolamColors,
        LocalLayoutDirection provides LayoutDirection.Rtl,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = PoolamTypography,
            shapes = PoolamShapes,
            content = content,
        )
    }
}