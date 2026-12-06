package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.DailyPlatformStatEntity
import com.example.data.local.GoalEntity
import com.example.data.local.HourlyStatEntity
import com.example.data.local.ScrollingSessionEntity
import com.example.data.local.UserPreferences
import com.example.model.ShortFormPlatform
import com.example.tracking.TrackingRuntimeState
import com.example.ui.PlatformBreakdownUi
import com.example.ui.components.BarChartPoint
import com.example.ui.components.BentoCard
import com.example.ui.components.CounterDisplayText
import com.example.ui.components.InteractiveActivityBarChart
import com.example.ui.components.PlatformBadge
import com.example.ui.components.TrackingStatusBadge
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.UnscrollThemeTokens
import com.example.util.DateUtils

@Composable
fun PlatformDetailScreen(
  platform: ShortFormPlatform,
  breakdown: PlatformBreakdownUi,
  hourlyStats: List<HourlyStatEntity>,
  historicalStats: List<DailyPlatformStatEntity>,
  sessions: List<ScrollingSessionEntity>,
  goals: List<GoalEntity>,
  prefs: UserPreferences,
  trackingState: TrackingRuntimeState,
  onBack: () -> Unit,
  onToggleMonitoring: (Boolean) -> Unit,
) {
  val c = UnscrollThemeTokens.colors
  val platformHourly = hourlyStats.filter { it.platformId == platform.id }
  val barPoints = (6..23).map { h ->
    val row = platformHourly.firstOrNull { it.hour == h }
    BarChartPoint(
      label = DateUtils.formatHourLabel(h),
      fullLabel = "${DateUtils.formatHourLabel(h)} – ${DateUtils.formatHourLabel(h + 1)}",
      minutes = (row?.shortFormTimeMs ?: 0L) / 60_000f,
      videos = row?.videosViewed ?: 0,
    )
  }

  val platformHistory = historicalStats
    .filter { it.platformId == platform.id }
    .sortedByDescending { it.dateKey }

  val platformSessions = sessions.filter { it.platformId == platform.id }
  val platformGoals = goals.filter { it.platformId == platform.id }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(c.background),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 600.dp),
      contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 36.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            modifier = Modifier.weight(1f).padding(end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            IconButton(
              onClick = onBack,
              modifier = Modifier
                .size(48.dp)
                .testTag("platform_detail_back"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = "Back",
                tint = c.textPrimary,
              )
            }
            Spacer(Modifier.width(4.dp))
            PlatformBadge(platform = platform, size = 32.dp)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = platform.displayName,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 21.sp,
                color = c.textPrimary,
              )
              Text(
                text = when {
                  !breakdown.isInstalled -> "Not installed on this device"
                  !breakdown.isMonitored -> "Monitoring paused for this platform"
                  else -> "Active monitoring"
                },
                fontFamily = InterFontFamily,
                fontSize = 12.sp,
                color = c.textSecondary,
              )
            }
          }
          TrackingStatusBadge(status = trackingState.status)
        }
      }

      item {
        BentoCard {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column {
              Text(
                text = "Videos Viewed Today",
                fontFamily = InterFontFamily,
                fontSize = 13.sp,
                color = c.textSecondary,
              )
              CounterDisplayText(
                value = breakdown.videosViewed.toString(),
                useDotMatrix = prefs.useDotMatrixCounters,
                fontSize = 48.sp,
                animateNumber = com.example.ui.components.LocalAnimationsEnabled.current,
              )
            }
            Column(horizontalAlignment = Alignment.End) {
              Text(
                text = "Monitor ${platform.shortName}",
                fontFamily = InterFontFamily,
                fontSize = 12.sp,
                color = c.textSecondary,
              )
              Switch(
                checked = breakdown.isMonitored,
                onCheckedChange = onToggleMonitoring,
              )
            }
          }
        }
      }

      item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            DetailStatBox("Short-Form Time", DateUtils.formatDurationMs(breakdown.shortFormTimeMs), Modifier.weight(1f))
            DetailStatBox("Total App Time", DateUtils.formatDurationMs(breakdown.totalAppUsageMs), Modifier.weight(1f))
          }
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            DetailStatBox("Scroll Actions", breakdown.scrollActions.toString(), Modifier.weight(1f))
            DetailStatBox("Avg / Video", "${breakdown.avgSecPerVideo}s", Modifier.weight(1f))
          }
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            DetailStatBox("Sessions", breakdown.sessionsCount.toString(), Modifier.weight(1f))
            DetailStatBox("Longest Session", DateUtils.formatDurationSeconds(breakdown.longestSessionSec), Modifier.weight(1f))
          }
        }
      }

      item {
        BentoCard {
          Text(
            text = "Hourly Activity Today",
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            color = c.textPrimary,
          )
          Spacer(Modifier.height(12.dp))
          InteractiveActivityBarChart(
            points = barPoints,
            animate = com.example.ui.components.LocalAnimationsEnabled.current,
          )
        }
      }

      if (platformGoals.isNotEmpty()) {
        item {
          Text(
            text = "Platform Goals",
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            color = c.textPrimary,
          )
        }
        items(platformGoals, key = { it.id }) { goal ->
          BentoCard {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(goal.title, fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
              Text("≤ ${goal.targetValue}", fontFamily = JetBrainsMonoFontFamily, color = c.textSecondary)
            }
          }
        }
      }

      item {
        BentoCard {
          Text(
            text = "Notification Thresholds",
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            color = c.textPrimary,
          )
          Spacer(Modifier.height(6.dp))
          Text(
            text = "Milestone alert every ${prefs.videoAlertThreshold} videos · Continuous session alert at ${prefs.sessionAlertMinutes}m · Cooldown ${prefs.notificationCooldownMinutes}m",
            fontFamily = InterFontFamily,
            fontSize = 13.sp,
            color = c.textSecondary,
          )
        }
      }

      item {
        Text(
          text = "Historical Activity",
          fontFamily = SpaceGroteskFontFamily,
          fontWeight = FontWeight.SemiBold,
          fontSize = 16.sp,
          color = c.textPrimary,
        )
      }

      if (platformHistory.isEmpty()) {
        item {
          BentoCard(backgroundColor = c.secondaryBackground) {
            Text(
              text = "No historical days recorded for ${platform.displayName} yet.",
              fontFamily = InterFontFamily,
              fontSize = 13.sp,
              color = c.textSecondary,
            )
          }
        }
      } else {
        items(platformHistory, key = { "${it.dateKey}_${it.platformId}" }) { row ->
          BentoCard {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = DateUtils.formatShortDate(row.dateKey),
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.SemiBold,
                color = c.textPrimary,
                modifier = Modifier.weight(1f).padding(end = 8.dp),
              )
              Text(
                text = "${row.videosViewed} videos · ${DateUtils.formatDurationMs(row.shortFormTimeMs)}",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 13.sp,
                color = c.textSecondary,
                softWrap = false,
              )
            }
          }
        }
      }

      if (platformSessions.isNotEmpty()) {
        item {
          Text(
            text = "Recent ${platform.shortName} Sessions",
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            color = c.textPrimary,
          )
        }
        items(platformSessions.take(10), key = { it.id }) { session ->
          BentoCard {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = "${DateUtils.formatShortDate(session.dateKey)} · ${DateUtils.formatTime(session.startTimeMs)}",
                fontFamily = InterFontFamily,
                fontSize = 13.sp,
                color = c.textPrimary,
              )
              Text(
                text = "${session.videosViewed} videos · ${DateUtils.formatDurationSeconds(session.durationSec)}",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 13.sp,
                color = if (session.exceededBudget) c.warning else c.textSecondary,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun DetailStatBox(label: String, value: String, modifier: Modifier = Modifier) {
  val c = UnscrollThemeTokens.colors
  BentoCard(modifier = modifier) {
    Text(label, fontFamily = InterFontFamily, fontSize = 12.sp, color = c.textMuted)
    Spacer(Modifier.height(4.dp))
    Text(value, fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = c.textPrimary)
  }
}
