package com.example

import com.example.data.local.GoalEntity
import com.example.data.local.UserPreferences
import com.example.model.AntiBypassMode
import com.example.model.GoalType
import com.example.model.ShortFormPlatform
import com.example.util.BlockCategory
import com.example.util.DateUtils
import com.example.util.FrictionGuard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FrictionGuardTest {

  @Test
  fun `hard feed blocker triggers on daily video limit and respects emergency bypass`() {
    val prefs = UserPreferences(
      hardFeedBlockerEnabled = true,
      blockOnDailyLimit = true,
      blockOnSchedules = false,
      dailyVideoLimit = 50,
      dailyTimeLimitMinutes = 60,
    )
    assertNull(FrictionGuard.evaluateBlockDecision(prefs, emptyList(), todayVideos = 49, todayShortFormMs = 10_000L))

    val blocked = FrictionGuard.evaluateBlockDecision(prefs, emptyList(), todayVideos = 50, todayShortFormMs = 10_000L)
    assertNotNull(blocked)
    assertEquals(BlockCategory.DAILY_VIDEO_LIMIT, blocked?.category)

    val bypassed = prefs.copy(hardBlockBypassUntilMs = System.currentTimeMillis() + 60_000L)
    assertNull(FrictionGuard.evaluateBlockDecision(bypassed, emptyList(), todayVideos = 50, todayShortFormMs = 10_000L))
  }

  @Test
  fun `hard feed blocker triggers on active custom schedule goal`() {
    val now = System.currentTimeMillis()
    val minNow = DateUtils.currentMinuteOfDay(now)
    val startMin = (minNow + 1440 - 15) % 1440
    val endMin = (minNow + 30) % 1440
    val customSchedule = GoalEntity(
      id = 99L,
      title = "Deep Focus",
      typeId = GoalType.NO_SCROLLING_SCHEDULE.id,
      targetValue = 0,
      startMinuteOfDay = startMin,
      endMinuteOfDay = endMin,
      isEnabled = true,
      isBuiltIn = false,
    )
    val prefs = UserPreferences(
      hardFeedBlockerEnabled = true,
      blockOnDailyLimit = true,
      blockOnSchedules = true,
      studyHoursEnabled = false,
      workHoursEnabled = false,
      bedtimeEnabled = false,
    )
    val decision = FrictionGuard.evaluateBlockDecision(prefs, listOf(customSchedule), todayVideos = 0, todayShortFormMs = 0L, nowMs = now)
    assertNotNull(decision)
    assertEquals(BlockCategory.SCHEDULE_WINDOW, decision?.category)
    assertTrue(decision?.detail?.contains("Deep Focus") == true)
  }

  @Test
  fun `mindful opening delay triggers on fresh entry and respects watch intention`() {
    val now = 1_700_000_000_000L
    val prefs = UserPreferences(
      mindfulOpeningDelayEnabled = true,
      intentionPlatformId = ShortFormPlatform.INSTAGRAM_REELS.id,
      intentionExpiresAtMs = now + 180_000L,
    )

    // Active intention on Instagram suppresses opening delay
    assertFalse(
      FrictionGuard.shouldShowOpeningDelay(
        prefs = prefs,
        platform = ShortFormPlatform.INSTAGRAM_REELS,
        justEnteredFeed = true,
        hasActiveBlock = false,
        lastShownPlatformMs = 0L,
        nowMs = now,
      )
    )

    // Different platform still prompts
    assertTrue(
      FrictionGuard.shouldShowOpeningDelay(
        prefs = prefs,
        platform = ShortFormPlatform.YOUTUBE_SHORTS,
        justEnteredFeed = true,
        hasActiveBlock = false,
        lastShownPlatformMs = 0L,
        nowMs = now,
      )
    )

    // Hard block supersedes opening delay
    assertFalse(
      FrictionGuard.shouldShowOpeningDelay(
        prefs = prefs,
        platform = ShortFormPlatform.YOUTUBE_SHORTS,
        justEnteredFeed = true,
        hasActiveBlock = true,
        lastShownPlatformMs = 0L,
        nowMs = now,
      )
    )
  }

  @Test
  fun `anti-bypass pin hashing and protection weakening rules work cleanly`() {
    val hash = FrictionGuard.hashPin("4289")
    assertTrue(FrictionGuard.verifyPin("4289", hash))
    assertFalse(FrictionGuard.verifyPin("0000", hash))

    val guarded = UserPreferences(
      antiBypassMode = AntiBypassMode.PIN,
      antiBypassPinHash = hash,
      dailyVideoLimit = 50,
      hardFeedBlockerEnabled = true,
    )

    // Loosening limit or turning off blocker requires challenge
    assertTrue(FrictionGuard.isWeakeningProtectionChange(guarded, guarded.copy(dailyVideoLimit = 80)))
    assertTrue(FrictionGuard.isWeakeningProtectionChange(guarded, guarded.copy(hardFeedBlockerEnabled = false)))
    assertTrue(FrictionGuard.isWeakeningProtectionChange(guarded, guarded.copy(trackingPaused = true)))
    assertTrue(FrictionGuard.isWeakeningProtectionChange(guarded, guarded.copy(antiBypassMode = AntiBypassMode.OFF)))

    // Tightening limits does NOT require challenge
    assertFalse(FrictionGuard.isWeakeningProtectionChange(guarded, guarded.copy(dailyVideoLimit = 30)))
    assertFalse(FrictionGuard.isWeakeningProtectionChange(guarded, guarded.copy(workHoursEnabled = true)))
  }
}
