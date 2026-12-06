package com.example.tracking

import android.Manifest
import android.app.AppOpsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.os.Process
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.model.PermissionKind
import com.example.model.PermissionStatusItem
import com.example.model.ShortFormPlatform

object PermissionChecker {

  fun evaluateAllPermissions(context: Context): List<PermissionStatusItem> {
    val oemNote = buildDeviceRestrictionNote()
    return listOf(
      PermissionStatusItem(
        kind = PermissionKind.USAGE_ACCESS,
        isGranted = isUsageAccessGranted(context),
        isSupported = true,
      ),
      PermissionStatusItem(
        kind = PermissionKind.ACCESSIBILITY_SERVICE,
        isGranted = isAccessibilityEnabled(context),
        isSupported = true,
        deviceNote = oemNote,
      ),
      PermissionStatusItem(
        kind = PermissionKind.NOTIFICATIONS,
        isGranted = isNotificationsGranted(context),
        isSupported = true,
      ),
      PermissionStatusItem(
        kind = PermissionKind.BATTERY_OPTIMIZATION,
        isGranted = isBatteryOptimizationIgnored(context),
        isSupported = true,
      ),
      PermissionStatusItem(
        kind = PermissionKind.OVERLAY_POPUP,
        isGranted = isOverlayGranted(context),
        isSupported = true,
      ),
    )
  }

  fun areMandatoryPermissionsGranted(context: Context): Boolean {
    return isUsageAccessGranted(context) && isAccessibilityEnabled(context)
  }

  fun isUsageAccessGranted(context: Context): Boolean {
    return try {
      val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
      val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
      } else {
        @Suppress("DEPRECATION")
        appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
      }
      if (mode == AppOpsManager.MODE_DEFAULT) {
        context.checkCallingOrSelfPermission(Manifest.permission.PACKAGE_USAGE_STATS) == PackageManager.PERMISSION_GRANTED
      } else {
        mode == AppOpsManager.MODE_ALLOWED
      }
    } catch (_: Exception) {
      false
    }
  }

  fun isAccessibilityEnabled(context: Context): Boolean {
    if (ShortFormAccessibilityService.isConnected) return true
    return try {
      val expectedComponent = ComponentName(context, ShortFormAccessibilityService::class.java)
      val enabledServices = Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
      ) ?: return false
      enabledServices.split(':').any { entry ->
        val comp = ComponentName.unflattenFromString(entry)
        comp == expectedComponent || entry.equals(expectedComponent.flattenToShortString(), ignoreCase = true)
      }
    } catch (_: Exception) {
      false
    }
  }

  fun isNotificationsGranted(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
    } else {
      NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
  }

  fun isBatteryOptimizationIgnored(context: Context): Boolean {
    return try {
      val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return false
      pm.isIgnoringBatteryOptimizations(context.packageName)
    } catch (_: Exception) {
      false
    }
  }

  fun isOverlayGranted(context: Context): Boolean {
    return Settings.canDrawOverlays(context)
  }

  fun isPlatformInstalled(context: Context, platform: ShortFormPlatform): Boolean {
    val pm = context.packageManager
    return platform.packageNames.any { pkg ->
      try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
        } else {
          @Suppress("DEPRECATION")
          pm.getPackageInfo(pkg, 0)
        }
        true
      } catch (_: Exception) {
        false
      }
    }
  }

  fun createSettingsIntent(context: Context, kind: PermissionKind): Intent {
    return when (kind) {
      PermissionKind.USAGE_ACCESS -> Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
        data = Uri.parse("package:${context.packageName}")
      }
      PermissionKind.ACCESSIBILITY_SERVICE -> Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
      PermissionKind.NOTIFICATIONS -> Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
      }
      PermissionKind.BATTERY_OPTIMIZATION -> Intent(
        Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
        Uri.parse("package:${context.packageName}"),
      )
      PermissionKind.OVERLAY_POPUP -> Intent(
        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
        Uri.parse("package:${context.packageName}"),
      )
    }
  }

  fun launchSettingsSafely(context: Context, kind: PermissionKind) {
    val primary = createSettingsIntent(context, kind).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
      context.startActivity(primary)
    } catch (_: Exception) {
      val fallback = when (kind) {
        PermissionKind.BATTERY_OPTIMIZATION -> Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        else -> Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
      }.apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      runCatching { context.startActivity(fallback) }
    }
  }

  private fun buildDeviceRestrictionNote(): String? {
    val manufacturer = Build.MANUFACTURER.lowercase()
    return when {
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        (manufacturer.contains("xiaomi") || manufacturer.contains("redmi") || manufacturer.contains("poco")) ->
        "On HyperOS/MIUI, if Accessibility is restricted, open App Info > Allow restricted settings first."
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
        "On Android 13+, if Accessibility toggle is greyed out for sideloaded builds, tap the 3-dot menu in App Info > Allow restricted settings."
      else -> null
    }
  }
}
