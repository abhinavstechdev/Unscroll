package com.example

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.example.coach.CoachFeedback
import com.example.data.local.AccountabilityReportEntity
import com.example.data.local.GoalEntity
import com.example.data.local.UserPreferences
import com.example.model.AntiBypassMode
import com.example.model.CoachPersonality
import com.example.model.GoalType
import com.example.model.OpeningDelayMode
import com.example.model.PermissionKind
import com.example.model.PermissionStatusItem
import com.example.model.ShortFormPlatform
import com.example.model.ThemeMode
import com.example.model.TrackingStatus
import com.example.tracking.HardBlockPayload
import com.example.tracking.HardFeedBlockCard
import com.example.tracking.MindfulDelayPayload
import com.example.tracking.MindfulOpeningDelayCard
import com.example.tracking.TrackingRuntimeState
import com.example.tracking.TrackingTestState
import com.example.ui.AnalyticsRange
import com.example.ui.AnalyticsUiState
import com.example.ui.BottomNavDestination
import com.example.ui.DayGoalStatus
import com.example.ui.GoalsUiState
import com.example.ui.HomeUiState
import com.example.ui.PlatformBreakdownUi
import com.example.ui.UnscrollBottomBar
import com.example.ui.WeekDayProgressUi
import com.example.ui.components.BarChartPoint
import com.example.ui.components.PlatformShareItem
import com.example.ui.components.ProvideMotionSettings
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.FrictionBlockingSubScreen
import com.example.ui.screens.GoalsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.IntroExperienceScreen
import com.example.ui.screens.PermissionOnboardingScreen
import com.example.ui.screens.ReportsSubScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TrackingTestModeSubScreen
import com.example.ui.theme.UnscrollTheme
import com.example.util.FrictionGuard
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
class ScreenshotCaptureTest {

  @get:Rule
  val composeTestRule = createAndroidComposeRule<ComponentActivity>()

  private fun outDir(): File {
    val cwd = File(System.getProperty("user.dir") ?: ".").absoluteFile
    val root = if (cwd.name == "app") cwd.parentFile else cwd
    return File(root, "docs/screenshots").apply { mkdirs() }
  }

  private fun captureCurrentDecor(fileName: String) {
    composeTestRule.waitForIdle()
    val bitmap = composeTestRule.runOnUiThread {
      val rootView = composeTestRule.activity.window.decorView
      val w = rootView.width.coerceAtLeast(1233)
      val h = rootView.height.coerceAtLeast(2745)
      val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
      val canvas = Canvas(bmp)
      rootView.draw(canvas)
      bmp
    }
    val outFile = File(outDir(), fileName)
    FileOutputStream(outFile).use { stream ->
      bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
    }
  }

  private val samplePrefs = UserPreferences(
    themeMode = ThemeMode.DARK,
    reducedMotion = true,
    dailyVideoLimit = 50,
    dailyTimeLimitMinutes = 60,
    maxContinuousSessionMinutes = 15,
    hardFeedBlockerEnabled = true,
    blockOnDailyLimit = true,
    blockOnSchedules = true,
    mindfulOpeningDelayEnabled = true,
    openingDelaySeconds = 6,
    openingDelayMode = OpeningDelayMode.BOTH,
    antiBypassMode = AntiBypassMode.PIN,
    antiBypassPinHash = FrictionGuard.hashPin("1234"),
    coachPersonality = CoachPersonality.DIRECT,
  )

  private val sampleRuntime = TrackingRuntimeState(
    status = TrackingStatus.ACTIVE,
    isServiceRunning = true,
    isAccessibilityConnected = true,
    isBatteryUnrestricted = true,
    currentForegroundAppLabel = "Unscroll",
    shortFormInterfaceStatus = "Standby",
    sessionStatusLabel = "Idle",
  )

  @Test
  fun `capture all readme screenshots`() {
    val homeState = HomeUiState(
      videosToday = 34,
      dailyVideoLimit = 50,
      scrollingTimeMs = 42 * 60_000L,
      overBudgetMs = 0L,
      sessionsCount = 5,
      longestSessionSec = 14 * 60 + 20,
      totalAppUsageMs = 58 * 60_000L,
      videosYesterday = 48,
      isTrackingVerified = true,
      platformBreakdown = listOf(
        PlatformBreakdownUi(
          platform = ShortFormPlatform.INSTAGRAM_REELS,
          isInstalled = true,
          isMonitored = true,
          videosViewed = 19,
          shortFormTimeMs = 24 * 60_000L,
          totalAppUsageMs = 34 * 60_000L,
          scrollActions = 22,
          sessionsCount = 3,
          longestSessionSec = 860,
          avgSecPerVideo = 75,
          sparkline = listOf(0.2f, 0.4f, 0.7f, 0.5f, 0.9f, 0.6f, 0.3f),
        ),
        PlatformBreakdownUi(
          platform = ShortFormPlatform.YOUTUBE_SHORTS,
          isInstalled = true,
          isMonitored = true,
          videosViewed = 11,
          shortFormTimeMs = 13 * 60_000L,
          totalAppUsageMs = 18 * 60_000L,
          scrollActions = 13,
          sessionsCount = 1,
          longestSessionSec = 780,
          avgSecPerVideo = 70,
          sparkline = listOf(0.1f, 0.3f, 0.6f, 0.4f, 0.5f, 0.2f, 0.1f),
        ),
        PlatformBreakdownUi(
          platform = ShortFormPlatform.TIKTOK,
          isInstalled = true,
          isMonitored = true,
          videosViewed = 4,
          shortFormTimeMs = 5 * 60_000L,
          totalAppUsageMs = 6 * 60_000L,
          scrollActions = 5,
          sessionsCount = 1,
          longestSessionSec = 300,
          avgSecPerVideo = 75,
          sparkline = listOf(0.0f, 0.2f, 0.3f, 0.1f, 0.2f, 0.0f, 0.1f),
        ),
      ),
      coachFeedback = CoachFeedback(
        headline = "29% below yesterday",
        message = "34 / 50 videos used (42m / 60m). Well within your daily budget.",
        isPositive = true,
      ),
    )

    val analyticsState = AnalyticsUiState(
      selectedRange = AnalyticsRange.TODAY,
      totalShortFormMs = 42 * 60_000L,
      totalAppUsageMs = 58 * 60_000L,
      totalVideos = 34,
      isTrackingVerified = true,
      comparisonPercent = -29,
      barPoints = listOf(
        BarChartPoint("6AM", "6AM – 7AM", 0f, 0),
        BarChartPoint("8AM", "8AM – 9AM", 4f, 3),
        BarChartPoint("10AM", "10AM – 11AM", 2f, 2),
        BarChartPoint("12PM", "12PM – 1PM", 9f, 7),
        BarChartPoint("2PM", "2PM – 3PM", 6f, 5),
        BarChartPoint("4PM", "4PM – 5PM", 14f, 11),
        BarChartPoint("6PM", "6PM – 7PM", 5f, 4),
        BarChartPoint("8PM", "8PM – 9PM", 2f, 2),
      ),
      platformShares = listOf(
        PlatformShareItem(ShortFormPlatform.INSTAGRAM_REELS, 19, 24 * 60_000L, 56),
        PlatformShareItem(ShortFormPlatform.YOUTUBE_SHORTS, 11, 13 * 60_000L, 32),
        PlatformShareItem(ShortFormPlatform.TIKTOK, 4, 5 * 60_000L, 12),
      ),
      peakPeriodLabel = "4 PM – 5 PM",
      peakPeriodVideos = 11,
      avgSecPerVideo = 74,
      sessionsCount = 5,
      longestSessionSec = 860,
      overBudgetMs = 0L,
      mostFrequentPlatform = ShortFormPlatform.INSTAGRAM_REELS,
    )

    val goalsState = GoalsUiState(
      goals = listOf(
        GoalEntity(1, "Daily Video Limit", GoalType.DAILY_VIDEO_LIMIT.id, null, 50, isEnabled = true, isBuiltIn = true),
        GoalEntity(2, "Daily Time Limit", GoalType.DAILY_TIME_LIMIT.id, null, 60, isEnabled = true, isBuiltIn = true),
        GoalEntity(3, "Max Continuous Session", GoalType.MAX_CONTINUOUS_SESSION.id, null, 15, isEnabled = true, isBuiltIn = true),
        GoalEntity(4, "No Scrolling (Study Hours)", GoalType.NO_SCROLLING_SCHEDULE.id, null, 1, startMinuteOfDay = 9 * 60, endMinuteOfDay = 12 * 60, isEnabled = true, isBuiltIn = true),
      ),
      todayVideos = 34,
      todayShortFormMs = 42 * 60_000L,
      currentSessionSec = 0,
      longestSessionSec = 860,
      isRestrictedWindowNow = false,
      weekDays = listOf(
        WeekDayProgressUi("2026-11-30", "Mon", 62, 74 * 60_000L, DayGoalStatus.EXCEEDED),
        WeekDayProgressUi("2026-12-01", "Tue", 44, 50 * 60_000L, DayGoalStatus.MET),
        WeekDayProgressUi("2026-12-02", "Wed", 38, 41 * 60_000L, DayGoalStatus.MET),
        WeekDayProgressUi("2026-12-03", "Thu", 55, 65 * 60_000L, DayGoalStatus.EXCEEDED),
        WeekDayProgressUi("2026-12-04", "Fri", 48, 52 * 60_000L, DayGoalStatus.MET),
        WeekDayProgressUi("2026-12-05", "Sat", 34, 42 * 60_000L, DayGoalStatus.MET),
        WeekDayProgressUi("2026-12-06", "Sun", 0, 0L, DayGoalStatus.NO_DATA),
      ),
      improvementBanner = "You improved yesterday!" to "48 videos (-13% from the day before).",
    )

    val sampleReports = listOf(
      AccountabilityReportEntity(
        id = 1L,
        periodType = "DAILY",
        periodKey = "2026-12-06",
        generatedAtMs = System.currentTimeMillis(),
        totalVideos = 34,
        totalShortFormMs = 42 * 60_000L,
        totalAppUsageMs = 58 * 60_000L,
        sessionsCount = 5,
        longestSessionSec = 860,
        overBudgetMs = 0L,
        goalsMetCount = 4,
        goalsTotalCount = 4,
        comparisonPercent = -29,
        coachSummary = "34 / 50 videos used (42m / 60m). Well within your daily budget and 29% below yesterday.",
        platformBreakdownJson = "",
      ),
      AccountabilityReportEntity(
        id = 2L,
        periodType = "WEEKLY",
        periodKey = "2026-W49",
        generatedAtMs = System.currentTimeMillis() - 86_400_000L,
        totalVideos = 281,
        totalShortFormMs = 324 * 60_000L,
        totalAppUsageMs = 415 * 60_000L,
        sessionsCount = 34,
        longestSessionSec = 1140,
        overBudgetMs = 24 * 60_000L,
        goalsMetCount = 4,
        goalsTotalCount = 7,
        comparisonPercent = -14,
        coachSummary = "281 short-form videos across 5h 24m this week (14% less than last week).",
        platformBreakdownJson = "",
      ),
    )

    var step by mutableIntStateOf(0)

    composeTestRule.setContent {
      ProvideMotionSettings(enabled = false) {
        UnscrollTheme(themeMode = ThemeMode.DARK, animateTransition = false) {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(Color(0xFF0A0A0A))
              .testTag("capture_root"),
          ) {
            when (step) {
              0 -> IntroExperienceScreen(isReplay = false, onFinishIntro = {})
              1 -> PermissionOnboardingScreen(
                permissions = listOf(
                  PermissionStatusItem(PermissionKind.USAGE_ACCESS, true),
                  PermissionStatusItem(PermissionKind.ACCESSIBILITY_SERVICE, true),
                  PermissionStatusItem(PermissionKind.NOTIFICATIONS, true),
                  PermissionStatusItem(PermissionKind.BATTERY_OPTIMIZATION, true),
                  PermissionStatusItem(PermissionKind.OVERLAY_POPUP, true),
                ),
                onRefreshPermissions = {},
                onOpenPermissionSettings = {},
                onContinue = {},
                onExitApp = {},
              )
              2 -> Column(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.weight(1f)) {
                  HomeScreen(
                    uiState = homeState,
                    trackingState = sampleRuntime,
                    prefs = samplePrefs,
                    onOpenSettings = {},
                    onOpenPermissionManager = {},
                    onOpenDiagnostics = {},
                    onOpenPlatformDetail = {},
                    onOpenReports = {},
                    onOpenFriction = {},
                  )
                }
                UnscrollBottomBar(currentRoute = BottomNavDestination.HOME.route, animate = false, onSelect = {})
              }
              3 -> Column(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.weight(1f)) {
                  AnalyticsScreen(
                    uiState = analyticsState,
                    prefs = samplePrefs,
                    onSelectRange = {},
                    onSelectCustomRange = { _, _ -> },
                    onToggleDonutMetric = {},
                  )
                }
                UnscrollBottomBar(currentRoute = BottomNavDestination.ANALYTICS.route, animate = false, onSelect = {})
              }
              4 -> Column(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.weight(1f)) {
                  GoalsScreen(
                    uiState = goalsState,
                    prefs = samplePrefs,
                    onSaveGoal = { _, _, _, _, _, _, _, _, _ -> },
                    onDeleteGoal = {},
                  )
                }
                UnscrollBottomBar(currentRoute = BottomNavDestination.GOALS.route, animate = false, onSelect = {})
              }
              5 -> Column(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.weight(1f)) {
                  SettingsScreen(
                    prefs = samplePrefs,
                    onOpenSection = {},
                    onReplayIntro = {},
                  )
                }
                UnscrollBottomBar(currentRoute = BottomNavDestination.SETTINGS.route, animate = false, onSelect = {})
              }
              6 -> FrictionBlockingSubScreen(
                prefs = samplePrefs,
                isSettingsUnlocked = false,
                onUpdatePrefs = {},
                onSavePin = {},
                onLockNow = {},
                onPreviewHardBlock = {},
                onPreviewMindfulDelay = {},
                onOpenOverlaySettings = {},
                onBack = {},
              )
              7 -> Box(
                modifier = Modifier
                  .fillMaxSize()
                  .background(Color(0xD90A0A0A))
                  .padding(16.dp),
                contentAlignment = Alignment.Center,
              ) {
                MindfulOpeningDelayCard(
                  payload = MindfulDelayPayload(
                    platform = ShortFormPlatform.INSTAGRAM_REELS,
                    delaySeconds = 6,
                    mode = OpeningDelayMode.BOTH,
                    todayVideos = 34,
                    dailyVideoLimit = 50,
                    canExitViaAccessibility = true,
                  ),
                  animate = false,
                  onContinueWithIntention = {},
                  onExitFeed = {},
                )
              }
              8 -> Box(
                modifier = Modifier
                  .fillMaxSize()
                  .background(Color(0xEB0A0A0A))
                  .padding(16.dp),
                contentAlignment = Alignment.Center,
              ) {
                HardFeedBlockCard(
                  payload = HardBlockPayload(
                    platform = ShortFormPlatform.YOUTUBE_SHORTS,
                    title = "Daily Video Limit Reached",
                    detail = "You've reached 50 short-form videos today. Regular YouTube watch, search, and subscriptions stay usable.",
                    reasonKey = "block_daily_videos_50",
                    antiBypassMode = AntiBypassMode.PIN,
                    antiBypassCooldownSec = 15,
                    antiBypassPinHash = samplePrefs.antiBypassPinHash,
                    canExitViaAccessibility = true,
                  ),
                  animate = false,
                  onExitFeed = {},
                  onGoHome = {},
                  onEmergencyBypassVerified = {},
                )
              }
              9 -> TrackingTestModeSubScreen(
                trackingState = sampleRuntime.copy(
                  testMode = TrackingTestState(
                    targetPlatform = ShortFormPlatform.INSTAGRAM_REELS,
                    isRunning = true,
                    stageAppDetected = true,
                    stageShortFormDetected = true,
                    stageScrollDetected = true,
                    stageTransitionDetected = true,
                    stageVideosCounted = 3,
                    stageDurationSec = 42,
                    stagePersistedToDb = true,
                    capturedEventsCount = 148,
                    lastDiagnosticDetail = "All 7 tracking stages verified on Instagram Reels.",
                  ),
                ),
                onStartTest = {},
                onStopTest = {},
                onLaunchPlatform = {},
                onBuildDiagnosticReport = { "Report OK" },
                onExportReportUri = {},
                onShowMessage = {},
                onBack = {},
              )
              10 -> ReportsSubScreen(
                reports = sampleReports,
                onGenerateNow = {},
                onBack = {},
              )
            }
          }
        }
      }
    }

    outDir().listFiles()?.forEach { it.delete() }

    val targets = listOf(
      0 to "01_intro_walkthrough.png",
      1 to "02_onboarding_permissions.png",
      2 to "03_home_dashboard.png",
      3 to "04_analytics.png",
      4 to "05_goals.png",
      5 to "06_settings.png",
      6 to "07_friction_blocking.png",
      7 to "08_mindful_delay_overlay.png",
      8 to "09_hard_block_overlay.png",
      9 to "11_tracking_diagnostics.png",
      10 to "12_accountability_reports.png",
    )

    targets.forEach { (idx, fileName) ->
      step = idx
      composeTestRule.waitForIdle()
      captureCurrentDecor(fileName)
      if (idx == 8) {
        composeTestRule.onNodeWithTag("hard_block_unlock_button").performClick()
        composeTestRule.waitForIdle()
        captureCurrentDecor("10_anti_bypass_pin_lock.png")
      }
    }
  }
}
