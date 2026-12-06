package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ShortFormPlatform
import com.example.ui.components.BentoCard
import com.example.ui.components.LocalAnimationsEnabled
import com.example.ui.components.MiniActivityBars
import com.example.ui.components.PlatformBadge
import com.example.ui.components.UnscrollInteractiveButton
import com.example.ui.components.UnscrollMotion
import com.example.ui.components.UnscrollProgressBar
import com.example.ui.components.UnscrollWordmark
import com.example.ui.theme.DotoFontFamily
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.UnscrollThemeTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun UnscrollSplashScreen(
  isReturningUser: Boolean,
  animate: Boolean,
  onFinished: () -> Unit,
) {
  var phase by remember { mutableStateOf(0) }

  LaunchedEffect(animate, isReturningUser) {
    if (!animate) {
      phase = 3
      delay(90)
      onFinished()
      return@LaunchedEffect
    }
    if (isReturningUser) {
      phase = 3
      delay(360)
      onFinished()
    } else {
      phase = 1
      delay(220)
      phase = 2
      delay(260)
      phase = 3
      delay(440)
      onFinished()
    }
  }

  val matrixProgress by animateFloatAsState(
    targetValue = if (phase >= 1) 1f else 0f,
    animationSpec = tween(durationMillis = if (animate) 280 else 0, easing = FastOutSlowInEasing),
    label = "splash_dots",
  )
  val wordmarkAlpha by animateFloatAsState(
    targetValue = if (phase >= 2) 1f else 0f,
    animationSpec = tween(durationMillis = if (animate) 240 else 0),
    label = "splash_word",
  )
  val redDotScale by animateFloatAsState(
    targetValue = if (phase >= 2) 1f else 0f,
    animationSpec = tween(durationMillis = if (animate) 260 else 0, easing = FastOutSlowInEasing),
    label = "splash_red_dot",
  )
  val taglineAlpha by animateFloatAsState(
    targetValue = if (phase >= 3) 1f else 0f,
    animationSpec = tween(durationMillis = if (animate) 240 else 0),
    label = "splash_tag",
  )

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color(0xFF000000))
      .testTag("splash_screen"),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
      modifier = Modifier.padding(horizontal = 32.dp),
    ) {
      // Assembling 4x4 DotMatrix emblem
      Canvas(modifier = Modifier.size(44.dp)) {
        val pattern = listOf(
          listOf(0.4f, 1f, 0.4f, 1f),
          listOf(1f, 0.4f, 1f, 0.4f),
          listOf(0.4f, 1f, 0.4f, 1f),
          listOf(1f, 0.4f, 1f, 0.4f),
        )
        val cx = size.width / 2f
        val cy = size.height / 2f
        val stepX = size.width / 4f
        val stepY = size.height / 4f
        val radius = 3.2.dp.toPx()
        for (row in 0..3) {
          for (col in 0..3) {
            val targetX = stepX * col + stepX / 2f
            val targetY = stepY * row + stepY / 2f
            val x = cx + (targetX - cx) * matrixProgress
            val y = cy + (targetY - cy) * matrixProgress
            drawCircle(
              color = Color(0xFFF5F5F5).copy(alpha = pattern[row][col] * matrixProgress.coerceAtLeast(0.25f)),
              radius = radius,
              center = Offset(x, y),
            )
          }
        }
      }

      Spacer(Modifier.height(22.dp))

      Box(modifier = Modifier.alpha(wordmarkAlpha)) {
        UnscrollWordmark(
          fontSize = 36.sp,
          textColor = Color(0xFFF5F5F5),
          dotColor = Color(0xFFFF3B45),
          dotScale = redDotScale,
        )
      }

      Spacer(Modifier.height(8.dp))

      Text(
        text = "Your Attention. Your Control.",
        fontFamily = InterFontFamily,
        fontSize = 14.sp,
        color = Color(0xFFB0B0B0),
        modifier = Modifier.alpha(taglineAlpha),
      )
    }
  }
}

@Composable
fun IntroExperienceScreen(
  isReplay: Boolean = false,
  onFinishIntro: () -> Unit,
) {
  val c = UnscrollThemeTokens.colors
  val animate = LocalAnimationsEnabled.current
  val pagerState = rememberPagerState(pageCount = { 4 })
  val scope = rememberCoroutineScope()

  BackHandler {
    if (pagerState.currentPage > 0) {
      scope.launch {
        if (animate) pagerState.animateScrollToPage(pagerState.currentPage - 1)
        else pagerState.scrollToPage(pagerState.currentPage - 1)
      }
    } else if (isReplay) {
      onFinishIntro()
    }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(c.background)
      .windowInsetsPadding(WindowInsets.safeDrawing)
      .testTag("intro_screen"),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    // Top bar with subtle wordmark & Skip action
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 600.dp)
        .padding(horizontal = 20.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      UnscrollWordmark(
        fontSize = 20.sp,
        textColor = c.textPrimary,
        showMatrixMark = true,
        matrixDotSize = 2.5.dp,
      )
      TextButton(
        onClick = onFinishIntro,
        modifier = Modifier.testTag("intro_skip_button"),
      ) {
        Text(
          text = if (isReplay) "Close" else "Skip",
          fontFamily = InterFontFamily,
          fontWeight = FontWeight.Medium,
          fontSize = 14.sp,
          color = c.textSecondary,
        )
      }
    }

    HorizontalPager(
      state = pagerState,
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth()
        .widthIn(max = 600.dp),
    ) { page ->
      Column(
        modifier = Modifier
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.Center,
      ) {
        when (page) {
          0 -> IntroPageOneVisual(animate = animate)
          1 -> IntroPageTwoVisual(animate = animate)
          2 -> IntroPageThreeVisual(animate = animate)
          else -> IntroPageFourVisual(animate = animate)
        }
      }
    }

    // Bottom Navigation: Dots + Back + Next / Get Started
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 600.dp)
        .padding(horizontal = 20.dp, vertical = 16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        repeat(4) { idx ->
          val active = pagerState.currentPage == idx
          val width by animateDpAsState(
            targetValue = if (active) 24.dp else 7.dp,
            animationSpec = tween(durationMillis = if (animate) UnscrollMotion.INTRO_MS else 0),
            label = "intro_dot_$idx",
          )
          val color by animateColorAsState(
            targetValue = if (active) Color(0xFFFF3B45) else c.interactiveSurface,
            animationSpec = tween(durationMillis = if (animate) UnscrollMotion.TAB_MS else 0),
            label = "intro_dot_col_$idx",
          )
          Box(
            modifier = Modifier
              .height(7.dp)
              .width(width)
              .clip(CircleShape)
              .background(color),
          )
        }
      }

      Spacer(Modifier.height(18.dp))

      val isLast = pagerState.currentPage == 3
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (pagerState.currentPage > 0) {
          UnscrollInteractiveButton(
            onClick = {
              scope.launch {
                if (animate) pagerState.animateScrollToPage(pagerState.currentPage - 1)
                else pagerState.scrollToPage(pagerState.currentPage - 1)
              }
            },
            containerColor = c.interactiveSurface,
            contentColor = c.textPrimary,
            modifier = Modifier
              .weight(0.38f)
              .testTag("intro_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
              contentDescription = "Back",
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
              text = "Back",
              fontFamily = SpaceGroteskFontFamily,
              fontWeight = FontWeight.SemiBold,
              fontSize = 14.sp,
              maxLines = 1,
              softWrap = false,
            )
          }
        }

        UnscrollInteractiveButton(
          onClick = {
            if (isLast) {
              onFinishIntro()
            } else {
              scope.launch {
                if (animate) pagerState.animateScrollToPage(pagerState.currentPage + 1)
                else pagerState.scrollToPage(pagerState.currentPage + 1)
              }
            }
          },
          containerColor = c.navSelectedContainer,
          contentColor = c.navSelectedContent,
          modifier = Modifier
            .weight(if (pagerState.currentPage > 0) 0.62f else 1f)
            .testTag(if (isLast) "intro_get_started_button" else "intro_next_button"),
        ) {
          Text(
            text = when {
              isLast && isReplay -> "Done"
              isLast -> "Get Started"
              else -> "Next"
            },
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            maxLines = 1,
            softWrap = false,
          )
        }
      }
    }
  }
}

@Composable
private fun IntroPageOneVisual(animate: Boolean) {
  val c = UnscrollThemeTokens.colors
  val infinite = rememberInfiniteTransition(label = "intro_p1")
  val cycle by infinite.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = if (animate) 3600 else 1, easing = LinearEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "p1_cycle",
  )
  val simulatedCount = if (animate) (14 + (cycle * 18f).toInt()) else 24
  val simulatedMinutes = if (animate) (6 + (cycle * 9f).toInt()) else 11

  Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
    BentoCard(backgroundColor = c.cardBackground, contentPadding = 20.dp) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        // Minimal scrolling video stack illustration
        Box(
          modifier = Modifier
            .width(104.dp)
            .height(144.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(c.secondaryBackground),
          contentAlignment = Alignment.Center,
        ) {
          val offsetPx = if (animate) -(cycle * 44f) else 0f
          Canvas(modifier = Modifier.fillMaxSize()) {
            val cardW = size.width * 0.72f
            val cardH = size.height * 0.56f
            val left = (size.width - cardW) / 2f
            for (i in 0..2) {
              val y = 16.dp.toPx() + i * (cardH + 10.dp.toPx()) + offsetPx
              drawRoundRect(
                color = if (i == 1) Color(0xFFFF3B45).copy(alpha = 0.22f) else c.interactiveSurface,
                topLeft = Offset(left, y),
                size = Size(cardW, cardH),
                cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
              )
              // Minimal play bar line
              drawRoundRect(
                color = c.textMuted.copy(alpha = 0.5f),
                topLeft = Offset(left + 10.dp.toPx(), y + cardH - 14.dp.toPx()),
                size = Size(cardW * 0.55f, 4.dp.toPx()),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
              )
            }
          }
        }

        Spacer(Modifier.width(16.dp))

        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = "SHORT VIDEOS",
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp,
            color = c.textMuted,
          )
          Text(
            text = simulatedCount.toString(),
            fontFamily = DotoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 52.sp,
            lineHeight = 54.sp,
            color = c.textPrimary,
          )
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Box(Modifier.size(7.dp).background(Color(0xFFFF3B45), CircleShape))
            Text(
              text = "${simulatedMinutes}m slipped away",
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 12.sp,
              color = Color(0xFFFF3B45),
            )
          }
        }
      }
    }

    Text(
      text = "HOW MUCH DO YOU REALLY SCROLL?",
      fontFamily = DotoFontFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 28.sp,
      lineHeight = 34.sp,
      color = c.textPrimary,
    )
    Text(
      text = "One quick swipe turns into thirty minutes without you ever noticing. Unscroll brings passive short-form scrolling into clear focus.",
      fontFamily = InterFontFamily,
      fontSize = 15.sp,
      lineHeight = 22.sp,
      color = c.textSecondary,
    )
  }
}

@Composable
private fun IntroPageTwoVisual(animate: Boolean) {
  val c = UnscrollThemeTokens.colors
  val infinite = rememberInfiniteTransition(label = "intro_p2")
  val pulse by infinite.animateFloat(
    initialValue = 0.72f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = if (animate) 1600 else 1, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "p2_pulse",
  )

  Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
    BentoCard(backgroundColor = c.cardBackground, contentPadding = 18.dp) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "PLATFORM TRACKING",
          fontFamily = InterFontFamily,
          fontWeight = FontWeight.SemiBold,
          fontSize = 11.sp,
          color = c.textMuted,
        )
        Box(
          modifier = Modifier
            .background(c.elevatedSurface, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        ) {
          Text(
            text = "Illustrative Example",
            fontFamily = InterFontFamily,
            fontSize = 10.sp,
            color = c.textSecondary,
          )
        }
      }

      Spacer(Modifier.height(14.dp))

      listOf(
        Triple(ShortFormPlatform.INSTAGRAM_REELS, "28 videos · 16m", listOf(1f, 3f, 2f, 5f, 4f, 6f * pulse)),
        Triple(ShortFormPlatform.YOUTUBE_SHORTS, "14 videos · 9m", listOf(0.5f, 2f, 1.5f, 3f, 2.5f, 4f * pulse)),
        Triple(ShortFormPlatform.TIKTOK, "9 videos · 5m", listOf(0.2f, 1f, 0.8f, 2f, 1.4f, 2.8f * pulse)),
      ).forEachIndexed { idx, (plat, sub, bars) ->
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .background(c.elevatedSurface, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            PlatformBadge(platform = plat, size = 30.dp)
            Column {
              Text(
                text = plat.displayName,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = c.textPrimary,
              )
              Text(
                text = sub,
                fontFamily = InterFontFamily,
                fontSize = 11.sp,
                color = c.textSecondary,
              )
            }
          }
          MiniActivityBars(values = bars, accentColor = plat.accentColor)
        }
        if (idx < 2) Spacer(Modifier.height(8.dp))
      }
    }

    Text(
      text = "EVERY SCROLL COUNTS.",
      fontFamily = DotoFontFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 28.sp,
      lineHeight = 34.sp,
      color = c.textPrimary,
    )
    Text(
      text = "Track Instagram Reels, YouTube Shorts, and TikTok independently—measuring actual short-form feeds and real video transitions without counting regular DMs or search.",
      fontFamily = InterFontFamily,
      fontSize = 15.sp,
      lineHeight = 22.sp,
      color = c.textSecondary,
    )
  }
}

@Composable
private fun IntroPageThreeVisual(animate: Boolean) {
  val c = UnscrollThemeTokens.colors
  val infinite = rememberInfiniteTransition(label = "intro_p3")
  val shift by infinite.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = if (animate) 3400 else 1, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "p3_shift",
  )
  val recoveredMode = !animate || shift > 0.52f
  val barFraction = if (animate) (0.96f - shift * 0.44f) else 0.54f
  val statusColor by animateColorAsState(
    targetValue = if (recoveredMode) c.success else Color(0xFFFF3B45),
    animationSpec = tween(durationMillis = if (animate) 320 else 0),
    label = "p3_status",
  )

  Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
    BentoCard(backgroundColor = c.cardBackground, contentPadding = 18.dp) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Box(
            modifier = Modifier
              .size(34.dp)
              .background(c.elevatedSurface, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Outlined.Schedule,
              contentDescription = null,
              tint = statusColor,
              modifier = Modifier.size(18.dp),
            )
          }
          Column {
            Text(
              text = "Daily Limit",
              fontFamily = SpaceGroteskFontFamily,
              fontWeight = FontWeight.SemiBold,
              fontSize = 14.sp,
              color = c.textPrimary,
            )
            Text(
              text = if (recoveredMode) "Back within goal" else "Approaching budget",
              fontFamily = InterFontFamily,
              fontSize = 12.sp,
              color = statusColor,
            )
          }
        }
        Text(
          text = if (recoveredMode) "26 / 50" else "48 / 50",
          fontFamily = DotoFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 22.sp,
          color = c.textPrimary,
        )
      }

      Spacer(Modifier.height(14.dp))

      UnscrollProgressBar(
        progressFraction = barFraction,
        fillColor = statusColor,
        height = 10.dp,
        animate = false,
      )

      Spacer(Modifier.height(14.dp))

      // Example accountability alert card
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .background(c.elevatedSurface, RoundedCornerShape(14.dp))
          .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Outlined.NotificationsActive,
          contentDescription = null,
          tint = statusColor,
          modifier = Modifier.size(20.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Accountability Coach · Example Alert",
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            color = c.textPrimary,
          )
          Text(
            text = if (recoveredMode) {
              "Session ended early. 34 minutes saved today."
            } else {
              "You've watched 15 minutes straight. Pause and reset?"
            },
            fontFamily = InterFontFamily,
            fontSize = 12.sp,
            color = c.textSecondary,
          )
        }
      }
    }

    Text(
      text = "TAKE BACK YOUR TIME.",
      fontFamily = DotoFontFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 28.sp,
      lineHeight = 34.sp,
      color = c.textPrimary,
    )
    Text(
      text = "Set daily limits, focus schedules, and optional intervention prompts tailored to your accountability style.",
      fontFamily = InterFontFamily,
      fontSize = 15.sp,
      lineHeight = 22.sp,
      color = c.textSecondary,
    )
  }
}

@Composable
private fun IntroPageFourVisual(animate: Boolean) {
  val c = UnscrollThemeTokens.colors
  val infinite = rememberInfiniteTransition(label = "intro_p4")
  val shieldScale by infinite.animateFloat(
    initialValue = 0.96f,
    targetValue = 1.04f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = if (animate) 1800 else 1, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "p4_shield",
  )

  Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
    BentoCard(backgroundColor = c.cardBackground, contentPadding = 22.dp) {
      Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Box(
          modifier = Modifier
            .size(84.dp)
            .graphicsLayer {
              if (animate) {
                scaleX = shieldScale
                scaleY = shieldScale
              }
            }
            .background(c.elevatedSurface, RoundedCornerShape(24.dp)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Outlined.Shield,
            contentDescription = "On-device shield",
            tint = c.textPrimary,
            modifier = Modifier.size(44.dp),
          )
          Icon(
            imageVector = Icons.Outlined.Lock,
            contentDescription = null,
            tint = c.success,
            modifier = Modifier.size(18.dp),
          )
        }

        Spacer(Modifier.height(16.dp))

        Row(
          modifier = Modifier
            .background(c.successSurface, RoundedCornerShape(20.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Outlined.Check,
            contentDescription = null,
            tint = c.success,
            modifier = Modifier.size(15.dp),
          )
          Text(
            text = "100% OFFLINE · ZERO INTERNET PERMISSION",
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 10.sp,
            color = c.success,
          )
        }

        Spacer(Modifier.height(12.dp))

        Text(
          text = "No accounts · No telemetry · Encrypted on your device",
          fontFamily = InterFontFamily,
          fontSize = 12.sp,
          color = c.textSecondary,
          textAlign = TextAlign.Center,
        )
      }
    }

    Text(
      text = "YOUR DATA. YOUR DEVICE.",
      fontFamily = DotoFontFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 28.sp,
      lineHeight = 34.sp,
      color = c.textPrimary,
    )
    Text(
      text = "All activity stats stay strictly inside local on-device storage. Next, enable required system permissions so Unscroll can begin accurate detection.",
      fontFamily = InterFontFamily,
      fontSize = 15.sp,
      lineHeight = 22.sp,
      color = c.textSecondary,
    )
  }
}
