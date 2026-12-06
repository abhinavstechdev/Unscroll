package com.example.tracking

import android.content.Context
import android.os.Build
import android.os.PowerManager
import com.example.BuildConfig
import com.example.coach.AccountabilityCoachEngine
import com.example.coach.AlertTrigger
import com.example.data.local.DiagnosticLogEntity
import com.example.data.local.GoalEntity
import com.example.data.local.ScrollingSessionEntity
import com.example.data.local.UnscrollRepository
import com.example.data.local.UserPreferences
import com.example.model.OverlayKind
import com.example.model.ShortFormPlatform
import com.example.model.TrackingStatus
import com.example.util.ActiveBlockDecision
import com.example.util.DateUtils
import com.example.util.FrictionGuard
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class TrackingTestState(
  val targetPlatform: ShortFormPlatform,
  val isRunning: Boolean = true,
  val startedAtMs: Long = System.currentTimeMillis(),
  val stageAppDetected: Boolean = false,
  val stageShortFormDetected: Boolean = false,
  val stageScrollDetected: Boolean = false,
  val stageTransitionDetected: Boolean = false,
  val stageVideosCounted: Int = 0,
  val stageDurationSec: Int = 0,
  val stagePersistedToDb: Boolean = false,
  val capturedEventsCount: Int = 0,
  val lastDiagnosticDetail: String = "Open the target app and swipe through 2–3 short-form videos.",
  val failureStageHint: String? = null,
)

data class TrackingRuntimeState(
  val status: TrackingStatus = TrackingStatus.PERMISSION_REQUIRED,
  val activePlatform: ShortFormPlatform? = null,
  val isInShortFormFeed: Boolean = false,
  val currentForegroundPackage: String? = null,
  val currentForegroundAppLabel: String = "Unscroll",
  val shortFormInterfaceStatus: String = "Inactive",
  val sessionStatusLabel: String = "Idle",
  val currentSessionDurationSec: Int = 0,
  val currentSessionVideos: Int = 0,
  val sessionScrollCount: Int = 0,
  val sessionTransitionCount: Int = 0,
  val lastRawEventLabel: String = "None yet",
  val lastIgnoredReason: String? = null,
  val lastDetectionMs: Long = 0L,
  val lastRecordedActivityMs: Long = 0L,
  val lastActivitySaveMs: Long = 0L,
  val lastReason: String = "Waiting for monitored platform",
  val isServiceRunning: Boolean = false,
  val isAccessibilityConnected: Boolean = false,
  val isBatteryUnrestricted: Boolean = false,
  val isScreenInteractive: Boolean = true,
  val platformLastDetectedMs: Map<String, Long> = emptyMap(),
  val recentTrackingErrors: List<String> = emptyList(),
  val activeInterventionPreview: InterventionPayload? = null,
  val activeMindfulDelayPreview: MindfulDelayPayload? = null,
  val activeHardBlockPreview: HardBlockPayload? = null,
  val testMode: TrackingTestState? = null,
)

class TrackingCoordinator(
  private val context: Context,
  private val repository: UnscrollRepository,
) {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private val sessionLock = Any()
  private val sessionTracker = ShortFormSessionTracker()
  private val overlayManager = InterventionOverlayManager(context)

  private val _runtimeState = MutableStateFlow(TrackingRuntimeState())
  val runtimeState: StateFlow<TrackingRuntimeState> = _runtimeState.asStateFlow()

  @Volatile
  private var latestPrefs: UserPreferences = UserPreferences()
  @Volatile
  private var latestGoals: List<GoalEntity> = emptyList()
  private var lastKnownDateKey: String = DateUtils.todayKey()
  private var lastUsageSyncMs: Long = 0L
  private var lastForegroundCrossCheckMs: Long = 0L
  private var lastAutoBackActionMs: Long = 0L
  private var lastBlockLogMs: Long = 0L
  private val lastOpeningDelayByPlatform = HashMap<String, Long>()

  init {
    scope.launch {
      repository.userPreferences.collect { prefs ->
        latestPrefs = prefs
        refreshTrackingStatus()
      }
    }
    scope.launch {
      repository.observeGoals().collect { goals ->
        latestGoals = goals
      }
    }
  }

  fun onAccessibilityConnectionChanged(connected: Boolean) {
    scope.launch {
      repository.logDiagnostic(
        level = if (connected) "INFO" else "WARN",
        source = "AccessibilityService",
        message = if (connected) "Accessibility service connected." else "Accessibility service disconnected or revoked.",
      )
      if (!connected) {
        finalizeActiveSessionIfAny(System.currentTimeMillis())
      }
      refreshTrackingStatus()
    }
  }

  fun onForegroundServiceStateChanged(running: Boolean) {
    _runtimeState.value = _runtimeState.value.copy(isServiceRunning = running)
    refreshTrackingStatus()
  }

  fun onScreenInteractiveChanged(interactive: Boolean) {
    val now = System.currentTimeMillis()
    _runtimeState.value = _runtimeState.value.copy(isScreenInteractive = interactive)
    if (!interactive) {
      scope.launch {
        finalizeActiveSessionIfAny(now)
        overlayManager.dismiss()
      }
    }
  }

  fun refreshTrackingStatus() {
    val prefs = latestPrefs
    val usageGranted = PermissionChecker.isUsageAccessGranted(context)
    val a11yGranted = PermissionChecker.isAccessibilityEnabled(context)
    val a11yConnected = ShortFormAccessibilityService.isConnected
    val batteryUnrestricted = PermissionChecker.isBatteryOptimizationIgnored(context)
    val serviceRunning = _runtimeState.value.isServiceRunning || TrackingForegroundService.isInstanceRunning
    val anyInstalled = ShortFormPlatform.entries.any { PermissionChecker.isPlatformInstalled(context, it) }
    val anyMonitored = prefs.monitorInstagram || prefs.monitorYouTube || prefs.monitorTikTok

    val status = when {
      !usageGranted || !a11yGranted -> TrackingStatus.PERMISSION_REQUIRED
      prefs.trackingPaused -> TrackingStatus.PAUSED
      !a11yConnected || !serviceRunning -> TrackingStatus.INTERRUPTED
      !anyInstalled || !anyMonitored -> TrackingStatus.PLATFORM_UNAVAILABLE
      else -> TrackingStatus.ACTIVE
    }

    _runtimeState.value = _runtimeState.value.copy(
      status = status,
      isServiceRunning = serviceRunning,
      isAccessibilityConnected = a11yConnected,
      isBatteryUnrestricted = batteryUnrestricted,
    )
  }

  fun restartTracking() {
    val now = System.currentTimeMillis()
    scope.launch {
      finalizeActiveSessionIfAny(now)
      repository.logDiagnostic("INFO", "TrackingCoordinator", "Manual tracking service restart requested.")
      TrackingForegroundService.restart(context)
      refreshTrackingStatus()
    }
  }

  fun onHostAppResumed() {
    val cur = _runtimeState.value
    if (cur.currentForegroundPackage != context.packageName) {
      handleNonMonitoredAppForeground(context.packageName)
    }
  }

  fun recordRawAccessibilityEvent(platform: ShortFormPlatform, eventTypeName: String) {
    val now = System.currentTimeMillis()
    val cur = _runtimeState.value
    val updatedTest = cur.testMode?.let { test ->
      if (test.isRunning && test.targetPlatform == platform) {
        test.copy(
          stageAppDetected = true,
          capturedEventsCount = test.capturedEventsCount + 1,
          lastDiagnosticDetail = "Receiving $eventTypeName events from ${platform.displayName}.",
        )
      } else test
    }
    _runtimeState.value = cur.copy(
      currentForegroundPackage = platform.packageNames.first(),
      currentForegroundAppLabel = platform.shortName,
      lastRawEventLabel = "${platform.shortName} · $eventTypeName (${DateUtils.formatTime(now)})",
      testMode = updatedTest,
    )
  }

  fun handleAccessibilitySnapshot(snapshot: DetectionSnapshot) {
    val now = System.currentTimeMillis()
    val prefs = latestPrefs
    if (prefs.trackingPaused) {
      _runtimeState.value = _runtimeState.value.copy(
        lastIgnoredReason = "Tracking paused by user",
        lastReason = snapshot.reason,
      )
      return
    }
    if (!prefs.isPlatformMonitored(snapshot.platform)) {
      _runtimeState.value = _runtimeState.value.copy(
        lastIgnoredReason = "${snapshot.platform.shortName} monitoring is disabled",
        lastReason = snapshot.reason,
      )
      return
    }
    if (!isDeviceInteractive()) return

    val todayKey = DateUtils.todayKey(now)
    scope.launch {
      val wasInFeedBefore = synchronized(sessionLock) { sessionTracker.isInShortFormFeed }
      val prevPlatform = synchronized(sessionLock) { sessionTracker.activePlatform }
      if (prevPlatform != null && prevPlatform != snapshot.platform) {
        finalizeActiveSessionIfAny(now)
      }
      val justEnteredFeed = snapshot.isInShortFormFeed && (!wasInFeedBefore || prevPlatform != snapshot.platform)

      val (outcome, shouldFinalizeNonFeed) = synchronized(sessionLock) {
        val out = sessionTracker.onSnapshot(
          snapshot = snapshot,
          nowMs = now,
          dateKey = todayKey,
          strictMode = prefs.strictSessionDetection,
        )
        val shouldFinalize = !snapshot.isInShortFormFeed && !snapshot.isTemporaryOverlay && prevPlatform == snapshot.platform
        out to shouldFinalize
      }

      var savedToDb = false
      if (outcome.countedNewView) {
        runCatching {
          repository.recordVideoDetection(
            platform = snapshot.platform,
            isRevisited = outcome.isRevisited,
            nowMs = now,
          )
          savedToDb = true
        }.onFailure { err ->
          recordError("RoomSave", "Failed saving video count: ${err.message}")
        }
        evaluateThresholdsAndIntervene(snapshot.platform, now)
      }

      if (snapshot.isInShortFormFeed) {
        evaluateActiveFriction(
          platform = snapshot.platform,
          justEnteredFeed = justEnteredFeed,
          todayKey = todayKey,
          nowMs = now,
        )
      } else if (!snapshot.isTemporaryOverlay) {
        scope.launch(Dispatchers.Main) {
          if (overlayManager.currentKind == OverlayKind.MINDFUL_DELAY) {
            overlayManager.dismiss()
          }
        }
      }

      if (shouldFinalizeNonFeed) {
        finalizeActiveSessionIfAny(now)
      }

      val snapshotState = synchronized(sessionLock) {
        val startMs = sessionTracker.sessionStartMs
        val durSec = if (startMs > 0L && now >= startMs && sessionTracker.isInShortFormFeed) {
          ((now - startMs) / 1000L).toInt().coerceIn(0, 86_400)
        } else 0
        Triple(
          Triple(sessionTracker.activePlatform, sessionTracker.isInShortFormFeed, sessionTracker.isOverlayOrPaused),
          Triple(durSec, sessionTracker.sessionVideosViewed, sessionTracker.sessionScrollActions),
          sessionTracker.sessionVideoTransitions,
        )
      }
      val activePlat = snapshotState.first.first
      val inFeed = snapshotState.first.second
      val pausedOverlay = snapshotState.first.third
      val sessionDurSec = snapshotState.second.first
      val sessionVideos = snapshotState.second.second
      val sessionScrolls = snapshotState.second.third
      val sessionTransitions = snapshotState.third

      val cur = _runtimeState.value
      val updatedPlatformMap = cur.platformLastDetectedMs.toMutableMap().apply {
        put(snapshot.platform.id, now)
      }
      val interfaceStatus = when {
        snapshot.isTemporaryOverlay -> "${snapshot.platform.shortName} overlay/comments"
        snapshot.isInShortFormFeed -> "Active: ${snapshot.platform.displayName}"
        else -> "${snapshot.platform.shortName} non-feed (${snapshot.reason})"
      }
      val sessionLabel = when {
        pausedOverlay -> "Paused (Overlay)"
        inFeed -> "Active (${snapshot.platform.shortName})"
        else -> "Idle"
      }

      val updatedTest = cur.testMode?.let { test ->
        if (test.isRunning && test.targetPlatform == snapshot.platform) {
          val appOk = true
          val feedOk = test.stageShortFormDetected || snapshot.isInShortFormFeed
          val videos = maxOf(test.stageVideosCounted, sessionVideos)
          val transOk = test.stageTransitionDetected || sessionTransitions >= 2 || videos >= 2
          val persistedOk = test.stagePersistedToDb || savedToDb
          val detail = when {
            snapshot.isTemporaryOverlay -> "Detected temporary overlay/comments sheet."
            snapshot.isInShortFormFeed && outcome.countedNewView -> "Counted video #$videos in ${snapshot.platform.displayName}."
            snapshot.isInShortFormFeed -> "Short-form interface verified (${outcome.ignoredReason ?: "watching current video"})."
            else -> "App foregrounded (${snapshot.reason}). Open the Reels/Shorts/For You tab."
          }
          test.copy(
            stageAppDetected = appOk,
            stageShortFormDetected = feedOk,
            stageTransitionDetected = transOk,
            stageVideosCounted = videos,
            stageDurationSec = maxOf(test.stageDurationSec, sessionDurSec),
            stagePersistedToDb = persistedOk,
            lastDiagnosticDetail = detail,
            failureStageHint = computeFailureHint(
              appOk = appOk,
              feedOk = feedOk,
              scrollOk = test.stageScrollDetected,
              transitionOk = transOk,
              videos = videos,
              persisted = persistedOk,
            ),
          )
        } else test
      }

      _runtimeState.value = cur.copy(
        activePlatform = activePlat,
        isInShortFormFeed = inFeed,
        currentForegroundPackage = snapshot.platform.packageNames.first(),
        currentForegroundAppLabel = snapshot.platform.shortName,
        shortFormInterfaceStatus = interfaceStatus,
        sessionStatusLabel = sessionLabel,
        currentSessionDurationSec = sessionDurSec,
        currentSessionVideos = sessionVideos,
        sessionScrollCount = sessionScrolls,
        sessionTransitionCount = sessionTransitions,
        lastDetectionMs = if (snapshot.isInShortFormFeed) now else cur.lastDetectionMs,
        lastRecordedActivityMs = if (outcome.countedNewView) now else cur.lastRecordedActivityMs,
        lastActivitySaveMs = if (savedToDb) now else cur.lastActivitySaveMs,
        lastIgnoredReason = outcome.ignoredReason ?: cur.lastIgnoredReason,
        lastReason = snapshot.reason,
        platformLastDetectedMs = updatedPlatformMap,
        testMode = updatedTest,
      )
      refreshTrackingStatus()
    }
  }

  fun handleScrollGesture(platform: ShortFormPlatform) {
    val now = System.currentTimeMillis()
    val prefs = latestPrefs
    if (prefs.trackingPaused || !prefs.isPlatformMonitored(platform)) return
    if (!isDeviceInteractive()) return

    val cur = _runtimeState.value
    val updatedTest = cur.testMode?.let { test ->
      if (test.isRunning && test.targetPlatform == platform) {
        test.copy(
          stageAppDetected = true,
          stageScrollDetected = true,
          lastDiagnosticDetail = "Scroll gesture received on ${platform.shortName}; verifying next video...",
        )
      } else test
    }

    val (scrollAccepted, scrollCount) = synchronized(sessionLock) {
      val accepted = sessionTracker.onScrollGesture(platform, now)
      accepted to sessionTracker.sessionScrollActions
    }
    if (scrollAccepted) {
      _runtimeState.value = cur.copy(
        sessionScrollCount = scrollCount,
        testMode = updatedTest,
      )
      scope.launch {
        runCatching {
          repository.recordScrollAction(platform, now)
        }.onFailure { err ->
          recordError("RoomSave", "Failed saving scroll action: ${err.message}")
        }
      }
    } else if (updatedTest != cur.testMode) {
      _runtimeState.value = cur.copy(testMode = updatedTest)
    }
  }

  fun handleNonMonitoredAppForeground(packageName: String) {
    val now = System.currentTimeMillis()
    val label = if (packageName == context.packageName) "Unscroll" else packageName.substringAfterLast('.').replaceFirstChar { it.uppercase() }
    _runtimeState.value = _runtimeState.value.copy(
      currentForegroundPackage = packageName,
      currentForegroundAppLabel = label,
      shortFormInterfaceStatus = "Inactive ($label)",
    )
    val hasActive = synchronized(sessionLock) { sessionTracker.activePlatform != null }
    if (hasActive) {
      scope.launch {
        finalizeActiveSessionIfAny(now)
      }
    }
  }

  suspend fun onServiceTick(nowMs: Long = System.currentTimeMillis()) {
    val todayKey = DateUtils.todayKey(nowMs)
    if (todayKey != lastKnownDateKey) {
      handleDayRollover(lastKnownDateKey, nowMs)
      lastKnownDateKey = todayKey
    }

    val prefs = latestPrefs
    refreshTrackingStatus()

    val activePlat = synchronized(sessionLock) { sessionTracker.activePlatform }
    if (activePlat != null && nowMs - lastForegroundCrossCheckMs >= 3_000L) {
      lastForegroundCrossCheckMs = nowMs
      val recentPkg = UsageStatsHelper.queryRecentForegroundPackage(context, lookbackMs = 15_000L, nowMs = nowMs)
      if (recentPkg != null && recentPkg !in activePlat.packageNames &&
        recentPkg != "com.android.systemui" && recentPkg != "com.vivo.upslide"
      ) {
        // User left the monitored platform (cross-checked via UsageEvents)
        handleNonMonitoredAppForeground(recentPkg)
        return
      }
    }

    val activeTickSnapshot = synchronized(sessionLock) {
      val plat = sessionTracker.activePlatform
      val startMs = sessionTracker.sessionStartMs
      if (isDeviceInteractive() && !prefs.trackingPaused &&
        sessionTracker.isInShortFormFeed && !sessionTracker.isOverlayOrPaused &&
        plat != null && startMs > 0L && nowMs >= startMs && prefs.isPlatformMonitored(plat)
      ) {
        val durSec = ((nowMs - startMs) / 1000L).toInt().coerceIn(1, 86_400)
        Triple(
          plat,
          durSec,
          Triple(sessionTracker.sessionVideosViewed, sessionTracker.sessionScrollActions, sessionTracker.sessionVideoTransitions),
        )
      } else {
        null
      }
    }

    if (activeTickSnapshot != null) {
      val platform = activeTickSnapshot.first
      val sessionDurSec = activeTickSnapshot.second
      val sessionVideos = activeTickSnapshot.third.first
      val sessionScrolls = activeTickSnapshot.third.second
      val sessionTransitions = activeTickSnapshot.third.third

      val todayStats = repository.observeStatsForDate(todayKey).first()
      val totalShortFormTodayMs = todayStats.sumOf { it.shortFormTimeMs }
      val limitMs = prefs.dailyTimeLimitMinutes * 60_000L
      val overDelta = if (totalShortFormTodayMs >= limitMs) 1000L else 0L

      var tickSaved = false
      runCatching {
        repository.recordTimeTick(
          platform = platform,
          deltaShortFormMs = 1000L,
          deltaAppUsageMs = 1000L,
          deltaOverBudgetMs = overDelta,
          nowMs = nowMs,
        )
        tickSaved = true
      }.onFailure { err ->
        recordError("TimeTick", "Failed recording tick: ${err.message}")
      }

      val cur = _runtimeState.value
      val updatedTest = cur.testMode?.let { test ->
        if (test.isRunning && test.targetPlatform == platform) {
          test.copy(
            stageDurationSec = maxOf(test.stageDurationSec, sessionDurSec),
            stagePersistedToDb = test.stagePersistedToDb || tickSaved,
          )
        } else test
      }
      _runtimeState.value = cur.copy(
        currentSessionDurationSec = sessionDurSec,
        currentSessionVideos = sessionVideos,
        sessionScrollCount = sessionScrolls,
        sessionTransitionCount = sessionTransitions,
        lastRecordedActivityMs = nowMs,
        lastActivitySaveMs = if (tickSaved) nowMs else cur.lastActivitySaveMs,
        testMode = updatedTest,
      )

      if (sessionDurSec % 10 == 0) {
        evaluateThresholdsAndIntervene(platform, nowMs)
      }

      // Check active Watch Intention expiry & live daily-limit Hard Feed Blocker during active viewing
      if (prefs.intentionPlatformId == platform.id &&
        prefs.intentionExpiresAtMs > 0L &&
        nowMs >= prefs.intentionExpiresAtMs
      ) {
        val chosenMin = prefs.intentionMinutes.coerceAtLeast(1)
        repository.prefs.update {
          it.copy(intentionPlatformId = "", intentionExpiresAtMs = 0L, intentionMinutes = 0)
        }
        showIntentionExpiredIntervention(platform, chosenMin, todayKey, nowMs)
      }

      val liveDecision = FrictionGuard.evaluateBlockDecision(
        prefs = prefs,
        goals = latestGoals,
        todayVideos = todayStats.sumOf { it.videosViewed },
        todayShortFormMs = totalShortFormTodayMs,
        nowMs = nowMs,
      )
      if (liveDecision != null) {
        triggerHardBlock(platform, liveDecision, nowMs)
      }
    }

    // Periodically sync UsageStatsManager foreground duration every 60s
    if (nowMs - lastUsageSyncMs >= 60_000L) {
      lastUsageSyncMs = nowMs
      val usageMap = UsageStatsHelper.queryTodayPlatformAppUsageMs(context, nowMs)
      usageMap.forEach { (platform, usageMs) ->
        repository.syncTotalAppUsageFromSystem(todayKey, platform, usageMs)
      }
    }
  }

  fun startTrackingTest(platform: ShortFormPlatform) {
    val now = System.currentTimeMillis()
    scope.launch {
      repository.logDiagnostic("INFO", "TestMode", "Started Tracking Test Mode for ${platform.displayName}.")
    }
    _runtimeState.value = _runtimeState.value.copy(
      testMode = TrackingTestState(
        targetPlatform = platform,
        isRunning = true,
        startedAtMs = now,
        lastDiagnosticDetail = "Ready. Tap 'Open ${platform.shortName}' and swipe through 2–3 videos.",
      ),
    )
  }

  fun stopTrackingTest() {
    val cur = _runtimeState.value
    val test = cur.testMode ?: return
    val updated = test.copy(
      isRunning = false,
      failureStageHint = computeFailureHint(
        appOk = test.stageAppDetected,
        feedOk = test.stageShortFormDetected,
        scrollOk = test.stageScrollDetected,
        transitionOk = test.stageTransitionDetected,
        videos = test.stageVideosCounted,
        persisted = test.stagePersistedToDb,
      ),
    )
    _runtimeState.value = cur.copy(testMode = updated)
  }

  fun clearTrackingTest() {
    _runtimeState.value = _runtimeState.value.copy(testMode = null)
  }

  suspend fun buildPrivacySafeDiagnosticReport(logs: List<DiagnosticLogEntity>): String {
    val cur = _runtimeState.value
    val perms = PermissionChecker.evaluateAllPermissions(context)
    val prefs = latestPrefs
    return buildString {
      appendLine("Unscroll Diagnostic Report (Privacy-Safe · Offline)")
      appendLine("Generated: ${DateUtils.todayKey()} ${DateUtils.formatTime(System.currentTimeMillis())}")
      appendLine("App: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) | SDK ${Build.VERSION.SDK_INT} (${Build.MANUFACTURER} ${Build.MODEL})")
      appendLine()
      appendLine("--- Runtime Status ---")
      appendLine("Overall Status: ${cur.status.label}")
      appendLine("Foreground Service Running: ${cur.isServiceRunning}")
      appendLine("Accessibility Connected: ${cur.isAccessibilityConnected}")
      appendLine("Battery Unrestricted: ${cur.isBatteryUnrestricted}")
      appendLine("Screen Interactive: ${cur.isScreenInteractive}")
      appendLine("Foreground App: ${cur.currentForegroundAppLabel}")
      appendLine("Short-Form Interface: ${cur.shortFormInterfaceStatus}")
      appendLine("Session Status: ${cur.sessionStatusLabel} (dur=${cur.currentSessionDurationSec}s, videos=${cur.currentSessionVideos}, scrolls=${cur.sessionScrollCount}, transitions=${cur.sessionTransitionCount})")
      appendLine("Last Accessibility Event: ${cur.lastRawEventLabel}")
      appendLine("Last Video Detection: ${if (cur.lastDetectionMs > 0L) DateUtils.formatTime(cur.lastDetectionMs) else "None"}")
      appendLine("Last Activity Save: ${if (cur.lastActivitySaveMs > 0L) DateUtils.formatTime(cur.lastActivitySaveMs) else "None"}")
      appendLine("Last Ignored Reason: ${cur.lastIgnoredReason ?: "None"}")
      appendLine("Detector Signal: ${cur.lastReason}")
      appendLine()
      appendLine("--- Permissions ---")
      perms.forEach { item ->
        appendLine("${item.kind.title}: ${if (item.isGranted) "GRANTED" else "MISSING"}")
      }
      appendLine()
      appendLine("--- Platform Coverage ---")
      ShortFormPlatform.entries.forEach { p ->
        val installed = PermissionChecker.isPlatformInstalled(context, p)
        val monitored = prefs.isPlatformMonitored(p)
        val lastMs = cur.platformLastDetectedMs[p.id] ?: 0L
        appendLine("${p.displayName}: installed=$installed, monitored=$monitored, lastDetected=${if (lastMs > 0L) DateUtils.formatTime(lastMs) else "Never"}")
      }
      cur.testMode?.let { test ->
        appendLine()
        appendLine("--- Test Mode (${test.targetPlatform.displayName}) ---")
        appendLine("Running=${test.isRunning}, Events=${test.capturedEventsCount}")
        appendLine("Stages: App=${test.stageAppDetected}, Feed=${test.stageShortFormDetected}, Scroll=${test.stageScrollDetected}, Transition=${test.stageTransitionDetected}, Videos=${test.stageVideosCounted}, Duration=${test.stageDurationSec}s, Saved=${test.stagePersistedToDb}")
        appendLine("Detail: ${test.lastDiagnosticDetail}")
        test.failureStageHint?.let { appendLine("Hint: $it") }
      }
      if (cur.recentTrackingErrors.isNotEmpty()) {
        appendLine()
        appendLine("--- Recent Errors ---")
        cur.recentTrackingErrors.forEach { appendLine("- $it") }
      }
      if (logs.isNotEmpty()) {
        appendLine()
        appendLine("--- Recent Logs ---")
        logs.take(10).forEach { log ->
          appendLine("[${DateUtils.formatTime(log.timestampMs)}][${log.level}][${log.source}] ${log.message}")
        }
      }
    }
  }

  private fun computeFailureHint(
    appOk: Boolean,
    feedOk: Boolean,
    scrollOk: Boolean,
    transitionOk: Boolean,
    videos: Int,
    persisted: Boolean,
  ): String? {
    val cur = _runtimeState.value
    return when {
      !cur.isAccessibilityConnected -> "Accessibility Service is disconnected. Re-enable Unscroll in Android Accessibility Settings."
      !cur.isServiceRunning -> "Background foreground service is stopped. Tap Restart Tracking."
      !appOk -> "No events received from the target app. Verify Accessibility Service is enabled and Unrestricted Battery is allowed."
      !feedOk -> "App opened, but the short-form video feed wasn't matched. Ensure you entered the full-screen Reels/Shorts/For You player."
      videos == 0 -> "Feed matched, waiting to confirm the first video frame."
      !scrollOk -> "First video counted; swipe to the next video to verify scroll detection."
      !transitionOk -> "Scroll detected; pause at least 1s on the next video so the transition settles."
      !persisted -> "Video detected in memory, waiting for Room persistence confirmation."
      else -> null
    }
  }

  private suspend fun finalizeActiveSessionIfAny(nowMs: Long) {
    val summary = synchronized(sessionLock) { sessionTracker.endSession(nowMs) } ?: run {
      _runtimeState.value = _runtimeState.value.copy(
        activePlatform = null,
        isInShortFormFeed = false,
        sessionStatusLabel = "Idle",
        currentSessionDurationSec = 0,
        currentSessionVideos = 0,
        sessionScrollCount = 0,
        sessionTransitionCount = 0,
      )
      return
    }
    val prefs = latestPrefs
    val todayStats = repository.observeStatsForDate(DateUtils.dateKeyForMillis(summary.startTimeMs)).first()
    val totalTodayMs = todayStats.sumOf { it.shortFormTimeMs }
    val exceededBudget = totalTodayMs > prefs.dailyTimeLimitMinutes * 60_000L

    var savedSession = false
    runCatching {
      repository.recordCompletedSession(
        ScrollingSessionEntity(
          dateKey = DateUtils.dateKeyForMillis(summary.startTimeMs),
          platformId = summary.platform.id,
          startTimeMs = summary.startTimeMs,
          endTimeMs = summary.endTimeMs,
          durationSec = summary.durationSec,
          videosViewed = summary.videosViewed,
          videoTransitions = summary.videoTransitions,
          scrollActions = summary.scrollActions,
          revisitedCount = summary.revisitedCount,
          exceededBudget = exceededBudget,
        )
      )
      savedSession = true
    }.onFailure { err ->
      recordError("SessionSave", "Failed saving session: ${err.message}")
    }

    val cur = _runtimeState.value
    _runtimeState.value = cur.copy(
      activePlatform = null,
      isInShortFormFeed = false,
      sessionStatusLabel = "Idle",
      currentSessionDurationSec = 0,
      currentSessionVideos = 0,
      sessionScrollCount = 0,
      sessionTransitionCount = 0,
      lastActivitySaveMs = if (savedSession) nowMs else cur.lastActivitySaveMs,
    )
  }

  private fun recordError(source: String, msg: String) {
    val entry = "$source: $msg"
    val cur = _runtimeState.value
    val nextErrors = (listOf(entry) + cur.recentTrackingErrors).take(8)
    _runtimeState.value = cur.copy(recentTrackingErrors = nextErrors)
    scope.launch {
      repository.logDiagnostic("ERROR", source, msg)
    }
  }

  private suspend fun evaluateThresholdsAndIntervene(platform: ShortFormPlatform, nowMs: Long) {
    val prefs = latestPrefs
    val todayKey = DateUtils.todayKey(nowMs)
    val todayStats = repository.observeStatsForDate(todayKey).first()
    val todayVideos = todayStats.sumOf { it.videosViewed }
    val todayShortFormMs = todayStats.sumOf { it.shortFormTimeMs }
    val todayMin = (todayShortFormMs / 60_000L).toInt()
    val (sessionDurSec, sessionVideos) = synchronized(sessionLock) {
      val s = sessionTracker.sessionStartMs
      val d = if (s > 0L && nowMs >= s) ((nowMs - s) / 1000L).toInt().coerceIn(0, 86_400) else 0
      d to sessionTracker.sessionVideosViewed
    }
    val sessionMin = sessionDurSec / 60
    val minuteOfDay = DateUtils.currentMinuteOfDay(nowMs)

    val restrictedLabel = when {
      prefs.studyHoursEnabled && DateUtils.isMinuteInWindow(minuteOfDay, prefs.studyStartMinute, prefs.studyEndMinute) ->
        "Study Hours"
      prefs.workHoursEnabled && DateUtils.isMinuteInWindow(minuteOfDay, prefs.workStartMinute, prefs.workEndMinute) ->
        "Work Hours"
      prefs.bedtimeEnabled && DateUtils.isMinuteInWindow(minuteOfDay, prefs.bedtimeStartMinute, prefs.bedtimeEndMinute) ->
        "Bedtime"
      else -> null
    }

    val triggerAndKey: Pair<AlertTrigger, String>? = when {
      restrictedLabel != null && sessionVideos >= 3 ->
        AlertTrigger.RestrictedPeriod(restrictedLabel) to "restricted_$restrictedLabel"
      todayMin > prefs.dailyTimeLimitMinutes && (todayMin - prefs.dailyTimeLimitMinutes) >= 30 ->
        AlertTrigger.OverBudget(todayMin - prefs.dailyTimeLimitMinutes) to "over_budget_30"
      todayMin >= prefs.dailyTimeLimitMinutes ->
        AlertTrigger.DailyLimitReached("${prefs.dailyTimeLimitMinutes}m") to "daily_time_limit"
      todayVideos >= prefs.dailyVideoLimit ->
        AlertTrigger.DailyLimitReached("${prefs.dailyVideoLimit} videos") to "daily_video_limit"
      sessionMin >= prefs.sessionAlertMinutes ->
        AlertTrigger.ContinuousSession(sessionMin) to "session_${prefs.sessionAlertMinutes}"
      todayVideos > 0 && todayVideos % prefs.videoAlertThreshold == 0 ->
        AlertTrigger.VideoCountMilestone(todayVideos, sessionDurSec) to "videos_$todayVideos"
      else -> null
    }

    if (triggerAndKey != null) {
      val (trigger, dedupKey) = triggerAndKey
      AccountabilityNotifier.maybeSendAccountabilityAlert(
        context = context,
        prefs = prefs,
        trigger = trigger,
        dedupKey = dedupKey,
        nowMs = nowMs,
      )

      if (prefs.interventionPopupsEnabled && nowMs >= prefs.snoozedUntilMs) {
        val message = AccountabilityCoachEngine.generateInterventionMessage(
          personality = prefs.coachPersonality,
          platform = platform,
          sessionVideos = sessionTracker.sessionVideosViewed,
          sessionDurationSec = sessionDurSec,
          todayVideos = todayVideos,
          todayShortFormMs = todayShortFormMs,
          dailyTimeLimitMinutes = prefs.dailyTimeLimitMinutes,
          isRestrictedWindow = restrictedLabel != null,
        )
        val payload = InterventionPayload(
          platform = platform,
          sessionVideos = sessionTracker.sessionVideosViewed,
          sessionDurationSec = sessionDurSec,
          todayVideos = todayVideos,
          remainingBudgetMin = prefs.dailyTimeLimitMinutes - todayMin,
          message = message,
          triggerKey = dedupKey,
          canExitViaAccessibility = ShortFormAccessibilityService.isConnected,
          antiBypassMode = FrictionGuard.effectiveAntiBypassMode(prefs),
          antiBypassCooldownSec = prefs.antiBypassCooldownSeconds,
          antiBypassPinHash = prefs.antiBypassPinHash,
        )

        scope.launch(Dispatchers.Main) {
          overlayManager.showOverlay(
            payload = payload,
            cooldownMinutes = prefs.notificationCooldownMinutes,
            onStopScrolling = {
              ShortFormAccessibilityService.requestExitToHome()
            },
            onTakeBreak = {
              ShortFormAccessibilityService.requestExitToHome()
              scope.launch {
                repository.prefs.update { it.copy(snoozedUntilMs = System.currentTimeMillis() + 15 * 60_000L) }
              }
            },
            onContinue5Min = {
              scope.launch {
                repository.prefs.update { it.copy(snoozedUntilMs = System.currentTimeMillis() + 5 * 60_000L) }
              }
            },
            onDismiss = {},
          )
        }
      }
    }
  }

  private suspend fun evaluateActiveFriction(
    platform: ShortFormPlatform,
    justEnteredFeed: Boolean,
    todayKey: String,
    nowMs: Long,
  ) {
    val prefs = latestPrefs
    val todayStats = repository.observeStatsForDate(todayKey).first()
    val todayVideos = todayStats.sumOf { it.videosViewed }
    val todayShortFormMs = todayStats.sumOf { it.shortFormTimeMs }

    val blockDecision = FrictionGuard.evaluateBlockDecision(
      prefs = prefs,
      goals = latestGoals,
      todayVideos = todayVideos,
      todayShortFormMs = todayShortFormMs,
      nowMs = nowMs,
    )
    if (blockDecision != null) {
      triggerHardBlock(platform, blockDecision, nowMs)
      return
    }

    val lastShownDelay = lastOpeningDelayByPlatform[platform.id] ?: 0L
    if (FrictionGuard.shouldShowOpeningDelay(
        prefs = prefs,
        platform = platform,
        justEnteredFeed = justEnteredFeed,
        hasActiveBlock = false,
        lastShownPlatformMs = lastShownDelay,
        nowMs = nowMs,
      )
    ) {
      lastOpeningDelayByPlatform[platform.id] = nowMs
      if (PermissionChecker.isOverlayGranted(context)) {
        val delayPayload = MindfulDelayPayload(
          platform = platform,
          delaySeconds = prefs.openingDelaySeconds,
          mode = prefs.openingDelayMode,
          todayVideos = todayVideos,
          dailyVideoLimit = prefs.dailyVideoLimit,
          canExitViaAccessibility = ShortFormAccessibilityService.isConnected,
        )
        scope.launch(Dispatchers.Main) {
          overlayManager.showMindfulDelayOverlay(
            payload = delayPayload,
            onContinueWithIntention = { chosenMinutes ->
              val expiresAt = System.currentTimeMillis() + chosenMinutes * 60_000L
              scope.launch {
                repository.prefs.update {
                  it.copy(
                    intentionPlatformId = platform.id,
                    intentionExpiresAtMs = expiresAt,
                    intentionMinutes = chosenMinutes,
                  )
                }
                repository.logDiagnostic(
                  "INFO",
                  "OpeningDelay",
                  "Intention set for ${platform.shortName}: ${chosenMinutes}m.",
                )
              }
            },
            onExitFeed = {
              if (!ShortFormAccessibilityService.requestBackOutOfFeed(platform)) {
                ShortFormAccessibilityService.requestExitToHome()
              }
            },
          )
        }
      }
    }
  }

  private fun triggerHardBlock(
    platform: ShortFormPlatform,
    decision: ActiveBlockDecision,
    nowMs: Long,
  ) {
    val prefs = latestPrefs
    if (nowMs - lastBlockLogMs >= 10_000L) {
      lastBlockLogMs = nowMs
      scope.launch {
        repository.logDiagnostic("INFO", "FeedBlocker", "Blocked ${platform.displayName}: ${decision.title}")
      }
    }

    if (PermissionChecker.isOverlayGranted(context)) {
      val payload = HardBlockPayload(
        platform = platform,
        title = decision.title,
        detail = decision.detail,
        reasonKey = decision.reasonKey,
        antiBypassMode = FrictionGuard.effectiveAntiBypassMode(prefs),
        antiBypassCooldownSec = prefs.antiBypassCooldownSeconds,
        antiBypassPinHash = prefs.antiBypassPinHash,
        canExitViaAccessibility = ShortFormAccessibilityService.isConnected,
      )
      scope.launch(Dispatchers.Main) {
        overlayManager.showHardBlockOverlay(
          payload = payload,
          onExitFeed = {
            if (!ShortFormAccessibilityService.requestBackOutOfFeed(platform)) {
              ShortFormAccessibilityService.requestExitToHome()
            }
          },
          onGoHome = {
            ShortFormAccessibilityService.requestExitToHome()
          },
          onEmergencyBypassVerified = {
            scope.launch {
              val until = System.currentTimeMillis() + 5 * 60_000L
              repository.prefs.update { it.copy(hardBlockBypassUntilMs = until) }
              repository.logDiagnostic("WARN", "FeedBlocker", "5-minute emergency unlock used for ${platform.shortName}.")
            }
          },
        )
      }
    } else if (nowMs - lastAutoBackActionMs >= 1_200L) {
      lastAutoBackActionMs = nowMs
      scope.launch(Dispatchers.Main) {
        ShortFormAccessibilityService.requestBackOutOfFeed(platform)
      }
      AccountabilityNotifier.sendFrictionNotification(
        context = context,
        title = "${platform.shortName} Feed Blocked",
        body = decision.detail,
        notificationId = 2902,
      )
    }
  }

  private suspend fun showIntentionExpiredIntervention(
    platform: ShortFormPlatform,
    chosenMinutes: Int,
    todayKey: String,
    nowMs: Long,
  ) {
    val prefs = latestPrefs
    val todayStats = repository.observeStatsForDate(todayKey).first()
    val todayVideos = todayStats.sumOf { it.videosViewed }
    val todayMin = (todayStats.sumOf { it.shortFormTimeMs } / 60_000L).toInt()
    val (durSec, sessVideos) = synchronized(sessionLock) {
      val s = sessionTracker.sessionStartMs
      val d = if (s > 0L && nowMs >= s) ((nowMs - s) / 1000L).toInt().coerceIn(0, 86_400) else 0
      d to sessionTracker.sessionVideosViewed
    }
    val msg = "Your ${chosenMinutes}-minute watch intention on ${platform.shortName} just ended. Ready to step away?"
    AccountabilityNotifier.sendFrictionNotification(
      context = context,
      title = "Watch Intention Complete",
      body = msg,
      notificationId = 2903,
    )
    if (prefs.interventionPopupsEnabled && PermissionChecker.isOverlayGranted(context)) {
      val payload = InterventionPayload(
        platform = platform,
        sessionVideos = sessVideos,
        sessionDurationSec = durSec,
        todayVideos = todayVideos,
        remainingBudgetMin = prefs.dailyTimeLimitMinutes - todayMin,
        message = msg,
        triggerKey = "intention_expired_$nowMs",
        canExitViaAccessibility = ShortFormAccessibilityService.isConnected,
        antiBypassMode = FrictionGuard.effectiveAntiBypassMode(prefs),
        antiBypassCooldownSec = prefs.antiBypassCooldownSeconds,
        antiBypassPinHash = prefs.antiBypassPinHash,
      )
      scope.launch(Dispatchers.Main) {
        overlayManager.showOverlay(
          payload = payload,
          cooldownMinutes = 0,
          onStopScrolling = { ShortFormAccessibilityService.requestBackOutOfFeed(platform) },
          onTakeBreak = {
            ShortFormAccessibilityService.requestExitToHome()
            scope.launch {
              repository.prefs.update { it.copy(snoozedUntilMs = System.currentTimeMillis() + 15 * 60_000L) }
            }
          },
          onContinue5Min = {
            scope.launch {
              repository.prefs.update { it.copy(snoozedUntilMs = System.currentTimeMillis() + 5 * 60_000L) }
            }
          },
          onDismiss = {},
        )
      }
    }
  }

  private suspend fun handleDayRollover(previousDateKey: String, nowMs: Long) {
    finalizeActiveSessionIfAny(nowMs)
    val prefs = latestPrefs
    val prevStats = repository.observeStatsForDate(previousDateKey).first()
    val prevVideos = prevStats.sumOf { it.videosViewed }
    val prevMs = prevStats.sumOf { it.shortFormTimeMs }
    val prevAppMs = prevStats.sumOf { maxOf(it.totalAppUsageMs, it.shortFormTimeMs) }
    val feedback = AccountabilityCoachEngine.generateDashboardFeedback(
      personality = prefs.coachPersonality,
      videosToday = prevVideos,
      shortFormTimeMs = prevMs,
      videosYesterday = 0,
      prefs = prefs,
      isRestrictedWindowActive = false,
      trackingVerified = _runtimeState.value.status == TrackingStatus.ACTIVE,
      totalAppUsageMs = prevAppMs,
      lastDetectionMs = _runtimeState.value.lastDetectionMs,
    )
    val report = repository.generateDailyReportIfMissing(previousDateKey, feedback.message)
    if (prefs.dailyReportNotifications && prevVideos > 0) {
      AccountabilityNotifier.sendReportNotification(
        context = context,
        title = "Yesterday's Unscroll Report",
        body = "${report.totalVideos} videos (${DateUtils.formatDurationMs(report.totalShortFormMs)}). ${report.coachSummary}",
      )
    }
    repository.applyRetentionPolicy()
  }

  fun showInAppInterventionPreview(platform: ShortFormPlatform) {
    val prefs = latestPrefs
    val payload = InterventionPayload(
      platform = platform,
      sessionVideos = maxOf(12, sessionTracker.sessionVideosViewed),
      sessionDurationSec = maxOf(14 * 60, _runtimeState.value.currentSessionDurationSec),
      todayVideos = maxOf(12, sessionTracker.sessionVideosViewed),
      remainingBudgetMin = prefs.dailyTimeLimitMinutes - 14,
      message = AccountabilityCoachEngine.generateInterventionMessage(
        personality = prefs.coachPersonality,
        platform = platform,
        sessionVideos = 12,
        sessionDurationSec = 14 * 60,
        todayVideos = 12,
        todayShortFormMs = 14 * 60_000L,
        dailyTimeLimitMinutes = prefs.dailyTimeLimitMinutes,
        isRestrictedWindow = false,
      ),
      triggerKey = "preview_${System.currentTimeMillis()}",
      canExitViaAccessibility = true,
      antiBypassMode = FrictionGuard.effectiveAntiBypassMode(prefs),
      antiBypassCooldownSec = prefs.antiBypassCooldownSeconds,
      antiBypassPinHash = prefs.antiBypassPinHash,
    )
    _runtimeState.value = _runtimeState.value.copy(activeInterventionPreview = payload)
  }

  fun dismissInAppInterventionPreview() {
    _runtimeState.value = _runtimeState.value.copy(activeInterventionPreview = null)
  }

  fun showInAppMindfulDelayPreview(platform: ShortFormPlatform) {
    val prefs = latestPrefs
    _runtimeState.value = _runtimeState.value.copy(
      activeMindfulDelayPreview = MindfulDelayPayload(
        platform = platform,
        delaySeconds = prefs.openingDelaySeconds,
        mode = prefs.openingDelayMode,
        todayVideos = 18,
        dailyVideoLimit = prefs.dailyVideoLimit,
        canExitViaAccessibility = true,
      ),
    )
  }

  fun dismissInAppMindfulDelayPreview() {
    _runtimeState.value = _runtimeState.value.copy(activeMindfulDelayPreview = null)
  }

  fun showInAppHardBlockPreview(platform: ShortFormPlatform) {
    val prefs = latestPrefs
    _runtimeState.value = _runtimeState.value.copy(
      activeHardBlockPreview = HardBlockPayload(
        platform = platform,
        title = "Daily Video Limit Reached",
        detail = "You've reached ${prefs.dailyVideoLimit} short-form videos today. Feeds are blocked until tomorrow.",
        reasonKey = "preview_block",
        antiBypassMode = FrictionGuard.effectiveAntiBypassMode(prefs),
        antiBypassCooldownSec = prefs.antiBypassCooldownSeconds,
        antiBypassPinHash = prefs.antiBypassPinHash,
        canExitViaAccessibility = true,
      ),
    )
  }

  fun dismissInAppHardBlockPreview() {
    _runtimeState.value = _runtimeState.value.copy(activeHardBlockPreview = null)
  }

  private fun isDeviceInteractive(): Boolean {
    val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
    return pm.isInteractive
  }
}
