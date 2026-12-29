package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CategoryBreakdown
import com.example.data.CurrencyOption
import com.example.data.DailySummary
import com.example.data.LedgerFormatters
import com.example.data.LedgerRepository
import com.example.data.LedgerTransaction
import com.example.data.TransactionType
import com.example.data.UserPreferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class TypeFilter {
    ALL,
    INCOME,
    EXPENSE,
}

enum class InsightsRange(val days: Int) {
    WEEK(7),
    MONTH(30),
}

data class DayLedgerUiData(
    val allTransactions: List<LedgerTransaction>,
    val preferences: UserPreferences,
    val selectedDateKey: String,
    val todayFilter: TypeFilter,
    val selectedDayTransactions: List<LedgerTransaction>,
    val selectedDaySummary: DailySummary,
    val historyMonthKey: String,
    val historyQuery: String,
    val historyFilter: TypeFilter,
    val filteredHistoryGroups: List<Pair<DailySummary, List<LedgerTransaction>>>,
    val historyMonthSummary: DailySummary,
    val insightsRange: InsightsRange,
    val insightsSummary: DailySummary,
    val insightsDailySeries: List<DailySummary>,
    val insightsExpenseBreakdown: List<CategoryBreakdown>,
    val insightsIncomeBreakdown: List<CategoryBreakdown>,
)

class LedgerViewModel(
    private val repository: LedgerRepository,
) : ViewModel() {

    private val _selectedDateKey = MutableStateFlow(LedgerFormatters.todayKey())
    private val _todayFilter = MutableStateFlow(TypeFilter.ALL)
    private val _historyMonthKey = MutableStateFlow(LedgerFormatters.formatMonthKey(LedgerFormatters.todayKey()))
    private val _historyQuery = MutableStateFlow("")
    private val _historyFilter = MutableStateFlow(TypeFilter.ALL)
    private val _insightsRange = MutableStateFlow(InsightsRange.WEEK)
    private val _isSaving = MutableStateFlow(false)

    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _feedback = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val feedback: SharedFlow<String> = _feedback.asSharedFlow()

    private val transactionsState: StateFlow<UiState<List<LedgerTransaction>>> =
        repository.observeTransactions()
            .map<List<LedgerTransaction>, UiState<List<LedgerTransaction>>> { UiState.Success(it) }
            .catch { error ->
                if (error is CancellationException) throw error
                emit(UiState.Error(error.message ?: "Unable to read local ledger database."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    private val preferencesState: StateFlow<UserPreferences> =
        repository.observePreferences()
            .catch { error ->
                if (error is CancellationException) throw error
                emit(UserPreferences())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UserPreferences(),
            )

    private data class FilterControls(
        val selectedDateKey: String,
        val todayFilter: TypeFilter,
        val historyMonthKey: String,
        val historyQuery: String,
        val historyFilter: TypeFilter,
        val insightsRange: InsightsRange,
    )

    private val filterControls: StateFlow<FilterControls> = combine(
        combine(_selectedDateKey, _todayFilter, _historyMonthKey) { date, filter, month ->
            Triple(date, filter, month)
        },
        combine(_historyQuery, _historyFilter, _insightsRange) { query, hFilter, range ->
            Triple(query, hFilter, range)
        }
    ) { (date, filter, month), (query, hFilter, range) ->
        FilterControls(date, filter, month, query, hFilter, range)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = FilterControls(
            selectedDateKey = _selectedDateKey.value,
            todayFilter = _todayFilter.value,
            historyMonthKey = _historyMonthKey.value,
            historyQuery = _historyQuery.value,
            historyFilter = _historyFilter.value,
            insightsRange = _insightsRange.value,
        ),
    )

    val uiState: StateFlow<UiState<DayLedgerUiData>> = combine(
        transactionsState,
        preferencesState,
        filterControls,
    ) { txState, prefs, controls ->
        when (txState) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> UiState.Error(txState.message)
            is UiState.Success -> UiState.Success(buildUiData(txState.data, prefs, controls))
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
    )

    private fun buildUiData(
        transactions: List<LedgerTransaction>,
        prefs: UserPreferences,
        controls: FilterControls,
    ): DayLedgerUiData {
        val dayAll = transactions.filter { it.dateKey == controls.selectedDateKey }
        val daySummary = summarize(controls.selectedDateKey, dayAll)
        val dayFiltered = dayAll.filterByType(controls.todayFilter)

        val monthAll = transactions.filter { it.dateKey.startsWith(controls.historyMonthKey) }
        val monthSummary = summarize(controls.historyMonthKey, monthAll)
        val trimmedQuery = controls.historyQuery.trim()
        val monthFiltered = monthAll
            .filterByType(controls.historyFilter)
            .filter { tx ->
                trimmedQuery.isEmpty() ||
                    tx.category.contains(trimmedQuery, ignoreCase = true) ||
                    tx.note.contains(trimmedQuery, ignoreCase = true)
            }
        val historyGroups = monthFiltered
            .groupBy { it.dateKey }
            .entries
            .sortedByDescending { it.key }
            .map { (dateKey, list) -> summarize(dateKey, list) to list }

        val todayKey = LedgerFormatters.todayKey()
        val rangeDateKeys = (controls.insightsRange.days - 1 downTo 0).map { offset ->
            LedgerFormatters.shiftDateKey(todayKey, -offset)
        }
        val rangeSet = rangeDateKeys.toHashSet()
        val rangeTx = transactions.filter { it.dateKey in rangeSet }
        val byDay = rangeTx.groupBy { it.dateKey }
        val series = rangeDateKeys.map { key -> summarize(key, byDay[key].orEmpty()) }
        val insightsSummary = summarize("range", rangeTx)

        return DayLedgerUiData(
            allTransactions = transactions,
            preferences = prefs,
            selectedDateKey = controls.selectedDateKey,
            todayFilter = controls.todayFilter,
            selectedDayTransactions = dayFiltered,
            selectedDaySummary = daySummary,
            historyMonthKey = controls.historyMonthKey,
            historyQuery = controls.historyQuery,
            historyFilter = controls.historyFilter,
            filteredHistoryGroups = historyGroups,
            historyMonthSummary = monthSummary,
            insightsRange = controls.insightsRange,
            insightsSummary = insightsSummary,
            insightsDailySeries = series,
            insightsExpenseBreakdown = computeBreakdown(rangeTx, TransactionType.EXPENSE),
            insightsIncomeBreakdown = computeBreakdown(rangeTx, TransactionType.INCOME),
        )
    }

    private fun summarize(dateKey: String, items: List<LedgerTransaction>): DailySummary {
        var earned = 0L
        var spent = 0L
        for (item in items) {
            when (item.transactionType) {
                TransactionType.INCOME -> earned += item.amountCents
                TransactionType.EXPENSE -> spent += item.amountCents
            }
        }
        return DailySummary(dateKey = dateKey, earnedCents = earned, spentCents = spent)
    }

    private fun List<LedgerTransaction>.filterByType(filter: TypeFilter): List<LedgerTransaction> =
        when (filter) {
            TypeFilter.ALL -> this
            TypeFilter.INCOME -> filter { it.transactionType == TransactionType.INCOME }
            TypeFilter.EXPENSE -> filter { it.transactionType == TransactionType.EXPENSE }
        }

    private fun computeBreakdown(
        items: List<LedgerTransaction>,
        type: TransactionType,
    ): List<CategoryBreakdown> {
        val typed = items.filter { it.transactionType == type }
        val total = typed.sumOf { it.amountCents }
        if (total <= 0L) return emptyList()
        return typed.groupBy { it.category }
            .map { (cat, list) ->
                val sum = list.sumOf { it.amountCents }
                CategoryBreakdown(
                    category = cat,
                    type = type,
                    totalCents = sum,
                    percentage = (sum.toFloat() / total.toFloat()).coerceIn(0f, 1f),
                    count = list.size,
                )
            }
            .sortedByDescending { it.totalCents }
    }

    fun shiftSelectedDay(deltaDays: Int) {
        _selectedDateKey.value = LedgerFormatters.shiftDateKey(_selectedDateKey.value, deltaDays)
    }

    fun jumpToToday() {
        _selectedDateKey.value = LedgerFormatters.todayKey()
    }

    fun setTodayFilter(filter: TypeFilter) {
        _todayFilter.value = filter
    }

    fun shiftHistoryMonth(deltaMonths: Int) {
        _historyMonthKey.value = LedgerFormatters.shiftMonthKey(_historyMonthKey.value, deltaMonths)
    }

    fun setHistoryQuery(query: String) {
        _historyQuery.value = query
    }

    fun setHistoryFilter(filter: TypeFilter) {
        _historyFilter.value = filter
    }

    fun setInsightsRange(range: InsightsRange) {
        _insightsRange.value = range
    }

    fun saveTransaction(
        existingId: Long?,
        type: TransactionType,
        amountCents: Long,
        category: String,
        note: String,
        dateKey: String,
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = if (existingId == null || existingId <= 0L) {
                repository.addTransaction(type, amountCents, category, note, dateKey)
            } else {
                repository.updateTransaction(existingId, type, amountCents, category, note, dateKey)
            }
            _isSaving.value = false
            result.onSuccess {
                _selectedDateKey.value = dateKey
                _historyMonthKey.value = LedgerFormatters.formatMonthKey(dateKey)
                _feedback.emit(if (existingId == null || existingId <= 0L) "Entry added" else "Entry updated")
                onSuccess()
            }.onFailure { err ->
                _feedback.emit(err.message ?: "Could not save entry.")
            }
        }
    }

    fun deleteTransaction(transactionId: Long, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.deleteTransaction(transactionId)
            _isSaving.value = false
            result.onSuccess {
                _feedback.emit("Entry deleted")
                onSuccess()
            }.onFailure { err ->
                _feedback.emit(err.message ?: "Could not delete entry.")
            }
        }
    }

    fun savePreferences(
        currency: CurrencyOption,
        dailyBudgetCents: Long,
        dailyEarnGoalCents: Long,
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.savePreferences(
                currency = currency,
                dailyBudgetCents = dailyBudgetCents,
                dailyEarnGoalCents = dailyEarnGoalCents,
            )
            _isSaving.value = false
            result.onSuccess {
                _feedback.emit("Preferences saved")
                onSuccess()
            }.onFailure { err ->
                _feedback.emit(err.message ?: "Could not save preferences.")
            }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
