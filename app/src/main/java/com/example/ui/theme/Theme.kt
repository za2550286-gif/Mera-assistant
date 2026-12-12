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

private val DarkColorScheme = darkColorScheme(
    primary = NoorEmerald,
    onPrimary = NoorEmeraldDark,
    primaryContainer = NoorEmeraldContainer,
    onPrimaryContainer = NoorEmeraldOnContainer,
    secondary = NoorAmber,
    onSecondary = NoorAmberDark,
    secondaryContainer = NoorAmberContainer,
    onSecondaryContainer = NoorAmberOnContainer,
    tertiary = CodeSky,
    onTertiary = Color(0xFF00244D),
    tertiaryContainer = CodeSkyContainer,
    onTertiaryContainer = CodeSkyOnContainer,
    background = MidnightBg,
    onBackground = Color(0xFFEAF0FA),
    surface = MidnightSurface,
    onSurface = Color(0xFFEAF0FA),
    surfaceVariant = MidnightSurfaceElevated,
    onSurfaceVariant = Color(0xFFAAB8D3),
    surfaceContainerHigh = MidnightSurfaceHigh,
    outline = MidnightOutline,
    error = CoralError,
    onError = Color(0xFF3E0011),
    errorContainer = CoralErrorContainer,
    onErrorContainer = Color(0xFFFFD9DF)
)

private val LightColorScheme = lightColorScheme(
    primary = DaylightEmerald,
    onPrimary = Color.White,
    primaryContainer = DaylightEmeraldContainer,
    onPrimaryContainer = Color(0xFF022C22),
    secondary = DaylightAmber,
    onSecondary = Color.White,
    secondaryContainer = DaylightAmberContainer,
    onSecondaryContainer = Color(0xFF451A03),
    tertiary = Color(0xFF1D4ED8),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDBEAFE),
    onTertiaryContainer = Color(0xFF1E3A8A),
    background = DaylightBg,
    onBackground = Color(0xFF0F172A),
    surface = DaylightSurface,
    onSurface = Color(0xFF0F172A),
    surfaceVariant = DaylightSurfaceVariant,
    onSurfaceVariant = Color(0xFF475569),
    outline = DaylightOutline
)

private val AssistantShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MeraAssistantTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AssistantShapes,
        content = content
    )
}
