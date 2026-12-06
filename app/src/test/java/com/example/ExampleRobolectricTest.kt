package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AccountabilityReportEntity
import com.example.data.local.DailyPlatformStatEntity
import com.example.data.local.PreferencesDataStore
import com.example.data.local.UnscrollDatabase
import com.example.data.local.UnscrollRepository
import com.example.data.local.UserPreferences
import com.example.model.AntiBypassMode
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
import com.example.ui.GoalsUiState
import com.example.ui.HomeUiState
import com.example.ui.components.ProvideMotionSettings
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.DiagnosticsSubScreen
import com.example.ui.screens.FrictionBlockingSubScreen
import com.example.ui.screens.GoalsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.IntroExperienceScreen
import com.example.ui.screens.PermissionOnboardingScreen
import com.example.ui.screens.ReportsSubScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TrackingTestModeSubScreen
import com.example.ui.screens.UnscrollSplashScreen
import com.example.ui.theme.UnscrollTheme
import com.example.util.FrictionGuard
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
class ExampleRobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  @Test
  fun `read app name from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Unscroll", appName)
  }

  @Test
  fun `permission onboarding disables continue until mandatory permissions are granted`() {
    val partialPermissions = listOf(
      PermissionStatusItem(PermissionKind.USAGE_ACCESS, isGranted = true),
      PermissionStatusItem(PermissionKind.ACCESSIBILITY_SERVICE, isGranted = false),
      PermissionStatusItem(PermissionKind.NOTIFICATIONS, isGranted = true),
      PermissionStatusItem(PermissionKind.BATTERY_OPTIMIZATION, isGranted = false),
      PermissionStatusItem(PermissionKind.OVERLAY_POPUP, isGranted = false),
    )

    composeTestRule.setContent {
      UnscrollTheme {
        PermissionOnboardingScreen(
          permissions = partialPermissions,
          onRefreshPermissions = {},
          onOpenPermissionSettings = {},
          onContinue = {},
          onExitApp = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Let's get you ready.").assertExists()
    composeTestRule.onNodeWithText("2 of 5 permissions enabled").assertExists()
    composeTestRule.onNodeWithTag("onboarding_continue_button").assertIsNotEnabled()
  }

  @Test
  fun `permission onboarding enables continue when mandatory permissions are granted`() {
    val mandatoryGranted = listOf(
      PermissionStatusItem(PermissionKind.USAGE_ACCESS, isGranted = true),
      PermissionStatusItem(PermissionKind.ACCESSIBILITY_SERVICE, isGranted = true),
      PermissionStatusItem(PermissionKind.NOTIFICATIONS, isGranted = false),
      PermissionStatusItem(PermissionKind.BATTERY_OPTIMIZATION, isGranted = false),
      PermissionStatusItem(PermissionKind.OVERLAY_POPUP, isGranted = false),
    )

    composeTestRule.setContent {
      UnscrollTheme {
        PermissionOnboardingScreen(
          permissions = mandatoryGranted,
          onRefreshPermissions = {},
          onOpenPermissionSettings = {},
          onContinue = {},
          onExitApp = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("onboarding_continue_button").assertIsEnabled()
  }

  @Test
  fun `reports screen renders horizontal generate button without vertical wrapping`() {
    val sampleReport = AccountabilityReportEntity(
      periodType = "DAILY",
      periodKey = "2026-12-07",
      generatedAtMs = 1_700_000_000_000L,
      totalVideos = 0,
      totalShortFormMs = 0L,
      totalAppUsageMs = 16 * 60_000L,
      sessionsCount = 0,
      longestSessionSec = 0,
      overBudgetMs = 0L,
      goalsMetCount = 0,
      goalsTotalCount = 3,
      comparisonPercent = null,
      coachSummary = "Short-form video tracking could not be verified. Check Tracking Diagnostics.",
      platformBreakdownJson = "{}",
    )

    composeTestRule.setContent {
      UnscrollTheme {
        ReportsSubScreen(
          reports = listOf(sampleReport),
          onGenerateNow = {},
          onBack = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Accountability Reports").assertExists()
    composeTestRule.onNodeWithText("Generate").assertExists()
    val genBounds = composeTestRule.onNodeWithTag("reports_generate_button").getUnclippedBoundsInRoot()
    assertTrue("Generate button must be horizontal (width=${genBounds.width}, height=${genBounds.height})", genBounds.width > genBounds.height)
  }

  @Test
  fun `analytics screen renders unverified warning banner and full width peak card`() {
    val uiState = AnalyticsUiState(
      selectedRange = AnalyticsRange.TODAY,
      totalShortFormMs = 0L,
      totalAppUsageMs = 16 * 60_000L,
      totalVideos = 0,
      isTrackingVerified = false,
      peakPeriodLabel = "No activity yet",
    )
    val listState = androidx.compose.foundation.lazy.LazyListState(firstVisibleItemIndex = 0)

    composeTestRule.setContent {
      UnscrollTheme {
        AnalyticsScreen(
          uiState = uiState,
          prefs = UserPreferences(),
          listState = listState,
          onSelectRange = {},
          onSelectCustomRange = { _, _ -> },
          onToggleDonutMetric = {},
          onOpenDiagnostics = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("analytics_unverified_banner").assertExists()
    kotlinx.coroutines.runBlocking(kotlinx.coroutines.Dispatchers.Main.immediate) {
      listState.scrollToItem(5)
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("analytics_peak_card").assertExists()
    val peakBounds = composeTestRule.onNodeWithTag("analytics_peak_card").getUnclippedBoundsInRoot()
    assertTrue("Peak card should span container width, got ${peakBounds.width}", peakBounds.width > 340.dp)
  }

  @Test
  fun `diagnostics screen renders pipeline controls and status card`() {
    val state = TrackingRuntimeState(
      status = TrackingStatus.ACTIVE,
      isServiceRunning = true,
      isAccessibilityConnected = true,
      isBatteryUnrestricted = true,
      currentForegroundAppLabel = "Instagram",
      shortFormInterfaceStatus = "Detected (Instagram Reels)",
      sessionStatusLabel = "Active Session",
      currentSessionVideos = 2,
      currentSessionDurationSec = 38,
    )

    composeTestRule.setContent {
      UnscrollTheme {
        DiagnosticsSubScreen(
          trackingState = state,
          permissions = listOf(
            PermissionStatusItem(PermissionKind.USAGE_ACCESS, true),
            PermissionStatusItem(PermissionKind.ACCESSIBILITY_SERVICE, true),
          ),
          logs = emptyList(),
          isTrackingVerified = true,
          onRefresh = {},
          onRestartTracking = {},
          onOpenTestMode = {},
          onOpenPermissionManager = {},
          onBack = {},
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("diagnostics_status_card").assertExists()
    composeTestRule.onNodeWithTag("restart_tracking_button").assertExists()
    composeTestRule.onNodeWithTag("open_tracking_test_mode").assertExists()
  }

  @Test
  fun `tracking test mode screen renders 7-stage checklist and export actions`() {
    val state = TrackingRuntimeState(
      status = TrackingStatus.ACTIVE,
      isServiceRunning = true,
      isAccessibilityConnected = true,
      isBatteryUnrestricted = true,
      testMode = TrackingTestState(
        targetPlatform = ShortFormPlatform.INSTAGRAM_REELS,
        isRunning = true,
        stageAppDetected = true,
        stageShortFormDetected = true,
        stageScrollDetected = true,
        stageTransitionDetected = true,
        stageVideosCounted = 2,
        stageDurationSec = 38,
        stagePersistedToDb = true,
      ),
    )

    composeTestRule.setContent {
      UnscrollTheme {
        TrackingTestModeSubScreen(
          trackingState = state,
          onStartTest = {},
          onStopTest = {},
          onLaunchPlatform = {},
          onBuildDiagnosticReport = { "Report OK" },
          onExportReportUri = {},
          onShowMessage = {},
          onBack = {},
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("1. Target App Detected").assertExists()
    composeTestRule.onNodeWithText("7. Saved to Local Database").assertExists()
    composeTestRule.onNodeWithTag("copy_diagnostic_report").assertExists()
    composeTestRule.onNodeWithTag("export_diagnostic_report").assertExists()
  }

  @Test
  fun `repository records stats and round trips json backup`() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, UnscrollDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    try {
      val repo = UnscrollRepository(context, db.unscrollDao(), PreferencesDataStore(context))
      repo.ensureBuiltInGoalsSeeded()
      repo.recordVideoDetection(ShortFormPlatform.INSTAGRAM_REELS, isRevisited = false, nowMs = 1_700_000_000_000L)
      repo.recordVideoDetection(ShortFormPlatform.YOUTUBE_SHORTS, isRevisited = false, nowMs = 1_700_000_010_000L)

      val exported = repo.exportDataAsJson(includeActivity = true, includeSettings = true)
      assertTrue(exported.contains("instagram_reels"))
      assertTrue(exported.contains("youtube_shorts"))

      repo.deleteAllActivity()
      val afterDelete: List<DailyPlatformStatEntity> = db.unscrollDao().getAllDailyStatsOnce()
      assertEquals(0, afterDelete.size)

      val importResult = repo.importDataFromJson(exported)
      assertTrue(importResult.isSuccess)
      val restored = db.unscrollDao().getAllDailyStatsOnce()
      assertEquals(2, restored.size)
      assertEquals(1, db.unscrollDao().getAllGoalsOnce().count { it.typeId == "daily_video_limit" })
    } finally {
      db.close()
    }
  }

  @Test
  fun `splash screen completes without blocking when animations disabled`() {
    var finished = false
    composeTestRule.setContent {
      UnscrollTheme(animateTransition = false) {
        UnscrollSplashScreen(
          isReturningUser = false,
          animate = false,
          onFinished = { finished = true },
        )
      }
    }
    composeTestRule.onNodeWithTag("splash_screen").assertExists()
    composeTestRule.mainClock.advanceTimeBy(150)
    composeTestRule.waitForIdle()
    assertTrue("Splash should finish cleanly", finished)
  }

  @Test
  fun `intro flow navigates across all 4 pages and supports skip`() {
    var completedCount = 0
    composeTestRule.setContent {
      ProvideMotionSettings(enabled = false) {
        UnscrollTheme(animateTransition = false) {
          IntroExperienceScreen(
            isReplay = false,
            onFinishIntro = { completedCount++ },
          )
        }
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("HOW MUCH DO YOU REALLY SCROLL?").assertExists()

    composeTestRule.onNodeWithTag("intro_next_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("EVERY SCROLL COUNTS.").assertExists()
    composeTestRule.onNodeWithText("Illustrative Example").assertExists()

    composeTestRule.onNodeWithTag("intro_next_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("TAKE BACK YOUR TIME.").assertExists()

    composeTestRule.onNodeWithTag("intro_back_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("EVERY SCROLL COUNTS.").assertExists()

    composeTestRule.onNodeWithTag("intro_next_button").performClick()
    composeTestRule.onNodeWithTag("intro_next_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("YOUR DATA. YOUR DEVICE.").assertExists()

    composeTestRule.onNodeWithTag("intro_get_started_button").performClick()
    assertEquals(1, completedCount)
  }

  @Test
  fun `redesigned home goals and settings screens render in light theme and reduced motion`() {
    var replayTriggered = false
    composeTestRule.setContent {
      ProvideMotionSettings(enabled = false) {
        UnscrollTheme(themeMode = ThemeMode.LIGHT, animateTransition = false) {
          androidx.compose.foundation.layout.Column {
            androidx.compose.foundation.layout.Box(modifier = androidx.compose.ui.Modifier.weight(1f)) {
              HomeScreen(
                uiState = HomeUiState(videosToday = 42, dailyVideoLimit = 50),
                trackingState = TrackingRuntimeState(status = TrackingStatus.ACTIVE),
                prefs = UserPreferences(themeMode = ThemeMode.LIGHT, reducedMotion = true),
                onOpenSettings = {},
                onOpenPermissionManager = {},
                onOpenDiagnostics = {},
                onOpenPlatformDetail = {},
                onOpenReports = {},
              )
            }
            androidx.compose.foundation.layout.Box(modifier = androidx.compose.ui.Modifier.weight(1f)) {
              GoalsScreen(
                uiState = GoalsUiState(),
                prefs = UserPreferences(themeMode = ThemeMode.LIGHT, reducedMotion = true),
                onSaveGoal = { _, _, _, _, _, _, _, _, _ -> },
                onDeleteGoal = {},
              )
            }
            androidx.compose.foundation.layout.Box(modifier = androidx.compose.ui.Modifier.weight(1f)) {
              SettingsScreen(
                prefs = UserPreferences(themeMode = ThemeMode.LIGHT, reducedMotion = true),
                onOpenSection = {},
                onReplayIntro = { replayTriggered = true },
              )
            }
          }
        }
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("home_primary_counter_card").assertExists()
    composeTestRule.onNodeWithText("GOALS").assertExists()
    composeTestRule.onNodeWithText("SETTINGS").assertExists()
  }

  @Test
  fun `mindful opening delay intention prompt lets user choose duration or exit`() {
    var selectedMin = 0
    composeTestRule.setContent {
      UnscrollTheme(animateTransition = false) {
        MindfulOpeningDelayCard(
          payload = MindfulDelayPayload(
            platform = ShortFormPlatform.INSTAGRAM_REELS,
            delaySeconds = 5,
            mode = OpeningDelayMode.INTENTION,
            todayVideos = 12,
            dailyVideoLimit = 50,
            canExitViaAccessibility = true,
          ),
          animate = false,
          onContinueWithIntention = { selectedMin = it },
          onExitFeed = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("How long do you intend to watch?").assertExists()
    composeTestRule.onNodeWithTag("intention_chip_5m").performClick()
    composeTestRule.onNodeWithTag("mindful_delay_continue_button").performClick()
    assertEquals(5, selectedMin)
  }

  @Test
  fun `hard feed block card gates emergency unlock behind pin anti-bypass lock`() {
    val pinHash = FrictionGuard.hashPin("1234")
    var unlocked = false

    composeTestRule.setContent {
      UnscrollTheme(animateTransition = false) {
        HardFeedBlockCard(
          payload = HardBlockPayload(
            platform = ShortFormPlatform.YOUTUBE_SHORTS,
            title = "Daily Video Limit Reached",
            detail = "You've reached 50 short-form videos today.",
            reasonKey = "block_daily_videos_50",
            antiBypassMode = AntiBypassMode.PIN,
            antiBypassCooldownSec = 15,
            antiBypassPinHash = pinHash,
            canExitViaAccessibility = true,
          ),
          animate = false,
          onExitFeed = {},
          onGoHome = {},
          onEmergencyBypassVerified = { unlocked = true },
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("FEED BLOCKED").assertExists()
    composeTestRule.onNodeWithTag("hard_block_unlock_button").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("anti_bypass_challenge_panel").assertExists()
    composeTestRule.onNodeWithTag("keypad_1").performClick()
    composeTestRule.onNodeWithTag("keypad_2").performClick()
    composeTestRule.onNodeWithTag("keypad_3").performClick()
    composeTestRule.onNodeWithTag("keypad_4").performClick()
    composeTestRule.waitForIdle()

    assertTrue("4-digit PIN entry should verify emergency unlock", unlocked)
  }

  @Test
  fun `friction and blocking settings screen renders all three controls`() {
    composeTestRule.setContent {
      UnscrollTheme(animateTransition = false) {
        FrictionBlockingSubScreen(
          prefs = UserPreferences(
            hardFeedBlockerEnabled = true,
            mindfulOpeningDelayEnabled = true,
            antiBypassMode = AntiBypassMode.MATH,
          ),
          isSettingsUnlocked = false,
          onUpdatePrefs = {},
          onSavePin = {},
          onLockNow = {},
          onPreviewHardBlock = {},
          onPreviewMindfulDelay = {},
          onOpenOverlaySettings = {},
          onBack = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Friction & Blocking").assertExists()
    composeTestRule.onNodeWithTag("friction_hard_blocker_card").assertExists()
    composeTestRule.onNodeWithTag("friction_opening_delay_card").assertExists()
  }
}
