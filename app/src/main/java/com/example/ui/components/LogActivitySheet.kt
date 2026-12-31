package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ActivityType
import com.example.ui.theme.CampusTheme

private val QUICK_MINUTE_PRESETS = listOf(10, 15, 20, 30, 45)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LogActivitySheet(
  onDismiss: () -> Unit,
  onSave: (ActivityType, String) -> Int?,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var selectedTypeName by rememberSaveable { mutableStateOf(ActivityType.WALKING.name) }
  var minutesText by rememberSaveable { mutableStateOf("") }
  var errorRes by rememberSaveable { mutableStateOf<Int?>(null) }
  var hasSaved by remember { mutableStateOf(false) }

  val selectedType = ActivityType.entries.firstOrNull { it.name == selectedTypeName }
    ?: ActivityType.WALKING

  fun submit() {
    if (hasSaved) return
    val validationError = onSave(selectedType, minutesText)
    if (validationError == null) {
      hasSaved = true
      onDismiss()
    } else {
      errorRes = validationError
    }
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
    contentColor = MaterialTheme.colorScheme.onSurface,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .navigationBarsPadding()
        .padding(horizontal = 20.dp)
        .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = stringResource(R.string.sheet_log_activity_title),
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = stringResource(R.string.sheet_log_activity_subtitle),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = stringResource(R.string.sheet_type_label),
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurface,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          ActivityType.entries.forEach { type ->
            val selected = type == selectedType
            FilterChip(
              selected = selected,
              onClick = { selectedTypeName = type.name },
              leadingIcon = {
                Icon(
                  imageVector = type.icon(),
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
              },
              label = {
                Text(
                  text = stringResource(type.labelRes),
                  style = MaterialTheme.typography.labelLarge,
                )
              },
              shape = RoundedCornerShape(12.dp),
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = CampusTheme.colors.limeContainer,
                selectedLabelColor = CampusTheme.colors.onLimeContainer,
                selectedLeadingIconColor = CampusTheme.colors.onLimeContainer,
              ),
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("activity_type_${type.storageId}"),
            )
          }
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
          value = minutesText,
          onValueChange = { next ->
            minutesText = next
            if (errorRes != null) errorRes = null
          },
          label = { Text(stringResource(R.string.sheet_minutes_label)) },
          placeholder = { Text(stringResource(R.string.sheet_minutes_placeholder)) },
          singleLine = true,
          isError = errorRes != null,
          supportingText = errorRes?.let { res ->
            {
              Text(
                text = stringResource(res),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.testTag("log_minutes_error"),
              )
            }
          },
          keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Number,
            imeAction = ImeAction.Done,
          ),
          keyboardActions = KeyboardActions(onDone = { submit() }),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("log_minutes_input"),
        )

        Text(
          text = stringResource(R.string.sheet_quick_pick_label),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          QUICK_MINUTE_PRESETS.forEach { preset ->
            SuggestionChip(
              onClick = {
                minutesText = preset.toString()
                errorRes = null
              },
              label = { Text(stringResource(R.string.sheet_quick_pick_chip, preset)) },
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("quick_pick_$preset"),
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(4.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(
          onClick = onDismiss,
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, CampusTheme.colors.cardBorder),
          modifier = Modifier
            .heightIn(min = 52.dp)
            .testTag("log_cancel_button"),
        ) {
          Text(
            text = stringResource(R.string.action_cancel),
            style = MaterialTheme.typography.labelLarge,
          )
        }
        Spacer(modifier = Modifier.width(2.dp))
        Button(
          onClick = { submit() },
          enabled = !hasSaved,
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
          ),
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 52.dp)
            .testTag("log_save_button"),
        ) {
          Text(
            text = stringResource(R.string.action_save),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          )
        }
      }
    }
  }
}
