package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CategoryBreakdown
import com.example.data.CurrencyOption
import com.example.data.DailySummary
import com.example.data.LedgerFormatters
import com.example.data.TransactionType
import com.example.ui.DayLedgerUiData
import com.example.ui.InsightsRange
import com.example.ui.theme.DayLedgerThemeTokens
import kotlin.math.max

@Composable
fun InsightsScreen(
    data: DayLedgerUiData,
    onBackToToday: () -> Unit,
    onRangeChange: (InsightsRange) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBackToToday)

    val ledgerColors = DayLedgerThemeTokens.ledgerColors
    val currency = data.preferences.currency
    var breakdownType by remember { mutableStateOf(TransactionType.EXPENSE) }
    val summary = data.insightsSummary
    val activeBreakdown = if (breakdownType == TransactionType.EXPENSE) {
        data.insightsExpenseBreakdown
    } else {
        data.insightsIncomeBreakdown
    }
    val hasData = summary.earnedCents > 0L || summary.spentCents > 0L

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.tab_insights),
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

            // Range Selector
            item(key = "range") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = data.insightsRange == InsightsRange.WEEK,
                        onClick = { onRangeChange(InsightsRange.WEEK) },
                        label = { Text(stringResource(R.string.timeframe_7d)) },
                        shape = RoundedCornerShape(12.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        ),
                        modifier = Modifier.testTag("insights_range_7d"),
                    )
                    FilterChip(
                        selected = data.insightsRange == InsightsRange.MONTH,
                        onClick = { onRangeChange(InsightsRange.MONTH) },
                        label = { Text(stringResource(R.string.timeframe_30d)) },
                        shape = RoundedCornerShape(12.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        ),
                        modifier = Modifier.testTag("insights_range_30d"),
                    )
                }
            }

            if (!hasData) {
                item(key = "empty") {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, ledgerColors.cardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 36.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BarChart,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(44.dp),
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = stringResource(R.string.no_insights_title),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.no_insights_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            } else {
                // Summary KPI Row
                item(key = "kpis") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        val days = data.insightsRange.days.toLong()
                        InsightKpiCard(
                            label = stringResource(R.string.total_net),
                            value = LedgerFormatters.formatMoney(summary.netCents, currency, showSign = summary.netCents != 0L),
                            accent = if (summary.netCents >= 0L) ledgerColors.income else ledgerColors.expense,
                            subtext = "Over ${data.insightsRange.days} days",
                            modifier = Modifier.weight(1f),
                        )
                        InsightKpiCard(
                            label = "Avg Earned / Day",
                            value = LedgerFormatters.formatCompactMoney(summary.earnedCents / days, currency),
                            accent = ledgerColors.income,
                            subtext = "Avg spent ${LedgerFormatters.formatCompactMoney(summary.spentCents / days, currency)}",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // Cash Flow Bar Chart Card
                item(key = "bar_chart") {
                    CashFlowChartCard(
                        series = data.insightsDailySeries,
                        range = data.insightsRange,
                        currency = currency,
                    )
                }

                // Category Breakdown Card
                item(key = "breakdown") {
                    CategoryBreakdownCard(
                        breakdownType = breakdownType,
                        onTypeChange = { breakdownType = it },
                        items = activeBreakdown,
                        currency = currency,
                    )
                }
            }
        }
    }
}

@Composable
private fun InsightKpiCard(
    label: String,
    value: String,
    accent: Color,
    subtext: String,
    modifier: Modifier = Modifier,
) {
    val ledgerColors = DayLedgerThemeTokens.ledgerColors
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, ledgerColors.cardBorder),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtext,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun CashFlowChartCard(
    series: List<DailySummary>,
    range: InsightsRange,
    currency: CurrencyOption,
) {
    val ledgerColors = DayLedgerThemeTokens.ledgerColors
    val maxVal = remember(series) {
        max(1L, series.maxOfOrNull { max(it.earnedCents, it.spentCents) } ?: 1L)
    }
    val gridColor = ledgerColors.cardBorder

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, ledgerColors.cardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.cash_flow_trend),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Peak ${LedgerFormatters.formatCompactMoney(maxVal, currency)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Legend
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                LegendDot(color = ledgerColors.income, label = stringResource(R.string.earned))
                LegendDot(color = ledgerColors.expense, label = stringResource(R.string.spent))
            }

            // Custom Canvas Grouped Bar Chart
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp),
            ) {
                val h = size.height
                val w = size.width

                // Subtle horizontal guidelines
                listOf(0.0f, 0.5f, 1.0f).forEach { fraction ->
                    val y = h * fraction
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.dp.toPx(),
                    )
                }

                if (series.isNotEmpty()) {
                    val slotWidth = w / series.size.toFloat()
                    val pairGap = (slotWidth * 0.08f).coerceAtLeast(1.5.dp.toPx())
                    val barWidth = ((slotWidth * 0.68f - pairGap) / 2f).coerceAtLeast(2.dp.toPx())
                    val corner = CornerRadius(barWidth / 2f, barWidth / 2f)

                    series.forEachIndexed { index, point ->
                        val slotCenter = slotWidth * index + slotWidth / 2f
                        val earnRatio = point.earnedCents.toFloat() / maxVal.toFloat()
                        val spentRatio = point.spentCents.toFloat() / maxVal.toFloat()

                        val earnHeight = (earnRatio * (h - 6.dp.toPx())).coerceAtLeast(
                            if (point.earnedCents > 0L) 6.dp.toPx() else 0f
                        )
                        val spentHeight = (spentRatio * (h - 6.dp.toPx())).coerceAtLeast(
                            if (point.spentCents > 0L) 6.dp.toPx() else 0f
                        )

                        if (earnHeight > 0f) {
                            drawRoundRect(
                                color = ledgerColors.income,
                                topLeft = Offset(slotCenter - pairGap / 2f - barWidth, h - earnHeight),
                                size = Size(barWidth, earnHeight),
                                cornerRadius = corner,
                            )
                        }
                        if (spentHeight > 0f) {
                            drawRoundRect(
                                color = ledgerColors.expense,
                                topLeft = Offset(slotCenter + pairGap / 2f, h - spentHeight),
                                size = Size(barWidth, spentHeight),
                                cornerRadius = corner,
                            )
                        }
                    }
                }
            }

            // X-Axis Labels
            if (range == InsightsRange.WEEK) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    series.forEach { day ->
                        Text(
                            text = LedgerFormatters.displayShortWeekday(day.dateKey),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            } else if (series.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = series.first().dateKey.takeLast(5),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = series[series.size / 2].dateKey.takeLast(5),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "Today",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryBreakdownCard(
    breakdownType: TransactionType,
    onTypeChange: (TransactionType) -> Unit,
    items: List<CategoryBreakdown>,
    currency: CurrencyOption,
) {
    val ledgerColors = DayLedgerThemeTokens.ledgerColors
    val chartPalette = if (breakdownType == TransactionType.EXPENSE) {
        listOf(
            ledgerColors.expense,
            ledgerColors.gold,
            Color(0xFF9C6644),
            Color(0xFF7D5A50),
            Color(0xFF6B7F78),
            Color(0xFFA5A58D),
        )
    } else {
        listOf(
            ledgerColors.income,
            ledgerColors.gold,
            Color(0xFF2D6A4F),
            Color(0xFF52796F),
            Color(0xFF74C69D),
            Color(0xFF95A89D),
        )
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, ledgerColors.cardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.category_breakdown),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = breakdownType == TransactionType.EXPENSE,
                    onClick = { onTypeChange(TransactionType.EXPENSE) },
                    label = { Text(stringResource(R.string.spent)) },
                    shape = RoundedCornerShape(12.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ledgerColors.expenseContainer,
                        selectedLabelColor = ledgerColors.onExpenseContainer,
                    ),
                    modifier = Modifier.testTag("breakdown_expense_chip"),
                )
                FilterChip(
                    selected = breakdownType == TransactionType.INCOME,
                    onClick = { onTypeChange(TransactionType.INCOME) },
                    label = { Text(stringResource(R.string.earned)) },
                    shape = RoundedCornerShape(12.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ledgerColors.incomeContainer,
                        selectedLabelColor = ledgerColors.onIncomeContainer,
                    ),
                    modifier = Modifier.testTag("breakdown_income_chip"),
                )
            }

            if (items.isEmpty()) {
                Text(
                    text = if (breakdownType == TransactionType.EXPENSE) {
                        "No expenses recorded in this period."
                    } else {
                        "No earnings recorded in this period."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            } else {
                // Donut ring preview
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    val totalCents = items.sumOf { it.totalCents }
                    Box(
                        modifier = Modifier.size(116.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeWidth = 18.dp.toPx()
                            val inset = strokeWidth / 2f
                            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                            var startAngle = -90f
                            items.forEachIndexed { idx, entry ->
                                val sweep = (entry.percentage * 360f).coerceAtLeast(3f)
                                drawArc(
                                    color = chartPalette[idx % chartPalette.size],
                                    startAngle = startAngle,
                                    sweepAngle = sweep - 2f.coerceAtMost(sweep * 0.3f),
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
                                )
                                startAngle += sweep
                            }
                        }
                        Text(
                            text = LedgerFormatters.formatCompactMoney(totalCents, currency),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items.take(4).forEachIndexed { idx, item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                LegendDot(
                                    color = chartPalette[idx % chartPalette.size],
                                    label = item.category,
                                )
                                Text(
                                    text = "${(item.percentage * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                // Ranked Category Progress Rows
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items.forEachIndexed { idx, entry ->
                        val color = chartPalette[idx % chartPalette.size]
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "${entry.category} (${entry.count})",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = LedgerFormatters.formatMoney(entry.totalCents, currency),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            LinearProgressIndicator(
                                progress = { entry.percentage },
                                color = color,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                strokeCap = StrokeCap.Round,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(
    color: Color,
    label: String,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
