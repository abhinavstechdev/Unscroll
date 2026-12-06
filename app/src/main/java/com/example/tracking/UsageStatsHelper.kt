package com.example.tracking

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import com.example.model.ShortFormPlatform
import java.util.Calendar

object UsageStatsHelper {

  /**
   * Queries Android UsageStatsManager for today's total foreground time per monitored app.
   * Returns empty map if Usage Access is not granted or unavailable.
   */
  fun queryTodayPlatformAppUsageMs(context: Context, nowMs: Long = System.currentTimeMillis()): Map<ShortFormPlatform, Long> {
    if (!PermissionChecker.isUsageAccessGranted(context)) return emptyMap()
    val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return emptyMap()
    val startOfDay = Calendar.getInstance().apply {
      timeInMillis = nowMs
      set(Calendar.HOUR_OF_DAY, 0)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    return try {
      val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, startOfDay, nowMs)
      val totals = mutableMapOf<ShortFormPlatform, Long>()
      stats?.forEach { usage ->
        val platform = ShortFormPlatform.fromPackageName(usage.packageName) ?: return@forEach
        val prev = totals[platform] ?: 0L
        totals[platform] = prev + usage.totalTimeInForeground
      }
      totals
    } catch (_: Exception) {
      emptyMap()
    }
  }

  /**
   * Returns the most recently resumed non-system foreground package within [lookbackMs], if available.
   * Used as a lightweight cross-check to detect leaving a monitored app.
   */
  fun queryRecentForegroundPackage(
    context: Context,
    lookbackMs: Long = 20_000L,
    nowMs: Long = System.currentTimeMillis(),
  ): String? {
    if (!PermissionChecker.isUsageAccessGranted(context)) return null
    val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return null
    return try {
      val events = usm.queryEvents(nowMs - lookbackMs, nowMs) ?: return null
      val event = UsageEvents.Event()
      var latestPkg: String? = null
      var latestTime = 0L
      @Suppress("DEPRECATION")
      val resumeType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        UsageEvents.Event.ACTIVITY_RESUMED
      } else {
        UsageEvents.Event.MOVE_TO_FOREGROUND
      }
      while (events.hasNextEvent()) {
        events.getNextEvent(event)
        if (event.eventType == resumeType && event.timeStamp >= latestTime) {
          latestTime = event.timeStamp
          latestPkg = event.packageName
        }
      }
      latestPkg
    } catch (_: Exception) {
      null
    }
  }
}
