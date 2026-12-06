package com.example.coach

import com.example.data.local.UserPreferences
import com.example.model.CoachPersonality
import com.example.model.ShortFormPlatform
import com.example.util.DateUtils

data class CoachFeedback(
  val headline: String,
  val message: String,
  val isPositive: Boolean,
)

object AccountabilityCoachEngine {

  const val UNVERIFIED_TRACKING_MESSAGE =
    "Short-form video tracking could not be verified. Check Tracking Diagnostics."

  fun generateDashboardFeedback(
    personality: CoachPersonality,
    videosToday: Int,
    shortFormTimeMs: Long,
    videosYesterday: Int,
    prefs: UserPreferences,
    isRestrictedWindowActive: Boolean,
    trackingVerified: Boolean = true,
    totalAppUsageMs: Long = 0L,
    lastDetectionMs: Long = 0L,
  ): CoachFeedback {
    val unverifiedZeroState = !trackingVerified ||
      (totalAppUsageMs >= 120_000L && videosToday == 0 && lastDetectionMs == 0L)
    if (unverifiedZeroState && videosToday == 0) {
      return CoachFeedback(
        headline = "Tracking unverified",
        message = UNVERIFIED_TRACKING_MESSAGE,
        isPositive = false,
      )
    }

    val limitVideos = prefs.dailyVideoLimit
    val limitMs = prefs.dailyTimeLimitMinutes * 60_000L
    val overBudgetMs = (shortFormTimeMs - limitMs).coerceAtLeast(0L)
    val overBudgetMin = (overBudgetMs / 60_000L).toInt()
    val durationLabel = DateUtils.formatDurationMs(shortFormTimeMs)

    if (videosToday == 0 && videosYesterday == 0) {
      return when (personality) {
        CoachPersonality.GENTLE -> CoachFeedback(
          headline = "Clean slate today",
          message = "No short-form videos recorded today while tracking is active. Keep protecting your focus.",
          isPositive = true,
        )
        CoachPersonality.DIRECT -> CoachFeedback(
          headline = "0 videos today",
          message = "Active tracking confirmed 0 short-form videos today. Stay intentional if you open social apps.",
          isPositive = true,
        )
        CoachPersonality.STRICT -> CoachFeedback(
          headline = "Zero drift today",
          message = "0 short-form videos watched today. Keep your attention locked on what actually matters.",
          isPositive = true,
        )
        CoachPersonality.ROAST -> CoachFeedback(
          headline = "A rare miracle",
          message = "0 videos today. Your algorithm is probably filing a missing-person report.",
          isPositive = true,
        )
      }
    }

    if (isRestrictedWindowActive && videosToday > 0) {
      return when (personality) {
        CoachPersonality.GENTLE -> CoachFeedback(
          headline = "Scheduled focus window",
          message = "You planned to avoid scrolling during this block. A short pause now helps you finish strong.",
          isPositive = false,
        )
        CoachPersonality.DIRECT -> CoachFeedback(
          headline = "Focus block active",
          message = "You planned to study or work during this window. $videosToday videos watched ($durationLabel) so far today.",
          isPositive = false,
        )
        CoachPersonality.STRICT -> CoachFeedback(
          headline = "Commitment broken",
          message = "You blocked this time for focus, yet you're scrolling. Close the feed and return to your work.",
          isPositive = false,
        )
        CoachPersonality.ROAST -> CoachFeedback(
          headline = "Wrong tab, scholar",
          message = "You scheduled this as no-scroll focus time. Spoiler: the video isn't on the exam.",
          isPositive = false,
        )
      }
    }

    if (overBudgetMin > 0 || videosToday > limitVideos) {
      val overVideos = (videosToday - limitVideos).coerceAtLeast(0)
      return when (personality) {
        CoachPersonality.GENTLE -> CoachFeedback(
          headline = "Above today's budget",
          message = "You're ${overBudgetMin}m over your time goal ($videosToday videos, $durationLabel). Step away for 5 minutes to reset.",
          isPositive = false,
        )
        CoachPersonality.DIRECT -> CoachFeedback(
          headline = "Daily limit exceeded",
          message = "$videosToday videos ($durationLabel). You are +$overVideos videos and +${overBudgetMin}m past your goal.",
          isPositive = false,
        )
        CoachPersonality.STRICT -> CoachFeedback(
          headline = "Limit ignored",
          message = "You've exceeded your daily limit by $overBudgetMin minutes. Your goals haven't changed, but your actions have.",
          isPositive = false,
        )
        CoachPersonality.ROAST -> CoachFeedback(
          headline = "Thumb overtime",
          message = "$videosToday videos today ($durationLabel). At this point, your thumb deserves a salary.",
          isPositive = false,
        )
      }
    }

    if (videosYesterday > 10 && videosToday < videosYesterday) {
      val pctSaved = (((videosYesterday - videosToday).toFloat() / videosYesterday) * 100f).toInt()
      return when (personality) {
        CoachPersonality.GENTLE -> CoachFeedback(
          headline = "Noticeable progress",
          message = "$videosToday videos today ($durationLabel) — $pctSaved% fewer than yesterday. Keep this calm momentum going.",
          isPositive = true,
        )
        CoachPersonality.DIRECT -> CoachFeedback(
          headline = "$pctSaved% below yesterday",
          message = "You're at $videosToday of $limitVideos videos ($durationLabel). Well within your daily budget.",
          isPositive = true,
        )
        CoachPersonality.STRICT -> CoachFeedback(
          headline = "Disciplined pace",
          message = "$pctSaved% less than yesterday ($videosToday videos, $durationLabel). Don't get complacent—hold the line.",
          isPositive = true,
        )
        CoachPersonality.ROAST -> CoachFeedback(
          headline = "Look who grew willpower",
          message = "$pctSaved% fewer videos than yesterday. Only $videosToday today ($durationLabel).",
          isPositive = true,
        )
      }
    }

    val remaining = (limitVideos - videosToday).coerceAtLeast(0)
    return when (personality) {
      CoachPersonality.GENTLE -> CoachFeedback(
        headline = "Within your daily rhythm",
        message = "$videosToday videos watched ($durationLabel). You have $remaining videos left in today's budget.",
        isPositive = true,
      )
      CoachPersonality.DIRECT -> CoachFeedback(
        headline = "On track",
        message = "$videosToday / $limitVideos videos used ($durationLabel / ${prefs.dailyTimeLimitMinutes}m).",
        isPositive = true,
      )
      CoachPersonality.STRICT -> CoachFeedback(
        headline = "Budget remaining: $remaining",
        message = "You've spent $durationLabel so far. Make sure every remaining minute is deliberate.",
        isPositive = true,
      )
      CoachPersonality.ROAST -> CoachFeedback(
        headline = "Still under the wire",
        message = "$videosToday videos ($durationLabel) down, $remaining left before I start judging your life choices.",
        isPositive = true,
      )
    }
  }

  fun generateWeeklyFeedback(
    personality: CoachPersonality,
    weeklyVideos: Int,
    weeklyShortFormMs: Long,
    weeklyAppUsageMs: Long,
    prevWeekVideos: Int,
    trackingVerified: Boolean,
  ): String {
    if (!trackingVerified && weeklyVideos == 0) {
      return UNVERIFIED_TRACKING_MESSAGE
    }
    if (weeklyAppUsageMs >= 120_000L && weeklyVideos == 0) {
      return UNVERIFIED_TRACKING_MESSAGE
    }
    val dur = DateUtils.formatDurationMs(weeklyShortFormMs)
    if (weeklyVideos == 0) {
      return when (personality) {
        CoachPersonality.GENTLE -> "No short-form videos recorded this week. Great consistency protecting your attention."
        CoachPersonality.DIRECT -> "0 short-form videos recorded across this week."
        CoachPersonality.STRICT -> "Zero short-form drift this week. Maintain that standard."
        CoachPersonality.ROAST -> "0 videos all week. Your feed algorithm is officially confused."
      }
    }
    val delta = if (prevWeekVideos > 0) {
      val pct = (((weeklyVideos - prevWeekVideos).toFloat() / prevWeekVideos) * 100f).toInt()
      if (pct < 0) " (${-pct}% less than last week)" else if (pct > 0) " (+$pct% vs last week)" else ""
    } else ""
    return when (personality) {
      CoachPersonality.GENTLE -> "$weeklyVideos short-form videos ($dur) across this week$delta. Keep building intentional habits."
      CoachPersonality.DIRECT -> "Weekly total: $weeklyVideos videos in $dur of short-form viewing$delta."
      CoachPersonality.STRICT -> "$weeklyVideos videos and $dur consumed this week$delta. Audit which sessions were actually worth it."
      CoachPersonality.ROAST -> "$weeklyVideos clips and $dur this week$delta. Hope at least two of them were educational."
    }
  }

  fun generateInterventionMessage(
    personality: CoachPersonality,
    platform: ShortFormPlatform,
    sessionVideos: Int,
    sessionDurationSec: Int,
    todayVideos: Int,
    todayShortFormMs: Long,
    dailyTimeLimitMinutes: Int,
    isRestrictedWindow: Boolean,
  ): String {
    val sessionDurLabel = DateUtils.formatDurationSeconds(sessionDurationSec)
    if (isRestrictedWindow) {
      return when (personality) {
        CoachPersonality.GENTLE -> "You set this time aside to focus. Would you like to pause ${platform.shortName} and get back to your plan?"
        CoachPersonality.DIRECT -> "You planned to focus right now. You've watched $sessionVideos videos in $sessionDurLabel."
        CoachPersonality.STRICT -> "You planned to study or work now. Is continuing to scroll helping you achieve that goal?"
        CoachPersonality.ROAST -> "Wait—wasn't this supposed to be focus time? $sessionVideos videos says otherwise."
      }
    }

    val budgetMinLeft = (dailyTimeLimitMinutes - (todayShortFormMs / 60_000L).toInt())
    return when (personality) {
      CoachPersonality.GENTLE -> "You opened ${platform.shortName} for a quick break. After $sessionVideos videos ($sessionDurLabel), how are you feeling?"
      CoachPersonality.DIRECT -> "$sessionVideos videos. $sessionDurLabel. You opened ${platform.shortName} for a quick break. Is this still a break?"
      CoachPersonality.STRICT -> "$sessionDurLabel gone in one sitting ($todayVideos total today). Close the feed now and reclaim your attention."
      CoachPersonality.ROAST -> if (budgetMinLeft <= 0) {
        "$todayVideos videos today and ${-budgetMinLeft}m past budget. Surely the next clip will change your life, right?"
      } else {
        "$sessionVideos clips in $sessionDurLabel. Your attention span just sent an SOS."
      }
    }
  }

  fun generateNotificationMessage(
    personality: CoachPersonality,
    trigger: AlertTrigger,
  ): Pair<String, String> {
    return when (trigger) {
      is AlertTrigger.VideoCountMilestone -> {
        val title = "Unscroll · ${trigger.videos} videos"
        val body = when (personality) {
          CoachPersonality.GENTLE -> "You've watched ${trigger.videos} videos in ${DateUtils.formatDurationSeconds(trigger.sessionSec)}. Pause for a breath?"
          CoachPersonality.DIRECT -> "You've watched ${trigger.videos} videos in ${DateUtils.formatDurationSeconds(trigger.sessionSec)}. Was that intentional?"
          CoachPersonality.STRICT -> "${trigger.videos} videos watched today. Stop mindless swiping and close the feed."
          CoachPersonality.ROAST -> "${trigger.videos} videos already. The algorithm says thanks for the free engagement."
        }
        title to body
      }
      is AlertTrigger.ContinuousSession -> {
        val title = "Unscroll · ${trigger.minutes}m continuous session"
        val body = when (personality) {
          CoachPersonality.GENTLE -> "You've been scrolling for ${trigger.minutes} minutes straight. A quick break can clear your head."
          CoachPersonality.DIRECT -> "You've been scrolling continuously for ${trigger.minutes} minutes."
          CoachPersonality.STRICT -> "${trigger.minutes} minutes nonstop. Break the loop right now."
          CoachPersonality.ROAST -> "${trigger.minutes} minutes without blinking. Blink twice if the feed is holding you hostage."
        }
        title to body
      }
      is AlertTrigger.DailyLimitReached -> {
        val title = "Daily limit reached"
        val body = when (personality) {
          CoachPersonality.GENTLE -> "You've reached your daily entertainment limit (${trigger.limitLabel}). Let's wrap up for today."
          CoachPersonality.DIRECT -> "You've reached your daily entertainment limit (${trigger.limitLabel})."
          CoachPersonality.STRICT -> "Daily limit reached (${trigger.limitLabel}). Any further scrolling is off-plan."
          CoachPersonality.ROAST -> "Limit reached (${trigger.limitLabel}). Congratulations, you finished today's quota. Now close it."
        }
        title to body
      }
      is AlertTrigger.OverBudget -> {
        val title = "Over budget by ${trigger.overMinutes}m"
        val body = when (personality) {
          CoachPersonality.GENTLE -> "You've gone ${trigger.overMinutes} minutes past today's limit. It's okay—stop now and save the rest of your day."
          CoachPersonality.DIRECT -> "You've exceeded your daily budget by ${trigger.overMinutes} minutes."
          CoachPersonality.STRICT -> "You've exceeded your daily limit by ${trigger.overMinutes} minutes. Your goals haven't changed, but your actions have."
          CoachPersonality.ROAST -> "+${trigger.overMinutes}m over budget. Your future self is asking for a refund."
        }
        title to body
      }
      is AlertTrigger.RestrictedPeriod -> {
        val title = "Scheduled focus window"
        val body = when (personality) {
          CoachPersonality.GENTLE -> "You set ${trigger.scheduleLabel} as scroll-free time. Want to switch back?"
          CoachPersonality.DIRECT -> "You planned ${trigger.scheduleLabel} today. Is continuing to scroll helping you achieve that goal?"
          CoachPersonality.STRICT -> "${trigger.scheduleLabel} is active. Stop scrolling and honor your schedule."
          CoachPersonality.ROAST -> "${trigger.scheduleLabel} called. It wants your attention back."
        }
        title to body
      }
    }
  }
}

sealed class AlertTrigger {
  data class VideoCountMilestone(val videos: Int, val sessionSec: Int) : AlertTrigger()
  data class ContinuousSession(val minutes: Int) : AlertTrigger()
  data class DailyLimitReached(val limitLabel: String) : AlertTrigger()
  data class OverBudget(val overMinutes: Int) : AlertTrigger()
  data class RestrictedPeriod(val scheduleLabel: String) : AlertTrigger()
}
