package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.os.Build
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.data.local.DiagnosticLogEntity
import com.example.data.local.UserPreferences
import com.example.model.PermissionKind
import com.example.model.PermissionStatusItem
import com.example.model.ShortFormPlatform
import com.example.model.TrackingStatus
import com.example.tracking.PermissionChecker
import com.example.tracking.TrackingRuntimeState
import com.example.ui.components.BentoCard
import com.example.ui.components.PlatformBadge
import com.example.ui.components.TrackingStatusBadge
import com.example.ui.components.UnscrollInteractiveButton
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.UnscrollThemeTokens
import com.example.util.DateUtils
import kotlinx.coroutines.launch

@Composable
fun SubScreenScaffold(
  title: String,
  onBack: () -> Unit,
  trailingAction: (@Composable () -> Unit)? = null,
  content: LazyListScope.() -> Unit,
) {
  val c = UnscrollThemeTokens.colors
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
            modifier = Modifier
              .weight(1f)
              .padding(end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            IconButton(
              onClick = onBack,
              modifier = Modifier
                .size(48.dp)
                .testTag("subscreen_back"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = "Back",
                tint = c.textPrimary,
              )
            }
            Spacer(Modifier.width(4.dp))
            Text(
              text = title,
              fontFamily = SpaceGroteskFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 21.sp,
              color = c.textPrimary,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
          }
          if (trailingAction != null) {
            Box(contentAlignment = Alignment.CenterEnd) {
              trailingAction()
            }
          }
        }
      }
      content()
    }
  }
}

@Composable
fun PermissionManagerSubScreen(
  permissions: List<PermissionStatusItem>,
  onRefresh: () -> Unit,
  onOpenSettings: (PermissionKind) -> Unit,
  onBack: () -> Unit,
) {
  val c = UnscrollThemeTokens.colors
  LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { onRefresh() }
  val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
    onRefresh()
  }
  val missingMandatory = permissions.any { it.kind.isMandatory && !it.isGranted }

  SubScreenScaffold(
    title = "Permission Manager",
    onBack = onBack,
    trailingAction = {
      IconButton(onClick = onRefresh, modifier = Modifier.size(48.dp)) {
        Icon(Icons.Outlined.Refresh, contentDescription = "Refresh permissions", tint = c.textSecondary)
      }
    },
  ) {
    if (missingMandatory) {
      item {
        BentoCard(backgroundColor = c.warningSurface) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = c.warning)
            Text(
              text = "Mandatory permissions are missing. Tracking is paused until Usage Access and Accessibility are restored.",
              fontFamily = InterFontFamily,
              fontSize = 13.sp,
              color = c.warning,
              modifier = Modifier.weight(1f),
            )
          }
        }
      }
    }

    items(permissions, key = { it.kind.id }) { item ->
      PermissionSetupCard(
        item = item,
        onEnable = {
          if (item.kind == PermissionKind.NOTIFICATIONS && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
          } else {
            onOpenSettings(item.kind)
          }
        },
      )
    }

    item {
      BentoCard(backgroundColor = c.secondaryBackground) {
        Text(
          text = "Device Troubleshooting",
          fontFamily = SpaceGroteskFontFamily,
          fontWeight = FontWeight.SemiBold,
          fontSize = 14.sp,
          color = c.textPrimary,
        )
        Spacer(Modifier.height(4.dp))
        Text(
          text = "If Android disables Accessibility after a reboot or battery-saver event, disable battery optimization above and pin Unscroll in your recent apps switcher.",
          fontFamily = InterFontFamily,
          fontSize = 12.sp,
          color = c.textSecondary,
        )
      }
    }
  }
}

@Composable
fun TrackingPlatformsSubScreen(
  prefs: UserPreferences,
  trackingState: TrackingRuntimeState,
  onUpdatePrefs: ((UserPreferences) -> UserPreferences) -> Unit,
  onTogglePaused: () -> Unit,
  onOpenDiagnostics: () -> Unit,
  onBack: () -> Unit,
) {
  val c = UnscrollThemeTokens.colors
  val context = LocalContext.current

  SubScreenScaffold(title = "Tracking & Platforms", onBack = onBack) {
    item {
      BentoCard {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(
              text = "Tracking State",
              fontFamily = SpaceGroteskFontFamily,
              fontWeight = FontWeight.SemiBold,
              fontSize = 15.sp,
              color = c.textPrimary,
            )
            Spacer(Modifier.height(4.dp))
            TrackingStatusBadge(status = trackingState.status)
          }
          UnscrollInteractiveButton(
            onClick = onTogglePaused,
            containerColor = c.navSelectedContainer,
            contentColor = c.navSelectedContent,
          ) {
            Text(
              text = if (prefs.trackingPaused) "Resume" else "Pause",
              fontFamily = SpaceGroteskFontFamily,
              fontWeight = FontWeight.SemiBold,
              softWrap = false,
              maxLines = 1,
            )
          }
        }
      }
    }

    item {
      BentoCard {
        Text(
          text = "Monitored Platforms",
          fontFamily = SpaceGroteskFontFamily,
          fontWeight = FontWeight.SemiBold,
          fontSize = 15.sp,
          color = c.textPrimary,
        )
        Spacer(Modifier.height(10.dp))
        ShortFormPlatform.entries.forEach { platform ->
          val installed = PermissionChecker.isPlatformInstalled(context, platform)
          val enabled = prefs.isPlatformMonitored(platform)
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              modifier = Modifier.weight(1f).padding(end = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              PlatformBadge(platform = platform, size = 30.dp)
              Column(modifier = Modifier.weight(1f)) {
                Text(platform.displayName, fontFamily = InterFontFamily, fontWeight = FontWeight.Medium, color = c.textPrimary)
                Text(
                  text = if (installed) "Installed" else "Not installed on device",
                  fontFamily = InterFontFamily,
                  fontSize = 11.sp,
                  color = c.textMuted,
                )
              }
            }
            Switch(
              checked = enabled,
              onCheckedChange = { checked ->
                onUpdatePrefs { cur ->
                  when (platform) {
                    ShortFormPlatform.INSTAGRAM_REELS -> cur.copy(monitorInstagram = checked)
                    ShortFormPlatform.YOUTUBE_SHORTS -> cur.copy(monitorYouTube = checked)
                    ShortFormPlatform.TIKTOK -> cur.copy(monitorTikTok = checked)
                  }
                }
              },
            )
          }
          Spacer(Modifier.height(4.dp))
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
          Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(
              text = "Strict Session Deduplication",
              fontFamily = SpaceGroteskFontFamily,
              fontWeight = FontWeight.SemiBold,
              fontSize = 15.sp,
              color = c.textPrimary,
            )
            Text(
              text = "Requires verified dwell & content change before counting new videos.",
              fontFamily = InterFontFamily,
              fontSize = 12.sp,
              color = c.textSecondary,
            )
          }
          Switch(
            checked = prefs.strictSessionDetection,
            onCheckedChange = { v -> onUpdatePrefs { it.copy(strictSessionDetection = v) } },
          )
        }
      }
    }

    item {
      BentoCard(onClick = onOpenDiagnostics) {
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
            Icon(Icons.Outlined.BugReport, contentDescription = null, tint = c.textPrimary)
            Column {
              Text(
                text = "Live Tracking Diagnostics",
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.SemiBold,
                color = c.textPrimary,
              )
              Text(
                text = "Live feed detection, verification test mode & logs",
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
}

@Composable
fun DiagnosticsSubScreen(
  trackingState: TrackingRuntimeState,
  permissions: List<PermissionStatusItem>,
  logs: List<DiagnosticLogEntity>,
  isTrackingVerified: Boolean = true,
  onRefresh: () -> Unit,
  onRestartTracking: () -> Unit,
  onOpenTestMode: () -> Unit,
  onOpenPermissionManager: () -> Unit,
  onBack: () -> Unit,
) {
  val c = UnscrollThemeTokens.colors
  val context = LocalContext.current
  val usageGranted = permissions.firstOrNull { it.kind == PermissionKind.USAGE_ACCESS }?.isGranted == true
  val a11yGranted = permissions.firstOrNull { it.kind == PermissionKind.ACCESSIBILITY_SERVICE }?.isGranted == true

  val isErrorStatus = trackingState.status == TrackingStatus.PERMISSION_REQUIRED ||
    trackingState.status == TrackingStatus.INTERRUPTED ||
    trackingState.recentTrackingErrors.isNotEmpty()

  val (statusDotColor, statusTitle, statusSubtitle) = when {
    isErrorStatus -> {
      Triple(
        c.warning,
        if (trackingState.status == TrackingStatus.PERMISSION_REQUIRED) "Permissions Required" else "Tracking Interrupted",
        "Short-form tracking cannot run until Accessibility & Foreground Service are active.",
      )
    }
    trackingState.status == TrackingStatus.PLATFORM_UNAVAILABLE -> {
      Triple(c.textMuted, "Platform Unavailable", "No supported short-form video apps are installed or monitored.")
    }
    trackingState.status == TrackingStatus.PAUSED -> {
      Triple(c.achievement, "Tracking Paused", "Monitoring is paused by user preference.")
    }
    !isTrackingVerified -> {
      Triple(
        c.achievement,
        "Verification Needed",
        "App usage was recorded without short-form video detections. Run Tracking Test Mode.",
      )
    }
    else -> {
      Triple(c.success, "Operational & Ready", "All required services are connected and inspecting monitored feeds.")
    }
  }

  SubScreenScaffold(
    title = "Tracking Diagnostics",
    onBack = onBack,
    trailingAction = {
      IconButton(onClick = onRefresh, modifier = Modifier.size(48.dp)) {
        Icon(Icons.Outlined.Refresh, contentDescription = "Refresh diagnostics", tint = c.textSecondary)
      }
    },
  ) {
    item {
      BentoCard(
        backgroundColor = if (isErrorStatus) c.warningSurface else c.cardBackground,
        modifier = Modifier.testTag("diagnostics_status_card"),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Box(
            modifier = Modifier
              .size(12.dp)
              .background(statusDotColor, CircleShape),
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = statusTitle,
              fontFamily = SpaceGroteskFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 16.sp,
              color = c.textPrimary,
            )
            Spacer(Modifier.height(2.dp))
            Text(
              text = statusSubtitle,
              fontFamily = InterFontFamily,
              fontSize = 12.sp,
              color = c.textSecondary,
            )
          }
        }
      }
    }

    item {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        UnscrollInteractiveButton(
          onClick = onOpenTestMode,
          containerColor = c.navSelectedContainer,
          contentColor = c.navSelectedContent,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("open_tracking_test_mode"),
        ) {
          Icon(Icons.Outlined.Science, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text("Run Tracking Test Mode", softWrap = false, maxLines = 1, fontWeight = FontWeight.SemiBold)
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          UnscrollInteractiveButton(
            onClick = onRestartTracking,
            containerColor = c.interactiveSurface,
            contentColor = c.textPrimary,
            modifier = Modifier
              .weight(1f)
              .testTag("restart_tracking_button"),
          ) {
            Icon(Icons.Outlined.RestartAlt, contentDescription = null, tint = c.textPrimary, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Restart Service", fontSize = 12.sp, softWrap = false, maxLines = 1)
          }
          UnscrollInteractiveButton(
            onClick = onOpenPermissionManager,
            containerColor = c.interactiveSurface,
            contentColor = c.textPrimary,
            modifier = Modifier.weight(1f),
          ) {
            Text("Permissions", fontSize = 12.sp, softWrap = false, maxLines = 1)
          }
        }
      }
    }

    item {
      BentoCard {
        Text(
          text = "Service & System Health",
          fontFamily = SpaceGroteskFontFamily,
          fontWeight = FontWeight.SemiBold,
          fontSize = 15.sp,
          color = c.textPrimary,
        )
        Spacer(Modifier.height(6.dp))
        DiagnosticRow("Overall Status", trackingState.status.label)
        DiagnosticRow("Usage Access", if (usageGranted) "Granted" else "Missing")
        DiagnosticRow("Accessibility Setting", if (a11yGranted) "Enabled" else "Missing")
        DiagnosticRow("Accessibility Bound", if (trackingState.isAccessibilityConnected) "Connected" else "Disconnected")
        DiagnosticRow("Foreground Service", if (trackingState.isServiceRunning) "Running" else "Stopped")
        DiagnosticRow("Battery Optimization", if (trackingState.isBatteryUnrestricted) "Unrestricted" else "Restricted (Check)")
        DiagnosticRow("Screen Interactive", if (trackingState.isScreenInteractive) "Yes" else "Off / Locked")
      }
    }

    item {
      BentoCard {
        Text(
          text = "Live Detection Pipeline",
          fontFamily = SpaceGroteskFontFamily,
          fontWeight = FontWeight.SemiBold,
          fontSize = 15.sp,
          color = c.textPrimary,
        )
        Spacer(Modifier.height(6.dp))
        DiagnosticRow("Foreground App", trackingState.currentForegroundAppLabel)
        DiagnosticRow("Detected Platform", trackingState.activePlatform?.displayName ?: "None")
        DiagnosticRow("Feed Interface", trackingState.shortFormInterfaceStatus)
        DiagnosticRow("Session Status", trackingState.sessionStatusLabel)
        DiagnosticRow("Session Duration", DateUtils.formatDurationSeconds(trackingState.currentSessionDurationSec))
        DiagnosticRow(
          "Session Counts",
          "${trackingState.currentSessionVideos} videos · ${trackingState.sessionTransitionCount} trans · ${trackingState.sessionScrollCount} scrolls",
        )
        DiagnosticRow("Last Accessibility Event", trackingState.lastRawEventLabel)
        DiagnosticRow(
          "Last Video Detection",
          if (trackingState.lastDetectionMs > 0L) DateUtils.formatTime(trackingState.lastDetectionMs) else "None yet",
        )
        DiagnosticRow(
          "Last Activity Saved",
          if (trackingState.lastActivitySaveMs > 0L) DateUtils.formatTime(trackingState.lastActivitySaveMs) else "None yet",
        )
        DiagnosticRow("Detector Signal", trackingState.lastReason)
        DiagnosticRow("Last Ignored Reason", trackingState.lastIgnoredReason ?: "None")
      }
    }

    item {
      BentoCard {
        Text(
          text = "Platform Readiness",
          fontFamily = SpaceGroteskFontFamily,
          fontWeight = FontWeight.SemiBold,
          fontSize = 15.sp,
          color = c.textPrimary,
        )
        Spacer(Modifier.height(6.dp))
        ShortFormPlatform.entries.forEach { p ->
          val installed = PermissionChecker.isPlatformInstalled(context, p)
          val lastMs = trackingState.platformLastDetectedMs[p.id] ?: 0L
          val statusStr = when {
            !installed -> "Not Installed"
            lastMs > 0L -> "Verified (${DateUtils.formatTime(lastMs)})"
            else -> "Installed · Idle"
          }
          DiagnosticRow(p.displayName, statusStr)
        }
      }
    }

    if (trackingState.recentTrackingErrors.isNotEmpty()) {
      item {
        BentoCard(backgroundColor = c.warningSurface) {
          Text(
            text = "Recent Tracking Errors",
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            color = c.warning,
          )
          Spacer(Modifier.height(6.dp))
          trackingState.recentTrackingErrors.forEach { err ->
            Text(
              text = "• $err",
              fontFamily = InterFontFamily,
              fontSize = 12.sp,
              color = c.textPrimary,
            )
          }
        }
      }
    }

    item {
      Text(
        text = "Recent Events",
        fontFamily = SpaceGroteskFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        color = c.textPrimary,
      )
    }

    if (logs.isEmpty()) {
      item {
        BentoCard(backgroundColor = c.secondaryBackground) {
          Text("No diagnostic events logged.", fontFamily = InterFontFamily, fontSize = 13.sp, color = c.textSecondary)
        }
      }
    } else {
      items(logs.take(25), key = { it.id }) { log ->
        BentoCard {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = log.source,
              fontFamily = SpaceGroteskFontFamily,
              fontWeight = FontWeight.SemiBold,
              fontSize = 13.sp,
              color = c.textPrimary,
              modifier = Modifier.weight(1f).padding(end = 8.dp),
            )
            Text(
              text = DateUtils.formatTime(log.timestampMs),
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 11.sp,
              color = c.textMuted,
              softWrap = false,
            )
          }
          Spacer(Modifier.height(2.dp))
          Text(
            text = "[${log.level}] ${log.message}",
            fontFamily = InterFontFamily,
            fontSize = 12.sp,
            color = if (log.level == "ERROR" || log.level == "WARN") c.warning else c.textSecondary,
          )
        }
      }
    }
  }
}

@Composable
fun TrackingTestModeSubScreen(
  trackingState: TrackingRuntimeState,
  onStartTest: (ShortFormPlatform) -> Unit,
  onStopTest: () -> Unit,
  onLaunchPlatform: (ShortFormPlatform) -> Unit,
  onBuildDiagnosticReport: suspend () -> String,
  onExportReportUri: (Uri) -> Unit,
  onShowMessage: (String) -> Unit,
  onBack: () -> Unit,
) {
  val c = UnscrollThemeTokens.colors
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var selectedPlatform by remember {
    mutableStateOf(trackingState.testMode?.targetPlatform ?: ShortFormPlatform.INSTAGRAM_REELS)
  }
  val test = trackingState.testMode
  val isInstalled = PermissionChecker.isPlatformInstalled(context, selectedPlatform)

  val exportLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("text/plain"),
  ) { uri ->
    if (uri != null) onExportReportUri(uri)
  }

  SubScreenScaffold(title = "Tracking Test Mode", onBack = onBack) {
    item {
      BentoCard {
        Text(
          text = "Select Platform to Verify",
          fontFamily = SpaceGroteskFontFamily,
          fontWeight = FontWeight.SemiBold,
          fontSize = 15.sp,
          color = c.textPrimary,
        )
        Spacer(Modifier.height(10.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          ShortFormPlatform.entries.forEach { platform ->
            val selected = selectedPlatform == platform
            Box(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(if (selected) c.navSelectedContainer else c.elevatedSurface)
                .clickable {
                  selectedPlatform = platform
                  if (test?.isRunning == true) onStartTest(platform)
                }
                .padding(horizontal = 6.dp, vertical = 12.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = platform.shortName,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                color = if (selected) c.navSelectedContent else c.textSecondary,
                softWrap = false,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
        Spacer(Modifier.height(10.dp))
        Text(
          text = if (isInstalled) {
            "${selectedPlatform.displayName} is installed. Start the test, open ${selectedPlatform.shortName}, enter Reels/Shorts/For You, and watch 2–3 videos."
          } else {
            "${selectedPlatform.displayName} is not installed on this device."
          },
          fontFamily = InterFontFamily,
          fontSize = 12.sp,
          color = if (isInstalled) c.textSecondary else c.warning,
        )
      }
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        val activeForSelected = test?.isRunning == true && test.targetPlatform == selectedPlatform
        UnscrollInteractiveButton(
          onClick = {
            if (activeForSelected) onStopTest() else onStartTest(selectedPlatform)
          },
          containerColor = if (activeForSelected) c.warningSurface else c.navSelectedContainer,
          contentColor = if (activeForSelected) c.warning else c.navSelectedContent,
          modifier = Modifier
            .weight(1f)
            .testTag("test_mode_toggle_button"),
        ) {
          Icon(
            imageVector = if (activeForSelected) Icons.Outlined.Stop else Icons.Outlined.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text(
            text = if (activeForSelected) "Stop Test" else "Start Test",
            softWrap = false,
            maxLines = 1,
            fontWeight = FontWeight.SemiBold,
          )
        }
        UnscrollInteractiveButton(
          onClick = {
            if (test?.isRunning != true) onStartTest(selectedPlatform)
            onLaunchPlatform(selectedPlatform)
          },
          enabled = isInstalled,
          containerColor = c.interactiveSurface,
          contentColor = c.textPrimary,
          modifier = Modifier
            .weight(1f)
            .testTag("test_mode_launch_app"),
        ) {
          Text(
            text = "Open ${selectedPlatform.shortName}",
            softWrap = false,
            maxLines = 1,
            fontSize = 13.sp,
          )
        }
      }
    }

    item {
      val currentTest = test?.takeIf { it.targetPlatform == selectedPlatform }
      BentoCard {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Pipeline Verification",
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            color = c.textPrimary,
          )
          Text(
            text = if (currentTest?.isRunning == true) "Recording" else if (currentTest != null) "Stopped" else "Idle",
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 11.sp,
            color = if (currentTest?.isRunning == true) c.success else c.textMuted,
          )
        }
        Spacer(Modifier.height(10.dp))

        TestStageRow("1. Target App Detected", currentTest?.stageAppDetected == true, "${currentTest?.capturedEventsCount ?: 0} events")
        TestStageRow("2. Short-Form Interface Detected", currentTest?.stageShortFormDetected == true, if (currentTest?.stageShortFormDetected == true) "Matched" else "Waiting")
        TestStageRow("3. Scroll Gesture Received", currentTest?.stageScrollDetected == true, if (currentTest?.stageScrollDetected == true) "Received" else "Swipe next")
        TestStageRow("4. Video Transition Confirmed", currentTest?.stageTransitionDetected == true, if (currentTest?.stageTransitionDetected == true) "Confirmed" else "Pending")
        TestStageRow("5. Videos Counted", (currentTest?.stageVideosCounted ?: 0) > 0, "${currentTest?.stageVideosCounted ?: 0} counted")
        TestStageRow("6. Viewing Duration Measured", (currentTest?.stageDurationSec ?: 0) > 0, "${currentTest?.stageDurationSec ?: 0}s")
        TestStageRow("7. Saved to Local Database", currentTest?.stagePersistedToDb == true, if (currentTest?.stagePersistedToDb == true) "Persisted" else "Waiting")

        if (currentTest != null) {
          Spacer(Modifier.height(10.dp))
          Text(
            text = currentTest.lastDiagnosticDetail,
            fontFamily = InterFontFamily,
            fontSize = 12.sp,
            color = c.textSecondary,
          )
          currentTest.failureStageHint?.let { hint ->
            Spacer(Modifier.height(6.dp))
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .background(c.warningSurface, RoundedCornerShape(10.dp))
                .padding(10.dp),
            ) {
              Text(
                text = "Diagnosis: $hint",
                fontFamily = InterFontFamily,
                fontSize = 12.sp,
                color = c.warning,
              )
            }
          }
        }
      }
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        UnscrollInteractiveButton(
          onClick = {
            scope.launch {
              val report = onBuildDiagnosticReport()
              val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
              cm?.setPrimaryClip(ClipData.newPlainText("Unscroll Diagnostics", report))
              onShowMessage("Privacy-safe diagnostic report copied.")
            }
          },
          containerColor = c.interactiveSurface,
          contentColor = c.textPrimary,
          modifier = Modifier
            .weight(1f)
            .testTag("copy_diagnostic_report"),
        ) {
          Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("Copy Report", fontSize = 12.sp, softWrap = false, maxLines = 1)
        }
        UnscrollInteractiveButton(
          onClick = {
            exportLauncher.launch("unscroll_diagnostics_${DateUtils.todayKey()}.txt")
          },
          containerColor = c.interactiveSurface,
          contentColor = c.textPrimary,
          modifier = Modifier
            .weight(1f)
            .testTag("export_diagnostic_report"),
        ) {
          Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("Export .TXT", fontSize = 12.sp, softWrap = false, maxLines = 1)
        }
      }
    }
  }
}

@Composable
private fun TestStageRow(
  label: String,
  passed: Boolean,
  statusValue: String,
) {
  val c = UnscrollThemeTokens.colors
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 5.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(
      modifier = Modifier.weight(1f).padding(end = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = Icons.Outlined.CheckCircle,
        contentDescription = null,
        tint = if (passed) c.success else c.textMuted,
        modifier = Modifier.size(16.dp),
      )
      Text(
        text = label,
        fontFamily = InterFontFamily,
        fontSize = 13.sp,
        color = if (passed) c.textPrimary else c.textSecondary,
      )
    }
    Text(
      text = statusValue,
      fontFamily = JetBrainsMonoFontFamily,
      fontSize = 11.sp,
      color = if (passed) c.success else c.textMuted,
      softWrap = false,
      maxLines = 1,
    )
  }
}

@Composable
private fun DiagnosticRow(label: String, value: String) {
  val c = UnscrollThemeTokens.colors
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 4.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.Top,
  ) {
    Text(
      text = label,
      fontFamily = InterFontFamily,
      fontSize = 13.sp,
      color = c.textSecondary,
      modifier = Modifier.weight(0.95f).padding(end = 8.dp),
    )
    Text(
      text = value,
      fontFamily = JetBrainsMonoFontFamily,
      fontSize = 12.sp,
      color = c.textPrimary,
      textAlign = TextAlign.End,
      modifier = Modifier.weight(1.05f),
    )
  }
}

@Composable
fun LimitsGoalsSubScreen(
  prefs: UserPreferences,
  onUpdatePrefs: ((UserPreferences) -> UserPreferences) -> Unit,
  onBack: () -> Unit,
) {
  val c = UnscrollThemeTokens.colors
  var goalNote by remember(prefs.personalGoalNote) { mutableStateOf(prefs.personalGoalNote) }

  SubScreenScaffold(title = "Limits & Goals", onBack = onBack) {
    item {
      BentoCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          Text("Daily Video Limit", fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.SemiBold, color = c.textPrimary, modifier = Modifier.weight(1f))
          Text("${prefs.dailyVideoLimit} videos", fontFamily = JetBrainsMonoFontFamily, color = c.textPrimary, softWrap = false)
        }
        Slider(
          value = prefs.dailyVideoLimit.toFloat(),
          onValueChange = { v -> onUpdatePrefs { it.copy(dailyVideoLimit = v.toInt()) } },
          valueRange = 10f..250f,
        )

        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          Text("Daily Time Limit", fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.SemiBold, color = c.textPrimary, modifier = Modifier.weight(1f))
          Text("${prefs.dailyTimeLimitMinutes} min", fontFamily = JetBrainsMonoFontFamily, color = c.textPrimary, softWrap = false)
        }
        Slider(
          value = prefs.dailyTimeLimitMinutes.toFloat(),
          onValueChange = { v -> onUpdatePrefs { it.copy(dailyTimeLimitMinutes = v.toInt()) } },
          valueRange = 10f..240f,
        )

        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          Text("Max Continuous Session", fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.SemiBold, color = c.textPrimary, modifier = Modifier.weight(1f))
          Text("${prefs.maxContinuousSessionMinutes} min", fontFamily = JetBrainsMonoFontFamily, color = c.textPrimary, softWrap = false)
        }
        Slider(
          value = prefs.maxContinuousSessionMinutes.toFloat(),
          onValueChange = { v -> onUpdatePrefs { it.copy(maxContinuousSessionMinutes = v.toInt()) } },
          valueRange = 5f..60f,
        )
      }
    }

    item {
      BentoCard {
        Text("No-Scrolling Schedules", fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = c.textPrimary)
        Spacer(Modifier.height(10.dp))
        ScheduleRow(
          label = "Study Hours",
          windowText = "${DateUtils.formatMinuteOfDay(prefs.studyStartMinute)} – ${DateUtils.formatMinuteOfDay(prefs.studyEndMinute)}",
          enabled = prefs.studyHoursEnabled,
          onToggle = { v -> onUpdatePrefs { it.copy(studyHoursEnabled = v) } },
        )
        ScheduleRow(
          label = "Work Hours",
          windowText = "${DateUtils.formatMinuteOfDay(prefs.workStartMinute)} – ${DateUtils.formatMinuteOfDay(prefs.workEndMinute)}",
          enabled = prefs.workHoursEnabled,
          onToggle = { v -> onUpdatePrefs { it.copy(workHoursEnabled = v) } },
        )
        ScheduleRow(
          label = "Bedtime Restriction",
          windowText = "${DateUtils.formatMinuteOfDay(prefs.bedtimeStartMinute)} – ${DateUtils.formatMinuteOfDay(prefs.bedtimeEndMinute)}",
          enabled = prefs.bedtimeEnabled,
          onToggle = { v -> onUpdatePrefs { it.copy(bedtimeEnabled = v) } },
        )
      }
    }

    item {
      BentoCard {
        OutlinedTextField(
          value = goalNote,
          onValueChange = {
            goalNote = it
            onUpdatePrefs { cur -> cur.copy(personalGoalNote = it) }
          },
          label = { Text("Personal Productivity Goal") },
          modifier = Modifier.fillMaxWidth(),
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = c.textPrimary,
            unfocusedBorderColor = c.divider,
            focusedTextColor = c.textPrimary,
            unfocusedTextColor = c.textPrimary,
          ),
        )
      }
    }
  }
}

@Composable
private fun ScheduleRow(
  label: String,
  windowText: String,
  enabled: Boolean,
  onToggle: (Boolean) -> Unit,
) {
  val c = UnscrollThemeTokens.colors
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 4.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
      Text(label, fontFamily = InterFontFamily, fontWeight = FontWeight.Medium, color = c.textPrimary)
      Text(windowText, fontFamily = InterFontFamily, fontSize = 12.sp, color = c.textSecondary)
    }
    Switch(checked = enabled, onCheckedChange = onToggle)
  }
}
