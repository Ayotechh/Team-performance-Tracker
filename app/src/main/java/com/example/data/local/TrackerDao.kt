package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TrackerDao {
  @Query("SELECT * FROM team_members ORDER BY createdAtEpochMs ASC, memberCode ASC")
  fun observeAllMembers(): Flow<List<TeamMemberEntity>>

  @Query("SELECT * FROM team_members WHERE isActive = 1 ORDER BY createdAtEpochMs ASC, memberCode ASC")
  fun observeActiveMembers(): Flow<List<TeamMemberEntity>>

  @Query("SELECT * FROM team_members")
  suspend fun getAllMembersOnce(): List<TeamMemberEntity>

  @Query("SELECT * FROM team_members WHERE isActive = 1")
  suspend fun getActiveMembersOnce(): List<TeamMemberEntity>

  @Query("SELECT * FROM team_members WHERE id = :id LIMIT 1")
  suspend fun getMemberById(id: String): TeamMemberEntity?

  @Query("SELECT * FROM team_members WHERE UPPER(memberCode) = UPPER(:code) AND isActive = 1 LIMIT 1")
  suspend fun getActiveMemberByCode(code: String): TeamMemberEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertMember(member: TeamMemberEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertMembers(members: List<TeamMemberEntity>)

  @Update
  suspend fun updateMember(member: TeamMemberEntity)

  @Query("SELECT * FROM weekly_reports ORDER BY startDateIso DESC, createdAtEpochMs DESC")
  fun observeAllReports(): Flow<List<WeeklyReportEntity>>

  @Query("SELECT * FROM weekly_reports ORDER BY startDateIso DESC, createdAtEpochMs DESC")
  suspend fun getAllReportsOnce(): List<WeeklyReportEntity>

  @Query("SELECT * FROM weekly_reports WHERE id = :reportId LIMIT 1")
  suspend fun getReportById(reportId: String): WeeklyReportEntity?

  @Query("SELECT * FROM weekly_reports WHERE startDateIso = :startDateIso AND endDateIso = :endDateIso LIMIT 1")
  suspend fun getReportByDateRange(startDateIso: String, endDateIso: String): WeeklyReportEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertReport(report: WeeklyReportEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertReports(reports: List<WeeklyReportEntity>)

  @Query("UPDATE weekly_reports SET updatedAtEpochMs = :updatedAt WHERE id = :reportId")
  suspend fun touchReportUpdated(reportId: String, updatedAt: Long)

  @Query("DELETE FROM weekly_reports WHERE id = :reportId")
  suspend fun deleteReportById(reportId: String)

  @Query("SELECT * FROM report_memberships")
  fun observeAllMemberships(): Flow<List<ReportMembershipEntity>>

  @Query("SELECT * FROM report_memberships")
  suspend fun getAllMembershipsOnce(): List<ReportMembershipEntity>

  @Query("SELECT * FROM report_memberships WHERE reportId = :reportId")
  suspend fun getMembershipsForReportOnce(reportId: String): List<ReportMembershipEntity>

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertMembership(membership: ReportMembershipEntity)

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertMemberships(memberships: List<ReportMembershipEntity>)

  @Query("DELETE FROM report_memberships WHERE reportId = :reportId AND memberId = :memberId")
  suspend fun deleteMembership(reportId: String, memberId: String)

  @Query("SELECT * FROM daily_performances")
  fun observeAllEntries(): Flow<List<DailyPerformanceEntity>>

  @Query("SELECT * FROM daily_performances")
  suspend fun getAllEntriesOnce(): List<DailyPerformanceEntity>

  @Query("SELECT * FROM daily_performances WHERE reportId = :reportId")
  suspend fun getEntriesForReportOnce(reportId: String): List<DailyPerformanceEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertEntry(entry: DailyPerformanceEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertEntries(entries: List<DailyPerformanceEntity>)

  @Query("DELETE FROM daily_performances WHERE reportId = :reportId AND memberId = :memberId AND dayIndex = :dayIndex")
  suspend fun deleteEntry(reportId: String, memberId: String, dayIndex: Int)

  @Query("SELECT value FROM app_settings WHERE `key` = :key LIMIT 1")
  fun observeSetting(key: String): Flow<String?>

  @Query("SELECT value FROM app_settings WHERE `key` = :key LIMIT 1")
  suspend fun getSettingOnce(key: String): String?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertSetting(setting: AppSettingEntity)

  @Query("DELETE FROM daily_performances")
  suspend fun clearAllEntries()

  @Query("DELETE FROM report_memberships")
  suspend fun clearAllMemberships()

  @Query("DELETE FROM weekly_reports")
  suspend fun clearAllReports()

  @Query("DELETE FROM team_members")
  suspend fun clearAllMembers()

  @Query("DELETE FROM app_settings")
  suspend fun clearAllSettings()

  @Transaction
  suspend fun replaceAllData(
    members: List<TeamMemberEntity>,
    reports: List<WeeklyReportEntity>,
    memberships: List<ReportMembershipEntity>,
    entries: List<DailyPerformanceEntity>,
    selectedReportId: String?,
  ) {
    clearAllEntries()
    clearAllMemberships()
    clearAllReports()
    clearAllMembers()
    clearAllSettings()
    upsertMembers(members)
    upsertReports(reports)
    insertMemberships(memberships)
    upsertEntries(entries)
    if (selectedReportId != null) {
      upsertSetting(AppSettingEntity("selected_report_id", selectedReportId))
    }
  }

  @Transaction
  suspend fun mergeBackupData(
    members: List<TeamMemberEntity>,
    reports: List<WeeklyReportEntity>,
    memberships: List<ReportMembershipEntity>,
    entries: List<DailyPerformanceEntity>,
  ) {
    upsertMembers(members)
    upsertReports(reports)
    insertMemberships(memberships)
    upsertEntries(entries)
  }
}
