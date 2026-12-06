package com.example.tracking

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.coach.AccountabilityCoachEngine
import com.example.coach.AlertTrigger
import com.example.data.local.UserPreferences
import com.example.util.DateUtils

object AccountabilityNotifier {

  const val CHANNEL_TRACKING = "unscroll_tracking"
  const val CHANNEL_ALERTS = "unscroll_alerts"
  const val CHANNEL_REPORTS = "unscroll_reports"
  const val TRACKING_NOTIFICATION_ID = 1001
  private const val ALERT_NOTIFICATION_BASE_ID = 2000
  private const val REPORT_NOTIFICATION_ID = 3001

  private var lastAlertSentMs: Long = 0L
  private var firedDateKey: String = ""
  private val firedDailyKeys = HashSet<String>()

  fun ensureChannels(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

    val tracking = NotificationChannel(
      CHANNEL_TRACKING,
      context.getString(R.string.notification_channel_tracking),
      NotificationManager.IMPORTANCE_LOW,
    ).apply {
      description = "Keeps short-form video monitoring reliable in the background."
      setShowBadge(false)
    }

    val alerts = NotificationChannel(
      CHANNEL_ALERTS,
      context.getString(R.string.notification_channel_alerts),
      NotificationManager.IMPORTANCE_HIGH,
    ).apply {
      description = "Real-time accountability reminders when thresholds or schedules are hit."
    }

    val reports = NotificationChannel(
      CHANNEL_REPORTS,
      context.getString(R.string.notification_channel_reports),
      NotificationManager.IMPORTANCE_DEFAULT,
    ).apply {
      description = "Daily and weekly accountability summary reports."
    }

    nm.createNotificationChannels(listOf(tracking, alerts, reports))
  }

  fun buildTrackingForegroundNotification(context: Context, statusText: String): android.app.Notification {
    ensureChannels(context)
    val intent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val pending = PendingIntent.getActivity(
      context,
      0,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    return NotificationCompat.Builder(context, CHANNEL_TRACKING)
      .setSmallIcon(R.drawable.ic_launcher_foreground)
      .setContentTitle("Unscroll.")
      .setContentText(statusText)
      .setOngoing(true)
      .setOnlyAlertOnce(true)
      .setContentIntent(pending)
      .build()
  }

  fun maybeSendAccountabilityAlert(
    context: Context,
    prefs: UserPreferences,
    trigger: AlertTrigger,
    dedupKey: String,
    nowMs: Long = System.currentTimeMillis(),
  ): Boolean {
    if (!prefs.notificationsEnabled) return false
    if (!PermissionChecker.isNotificationsGranted(context)) return false
    if (nowMs < prefs.snoozedUntilMs) return false

    if (prefs.quietHoursEnabled) {
      val minuteNow = DateUtils.currentMinuteOfDay(nowMs)
      if (DateUtils.isMinuteInWindow(minuteNow, prefs.quietStartMinute, prefs.quietEndMinute)) {
        return false
      }
    }

    val todayKey = DateUtils.dateKeyForMillis(nowMs)
    if (firedDateKey != todayKey) {
      firedDateKey = todayKey
      firedDailyKeys.clear()
    }
    if (firedDailyKeys.contains(dedupKey)) return false

    val cooldownMs = prefs.notificationCooldownMinutes * 60_000L
    if (nowMs - lastAlertSentMs < cooldownMs) return false

    ensureChannels(context)
    val (title, body) = AccountabilityCoachEngine.generateNotificationMessage(prefs.coachPersonality, trigger)
    val intent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val pending = PendingIntent.getActivity(
      context,
      dedupKey.hashCode(),
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val notification = NotificationCompat.Builder(context, CHANNEL_ALERTS)
      .setSmallIcon(R.drawable.ic_launcher_foreground)
      .setContentTitle(title)
      .setContentText(body)
      .setStyle(NotificationCompat.BigTextStyle().bigText(body))
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setAutoCancel(true)
      .setContentIntent(pending)
      .build()

    return try {
      NotificationManagerCompat.from(context).notify(
        ALERT_NOTIFICATION_BASE_ID + (dedupKey.hashCode() and 0xFF),
        notification,
      )
      lastAlertSentMs = nowMs
      firedDailyKeys.add(dedupKey)
      true
    } catch (_: SecurityException) {
      false
    }
  }

  fun sendReportNotification(context: Context, title: String, body: String) {
    if (!PermissionChecker.isNotificationsGranted(context)) return
    ensureChannels(context)
    val intent = Intent(context, MainActivity::class.java).apply {
      putExtra("open_reports", true)
      flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val pending = PendingIntent.getActivity(
      context,
      REPORT_NOTIFICATION_ID,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    val notification = NotificationCompat.Builder(context, CHANNEL_REPORTS)
      .setSmallIcon(R.drawable.ic_launcher_foreground)
      .setContentTitle(title)
      .setContentText(body)
      .setStyle(NotificationCompat.BigTextStyle().bigText(body))
      .setAutoCancel(true)
      .setContentIntent(pending)
      .build()
    runCatching {
      NotificationManagerCompat.from(context).notify(REPORT_NOTIFICATION_ID, notification)
    }
  }

  fun sendFrictionNotification(context: Context, title: String, body: String, notificationId: Int = 2901) {
    if (!PermissionChecker.isNotificationsGranted(context)) return
    ensureChannels(context)
    val intent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val pending = PendingIntent.getActivity(
      context,
      notificationId,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    val notification = NotificationCompat.Builder(context, CHANNEL_ALERTS)
      .setSmallIcon(R.drawable.ic_launcher_foreground)
      .setContentTitle(title)
      .setContentText(body)
      .setStyle(NotificationCompat.BigTextStyle().bigText(body))
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setAutoCancel(true)
      .setContentIntent(pending)
      .build()
    runCatching {
      NotificationManagerCompat.from(context).notify(notificationId, notification)
    }
  }

  fun resetCooldownsForTest() {
    lastAlertSentMs = 0L
    firedDailyKeys.clear()
  }
}
