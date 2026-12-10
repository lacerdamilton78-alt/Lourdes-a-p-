package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

data class AccessibilityThemeTokens(
  val highContrast: Boolean = false,
  val largeTouchTargets: Boolean = false,
  val accessibleColor: Color = AccessibleEmerald,
  val cautionColor: Color = CautionAmber,
  val barrierColor: Color = BarrierCrimson,
  val tactileColor: Color = TactileGold,
  val infoColor: Color = InfoCobalt,
)

val LocalAccessibilityTokens = staticCompositionLocalOf { AccessibilityThemeTokens() }

private val StandardLightColorScheme = lightColorScheme(
  primary = TealPrimary,
  onPrimary = OnTealPrimary,
  primaryContainer = TealContainer,
  onPrimaryContainer = OnTealContainer,
  secondary = TerracottaSecondary,
  onSecondary = OnTerracottaSecondary,
  secondaryContainer = TerracottaContainer,
  onSecondaryContainer = OnTerracottaContainer,
  tertiary = CobaltTertiary,
  onTertiary = OnCobaltTertiary,
  tertiaryContainer = CobaltContainer,
  onTertiaryContainer = OnCobaltContainer,
  background = WarmIvoryBackground,
  onBackground = SlateOnSurface,
  surface = WarmSurface,
  onSurface = SlateOnSurface,
  surfaceVariant = WarmSurfaceVariant,
  onSurfaceVariant = SlateOnSurfaceVariant,
  outline = SoftOutline,
)

private val StandardDarkColorScheme = darkColorScheme(
  primary = TealDarkPrimary,
  onPrimary = OnTealDarkPrimary,
  primaryContainer = TealDarkContainer,
  onPrimaryContainer = OnTealDarkContainer,
  secondary = TerracottaDarkSecondary,
  onSecondary = OnTerracottaDarkSecondary,
  secondaryContainer = TerracottaDarkContainer,
  onSecondaryContainer = OnTerracottaDarkContainer,
  tertiary = CobaltDarkTertiary,
  onTertiary = OnCobaltDarkTertiary,
  tertiaryContainer = CobaltDarkContainer,
  onTertiaryContainer = OnCobaltDarkContainer,
  background = DarkObsidianBackground,
  onBackground = DarkOnSurface,
  surface = DarkObsidianSurface,
  onSurface = DarkOnSurface,
  surfaceVariant = DarkObsidianSurfaceVariant,
  onSurfaceVariant = DarkOnSurfaceVariant,
  outline = DarkOutline,
)

private val HighContrastLightColorScheme = lightColorScheme(
  primary = HcLightPrimary,
  onPrimary = Color.White,
  primaryContainer = Color(0xFFB3F0E4),
  onPrimaryContainer = Color.Black,
  secondary = Color(0xFF7A2408),
  onSecondary = Color.White,
  secondaryContainer = Color(0xFFFFD6C9),
  onSecondaryContainer = Color.Black,
  tertiary = Color(0xFF003975),
  onTertiary = Color.White,
  tertiaryContainer = Color(0xFFCDE2FF),
  onTertiaryContainer = Color.Black,
  background = HcLightBackground,
  onBackground = HcLightOnSurface,
  surface = HcLightSurface,
  onSurface = HcLightOnSurface,
  surfaceVariant = HcLightSurfaceVariant,
  onSurfaceVariant = Color.Black,
  outline = HcLightOutline,
)

private val HighContrastDarkColorScheme = darkColorScheme(
  primary = HcDarkPrimary,
  onPrimary = Color.Black,
  primaryContainer = Color(0xFF005C4F),
  onPrimaryContainer = Color.White,
  secondary = HcDarkSecondary,
  onSecondary = Color.Black,
  secondaryContainer = Color(0xFF634C00),
  onSecondaryContainer = Color.White,
  tertiary = HcDarkTertiary,
  onTertiary = Color.Black,
  tertiaryContainer = Color(0xFF004578),
  onTertiaryContainer = Color.White,
  background = HcDarkBackground,
  onBackground = HcDarkOnSurface,
  surface = HcDarkSurface,
  onSurface = HcDarkOnSurface,
  surfaceVariant = HcDarkSurfaceVariant,
  onSurfaceVariant = Color.White,
  outline = HcDarkOutline,
)

private val AppShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(24.dp),
)

@Composable
fun LourdesAPeTheme(
  darkTheme: Boolean = androidx.compose.foundation.isSystemInDarkTheme(),
  highContrast: Boolean = false,
  largeTextScale: Boolean = false,
  largeTouchTargets: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme = when {
    highContrast && darkTheme -> HighContrastDarkColorScheme
    highContrast && !darkTheme -> HighContrastLightColorScheme
    darkTheme -> StandardDarkColorScheme
    else -> StandardLightColorScheme
  }

  val tokens = AccessibilityThemeTokens(
    highContrast = highContrast,
    largeTouchTargets = largeTouchTargets,
    accessibleColor = when {
      highContrast && darkTheme -> Color(0xFF52E088)
      highContrast -> AccessibleEmeraldHighContrast
      darkTheme -> Color(0xFF5CE0A4)
      else -> AccessibleEmerald
    },
    cautionColor = when {
      highContrast && darkTheme -> Color(0xFFFFD600)
      highContrast -> CautionAmberHighContrast
      darkTheme -> Color(0xFFFFB74D)
      else -> CautionAmber
    },
    barrierColor = when {
      highContrast && darkTheme -> Color(0xFFFF6B6B)
      highContrast -> BarrierCrimsonHighContrast
      darkTheme -> Color(0xFFEF7E7E)
      else -> BarrierCrimson
    },
    tactileColor = when {
      highContrast && darkTheme -> Color(0xFFFFEA00)
      else -> TactileGold
    },
    infoColor = when {
      highContrast && darkTheme -> Color(0xFF7CC4FF)
      else -> InfoCobalt
    },
  )

  CompositionLocalProvider(LocalAccessibilityTokens provides tokens) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = buildAppTypography(largeScale = largeTextScale),
      shapes = AppShapes,
      content = content,
    )
  }
}
