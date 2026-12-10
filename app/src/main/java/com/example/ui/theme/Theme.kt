package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ChaosColorScheme = darkColorScheme(
    primary = GoldenOrange,
    onPrimary = MidnightNavy,
    primaryContainer = GoldenOrangeDark,
    onPrimaryContainer = TextPrimary,
    secondary = ElectricCyan,
    onSecondary = MidnightNavy,
    secondaryContainer = ElectricCyanDark,
    onSecondaryContainer = TextPrimary,
    tertiary = PremiumPurple,
    onTertiary = TextPrimary,
    tertiaryContainer = PremiumPurpleDark,
    onTertiaryContainer = TextPrimary,
    background = MidnightNavy,
    onBackground = TextPrimary,
    surface = DeepSlate,
    onSurface = TextPrimary,
    surfaceVariant = SlateElevated,
    onSurfaceVariant = TextSecondary,
    outline = SlateBorder,
    error = ActionRed,
    onError = TextPrimary,
    errorContainer = ActionRedDark,
    onErrorContainer = TextPrimary
)

val ChaosShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun OneShotChaosTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ChaosColorScheme,
        typography = ChaosTypography,
        shapes = ChaosShapes,
        content = content
    )
}
