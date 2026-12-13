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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.ReportHistoryItem
import com.example.domain.model.WeeklySummaryStats
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalTrackerPalette
import com.example.ui.theme.PureWhite

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WeeklySummarySection(
  summary: WeeklySummaryStats,
  onOpenTeamManager: () -> Unit,
  onOpenBackupDialog: () -> Unit,
  onDownloadPng: () -> Unit,
) {
  val palette = LocalTrackerPalette.current

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("weekly_summary_section"),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.Analytics,
        contentDescription = null,
        tint = palette.accentPrimary,
        modifier = Modifier.size(22.dp),
      )
      Text(
        text = "WEEKLY PERFORMANCE SUMMARY",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = palette.textPrimary,
      )
    }

    FlowRow(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      SummaryMetricCard(
        label = "Active Team",
        value = summary.totalActiveMembers.toString(),
        icon = Icons.Rounded.Groups,
        testTag = "summary_active_members",
      )
      SummaryMetricCard(
        label = "Recorded Members",
        value = summary.membersWithRecordedPerformance.toString(),
        icon = Icons.Rounded.CheckCircleOutline,
        testTag = "summary_recorded_members",
      )
      SummaryMetricCard(
        label = "Current 1st Place",
        value = summary.currentLeaderId ?: "—",
        icon = Icons.Rounded.EmojiEvents,
        testTag = "summary_leader_id",
      )
      SummaryMetricCard(
        label = "Highest Weekly Avg",
        value = summary.formattedHighestAverage,
        icon = Icons.Rounded.Leaderboard,
        testTag = "summary_highest_avg",
        isMono = true,
      )
      SummaryMetricCard(
        label = "Team Average",
        value = summary.formattedTeamAverage,
        icon = Icons.Rounded.Insights,
        testTag = "summary_team_avg",
        isMono = true,
      )
      SummaryMetricCard(
        label = "Days Recorded",
        value = "${summary.recordedDaysCount} / 6",
        icon = Icons.Rounded.CalendarToday,
        testTag = "summary_days_recorded",
        isMono = true,
      )
      SummaryMetricCard(
        label = "PAT1960 Position",
        value = "${summary.primaryUserPosition} (${summary.primaryUserAverage})",
        icon = Icons.Rounded.Star,
        testTag = "summary_pat_position",
        isHighlighted = true,
      )
    }

    // Tools & Data Actions Card
    Card(
      modifier = Modifier.fillMaxWidth(),
      colors = CardDefaults.cardColors(containerColor = palette.cardBg),
      shape = RoundedCornerShape(14.dp),
      border = BorderStroke(1.dp, palette.border),
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = "TEAM & DATA ACTIONS",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = palette.textPrimary,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(onClick = onOpenTeamManager) {
            Icon(Icons.Rounded.Group, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Manage Team")
          }
          OutlinedButton(onClick = onOpenBackupDialog) {
            Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Backup & Restore")
          }
          Button(
            onClick = onDownloadPng,
            colors = ButtonDefaults.buttonColors(containerColor = palette.accentPrimary),
          ) {
            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("DOWNLOAD PNG")
          }
        }
      }
    }
  }
}

@Composable
private fun SummaryMetricCard(
  label: String,
  value: String,
  icon: ImageVector,
  testTag: String,
  isMono: Boolean = false,
  isHighlighted: Boolean = false,
) {
  val palette = LocalTrackerPalette.current
  Surface(
    modifier = Modifier
      .widthIn(min = 156.dp)
      .testTag(testTag),
    color = if (isHighlighted) palette.patBg else palette.cardBg,
    shape = RoundedCornerShape(14.dp),
    border = BorderStroke(1.dp, if (isHighlighted) palette.patBorder else palette.border),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(
        modifier = Modifier
          .size(34.dp)
          .clip(CircleShape)
          .background(if (isHighlighted) palette.patBadgeBg.copy(alpha = 0.16f) else palette.accentContainer),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = if (isHighlighted) palette.patBorder else palette.onAccentContainer,
          modifier = Modifier.size(18.dp),
        )
      }
      Column {
        Text(
          text = label.uppercase(),
          style = MaterialTheme.typography.labelSmall,
          color = if (isHighlighted) palette.patText else palette.textSecondary,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = value,
          style = MaterialTheme.typography.titleMedium,
          fontFamily = if (isMono) JetBrainsMonoFamily else MaterialTheme.typography.titleMedium.fontFamily,
          fontWeight = FontWeight.Bold,
          color = if (isHighlighted) palette.patText else palette.textPrimary,
        )
      }
    }
  }
}

@Composable
fun WeeklyReportHistorySection(
  historyItems: List<ReportHistoryItem>,
  onOpenReport: (String) -> Unit,
  onOpenNewWeekDialog: () -> Unit,
  onOpenWeekControls: () -> Unit,
) {
  val palette = LocalTrackerPalette.current

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("weekly_history_section"),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.History,
          contentDescription = "Weekly report history",
          tint = palette.accentPrimary,
          modifier = Modifier.size(22.dp),
        )
        Text(
          text = "WEEKLY REPORT HISTORY",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = palette.textPrimary,
        )
      }

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = onOpenWeekControls) {
          Text("Browse Dates")
        }
        Button(
          onClick = onOpenNewWeekDialog,
          colors = ButtonDefaults.buttonColors(containerColor = palette.accentPrimary),
        ) {
          Icon(Icons.Rounded.AddCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("New Week")
        }
      }
    }

    if (historyItems.isEmpty()) {
      Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = palette.cardBg),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, palette.border),
      ) {
        Text(
          text = "Saved weekly reports will appear here.",
          style = MaterialTheme.typography.bodyMedium,
          color = palette.textSecondary,
          modifier = Modifier.padding(16.dp),
        )
      }
    } else {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        historyItems.forEach { item ->
          HistoryReportCard(
            item = item,
            onClick = { onOpenReport(item.reportId) },
          )
        }
      }
    }
  }
}

@Composable
private fun HistoryReportCard(
  item: ReportHistoryItem,
  onClick: () -> Unit,
) {
  val palette = LocalTrackerPalette.current
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(
        onClickLabel = "Open ${item.periodTitle}",
        onClick = onClick,
      )
      .testTag("history_card_${item.startDateIso}"),
    colors = CardDefaults.cardColors(
      containerColor = if (item.isSelected) palette.accentContainer.copy(alpha = 0.45f) else palette.cardBg,
    ),
    shape = RoundedCornerShape(14.dp),
    border = BorderStroke(
      width = if (item.isSelected) 1.5.dp else 1.dp,
      color = if (item.isSelected) palette.accentPrimary else palette.border,
    ),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = item.periodTitle,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = palette.textPrimary,
          )
          Text(
            text = item.dateRangeLabel,
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary,
          )
        }

        Surface(
          color = if (item.isSelected) palette.accentPrimary else palette.cardElevatedBg,
          shape = RoundedCornerShape(999.dp),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            if (!item.isSelected) {
              Icon(
                imageVector = Icons.Rounded.OpenInNew,
                contentDescription = "Open report",
                tint = palette.textSecondary,
                modifier = Modifier.size(13.dp),
              )
            }
            Text(
              text = if (item.isSelected) "Active" else "Open & Edit",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = if (item.isSelected) PureWhite else palette.textSecondary,
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("DAYS RECORDED", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
          Text(
            text = "${item.recordedDaysCount} / 6",
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.SemiBold,
            color = palette.textPrimary,
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text("TOP PERFORMER", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
          Text(
            text = if (item.leaderCode != null) "${item.leaderCode} (${item.formattedHighestAverage})" else "—",
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.SemiBold,
            color = palette.textPrimary,
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text("PAT1960", style = MaterialTheme.typography.labelSmall, color = palette.patText)
          Text(
            text = item.primaryUserPosition ?: "Not in week",
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            color = palette.patText,
          )
        }
      }
    }
  }
}
