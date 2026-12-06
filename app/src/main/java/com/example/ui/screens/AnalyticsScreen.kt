package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.coach.AccountabilityCoachEngine
import com.example.data.local.UserPreferences
import com.example.model.ShortFormPlatform
import com.example.ui.AnalyticsRange
import com.example.ui.AnalyticsUiState
import com.example.ui.components.BentoCard
import com.example.ui.components.DialogPrimaryButton
import com.example.ui.components.DialogSecondaryButton
import com.example.ui.components.InteractiveActivityBarChart
import com.example.ui.components.LocalAnimationsEnabled
import com.example.ui.components.PlatformBadge
import com.example.ui.components.PlatformDonutComparison
import com.example.ui.components.UnscrollCharcoalDialog
import com.example.ui.components.UnscrollInteractiveButton
import com.example.ui.components.UnscrollMotion
import com.example.ui.theme.DotoFontFamily
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.UnscrollThemeTokens
import com.example.util.DateUtils

@Composable
fun AnalyticsScreen(
  uiState: AnalyticsUiState,
  prefs: UserPreferences,
  listState: LazyListState = rememberLazyListState(),
  onSelectRange: (AnalyticsRange) -> Unit,
  onSelectCustomRange: (String, String) -> Unit,
  onToggleDonutMetric: () -> Unit,
  onOpenDiagnostics: () -> Unit = {},
) {
  val c = UnscrollThemeTokens.colors
  val animate = LocalAnimationsEnabled.current
  var showCustomRangeDialog by remember { mutableStateOf(false) }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(c.background),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      state = listState,
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 600.dp),
      contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 36.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "ANALYTICS",
            fontFamily = DotoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 30.sp,
            letterSpacing = 1.sp,
            color = c.textPrimary,
            modifier = Modifier.weight(1f),
          )
          IconButton(
            onClick = { showCustomRangeDialog = true },
            modifier = Modifier
              .size(48.dp)
              .testTag("analytics_custom_range_button"),
          ) {
            Icon(
              imageVector = Icons.Outlined.CalendarToday,
              contentDescription = "Yesterday or custom range",
              tint = if (uiState.selectedRange == AnalyticsRange.YESTERDAY || uiState.selectedRange == AnalyticsRange.CUSTOM) {
                c.textPrimary
              } else {
                c.textSecondary
              },
              modifier = Modifier.size(20.dp),
            )
          }
        }
      }

      if (!uiState.isTrackingVerified && uiState.totalVideos == 0) {
        item {
          BentoCard(
            backgroundColor = c.warningSurface,
            onClick = onOpenDiagnostics,
            modifier = Modifier.testTag("analytics_unverified_banner"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = c.warning, modifier = Modifier.size(20.dp))
              Text(
                text = AccountabilityCoachEngine.UNVERIFIED_TRACKING_MESSAGE,
                fontFamily = InterFontFamily,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = c.warning,
                modifier = Modifier.weight(1f),
              )
            }
          }
        }
      }

      // Borderless filter pills matching reference image: Today | 7 Days | 30 Days
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          listOf(AnalyticsRange.TODAY, AnalyticsRange.SEVEN_DAYS, AnalyticsRange.THIRTY_DAYS).forEach { range ->
            val selected = uiState.selectedRange == range
            val pillBg by animateColorAsState(
              targetValue = if (selected) c.navSelectedContainer else c.cardBackground,
              animationSpec = tween(if (animate) UnscrollMotion.TAB_MS else 0),
              label = "pill_bg_${range.name}",
            )
            val pillFg by animateColorAsState(
              targetValue = if (selected) c.navSelectedContent else c.textSecondary,
              animationSpec = tween(if (animate) UnscrollMotion.TAB_MS else 0),
              label = "pill_fg_${range.name}",
            )
            Box(
              modifier = Modifier
                .weight(1f)
                .heightIn(min = 44.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(pillBg)
                .clickable { onSelectRange(range) }
                .padding(horizontal = 6.dp)
                .testTag("filter_${range.name.lowercase()}"),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = range.label,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = pillFg,
                softWrap = false,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
        if (uiState.selectedRange == AnalyticsRange.YESTERDAY || uiState.selectedRange == AnalyticsRange.CUSTOM) {
          Spacer(Modifier.height(8.dp))
          Text(
            text = if (uiState.selectedRange == AnalyticsRange.YESTERDAY) {
              "Viewing: Yesterday (${DateUtils.formatShortDate(uiState.customStartKey)})"
            } else {
              "Viewing: ${DateUtils.formatShortDate(uiState.customStartKey)} – ${DateUtils.formatShortDate(uiState.customEndKey)}"
            },
            fontFamily = InterFontFamily,
            fontSize = 12.sp,
            color = c.textSecondary,
          )
        }
      }

      // Total Time + Interactive Bar Chart Card
      item {
        BentoCard {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
          ) {
            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
              Text(
                text = "Total Time",
                fontFamily = InterFontFamily,
                fontSize = 13.sp,
                color = c.textSecondary,
              )
              Spacer(Modifier.height(4.dp))
              Text(
                text = DateUtils.formatDurationMs(uiState.totalShortFormMs),
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 28.sp,
                color = c.textPrimary,
              )
              Spacer(Modifier.height(2.dp))
              val compText = when (val pct = uiState.comparisonPercent) {
                null -> "Need previous period data for comparison"
                in 1..Int.MAX_VALUE -> "↑ +$pct% vs previous period"
                in Int.MIN_VALUE..-1 -> "↓ ${-pct}% less vs previous period"
                else -> "Even with previous period"
              }
              val compColor = when {
                uiState.comparisonPercent == null -> c.textMuted
                uiState.comparisonPercent > 0 -> c.warning
                else -> c.success
              }
              Text(
                text = compText,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                color = compColor,
              )
            }
            Icon(
              imageVector = Icons.Outlined.BarChart,
              contentDescription = "Activity chart",
              tint = c.textMuted,
              modifier = Modifier.size(30.dp),
            )
          }

          Spacer(Modifier.height(14.dp))
          InteractiveActivityBarChart(
            points = uiState.barPoints,
            animate = animate,
          )
        }
      }

      // Platform Comparison Donut Card
      item {
        BentoCard {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Platform Comparison",
              fontFamily = SpaceGroteskFontFamily,
              fontWeight = FontWeight.SemiBold,
              fontSize = 16.sp,
              color = c.textPrimary,
              modifier = Modifier.weight(1f).padding(end = 8.dp),
            )
            TextButton(
              onClick = onToggleDonutMetric,
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("toggle_donut_metric"),
            ) {
              Text(
                text = if (uiState.showDonutByTime) "Show Videos" else "Show Time",
                fontFamily = InterFontFamily,
                fontSize = 12.sp,
                color = c.textSecondary,
                softWrap = false,
                maxLines = 1,
              )
            }
          }
          Spacer(Modifier.height(10.dp))
          PlatformDonutComparison(
            shares = uiState.platformShares,
            showByTime = uiState.showDonutByTime,
            totalVideos = uiState.totalVideos,
            totalDurationMs = uiState.totalShortFormMs,
            useDotMatrix = false,
            animate = animate,
          )
        }
      }

      // Peak Scrolling Time Card (full width)
      item {
        BentoCard(modifier = Modifier.fillMaxWidth().testTag("analytics_peak_card")) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Box(
              modifier = Modifier
                .size(40.dp)
                .background(c.elevatedSurface, RoundedCornerShape(12.dp)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Outlined.Schedule,
                contentDescription = "Peak scrolling time",
                tint = c.textSecondary,
                modifier = Modifier.size(22.dp),
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Peak Scrolling Time",
                fontFamily = InterFontFamily,
                fontSize = 13.sp,
                color = c.textSecondary,
              )
              Text(
                text = uiState.peakPeriodLabel,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = c.textPrimary,
              )
              if (uiState.peakPeriodVideos > 0) {
                Text(
                  text = "(${uiState.peakPeriodVideos} videos)",
                  fontFamily = InterFontFamily,
                  fontSize = 13.sp,
                  color = c.textSecondary,
                )
              }
            }
          }
        }
      }

      // Additional Analytics Summary Bento Grid
      item {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            MetricMiniCard(
              label = "App vs Short-Form",
              value = "${DateUtils.formatDurationMs(uiState.totalAppUsageMs)} / ${DateUtils.formatDurationMs(uiState.totalShortFormMs)}",
              modifier = Modifier.weight(1f),
            )
            MetricMiniCard(
              label = "Avg / Video",
              value = if (uiState.avgSecPerVideo > 0) "${uiState.avgSecPerVideo}s" else "0s",
              modifier = Modifier.weight(1f),
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            MetricMiniCard(
              label = "Sessions / Longest",
              value = "${uiState.sessionsCount} · ${DateUtils.formatDurationSeconds(uiState.longestSessionSec)}",
              modifier = Modifier.weight(1f),
            )
            MetricMiniCard(
              label = if (uiState.timeSavedMs != null) "Time Saved" else "Top Platform",
              value = uiState.timeSavedMs?.let { DateUtils.formatDurationMs(it) }
                ?: (uiState.mostFrequentPlatform?.shortName ?: "None"),
              highlightPositive = uiState.timeSavedMs != null,
              modifier = Modifier.weight(1f),
            )
          }
        }
      }

      if (uiState.sessions.isNotEmpty()) {
        item {
          Text(
            text = "Session History",
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            color = c.textPrimary,
          )
        }
        items(uiState.sessions.take(15), key = { it.id }) { session ->
          val platform = ShortFormPlatform.fromId(session.platformId) ?: ShortFormPlatform.INSTAGRAM_REELS
          BentoCard {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                modifier = Modifier.weight(1f).padding(end = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                PlatformBadge(platform = platform, size = 26.dp)
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "${platform.displayName} · ${DateUtils.formatShortDate(session.dateKey)}",
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = c.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = "${DateUtils.formatTime(session.startTimeMs)} · ${session.videosViewed} videos · ${session.scrollActions} scrolls",
                    fontFamily = InterFontFamily,
                    fontSize = 12.sp,
                    color = c.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
              Text(
                text = DateUtils.formatDurationSeconds(session.durationSec),
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 13.sp,
                color = if (session.exceededBudget) c.warning else c.textPrimary,
                softWrap = false,
                maxLines = 1,
              )
            }
          }
        }
      }
    }
  }

  if (showCustomRangeDialog) {
    var customDays by remember { mutableIntStateOf(14) }
    UnscrollCharcoalDialog(
      onDismissRequest = { showCustomRangeDialog = false },
      title = {
        Text(
          text = "Select Date Range",
          fontFamily = SpaceGroteskFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 18.sp,
          color = c.textPrimary,
        )
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          UnscrollInteractiveButton(
            onClick = {
              onSelectRange(AnalyticsRange.YESTERDAY)
              showCustomRangeDialog = false
            },
            containerColor = c.interactiveSurface,
            contentColor = c.textPrimary,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text("Yesterday", fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.SemiBold, softWrap = false)
          }
          Text(
            text = "Or pick a custom rolling window:",
            fontFamily = InterFontFamily,
            fontSize = 13.sp,
            color = c.textSecondary,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf(3, 14, 21, 60).forEach { days ->
              val selected = customDays == days
              UnscrollInteractiveButton(
                onClick = { customDays = days },
                containerColor = if (selected) c.navSelectedContainer else c.elevatedSurface,
                contentColor = if (selected) c.navSelectedContent else c.textSecondary,
                contentPadding = PaddingValues(horizontal = 4.dp),
                modifier = Modifier.weight(1f),
              ) {
                Text("${days}d", fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.SemiBold, softWrap = false)
              }
            }
          }
        }
      },
      confirmButton = {
        DialogPrimaryButton(
          label = "Apply ${customDays}d",
          onClick = {
            onSelectCustomRange(DateUtils.dateKeyDaysAgo(customDays - 1), DateUtils.todayKey())
            showCustomRangeDialog = false
          },
        )
      },
      dismissButton = {
        DialogSecondaryButton(
          label = "Cancel",
          onClick = { showCustomRangeDialog = false },
        )
      },
    )
  }
}

@Composable
private fun MetricMiniCard(
  label: String,
  value: String,
  highlightPositive: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val c = UnscrollThemeTokens.colors
  BentoCard(modifier = modifier, contentPadding = 16.dp) {
    Text(
      text = label,
      fontFamily = InterFontFamily,
      fontSize = 12.sp,
      color = c.textMuted,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Spacer(Modifier.height(4.dp))
    Text(
      text = value,
      fontFamily = SpaceGroteskFontFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 16.sp,
      color = if (highlightPositive) c.success else c.textPrimary,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}
