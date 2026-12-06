package com.example.model

import androidx.compose.ui.graphics.Color

enum class ShortFormPlatform(
  val id: String,
  val displayName: String,
  val shortName: String,
  val packageNames: Set<String>,
  val accentColor: Color,
  val unitLabel: String,
) {
  INSTAGRAM_REELS(
    id = "instagram_reels",
    displayName = "Instagram Reels",
    shortName = "Instagram",
    packageNames = setOf("com.instagram.android"),
    accentColor = Color(0xFFD66B9E),
    unitLabel = "videos",
  ),
  YOUTUBE_SHORTS(
    id = "youtube_shorts",
    displayName = "YouTube Shorts",
    shortName = "YouTube",
    packageNames = setOf("com.google.android.youtube"),
    accentColor = Color(0xFFFF4545),
    unitLabel = "videos",
  ),
  TIKTOK(
    id = "tiktok",
    displayName = "TikTok",
    shortName = "TikTok",
    packageNames = setOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill", "com.zhiliaoapp.musically.go"),
    accentColor = Color(0xFF65D6D0),
    unitLabel = "videos",
  );

  companion object {
    fun fromId(id: String?): ShortFormPlatform? = entries.find { it.id == id }

    fun fromPackageName(pkg: String?): ShortFormPlatform? {
      if (pkg.isNullOrBlank()) return null
      return entries.find { pkg in it.packageNames }
    }
  }
}

enum class TrackingStatus(val label: String) {
  ACTIVE("Tracking"),
  PAUSED("Paused"),
  PERMISSION_REQUIRED("Permission Required"),
  INTERRUPTED("Tracking Interrupted"),
  PLATFORM_UNAVAILABLE("Platform Unavailable"),
}

enum class CoachPersonality(
  val id: String,
  val displayName: String,
  val description: String,
  val previewMessage: String,
) {
  GENTLE(
    id = "gentle",
    displayName = "Gentle Coach",
    description = "Supportive, encouraging reminders that promote healthier habits.",
    previewMessage = "You've watched 25 videos. Taking a quick breather right now can help reset your focus.",
  ),
  DIRECT(
    id = "direct",
    displayName = "Direct Coach",
    description = "Clear, straightforward feedback about time usage and personal goals.",
    previewMessage = "You've reached 45 minutes of short-form video today. Your daily limit is 60 minutes.",
  ),
  STRICT(
    id = "strict",
    displayName = "Strict Mode",
    description = "Firm messages that challenge procrastination and ignored commitments.",
    previewMessage = "You've exceeded your daily limit by 94 minutes. Your goals haven't changed, but your actions have.",
  ),
  ROAST(
    id = "roast",
    displayName = "Roast Mode",
    description = "Witty, sarcastic reminders that challenge unnecessary scrolling.",
    previewMessage = "247 videos today. At this point, your thumb deserves a salary.",
  );

  companion object {
    fun fromId(id: String?): CoachPersonality = entries.find { it.id == id } ?: DIRECT
  }
}

enum class CoachIntensity(val id: String, val label: String) {
  LOW("low", "Minimal"),
  BALANCED("balanced", "Balanced"),
  HIGH("high", "Proactive");

  companion object {
    fun fromId(id: String?): CoachIntensity = entries.find { it.id == id } ?: BALANCED
  }
}

enum class ThemeMode(val id: String, val label: String) {
  DARK("dark", "Dark"),
  LIGHT("light", "Light"),
  SYSTEM("system", "System");

  companion object {
    fun fromId(id: String?): ThemeMode = entries.find { it.id == id } ?: DARK
  }
}

enum class AccentPreset(val id: String, val label: String, val color: Color) {
  MONOCHROME("monochrome", "Nothing Mono", Color(0xFFF5F5F5)),
  CRIMSON("crimson", "Nothing Red", Color(0xFFFF3B45)),
  EMERALD("emerald", "Focus Mint", Color(0xFF55C98A)),
  AMBER("amber", "Solar Amber", Color(0xFFF5C542));

  companion object {
    fun fromId(id: String?): AccentPreset = entries.find { it.id == id } ?: MONOCHROME
  }
}

enum class GoalType(val id: String, val label: String) {
  DAILY_VIDEO_LIMIT("daily_video_limit", "Daily Video Limit"),
  DAILY_TIME_LIMIT("daily_time_limit", "Daily Time Limit"),
  MAX_CONTINUOUS_SESSION("max_continuous_session", "Max Continuous Session"),
  WEEKLY_VIDEO_LIMIT("weekly_video_limit", "Weekly Video Limit"),
  PLATFORM_VIDEO_LIMIT("platform_video_limit", "Platform Video Limit"),
  PLATFORM_TIME_LIMIT("platform_time_limit", "Platform Time Limit"),
  NO_SCROLLING_SCHEDULE("no_scrolling_schedule", "No Scrolling Period");

  companion object {
    fun fromId(id: String?): GoalType = entries.find { it.id == id } ?: DAILY_VIDEO_LIMIT
  }
}

enum class PermissionKind(
  val id: String,
  val title: String,
  val explanation: String,
  val isMandatory: Boolean,
  val skippedImpact: String?,
) {
  USAGE_ACCESS(
    id = "usage_access",
    title = "Usage Access",
    explanation = "Detects when Instagram, YouTube, or TikTok is opened and measures total app time accurately without reading private content.",
    isMandatory = true,
    skippedImpact = null,
  ),
  ACCESSIBILITY_SERVICE(
    id = "accessibility_service",
    title = "Accessibility Service",
    explanation = "Distinguishes Reels, Shorts, and TikTok feeds from regular messaging or browsing, and counts real video transitions.",
    isMandatory = true,
    skippedImpact = null,
  ),
  NOTIFICATIONS(
    id = "notifications",
    title = "Notifications",
    explanation = "Delivers real-time accountability alerts, limit reminders, and daily or weekly reports.",
    isMandatory = false,
    skippedImpact = "You won't receive limit alerts or background tracking status notifications.",
  ),
  BATTERY_OPTIMIZATION(
    id = "battery_optimization",
    title = "Unrestricted Background",
    explanation = "Prevents the system from terminating Unscroll's tracker during extended sessions or after restarts.",
    isMandatory = false,
    skippedImpact = "Some devices may pause background tracking during long sessions.",
  ),
  OVERLAY_POPUP(
    id = "overlay_popup",
    title = "Display Over Other Apps",
    explanation = "Shows optional 'Still scrolling?' intervention cards directly over short-form video feeds when thresholds are hit.",
    isMandatory = false,
    skippedImpact = "Real-time overlay popups will be disabled; Unscroll will use notifications instead.",
  ),
}

data class PermissionStatusItem(
  val kind: PermissionKind,
  val isGranted: Boolean,
  val isSupported: Boolean = true,
  val deviceNote: String? = null,
)

enum class AntiBypassMode(
  val id: String,
  val label: String,
  val description: String,
) {
  OFF("off", "Off", "No extra verification before changing limits or snoozing popups."),
  MATH("math", "Math Challenge", "Solve an arithmetic problem before relaxing limits or snoozing."),
  COOLDOWN("cooldown", "Cooldown Timer", "Wait out a mandatory calm-down countdown before bypassing."),
  PIN("pin", "4-Digit PIN", "Require a 4-digit PIN before pausing tracking, editing limits, or snoozing.");

  companion object {
    fun fromId(id: String?): AntiBypassMode = entries.find { it.id == id } ?: OFF
  }
}

enum class OpeningDelayMode(
  val id: String,
  val label: String,
) {
  BREATHING("breathing", "Breathing"),
  INTENTION("intention", "Intention"),
  BOTH("both", "Both");

  companion object {
    fun fromId(id: String?): OpeningDelayMode = entries.find { it.id == id } ?: BOTH
  }
}

enum class OverlayKind {
  INTERVENTION,
  MINDFUL_DELAY,
  HARD_BLOCK,
}

