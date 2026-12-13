package com.example.domain.calculator

import com.example.domain.model.WeekOption
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object WeekCalendarHelper {
  private val monthNames = listOf(
    "January", "February", "March", "April", "May", "June",
    "July", "August", "September", "October", "November", "December",
  )

  private val shortMonthNames = listOf(
    "Jan", "Feb", "Mar", "Apr", "May", "Jun",
    "Jul", "Aug", "Sep", "Oct", "Nov", "Dec",
  )

  fun monthName(month: Int): String = monthNames.getOrElse(month - 1) { "Month $month" }

  fun shortMonthName(month: Int): String = shortMonthNames.getOrElse(month - 1) { "M$month" }

  fun formatPeriodTitle(year: Int, month: Int, weekNumber: Int): String {
    return "${monthName(month)} $year – Week $weekNumber"
  }

  fun formatIsoDate(calendar: Calendar): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return sdf.format(calendar.time)
  }

  fun parseIsoDate(iso: String): Calendar {
    val parts = iso.split("-")
    val cal = Calendar.getInstance()
    cal.clear()
    if (parts.size == 3) {
      val y = parts[0].toIntOrNull() ?: 2026
      val m = (parts[1].toIntOrNull() ?: 1) - 1
      val d = parts[2].toIntOrNull() ?: 1
      cal.set(y, m, d, 0, 0, 0)
    }
    return cal
  }

  fun formatDateRange(startDateIso: String, endDateIso: String): String {
    val start = parseIsoDate(startDateIso)
    val end = parseIsoDate(endDateIso)
    val startMonth = shortMonthName(start.get(Calendar.MONTH) + 1)
    val startDay = start.get(Calendar.DAY_OF_MONTH)
    val startYear = start.get(Calendar.YEAR)

    val endMonth = shortMonthName(end.get(Calendar.MONTH) + 1)
    val endDay = end.get(Calendar.DAY_OF_MONTH)
    val endYear = end.get(Calendar.YEAR)

    return if (startYear == endYear) {
      "$startMonth $startDay – $endMonth $endDay, $endYear"
    } else {
      "$startMonth $startDay, $startYear – $endMonth $endDay, $endYear"
    }
  }

  fun formatFullDateWithDay(iso: String): String {
    val cal = parseIsoDate(iso)
    val sdf = SimpleDateFormat("EEE, MMM d, yyyy", Locale.US)
    return sdf.format(cal.time)
  }

  /**
   * Generates all Monday–Saturday reporting weeks assigned to the specified (year, month).
   * A Monday–Saturday week belongs to the month of its Thursday (4th day of the Mon–Sat span),
   * ensuring every week has a unique home month with zero gaps or overlaps.
   */
  fun getWeeksForMonth(year: Int, month: Int): List<WeekOption> {
    val firstOfMonth = Calendar.getInstance().apply {
      clear()
      set(year, month - 1, 1, 0, 0, 0)
    }
    // Start scanning from the Monday of the week containing the 1st, minus 7 days to be safe
    val cursor = (firstOfMonth.clone() as Calendar).apply {
      while (get(Calendar.DAY_OF_WEEK) != Calendar.MONDAY) {
        add(Calendar.DAY_OF_MONTH, -1)
      }
      add(Calendar.DAY_OF_MONTH, -7)
    }

    val weeks = mutableListOf<WeekOption>()
    var weekNumber = 1
    // Scan across ~7 weeks to cover any month boundary
    repeat(8) {
      val monday = cursor.clone() as Calendar
      val thursday = (monday.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 3) }
      val thursYear = thursday.get(Calendar.YEAR)
      val thursMonth = thursday.get(Calendar.MONTH) + 1

      if (thursYear == year && thursMonth == month) {
        val saturday = (monday.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 5) }
        val startIso = formatIsoDate(monday)
        val endIso = formatIsoDate(saturday)
        weeks.add(
          WeekOption(
            year = year,
            month = month,
            weekNumber = weekNumber,
            startDateIso = startIso,
            endDateIso = endIso,
            displayTitle = formatPeriodTitle(year, month, weekNumber),
            dateRangeLabel = formatDateRange(startIso, endIso),
          ),
        )
        weekNumber++
      }
      cursor.add(Calendar.DAY_OF_MONTH, 7)
    }
    return weeks
  }

  fun getCurrentWeekOption(nowMillis: Long = System.currentTimeMillis()): WeekOption {
    val cal = Calendar.getInstance().apply {
      time = Date(nowMillis)
      set(Calendar.HOUR_OF_DAY, 0)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }
    // If Sunday, snap back 1 day to Saturday of the just-ended reporting week
    if (cal.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY) {
      cal.add(Calendar.DAY_OF_MONTH, -1)
    }
    while (cal.get(Calendar.DAY_OF_WEEK) != Calendar.MONDAY) {
      cal.add(Calendar.DAY_OF_MONTH, -1)
    }
    val thursday = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 3) }
    val year = thursday.get(Calendar.YEAR)
    val month = thursday.get(Calendar.MONTH) + 1
    val startIso = formatIsoDate(cal)
    return getWeeksForMonth(year, month).firstOrNull { it.startDateIso == startIso }
      ?: getWeeksForMonth(year, month).first()
  }

  fun getNextWeekOption(currentStartIso: String): WeekOption {
    val monday = parseIsoDate(currentStartIso).apply { add(Calendar.DAY_OF_MONTH, 7) }
    val thursday = (monday.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 3) }
    val year = thursday.get(Calendar.YEAR)
    val month = thursday.get(Calendar.MONTH) + 1
    val startIso = formatIsoDate(monday)
    return getWeeksForMonth(year, month).firstOrNull { it.startDateIso == startIso }
      ?: getWeeksForMonth(year, month).first()
  }
}
