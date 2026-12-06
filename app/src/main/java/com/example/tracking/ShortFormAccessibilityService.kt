package com.example.tracking

import android.accessibilityservice.AccessibilityService
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.example.UnscrollApplication
import com.example.model.ShortFormPlatform
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class ShortFormAccessibilityService : AccessibilityService() {

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private var settleInspectJob: Job? = null
  private var scrollSettleJob: Job? = null
  private var lastInspectionAtMs: Long = 0L
  private var lastScrollAtMs: Long = 0L

  override fun onServiceConnected() {
    super.onServiceConnected()
    activeInstance = this
    isConnected = true
    val coordinator = (application as? UnscrollApplication)?.trackingCoordinator
    coordinator?.onAccessibilityConnectionChanged(true)
    if (PermissionChecker.areMandatoryPermissionsGranted(this)) {
      TrackingForegroundService.ensureStarted(this)
    }
  }

  override fun onAccessibilityEvent(event: AccessibilityEvent?) {
    if (event == null) return
    val pkg = event.packageName?.toString() ?: return
    val coordinator = (application as? UnscrollApplication)?.trackingCoordinator ?: return

    val platform = ShortFormPlatform.fromPackageName(pkg)
    if (platform == null) {
      // Strictly avoid reading screen content of non-monitored apps; only detect foreground switch
      if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
        val cls = event.className?.toString() ?: ""
        val isTransientSystemUi = (pkg == "com.android.systemui" || pkg == "com.vivo.upslide") &&
          !cls.contains("Recents", ignoreCase = true) &&
          !cls.contains("Launcher", ignoreCase = true)
        if (!isTransientSystemUi) {
          settleInspectJob?.cancel()
          scrollSettleJob?.cancel()
          coordinator.handleNonMonitoredAppForeground(pkg)
        }
      }
      return
    }

    val eventTypeName = when (event.eventType) {
      AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> "WINDOW_STATE"
      AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED -> "WINDOW_CONTENT"
      AccessibilityEvent.TYPE_VIEW_SCROLLED -> "VIEW_SCROLLED"
      else -> "OTHER"
    }
    coordinator.recordRawAccessibilityEvent(platform, eventTypeName)

    val nowUptime = SystemClock.uptimeMillis()

    if (event.eventType == AccessibilityEvent.TYPE_VIEW_SCROLLED) {
      if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
        val dx = kotlin.math.abs(event.scrollDeltaX)
        val dy = kotlin.math.abs(event.scrollDeltaY)
        if (dx > 0 && dy == 0) {
          // Ignore purely horizontal scroll gestures inside captions/carousels
          return
        }
      }
      lastScrollAtMs = nowUptime
      coordinator.handleScrollGesture(platform)
      // Dedicated post-scroll inspection 550ms later so settled video content is always evaluated
      scrollSettleJob?.cancel()
      scrollSettleJob = scope.launch {
        delay(550L)
        lastInspectionAtMs = SystemClock.uptimeMillis()
        inspectActivePlatformWindow(platform, event.className?.toString())
      }
      return
    }

    if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
      settleInspectJob?.cancel()
      settleInspectJob = scope.launch {
        delay(70L)
        lastInspectionAtMs = SystemClock.uptimeMillis()
        inspectActivePlatformWindow(platform, event.className?.toString())
      }
      return
    }

    // TYPE_WINDOW_CONTENT_CHANGED: prevent continuous-animation starvation via max-wait cap
    val timeSinceLastInspect = nowUptime - lastInspectionAtMs
    val recentlyScrolled = (nowUptime - lastScrollAtMs) < 550L
    if (recentlyScrolled) {
      // Let scrollSettleJob evaluate the settled video cleanly
      return
    }

    if (timeSinceLastInspect >= 450L && settleInspectJob?.isActive != true) {
      settleInspectJob = scope.launch {
        delay(90L)
        lastInspectionAtMs = SystemClock.uptimeMillis()
        inspectActivePlatformWindow(platform, event.className?.toString())
      }
    } else if (settleInspectJob?.isActive != true) {
      settleInspectJob = scope.launch {
        delay(220L)
        lastInspectionAtMs = SystemClock.uptimeMillis()
        inspectActivePlatformWindow(platform, event.className?.toString())
      }
    }
  }

  private fun inspectActivePlatformWindow(expectedPlatform: ShortFormPlatform, className: String?) {
    val coordinator = (application as? UnscrollApplication)?.trackingCoordinator ?: return
    val root = findMatchingRootNode(expectedPlatform) ?: return
    val pkg = root.packageName?.toString() ?: expectedPlatform.packageNames.first()

    try {
      val (viewIds, texts, hasScrollable) = ShortFormDetector.collectNodeSignals(root)
      val snapshot = ShortFormDetector.classifySnapshot(
        packageName = pkg,
        className = className,
        viewIds = viewIds,
        texts = texts,
        hasScrollableContainer = hasScrollable,
      ) ?: return
      coordinator.handleAccessibilitySnapshot(snapshot)
    } finally {
      @Suppress("DEPRECATION")
      root.recycle()
    }
  }

  private fun findMatchingRootNode(platform: ShortFormPlatform): AccessibilityNodeInfo? {
    val active = runCatching { rootInActiveWindow }.getOrNull()
    if (active != null && active.packageName?.toString() in platform.packageNames) {
      return active
    }
    @Suppress("DEPRECATION")
    active?.recycle()

    val windowList = runCatching { windows }.getOrNull() ?: return null
    for (win in windowList) {
      val root = runCatching { win.root }.getOrNull() ?: continue
      if (root.packageName?.toString() in platform.packageNames) {
        return root
      }
      @Suppress("DEPRECATION")
      root.recycle()
    }
    return null
  }

  override fun onInterrupt() {
    isConnected = false
    (application as? UnscrollApplication)?.trackingCoordinator?.onAccessibilityConnectionChanged(false)
  }

  override fun onDestroy() {
    super.onDestroy()
    isConnected = false
    settleInspectJob?.cancel()
    scrollSettleJob?.cancel()
    scope.cancel()
    if (activeInstance === this) {
      activeInstance = null
    }
    (application as? UnscrollApplication)?.trackingCoordinator?.onAccessibilityConnectionChanged(false)
  }

  companion object {
    @Volatile
    var isConnected: Boolean = false
      private set

    @Volatile
    private var activeInstance: ShortFormAccessibilityService? = null

    fun requestExitToHome(): Boolean {
      return activeInstance?.performGlobalAction(GLOBAL_ACTION_HOME) ?: false
    }

    fun requestBackOutOfFeed(platform: ShortFormPlatform): Boolean {
      val service = activeInstance ?: return false
      return when (platform) {
        // TikTok launches directly into the For You short-form feed, so Home cleanly exits it
        ShortFormPlatform.TIKTOK -> service.performGlobalAction(GLOBAL_ACTION_HOME)
        // Instagram Reels & YouTube Shorts sit on top of DMs/Feed/Search/Regular Watch, so Back leaves DMs & full videos usable
        ShortFormPlatform.INSTAGRAM_REELS,
        ShortFormPlatform.YOUTUBE_SHORTS -> service.performGlobalAction(GLOBAL_ACTION_BACK)
      }
    }
  }
}
