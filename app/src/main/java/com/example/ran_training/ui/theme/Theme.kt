package com.example.ran_training.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val RanLightColorScheme = lightColorScheme(
    primary = CalmAccentBlue,
    onPrimary = Color.White,
    primaryContainer = CalmAccentContainerLight,
    onPrimaryContainer = CalmAccentOnContainerLight,
    secondary = Color(0xFF475467),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE9EEF5),
    onSecondaryContainer = TestInkHighContrast,
    tertiary = SemanticSuccess,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = TestInkHighContrast,
    surface = LightSurface,
    onSurface = TestInkHighContrast,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    outlineVariant = TestDividerLight,
    error = SemanticError,
    onError = Color.White,
    errorContainer = SemanticErrorContainer,
    onErrorContainer = Color(0xFF7F1D1D)
)

private val RanDarkColorScheme = darkColorScheme(
    primary = CalmAccentDarkPrimary,
    onPrimary = CalmAccentDarkOnPrimary,
    primaryContainer = CalmAccentContainerDark,
    onPrimaryContainer = CalmAccentOnContainerDark,
    secondary = Color(0xFF98A2B3),
    onSecondary = Color(0xFF101828),
    secondaryContainer = Color(0xFF2D3644),
    onSecondaryContainer = DarkOnSurface,
    tertiary = Color(0xFF6CE9A6),
    onTertiary = Color(0xFF054F31),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = Color(0xFF2E3642),
    error = Color(0xFFF97066),
    onError = Color(0xFF470E0B),
    errorContainer = Color(0xFF55160C),
    onErrorContainer = Color(0xFFFEE4E2)
)

/**
 * RAN Trainer Material 3 theme.
 * Dynamic colors are intentionally disabled (`dynamicColor = false`) so system wallpaper
 * palettes never interfere with RAN color stimulus perception.
 */
@Composable
fun RANtrainingTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    increasedLineSpacing: Boolean = false,
    content: @Composable () -> Unit
) {
    // Dynamic colors intentionally disabled for clinical color accuracy
    val colorScheme = if (darkTheme) RanDarkColorScheme else RanLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = ranTypography(increasedLineSpacing = increasedLineSpacing),
        content = content
    )
}
