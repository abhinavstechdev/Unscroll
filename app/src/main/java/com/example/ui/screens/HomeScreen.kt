package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CenterFocusWeak
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.WarningAmber
import com.example.model.AntiBypassMode
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.UserPreferences
import com.example.model.ShortFormPlatform
import com.example.model.TrackingStatus
import com.example.tracking.TrackingRuntimeState
import com.example.ui.HomeUiState
import com.example.ui.PlatformBreakdownUi
import com.example.ui.components.BentoCard
import com.example.ui.components.CounterDisplayText
import com.example.ui.components.LocalAnimationsEnabled
import com.example.ui.components.MiniActivityBars
import com.example.ui.components.PlatformBadge
import com.example.ui.components.TrackingStatusBadge
import com.example.ui.components.UnscrollProgressBar
import com.example.ui.components.UnscrollWordmark
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.UnscrollThemeTokens
import com.example.util.DateUtils
import com.example.util.FrictionGuard

@Composable
fun HomeScreen(
  uiState: HomeUiState,
  trackingState: TrackingRuntimeState,
  prefs: UserPreferences,
  listState: LazyListState = rememberLazyListState(),
  onOpenSettings: () -> Unit,
  onOpenPermissionManager: () -> Unit,
  onOpenDiagnostics: () -> Unit,
  onOpenPlatformDetail: (ShortFormPlatform) -> Unit,
  onOpenReports: () -> Unit,
  onOpenFriction: () -> Unit = {},
) {
  val c = UnscrollThemeTokens.colors
  val animate = LocalAnimationsEnabled.current
  val isOverLimit = uiState.videosToday > uiState.dailyVideoLimit
  val pct = if (uiState.dailyVideoLimit > 0) {
    ((uiState.videosToday.toFloat() / uiState.dailyVideoLimit) * 100f).toInt()
  } else 0
  val progressFrac = if (uiState.dailyVideoLimit > 0) {
    uiState.videosToday.toFloat() / uiState.dailyVideoLimit
  } else 0f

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
      contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 36.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Header matching reference image
      item {
        Column(modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            UnscrollWordmark(
              fontSize = 25.sp,
              textColor = c.textPrimary,
              showMatrixMark = true,
              matrixDotSize = 3.dp,
            )
            IconButton(
              onClick = onOpenSettings,
              modifier = Modifier
                .size(48.dp)
                .testTag("home_settings_button"),
            ) {
              Icon(
                imageVector = Icons.Outlined.Settings,
                contentDescription = "Open Settings",
                tint = c.textSecondary,
                modifier = Modifier.size(22.dp),
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Your Attention. Your Control.",
              fontFamily = InterFontFamily,
              fontSize = 13.sp,
              color = c.textSecondary,
            )
            TrackingStatusBadge(
              status = trackingState.status,
              modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable {
                  if (trackingState.status == TrackingStatus.PERMISSION_REQUIRED) {
                    onOpenPermissionManager()
                  } else {
                    onOpenDiagnostics()
                  }
                }
                .padding(horizontal = 4.dp, vertical = 2.dp)
                .testTag("home_tracking_status"),
            )
          }
        }
      }

      // Actionable banner if permissions missing, tracking interrupted, or verification mismatch
      if (trackingState.status == TrackingStatus.PERMISSION_REQUIRED ||
        trackingState.status == TrackingStatus.INTERRUPTED ||
        (!uiState.isTrackingVerified && uiState.videosToday == 0)
      ) {
        item {
          BentoCard(
            backgroundColor = c.warningSurface,
            onClick = {
              if (trackingState.status == TrackingStatus.PERMISSION_REQUIRED) {
                onOpenPermissionManager()
              } else {
                onOpenDiagnostics()
              }
            },
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(
                  imageVector = Icons.Outlined.WarningAmber,
                  contentDescription = "Tracking alert",
                  tint = c.warning,
                  modifier = Modifier.size(20.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = when (trackingState.status) {
                      TrackingStatus.PERMISSION_REQUIRED -> "Permissions required to track"
                      TrackingStatus.INTERRUPTED -> "Background tracking interrupted"
                      else -> "Short-form video tracking unverified"
                    },
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = c.warning,
                  )
                  Text(
                    text = if (trackingState.status == TrackingStatus.PERMISSION_REQUIRED ||
                      trackingState.status == TrackingStatus.INTERRUPTED
                    ) {
                      "Tap to restore access and resume detection."
                    } else {
                      "App usage detected without short-form video events. Check Tracking Diagnostics."
                    },
                    fontFamily = InterFontFamily,
                    fontSize = 12.sp,
                    color = c.textSecondary,
                  )
                }
              }
            }
          }
        }
      }

      // Primary Video Counter Card
      item {
        BentoCard(modifier = Modifier.testTag("home_primary_counter_card")) {
          Text(
            text = "Videos Watched Today",
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
            color = c.textPrimary,
          )
          Spacer(Modifier.height(6.dp))
          CounterDisplayText(
            value = uiState.videosToday.toString(),
            useDotMatrix = prefs.useDotMatrixCounters,
            fontSize = 58.sp,
            color = c.textPrimary,
            animateNumber = animate,
          )
          Spacer(Modifier.height(4.dp))
          val deltaText = when {
            !uiState.isTrackingVerified && uiState.videosToday == 0 ->
              "Tracking unverified · Check Tracking Diagnostics"
            isOverLimit -> "↑ +${uiState.videosToday - uiState.dailyVideoLimit} above your goal"
            uiState.videosToday == 0 -> "Within goal · 0 of ${uiState.dailyVideoLimit} used"
            else -> "${uiState.dailyVideoLimit - uiState.videosToday} remaining under your goal"
          }
          val deltaColor = when {
            !uiState.isTrackingVerified && uiState.videosToday == 0 -> c.warning
            isOverLimit -> c.warning
            else -> c.success
          }
          Text(
            text = deltaText,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
            color = deltaColor,
          )
          Spacer(Modifier.height(14.dp))
          UnscrollProgressBar(
            progressFraction = progressFrac,
            fillColor = if (isOverLimit) c.warning else c.success,
            height = 10.dp,
            animate = animate,
          )
          Spacer(Modifier.height(10.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "Daily Limit: ${uiState.dailyVideoLimit} videos",
              fontFamily = InterFontFamily,
              fontSize = 12.sp,
              color = c.textSecondary,
            )
            Text(
              text = "$pct%",
              fontFamily = SpaceGroteskFontFamily,
              fontWeight = FontWeight.SemiBold,
              fontSize = 13.sp,
              color = if (isOverLimit) c.warning else c.textPrimary,
            )
          }
        }
      }

      // Secondary 2x2 Bento Grid
      item {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            SecondaryStatTile(
              icon = Icons.Outlined.Schedule,
              value = DateUtils.formatDurationMs(uiState.scrollingTimeMs),
              label = "Scrolling Time",
              isWarning = false,
              modifier = Modifier.weight(1f),
            )
            val overActive = uiState.overBudgetMs > 0L
            SecondaryStatTile(
              icon = Icons.Outlined.WarningAmber,
              value = DateUtils.formatDurationMs(uiState.overBudgetMs),
              label = "Over Budget",
              isWarning = overActive,
              modifier = Modifier.weight(1f),
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            SecondaryStatTile(
              icon = Icons.Outlined.CenterFocusWeak,
              value = uiState.sessionsCount.toString(),
              label = "Sessions",
              isWarning = false,
              modifier = Modifier.weight(1f),
            )
            SecondaryStatTile(
              icon = Icons.Outlined.HourglassTop,
              value = DateUtils.formatDurationSeconds(uiState.longestSessionSec),
              label = "Longest Session",
              isWarning = false,
              modifier = Modifier.weight(1f),
            )
          }
        }
      }

      // Active Friction & Guard Strip
      if (prefs.hardFeedBlockerEnabled || prefs.mindfulOpeningDelayEnabled || prefs.antiBypassMode != AntiBypassMode.OFF) {
        item {
          BentoCard(
            onClick = onOpenFriction,
            contentPadding = 14.dp,
            modifier = Modifier.testTag("home_friction_status_card"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                modifier = Modifier.weight(1f).padding(end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(
                  imageVector = if (prefs.antiBypassMode != AntiBypassMode.OFF) Icons.Outlined.Lock else Icons.Outlined.Block,
                  contentDescription = "Active protection",
                  tint = if (isOverLimit && prefs.hardFeedBlockerEnabled) c.warning else c.success,
                  modifier = Modifier.size(18.dp),
                )
                val summaryParts = buildList {
                  if (prefs.hardFeedBlockerEnabled) add("Feed Blocker")
                  if (prefs.mindfulOpeningDelayEnabled) add("${prefs.openingDelaySeconds}s Delay")
                  if (prefs.antiBypassMode != AntiBypassMode.OFF) add(prefs.antiBypassMode.label)
                }
                Text(
                  text = summaryParts.joinToString(" · "),
                  fontFamily = SpaceGroteskFontFamily,
                  fontWeight = FontWeight.Medium,
                  fontSize = 13.sp,
                  color = c.textPrimary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              val now = System.currentTimeMillis()
              val blockActive = FrictionGuard.evaluateBlockDecision(
                prefs = prefs,
                goals = emptyList(),
                todayVideos = uiState.videosToday,
                todayShortFormMs = uiState.scrollingTimeMs,
                nowMs = now,
              ) != null
              val rightLabel = when {
                blockActive -> "Blocking"
                prefs.intentionExpiresAtMs > now -> "Intent"
                else -> "Armed"
              }
              Text(
                text = rightLabel,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                color = if (blockActive) c.warning else c.success,
                softWrap = false,
              )
            }
          }
        }
      }

      // Platform Breakdown Section
      item {
        Text(
          text = "Platform Breakdown",
          fontFamily = SpaceGroteskFontFamily,
          fontWeight = FontWeight.SemiBold,
          fontSize = 17.sp,
          color = c.textPrimary,
          modifier = Modifier.padding(top = 4.dp),
        )
      }

      items(uiState.platformBreakdown, key = { it.platform.id }) { item ->
        PlatformBreakdownRowCard(
          item = item,
          onClick = { onOpenPlatformDetail(item.platform) },
        )
      }

      // Additional Dashboard Context (below fold)
      item {
        BentoCard(onClick = onOpenReports) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              modifier = Modifier.weight(1f).padding(end = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Outlined.Psychology,
                contentDescription = "Accountability coach",
                tint = if (uiState.coachFeedback.isPositive) c.success else c.warning,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = "${prefs.coachPersonality.displayName} · ${uiState.coachFeedback.headline}",
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = c.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Icon(
              imageVector = Icons.Outlined.Assessment,
              contentDescription = "View reports",
              tint = c.textSecondary,
              modifier = Modifier.size(18.dp),
            )
          }
          Spacer(Modifier.height(6.dp))
          Text(
            text = uiState.coachFeedback.message,
            fontFamily = InterFontFamily,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            color = c.textSecondary,
          )
        }
      }

      item {
        BentoCard {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column {
              Text(
                text = "Monitored App Usage",
                fontFamily = InterFontFamily,
                fontSize = 12.sp,
                color = c.textMuted,
              )
              Text(
                text = DateUtils.formatDurationMs(uiState.totalAppUsageMs),
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = c.textPrimary,
              )
            }
            Column(horizontalAlignment = Alignment.End) {
              Text(
                text = "Yesterday",
                fontFamily = InterFontFamily,
                fontSize = 12.sp,
                color = c.textMuted,
              )
              Text(
                text = if (uiState.videosYesterday > 0) "${uiState.videosYesterday} videos" else "No history yet",
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                color = c.textSecondary,
              )
            }
          }
        }
      }

      if (uiState.recentSessions.isEmpty()) {
        item {
          BentoCard(backgroundColor = c.secondaryBackground) {
            Text(
              text = "No scrolling sessions recorded today",
              fontFamily = SpaceGroteskFontFamily,
              fontWeight = FontWeight.SemiBold,
              fontSize = 14.sp,
              color = c.textPrimary,
            )
            Spacer(Modifier.height(4.dp))
            Text(
              text = "Tracking begins automatically when you open Instagram Reels, YouTube Shorts, or TikTok. Regular DMs and search are ignored.",
              fontFamily = InterFontFamily,
              fontSize = 12.sp,
              lineHeight = 17.sp,
              color = c.textSecondary,
            )
          }
        }
      } else {
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Recent Sessions",
              fontFamily = SpaceGroteskFontFamily,
              fontWeight = FontWeight.SemiBold,
              fontSize = 15.sp,
              color = c.textPrimary,
            )
            TextButton(onClick = onOpenReports) {
              Text(
                text = "Reports",
                fontFamily = InterFontFamily,
                fontSize = 12.sp,
                color = c.textSecondary,
              )
            }
          }
        }
        items(uiState.recentSessions, key = { it.id }) { session ->
          val platform = ShortFormPlatform.fromId(session.platformId) ?: ShortFormPlatform.INSTAGRAM_REELS
          BentoCard {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                modifier = Modifier.weight(1f).padding(end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                PlatformBadge(platform = platform, size = 28.dp)
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = platform.displayName,
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = c.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = "${DateUtils.formatTime(session.startTimeMs)} · ${session.videosViewed} videos",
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
                fontWeight = FontWeight.Medium,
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
}

@Composable
private fun SecondaryStatTile(
  icon: ImageVector,
  value: String,
  label: String,
  isWarning: Boolean,
  modifier: Modifier = Modifier,
) {
  val c = UnscrollThemeTokens.colors
  BentoCard(
    modifier = modifier,
    backgroundColor = if (isWarning) c.warningSurface else c.cardBackground,
    contentPadding = 16.dp,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = if (isWarning) c.warning else c.textSecondary,
        modifier = Modifier.size(22.dp),
      )
      Column {
        Text(
          text = value,
          fontFamily = SpaceGroteskFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 19.sp,
          color = if (isWarning) c.warning else c.textPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = label,
          fontFamily = InterFontFamily,
          fontSize = 12.sp,
          color = if (isWarning) c.warning.copy(alpha = 0.85f) else c.textSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun PlatformBreakdownRowCard(
  item: PlatformBreakdownUi,
  onClick: () -> Unit,
) {
  val c = UnscrollThemeTokens.colors
  BentoCard(
    onClick = onClick,
    contentPadding = 16.dp,
    modifier = Modifier.testTag("platform_card_${item.platform.id}"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        PlatformBadge(platform = item.platform, size = 38.dp)
        Column {
          Text(
            text = item.platform.displayName,
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            color = c.textPrimary,
          )
          val subtitle = when {
            !item.isMonitored -> "Monitoring disabled"
            !item.isInstalled -> "App not installed on device"
            else -> "${item.videosViewed} videos · ${DateUtils.formatDurationMs(item.shortFormTimeMs)}"
          }
          Text(
            text = subtitle,
            fontFamily = InterFontFamily,
            fontSize = 13.sp,
            color = c.textSecondary,
          )
        }
      }
      MiniActivityBars(
        values = item.sparkline,
        accentColor = if (item.isMonitored && item.isInstalled) item.platform.accentColor else c.textMuted,
      )
    }
  }
}
