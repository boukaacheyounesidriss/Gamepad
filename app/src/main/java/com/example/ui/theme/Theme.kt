package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val PadBridgeColorScheme = darkColorScheme(
  primary = ElectricCyan,
  onPrimary = OnAccentDark,
  primaryContainer = ElectricCyanDim,
  onPrimaryContainer = ElectricCyan,
  secondary = PeriwinkleLink,
  onSecondary = OnAccentDark,
  secondaryContainer = PeriwinkleLinkDim,
  onSecondaryContainer = PeriwinkleLink,
  tertiary = SignalEmerald,
  onTertiary = OnAccentDark,
  tertiaryContainer = SignalEmeraldDim,
  onTertiaryContainer = SignalEmerald,
  error = CoralStrike,
  onError = OnAccentDark,
  errorContainer = CoralStrikeDim,
  onErrorContainer = CoralStrike,
  background = ObsidianBg,
  onBackground = CrispWhite,
  surface = SlateSurface,
  onSurface = CrispWhite,
  surfaceVariant = SlateSurfaceVariant,
  onSurfaceVariant = MutedSteel,
  surfaceContainerLowest = ObsidianBg,
  surfaceContainerLow = SlateSurface,
  surfaceContainer = SlateSurfaceVariant,
  surfaceContainerHigh = SlateElevated,
  surfaceContainerHighest = SlateElevated,
  outline = HairlineOutline,
  outlineVariant = SubtleDivider,
)

private val PadBridgeShapes = Shapes(
  extraSmall = RoundedCornerShape(6.dp),
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(14.dp),
  large = RoundedCornerShape(18.dp),
  extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun PadBridgeTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = PadBridgeColorScheme,
    typography = PadBridgeTypography,
    shapes = PadBridgeShapes,
    content = content,
  )
}

@Composable
fun MyApplicationTheme(content: @Composable () -> Unit) {
  PadBridgeTheme(content = content)
}
