package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.backup.BackupManager
import com.example.data.backup.BackupValidationResult
import com.example.data.export.ReportPngExporter
import com.example.data.local.TeamMemberEntity
import com.example.data.local.TrackerDatabase
import com.example.data.repository.ActionResult
import com.example.data.repository.TrackerRepository
import com.example.domain.calculator.PerformanceCalculator
import com.example.domain.calculator.WeekCalendarHelper
import com.example.domain.model.DailyCellTone
import com.example.domain.model.WorkDay
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PerformanceAcceptanceTests {
  private lateinit var db: TrackerDatabase
  private lateinit var repository: TrackerRepository

  @Before
  fun setUp() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    db = Room.inMemoryDatabaseBuilder(context, TrackerDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    repository = TrackerRepository(db.trackerDao())
  }

  @After
  fun tearDown() {
    db.close()
  }

  @Test
  fun test1_averageCalculation_threeDays() {
    val avg = PerformanceCalculator.calculateWeeklyAverage(
      mapOf(
        WorkDay.MONDAY to 100.0,
        WorkDay.TUESDAY to 120.0,
        WorkDay.WEDNESDAY to 80.0,
      ),
    )
    assertNotNull(avg)
    assertEquals(100.0, avg!!, 1e-6)
  }

  @Test
  fun test2_partialWeekCalculation_singleDay() {
    val avg = PerformanceCalculator.calculateWeeklyAverage(
      mapOf(WorkDay.MONDAY to 100.0),
    )
    assertNotNull(avg)
    assertEquals(100.0, avg!!, 1e-6)
  }

  @Test
  fun test3_zeroPerformance_countsAsRecordedDay() {
    val member = TeamMemberEntity("m1", "PAT1960", isActive = true, isPrimaryUser = true, createdAtEpochMs = 1L)
    val ranked = PerformanceCalculator.rankTeamMembers(
      members = listOf(member),
      entriesByMember = mapOf("m1" to mapOf(WorkDay.MONDAY to 0.0)),
    )
    assertEquals(1, ranked.size)
    assertEquals(1, ranked.first().recordedDaysCount)
    assertEquals(0.0, ranked.first().average!!, 1e-6)
    assertEquals("0.00%", ranked.first().formattedAverage)
    assertEquals(1, ranked.first().rank)
  }

  @Test
  fun test4_and_test5_automaticRanking_and_liveRankingChange_and_ties() {
    val m1 = TeamMemberEntity("1", "PAT1944", isActive = true, isPrimaryUser = false, createdAtEpochMs = 1L)
    val m2 = TeamMemberEntity("2", "PAT1960", isActive = true, isPrimaryUser = true, createdAtEpochMs = 2L)
    val m3 = TeamMemberEntity("3", "PAT1013", isActive = true, isPrimaryUser = false, createdAtEpochMs = 3L)

    val initialRanked = PerformanceCalculator.rankTeamMembers(
      members = listOf(m1, m2, m3),
      entriesByMember = mapOf(
        "1" to mapOf(WorkDay.MONDAY to 150.0),
        "2" to mapOf(WorkDay.MONDAY to 130.0),
        "3" to mapOf(WorkDay.MONDAY to 110.0),
      ),
    )
    assertEquals(listOf("PAT1944", "PAT1960", "PAT1013"), initialRanked.map { it.memberCode })
    assertEquals(listOf(1, 2, 3), initialRanked.map { it.rank })

    // Live update: PAT1960 enters Tuesday 190% -> average = (130+190)/2 = 160% > 150%
    val updatedRanked = PerformanceCalculator.rankTeamMembers(
      members = listOf(m1, m2, m3),
      entriesByMember = mapOf(
        "1" to mapOf(WorkDay.MONDAY to 150.0),
        "2" to mapOf(WorkDay.MONDAY to 130.0, WorkDay.TUESDAY to 190.0),
        "3" to mapOf(WorkDay.MONDAY to 110.0),
      ),
    )
    assertEquals(listOf("PAT1960", "PAT1944", "PAT1013"), updatedRanked.map { it.memberCode })
    assertEquals(listOf(1, 2, 3), updatedRanked.map { it.rank })

    // Competition ranking tie check: 1st, 2nd, 2nd, 4th
    val m4 = TeamMemberEntity("4", "PAT1958", isActive = true, isPrimaryUser = false, createdAtEpochMs = 4L)
    val tiedRanked = PerformanceCalculator.rankTeamMembers(
      members = listOf(m1, m2, m3, m4),
      entriesByMember = mapOf(
        "1" to mapOf(WorkDay.MONDAY to 150.0),
        "2" to mapOf(WorkDay.MONDAY to 120.0),
        "3" to mapOf(WorkDay.MONDAY to 120.0),
        "4" to mapOf(WorkDay.MONDAY to 90.0),
      ),
    )
    assertEquals(listOf(1, 2, 2, 4), tiedRanked.map { it.rank })
  }

  @Test
  fun test6_dailyAutomaticColorCoding_independentPerDay() {
    val tones = PerformanceCalculator.calculateAllDailyTones(
      memberIds = listOf("a", "b", "c", "d"),
      entriesByMember = mapOf(
        "a" to mapOf(WorkDay.MONDAY to 150.0, WorkDay.TUESDAY to 95.0),
        "b" to mapOf(WorkDay.MONDAY to 130.0, WorkDay.TUESDAY to 160.0),
        "c" to mapOf(WorkDay.MONDAY to 95.0, WorkDay.TUESDAY to 140.0),
        "d" to mapOf(WorkDay.MONDAY to 70.0),
      ),
    )
    // Monday: a=150 (DarkGreen), b=130 (LightGreen), c=95 (LightRed), d=70 (StrongRed)
    assertEquals(DailyCellTone.DARK_GREEN, tones[WorkDay.MONDAY]?.get("a"))
    assertEquals(DailyCellTone.LIGHT_GREEN, tones[WorkDay.MONDAY]?.get("b"))
    assertEquals(DailyCellTone.LIGHT_RED, tones[WorkDay.MONDAY]?.get("c"))
    assertEquals(DailyCellTone.STRONG_RED, tones[WorkDay.MONDAY]?.get("d"))

    // Tuesday: b=160 (DarkGreen), c=140 (LightGreen), a=95 (LightRed), d=blank
    assertEquals(DailyCellTone.DARK_GREEN, tones[WorkDay.TUESDAY]?.get("b"))
    assertEquals(DailyCellTone.LIGHT_GREEN, tones[WorkDay.TUESDAY]?.get("c"))
    assertEquals(DailyCellTone.LIGHT_RED, tones[WorkDay.TUESDAY]?.get("a"))
    assertEquals(DailyCellTone.BLANK, tones[WorkDay.TUESDAY]?.get("d"))

    // Single entry day should NOT identify anyone as second
    val singleEntryTones = PerformanceCalculator.calculateDailyTonesForDay(
      mapOf("a" to 110.0, "b" to null),
    )
    assertEquals(DailyCellTone.DARK_GREEN, singleEntryTones["a"])
    assertEquals(DailyCellTone.BLANK, singleEntryTones["b"])
  }

  @Test
  fun test7_performanceGap_and_nextDayProjection() {
    val m1 = TeamMemberEntity("1", "PAT1944", isActive = true, isPrimaryUser = false, createdAtEpochMs = 1L)
    val m2 = TeamMemberEntity("2", "PAT1960", isActive = true, isPrimaryUser = true, createdAtEpochMs = 2L)
    val ranked = PerformanceCalculator.rankTeamMembers(
      members = listOf(m1, m2),
      entriesByMember = mapOf(
        "1" to mapOf(WorkDay.MONDAY to 150.0),
        "2" to mapOf(WorkDay.MONDAY to 130.0),
      ),
    )
    val gaps = PerformanceCalculator.calculatePerformanceGaps(ranked)
    val leaderGap = gaps.first { it.memberCode == "PAT1944" }
    val secondGap = gaps.first { it.memberCode == "PAT1960" }

    assertEquals(0.0, leaderGap.gapPoints!!, 1e-6)
    assertEquals("You're leading the team! Keep going!", leaderGap.message)

    assertEquals(20.0, secondGap.gapPoints!!, 1e-6)
    assertEquals("You're 20.00 percentage points behind the leader.", secondGap.message)
    val projection = secondGap.nextDayProjection
    assertNotNull(projection)
    assertEquals(WorkDay.TUESDAY, projection!!.nextDay)
    // (130 + x) / 2 > 150 => x > 170 => 170.01%
    assertEquals(170.01, projection.requiredPercentageToOvertake, 0.02)
  }

  @Test
  fun test8_test9_test10_teamManagement_historicalIsolation_and_offlinePersistence() = runTest {
    repository.ensureInitialized()
    val reportsInitial = repository.allReports.first()
    assertEquals(1, reportsInitial.size)
    val week1Id = reportsInitial.first().id

    // Add PAT1944
    val addResult = repository.addTeamMember("PAT1944", week1Id)
    assertTrue(addResult is ActionResult.Success)
    val pat1944 = (addResult as ActionResult.Success).data

    // Prevent duplicate active ID
    val dupResult = repository.addTeamMember("pat1944", week1Id)
    assertTrue(dupResult is ActionResult.Error)

    // Save entry for PAT1944 in week 1
    repository.saveDailyEntry(week1Id, pat1944.id, WorkDay.MONDAY, 155.5)

    // Remove PAT1944 from active team
    repository.removeTeamMemberFromActive(pat1944.id, week1Id)
    val activeAfterRemove = repository.activeMembers.first()
    assertTrue(activeAfterRemove.none { it.id == pat1944.id })

    // Historical week 1 entries MUST remain intact
    val week1Entries = db.trackerDao().getEntriesForReportOnce(week1Id)
    assertEquals(1, week1Entries.size)
    assertEquals(155.5, week1Entries.first().percentage, 1e-6)

    // Create a second independent week
    val nextWeek = WeekCalendarHelper.getNextWeekOption(reportsInitial.first().startDateIso)
    val week2Result = repository.createNewWeeklyReport(nextWeek)
    assertTrue(week2Result is ActionResult.Success)
    val week2 = (week2Result as ActionResult.Success).data

    // Removed member PAT1944 is NOT in newly created week 2
    val week2Memberships = db.trackerDao().getMembershipsForReportOnce(week2.id)
    assertTrue(week2Memberships.none { it.memberId == pat1944.id })

    // Week 1 and Week 2 remain completely independent
    val week2Entries = db.trackerDao().getEntriesForReportOnce(week2.id)
    assertTrue(week2Entries.isEmpty())
    assertEquals(1, db.trackerDao().getEntriesForReportOnce(week1Id).size)
  }

  @Test
  fun test11_offlinePngExport_generatesValidPngBitmap() {
    val m1 = TeamMemberEntity("1", "PAT1944", isActive = true, isPrimaryUser = false, createdAtEpochMs = 1L)
    val m2 = TeamMemberEntity("2", "PAT1960", isActive = true, isPrimaryUser = true, createdAtEpochMs = 2L)
    val ranked = PerformanceCalculator.rankTeamMembers(
      members = listOf(m1, m2),
      entriesByMember = mapOf(
        "1" to mapOf(WorkDay.MONDAY to 155.51, WorkDay.TUESDAY to 159.57),
        "2" to mapOf(WorkDay.MONDAY to 137.45, WorkDay.TUESDAY to 113.06),
      ),
    )
    val summary = PerformanceCalculator.calculateWeeklySummary(ranked, 2)
    val bitmap = ReportPngExporter.renderReportBitmap(
      periodTitle = "December 2026 – Week 2",
      dateRangeLabel = "Dec 7 – Dec 12, 2026",
      startDateIso = "2026-12-07",
      endDateIso = "2026-12-12",
      rows = ranked,
      summary = summary,
    )
    assertTrue(bitmap.width >= 2000)
    assertTrue(bitmap.height > 300)
    val out = ByteArrayOutputStream()
    ReportPngExporter.writeBitmapToStream(bitmap, out)
    val bytes = out.toByteArray()
    // Verify PNG magic signature: 89 50 4E 47
    assertTrue(bytes.size > 1000)
    assertEquals(0x89.toByte(), bytes[0])
    assertEquals(0x50.toByte(), bytes[1])
    assertEquals(0x4E.toByte(), bytes[2])
    assertEquals(0x47.toByte(), bytes[3])
  }

  @Test
  fun test12_backupExportAndRestoration() = runTest {
    repository.ensureInitialized()
    val week1 = repository.allReports.first().first()
    val pat1944 = (repository.addTeamMember("PAT1944", week1.id) as ActionResult.Success).data
    repository.saveDailyEntry(week1.id, pat1944.id, WorkDay.MONDAY, 148.25)

    val snapshot = repository.getAllDataSnapshot()
    val json = BackupManager.serializeToJson(snapshot)

    // Clear database completely
    db.trackerDao().clearAllEntries()
    db.trackerDao().clearAllMemberships()
    db.trackerDao().clearAllReports()
    db.trackerDao().clearAllMembers()
    assertTrue(repository.allReports.first().isEmpty())

    // Validate & restore backup
    val validation = BackupManager.parseAndValidate(json)
    assertTrue(validation is BackupValidationResult.Valid)
    val valid = validation as BackupValidationResult.Valid
    repository.restoreReplaceAll(valid.snapshot)

    val restoredMembers = repository.allMembers.first()
    val restoredReports = repository.allReports.first()
    val restoredEntries = repository.allEntries.first()

    assertTrue(restoredMembers.any { it.memberCode == "PAT1944" })
    assertTrue(restoredMembers.any { it.memberCode == "PAT1960" })
    assertEquals(1, restoredReports.size)
    assertEquals(1, restoredEntries.size)
    assertEquals(148.25, restoredEntries.first().percentage, 1e-6)

    // Invalid JSON rejected safely
    assertTrue(BackupManager.parseAndValidate("{broken json").let { it is BackupValidationResult.Invalid })
  }

  @Test
  fun test13_darkModePreferencePersistence() = runTest {
    assertEquals(null, repository.darkModeSetting.first())
    repository.setDarkMode(true)
    assertEquals("true", repository.darkModeSetting.first())
    repository.setDarkMode(false)
    assertEquals("false", repository.darkModeSetting.first())
  }
}
