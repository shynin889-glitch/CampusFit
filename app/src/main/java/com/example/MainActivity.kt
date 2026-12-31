package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.ActivityEntry
import com.example.data.CampusFitRepository
import com.example.data.LocalDay
import com.example.ui.CampusFitTab
import com.example.ui.CampusFitViewModel
import com.example.ui.TodayScreen
import com.example.ui.WeekScreen
import com.example.ui.components.ClearAllConfirmationDialog
import com.example.ui.components.EditGoalDialog
import com.example.ui.components.LogActivitySheet
import com.example.ui.theme.CampusFitTheme
import com.example.ui.theme.CampusTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      CampusFitTheme {
        CampusFitApp()
      }
    }
  }
}

@Composable
fun CampusFitApp(
  viewModel: CampusFitViewModel = viewModel(
    factory = CampusFitViewModel.Factory(CampusFitRepository.create(LocalContext.current)),
  ),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()

  var showLogSheet by rememberSaveable { mutableStateOf(false) }
  var showEditGoalDialog by rememberSaveable { mutableStateOf(false) }
  var showClearDialog by rememberSaveable { mutableStateOf(false) }

  // Refresh local date whenever the app resumes (e.g. reopened the next morning).
  DisposableEffect(lifecycleOwner, viewModel) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        viewModel.refreshDate()
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  // Refresh automatically at local midnight while the app stays open.
  LaunchedEffect(uiState.today) {
    while (isActive) {
      val waitMillis = LocalDay.millisUntilNextMidnight()
      delay(waitMillis)
      viewModel.refreshDate()
    }
  }

  // Pressing Back on the Week tab returns cleanly to Today.
  BackHandler(enabled = uiState.selectedTab == CampusFitTab.WEEK) {
    viewModel.selectTab(CampusFitTab.TODAY)
  }

  fun handleDeleteActivity(entry: ActivityEntry) {
    viewModel.deleteActivity(entry)
    val label = context.getString(entry.type.labelRes)
    val message = context.getString(R.string.entry_deleted_snackbar, label, entry.minutes)
    val undoLabel = context.getString(R.string.action_undo)
    scope.launch {
      snackbarHostState.currentSnackbarData?.dismiss()
      val result = snackbarHostState.showSnackbar(
        message = message,
        actionLabel = undoLabel,
        duration = SnackbarDuration.Short,
      )
      if (result == SnackbarResult.ActionPerformed) {
        viewModel.undoLastDelete()
      } else {
        viewModel.clearLastDeletedActivity()
      }
    }
  }

  fun handleUndoWater() {
    val removed = viewModel.undoLastWater()
    if (removed) {
      val message = context.getString(R.string.water_undone_snackbar)
      scope.launch {
        snackbarHostState.currentSnackbarData?.dismiss()
        snackbarHostState.showSnackbar(
          message = message,
          duration = SnackbarDuration.Short,
        )
      }
    }
  }

  fun handleConfirmClearAll() {
    viewModel.clearAllData()
    val message = context.getString(R.string.clear_all_done_snackbar)
    scope.launch {
      snackbarHostState.currentSnackbarData?.dismiss()
      snackbarHostState.showSnackbar(
        message = message,
        duration = SnackbarDuration.Short,
      )
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 600.dp

    Scaffold(
      containerColor = MaterialTheme.colorScheme.background,
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      bottomBar = {
        if (!useRail) {
          CampusFitBottomBar(
            selectedTab = uiState.selectedTab,
            onTabSelected = viewModel::selectTab,
          )
        }
      },
    ) { innerPadding ->
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
      ) {
        if (useRail) {
          CampusFitNavRail(
            selectedTab = uiState.selectedTab,
            onTabSelected = viewModel::selectTab,
            modifier = Modifier.fillMaxHeight(),
          )
        }

        when (uiState.selectedTab) {
          CampusFitTab.TODAY -> TodayScreen(
            uiState = uiState,
            onLogActivityClick = { showLogSheet = true },
            onEditGoalClick = { showEditGoalDialog = true },
            onAddWaterClick = viewModel::addWater,
            onUndoWaterClick = ::handleUndoWater,
            onDeleteActivityClick = ::handleDeleteActivity,
            onClearAllClick = { showClearDialog = true },
            modifier = Modifier.weight(1f),
          )

          CampusFitTab.WEEK -> WeekScreen(
            uiState = uiState,
            onSelectDay = viewModel::selectWeekDay,
            onDeleteActivity = ::handleDeleteActivity,
            onClearAllClick = { showClearDialog = true },
            modifier = Modifier.weight(1f),
          )
        }
      }
    }
  }

  if (showLogSheet) {
    LogActivitySheet(
      onDismiss = { showLogSheet = false },
      onSave = { type, rawMinutes -> viewModel.logActivity(type, rawMinutes) },
    )
  }

  if (showEditGoalDialog) {
    EditGoalDialog(
      currentGoalMinutes = uiState.dailyGoalMinutes,
      onDismiss = { showEditGoalDialog = false },
      onSaveGoal = { rawGoal -> viewModel.updateDailyGoal(rawGoal) },
    )
  }

  if (showClearDialog) {
    ClearAllConfirmationDialog(
      onDismiss = { showClearDialog = false },
      onConfirmClear = ::handleConfirmClearAll,
    )
  }
}

@Composable
private fun CampusFitBottomBar(
  selectedTab: CampusFitTab,
  onTabSelected: (CampusFitTab) -> Unit,
) {
  NavigationBar(
    containerColor = MaterialTheme.colorScheme.surface,
    contentColor = MaterialTheme.colorScheme.onSurface,
    tonalElevation = 0.dp,
  ) {
    NavigationBarItem(
      selected = selectedTab == CampusFitTab.TODAY,
      onClick = { onTabSelected(CampusFitTab.TODAY) },
      icon = {
        Icon(
          imageVector = if (selectedTab == CampusFitTab.TODAY) Icons.Rounded.Today else Icons.Outlined.Today,
          contentDescription = null,
        )
      },
      label = { Text(stringResource(R.string.tab_today)) },
      colors = NavigationBarItemDefaults.colors(
        selectedIconColor = CampusTheme.colors.onLimeContainer,
        selectedTextColor = MaterialTheme.colorScheme.onSurface,
        indicatorColor = CampusTheme.colors.limeContainer,
        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
      ),
      modifier = Modifier.testTag("nav_today"),
    )

    NavigationBarItem(
      selected = selectedTab == CampusFitTab.WEEK,
      onClick = { onTabSelected(CampusFitTab.WEEK) },
      icon = {
        Icon(
          imageVector = if (selectedTab == CampusFitTab.WEEK) Icons.Rounded.BarChart else Icons.Outlined.BarChart,
          contentDescription = null,
        )
      },
      label = { Text(stringResource(R.string.tab_week)) },
      colors = NavigationBarItemDefaults.colors(
        selectedIconColor = CampusTheme.colors.onLimeContainer,
        selectedTextColor = MaterialTheme.colorScheme.onSurface,
        indicatorColor = CampusTheme.colors.limeContainer,
        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
      ),
      modifier = Modifier.testTag("nav_week"),
    )
  }
}

@Composable
private fun CampusFitNavRail(
  selectedTab: CampusFitTab,
  onTabSelected: (CampusFitTab) -> Unit,
  modifier: Modifier = Modifier,
) {
  NavigationRail(
    containerColor = MaterialTheme.colorScheme.surface,
    contentColor = MaterialTheme.colorScheme.onSurface,
    modifier = modifier,
  ) {
    Spacer(modifier = Modifier.weight(1f))
    NavigationRailItem(
      selected = selectedTab == CampusFitTab.TODAY,
      onClick = { onTabSelected(CampusFitTab.TODAY) },
      icon = {
        Icon(
          imageVector = if (selectedTab == CampusFitTab.TODAY) Icons.Rounded.Today else Icons.Outlined.Today,
          contentDescription = null,
        )
      },
      label = { Text(stringResource(R.string.tab_today)) },
      colors = NavigationRailItemDefaults.colors(
        selectedIconColor = CampusTheme.colors.onLimeContainer,
        selectedTextColor = MaterialTheme.colorScheme.onSurface,
        indicatorColor = CampusTheme.colors.limeContainer,
        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
      ),
      modifier = Modifier.testTag("nav_today"),
    )
    NavigationRailItem(
      selected = selectedTab == CampusFitTab.WEEK,
      onClick = { onTabSelected(CampusFitTab.WEEK) },
      icon = {
        Icon(
          imageVector = if (selectedTab == CampusFitTab.WEEK) Icons.Rounded.BarChart else Icons.Outlined.BarChart,
          contentDescription = null,
        )
      },
      label = { Text(stringResource(R.string.tab_week)) },
      colors = NavigationRailItemDefaults.colors(
        selectedIconColor = CampusTheme.colors.onLimeContainer,
        selectedTextColor = MaterialTheme.colorScheme.onSurface,
        indicatorColor = CampusTheme.colors.limeContainer,
        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
      ),
      modifier = Modifier.testTag("nav_week"),
    )
    Spacer(modifier = Modifier.weight(1f))
  }
}
