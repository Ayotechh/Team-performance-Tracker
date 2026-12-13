package com.example.domain.calculator

import com.example.data.local.TeamMemberEntity
import com.example.domain.model.DailyCellState
import com.example.domain.model.DailyCellTone
import com.example.domain.model.NextDayProjection
import com.example.domain.model.PerformanceGapItem
import com.example.domain.model.RankedMemberPerformance
import com.example.domain.model.WeeklySummaryStats
import com.example.domain.model.WorkDay
import java.util.Locale
import kotlin.math.abs

object PerformanceCalculator {
  const val PRIMARY_USER_ID = "PAT1960"
  private const val EPSILON = 1e-6
  private const val STRONG_RED_THRESHOLD = 80.0
  private const val LIGHT_RED_THRESHOLD = 100.0

  fun calculateWeeklyAverage(entries: Map<WorkDay, Double?>): Double? {
    val recorded = WorkDay.entries.mapNotNull { entries[it] }
    if (recorded.isEmpty()) return null
    return recorded.sum() / recorded.size
  }

  fun calculateDailyTonesForDay(
    entriesForDay: Map<String, Double?>,
  ): Map<String, DailyCellTone> {
    val validEntries = entriesForDay.mapNotNull { (memberId, value) ->
      value?.let { memberId to it }
    }
    if (validEntries.isEmpty()) {
      return entriesForDay.keys.associateWith { DailyCellTone.BLANK }
    }

    val sortedDistinctDesc = validEntries
      .map { it.second }
      .sortedDescending()
      .fold(mutableListOf<Double>()) { acc, value ->
        if (acc.isEmpty() || abs(acc.last() - value) >= EPSILON) {
          acc.add(value)
        }
        acc
      }

    val highest = sortedDistinctDesc.getOrNull(0)
    val secondHighest = sortedDistinctDesc.getOrNull(1)

    return entriesForDay.mapValues { (_, value) ->
      when {
        value == null -> DailyCellTone.BLANK
        highest != null && abs(value - highest) < EPSILON -> DailyCellTone.DARK_GREEN
        secondHighest != null && abs(value - secondHighest) < EPSILON -> DailyCellTone.LIGHT_GREEN
        value < STRONG_RED_THRESHOLD -> DailyCellTone.STRONG_RED
        value < LIGHT_RED_THRESHOLD -> DailyCellTone.LIGHT_RED
        else -> DailyCellTone.NEUTRAL
      }
    }
  }

  fun calculateAllDailyTones(
    memberIds: List<String>,
    entriesByMember: Map<String, Map<WorkDay, Double?>>,
  ): Map<WorkDay, Map<String, DailyCellTone>> {
    return WorkDay.entries.associateWith { day ->
      val dayMap = memberIds.associateWith { memberId -> entriesByMember[memberId]?.get(day) }
      calculateDailyTonesForDay(dayMap)
    }
  }

  fun rankTeamMembers(
    members: List<TeamMemberEntity>,
    entriesByMember: Map<String, Map<WorkDay, Double?>>,
  ): List<RankedMemberPerformance> {
    if (members.isEmpty()) return emptyList()

    val memberIds = members.map { it.id }
    val allTones = calculateAllDailyTones(memberIds, entriesByMember)

    data class Intermediate(
      val member: TeamMemberEntity,
      val entries: Map<WorkDay, Double?>,
      val average: Double?,
      val recordedCount: Int,
      val dailySum: Double,
    )

    val intermediates = members.map { member ->
      val entries = entriesByMember[member.id].orEmpty()
      val recorded = WorkDay.entries.mapNotNull { entries[it] }
      Intermediate(
        member = member,
        entries = entries,
        average = if (recorded.isEmpty()) null else recorded.sum() / recorded.size,
        recordedCount = recorded.size,
        dailySum = recorded.sum(),
      )
    }

    val rankedPart = intermediates
      .filter { it.average != null }
      .sortedWith(
        compareByDescending<Intermediate> { it.average!! }
          .thenBy { it.member.memberCode.uppercase(Locale.US) },
      )

    val unrankedPart = intermediates
      .filter { it.average == null }
      .sortedBy { it.member.memberCode.uppercase(Locale.US) }

    val assignedRanks = mutableListOf<Pair<Intermediate, Int?>>()
    rankedPart.forEachIndexed { index, item ->
      val rank = if (index == 0) {
        1
      } else {
        val prev = rankedPart[index - 1]
        if (abs(item.average!! - prev.average!!) < EPSILON) {
          assignedRanks[index - 1].second!!
        } else {
          index + 1
        }
      }
      assignedRanks.add(item to rank)
    }

    val rankCounts = assignedRanks.mapNotNull { it.second }.groupingBy { it }.eachCount()

    unrankedPart.forEach { item ->
      assignedRanks.add(item to null)
    }

    return assignedRanks.map { (item, rank) ->
      val cells = WorkDay.entries.associateWith { day ->
        val value = item.entries[day]
        val tone = allTones[day]?.get(item.member.id) ?: DailyCellTone.BLANK
        DailyCellState(
          day = day,
          value = value,
          formattedValue = value?.let { formatPercentage(it) } ?: "",
          tone = tone,
        )
      }
      RankedMemberPerformance(
        memberId = item.member.id,
        memberCode = item.member.memberCode,
        isPrimaryUser = item.member.isPrimaryUser ||
          item.member.memberCode.equals(PRIMARY_USER_ID, ignoreCase = true),
        isActive = item.member.isActive,
        rank = rank,
        formattedPosition = rank?.let { formatOrdinal(it) } ?: "—",
        isTied = rank != null && (rankCounts[rank] ?: 0) > 1,
        average = item.average,
        formattedAverage = item.average?.let { formatPercentage(it) } ?: "—",
        recordedDaysCount = item.recordedCount,
        dailySum = item.dailySum,
        cells = cells,
      )
    }
  }

  fun calculateNextDayProjection(
    member: RankedMemberPerformance,
    leaderAverage: Double?,
  ): NextDayProjection? {
    if (leaderAverage == null) return null
    if (member.average == null) return null
    if (member.rank == 1) return null
    if (member.recordedDaysCount <= 0 || member.recordedDaysCount >= WorkDay.entries.size) return null

    // Find the next unrecorded day after the last recorded day, or first unrecorded day
    val lastRecordedIdx = WorkDay.entries
      .lastOrNull { member.cells[it]?.value != null }
      ?.dayIndex ?: -1
    val nextDay = WorkDay.entries.firstOrNull { it.dayIndex > lastRecordedIdx && member.cells[it]?.value == null }
      ?: WorkDay.entries.firstOrNull { member.cells[it]?.value == null }
      ?: return null

    val newCount = member.recordedDaysCount + 1
    val requiredToMatch = leaderAverage * newCount - member.dailySum
    val requiredToOvertake = (requiredToMatch + 0.01).coerceAtLeast(0.0)
    val formattedReq = formatPercentage(requiredToOvertake)

    return NextDayProjection(
      nextDay = nextDay,
      requiredPercentageToOvertake = requiredToOvertake,
      formattedRequiredPercentage = formattedReq,
      label = "Projection (if leader holds ${formatPercentage(leaderAverage)}): Need $formattedReq on ${nextDay.fullName} to overtake",
    )
  }

  fun calculatePerformanceGaps(
    rankedMembers: List<RankedMemberPerformance>,
  ): List<PerformanceGapItem> {
    val leader = rankedMembers.firstOrNull { it.rank == 1 && it.average != null }
    val leaderAvg = leader?.average
    val isLeaderTied = rankedMembers.count { it.rank == 1 } > 1

    return rankedMembers.map { member ->
      val avg = member.average
      when {
        avg == null || leaderAvg == null -> PerformanceGapItem(
          memberId = member.memberId,
          memberCode = member.memberCode,
          isPrimaryUser = member.isPrimaryUser,
          rank = null,
          formattedPosition = "—",
          memberAverage = null,
          formattedMemberAverage = "—",
          leaderAverage = leaderAvg,
          formattedLeaderAverage = leaderAvg?.let { formatPercentage(it) } ?: "—",
          gapPoints = null,
          formattedGap = "—",
          message = "Enter your first daily performance to join the leaderboard.",
          nextDayProjection = null,
        )

        member.rank == 1 && isLeaderTied -> PerformanceGapItem(
          memberId = member.memberId,
          memberCode = member.memberCode,
          isPrimaryUser = member.isPrimaryUser,
          rank = 1,
          formattedPosition = "1st",
          memberAverage = avg,
          formattedMemberAverage = member.formattedAverage,
          leaderAverage = leaderAvg,
          formattedLeaderAverage = formatPercentage(leaderAvg),
          gapPoints = 0.0,
          formattedGap = "Tied 1st",
          message = "You're tied for first place!",
          nextDayProjection = null,
        )

        member.rank == 1 -> PerformanceGapItem(
          memberId = member.memberId,
          memberCode = member.memberCode,
          isPrimaryUser = member.isPrimaryUser,
          rank = 1,
          formattedPosition = "1st",
          memberAverage = avg,
          formattedMemberAverage = member.formattedAverage,
          leaderAverage = leaderAvg,
          formattedLeaderAverage = formatPercentage(leaderAvg),
          gapPoints = 0.0,
          formattedGap = "Leading",
          message = "You're leading the team! Keep going!",
          nextDayProjection = null,
        )

        else -> {
          val rawGap = (leaderAvg - avg).coerceAtLeast(0.0)
          val gapStr = formatPoints(rawGap)
          val message = if (member.rank == 2) {
            "You're $gapStr percentage points behind the leader."
          } else {
            "You need $gapStr percentage points to catch the leader."
          }
          PerformanceGapItem(
            memberId = member.memberId,
            memberCode = member.memberCode,
            isPrimaryUser = member.isPrimaryUser,
            rank = member.rank,
            formattedPosition = member.formattedPosition,
            memberAverage = avg,
            formattedMemberAverage = member.formattedAverage,
            leaderAverage = leaderAvg,
            formattedLeaderAverage = formatPercentage(leaderAvg),
            gapPoints = rawGap,
            formattedGap = "$gapStr points",
            message = message,
            nextDayProjection = calculateNextDayProjection(member, leaderAvg),
          )
        }
      }
    }
  }

  fun calculateWeeklySummary(
    rankedMembers: List<RankedMemberPerformance>,
    totalActiveMembers: Int,
  ): WeeklySummaryStats {
    val recordedMembers = rankedMembers.filter { it.average != null }
    val leader = recordedMembers.firstOrNull { it.rank == 1 }
    val teamAvg = if (recordedMembers.isEmpty()) {
      null
    } else {
      recordedMembers.sumOf { it.average!! } / recordedMembers.size
    }
    val recordedDays = WorkDay.entries.count { day ->
      rankedMembers.any { it.cells[day]?.value != null }
    }
    val primaryUser = rankedMembers.firstOrNull { it.isPrimaryUser }
    val primaryGap = if (primaryUser?.average != null && leader?.average != null) {
      if (primaryUser.rank == 1) {
        if (rankedMembers.count { it.rank == 1 } > 1) "Tied 1st" else "Leading"
      } else {
        "${formatPoints((leader.average - primaryUser.average).coerceAtLeast(0.0))} pts"
      }
    } else {
      "—"
    }

    return WeeklySummaryStats(
      totalActiveMembers = totalActiveMembers,
      membersWithRecordedPerformance = recordedMembers.size,
      currentLeaderId = leader?.memberCode,
      highestWeeklyAverage = leader?.average,
      formattedHighestAverage = leader?.formattedAverage ?: "—",
      teamAverage = teamAvg,
      formattedTeamAverage = teamAvg?.let { formatPercentage(it) } ?: "—",
      recordedDaysCount = recordedDays,
      primaryUserPosition = primaryUser?.formattedPosition ?: "—",
      primaryUserAverage = primaryUser?.formattedAverage ?: "—",
      primaryUserGap = primaryGap,
    )
  }

  fun formatOrdinal(rank: Int): String {
    val mod100 = rank % 100
    val suffix = if (mod100 in 11..13) {
      "th"
    } else {
      when (rank % 10) {
        1 -> "st"
        2 -> "nd"
        3 -> "rd"
        else -> "th"
      }
    }
    return "$rank$suffix"
  }

  fun formatPercentage(value: Double): String {
    return String.format(Locale.US, "%.2f%%", value)
  }

  fun formatPoints(value: Double): String {
    return String.format(Locale.US, "%.2f", value)
  }
}
