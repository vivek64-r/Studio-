package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.model.ThemeMode

@Immutable
data class StudioPalette(
    val isDark: Boolean,
    val background: Color,
    val surfaceMuted: Color,
    val cardBackground: Color,
    val cardBorder: Color,
    val textPrimary: Color,
    val textMuted: Color,
    val crimson: Color,
    val emerald: Color,
    val positiveGreen: Color,
    val skyBlue: Color,
    val neutralGrey: Color,
    val purpleDeep: Color,
    val purpleMid: Color,
    val purpleLight: Color,
    val purpleChart: Color,
    val teal: Color,
    val linkBlue: Color
)

private val LightStudioPalette = StudioPalette(
    isDark = false,
    background = StudioBackgroundLight,
    surfaceMuted = StudioSurfaceLight,
    cardBackground = StudioCardLight,
    cardBorder = StudioCardBorderLight,
    textPrimary = StudioTextPrimaryLight,
    textMuted = StudioTextMutedLight,
    crimson = StudioCrimson,
    emerald = StudioEmerald,
    positiveGreen = StudioPositiveGreen,
    skyBlue = StudioSkyBlue,
    neutralGrey = StudioNeutralGrey,
    purpleDeep = StudioPurpleDeep,
    purpleMid = StudioPurpleMid,
    purpleLight = StudioPurpleLight,
    purpleChart = StudioPurpleChart,
    teal = StudioTeal,
    linkBlue = StudioLinkBlue
)

private val DarkStudioPalette = StudioPalette(
    isDark = true,
    background = StudioBackgroundDark,
    surfaceMuted = StudioSurfaceDark,
    cardBackground = StudioCardDark,
    cardBorder = StudioCardBorderDark,
    textPrimary = StudioTextPrimaryDark,
    textMuted = StudioTextMutedDark,
    crimson = StudioCrimson,
    emerald = StudioEmerald,
    positiveGreen = StudioPositiveGreen,
    skyBlue = StudioSkyBlue,
    neutralGrey = StudioNeutralGrey,
    purpleDeep = StudioPurpleDeep,
    purpleMid = StudioPurpleMid,
    purpleLight = StudioPurpleLight,
    purpleChart = StudioPurpleChart,
    teal = StudioTeal,
    linkBlue = StudioLinkBlue
)

val LocalStudioColors = staticCompositionLocalOf { LightStudioPalette }

private val DarkColorScheme = darkColorScheme(
    primary = Color.White,
    onPrimary = Color.Black,
    secondary = StudioSkyBlue,
    background = StudioBackgroundDark,
    surface = StudioCardDark,
    surfaceVariant = StudioSurfaceDark,
    onBackground = StudioTextPrimaryDark,
    onSurface = StudioTextPrimaryDark,
    onSurfaceVariant = StudioTextMutedDark,
    outline = StudioCardBorderDark
)

private val LightColorScheme = lightColorScheme(
    primary = StudioTextPrimaryLight,
    onPrimary = Color.White,
    secondary = StudioSkyBlue,
    background = StudioBackgroundLight,
    surface = StudioCardLight,
    surfaceVariant = StudioSurfaceLight,
    onBackground = StudioTextPrimaryLight,
    onSurface = StudioTextPrimaryLight,
    onSurfaceVariant = StudioTextMutedLight,
    outline = StudioCardBorderLight
)

@Composable
fun CreatorStudioTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }
    val palette = if (useDark) DarkStudioPalette else LightStudioPalette
    val colorScheme = if (useDark) DarkColorScheme else LightColorScheme

    CompositionLocalProvider(LocalStudioColors provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
