package com.example.ui.components

import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.UserPreferences
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.UnscrollThemeTokens

object UnscrollMotion {
  const val PRESS_MS = 100
  const val TOGGLE_MS = 150
  const val CARD_MS = 190
  const val TAB_MS = 220
  const val SCREEN_MS = 250
  const val DIALOG_MS = 220
  const val CHART_MS = 320
  const val INTRO_MS = 380
  val StandardEasing = FastOutSlowInEasing
}

val LocalAnimationsEnabled = staticCompositionLocalOf { true }

@Composable
fun rememberEffectiveAnimationsEnabled(prefs: UserPreferences): Boolean {
  val context = LocalContext.current
  val systemEnabled = remember(context) {
    runCatching {
      Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f,
      ) > 0f
    }.getOrDefault(true)
  }
  return prefs.animationsEnabled && !prefs.reducedMotion && systemEnabled
}

@Composable
fun ProvideMotionSettings(enabled: Boolean, content: @Composable () -> Unit) {
  CompositionLocalProvider(LocalAnimationsEnabled provides enabled, content = content)
}

fun Modifier.pressScaleFeedback(enabled: Boolean = true): Modifier = composed {
  val animate = LocalAnimationsEnabled.current && enabled
  var pressed by remember { mutableStateOf(false) }
  val scale by animateFloatAsState(
    targetValue = if (pressed && animate) 0.985f else 1f,
    animationSpec = tween(durationMillis = if (animate) UnscrollMotion.PRESS_MS else 0),
    label = "press_scale",
  )
  this
    .graphicsLayer {
      scaleX = scale
      scaleY = scale
    }
    .pointerInput(animate) {
      detectTapGestures(
        onPress = {
          pressed = true
          tryAwaitRelease()
          pressed = false
        },
      )
    }
}

@Composable
fun UnscrollInteractiveButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  containerColor: Color = UnscrollThemeTokens.colors.interactiveSurface,
  contentColor: Color = UnscrollThemeTokens.colors.textPrimary,
  shapeCornerRadius: Dp = 14.dp,
  contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
  content: @Composable RowScope.() -> Unit,
) {
  val c = UnscrollThemeTokens.colors
  Button(
    onClick = onClick,
    enabled = enabled,
    modifier = modifier.heightIn(min = 48.dp),
    shape = RoundedCornerShape(shapeCornerRadius),
    contentPadding = contentPadding,
    colors = ButtonDefaults.buttonColors(
      containerColor = containerColor,
      contentColor = contentColor,
      disabledContainerColor = c.elevatedSurface,
      disabledContentColor = c.textMuted,
    ),
    elevation = ButtonDefaults.buttonElevation(
      defaultElevation = 0.dp,
      pressedElevation = 0.dp,
      disabledElevation = 0.dp,
    ),
    content = content,
  )
}

@Composable
fun UnscrollCharcoalDialog(
  onDismissRequest: () -> Unit,
  title: @Composable (() -> Unit)? = null,
  text: @Composable (ColumnScope.() -> Unit)? = null,
  confirmButton: @Composable () -> Unit,
  dismissButton: @Composable (() -> Unit)? = null,
) {
  val c = UnscrollThemeTokens.colors
  val animate = LocalAnimationsEnabled.current
  var visible by remember { mutableStateOf(!animate) }
  androidx.compose.runtime.LaunchedEffect(Unit) { visible = true }
  val scale by animateFloatAsState(
    targetValue = if (visible) 1f else 0.94f,
    animationSpec = tween(durationMillis = if (animate) UnscrollMotion.DIALOG_MS else 0),
    label = "dialog_scale",
  )
  val alpha by animateFloatAsState(
    targetValue = if (visible) 1f else 0f,
    animationSpec = tween(durationMillis = if (animate) UnscrollMotion.DIALOG_MS else 0),
    label = "dialog_alpha",
  )

  Dialog(
    onDismissRequest = onDismissRequest,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 24.dp),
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
        color = c.cardBackground,
        tonalElevation = 0.dp,
        shadowElevation = 8.dp,
      ) {
        Column(modifier = Modifier.padding(22.dp)) {
          if (title != null) {
            title()
            Spacer(Modifier.height(10.dp))
          }
          if (text != null) {
            text()
            Spacer(Modifier.height(18.dp))
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            if (dismissButton != null) {
              dismissButton()
            }
            confirmButton()
          }
        }
      }
    }
  }
}

@Composable
fun AnimatedNumericText(
  value: Int,
  animate: Boolean = LocalAnimationsEnabled.current,
  content: @Composable (Int) -> Unit,
) {
  if (!animate) {
    content(value)
    return
  }
  AnimatedContent(
    targetState = value,
    transitionSpec = {
      val up = targetState >= initialState
      (fadeIn(tween(180)) + slideInVertically(tween(180)) { if (up) it / 4 else -it / 4 }) togetherWith
        (fadeOut(tween(120)) + slideOutVertically(tween(120)) { if (up) -it / 4 else it / 4 })
    },
    label = "animated_number",
  ) { target ->
    content(target)
  }
}

@Composable
fun DotMatrixLoadingIndicator(
  modifier: Modifier = Modifier,
  dotColor: Color = UnscrollThemeTokens.colors.textPrimary,
  dotSize: Dp = 6.dp,
) {
  val animate = LocalAnimationsEnabled.current
  val transition = rememberInfiniteTransition(label = "loading_dots")
  val phase by transition.animateFloat(
    initialValue = 0f,
    targetValue = 3f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = if (animate) 900 else 0),
      repeatMode = RepeatMode.Restart,
    ),
    label = "loading_phase",
  )
  Row(
    modifier = modifier,
    horizontalArrangement = Arrangement.spacedBy(6.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    repeat(3) { idx ->
      val active = if (!animate) true else kotlin.math.abs(phase - idx) < 0.7f || kotlin.math.abs(phase - (idx + 3)) < 0.7f
      Box(
        modifier = Modifier
          .size(dotSize)
          .background(
            color = if (active) dotColor else dotColor.copy(alpha = 0.28f),
            shape = CircleShape,
          ),
      )
    }
  }
}

@Composable
fun DialogPrimaryButton(
  label: String,
  onClick: () -> Unit,
  isDestructive: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val c = UnscrollThemeTokens.colors
  UnscrollInteractiveButton(
    onClick = onClick,
    containerColor = if (isDestructive) c.warning else c.navSelectedContainer,
    contentColor = if (isDestructive) Color.White else c.navSelectedContent,
    shapeCornerRadius = 12.dp,
    modifier = modifier,
  ) {
    Text(
      text = label,
      fontFamily = SpaceGroteskFontFamily,
      fontWeight = FontWeight.SemiBold,
      fontSize = 14.sp,
      maxLines = 1,
      softWrap = false,
    )
  }
}

@Composable
fun DialogSecondaryButton(
  label: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val c = UnscrollThemeTokens.colors
  UnscrollInteractiveButton(
    onClick = onClick,
    containerColor = c.interactiveSurface,
    contentColor = c.textSecondary,
    shapeCornerRadius = 12.dp,
    modifier = modifier,
  ) {
    Text(
      text = label,
      fontFamily = InterFontFamily,
      fontWeight = FontWeight.Medium,
      fontSize = 14.sp,
      maxLines = 1,
      softWrap = false,
    )
  }
}
