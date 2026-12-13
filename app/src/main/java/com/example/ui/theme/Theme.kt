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
  primary = BrandBlue,
  onPrimary = Color.White,
  primaryContainer = BrandBlueSoft,
  onPrimaryContainer = BrandNavy,
  secondary = BrandEmerald,
  onSecondary = Color.White,
  secondaryContainer = BrandEmeraldSoft,
  onSecondaryContainer = BrandEmerald,
  tertiary = BrandAmber,
  onTertiary = Color.White,
  tertiaryContainer = BrandAmberSoft,
  onTertiaryContainer = BrandAmber,
  error = BrandCoral,
  onError = Color.White,
  errorContainer = BrandCoralSoft,
  onErrorContainer = BrandCoral,
  background = SurfaceBgLight,
  onBackground = TextPrimaryLight,
  surface = SurfaceCardLight,
  onSurface = TextPrimaryLight,
  surfaceVariant = SurfaceMutedLight,
  onSurfaceVariant = TextMutedLight,
  outline = Color(0xFFD5DCE8),
)

private val DarkColorScheme = darkColorScheme(
  primary = Color(0xFF6B93FF),
  onPrimary = BrandNavy,
  primaryContainer = BrandNavyLight,
  onPrimaryContainer = Color(0xFFDCE7FF),
  secondary = Color(0xFF3FD095),
  onSecondary = Color(0xFF04291A),
  secondaryContainer = Color(0xFF0C3D2A),
  onSecondaryContainer = Color(0xFFB3F2D7),
  tertiary = Color(0xFFF3B14B),
  onTertiary = Color(0xFF2B1A00),
  tertiaryContainer = Color(0xFF422C08),
  onTertiaryContainer = Color(0xFFFFDFAA),
  error = Color(0xFFFF7A7A),
  onError = Color(0xFF3E0606),
  errorContainer = Color(0xFF541414),
  onErrorContainer = Color(0xFFFFD1D1),
  background = SurfaceBgDark,
  onBackground = TextPrimaryDark,
  surface = SurfaceCardDark,
  onSurface = TextPrimaryDark,
  surfaceVariant = SurfaceMutedDark,
  onSurfaceVariant = TextMutedDark,
  outline = Color(0xFF2A3B5E),
)

val WorkTrackShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(14.dp),
  large = RoundedCornerShape(20.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun WorkTrackProTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
  MaterialTheme(
    colorScheme = colorScheme,
    typography = WorkTrackTypography,
    shapes = WorkTrackShapes,
    content = content,
  )
}
