package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.RankedMemberPerformance
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalTrackerPalette
import com.example.ui.theme.PureWhite

@Composable
fun TopPerformersSection(
  topPerformers: List<RankedMemberPerformance>,
  isCompactWidth: Boolean,
) {
  val palette = LocalTrackerPalette.current

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("top_performers_section"),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.EmojiEvents,
        contentDescription = null,
        tint = palette.goldBorder,
        modifier = Modifier.size(20.dp),
      )
      Text(
        text = "TOP PERFORMERS",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = palette.textPrimary,
      )
    }

    if (topPerformers.isEmpty()) {
      Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = palette.cardBg),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, palette.border),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.EmojiEvents,
            contentDescription = "Leaderboard empty",
            tint = palette.goldBorder,
            modifier = Modifier.size(28.dp),
          )
          Column {
            Text(
              text = "No ranked performers yet",
              style = MaterialTheme.typography.titleSmall,
              color = palette.textPrimary,
            )
            Text(
              text = "Tap any Monday–Saturday cell in the table below to enter percentages and see live rankings.",
              style = MaterialTheme.typography.bodyMedium,
              color = palette.textSecondary,
            )
          }
        }
      }
    } else if (isCompactWidth) {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        topPerformers.forEachIndexed { idx, performer ->
          PodiumCard(
            performer = performer,
            slotIndex = idx,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }
    } else {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        topPerformers.forEachIndexed { idx, performer ->
          PodiumCard(
            performer = performer,
            slotIndex = idx,
            modifier = Modifier.weight(1f),
          )
        }
      }
    }
  }
}

private data class PodiumPalette(
  val bg: Color,
  val border: Color,
  val badgeBg: Color,
  val text: Color,
  val icon: ImageVector,
  val rankLabel: String,
)

@Composable
private fun PodiumCard(
  performer: RankedMemberPerformance,
  slotIndex: Int,
  modifier: Modifier = Modifier,
) {
  val themePalette = LocalTrackerPalette.current
  val effectiveRank = performer.rank ?: (slotIndex + 1)
  val podium = when (effectiveRank) {
    1 -> PodiumPalette(
      bg = themePalette.goldBg,
      border = themePalette.goldBorder,
      badgeBg = themePalette.goldBadgeBg,
      text = themePalette.goldText,
      icon = Icons.Rounded.EmojiEvents,
      rankLabel = if (performer.isTied) "1st Place (Tied)" else "First Place",
    )
    2 -> PodiumPalette(
      bg = themePalette.silverBg,
      border = themePalette.silverBorder,
      badgeBg = themePalette.silverBadgeBg,
      text = themePalette.silverText,
      icon = Icons.Rounded.WorkspacePremium,
      rankLabel = if (performer.isTied) "2nd Place (Tied)" else "Second Place",
    )
    else -> PodiumPalette(
      bg = themePalette.bronzeBg,
      border = themePalette.bronzeBorder,
      badgeBg = themePalette.bronzeBadgeBg,
      text = themePalette.bronzeText,
      icon = Icons.Rounded.MilitaryTech,
      rankLabel = if (performer.isTied) "3rd Place (Tied)" else "Third Place",
    )
  }

  Card(
    modifier = modifier.testTag("podium_card_${effectiveRank}_${performer.memberCode}"),
    colors = CardDefaults.cardColors(containerColor = podium.bg),
    shape = RoundedCornerShape(14.dp),
    border = BorderStroke(1.5.dp, podium.border),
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
        Surface(
          color = podium.badgeBg,
          shape = RoundedCornerShape(999.dp),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = podium.icon,
              contentDescription = podium.rankLabel,
              tint = podium.text,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = podium.rankLabel,
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = podium.text,
            )
          }
        }

        if (performer.isPrimaryUser) {
          Surface(
            color = themePalette.patBadgeBg,
            shape = RoundedCornerShape(999.dp),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Star,
                contentDescription = "Primary user",
                tint = PureWhite,
                modifier = Modifier.size(12.dp),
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

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
      ) {
        Column {
          Text(
            text = "TEAM ID",
            style = MaterialTheme.typography.labelSmall,
            color = themePalette.textSecondary,
          )
          Text(
            text = performer.memberCode,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = themePalette.textPrimary,
          )
        }
        Box(contentAlignment = Alignment.BottomEnd) {
          Column(horizontalAlignment = Alignment.End) {
            Text(
              text = "${performer.recordedDaysCount} day(s)",
              style = MaterialTheme.typography.labelSmall,
              color = themePalette.textSecondary,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = performer.formattedAverage,
              style = MaterialTheme.typography.headlineMedium,
              fontFamily = JetBrainsMonoFamily,
              fontWeight = FontWeight.Bold,
              color = podium.text,
            )
          }
        }
      }
    }
  }
}
