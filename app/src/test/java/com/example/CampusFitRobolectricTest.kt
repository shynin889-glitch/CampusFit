package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.ActivityType
import com.example.data.CampusFitRepository
import com.example.data.LocalDay
import com.example.data.MinuteValidation
import com.example.data.validateGoalMinutes
import com.example.data.validateWholeMinutes
import com.example.ui.CampusFitTab
import com.example.ui.CampusFitViewModel
import com.example.ui.theme.CampusFitTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CampusFitRobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private lateinit var context: Context
  private lateinit var repository: CampusFitRepository

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    val prefs = context.getSharedPreferences(CampusFitRepository.PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit().clear().commit()
    repository = CampusFitRepository(prefs)
  }

  @Test
  fun `starts empty with 30 minute goal and zero totals`() {
    val vm = CampusFitViewModel(
      repository = repository,
      todayProvider = { LocalDay(2026, 12, 31) },
    )
    val state = vm.uiState.value
    assertEquals(30, state.dailyGoalMinutes)
    assertEquals(0, state.todayActiveMinutes)
    assertEquals(0, state.todayWaterMl)
    assertEquals(0f, state.ringProgressFraction, 0.001f)
    assertTrue(state.todayActivities.isEmpty())
    assertTrue(state.isWeekEmpty)
    assertEquals(7, state.weekSummaries.size)
  }

  @Test
  fun `walking 12 plus badminton 18 reaches 30 and deleting walk leaves 18`() {
    var now = 1_000L
    val vm = CampusFitViewModel(
      repository = repository,
      todayProvider = { LocalDay(2026, 12, 31) },
      clockMillis = { now++ },
    )

    assertNull(vm.logActivity(ActivityType.WALKING, "12"))
    assertEquals(12, vm.uiState.value.todayActiveMinutes)
    assertEquals(0.4f, vm.uiState.value.ringProgressFraction, 0.001f)

    assertNull(vm.logActivity(ActivityType.BADMINTON, "18"))
    assertEquals(30, vm.uiState.value.todayActiveMinutes)
    assertEquals(1.0f, vm.uiState.value.ringProgressFraction, 0.001f)

    val walkEntry = vm.uiState.value.todayActivities.first { it.type == ActivityType.WALKING }
    vm.deleteActivity(walkEntry)
    assertEquals(18, vm.uiState.value.todayActiveMinutes)
    assertEquals(0.6f, vm.uiState.value.ringProgressFraction, 0.001f)

    // Undo restores the deleted walk back to 30 minutes
    vm.undoLastDelete()
    assertEquals(30, vm.uiState.value.todayActiveMinutes)
    assertEquals(2, vm.uiState.value.todayActivities.size)
  }

  @Test
  fun `ring caps at 100 percent while keeping actual total above goal`() {
    val vm = CampusFitViewModel(
      repository = repository,
      todayProvider = { LocalDay(2026, 12, 31) },
    )
    assertNull(vm.logActivity(ActivityType.GYM, "45"))
    assertEquals(45, vm.uiState.value.todayActiveMinutes)
    assertEquals(1.0f, vm.uiState.value.ringProgressFraction, 0.001f)
  }

  @Test
  fun `two water taps then undo leaves 250 mL`() {
    var now = 2_000L
    val vm = CampusFitViewModel(
      repository = repository,
      todayProvider = { LocalDay(2026, 12, 31) },
      clockMillis = { now++ },
    )
    assertFalse(vm.uiState.value.canUndoWater)
    vm.addWater()
    vm.addWater()
    assertEquals(500, vm.uiState.value.todayWaterMl)
    assertTrue(vm.uiState.value.canUndoWater)

    assertTrue(vm.undoLastWater())
    assertEquals(250, vm.uiState.value.todayWaterMl)
    assertTrue(vm.uiState.value.canUndoWater)

    assertTrue(vm.undoLastWater())
    assertEquals(0, vm.uiState.value.todayWaterMl)
    assertFalse(vm.uiState.value.canUndoWater)
    assertFalse(vm.undoLastWater())
  }

  @Test
  fun `validation rejects invalid minutes and goals`() {
    val invalidInputs = listOf("", "  ", "0", "-5", "12.5", "1441", "abc", "10m")
    invalidInputs.forEach { bad ->
      assertTrue("Expected invalid activity minutes for '$bad'", validateWholeMinutes(bad) is MinuteValidation.Invalid)
      assertTrue("Expected invalid goal for '$bad'", validateGoalMinutes(bad) is MinuteValidation.Invalid)
    }
    assertEquals(MinuteValidation.Valid(1), validateWholeMinutes("1"))
    assertEquals(MinuteValidation.Valid(1440), validateWholeMinutes("1440"))
    assertEquals(MinuteValidation.Valid(45), validateGoalMinutes("45"))
  }

  @Test
  fun `persists across relaunch and handles midnight date rollover`() {
    var today = LocalDay(2026, 12, 30)
    var now = 5_000L
    val firstVm = CampusFitViewModel(
      repository = repository,
      todayProvider = { today },
      clockMillis = { now++ },
    )
    assertNull(firstVm.updateDailyGoal("40"))
    assertNull(firstVm.logActivity(ActivityType.CYCLING, "25"))
    firstVm.addWater()

    // Simulate relaunch the next calendar day
    today = LocalDay(2026, 12, 31)
    val relaunchedVm = CampusFitViewModel(
      repository = repository,
      todayProvider = { today },
      clockMillis = { now++ },
    )
    val state = relaunchedVm.uiState.value
    assertEquals(40, state.dailyGoalMinutes)
    assertEquals(0, state.todayActiveMinutes)
    assertEquals(0, state.todayWaterMl)
    assertEquals(25, state.weeklyActiveMinutes)
    assertEquals(250, state.weeklyWaterMl)
    assertEquals(1, state.activeDaysCount)

    // Inspect yesterday in Week tab
    relaunchedVm.selectWeekDay(LocalDay(2026, 12, 30))
    assertEquals(25, relaunchedVm.uiState.value.selectedDaySummary.totalMinutes)
    assertEquals(250, relaunchedVm.uiState.value.selectedDaySummary.totalWaterMl)

    // Clear all resets entries and goal
    relaunchedVm.clearAllData()
    assertEquals(30, relaunchedVm.uiState.value.dailyGoalMinutes)
    assertTrue(relaunchedVm.uiState.value.isWeekEmpty)
  }

  @Test
  fun `corrupted json falls back cleanly to empty defaults`() {
    val prefs = context.getSharedPreferences(CampusFitRepository.PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit().putString(CampusFitRepository.KEY_PAYLOAD, "{broken-json").commit()
    val loaded = repository.load()
    assertEquals(30, loaded.dailyGoalMinutes)
    assertTrue(loaded.activities.isEmpty())
    assertTrue(loaded.waterEntries.isEmpty())
  }

  @Test
  fun `compose ui verifies walking plus badminton delete and water undo flow`() {
    val today = LocalDay(2026, 12, 31)
    var now = 10_000L
    val vm = CampusFitViewModel(
      repository = repository,
      todayProvider = { today },
      clockMillis = { now++ },
    )

    composeTestRule.setContent {
      CampusFitTheme {
        CampusFitApp(viewModel = vm)
      }
    }
    composeTestRule.waitForIdle()

    // Log 12 min walking
    composeTestRule.onNodeWithTag("log_activity_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("activity_type_walking").performClick()
    composeTestRule.onNodeWithTag("log_minutes_input").performScrollTo().performTextClearance()
    composeTestRule.onNodeWithTag("log_minutes_input").performTextInput("0")
    composeTestRule.onNodeWithTag("log_save_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("log_minutes_error", useUnmergedTree = true).assertIsDisplayed()

    composeTestRule.onNodeWithTag("log_minutes_input").performScrollTo().performTextClearance()
    composeTestRule.onNodeWithTag("log_minutes_input").performTextInput("12")
    composeTestRule.onNodeWithTag("log_save_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertEquals(12, vm.uiState.value.todayActiveMinutes)

    // Log 18 min badminton
    composeTestRule.onNodeWithTag("log_activity_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("activity_type_badminton").performClick()
    composeTestRule.onNodeWithTag("log_minutes_input").performScrollTo().performTextInput("18")
    composeTestRule.onNodeWithTag("log_save_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("active_minutes_ring")
      .performScrollTo()
      .assertIsDisplayed()
    composeTestRule.onNodeWithText("Goal reached").performScrollTo().assertIsDisplayed()
    assertEquals(30, vm.uiState.value.todayActiveMinutes)

    // Delete walking -> leaves 18 and shows Undo snackbar
    composeTestRule.onNodeWithTag("delete_entry_walking_12").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertEquals(18, vm.uiState.value.todayActiveMinutes)
    composeTestRule.onNodeWithText("Deleted Walking (12 min)").assertIsDisplayed()
    composeTestRule.onNodeWithTag("today_goal_status_text", useUnmergedTree = true)
      .performScrollTo()
      .assertIsDisplayed()
    composeTestRule.onNodeWithText("12 min to go").assertIsDisplayed()

    // Wait for the temporary snackbar to dismiss before tapping controls near the bottom edge
    composeTestRule.mainClock.advanceTimeBy(5_000L)
    composeTestRule.waitForIdle()

    // Two water taps then Undo -> leaves 250 mL
    composeTestRule.onNodeWithTag("add_water_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("add_water_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertEquals(500, vm.uiState.value.todayWaterMl)
    composeTestRule.onNodeWithTag("undo_water_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertEquals(250, vm.uiState.value.todayWaterMl)
    composeTestRule.onNodeWithTag("today_water_value").performScrollTo().assertIsDisplayed()

    // Switch to Week tab and verify totals
    composeTestRule.onNodeWithTag("nav_week").performClick()
    composeTestRule.waitForIdle()
    assertEquals(CampusFitTab.WEEK, vm.uiState.value.selectedTab)
    composeTestRule.onNodeWithTag("weekly_total_minutes").assertIsDisplayed()
    assertNotNull(vm.uiState.value.selectedDaySummary)
    assertEquals(18, vm.uiState.value.weeklyActiveMinutes)
    assertEquals(250, vm.uiState.value.weeklyWaterMl)
  }
}
