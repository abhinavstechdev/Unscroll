package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ShortFormPlatform
import com.example.ui.theme.DotoFontFamily
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.UnscrollThemeTokens
import com.example.util.DateUtils

data class BarChartPoint(
  val label: String,
  val fullLabel: String,
  val minutes: Float,
  val videos: Int,
  val isImproved: Boolean = false,
)

@Composable
fun InteractiveActivityBarChart(
  points: List<BarChartPoint>,
  animate: Boolean = LocalAnimationsEnabled.current,
  modifier: Modifier = Modifier,
) {
  val c = UnscrollThemeTokens.colors
  var selectedIndex by remember(points) { mutableIntStateOf(-1) }
  val maxMinutes = remember(points) {
    val rawMax = points.maxOfOrNull { it.minutes } ?: 0f
    when {
      rawMax <= 15f -> 15f
      rawMax <= 30f -> 30f
      rawMax <= 60f -> 60f
      else -> ((rawMax / 30f).toInt() + 1) * 30f
    }
  }

  val hasAnyData = remember(points) { points.any { it.minutes > 0f || it.videos > 0 } }

  Column(modifier = modifier.fillMaxWidth()) {
    if (selectedIndex in points.indices) {
      val pt = points[selectedIndex]
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(bottom = 10.dp)
          .background(c.elevatedSurface, RoundedCornerShape(10.dp))
          .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = pt.fullLabel,
          fontFamily = SpaceGroteskFontFamily,
          fontWeight = FontWeight.SemiBold,
          fontSize = 12.sp,
          color = c.textPrimary,
        )
        Text(
          text = "${DateUtils.formatDurationSeconds((pt.minutes * 60).toInt())} · ${pt.videos} videos",
          fontFamily = JetBrainsMonoFontFamily,
          fontSize = 12.sp,
          color = if (pt.isImproved) c.success else c.warning,
        )
      }
    }

    if (!hasAnyData) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(112.dp)
          .background(c.secondaryBackground, RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "No activity recorded for this range yet.\nData appears automatically as you watch.",
          fontFamily = InterFontFamily,
          fontSize = 12.sp,
          color = c.textMuted,
          textAlign = TextAlign.Center,
          modifier = Modifier.padding(12.dp),
        )
      }
      return
    }

    val axisTicks = listOf(maxMinutes, maxMinutes * 0.75f, maxMinutes * 0.5f, maxMinutes * 0.25f, 0f)

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .height(164.dp),
      verticalAlignment = Alignment.Bottom,
    ) {
      Column(
        modifier = Modifier
          .width(34.dp)
          .height(142.dp)
          .padding(bottom = 18.dp),
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        axisTicks.forEach { tick ->
          Text(
            text = "${tick.toInt()}m",
            fontFamily = InterFontFamily,
            fontSize = 10.sp,
            color = c.textMuted,
          )
        }
      }

      Column(modifier = Modifier.weight(1f)) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(132.dp),
        ) {
          Canvas(modifier = Modifier.matchParentSize()) {
            val lines = 4
            for (i in 0..lines) {
              val y = size.height * (i.toFloat() / lines)
              drawLine(
                color = c.divider.copy(alpha = 0.65f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1.dp.toPx(),
              )
            }
          }

          Row(
            modifier = Modifier
              .matchParentSize()
              .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.Bottom,
          ) {
            points.forEachIndexed { idx, point ->
              val targetFraction = (point.minutes / maxMinutes).coerceIn(0f, 1f)
              val animatedFrac by animateFloatAsState(
                targetValue = targetFraction,
                animationSpec = tween(durationMillis = if (animate) UnscrollMotion.CHART_MS else 0),
                label = "bar_$idx",
              )
              val isSelected = selectedIndex == idx
              val barColor = when {
                point.minutes <= 0f -> c.interactiveSurface
                point.isImproved -> c.success
                else -> c.warning
              }.let { base ->
                if (selectedIndex != -1 && !isSelected) base.copy(alpha = 0.42f) else base
              }

              Box(
                modifier = Modifier
                  .weight(1f)
                  .height(132.dp)
                  .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                  .clickable {
                    selectedIndex = if (selectedIndex == idx) -1 else idx
                  },
                contentAlignment = Alignment.BottomCenter,
              ) {
                val barHeightDp = (128.dp * animatedFrac).coerceAtLeast(if (point.minutes > 0f) 4.dp else 2.dp)
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(barHeightDp)
                    .background(
                      color = barColor,
                      shape = RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp),
                    ),
                )
              }
            }
          }
        }

        Spacer(Modifier.height(6.dp))

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          val step = when {
            points.size <= 7 -> 1
            points.size <= 16 -> 3
            else -> 6
          }
          points.forEachIndexed { idx, pt ->
            val showLabel = idx % step == 0 || idx == points.lastIndex
            Text(
              text = if (showLabel) pt.label else "",
              fontFamily = InterFontFamily,
              fontSize = 10.sp,
              color = if (selectedIndex == idx) c.textPrimary else c.textMuted,
              maxLines = 1,
            )
          }
        }
      }
    }
  }
}

data class PlatformShareItem(
  val platform: ShortFormPlatform,
  val videos: Int,
  val durationMs: Long,
  val percentage: Int,
)

@Composable
fun PlatformDonutComparison(
  shares: List<PlatformShareItem>,
  showByTime: Boolean,
  totalVideos: Int,
  totalDurationMs: Long,
  useDotMatrix: Boolean = false,
  animate: Boolean = LocalAnimationsEnabled.current,
  modifier: Modifier = Modifier,
) {
  val totalValue = if (showByTime) {
    shares.sumOf { it.durationMs }.toFloat()
  } else {
    shares.sumOf { it.videos }.toFloat()
  }

  BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
    val compact = maxWidth < 320.dp
    if (compact) {
      Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        DonutRing(shares, showByTime, totalValue, totalVideos, totalDurationMs, useDotMatrix, animate)
        DonutLegend(shares, showByTime)
      }
    } else {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        DonutRing(shares, showByTime, totalValue, totalVideos, totalDurationMs, useDotMatrix, animate)
        DonutLegend(shares, showByTime, modifier = Modifier.weight(1f))
      }
    }
  }
}

@Composable
private fun DonutRing(
  shares: List<PlatformShareItem>,
  showByTime: Boolean,
  totalValue: Float,
  totalVideos: Int,
  totalDurationMs: Long,
  useDotMatrix: Boolean,
  animate: Boolean,
) {
  val c = UnscrollThemeTokens.colors
  val sweepProgress by animateFloatAsState(
    targetValue = 1f,
    animationSpec = tween(durationMillis = if (animate) UnscrollMotion.CHART_MS else 0),
    label = "donut_sweep",
  )

  Box(
    modifier = Modifier.size(132.dp),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.matchParentSize()) {
      val stroke = 20.dp.toPx()
      val inset = stroke / 2f
      val arcSize = Size(size.width - stroke, size.height - stroke)
      val topLeft = Offset(inset, inset)

      if (totalValue <= 0f) {
        drawArc(
          color = c.interactiveSurface,
          startAngle = 0f,
          sweepAngle = 360f,
          useCenter = false,
          topLeft = topLeft,
          size = arcSize,
          style = Stroke(width = stroke),
        )
      } else {
        drawArc(
          color = c.interactiveSurface.copy(alpha = 0.4f),
          startAngle = 0f,
          sweepAngle = 360f,
          useCenter = false,
          topLeft = topLeft,
          size = arcSize,
          style = Stroke(width = stroke),
        )
        var startAngle = -90f
        shares.forEach { item ->
          val v = if (showByTime) item.durationMs.toFloat() else item.videos.toFloat()
          if (v > 0f) {
            val sweep = (v / totalValue) * 360f
            drawArc(
              color = item.platform.accentColor,
              startAngle = startAngle,
              sweepAngle = (sweep * sweepProgress).coerceAtLeast(1f),
              useCenter = false,
              topLeft = topLeft,
              size = arcSize,
              style = Stroke(width = stroke, cap = StrokeCap.Butt),
            )
            startAngle += sweep
          }
        }
      }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Text(
        text = if (showByTime) DateUtils.formatDurationMs(totalDurationMs) else totalVideos.toString(),
        fontFamily = if (!showByTime && useDotMatrix) DotoFontFamily else SpaceGroteskFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = if (showByTime) 20.sp else 26.sp,
        color = c.textPrimary,
      )
      Text(
        text = if (showByTime) "Time" else "Videos",
        fontFamily = InterFontFamily,
        fontSize = 12.sp,
        color = c.textSecondary,
      )
    }
  }
}

@Composable
private fun DonutLegend(
  shares: List<PlatformShareItem>,
  showByTime: Boolean,
  modifier: Modifier = Modifier,
) {
  val c = UnscrollThemeTokens.colors
  Column(
    modifier = modifier,
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    shares.forEach { item ->
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier.weight(1f).padding(end = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          PlatformBadge(platform = item.platform, size = 20.dp)
          Text(
            text = item.platform.shortName,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
            color = c.textPrimary,
            maxLines = 1,
          )
        }
        Text(
          text = if (showByTime) {
            "${DateUtils.formatDurationMs(item.durationMs)} (${item.percentage}%)"
          } else {
            "${item.videos} (${item.percentage}%)"
          },
          fontFamily = JetBrainsMonoFontFamily,
          fontSize = 12.sp,
          color = c.textSecondary,
          softWrap = false,
          maxLines = 1,
        )
      }
    }
  }
}
