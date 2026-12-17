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
  primary = SashtikaBlue,
  onPrimary = Color.White,
  primaryContainer = SashtikaBlueContainer,
  onPrimaryContainer = SashtikaOnBlueContainer,
  secondary = SashtikaNavy,
  onSecondary = Color.White,
  secondaryContainer = SashtikaSurfaceVariantLight,
  onSecondaryContainer = SashtikaTextPrimaryLight,
  tertiary = SashtikaSkyAccent,
  onTertiary = Color.White,
  tertiaryContainer = SashtikaSkyContainer,
  onTertiaryContainer = SashtikaNavy,
  background = SashtikaCanvasLight,
  onBackground = SashtikaTextPrimaryLight,
  surface = SashtikaSurfaceLight,
  onSurface = SashtikaTextPrimaryLight,
  surfaceVariant = SashtikaSurfaceVariantLight,
  onSurfaceVariant = SashtikaTextSecondaryLight,
  outline = SashtikaOutlineLight,
  outlineVariant = Color(0xFFE6ECF3),
  error = StatusDanger,
  onError = Color.White,
  errorContainer = StatusDangerBg,
  onErrorContainer = StatusDanger,
)

private val DarkColorScheme = darkColorScheme(
  primary = SashtikaBlueDark,
  onPrimary = SashtikaNavyDeep,
  primaryContainer = SashtikaBlueContainerDark,
  onPrimaryContainer = Color(0xFFD6E5FF),
  secondary = Color(0xFF93B4E8),
  onSecondary = SashtikaNavyDeep,
  secondaryContainer = SashtikaSurfaceVariantDark,
  onSecondaryContainer = SashtikaTextPrimaryDark,
  tertiary = SashtikaSkyAccent,
  onTertiary = SashtikaNavyDeep,
  background = SashtikaCanvasDark,
  onBackground = SashtikaTextPrimaryDark,
  surface = SashtikaSurfaceDark,
  onSurface = SashtikaTextPrimaryDark,
  surfaceVariant = SashtikaSurfaceVariantDark,
  onSurfaceVariant = SashtikaTextSecondaryDark,
  outline = SashtikaOutlineDark,
  outlineVariant = Color(0xFF1F304D),
  error = Color(0xFFF87171),
  onError = SashtikaNavyDeep,
  errorContainer = Color(0xFF45141A),
  onErrorContainer = Color(0xFFFECACA),
)

val SashtikaShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun SashtikaTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
  MaterialTheme(
    colorScheme = colorScheme,
    typography = SashtikaTypography,
    shapes = SashtikaShapes,
    content = content,
  )
}
