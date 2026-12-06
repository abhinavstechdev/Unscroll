package com.example.tracking

import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.model.AntiBypassMode
import com.example.model.OverlayKind
import com.example.model.ShortFormPlatform
import com.example.ui.components.PlatformBadge
import com.example.ui.components.UnscrollMotion
import com.example.ui.components.UnscrollWordmark
import com.example.ui.theme.DotoFontFamily
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.util.DateUtils

data class InterventionPayload(
  val platform: ShortFormPlatform,
  val sessionVideos: Int,
  val sessionDurationSec: Int,
  val todayVideos: Int,
  val remainingBudgetMin: Int,
  val message: String,
  val triggerKey: String,
  val canExitViaAccessibility: Boolean,
  val antiBypassMode: AntiBypassMode = AntiBypassMode.OFF,
  val antiBypassCooldownSec: Int = 15,
  val antiBypassPinHash: String = "",
)

class InterventionOverlayManager(private val context: Context) {

  private var windowManager: WindowManager? = null
  private var overlayView: View? = null
  private var lifecycleOwner: OverlayLifecycleOwner? = null
  private var activeKind: OverlayKind? = null
  private var lastShownKey: String = ""
  private var lastShownMs: Long = 0L

  val isShowing: Boolean
    get() = overlayView != null

  val currentKind: OverlayKind?
    get() = activeKind

  fun showOverlay(
    payload: InterventionPayload,
    cooldownMinutes: Int,
    onStopScrolling: () -> Unit,
    onTakeBreak: () -> Unit,
    onContinue5Min: () -> Unit,
    onDismiss: () -> Unit,
  ): Boolean {
    if (!PermissionChecker.isOverlayGranted(context)) return false
    val now = System.currentTimeMillis()
    if (overlayView != null) return false
    if (payload.triggerKey == lastShownKey && now - lastShownMs < cooldownMinutes * 60_000L) {
      return false
    }

    return attachOverlay(kind = OverlayKind.INTERVENTION) {
      InterventionPopupCard(
        payload = payload,
        animate = true,
        onStopScrolling = {
          dismiss()
          onStopScrolling()
        },
        onTakeBreak = {
          dismiss()
          onTakeBreak()
        },
        onContinue5Min = {
          dismiss()
          onContinue5Min()
        },
        onDismiss = {
          dismiss()
          onDismiss()
        },
      )
    }?.also {
      lastShownKey = payload.triggerKey
      lastShownMs = now
    } != null
  }

  fun showMindfulDelayOverlay(
    payload: MindfulDelayPayload,
    onContinueWithIntention: (Int) -> Unit,
    onExitFeed: () -> Unit,
  ): Boolean {
    if (!PermissionChecker.isOverlayGranted(context)) return false
    if (overlayView != null) return false

    return attachOverlay(kind = OverlayKind.MINDFUL_DELAY) {
      MindfulOpeningDelayCard(
        payload = payload,
        animate = true,
        onContinueWithIntention = { minutes ->
          dismiss()
          onContinueWithIntention(minutes)
        },
        onExitFeed = {
          dismiss()
          onExitFeed()
        },
      )
    } != null
  }

  fun showHardBlockOverlay(
    payload: HardBlockPayload,
    onExitFeed: () -> Unit,
    onGoHome: () -> Unit,
    onEmergencyBypassVerified: () -> Unit,
  ): Boolean {
    if (!PermissionChecker.isOverlayGranted(context)) return false
    if (overlayView != null) {
      if (activeKind == OverlayKind.HARD_BLOCK) return true
      dismiss()
    }

    return attachOverlay(kind = OverlayKind.HARD_BLOCK) {
      HardFeedBlockCard(
        payload = payload,
        animate = true,
        onExitFeed = {
          dismiss()
          onExitFeed()
        },
        onGoHome = {
          dismiss()
          onGoHome()
        },
        onEmergencyBypassVerified = {
          dismiss()
          onEmergencyBypassVerified()
        },
      )
    } != null
  }

  private fun attachOverlay(
    kind: OverlayKind,
    content: @Composable () -> Unit,
  ): View? {
    val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager ?: return null
    val owner = OverlayLifecycleOwner()
    owner.performRestore(null)
    owner.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
    owner.handleLifecycleEvent(Lifecycle.Event.ON_START)
    owner.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)

    val composeView = ComposeView(context).apply {
      setViewTreeLifecycleOwner(owner)
      setViewTreeSavedStateRegistryOwner(owner)
      setContent(content)
    }

    val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
    } else {
      @Suppress("DEPRECATION")
      WindowManager.LayoutParams.TYPE_PHONE
    }

    val params = WindowManager.LayoutParams(
      WindowManager.LayoutParams.MATCH_PARENT,
      WindowManager.LayoutParams.WRAP_CONTENT,
      type,
      WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
        WindowManager.LayoutParams.FLAG_DIM_BEHIND,
      PixelFormat.TRANSLUCENT,
    ).apply {
      gravity = Gravity.CENTER
      dimAmount = if (kind == OverlayKind.HARD_BLOCK) 0.85f else 0.72f
    }

    return try {
      wm.addView(composeView, params)
      windowManager = wm
      overlayView = composeView
      lifecycleOwner = owner
      activeKind = kind
      composeView
    } catch (_: Exception) {
      owner.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
      null
    }
  }

  fun dismiss() {
    val view = overlayView ?: return
    val wm = windowManager
    runCatching { wm?.removeViewImmediate(view) }
    lifecycleOwner?.let { owner ->
      owner.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
      owner.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
      owner.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
    }
    overlayView = null
    lifecycleOwner = null
    windowManager = null
    activeKind = null
  }
}

@Composable
fun InterventionPopupCard(
  payload: InterventionPayload,
  animate: Boolean = true,
  onStopScrolling: () -> Unit,
  onTakeBreak: () -> Unit,
  onContinue5Min: () -> Unit,
  onDismiss: () -> Unit,
) {
  var visible by remember { mutableStateOf(!animate) }
  var pendingChallengeAction by remember(payload) { mutableStateOf<(() -> Unit)?>(null) }
  LaunchedEffect(Unit) { visible = true }
  val scale by animateFloatAsState(
    targetValue = if (visible) 1f else 0.94f,
    animationSpec = tween(durationMillis = if (animate) UnscrollMotion.DIALOG_MS else 0),
    label = "intervention_scale",
  )
  val alpha by animateFloatAsState(
    targetValue = if (visible) 1f else 0f,
    animationSpec = tween(durationMillis = if (animate) UnscrollMotion.DIALOG_MS else 0),
    label = "intervention_alpha",
  )
  val isOverBudget = payload.remainingBudgetMin < 0

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 20.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 420.dp)
        .graphicsLayer {
          scaleX = scale
          scaleY = scale
          this.alpha = alpha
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

        val activeChallenge = pendingChallengeAction
        if (activeChallenge != null) {
          AntiBypassChallengePanel(
            actionTitle = "Snooze Popups",
            mode = payload.antiBypassMode,
            cooldownSeconds = payload.antiBypassCooldownSec,
            pinHash = payload.antiBypassPinHash,
            darkSurface = true,
            onVerified = {
              pendingChallengeAction = null
              activeChallenge()
            },
            onCancel = { pendingChallengeAction = null },
          )
        } else {
          Text(
            text = "Still scrolling?",
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 26.sp,
            color = Color(0xFFF5F5F5),
          )

          Spacer(Modifier.height(8.dp))

          Text(
            text = payload.sessionVideos.toString(),
            fontFamily = DotoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 56.sp,
            color = if (isOverBudget) Color(0xFFFF3B45) else Color(0xFFF5F5F5),
          )
          Text(
            text = "${payload.sessionVideos} videos · ${DateUtils.formatDurationSeconds(payload.sessionDurationSec)} this session",
            fontFamily = InterFontFamily,
            fontSize = 13.sp,
            color = Color(0xFFB0B0B0),
          )

          Spacer(Modifier.height(14.dp))

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .background(
                color = if (isOverBudget) Color(0xFF231315) else Color(0xFF1E1E1E),
                shape = RoundedCornerShape(14.dp),
              )
              .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column {
              Text(
                text = "Today",
                fontFamily = InterFontFamily,
                fontSize = 11.sp,
                color = Color(0xFF808080),
              )
              Text(
                text = "${payload.todayVideos} videos",
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = Color(0xFFF5F5F5),
              )
            }
            Column(horizontalAlignment = Alignment.End) {
              Text(
                text = if (payload.remainingBudgetMin >= 0) "Budget Left" else "Over Budget",
                fontFamily = InterFontFamily,
                fontSize = 11.sp,
                color = Color(0xFF808080),
              )
              Text(
                text = if (payload.remainingBudgetMin >= 0) {
                  "${payload.remainingBudgetMin}m left"
                } else {
                  "+${-payload.remainingBudgetMin}m"
                },
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = if (payload.remainingBudgetMin >= 0) Color(0xFF55C98A) else Color(0xFFFF3B45),
              )
            }
          }

          Spacer(Modifier.height(14.dp))

          Text(
            text = payload.message,
            fontFamily = InterFontFamily,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = Color(0xFFD0D0D0),
            textAlign = TextAlign.Center,
          )

          if (!payload.canExitViaAccessibility) {
            Spacer(Modifier.height(8.dp))
            Text(
              text = "Accessibility exit action is unavailable; tap Dismiss and close the feed manually.",
              fontFamily = InterFontFamily,
              fontSize = 11.sp,
              color = Color(0xFF808080),
              textAlign = TextAlign.Center,
            )
          }

          Spacer(Modifier.height(18.dp))

          Button(
            onClick = onStopScrolling,
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp),
            shape = RoundedCornerShape(14.dp),
            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = Color(0xFFF5F5F5),
              contentColor = Color(0xFF0A0A0A),
            ),
          ) {
            Text(
              text = "Stop Scrolling",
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
              onClick = onTakeBreak,
              modifier = Modifier
                .weight(1f)
                .height(48.dp),
              shape = RoundedCornerShape(14.dp),
              elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF262626),
                contentColor = Color(0xFFF5F5F5),
              ),
            ) {
              Text(
                text = "Take a Break",
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
              )
            }
            Button(
              onClick = {
                if (payload.antiBypassMode == AntiBypassMode.OFF) {
                  onContinue5Min()
                } else {
                  pendingChallengeAction = onContinue5Min
                }
              },
              modifier = Modifier
                .weight(1f)
                .height(48.dp),
              shape = RoundedCornerShape(14.dp),
              elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF262626),
                contentColor = Color(0xFFB0B0B0),
              ),
            ) {
              Text(
                text = "5 Min More",
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
              )
            }
          }

          Spacer(Modifier.height(4.dp))

          TextButton(
            onClick = {
              if (payload.antiBypassMode == AntiBypassMode.OFF) {
                onDismiss()
              } else {
                pendingChallengeAction = onDismiss
              }
            },
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp),
          ) {
            Text(
              text = "Dismiss",
              fontFamily = InterFontFamily,
              fontSize = 13.sp,
              color = Color(0xFF808080),
            )
          }
        }
      }
    }
  }
}

private class OverlayLifecycleOwner : LifecycleOwner, SavedStateRegistryOwner {
  private val lifecycleRegistry = LifecycleRegistry(this)
  private val savedStateController = SavedStateRegistryController.create(this)

  override val lifecycle: Lifecycle get() = lifecycleRegistry
  override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry

  fun performRestore(savedState: Bundle?) {
    savedStateController.performRestore(savedState)
  }

  fun handleLifecycleEvent(event: Lifecycle.Event) {
    lifecycleRegistry.handleLifecycleEvent(event)
  }
}
