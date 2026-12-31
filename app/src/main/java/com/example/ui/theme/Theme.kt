package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class CampusExtendedColors(
  val ringTrack: Color,
  val ringProgress: Color,
  val limeContainer: Color,
  val onLimeContainer: Color,
  val waterAccent: Color,
  val waterContainer: Color,
  val cardBorder: Color,
  val barInactive: Color,
)

private val LightExtendedColors = CampusExtendedColors(
  ringTrack = CampusSurfaceSoft,
  ringProgress = CampusLimeStrong,
  limeContainer = CampusLime,
  onLimeContainer = ForestGreen,
  waterAccent = WaterTeal,
  waterContainer = WaterTealSoft,
  cardBorder = CampusSurfaceBorder,
  barInactive = Color(0xFFD5E2C3),
)

private val DarkExtendedColors = CampusExtendedColors(
  ringTrack = DarkForestSurfaceSoft,
  ringProgress = CampusLime,
  limeContainer = CampusLime,
  onLimeContainer = ForestGreenDeep,
  waterAccent = DarkWaterTeal,
  waterContainer = DarkWaterSoft,
  cardBorder = DarkForestBorder,
  barInactive = Color(0xFF395944),
)

val LocalCampusColors = staticCompositionLocalOf { LightExtendedColors }

private val CampusLightColorScheme = lightColorScheme(
  primary = ForestGreen,
  onPrimary = CampusOffWhite,
  primaryContainer = CampusLime,
  onPrimaryContainer = ForestGreen,
  secondary = CampusLimeStrong,
  onSecondary = ForestGreen,
  secondaryContainer = CampusLimeSoft,
  onSecondaryContainer = ForestGreen,
  tertiary = WaterTeal,
  onTertiary = Color.White,
  tertiaryContainer = WaterTealSoft,
  onTertiaryContainer = WaterTeal,
  background = CampusOffWhite,
  onBackground = ForestGreen,
  surface = CampusSurface,
  onSurface = ForestGreen,
  surfaceVariant = CampusSurfaceSoft,
  onSurfaceVariant = ForestGreenMuted,
  outline = CampusSurfaceBorder,
  outlineVariant = CampusSurfaceSoft,
  error = CampusError,
  onError = Color.White,
  errorContainer = CampusErrorSoft,
  onErrorContainer = CampusError,
)

private val CampusDarkColorScheme = darkColorScheme(
  primary = CampusLime,
  onPrimary = ForestGreenDeep,
  primaryContainer = DarkForestSurfaceSoft,
  onPrimaryContainer = DarkOffWhiteText,
  secondary = CampusLime,
  onSecondary = ForestGreenDeep,
  secondaryContainer = DarkForestSurfaceSoft,
  onSecondaryContainer = CampusLime,
  tertiary = DarkWaterTeal,
  onTertiary = ForestGreenDeep,
  tertiaryContainer = DarkWaterSoft,
  onTertiaryContainer = DarkWaterTeal,
  background = DarkForestBg,
  onBackground = DarkOffWhiteText,
  surface = DarkForestSurface,
  onSurface = DarkOffWhiteText,
  surfaceVariant = DarkForestSurfaceSoft,
  onSurfaceVariant = DarkMutedText,
  outline = DarkForestBorder,
  outlineVariant = DarkForestSurfaceSoft,
  error = DarkError,
  onError = ForestGreenDeep,
  errorContainer = DarkErrorSoft,
  onErrorContainer = DarkError,
)

private val CampusFitShapes = Shapes(
  small = RoundedCornerShape(12.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(24.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

object CampusTheme {
  val colors: CampusExtendedColors
    @Composable get() = LocalCampusColors.current
}

@Composable
fun CampusFitTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) CampusDarkColorScheme else CampusLightColorScheme
  val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

  CompositionLocalProvider(LocalCampusColors provides extendedColors) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = CampusFitTypography,
      shapes = CampusFitShapes,
      content = content,
    )
  }
}
