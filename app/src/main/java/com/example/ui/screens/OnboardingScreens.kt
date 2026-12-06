package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DataUsage
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.data.local.UserPreferences
import com.example.model.CoachPersonality
import com.example.model.PermissionKind
import com.example.model.PermissionStatusItem
import com.example.model.ShortFormPlatform
import com.example.ui.components.BentoCard
import com.example.ui.components.PlatformBadge
import com.example.ui.components.UnscrollInteractiveButton
import com.example.ui.components.UnscrollProgressBar
import com.example.ui.components.UnscrollWordmark
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.UnscrollThemeTokens
import com.example.util.DateUtils

@Composable
fun PermissionOnboardingScreen(
  permissions: List<PermissionStatusItem>,
  onRefreshPermissions: () -> Unit,
  onOpenPermissionSettings: (PermissionKind) -> Unit,
  onContinue: () -> Unit,
  onExitApp: () -> Unit,
) {
  val c = UnscrollThemeTokens.colors
  val skippedOptional = remember { mutableStateMapOf<PermissionKind, Boolean>() }

  LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
    onRefreshPermissions()
  }

  val notifPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) {
    onRefreshPermissions()
  }

  val grantedCount = permissions.count { it.isGranted }
  val totalCount = permissions.size
  val mandatoryReady = permissions.filter { it.kind.isMandatory }.all { it.isGranted }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(c.background)
      .windowInsetsPadding(WindowInsets.safeDrawing),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    LazyColumn(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth()
        .widthIn(max = 600.dp),
      contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          UnscrollWordmark(
            fontSize = 22.sp,
            textColor = c.textPrimary,
            showMatrixMark = true,
            matrixDotSize = 3.dp,
          )
          TextButton(
            onClick = onExitApp,
            modifier = Modifier.testTag("onboarding_exit_button"),
          ) {
            Text(
              text = "Exit",
              fontFamily = InterFontFamily,
              fontSize = 13.sp,
              color = c.textSecondary,
            )
          }
        }
      }

      item {
        Text(
          text = "Let's get you ready.",
          fontFamily = SpaceGroteskFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 30.sp,
          color = c.textPrimary,
        )
        Spacer(Modifier.height(6.dp))
        Text(
          text = "Unscroll detects Instagram Reels, YouTube Shorts, and TikTok feeds locally on your device. Grant the required system permissions below to enable accurate tracking.",
          fontFamily = InterFontFamily,
          fontSize = 14.sp,
          lineHeight = 20.sp,
          color = c.textSecondary,
        )
      }

      item {
        BentoCard {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "$grantedCount of $totalCount permissions enabled",
              fontFamily = SpaceGroteskFontFamily,
              fontWeight = FontWeight.SemiBold,
              fontSize = 15.sp,
              color = c.textPrimary,
            )
            Text(
              text = if (mandatoryReady) "Ready" else "Required",
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 12.sp,
              color = if (mandatoryReady) c.success else c.warning,
            )
          }
          Spacer(Modifier.height(10.dp))
          UnscrollProgressBar(
            progressFraction = if (totalCount > 0) grantedCount.toFloat() / totalCount else 0f,
            fillColor = if (mandatoryReady) c.success else c.textPrimary,
            height = 8.dp,
          )
        }
      }

      items(permissions, key = { it.kind.id }) { item ->
        val isSkipped = skippedOptional[item.kind] == true && !item.isGranted
        PermissionSetupCard(
          item = item,
          isSkipped = isSkipped,
          onEnable = {
            if (item.kind == PermissionKind.NOTIFICATIONS && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
              notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
              onOpenPermissionSettings(item.kind)
            }
          },
          onSkipOptional = {
            skippedOptional[item.kind] = true
          },
        )
      }

      item {
        BentoCard(backgroundColor = c.secondaryBackground) {
          Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Icon(
              imageVector = Icons.Outlined.Lock,
              contentDescription = "Privacy assurance",
              tint = c.success,
              modifier = Modifier.size(20.dp),
            )
            Column {
              Text(
                text = "On-Device Privacy Guarantee",
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = c.textPrimary,
              )
              Spacer(Modifier.height(4.dp))
              Text(
                text = "No accounts, no cloud sync, no internet access. Unscroll never reads messages, records video, or stores screen content.",
                fontFamily = InterFontFamily,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = c.textSecondary,
              )
            }
          }
        }
      }
    }

    Box(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 600.dp)
        .background(c.background)
        .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
      Button(
        onClick = onContinue,
        enabled = mandatoryReady,
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp)
          .testTag("onboarding_continue_button"),
        shape = RoundedCornerShape(16.dp),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = c.navSelectedContainer,
          contentColor = c.navSelectedContent,
          disabledContainerColor = c.elevatedSurface,
          disabledContentColor = c.textMuted,
        ),
      ) {
        Text(
          text = if (mandatoryReady) "Continue" else "Enable Mandatory Permissions to Continue",
          fontFamily = SpaceGroteskFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 15.sp,
        )
      }
    }
  }
}

@Composable
fun PermissionSetupCard(
  item: PermissionStatusItem,
  isSkipped: Boolean = false,
  onEnable: () -> Unit,
  onSkipOptional: (() -> Unit)? = null,
) {
  val c = UnscrollThemeTokens.colors
  val icon = when (item.kind) {
    PermissionKind.USAGE_ACCESS -> Icons.Outlined.DataUsage
    PermissionKind.ACCESSIBILITY_SERVICE -> Icons.Outlined.AccessibilityNew
    PermissionKind.NOTIFICATIONS -> Icons.Outlined.Notifications
    PermissionKind.BATTERY_OPTIMIZATION -> Icons.Outlined.BatteryChargingFull
    PermissionKind.OVERLAY_POPUP -> Icons.Outlined.Layers
  }

  BentoCard(
    backgroundColor = if (item.isGranted) c.elevatedSurface else c.cardBackground,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.Top,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier = Modifier
          .size(40.dp)
          .background(if (item.isGranted) c.successSurface else c.elevatedSurface, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = item.kind.title,
          tint = if (item.isGranted) c.success else c.textPrimary,
          modifier = Modifier.size(20.dp),
        )
      }

      Column(modifier = Modifier.weight(1f)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = item.kind.title,
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            color = c.textPrimary,
          )
          if (item.isGranted) {
            Icon(
              imageVector = Icons.Outlined.CheckCircle,
              contentDescription = "${item.kind.title} granted",
              tint = c.success,
              modifier = Modifier.size(22.dp),
            )
          } else {
            Box(
              modifier = Modifier
                .background(
                  color = if (item.kind.isMandatory) c.warningSurface else c.elevatedSurface,
                  shape = RoundedCornerShape(8.dp),
                )
                .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
              Text(
                text = if (item.kind.isMandatory) "Mandatory" else "Optional",
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp,
                color = if (item.kind.isMandatory) c.warning else c.textSecondary,
              )
            }
          }
        }

        Spacer(Modifier.height(6.dp))
        Text(
          text = item.kind.explanation,
          fontFamily = InterFontFamily,
          fontSize = 13.sp,
          lineHeight = 18.sp,
          color = c.textSecondary,
        )

        if (!item.isGranted && item.deviceNote != null) {
          Spacer(Modifier.height(6.dp))
          Text(
            text = item.deviceNote,
            fontFamily = InterFontFamily,
            fontSize = 11.sp,
            lineHeight = 15.sp,
            color = c.achievement,
          )
        }

        AnimatedVisibility(visible = isSkipped && !item.isGranted && item.kind.skippedImpact != null) {
          Text(
            text = "Skipped: ${item.kind.skippedImpact}",
            fontFamily = InterFontFamily,
            fontSize = 12.sp,
            color = c.textMuted,
            modifier = Modifier.padding(top = 6.dp),
          )
        }

        if (!item.isGranted) {
          Spacer(Modifier.height(12.dp))
          Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            UnscrollInteractiveButton(
              onClick = onEnable,
              containerColor = c.navSelectedContainer,
              contentColor = c.navSelectedContent,
              shapeCornerRadius = 12.dp,
              contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
              modifier = Modifier.testTag("enable_${item.kind.id}"),
            ) {
              Text(
                text = "Enable",
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                maxLines = 1,
                softWrap = false,
              )
            }

            if (!item.kind.isMandatory && !isSkipped && onSkipOptional != null) {
              UnscrollInteractiveButton(
                onClick = onSkipOptional,
                containerColor = c.interactiveSurface,
                contentColor = c.textSecondary,
                shapeCornerRadius = 12.dp,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                modifier = Modifier.testTag("skip_${item.kind.id}"),
              ) {
                Text(
                  text = "Skip",
                  fontFamily = InterFontFamily,
                  fontSize = 13.sp,
                  maxLines = 1,
                  softWrap = false,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun InitialPersonalizationScreen(
  initialPrefs: UserPreferences,
  onSaveAndStart: (
    dailyVideoLimit: Int,
    dailyTimeLimitMinutes: Int,
    maxSessionMinutes: Int,
    monitorIg: Boolean,
    monitorYt: Boolean,
    monitorTt: Boolean,
    studyEnabled: Boolean,
    studyStartMin: Int,
    studyEndMin: Int,
    goalNote: String,
    coach: CoachPersonality,
    notificationsEnabled: Boolean,
    popupsEnabled: Boolean,
  ) -> Unit,
) {
  val c = UnscrollThemeTokens.colors
  var dailyVideoLimit by remember { mutableIntStateOf(initialPrefs.dailyVideoLimit) }
  var dailyTimeLimit by remember { mutableIntStateOf(initialPrefs.dailyTimeLimitMinutes) }
  var maxSession by remember { mutableIntStateOf(initialPrefs.maxContinuousSessionMinutes) }
  var monitorIg by remember { mutableStateOf(initialPrefs.monitorInstagram) }
  var monitorYt by remember { mutableStateOf(initialPrefs.monitorYouTube) }
  var monitorTt by remember { mutableStateOf(initialPrefs.monitorTikTok) }
  var studyEnabled by remember { mutableStateOf(initialPrefs.studyHoursEnabled) }
  var studyStartMin by remember { mutableIntStateOf(initialPrefs.studyStartMinute) }
  var studyEndMin by remember { mutableIntStateOf(initialPrefs.studyEndMinute) }
  var goalNote by remember { mutableStateOf(initialPrefs.personalGoalNote) }
  var coach by remember { mutableStateOf(initialPrefs.coachPersonality) }
  var notificationsEnabled by remember { mutableStateOf(initialPrefs.notificationsEnabled) }
  var popupsEnabled by remember { mutableStateOf(initialPrefs.interventionPopupsEnabled) }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(c.background)
      .windowInsetsPadding(WindowInsets.safeDrawing),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 600.dp),
      contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        Text(
          text = "Personalize Limits",
          fontFamily = SpaceGroteskFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 30.sp,
          color = c.textPrimary,
        )
        Spacer(Modifier.height(4.dp))
        Text(
          text = "Set realistic boundaries. You can fine-tune everything anytime in Goals or Settings.",
          fontFamily = InterFontFamily,
          fontSize = 14.sp,
          color = c.textSecondary,
        )
      }

      item {
        BentoCard {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "Daily Video Limit",
              fontFamily = SpaceGroteskFontFamily,
              fontWeight = FontWeight.SemiBold,
              fontSize = 15.sp,
              color = c.textPrimary,
            )
            Text(
              text = "$dailyVideoLimit videos",
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 14.sp,
              color = c.textPrimary,
            )
          }
          Slider(
            value = dailyVideoLimit.toFloat(),
            onValueChange = { dailyVideoLimit = it.toInt() },
            valueRange = 10f..200f,
            colors = SliderDefaults.colors(
              thumbColor = c.textPrimary,
              activeTrackColor = c.textPrimary,
              inactiveTrackColor = c.interactiveSurface,
            ),
          )
          Spacer(Modifier.height(8.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "Daily Time Budget",
              fontFamily = SpaceGroteskFontFamily,
              fontWeight = FontWeight.SemiBold,
              fontSize = 15.sp,
              color = c.textPrimary,
            )
            Text(
              text = "$dailyTimeLimit min",
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 14.sp,
              color = c.textPrimary,
            )
          }
          Slider(
            value = dailyTimeLimit.toFloat(),
            onValueChange = { dailyTimeLimit = it.toInt() },
            valueRange = 10f..180f,
            colors = SliderDefaults.colors(
              thumbColor = c.textPrimary,
              activeTrackColor = c.textPrimary,
              inactiveTrackColor = c.interactiveSurface,
            ),
          )
          Spacer(Modifier.height(8.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "Max Continuous Session",
              fontFamily = SpaceGroteskFontFamily,
              fontWeight = FontWeight.SemiBold,
              fontSize = 15.sp,
              color = c.textPrimary,
            )
            Text(
              text = "$maxSession min",
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 14.sp,
              color = c.textPrimary,
            )
          }
          Slider(
            value = maxSession.toFloat(),
            onValueChange = { maxSession = it.toInt() },
            valueRange = 5f..60f,
            colors = SliderDefaults.colors(
              thumbColor = c.textPrimary,
              activeTrackColor = c.textPrimary,
              inactiveTrackColor = c.interactiveSurface,
            ),
          )
        }
      }

      item {
        BentoCard {
          Text(
            text = "Platforms to Monitor",
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            color = c.textPrimary,
          )
          Spacer(Modifier.height(10.dp))
          PlatformToggleRow(ShortFormPlatform.INSTAGRAM_REELS, monitorIg) { monitorIg = it }
          PlatformToggleRow(ShortFormPlatform.YOUTUBE_SHORTS, monitorYt) { monitorYt = it }
          PlatformToggleRow(ShortFormPlatform.TIKTOK, monitorTt) { monitorTt = it }
        }
      }

      item {
        BentoCard {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Study / Focus Hours",
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                color = c.textPrimary,
              )
              Text(
                text = "${DateUtils.formatMinuteOfDay(studyStartMin)} – ${DateUtils.formatMinuteOfDay(studyEndMin)}",
                fontFamily = InterFontFamily,
                fontSize = 13.sp,
                color = c.textSecondary,
              )
            }
            Switch(
              checked = studyEnabled,
              onCheckedChange = { studyEnabled = it },
              colors = SwitchDefaults.colors(checkedTrackColor = c.success),
            )
          }
          Spacer(Modifier.height(12.dp))
          OutlinedTextField(
            value = goalNote,
            onValueChange = { goalNote = it },
            label = { Text("Personal Productivity Goal") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = c.textPrimary,
              unfocusedBorderColor = c.divider,
              focusedTextColor = c.textPrimary,
              unfocusedTextColor = c.textPrimary,
            ),
          )
        }
      }

      item {
        BentoCard {
          Text(
            text = "Accountability Coach",
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            color = c.textPrimary,
          )
          Spacer(Modifier.height(10.dp))
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CoachPersonality.entries.forEach { p ->
              val selected = coach == p
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .background(if (selected) c.interactiveSurface else c.secondaryBackground)
                  .clickable { coach = p }
                  .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = p.displayName,
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = c.textPrimary,
                  )
                  Text(
                    text = p.description,
                    fontFamily = InterFontFamily,
                    fontSize = 12.sp,
                    color = c.textSecondary,
                  )
                }
                Box(
                  modifier = Modifier
                    .size(16.dp)
                    .background(
                      color = if (selected) c.textPrimary else c.elevatedSurface,
                      shape = CircleShape,
                    ),
                  contentAlignment = Alignment.Center,
                ) {
                  if (selected) {
                    Box(
                      modifier = Modifier
                        .size(6.dp)
                        .background(c.background, CircleShape),
                    )
                  }
                }
              }
            }
          }
          Spacer(Modifier.height(12.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Threshold Notifications",
              fontFamily = InterFontFamily,
              fontSize = 14.sp,
              color = c.textPrimary,
            )
            Switch(checked = notificationsEnabled, onCheckedChange = { notificationsEnabled = it })
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Intervention Overlay Popups",
              fontFamily = InterFontFamily,
              fontSize = 14.sp,
              color = c.textPrimary,
            )
            Switch(checked = popupsEnabled, onCheckedChange = { popupsEnabled = it })
          }
        }
      }

      item {
        Button(
          onClick = {
            onSaveAndStart(
              dailyVideoLimit,
              dailyTimeLimit,
              maxSession,
              monitorIg,
              monitorYt,
              monitorTt,
              studyEnabled,
              studyStartMin,
              studyEndMin,
              goalNote,
              coach,
              notificationsEnabled,
              popupsEnabled,
            )
          },
          modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("personalization_finish_button"),
          shape = RoundedCornerShape(16.dp),
          elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = c.navSelectedContainer,
            contentColor = c.navSelectedContent,
          ),
        ) {
          Text(
            text = "Start Using Unscroll.",
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
          )
        }
        Spacer(Modifier.height(16.dp))
      }
    }
  }
}

@Composable
private fun PlatformToggleRow(
  platform: ShortFormPlatform,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  val c = UnscrollThemeTokens.colors
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 4.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      PlatformBadge(platform = platform, size = 28.dp)
      Text(
        text = platform.displayName,
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        color = c.textPrimary,
      )
    }
    Switch(checked = checked, onCheckedChange = onCheckedChange)
  }
}
