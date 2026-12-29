package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.LedgerFormatters
import com.example.data.LedgerTransaction
import com.example.ui.DayLedgerUiData
import com.example.ui.TypeFilter
import com.example.ui.components.TransactionRowCard
import com.example.ui.theme.DayLedgerThemeTokens

@Composable
fun HistoryScreen(
    data: DayLedgerUiData,
    onBackToToday: () -> Unit,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onQueryChange: (String) -> Unit,
    onFilterChange: (TypeFilter) -> Unit,
    onEditEntry: (LedgerTransaction) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBackToToday)

    val ledgerColors = DayLedgerThemeTokens.ledgerColors
    val currency = data.preferences.currency
    val monthSummary = data.historyMonthSummary

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.tab_history),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = stringResource(R.string.open_settings),
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }
            }

            // Month Switcher + Summary Strip
            item(key = "month_card") {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, ledgerColors.cardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            IconButton(
                                onClick = onPrevMonth,
                                modifier = Modifier.testTag("history_prev_month"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                    contentDescription = "Previous month",
                                )
                            }
                            Text(
                                text = LedgerFormatters.displayMonthLabel(data.historyMonthKey),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            IconButton(
                                onClick = onNextMonth,
                                modifier = Modifier.testTag("history_next_month"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "Next month",
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            MonthMetric(
                                label = stringResource(R.string.earned),
                                value = LedgerFormatters.formatMoney(monthSummary.earnedCents, currency),
                                color = ledgerColors.income,
                                modifier = Modifier.weight(1f),
                            )
                            MonthMetric(
                                label = stringResource(R.string.spent),
                                value = LedgerFormatters.formatMoney(monthSummary.spentCents, currency),
                                color = ledgerColors.expense,
                                modifier = Modifier.weight(1f),
                            )
                            MonthMetric(
                                label = stringResource(R.string.net_balance),
                                value = LedgerFormatters.formatMoney(
                                    monthSummary.netCents,
                                    currency,
                                    showSign = monthSummary.netCents != 0L,
                                ),
                                color = if (monthSummary.netCents >= 0L) ledgerColors.income else ledgerColors.expense,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            // Search Field
            item(key = "search") {
                OutlinedTextField(
                    value = data.historyQuery,
                    onValueChange = onQueryChange,
                    placeholder = { Text(stringResource(R.string.search_hint)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    trailingIcon = {
                        if (data.historyQuery.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear search",
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        unfocusedBorderColor = ledgerColors.cardBorder,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("history_search_input"),
                )
            }

            // Type Filters
            item(key = "filters") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TypeFilterChip(
                        label = stringResource(R.string.filter_all),
                        selected = data.historyFilter == TypeFilter.ALL,
                        onClick = { onFilterChange(TypeFilter.ALL) },
                        testTag = "history_filter_all",
                    )
                    TypeFilterChip(
                        label = stringResource(R.string.earned),
                        selected = data.historyFilter == TypeFilter.INCOME,
                        onClick = { onFilterChange(TypeFilter.INCOME) },
                        testTag = "history_filter_income",
                    )
                    TypeFilterChip(
                        label = stringResource(R.string.spent),
                        selected = data.historyFilter == TypeFilter.EXPENSE,
                        onClick = { onFilterChange(TypeFilter.EXPENSE) },
                        testTag = "history_filter_expense",
                    )
                }
            }

            // Grouped Days or Empty State
            if (data.filteredHistoryGroups.isEmpty()) {
                item(key = "empty") {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, ledgerColors.cardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ReceiptLong,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(40.dp),
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = stringResource(R.string.no_results_title),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.no_results_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            } else {
                data.filteredHistoryGroups.forEach { (daySummary, entries) ->
                    item(key = "day_header_${daySummary.dateKey}") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp, start = 4.dp, end = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = LedgerFormatters.displayDayHeader(daySummary.dateKey),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = LedgerFormatters.formatMoney(
                                    daySummary.netCents,
                                    currency,
                                    showSign = daySummary.netCents != 0L,
                                ),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (daySummary.netCents >= 0L) ledgerColors.income else ledgerColors.expense,
                            )
                        }
                    }
                    items(
                        items = entries,
                        key = { "h_${it.id}" },
                    ) { tx ->
                        TransactionRowCard(
                            transaction = tx,
                            currency = currency,
                            onClick = { onEditEntry(tx) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthMetric(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
