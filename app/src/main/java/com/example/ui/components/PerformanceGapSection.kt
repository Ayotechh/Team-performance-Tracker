package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.PerformanceGapItem
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalTrackerPalette
import com.example.ui.theme.PureWhite

@Composable
fun PerformanceGapSection(
  gaps: List<PerformanceGapItem>,
  currentLeaderId: String?,
  formattedHighestAverage: String,
) {
  val palette = LocalTrackerPalette.current

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("performance_gap_section"),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.TrendingUp,
        contentDescription = null,
        tint = palette.accentPrimary,
        modifier = Modifier.size(22.dp),
      )
      Text(
        text = "PERFORMANCE GAP – HOW FAR ARE YOU FROM FIRST PLACE?",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = palette.textPrimary,
      )
    }

    // Current Leader Banner
    Surface(
      modifier = Modifier.fillMaxWidth(),
      color = if (currentLeaderId != null) palette.goldBg else palette.cardBg,
      shape = RoundedCornerShape(14.dp),
      border = BorderStroke(1.dp, if (currentLeaderId != null) palette.goldBorder else palette.border),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.EmojiEvents,
          contentDescription = "Current leader",
          tint = palette.goldText,
          modifier = Modifier.size(22.dp),
        )
        Text(
          text = if (currentLeaderId != null) {
            "Current leader: $currentLeaderId – $formattedHighestAverage"
          } else {
            "Current leader: Awaiting first recorded daily performance"
          },
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = if (currentLeaderId != null) palette.goldText else palette.textSecondary,
          modifier = Modifier.testTag("gap_leader_banner"),
        )
      }
    }

    Card(
      modifier = Modifier.fillMaxWidth(),
      colors = CardDefaults.cardColors(containerColor = palette.cardBg),
      shape = RoundedCornerShape(14.dp),
      border = BorderStroke(1.dp, palette.border),
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        gaps.forEachIndexed { index, item ->
          if (index > 0) {
            HorizontalDivider(color = palette.border.copy(alpha = 0.7f))
          }
          PerformanceGapRow(item = item)
        }
      }
    }
  }
}

@Composable
private fun PerformanceGapRow(item: PerformanceGapItem) {
  val palette = LocalTrackerPalette.current
  val bgColor = if (item.isPrimaryUser) palette.patBg else palette.cardBg
  Surface(
    color = bgColor,
    modifier = Modifier
      .fillMaxWidth()
      .testTag("gap_row_${item.memberCode}"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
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
          Surface(
            color = if (item.rank == 1) palette.goldBadgeBg else palette.cardElevatedBg,
            shape = RoundedCornerShape(6.dp),
            border = if (item.rank == 1) BorderStroke(1.dp, palette.goldBorder) else BorderStroke(1.dp, palette.border),
          ) {
            Text(
              text = item.formattedPosition,
              style = MaterialTheme.typography.labelLarge,
              fontFamily = JetBrainsMonoFamily,
              fontWeight = FontWeight.Bold,
              color = if (item.rank == 1) palette.goldText else palette.textPrimary,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }

          Text(
            text = item.memberCode,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (item.isPrimaryUser) palette.patText else palette.textPrimary,
          )

          if (item.isPrimaryUser) {
            Surface(
              color = palette.patBadgeBg,
              shape = RoundedCornerShape(999.dp),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Star,
                  contentDescription = "PAT1960 primary user",
                  tint = PureWhite,
                  modifier = Modifier.size(11.dp),
                )
                Text(
                  text = "YOU",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = PureWhite,
                )
              }
            }
          }
        }

        Column(horizontalAlignment = Alignment.End) {
          Text(
            text = "Avg: ${item.formattedMemberAverage}  (Leader: ${item.formattedLeaderAverage})",
            style = MaterialTheme.typography.labelMedium,
            fontFamily = JetBrainsMonoFamily,
            color = palette.textSecondary,
          )
          Spacer(modifier = Modifier.height(2.dp))
          Surface(
            color = if (item.rank == 1) palette.accentContainer else palette.cardElevatedBg,
            shape = RoundedCornerShape(6.dp),
            border = if (item.isPrimaryUser) BorderStroke(1.dp, palette.patBorder.copy(alpha = 0.6f)) else null,
          ) {
            Text(
              text = item.formattedGap,
              style = MaterialTheme.typography.labelLarge,
              fontFamily = JetBrainsMonoFamily,
              fontWeight = FontWeight.Bold,
              color = if (item.rank == 1) palette.onAccentContainer else palette.textPrimary,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
          }
        }
      }

      Text(
        text = item.message,
        style = MaterialTheme.typography.bodyMedium,
        color = palette.textPrimary,
      )

      item.nextDayProjection?.let { projection ->
        Surface(
          color = palette.cardElevatedBg,
          shape = RoundedCornerShape(8.dp),
          border = BorderStroke(1.dp, palette.border),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.AutoGraph,
              contentDescription = "Next-day projection",
              tint = palette.accentPrimary,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = projection.label,
              style = MaterialTheme.typography.labelMedium,
              color = palette.textSecondary,
            )
          }
        }
      }
    }
  }
}
