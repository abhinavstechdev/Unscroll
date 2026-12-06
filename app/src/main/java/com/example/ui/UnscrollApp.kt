package com.example.ui

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.model.PermissionKind
import com.example.model.ShortFormPlatform
import com.example.tracking.AntiBypassChallengeDialog
import com.example.tracking.HardFeedBlockCard
import com.example.tracking.InterventionPopupCard
import com.example.tracking.MindfulOpeningDelayCard
import com.example.ui.components.ProvideMotionSettings
import com.example.ui.components.UnscrollMotion
import com.example.ui.components.rememberEffectiveAnimationsEnabled
import com.example.ui.screens.AboutUnscrollSubScreen
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.AppearanceSettingsSubScreen
import com.example.ui.screens.CoachSettingsSubScreen
import com.example.ui.screens.DataPrivacySubScreen
import com.example.ui.screens.DiagnosticsSubScreen
import com.example.ui.screens.ExportBackupSubScreen
import com.example.ui.screens.FrictionBlockingSubScreen
import com.example.ui.screens.GoalsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InitialPersonalizationScreen
import com.example.ui.screens.IntroExperienceScreen
import com.example.ui.screens.LimitsGoalsSubScreen
import com.example.ui.screens.NotificationsSettingsSubScreen
import com.example.ui.screens.PermissionManagerSubScreen
import com.example.ui.screens.PermissionOnboardingScreen
import com.example.ui.screens.PlatformDetailScreen
import com.example.ui.screens.ReportsSubScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SettingsSection
import com.example.ui.screens.TrackingPlatformsSubScreen
import com.example.ui.screens.TrackingTestModeSubScreen
import com.example.ui.screens.UnscrollSplashScreen
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.UnscrollTheme
import com.example.ui.theme.UnscrollThemeTokens
import com.example.util.FrictionGuard

enum class BottomNavDestination(
  val route: String,
  val label: String,
  val icon: ImageVector,
) {
  HOME("home", "Home", Icons.Outlined.Home),
  ANALYTICS("analytics", "Analytics", Icons.Outlined.BarChart),
  GOALS("goals", "Goals", Icons.Outlined.CheckCircle),
  SETTINGS("settings", "Settings", Icons.Outlined.Settings),
}

object UnscrollRoutes {
  const val PLATFORM_DETAIL = "platform/{platformId}"
  const val DIAGNOSTICS = "settings_diagnostics"
  const val TRACKING_TEST = "settings_tracking_test"
  const val REPORTS = "reports"

  fun platformDetail(platform: ShortFormPlatform) = "platform/${platform.id}"
}

@Composable
fun UnscrollApp(
  viewModel: UnscrollViewModel,
  onExitApp: () -> Unit,
  initialOpenReports: Boolean = false,
  showSplashOnLaunch: Boolean = true,
) {
  val prefs by viewModel.preferences.collectAsStateWithLifecycle()
  val trackingState by viewModel.trackingState.collectAsStateWithLifecycle()
  val permissions by viewModel.permissions.collectAsStateWithLifecycle()
  val homeState by viewModel.homeUiState.collectAsStateWithLifecycle()
  val analyticsState by viewModel.analyticsUiState.collectAsStateWithLifecycle()
  val goalsState by viewModel.goalsUiState.collectAsStateWithLifecycle()
  val diagnosticLogs by viewModel.diagnosticLogs.collectAsStateWithLifecycle()
  val reports by viewModel.reports.collectAsStateWithLifecycle()
  val localBackups by viewModel.localBackups.collectAsStateWithLifecycle()
  val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
  val showReplayIntro by viewModel.showReplayIntro.collectAsStateWithLifecycle()
  val pendingAntiBypass by viewModel.pendingAntiBypass.collectAsStateWithLifecycle()
  val settingsUnlockedUntilMs by viewModel.settingsUnlockedUntilMs.collectAsStateWithLifecycle()
  val isSettingsUnlocked = System.currentTimeMillis() < settingsUnlockedUntilMs

  LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
    viewModel.refreshPermissions()
  }
  LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
    viewModel.lockProtectionNow(showBanner = false)
  }

  val effectiveAnimations = rememberEffectiveAnimationsEnabled(prefs)
  var splashCompleted by rememberSaveable { mutableStateOf(!showSplashOnLaunch) }

  ProvideMotionSettings(effectiveAnimations) {
    UnscrollTheme(
      themeMode = prefs.themeMode,
      accentPreset = prefs.accentPreset,
      animateTransition = effectiveAnimations,
    ) {
      val c = UnscrollThemeTokens.colors
      val snackbarHostState = remember { SnackbarHostState() }

      LaunchedEffect(statusBanner) {
        statusBanner?.let { msg ->
          snackbarHostState.showSnackbar(msg)
          viewModel.clearStatusBanner()
        }
      }

      if (!splashCompleted) {
        UnscrollSplashScreen(
          isReturningUser = prefs.introCompleted || prefs.onboardingCompleted,
          animate = effectiveAnimations,
          onFinished = { splashCompleted = true },
        )
        return@UnscrollTheme
      }

      if (showReplayIntro) {
        IntroExperienceScreen(
          isReplay = true,
          onFinishIntro = { viewModel.dismissReplayIntro() },
        )
        return@UnscrollTheme
      }

      if (!prefs.introCompleted) {
        IntroExperienceScreen(
          isReplay = false,
          onFinishIntro = { viewModel.completeIntro() },
        )
        return@UnscrollTheme
      }

      if (!prefs.onboardingCompleted) {
        PermissionOnboardingScreen(
          permissions = permissions,
          onRefreshPermissions = { viewModel.refreshPermissions() },
          onOpenPermissionSettings = { viewModel.openPermissionSettings(it) },
          onContinue = { viewModel.completePermissionOnboarding() },
          onExitApp = onExitApp,
        )
        return@UnscrollTheme
      }

      if (!prefs.personalizationCompleted) {
        InitialPersonalizationScreen(
          initialPrefs = prefs,
          onSaveAndStart = { vidLim, timeLim, sessLim, ig, yt, tt, studyEn, studyStart, studyEnd, note, coach, notifs, popups ->
            viewModel.completePersonalization(
              dailyVideoLimit = vidLim,
              dailyTimeLimitMinutes = timeLim,
              maxSessionMinutes = sessLim,
              monitorIg = ig,
              monitorYt = yt,
              monitorTt = tt,
              studyEnabled = studyEn,
              studyStartMin = studyStart,
              studyEndMin = studyEnd,
              goalNote = note,
              coach = coach,
              notificationsEnabled = notifs,
              popupsEnabled = popups,
            )
          },
        )
        return@UnscrollTheme
      }

      val navController = rememberNavController()
      val backStackEntry by navController.currentBackStackEntryAsState()
      val currentRoute = backStackEntry?.destination?.route ?: BottomNavDestination.HOME.route

      LaunchedEffect(initialOpenReports) {
        if (initialOpenReports) {
          navController.navigate(UnscrollRoutes.REPORTS)
        }
      }

      val homeListState = rememberLazyListState()
      val analyticsListState = rememberLazyListState()
      val goalsListState = rememberLazyListState()
      val settingsListState = rememberLazyListState()

      val bottomRoutes = remember { BottomNavDestination.entries.map { it.route }.toSet() }
      val showBottomBar = currentRoute in bottomRoutes

      val navigateTab: (BottomNavDestination) -> Unit = { dest ->
        navController.navigate(dest.route) {
          popUpTo(navController.graph.findStartDestination().id) {
            saveState = true
          }
          launchSingleTop = true
          restoreState = true
        }
      }

      BoxWithConstraints(modifier = Modifier.fillMaxSize().background(c.background)) {
        val useNavRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
          if (useNavRail && showBottomBar) {
            UnscrollNavRail(
              currentRoute = currentRoute,
              animate = effectiveAnimations,
              onSelect = navigateTab,
            )
          }

          Scaffold(
            modifier = Modifier.weight(1f),
            containerColor = c.background,
            contentWindowInsets = WindowInsets.statusBars,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
              if (!useNavRail && showBottomBar) {
                UnscrollBottomBar(
                  currentRoute = currentRoute,
                  animate = effectiveAnimations,
                  onSelect = navigateTab,
                )
              }
            },
          ) { innerPadding ->
            NavHost(
              navController = navController,
              startDestination = BottomNavDestination.HOME.route,
              modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
              enterTransition = {
                if (!effectiveAnimations) {
                  EnterTransition.None
                } else if (targetState.destination.route in bottomRoutes && initialState.destination.route in bottomRoutes) {
                  fadeIn(tween(UnscrollMotion.TAB_MS))
                } else {
                  slideInHorizontally(tween(UnscrollMotion.SCREEN_MS)) { it / 8 } + fadeIn(tween(UnscrollMotion.SCREEN_MS))
                }
              },
              exitTransition = {
                if (!effectiveAnimations) {
                  ExitTransition.None
                } else if (targetState.destination.route in bottomRoutes && initialState.destination.route in bottomRoutes) {
                  fadeOut(tween(UnscrollMotion.TAB_MS - 30))
                } else {
                  slideOutHorizontally(tween(UnscrollMotion.SCREEN_MS)) { -it / 10 } + fadeOut(tween(UnscrollMotion.SCREEN_MS - 30))
                }
              },
              popEnterTransition = {
                if (!effectiveAnimations) {
                  EnterTransition.None
                } else {
                  slideInHorizontally(tween(UnscrollMotion.SCREEN_MS)) { -it / 10 } + fadeIn(tween(UnscrollMotion.SCREEN_MS))
                }
              },
              popExitTransition = {
                if (!effectiveAnimations) {
                  ExitTransition.None
                } else {
                  slideOutHorizontally(tween(UnscrollMotion.SCREEN_MS)) { it / 8 } + fadeOut(tween(UnscrollMotion.SCREEN_MS - 30))
                }
              },
            ) {
              composable(BottomNavDestination.HOME.route) {
                HomeScreen(
                  uiState = homeState,
                  trackingState = trackingState,
                  prefs = prefs,
                  listState = homeListState,
                  onOpenSettings = { navigateTab(BottomNavDestination.SETTINGS) },
                  onOpenPermissionManager = { navController.navigate(SettingsSection.PERMISSION_MANAGER.route) },
                  onOpenDiagnostics = { navController.navigate(UnscrollRoutes.DIAGNOSTICS) },
                  onOpenPlatformDetail = { platform ->
                    navController.navigate(UnscrollRoutes.platformDetail(platform))
                  },
                  onOpenReports = { navController.navigate(UnscrollRoutes.REPORTS) },
                  onOpenFriction = { navController.navigate(SettingsSection.FRICTION_BLOCKING.route) },
                )
              }

              composable(BottomNavDestination.ANALYTICS.route) {
                AnalyticsScreen(
                  uiState = analyticsState,
                  prefs = prefs,
                  listState = analyticsListState,
                  onSelectRange = { viewModel.selectAnalyticsRange(it) },
                  onSelectCustomRange = { s, e -> viewModel.setCustomDateRange(s, e) },
                  onToggleDonutMetric = { viewModel.toggleDonutMetric() },
                  onOpenDiagnostics = { navController.navigate(UnscrollRoutes.DIAGNOSTICS) },
                )
              }

              composable(BottomNavDestination.GOALS.route) {
                GoalsScreen(
                  uiState = goalsState,
                  prefs = prefs,
                  listState = goalsListState,
                  onSaveGoal = { id, title, type, plat, target, startM, endM, enabled, builtIn ->
                    viewModel.saveGoal(id, title, type, plat, target, startM, endM, enabled, builtIn)
                  },
                  onDeleteGoal = { viewModel.deleteGoal(it) },
                )
              }

              composable(BottomNavDestination.SETTINGS.route) {
                SettingsScreen(
                  prefs = prefs,
                  listState = settingsListState,
                  onOpenSection = { section -> navController.navigate(section.route) },
                  onReplayIntro = { viewModel.replayIntro() },
                )
              }

              composable(UnscrollRoutes.PLATFORM_DETAIL) { entry ->
                val platform = ShortFormPlatform.fromId(entry.arguments?.getString("platformId"))
                  ?: ShortFormPlatform.INSTAGRAM_REELS
                val breakdown = homeState.platformBreakdown.firstOrNull { it.platform == platform }
                  ?: PlatformBreakdownUi(
                    platform = platform,
                    isInstalled = true,
                    isMonitored = prefs.isPlatformMonitored(platform),
                    videosViewed = 0,
                    shortFormTimeMs = 0L,
                    totalAppUsageMs = 0L,
                    scrollActions = 0,
                    sessionsCount = 0,
                    longestSessionSec = 0,
                    avgSecPerVideo = 0,
                    sparkline = emptyList(),
                  )
                val hourly by viewModel.getPlatformHourlyFlow(platform).collectAsStateWithLifecycle(emptyList())
                val history by viewModel.getPlatformHistoryFlow().collectAsStateWithLifecycle(emptyList())
                val sessions by viewModel.getPlatformSessionsFlow().collectAsStateWithLifecycle(emptyList())

                PlatformDetailScreen(
                  platform = platform,
                  breakdown = breakdown,
                  hourlyStats = hourly,
                  historicalStats = history,
                  sessions = sessions,
                  goals = goalsState.goals,
                  prefs = prefs,
                  trackingState = trackingState,
                  onBack = { navController.popBackStack() },
                  onToggleMonitoring = { checked ->
                    viewModel.updatePreferences { cur ->
                      when (platform) {
                        ShortFormPlatform.INSTAGRAM_REELS -> cur.copy(monitorInstagram = checked)
                        ShortFormPlatform.YOUTUBE_SHORTS -> cur.copy(monitorYouTube = checked)
                        ShortFormPlatform.TIKTOK -> cur.copy(monitorTikTok = checked)
                      }
                    }
                  },
                )
              }

              composable(SettingsSection.PERMISSION_MANAGER.route) {
                PermissionManagerSubScreen(
                  permissions = permissions,
                  onRefresh = { viewModel.refreshPermissions() },
                  onOpenSettings = { viewModel.openPermissionSettings(it) },
                  onBack = { navController.popBackStack() },
                )
              }

              composable(SettingsSection.TRACKING_PLATFORMS.route) {
                TrackingPlatformsSubScreen(
                  prefs = prefs,
                  trackingState = trackingState,
                  onUpdatePrefs = { viewModel.updatePreferences(it) },
                  onTogglePaused = { viewModel.toggleTrackingPaused() },
                  onOpenDiagnostics = { navController.navigate(UnscrollRoutes.DIAGNOSTICS) },
                  onBack = { navController.popBackStack() },
                )
              }

              composable(UnscrollRoutes.DIAGNOSTICS) {
                DiagnosticsSubScreen(
                  trackingState = trackingState,
                  permissions = permissions,
                  logs = diagnosticLogs,
                  isTrackingVerified = homeState.isTrackingVerified,
                  onRefresh = { viewModel.refreshPermissions() },
                  onRestartTracking = { viewModel.restartTracking() },
                  onOpenTestMode = { navController.navigate(UnscrollRoutes.TRACKING_TEST) },
                  onOpenPermissionManager = { navController.navigate(SettingsSection.PERMISSION_MANAGER.route) },
                  onBack = { navController.popBackStack() },
                )
              }

              composable(UnscrollRoutes.TRACKING_TEST) {
                TrackingTestModeSubScreen(
                  trackingState = trackingState,
                  onStartTest = { viewModel.startTrackingTest(it) },
                  onStopTest = { viewModel.stopTrackingTest() },
                  onLaunchPlatform = { viewModel.launchPlatformApp(it) },
                  onBuildDiagnosticReport = { viewModel.buildDiagnosticReportText() },
                  onExportReportUri = { viewModel.exportDiagnosticReportToUri(it) },
                  onShowMessage = { viewModel.showMessageBanner(it) },
                  onBack = { navController.popBackStack() },
                )
              }

              composable(SettingsSection.LIMITS_GOALS.route) {
                LimitsGoalsSubScreen(
                  prefs = prefs,
                  onUpdatePrefs = { viewModel.updatePreferences(it) },
                  onBack = { navController.popBackStack() },
                )
              }

              composable(SettingsSection.FRICTION_BLOCKING.route) {
                FrictionBlockingSubScreen(
                  prefs = prefs,
                  isSettingsUnlocked = isSettingsUnlocked,
                  onUpdatePrefs = { viewModel.updatePreferences(it) },
                  onSavePin = { viewModel.setAntiBypassPin(it) },
                  onLockNow = { viewModel.lockProtectionNow() },
                  onPreviewHardBlock = { viewModel.previewHardBlock() },
                  onPreviewMindfulDelay = { viewModel.previewMindfulDelay() },
                  onOpenOverlaySettings = { viewModel.openPermissionSettings(PermissionKind.OVERLAY_POPUP) },
                  onBack = { navController.popBackStack() },
                )
              }

              composable(SettingsSection.ACCOUNTABILITY_COACH.route) {
                CoachSettingsSubScreen(
                  prefs = prefs,
                  onUpdatePrefs = { viewModel.updatePreferences(it) },
                  onBack = { navController.popBackStack() },
                )
              }

              composable(SettingsSection.NOTIFICATIONS.route) {
                NotificationsSettingsSubScreen(
                  prefs = prefs,
                  onUpdatePrefs = { viewModel.updatePreferences(it) },
                  onPreviewPopup = { viewModel.previewInterventionPopup() },
                  onBack = { navController.popBackStack() },
                )
              }

              composable(SettingsSection.APPEARANCE.route) {
                AppearanceSettingsSubScreen(
                  prefs = prefs,
                  onUpdatePrefs = { viewModel.updatePreferences(it) },
                  onBack = { navController.popBackStack() },
                )
              }

              composable(SettingsSection.DATA_PRIVACY.route) {
                DataPrivacySubScreen(
                  prefs = prefs,
                  onUpdatePrefs = { viewModel.updatePreferences(it) },
                  onDeleteToday = { viewModel.deleteTodayActivity() },
                  onDeleteAll = { viewModel.deleteAllActivity() },
                  onResetApp = { viewModel.resetEntireApp() },
                  onBack = { navController.popBackStack() },
                )
              }

              composable(SettingsSection.EXPORT_BACKUP.route) {
                ExportBackupSubScreen(
                  localBackups = localBackups,
                  onCreateBackup = { viewModel.createLocalBackup() },
                  onRestoreBackup = { viewModel.restoreLocalBackup(it) },
                  onExportUri = { uri, act, set -> viewModel.exportToUri(uri, act, set) },
                  onImportUri = { uri -> viewModel.importFromUri(uri) },
                  onBack = { navController.popBackStack() },
                )
              }

              composable(SettingsSection.ABOUT.route) {
                AboutUnscrollSubScreen(onBack = { navController.popBackStack() })
              }

              composable(UnscrollRoutes.REPORTS) {
                ReportsSubScreen(
                  reports = reports,
                  onGenerateNow = { viewModel.generateReportsNow() },
                  onBack = { navController.popBackStack() },
                )
              }
            }
          }
        }
      }

      trackingState.activeInterventionPreview?.let { preview ->
        Dialog(
          onDismissRequest = { viewModel.dismissInterventionPreview() },
          properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
          InterventionPopupCard(
            payload = preview,
            animate = effectiveAnimations,
            onStopScrolling = { viewModel.dismissInterventionPreview() },
            onTakeBreak = { viewModel.dismissInterventionPreview() },
            onContinue5Min = { viewModel.dismissInterventionPreview() },
            onDismiss = { viewModel.dismissInterventionPreview() },
          )
        }
      }

      trackingState.activeMindfulDelayPreview?.let { preview ->
        Dialog(
          onDismissRequest = { viewModel.dismissMindfulDelayPreview() },
          properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
          MindfulOpeningDelayCard(
            payload = preview,
            animate = effectiveAnimations,
            onContinueWithIntention = { mins ->
              viewModel.dismissMindfulDelayPreview()
              viewModel.showMessageBanner("Intention preview selected: ${mins}m")
            },
            onExitFeed = { viewModel.dismissMindfulDelayPreview() },
          )
        }
      }

      trackingState.activeHardBlockPreview?.let { preview ->
        Dialog(
          onDismissRequest = { viewModel.dismissHardBlockPreview() },
          properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
          HardFeedBlockCard(
            payload = preview,
            animate = effectiveAnimations,
            onExitFeed = { viewModel.dismissHardBlockPreview() },
            onGoHome = { viewModel.dismissHardBlockPreview() },
            onEmergencyBypassVerified = {
              viewModel.dismissHardBlockPreview()
              viewModel.showMessageBanner("Emergency unlock preview verified.")
            },
          )
        }
      }

      pendingAntiBypass?.let { request ->
        AntiBypassChallengeDialog(
          actionTitle = request.actionTitle,
          mode = FrictionGuard.effectiveAntiBypassMode(prefs),
          cooldownSeconds = prefs.antiBypassCooldownSeconds,
          pinHash = prefs.antiBypassPinHash,
          onVerified = { viewModel.confirmAntiBypassChallenge() },
          onDismiss = { viewModel.dismissAntiBypassChallenge() },
        )
      }
    }
  }
}

@Composable
internal fun UnscrollBottomBar(
  currentRoute: String,
  animate: Boolean,
  onSelect: (BottomNavDestination) -> Unit,
) {
  val c = UnscrollThemeTokens.colors
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .background(c.background)
      .navigationBarsPadding(),
  ) {
    HorizontalDivider(thickness = 1.dp, color = c.divider.copy(alpha = 0.7f))
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      BottomNavDestination.entries.forEach { dest ->
        val selected = currentRoute == dest.route
        val bgColor by animateColorAsState(
          targetValue = if (selected) c.navSelectedContainer else Color.Transparent,
          animationSpec = tween(if (animate) UnscrollMotion.TAB_MS else 0),
          label = "nav_bg_${dest.route}",
        )
        val fgColor by animateColorAsState(
          targetValue = if (selected) c.navSelectedContent else c.textSecondary,
          animationSpec = tween(if (animate) UnscrollMotion.TAB_MS else 0),
          label = "nav_fg_${dest.route}",
        )
        val interaction = remember { MutableInteractionSource() }
        Column(
          modifier = Modifier
            .weight(1f)
            .height(56.dp)
            .padding(horizontal = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .clickable(
              interactionSource = interaction,
              indication = null,
              role = Role.Tab,
            ) { onSelect(dest) }
            .testTag("bottom_nav_${dest.route}"),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
        ) {
          Icon(
            imageVector = dest.icon,
            contentDescription = dest.label,
            tint = fgColor,
            modifier = Modifier.size(21.dp),
          )
          Spacer(Modifier.height(2.dp))
          Text(
            text = dest.label,
            fontFamily = InterFontFamily,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            fontSize = 11.sp,
            color = fgColor,
            maxLines = 1,
          )
        }
      }
    }
  }
}

@Composable
private fun UnscrollNavRail(
  currentRoute: String,
  animate: Boolean,
  onSelect: (BottomNavDestination) -> Unit,
) {
  val c = UnscrollThemeTokens.colors
  Column(
    modifier = Modifier
      .fillMaxHeight()
      .width(88.dp)
      .background(c.secondaryBackground)
      .windowInsetsPadding(WindowInsets.statusBars)
      .navigationBarsPadding()
      .padding(vertical = 18.dp, horizontal = 8.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    BottomNavDestination.entries.forEach { dest ->
      val selected = currentRoute == dest.route
      val bgColor by animateColorAsState(
        targetValue = if (selected) c.navSelectedContainer else Color.Transparent,
        animationSpec = tween(if (animate) UnscrollMotion.TAB_MS else 0),
        label = "rail_bg_${dest.route}",
      )
      val fgColor by animateColorAsState(
        targetValue = if (selected) c.navSelectedContent else c.textSecondary,
        animationSpec = tween(if (animate) UnscrollMotion.TAB_MS else 0),
        label = "rail_fg_${dest.route}",
      )
      val interaction = remember { MutableInteractionSource() }
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .height(60.dp)
          .clip(RoundedCornerShape(14.dp))
          .background(bgColor)
          .clickable(
            interactionSource = interaction,
            indication = null,
            role = Role.Tab,
          ) { onSelect(dest) }
          .testTag("rail_nav_${dest.route}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        Icon(
          imageVector = dest.icon,
          contentDescription = dest.label,
          tint = fgColor,
          modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.height(3.dp))
        Text(
          text = dest.label,
          fontFamily = InterFontFamily,
          fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
          fontSize = 11.sp,
          color = fgColor,
        )
      }
    }
  }
}
