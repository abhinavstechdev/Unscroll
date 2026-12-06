package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
  tableName = "daily_platform_stats",
  primaryKeys = ["dateKey", "platformId"],
)
data class DailyPlatformStatEntity(
  val dateKey: String,
  val platformId: String,
  val totalAppUsageMs: Long = 0L,
  val shortFormTimeMs: Long = 0L,
  val videosViewed: Int = 0,
  val videoTransitions: Int = 0,
  val scrollActions: Int = 0,
  val revisitedVideos: Int = 0,
  val sessionsCount: Int = 0,
  val longestSessionSec: Int = 0,
  val overBudgetTimeMs: Long = 0L,
  val lastUpdatedMs: Long = 0L,
)

@Entity(
  tableName = "hourly_stats",
  primaryKeys = ["dateKey", "hour", "platformId"],
)
data class HourlyStatEntity(
  val dateKey: String,
  val hour: Int,
  val platformId: String,
  val shortFormTimeMs: Long = 0L,
  val videosViewed: Int = 0,
  val scrollActions: Int = 0,
)

@Entity(
  tableName = "scrolling_sessions",
  indices = [Index("dateKey"), Index("platformId")],
)
data class ScrollingSessionEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val dateKey: String,
  val platformId: String,
  val startTimeMs: Long,
  val endTimeMs: Long,
  val durationSec: Int,
  val videosViewed: Int,
  val videoTransitions: Int,
  val scrollActions: Int,
  val revisitedCount: Int,
  val exceededBudget: Boolean,
)

@Entity(tableName = "goals")
data class GoalEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val title: String,
  val typeId: String,
  val platformId: String? = null,
  val targetValue: Int,
  val startMinuteOfDay: Int? = null,
  val endMinuteOfDay: Int? = null,
  val isEnabled: Boolean = true,
  val isBuiltIn: Boolean = false,
  val createdAtMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "diagnostic_logs")
data class DiagnosticLogEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val timestampMs: Long,
  val level: String,
  val source: String,
  val message: String,
)

@Entity(
  tableName = "accountability_reports",
  indices = [Index(value = ["periodType", "periodKey"], unique = true)],
)
data class AccountabilityReportEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val periodType: String, // "DAILY" or "WEEKLY"
  val periodKey: String,
  val generatedAtMs: Long,
  val totalVideos: Int,
  val totalShortFormMs: Long,
  val totalAppUsageMs: Long,
  val sessionsCount: Int,
  val longestSessionSec: Int,
  val overBudgetMs: Long,
  val goalsMetCount: Int,
  val goalsTotalCount: Int,
  val comparisonPercent: Int?,
  val coachSummary: String,
  val platformBreakdownJson: String,
)
