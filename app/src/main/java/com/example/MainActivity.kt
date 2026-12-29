package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.LedgerDatabase
import com.example.data.LedgerFormatters
import com.example.data.LedgerRepository
import com.example.data.LedgerTransaction
import com.example.data.TransactionType
import com.example.ui.LedgerViewModel
import com.example.ui.UiState
import com.example.ui.components.SettingsSheet
import com.example.ui.components.TransactionSheet
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.InsightsScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.theme.DayLedgerTheme
import com.example.ui.theme.DayLedgerThemeTokens

private enum class LedgerTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    TODAY(R.string.tab_today, Icons.Rounded.CalendarToday, Icons.Outlined.CalendarToday, "nav_today"),
    HISTORY(R.string.tab_history, Icons.Rounded.History, Icons.Outlined.History, "nav_history"),
    INSIGHTS(R.string.tab_insights, Icons.Rounded.BarChart, Icons.Outlined.BarChart, "nav_insights"),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DayLedgerTheme {
                DayLedgerApp()
            }
        }
    }
}

@Composable
private fun DayLedgerApp() {
    val viewModel: LedgerViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val db = LedgerDatabase.getInstance(app)
                LedgerViewModel(LedgerRepository(db.ledgerDao()))
            }
        },
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.feedback.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    var currentTab by remember { mutableStateOf(LedgerTab.TODAY) }
    var showEntrySheet by remember { mutableStateOf(false) }
    var editingTransaction by remember { mutableStateOf<LedgerTransaction?>(null) }
    var entryInitialType by remember { mutableStateOf(TransactionType.EXPENSE) }
    var showSettingsSheet by remember { mutableStateOf(false) }

    val ledgerColors = DayLedgerThemeTokens.ledgerColors

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavRail) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    header = {
                        FloatingActionButton(
                            onClick = {
                                editingTransaction = null
                                entryInitialType = TransactionType.EXPENSE
                                showEntrySheet = true
                            },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .padding(top = 8.dp, bottom = 12.dp)
                                .testTag("rail_add_entry_fab"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.add_entry))
                        }
                    },
                    modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing),
                ) {
                    LedgerTab.entries.forEach { tab ->
                        val selected = currentTab == tab
                        NavigationRailItem(
                            selected = selected,
                            onClick = { currentTab = tab },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = stringResource(tab.labelRes),
                                )
                            },
                            label = { Text(stringResource(tab.labelRes)) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = ledgerColors.onIncomeContainer,
                                indicatorColor = ledgerColors.incomeContainer,
                            ),
                            modifier = Modifier.testTag(tab.testTag),
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                floatingActionButton = {
                    if (!useNavRail && uiState is UiState.Success) {
                        ExtendedFloatingActionButton(
                            onClick = {
                                editingTransaction = null
                                entryInitialType = TransactionType.EXPENSE
                                showEntrySheet = true
                            },
                            icon = {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                )
                            },
                            text = { Text(stringResource(R.string.add_entry)) },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.testTag("add_entry_fab"),
                        )
                    }
                },
                bottomBar = {
                    if (!useNavRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            tonalElevation = 2.dp,
                        ) {
                            LedgerTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes),
                                        )
                                    },
                                    label = { Text(stringResource(tab.labelRes)) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = ledgerColors.onIncomeContainer,
                                        selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                        indicatorColor = ledgerColors.incomeContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    ),
                                    modifier = Modifier.testTag(tab.testTag),
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                when (val state = uiState) {
                    is UiState.Loading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    }

                    is UiState.Error -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                                .padding(28.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = ledgerColors.expense,
                                modifier = Modifier.size(48.dp),
                            )
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = "Could not load ledger",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(18.dp))
                            Button(
                                onClick = { viewModel.jumpToToday() },
                                modifier = Modifier.testTag("error_retry_button"),
                            ) {
                                Text(stringResource(R.string.retry))
                            }
                        }
                    }

                    is UiState.Success -> {
                        val data = state.data
                        val contentModifier = Modifier.padding(innerPadding)
                        when (currentTab) {
                            LedgerTab.TODAY -> TodayScreen(
                                data = data,
                                onPrevDay = { viewModel.shiftSelectedDay(-1) },
                                onNextDay = { viewModel.shiftSelectedDay(1) },
                                onJumpToToday = { viewModel.jumpToToday() },
                                onFilterChange = viewModel::setTodayFilter,
                                onAddEntry = { type ->
                                    editingTransaction = null
                                    entryInitialType = type
                                    showEntrySheet = true
                                },
                                onEditEntry = { tx ->
                                    editingTransaction = tx
                                    entryInitialType = tx.transactionType
                                    showEntrySheet = true
                                },
                                onOpenSettings = { showSettingsSheet = true },
                                modifier = contentModifier,
                            )

                            LedgerTab.HISTORY -> HistoryScreen(
                                data = data,
                                onBackToToday = { currentTab = LedgerTab.TODAY },
                                onPrevMonth = { viewModel.shiftHistoryMonth(-1) },
                                onNextMonth = { viewModel.shiftHistoryMonth(1) },
                                onQueryChange = viewModel::setHistoryQuery,
                                onFilterChange = viewModel::setHistoryFilter,
                                onEditEntry = { tx ->
                                    editingTransaction = tx
                                    entryInitialType = tx.transactionType
                                    showEntrySheet = true
                                },
                                onOpenSettings = { showSettingsSheet = true },
                                modifier = contentModifier,
                            )

                            LedgerTab.INSIGHTS -> InsightsScreen(
                                data = data,
                                onBackToToday = { currentTab = LedgerTab.TODAY },
                                onRangeChange = viewModel::setInsightsRange,
                                onOpenSettings = { showSettingsSheet = true },
                                modifier = contentModifier,
                            )
                        }
                    }
                }
            }
        }
    }

    val loadedData = (uiState as? UiState.Success)?.data
    if (showEntrySheet && loadedData != null) {
        TransactionSheet(
            editing = editingTransaction,
            initialType = entryInitialType,
            initialDateKey = loadedData.selectedDateKey.ifBlank { LedgerFormatters.todayKey() },
            currency = loadedData.preferences.currency,
            isSaving = isSaving,
            onDismiss = { showEntrySheet = false },
            onSave = { type, amountCents, category, note, dateKey ->
                viewModel.saveTransaction(
                    existingId = editingTransaction?.id,
                    type = type,
                    amountCents = amountCents,
                    category = category,
                    note = note,
                    dateKey = dateKey,
                    onSuccess = { showEntrySheet = false },
                )
            },
            onDelete = { id ->
                viewModel.deleteTransaction(
                    transactionId = id,
                    onSuccess = { showEntrySheet = false },
                )
            },
        )
    }

    if (showSettingsSheet && loadedData != null) {
        SettingsSheet(
            preferences = loadedData.preferences,
            isSaving = isSaving,
            onDismiss = { showSettingsSheet = false },
            onSave = { currency, budgetCents, goalCents ->
                viewModel.savePreferences(
                    currency = currency,
                    dailyBudgetCents = budgetCents,
                    dailyEarnGoalCents = goalCents,
                    onSuccess = { showSettingsSheet = false },
                )
            },
        )
    }
}
