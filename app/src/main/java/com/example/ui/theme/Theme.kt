package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

@Composable
fun HesabdarTheme(
  colorTheme: AppColorTheme = AppColorTheme.EMERALD_OCEAN,
  brightnessMode: AppBrightnessMode = AppBrightnessMode.DARK,
  frostLevel: GlassFrostLevel = GlassFrostLevel.BALANCED,
  content: @Composable () -> Unit,
) {
  val systemDark = isSystemInDarkTheme()
  val isDark = when (brightnessMode) {
    AppBrightnessMode.SYSTEM -> systemDark
    AppBrightnessMode.DARK -> true
    AppBrightnessMode.LIGHT -> false
  }

  val tokens = remember(colorTheme, isDark, frostLevel) {
    buildGlassTokens(colorTheme, isDark, frostLevel)
  }

  val colorScheme = remember(tokens) {
    if (isDark) {
      darkColorScheme(
        primary = tokens.primaryAccent,
        onPrimary = Color(0xFF06131A),
        secondary = tokens.secondaryAccent,
        onSecondary = Color.White,
        background = tokens.backgroundTop,
        onBackground = tokens.onGlassPrimary,
        surface = tokens.glassStrongFill,
        onSurface = tokens.onGlassPrimary,
        surfaceVariant = tokens.glassFillTop,
        onSurfaceVariant = tokens.onGlassSecondary,
        error = ExpenseCoralBright,
      )
    } else {
      lightColorScheme(
        primary = tokens.primaryAccent,
        onPrimary = Color.White,
        secondary = tokens.secondaryAccent,
        onSecondary = Color.White,
        background = tokens.backgroundTop,
        onBackground = tokens.onGlassPrimary,
        surface = tokens.glassStrongFill,
        onSurface = tokens.onGlassPrimary,
        surfaceVariant = tokens.glassFillTop,
        onSurfaceVariant = tokens.onGlassSecondary,
        error = ExpenseCoralDeep,
      )
    }
  }

  CompositionLocalProvider(
    LocalGlassTokens provides tokens,
    LocalLayoutDirection provides LayoutDirection.Rtl,
  ) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = Typography,
      content = content,
    )
  }
}
