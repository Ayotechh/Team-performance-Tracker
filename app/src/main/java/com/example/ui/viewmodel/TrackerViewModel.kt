package com.example.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.backup.BackupManager
import com.example.data.backup.BackupValidationResult
import com.example.data.export.ReportPngExporter
import com.example.data.local.DailyPerformanceEntity
import com.example.data.local.ReportMembershipEntity
import com.example.data.local.TeamMemberEntity
import com.example.data.local.TrackerDatabase
import com.example.data.local.WeeklyReportEntity
import com.example.data.repository.ActionResult
import com.example.data.repository.TrackerRepository
import com.example.domain.calculator.PerformanceCalculator
import com.example.domain.calculator.WeekCalendarHelper
import com.example.domain.model.PerformanceGapItem
import com.example.domain.model.RankedMemberPerformance
import com.example.domain.model.ReportHistoryItem
import com.example.domain.model.SaveStatus
import com.example.domain.model.WeekOption
import com.example.domain.model.WeeklySummaryStats
import com.example.domain.model.WorkDay
import com.example.util.NetworkMonitor
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TrackerUiState(
  val isLoading: Boolean = true,
  val isDarkMode: Boolean = false,
  val isOnline: Boolean = false,
  val saveStatus: SaveStatus = SaveStatus.IDLE,
  val selectedReport: WeeklyReportEntity? = null,
  val periodTitle: String = "",
  val dateRangeLabel: String = "",
  val startDateFormatted: String = "",
  val endDateFormatted: String = "",
  val selectedYear: Int = 2026,
  val selectedMonth: Int = 12,
  val availableYears: List<Int> = (2024..2028).toList(),
  val weeksInSelectedMonth: List<WeekOption> = emptyList(),
  val activeMembers: List<TeamMemberEntity> = emptyList(),
  val rankedMembers: List<RankedMemberPerformance> = emptyList(),
  val topThreePerformers: List<RankedMemberPerformance> = emptyList(),
  val performanceGaps: List<PerformanceGapItem> = emptyList(),
  val summaryStats: WeeklySummaryStats = WeeklySummaryStats(
    totalActiveMembers = 0,
    membersWithRecordedPerformance = 0,
    currentLeaderId = null,
    highestWeeklyAverage = null,
    formattedHighestAverage = "—",
    teamAverage = null,
    formattedTeamAverage = "—",
    recordedDaysCount = 0,
    primaryUserPosition = "—",
    primaryUserAverage = "—",
    primaryUserGap = "—",
  ),
  val reportHistory: List<ReportHistoryItem> = emptyList(),
  val errorMessage: String? = null,
  val infoMessage: String? = null,
  val pendingBackupImport: BackupValidationResult.Valid? = null,
)

class TrackerViewModel(application: Application) : AndroidViewModel(application) {
  private val database = TrackerDatabase.getInstance(application)
  private val repository = TrackerRepository(database.trackerDao())
  private val networkMonitor = NetworkMonitor(application)

  private val _saveStatus = MutableStateFlow(SaveStatus.IDLE)
  private val _errorMessage = MutableStateFlow<String?>(null)
  private val _infoMessage = MutableStateFlow<String?>(null)
  private val _pendingBackupImport = MutableStateFlow<BackupValidationResult.Valid?>(null)

  private data class DbStreams(
    val allMembers: List<TeamMemberEntity>,
    val allReports: List<WeeklyReportEntity>,
    val allMemberships: List<ReportMembershipEntity>,
    val allEntries: List<DailyPerformanceEntity>,
    val selectedReportId: String?,
    val isDarkMode: Boolean,
  )

  private val dbFlow = combine(
    repository.allMembers,
    repository.allReports,
    repository.allMemberships,
    repository.allEntries,
    repository.selectedReportId,
    repository.darkModeSetting,
  ) { values ->
    @Suppress("UNCHECKED_CAST")
    DbStreams(
      allMembers = values[0] as List<TeamMemberEntity>,
      allReports = values[1] as List<WeeklyReportEntity>,
      allMemberships = values[2] as List<ReportMembershipEntity>,
      allEntries = values[3] as List<DailyPerformanceEntity>,
      selectedReportId = values[4] as String?,
      isDarkMode = (values[5] as String?)?.toBooleanStrictOrNull() ?: false,
    )
  }

  val uiState: StateFlow<TrackerUiState> = combine(
    dbFlow,
    networkMonitor.isOnline,
    _saveStatus,
    _errorMessage,
    _infoMessage,
    _pendingBackupImport,
  ) { values ->
    val db = values[0] as DbStreams
    val isOnline = values[1] as Boolean
    val saveStatus = values[2] as SaveStatus
    val errorMsg = values[3] as String?
    val infoMsg = values[4] as String?
    val pendingBackup = values[5] as BackupValidationResult.Valid?

    buildUiState(
      db = db,
      isOnline = isOnline,
      saveStatus = saveStatus,
      errorMessage = errorMsg,
      infoMessage = infoMsg,
      pendingBackupImport = pendingBackup,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = TrackerUiState(isLoading = true),
  )

  init {
    viewModelScope.launch {
      repository.ensureInitialized()
    }
  }

  private fun buildUiState(
    db: DbStreams,
    isOnline: Boolean,
    saveStatus: SaveStatus,
    errorMessage: String?,
    infoMessage: String?,
    pendingBackupImport: BackupValidationResult.Valid?,
  ): TrackerUiState {
    val activeMembers = db.allMembers.filter { it.isActive }
    val memberById = db.allMembers.associateBy { it.id }

    val selectedReport = db.allReports.firstOrNull { it.id == db.selectedReportId }
      ?: db.allReports.firstOrNull()

    if (selectedReport == null) {
      val fallbackWeek = WeekCalendarHelper.getCurrentWeekOption()
      return TrackerUiState(
        isLoading = db.allReports.isEmpty(),
        isDarkMode = db.isDarkMode,
        isOnline = isOnline,
        saveStatus = saveStatus,
        selectedYear = fallbackWeek.year,
        selectedMonth = fallbackWeek.month,
        weeksInSelectedMonth = WeekCalendarHelper.getWeeksForMonth(fallbackWeek.year, fallbackWeek.month),
        activeMembers = activeMembers,
        errorMessage = errorMessage,
        infoMessage = infoMessage,
        pendingBackupImport = pendingBackupImport,
      )
    }

    val membersForSelectedReport = computeReportMembers(
      reportId = selectedReport.id,
      memberships = db.allMemberships,
      entries = db.allEntries,
      memberById = memberById,
    )

    val entriesByMemberForSelected = buildEntriesMapForReport(
      reportId = selectedReport.id,
      allEntries = db.allEntries,
    )

    val rankedMembers = PerformanceCalculator.rankTeamMembers(
      members = membersForSelectedReport,
      entriesByMember = entriesByMemberForSelected,
    )
    val topThree = rankedMembers.filter { it.rank != null && it.rank <= 3 }.take(3)
    val gaps = PerformanceCalculator.calculatePerformanceGaps(rankedMembers)
    val summary = PerformanceCalculator.calculateWeeklySummary(
      rankedMembers = rankedMembers,
      totalActiveMembers = activeMembers.size,
    )

    val history = db.allReports.map { report ->
      val reportMembers = computeReportMembers(
        reportId = report.id,
        memberships = db.allMemberships,
        entries = db.allEntries,
        memberById = memberById,
      )
      val reportEntriesMap = buildEntriesMapForReport(report.id, db.allEntries)
      val reportRanked = PerformanceCalculator.rankTeamMembers(reportMembers, reportEntriesMap)
      val reportSummary = PerformanceCalculator.calculateWeeklySummary(
        rankedMembers = reportRanked,
        totalActiveMembers = reportMembers.size,
      )
      val primaryInReport = reportRanked.firstOrNull { it.isPrimaryUser }
      ReportHistoryItem(
        reportId = report.id,
        year = report.year,
        month = report.month,
        weekNumber = report.weekNumber,
        periodTitle = WeekCalendarHelper.formatPeriodTitle(report.year, report.month, report.weekNumber),
        dateRangeLabel = WeekCalendarHelper.formatDateRange(report.startDateIso, report.endDateIso),
        startDateIso = report.startDateIso,
        endDateIso = report.endDateIso,
        recordedDaysCount = reportSummary.recordedDaysCount,
        leaderCode = reportSummary.currentLeaderId,
        formattedHighestAverage = reportSummary.formattedHighestAverage,
        primaryUserPosition = primaryInReport?.formattedPosition,
        isSelected = report.id == selectedReport.id,
      )
    }

    val yearsSet = ((2024..2028) + db.allReports.map { it.year } + selectedReport.year).distinct().sorted()
    val weeksInMonth = WeekCalendarHelper.getWeeksForMonth(selectedReport.year, selectedReport.month)

    return TrackerUiState(
      isLoading = false,
      isDarkMode = db.isDarkMode,
      isOnline = isOnline,
      saveStatus = saveStatus,
      selectedReport = selectedReport,
      periodTitle = WeekCalendarHelper.formatPeriodTitle(
        selectedReport.year,
        selectedReport.month,
        selectedReport.weekNumber,
      ),
      dateRangeLabel = WeekCalendarHelper.formatDateRange(
        selectedReport.startDateIso,
        selectedReport.endDateIso,
      ),
      startDateFormatted = WeekCalendarHelper.formatFullDateWithDay(selectedReport.startDateIso),
      endDateFormatted = WeekCalendarHelper.formatFullDateWithDay(selectedReport.endDateIso),
      selectedYear = selectedReport.year,
      selectedMonth = selectedReport.month,
      availableYears = yearsSet,
      weeksInSelectedMonth = weeksInMonth,
      activeMembers = activeMembers,
      rankedMembers = rankedMembers,
      topThreePerformers = topThree,
      performanceGaps = gaps,
      summaryStats = summary,
      reportHistory = history,
      errorMessage = errorMessage,
      infoMessage = infoMessage,
      pendingBackupImport = pendingBackupImport,
    )
  }

  private fun computeReportMembers(
    reportId: String,
    memberships: List<ReportMembershipEntity>,
    entries: List<DailyPerformanceEntity>,
    memberById: Map<String, TeamMemberEntity>,
  ): List<TeamMemberEntity> {
    val idsFromMembership = memberships.filter { it.reportId == reportId }.map { it.memberId }
    val idsFromEntries = entries.filter { it.reportId == reportId }.map { it.memberId }
    val combinedIds = (idsFromMembership + idsFromEntries).distinct()
    return combinedIds.mapNotNull { memberById[it] }
  }

  private fun buildEntriesMapForReport(
    reportId: String,
    allEntries: List<DailyPerformanceEntity>,
  ): Map<String, Map<WorkDay, Double?>> {
    val result = mutableMapOf<String, MutableMap<WorkDay, Double?>>()
    allEntries.asSequence()
      .filter { it.reportId == reportId }
      .forEach { entry ->
        val day = WorkDay.fromIndex(entry.dayIndex) ?: return@forEach
        val memberMap = result.getOrPut(entry.memberId) { mutableMapOf() }
        memberMap[day] = entry.percentage
      }
    return result
  }

  fun toggleDarkMode() {
    val next = !uiState.value.isDarkMode
    viewModelScope.launch {
      repository.setDarkMode(next)
    }
  }

  fun selectMonthOrYear(year: Int, month: Int) {
    val weeks = WeekCalendarHelper.getWeeksForMonth(year, month)
    val firstWeek = weeks.firstOrNull() ?: return
    selectOrCreateWeek(firstWeek)
  }

  fun selectOrCreateWeek(weekOption: WeekOption) {
    performAutoSavedWrite {
      repository.selectOrCreateWeek(weekOption)
      ActionResult.Success(Unit)
    }
  }

  fun createNewWeeklyReport(weekOption: WeekOption) {
    viewModelScope.launch {
      _saveStatus.value = SaveStatus.SAVING
      when (val result = repository.createNewWeeklyReport(weekOption)) {
        is ActionResult.Success -> {
          markSaved()
          _infoMessage.value = "Created report for ${weekOption.displayTitle}."
        }
        is ActionResult.Error -> {
          _saveStatus.value = SaveStatus.ERROR
          _errorMessage.value = result.message
        }
      }
    }
  }

  fun selectReportById(reportId: String) {
    performAutoSavedWrite {
      repository.selectReport(reportId)
      ActionResult.Success(Unit)
    }
  }

  fun saveDailyEntry(memberId: String, day: WorkDay, rawInput: String) {
    val reportId = uiState.value.selectedReport?.id ?: return
    val trimmed = rawInput.trim().replace("%", "")
    val parsedValue: Double? = if (trimmed.isEmpty()) {
      null
    } else {
      val num = trimmed.toDoubleOrNull()
      if (num == null || num.isNaN() || num.isInfinite() || num < 0.0 || num > 10000.0) {
        _errorMessage.value = "Please enter a valid percentage between 0 and 10,000 (or leave blank)."
        return
      }
      num
    }

    performAutoSavedWrite {
      repository.saveDailyEntry(reportId, memberId, day, parsedValue)
    }
  }

  fun addTeamMember(rawCode: String) {
    val reportId = uiState.value.selectedReport?.id
    viewModelScope.launch {
      _saveStatus.value = SaveStatus.SAVING
      when (val result = repository.addTeamMember(rawCode, reportId)) {
        is ActionResult.Success -> {
          markSaved()
          _infoMessage.value = "Added ${result.data.memberCode} to active team and current report."
        }
        is ActionResult.Error -> {
          _saveStatus.value = SaveStatus.ERROR
          _errorMessage.value = result.message
        }
      }
    }
  }

  fun editTeamMember(memberId: String, rawNewCode: String) {
    viewModelScope.launch {
      _saveStatus.value = SaveStatus.SAVING
      when (val result = repository.editTeamMemberCode(memberId, rawNewCode)) {
        is ActionResult.Success -> {
          markSaved()
          _infoMessage.value = "Updated team member ID to ${result.data.memberCode}."
        }
        is ActionResult.Error -> {
          _saveStatus.value = SaveStatus.ERROR
          _errorMessage.value = result.message
        }
      }
    }
  }

  fun removeTeamMember(memberId: String) {
    val reportId = uiState.value.selectedReport?.id
    viewModelScope.launch {
      _saveStatus.value = SaveStatus.SAVING
      when (val result = repository.removeTeamMemberFromActive(memberId, reportId)) {
        is ActionResult.Success -> {
          markSaved()
          _infoMessage.value = "Member removed from active team. Historical reports remain intact."
        }
        is ActionResult.Error -> {
          _saveStatus.value = SaveStatus.ERROR
          _errorMessage.value = result.message
        }
      }
    }
  }

  suspend fun exportBackupJson(): String {
    val snapshot = repository.getAllDataSnapshot()
    return BackupManager.serializeToJson(snapshot)
  }

  fun parseBackupJson(json: String) {
    when (val validation = BackupManager.parseAndValidate(json)) {
      is BackupValidationResult.Valid -> {
        _pendingBackupImport.value = validation
      }
      is BackupValidationResult.Invalid -> {
        _errorMessage.value = validation.reason
      }
    }
  }

  fun dismissPendingBackup() {
    _pendingBackupImport.value = null
  }

  fun confirmRestoreBackup(replaceAll: Boolean) {
    val pending = _pendingBackupImport.value ?: return
    _pendingBackupImport.value = null
    viewModelScope.launch {
      _saveStatus.value = SaveStatus.SAVING
      if (replaceAll) {
        repository.restoreReplaceAll(pending.snapshot)
        _infoMessage.value = "Backup restored (${pending.reportsCount} reports, ${pending.membersCount} members)."
      } else {
        repository.restoreMerge(pending.snapshot)
        _infoMessage.value = "Backup merged with existing records (${pending.reportsCount} reports processed)."
      }
      markSaved()
    }
  }

  fun renderCurrentReportBitmap(): Bitmap? {
    val state = uiState.value
    val report = state.selectedReport ?: return null
    return ReportPngExporter.renderReportBitmap(
      periodTitle = state.periodTitle,
      dateRangeLabel = state.dateRangeLabel,
      startDateIso = report.startDateIso,
      endDateIso = report.endDateIso,
      rows = state.rankedMembers,
      summary = state.summaryStats,
    )
  }

  fun buildPngFileName(): String {
    val state = uiState.value
    val report = state.selectedReport ?: return "Weekly_Performance_Report.png"
    val monthName = WeekCalendarHelper.shortMonthName(report.month)
    return "Weekly_Report_${monthName}_${report.year}_Week_${report.weekNumber}.png"
      .replace(" ", "_")
      .lowercase(Locale.US)
  }

  fun showInfoMessage(message: String) {
    _infoMessage.value = message
  }

  fun showErrorMessage(message: String) {
    _errorMessage.value = message
  }

  fun clearError() {
    _errorMessage.value = null
  }

  fun clearInfo() {
    _infoMessage.value = null
  }

  private fun performAutoSavedWrite(block: suspend () -> ActionResult<Unit>) {
    viewModelScope.launch {
      _saveStatus.value = SaveStatus.SAVING
      when (val result = block()) {
        is ActionResult.Success -> markSaved()
        is ActionResult.Error -> {
          _saveStatus.value = SaveStatus.ERROR
          _errorMessage.value = result.message
        }
      }
    }
  }

  private fun markSaved() {
    _saveStatus.value = if (networkMonitor.isOnline.value) {
      SaveStatus.SAVED
    } else {
      SaveStatus.OFFLINE_SAVED
    }
    viewModelScope.launch {
      delay(2500)
      if (_saveStatus.value == SaveStatus.SAVED || _saveStatus.value == SaveStatus.OFFLINE_SAVED) {
        _saveStatus.value = SaveStatus.IDLE
      }
    }
  }

  override fun onCleared() {
    networkMonitor.unregister()
    super.onCleared()
  }
}
