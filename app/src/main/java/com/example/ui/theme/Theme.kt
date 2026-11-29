package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.model.ThemeMode

private val DarkColorScheme = darkColorScheme(
    primary = SignalEmerald,
    onPrimary = Color(0xFF032318),
    primaryContainer = SignalEmeraldContainer,
    onPrimaryContainer = Color(0xFFA7F3D0),
    secondary = SignalCyan,
    onSecondary = Color(0xFF042029),
    secondaryContainer = SignalCyanContainer,
    onSecondaryContainer = Color(0xFFA5F3FC),
    tertiary = EarlySignalAmber,
    onTertiary = Color(0xFF2B1702),
    tertiaryContainer = EarlySignalAmberContainer,
    onTertiaryContainer = Color(0xFFFDE68A),
    background = SlateVoid,
    onBackground = SlateTextPrimary,
    surface = SlateSurface,
    onSurface = SlateTextPrimary,
    surfaceVariant = SlateSurfaceHigh,
    onSurfaceVariant = SlateTextSecondary,
    outline = SlateOutline,
    outlineVariant = Color(0xFF1E293B),
    error = SignalRoseError,
    onError = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = SignalEmeraldDark,
    onPrimary = Color.White,
    primaryContainer = LightEmeraldContainer,
    onPrimaryContainer = Color(0xFF064E3B),
    secondary = Color(0xFF0891B2),
    onSecondary = Color.White,
    secondaryContainer = LightCyanContainer,
    onSecondaryContainer = Color(0xFF164E63),
    tertiary = Color(0xFFD97706),
    onTertiary = Color.White,
    tertiaryContainer = LightAmberContainer,
    onTertiaryContainer = Color(0xFF78350F),
    background = LightCanvas,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceHigh,
    onSurfaceVariant = LightTextSecondary,
    outline = LightOutline,
    outlineVariant = Color(0xFFE2E8F0),
    error = Color(0xFFE11D48),
    onError = Color.White
)

val BlexyonShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun BlexyonTheme(
    themeMode: ThemeMode,
    isArabic: Boolean,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    MaterialTheme(
        colorScheme = if (useDark) DarkColorScheme else LightColorScheme,
        typography = blexyonTypography(isArabic),
        shapes = BlexyonShapes,
        content = content
    )
}
