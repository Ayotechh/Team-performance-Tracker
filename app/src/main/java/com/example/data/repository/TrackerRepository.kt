package com.example.data.repository

import com.example.data.local.AppSettingEntity
import com.example.data.local.DailyPerformanceEntity
import com.example.data.local.ReportMembershipEntity
import com.example.data.local.TeamMemberEntity
import com.example.data.local.TrackerDao
import com.example.data.local.WeeklyReportEntity
import com.example.domain.calculator.PerformanceCalculator
import com.example.domain.calculator.WeekCalendarHelper
import com.example.domain.model.WeekOption
import com.example.domain.model.WorkDay
import java.util.UUID
import kotlinx.coroutines.flow.Flow

sealed interface ActionResult<out T> {
  data class Success<T>(val data: T) : ActionResult<T>
  data class Error(val message: String) : ActionResult<Nothing>
}

class TrackerRepository(private val dao: TrackerDao) {
  val activeMembers: Flow<List<TeamMemberEntity>> = dao.observeActiveMembers()
  val allMembers: Flow<List<TeamMemberEntity>> = dao.observeAllMembers()
  val allReports: Flow<List<WeeklyReportEntity>> = dao.observeAllReports()
  val allMemberships: Flow<List<ReportMembershipEntity>> = dao.observeAllMemberships()
  val allEntries: Flow<List<DailyPerformanceEntity>> = dao.observeAllEntries()
  val selectedReportId: Flow<String?> = dao.observeSetting(KEY_SELECTED_REPORT_ID)
  val darkModeSetting: Flow<String?> = dao.observeSetting(KEY_DARK_MODE)

  suspend fun setDarkMode(enabled: Boolean) {
    dao.upsertSetting(AppSettingEntity(KEY_DARK_MODE, enabled.toString()))
  }

  suspend fun ensureInitialized(nowMillis: Long = System.currentTimeMillis()) {
    val existingMembers = dao.getAllMembersOnce()
    if (existingMembers.isEmpty()) {
      val primary = TeamMemberEntity(
        id = UUID.randomUUID().toString(),
        memberCode = PerformanceCalculator.PRIMARY_USER_ID,
        isActive = true,
        isPrimaryUser = true,
        createdAtEpochMs = nowMillis,
      )
      dao.upsertMember(primary)
    }

    val existingReports = dao.getAllReportsOnce()
    if (existingReports.isEmpty()) {
      val currentWeek = WeekCalendarHelper.getCurrentWeekOption(nowMillis)
      createWeeklyReportInternal(currentWeek, nowMillis)
    } else {
      val selectedId = dao.getSettingOnce(KEY_SELECTED_REPORT_ID)
      if (selectedId == null || existingReports.none { it.id == selectedId }) {
        dao.upsertSetting(AppSettingEntity(KEY_SELECTED_REPORT_ID, existingReports.first().id))
      }
    }
  }

  suspend fun selectReport(reportId: String) {
    dao.upsertSetting(AppSettingEntity(KEY_SELECTED_REPORT_ID, reportId))
  }

  suspend fun selectOrCreateWeek(weekOption: WeekOption): ActionResult<WeeklyReportEntity> {
    val existing = dao.getReportByDateRange(weekOption.startDateIso, weekOption.endDateIso)
    if (existing != null) {
      dao.upsertSetting(AppSettingEntity(KEY_SELECTED_REPORT_ID, existing.id))
      return ActionResult.Success(existing)
    }
    val created = createWeeklyReportInternal(weekOption, System.currentTimeMillis())
    return ActionResult.Success(created)
  }

  suspend fun createNewWeeklyReport(weekOption: WeekOption): ActionResult<WeeklyReportEntity> {
    val existing = dao.getReportByDateRange(weekOption.startDateIso, weekOption.endDateIso)
    if (existing != null) {
      return ActionResult.Error(
        "A report for ${weekOption.displayTitle} (${weekOption.dateRangeLabel}) already exists.",
      )
    }
    val created = createWeeklyReportInternal(weekOption, System.currentTimeMillis())
    return ActionResult.Success(created)
  }

  private suspend fun createWeeklyReportInternal(
    weekOption: WeekOption,
    nowMillis: Long,
  ): WeeklyReportEntity {
    val report = WeeklyReportEntity(
      id = UUID.randomUUID().toString(),
      year = weekOption.year,
      month = weekOption.month,
      weekNumber = weekOption.weekNumber,
      startDateIso = weekOption.startDateIso,
      endDateIso = weekOption.endDateIso,
      createdAtEpochMs = nowMillis,
      updatedAtEpochMs = nowMillis,
    )
    dao.upsertReport(report)
    val active = dao.getActiveMembersOnce()
    if (active.isNotEmpty()) {
      dao.insertMemberships(active.map { ReportMembershipEntity(report.id, it.id) })
    }
    dao.upsertSetting(AppSettingEntity(KEY_SELECTED_REPORT_ID, report.id))
    return report
  }

  suspend fun addTeamMember(
    rawCode: String,
    currentReportId: String?,
  ): ActionResult<TeamMemberEntity> {
    val code = rawCode.trim().uppercase()
    if (code.isBlank()) {
      return ActionResult.Error("Please enter a valid team member ID.")
    }
    if (code.length > 24) {
      return ActionResult.Error("Member ID must be 24 characters or fewer.")
    }
    val duplicate = dao.getActiveMemberByCode(code)
    if (duplicate != null) {
      return ActionResult.Error("ID $code is already on the active team.")
    }

    val now = System.currentTimeMillis()
    val member = TeamMemberEntity(
      id = UUID.randomUUID().toString(),
      memberCode = code,
      isActive = true,
      isPrimaryUser = code.equals(PerformanceCalculator.PRIMARY_USER_ID, ignoreCase = true),
      createdAtEpochMs = now,
    )
    dao.upsertMember(member)
    if (currentReportId != null) {
      dao.insertMembership(ReportMembershipEntity(currentReportId, member.id))
      dao.touchReportUpdated(currentReportId, now)
    }
    return ActionResult.Success(member)
  }

  suspend fun editTeamMemberCode(memberId: String, rawNewCode: String): ActionResult<TeamMemberEntity> {
    val newCode = rawNewCode.trim().uppercase()
    if (newCode.isBlank()) {
      return ActionResult.Error("Member ID cannot be blank.")
    }
    if (newCode.length > 24) {
      return ActionResult.Error("Member ID must be 24 characters or fewer.")
    }
    val existing = dao.getMemberById(memberId)
      ?: return ActionResult.Error("Team member not found.")
    val duplicate = dao.getActiveMemberByCode(newCode)
    if (duplicate != null && duplicate.id != memberId) {
      return ActionResult.Error("Another active member already uses ID $newCode.")
    }

    val updated = existing.copy(
      memberCode = newCode,
      isPrimaryUser = newCode.equals(PerformanceCalculator.PRIMARY_USER_ID, ignoreCase = true),
    )
    dao.updateMember(updated)
    return ActionResult.Success(updated)
  }

  /**
   * Removes member from active team so they won't appear in newly created reports,
   * while preserving all historical weekly records and rankings.
   */
  suspend fun removeTeamMemberFromActive(
    memberId: String,
    currentReportId: String?,
  ): ActionResult<Unit> {
    val existing = dao.getMemberById(memberId)
      ?: return ActionResult.Error("Team member not found.")
    dao.updateMember(existing.copy(isActive = false))
    if (currentReportId != null) {
      // Remove from current report ONLY if they have no recorded entries in it;
      // if they already have recorded entries in the current report, keep their historical entries intact.
      val entriesInCurrent = dao.getEntriesForReportOnce(currentReportId)
        .any { it.memberId == memberId }
      if (!entriesInCurrent) {
        dao.deleteMembership(currentReportId, memberId)
      }
    }
    return ActionResult.Success(Unit)
  }

  suspend fun saveDailyEntry(
    reportId: String,
    memberId: String,
    day: WorkDay,
    percentage: Double?,
  ): ActionResult<Unit> {
    if (percentage != null && (percentage.isNaN() || percentage.isInfinite() || percentage < 0.0 || percentage > 10000.0)) {
      return ActionResult.Error("Enter a valid percentage between 0% and 10,000%.")
    }
    val now = System.currentTimeMillis()
    if (percentage == null) {
      dao.deleteEntry(reportId, memberId, day.dayIndex)
    } else {
      dao.insertMembership(ReportMembershipEntity(reportId, memberId))
      dao.upsertEntry(
        DailyPerformanceEntity(
          reportId = reportId,
          memberId = memberId,
          dayIndex = day.dayIndex,
          percentage = percentage,
          updatedAtEpochMs = now,
        ),
      )
    }
    dao.touchReportUpdated(reportId, now)
    return ActionResult.Success(Unit)
  }

  suspend fun getAllDataSnapshot(): DatabaseSnapshot {
    return DatabaseSnapshot(
      members = dao.getAllMembersOnce(),
      reports = dao.getAllReportsOnce(),
      memberships = dao.getAllMembershipsOnce(),
      entries = dao.getAllEntriesOnce(),
      selectedReportId = dao.getSettingOnce(KEY_SELECTED_REPORT_ID),
    )
  }

  suspend fun restoreReplaceAll(snapshot: DatabaseSnapshot) {
    dao.replaceAllData(
      members = snapshot.members,
      reports = snapshot.reports,
      memberships = snapshot.memberships,
      entries = snapshot.entries,
      selectedReportId = snapshot.selectedReportId ?: snapshot.reports.firstOrNull()?.id,
    )
    ensureInitialized()
  }

  suspend fun restoreMerge(snapshot: DatabaseSnapshot) {
    dao.mergeBackupData(
      members = snapshot.members,
      reports = snapshot.reports,
      memberships = snapshot.memberships,
      entries = snapshot.entries,
    )
    ensureInitialized()
  }

  companion object {
    const val KEY_SELECTED_REPORT_ID = "selected_report_id"
    const val KEY_DARK_MODE = "dark_mode"
  }
}

data class DatabaseSnapshot(
  val members: List<TeamMemberEntity>,
  val reports: List<WeeklyReportEntity>,
  val memberships: List<ReportMembershipEntity>,
  val entries: List<DailyPerformanceEntity>,
  val selectedReportId: String?,
)
