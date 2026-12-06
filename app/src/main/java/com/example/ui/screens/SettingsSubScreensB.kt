package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.data.local.AccountabilityReportEntity
import com.example.data.local.UserPreferences
import com.example.model.AccentPreset
import com.example.model.CoachIntensity
import com.example.model.CoachPersonality
import com.example.model.ThemeMode
import com.example.ui.components.BentoCard
import com.example.ui.components.DialogPrimaryButton
import com.example.ui.components.DialogSecondaryButton
import com.example.ui.components.UnscrollCharcoalDialog
import com.example.ui.components.UnscrollInteractiveButton
import com.example.ui.components.UnscrollWordmark
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.UnscrollThemeTokens
import com.example.util.DateUtils
import java.io.File

@Composable
fun CoachSettingsSubScreen(
  prefs: UserPreferences,
  onUpdatePrefs: ((UserPreferences) -> UserPreferences) -> Unit,
  onBack: () -> Unit,
) {
  val c = UnscrollThemeTokens.colors
  SubScreenScaffold(title = "Accountability Coach", onBack = onBack) {
    items(CoachPersonality.entries, key = { it.id }) { personality ->
      val selected = prefs.coachPersonality == personality
      BentoCard(
        backgroundColor = if (selected) c.elevatedSurface else c.cardBackground,
        onClick = { onUpdatePrefs { it.copy(coachPersonality = personality) } },
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = personality.displayName,
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            color = c.textPrimary,
          )
          Box(
            modifier = Modifier
              .size(16.dp)
              .background(if (selected) c.textPrimary else c.interactiveSurface, CircleShape),
            contentAlignment = Alignment.Center,
          ) {
            if (selected) Box(Modifier.size(6.dp).background(c.background, CircleShape))
          }
        }
        Spacer(Modifier.height(4.dp))
        Text(personality.description, fontFamily = InterFontFamily, fontSize = 12.sp, color = c.textSecondary)
        Spacer(Modifier.height(8.dp))
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .background(c.secondaryBackground, RoundedCornerShape(10.dp))
            .padding(10.dp),
        ) {
          Text(
            text = "\"${personality.previewMessage}\"",
            fontFamily = InterFontFamily,
            fontSize = 12.sp,
            color = c.textPrimary,
          )
        }
      }
    }

    item {
      BentoCard {
        Text("Coaching Intensity", fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
          CoachIntensity.entries.forEach { intensity ->
            val selected = prefs.coachIntensity == intensity
            Box(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(if (selected) c.navSelectedContainer else c.elevatedSurface)
                .clickable { onUpdatePrefs { it.copy(coachIntensity = intensity) } }
                .padding(vertical = 10.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = intensity.label,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                color = if (selected) c.navSelectedContent else c.textSecondary,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun NotificationsSettingsSubScreen(
  prefs: UserPreferences,
  onUpdatePrefs: ((UserPreferences) -> UserPreferences) -> Unit,
  onPreviewPopup: () -> Unit,
  onBack: () -> Unit,
) {
  val c = UnscrollThemeTokens.colors
  SubScreenScaffold(title = "Notifications", onBack = onBack) {
    item {
      BentoCard {
        ToggleRow("Accountability Notifications", prefs.notificationsEnabled) { v ->
          onUpdatePrefs { it.copy(notificationsEnabled = v) }
        }
        ToggleRow("Real-Time Intervention Popups", prefs.interventionPopupsEnabled) { v ->
          onUpdatePrefs { it.copy(interventionPopupsEnabled = v) }
        }
        Spacer(Modifier.height(10.dp))
        UnscrollInteractiveButton(
          onClick = onPreviewPopup,
          containerColor = c.interactiveSurface,
          contentColor = c.textPrimary,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text("Preview Intervention Popup", fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.SemiBold)
        }
      }
    }

    item {
      BentoCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          Text("Video Count Threshold", fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
          Text("Every ${prefs.videoAlertThreshold}", fontFamily = JetBrainsMonoFontFamily, color = c.textPrimary)
        }
        Slider(
          value = prefs.videoAlertThreshold.toFloat(),
          onValueChange = { v -> onUpdatePrefs { it.copy(videoAlertThreshold = v.toInt()) } },
          valueRange = 10f..100f,
        )

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          Text("Session Alert Threshold", fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
          Text("${prefs.sessionAlertMinutes} min", fontFamily = JetBrainsMonoFontFamily, color = c.textPrimary)
        }
        Slider(
          value = prefs.sessionAlertMinutes.toFloat(),
          onValueChange = { v -> onUpdatePrefs { it.copy(sessionAlertMinutes = v.toInt()) } },
          valueRange = 5f..60f,
        )

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          Text("Notification Cooldown", fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
          Text("${prefs.notificationCooldownMinutes} min", fontFamily = JetBrainsMonoFontFamily, color = c.textPrimary)
        }
        Slider(
          value = prefs.notificationCooldownMinutes.toFloat(),
          onValueChange = { v -> onUpdatePrefs { it.copy(notificationCooldownMinutes = v.toInt()) } },
          valueRange = 5f..60f,
        )
      }
    }

    item {
      BentoCard {
        ToggleRow(
          "Quiet Hours (${DateUtils.formatMinuteOfDay(prefs.quietStartMinute)} – ${DateUtils.formatMinuteOfDay(prefs.quietEndMinute)})",
          prefs.quietHoursEnabled,
        ) { v -> onUpdatePrefs { it.copy(quietHoursEnabled = v) } }
        ToggleRow("Daily Summary Report Alerts", prefs.dailyReportNotifications) { v ->
          onUpdatePrefs { it.copy(dailyReportNotifications = v) }
        }
        ToggleRow("Weekly Summary Report Alerts", prefs.weeklyReportNotifications) { v ->
          onUpdatePrefs { it.copy(weeklyReportNotifications = v) }
        }
      }
    }
  }
}

@Composable
fun AppearanceSettingsSubScreen(
  prefs: UserPreferences,
  onUpdatePrefs: ((UserPreferences) -> UserPreferences) -> Unit,
  onBack: () -> Unit,
) {
  val c = UnscrollThemeTokens.colors
  SubScreenScaffold(title = "Appearance", onBack = onBack) {
    item {
      BentoCard {
        Text("Theme", fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
          ThemeMode.entries.forEach { mode ->
            val selected = prefs.themeMode == mode
            Box(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(if (selected) c.navSelectedContainer else c.elevatedSurface)
                .clickable { onUpdatePrefs { it.copy(themeMode = mode) } }
                .padding(vertical = 10.dp)
                .testTag("theme_mode_${mode.id}"),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = mode.label,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                color = if (selected) c.navSelectedContent else c.textSecondary,
              )
            }
          }
        }
      }
    }

    item {
      BentoCard {
        Text("Accent Preference", fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
          AccentPreset.entries.forEach { preset ->
            val selected = prefs.accentPreset == preset
            Column(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(if (selected) c.interactiveSurface else c.secondaryBackground)
                .clickable { onUpdatePrefs { it.copy(accentPreset = preset) } }
                .padding(vertical = 10.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Box(Modifier.size(14.dp).background(preset.color, CircleShape))
              Spacer(Modifier.height(4.dp))
              Text(
                text = preset.label.split(" ").last(),
                fontFamily = InterFontFamily,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                fontSize = 11.sp,
                color = if (selected) c.textPrimary else c.textSecondary,
              )
            }
          }
        }
      }
    }

    item {
      BentoCard {
        ToggleRow("Dot-Matrix Numeric Counters", prefs.useDotMatrixCounters) { v ->
          onUpdatePrefs { it.copy(useDotMatrixCounters = v) }
        }
        ToggleRow("Smooth Animations", prefs.animationsEnabled) { v ->
          onUpdatePrefs { it.copy(animationsEnabled = v) }
        }
        ToggleRow("Reduced-Motion Mode", prefs.reducedMotion) { v ->
          onUpdatePrefs { it.copy(reducedMotion = v) }
        }
      }
    }
  }
}

@Composable
fun DataPrivacySubScreen(
  prefs: UserPreferences,
  onUpdatePrefs: ((UserPreferences) -> UserPreferences) -> Unit,
  onDeleteToday: () -> Unit,
  onDeleteAll: () -> Unit,
  onResetApp: () -> Unit,
  onBack: () -> Unit,
) {
  val c = UnscrollThemeTokens.colors
  var pendingAction by remember { mutableStateOf<String?>(null) }

  SubScreenScaffold(title = "Data & Privacy", onBack = onBack) {
    item {
      BentoCard {
        Text("100% On-Device Storage", fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = c.textPrimary)
        Spacer(Modifier.height(6.dp))
        Text(
          text = "Unscroll stores all stats in a local SQLite database and DataStore on your phone. There is no internet permission, no account, no telemetry, and no message/video content recording.",
          fontFamily = InterFontFamily,
          fontSize = 13.sp,
          color = c.textSecondary,
        )
      }
    }

    item {
      BentoCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          Text("History Retention", fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
          Text("${prefs.retentionDays} days", fontFamily = JetBrainsMonoFontFamily, color = c.textPrimary)
        }
        Slider(
          value = prefs.retentionDays.toFloat(),
          onValueChange = { v -> onUpdatePrefs { it.copy(retentionDays = v.toInt()) } },
          valueRange = 7f..365f,
        )
      }
    }

    item {
      BentoCard {
        Text("Data Controls", fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
        Spacer(Modifier.height(10.dp))
        UnscrollInteractiveButton(
          onClick = { pendingAction = "today" },
          containerColor = c.interactiveSurface,
          contentColor = c.textPrimary,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text("Delete Today's Activity", fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(8.dp))
        UnscrollInteractiveButton(
          onClick = { pendingAction = "all" },
          containerColor = c.warningSurface,
          contentColor = c.warning,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text("Delete All Recorded Activity", fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(8.dp))
        UnscrollInteractiveButton(
          onClick = { pendingAction = "reset" },
          containerColor = c.warning,
          contentColor = Color.White,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text("Complete App Data Reset", fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.Bold)
        }
      }
    }
  }

  pendingAction?.let { action ->
    UnscrollCharcoalDialog(
      onDismissRequest = { pendingAction = null },
      title = {
        Text(
          text = when (action) {
            "today" -> "Delete today's activity?"
            "all" -> "Delete all activity?"
            else -> "Reset entire app?"
          },
          color = c.textPrimary,
          fontFamily = SpaceGroteskFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 18.sp,
        )
      },
      text = {
        Text(
          text = "This action permanently removes local records and cannot be undone.",
          color = c.textSecondary,
          fontFamily = InterFontFamily,
          fontSize = 14.sp,
        )
      },
      confirmButton = {
        DialogPrimaryButton(
          label = "Confirm",
          isDestructive = true,
          onClick = {
            when (action) {
              "today" -> onDeleteToday()
              "all" -> onDeleteAll()
              else -> onResetApp()
            }
            pendingAction = null
          },
        )
      },
      dismissButton = {
        DialogSecondaryButton(label = "Cancel", onClick = { pendingAction = null })
      },
    )
  }
}

@Composable
fun ExportBackupSubScreen(
  localBackups: List<File>,
  onCreateBackup: () -> Unit,
  onRestoreBackup: (File) -> Unit,
  onExportUri: (Uri, Boolean, Boolean) -> Unit,
  onImportUri: (Uri) -> Unit,
  onBack: () -> Unit,
) {
  val c = UnscrollThemeTokens.colors
  var exportActivity by remember { mutableStateOf(true) }
  var exportSettings by remember { mutableStateOf(true) }

  val exportLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/json"),
  ) { uri ->
    if (uri != null) onExportUri(uri, exportActivity, exportSettings)
  }

  val importLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri ->
    if (uri != null) onImportUri(uri)
  }

  SubScreenScaffold(title = "Export & Backup", onBack = onBack) {
    item {
      BentoCard {
        Text("Export JSON", fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = c.textPrimary)
        Spacer(Modifier.height(10.dp))
        UnscrollInteractiveButton(
          onClick = {
            exportActivity = true
            exportSettings = true
            exportLauncher.launch("unscroll_full_export.json")
          },
          containerColor = c.navSelectedContainer,
          contentColor = c.navSelectedContent,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text("Export Activity & Settings", fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
          UnscrollInteractiveButton(
            onClick = {
              exportActivity = true
              exportSettings = false
              exportLauncher.launch("unscroll_activity.json")
            },
            containerColor = c.interactiveSurface,
            contentColor = c.textPrimary,
            modifier = Modifier.weight(1f),
          ) {
            Text("Activity Only", fontSize = 12.sp, softWrap = false)
          }
          UnscrollInteractiveButton(
            onClick = {
              exportActivity = false
              exportSettings = true
              exportLauncher.launch("unscroll_settings.json")
            },
            containerColor = c.interactiveSurface,
            contentColor = c.textPrimary,
            modifier = Modifier.weight(1f),
          ) {
            Text("Settings Only", fontSize = 12.sp, softWrap = false)
          }
        }
        Spacer(Modifier.height(8.dp))
        UnscrollInteractiveButton(
          onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
          containerColor = c.interactiveSurface,
          contentColor = c.textPrimary,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text("Import Exported JSON", fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.SemiBold)
        }
      }
    }

    item {
      BentoCard {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Local Snapshots", fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
          UnscrollInteractiveButton(
            onClick = onCreateBackup,
            containerColor = c.navSelectedContainer,
            contentColor = c.navSelectedContent,
          ) {
            Text("Create Backup", fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, softWrap = false)
          }
        }
      }
    }

    if (localBackups.isEmpty()) {
      item {
        BentoCard(backgroundColor = c.secondaryBackground) {
          Text("No local backup snapshots created yet.", fontFamily = InterFontFamily, fontSize = 13.sp, color = c.textSecondary)
        }
      }
    } else {
      items(localBackups, key = { it.absolutePath }) { file ->
        BentoCard {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
              Text(file.name, fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = c.textPrimary)
              Text(DateUtils.formatTime(file.lastModified()), fontFamily = InterFontFamily, fontSize = 11.sp, color = c.textMuted)
            }
            UnscrollInteractiveButton(
              onClick = { onRestoreBackup(file) },
              containerColor = c.interactiveSurface,
              contentColor = c.textPrimary,
            ) {
              Text("Restore", fontSize = 12.sp, softWrap = false)
            }
          }
        }
      }
    }
  }
}

@Composable
fun AboutUnscrollSubScreen(onBack: () -> Unit) {
  val c = UnscrollThemeTokens.colors
  SubScreenScaffold(title = "About Unscroll", onBack = onBack) {
    item {
      BentoCard {
        UnscrollWordmark(
          fontSize = 24.sp,
          textColor = c.textPrimary,
          showMatrixMark = true,
          matrixDotSize = 3.dp,
        )
        Spacer(Modifier.height(6.dp))
        Text("Your Attention. Your Control.", fontFamily = InterFontFamily, fontSize = 13.sp, color = c.textSecondary)
        Spacer(Modifier.height(12.dp))
        Text("Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})", fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = c.textMuted)
      }
    }

    item {
      BentoCard {
        Text("Open-Source & License", fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
        Spacer(Modifier.height(6.dp))
        Text(
          text = "Unscroll is built as an open-source, offline, zero-tracker digital wellbeing utility licensed under the MIT License. See the bundled README.md and docs/ directory in the source tree for architecture, permission rationale, and contribution notes.",
          fontFamily = InterFontFamily,
          fontSize = 13.sp,
          lineHeight = 19.sp,
          color = c.textSecondary,
        )
      }
    }

    item {
      BentoCard {
        Text("Acknowledgments", fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
        Spacer(Modifier.height(6.dp))
        Text(
          text = "Built with Jetpack Compose, Material 3, AndroidX Room, DataStore, and Google Fonts (Doto, Space Grotesk, Inter, JetBrains Mono).",
          fontFamily = InterFontFamily,
          fontSize = 13.sp,
          color = c.textSecondary,
        )
      }
    }
  }
}

@Composable
fun ReportsSubScreen(
  reports: List<AccountabilityReportEntity>,
  onGenerateNow: () -> Unit,
  onBack: () -> Unit,
) {
  val c = UnscrollThemeTokens.colors
  SubScreenScaffold(
    title = "Accountability Reports",
    onBack = onBack,
    trailingAction = {
      UnscrollInteractiveButton(
        onClick = onGenerateNow,
        containerColor = c.navSelectedContainer,
        contentColor = c.navSelectedContent,
        shapeCornerRadius = 14.dp,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        modifier = Modifier.testTag("reports_generate_button"),
      ) {
        Text(
          text = "Generate",
          fontFamily = SpaceGroteskFontFamily,
          fontWeight = FontWeight.SemiBold,
          fontSize = 13.sp,
          softWrap = false,
          maxLines = 1,
        )
      }
    },
  ) {
    if (reports.isEmpty()) {
      item {
        BentoCard(backgroundColor = c.secondaryBackground) {
          Text(
            text = "No reports generated yet. Tap Generate to snapshot today's & this week's accountability report, or reports generate automatically at day rollover.",
            fontFamily = InterFontFamily,
            fontSize = 13.sp,
            color = c.textSecondary,
          )
        }
      }
    } else {
      items(reports, key = { "${it.periodType}_${it.periodKey}" }) { report ->
        val isWeekly = report.periodType == "WEEKLY"
        val isUnverified = report.coachSummary.contains("could not be verified", ignoreCase = true)
        val periodTitle = if (isWeekly) {
          "Weekly · ${report.periodKey}"
        } else {
          "Daily · ${DateUtils.formatShortDate(report.periodKey)}"
        }
        BentoCard(
          backgroundColor = if (isUnverified) c.warningSurface else c.cardBackground,
        ) {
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
              Box(
                modifier = Modifier
                  .background(
                    color = if (isWeekly) c.elevatedSurface else c.secondaryBackground,
                    shape = RoundedCornerShape(6.dp),
                  )
                  .padding(horizontal = 7.dp, vertical = 3.dp),
              ) {
                Text(
                  text = if (isWeekly) "WEEK" else "DAY",
                  fontFamily = JetBrainsMonoFontFamily,
                  fontSize = 10.sp,
                  color = c.textSecondary,
                  softWrap = false,
                )
              }
              Text(
                text = periodTitle,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = c.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Text(
              text = "${report.totalVideos} videos",
              fontFamily = JetBrainsMonoFontFamily,
              fontWeight = FontWeight.SemiBold,
              fontSize = 13.sp,
              color = c.textPrimary,
              softWrap = false,
            )
          }

          Spacer(Modifier.height(10.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            ReportMetricPill("Short-Form", DateUtils.formatDurationMs(report.totalShortFormMs), Modifier.weight(1f))
            ReportMetricPill("App Usage", DateUtils.formatDurationMs(report.totalAppUsageMs), Modifier.weight(1f))
          }
          Spacer(Modifier.height(6.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            ReportMetricPill("Sessions", report.sessionsCount.toString(), Modifier.weight(1f))
            ReportMetricPill("Longest", DateUtils.formatDurationSeconds(report.longestSessionSec), Modifier.weight(1f))
          }

          if (report.overBudgetMs > 0L) {
            Spacer(Modifier.height(8.dp))
            Text(
              text = "Over budget: ${DateUtils.formatDurationMs(report.overBudgetMs)}",
              fontFamily = InterFontFamily,
              fontSize = 12.sp,
              color = c.warning,
            )
          }
          Spacer(Modifier.height(10.dp))
          Text(
            text = report.coachSummary,
            fontFamily = InterFontFamily,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            color = if (isUnverified) c.warning else c.textPrimary,
          )
        }
      }
    }
  }
}

@Composable
private fun ReportMetricPill(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  val c = UnscrollThemeTokens.colors
  Column(
    modifier = modifier
      .background(c.secondaryBackground, RoundedCornerShape(10.dp))
      .padding(horizontal = 10.dp, vertical = 7.dp),
  ) {
    Text(
      text = label,
      fontFamily = InterFontFamily,
      fontSize = 11.sp,
      color = c.textMuted,
      maxLines = 1,
    )
    Text(
      text = value,
      fontFamily = JetBrainsMonoFontFamily,
      fontWeight = FontWeight.SemiBold,
      fontSize = 13.sp,
      color = c.textPrimary,
      maxLines = 1,
    )
  }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
  val c = UnscrollThemeTokens.colors
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 4.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      fontFamily = InterFontFamily,
      fontSize = 14.sp,
      color = c.textPrimary,
      modifier = Modifier.weight(1f).padding(end = 8.dp),
    )
    Switch(checked = checked, onCheckedChange = onCheckedChange)
  }
}
