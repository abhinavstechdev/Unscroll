package com.example

import com.example.coach.AccountabilityCoachEngine
import com.example.data.local.UserPreferences
import com.example.model.CoachPersonality
import com.example.model.ShortFormPlatform
import com.example.tracking.ShortFormDetector
import com.example.tracking.ShortFormSessionTracker
import com.example.util.DateUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShortFormTrackingTest {

  @Test
  fun `instagram detector distinguishes reels from dm, profile, and real comments sheet`() {
    val reelsWithCommentButton = ShortFormDetector.classifySnapshot(
      packageName = "com.instagram.android",
      className = "androidx.viewpager2.widget.ViewPager2",
      viewIds = listOf(
        "com.instagram.android:id/clips_viewer_view_pager",
        "com.instagram.android:id/clips_comment_button",
        "com.instagram.android:id/loading_spinner",
      ),
      texts = listOf("@creator_one", "Morning coffee"),
      hasScrollableContainer = true,
    )
    assertNotNull(reelsWithCommentButton)
    assertTrue(reelsWithCommentButton!!.isInShortFormFeed)
    assertFalse(reelsWithCommentButton.isTemporaryOverlay)

    val reelsCommentsSheet = ShortFormDetector.classifySnapshot(
      packageName = "com.instagram.android",
      className = "android.widget.FrameLayout",
      viewIds = listOf(
        "com.instagram.android:id/clips_viewer_view_pager",
        "com.instagram.android:id/comments_sheet",
      ),
      texts = listOf("Comments", "Add a comment"),
      hasScrollableContainer = true,
    )
    assertNotNull(reelsCommentsSheet)
    assertFalse(reelsCommentsSheet!!.isInShortFormFeed)
    assertTrue(reelsCommentsSheet.isTemporaryOverlay)

    val dm = ShortFormDetector.classifySnapshot(
      packageName = "com.instagram.android",
      className = "androidx.recyclerview.widget.RecyclerView",
      viewIds = listOf("com.instagram.android:id/direct_thread_recycler_view"),
      texts = listOf("Hey are you free?"),
      hasScrollableContainer = true,
    )
    assertNotNull(dm)
    assertFalse(dm!!.isInShortFormFeed)

    val profile = ShortFormDetector.classifySnapshot(
      packageName = "com.instagram.android",
      className = "android.widget.FrameLayout",
      viewIds = listOf("com.instagram.android:id/profile_header_container"),
      texts = listOf("Posts", "Followers"),
      hasScrollableContainer = true,
    )
    assertNotNull(profile)
    assertFalse(profile!!.isInShortFormFeed)
  }

  @Test
  fun `youtube detector distinguishes shorts with comment button or parent activity from regular watch and comments`() {
    val shorts = ShortFormDetector.classifySnapshot(
      packageName = "com.google.android.youtube",
      className = "com.google.android.apps.youtube.app.watchwhile.MainActivity",
      viewIds = listOf(
        "com.google.android.youtube:id/watch_while_layout",
        "com.google.android.youtube:id/reel_watch_player",
        "com.google.android.youtube:id/reel_comment_button",
      ),
      texts = listOf("@tech_shorts", "Quick tip"),
      hasScrollableContainer = true,
    )
    assertNotNull(shorts)
    assertTrue(shorts!!.isInShortFormFeed)
    assertFalse(shorts.isTemporaryOverlay)

    val shortsByLabels = ShortFormDetector.classifySnapshot(
      packageName = "com.google.android.youtube",
      className = "android.widget.FrameLayout",
      viewIds = listOf("com.google.android.youtube:id/watch_while_layout"),
      texts = listOf("Shorts", "Like", "Dislike", "Comments", "Share", "Remix"),
      hasScrollableContainer = true,
    )
    assertNotNull(shortsByLabels)
    assertTrue(shortsByLabels!!.isInShortFormFeed)

    val regularVideo = ShortFormDetector.classifySnapshot(
      packageName = "com.google.android.youtube",
      className = "com.google.android.apps.youtube.app.watchwhile.WatchWhileActivity",
      viewIds = listOf("com.google.android.youtube:id/watch_player"),
      texts = listOf("Full 45-minute documentary"),
      hasScrollableContainer = false,
    )
    assertNotNull(regularVideo)
    assertFalse(regularVideo!!.isInShortFormFeed)

    val comments = ShortFormDetector.classifySnapshot(
      packageName = "com.google.android.youtube",
      className = "android.widget.FrameLayout",
      viewIds = listOf("com.google.android.youtube:id/reel_watch_player", "com.google.android.youtube:id/engagement_panel_content"),
      texts = listOf("Comments"),
      hasScrollableContainer = true,
    )
    assertNotNull(comments)
    assertFalse(comments!!.isInShortFormFeed)
    assertTrue(comments.isTemporaryOverlay)
  }

  @Test
  fun `tiktok detector handles action buttons, obfuscated ids, and excludes real chat`() {
    val feed = ShortFormDetector.classifySnapshot(
      packageName = "com.zhiliaoapp.musically",
      className = "com.ss.android.ugc.aweme.feed.ui.FeedFragment",
      viewIds = listOf(
        "com.zhiliaoapp.musically:id/feed_viewpager",
        "com.zhiliaoapp.musically:id/anim_like_button",
      ),
      texts = listOf("For You", "@creator_tt"),
      hasScrollableContainer = true,
    )
    assertNotNull(feed)
    assertTrue(feed!!.isInShortFormFeed)

    val obfuscatedFeed = ShortFormDetector.classifySnapshot(
      packageName = "com.zhiliaoapp.musically.go",
      className = "androidx.viewpager.widget.ViewPager",
      viewIds = listOf("com.zhiliaoapp.musically.go:id/a1b"),
      texts = listOf("For You", "Following", "Like", "Comment", "Share"),
      hasScrollableContainer = true,
    )
    assertNotNull(obfuscatedFeed)
    assertTrue(obfuscatedFeed!!.isInShortFormFeed)

    val inbox = ShortFormDetector.classifySnapshot(
      packageName = "com.zhiliaoapp.musically",
      className = "com.ss.android.ugc.aweme.im.ChatActivity",
      viewIds = listOf("com.zhiliaoapp.musically:id/chat_message_list"),
      texts = listOf("Direct Message"),
      hasScrollableContainer = true,
    )
    assertNotNull(inbox)
    assertFalse(inbox!!.isInShortFormFeed)
  }

  @Test
  fun `session tracker counts 1 to 2 to 3 videos across scroll transitions and preserves short sessions`() {
    val tracker = ShortFormSessionTracker(minDwellBetweenVideosMs = 1000L)
    val day = "2026-12-06"
    val first = ShortFormDetector.classifySnapshot(
      packageName = "com.instagram.android",
      className = null,
      viewIds = listOf("clips_viewer", "clips_comment_button"),
      texts = listOf("@alice", "Clip 1"),
      hasScrollableContainer = true,
    )!!

    // 1. Enter Reels -> immediately counts first video
    val out1 = tracker.onSnapshot(first, nowMs = 1000L, dateKey = day, strictMode = true)
    assertTrue(out1.countedNewView)
    assertEquals(1, tracker.sessionVideosViewed)

    // UI refresh / loop does NOT recount
    val outLoop = tracker.onSnapshot(first, nowMs = 3500L, dateKey = day, strictMode = true)
    assertFalse(outLoop.countedNewView)

    // 2. Scroll too fast (< 450ms settle) -> wait
    tracker.onScrollGesture(ShortFormPlatform.INSTAGRAM_REELS, nowMs = 4000L)
    val second = ShortFormDetector.classifySnapshot(
      packageName = "com.instagram.android",
      className = null,
      viewIds = listOf("clips_viewer"),
      texts = listOf("@bob", "Clip 2"),
      hasScrollableContainer = true,
    )!!
    assertFalse(tracker.onSnapshot(second, nowMs = 4200L, dateKey = day, strictMode = true).countedNewView)

    // Settle after 550ms -> counts Video 2
    assertTrue(tracker.onSnapshot(second, nowMs = 4600L, dateKey = day, strictMode = true).countedNewView)
    assertEquals(2, tracker.sessionVideosViewed)

    // 3. Even when next video signature is missing (null), settled scroll increments Video 3
    tracker.onScrollGesture(ShortFormPlatform.INSTAGRAM_REELS, nowMs = 6000L)
    val thirdNoSig = ShortFormDetector.classifySnapshot(
      packageName = "com.instagram.android",
      className = null,
      viewIds = listOf("clips_viewer"),
      texts = emptyList(),
      hasScrollableContainer = true,
    )!!
    assertTrue(tracker.onSnapshot(thirdNoSig, nowMs = 6600L, dateKey = day, strictMode = true).countedNewView)
    assertEquals(3, tracker.sessionVideosViewed)

    val summary = tracker.endSession(nowMs = 39_000L)
    assertNotNull(summary)
    assertEquals(3, summary!!.videosViewed)
    assertEquals(38, summary.durationSec)
    assertEquals("38s", DateUtils.formatDurationSeconds(summary.durationSec))
  }

  @Test
  fun `settled scroll counts next video even when reels expose identical fallback chrome text, while loops do not recount`() {
    val tracker = ShortFormSessionTracker(minDwellBetweenVideosMs = 1000L)
    val day = "2026-12-07"
    val sameChromeSnapshot = ShortFormDetector.classifySnapshot(
      packageName = "com.instagram.android",
      className = "androidx.viewpager2.widget.ViewPager2",
      viewIds = listOf("com.instagram.android:id/clips_viewer_view_pager"),
      texts = listOf("Reels", "Audio clip"),
      hasScrollableContainer = true,
    )!!

    // Video 1 counted immediately
    assertTrue(tracker.onSnapshot(sameChromeSnapshot, nowMs = 10_000L, dateKey = day, strictMode = true).countedNewView)

    // Loop / UI refresh without scroll does NOT recount
    val loopOutcome = tracker.onSnapshot(sameChromeSnapshot, nowMs = 14_000L, dateKey = day, strictMode = true)
    assertFalse(loopOutcome.countedNewView)
    assertEquals("Same video signature (loop/refresh)", loopOutcome.ignoredReason)

    // Confirmed scroll -> settles 550ms later -> MUST count Video 2 even in strictMode
    assertTrue(tracker.onScrollGesture(ShortFormPlatform.INSTAGRAM_REELS, nowMs = 15_000L))
    val secondOutcome = tracker.onSnapshot(sameChromeSnapshot, nowMs = 15_550L, dateKey = day, strictMode = true)
    assertTrue(secondOutcome.countedNewView)
    assertFalse(secondOutcome.isRevisited)
    assertEquals(2, tracker.sessionVideosViewed)

    // Subsequent UI refresh after Video 2 does NOT double count
    assertFalse(tracker.onSnapshot(sameChromeSnapshot, nowMs = 17_000L, dateKey = day, strictMode = true).countedNewView)

    // Second scroll -> settles 550ms later -> Video 3
    assertTrue(tracker.onScrollGesture(ShortFormPlatform.INSTAGRAM_REELS, nowMs = 18_000L))
    assertTrue(tracker.onSnapshot(sameChromeSnapshot, nowMs = 18_550L, dateKey = day, strictMode = true).countedNewView)
    assertEquals(3, tracker.sessionVideosViewed)
    assertEquals(3, tracker.sessionVideoTransitions)

    // Ending already-ended tracker with sessionStartMs == 0L must return null (never epoch seconds)
    assertNotNull(tracker.endSession(nowMs = 20_000L))
    assertEquals(null, tracker.endSession(nowMs = 1_796_585_034_000L))
  }

  @Test
  fun `duration formatting shows seconds under 1 minute instead of 0m`() {
    assertEquals("0s", DateUtils.formatDurationMs(0L))
    assertEquals("38s", DateUtils.formatDurationMs(38_000L))
    assertEquals("1m 15s", DateUtils.formatDurationMs(75_000L))
    assertEquals("38s", DateUtils.formatDurationSeconds(38))
  }

  @Test
  fun `coach engine reports unverified tracking honestly and never uses today in weekly summary`() {
    val prefs = UserPreferences(dailyVideoLimit = 50, dailyTimeLimitMinutes = 60)

    val unverifiedByUsageGap = AccountabilityCoachEngine.generateDashboardFeedback(
      personality = CoachPersonality.DIRECT,
      videosToday = 0,
      shortFormTimeMs = 0L,
      totalAppUsageMs = 16 * 60_000L,
      lastDetectionMs = 0L,
      trackingVerified = true,
      videosYesterday = 0,
      prefs = prefs,
      isRestrictedWindowActive = false,
    )
    assertFalse(unverifiedByUsageGap.isPositive)
    assertEquals(AccountabilityCoachEngine.UNVERIFIED_TRACKING_MESSAGE, unverifiedByUsageGap.message)

    val unverifiedFlag = AccountabilityCoachEngine.generateDashboardFeedback(
      personality = CoachPersonality.GENTLE,
      videosToday = 0,
      shortFormTimeMs = 0L,
      totalAppUsageMs = 0L,
      lastDetectionMs = 0L,
      trackingVerified = false,
      videosYesterday = 0,
      prefs = prefs,
      isRestrictedWindowActive = false,
    )
    assertEquals(AccountabilityCoachEngine.UNVERIFIED_TRACKING_MESSAGE, unverifiedFlag.message)

    val weeklyZeroUnverified = AccountabilityCoachEngine.generateWeeklyFeedback(
      personality = CoachPersonality.DIRECT,
      weeklyVideos = 0,
      weeklyShortFormMs = 0L,
      weeklyAppUsageMs = 16 * 60_000L,
      prevWeekVideos = 0,
      trackingVerified = false,
    )
    assertFalse(weeklyZeroUnverified.contains("today", ignoreCase = true))
    assertTrue(weeklyZeroUnverified.contains("could not be verified", ignoreCase = true))

    val weeklyClean = AccountabilityCoachEngine.generateWeeklyFeedback(
      personality = CoachPersonality.GENTLE,
      weeklyVideos = 0,
      weeklyShortFormMs = 0L,
      weeklyAppUsageMs = 0L,
      prevWeekVideos = 0,
      trackingVerified = true,
    )
    assertFalse(weeklyClean.contains("today", ignoreCase = true))
  }
}
