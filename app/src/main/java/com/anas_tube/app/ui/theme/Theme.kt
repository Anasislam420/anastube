package com.anas_tube.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val AnasTubeDarkScheme = darkColorScheme(
    primary = CrimsonPrimary,
    onPrimary = TextPrimary,
    primaryContainer = CrimsonPrimaryDark,
    secondary = TealSecondary,
    onSecondary = ObsidianBg,
    tertiary = AmberAccent,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = SlateSurface,
    onSurface = TextPrimary,
    surfaceVariant = SlateSurfaceVariant,
    onSurfaceVariant = TextSecondary,
    outline = SlateBorder,
    error = ErrorRed,
    onError = TextPrimary
)

@Composable
fun AnasTubeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AnasTubeDarkScheme,
        typography = AnasTubeTypography,
        content = content
    )
}
