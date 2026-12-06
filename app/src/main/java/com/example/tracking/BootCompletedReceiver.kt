package com.example.tracking

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.UnscrollApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootCompletedReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent?) {
    val action = intent?.action ?: return
    if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) return

    val pendingResult = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val app = context.applicationContext as? UnscrollApplication ?: return@launch
        val prefs = app.repository.userPreferences.first()
        app.repository.logDiagnostic("INFO", "BootReceiver", "Recovered after $action.")
        if (prefs.onboardingCompleted && PermissionChecker.areMandatoryPermissionsGranted(context)) {
          TrackingForegroundService.ensureStarted(context)
        }
      } finally {
        pendingResult.finish()
      }
    }
  }
}
