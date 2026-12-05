package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val MantuHudDarkColorScheme = darkColorScheme(
    primary = HudCyan,
    onPrimary = HudOnCyan,
    primaryContainer = HudCyanContainer,
    onPrimaryContainer = HudCyan,
    secondary = HudMint,
    onSecondary = HudOnMint,
    secondaryContainer = HudMintContainer,
    onSecondaryContainer = HudMint,
    tertiary = HudAmber,
    onTertiary = HudObsidian,
    tertiaryContainer = HudAmberContainer,
    onTertiaryContainer = HudAmber,
    background = HudObsidian,
    onBackground = HudTextPrimary,
    surface = HudDeepNavy,
    onSurface = HudTextPrimary,
    surfaceVariant = HudPanelSurface,
    onSurfaceVariant = HudTextSecondary,
    surfaceContainerLow = HudDeepNavy,
    surfaceContainer = HudPanelSurface,
    surfaceContainerHigh = HudPanelElevated,
    outline = HudBorderSubtle,
    outlineVariant = HudBorderSubtle,
    error = HudCrimson,
    onError = HudTextPrimary,
    errorContainer = HudCrimsonContainer,
    onErrorContainer = HudCrimson
)

val HudShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun MantuAssistantTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = MantuHudDarkColorScheme,
        typography = HudTypography,
        shapes = HudShapes,
        content = content
    )
}
