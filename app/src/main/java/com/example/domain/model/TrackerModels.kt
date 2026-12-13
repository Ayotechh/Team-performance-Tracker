package com.example.domain.model

enum class WorkDay(
  val dayIndex: Int,
  val fullName: String,
  val shortName: String,
) {
  MONDAY(0, "Monday", "MON"),
  TUESDAY(1, "Tuesday", "TUE"),
  WEDNESDAY(2, "Wednesday", "WED"),
  THURSDAY(3, "Thursday", "THU"),
  FRIDAY(4, "Friday", "FRI"),
  SATURDAY(5, "Saturday", "SAT");

  companion object {
    fun fromIndex(index: Int): WorkDay? = entries.firstOrNull { it.dayIndex == index }
  }
}

enum class DailyCellTone {
  DARK_GREEN,
  LIGHT_GREEN,
  LIGHT_RED,
  STRONG_RED,
  NEUTRAL,
  BLANK,
}

data class DailyCellState(
  val day: WorkDay,
  val value: Double?,
  val formattedValue: String,
  val tone: DailyCellTone,
)

data class RankedMemberPerformance(
  val memberId: String,
  val memberCode: String,
  val isPrimaryUser: Boolean,
  val isActive: Boolean,
  val rank: Int?,
  val formattedPosition: String,
  val isTied: Boolean,
  val average: Double?,
  val formattedAverage: String,
  val recordedDaysCount: Int,
  val dailySum: Double,
  val cells: Map<WorkDay, DailyCellState>,
)

data class NextDayProjection(
  val nextDay: WorkDay,
  val requiredPercentageToOvertake: Double,
  val formattedRequiredPercentage: String,
  val label: String,
)

data class PerformanceGapItem(
  val memberId: String,
  val memberCode: String,
  val isPrimaryUser: Boolean,
  val rank: Int?,
  val formattedPosition: String,
  val memberAverage: Double?,
  val formattedMemberAverage: String,
  val leaderAverage: Double?,
  val formattedLeaderAverage: String,
  val gapPoints: Double?,
  val formattedGap: String,
  val message: String,
  val nextDayProjection: NextDayProjection?,
)

data class WeeklySummaryStats(
  val totalActiveMembers: Int,
  val membersWithRecordedPerformance: Int,
  val currentLeaderId: String?,
  val highestWeeklyAverage: Double?,
  val formattedHighestAverage: String,
  val teamAverage: Double?,
  val formattedTeamAverage: String,
  val recordedDaysCount: Int,
  val primaryUserPosition: String,
  val primaryUserAverage: String,
  val primaryUserGap: String,
)

data class WeekOption(
  val year: Int,
  val month: Int,
  val weekNumber: Int,
  val startDateIso: String,
  val endDateIso: String,
  val displayTitle: String,
  val dateRangeLabel: String,
)

data class ReportHistoryItem(
  val reportId: String,
  val year: Int,
  val month: Int,
  val weekNumber: Int,
  val periodTitle: String,
  val dateRangeLabel: String,
  val startDateIso: String,
  val endDateIso: String,
  val recordedDaysCount: Int,
  val leaderCode: String?,
  val formattedHighestAverage: String,
  val primaryUserPosition: String?,
  val isSelected: Boolean,
)

enum class SaveStatus {
  IDLE,
  SAVING,
  SAVED,
  OFFLINE_SAVED,
  ERROR,
}
