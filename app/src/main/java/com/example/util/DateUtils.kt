package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateUtils {
  private val dateFormat: SimpleDateFormat
    get() = SimpleDateFormat("yyyy-MM-dd", Locale.US)

  private val shortDayFormat: SimpleDateFormat
    get() = SimpleDateFormat("EEE", Locale.US)

  private val displayDateFormat: SimpleDateFormat
    get() = SimpleDateFormat("MMM d", Locale.US)

  private val timeFormat: SimpleDateFormat
    get() = SimpleDateFormat("h:mm a", Locale.US)

  fun todayKey(nowMs: Long = System.currentTimeMillis()): String {
    return dateFormat.format(Date(nowMs))
  }

  fun dateKeyDaysAgo(daysAgo: Int, nowMs: Long = System.currentTimeMillis()): String {
    val cal = Calendar.getInstance().apply {
      timeInMillis = nowMs
      add(Calendar.DAY_OF_YEAR, -daysAgo)
    }
    return dateFormat.format(cal.time)
  }

  fun dateKeyForMillis(ms: Long): String = dateFormat.format(Date(ms))

  fun currentHour(nowMs: Long = System.currentTimeMillis()): Int {
    val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
    return cal.get(Calendar.HOUR_OF_DAY)
  }

  fun currentMinuteOfDay(nowMs: Long = System.currentTimeMillis()): Int {
    val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
    return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
  }

  /**
   * Returns 7 pairs of (dateKey, shortDayLabel e.g. "Mon") for the current Monday..Sunday week.
   */
  fun currentWeekDays(nowMs: Long = System.currentTimeMillis()): List<Pair<String, String>> {
    val cal = Calendar.getInstance().apply {
      timeInMillis = nowMs
      firstDayOfWeek = Calendar.MONDAY
      set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
    }
    return (0..6).map { offset ->
      val dayCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, offset) }
      val key = dateFormat.format(dayCal.time)
      val label = when (offset) {
        0 -> "Mon"
        1 -> "Tue"
        2 -> "Wed"
        3 -> "Thu"
        4 -> "Fri"
        5 -> "Sat"
        else -> "Sun"
      }
      key to label
    }
  }

  fun currentWeekKey(nowMs: Long = System.currentTimeMillis()): String {
    val cal = Calendar.getInstance().apply {
      timeInMillis = nowMs
      firstDayOfWeek = Calendar.MONDAY
    }
    val year = cal.get(Calendar.YEAR)
    val week = cal.get(Calendar.WEEK_OF_YEAR)
    return String.format(Locale.US, "%d-W%02d", year, week)
  }

  fun formatShortDate(dateKey: String): String {
    return try {
      val parsed = dateFormat.parse(dateKey) ?: return dateKey
      displayDateFormat.format(parsed)
    } catch (_: Exception) {
      dateKey
    }
  }

  fun formatTime(ms: Long): String = timeFormat.format(Date(ms))

  fun formatDurationMs(ms: Long): String {
    if (ms <= 0L) return "0s"
    if (ms < 1000L) return "1s"
    return formatDurationSeconds((ms / 1000L).toInt())
  }

  fun formatDurationSeconds(totalSeconds: Int): String {
    val safeSec = totalSeconds.coerceAtLeast(0)
    val hours = safeSec / 3600
    val minutes = (safeSec % 3600) / 60
    val seconds = safeSec % 60
    return when {
      hours > 0 -> "${hours}h ${minutes}m"
      minutes > 0 && seconds > 0 && minutes < 10 -> "${minutes}m ${seconds}s"
      minutes > 0 -> "${minutes}m"
      else -> "${seconds}s"
    }
  }

  fun formatMinuteOfDay(minuteOfDay: Int): String {
    val safe = ((minuteOfDay % 1440) + 1440) % 1440
    val hour24 = safe / 60
    val min = safe % 60
    val amPm = if (hour24 < 12) "AM" else "PM"
    val hour12 = when (val h = hour24 % 12) {
      0 -> 12
      else -> h
    }
    return String.format(Locale.US, "%d:%02d %s", hour12, min, amPm)
  }

  fun formatHourLabel(hour: Int): String {
    val h = ((hour % 24) + 24) % 24
    return when {
      h == 0 -> "12AM"
      h < 12 -> "${h}AM"
      h == 12 -> "12PM"
      else -> "${h - 12}PM"
    }
  }

  fun isMinuteInWindow(minuteOfDay: Int, startMinute: Int, endMinute: Int): Boolean {
    return if (startMinute <= endMinute) {
      minuteOfDay in startMinute..endMinute
    } else {
      // Overnight window e.g. 23:00 -> 07:00
      minuteOfDay >= startMinute || minuteOfDay <= endMinute
    }
  }
}
