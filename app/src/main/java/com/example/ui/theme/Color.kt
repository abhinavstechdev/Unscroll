package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class UnscrollColors(
  val background: Color,
  val secondaryBackground: Color,
  val cardBackground: Color,
  val elevatedSurface: Color,
  val interactiveSurface: Color,
  val divider: Color,
  val cardBorder: Color,
  val textPrimary: Color,
  val textSecondary: Color,
  val textMuted: Color,
  val warning: Color,
  val warningSurface: Color,
  val warningBorder: Color,
  val success: Color,
  val successSurface: Color,
  val achievement: Color,
  val instagram: Color,
  val youtube: Color,
  val tiktok: Color,
  val navSelectedContainer: Color,
  val navSelectedContent: Color,
  val accent: Color,
  val isDark: Boolean,
)

val DarkUnscrollColors = UnscrollColors(
  background = Color(0xFF0A0A0A),
  secondaryBackground = Color(0xFF101010),
  cardBackground = Color(0xFF171717),
  elevatedSurface = Color(0xFF1E1E1E),
  interactiveSurface = Color(0xFF262626),
  divider = Color(0xFF252525),
  cardBorder = Color(0xFF252525),
  textPrimary = Color(0xFFF5F5F5),
  textSecondary = Color(0xFFB0B0B0),
  textMuted = Color(0xFF808080),
  warning = Color(0xFFFF3B45),
  warningSurface = Color(0xFF231315),
  warningBorder = Color(0xFF3E1C20),
  success = Color(0xFF55C98A),
  successSurface = Color(0xFF13221B),
  achievement = Color(0xFFF5C542),
  instagram = Color(0xFFD66B9E),
  youtube = Color(0xFFFF3B45),
  tiktok = Color(0xFF65D6D0),
  navSelectedContainer = Color(0xFFF5F5F5),
  navSelectedContent = Color(0xFF0A0A0A),
  accent = Color(0xFFF5F5F5),
  isDark = true,
)

val LightUnscrollColors = UnscrollColors(
  background = Color(0xFFF4F4F2),
  secondaryBackground = Color(0xFFEBEBE7),
  cardBackground = Color(0xFFFFFFFF),
  elevatedSurface = Color(0xFFF0F0EC),
  interactiveSurface = Color(0xFFE2E2DC),
  divider = Color(0xFFDFDFD9),
  cardBorder = Color(0xFFDFDFD9),
  textPrimary = Color(0xFF101010),
  textSecondary = Color(0xFF525252),
  textMuted = Color(0xFF80807B),
  warning = Color(0xFFE02B36),
  warningSurface = Color(0xFFFCEDEE),
  warningBorder = Color(0xFFF3C5C8),
  success = Color(0xFF238E63),
  successSurface = Color(0xFFEAF6EF),
  achievement = Color(0xFFC9951E),
  instagram = Color(0xFFC44D85),
  youtube = Color(0xFFE53535),
  tiktok = Color(0xFF2BABA4),
  navSelectedContainer = Color(0xFF101010),
  navSelectedContent = Color(0xFFF5F5F5),
  accent = Color(0xFF101010),
  isDark = false,
)

val LocalUnscrollColors = staticCompositionLocalOf { DarkUnscrollColors }
