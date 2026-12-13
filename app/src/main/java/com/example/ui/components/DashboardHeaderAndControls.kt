package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.calculator.WeekCalendarHelper
import com.example.domain.model.SaveStatus
import com.example.domain.model.WeekOption
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalTrackerPalette
import com.example.ui.theme.PureWhite

enum class DashboardSection(
  val title: String,
  val navLabel: String,
  val icon: ImageVector,
) {
  LEADERBOARD("Ranking & Report", "Leaderboard", Icons.Rounded.Leaderboard),
  GAPS("Performance Gap", "Gap Analysis", Icons.Rounded.TrendingUp),
  SUMMARY("Weekly Summary", "Summary", Icons.Rounded.Analytics),
  HISTORY("Report History", "History", Icons.Rounded.History),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppTopHeaderBar(
  periodTitle: String,
  dateRangeLabel: String,
  isDarkMode: Boolean,
  isOnline: Boolean,
  saveStatus: SaveStatus,
  currentSection: DashboardSection,
  onToggleDarkMode: () -> Unit,
  onNavigateSection: (DashboardSection) -> Unit,
  onOpenWeekControls: () -> Unit,
  onOpenNewWeekDialog: () -> Unit,
  onOpenTeamManager: () -> Unit,
  onOpenBackupDialog: () -> Unit,
  onDownloadPng: () -> Unit,
) {
  val palette = LocalTrackerPalette.current
  var menuExpanded by remember { mutableStateOf(false) }

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("app_header_bar"),
    shape = RoundedCornerShape(18.dp),
    shadowElevation = 4.dp,
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .background(
          Brush.linearGradient(
            colors = listOf(palette.headerGradientStart, palette.headerGradientEnd),
          ),
        )
        .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Box(
              modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(PureWhite.copy(alpha = 0.16f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.EmojiEvents,
                contentDescription = "Weekly Team Performance Tracker",
                tint = Color(0xFFFCD34D),
                modifier = Modifier.size(22.dp),
              )
            }
            Column {
              Text(
                text = "Team Performance",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = PureWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = if (periodTitle.isNotBlank()) "$periodTitle • $dateRangeLabel" else "Weekly Report",
                style = MaterialTheme.typography.bodySmall,
                color = PureWhite.copy(alpha = 0.82f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("active_period_title"),
              )
            }
          }

          Row(verticalAlignment = Alignment.CenterVertically) {
            // Dark Mode Toggle Button in Header
            IconButton(
              onClick = onToggleDarkMode,
              modifier = Modifier.testTag("dark_mode_toggle_button"),
            ) {
              Icon(
                imageVector = if (isDarkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                contentDescription = if (isDarkMode) "Switch to light mode" else "Switch to dark mode",
                tint = if (isDarkMode) Color(0xFFFCD34D) else PureWhite,
              )
            }

            // Main Menu Button
            Box {
              IconButton(
                onClick = { menuExpanded = true },
                modifier = Modifier.testTag("header_menu_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Menu,
                  contentDescription = "Open navigation and tools menu",
                  tint = PureWhite,
                )
              }

              DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
              ) {
                DashboardSection.entries.forEach { section ->
                  DropdownMenuItem(
                    text = {
                      Text(
                        text = section.title,
                        fontWeight = if (currentSection == section) FontWeight.Bold else FontWeight.Normal,
                      )
                    },
                    leadingIcon = {
                      Icon(
                        imageVector = section.icon,
                        contentDescription = null,
                        tint = if (currentSection == section) palette.accentPrimary else palette.textSecondary,
                      )
                    },
                    onClick = {
                      menuExpanded = false
                      onNavigateSection(section)
                    },
                    modifier = Modifier.testTag("menu_nav_${section.name.lowercase()}"),
                  )
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                DropdownMenuItem(
                  text = { Text("Week & Date Controls") },
                  leadingIcon = { Icon(Icons.Rounded.CalendarMonth, contentDescription = null) },
                  onClick = {
                    menuExpanded = false
                    onOpenWeekControls()
                  },
                  modifier = Modifier.testTag("menu_week_controls"),
                )
                DropdownMenuItem(
                  text = { Text("Create New Week") },
                  leadingIcon = { Icon(Icons.Rounded.AddCircleOutline, contentDescription = null) },
                  onClick = {
                    menuExpanded = false
                    onOpenNewWeekDialog()
                  },
                  modifier = Modifier.testTag("menu_new_week"),
                )
                DropdownMenuItem(
                  text = { Text("Manage Team") },
                  leadingIcon = { Icon(Icons.Rounded.Group, contentDescription = null) },
                  onClick = {
                    menuExpanded = false
                    onOpenTeamManager()
                  },
                  modifier = Modifier.testTag("manage_team_button"),
                )
                DropdownMenuItem(
                  text = { Text("Download PNG Report") },
                  leadingIcon = { Icon(Icons.Rounded.Download, contentDescription = null) },
                  onClick = {
                    menuExpanded = false
                    onDownloadPng()
                  },
                  modifier = Modifier.testTag("menu_download_png"),
                )
                DropdownMenuItem(
                  text = { Text("Backup & Restore") },
                  leadingIcon = { Icon(Icons.Rounded.Backup, contentDescription = null) },
                  onClick = {
                    menuExpanded = false
                    onOpenBackupDialog()
                  },
                  modifier = Modifier.testTag("backup_restore_button"),
                )
              }
            }
          }
        }

        // Compact Status Chips Row
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Surface(
            modifier = Modifier.testTag("network_status_badge"),
            color = if (isOnline) palette.onlineBg else palette.offlineBg,
            shape = RoundedCornerShape(999.dp),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              Icon(
                imageVector = if (isOnline) Icons.Rounded.Wifi else Icons.Rounded.CloudOff,
                contentDescription = if (isOnline) "Online" else "Offline mode",
                tint = if (isOnline) palette.onlineText else palette.offlineText,
                modifier = Modifier.size(13.dp),
              )
              Text(
                text = if (isOnline) "ONLINE" else "OFFLINE MODE – ALL FEATURES AVAILABLE",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (isOnline) palette.onlineText else palette.offlineText,
              )
            }
          }

          val saveLabel = when (saveStatus) {
            SaveStatus.SAVING -> "Saving..."
            SaveStatus.SAVED -> "Saved"
            SaveStatus.OFFLINE_SAVED -> "Offline – Saved locally"
            SaveStatus.ERROR -> "Check input"
            SaveStatus.IDLE -> if (isOnline) "Saved locally" else "Offline – Saved locally"
          }
          Surface(
            modifier = Modifier.testTag("save_status_badge"),
            color = PureWhite.copy(alpha = 0.16f),
            shape = RoundedCornerShape(999.dp),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              Icon(
                imageVector = if (saveStatus == SaveStatus.SAVING) Icons.Rounded.Sync else Icons.Rounded.CheckCircle,
                contentDescription = "Auto-save status",
                tint = PureWhite,
                modifier = Modifier.size(13.dp),
              )
              Text(
                text = saveLabel,
                style = MaterialTheme.typography.labelSmall,
                color = PureWhite,
              )
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CompactWeekActionBar(
  periodTitle: String,
  dateRangeLabel: String,
  onOpenWeekControls: () -> Unit,
  onOpenTeamManager: () -> Unit,
  onDownloadPng: () -> Unit,
) {
  val palette = LocalTrackerPalette.current
  Surface(
    modifier = Modifier.fillMaxWidth(),
    color = palette.cardBg,
    shape = RoundedCornerShape(14.dp),
    border = BorderStroke(1.dp, palette.border),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        modifier = Modifier
          .weight(1f)
          .clip(RoundedCornerShape(10.dp))
          .clickable(
            onClickLabel = "Select reporting week and dates",
            onClick = onOpenWeekControls,
          )
          .padding(vertical = 4.dp, horizontal = 4.dp)
          .testTag("compact_week_selector"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Box(
          modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(palette.accentContainer),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.CalendarMonth,
            contentDescription = "Change week",
            tint = palette.onAccentContainer,
            modifier = Modifier.size(18.dp),
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = periodTitle.ifBlank { "Select Week" },
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = palette.textPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
              imageVector = Icons.Rounded.KeyboardArrowDown,
              contentDescription = null,
              tint = palette.textSecondary,
              modifier = Modifier.size(16.dp),
            )
          }
          Text(
            text = "$dateRangeLabel (Mon – Sat)",
            style = MaterialTheme.typography.labelSmall,
            color = palette.textSecondary,
            modifier = Modifier.testTag("active_date_range"),
          )
        }
      }

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        OutlinedButton(
          onClick = onOpenTeamManager,
          modifier = Modifier.testTag("quick_add_member_button"),
          shape = RoundedCornerShape(10.dp),
        ) {
          Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(5.dp))
          Text("Team")
        }

        Button(
          onClick = onDownloadPng,
          modifier = Modifier.testTag("download_png_button"),
          colors = ButtonDefaults.buttonColors(containerColor = palette.accentPrimary),
          shape = RoundedCornerShape(10.dp),
        ) {
          Icon(
            Icons.Rounded.Download,
            contentDescription = null,
            tint = if (palette.isDark) Color(0xFF022C22) else PureWhite,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(5.dp))
          Text(
            text = "PNG",
            color = if (palette.isDark) Color(0xFF022C22) else PureWhite,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WeekAndDateControlsDialog(
  periodTitle: String,
  dateRangeLabel: String,
  startDateFormatted: String,
  endDateFormatted: String,
  selectedYear: Int,
  selectedMonth: Int,
  availableYears: List<Int>,
  weeksInMonth: List<WeekOption>,
  selectedStartDateIso: String?,
  onSelectYearMonth: (Int, Int) -> Unit,
  onSelectWeek: (WeekOption) -> Unit,
  onOpenNewWeekDialog: () -> Unit,
  onDismiss: () -> Unit,
) {
  val palette = LocalTrackerPalette.current
  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = palette.accentPrimary)
        Text("Week & Date Controls")
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column {
          Text(
            text = periodTitle,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = palette.textPrimary,
          )
          Text(
            text = dateRangeLabel,
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary,
          )
        }

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          MonthDropdownSelector(
            selectedMonth = selectedMonth,
            onSelectMonth = { m -> onSelectYearMonth(selectedYear, m) },
          )
          YearDropdownSelector(
            selectedYear = selectedYear,
            availableYears = availableYears,
            onSelectYear = { y -> onSelectYearMonth(y, selectedMonth) },
          )
          WeekDropdownSelector(
            weeksInMonth = weeksInMonth,
            selectedStartDateIso = selectedStartDateIso,
            onSelectWeek = onSelectWeek,
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Surface(
            modifier = Modifier.weight(1f),
            color = palette.cardElevatedBg,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, palette.border),
          ) {
            Column(modifier = Modifier.padding(10.dp)) {
              Text("STARTING (MON)", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = startDateFormatted.ifBlank { "—" },
                style = MaterialTheme.typography.bodySmall,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary,
                modifier = Modifier.testTag("week_start_date_text"),
              )
            }
          }
          Surface(
            modifier = Modifier.weight(1f),
            color = palette.cardElevatedBg,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, palette.border),
          ) {
            Column(modifier = Modifier.padding(10.dp)) {
              Text("ENDING (SAT)", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = endDateFormatted.ifBlank { "—" },
                style = MaterialTheme.typography.bodySmall,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary,
                modifier = Modifier.testTag("week_end_date_text"),
              )
            }
          }
        }

        OutlinedButton(
          onClick = {
            onDismiss()
            onOpenNewWeekDialog()
          },
          modifier = Modifier
            .fillMaxWidth()
            .testTag("new_weekly_report_button"),
        ) {
          Icon(Icons.Rounded.AddCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Create New Independent Week")
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) {
        Text("Done")
      }
    },
  )
}

@Composable
private fun MonthDropdownSelector(
  selectedMonth: Int,
  onSelectMonth: (Int) -> Unit,
) {
  var expanded by remember { mutableStateOf(false) }
  Box {
    OutlinedButton(
      onClick = { expanded = true },
      modifier = Modifier.testTag("month_selector_button"),
      shape = RoundedCornerShape(8.dp),
    ) {
      Text(
        text = "Month: ${WeekCalendarHelper.monthName(selectedMonth)}",
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(modifier = Modifier.width(4.dp))
      Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Select month", modifier = Modifier.size(18.dp))
    }
    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
      (1..12).forEach { m ->
        DropdownMenuItem(
          text = { Text(WeekCalendarHelper.monthName(m)) },
          onClick = {
            expanded = false
            onSelectMonth(m)
          },
        )
      }
    }
  }
}

@Composable
private fun YearDropdownSelector(
  selectedYear: Int,
  availableYears: List<Int>,
  onSelectYear: (Int) -> Unit,
) {
  var expanded by remember { mutableStateOf(false) }
  Box {
    OutlinedButton(
      onClick = { expanded = true },
      modifier = Modifier.testTag("year_selector_button"),
      shape = RoundedCornerShape(8.dp),
    ) {
      Text("Year: $selectedYear")
      Spacer(modifier = Modifier.width(4.dp))
      Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Select year", modifier = Modifier.size(18.dp))
    }
    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
      availableYears.forEach { y ->
        DropdownMenuItem(
          text = { Text(y.toString()) },
          onClick = {
            expanded = false
            onSelectYear(y)
          },
        )
      }
    }
  }
}

@Composable
private fun WeekDropdownSelector(
  weeksInMonth: List<WeekOption>,
  selectedStartDateIso: String?,
  onSelectWeek: (WeekOption) -> Unit,
) {
  var expanded by remember { mutableStateOf(false) }
  val activeWeek = weeksInMonth.firstOrNull { it.startDateIso == selectedStartDateIso }
    ?: weeksInMonth.firstOrNull()
  val palette = LocalTrackerPalette.current
  Box {
    OutlinedButton(
      onClick = { expanded = true },
      modifier = Modifier.testTag("week_selector_button"),
      shape = RoundedCornerShape(8.dp),
    ) {
      Text(
        text = activeWeek?.let { "Week ${it.weekNumber} (${it.dateRangeLabel})" } ?: "Select Week",
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(modifier = Modifier.width(4.dp))
      Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Select week", modifier = Modifier.size(18.dp))
    }
    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
      weeksInMonth.forEach { week ->
        DropdownMenuItem(
          text = {
            Column {
              Text(week.displayTitle, fontWeight = FontWeight.SemiBold)
              Text(week.dateRangeLabel, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
            }
          },
          onClick = {
            expanded = false
            onSelectWeek(week)
          },
        )
      }
    }
  }
}
