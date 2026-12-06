package com.example

import android.app.Application
import com.example.data.local.PreferencesDataStore
import com.example.data.local.UnscrollDatabase
import com.example.data.local.UnscrollRepository
import com.example.tracking.AccountabilityNotifier
import com.example.tracking.PermissionChecker
import com.example.tracking.TrackingCoordinator
import com.example.tracking.TrackingForegroundService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class UnscrollApplication : Application() {

  private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  val database: UnscrollDatabase by lazy { UnscrollDatabase.getInstance(this) }
  val preferencesDataStore: PreferencesDataStore by lazy { PreferencesDataStore(this) }
  val repository: UnscrollRepository by lazy {
    UnscrollRepository(this, database.unscrollDao(), preferencesDataStore)
  }
  val trackingCoordinator: TrackingCoordinator by lazy {
    TrackingCoordinator(this, repository)
  }

  override fun onCreate() {
    super.onCreate()
    AccountabilityNotifier.ensureChannels(this)
    appScope.launch {
      repository.ensureBuiltInGoalsSeeded()
      val prefs = repository.userPreferences.first()
      if (prefs.onboardingCompleted && PermissionChecker.areMandatoryPermissionsGranted(this@UnscrollApplication)) {
        TrackingForegroundService.ensureStarted(this@UnscrollApplication)
      }
    }
  }
}
