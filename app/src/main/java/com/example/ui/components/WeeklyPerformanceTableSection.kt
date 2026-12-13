package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TableChart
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.model.DailyCellTone
import com.example.domain.model.RankedMemberPerformance
import com.example.domain.model.WorkDay
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalTrackerPalette
import com.example.ui.theme.TrackerPalette

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WeeklyPerformanceTableSection(
  rankedMembers: List<RankedMemberPerformance>,
  onCellClick: (RankedMemberPerformance, WorkDay) -> Unit,
  onQuickAddMember: () -> Unit,
) {
  val palette = LocalTrackerPalette.current

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("weekly_table_section"),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.TableChart,
          contentDescription = null,
          tint = palette.accentPrimary,
          modifier = Modifier.size(20.dp),
        )
        Column {
          Text(
            text = "WEEKLY PERFORMANCE TABLE",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = palette.textPrimary,
          )
          Text(
            text = "Tap any Monday–Saturday cell to enter or edit scores",
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary,
          )
        }
      }
      Spacer(modifier = Modifier.width(8.dp))
      OutlinedButton(
        onClick = onQuickAddMember,
        shape = RoundedCornerShape(10.dp),
      ) {
        Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Add ID")
      }
    }

    // Dynamic Color Legend
    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      LegendChip("Daily 1st", palette.cellDarkGreenBg, palette.cellDarkGreenText, palette.border)
      LegendChip("Daily 2nd", palette.cellLightGreenBg, palette.cellLightGreenText, palette.border)
      LegendChip("< 100%", palette.cellLightRedBg, palette.cellLightRedText, palette.border)
      LegendChip("< 80% Low", palette.cellStrongRedBg, palette.cellStrongRedText, palette.border)
    }

    Card(
      modifier = Modifier.fillMaxWidth(),
      colors = CardDefaults.cardColors(containerColor = palette.cardBg),
      shape = RoundedCornerShape(14.dp),
      border = BorderStroke(1.5.dp, palette.strongBorder),
    ) {
      val scrollState = rememberScrollState()
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(scrollState),
      ) {
        // Table Header Row (9 columns)
        Row(
          modifier = Modifier
            .height(IntrinsicSize.Min)
            .background(palette.tableHeaderBg),
        ) {
          HeaderCell("POSITION", 84.dp, palette.tableHeaderText, palette.border)
          HeaderCell("ID NO.", 132.dp, palette.tableHeaderText, palette.border)
          WorkDay.entries.forEach { day ->
            HeaderCell(day.fullName.uppercase(), 108.dp, palette.tableHeaderText, palette.border)
          }
          HeaderCell("TOTAL / AVG", 118.dp, palette.tableHeaderText, palette.border)
        }

        if (rankedMembers.isEmpty()) {
          Box(
            modifier = Modifier
              .width(982.dp)
              .padding(24.dp),
            contentAlignment = Alignment.CenterStart,
          ) {
            Text(
              text = "No team members in this report yet. Tap \"Add ID\" to add team members.",
              style = MaterialTheme.typography.bodyMedium,
              color = palette.textSecondary,
            )
          }
        } else {
          rankedMembers.forEachIndexed { idx, row ->
            val rowBaseBg = when {
              row.isPrimaryUser -> palette.patBg
              idx % 2 == 1 -> palette.cellBlankAltBg
              else -> palette.cellBlankBg
            }
            Row(
              modifier = Modifier
                .height(IntrinsicSize.Min)
                .testTag("table_row_${row.memberCode}"),
            ) {
              // 1. POSITION
              Box(
                modifier = Modifier
                  .width(84.dp)
                  .fillMaxHeight()
                  .background(rowBaseBg)
                  .border(0.5.dp, palette.border),
                contentAlignment = Alignment.Center,
              ) {
                if (row.isPrimaryUser) {
                  Box(
                    modifier = Modifier
                      .align(Alignment.CenterStart)
                      .width(4.dp)
                      .fillMaxHeight()
                      .background(palette.patBorder),
                  )
                }
                Text(
                  text = row.formattedPosition,
                  style = MaterialTheme.typography.labelLarge,
                  fontFamily = JetBrainsMonoFamily,
                  fontWeight = FontWeight.Bold,
                  color = if (row.rank == 1) palette.goldText else palette.textPrimary,
                  modifier = Modifier.padding(vertical = 14.dp, horizontal = 6.dp),
                )
              }

              // 2. ID NO.
              Row(
                modifier = Modifier
                  .width(132.dp)
                  .fillMaxHeight()
                  .background(rowBaseBg)
                  .border(0.5.dp, palette.border)
                  .padding(horizontal = 8.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
              ) {
                Text(
                  text = row.memberCode,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = if (row.isPrimaryUser) palette.patText else palette.textPrimary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                if (row.isPrimaryUser) {
                  Spacer(modifier = Modifier.width(4.dp))
                  Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = "Primary user PAT1960",
                    tint = palette.patBorder,
                    modifier = Modifier.size(14.dp),
                  )
                }
              }

              // 3..8. MON..SAT
              WorkDay.entries.forEach { day ->
                val cell = row.cells[day]
                val tone = cell?.tone ?: DailyCellTone.BLANK
                val (cellBg, cellFg) = resolveCellColors(tone, rowBaseBg, palette)

                Box(
                  modifier = Modifier
                    .width(108.dp)
                    .fillMaxHeight()
                    .background(cellBg)
                    .border(0.5.dp, palette.border)
                    .clickable(
                      onClickLabel = "Edit ${day.fullName} percentage for ${row.memberCode}",
                      onClick = { onCellClick(row, day) },
                    )
                    .testTag("cell_${row.memberCode}_${day.shortName}"),
                  contentAlignment = Alignment.Center,
                ) {
                  if (cell != null && cell.formattedValue.isNotEmpty()) {
                    Text(
                      text = cell.formattedValue,
                      style = MaterialTheme.typography.bodyMedium,
                      fontFamily = JetBrainsMonoFamily,
                      fontWeight = FontWeight.Bold,
                      color = cellFg,
                      textAlign = TextAlign.Center,
                      modifier = Modifier.padding(vertical = 14.dp, horizontal = 4.dp),
                    )
                  } else {
                    Icon(
                      imageVector = Icons.Rounded.Add,
                      contentDescription = "Add ${day.fullName} score for ${row.memberCode}",
                      tint = palette.strongBorder,
                      modifier = Modifier
                        .padding(vertical = 14.dp)
                        .size(16.dp),
                    )
                  }
                }
              }

              // 9. TOTAL / AVERAGE
              Box(
                modifier = Modifier
                  .width(118.dp)
                  .fillMaxHeight()
                  .background(if (row.isPrimaryUser) palette.patBg else palette.totalCellBg)
                  .border(0.5.dp, palette.border)
                  .testTag("total_cell_${row.memberCode}"),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = row.formattedAverage,
                  style = MaterialTheme.typography.bodyMedium,
                  fontFamily = JetBrainsMonoFamily,
                  fontWeight = FontWeight.Bold,
                  color = if (row.isPrimaryUser) palette.patText else palette.textPrimary,
                  textAlign = TextAlign.Center,
                  modifier = Modifier.padding(vertical = 14.dp, horizontal = 6.dp),
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun HeaderCell(
  title: String,
  width: Dp,
  textColor: Color,
  borderColor: Color,
) {
  Box(
    modifier = Modifier
      .width(width)
      .fillMaxHeight()
      .border(0.5.dp, borderColor.copy(alpha = 0.35f))
      .padding(horizontal = 6.dp, vertical = 12.dp),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = title,
      style = MaterialTheme.typography.labelMedium,
      fontWeight = FontWeight.Bold,
      color = textColor,
      textAlign = TextAlign.Center,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun LegendChip(
  label: String,
  bgColor: Color,
  textColor: Color,
  borderColor: Color,
) {
  Surface(
    color = bgColor,
    shape = RoundedCornerShape(6.dp),
    border = BorderStroke(0.5.dp, borderColor),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.SemiBold,
      color = textColor,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
    )
  }
}

private fun resolveCellColors(
  tone: DailyCellTone,
  blankFallback: Color,
  palette: TrackerPalette,
): Pair<Color, Color> {
  return when (tone) {
    DailyCellTone.DARK_GREEN -> palette.cellDarkGreenBg to palette.cellDarkGreenText
    DailyCellTone.LIGHT_GREEN -> palette.cellLightGreenBg to palette.cellLightGreenText
    DailyCellTone.LIGHT_RED -> palette.cellLightRedBg to palette.cellLightRedText
    DailyCellTone.STRONG_RED -> palette.cellStrongRedBg to palette.cellStrongRedText
    DailyCellTone.NEUTRAL -> palette.cellNeutralBg to palette.cellNeutralText
    DailyCellTone.BLANK -> blankFallback to palette.textSecondary
  }
}
