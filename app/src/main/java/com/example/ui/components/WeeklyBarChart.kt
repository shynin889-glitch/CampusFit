package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DaySummary
import com.example.data.LocalDay
import com.example.ui.theme.CampusTheme

private val MAX_BAR_HEIGHT = 132.dp
private val MIN_VISIBLE_BAR_HEIGHT = 6.dp

@Composable
fun WeeklyBarChart(
  summaries: List<DaySummary>,
  selectedDay: LocalDay,
  dailyGoalMinutes: Int,
  onDaySelected: (LocalDay) -> Unit,
  modifier: Modifier = Modifier,
) {
  val peakMinutes = maxOf(
    dailyGoalMinutes,
    summaries.maxOfOrNull { it.totalMinutes } ?: 0,
    1,
  )

  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(4.dp),
    verticalAlignment = Alignment.Bottom,
  ) {
    summaries.forEach { summary ->
      val isSelected = summary.day == selectedDay
      val ratio = (summary.totalMinutes.toFloat() / peakMinutes.toFloat()).coerceIn(0f, 1f)
      val targetHeight =
        if (summary.totalMinutes == 0) MIN_VISIBLE_BAR_HEIGHT
        else (MAX_BAR_HEIGHT * ratio).coerceAtLeast(14.dp)
      val barHeight by animateDpAsState(
        targetValue = targetHeight,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "week_bar_${summary.day.isoKey}",
      )

      val barColor = when {
        summary.totalMinutes == 0 -> MaterialTheme.colorScheme.surfaceVariant
        isSelected -> MaterialTheme.colorScheme.primary
        summary.totalMinutes >= dailyGoalMinutes -> CampusTheme.colors.ringProgress
        else -> CampusTheme.colors.barInactive
      }

      val barDescription = stringResource(
        R.string.week_bar_cd,
        summary.day.formatHeaderDate(),
        summary.totalMinutes,
        summary.totalWaterMl,
      )

      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
          .weight(1f)
          .clip(RoundedCornerShape(14.dp))
          .background(
            if (isSelected) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
            else androidx.compose.ui.graphics.Color.Transparent,
          )
          .border(
            width = if (isSelected) 1.5.dp else 0.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else androidx.compose.ui.graphics.Color.Transparent,
            shape = RoundedCornerShape(14.dp),
          )
          .semantics(mergeDescendants = true) {
            contentDescription = barDescription
            selected = isSelected
          }
          .clickable(role = Role.Tab) { onDaySelected(summary.day) }
          .padding(vertical = 8.dp, horizontal = 2.dp)
          .testTag("week_bar_${summary.day.isoKey}"),
      ) {
        Text(
          text = summary.totalMinutes.toString(),
          style = MaterialTheme.typography.labelMedium.copy(
            fontWeight = if (isSelected || summary.totalMinutes > 0) FontWeight.Bold else FontWeight.Medium,
          ),
          color = if (summary.totalMinutes > 0 || isSelected) {
            MaterialTheme.colorScheme.onSurface
          } else {
            MaterialTheme.colorScheme.onSurfaceVariant
          },
          maxLines = 1,
          softWrap = false,
          overflow = TextOverflow.Clip,
        )

        Spacer(modifier = Modifier.height(6.dp))

        Box(
          modifier = Modifier
            .height(MAX_BAR_HEIGHT)
            .fillMaxWidth(),
          contentAlignment = Alignment.BottomCenter,
        ) {
          Box(
            modifier = Modifier
              .width(24.dp)
              .height(barHeight)
              .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
              .background(barColor),
          )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
          text = summary.day.formatShortWeekday().take(3),
          style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = if (summary.isToday || isSelected) FontWeight.Bold else FontWeight.Medium,
          ),
          color = if (summary.isToday || isSelected) {
            MaterialTheme.colorScheme.onSurface
          } else {
            MaterialTheme.colorScheme.onSurfaceVariant
          },
          maxLines = 1,
          softWrap = false,
        )
        Text(
          text = summary.day.formatDayNumber(),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          softWrap = false,
        )
      }
    }
  }
}
