package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "team_members")
data class TeamMemberEntity(
  @PrimaryKey val id: String,
  val memberCode: String,
  val isActive: Boolean,
  val isPrimaryUser: Boolean,
  val createdAtEpochMs: Long,
)

@Entity(
  tableName = "weekly_reports",
  indices = [Index(value = ["startDateIso", "endDateIso"])],
)
data class WeeklyReportEntity(
  @PrimaryKey val id: String,
  val year: Int,
  val month: Int,
  val weekNumber: Int,
  val startDateIso: String,
  val endDateIso: String,
  val createdAtEpochMs: Long,
  val updatedAtEpochMs: Long,
)

@Entity(
  tableName = "report_memberships",
  primaryKeys = ["reportId", "memberId"],
  foreignKeys = [
    ForeignKey(
      entity = WeeklyReportEntity::class,
      parentColumns = ["id"],
      childColumns = ["reportId"],
      onDelete = ForeignKey.CASCADE,
    ),
    ForeignKey(
      entity = TeamMemberEntity::class,
      parentColumns = ["id"],
      childColumns = ["memberId"],
      onDelete = ForeignKey.RESTRICT,
    ),
  ],
  indices = [Index(value = ["memberId"])],
)
data class ReportMembershipEntity(
  val reportId: String,
  val memberId: String,
)

@Entity(
  tableName = "daily_performances",
  primaryKeys = ["reportId", "memberId", "dayIndex"],
  foreignKeys = [
    ForeignKey(
      entity = WeeklyReportEntity::class,
      parentColumns = ["id"],
      childColumns = ["reportId"],
      onDelete = ForeignKey.CASCADE,
    ),
    ForeignKey(
      entity = TeamMemberEntity::class,
      parentColumns = ["id"],
      childColumns = ["memberId"],
      onDelete = ForeignKey.RESTRICT,
    ),
  ],
  indices = [Index(value = ["memberId"])],
)
data class DailyPerformanceEntity(
  val reportId: String,
  val memberId: String,
  val dayIndex: Int,
  val percentage: Double,
  val updatedAtEpochMs: Long,
)

@Entity(tableName = "app_settings")
data class AppSettingEntity(
  @PrimaryKey val key: String,
  val value: String,
)
