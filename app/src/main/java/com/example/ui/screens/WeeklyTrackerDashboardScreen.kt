package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.RankedMemberPerformance
import com.example.domain.model.WorkDay
import com.example.ui.components.AppTopHeaderBar
import com.example.ui.components.BackupAndRestoreDialog
import com.example.ui.components.CompactWeekActionBar
import com.example.ui.components.ConfirmBackupRestoreDialog
import com.example.ui.components.DailyEntryDialog
import com.example.ui.components.DashboardSection
import com.example.ui.components.NewWeeklyReportDialog
import com.example.ui.components.PerformanceGapSection
import com.example.ui.components.PngExportPreviewDialog
import com.example.ui.components.TeamManagementDialog
import com.example.ui.components.TopPerformersSection
import com.example.ui.components.WeekAndDateControlsDialog
import com.example.ui.components.WeeklyPerformanceTableSection
import com.example.ui.components.WeeklyReportHistorySection
import com.example.ui.components.WeeklySummarySection
import com.example.ui.theme.LocalTrackerPalette
import com.example.ui.viewmodel.TrackerUiState
import com.example.ui.viewmodel.TrackerViewModel

@Composable
fun WeeklyTrackerDashboardScreen(
  uiState: TrackerUiState,
  viewModel: TrackerViewModel,
  onExportJsonBackup: () -> Unit,
  onImportJsonBackup: () -> Unit,
  onDownloadPng: () -> Pair<Bitmap, String?>?,
  onSavePngCopyAs: (Bitmap) -> Unit,
  onSharePng: (Bitmap) -> Unit,
) {
  val palette = LocalTrackerPalette.current
  val snackbarHostState = remember { SnackbarHostState() }

  var currentSection by rememberSaveable { mutableStateOf(DashboardSection.LEADERBOARD) }
  var editingCell by remember { mutableStateOf<Pair<RankedMemberPerformance, WorkDay>?>(null) }
  var showWeekControlsDialog by remember { mutableStateOf(false) }
  var showTeamManager by remember { mutableStateOf(false) }
  var showNewWeekDialog by remember { mutableStateOf(false) }
  var showBackupDialog by remember { mutableStateOf(false) }
  var exportedPngState by remember { mutableStateOf<Pair<Bitmap, String?>?>(null) }

  BackHandler(enabled = currentSection != DashboardSection.LEADERBOARD) {
    currentSection = DashboardSection.LEADERBOARD
  }

  LaunchedEffect(uiState.errorMessage) {
    uiState.errorMessage?.let { msg ->
      snackbarHostState.showSnackbar(msg)
      viewModel.clearError()
    }
  }

  LaunchedEffect(uiState.infoMessage) {
    uiState.infoMessage?.let { msg ->
      snackbarHostState.showSnackbar(msg)
      viewModel.clearInfo()
    }
  }

  fun triggerPngDownload() {
    val result = onDownloadPng()
    if (result != null) {
      exportedPngState = result
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useNavigationRail = maxWidth >= 680.dp
    val isCompactContent = maxWidth < 680.dp

    Scaffold(
      containerColor = palette.canvasBg,
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      bottomBar = {
        if (!useNavigationRail && !uiState.isLoading) {
          NavigationBar(
            containerColor = palette.cardBg,
            tonalElevation = 4.dp,
          ) {
            DashboardSection.entries.forEach { section ->
              NavigationBarItem(
                selected = currentSection == section,
                onClick = { currentSection = section },
                icon = {
                  Icon(
                    imageVector = section.icon,
                    contentDescription = section.navLabel,
                  )
                },
                label = {
                  Text(
                    text = section.navLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                },
                modifier = Modifier.testTag("bottom_nav_${section.name.lowercase()}"),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      if (uiState.isLoading) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
          contentAlignment = Alignment.Center,
        ) {
          CircularProgressIndicator()
        }
        return@Scaffold
      }

      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
      ) {
        if (useNavigationRail) {
          NavigationRail(
            containerColor = palette.cardBg,
            modifier = Modifier.fillMaxHeight(),
          ) {
            DashboardSection.entries.forEach { section ->
              NavigationRailItem(
                selected = currentSection == section,
                onClick = { currentSection = section },
                icon = {
                  Icon(
                    imageVector = section.icon,
                    contentDescription = section.navLabel,
                  )
                },
                label = { Text(section.navLabel) },
                modifier = Modifier.testTag("rail_nav_${section.name.lowercase()}"),
              )
            }
          }
        }

        Box(
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight(),
          contentAlignment = Alignment.TopCenter,
        ) {
          val horizontalPadding = if (isCompactContent) 14.dp else 24.dp

          LazyColumn(
            modifier = Modifier
              .fillMaxSize()
              .widthIn(max = 1200.dp),
            contentPadding = PaddingValues(
              start = horizontalPadding,
              end = horizontalPadding,
              top = 12.dp,
              bottom = 28.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
          ) {
            // Persistent Top App Header with Dark Mode Toggle & Navigation/Tools Menu
            item(key = "app_top_header") {
              AppTopHeaderBar(
                periodTitle = uiState.periodTitle,
                dateRangeLabel = uiState.dateRangeLabel,
                isDarkMode = uiState.isDarkMode,
                isOnline = uiState.isOnline,
                saveStatus = uiState.saveStatus,
                currentSection = currentSection,
                onToggleDarkMode = { viewModel.toggleDarkMode() },
                onNavigateSection = { currentSection = it },
                onOpenWeekControls = { showWeekControlsDialog = true },
                onOpenNewWeekDialog = { showNewWeekDialog = true },
                onOpenTeamManager = { showTeamManager = true },
                onOpenBackupDialog = { showBackupDialog = true },
                onDownloadPng = { triggerPngDownload() },
              )
            }

            // Focused Single-Section Body (No crowded single-page stack)
            item(key = "active_section_${currentSection.name}") {
              Crossfade(
                targetState = currentSection,
                label = "section_crossfade",
              ) { section ->
                when (section) {
                  DashboardSection.LEADERBOARD -> {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                      CompactWeekActionBar(
                        periodTitle = uiState.periodTitle,
                        dateRangeLabel = uiState.dateRangeLabel,
                        onOpenWeekControls = { showWeekControlsDialog = true },
                        onOpenTeamManager = { showTeamManager = true },
                        onDownloadPng = { triggerPngDownload() },
                      )
                      TopPerformersSection(
                        topPerformers = uiState.topThreePerformers,
                        isCompactWidth = isCompactContent,
                      )
                      WeeklyPerformanceTableSection(
                        rankedMembers = uiState.rankedMembers,
                        onCellClick = { member, day -> editingCell = member to day },
                        onQuickAddMember = { showTeamManager = true },
                      )
                    }
                  }

                  DashboardSection.GAPS -> {
                    PerformanceGapSection(
                      gaps = uiState.performanceGaps,
                      currentLeaderId = uiState.summaryStats.currentLeaderId,
                      formattedHighestAverage = uiState.summaryStats.formattedHighestAverage,
                    )
                  }

                  DashboardSection.SUMMARY -> {
                    WeeklySummarySection(
                      summary = uiState.summaryStats,
                      onOpenTeamManager = { showTeamManager = true },
                      onOpenBackupDialog = { showBackupDialog = true },
                      onDownloadPng = { triggerPngDownload() },
                    )
                  }

                  DashboardSection.HISTORY -> {
                    WeeklyReportHistorySection(
                      historyItems = uiState.reportHistory,
                      onOpenReport = { reportId ->
                        viewModel.selectReportById(reportId)
                        currentSection = DashboardSection.LEADERBOARD
                      },
                      onOpenNewWeekDialog = { showNewWeekDialog = true },
                      onOpenWeekControls = { showWeekControlsDialog = true },
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  if (showWeekControlsDialog) {
    WeekAndDateControlsDialog(
      periodTitle = uiState.periodTitle,
      dateRangeLabel = uiState.dateRangeLabel,
      startDateFormatted = uiState.startDateFormatted,
      endDateFormatted = uiState.endDateFormatted,
      selectedYear = uiState.selectedYear,
      selectedMonth = uiState.selectedMonth,
      availableYears = uiState.availableYears,
      weeksInMonth = uiState.weeksInSelectedMonth,
      selectedStartDateIso = uiState.selectedReport?.startDateIso,
      onSelectYearMonth = { y, m -> viewModel.selectMonthOrYear(y, m) },
      onSelectWeek = { week -> viewModel.selectOrCreateWeek(week) },
      onOpenNewWeekDialog = { showNewWeekDialog = true },
      onDismiss = { showWeekControlsDialog = false },
    )
  }

  editingCell?.let { (member, day) ->
    DailyEntryDialog(
      member = member,
      day = day,
      onSave = { rawInput ->
        viewModel.saveDailyEntry(member.memberId, day, rawInput)
        editingCell = null
      },
      onDismiss = { editingCell = null },
    )
  }

  if (showTeamManager) {
    TeamManagementDialog(
      activeMembers = uiState.activeMembers,
      onAddMember = { code -> viewModel.addTeamMember(code) },
      onEditMember = { id, newCode -> viewModel.editTeamMember(id, newCode) },
      onRemoveMember = { id -> viewModel.removeTeamMember(id) },
      onDismiss = { showTeamManager = false },
    )
  }

  if (showNewWeekDialog) {
    val existingDates = remember(uiState.reportHistory) {
      uiState.reportHistory.map { it.startDateIso }.toSet()
    }
    NewWeeklyReportDialog(
      initialYear = uiState.selectedYear,
      initialMonth = uiState.selectedMonth,
      availableYears = uiState.availableYears,
      existingStartDates = existingDates,
      onCreateWeek = { week ->
        viewModel.createNewWeeklyReport(week)
        showNewWeekDialog = false
      },
      onDismiss = { showNewWeekDialog = false },
    )
  }

  if (showBackupDialog) {
    BackupAndRestoreDialog(
      onExportJson = {
        showBackupDialog = false
        onExportJsonBackup()
      },
      onImportJson = {
        showBackupDialog = false
        onImportJsonBackup()
      },
      onDismiss = { showBackupDialog = false },
    )
  }

  uiState.pendingBackupImport?.let { validBackup ->
    ConfirmBackupRestoreDialog(
      validation = validBackup,
      onReplaceAll = { viewModel.confirmRestoreBackup(replaceAll = true) },
      onMerge = { viewModel.confirmRestoreBackup(replaceAll = false) },
      onCancel = { viewModel.dismissPendingBackup() },
    )
  }

  exportedPngState?.let { (bitmap, savedLocation) ->
    PngExportPreviewDialog(
      bitmap = bitmap,
      savedLocationLabel = savedLocation,
      onSaveCopyAs = { onSavePngCopyAs(bitmap) },
      onSharePng = { onSharePng(bitmap) },
      onDismiss = { exportedPngState = null },
    )
  }
}
