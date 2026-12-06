package com.example.ui.theme

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.example.model.AccentPreset
import com.example.model.ThemeMode

@Composable
fun UnscrollTheme(
  themeMode: ThemeMode = ThemeMode.DARK,
  accentPreset: AccentPreset = AccentPreset.MONOCHROME,
  animateTransition: Boolean = true,
  content: @Composable () -> Unit,
) {
  val useDark = when (themeMode) {
    ThemeMode.DARK -> true
    ThemeMode.LIGHT -> false
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
  }

  val targetBase = if (useDark) DarkUnscrollColors else LightUnscrollColors
  val targetAccent = when (accentPreset) {
    AccentPreset.MONOCHROME -> targetBase.textPrimary
    else -> accentPreset.color
  }

  val dur = if (animateTransition) 220 else 0

  @Composable
  fun anim(color: Color, label: String): Color {
    val state by animateColorAsState(
      targetValue = color,
      animationSpec = tween(durationMillis = dur),
      label = label,
    )
    return state
  }

  val unscrollColors = UnscrollColors(
    background = anim(targetBase.background, "theme_bg"),
    secondaryBackground = anim(targetBase.secondaryBackground, "theme_sec_bg"),
    cardBackground = anim(targetBase.cardBackground, "theme_card"),
    elevatedSurface = anim(targetBase.elevatedSurface, "theme_elevated"),
    interactiveSurface = anim(targetBase.interactiveSurface, "theme_interactive"),
    divider = anim(targetBase.divider, "theme_divider"),
    cardBorder = anim(targetBase.cardBorder, "theme_border"),
    textPrimary = anim(targetBase.textPrimary, "theme_text_primary"),
    textSecondary = anim(targetBase.textSecondary, "theme_text_secondary"),
    textMuted = anim(targetBase.textMuted, "theme_text_muted"),
    warning = anim(targetBase.warning, "theme_warning"),
    warningSurface = anim(targetBase.warningSurface, "theme_warning_surface"),
    warningBorder = anim(targetBase.warningBorder, "theme_warning_border"),
    success = anim(targetBase.success, "theme_success"),
    successSurface = anim(targetBase.successSurface, "theme_success_surface"),
    achievement = anim(targetBase.achievement, "theme_achievement"),
    instagram = targetBase.instagram,
    youtube = targetBase.youtube,
    tiktok = targetBase.tiktok,
    navSelectedContainer = anim(targetBase.navSelectedContainer, "theme_nav_sel_bg"),
    navSelectedContent = anim(targetBase.navSelectedContent, "theme_nav_sel_fg"),
    accent = anim(targetAccent, "theme_accent"),
    isDark = useDark,
  )

  val m3ColorScheme = if (useDark) {
    darkColorScheme(
      primary = unscrollColors.accent,
      onPrimary = unscrollColors.background,
      background = unscrollColors.background,
      onBackground = unscrollColors.textPrimary,
      surface = unscrollColors.cardBackground,
      onSurface = unscrollColors.textPrimary,
      surfaceVariant = unscrollColors.elevatedSurface,
      onSurfaceVariant = unscrollColors.textSecondary,
      outline = unscrollColors.divider,
      error = unscrollColors.warning,
    )
  } else {
    lightColorScheme(
      primary = unscrollColors.accent,
      onPrimary = unscrollColors.cardBackground,
      background = unscrollColors.background,
      onBackground = unscrollColors.textPrimary,
      surface = unscrollColors.cardBackground,
      onSurface = unscrollColors.textPrimary,
      surfaceVariant = unscrollColors.elevatedSurface,
      onSurfaceVariant = unscrollColors.textSecondary,
      outline = unscrollColors.divider,
      error = unscrollColors.warning,
    )
  }

  val view = LocalView.current
  if (!view.isInEditMode) {
    SideEffect {
      val window = (view.context as? Activity)?.window
      if (window != null) {
        WindowCompat.getInsetsController(window, view).apply {
          isAppearanceLightStatusBars = !useDark
          isAppearanceLightNavigationBars = !useDark
        }
      }
    }
  }

  CompositionLocalProvider(LocalUnscrollColors provides unscrollColors) {
    MaterialTheme(
      colorScheme = m3ColorScheme,
      typography = UnscrollTypography,
      content = content,
    )
  }
}

object UnscrollThemeTokens {
  val colors: UnscrollColors
    @Composable
    get() = LocalUnscrollColors.current
}
