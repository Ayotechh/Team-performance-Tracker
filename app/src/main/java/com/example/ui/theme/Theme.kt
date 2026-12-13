package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

private val TrackerLightColorScheme = lightColorScheme(
  primary = Color(0xFF0F5C46),
  onPrimary = PureWhite,
  primaryContainer = Color(0xFFD1FAE5),
  onPrimaryContainer = Color(0xFF064E3B),
  secondary = Color(0xFF1E3A5F),
  onSecondary = PureWhite,
  secondaryContainer = Color(0xFFDBEAFE),
  onSecondaryContainer = Color(0xFF1E3A8A),
  tertiary = Color(0xFF0D9488),
  onTertiary = PureWhite,
  background = LightTrackerPalette.canvasBg,
  onBackground = LightTrackerPalette.textPrimary,
  surface = LightTrackerPalette.cardBg,
  onSurface = LightTrackerPalette.textPrimary,
  surfaceVariant = LightTrackerPalette.cardElevatedBg,
  onSurfaceVariant = LightTrackerPalette.textSecondary,
  outline = LightTrackerPalette.border,
  outlineVariant = LightTrackerPalette.border,
)

private val TrackerDarkColorScheme = darkColorScheme(
  primary = Color(0xFF34D399),
  onPrimary = Color(0xFF022C22),
  primaryContainer = Color(0xFF064E3B),
  onPrimaryContainer = Color(0xFFA7F3D0),
  secondary = Color(0xFF60A5FA),
  onSecondary = Color(0xFF0F172A),
  secondaryContainer = Color(0xFF1E3A8A),
  onSecondaryContainer = Color(0xFFDBEAFE),
  tertiary = Color(0xFF2DD4BF),
  onTertiary = Color(0xFF042F2E),
  background = DarkTrackerPalette.canvasBg,
  onBackground = DarkTrackerPalette.textPrimary,
  surface = DarkTrackerPalette.cardBg,
  onSurface = DarkTrackerPalette.textPrimary,
  surfaceVariant = DarkTrackerPalette.cardElevatedBg,
  onSurfaceVariant = DarkTrackerPalette.textSecondary,
  outline = DarkTrackerPalette.border,
  outlineVariant = DarkTrackerPalette.border,
)

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = false,
  content: @Composable () -> Unit,
) {
  val palette = if (darkTheme) DarkTrackerPalette else LightTrackerPalette
  val colorScheme = if (darkTheme) TrackerDarkColorScheme else TrackerLightColorScheme

  CompositionLocalProvider(LocalTrackerPalette provides palette) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = AppTypography,
      content = content,
    )
  }
}
