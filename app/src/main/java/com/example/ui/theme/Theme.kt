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

private val LightColorScheme = lightColorScheme(
    primary = EarthActiveMain,
    onPrimary = Color.White,
    primaryContainer = SuccessJadeBg,
    onPrimaryContainer = EarthActiveDark,
    secondary = HeavenActiveMain,
    onSecondary = Color.White,
    secondaryContainer = WarningCoralBg,
    onSecondaryContainer = HeavenActiveDark,
    tertiary = AmberHighlight,
    onTertiary = InkPrimary,
    tertiaryContainer = Color(0xFFFFF0C8),
    onTertiaryContainer = Color(0xFF5A3B00),
    background = ParchmentCanvas,
    onBackground = InkPrimary,
    surface = CardCream,
    onSurface = InkPrimary,
    surfaceVariant = CardCreamVariant,
    onSurfaceVariant = InkSecondary,
    outline = OutlineWarm,
    outlineVariant = ParchmentDeep
)

private val DarkColorScheme = darkColorScheme(
    primary = EarthActiveLight,
    onPrimary = DarkCanvas,
    primaryContainer = Color(0xFF134640),
    onPrimaryContainer = Color(0xFFA7EAE1),
    secondary = HeavenActiveLight,
    onSecondary = DarkCanvas,
    secondaryContainer = Color(0xFF5E251A),
    onSecondaryContainer = Color(0xFFFFD0C5),
    tertiary = AmberHighlight,
    onTertiary = DarkCanvas,
    tertiaryContainer = Color(0xFF4C3608),
    onTertiaryContainer = Color(0xFFFFE39E),
    background = DarkCanvas,
    onBackground = DarkInkPrimary,
    surface = DarkSurface,
    onSurface = DarkInkPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkInkSecondary,
    outline = DarkOutline,
    outlineVariant = Color(0xFF3D2B22)
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SorobanLabTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
