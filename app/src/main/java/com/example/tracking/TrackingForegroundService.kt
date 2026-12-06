package com.example.tracking

import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.UnscrollApplication
import com.example.model.TrackingStatus
import com.example.util.DateUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class TrackingForegroundService : Service() {

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private var tickerJob: Job? = null
  private var isScreenInteractive = true
  private var receiverRegistered = false

  private val screenReceiver = object : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
      val coordinator = (application as? UnscrollApplication)?.trackingCoordinator ?: return
      when (intent?.action) {
        Intent.ACTION_SCREEN_OFF -> {
          isScreenInteractive = false
          coordinator.onScreenInteractiveChanged(false)
        }
        Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> {
          isScreenInteractive = true
          coordinator.onScreenInteractiveChanged(true)
        }
      }
    }
  }

  override fun onCreate() {
    super.onCreate()
    isInstanceRunning = true

    if (!receiverRegistered) {
      val filter = IntentFilter().apply {
        addAction(Intent.ACTION_SCREEN_OFF)
        addAction(Intent.ACTION_SCREEN_ON)
        addAction(Intent.ACTION_USER_PRESENT)
      }
      ContextCompat.registerReceiver(this, screenReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
      receiverRegistered = true
    }

    promoteToForeground("Monitoring Reels, Shorts & TikTok locally")
    (application as? UnscrollApplication)?.trackingCoordinator?.onForegroundServiceStateChanged(true)
    startTickerLoop()
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    when (intent?.action) {
      ACTION_STOP -> {
        stopSelf()
        return START_NOT_STICKY
      }
      ACTION_RESTART -> {
        promoteToForeground("Tracking restarted · Monitoring locally")
        tickerJob?.cancel()
        tickerJob = null
        (application as? UnscrollApplication)?.trackingCoordinator?.onForegroundServiceStateChanged(true)
        startTickerLoop()
        return START_STICKY
      }
      else -> {
        isInstanceRunning = true
        (application as? UnscrollApplication)?.trackingCoordinator?.onForegroundServiceStateChanged(true)
        if (tickerJob?.isActive != true) {
          startTickerLoop()
        }
        return START_STICKY
      }
    }
  }

  private fun promoteToForeground(statusText: String) {
    val notification = AccountabilityNotifier.buildTrackingForegroundNotification(
      context = this,
      statusText = statusText,
    )
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
      ServiceCompat.startForeground(
        this,
        AccountabilityNotifier.TRACKING_NOTIFICATION_ID,
        notification,
        ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
      )
    } else {
      startForeground(AccountabilityNotifier.TRACKING_NOTIFICATION_ID, notification)
    }
  }

  private fun startTickerLoop() {
    if (tickerJob?.isActive == true) return
    tickerJob = serviceScope.launch {
      val coordinator = (application as? UnscrollApplication)?.trackingCoordinator ?: return@launch
      var lastNotificationText: String? = null
      while (isActive) {
        if (isScreenInteractive) {
          coordinator.onServiceTick()
          val rt = coordinator.runtimeState.value
          val msg = if (rt.isInShortFormFeed && rt.activePlatform != null) {
            "${rt.activePlatform.shortName} · ${rt.currentSessionVideos} videos · ${DateUtils.formatDurationSeconds(rt.currentSessionDurationSec)}"
          } else {
            when (rt.status) {
              TrackingStatus.ACTIVE -> "Tracking active · On-device only"
              TrackingStatus.PAUSED -> "Tracking paused by user"
              TrackingStatus.PERMISSION_REQUIRED -> "Action needed · Grant permissions in Unscroll"
              TrackingStatus.INTERRUPTED -> "Tracking interrupted · Check Accessibility"
              TrackingStatus.PLATFORM_UNAVAILABLE -> "No monitored platforms enabled"
            }
          }
          if (msg != lastNotificationText) {
            lastNotificationText = msg
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? android.app.NotificationManager
            nm?.notify(
              AccountabilityNotifier.TRACKING_NOTIFICATION_ID,
              AccountabilityNotifier.buildTrackingForegroundNotification(this@TrackingForegroundService, msg),
            )
          }
        }
        delay(1000L)
      }
    }
  }

  override fun onDestroy() {
    super.onDestroy()
    isInstanceRunning = false
    if (receiverRegistered) {
      runCatching { unregisterReceiver(screenReceiver) }
      receiverRegistered = false
    }
    (application as? UnscrollApplication)?.trackingCoordinator?.onForegroundServiceStateChanged(false)
    serviceScope.cancel()
  }

  override fun onBind(intent: Intent?): IBinder? = null

  companion object {
    const val ACTION_STOP = "com.example.tracking.STOP_SERVICE"
    const val ACTION_RESTART = "com.example.tracking.RESTART_SERVICE"

    @Volatile
    var isInstanceRunning: Boolean = false
      private set

    fun ensureStarted(context: Context) {
      if (isInstanceRunning) return
      val intent = Intent(context, TrackingForegroundService::class.java)
      runCatching {
        ContextCompat.startForegroundService(context, intent)
      }
    }

    fun restart(context: Context) {
      val intent = Intent(context, TrackingForegroundService::class.java).apply {
        action = ACTION_RESTART
      }
      runCatching {
        ContextCompat.startForegroundService(context, intent)
      }
    }

    fun stop(context: Context) {
      if (!isInstanceRunning) return
      val intent = Intent(context, TrackingForegroundService::class.java).apply {
        action = ACTION_STOP
      }
      runCatching { context.startService(intent) }
    }
  }
}
