package com.example.tracking

import com.example.model.ShortFormPlatform

data class VideoTransitionOutcome(
  val countedNewView: Boolean,
  val isRevisited: Boolean,
  val ignoredReason: String? = null,
)

/**
 * Stateful, deterministic tracker that prevents duplicate video counts from UI refreshes,
 * loading screens, comments/share sheets, pause/resume, or video loops.
 */
class ShortFormSessionTracker(
  private val minDwellBetweenVideosMs: Long = 1000L,
) {
  var activePlatform: ShortFormPlatform? = null
    private set
  var isInShortFormFeed: Boolean = false
    private set
  var isOverlayOrPaused: Boolean = false
    private set
  var sessionStartMs: Long = 0L
    private set
  var lastActivityMs: Long = 0L
    private set
  var sessionVideosViewed: Int = 0
    private set
  var sessionVideoTransitions: Int = 0
    private set
  var sessionScrollActions: Int = 0
    private set
  var sessionRevisitedCount: Int = 0
    private set

  private var lastVideoSignature: String? = null
  private var lastVideoCountedAtMs: Long = 0L
  private var pendingScrollTransitionAtMs: Long = 0L
  private var lastScrollCountedAtMs: Long = 0L
  private val seenSignaturesToday = LinkedHashSet<String>()
  private var seenDateKey: String = ""

  fun resetDailySignaturesIfNeeded(dateKey: String) {
    if (seenDateKey != dateKey) {
      seenDateKey = dateKey
      seenSignaturesToday.clear()
    }
  }

  fun onSnapshot(
    snapshot: DetectionSnapshot,
    nowMs: Long,
    dateKey: String,
    strictMode: Boolean,
  ): VideoTransitionOutcome {
    resetDailySignaturesIfNeeded(dateKey)
    activePlatform = snapshot.platform
    lastActivityMs = nowMs

    if (snapshot.isTemporaryOverlay) {
      isOverlayOrPaused = true
      pendingScrollTransitionAtMs = 0L
      return VideoTransitionOutcome(
        countedNewView = false,
        isRevisited = false,
        ignoredReason = "Comments/share overlay active",
      )
    }

    if (!snapshot.isInShortFormFeed) {
      isInShortFormFeed = false
      isOverlayOrPaused = false
      pendingScrollTransitionAtMs = 0L
      return VideoTransitionOutcome(
        countedNewView = false,
        isRevisited = false,
        ignoredReason = snapshot.reason,
      )
    }

    val wasInFeed = isInShortFormFeed
    isInShortFormFeed = true
    isOverlayOrPaused = false

    if (sessionStartMs == 0L) {
      sessionStartMs = nowMs
    }

    val sig = snapshot.contentSignature
    val elapsedSinceLastCount = nowMs - lastVideoCountedAtMs
    val elapsedSinceScroll = if (pendingScrollTransitionAtMs > 0L) nowMs - pendingScrollTransitionAtMs else Long.MAX_VALUE
    val hasSettledScroll = pendingScrollTransitionAtMs > 0L && elapsedSinceScroll in 450L..5000L

    val (shouldCount, ignoreReason) = when {
      // Initial entry into a verified short-form video feed
      !wasInFeed && sessionVideosViewed == 0 -> true to null
      // Distinct content signature after minimum dwell (and not mid-swipe)
      sig != null && sig != lastVideoSignature && elapsedSinceLastCount >= minDwellBetweenVideosMs && elapsedSinceScroll >= 450L -> true to null
      // Confirmed vertical scroll gesture outside any overlay followed by a settled feed state after dwell
      hasSettledScroll && elapsedSinceLastCount >= minDwellBetweenVideosMs -> true to null
      sig != null && sig == lastVideoSignature -> false to "Same video signature (loop/refresh)"
      elapsedSinceScroll < 450L -> false to "Waiting for scroll transition to settle"
      elapsedSinceLastCount < minDwellBetweenVideosMs -> false to "Dwell under ${minDwellBetweenVideosMs}ms"
      else -> false to "No confirmed transition"
    }

    if (!shouldCount) {
      return VideoTransitionOutcome(
        countedNewView = false,
        isRevisited = false,
        ignoredReason = ignoreReason,
      )
    }

    val countedFromSettledScroll = hasSettledScroll
    pendingScrollTransitionAtMs = 0L
    lastVideoCountedAtMs = nowMs
    sessionVideoTransitions++

    val revisited = if (sig != null) {
      val alreadySeen = seenSignaturesToday.contains(sig)
      seenSignaturesToday.add(sig)
      if (seenSignaturesToday.size > 500) {
        val iterator = seenSignaturesToday.iterator()
        if (iterator.hasNext()) {
          iterator.next()
          iterator.remove()
        }
      }
      // If triggered by a real settled scroll gesture even when two clips shared chrome text,
      // don't mark identical fallback chrome signatures as "revisited"
      val genuinelyRevisited = alreadySeen && (!countedFromSettledScroll || sig != lastVideoSignature)
      lastVideoSignature = sig
      genuinelyRevisited
    } else {
      false
    }

    sessionVideosViewed++
    if (revisited) {
      sessionRevisitedCount++
    }
    return VideoTransitionOutcome(countedNewView = true, isRevisited = revisited)
  }

  fun onScrollGesture(platform: ShortFormPlatform, nowMs: Long): Boolean {
    if (activePlatform != platform || !isInShortFormFeed || isOverlayOrPaused) {
      return false
    }
    if (nowMs - lastScrollCountedAtMs >= 350L) {
      sessionScrollActions++
      lastScrollCountedAtMs = nowMs
    }
    pendingScrollTransitionAtMs = nowMs
    lastActivityMs = nowMs
    return true
  }

  fun endSession(nowMs: Long): CompletedSessionSummary? {
    val platform = activePlatform
    val start = sessionStartMs
    val durationSec = if (start > 0L && nowMs >= start) {
      ((nowMs - start) / 1000L).toInt().coerceIn(0, 86_400)
    } else 0
    val summary = if (platform != null && start > 0L && (durationSec >= 1 || sessionVideosViewed > 0)) {
      CompletedSessionSummary(
        platform = platform,
        startTimeMs = start,
        endTimeMs = nowMs,
        durationSec = durationSec,
        videosViewed = sessionVideosViewed,
        videoTransitions = sessionVideoTransitions,
        scrollActions = sessionScrollActions,
        revisitedCount = sessionRevisitedCount,
      )
    } else {
      null
    }

    activePlatform = null
    isInShortFormFeed = false
    isOverlayOrPaused = false
    sessionStartMs = 0L
    lastActivityMs = 0L
    sessionVideosViewed = 0
    sessionVideoTransitions = 0
    sessionScrollActions = 0
    sessionRevisitedCount = 0
    lastVideoSignature = null
    lastVideoCountedAtMs = 0L
    pendingScrollTransitionAtMs = 0L
    lastScrollCountedAtMs = 0L
    return summary
  }
}

data class CompletedSessionSummary(
  val platform: ShortFormPlatform,
  val startTimeMs: Long,
  val endTimeMs: Long,
  val durationSec: Int,
  val videosViewed: Int,
  val videoTransitions: Int,
  val scrollActions: Int,
  val revisitedCount: Int,
)
