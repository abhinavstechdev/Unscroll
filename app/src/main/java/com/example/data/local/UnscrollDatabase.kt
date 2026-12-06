package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [
    DailyPlatformStatEntity::class,
    HourlyStatEntity::class,
    ScrollingSessionEntity::class,
    GoalEntity::class,
    DiagnosticLogEntity::class,
    AccountabilityReportEntity::class,
  ],
  version = 1,
  exportSchema = false,
)
abstract class UnscrollDatabase : RoomDatabase() {
  abstract fun unscrollDao(): UnscrollDao

  companion object {
    @Volatile
    private var INSTANCE: UnscrollDatabase? = null

    fun getInstance(context: Context): UnscrollDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          UnscrollDatabase::class.java,
          "unscroll_local.db",
        ).build().also { INSTANCE = it }
      }
    }
  }
}
