package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ShortFormPlatform
import com.example.model.TrackingStatus
import com.example.ui.theme.DotoFontFamily
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.UnscrollThemeTokens

/**
 * Borderless Bento card using surface luminance contrast rather than bright/dashed outlines.
 */
@Composable
fun BentoCard(
  modifier: Modifier = Modifier,
  backgroundColor: Color = UnscrollThemeTokens.colors.cardBackground,
  borderColor: Color? = null,
  cornerRadius: Dp = 20.dp,
  contentPadding: Dp = 18.dp,
  onClick: (() -> Unit)? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  val shape = RoundedCornerShape(cornerRadius)
  val animate = LocalAnimationsEnabled.current
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val pressScale by animateFloatAsState(
    targetValue = if (onClick != null && isPressed && animate) 0.985f else 1f,
    animationSpec = tween(durationMillis = if (animate) UnscrollMotion.PRESS_MS else 0),
    label = "card_press_scale",
  )

  val animatedBg by animateColorAsState(
    targetValue = backgroundColor,
    animationSpec = tween(durationMillis = if (animate) UnscrollMotion.CARD_MS else 0),
    label = "card_bg",
  )

  Surface(
    modifier = modifier
      .fillMaxWidth()
      .graphicsLayer {
        scaleX = pressScale
        scaleY = pressScale
      }
      .then(
        if (onClick != null) {
          Modifier
            .clip(shape)
            .clickable(
              interactionSource = interactionSource,
              indication = null,
              role = Role.Button,
              onClick = onClick,
            )
        } else {
          Modifier
        },
      ),
    shape = shape,
    color = animatedBg,
    border = null,
    tonalElevation = 0.dp,
    shadowElevation = 0.dp,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(contentPadding),
      content = content,
    )
  }
}

/**
 * Unscroll brand wordmark with crisp red circular period matching the Nothing OS x Swiss Minimalism spec.
 */
@Composable
fun UnscrollWordmark(
  fontSize: TextUnit = 25.sp,
  textColor: Color = UnscrollThemeTokens.colors.textPrimary,
  dotColor: Color = Color(0xFFFF3B45),
  dotScale: Float = 1f,
  showMatrixMark: Boolean = false,
  matrixDotSize: Dp = 3.dp,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    if (showMatrixMark) {
      DotMatrixMark(color = textColor, dotSize = matrixDotSize)
      Spacer(Modifier.width(10.dp))
    }
    Row(verticalAlignment = Alignment.Bottom) {
      Text(
        text = "Unscroll",
        fontFamily = SpaceGroteskFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = fontSize,
        lineHeight = fontSize,
        color = textColor,
      )
      val dotSizeDp = (fontSize.value * 0.24f).dp.coerceAtLeast(4.5.dp)
      Spacer(Modifier.width(2.dp))
      Box(
        modifier = Modifier
          .padding(bottom = (fontSize.value * 0.14f).dp)
          .size(dotSizeDp)
          .graphicsLayer {
            scaleX = dotScale
            scaleY = dotScale
          }
          .background(dotColor, CircleShape),
      )
    }
  }
}

/**
 * Nothing-inspired 4x4 dotted Unscroll mark matching the top-left header emblem in the reference image.
 */
@Composable
fun DotMatrixMark(
  modifier: Modifier = Modifier,
  color: Color = UnscrollThemeTokens.colors.textPrimary,
  dotSize: Dp = 3.dp,
) {
  val pattern = remember {
    listOf(
      listOf(0.4f, 1f, 0.4f, 1f),
      listOf(1f, 0.4f, 1f, 0.4f),
      listOf(0.4f, 1f, 0.4f, 1f),
      listOf(1f, 0.4f, 1f, 0.4f),
    )
  }
  Canvas(modifier = modifier.size(dotSize * 7)) {
    val stepX = size.width / 4f
    val stepY = size.height / 4f
    val r = dotSize.toPx() / 2f
    for (row in 0..3) {
      for (col in 0..3) {
        val alpha = pattern[row][col]
        drawCircle(
          color = color.copy(alpha = alpha),
          radius = r,
          center = Offset(stepX * col + stepX / 2f, stepY * row + stepY / 2f),
        )
      }
    }
  }
}

@Composable
fun CounterDisplayText(
  value: String,
  useDotMatrix: Boolean,
  fontSize: TextUnit = 56.sp,
  color: Color = UnscrollThemeTokens.colors.textPrimary,
  animateNumber: Boolean = LocalAnimationsEnabled.current,
  modifier: Modifier = Modifier,
) {
  val intVal = value.toIntOrNull()
  if (intVal != null && animateNumber) {
    AnimatedNumericText(value = intVal, animate = true) { animated ->
      Text(
        text = animated.toString(),
        fontFamily = if (useDotMatrix) DotoFontFamily else SpaceGroteskFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = fontSize,
        lineHeight = fontSize * 1.05f,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
      )
    }
  } else {
    Text(
      text = value,
      fontFamily = if (useDotMatrix) DotoFontFamily else SpaceGroteskFontFamily,
      fontWeight = FontWeight.Bold,
      fontSize = fontSize,
      lineHeight = fontSize * 1.05f,
      color = color,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = modifier,
    )
  }
}

@Composable
fun TrackingStatusBadge(
  status: TrackingStatus,
  modifier: Modifier = Modifier,
) {
  val c = UnscrollThemeTokens.colors
  val animate = LocalAnimationsEnabled.current
  val dotColor by animateColorAsState(
    targetValue = when (status) {
      TrackingStatus.ACTIVE -> c.success
      TrackingStatus.PAUSED -> c.achievement
      TrackingStatus.PERMISSION_REQUIRED, TrackingStatus.INTERRUPTED -> c.warning
      TrackingStatus.PLATFORM_UNAVAILABLE -> c.textMuted
    },
    animationSpec = tween(if (animate) UnscrollMotion.TAB_MS else 0),
    label = "status_dot",
  )
  Row(
    modifier = modifier,
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Box(
      modifier = Modifier
        .size(7.dp)
        .background(dotColor, CircleShape),
    )
    Text(
      text = status.label,
      fontFamily = InterFontFamily,
      fontWeight = FontWeight.Medium,
      fontSize = 12.sp,
      color = when (status) {
        TrackingStatus.PERMISSION_REQUIRED, TrackingStatus.INTERRUPTED -> c.warning
        else -> c.textSecondary
      },
    )
  }
}

@Composable
fun UnscrollProgressBar(
  progressFraction: Float,
  fillColor: Color,
  trackColor: Color = UnscrollThemeTokens.colors.interactiveSurface,
  height: Dp = 10.dp,
  animate: Boolean = LocalAnimationsEnabled.current,
  modifier: Modifier = Modifier,
) {
  val clamped = progressFraction.coerceIn(0f, 1f)
  val animated by animateFloatAsState(
    targetValue = clamped,
    animationSpec = tween(durationMillis = if (animate) UnscrollMotion.CHART_MS else 0),
    label = "progress_bar",
  )
  val animatedColor by animateColorAsState(
    targetValue = fillColor,
    animationSpec = tween(durationMillis = if (animate) UnscrollMotion.TAB_MS else 0),
    label = "progress_color",
  )
  Box(
    modifier = modifier
      .fillMaxWidth()
      .height(height)
      .clip(RoundedCornerShape(height / 2))
      .background(trackColor),
  ) {
    if (animated > 0f) {
      Box(
        modifier = Modifier
          .fillMaxWidth(animated)
          .fillMaxHeight()
          .clip(RoundedCornerShape(height / 2))
          .background(animatedColor),
      )
    }
  }
}

/**
 * Custom Canvas platform badges matching Instagram Reels, YouTube Shorts, and TikTok icons in the reference image.
 */
@Composable
fun PlatformBadge(
  platform: ShortFormPlatform,
  size: Dp = 36.dp,
  modifier: Modifier = Modifier,
) {
  Canvas(modifier = modifier.size(size)) {
    val w = this.size.width
    val h = this.size.height
    when (platform) {
      ShortFormPlatform.INSTAGRAM_REELS -> {
        drawRoundRect(
          brush = Brush.linearGradient(
            colors = listOf(Color(0xFF962FBF), Color(0xFFD62976), Color(0xFFFEDA75)),
            start = Offset(0f, 0f),
            end = Offset(w, h),
          ),
          cornerRadius = CornerRadius(w * 0.28f, w * 0.28f),
        )
        val inset = w * 0.24f
        drawRoundRect(
          color = Color.White,
          topLeft = Offset(inset, inset),
          size = Size(w - inset * 2, h - inset * 2),
          cornerRadius = CornerRadius(w * 0.16f, w * 0.16f),
          style = Stroke(width = w * 0.075f),
        )
        drawCircle(
          color = Color.White,
          radius = w * 0.13f,
          center = Offset(w / 2f, h / 2f),
          style = Stroke(width = w * 0.075f),
        )
        drawCircle(
          color = Color.White,
          radius = w * 0.045f,
          center = Offset(w * 0.67f, h * 0.33f),
        )
      }

      ShortFormPlatform.YOUTUBE_SHORTS -> {
        drawRoundRect(
          color = Color(0xFFFF3B45),
          topLeft = Offset(0f, h * 0.12f),
          size = Size(w, h * 0.76f),
          cornerRadius = CornerRadius(w * 0.22f, w * 0.22f),
        )
        val path = Path().apply {
          moveTo(w * 0.41f, h * 0.33f)
          lineTo(w * 0.68f, h * 0.50f)
          lineTo(w * 0.41f, h * 0.67f)
          close()
        }
        drawPath(path = path, color = Color.White)
      }

      ShortFormPlatform.TIKTOK -> {
        drawRoundRect(
          color = Color(0xFF141414),
          cornerRadius = CornerRadius(w * 0.28f, w * 0.28f),
        )
        drawLine(
          color = Color(0xFF65D6D0),
          start = Offset(w * 0.55f, h * 0.24f),
          end = Offset(w * 0.55f, h * 0.64f),
          strokeWidth = w * 0.11f,
          cap = StrokeCap.Round,
        )
        drawCircle(
          color = Color(0xFF65D6D0),
          radius = w * 0.13f,
          center = Offset(w * 0.43f, h * 0.64f),
          style = Stroke(width = w * 0.10f),
        )
        drawLine(
          color = Color(0xFFFF3B45),
          start = Offset(w * 0.59f, h * 0.26f),
          end = Offset(w * 0.73f, h * 0.36f),
          strokeWidth = w * 0.09f,
          cap = StrokeCap.Round,
        )
        drawLine(
          color = Color.White,
          start = Offset(w * 0.57f, h * 0.25f),
          end = Offset(w * 0.57f, h * 0.64f),
          strokeWidth = w * 0.07f,
          cap = StrokeCap.Round,
        )
      }
    }
  }
}

/**
 * Compact 6-bar activity sparkline matching the right side of each Platform Breakdown card in the reference image.
 */
@Composable
fun MiniActivityBars(
  values: List<Float>,
  accentColor: Color,
  trackColor: Color = UnscrollThemeTokens.colors.interactiveSurface,
  modifier: Modifier = Modifier,
) {
  val normalized = remember(values) {
    val six = if (values.size >= 6) values.takeLast(6) else List(6 - values.size) { 0f } + values
    val maxVal = six.maxOrNull()?.coerceAtLeast(1f) ?: 1f
    six.map { (it / maxVal).coerceIn(0f, 1f) }
  }
  Canvas(modifier = modifier.size(width = 48.dp, height = 28.dp)) {
    val barCount = 6
    val gap = 3.dp.toPx()
    val barWidth = (size.width - gap * (barCount - 1)) / barCount
    normalized.forEachIndexed { idx, frac ->
      val x = idx * (barWidth + gap)
      val activeHeight = (size.height * (0.22f + 0.78f * frac)).coerceAtLeast(4.dp.toPx())
      val isHighlighted = frac > 0.05f
      drawRoundRect(
        color = if (isHighlighted) accentColor else trackColor,
        topLeft = Offset(x, size.height - activeHeight),
        size = Size(barWidth, activeHeight),
        cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
      )
    }
  }
}
