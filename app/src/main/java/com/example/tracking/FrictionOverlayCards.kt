package com.example.tracking

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AntiBypassMode
import com.example.model.OpeningDelayMode
import com.example.model.ShortFormPlatform
import com.example.ui.components.DialogPrimaryButton
import com.example.ui.components.DialogSecondaryButton
import com.example.ui.components.PlatformBadge
import com.example.ui.components.UnscrollCharcoalDialog
import com.example.ui.components.UnscrollMotion
import com.example.ui.components.UnscrollWordmark
import com.example.ui.theme.DotoFontFamily
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.UnscrollThemeTokens
import com.example.util.FrictionGuard
import kotlinx.coroutines.delay

data class MindfulDelayPayload(
  val platform: ShortFormPlatform,
  val delaySeconds: Int,
  val mode: OpeningDelayMode,
  val todayVideos: Int,
  val dailyVideoLimit: Int,
  val canExitViaAccessibility: Boolean,
)

data class HardBlockPayload(
  val platform: ShortFormPlatform,
  val title: String,
  val detail: String,
  val reasonKey: String,
  val antiBypassMode: AntiBypassMode,
  val antiBypassCooldownSec: Int,
  val antiBypassPinHash: String,
  val canExitViaAccessibility: Boolean,
)

@Composable
fun MindfulOpeningDelayCard(
  payload: MindfulDelayPayload,
  animate: Boolean = true,
  onContinueWithIntention: (selectedMinutes: Int) -> Unit,
  onExitFeed: () -> Unit,
) {
  val needCountdown = payload.mode == OpeningDelayMode.BREATHING || payload.mode == OpeningDelayMode.BOTH
  val needIntention = payload.mode == OpeningDelayMode.INTENTION || payload.mode == OpeningDelayMode.BOTH

  var secondsLeft by remember(payload) {
    mutableIntStateOf(if (needCountdown) payload.delaySeconds.coerceIn(3, 15) else 0)
  }
  var selectedMinutes by remember(payload) { mutableIntStateOf(3) }

  LaunchedEffect(payload, secondsLeft) {
    if (secondsLeft > 0) {
      delay(1_000L)
      secondsLeft--
    }
  }

  val breathTransition = rememberInfiniteTransition(label = "breath")
  val breathScale by if (animate && secondsLeft > 0) {
    breathTransition.animateFloat(
      initialValue = 0.86f,
      targetValue = 1.12f,
      animationSpec = infiniteRepeatable(
        animation = tween(durationMillis = 2200),
        repeatMode = RepeatMode.Reverse,
      ),
      label = "breath_ring",
    )
  } else {
    remember { mutableStateOf(1f) }
  }

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 20.dp)
      .testTag("mindful_opening_delay_card"),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 420.dp),
      shape = RoundedCornerShape(24.dp),
      color = Color(0xFF171717),
      border = null,
      tonalElevation = 0.dp,
      shadowElevation = 10.dp,
    ) {
      Column(
        modifier = Modifier.padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          UnscrollWordmark(
            fontSize = 16.sp,
            textColor = Color(0xFFF5F5F5),
            dotColor = Color(0xFFFF3B45),
            showMatrixMark = true,
            matrixDotSize = 2.5.dp,
          )
          PlatformBadge(platform = payload.platform, size = 28.dp)
        }

        Spacer(Modifier.height(18.dp))

        if (needCountdown) {
          Box(
            modifier = Modifier
              .size(104.dp)
              .graphicsLayer {
                scaleX = breathScale
                scaleY = breathScale
              }
              .background(
                color = if (secondsLeft > 0) Color(0xFF192B22) else Color(0xFF1E1E1E),
                shape = CircleShape,
              ),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = if (secondsLeft > 0) secondsLeft.toString() else "✓",
              fontFamily = DotoFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 40.sp,
              color = if (secondsLeft > 0) Color(0xFF55C98A) else Color(0xFFF5F5F5),
            )
          }
          Spacer(Modifier.height(12.dp))
          Text(
            text = if (secondsLeft > 0) {
              if (secondsLeft % 4 >= 2) "Take a slow breath..." else "Pause before scrolling..."
            } else {
              "Ready to decide."
            },
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 21.sp,
            color = Color(0xFFF5F5F5),
            textAlign = TextAlign.Center,
          )
        } else {
          Icon(
            imageVector = Icons.Outlined.Timer,
            contentDescription = null,
            tint = Color(0xFF55C98A),
            modifier = Modifier.size(34.dp),
          )
          Spacer(Modifier.height(8.dp))
          Text(
            text = "Pause for a moment.",
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
            color = Color(0xFFF5F5F5),
            textAlign = TextAlign.Center,
          )
        }

        Spacer(Modifier.height(6.dp))
        Text(
          text = "${payload.todayVideos} / ${payload.dailyVideoLimit} videos used today",
          fontFamily = JetBrainsMonoFontFamily,
          fontSize = 12.sp,
          color = Color(0xFFB0B0B0),
        )

        if (needIntention) {
          Spacer(Modifier.height(16.dp))
          Text(
            text = "How long do you intend to watch?",
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            color = Color(0xFFF5F5F5),
            textAlign = TextAlign.Center,
          )
          Spacer(Modifier.height(10.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            listOf(1, 3, 5, 10).forEach { mins ->
              val selected = selectedMinutes == mins
              Box(
                modifier = Modifier
                  .weight(1f)
                  .height(44.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(if (selected) Color(0xFFF5F5F5) else Color(0xFF262626))
                  .clickable { selectedMinutes = mins }
                  .testTag("intention_chip_${mins}m"),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = "${mins}m",
                  fontFamily = SpaceGroteskFontFamily,
                  fontWeight = FontWeight.Bold,
                  fontSize = 14.sp,
                  color = if (selected) Color(0xFF0A0A0A) else Color(0xFFF5F5F5),
                )
              }
            }
          }
        }

        Spacer(Modifier.height(18.dp))

        Button(
          onClick = onExitFeed,
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("mindful_delay_exit_button"),
          shape = RoundedCornerShape(14.dp),
          elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFFF5F5F5),
            contentColor = Color(0xFF0A0A0A),
          ),
        ) {
          Text(
            text = "Never Mind · Exit Feed",
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
          )
        }

        Spacer(Modifier.height(8.dp))

        val canProceed = secondsLeft <= 0
        Button(
          onClick = { onContinueWithIntention(if (needIntention) selectedMinutes else 5) },
          enabled = canProceed,
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("mindful_delay_continue_button"),
          shape = RoundedCornerShape(14.dp),
          elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFF262626),
            contentColor = Color(0xFFF5F5F5),
            disabledContainerColor = Color(0xFF1E1E1E),
            disabledContentColor = Color(0xFF808080),
          ),
        ) {
          Text(
            text = when {
              secondsLeft > 0 -> "Wait ${secondsLeft}s..."
              needIntention -> "Open for ${selectedMinutes}m"
              else -> "Continue to ${payload.platform.shortName}"
            },
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
          )
        }
      }
    }
  }
}

@Composable
fun HardFeedBlockCard(
  payload: HardBlockPayload,
  animate: Boolean = true,
  onExitFeed: () -> Unit,
  onGoHome: () -> Unit,
  onEmergencyBypassVerified: () -> Unit,
) {
  var showChallenge by remember(payload) { mutableStateOf(false) }
  var visible by remember { mutableStateOf(!animate) }
  LaunchedEffect(Unit) { visible = true }
  val scale by animateFloatAsState(
    targetValue = if (visible) 1f else 0.94f,
    animationSpec = tween(durationMillis = if (animate) UnscrollMotion.DIALOG_MS else 0),
    label = "hard_block_scale",
  )

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 20.dp)
      .testTag("hard_feed_block_card"),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 420.dp)
        .graphicsLayer {
          scaleX = scale
          scaleY = scale
        },
      shape = RoundedCornerShape(24.dp),
      color = Color(0xFF171717),
      border = null,
      tonalElevation = 0.dp,
      shadowElevation = 10.dp,
    ) {
      Column(
        modifier = Modifier.padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          UnscrollWordmark(
            fontSize = 16.sp,
            textColor = Color(0xFFF5F5F5),
            dotColor = Color(0xFFFF3B45),
            showMatrixMark = true,
            matrixDotSize = 2.5.dp,
          )
          PlatformBadge(platform = payload.platform, size = 28.dp)
        }

        Spacer(Modifier.height(16.dp))

        if (!showChallenge) {
          Box(
            modifier = Modifier
              .size(56.dp)
              .background(Color(0xFF2B1416), CircleShape),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Outlined.Block,
              contentDescription = "Blocked",
              tint = Color(0xFFFF3B45),
              modifier = Modifier.size(28.dp),
            )
          }

          Spacer(Modifier.height(12.dp))

          Text(
            text = "FEED BLOCKED",
            fontFamily = DotoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
            letterSpacing = 1.sp,
            color = Color(0xFFFF3B45),
          )
          Spacer(Modifier.height(4.dp))
          Text(
            text = payload.title,
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            color = Color(0xFFF5F5F5),
            textAlign = TextAlign.Center,
          )
          Spacer(Modifier.height(8.dp))
          Text(
            text = payload.detail,
            fontFamily = InterFontFamily,
            fontSize = 13.sp,
            lineHeight = 19.sp,
            color = Color(0xFFB0B0B0),
            textAlign = TextAlign.Center,
          )
          Spacer(Modifier.height(10.dp))
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .background(Color(0xFF1E1E1E), RoundedCornerShape(12.dp))
              .padding(horizontal = 12.dp, vertical = 10.dp),
          ) {
            Text(
              text = "Instagram DMs, search, and full-length YouTube videos stay available.",
              fontFamily = InterFontFamily,
              fontSize = 12.sp,
              color = Color(0xFF55C98A),
              textAlign = TextAlign.Center,
              modifier = Modifier.fillMaxWidth(),
            )
          }

          Spacer(Modifier.height(18.dp))

          Button(
            onClick = onExitFeed,
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("hard_block_exit_button"),
            shape = RoundedCornerShape(14.dp),
            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = Color(0xFFF5F5F5),
              contentColor = Color(0xFF0A0A0A),
            ),
          ) {
            Text(
              text = if (payload.platform == ShortFormPlatform.TIKTOK) "Exit TikTok" else "Back Out of Feed",
              fontFamily = SpaceGroteskFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 15.sp,
            )
          }

          Spacer(Modifier.height(8.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Button(
              onClick = onGoHome,
              modifier = Modifier
                .weight(1f)
                .height(46.dp),
              shape = RoundedCornerShape(14.dp),
              elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF262626),
                contentColor = Color(0xFFF5F5F5),
              ),
            ) {
              Text("Go Home", fontFamily = InterFontFamily, fontSize = 13.sp)
            }
            Button(
              onClick = {
                if (payload.antiBypassMode == AntiBypassMode.OFF) {
                  onEmergencyBypassVerified()
                } else {
                  showChallenge = true
                }
              },
              modifier = Modifier
                .weight(1f)
                .height(46.dp)
                .testTag("hard_block_unlock_button"),
              shape = RoundedCornerShape(14.dp),
              elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF262626),
                contentColor = Color(0xFFB0B0B0),
              ),
            ) {
              Text("5m Unlock", fontFamily = InterFontFamily, fontSize = 13.sp)
            }
          }
        } else {
          AntiBypassChallengePanel(
            actionTitle = "Emergency 5-Min Unlock",
            mode = payload.antiBypassMode,
            cooldownSeconds = payload.antiBypassCooldownSec,
            pinHash = payload.antiBypassPinHash,
            darkSurface = true,
            onVerified = onEmergencyBypassVerified,
            onCancel = { showChallenge = false },
          )
        }
      }
    }
  }
}

@Composable
fun AntiBypassChallengePanel(
  actionTitle: String,
  mode: AntiBypassMode,
  cooldownSeconds: Int,
  pinHash: String,
  darkSurface: Boolean = false,
  onVerified: () -> Unit,
  onCancel: () -> Unit,
) {
  val effectiveMode = if (mode == AntiBypassMode.PIN && pinHash.isBlank()) AntiBypassMode.MATH else mode
  val textPrimary = if (darkSurface) Color(0xFFF5F5F5) else UnscrollThemeTokens.colors.textPrimary
  val textSecondary = if (darkSurface) Color(0xFFB0B0B0) else UnscrollThemeTokens.colors.textSecondary
  val keyBg = if (darkSurface) Color(0xFF262626) else UnscrollThemeTokens.colors.elevatedSurface
  val accentRed = Color(0xFFFF3B45)
  val accentGreen = Color(0xFF55C98A)

  var mathChallenge by remember(effectiveMode) { mutableStateOf(FrictionGuard.generateMathChallenge()) }
  var inputText by remember(effectiveMode) { mutableStateOf("") }
  var errorText by remember { mutableStateOf<String?>(null) }
  var remainingSec by remember(effectiveMode, cooldownSeconds) {
    mutableIntStateOf(if (effectiveMode == AntiBypassMode.COOLDOWN) cooldownSeconds.coerceIn(5, 60) else 0)
  }

  LaunchedEffect(effectiveMode, remainingSec) {
    if (effectiveMode == AntiBypassMode.COOLDOWN && remainingSec > 0) {
      delay(1_000L)
      remainingSec--
    }
  }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("anti_bypass_challenge_panel"),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = Icons.Outlined.Lock,
        contentDescription = null,
        tint = accentRed,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = actionTitle,
        fontFamily = SpaceGroteskFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        color = textPrimary,
      )
    }

    Spacer(Modifier.height(8.dp))

    when (effectiveMode) {
      AntiBypassMode.COOLDOWN -> {
        Text(
          text = "Wait before bypassing. Use this pause to reconsider.",
          fontFamily = InterFontFamily,
          fontSize = 12.sp,
          color = textSecondary,
          textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(14.dp))
        Text(
          text = if (remainingSec > 0) "${remainingSec}s" else "UNLOCKED",
          fontFamily = DotoFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 36.sp,
          color = if (remainingSec > 0) accentRed else accentGreen,
        )
        Spacer(Modifier.height(10.dp))
        val total = cooldownSeconds.coerceIn(5, 60).toFloat()
        LinearProgressIndicator(
          progress = { ((total - remainingSec) / total).coerceIn(0f, 1f) },
          modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(4.dp)),
          color = if (remainingSec > 0) accentRed else accentGreen,
          trackColor = keyBg,
        )
        Spacer(Modifier.height(16.dp))
        Button(
          onClick = onVerified,
          enabled = remainingSec <= 0,
          modifier = Modifier
            .fillMaxWidth()
            .height(46.dp)
            .testTag("anti_bypass_confirm_button"),
          shape = RoundedCornerShape(14.dp),
          elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = textPrimary,
            contentColor = if (darkSurface) Color(0xFF0A0A0A) else UnscrollThemeTokens.colors.background,
            disabledContainerColor = keyBg,
            disabledContentColor = textSecondary,
          ),
        ) {
          Text(
            text = if (remainingSec > 0) "Wait ${remainingSec}s" else "Proceed",
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
          )
        }
      }

      AntiBypassMode.MATH, AntiBypassMode.PIN, AntiBypassMode.OFF -> {
        val isPin = effectiveMode == AntiBypassMode.PIN
        Text(
          text = if (isPin) "Enter your 4-digit Anti-Bypass PIN" else mathChallenge.prompt,
          fontFamily = if (isPin) InterFontFamily else SpaceGroteskFontFamily,
          fontWeight = if (isPin) FontWeight.Normal else FontWeight.Bold,
          fontSize = if (isPin) 13.sp else 22.sp,
          color = if (isPin) textSecondary else textPrimary,
          textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(12.dp))

        if (isPin) {
          Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            repeat(4) { idx ->
              val filled = idx < inputText.length
              Box(
                modifier = Modifier
                  .size(16.dp)
                  .background(if (filled) textPrimary else keyBg, CircleShape),
              )
            }
          }
        } else {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .background(keyBg, RoundedCornerShape(12.dp))
              .padding(vertical = 10.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = inputText.ifEmpty { "Answer" },
              fontFamily = JetBrainsMonoFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 20.sp,
              color = if (inputText.isEmpty()) textSecondary else textPrimary,
            )
          }
        }

        errorText?.let { err ->
          Spacer(Modifier.height(6.dp))
          Text(
            text = err,
            fontFamily = InterFontFamily,
            fontSize = 12.sp,
            color = accentRed,
          )
        }

        Spacer(Modifier.height(12.dp))

        NumericPinKeypad(
          keyBackground = keyBg,
          keyTextColor = textPrimary,
          onDigit = { digit ->
            errorText = null
            val maxLen = if (isPin) 4 else 5
            if (inputText.length < maxLen) {
              val updated = inputText + digit
              inputText = updated
              if (isPin && updated.length == 4) {
                if (FrictionGuard.verifyPin(updated, pinHash)) {
                  onVerified()
                } else {
                  errorText = "Incorrect PIN. Try again."
                  inputText = ""
                }
              }
            }
          },
          onBackspace = {
            errorText = null
            if (inputText.isNotEmpty()) {
              inputText = inputText.dropLast(1)
            }
          },
        )

        if (!isPin) {
          Spacer(Modifier.height(10.dp))
          Button(
            onClick = {
              val parsed = inputText.toIntOrNull()
              if (parsed == mathChallenge.expectedAnswer) {
                onVerified()
              } else {
                errorText = "Incorrect answer. New problem generated."
                inputText = ""
                mathChallenge = FrictionGuard.generateMathChallenge()
              }
            },
            modifier = Modifier
              .fillMaxWidth()
              .height(46.dp)
              .testTag("anti_bypass_confirm_button"),
            shape = RoundedCornerShape(14.dp),
            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = textPrimary,
              contentColor = if (darkSurface) Color(0xFF0A0A0A) else UnscrollThemeTokens.colors.background,
            ),
          ) {
            Text("Verify Answer", fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.Bold)
          }
        }
      }
    }

    Spacer(Modifier.height(6.dp))
    TextButton(
      onClick = onCancel,
      modifier = Modifier
        .fillMaxWidth()
        .height(44.dp),
    ) {
      Text("Cancel", fontFamily = InterFontFamily, color = textSecondary)
    }
  }
}

@Composable
private fun NumericPinKeypad(
  keyBackground: Color,
  keyTextColor: Color,
  onDigit: (String) -> Unit,
  onBackspace: () -> Unit,
) {
  val rows = listOf(
    listOf("1", "2", "3"),
    listOf("4", "5", "6"),
    listOf("7", "8", "9"),
    listOf("", "0", "DEL"),
  )
  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    rows.forEach { row ->
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        row.forEach { label ->
          if (label.isEmpty()) {
            Spacer(Modifier.weight(1f).height(42.dp))
          } else {
            Box(
              modifier = Modifier
                .weight(1f)
                .height(42.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(keyBackground)
                .clickable {
                  if (label == "DEL") onBackspace() else onDigit(label)
                }
                .testTag("keypad_${label.lowercase()}"),
              contentAlignment = Alignment.Center,
            ) {
              if (label == "DEL") {
                Icon(
                  imageVector = Icons.AutoMirrored.Outlined.Backspace,
                  contentDescription = "Backspace",
                  tint = keyTextColor,
                  modifier = Modifier.size(18.dp),
                )
              } else {
                Text(
                  text = label,
                  fontFamily = SpaceGroteskFontFamily,
                  fontWeight = FontWeight.SemiBold,
                  fontSize = 16.sp,
                  color = keyTextColor,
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
fun AntiBypassChallengeDialog(
  actionTitle: String,
  mode: AntiBypassMode,
  cooldownSeconds: Int,
  pinHash: String,
  onVerified: () -> Unit,
  onDismiss: () -> Unit,
) {
  UnscrollCharcoalDialog(
    onDismissRequest = onDismiss,
    title = {},
    text = {
      AntiBypassChallengePanel(
        actionTitle = actionTitle,
        mode = mode,
        cooldownSeconds = cooldownSeconds,
        pinHash = pinHash,
        darkSurface = false,
        onVerified = onVerified,
        onCancel = onDismiss,
      )
    },
    confirmButton = {},
  )
}

@Composable
fun PinSetupDialog(
  onSavePin: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val c = UnscrollThemeTokens.colors
  var firstPin by remember { mutableStateOf("") }
  var confirmPin by remember { mutableStateOf("") }
  var stepConfirm by remember { mutableStateOf(false) }
  var errorText by remember { mutableStateOf<String?>(null) }

  UnscrollCharcoalDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text = if (stepConfirm) "Confirm 4-Digit PIN" else "Set 4-Digit PIN",
        fontFamily = SpaceGroteskFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        color = c.textPrimary,
      )
    },
    text = {
      Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Text(
          text = if (stepConfirm) "Re-enter your PIN to confirm." else "Required before pausing tracking or relaxing limits.",
          fontFamily = InterFontFamily,
          fontSize = 13.sp,
          color = c.textSecondary,
          textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(14.dp))
        val activePin = if (stepConfirm) confirmPin else firstPin
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
          repeat(4) { idx ->
            Box(
              modifier = Modifier
                .size(16.dp)
                .background(if (idx < activePin.length) c.textPrimary else c.elevatedSurface, CircleShape),
            )
          }
        }
        errorText?.let {
          Spacer(Modifier.height(8.dp))
          Text(it, fontFamily = InterFontFamily, fontSize = 12.sp, color = c.warning)
        }
        Spacer(Modifier.height(14.dp))
        NumericPinKeypad(
          keyBackground = c.elevatedSurface,
          keyTextColor = c.textPrimary,
          onDigit = { digit ->
            errorText = null
            if (!stepConfirm) {
              if (firstPin.length < 4) {
                firstPin += digit
                if (firstPin.length == 4) {
                  stepConfirm = true
                }
              }
            } else {
              if (confirmPin.length < 4) {
                confirmPin += digit
                if (confirmPin.length == 4) {
                  if (confirmPin == firstPin) {
                    onSavePin(confirmPin)
                  } else {
                    errorText = "PINs did not match. Start again."
                    firstPin = ""
                    confirmPin = ""
                    stepConfirm = false
                  }
                }
              }
            }
          },
          onBackspace = {
            errorText = null
            if (stepConfirm) {
              if (confirmPin.isNotEmpty()) confirmPin = confirmPin.dropLast(1)
            } else {
              if (firstPin.isNotEmpty()) firstPin = firstPin.dropLast(1)
            }
          },
        )
      }
    },
    confirmButton = {
      DialogSecondaryButton(label = "Cancel", onClick = onDismiss)
    },
  )
}
