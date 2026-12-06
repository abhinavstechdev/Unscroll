package com.example.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.UnscrollApplication
import com.example.coach.AccountabilityCoachEngine
import com.example.coach.CoachFeedback
import com.example.data.local.AccountabilityReportEntity
import com.example.data.local.DailyPlatformStatEntity
import com.example.data.local.DiagnosticLogEntity
import com.example.data.local.GoalEntity
import com.example.data.local.HourlyStatEntity
import com.example.data.local.ScrollingSessionEntity
import com.example.data.local.UserPreferences
import com.example.model.AntiBypassMode
import com.example.model.CoachPersonality
import com.example.model.GoalType
import com.example.model.PermissionKind
import com.example.model.PermissionStatusItem
import com.example.model.ShortFormPlatform
import com.example.model.TrackingStatus
import com.example.tracking.PermissionChecker
import com.example.tracking.TrackingForegroundService
import com.example.tracking.TrackingRuntimeState
import com.example.ui.components.BarChartPoint
import com.example.ui.components.PlatformShareItem
import com.example.util.DateUtils
import com.example.util.FrictionGuard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

enum class AnalyticsRange(val label: String, val daysCount: Int) {
  TODAY("Today", 1),
  YESTERDAY("Yesterday", 1),
  SEVEN_DAYS("7 Days", 7),
  THIRTY_DAYS("30 Days", 30),
  CUSTOM("Custom", 7),
}

data class PlatformBreakdownUi(
  val platform: ShortFormPlatform,
  val isInstalled: Boolean,
  val isMonitored: Boolean,
  val videosViewed: Int,
  val shortFormTimeMs: Long,
  val totalAppUsageMs: Long,
  val scrollActions: Int,
  val sessionsCount: Int,
  val longestSessionSec: Int,
  val avgSecPerVideo: Int,
  val sparkline: List<Float>,
)

data class WeekDayProgressUi(
  val dateKey: String,
  val dayLabel: String,
  val videos: Int,
  val timeMs: Long,
  val status: DayGoalStatus,
)

enum class DayGoalStatus { MET, EXCEEDED, NO_DATA }

data class HomeUiState(
  val videosToday: Int = 0,
  val dailyVideoLimit: Int = 50,
  val scrollingTimeMs: Long = 0L,
  val overBudgetMs: Long = 0L,
  val sessionsCount: Int = 0,
  val longestSessionSec: Int = 0,
  val totalAppUsageMs: Long = 0L,
  val videosYesterday: Int = 0,
  val isTrackingVerified: Boolean = true,
  val platformBreakdown: List<PlatformBreakdownUi> = emptyList(),
  val coachFeedback: CoachFeedback = CoachFeedback("", "", true),
  val recentSessions: List<ScrollingSessionEntity> = emptyList(),
)

data class AnalyticsUiState(
  val selectedRange: AnalyticsRange = AnalyticsRange.TODAY,
  val customStartKey: String = DateUtils.dateKeyDaysAgo(6),
  val customEndKey: String = DateUtils.todayKey(),
  val totalShortFormMs: Long = 0L,
  val totalAppUsageMs: Long = 0L,
  val totalVideos: Int = 0,
  val isTrackingVerified: Boolean = true,
  val comparisonPercent: Int? = null,
  val timeSavedMs: Long? = null,
  val barPoints: List<BarChartPoint> = emptyList(),
  val platformShares: List<PlatformShareItem> = emptyList(),
  val showDonutByTime: Boolean = false,
  val peakPeriodLabel: String = "No data yet",
  val peakPeriodVideos: Int = 0,
  val avgSecPerVideo: Int = 0,
  val sessionsCount: Int = 0,
  val longestSessionSec: Int = 0,
  val overBudgetMs: Long = 0L,
  val mostFrequentPlatform: ShortFormPlatform? = null,
  val sessions: List<ScrollingSessionEntity> = emptyList(),
)

data class GoalsUiState(
  val goals: List<GoalEntity> = emptyList(),
  val todayVideos: Int = 0,
  val todayShortFormMs: Long = 0L,
  val currentSessionSec: Int = 0,
  val longestSessionSec: Int = 0,
  val isRestrictedWindowNow: Boolean = false,
  val weekDays: List<WeekDayProgressUi> = emptyList(),
  val improvementBanner: Pair<String, String>? = null,
)

data class PendingAntiBypassRequest(
  val actionTitle: String,
  val onUnlocked: () -> Unit,
)

@OptIn(ExperimentalCoroutinesApi::class)
class UnscrollViewModel(application: Application) : AndroidViewModel(application) {

  private val app = application as UnscrollApplication
  private val repo = app.repository
  private val coordinator = app.trackingCoordinator

  val preferences: StateFlow<UserPreferences> = repo.userPreferences
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

  val trackingState: StateFlow<TrackingRuntimeState> = coordinator.runtimeState

  private val _permissions = MutableStateFlow(PermissionChecker.evaluateAllPermissions(app))
  val permissions: StateFlow<List<PermissionStatusItem>> = _permissions.asStateFlow()

  private val _currentTodayKey = MutableStateFlow(DateUtils.todayKey())

  private val _analyticsRange = MutableStateFlow(AnalyticsRange.TODAY)
  private val _customRange = MutableStateFlow(DateUtils.dateKeyDaysAgo(6) to DateUtils.todayKey())
  private val _showDonutByTime = MutableStateFlow(false)

  private val _localBackups = MutableStateFlow<List<File>>(emptyList())
  val localBackups: StateFlow<List<File>> = _localBackups.asStateFlow()

  private val _statusBanner = MutableStateFlow<String?>(null)
  val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

  private val _showReplayIntro = MutableStateFlow(false)
  val showReplayIntro: StateFlow<Boolean> = _showReplayIntro.asStateFlow()

  private val _pendingAntiBypass = MutableStateFlow<PendingAntiBypassRequest?>(null)
  val pendingAntiBypass: StateFlow<PendingAntiBypassRequest?> = _pendingAntiBypass.asStateFlow()

  private val _settingsUnlockedUntilMs = MutableStateFlow(0L)
  val settingsUnlockedUntilMs: StateFlow<Long> = _settingsUnlockedUntilMs.asStateFlow()

  val goals: StateFlow<List<GoalEntity>> = repo.observeGoals()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val diagnosticLogs: StateFlow<List<DiagnosticLogEntity>> = repo.observeDiagnosticLogs()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val reports: StateFlow<List<AccountabilityReportEntity>> = repo.observeReports()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  private val todayStatsFlow = _currentTodayKey.flatMapLatest { repo.observeStatsForDate(it) }
  private val yesterdayStatsFlow = _currentTodayKey.flatMapLatest { repo.observeStatsForDate(DateUtils.dateKeyDaysAgo(1)) }
  private val todayHourlyFlow = _currentTodayKey.flatMapLatest { repo.observeHourlyStats(it) }
  private val todaySessionsFlow = _currentTodayKey.flatMapLatest { repo.observeSessionsForDate(it) }

  private val todayDataFlow = combine(
    todayStatsFlow,
    yesterdayStatsFlow,
    todayHourlyFlow,
    todaySessionsFlow,
  ) { todayStats, yesterdayStats, hourlyStats, sessions ->
    listOf(todayStats, yesterdayStats, hourlyStats, sessions)
  }

  @Suppress("UNCHECKED_CAST")
  val homeUiState: StateFlow<HomeUiState> = combine(
    todayDataFlow,
    trackingState,
    preferences,
  ) { dataList, runtime, prefs ->
    val todayStats = dataList[0] as List<DailyPlatformStatEntity>
    val yesterdayStats = dataList[1] as List<DailyPlatformStatEntity>
    val hourlyStats = dataList[2] as List<HourlyStatEntity>
    val sessions = dataList[3] as List<ScrollingSessionEntity>

    val videosToday = todayStats.sumOf { it.videosViewed }
    val scrollingTimeMs = todayStats.sumOf { it.shortFormTimeMs }
    val limitMs = prefs.dailyTimeLimitMinutes * 60_000L
    val overBudgetMs = (scrollingTimeMs - limitMs).coerceAtLeast(0L)
    val sessionsCount = todayStats.sumOf { it.sessionsCount }
    val longestSessionSec = todayStats.maxOfOrNull { it.longestSessionSec } ?: 0
    val totalAppUsageMs = todayStats.sumOf { maxOf(it.totalAppUsageMs, it.shortFormTimeMs) }
    val videosYesterday = yesterdayStats.sumOf { it.videosViewed }

    val trackingVerified = computeTrackingVerified(
      runtime = runtime,
      totalVideos = videosToday,
      totalAppUsageMs = totalAppUsageMs,
    )

    val breakdown = ShortFormPlatform.entries.map { platform ->
      val stat = todayStats.firstOrNull { it.platformId == platform.id }
      val platformHourly = hourlyStats.filter { it.platformId == platform.id }
      val currentHour = DateUtils.currentHour()
      val spark = ((currentHour - 5)..currentHour).map { h ->
        val normalizedHour = (h + 24) % 24
        (platformHourly.firstOrNull { it.hour == normalizedHour }?.shortFormTimeMs ?: 0L) / 60_000f
      }
      val videos = stat?.videosViewed ?: 0
      val sfMs = stat?.shortFormTimeMs ?: 0L
      val avgSec = if (videos > 0) ((sfMs / 1000L) / videos).toInt() else 0
      PlatformBreakdownUi(
        platform = platform,
        isInstalled = PermissionChecker.isPlatformInstalled(app, platform),
        isMonitored = prefs.isPlatformMonitored(platform),
        videosViewed = videos,
        shortFormTimeMs = sfMs,
        totalAppUsageMs = maxOf(stat?.totalAppUsageMs ?: 0L, sfMs),
        scrollActions = stat?.scrollActions ?: 0,
        sessionsCount = stat?.sessionsCount ?: 0,
        longestSessionSec = stat?.longestSessionSec ?: 0,
        avgSecPerVideo = avgSec,
        sparkline = spark,
      )
    }

    val minuteNow = DateUtils.currentMinuteOfDay()
    val restrictedNow = (prefs.studyHoursEnabled && DateUtils.isMinuteInWindow(minuteNow, prefs.studyStartMinute, prefs.studyEndMinute)) ||
      (prefs.workHoursEnabled && DateUtils.isMinuteInWindow(minuteNow, prefs.workStartMinute, prefs.workEndMinute)) ||
      (prefs.bedtimeEnabled && DateUtils.isMinuteInWindow(minuteNow, prefs.bedtimeStartMinute, prefs.bedtimeEndMinute))

    val coachFeedback = AccountabilityCoachEngine.generateDashboardFeedback(
      personality = prefs.coachPersonality,
      videosToday = videosToday,
      shortFormTimeMs = scrollingTimeMs,
      videosYesterday = videosYesterday,
      prefs = prefs,
      isRestrictedWindowActive = restrictedNow,
      trackingVerified = trackingVerified,
      totalAppUsageMs = totalAppUsageMs,
      lastDetectionMs = runtime.lastDetectionMs,
    )

    HomeUiState(
      videosToday = videosToday,
      dailyVideoLimit = prefs.dailyVideoLimit,
      scrollingTimeMs = scrollingTimeMs,
      overBudgetMs = overBudgetMs,
      sessionsCount = sessionsCount,
      longestSessionSec = longestSessionSec,
      totalAppUsageMs = totalAppUsageMs,
      videosYesterday = videosYesterday,
      isTrackingVerified = trackingVerified,
      platformBreakdown = breakdown,
      coachFeedback = coachFeedback,
      recentSessions = sessions.take(6),
    )
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeUiState())

  val analyticsUiState: StateFlow<AnalyticsUiState> = combine(
    _currentTodayKey,
    _analyticsRange,
    _customRange,
    _showDonutByTime,
    preferences,
  ) { todayKey, range, custom, donutTime, prefs ->
    listOf(todayKey, range, custom, donutTime, prefs)
  }.flatMapLatest { params ->
    val todayKey = params[0] as String
    val range = params[1] as AnalyticsRange
    @Suppress("UNCHECKED_CAST")
    val custom = params[2] as Pair<String, String>
    val donutTime = params[3] as Boolean
    val prefs = params[4] as UserPreferences
    val yesterdayKey = DateUtils.dateKeyDaysAgo(1)

    val (startKey, endKey, prevStartKey, prevEndKey) = when (range) {
      AnalyticsRange.TODAY -> listOf(todayKey, todayKey, yesterdayKey, yesterdayKey)
      AnalyticsRange.YESTERDAY -> listOf(yesterdayKey, yesterdayKey, DateUtils.dateKeyDaysAgo(2), DateUtils.dateKeyDaysAgo(2))
      AnalyticsRange.SEVEN_DAYS -> listOf(DateUtils.dateKeyDaysAgo(6), todayKey, DateUtils.dateKeyDaysAgo(13), DateUtils.dateKeyDaysAgo(7))
      AnalyticsRange.THIRTY_DAYS -> listOf(DateUtils.dateKeyDaysAgo(29), todayKey, DateUtils.dateKeyDaysAgo(59), DateUtils.dateKeyDaysAgo(30))
      AnalyticsRange.CUSTOM -> listOf(custom.first, custom.second, DateUtils.dateKeyDaysAgo(13), DateUtils.dateKeyDaysAgo(7))
    }

    combine(
      repo.observeStatsInRange(startKey, endKey),
      repo.observeStatsInRange(prevStartKey, prevEndKey),
      repo.observeHourlyStatsInRange(startKey, endKey),
      repo.observeSessionsInRange(startKey, endKey),
      trackingState,
    ) { currentStats, prevStats, hourlyStats, sessions, runtime ->
      buildAnalyticsState(
        range = range,
        startKey = startKey,
        endKey = endKey,
        currentStats = currentStats,
        prevStats = prevStats,
        hourlyStats = hourlyStats,
        sessions = sessions,
        donutTime = donutTime,
        prefs = prefs,
        runtime = runtime,
      )
    }
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AnalyticsUiState())

  val goalsUiState: StateFlow<GoalsUiState> = combine(
    goals,
    todayStatsFlow,
    _currentTodayKey.flatMapLatest {
      val days = DateUtils.currentWeekDays()
      repo.observeStatsInRange(days.first().first, days.last().first)
    },
    trackingState,
    preferences,
  ) { goalList, todayStats, weekStats, runtime, prefs ->
    val weekDays = DateUtils.currentWeekDays()
    val yesterdayKey = DateUtils.dateKeyDaysAgo(1)
    val todayVideos = todayStats.sumOf { it.videosViewed }
    val todayShortFormMs = todayStats.sumOf { it.shortFormTimeMs }
    val longestSec = todayStats.maxOfOrNull { it.longestSessionSec } ?: 0
    val minuteNow = DateUtils.currentMinuteOfDay()
    val restrictedNow = (prefs.studyHoursEnabled && DateUtils.isMinuteInWindow(minuteNow, prefs.studyStartMinute, prefs.studyEndMinute)) ||
      (prefs.workHoursEnabled && DateUtils.isMinuteInWindow(minuteNow, prefs.workStartMinute, prefs.workEndMinute)) ||
      (prefs.bedtimeEnabled && DateUtils.isMinuteInWindow(minuteNow, prefs.bedtimeStartMinute, prefs.bedtimeEndMinute))

    val weekDayItems = weekDays.map { (key, label) ->
      val dayRows = weekStats.filter { it.dateKey == key }
      val vids = dayRows.sumOf { it.videosViewed }
      val ms = dayRows.sumOf { it.shortFormTimeMs }
      val hasAny = dayRows.isNotEmpty()
      val status = when {
        !hasAny -> DayGoalStatus.NO_DATA
        vids <= prefs.dailyVideoLimit && ms <= prefs.dailyTimeLimitMinutes * 60_000L -> DayGoalStatus.MET
        else -> DayGoalStatus.EXCEEDED
      }
      WeekDayProgressUi(dateKey = key, dayLabel = label, videos = vids, timeMs = ms, status = status)
    }

    val yestRow = weekDayItems.firstOrNull { it.dateKey == yesterdayKey }
    val twoDaysAgoKey = DateUtils.dateKeyDaysAgo(2)
    val prevRow = weekDayItems.firstOrNull { it.dateKey == twoDaysAgoKey }
    val banner: Pair<String, String>? = when {
      yestRow != null && prevRow != null && prevRow.videos > 0 && yestRow.videos < prevRow.videos -> {
        val pct = (((prevRow.videos - yestRow.videos).toFloat() / prevRow.videos) * 100f).toInt()
        "You improved yesterday!" to "${yestRow.videos} videos (-$pct% from the day before)."
      }
      todayVideos > 0 && yestRow != null && yestRow.videos > 0 && todayVideos < yestRow.videos -> {
        val pct = (((yestRow.videos - todayVideos).toFloat() / yestRow.videos) * 100f).toInt()
        "Trending below yesterday" to "$todayVideos videos so far (-$pct% vs yesterday)."
      }
      else -> null
    }

    GoalsUiState(
      goals = goalList,
      todayVideos = todayVideos,
      todayShortFormMs = todayShortFormMs,
      currentSessionSec = runtime.currentSessionDurationSec,
      longestSessionSec = maxOf(longestSec, runtime.currentSessionDurationSec),
      isRestrictedWindowNow = restrictedNow,
      weekDays = weekDayItems,
      improvementBanner = banner,
    )
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), GoalsUiState())

  init {
    refreshBackupsList()
    // Keep existing today/weekly reports synchronized whenever today's stats change
    viewModelScope.launch {
      homeUiState.collect { home ->
        val todayKey = _currentTodayKey.value
        val weekKey = DateUtils.currentWeekKey()
        if (repo.hasReport("DAILY", todayKey)) {
          repo.generateDailyReportIfMissing(todayKey, home.coachFeedback.message)
        }
        if (repo.hasReport("WEEKLY", weekKey)) {
          val prefs = preferences.value
          repo.generateWeeklyReport { wVids, wSfMs, wAppMs, prevW ->
            AccountabilityCoachEngine.generateWeeklyFeedback(
              personality = prefs.coachPersonality,
              weeklyVideos = wVids,
              weeklyShortFormMs = wSfMs,
              weeklyAppUsageMs = wAppMs,
              prevWeekVideos = prevW,
              trackingVerified = home.isTrackingVerified,
            )
          }
        }
      }
    }
  }

  private fun computeTrackingVerified(
    runtime: TrackingRuntimeState,
    totalVideos: Int,
    totalAppUsageMs: Long,
  ): Boolean {
    if (runtime.status == TrackingStatus.PERMISSION_REQUIRED ||
      runtime.status == TrackingStatus.INTERRUPTED
    ) {
      return false
    }
    if (totalAppUsageMs >= 120_000L && totalVideos == 0 && runtime.lastDetectionMs == 0L) {
      return false
    }
    return true
  }

  private fun buildAnalyticsState(
    range: AnalyticsRange,
    startKey: String,
    endKey: String,
    currentStats: List<DailyPlatformStatEntity>,
    prevStats: List<DailyPlatformStatEntity>,
    hourlyStats: List<HourlyStatEntity>,
    sessions: List<ScrollingSessionEntity>,
    donutTime: Boolean,
    prefs: UserPreferences,
    runtime: TrackingRuntimeState,
  ): AnalyticsUiState {
    val totalVideos = currentStats.sumOf { it.videosViewed }
    val totalShortFormMs = currentStats.sumOf { it.shortFormTimeMs }
    val totalAppMs = currentStats.sumOf { maxOf(it.totalAppUsageMs, it.shortFormTimeMs) }
    val sessionsCount = currentStats.sumOf { it.sessionsCount }
    val longestSec = currentStats.maxOfOrNull { it.longestSessionSec } ?: 0
    val overBudgetMs = currentStats.sumOf { it.overBudgetTimeMs }
    val avgSecPerVideo = if (totalVideos > 0) ((totalShortFormMs / 1000L) / totalVideos).toInt() else 0

    val trackingVerified = computeTrackingVerified(
      runtime = runtime,
      totalVideos = totalVideos,
      totalAppUsageMs = totalAppMs,
    )

    val prevShortFormMs = prevStats.sumOf { it.shortFormTimeMs }
    val comparisonPercent = if (prevShortFormMs > 0L) {
      (((totalShortFormMs - prevShortFormMs).toFloat() / prevShortFormMs) * 100f).toInt()
    } else null
    val timeSavedMs = if (prevShortFormMs > 0L && totalShortFormMs < prevShortFormMs) {
      prevShortFormMs - totalShortFormMs
    } else null

    val barPoints = if (range == AnalyticsRange.TODAY || range == AnalyticsRange.YESTERDAY) {
      (6..23).map { hour ->
        val rows = hourlyStats.filter { it.hour == hour }
        val mins = rows.sumOf { it.shortFormTimeMs } / 60_000f
        val vids = rows.sumOf { it.videosViewed }
        BarChartPoint(
          label = DateUtils.formatHourLabel(hour),
          fullLabel = "${DateUtils.formatHourLabel(hour)} – ${DateUtils.formatHourLabel(hour + 1)}",
          minutes = mins,
          videos = vids,
          isImproved = false,
        )
      }
    } else {
      val dayCount = if (range == AnalyticsRange.THIRTY_DAYS) 30 else 7
      ((dayCount - 1) downTo 0).map { daysAgo ->
        val key = DateUtils.dateKeyDaysAgo(daysAgo)
        val rows = currentStats.filter { it.dateKey == key }
        val mins = rows.sumOf { it.shortFormTimeMs } / 60_000f
        val vids = rows.sumOf { it.videosViewed }
        BarChartPoint(
          label = DateUtils.formatShortDate(key).take(6),
          fullLabel = DateUtils.formatShortDate(key),
          minutes = mins,
          videos = vids,
          isImproved = mins > 0f && mins <= prefs.dailyTimeLimitMinutes,
        )
      }
    }

    val shares = ShortFormPlatform.entries.map { platform ->
      val pRows = currentStats.filter { it.platformId == platform.id }
      val pVideos = pRows.sumOf { it.videosViewed }
      val pMs = pRows.sumOf { it.shortFormTimeMs }
      val pct = if (donutTime) {
        if (totalShortFormMs > 0L) ((pMs.toFloat() / totalShortFormMs) * 100f).toInt() else 0
      } else {
        if (totalVideos > 0) ((pVideos.toFloat() / totalVideos) * 100f).toInt() else 0
      }
      PlatformShareItem(platform = platform, videos = pVideos, durationMs = pMs, percentage = pct)
    }

    val peakHourEntry = (0..23).map { hour ->
      val rows = hourlyStats.filter { it.hour == hour }
      Triple(hour, rows.sumOf { it.shortFormTimeMs }, rows.sumOf { it.videosViewed })
    }.maxByOrNull { it.second }

    val (peakLabel, peakVideos) = if (peakHourEntry != null && peakHourEntry.second > 0L) {
      val h = peakHourEntry.first
      "${DateUtils.formatHourLabel(h)} – ${DateUtils.formatHourLabel(h + 2)}" to peakHourEntry.third
    } else {
      "No activity yet" to 0
    }

    val mostFreq = shares.maxByOrNull { it.durationMs }?.takeIf { it.durationMs > 0L }?.platform

    return AnalyticsUiState(
      selectedRange = range,
      customStartKey = startKey,
      customEndKey = endKey,
      totalShortFormMs = totalShortFormMs,
      totalAppUsageMs = totalAppMs,
      totalVideos = totalVideos,
      isTrackingVerified = trackingVerified,
      comparisonPercent = comparisonPercent,
      timeSavedMs = timeSavedMs,
      barPoints = barPoints,
      platformShares = shares,
      showDonutByTime = donutTime,
      peakPeriodLabel = peakLabel,
      peakPeriodVideos = peakVideos,
      avgSecPerVideo = avgSecPerVideo,
      sessionsCount = sessionsCount,
      longestSessionSec = longestSec,
      overBudgetMs = overBudgetMs,
      mostFrequentPlatform = mostFreq,
      sessions = sessions,
    )
  }

  fun refreshPermissions() {
    val newToday = DateUtils.todayKey()
    if (_currentTodayKey.value != newToday) {
      _currentTodayKey.value = newToday
    }
    _permissions.value = PermissionChecker.evaluateAllPermissions(app)
    coordinator.onHostAppResumed()
    coordinator.refreshTrackingStatus()
    if (preferences.value.onboardingCompleted && PermissionChecker.areMandatoryPermissionsGranted(app)) {
      TrackingForegroundService.ensureStarted(app)
    }
  }

  fun restartTracking() {
    coordinator.restartTracking()
    _statusBanner.value = "Tracking service restarted."
  }

  fun startTrackingTest(platform: ShortFormPlatform) {
    coordinator.startTrackingTest(platform)
  }

  fun stopTrackingTest() {
    coordinator.stopTrackingTest()
  }

  fun clearTrackingTest() {
    coordinator.clearTrackingTest()
  }

  fun launchPlatformApp(platform: ShortFormPlatform) {
    val pm = app.packageManager
    val launchIntent = platform.packageNames
      .firstNotNullOfOrNull { pkg -> pm.getLaunchIntentForPackage(pkg) }
    if (launchIntent != null) {
      launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      runCatching { app.startActivity(launchIntent) }
    } else {
      _statusBanner.value = "${platform.displayName} is not installed on this device."
    }
  }

  suspend fun buildDiagnosticReportText(): String {
    return coordinator.buildPrivacySafeDiagnosticReport(diagnosticLogs.value)
  }

  fun exportDiagnosticReportToUri(uri: Uri) {
    viewModelScope.launch {
      val report = buildDiagnosticReportText()
      val ok = withContext(Dispatchers.IO) {
        runCatching {
          app.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(report.toByteArray(Charsets.UTF_8))
          }
          true
        }.getOrDefault(false)
      }
      _statusBanner.value = if (ok) "Diagnostic report exported." else "Failed to export diagnostic report."
    }
  }

  fun showMessageBanner(message: String) {
    _statusBanner.value = message
  }

  fun openPermissionSettings(kind: PermissionKind) {
    PermissionChecker.launchSettingsSafely(app, kind)
  }

  fun completeIntro() {
    _showReplayIntro.value = false
    viewModelScope.launch {
      repo.prefs.update { it.copy(introCompleted = true) }
    }
  }

  fun replayIntro() {
    _showReplayIntro.value = true
  }

  fun dismissReplayIntro() {
    _showReplayIntro.value = false
  }

  fun completePermissionOnboarding() {
    viewModelScope.launch {
      repo.prefs.update { it.copy(introCompleted = true, onboardingCompleted = true) }
      if (PermissionChecker.areMandatoryPermissionsGranted(app)) {
        TrackingForegroundService.ensureStarted(app)
      }
      coordinator.refreshTrackingStatus()
    }
  }

  fun completePersonalization(
    dailyVideoLimit: Int,
    dailyTimeLimitMinutes: Int,
    maxSessionMinutes: Int,
    monitorIg: Boolean,
    monitorYt: Boolean,
    monitorTt: Boolean,
    studyEnabled: Boolean,
    studyStartMin: Int,
    studyEndMin: Int,
    goalNote: String,
    coach: CoachPersonality,
    notificationsEnabled: Boolean,
    popupsEnabled: Boolean,
  ) {
    viewModelScope.launch {
      repo.prefs.update { cur ->
        cur.copy(
          personalizationCompleted = true,
          dailyVideoLimit = dailyVideoLimit,
          dailyTimeLimitMinutes = dailyTimeLimitMinutes,
          maxContinuousSessionMinutes = maxSessionMinutes,
          monitorInstagram = monitorIg,
          monitorYouTube = monitorYt,
          monitorTikTok = monitorTt,
          studyHoursEnabled = studyEnabled,
          studyStartMinute = studyStartMin,
          studyEndMinute = studyEndMin,
          personalGoalNote = goalNote,
          coachPersonality = coach,
          notificationsEnabled = notificationsEnabled,
          interventionPopupsEnabled = popupsEnabled,
        )
      }
      val updatedPrefs = repo.userPreferences.first()
      repo.syncBuiltInGoalsFromPreferences(updatedPrefs)
      TrackingForegroundService.ensureStarted(app)
      coordinator.refreshTrackingStatus()
    }
  }

  private fun isProtectionCurrentlyUnlocked(nowMs: Long = System.currentTimeMillis()): Boolean {
    return nowMs < _settingsUnlockedUntilMs.value
  }

  private fun runWithAntiBypassGuard(
    actionTitle: String,
    requiresGuard: Boolean,
    action: () -> Unit,
  ) {
    val prefs = preferences.value
    if (!requiresGuard || prefs.antiBypassMode == AntiBypassMode.OFF || isProtectionCurrentlyUnlocked()) {
      action()
    } else {
      _pendingAntiBypass.value = PendingAntiBypassRequest(actionTitle = actionTitle, onUnlocked = action)
    }
  }

  fun confirmAntiBypassChallenge() {
    val pending = _pendingAntiBypass.value ?: return
    _settingsUnlockedUntilMs.value = System.currentTimeMillis() + 3 * 60_000L
    _pendingAntiBypass.value = null
    pending.onUnlocked()
  }

  fun dismissAntiBypassChallenge() {
    _pendingAntiBypass.value = null
  }

  fun lockProtectionNow(showBanner: Boolean = true) {
    _settingsUnlockedUntilMs.value = 0L
    if (showBanner) {
      _statusBanner.value = "Anti-Bypass Lock armed."
    }
  }

  fun setAntiBypassPin(pin: String) {
    val hash = FrictionGuard.hashPin(pin)
    if (hash.isBlank()) return
    val current = preferences.value
    val needsGuard = current.antiBypassMode != AntiBypassMode.OFF &&
      current.antiBypassPinHash.isNotBlank() &&
      !isProtectionCurrentlyUnlocked()
    runWithAntiBypassGuard(actionTitle = "Change Anti-Bypass PIN", requiresGuard = needsGuard) {
      viewModelScope.launch {
        repo.prefs.update {
          it.copy(
            antiBypassPinHash = hash,
            antiBypassMode = AntiBypassMode.PIN,
          )
        }
        _settingsUnlockedUntilMs.value = System.currentTimeMillis() + 3 * 60_000L
        _statusBanner.value = "4-digit Anti-Bypass PIN active."
      }
    }
  }

  fun updatePreferences(transform: (UserPreferences) -> UserPreferences) {
    val current = preferences.value
    val next = transform(current)
    val requiresGuard = FrictionGuard.isWeakeningProtectionChange(current, next)
    runWithAntiBypassGuard(actionTitle = "Modify Protected Settings", requiresGuard = requiresGuard) {
      viewModelScope.launch {
        repo.prefs.update(transform)
        val updated = transform(preferences.value)
        repo.syncBuiltInGoalsFromPreferences(updated)
        coordinator.refreshTrackingStatus()
      }
    }
  }

  fun toggleTrackingPaused() {
    val willPause = !preferences.value.trackingPaused
    runWithAntiBypassGuard(actionTitle = "Pause Tracking", requiresGuard = willPause) {
      viewModelScope.launch {
        repo.prefs.update { it.copy(trackingPaused = willPause) }
        coordinator.refreshTrackingStatus()
      }
    }
  }

  fun selectAnalyticsRange(range: AnalyticsRange) {
    _analyticsRange.value = range
  }

  fun setCustomDateRange(startKey: String, endKey: String) {
    _customRange.value = startKey to endKey
    _analyticsRange.value = AnalyticsRange.CUSTOM
  }

  fun toggleDonutMetric() {
    _showDonutByTime.value = !_showDonutByTime.value
  }

  fun saveGoal(
    existingId: Long = 0L,
    title: String,
    type: GoalType,
    platform: ShortFormPlatform?,
    targetValue: Int,
    startMinuteOfDay: Int?,
    endMinuteOfDay: Int?,
    isEnabled: Boolean,
    isBuiltIn: Boolean,
  ) {
    val existing = goals.value.firstOrNull { it.id == existingId }
    val requiresGuard = existing != null && (
      (existing.isEnabled && !isEnabled) ||
        (type != GoalType.NO_SCROLLING_SCHEDULE && targetValue > existing.targetValue)
      )
    runWithAntiBypassGuard(actionTitle = "Relax Goal Limit", requiresGuard = requiresGuard) {
      viewModelScope.launch {
        repo.saveGoal(
          GoalEntity(
            id = existingId,
            title = title,
            typeId = type.id,
            platformId = platform?.id,
            targetValue = targetValue,
            startMinuteOfDay = startMinuteOfDay,
            endMinuteOfDay = endMinuteOfDay,
            isEnabled = isEnabled,
            isBuiltIn = isBuiltIn,
          )
        )
      }
    }
  }

  fun deleteGoal(id: Long) {
    runWithAntiBypassGuard(actionTitle = "Delete Goal", requiresGuard = true) {
      viewModelScope.launch { repo.deleteGoal(id) }
    }
  }

  fun generateReportsNow() {
    viewModelScope.launch {
      val todayKey = DateUtils.todayKey()
      _currentTodayKey.value = todayKey
      val home = homeUiState.value
      val prefs = preferences.value
      repo.generateDailyReportIfMissing(todayKey, home.coachFeedback.message)
      repo.generateWeeklyReport { wVids, wSfMs, wAppMs, prevW ->
        AccountabilityCoachEngine.generateWeeklyFeedback(
          personality = prefs.coachPersonality,
          weeklyVideos = wVids,
          weeklyShortFormMs = wSfMs,
          weeklyAppUsageMs = wAppMs,
          prevWeekVideos = prevW,
          trackingVerified = home.isTrackingVerified,
        )
      }
      _statusBanner.value = "Daily & weekly reports updated."
    }
  }

  fun previewInterventionPopup(platform: ShortFormPlatform = ShortFormPlatform.INSTAGRAM_REELS) {
    coordinator.showInAppInterventionPreview(platform)
  }

  fun dismissInterventionPreview() {
    coordinator.dismissInAppInterventionPreview()
  }

  fun previewMindfulDelay(platform: ShortFormPlatform = ShortFormPlatform.INSTAGRAM_REELS) {
    coordinator.showInAppMindfulDelayPreview(platform)
  }

  fun dismissMindfulDelayPreview() {
    coordinator.dismissInAppMindfulDelayPreview()
  }

  fun previewHardBlock(platform: ShortFormPlatform = ShortFormPlatform.INSTAGRAM_REELS) {
    coordinator.showInAppHardBlockPreview(platform)
  }

  fun dismissHardBlockPreview() {
    coordinator.dismissInAppHardBlockPreview()
  }

  fun createLocalBackup() {
    viewModelScope.launch {
      val file = withContext(Dispatchers.IO) { repo.createLocalBackup() }
      refreshBackupsList()
      _statusBanner.value = "Backup saved: ${file.name}"
    }
  }

  fun restoreLocalBackup(file: File) {
    viewModelScope.launch {
      val res = withContext(Dispatchers.IO) { repo.restoreLocalBackup(file) }
      _statusBanner.value = res.getOrElse { "Restore failed: ${it.message}" }
    }
  }

  fun exportToUri(uri: Uri, includeActivity: Boolean, includeSettings: Boolean) {
    viewModelScope.launch {
      val json = withContext(Dispatchers.IO) {
        repo.exportDataAsJson(includeActivity = includeActivity, includeSettings = includeSettings)
      }
      val ok = withContext(Dispatchers.IO) {
        runCatching {
          app.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(json.toByteArray(Charsets.UTF_8))
          }
          true
        }.getOrDefault(false)
      }
      _statusBanner.value = if (ok) "Exported data successfully." else "Failed to write export file."
    }
  }

  fun importFromUri(uri: Uri) {
    viewModelScope.launch {
      val text = withContext(Dispatchers.IO) {
        runCatching {
          app.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        }.getOrNull()
      }
      if (text == null) {
        _statusBanner.value = "Unable to read selected file."
        return@launch
      }
      val res = withContext(Dispatchers.IO) { repo.importDataFromJson(text) }
      _statusBanner.value = res.getOrElse { "Import error: ${it.message}" }
    }
  }

  fun deleteTodayActivity() {
    runWithAntiBypassGuard(actionTitle = "Delete Today's Activity", requiresGuard = true) {
      viewModelScope.launch {
        repo.deleteActivityForDate(DateUtils.todayKey())
        _statusBanner.value = "Today's activity deleted."
      }
    }
  }

  fun deleteAllActivity() {
    runWithAntiBypassGuard(actionTitle = "Delete All Activity", requiresGuard = true) {
      viewModelScope.launch {
        repo.deleteAllActivity()
        _statusBanner.value = "All recorded activity deleted."
      }
    }
  }

  fun resetEntireApp() {
    runWithAntiBypassGuard(actionTitle = "Reset Entire App", requiresGuard = true) {
      viewModelScope.launch {
        repo.resetEntireApp()
        TrackingForegroundService.stop(app)
        refreshPermissions()
        _statusBanner.value = "Application data reset."
      }
    }
  }

  fun clearStatusBanner() {
    _statusBanner.value = null
  }

  private fun refreshBackupsList() {
    _localBackups.value = repo.listLocalBackups()
  }

  fun getPlatformHourlyFlow(platform: ShortFormPlatform) =
    _currentTodayKey.flatMapLatest { repo.observeHourlyStats(it) }

  fun getPlatformHistoryFlow() =
    _currentTodayKey.flatMapLatest { repo.observeStatsInRange(DateUtils.dateKeyDaysAgo(13), it) }

  fun getPlatformSessionsFlow() =
    _currentTodayKey.flatMapLatest { repo.observeSessionsInRange(DateUtils.dateKeyDaysAgo(6), it) }
}
