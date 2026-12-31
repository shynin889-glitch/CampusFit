package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.data.ActivityEntry
import com.example.data.ActivityType
import com.example.data.CampusFitData
import com.example.data.CampusFitRepository
import com.example.data.DEFAULT_DAILY_GOAL_MINUTES
import com.example.data.DaySummary
import com.example.data.LocalDay
import com.example.data.MinuteValidation
import com.example.data.WATER_SERVING_ML
import com.example.data.WaterEntry
import com.example.data.validateGoalMinutes
import com.example.data.validateWholeMinutes
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class CampusFitTab {
  TODAY,
  WEEK,
}

data class CampusFitUiState(
  val today: LocalDay,
  val selectedWeekDay: LocalDay,
  val selectedTab: CampusFitTab = CampusFitTab.TODAY,
  val dailyGoalMinutes: Int = DEFAULT_DAILY_GOAL_MINUTES,
  val todayActivities: List<ActivityEntry> = emptyList(),
  val todayWaterEntries: List<WaterEntry> = emptyList(),
  val weekSummaries: List<DaySummary> = emptyList(),
  val lastDeletedActivity: ActivityEntry? = null,
) {
  /** Always derived directly from today's activity entries. */
  val todayActiveMinutes: Int
    get() = todayActivities.sumOf { it.minutes }

  /** Progress fraction capped at 100% for the ring display. */
  val ringProgressFraction: Float
    get() =
      if (dailyGoalMinutes <= 0) 0f
      else (todayActiveMinutes.toFloat() / dailyGoalMinutes.toFloat()).coerceIn(0f, 1f)

  /** Always derived directly from today's water entries. */
  val todayWaterMl: Int
    get() = todayWaterEntries.sumOf { it.amountMl }

  val canUndoWater: Boolean
    get() = todayWaterEntries.isNotEmpty()

  val weeklyActiveMinutes: Int
    get() = weekSummaries.sumOf { it.totalMinutes }

  val weeklyWaterMl: Int
    get() = weekSummaries.sumOf { it.totalWaterMl }

  val activeDaysCount: Int
    get() = weekSummaries.count { it.totalMinutes > 0 }

  val isWeekEmpty: Boolean
    get() = weekSummaries.all { it.activities.isEmpty() && it.waterEntries.isEmpty() }

  val selectedDaySummary: DaySummary
    get() =
      weekSummaries.firstOrNull { it.day == selectedWeekDay }
        ?: DaySummary(
          day = selectedWeekDay,
          isToday = selectedWeekDay == today,
          activities = emptyList(),
          waterEntries = emptyList(),
        )
}

class CampusFitViewModel(
  private val repository: CampusFitRepository,
  private val todayProvider: () -> LocalDay = { LocalDay.today() },
  private val clockMillis: () -> Long = { System.currentTimeMillis() },
) : ViewModel() {

  private var cachedData: CampusFitData = repository.load()
  private var currentToday: LocalDay = todayProvider()
  private var selectedWeekDay: LocalDay = currentToday
  private var selectedTab: CampusFitTab = CampusFitTab.TODAY
  private var lastDeletedActivity: ActivityEntry? = null

  private val _uiState = MutableStateFlow(buildUiState())
  val uiState: StateFlow<CampusFitUiState> = _uiState.asStateFlow()

  fun selectTab(tab: CampusFitTab) {
    if (selectedTab == tab) return
    selectedTab = tab
    publishState()
  }

  fun selectWeekDay(day: LocalDay) {
    selectedWeekDay = day
    publishState()
  }

  /**
   * Re-checks the local calendar date (used at app resume and midnight rollover).
   * Returns true if the calendar day changed.
   */
  fun refreshDate(): Boolean {
    val latestToday = todayProvider()
    if (latestToday == currentToday) return false
    val previousSevenDays = currentToday.lastSevenDays()
    val wasOnPreviousToday = selectedWeekDay == currentToday
    currentToday = latestToday
    val updatedSevenDays = currentToday.lastSevenDays()
    if (wasOnPreviousToday || selectedWeekDay !in updatedSevenDays || selectedWeekDay !in previousSevenDays) {
      selectedWeekDay = currentToday
    }
    publishState()
    return true
  }

  /**
   * Validates and logs a single activity entry for today.
   * Returns a string resource ID for an inline error, or null when saved.
   */
  fun logActivity(type: ActivityType, rawMinutes: String): Int? {
    refreshDate()
    return when (val result = validateWholeMinutes(rawMinutes)) {
      is MinuteValidation.Invalid -> result.messageRes
      is MinuteValidation.Valid -> {
        val entry = ActivityEntry(
          id = UUID.randomUUID().toString(),
          dateIso = currentToday.isoKey,
          type = type,
          minutes = result.minutes,
          createdAtMillis = clockMillis(),
        )
        cachedData = cachedData.copy(activities = cachedData.activities + entry)
        repository.save(cachedData)
        publishState()
        null
      }
    }
  }

  fun deleteActivity(entry: ActivityEntry) {
    val exists = cachedData.activities.any { it.id == entry.id }
    if (!exists) return
    lastDeletedActivity = entry
    cachedData = cachedData.copy(
      activities = cachedData.activities.filterNot { it.id == entry.id },
    )
    repository.save(cachedData)
    publishState()
  }

  fun undoLastDelete() {
    val restored = lastDeletedActivity ?: return
    lastDeletedActivity = null
    if (cachedData.activities.none { it.id == restored.id }) {
      cachedData = cachedData.copy(activities = cachedData.activities + restored)
      repository.save(cachedData)
    }
    publishState()
  }

  fun clearLastDeletedActivity() {
    if (lastDeletedActivity == null) return
    lastDeletedActivity = null
    publishState()
  }

  fun addWater() {
    refreshDate()
    val entry = WaterEntry(
      id = UUID.randomUUID().toString(),
      dateIso = currentToday.isoKey,
      amountMl = WATER_SERVING_ML,
      createdAtMillis = clockMillis(),
    )
    cachedData = cachedData.copy(waterEntries = cachedData.waterEntries + entry)
    repository.save(cachedData)
    publishState()
  }

  /**
   * Removes the most recently logged water entry for today.
   * Returns true if an entry was removed.
   */
  fun undoLastWater(): Boolean {
    refreshDate()
    val todayKey = currentToday.isoKey
    val lastIndex = cachedData.waterEntries.indexOfLast { it.dateIso == todayKey }
    if (lastIndex < 0) return false
    val mutable = cachedData.waterEntries.toMutableList()
    mutable.removeAt(lastIndex)
    cachedData = cachedData.copy(waterEntries = mutable)
    repository.save(cachedData)
    publishState()
    return true
  }

  /**
   * Validates and saves the daily active-minute goal.
   * Returns a string resource ID for an inline error, or null when saved.
   */
  fun updateDailyGoal(rawMinutes: String): Int? {
    return when (val result = validateGoalMinutes(rawMinutes)) {
      is MinuteValidation.Invalid -> result.messageRes
      is MinuteValidation.Valid -> {
        cachedData = cachedData.copy(dailyGoalMinutes = result.minutes)
        repository.save(cachedData)
        publishState()
        null
      }
    }
  }

  fun clearAllData() {
    refreshDate()
    lastDeletedActivity = null
    cachedData = CampusFitData(dailyGoalMinutes = DEFAULT_DAILY_GOAL_MINUTES)
    repository.clear()
    selectedWeekDay = currentToday
    publishState()
  }

  private fun publishState() {
    _uiState.update { buildUiState() }
  }

  private fun buildUiState(): CampusFitUiState {
    val todayKey = currentToday.isoKey
    val todayActivities =
      cachedData.activities
        .filter { it.dateIso == todayKey }
        .sortedByDescending { it.createdAtMillis }
    val todayWater =
      cachedData.waterEntries
        .filter { it.dateIso == todayKey }
        .sortedBy { it.createdAtMillis }

    val weekDays = currentToday.lastSevenDays()
    val summaries = weekDays.map { day ->
      val key = day.isoKey
      DaySummary(
        day = day,
        isToday = day == currentToday,
        activities = cachedData.activities
          .filter { it.dateIso == key }
          .sortedByDescending { it.createdAtMillis },
        waterEntries = cachedData.waterEntries
          .filter { it.dateIso == key }
          .sortedBy { it.createdAtMillis },
      )
    }

    return CampusFitUiState(
      today = currentToday,
      selectedWeekDay = if (selectedWeekDay in weekDays) selectedWeekDay else currentToday,
      selectedTab = selectedTab,
      dailyGoalMinutes = cachedData.dailyGoalMinutes,
      todayActivities = todayActivities,
      todayWaterEntries = todayWater,
      weekSummaries = summaries,
      lastDeletedActivity = lastDeletedActivity,
    )
  }

  class Factory(
    private val repository: CampusFitRepository,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      require(modelClass.isAssignableFrom(CampusFitViewModel::class.java)) {
        "Unknown ViewModel class: ${modelClass.name}"
      }
      return CampusFitViewModel(repository = repository) as T
    }
  }
}
