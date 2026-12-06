package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AllInclusive
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.GoalEntity
import com.example.data.local.UserPreferences
import com.example.model.GoalType
import com.example.model.ShortFormPlatform
import com.example.ui.DayGoalStatus
import com.example.ui.GoalsUiState
import com.example.ui.WeekDayProgressUi
import com.example.ui.components.BentoCard
import com.example.ui.components.DialogPrimaryButton
import com.example.ui.components.DialogSecondaryButton
import com.example.ui.components.LocalAnimationsEnabled
import com.example.ui.components.UnscrollCharcoalDialog
import com.example.ui.components.UnscrollInteractiveButton
import com.example.ui.components.UnscrollProgressBar
import com.example.ui.theme.DotoFontFamily
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.UnscrollThemeTokens
import com.example.util.DateUtils

@Composable
fun GoalsScreen(
  uiState: GoalsUiState,
  prefs: UserPreferences,
  listState: LazyListState = rememberLazyListState(),
  onSaveGoal: (
    existingId: Long,
    title: String,
    type: GoalType,
    platform: ShortFormPlatform?,
    targetValue: Int,
    startMinute: Int?,
    endMinute: Int?,
    isEnabled: Boolean,
    isBuiltIn: Boolean,
  ) -> Unit,
  onDeleteGoal: (Long) -> Unit,
) {
  val c = UnscrollThemeTokens.colors
  val animate = LocalAnimationsEnabled.current
  var editingGoal by remember { mutableStateOf<GoalEntity?>(null) }
  var showCreateDialog by remember { mutableStateOf(false) }
  var selectedWeekDay by remember { mutableStateOf<WeekDayProgressUi?>(null) }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(c.background),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      state = listState,
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 600.dp),
      contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 36.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "GOALS",
            fontFamily = DotoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 30.sp,
            letterSpacing = 1.sp,
            color = c.textPrimary,
          )
          IconButton(
            onClick = { showCreateDialog = true },
            modifier = Modifier
              .size(48.dp)
              .testTag("goals_add_button"),
          ) {
            Icon(
              imageVector = Icons.Outlined.Add,
              contentDescription = "Create new goal",
              tint = c.textPrimary,
              modifier = Modifier.size(26.dp),
            )
          }
        }
      }

      items(uiState.goals, key = { it.id }) { goal ->
        GoalBentoCard(
          goal = goal,
          uiState = uiState,
          animate = animate,
          onClick = { editingGoal = goal },
        )
      }

      // Progress This Week section (borderless tinted tiles)
      item {
        Spacer(Modifier.height(4.dp))
        Text(
          text = "Progress This Week",
          fontFamily = SpaceGroteskFontFamily,
          fontWeight = FontWeight.SemiBold,
          fontSize = 17.sp,
          color = c.textPrimary,
        )
      }

      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          uiState.weekDays.forEach { day ->
            val tileBg = when (day.status) {
              DayGoalStatus.MET -> c.successSurface
              DayGoalStatus.EXCEEDED -> c.warningSurface
              DayGoalStatus.NO_DATA -> c.cardBackground
            }
            val valueColor = when (day.status) {
              DayGoalStatus.MET -> c.success
              DayGoalStatus.EXCEEDED -> c.warning
              DayGoalStatus.NO_DATA -> c.textMuted
            }
            Column(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(tileBg)
                .clickable { selectedWeekDay = day }
                .padding(vertical = 10.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Text(
                text = day.dayLabel,
                fontFamily = InterFontFamily,
                fontSize = 11.sp,
                color = c.textSecondary,
              )
              Spacer(Modifier.height(6.dp))
              Text(
                text = if (day.status == DayGoalStatus.NO_DATA) "-" else day.videos.toString(),
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = valueColor,
                textAlign = TextAlign.Center,
              )
            }
          }
        }
      }

      // Achievement & Improvement Feedback Card (real data only)
      item {
        val banner = uiState.improvementBanner
        BentoCard(
          backgroundColor = if (banner != null) c.elevatedSurface else c.cardBackground,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Icon(
              imageVector = Icons.Outlined.EmojiEvents,
              contentDescription = "Achievement",
              tint = if (banner != null) c.achievement else c.textMuted,
              modifier = Modifier.size(30.dp),
            )
            Column {
              Text(
                text = banner?.first ?: "Keep building consistency",
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                color = c.textPrimary,
              )
              Spacer(Modifier.height(2.dp))
              Text(
                text = banner?.second
                  ?: "Achievements appear here automatically once multi-day data shows genuine improvement.",
                fontFamily = InterFontFamily,
                fontSize = 13.sp,
                color = c.textSecondary,
              )
            }
          }
        }
      }
    }
  }

  selectedWeekDay?.let { day ->
    UnscrollCharcoalDialog(
      onDismissRequest = { selectedWeekDay = null },
      title = {
        Text(
          text = "${day.dayLabel} · ${DateUtils.formatShortDate(day.dateKey)}",
          fontFamily = SpaceGroteskFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 18.sp,
          color = c.textPrimary,
        )
      },
      text = {
        Text(
          text = if (day.status == DayGoalStatus.NO_DATA) {
            "No activity recorded on this day."
          } else {
            "${day.videos} videos watched (${DateUtils.formatDurationMs(day.timeMs)}). Status: ${if (day.status == DayGoalStatus.MET) "Goal met" else "Exceeded limit"}."
          },
          fontFamily = InterFontFamily,
          fontSize = 14.sp,
          color = c.textSecondary,
        )
      },
      confirmButton = {
        DialogPrimaryButton(label = "Close", onClick = { selectedWeekDay = null })
      },
    )
  }

  editingGoal?.let { goal ->
    GoalEditorDialog(
      existing = goal,
      onDismiss = { editingGoal = null },
      onSave = { title, type, platform, target, startM, endM, enabled ->
        onSaveGoal(goal.id, title, type, platform, target, startM, endM, enabled, goal.isBuiltIn)
        editingGoal = null
      },
      onDelete = if (!goal.isBuiltIn) {
        {
          onDeleteGoal(goal.id)
          editingGoal = null
        }
      } else null,
    )
  }

  if (showCreateDialog) {
    GoalEditorDialog(
      existing = null,
      onDismiss = { showCreateDialog = false },
      onSave = { title, type, platform, target, startM, endM, enabled ->
        onSaveGoal(0L, title, type, platform, target, startM, endM, enabled, false)
        showCreateDialog = false
      },
      onDelete = null,
    )
  }
}

@Composable
private fun GoalBentoCard(
  goal: GoalEntity,
  uiState: GoalsUiState,
  animate: Boolean,
  onClick: () -> Unit,
) {
  val c = UnscrollThemeTokens.colors
  val type = GoalType.fromId(goal.typeId)

  val icon = when (type) {
    GoalType.DAILY_VIDEO_LIMIT, GoalType.WEEKLY_VIDEO_LIMIT, GoalType.PLATFORM_VIDEO_LIMIT -> Icons.Outlined.TrackChanges
    GoalType.DAILY_TIME_LIMIT, GoalType.PLATFORM_TIME_LIMIT -> Icons.Outlined.Schedule
    GoalType.MAX_CONTINUOUS_SESSION -> Icons.Outlined.AllInclusive
    GoalType.NO_SCROLLING_SCHEDULE -> Icons.Outlined.CalendarMonth
  }

  BentoCard(
    backgroundColor = if (goal.isEnabled) c.cardBackground else c.secondaryBackground,
    onClick = onClick,
    contentPadding = 16.dp,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = goal.title,
        tint = if (goal.isEnabled) c.textPrimary else c.textMuted,
        modifier = Modifier.size(26.dp),
      )

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = goal.title,
          fontFamily = SpaceGroteskFontFamily,
          fontWeight = FontWeight.SemiBold,
          fontSize = 15.sp,
          color = if (goal.isEnabled) c.textPrimary else c.textMuted,
        )

        when (type) {
          GoalType.DAILY_VIDEO_LIMIT -> {
            Text(
              text = "≤ ${goal.targetValue} videos",
              fontFamily = InterFontFamily,
              fontSize = 12.sp,
              color = c.textSecondary,
            )
            Spacer(Modifier.height(8.dp))
            val exceeded = uiState.todayVideos > goal.targetValue
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              UnscrollProgressBar(
                progressFraction = if (goal.targetValue > 0) uiState.todayVideos.toFloat() / goal.targetValue else 0f,
                fillColor = if (exceeded) c.warning else c.success,
                height = 8.dp,
                animate = animate,
                modifier = Modifier.weight(1f),
              )
              Text(
                text = "${uiState.todayVideos} / ${goal.targetValue}",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 12.sp,
                color = if (exceeded) c.warning else c.textPrimary,
              )
            }
          }

          GoalType.DAILY_TIME_LIMIT -> {
            Text(
              text = "≤ ${goal.targetValue} minutes",
              fontFamily = InterFontFamily,
              fontSize = 12.sp,
              color = c.textSecondary,
            )
            Spacer(Modifier.height(8.dp))
            val limitMs = goal.targetValue * 60_000L
            val exceeded = uiState.todayShortFormMs > limitMs
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              UnscrollProgressBar(
                progressFraction = if (limitMs > 0L) uiState.todayShortFormMs.toFloat() / limitMs else 0f,
                fillColor = if (exceeded) c.warning else c.success,
                height = 8.dp,
                animate = animate,
                modifier = Modifier.weight(1f),
              )
              Text(
                text = "${DateUtils.formatDurationMs(uiState.todayShortFormMs)} / ${DateUtils.formatDurationMinutesShort(goal.targetValue)}",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 12.sp,
                color = if (exceeded) c.warning else c.textPrimary,
              )
            }
          }

          GoalType.MAX_CONTINUOUS_SESSION -> {
            Text(
              text = "≤ ${goal.targetValue} minutes",
              fontFamily = InterFontFamily,
              fontSize = 12.sp,
              color = c.textSecondary,
            )
            Spacer(Modifier.height(8.dp))
            val activeMin = uiState.currentSessionSec / 60
            val longestMin = uiState.longestSessionSec / 60
            val displayMin = if (uiState.currentSessionSec > 0) activeMin else longestMin
            val exceeded = displayMin > goal.targetValue
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              UnscrollProgressBar(
                progressFraction = if (goal.targetValue > 0) displayMin.toFloat() / goal.targetValue else 0f,
                fillColor = if (exceeded) c.warning else c.success,
                height = 8.dp,
                animate = animate,
                modifier = Modifier.weight(1f),
              )
              Text(
                text = "${displayMin}m / ${goal.targetValue}",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 12.sp,
                color = if (exceeded) c.warning else c.textPrimary,
              )
            }
            Text(
              text = if (uiState.currentSessionSec > 0) {
                "Active session · Longest today: ${DateUtils.formatDurationSeconds(uiState.longestSessionSec)}"
              } else {
                "Longest session today: ${DateUtils.formatDurationSeconds(uiState.longestSessionSec)}"
              },
              fontFamily = InterFontFamily,
              fontSize = 11.sp,
              color = c.textMuted,
              modifier = Modifier.padding(top = 4.dp),
            )
          }

          GoalType.NO_SCROLLING_SCHEDULE -> {
            val startStr = DateUtils.formatMinuteOfDay(goal.startMinuteOfDay ?: (9 * 60))
            val endStr = DateUtils.formatMinuteOfDay(goal.endMinuteOfDay ?: (12 * 60))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "$startStr – $endStr",
                fontFamily = InterFontFamily,
                fontSize = 13.sp,
                color = c.textSecondary,
                modifier = Modifier.weight(1f).padding(end = 8.dp),
              )
              val compliant = !uiState.isRestrictedWindowNow || uiState.currentSessionSec == 0
              Box(
                modifier = Modifier
                  .size(24.dp)
                  .background(
                    color = if (!goal.isEnabled) c.interactiveSurface else if (compliant) c.success else c.warning,
                    shape = CircleShape,
                  ),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = if (compliant) Icons.Outlined.Check else Icons.Outlined.Close,
                  contentDescription = if (compliant) "Compliant" else "Violated",
                  tint = c.background,
                  modifier = Modifier.size(15.dp),
                )
              }
            }
          }

          else -> {
            Text(
              text = "Target: ≤ ${goal.targetValue}",
              fontFamily = InterFontFamily,
              fontSize = 12.sp,
              color = c.textSecondary,
            )
          }
        }
      }
    }
  }
}

private fun DateUtils.formatDurationMinutesShort(minutes: Int): String {
  return if (minutes >= 60 && minutes % 60 == 0) "${minutes / 60}h" else "${minutes}m"
}

@Composable
private fun GoalEditorDialog(
  existing: GoalEntity?,
  onDismiss: () -> Unit,
  onSave: (String, GoalType, ShortFormPlatform?, Int, Int?, Int?, Boolean) -> Unit,
  onDelete: (() -> Unit)?,
) {
  val c = UnscrollThemeTokens.colors
  var title by remember { mutableStateOf(existing?.title ?: "Custom Focus Goal") }
  var selectedType by remember { mutableStateOf(existing?.let { GoalType.fromId(it.typeId) } ?: GoalType.DAILY_VIDEO_LIMIT) }
  var selectedPlatform by remember { mutableStateOf(existing?.platformId?.let { ShortFormPlatform.fromId(it) }) }
  var targetText by remember { mutableStateOf((existing?.targetValue ?: 30).toString()) }
  var startHour by remember { mutableIntStateOf((existing?.startMinuteOfDay ?: (9 * 60)) / 60) }
  var endHour by remember { mutableIntStateOf((existing?.endMinuteOfDay ?: (12 * 60)) / 60) }
  var isEnabled by remember { mutableStateOf(existing?.isEnabled ?: true) }

  UnscrollCharcoalDialog(
    onDismissRequest = onDismiss,
    title = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = if (existing == null) "New Goal" else "Edit Goal",
          fontFamily = SpaceGroteskFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 18.sp,
          color = c.textPrimary,
        )
        if (onDelete != null) {
          IconButton(onClick = onDelete, modifier = Modifier.size(40.dp)) {
            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete goal", tint = c.warning)
          }
        }
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Goal Name") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = c.textPrimary,
            unfocusedBorderColor = c.divider,
            focusedTextColor = c.textPrimary,
            unfocusedTextColor = c.textPrimary,
          ),
        )

        if (existing == null) {
          Text("Goal Type", fontFamily = InterFontFamily, fontSize = 12.sp, color = c.textSecondary)
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
              GoalType.DAILY_VIDEO_LIMIT,
              GoalType.DAILY_TIME_LIMIT,
              GoalType.PLATFORM_VIDEO_LIMIT,
              GoalType.NO_SCROLLING_SCHEDULE,
            ).forEach { t ->
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(10.dp))
                  .background(if (selectedType == t) c.interactiveSurface else c.elevatedSurface)
                  .clickable { selectedType = t }
                  .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(t.label, fontFamily = InterFontFamily, fontSize = 13.sp, color = c.textPrimary)
                if (selectedType == t) {
                  Icon(Icons.Outlined.Check, contentDescription = null, tint = c.success, modifier = Modifier.size(16.dp))
                }
              }
            }
          }
        }

        if (selectedType == GoalType.PLATFORM_VIDEO_LIMIT || selectedType == GoalType.PLATFORM_TIME_LIMIT) {
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            ShortFormPlatform.entries.forEach { p ->
              val sel = selectedPlatform == p
              UnscrollInteractiveButton(
                onClick = { selectedPlatform = p },
                containerColor = if (sel) c.navSelectedContainer else c.elevatedSurface,
                contentColor = if (sel) c.navSelectedContent else c.textSecondary,
                contentPadding = PaddingValues(horizontal = 8.dp),
                modifier = Modifier.weight(1f),
              ) {
                Text(p.shortName, fontSize = 11.sp, maxLines = 1, softWrap = false)
              }
            }
          }
        }

        if (selectedType == GoalType.NO_SCROLLING_SCHEDULE) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("Start: ${DateUtils.formatHourLabel(startHour)}", color = c.textPrimary, fontSize = 13.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              UnscrollInteractiveButton(
                onClick = { startHour = (startHour + 23) % 24 },
                contentPadding = PaddingValues(horizontal = 12.dp),
              ) { Text("-") }
              UnscrollInteractiveButton(
                onClick = { startHour = (startHour + 1) % 24 },
                contentPadding = PaddingValues(horizontal = 12.dp),
              ) { Text("+") }
            }
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("End: ${DateUtils.formatHourLabel(endHour)}", color = c.textPrimary, fontSize = 13.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              UnscrollInteractiveButton(
                onClick = { endHour = (endHour + 23) % 24 },
                contentPadding = PaddingValues(horizontal = 12.dp),
              ) { Text("-") }
              UnscrollInteractiveButton(
                onClick = { endHour = (endHour + 1) % 24 },
                contentPadding = PaddingValues(horizontal = 12.dp),
              ) { Text("+") }
            }
          }
        } else {
          OutlinedTextField(
            value = targetText,
            onValueChange = { targetText = it.filter(Char::isDigit) },
            label = {
              Text(if (selectedType.id.contains("video")) "Target Videos" else "Target Minutes")
            },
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

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Enabled", fontFamily = InterFontFamily, color = c.textPrimary, fontSize = 14.sp)
          Switch(checked = isEnabled, onCheckedChange = { isEnabled = it })
        }
      }
    },
    confirmButton = {
      DialogPrimaryButton(
        label = "Save",
        onClick = {
          val valInt = targetText.toIntOrNull()?.coerceAtLeast(1) ?: 30
          onSave(
            title.ifBlank { selectedType.label },
            selectedType,
            selectedPlatform,
            valInt,
            if (selectedType == GoalType.NO_SCROLLING_SCHEDULE) startHour * 60 else null,
            if (selectedType == GoalType.NO_SCROLLING_SCHEDULE) endHour * 60 else null,
            isEnabled,
          )
        },
      )
    },
    dismissButton = {
      DialogSecondaryButton(label = "Cancel", onClick = onDismiss)
    },
  )
}
