package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockClock
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.TrackChanges
import com.example.model.AntiBypassMode
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.UserPreferences
import com.example.ui.components.BentoCard
import com.example.ui.theme.DotoFontFamily
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.UnscrollThemeTokens

enum class SettingsSection(
  val route: String,
  val title: String,
  val subtitle: String,
  val icon: ImageVector,
) {
  PERMISSION_MANAGER("settings_permissions", "Permission Manager", "Required for accurate tracking", Icons.Outlined.Shield),
  TRACKING_PLATFORMS("settings_tracking", "Tracking & Platforms", "Instagram, YouTube, TikTok", Icons.Outlined.Layers),
  TRACKING_DIAGNOSTICS("settings_diagnostics", "Tracking Diagnostics", "Live pipeline health & Test Mode", Icons.Outlined.BugReport),
  LIMITS_GOALS("settings_limits", "Limits & Goals", "Time, video count, session limit", Icons.Outlined.TrackChanges),
  FRICTION_BLOCKING("settings_friction", "Friction & Blocking", "Feed blocker, opening delay, anti-bypass lock", Icons.Outlined.LockClock),
  ACCOUNTABILITY_COACH("settings_coach", "Accountability Coach", "Strict Mode", Icons.Outlined.MonitorHeart),
  NOTIFICATIONS("settings_notifications", "Notifications", "Reminders, interventions, reports", Icons.Outlined.Notifications),
  APPEARANCE("settings_appearance", "Appearance", "Light, Dark, Nothing style", Icons.Outlined.Palette),
  DATA_PRIVACY("settings_privacy", "Data & Privacy", "On-device only, no account", Icons.Outlined.Lock),
  EXPORT_BACKUP("settings_backup", "Export & Backup", "Save or restore your data", Icons.Outlined.FileUpload),
  ABOUT("settings_about", "About Unscroll", "Open-source, offline, and free", Icons.Outlined.Info),
}

@Composable
fun SettingsScreen(
  prefs: UserPreferences,
  listState: LazyListState = rememberLazyListState(),
  onOpenSection: (SettingsSection) -> Unit,
  onReplayIntro: () -> Unit = {},
) {
  val c = UnscrollThemeTokens.colors
  val sections = SettingsSection.entries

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
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      item {
        Text(
          text = "SETTINGS",
          fontFamily = DotoFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 30.sp,
          letterSpacing = 1.sp,
          color = c.textPrimary,
          modifier = Modifier.padding(bottom = 4.dp),
        )
      }

      items(sections, key = { it.route }) { section ->
        val dynamicSubtitle = when (section) {
          SettingsSection.ACCOUNTABILITY_COACH -> prefs.coachPersonality.displayName
          SettingsSection.FRICTION_BLOCKING -> buildList {
            if (prefs.hardFeedBlockerEnabled) add("Blocker")
            if (prefs.mindfulOpeningDelayEnabled) add("${prefs.openingDelaySeconds}s Delay")
            if (prefs.antiBypassMode != AntiBypassMode.OFF) add(prefs.antiBypassMode.label)
          }.ifEmpty { listOf("All protections off") }.joinToString(" · ")
          else -> section.subtitle
        }
        BentoCard(
          onClick = { onOpenSection(section) },
          contentPadding = 16.dp,
          modifier = Modifier.testTag("settings_item_${section.route}"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Icon(
              imageVector = section.icon,
              contentDescription = section.title,
              tint = c.textPrimary,
              modifier = Modifier.size(23.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = section.title,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                color = c.textPrimary,
              )
              Text(
                text = dynamicSubtitle,
                fontFamily = InterFontFamily,
                fontSize = 13.sp,
                color = c.textSecondary,
              )
            }
            Icon(
              imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
              contentDescription = null,
              tint = c.textSecondary,
              modifier = Modifier.size(20.dp),
            )
          }
        }
      }

      item {
        BentoCard(
          onClick = onReplayIntro,
          contentPadding = 16.dp,
          modifier = Modifier.testTag("settings_item_replay_intro"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Icon(
              imageVector = Icons.Outlined.PlayCircleOutline,
              contentDescription = "Replay Introduction",
              tint = c.textPrimary,
              modifier = Modifier.size(23.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Replay Introduction",
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                color = c.textPrimary,
              )
              Text(
                text = "Revisit the Unscroll walkthrough",
                fontFamily = InterFontFamily,
                fontSize = 13.sp,
                color = c.textSecondary,
              )
            }
            Icon(
              imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
              contentDescription = null,
              tint = c.textSecondary,
              modifier = Modifier.size(20.dp),
            )
          }
        }
      }
    }
  }
}
