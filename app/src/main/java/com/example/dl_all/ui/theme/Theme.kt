package com.example.dl_all.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.dl_all.domain.model.ThemeMode

@Immutable
data class DlAllExtendedColors(
    val isDark: Boolean,
    val bgBase: Color,
    val bgElevated: Color,
    val glassSurface: Color,
    val glassSurfaceStrong: Color,
    val glassBorder: Color,
    val textPrimary: Color,
    val textMuted: Color,
    val accent: Color,
    val accentSecondary: Color,
    val accentTertiary: Color,
    val wave1: Color,
    val wave2: Color,
    val wave3: Color,
    val headerGlowStart: Color,
    val headerGlowEnd: Color,
    val success: Color,
    val error: Color,
    val terminalBg: Color,
    val navPillBg: Color
)

private val DarkExtended = DlAllExtendedColors(
    isDark = true,
    bgBase = DarkBgBase,
    bgElevated = DarkBgElevated,
    glassSurface = DarkSurfaceGlass,
    glassSurfaceStrong = DarkSurfaceGlassStrong,
    glassBorder = DarkSurfaceBorder,
    textPrimary = DarkOnBg,
    textMuted = DarkOnSurfaceMuted,
    accent = DarkPrimary,
    accentSecondary = DarkSecondary,
    accentTertiary = DarkTertiary,
    wave1 = DarkWave1,
    wave2 = DarkWave2,
    wave3 = DarkWave3,
    headerGlowStart = DarkHeaderGlowStart,
    headerGlowEnd = DarkHeaderGlowEnd,
    success = StatusSuccess,
    error = StatusError,
    terminalBg = TerminalBgDark,
    navPillBg = Color(0xCC1E3A8A)
)

private val LightExtended = DlAllExtendedColors(
    isDark = false,
    bgBase = LightBgBase,
    bgElevated = LightBgElevated,
    glassSurface = LightSurfaceGlass,
    glassSurfaceStrong = LightSurfaceGlassStrong,
    glassBorder = LightSurfaceBorder,
    textPrimary = LightOnBg,
    textMuted = LightOnSurfaceMuted,
    accent = LightPrimary,
    accentSecondary = LightSecondary,
    accentTertiary = LightTertiary,
    wave1 = LightWave1,
    wave2 = LightWave2,
    wave3 = LightWave3,
    headerGlowStart = LightHeaderGlowStart,
    headerGlowEnd = LightHeaderGlowEnd,
    success = StatusSuccessDark,
    error = StatusErrorDark,
    terminalBg = TerminalBgLight,
    navPillBg = Color(0xFFDBEAFE)
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = Color(0xFF04112B),
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnBg,
    secondary = DarkSecondary,
    onSecondary = Color(0xFF080D24),
    tertiary = DarkTertiary,
    background = DarkBgBase,
    onBackground = DarkOnBg,
    surface = DarkBgElevated,
    onSurface = DarkOnBg,
    surfaceVariant = DarkSurfaceGlass,
    onSurfaceVariant = DarkOnSurfaceMuted,
    outline = DarkSurfaceBorder,
    error = StatusError
)

private val LightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = Color.White,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnBg,
    secondary = LightSecondary,
    onSecondary = Color.White,
    tertiary = LightTertiary,
    background = LightBgBase,
    onBackground = LightOnBg,
    surface = Color.White,
    onSurface = LightOnBg,
    surfaceVariant = LightBgElevated,
    onSurfaceVariant = LightOnSurfaceMuted,
    outline = LightSurfaceBorder,
    error = StatusErrorDark
)

val LocalDlAllColors = staticCompositionLocalOf { DarkExtended }

object DlAllTheme {
    val colors: DlAllExtendedColors
        @Composable get() = LocalDlAllColors.current
}

@Composable
fun DlAllAppTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val extended = if (isDark) DarkExtended else LightExtended
    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme

    CompositionLocalProvider(LocalDlAllColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = DlAllTypography,
            content = content
        )
    }
}
