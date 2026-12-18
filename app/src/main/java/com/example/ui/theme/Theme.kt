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

private val BrandLightColorScheme = lightColorScheme(
    primary = CrimsonPrimary,
    onPrimary = Color.White,
    primaryContainer = CrimsonContainer,
    onPrimaryContainer = OnCrimsonContainer,
    secondary = GoldenAmberSecondary,
    onSecondary = Color.White,
    secondaryContainer = GoldenContainer,
    onSecondaryContainer = OnGoldenContainer,
    tertiary = TandoorBrownTertiary,
    onTertiary = Color.White,
    tertiaryContainer = TandoorContainer,
    onTertiaryContainer = OnTandoorContainer,
    background = CreamBackground,
    onBackground = InkPrimary,
    surface = SoftIvorySurface,
    onSurface = InkPrimary,
    surfaceVariant = WarmSurfaceVariant,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFFFBF5),
    surfaceContainer = Color(0xFFFCF2E3),
    surfaceContainerHigh = Color(0xFFF9EAD4),
    outline = WarmOutline,
    outlineVariant = WarmOutlineVariant,
    error = StatusRed,
    onError = Color.White
)

private val BrandDarkColorScheme = darkColorScheme(
    primary = DarkCrimsonPrimary,
    onPrimary = Color(0xFF690005),
    primaryContainer = Color(0xFF93000A),
    onPrimaryContainer = CrimsonContainer,
    secondary = DarkGoldenSecondary,
    onSecondary = Color(0xFF451A03),
    secondaryContainer = Color(0xFF78350F),
    onSecondaryContainer = GoldenContainer,
    tertiary = Color(0xFFE6C1A3),
    onTertiary = Color(0xFF2B1203),
    tertiaryContainer = Color(0xFF4A250C),
    onTertiaryContainer = TandoorContainer,
    background = DarkCreamBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = Color(0xFFD7C3AE),
    outline = Color(0xFF694E39),
    outlineVariant = Color(0xFF473324)
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ShreeDurgaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) BrandDarkColorScheme else BrandLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
