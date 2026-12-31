package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.SportsScore
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ActivityEntry
import com.example.data.WATER_SERVING_ML
import com.example.ui.components.ActiveMinutesRing
import com.example.ui.components.icon
import com.example.ui.theme.CampusTheme

@Composable
fun TodayScreen(
  uiState: CampusFitUiState,
  onLogActivityClick: () -> Unit,
  onEditGoalClick: () -> Unit,
  onAddWaterClick: () -> Unit,
  onUndoWaterClick: () -> Unit,
  onDeleteActivityClick: (ActivityEntry) -> Unit,
  onClearAllClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val scrollState = rememberScrollState()

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 600.dp)
        .verticalScroll(scrollState)
        .padding(horizontal = 20.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Top header: Today + date on the left, Clear all icon action on the right
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = stringResource(R.string.tab_today),
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = uiState.today.formatHeaderDate(),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("today_date_text"),
          )
        }

        val clearCd = stringResource(R.string.clear_all_cd)
        IconButton(
          onClick = onClearAllClick,
          modifier = Modifier
            .semantics { contentDescription = clearCd }
            .testTag("clear_all_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.DeleteOutline,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      // Hero Active Minutes Card
      ActiveMinutesCard(
        activeMinutes = uiState.todayActiveMinutes,
        goalMinutes = uiState.dailyGoalMinutes,
        onEditGoalClick = onEditGoalClick,
      )

      // Prominent Log Activity button
      Button(
        onClick = onLogActivityClick,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = CampusTheme.colors.limeContainer,
          contentColor = CampusTheme.colors.onLimeContainer,
        ),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 56.dp)
          .testTag("log_activity_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.Add,
          contentDescription = null,
          modifier = Modifier.size(22.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = stringResource(R.string.log_activity_button),
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        )
      }

      // Water intake card
      WaterCard(
        totalWaterMl = uiState.todayWaterMl,
        canUndo = uiState.canUndoWater,
        onAddWaterClick = onAddWaterClick,
        onUndoWaterClick = onUndoWaterClick,
      )

      // Today's entries section
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = stringResource(R.string.today_entries_title),
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onBackground,
        )
        if (uiState.todayActivities.isNotEmpty()) {
          Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = CircleShape,
          ) {
            Text(
              text = stringResource(R.string.today_entries_count, uiState.todayActivities.size),
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
        }
      }

      if (uiState.todayActivities.isEmpty()) {
        EmptyTodayActivitiesCard()
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          uiState.todayActivities.forEach { entry ->
            ActivityEntryCard(
              entry = entry,
              onDeleteClick = { onDeleteActivityClick(entry) },
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(12.dp))
    }
  }
}

@Composable
private fun ActiveMinutesCard(
  activeMinutes: Int,
  goalMinutes: Int,
  onEditGoalClick: () -> Unit,
) {
  val overGoal = activeMinutes - goalMinutes
  val goalReached = activeMinutes >= goalMinutes

  Surface(
    color = MaterialTheme.colorScheme.surface,
    shape = RoundedCornerShape(24.dp),
    border = BorderStroke(1.dp, CampusTheme.colors.cardBorder),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp, vertical = 22.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      ActiveMinutesRing(
        activeMinutes = activeMinutes,
        goalMinutes = goalMinutes,
      )

      // Goal status line
      Surface(
        color = if (goalReached) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        shape = CircleShape,
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          if (goalReached) {
            Icon(
              imageVector = Icons.Rounded.CheckCircle,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.size(16.dp),
            )
          }
          val statusText = when {
            overGoal > 0 -> stringResource(R.string.today_goal_over, overGoal)
            goalReached -> stringResource(R.string.today_goal_reached)
            else -> stringResource(R.string.today_goal_remaining, goalMinutes - activeMinutes)
          }
          Text(
            text = statusText,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.testTag("today_goal_status_text"),
          )
        }
      }

      // Editable Goal row
      val editGoalCd = stringResource(R.string.today_goal_edit_cd)
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
      ) {
        Text(
          text = stringResource(R.string.today_goal_label, goalMinutes),
          style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.testTag("today_goal_text"),
        )
        Spacer(modifier = Modifier.width(4.dp))
        TextButton(
          onClick = onEditGoalClick,
          modifier = Modifier
            .heightIn(min = 48.dp)
            .semantics { contentDescription = editGoalCd }
            .testTag("edit_goal_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Edit,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = stringResource(R.string.action_edit),
            style = MaterialTheme.typography.labelLarge,
          )
        }
      }
    }
  }
}

@Composable
private fun WaterCard(
  totalWaterMl: Int,
  canUndo: Boolean,
  onAddWaterClick: () -> Unit,
  onUndoWaterClick: () -> Unit,
) {
  val glasses = totalWaterMl / WATER_SERVING_ML
  val addCd = stringResource(R.string.water_add_cd)
  val undoCd = stringResource(R.string.water_undo_cd)

  Surface(
    color = MaterialTheme.colorScheme.surface,
    shape = RoundedCornerShape(24.dp),
    border = BorderStroke(1.dp, CampusTheme.colors.cardBorder),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Box(
          modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(CampusTheme.colors.waterContainer),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.WaterDrop,
            contentDescription = null,
            tint = CampusTheme.colors.waterAccent,
            modifier = Modifier.size(24.dp),
          )
        }

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = stringResource(R.string.water_section_title),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = stringResource(R.string.water_unit_ml, totalWaterMl),
            style = MaterialTheme.typography.displayMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.testTag("today_water_value"),
          )
          Text(
            text = if (glasses == 0) {
              stringResource(R.string.water_glasses_zero)
            } else {
              stringResource(R.string.water_glasses_count, glasses)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Button(
          onClick = onAddWaterClick,
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
          ),
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .semantics { contentDescription = addCd }
            .testTag("add_water_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.LocalDrink,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = stringResource(R.string.water_add_button),
            style = MaterialTheme.typography.labelLarge,
          )
        }

        OutlinedButton(
          onClick = onUndoWaterClick,
          enabled = canUndo,
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(
            1.dp,
            if (canUndo) CampusTheme.colors.cardBorder else MaterialTheme.colorScheme.surfaceVariant,
          ),
          modifier = Modifier
            .heightIn(min = 48.dp)
            .semantics { contentDescription = undoCd }
            .testTag("undo_water_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.Undo,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = stringResource(R.string.action_undo),
            style = MaterialTheme.typography.labelLarge,
          )
        }
      }
    }
  }
}

@Composable
fun ActivityEntryCard(
  entry: ActivityEntry,
  onDeleteClick: (() -> Unit)?,
  modifier: Modifier = Modifier,
) {
  val label = stringResource(entry.type.labelRes)
  val deleteCd = stringResource(R.string.entry_delete_cd, label, entry.minutes)

  Surface(
    color = MaterialTheme.colorScheme.surface,
    shape = RoundedCornerShape(18.dp),
    border = BorderStroke(1.dp, CampusTheme.colors.cardBorder),
    modifier = modifier
      .fillMaxWidth()
      .testTag("activity_entry_${entry.id}"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 14.dp, end = if (onDeleteClick != null) 4.dp else 16.dp, top = 12.dp, bottom = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier = Modifier
          .size(44.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(MaterialTheme.colorScheme.secondaryContainer),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = entry.type.icon(),
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSecondaryContainer,
          modifier = Modifier.size(22.dp),
        )
      }

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = label,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }

      Text(
        text = stringResource(R.string.entry_minutes_format, entry.minutes),
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )

      if (onDeleteClick != null) {
        IconButton(
          onClick = onDeleteClick,
          modifier = Modifier
            .semantics { contentDescription = deleteCd }
            .testTag("delete_entry_${entry.type.storageId}_${entry.minutes}"),
        ) {
          Icon(
            imageVector = Icons.Rounded.DeleteOutline,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

@Composable
private fun EmptyTodayActivitiesCard() {
  Surface(
    color = MaterialTheme.colorScheme.surface,
    shape = RoundedCornerShape(20.dp),
    border = BorderStroke(1.dp, CampusTheme.colors.cardBorder),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("today_empty_state"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 24.dp, vertical = 28.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.SportsScore,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(32.dp),
      )
      Text(
        text = stringResource(R.string.today_empty_title),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
      )
      Text(
        text = stringResource(R.string.today_empty_body),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
    }
  }
}
