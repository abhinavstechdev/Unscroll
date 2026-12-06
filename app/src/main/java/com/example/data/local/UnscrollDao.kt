package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface UnscrollDao {

  // Daily Platform Stats
  @Query("SELECT * FROM daily_platform_stats WHERE dateKey = :dateKey")
  fun observeDailyStats(dateKey: String): Flow<List<DailyPlatformStatEntity>>

  @Query("SELECT * FROM daily_platform_stats WHERE dateKey >= :startDateKey AND dateKey <= :endDateKey ORDER BY dateKey ASC")
  fun observeStatsInRange(startDateKey: String, endDateKey: String): Flow<List<DailyPlatformStatEntity>>

  @Query("SELECT * FROM daily_platform_stats ORDER BY dateKey DESC")
  suspend fun getAllDailyStatsOnce(): List<DailyPlatformStatEntity>

  @Query("SELECT * FROM daily_platform_stats WHERE dateKey = :dateKey AND platformId = :platformId LIMIT 1")
  suspend fun getDailyStat(dateKey: String, platformId: String): DailyPlatformStatEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertDailyStat(stat: DailyPlatformStatEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertDailyStats(stats: List<DailyPlatformStatEntity>)

  @Query("DELETE FROM daily_platform_stats WHERE dateKey = :dateKey")
  suspend fun deleteDailyStatsForDate(dateKey: String)

  @Query("DELETE FROM daily_platform_stats WHERE dateKey < :cutoffDateKey")
  suspend fun deleteDailyStatsOlderThan(cutoffDateKey: String)

  @Query("DELETE FROM daily_platform_stats")
  suspend fun clearAllDailyStats()

  // Hourly Stats
  @Query("SELECT * FROM hourly_stats WHERE dateKey = :dateKey ORDER BY hour ASC")
  fun observeHourlyStats(dateKey: String): Flow<List<HourlyStatEntity>>

  @Query("SELECT * FROM hourly_stats WHERE dateKey >= :startDateKey AND dateKey <= :endDateKey")
  fun observeHourlyStatsInRange(startDateKey: String, endDateKey: String): Flow<List<HourlyStatEntity>>

  @Query("SELECT * FROM hourly_stats WHERE dateKey = :dateKey AND hour = :hour AND platformId = :platformId LIMIT 1")
  suspend fun getHourlyStat(dateKey: String, hour: Int, platformId: String): HourlyStatEntity?

  @Query("SELECT * FROM hourly_stats")
  suspend fun getAllHourlyStatsOnce(): List<HourlyStatEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertHourlyStat(stat: HourlyStatEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertHourlyStats(stats: List<HourlyStatEntity>)

  @Query("DELETE FROM hourly_stats WHERE dateKey = :dateKey")
  suspend fun deleteHourlyStatsForDate(dateKey: String)

  @Query("DELETE FROM hourly_stats WHERE dateKey < :cutoffDateKey")
  suspend fun deleteHourlyStatsOlderThan(cutoffDateKey: String)

  @Query("DELETE FROM hourly_stats")
  suspend fun clearAllHourlyStats()

  // Sessions
  @Query("SELECT * FROM scrolling_sessions WHERE dateKey = :dateKey ORDER BY startTimeMs DESC")
  fun observeSessionsForDate(dateKey: String): Flow<List<ScrollingSessionEntity>>

  @Query("SELECT * FROM scrolling_sessions WHERE dateKey >= :startDateKey AND dateKey <= :endDateKey ORDER BY startTimeMs DESC")
  fun observeSessionsInRange(startDateKey: String, endDateKey: String): Flow<List<ScrollingSessionEntity>>

  @Query("SELECT * FROM scrolling_sessions ORDER BY startTimeMs DESC")
  suspend fun getAllSessionsOnce(): List<ScrollingSessionEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertSession(session: ScrollingSessionEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertSessions(sessions: List<ScrollingSessionEntity>)

  @Query("DELETE FROM scrolling_sessions WHERE dateKey = :dateKey")
  suspend fun deleteSessionsForDate(dateKey: String)

  @Query("DELETE FROM scrolling_sessions WHERE dateKey < :cutoffDateKey")
  suspend fun deleteSessionsOlderThan(cutoffDateKey: String)

  @Query("DELETE FROM scrolling_sessions")
  suspend fun clearAllSessions()

  // Goals
  @Query("SELECT * FROM goals ORDER BY isBuiltIn DESC, createdAtMs ASC")
  fun observeGoals(): Flow<List<GoalEntity>>

  @Query("SELECT * FROM goals ORDER BY isBuiltIn DESC, createdAtMs ASC")
  suspend fun getAllGoalsOnce(): List<GoalEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertGoal(goal: GoalEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertGoals(goals: List<GoalEntity>)

  @Update
  suspend fun updateGoal(goal: GoalEntity)

  @Query("DELETE FROM goals WHERE id = :id")
  suspend fun deleteGoalById(id: Long)

  @Query("DELETE FROM goals")
  suspend fun clearAllGoals()

  // Diagnostics
  @Query("SELECT * FROM diagnostic_logs ORDER BY timestampMs DESC LIMIT 100")
  fun observeDiagnosticLogs(): Flow<List<DiagnosticLogEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertDiagnosticLog(log: DiagnosticLogEntity)

  @Query("DELETE FROM diagnostic_logs WHERE id NOT IN (SELECT id FROM diagnostic_logs ORDER BY timestampMs DESC LIMIT 200)")
  suspend fun trimDiagnosticLogs()

  @Query("DELETE FROM diagnostic_logs")
  suspend fun clearDiagnosticLogs()

  // Reports
  @Query("SELECT * FROM accountability_reports ORDER BY generatedAtMs DESC")
  fun observeReports(): Flow<List<AccountabilityReportEntity>>

  @Query("SELECT * FROM accountability_reports WHERE periodType = :periodType AND periodKey = :periodKey LIMIT 1")
  suspend fun getReport(periodType: String, periodKey: String): AccountabilityReportEntity?

  @Query("SELECT * FROM accountability_reports")
  suspend fun getAllReportsOnce(): List<AccountabilityReportEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertReport(report: AccountabilityReportEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertReports(reports: List<AccountabilityReportEntity>)

  @Query("DELETE FROM accountability_reports")
  suspend fun clearAllReports()
}
