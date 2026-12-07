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
  primary = MutundoGreen,
  onPrimary = Color.White,
  primaryContainer = MutundoGreenContainer,
  onPrimaryContainer = MutundoOnGreenContainer,
  secondary = MutundoYellow,
  onSecondary = MutundoTextPrimary,
  secondaryContainer = MutundoYellowContainer,
  onSecondaryContainer = MutundoOnYellowContainer,
  tertiary = MutundoGreenDark,
  onTertiary = Color.White,
  background = MutundoBackground,
  onBackground = MutundoTextPrimary,
  surface = MutundoSurface,
  onSurface = MutundoTextPrimary,
  surfaceVariant = MutundoSurfaceVariant,
  onSurfaceVariant = MutundoTextSecondary,
  outline = MutundoOutline,
  error = MutundoError,
  onError = Color.White,
  errorContainer = MutundoErrorContainer,
)

private val DarkColorScheme = darkColorScheme(
  primary = MutundoGreenLight,
  onPrimary = Color(0xFF003822),
  primaryContainer = MutundoGreen,
  onPrimaryContainer = Color(0xFFD6EFE2),
  secondary = MutundoYellow,
  onSecondary = Color(0xFF2B1E00),
  secondaryContainer = Color(0xFF543D00),
  onSecondaryContainer = MutundoYellowContainer,
  background = MutundoDarkBackground,
  onBackground = Color(0xFFE7ECE8),
  surface = MutundoDarkSurface,
  onSurface = Color(0xFFE7ECE8),
  surfaceVariant = MutundoDarkSurfaceVariant,
  onSurfaceVariant = Color(0xFFB3BEB7),
  outline = Color(0xFF39473F),
  error = Color(0xFFFFB4AB),
  onError = Color(0xFF690005),
)

val MutundoShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun MutundoShopTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
  MaterialTheme(
    colorScheme = colorScheme,
    typography = Typography,
    shapes = MutundoShapes,
    content = content,
  )
}
