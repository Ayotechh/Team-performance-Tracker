package com.example.data.backup

import com.example.data.local.DailyPerformanceEntity
import com.example.data.local.ReportMembershipEntity
import com.example.data.local.TeamMemberEntity
import com.example.data.local.WeeklyReportEntity
import com.example.data.repository.DatabaseSnapshot
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@JsonClass(generateAdapter = true)
data class BackupPayload(
  val schemaVersion: Int,
  val exportedAtIso: String,
  val selectedReportId: String?,
  val teamMembers: List<BackupTeamMember>,
  val weeklyReports: List<BackupWeeklyReport>,
  val reportMemberships: List<BackupMembership>,
  val dailyEntries: List<BackupDailyEntry>,
)

@JsonClass(generateAdapter = true)
data class BackupTeamMember(
  val id: String,
  val memberCode: String,
  val isActive: Boolean,
  val isPrimaryUser: Boolean,
  val createdAtEpochMs: Long,
)

@JsonClass(generateAdapter = true)
data class BackupWeeklyReport(
  val id: String,
  val year: Int,
  val month: Int,
  val weekNumber: Int,
  val startDateIso: String,
  val endDateIso: String,
  val createdAtEpochMs: Long,
  val updatedAtEpochMs: Long,
)

@JsonClass(generateAdapter = true)
data class BackupMembership(
  val reportId: String,
  val memberId: String,
)

@JsonClass(generateAdapter = true)
data class BackupDailyEntry(
  val reportId: String,
  val memberId: String,
  val dayIndex: Int,
  val percentage: Double,
  val updatedAtEpochMs: Long,
)

sealed interface BackupValidationResult {
  data class Valid(
    val snapshot: DatabaseSnapshot,
    val exportedAtIso: String,
    val membersCount: Int,
    val reportsCount: Int,
    val entriesCount: Int,
  ) : BackupValidationResult

  data class Invalid(val reason: String) : BackupValidationResult
}

object BackupManager {
  const val CURRENT_SCHEMA_VERSION = 1

  private val moshi: Moshi = Moshi.Builder().build()
  private val adapter = moshi.adapter(BackupPayload::class.java).indent("  ")

  fun serializeToJson(
    snapshot: DatabaseSnapshot,
    nowMillis: Long = System.currentTimeMillis(),
  ): String {
    val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
    val payload = BackupPayload(
      schemaVersion = CURRENT_SCHEMA_VERSION,
      exportedAtIso = isoFormat.format(Date(nowMillis)),
      selectedReportId = snapshot.selectedReportId,
      teamMembers = snapshot.members.map {
        BackupTeamMember(
          id = it.id,
          memberCode = it.memberCode,
          isActive = it.isActive,
          isPrimaryUser = it.isPrimaryUser,
          createdAtEpochMs = it.createdAtEpochMs,
        )
      },
      weeklyReports = snapshot.reports.map {
        BackupWeeklyReport(
          id = it.id,
          year = it.year,
          month = it.month,
          weekNumber = it.weekNumber,
          startDateIso = it.startDateIso,
          endDateIso = it.endDateIso,
          createdAtEpochMs = it.createdAtEpochMs,
          updatedAtEpochMs = it.updatedAtEpochMs,
        )
      },
      reportMemberships = snapshot.memberships.map {
        BackupMembership(reportId = it.reportId, memberId = it.memberId)
      },
      dailyEntries = snapshot.entries.map {
        BackupDailyEntry(
          reportId = it.reportId,
          memberId = it.memberId,
          dayIndex = it.dayIndex,
          percentage = it.percentage,
          updatedAtEpochMs = it.updatedAtEpochMs,
        )
      },
    )
    return adapter.toJson(payload)
  }

  fun parseAndValidate(json: String): BackupValidationResult {
    if (json.isBlank()) {
      return BackupValidationResult.Invalid("Backup file is empty.")
    }
    val payload = try {
      adapter.fromJson(json)
    } catch (e: Exception) {
      return BackupValidationResult.Invalid("Invalid backup JSON format: ${e.message ?: "parse error"}")
    } ?: return BackupValidationResult.Invalid("Backup file could not be parsed.")

    if (payload.schemaVersion < 1 || payload.schemaVersion > CURRENT_SCHEMA_VERSION) {
      return BackupValidationResult.Invalid("Unsupported backup schema version: ${payload.schemaVersion}.")
    }

    val memberIds = mutableSetOf<String>()
    for (m in payload.teamMembers) {
      if (m.id.isBlank() || m.memberCode.isBlank()) {
        return BackupValidationResult.Invalid("Backup contains a team member with a blank ID.")
      }
      if (!memberIds.add(m.id)) {
        return BackupValidationResult.Invalid("Backup contains duplicate internal member ID: ${m.id}.")
      }
    }

    val reportIds = mutableSetOf<String>()
    for (r in payload.weeklyReports) {
      if (r.id.isBlank() || r.startDateIso.isBlank() || r.endDateIso.isBlank()) {
        return BackupValidationResult.Invalid("Backup contains a weekly report with missing dates.")
      }
      if (r.month !in 1..12 || r.weekNumber !in 1..6) {
        return BackupValidationResult.Invalid("Backup contains an invalid reporting period.")
      }
      if (!reportIds.add(r.id)) {
        return BackupValidationResult.Invalid("Backup contains duplicate report ID: ${r.id}.")
      }
    }

    for (ms in payload.reportMemberships) {
      if (ms.reportId !in reportIds || ms.memberId !in memberIds) {
        return BackupValidationResult.Invalid("Backup contains broken report membership references.")
      }
    }

    for (entry in payload.dailyEntries) {
      if (entry.reportId !in reportIds || entry.memberId !in memberIds) {
        return BackupValidationResult.Invalid("Backup contains daily entries referencing missing members or reports.")
      }
      if (entry.dayIndex !in 0..5) {
        return BackupValidationResult.Invalid("Backup contains invalid day index: ${entry.dayIndex}.")
      }
      if (entry.percentage.isNaN() || entry.percentage.isInfinite() || entry.percentage < 0.0 || entry.percentage > 10000.0) {
        return BackupValidationResult.Invalid("Backup contains invalid percentage value: ${entry.percentage}.")
      }
    }

    val snapshot = DatabaseSnapshot(
      members = payload.teamMembers.map {
        TeamMemberEntity(
          id = it.id,
          memberCode = it.memberCode.trim().uppercase(),
          isActive = it.isActive,
          isPrimaryUser = it.isPrimaryUser,
          createdAtEpochMs = it.createdAtEpochMs,
        )
      },
      reports = payload.weeklyReports.map {
        WeeklyReportEntity(
          id = it.id,
          year = it.year,
          month = it.month,
          weekNumber = it.weekNumber,
          startDateIso = it.startDateIso,
          endDateIso = it.endDateIso,
          createdAtEpochMs = it.createdAtEpochMs,
          updatedAtEpochMs = it.updatedAtEpochMs,
        )
      },
      memberships = payload.reportMemberships.map {
        ReportMembershipEntity(reportId = it.reportId, memberId = it.memberId)
      },
      entries = payload.dailyEntries.map {
        DailyPerformanceEntity(
          reportId = it.reportId,
          memberId = it.memberId,
          dayIndex = it.dayIndex,
          percentage = it.percentage,
          updatedAtEpochMs = it.updatedAtEpochMs,
        )
      },
      selectedReportId = payload.selectedReportId?.takeIf { it in reportIds },
    )

    return BackupValidationResult.Valid(
      snapshot = snapshot,
      exportedAtIso = payload.exportedAtIso,
      membersCount = snapshot.members.size,
      reportsCount = snapshot.reports.size,
      entriesCount = snapshot.entries.size,
    )
  }
}
