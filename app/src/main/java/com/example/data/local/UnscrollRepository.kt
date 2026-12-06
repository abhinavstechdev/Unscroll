package com.example.data.local

import android.content.Context
import com.example.model.AccentPreset
import com.example.model.AntiBypassMode
import com.example.model.CoachIntensity
import com.example.model.CoachPersonality
import com.example.model.GoalType
import com.example.model.OpeningDelayMode
import com.example.model.ShortFormPlatform
import com.example.model.ThemeMode
import com.example.util.DateUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class UnscrollRepository(
  private val context: Context,
  private val dao: UnscrollDao,
  val prefs: PreferencesDataStore,
) {
  val userPreferences: Flow<UserPreferences> = prefs.preferencesFlow

  fun observeTodayStats(): Flow<List<DailyPlatformStatEntity>> =
    dao.observeDailyStats(DateUtils.todayKey())

  fun observeStatsForDate(dateKey: String): Flow<List<DailyPlatformStatEntity>> =
    dao.observeDailyStats(dateKey)

  fun observeStatsInRange(startDateKey: String, endDateKey: String): Flow<List<DailyPlatformStatEntity>> =
    dao.observeStatsInRange(startDateKey, endDateKey)

  fun observeHourlyStats(dateKey: String): Flow<List<HourlyStatEntity>> =
    dao.observeHourlyStats(dateKey)

  fun observeHourlyStatsInRange(startDateKey: String, endDateKey: String): Flow<List<HourlyStatEntity>> =
    dao.observeHourlyStatsInRange(startDateKey, endDateKey)

  fun observeSessionsForDate(dateKey: String): Flow<List<ScrollingSessionEntity>> =
    dao.observeSessionsForDate(dateKey)

  fun observeSessionsInRange(startDateKey: String, endDateKey: String): Flow<List<ScrollingSessionEntity>> =
    dao.observeSessionsInRange(startDateKey, endDateKey)

  fun observeGoals(): Flow<List<GoalEntity>> = dao.observeGoals()

  suspend fun getAllGoalsOnce(): List<GoalEntity> = dao.getAllGoalsOnce()

  fun observeDiagnosticLogs(): Flow<List<DiagnosticLogEntity>> = dao.observeDiagnosticLogs()

  fun observeReports(): Flow<List<AccountabilityReportEntity>> = dao.observeReports()

  suspend fun ensureBuiltInGoalsSeeded() {
    val existing = dao.getAllGoalsOnce()
    if (existing.isNotEmpty()) return
    val p = prefs.preferencesFlow.first()
    val defaults = listOf(
      GoalEntity(
        title = "Daily Video Limit",
        typeId = GoalType.DAILY_VIDEO_LIMIT.id,
        targetValue = p.dailyVideoLimit,
        isEnabled = true,
        isBuiltIn = true,
      ),
      GoalEntity(
        title = "Daily Time Limit",
        typeId = GoalType.DAILY_TIME_LIMIT.id,
        targetValue = p.dailyTimeLimitMinutes,
        isEnabled = true,
        isBuiltIn = true,
      ),
      GoalEntity(
        title = "Max Continuous Session",
        typeId = GoalType.MAX_CONTINUOUS_SESSION.id,
        targetValue = p.maxContinuousSessionMinutes,
        isEnabled = true,
        isBuiltIn = true,
      ),
      GoalEntity(
        title = "No Scrolling (Study Hours)",
        typeId = GoalType.NO_SCROLLING_SCHEDULE.id,
        targetValue = 0,
        startMinuteOfDay = p.studyStartMinute,
        endMinuteOfDay = p.studyEndMinute,
        isEnabled = p.studyHoursEnabled,
        isBuiltIn = true,
      ),
    )
    dao.insertGoals(defaults)
  }

  suspend fun syncBuiltInGoalsFromPreferences(p: UserPreferences) {
    val existing = dao.getAllGoalsOnce()
    if (existing.isEmpty()) {
      ensureBuiltInGoalsSeeded()
      return
    }
    existing.filter { it.isBuiltIn }.forEach { goal ->
      val updated = when (GoalType.fromId(goal.typeId)) {
        GoalType.DAILY_VIDEO_LIMIT -> goal.copy(targetValue = p.dailyVideoLimit)
        GoalType.DAILY_TIME_LIMIT -> goal.copy(targetValue = p.dailyTimeLimitMinutes)
        GoalType.MAX_CONTINUOUS_SESSION -> goal.copy(targetValue = p.maxContinuousSessionMinutes)
        GoalType.NO_SCROLLING_SCHEDULE -> goal.copy(
          startMinuteOfDay = p.studyStartMinute,
          endMinuteOfDay = p.studyEndMinute,
          isEnabled = p.studyHoursEnabled,
        )
        else -> goal
      }
      if (updated != goal) dao.updateGoal(updated)
    }
  }

  suspend fun saveGoal(goal: GoalEntity): Long {
    val id = dao.insertGoal(goal)
    if (goal.isBuiltIn) {
      when (GoalType.fromId(goal.typeId)) {
        GoalType.DAILY_VIDEO_LIMIT -> prefs.update { it.copy(dailyVideoLimit = goal.targetValue) }
        GoalType.DAILY_TIME_LIMIT -> prefs.update { it.copy(dailyTimeLimitMinutes = goal.targetValue) }
        GoalType.MAX_CONTINUOUS_SESSION -> prefs.update { it.copy(maxContinuousSessionMinutes = goal.targetValue) }
        GoalType.NO_SCROLLING_SCHEDULE -> prefs.update {
          it.copy(
            studyHoursEnabled = goal.isEnabled,
            studyStartMinute = goal.startMinuteOfDay ?: it.studyStartMinute,
            studyEndMinute = goal.endMinuteOfDay ?: it.studyEndMinute,
          )
        }
        else -> Unit
      }
    }
    return id
  }

  suspend fun deleteGoal(id: Long) {
    dao.deleteGoalById(id)
  }

  suspend fun recordVideoDetection(
    platform: ShortFormPlatform,
    isRevisited: Boolean,
    nowMs: Long = System.currentTimeMillis(),
  ) {
    val dateKey = DateUtils.dateKeyForMillis(nowMs)
    val hour = DateUtils.currentHour(nowMs)
    val current = dao.getDailyStat(dateKey, platform.id) ?: DailyPlatformStatEntity(dateKey, platform.id)
    dao.upsertDailyStat(
      current.copy(
        videosViewed = current.videosViewed + 1,
        videoTransitions = current.videoTransitions + 1,
        revisitedVideos = current.revisitedVideos + if (isRevisited) 1 else 0,
        lastUpdatedMs = nowMs,
      )
    )
    val hourly = dao.getHourlyStat(dateKey, hour, platform.id) ?: HourlyStatEntity(dateKey, hour, platform.id)
    dao.upsertHourlyStat(
      hourly.copy(videosViewed = hourly.videosViewed + 1)
    )
  }

  suspend fun recordScrollAction(
    platform: ShortFormPlatform,
    nowMs: Long = System.currentTimeMillis(),
  ) {
    val dateKey = DateUtils.dateKeyForMillis(nowMs)
    val hour = DateUtils.currentHour(nowMs)
    val current = dao.getDailyStat(dateKey, platform.id) ?: DailyPlatformStatEntity(dateKey, platform.id)
    dao.upsertDailyStat(
      current.copy(
        scrollActions = current.scrollActions + 1,
        lastUpdatedMs = nowMs,
      )
    )
    val hourly = dao.getHourlyStat(dateKey, hour, platform.id) ?: HourlyStatEntity(dateKey, hour, platform.id)
    dao.upsertHourlyStat(
      hourly.copy(scrollActions = hourly.scrollActions + 1)
    )
  }

  suspend fun recordTimeTick(
    platform: ShortFormPlatform,
    deltaShortFormMs: Long,
    deltaAppUsageMs: Long,
    deltaOverBudgetMs: Long,
    nowMs: Long = System.currentTimeMillis(),
  ) {
    if (deltaShortFormMs <= 0L && deltaAppUsageMs <= 0L) return
    val dateKey = DateUtils.dateKeyForMillis(nowMs)
    val hour = DateUtils.currentHour(nowMs)
    val current = dao.getDailyStat(dateKey, platform.id) ?: DailyPlatformStatEntity(dateKey, platform.id)
    dao.upsertDailyStat(
      current.copy(
        totalAppUsageMs = current.totalAppUsageMs + deltaAppUsageMs,
        shortFormTimeMs = current.shortFormTimeMs + deltaShortFormMs,
        overBudgetTimeMs = current.overBudgetTimeMs + deltaOverBudgetMs,
        lastUpdatedMs = nowMs,
      )
    )
    if (deltaShortFormMs > 0L) {
      val hourly = dao.getHourlyStat(dateKey, hour, platform.id) ?: HourlyStatEntity(dateKey, hour, platform.id)
      dao.upsertHourlyStat(
        hourly.copy(shortFormTimeMs = hourly.shortFormTimeMs + deltaShortFormMs)
      )
    }
  }

  suspend fun recordCompletedSession(session: ScrollingSessionEntity) {
    if (session.durationSec < 2 && session.videosViewed == 0) return
    dao.insertSession(session)
    val current = dao.getDailyStat(session.dateKey, session.platformId)
      ?: DailyPlatformStatEntity(session.dateKey, session.platformId)
    dao.upsertDailyStat(
      current.copy(
        sessionsCount = current.sessionsCount + 1,
        longestSessionSec = maxOf(current.longestSessionSec, session.durationSec),
        lastUpdatedMs = session.endTimeMs,
      )
    )
  }

  suspend fun syncTotalAppUsageFromSystem(dateKey: String, platform: ShortFormPlatform, totalUsageMs: Long) {
    val current = dao.getDailyStat(dateKey, platform.id) ?: DailyPlatformStatEntity(dateKey, platform.id)
    if (totalUsageMs > current.totalAppUsageMs) {
      dao.upsertDailyStat(
        current.copy(totalAppUsageMs = totalUsageMs)
      )
    }
  }

  suspend fun logDiagnostic(level: String, source: String, message: String) {
    dao.insertDiagnosticLog(
      DiagnosticLogEntity(
        timestampMs = System.currentTimeMillis(),
        level = level,
        source = source,
        message = message,
      )
    )
    dao.trimDiagnosticLogs()
  }

  suspend fun generateDailyReportIfMissing(dateKey: String, coachSummary: String): AccountabilityReportEntity {
    val stats = dao.observeDailyStats(dateKey).first()
    val prevDateKey = DateUtils.dateKeyDaysAgo(1)
    val prevStats = dao.observeDailyStats(prevDateKey).first()
    val goals = dao.getAllGoalsOnce().filter { it.isEnabled }
    val existing = dao.getReport("DAILY", dateKey)

    val totalVideos = stats.sumOf { it.videosViewed }
    val totalShortFormMs = stats.sumOf { it.shortFormTimeMs }
    val totalAppMs = stats.sumOf { maxOf(it.totalAppUsageMs, it.shortFormTimeMs) }
    val sessions = stats.sumOf { it.sessionsCount }
    val longestSec = stats.maxOfOrNull { it.longestSessionSec } ?: 0
    val overBudgetMs = stats.sumOf { it.overBudgetTimeMs }
    val prevVideos = prevStats.sumOf { it.videosViewed }
    val comparisonPct = if (prevVideos > 0) (((totalVideos - prevVideos).toFloat() / prevVideos) * 100f).toInt() else null

    var goalsMet = 0
    goals.forEach { g ->
      when (GoalType.fromId(g.typeId)) {
        GoalType.DAILY_VIDEO_LIMIT -> if (totalVideos <= g.targetValue) goalsMet++
        GoalType.DAILY_TIME_LIMIT -> if (totalShortFormMs <= g.targetValue * 60_000L) goalsMet++
        GoalType.MAX_CONTINUOUS_SESSION -> if (longestSec <= g.targetValue * 60) goalsMet++
        GoalType.PLATFORM_VIDEO_LIMIT -> {
          val pv = stats.firstOrNull { it.platformId == g.platformId }?.videosViewed ?: 0
          if (pv <= g.targetValue) goalsMet++
        }
        GoalType.PLATFORM_TIME_LIMIT -> {
          val pt = stats.firstOrNull { it.platformId == g.platformId }?.shortFormTimeMs ?: 0L
          if (pt <= g.targetValue * 60_000L) goalsMet++
        }
        else -> goalsMet++
      }
    }

    val breakdown = JSONArray().apply {
      ShortFormPlatform.entries.forEach { platform ->
        val s = stats.firstOrNull { it.platformId == platform.id }
        put(JSONObject().apply {
          put("platformId", platform.id)
          put("videos", s?.videosViewed ?: 0)
          put("shortFormMs", s?.shortFormTimeMs ?: 0L)
          put("appUsageMs", s?.totalAppUsageMs ?: 0L)
        })
      }
    }.toString()

    val report = AccountabilityReportEntity(
      id = existing?.id ?: 0L,
      periodType = "DAILY",
      periodKey = dateKey,
      generatedAtMs = System.currentTimeMillis(),
      totalVideos = totalVideos,
      totalShortFormMs = totalShortFormMs,
      totalAppUsageMs = totalAppMs,
      sessionsCount = sessions,
      longestSessionSec = longestSec,
      overBudgetMs = overBudgetMs,
      goalsMetCount = goalsMet,
      goalsTotalCount = goals.size,
      comparisonPercent = comparisonPct,
      coachSummary = coachSummary,
      platformBreakdownJson = breakdown,
    )
    dao.upsertReport(report)
    return report
  }

  suspend fun generateWeeklyReport(
    coachSummaryBuilder: (weeklyVideos: Int, weeklyShortFormMs: Long, weeklyAppUsageMs: Long, prevWeekVideos: Int) -> String,
  ): AccountabilityReportEntity {
    val weekDays = DateUtils.currentWeekDays()
    val startKey = weekDays.first().first
    val endKey = weekDays.last().first
    val stats = dao.observeStatsInRange(startKey, endKey).first()
    val prevStart = DateUtils.dateKeyDaysAgo(13)
    val prevEnd = DateUtils.dateKeyDaysAgo(7)
    val prevStats = dao.observeStatsInRange(prevStart, prevEnd).first()
    val weekKey = DateUtils.currentWeekKey()
    val existing = dao.getReport("WEEKLY", weekKey)

    val totalVideos = stats.sumOf { it.videosViewed }
    val totalShortFormMs = stats.sumOf { it.shortFormTimeMs }
    val totalAppMs = stats.sumOf { maxOf(it.totalAppUsageMs, it.shortFormTimeMs) }
    val sessions = stats.sumOf { it.sessionsCount }
    val longestSec = stats.maxOfOrNull { it.longestSessionSec } ?: 0
    val overBudgetMs = stats.sumOf { it.overBudgetTimeMs }
    val prevVideos = prevStats.sumOf { it.videosViewed }
    val comparisonPct = if (prevVideos > 0) (((totalVideos - prevVideos).toFloat() / prevVideos) * 100f).toInt() else null

    val breakdown = JSONArray().apply {
      ShortFormPlatform.entries.forEach { platform ->
        val ps = stats.filter { it.platformId == platform.id }
        put(JSONObject().apply {
          put("platformId", platform.id)
          put("videos", ps.sumOf { it.videosViewed })
          put("shortFormMs", ps.sumOf { it.shortFormTimeMs })
          put("appUsageMs", ps.sumOf { it.totalAppUsageMs })
        })
      }
    }.toString()

    val report = AccountabilityReportEntity(
      id = existing?.id ?: 0L,
      periodType = "WEEKLY",
      periodKey = weekKey,
      generatedAtMs = System.currentTimeMillis(),
      totalVideos = totalVideos,
      totalShortFormMs = totalShortFormMs,
      totalAppUsageMs = totalAppMs,
      sessionsCount = sessions,
      longestSessionSec = longestSec,
      overBudgetMs = overBudgetMs,
      goalsMetCount = 0,
      goalsTotalCount = dao.getAllGoalsOnce().count { it.isEnabled },
      comparisonPercent = comparisonPct,
      coachSummary = coachSummaryBuilder(totalVideos, totalShortFormMs, totalAppMs, prevVideos),
      platformBreakdownJson = breakdown,
    )
    dao.upsertReport(report)
    return report
  }

  suspend fun hasReport(periodType: String, periodKey: String): Boolean {
    return dao.getReport(periodType, periodKey) != null
  }

  suspend fun applyRetentionPolicy() {
    val retention = prefs.preferencesFlow.first().retentionDays
    val cutoff = DateUtils.dateKeyDaysAgo(retention)
    dao.deleteDailyStatsOlderThan(cutoff)
    dao.deleteHourlyStatsOlderThan(cutoff)
    dao.deleteSessionsOlderThan(cutoff)
  }

  suspend fun deleteActivityForDate(dateKey: String) {
    dao.deleteDailyStatsForDate(dateKey)
    dao.deleteHourlyStatsForDate(dateKey)
    dao.deleteSessionsForDate(dateKey)
  }

  suspend fun deleteAllActivity() {
    dao.clearAllDailyStats()
    dao.clearAllHourlyStats()
    dao.clearAllSessions()
    dao.clearAllReports()
  }

  suspend fun resetEntireApp() {
    deleteAllActivity()
    dao.clearAllGoals()
    dao.clearDiagnosticLogs()
    prefs.resetAll()
    ensureBuiltInGoalsSeeded()
  }

  suspend fun exportDataAsJson(includeActivity: Boolean = true, includeSettings: Boolean = true): String {
    val root = JSONObject()
    root.put("app", "Unscroll")
    root.put("schemaVersion", 1)
    root.put("exportedAtMs", System.currentTimeMillis())

    if (includeSettings) {
      val p = prefs.preferencesFlow.first()
      root.put("preferences", JSONObject().apply {
        put("monitorInstagram", p.monitorInstagram)
        put("monitorYouTube", p.monitorYouTube)
        put("monitorTikTok", p.monitorTikTok)
        put("dailyVideoLimit", p.dailyVideoLimit)
        put("dailyTimeLimitMinutes", p.dailyTimeLimitMinutes)
        put("maxContinuousSessionMinutes", p.maxContinuousSessionMinutes)
        put("studyHoursEnabled", p.studyHoursEnabled)
        put("studyStartMinute", p.studyStartMinute)
        put("studyEndMinute", p.studyEndMinute)
        put("workHoursEnabled", p.workHoursEnabled)
        put("workStartMinute", p.workStartMinute)
        put("workEndMinute", p.workEndMinute)
        put("bedtimeEnabled", p.bedtimeEnabled)
        put("bedtimeStartMinute", p.bedtimeStartMinute)
        put("bedtimeEndMinute", p.bedtimeEndMinute)
        put("personalGoalNote", p.personalGoalNote)
        put("coachPersonality", p.coachPersonality.id)
        put("coachIntensity", p.coachIntensity.id)
        put("notificationsEnabled", p.notificationsEnabled)
        put("interventionPopupsEnabled", p.interventionPopupsEnabled)
        put("videoAlertThreshold", p.videoAlertThreshold)
        put("sessionAlertMinutes", p.sessionAlertMinutes)
        put("notificationCooldownMinutes", p.notificationCooldownMinutes)
        put("quietHoursEnabled", p.quietHoursEnabled)
        put("quietStartMinute", p.quietStartMinute)
        put("quietEndMinute", p.quietEndMinute)
        put("themeMode", p.themeMode.id)
        put("useDotMatrixCounters", p.useDotMatrixCounters)
        put("accentPreset", p.accentPreset.id)
        put("animationsEnabled", p.animationsEnabled)
        put("reducedMotion", p.reducedMotion)
        put("retentionDays", p.retentionDays)
        put("hardFeedBlockerEnabled", p.hardFeedBlockerEnabled)
        put("blockOnDailyLimit", p.blockOnDailyLimit)
        put("blockOnSchedules", p.blockOnSchedules)
        put("mindfulOpeningDelayEnabled", p.mindfulOpeningDelayEnabled)
        put("openingDelaySeconds", p.openingDelaySeconds)
        put("openingDelayMode", p.openingDelayMode.id)
        put("antiBypassMode", p.antiBypassMode.id)
        put("antiBypassCooldownSeconds", p.antiBypassCooldownSeconds)
      })
      val goalsArr = JSONArray()
      dao.getAllGoalsOnce().forEach { g ->
        goalsArr.put(JSONObject().apply {
          put("title", g.title)
          put("typeId", g.typeId)
          put("platformId", g.platformId ?: JSONObject.NULL)
          put("targetValue", g.targetValue)
          put("startMinuteOfDay", g.startMinuteOfDay ?: JSONObject.NULL)
          put("endMinuteOfDay", g.endMinuteOfDay ?: JSONObject.NULL)
          put("isEnabled", g.isEnabled)
          put("isBuiltIn", g.isBuiltIn)
        })
      }
      root.put("goals", goalsArr)
    }

    if (includeActivity) {
      val dailyArr = JSONArray()
      dao.getAllDailyStatsOnce().forEach { d ->
        dailyArr.put(JSONObject().apply {
          put("dateKey", d.dateKey)
          put("platformId", d.platformId)
          put("totalAppUsageMs", d.totalAppUsageMs)
          put("shortFormTimeMs", d.shortFormTimeMs)
          put("videosViewed", d.videosViewed)
          put("videoTransitions", d.videoTransitions)
          put("scrollActions", d.scrollActions)
          put("revisitedVideos", d.revisitedVideos)
          put("sessionsCount", d.sessionsCount)
          put("longestSessionSec", d.longestSessionSec)
          put("overBudgetTimeMs", d.overBudgetTimeMs)
          put("lastUpdatedMs", d.lastUpdatedMs)
        })
      }
      root.put("dailyStats", dailyArr)

      val hourlyArr = JSONArray()
      dao.getAllHourlyStatsOnce().forEach { h ->
        hourlyArr.put(JSONObject().apply {
          put("dateKey", h.dateKey)
          put("hour", h.hour)
          put("platformId", h.platformId)
          put("shortFormTimeMs", h.shortFormTimeMs)
          put("videosViewed", h.videosViewed)
          put("scrollActions", h.scrollActions)
        })
      }
      root.put("hourlyStats", hourlyArr)

      val sessionArr = JSONArray()
      dao.getAllSessionsOnce().forEach { s ->
        sessionArr.put(JSONObject().apply {
          put("dateKey", s.dateKey)
          put("platformId", s.platformId)
          put("startTimeMs", s.startTimeMs)
          put("endTimeMs", s.endTimeMs)
          put("durationSec", s.durationSec)
          put("videosViewed", s.videosViewed)
          put("videoTransitions", s.videoTransitions)
          put("scrollActions", s.scrollActions)
          put("revisitedCount", s.revisitedCount)
          put("exceededBudget", s.exceededBudget)
        })
      }
      root.put("sessions", sessionArr)
    }

    return root.toString(2)
  }

  suspend fun importDataFromJson(jsonString: String): Result<String> = runCatching {
    val root = JSONObject(jsonString)
    require(root.optString("app") == "Unscroll") { "Invalid Unscroll backup file" }

    var restoredItems = 0
    root.optJSONObject("preferences")?.let { prefObj ->
      prefs.update { cur ->
        cur.copy(
          monitorInstagram = prefObj.optBoolean("monitorInstagram", cur.monitorInstagram),
          monitorYouTube = prefObj.optBoolean("monitorYouTube", cur.monitorYouTube),
          monitorTikTok = prefObj.optBoolean("monitorTikTok", cur.monitorTikTok),
          dailyVideoLimit = prefObj.optInt("dailyVideoLimit", cur.dailyVideoLimit),
          dailyTimeLimitMinutes = prefObj.optInt("dailyTimeLimitMinutes", cur.dailyTimeLimitMinutes),
          maxContinuousSessionMinutes = prefObj.optInt("maxContinuousSessionMinutes", cur.maxContinuousSessionMinutes),
          studyHoursEnabled = prefObj.optBoolean("studyHoursEnabled", cur.studyHoursEnabled),
          studyStartMinute = prefObj.optInt("studyStartMinute", cur.studyStartMinute),
          studyEndMinute = prefObj.optInt("studyEndMinute", cur.studyEndMinute),
          workHoursEnabled = prefObj.optBoolean("workHoursEnabled", cur.workHoursEnabled),
          workStartMinute = prefObj.optInt("workStartMinute", cur.workStartMinute),
          workEndMinute = prefObj.optInt("workEndMinute", cur.workEndMinute),
          bedtimeEnabled = prefObj.optBoolean("bedtimeEnabled", cur.bedtimeEnabled),
          bedtimeStartMinute = prefObj.optInt("bedtimeStartMinute", cur.bedtimeStartMinute),
          bedtimeEndMinute = prefObj.optInt("bedtimeEndMinute", cur.bedtimeEndMinute),
          personalGoalNote = prefObj.optString("personalGoalNote", cur.personalGoalNote),
          coachPersonality = CoachPersonality.fromId(prefObj.optString("coachPersonality", cur.coachPersonality.id)),
          coachIntensity = CoachIntensity.fromId(prefObj.optString("coachIntensity", cur.coachIntensity.id)),
          notificationsEnabled = prefObj.optBoolean("notificationsEnabled", cur.notificationsEnabled),
          interventionPopupsEnabled = prefObj.optBoolean("interventionPopupsEnabled", cur.interventionPopupsEnabled),
          videoAlertThreshold = prefObj.optInt("videoAlertThreshold", cur.videoAlertThreshold),
          sessionAlertMinutes = prefObj.optInt("sessionAlertMinutes", cur.sessionAlertMinutes),
          notificationCooldownMinutes = prefObj.optInt("notificationCooldownMinutes", cur.notificationCooldownMinutes),
          quietHoursEnabled = prefObj.optBoolean("quietHoursEnabled", cur.quietHoursEnabled),
          quietStartMinute = prefObj.optInt("quietStartMinute", cur.quietStartMinute),
          quietEndMinute = prefObj.optInt("quietEndMinute", cur.quietEndMinute),
          themeMode = ThemeMode.fromId(prefObj.optString("themeMode", cur.themeMode.id)),
          useDotMatrixCounters = prefObj.optBoolean("useDotMatrixCounters", cur.useDotMatrixCounters),
          accentPreset = AccentPreset.fromId(prefObj.optString("accentPreset", cur.accentPreset.id)),
          animationsEnabled = prefObj.optBoolean("animationsEnabled", cur.animationsEnabled),
          reducedMotion = prefObj.optBoolean("reducedMotion", cur.reducedMotion),
          retentionDays = prefObj.optInt("retentionDays", cur.retentionDays),
          hardFeedBlockerEnabled = prefObj.optBoolean("hardFeedBlockerEnabled", cur.hardFeedBlockerEnabled),
          blockOnDailyLimit = prefObj.optBoolean("blockOnDailyLimit", cur.blockOnDailyLimit),
          blockOnSchedules = prefObj.optBoolean("blockOnSchedules", cur.blockOnSchedules),
          mindfulOpeningDelayEnabled = prefObj.optBoolean("mindfulOpeningDelayEnabled", cur.mindfulOpeningDelayEnabled),
          openingDelaySeconds = prefObj.optInt("openingDelaySeconds", cur.openingDelaySeconds),
          openingDelayMode = OpeningDelayMode.fromId(prefObj.optString("openingDelayMode", cur.openingDelayMode.id)),
          antiBypassMode = AntiBypassMode.fromId(prefObj.optString("antiBypassMode", cur.antiBypassMode.id)),
          antiBypassCooldownSeconds = prefObj.optInt("antiBypassCooldownSeconds", cur.antiBypassCooldownSeconds),
        )
      }
      restoredItems++
    }

    root.optJSONArray("goals")?.let { arr ->
      val importedGoals = (0 until arr.length()).map { idx ->
        val g = arr.getJSONObject(idx)
        GoalEntity(
          title = g.getString("title"),
          typeId = g.getString("typeId"),
          platformId = if (g.isNull("platformId")) null else g.getString("platformId"),
          targetValue = g.getInt("targetValue"),
          startMinuteOfDay = if (g.isNull("startMinuteOfDay")) null else g.getInt("startMinuteOfDay"),
          endMinuteOfDay = if (g.isNull("endMinuteOfDay")) null else g.getInt("endMinuteOfDay"),
          isEnabled = g.optBoolean("isEnabled", true),
          isBuiltIn = g.optBoolean("isBuiltIn", false),
        )
      }
      if (importedGoals.isNotEmpty()) {
        dao.clearAllGoals()
        dao.insertGoals(importedGoals)
        restoredItems += importedGoals.size
      }
    }

    root.optJSONArray("dailyStats")?.let { arr ->
      val list = (0 until arr.length()).map { idx ->
        val d = arr.getJSONObject(idx)
        DailyPlatformStatEntity(
          dateKey = d.getString("dateKey"),
          platformId = d.getString("platformId"),
          totalAppUsageMs = d.optLong("totalAppUsageMs", 0L),
          shortFormTimeMs = d.optLong("shortFormTimeMs", 0L),
          videosViewed = d.optInt("videosViewed", 0),
          videoTransitions = d.optInt("videoTransitions", 0),
          scrollActions = d.optInt("scrollActions", 0),
          revisitedVideos = d.optInt("revisitedVideos", 0),
          sessionsCount = d.optInt("sessionsCount", 0),
          longestSessionSec = d.optInt("longestSessionSec", 0),
          overBudgetTimeMs = d.optLong("overBudgetTimeMs", 0L),
          lastUpdatedMs = d.optLong("lastUpdatedMs", System.currentTimeMillis()),
        )
      }
      if (list.isNotEmpty()) {
        dao.upsertDailyStats(list)
        restoredItems += list.size
      }
    }

    root.optJSONArray("hourlyStats")?.let { arr ->
      val list = (0 until arr.length()).map { idx ->
        val h = arr.getJSONObject(idx)
        HourlyStatEntity(
          dateKey = h.getString("dateKey"),
          hour = h.getInt("hour"),
          platformId = h.getString("platformId"),
          shortFormTimeMs = h.optLong("shortFormTimeMs", 0L),
          videosViewed = h.optInt("videosViewed", 0),
          scrollActions = h.optInt("scrollActions", 0),
        )
      }
      if (list.isNotEmpty()) {
        dao.upsertHourlyStats(list)
      }
    }

    root.optJSONArray("sessions")?.let { arr ->
      val list = (0 until arr.length()).map { idx ->
        val s = arr.getJSONObject(idx)
        ScrollingSessionEntity(
          dateKey = s.getString("dateKey"),
          platformId = s.getString("platformId"),
          startTimeMs = s.getLong("startTimeMs"),
          endTimeMs = s.getLong("endTimeMs"),
          durationSec = s.getInt("durationSec"),
          videosViewed = s.getInt("videosViewed"),
          videoTransitions = s.optInt("videoTransitions", s.getInt("videosViewed")),
          scrollActions = s.optInt("scrollActions", 0),
          revisitedCount = s.optInt("revisitedCount", 0),
          exceededBudget = s.optBoolean("exceededBudget", false),
        )
      }
      if (list.isNotEmpty()) {
        dao.insertSessions(list)
        restoredItems += list.size
      }
    }

    "Restored $restoredItems records successfully."
  }

  private fun backupDir(): File = File(context.filesDir, "local_backups").apply { mkdirs() }

  suspend fun createLocalBackup(): File {
    val json = exportDataAsJson(includeActivity = true, includeSettings = true)
    val file = File(backupDir(), "unscroll_backup_${System.currentTimeMillis()}.json")
    file.writeText(json)
    return file
  }

  fun listLocalBackups(): List<File> {
    return backupDir().listFiles { f -> f.extension == "json" }
      ?.sortedByDescending { it.lastModified() }
      ?: emptyList()
  }

  suspend fun restoreLocalBackup(file: File): Result<String> {
    return runCatching {
      val content = file.readText()
      importDataFromJson(content).getOrThrow()
    }
  }
}
