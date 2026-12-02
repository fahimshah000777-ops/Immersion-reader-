package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

private val ShioriDarkColorScheme = darkColorScheme(
  primary = SakuraCrimson,
  onPrimary = InkWhite,
  primaryContainer = SakuraCrimsonSoft,
  onPrimaryContainer = InkWhite,
  secondary = CyanFlow,
  onSecondary = VoidObsidian,
  secondaryContainer = CyanFlowSoft,
  onSecondaryContainer = CyanFlow,
  tertiary = EmeraldKnown,
  onTertiary = VoidObsidian,
  tertiaryContainer = EmeraldKnownSoft,
  onTertiaryContainer = EmeraldKnown,
  background = VoidObsidian,
  onBackground = InkWhite,
  surface = DeepSlate,
  onSurface = InkWhite,
  surfaceVariant = CardSlate,
  onSurfaceVariant = SoftAsh,
  surfaceContainer = DeepSlate,
  surfaceContainerLow = VoidObsidian,
  surfaceContainerHigh = CardSlate,
  surfaceContainerHighest = ElevatedSlate,
  outline = BorderSlate,
  outlineVariant = BorderSlate,
  error = SakuraCrimson,
  onError = InkWhite,
)

private val ShioriShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun ShioriTheme(
  content: @Composable () -> Unit,
) {
  MaterialTheme(
    colorScheme = ShioriDarkColorScheme,
    typography = ShioriTypography,
    shapes = ShioriShapes,
    content = content,
  )
}
