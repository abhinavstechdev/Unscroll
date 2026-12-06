package com.example.util

import com.example.data.local.GoalEntity
import com.example.data.local.UserPreferences
import com.example.model.AntiBypassMode
import com.example.model.GoalType
import com.example.model.ShortFormPlatform
import java.security.MessageDigest
import kotlin.random.Random

data class MathChallenge(
  val prompt: String,
  val expectedAnswer: Int,
)

enum class BlockCategory {
  DAILY_VIDEO_LIMIT,
  DAILY_TIME_LIMIT,
  SCHEDULE_WINDOW,
}

data class ActiveBlockDecision(
  val category: BlockCategory,
  val reasonKey: String,
  val title: String,
  val detail: String,
)

object FrictionGuard {

  fun generateMathChallenge(random: Random = Random.Default): MathChallenge {
    val a = random.nextInt(12, 29)
    val b = random.nextInt(3, 9)
    val c = random.nextInt(4, 19)
    val add = random.nextBoolean()
    return if (add) {
      MathChallenge("$a × $b + $c = ?", a * b + c)
    } else {
      MathChallenge("$a × $b − $c = ?", a * b - c)
    }
  }

  fun hashPin(pin: String): String {
    val clean = pin.filter(Char::isDigit)
    if (clean.length < 4) return ""
    val digest = MessageDigest.getInstance("SHA-256").digest("unscroll:$clean".toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it) }
  }

  fun verifyPin(input: String, storedHash: String): Boolean {
    if (storedHash.isBlank()) return false
    return hashPin(input) == storedHash
  }

  fun effectiveAntiBypassMode(prefs: UserPreferences): AntiBypassMode {
    return if (prefs.antiBypassMode == AntiBypassMode.PIN && prefs.antiBypassPinHash.isBlank()) {
      AntiBypassMode.MATH
    } else {
      prefs.antiBypassMode
    }
  }

  fun activeRestrictedWindowLabel(
    prefs: UserPreferences,
    goals: List<GoalEntity>,
    nowMs: Long = System.currentTimeMillis(),
  ): String? {
    val minuteOfDay = DateUtils.currentMinuteOfDay(nowMs)
    if (prefs.studyHoursEnabled && DateUtils.isMinuteInWindow(minuteOfDay, prefs.studyStartMinute, prefs.studyEndMinute)) {
      return "Study Hours (${DateUtils.formatMinuteOfDay(prefs.studyStartMinute)} – ${DateUtils.formatMinuteOfDay(prefs.studyEndMinute)})"
    }
    if (prefs.workHoursEnabled && DateUtils.isMinuteInWindow(minuteOfDay, prefs.workStartMinute, prefs.workEndMinute)) {
      return "Work Hours (${DateUtils.formatMinuteOfDay(prefs.workStartMinute)} – ${DateUtils.formatMinuteOfDay(prefs.workEndMinute)})"
    }
    if (prefs.bedtimeEnabled && DateUtils.isMinuteInWindow(minuteOfDay, prefs.bedtimeStartMinute, prefs.bedtimeEndMinute)) {
      return "Bedtime (${DateUtils.formatMinuteOfDay(prefs.bedtimeStartMinute)} – ${DateUtils.formatMinuteOfDay(prefs.bedtimeEndMinute)})"
    }
    val customSchedule = goals.firstOrNull { goal ->
      goal.isEnabled && !goal.isBuiltIn &&
        GoalType.fromId(goal.typeId) == GoalType.NO_SCROLLING_SCHEDULE &&
        goal.startMinuteOfDay != null && goal.endMinuteOfDay != null &&
        DateUtils.isMinuteInWindow(minuteOfDay, goal.startMinuteOfDay, goal.endMinuteOfDay)
    }
    return customSchedule?.let { g ->
      "${g.title} (${DateUtils.formatMinuteOfDay(g.startMinuteOfDay!!)} – ${DateUtils.formatMinuteOfDay(g.endMinuteOfDay!!)})"
    }
  }

  fun evaluateBlockDecision(
    prefs: UserPreferences,
    goals: List<GoalEntity>,
    todayVideos: Int,
    todayShortFormMs: Long,
    nowMs: Long = System.currentTimeMillis(),
  ): ActiveBlockDecision? {
    if (!prefs.hardFeedBlockerEnabled) return null
    if (nowMs < prefs.hardBlockBypassUntilMs) return null

    if (prefs.blockOnSchedules) {
      val windowLabel = activeRestrictedWindowLabel(prefs, goals, nowMs)
      if (windowLabel != null) {
        return ActiveBlockDecision(
          category = BlockCategory.SCHEDULE_WINDOW,
          reasonKey = "block_schedule_$windowLabel",
          title = "No-Scrolling Schedule Active",
          detail = "$windowLabel is active. Short-form feeds are blocked while regular DMs, search, and full videos stay usable.",
        )
      }
    }

    if (prefs.blockOnDailyLimit) {
      val limitMs = prefs.dailyTimeLimitMinutes * 60_000L
      if (todayShortFormMs >= limitMs) {
        return ActiveBlockDecision(
          category = BlockCategory.DAILY_TIME_LIMIT,
          reasonKey = "block_daily_time_${prefs.dailyTimeLimitMinutes}",
          title = "Daily Time Limit Reached",
          detail = "You've hit your ${prefs.dailyTimeLimitMinutes}m daily budget. Feeds are blocked until tomorrow.",
        )
      }
      if (todayVideos >= prefs.dailyVideoLimit) {
        return ActiveBlockDecision(
          category = BlockCategory.DAILY_VIDEO_LIMIT,
          reasonKey = "block_daily_videos_${prefs.dailyVideoLimit}",
          title = "Daily Video Limit Reached",
          detail = "You've reached ${prefs.dailyVideoLimit} short-form videos today. Feeds are blocked until tomorrow.",
        )
      }
    }

    return null
  }

  fun shouldShowOpeningDelay(
    prefs: UserPreferences,
    platform: ShortFormPlatform,
    justEnteredFeed: Boolean,
    hasActiveBlock: Boolean,
    lastShownPlatformMs: Long,
    nowMs: Long = System.currentTimeMillis(),
  ): Boolean {
    if (!prefs.mindfulOpeningDelayEnabled) return false
    if (hasActiveBlock) return false
    if (!justEnteredFeed) return false
    // Respect active watch intention chosen by the user for this platform
    if (prefs.intentionPlatformId == platform.id && nowMs < prefs.intentionExpiresAtMs) {
      return false
    }
    // Avoid immediate re-prompt flicker if accessibility briefly dipped (< 15s)
    if (lastShownPlatformMs > 0L && nowMs - lastShownPlatformMs < 15_000L) {
      return false
    }
    return true
  }

  fun isWeakeningProtectionChange(
    current: UserPreferences,
    next: UserPreferences,
  ): Boolean {
    if (current.antiBypassMode == AntiBypassMode.OFF) return false

    if (!current.trackingPaused && next.trackingPaused) return true
    if (current.monitorInstagram && !next.monitorInstagram) return true
    if (current.monitorYouTube && !next.monitorYouTube) return true
    if (current.monitorTikTok && !next.monitorTikTok) return true

    if (next.dailyVideoLimit > current.dailyVideoLimit) return true
    if (next.dailyTimeLimitMinutes > current.dailyTimeLimitMinutes) return true
    if (next.maxContinuousSessionMinutes > current.maxContinuousSessionMinutes) return true

    if (current.studyHoursEnabled && !next.studyHoursEnabled) return true
    if (current.workHoursEnabled && !next.workHoursEnabled) return true
    if (current.bedtimeEnabled && !next.bedtimeEnabled) return true

    if (current.hardFeedBlockerEnabled && !next.hardFeedBlockerEnabled) return true
    if (current.blockOnDailyLimit && !next.blockOnDailyLimit) return true
    if (current.blockOnSchedules && !next.blockOnSchedules) return true

    if (current.mindfulOpeningDelayEnabled && !next.mindfulOpeningDelayEnabled) return true
    if (next.openingDelaySeconds < current.openingDelaySeconds) return true
    if (current.interventionPopupsEnabled && !next.interventionPopupsEnabled) return true

    if (next.antiBypassMode == AntiBypassMode.OFF && current.antiBypassMode != AntiBypassMode.OFF) return true
    if (next.antiBypassCooldownSeconds < current.antiBypassCooldownSeconds) return true
    if (current.antiBypassMode == AntiBypassMode.PIN && next.antiBypassMode != AntiBypassMode.PIN) return true

    return false
  }
}
