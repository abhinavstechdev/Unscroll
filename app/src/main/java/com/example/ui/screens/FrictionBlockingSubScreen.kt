package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.UserPreferences
import com.example.model.AntiBypassMode
import com.example.model.OpeningDelayMode
import com.example.tracking.PermissionChecker
import com.example.tracking.PinSetupDialog
import com.example.ui.components.BentoCard
import com.example.ui.components.UnscrollInteractiveButton
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.UnscrollThemeTokens

@Composable
fun FrictionBlockingSubScreen(
  prefs: UserPreferences,
  isSettingsUnlocked: Boolean,
  onUpdatePrefs: ((UserPreferences) -> UserPreferences) -> Unit,
  onSavePin: (String) -> Unit,
  onLockNow: () -> Unit,
  onPreviewHardBlock: () -> Unit,
  onPreviewMindfulDelay: () -> Unit,
  onOpenOverlaySettings: () -> Unit,
  onBack: () -> Unit,
) {
  val c = UnscrollThemeTokens.colors
  val context = LocalContext.current
  val overlayGranted = PermissionChecker.isOverlayGranted(context)
  var showPinSetup by remember { mutableStateOf(false) }

  SubScreenScaffold(title = "Friction & Blocking", onBack = onBack) {
    if (!overlayGranted) {
      item {
        BentoCard(
          backgroundColor = c.warningSurface,
          onClick = onOpenOverlaySettings,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = c.warning)
            Text(
              text = "Enable 'Display Over Other Apps' to show Mindful Opening Delay & Full Block overlays directly over feeds. Tap to grant.",
              fontFamily = InterFontFamily,
              fontSize = 12.sp,
              color = c.warning,
              modifier = Modifier.weight(1f),
            )
          }
        }
      }
    }

    if (prefs.antiBypassMode != AntiBypassMode.OFF && isSettingsUnlocked) {
      item {
        BentoCard(backgroundColor = c.elevatedSurface) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
              Text(
                text = "Protection Temporarily Unlocked",
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = c.success,
              )
              Text(
                text = "You can adjust limits right now without re-verifying.",
                fontFamily = InterFontFamily,
                fontSize = 12.sp,
                color = c.textSecondary,
              )
            }
            UnscrollInteractiveButton(
              onClick = onLockNow,
              containerColor = c.interactiveSurface,
              contentColor = c.textPrimary,
            ) {
              Text("Lock Now", fontSize = 12.sp, softWrap = false)
            }
          }
        }
      }
    }

    // 1. Hard Feed Blocker
    item {
      BentoCard(modifier = Modifier.testTag("friction_hard_blocker_card")) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(Icons.Outlined.Block, contentDescription = null, tint = c.warning, modifier = Modifier.size(20.dp))
          Text(
            text = "Hard Feed Blocker",
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            color = c.textPrimary,
          )
        }
        Spacer(Modifier.height(4.dp))
        Text(
          text = "Automatically blocks Instagram Reels, YouTube Shorts, and TikTok while keeping regular DMs, search, and long-form videos usable.",
          fontFamily = InterFontFamily,
          fontSize = 12.sp,
          lineHeight = 17.sp,
          color = c.textSecondary,
        )
        Spacer(Modifier.height(10.dp))

        FrictionToggleRow(
          label = "Enable Hard Feed Blocker",
          checked = prefs.hardFeedBlockerEnabled,
          testTag = "toggle_hard_blocker",
          onCheckedChange = { v -> onUpdatePrefs { it.copy(hardFeedBlockerEnabled = v) } },
        )
        if (prefs.hardFeedBlockerEnabled) {
          FrictionToggleRow(
            label = "Block when daily limit hits zero",
            checked = prefs.blockOnDailyLimit,
            testTag = "toggle_block_daily_limit",
            onCheckedChange = { v -> onUpdatePrefs { it.copy(blockOnDailyLimit = v) } },
          )
          FrictionToggleRow(
            label = "Block during No-Scrolling Schedules",
            checked = prefs.blockOnSchedules,
            testTag = "toggle_block_schedules",
            onCheckedChange = { v -> onUpdatePrefs { it.copy(blockOnSchedules = v) } },
          )
        }
        Spacer(Modifier.height(10.dp))
        UnscrollInteractiveButton(
          onClick = onPreviewHardBlock,
          containerColor = c.interactiveSurface,
          contentColor = c.textPrimary,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("preview_hard_block_button"),
        ) {
          Text("Preview Block Screen", fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        }
      }
    }

    // 2. Mindful Opening Delay
    item {
      BentoCard(modifier = Modifier.testTag("friction_opening_delay_card")) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(Icons.Outlined.Timer, contentDescription = null, tint = c.success, modifier = Modifier.size(20.dp))
          Text(
            text = "Mindful Opening Delay",
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            color = c.textPrimary,
          )
        }
        Spacer(Modifier.height(4.dp))
        Text(
          text = "Shows a breathing countdown or \"How long do you intend to watch?\" prompt when entering a short-form feed.",
          fontFamily = InterFontFamily,
          fontSize = 12.sp,
          lineHeight = 17.sp,
          color = c.textSecondary,
        )
        Spacer(Modifier.height(10.dp))

        FrictionToggleRow(
          label = "Enable Opening Delay",
          checked = prefs.mindfulOpeningDelayEnabled,
          testTag = "toggle_opening_delay",
          onCheckedChange = { v -> onUpdatePrefs { it.copy(mindfulOpeningDelayEnabled = v) } },
        )

        if (prefs.mindfulOpeningDelayEnabled) {
          Spacer(Modifier.height(8.dp))
          Text("Prompt Style", fontFamily = InterFontFamily, fontSize = 12.sp, color = c.textSecondary)
          Spacer(Modifier.height(6.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OpeningDelayMode.entries.forEach { mode ->
              val selected = prefs.openingDelayMode == mode
              Box(
                modifier = Modifier
                  .weight(1f)
                  .clip(RoundedCornerShape(10.dp))
                  .background(if (selected) c.navSelectedContainer else c.elevatedSurface)
                  .clickable { onUpdatePrefs { it.copy(openingDelayMode = mode) } }
                  .padding(vertical = 10.dp)
                  .testTag("delay_mode_${mode.id}"),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = mode.label,
                  fontFamily = SpaceGroteskFontFamily,
                  fontWeight = FontWeight.SemiBold,
                  fontSize = 12.sp,
                  color = if (selected) c.navSelectedContent else c.textSecondary,
                )
              }
            }
          }

          if (prefs.openingDelayMode != OpeningDelayMode.INTENTION) {
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text("Breathing Countdown", fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
              Text("${prefs.openingDelaySeconds}s", fontFamily = JetBrainsMonoFontFamily, color = c.textPrimary)
            }
            Slider(
              value = prefs.openingDelaySeconds.toFloat(),
              onValueChange = { v -> onUpdatePrefs { it.copy(openingDelaySeconds = v.toInt()) } },
              valueRange = 5f..15f,
            )
          }
        }

        Spacer(Modifier.height(8.dp))
        UnscrollInteractiveButton(
          onClick = onPreviewMindfulDelay,
          containerColor = c.interactiveSurface,
          contentColor = c.textPrimary,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("preview_opening_delay_button"),
        ) {
          Text("Preview Opening Delay", fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        }
      }
    }

    // 3. Strict Anti-Bypass Lock
    item {
      BentoCard(modifier = Modifier.testTag("friction_anti_bypass_card")) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(Icons.Outlined.Lock, contentDescription = null, tint = c.textPrimary, modifier = Modifier.size(20.dp))
          Text(
            text = "Strict Anti-Bypass Lock",
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            color = c.textPrimary,
          )
        }
        Spacer(Modifier.height(4.dp))
        Text(
          text = "Requires verification before pausing tracking, raising limits, disabling blocking, or snoozing popups mid-scroll.",
          fontFamily = InterFontFamily,
          fontSize = 12.sp,
          lineHeight = 17.sp,
          color = c.textSecondary,
        )
        Spacer(Modifier.height(10.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          AntiBypassMode.entries.forEach { mode ->
            val selected = prefs.antiBypassMode == mode
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(if (selected) c.elevatedSurface else c.secondaryBackground)
                .clickable {
                  if (mode == AntiBypassMode.PIN && prefs.antiBypassPinHash.isBlank()) {
                    showPinSetup = true
                  } else {
                    onUpdatePrefs { it.copy(antiBypassMode = mode) }
                  }
                }
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .testTag("antibypass_mode_${mode.id}"),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                Text(
                  text = mode.label,
                  fontFamily = SpaceGroteskFontFamily,
                  fontWeight = FontWeight.SemiBold,
                  fontSize = 14.sp,
                  color = c.textPrimary,
                )
                Text(
                  text = mode.description,
                  fontFamily = InterFontFamily,
                  fontSize = 11.sp,
                  color = c.textSecondary,
                )
              }
              Box(
                modifier = Modifier
                  .size(16.dp)
                  .background(if (selected) c.textPrimary else c.interactiveSurface, CircleShape),
                contentAlignment = Alignment.Center,
              ) {
                if (selected) Box(Modifier.size(6.dp).background(c.background, CircleShape))
              }
            }
          }
        }

        if (prefs.antiBypassMode == AntiBypassMode.COOLDOWN) {
          Spacer(Modifier.height(12.dp))
          Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Cooldown Timer", fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
            Text("${prefs.antiBypassCooldownSeconds}s", fontFamily = JetBrainsMonoFontFamily, color = c.textPrimary)
          }
          Slider(
            value = prefs.antiBypassCooldownSeconds.toFloat(),
            onValueChange = { v -> onUpdatePrefs { it.copy(antiBypassCooldownSeconds = v.toInt()) } },
            valueRange = 5f..60f,
          )
        }

        if (prefs.antiBypassMode == AntiBypassMode.PIN || prefs.antiBypassPinHash.isNotBlank()) {
          Spacer(Modifier.height(10.dp))
          UnscrollInteractiveButton(
            onClick = { showPinSetup = true },
            containerColor = c.interactiveSurface,
            contentColor = c.textPrimary,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("change_pin_button"),
          ) {
            Text(
              text = if (prefs.antiBypassPinHash.isBlank()) "Set 4-Digit PIN" else "Change 4-Digit PIN",
              fontFamily = SpaceGroteskFontFamily,
              fontWeight = FontWeight.SemiBold,
              fontSize = 13.sp,
            )
          }
        }
      }
    }
  }

  if (showPinSetup) {
    PinSetupDialog(
      onSavePin = { pin ->
        showPinSetup = false
        onSavePin(pin)
      },
      onDismiss = { showPinSetup = false },
    )
  }
}

@Composable
private fun FrictionToggleRow(
  label: String,
  checked: Boolean,
  testTag: String,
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
    Text(
      text = label,
      fontFamily = InterFontFamily,
      fontSize = 14.sp,
      color = c.textPrimary,
      modifier = Modifier.weight(1f).padding(end = 8.dp),
    )
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = Modifier.testTag(testTag),
    )
  }
}
