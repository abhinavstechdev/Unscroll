package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AccentPreset
import com.example.model.AntiBypassMode
import com.example.model.CoachIntensity
import com.example.model.CoachPersonality
import com.example.model.OpeningDelayMode
import com.example.model.ShortFormPlatform
import com.example.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.unscrollDataStore: DataStore<Preferences> by preferencesDataStore(name = "unscroll_prefs")

data class UserPreferences(
  val introCompleted: Boolean = false,
  val onboardingCompleted: Boolean = false,
  val personalizationCompleted: Boolean = false,
  val trackingPaused: Boolean = false,
  val monitorInstagram: Boolean = true,
  val monitorYouTube: Boolean = true,
  val monitorTikTok: Boolean = true,
  val dailyVideoLimit: Int = 50,
  val dailyTimeLimitMinutes: Int = 60,
  val maxContinuousSessionMinutes: Int = 15,
  val studyHoursEnabled: Boolean = true,
  val studyStartMinute: Int = 9 * 60,
  val studyEndMinute: Int = 12 * 60,
  val workHoursEnabled: Boolean = false,
  val workStartMinute: Int = 13 * 60,
  val workEndMinute: Int = 17 * 60,
  val bedtimeEnabled: Boolean = false,
  val bedtimeStartMinute: Int = 23 * 60,
  val bedtimeEndMinute: Int = 7 * 60,
  val personalGoalNote: String = "Stay focused and intentional with attention.",
  val coachPersonality: CoachPersonality = CoachPersonality.STRICT,
  val coachIntensity: CoachIntensity = CoachIntensity.BALANCED,
  val notificationsEnabled: Boolean = true,
  val interventionPopupsEnabled: Boolean = true,
  val videoAlertThreshold: Int = 25,
  val sessionAlertMinutes: Int = 15,
  val notificationCooldownMinutes: Int = 15,
  val quietHoursEnabled: Boolean = false,
  val quietStartMinute: Int = 23 * 60,
  val quietEndMinute: Int = 7 * 60,
  val dailyReportNotifications: Boolean = true,
  val weeklyReportNotifications: Boolean = true,
  val themeMode: ThemeMode = ThemeMode.DARK,
  val useDotMatrixCounters: Boolean = true,
  val accentPreset: AccentPreset = AccentPreset.MONOCHROME,
  val animationsEnabled: Boolean = true,
  val reducedMotion: Boolean = false,
  val retentionDays: Int = 90,
  val strictSessionDetection: Boolean = true,
  val snoozedUntilMs: Long = 0L,
  // Active Friction & Feed Blocking
  val hardFeedBlockerEnabled: Boolean = true,
  val blockOnDailyLimit: Boolean = true,
  val blockOnSchedules: Boolean = true,
  val hardBlockBypassUntilMs: Long = 0L,
  // Mindful Opening Delay
  val mindfulOpeningDelayEnabled: Boolean = true,
  val openingDelaySeconds: Int = 6,
  val openingDelayMode: OpeningDelayMode = OpeningDelayMode.BOTH,
  val intentionPlatformId: String = "",
  val intentionExpiresAtMs: Long = 0L,
  val intentionMinutes: Int = 0,
  // Strict Anti-Bypass Lock
  val antiBypassMode: AntiBypassMode = AntiBypassMode.OFF,
  val antiBypassCooldownSeconds: Int = 15,
  val antiBypassPinHash: String = "",
) {
  fun isPlatformMonitored(platform: ShortFormPlatform): Boolean = when (platform) {
    ShortFormPlatform.INSTAGRAM_REELS -> monitorInstagram
    ShortFormPlatform.YOUTUBE_SHORTS -> monitorYouTube
    ShortFormPlatform.TIKTOK -> monitorTikTok
  }
}

class PreferencesDataStore(private val context: Context) {

  private object Keys {
    val INTRO_COMPLETED = booleanPreferencesKey("intro_completed")
    val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    val PERSONALIZATION_COMPLETED = booleanPreferencesKey("personalization_completed")
    val TRACKING_PAUSED = booleanPreferencesKey("tracking_paused")
    val MONITOR_INSTAGRAM = booleanPreferencesKey("monitor_instagram")
    val MONITOR_YOUTUBE = booleanPreferencesKey("monitor_youtube")
    val MONITOR_TIKTOK = booleanPreferencesKey("monitor_tiktok")
    val DAILY_VIDEO_LIMIT = intPreferencesKey("daily_video_limit")
    val DAILY_TIME_LIMIT_MIN = intPreferencesKey("daily_time_limit_min")
    val MAX_SESSION_MIN = intPreferencesKey("max_session_min")
    val STUDY_HOURS_ENABLED = booleanPreferencesKey("study_hours_enabled")
    val STUDY_START_MIN = intPreferencesKey("study_start_min")
    val STUDY_END_MIN = intPreferencesKey("study_end_min")
    val WORK_HOURS_ENABLED = booleanPreferencesKey("work_hours_enabled")
    val WORK_START_MIN = intPreferencesKey("work_start_min")
    val WORK_END_MIN = intPreferencesKey("work_end_min")
    val BEDTIME_ENABLED = booleanPreferencesKey("bedtime_enabled")
    val BEDTIME_START_MIN = intPreferencesKey("bedtime_start_min")
    val BEDTIME_END_MIN = intPreferencesKey("bedtime_end_min")
    val PERSONAL_GOAL_NOTE = stringPreferencesKey("personal_goal_note")
    val COACH_PERSONALITY = stringPreferencesKey("coach_personality")
    val COACH_INTENSITY = stringPreferencesKey("coach_intensity")
    val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
    val INTERVENTION_POPUPS_ENABLED = booleanPreferencesKey("intervention_popups_enabled")
    val VIDEO_ALERT_THRESHOLD = intPreferencesKey("video_alert_threshold")
    val SESSION_ALERT_MIN = intPreferencesKey("session_alert_min")
    val NOTIFICATION_COOLDOWN_MIN = intPreferencesKey("notification_cooldown_min")
    val QUIET_HOURS_ENABLED = booleanPreferencesKey("quiet_hours_enabled")
    val QUIET_START_MIN = intPreferencesKey("quiet_start_min")
    val QUIET_END_MIN = intPreferencesKey("quiet_end_min")
    val DAILY_REPORT_NOTIF = booleanPreferencesKey("daily_report_notif")
    val WEEKLY_REPORT_NOTIF = booleanPreferencesKey("weekly_report_notif")
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val DOT_MATRIX_COUNTERS = booleanPreferencesKey("dot_matrix_counters")
    val ACCENT_PRESET = stringPreferencesKey("accent_preset")
    val ANIMATIONS_ENABLED = booleanPreferencesKey("animations_enabled")
    val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
    val RETENTION_DAYS = intPreferencesKey("retention_days")
    val STRICT_SESSION_DETECTION = booleanPreferencesKey("strict_session_detection")
    val SNOOZED_UNTIL_MS = longPreferencesKey("snoozed_until_ms")
    val HARD_FEED_BLOCKER = booleanPreferencesKey("hard_feed_blocker")
    val BLOCK_ON_DAILY_LIMIT = booleanPreferencesKey("block_on_daily_limit")
    val BLOCK_ON_SCHEDULES = booleanPreferencesKey("block_on_schedules")
    val HARD_BLOCK_BYPASS_UNTIL_MS = longPreferencesKey("hard_block_bypass_until_ms")
    val MINDFUL_OPENING_DELAY = booleanPreferencesKey("mindful_opening_delay")
    val OPENING_DELAY_SECONDS = intPreferencesKey("opening_delay_seconds")
    val OPENING_DELAY_MODE = stringPreferencesKey("opening_delay_mode")
    val INTENTION_PLATFORM_ID = stringPreferencesKey("intention_platform_id")
    val INTENTION_EXPIRES_AT_MS = longPreferencesKey("intention_expires_at_ms")
    val INTENTION_MINUTES = intPreferencesKey("intention_minutes")
    val ANTI_BYPASS_MODE = stringPreferencesKey("anti_bypass_mode")
    val ANTI_BYPASS_COOLDOWN_SEC = intPreferencesKey("anti_bypass_cooldown_sec")
    val ANTI_BYPASS_PIN_HASH = stringPreferencesKey("anti_bypass_pin_hash")
  }

  private fun readPreferences(p: Preferences): UserPreferences {
    val onboarded = p[Keys.ONBOARDING_COMPLETED] ?: false
    return UserPreferences(
      introCompleted = p[Keys.INTRO_COMPLETED] ?: onboarded,
      onboardingCompleted = onboarded,
      personalizationCompleted = p[Keys.PERSONALIZATION_COMPLETED] ?: false,
      trackingPaused = p[Keys.TRACKING_PAUSED] ?: false,
      monitorInstagram = p[Keys.MONITOR_INSTAGRAM] ?: true,
      monitorYouTube = p[Keys.MONITOR_YOUTUBE] ?: true,
      monitorTikTok = p[Keys.MONITOR_TIKTOK] ?: true,
      dailyVideoLimit = p[Keys.DAILY_VIDEO_LIMIT] ?: 50,
      dailyTimeLimitMinutes = p[Keys.DAILY_TIME_LIMIT_MIN] ?: 60,
      maxContinuousSessionMinutes = p[Keys.MAX_SESSION_MIN] ?: 15,
      studyHoursEnabled = p[Keys.STUDY_HOURS_ENABLED] ?: true,
      studyStartMinute = p[Keys.STUDY_START_MIN] ?: (9 * 60),
      studyEndMinute = p[Keys.STUDY_END_MIN] ?: (12 * 60),
      workHoursEnabled = p[Keys.WORK_HOURS_ENABLED] ?: false,
      workStartMinute = p[Keys.WORK_START_MIN] ?: (13 * 60),
      workEndMinute = p[Keys.WORK_END_MIN] ?: (17 * 60),
      bedtimeEnabled = p[Keys.BEDTIME_ENABLED] ?: false,
      bedtimeStartMinute = p[Keys.BEDTIME_START_MIN] ?: (23 * 60),
      bedtimeEndMinute = p[Keys.BEDTIME_END_MIN] ?: (7 * 60),
      personalGoalNote = p[Keys.PERSONAL_GOAL_NOTE] ?: "Stay focused and intentional with attention.",
      coachPersonality = CoachPersonality.fromId(p[Keys.COACH_PERSONALITY]),
      coachIntensity = CoachIntensity.fromId(p[Keys.COACH_INTENSITY]),
      notificationsEnabled = p[Keys.NOTIFICATIONS_ENABLED] ?: true,
      interventionPopupsEnabled = p[Keys.INTERVENTION_POPUPS_ENABLED] ?: true,
      videoAlertThreshold = p[Keys.VIDEO_ALERT_THRESHOLD] ?: 25,
      sessionAlertMinutes = p[Keys.SESSION_ALERT_MIN] ?: 15,
      notificationCooldownMinutes = p[Keys.NOTIFICATION_COOLDOWN_MIN] ?: 15,
      quietHoursEnabled = p[Keys.QUIET_HOURS_ENABLED] ?: false,
      quietStartMinute = p[Keys.QUIET_START_MIN] ?: (23 * 60),
      quietEndMinute = p[Keys.QUIET_END_MIN] ?: (7 * 60),
      dailyReportNotifications = p[Keys.DAILY_REPORT_NOTIF] ?: true,
      weeklyReportNotifications = p[Keys.WEEKLY_REPORT_NOTIF] ?: true,
      themeMode = ThemeMode.fromId(p[Keys.THEME_MODE]),
      useDotMatrixCounters = p[Keys.DOT_MATRIX_COUNTERS] ?: true,
      accentPreset = AccentPreset.fromId(p[Keys.ACCENT_PRESET]),
      animationsEnabled = p[Keys.ANIMATIONS_ENABLED] ?: true,
      reducedMotion = p[Keys.REDUCED_MOTION] ?: false,
      retentionDays = p[Keys.RETENTION_DAYS] ?: 90,
      strictSessionDetection = p[Keys.STRICT_SESSION_DETECTION] ?: true,
      snoozedUntilMs = p[Keys.SNOOZED_UNTIL_MS] ?: 0L,
      hardFeedBlockerEnabled = p[Keys.HARD_FEED_BLOCKER] ?: true,
      blockOnDailyLimit = p[Keys.BLOCK_ON_DAILY_LIMIT] ?: true,
      blockOnSchedules = p[Keys.BLOCK_ON_SCHEDULES] ?: true,
      hardBlockBypassUntilMs = p[Keys.HARD_BLOCK_BYPASS_UNTIL_MS] ?: 0L,
      mindfulOpeningDelayEnabled = p[Keys.MINDFUL_OPENING_DELAY] ?: true,
      openingDelaySeconds = p[Keys.OPENING_DELAY_SECONDS] ?: 6,
      openingDelayMode = OpeningDelayMode.fromId(p[Keys.OPENING_DELAY_MODE]),
      intentionPlatformId = p[Keys.INTENTION_PLATFORM_ID] ?: "",
      intentionExpiresAtMs = p[Keys.INTENTION_EXPIRES_AT_MS] ?: 0L,
      intentionMinutes = p[Keys.INTENTION_MINUTES] ?: 0,
      antiBypassMode = AntiBypassMode.fromId(p[Keys.ANTI_BYPASS_MODE]),
      antiBypassCooldownSeconds = p[Keys.ANTI_BYPASS_COOLDOWN_SEC] ?: 15,
      antiBypassPinHash = p[Keys.ANTI_BYPASS_PIN_HASH] ?: "",
    )
  }

  val preferencesFlow: Flow<UserPreferences> = context.unscrollDataStore.data.map { p ->
    readPreferences(p)
  }

  suspend fun update(transform: (UserPreferences) -> UserPreferences) {
    context.unscrollDataStore.edit { p ->
      val current = readPreferences(p)
      val next = transform(current)
      p[Keys.INTRO_COMPLETED] = next.introCompleted
      p[Keys.ONBOARDING_COMPLETED] = next.onboardingCompleted
      p[Keys.PERSONALIZATION_COMPLETED] = next.personalizationCompleted
      p[Keys.TRACKING_PAUSED] = next.trackingPaused
      p[Keys.MONITOR_INSTAGRAM] = next.monitorInstagram
      p[Keys.MONITOR_YOUTUBE] = next.monitorYouTube
      p[Keys.MONITOR_TIKTOK] = next.monitorTikTok
      p[Keys.DAILY_VIDEO_LIMIT] = next.dailyVideoLimit.coerceIn(5, 1000)
      p[Keys.DAILY_TIME_LIMIT_MIN] = next.dailyTimeLimitMinutes.coerceIn(5, 600)
      p[Keys.MAX_SESSION_MIN] = next.maxContinuousSessionMinutes.coerceIn(3, 180)
      p[Keys.STUDY_HOURS_ENABLED] = next.studyHoursEnabled
      p[Keys.STUDY_START_MIN] = next.studyStartMinute
      p[Keys.STUDY_END_MIN] = next.studyEndMinute
      p[Keys.WORK_HOURS_ENABLED] = next.workHoursEnabled
      p[Keys.WORK_START_MIN] = next.workStartMinute
      p[Keys.WORK_END_MIN] = next.workEndMinute
      p[Keys.BEDTIME_ENABLED] = next.bedtimeEnabled
      p[Keys.BEDTIME_START_MIN] = next.bedtimeStartMinute
      p[Keys.BEDTIME_END_MIN] = next.bedtimeEndMinute
      p[Keys.PERSONAL_GOAL_NOTE] = next.personalGoalNote
      p[Keys.COACH_PERSONALITY] = next.coachPersonality.id
      p[Keys.COACH_INTENSITY] = next.coachIntensity.id
      p[Keys.NOTIFICATIONS_ENABLED] = next.notificationsEnabled
      p[Keys.INTERVENTION_POPUPS_ENABLED] = next.interventionPopupsEnabled
      p[Keys.VIDEO_ALERT_THRESHOLD] = next.videoAlertThreshold.coerceIn(5, 500)
      p[Keys.SESSION_ALERT_MIN] = next.sessionAlertMinutes.coerceIn(3, 180)
      p[Keys.NOTIFICATION_COOLDOWN_MIN] = next.notificationCooldownMinutes.coerceIn(1, 120)
      p[Keys.QUIET_HOURS_ENABLED] = next.quietHoursEnabled
      p[Keys.QUIET_START_MIN] = next.quietStartMinute
      p[Keys.QUIET_END_MIN] = next.quietEndMinute
      p[Keys.DAILY_REPORT_NOTIF] = next.dailyReportNotifications
      p[Keys.WEEKLY_REPORT_NOTIF] = next.weeklyReportNotifications
      p[Keys.THEME_MODE] = next.themeMode.id
      p[Keys.DOT_MATRIX_COUNTERS] = next.useDotMatrixCounters
      p[Keys.ACCENT_PRESET] = next.accentPreset.id
      p[Keys.ANIMATIONS_ENABLED] = next.animationsEnabled
      p[Keys.REDUCED_MOTION] = next.reducedMotion
      p[Keys.RETENTION_DAYS] = next.retentionDays.coerceIn(7, 365)
      p[Keys.STRICT_SESSION_DETECTION] = next.strictSessionDetection
      p[Keys.SNOOZED_UNTIL_MS] = next.snoozedUntilMs
      p[Keys.HARD_FEED_BLOCKER] = next.hardFeedBlockerEnabled
      p[Keys.BLOCK_ON_DAILY_LIMIT] = next.blockOnDailyLimit
      p[Keys.BLOCK_ON_SCHEDULES] = next.blockOnSchedules
      p[Keys.HARD_BLOCK_BYPASS_UNTIL_MS] = next.hardBlockBypassUntilMs
      p[Keys.MINDFUL_OPENING_DELAY] = next.mindfulOpeningDelayEnabled
      p[Keys.OPENING_DELAY_SECONDS] = next.openingDelaySeconds.coerceIn(5, 15)
      p[Keys.OPENING_DELAY_MODE] = next.openingDelayMode.id
      p[Keys.INTENTION_PLATFORM_ID] = next.intentionPlatformId
      p[Keys.INTENTION_EXPIRES_AT_MS] = next.intentionExpiresAtMs
      p[Keys.INTENTION_MINUTES] = next.intentionMinutes
      p[Keys.ANTI_BYPASS_MODE] = next.antiBypassMode.id
      p[Keys.ANTI_BYPASS_COOLDOWN_SEC] = next.antiBypassCooldownSeconds.coerceIn(5, 60)
      p[Keys.ANTI_BYPASS_PIN_HASH] = next.antiBypassPinHash
    }
  }

  suspend fun resetAll() {
    context.unscrollDataStore.edit { it.clear() }
  }
}
