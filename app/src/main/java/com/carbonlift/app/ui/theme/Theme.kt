package com.carbonlift.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.carbonlift.app.data.model.AppTheme

@Immutable
data class CarbonLiftColors(
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val sheetSurface: Color,
    val primaryBlue: Color,
    val primaryBlueMuted: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val divider: Color,
    val warmupAmber: Color,
    val destructiveRed: Color,
    val successGreen: Color,
    val chipBackground: Color,
    val stripeAlternate: Color,
    val navBarBackground: Color,
)

val DarkCarbonLiftColors = CarbonLiftColors(
    background = Color(0xFF000000),
    surface = Color(0xFF14161A),
    surfaceElevated = Color(0xFF1E2027),
    sheetSurface = Color(0xFF17191E),
    primaryBlue = Color(0xFF1A82FF),
    primaryBlueMuted = Color(0xFF0E2A4A),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFF8F949F),
    textTertiary = Color(0xFF5A5F69),
    divider = Color(0xFF23262F),
    warmupAmber = Color(0xFFF0B400),
    destructiveRed = Color(0xFFEF4444),
    successGreen = Color(0xFF34C759),
    chipBackground = Color(0xFF1D2027),
    stripeAlternate = Color(0xFF101216),
    navBarBackground = Color(0xFF0D0E11),
)

val LightCarbonLiftColors = CarbonLiftColors(
    background = Color(0xFFF6F7F9),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFF0F2F5),
    sheetSurface = Color(0xFFFFFFFF),
    primaryBlue = Color(0xFF1A82FF),
    primaryBlueMuted = Color(0xFFE1F0FF),
    textPrimary = Color(0xFF111317),
    textSecondary = Color(0xFF636874),
    textTertiary = Color(0xFF9AA0AC),
    divider = Color(0xFFE4E7ED),
    warmupAmber = Color(0xFFD97706),
    destructiveRed = Color(0xFFDC2626),
    successGreen = Color(0xFF16A34A),
    chipBackground = Color(0xFFEBEEF3),
    stripeAlternate = Color(0xFFF8F9FB),
    navBarBackground = Color(0xFFFFFFFF),
)

val LocalCarbonLiftColors = staticCompositionLocalOf { DarkCarbonLiftColors }

private val DarkMaterialColors = darkColorScheme(
    primary = DarkCarbonLiftColors.primaryBlue,
    onPrimary = Color.White,
    background = DarkCarbonLiftColors.background,
    onBackground = DarkCarbonLiftColors.textPrimary,
    surface = DarkCarbonLiftColors.surface,
    onSurface = DarkCarbonLiftColors.textPrimary,
    surfaceVariant = DarkCarbonLiftColors.surfaceElevated,
    onSurfaceVariant = DarkCarbonLiftColors.textSecondary,
    error = DarkCarbonLiftColors.destructiveRed
)

private val LightMaterialColors = lightColorScheme(
    primary = LightCarbonLiftColors.primaryBlue,
    onPrimary = Color.White,
    background = LightCarbonLiftColors.background,
    onBackground = LightCarbonLiftColors.textPrimary,
    surface = LightCarbonLiftColors.surface,
    onSurface = LightCarbonLiftColors.textPrimary,
    surfaceVariant = LightCarbonLiftColors.surfaceElevated,
    onSurfaceVariant = LightCarbonLiftColors.textSecondary,
    error = LightCarbonLiftColors.destructiveRed
)

@Composable
fun CarbonLiftTheme(
    appTheme: AppTheme = AppTheme.DARK,
    content: @Composable () -> Unit
) {
    val isDark = when (appTheme) {
        AppTheme.DARK -> true
        AppTheme.LIGHT -> false
        AppTheme.SYSTEM -> isSystemInDarkTheme()
    }
    val carbonLiftColors = if (isDark) DarkCarbonLiftColors else LightCarbonLiftColors
    val materialColors = if (isDark) DarkMaterialColors else LightMaterialColors

    CompositionLocalProvider(LocalCarbonLiftColors provides carbonLiftColors) {
        MaterialTheme(
            colorScheme = materialColors,
            content = content
        )
    }
}
