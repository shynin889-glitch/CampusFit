package com.example.data

import androidx.annotation.StringRes
import com.example.R

const val DEFAULT_DAILY_GOAL_MINUTES = 30
const val MIN_MINUTES = 1
const val MAX_MINUTES = 1440
const val WATER_SERVING_ML = 250

enum class ActivityType(
  val storageId: String,
  @StringRes val labelRes: Int,
) {
  WALKING("walking", R.string.activity_walking),
  CYCLING("cycling", R.string.activity_cycling),
  BADMINTON("badminton", R.string.activity_badminton),
  GYM("gym", R.string.activity_gym),
  OTHER("other", R.string.activity_other);

  companion object {
    fun fromStorageId(id: String): ActivityType =
      entries.firstOrNull { it.storageId.equals(id, ignoreCase = true) } ?: OTHER
  }
}

data class ActivityEntry(
  val id: String,
  val dateIso: String,
  val type: ActivityType,
  val minutes: Int,
  val createdAtMillis: Long,
)

data class WaterEntry(
  val id: String,
  val dateIso: String,
  val amountMl: Int = WATER_SERVING_ML,
  val createdAtMillis: Long,
)

data class CampusFitData(
  val dailyGoalMinutes: Int = DEFAULT_DAILY_GOAL_MINUTES,
  val activities: List<ActivityEntry> = emptyList(),
  val waterEntries: List<WaterEntry> = emptyList(),
)

data class DaySummary(
  val day: LocalDay,
  val isToday: Boolean,
  val activities: List<ActivityEntry>,
  val waterEntries: List<WaterEntry>,
) {
  val totalMinutes: Int
    get() = activities.sumOf { it.minutes }

  val totalWaterMl: Int
    get() = waterEntries.sumOf { it.amountMl }
}

sealed interface MinuteValidation {
  data class Valid(val minutes: Int) : MinuteValidation
  data class Invalid(@StringRes val messageRes: Int) : MinuteValidation
}

/**
 * Validates that [rawInput] is a whole integer between [MIN_MINUTES] and [MAX_MINUTES].
 */
fun validateWholeMinutes(rawInput: String): MinuteValidation {
  val trimmed = rawInput.trim()
  if (trimmed.isEmpty()) {
    return MinuteValidation.Invalid(R.string.error_minutes_required)
  }
  if (!trimmed.all { it.isDigit() }) {
    return MinuteValidation.Invalid(R.string.error_minutes_invalid)
  }
  val parsed = trimmed.toIntOrNull()
    ?: return MinuteValidation.Invalid(R.string.error_minutes_invalid)
  if (parsed !in MIN_MINUTES..MAX_MINUTES) {
    return MinuteValidation.Invalid(R.string.error_minutes_invalid)
  }
  return MinuteValidation.Valid(parsed)
}

fun validateGoalMinutes(rawInput: String): MinuteValidation {
  val trimmed = rawInput.trim()
  if (trimmed.isEmpty() || !trimmed.all { it.isDigit() }) {
    return MinuteValidation.Invalid(R.string.error_goal_invalid)
  }
  val parsed = trimmed.toIntOrNull()
    ?: return MinuteValidation.Invalid(R.string.error_goal_invalid)
  if (parsed !in MIN_MINUTES..MAX_MINUTES) {
    return MinuteValidation.Invalid(R.string.error_goal_invalid)
  }
  return MinuteValidation.Valid(parsed)
}
