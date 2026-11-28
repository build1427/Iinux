package com.tawfiq.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.tawfiq.settings.ThemePreference

object TawfiqColors {
    val CharcoalBg = Color(0xFF0B0F14)
    val SurfaceDark = Color(0xFF121820)
    val SurfaceElevated = Color(0xFF19222E)
    val BorderHairline = Color(0xFF243040)

    val CyanAccent = Color(0xFF06B6D4)
    val CyanMuted = Color(0xFF0E7490)
    val BlueAccent = Color(0xFF3B82F6)
    val BlueDeep = Color(0xFF1D4ED8)

    val TextPrimary = Color(0xFFF1F5F9)
    val TextSecondary = Color(0xFF94A3B8)
    val TextMuted = Color(0xFF64748B)

    val StatusSupported = Color(0xFF10B981)
    val StatusWarning = Color(0xFFF59E0B)
    val StatusError = Color(0xFFEF4444)
    val StatusExperimental = Color(0xFF38BDF8)
}

private val TawfiqDarkColorScheme = darkColorScheme(
    primary = TawfiqColors.CyanAccent,
    onPrimary = TawfiqColors.CharcoalBg,
    primaryContainer = TawfiqColors.CyanMuted,
    onPrimaryContainer = TawfiqColors.TextPrimary,
    secondary = TawfiqColors.BlueAccent,
    onSecondary = Color.White,
    secondaryContainer = TawfiqColors.SurfaceElevated,
    onSecondaryContainer = TawfiqColors.TextPrimary,
    background = TawfiqColors.CharcoalBg,
    onBackground = TawfiqColors.TextPrimary,
    surface = TawfiqColors.SurfaceDark,
    onSurface = TawfiqColors.TextPrimary,
    surfaceVariant = TawfiqColors.SurfaceElevated,
    onSurfaceVariant = TawfiqColors.TextSecondary,
    outline = TawfiqColors.BorderHairline,
    error = TawfiqColors.StatusError,
    onError = Color.White
)

private val TawfiqLightColorScheme = lightColorScheme(
    primary = TawfiqColors.BlueDeep,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0F2FE),
    onPrimaryContainer = Color(0xFF0C4A6E),
    secondary = TawfiqColors.CyanMuted,
    onSecondary = Color.White,
    background = Color(0xFFF8FAFC),
    onBackground = Color(0xFF0F172A),
    surface = Color.White,
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFCBD5E1),
    error = Color(0xFFDC2626),
    onError = Color.White
)

private val TawfiqHighContrastDarkColorScheme = darkColorScheme(
    primary = Color(0xFF22D3EE),
    onPrimary = Color.Black,
    primaryContainer = Color(0xFF0E7490),
    onPrimaryContainer = Color.White,
    secondary = Color(0xFF60A5FA),
    onSecondary = Color.Black,
    secondaryContainer = Color(0xFF1E293B),
    onSecondaryContainer = Color.White,
    background = Color.Black,
    onBackground = Color.White,
    surface = Color(0xFF0B0F14),
    onSurface = Color.White,
    surfaceVariant = Color(0xFF161E29),
    onSurfaceVariant = Color(0xFFE2E8F0),
    outline = Color(0xFF475569),
    error = Color(0xFFF87171),
    onError = Color.Black
)

val TawfiqTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.3).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    )
)

@Composable
fun TawfiqTheme(
    themePreference: ThemePreference = ThemePreference.DARK_CYBER,
    content: @Composable () -> Unit
) {
    val colorScheme = when (themePreference) {
        ThemePreference.DARK_CYBER -> TawfiqDarkColorScheme
        ThemePreference.HIGH_CONTRAST_DARK -> TawfiqHighContrastDarkColorScheme
        ThemePreference.LIGHT_ENGINEERING -> TawfiqLightColorScheme
    }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = TawfiqTypography,
        content = content
    )
}
