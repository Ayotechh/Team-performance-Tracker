package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [
    TeamMemberEntity::class,
    WeeklyReportEntity::class,
    ReportMembershipEntity::class,
    DailyPerformanceEntity::class,
    AppSettingEntity::class,
  ],
  version = 1,
  exportSchema = false,
)
abstract class TrackerDatabase : RoomDatabase() {
  abstract fun trackerDao(): TrackerDao

  companion object {
    @Volatile
    private var INSTANCE: TrackerDatabase? = null

    fun getInstance(context: Context): TrackerDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          TrackerDatabase::class.java,
          "weekly_team_performance.db",
        )
          .build()
          .also { INSTANCE = it }
      }
    }
  }
}
