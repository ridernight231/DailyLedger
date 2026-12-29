package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.CurrencyOption
import com.example.data.DailySummary
import com.example.data.LedgerFormatters
import com.example.data.LedgerTransaction
import com.example.data.TransactionType
import com.example.data.UserPreferences
import com.example.ui.DayLedgerUiData
import com.example.ui.TypeFilter
import com.example.ui.components.TransactionRowCard
import com.example.ui.theme.DayLedgerThemeTokens

@Composable
fun TodayScreen(
    data: DayLedgerUiData,
    onPrevDay: () -> Unit,
    onNextDay: () -> Unit,
    onJumpToToday: () -> Unit,
    onFilterChange: (TypeFilter) -> Unit,
    onAddEntry: (TransactionType) -> Unit,
    onEditEntry: (LedgerTransaction) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ledgerColors = DayLedgerThemeTokens.ledgerColors
    val currency = data.preferences.currency
    val isToday = data.selectedDateKey == LedgerFormatters.todayKey()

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
            // Header: Brand + Date Switcher + Settings
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = LedgerFormatters.displayDateLabel(data.selectedDateKey),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    AnimatedVisibility(visible = !isToday, enter = fadeIn(), exit = fadeOut()) {
                        TextButton(
                            onClick = onJumpToToday,
                            modifier = Modifier.testTag("jump_today_button"),
                        ) {
                            Text(
                                text = stringResource(R.string.jump_to_today),
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("open_settings_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = stringResource(R.string.open_settings),
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }
            }

            // Editorial Hero Net Balance Card
            item(key = "hero_balance") {
                DailyBalanceHeroCard(
                    dateKey = data.selectedDateKey,
                    summary = data.selectedDaySummary,
                    preferences = data.preferences,
                    onPrevDay = onPrevDay,
                    onNextDay = onNextDay,
                )
            }

            // Quick Earned / Spent Entry Triggers
            item(key = "quick_actions") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    QuickActionCard(
                        label = "Add Earning",
                        icon = Icons.Rounded.ArrowDownward,
                        containerColor = ledgerColors.incomeContainer,
                        contentColor = ledgerColors.onIncomeContainer,
                        borderColor = ledgerColors.income.copy(alpha = 0.22f),
                        onClick = { onAddEntry(TransactionType.INCOME) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_add_income_button"),
                    )
                    QuickActionCard(
                        label = "Add Expense",
                        icon = Icons.Rounded.ArrowUpward,
                        containerColor = ledgerColors.expenseContainer,
                        contentColor = ledgerColors.onExpenseContainer,
                        borderColor = ledgerColors.expense.copy(alpha = 0.22f),
                        onClick = { onAddEntry(TransactionType.EXPENSE) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_add_expense_button"),
                    )
                }
            }

            // Optional Goals / Budget Progress
            if (data.preferences.dailyEarnGoalCents > 0L || data.preferences.dailyBudgetCents > 0L) {
                item(key = "targets") {
                    DailyTargetsCard(
                        summary = data.selectedDaySummary,
                        preferences = data.preferences,
                        currency = currency,
                    )
                }
            }

            // Filter Pills & Entry Count Header
            item(key = "filters") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TypeFilterChip(
                            label = stringResource(R.string.filter_all),
                            selected = data.todayFilter == TypeFilter.ALL,
                            onClick = { onFilterChange(TypeFilter.ALL) },
                            testTag = "today_filter_all",
                        )
                        TypeFilterChip(
                            label = stringResource(R.string.earned),
                            selected = data.todayFilter == TypeFilter.INCOME,
                            onClick = { onFilterChange(TypeFilter.INCOME) },
                            testTag = "today_filter_income",
                        )
                        TypeFilterChip(
                            label = stringResource(R.string.spent),
                            selected = data.todayFilter == TypeFilter.EXPENSE,
                            onClick = { onFilterChange(TypeFilter.EXPENSE) },
                            testTag = "today_filter_expense",
                        )
                    }
                    Text(
                        text = "${data.selectedDayTransactions.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Transaction List or Empty State
            if (data.selectedDayTransactions.isEmpty()) {
                item(key = "empty") {
                    EmptyDayLedgerCard(
                        onLogFirst = {
                            val type = if (data.todayFilter == TypeFilter.EXPENSE) {
                                TransactionType.EXPENSE
                            } else {
                                TransactionType.INCOME
                            }
                            onAddEntry(type)
                        },
                    )
                }
            } else {
                items(
                    items = data.selectedDayTransactions,
                    key = { it.id },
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

@Composable
private fun DailyBalanceHeroCard(
    dateKey: String,
    summary: DailySummary,
    preferences: UserPreferences,
    onPrevDay: () -> Unit,
    onNextDay: () -> Unit,
) {
    val ledgerColors = DayLedgerThemeTokens.ledgerColors
    val currency = preferences.currency

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(ledgerColors.heroStart, ledgerColors.heroEnd),
                )
            ),
    ) {
        // Subtle editorial geometric arc texture
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                color = Color.White.copy(alpha = 0.055f),
                radius = size.maxDimension * 0.42f,
                center = Offset(size.width * 0.92f, size.height * 0.12f),
            )
            drawCircle(
                color = Color(0xFFD9A441).copy(alpha = 0.11f),
                radius = size.maxDimension * 0.25f,
                center = Offset(size.width * 0.88f, size.height * 0.86f),
                style = Stroke(width = 2.dp.toPx()),
            )
            drawLine(
                color = Color(0xFFD9A441).copy(alpha = 0.35f),
                start = Offset(20.dp.toPx(), size.height * 0.60f),
                end = Offset(size.width - 20.dp.toPx(), size.height * 0.60f),
                strokeWidth = 1.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Day Stepper Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.net_balance).uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = ledgerColors.onHeroMuted,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onPrevDay,
                        modifier = Modifier.testTag("prev_day_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = stringResource(R.string.previous_day),
                            tint = ledgerColors.onHero,
                        )
                    }
                    Text(
                        text = dateKey.takeLast(5),
                        style = MaterialTheme.typography.labelMedium,
                        color = ledgerColors.onHeroMuted,
                    )
                    IconButton(
                        onClick = onNextDay,
                        modifier = Modifier.testTag("next_day_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.next_day),
                            tint = ledgerColors.onHero,
                        )
                    }
                }
            }

            // Net Balance Figure
            Text(
                text = LedgerFormatters.formatMoney(summary.netCents, currency, showSign = summary.netCents != 0L),
                style = MaterialTheme.typography.displayMedium,
                color = ledgerColors.onHero,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("net_balance_text"),
            )

            // Earned / Spent Split Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                HeroStatChip(
                    label = stringResource(R.string.earned),
                    value = LedgerFormatters.formatMoney(summary.earnedCents, currency),
                    icon = Icons.Rounded.ArrowDownward,
                    tint = Color(0xFF7BE5B7),
                    modifier = Modifier.weight(1f),
                )
                HeroStatChip(
                    label = stringResource(R.string.spent),
                    value = LedgerFormatters.formatMoney(summary.spentCents, currency),
                    icon = Icons.Rounded.ArrowUpward,
                    tint = Color(0xFFFFA591),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun HeroStatChip(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.09f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(16.dp),
            )
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.72f),
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun QuickActionCard(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun DailyTargetsCard(
    summary: DailySummary,
    preferences: UserPreferences,
    currency: CurrencyOption,
) {
    val ledgerColors = DayLedgerThemeTokens.ledgerColors
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, ledgerColors.cardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (preferences.dailyEarnGoalCents > 0L) {
                val progress = (summary.earnedCents.toFloat() / preferences.dailyEarnGoalCents.toFloat()).coerceIn(0f, 1f)
                TargetProgressRow(
                    label = stringResource(R.string.goal_progress),
                    detail = "${LedgerFormatters.formatMoney(summary.earnedCents, currency)} / ${LedgerFormatters.formatMoney(preferences.dailyEarnGoalCents, currency)}",
                    progress = progress,
                    color = ledgerColors.income,
                    trackColor = ledgerColors.incomeContainer,
                )
            }
            if (preferences.dailyBudgetCents > 0L) {
                val overBudget = summary.spentCents > preferences.dailyBudgetCents
                val progress = (summary.spentCents.toFloat() / preferences.dailyBudgetCents.toFloat()).coerceIn(0f, 1f)
                TargetProgressRow(
                    label = stringResource(R.string.budget_progress) + if (overBudget) " · Over" else "",
                    detail = "${LedgerFormatters.formatMoney(summary.spentCents, currency)} / ${LedgerFormatters.formatMoney(preferences.dailyBudgetCents, currency)}",
                    progress = progress,
                    color = if (overBudget) ledgerColors.expense else ledgerColors.gold,
                    trackColor = if (overBudget) ledgerColors.expenseContainer else ledgerColors.goldContainer,
                )
            }
        }
    }
}

@Composable
private fun TargetProgressRow(
    label: String,
    detail: String,
    progress: Float,
    color: Color,
    trackColor: Color,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        LinearProgressIndicator(
            progress = { progress },
            color = color,
            trackColor = trackColor,
            strokeCap = StrokeCap.Round,
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(6.dp)),
        )
    }
}

@Composable
fun TypeFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    val ledgerColors = DayLedgerThemeTokens.ledgerColors
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        shape = RoundedCornerShape(12.dp),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = ledgerColors.cardBorder,
        ),
        modifier = Modifier.testTag(testTag),
    )
}

@Composable
private fun EmptyDayLedgerCard(
    onLogFirst: () -> Unit,
) {
    val ledgerColors = DayLedgerThemeTokens.ledgerColors
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_empty_ledger_1798539403740)
    } else {
        null
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, ledgerColors.cardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AsyncImage(
                model = R.drawable.img_empty_ledger_1798539403740,
                contentDescription = stringResource(R.string.empty_ledger_desc),
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth(0.72f)
                    .aspectRatio(4f / 3f)
                    .clip(RoundedCornerShape(16.dp)),
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.no_entries_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.no_entries_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = onLogFirst,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier.testTag("log_first_entry_button"),
            ) {
                Icon(imageVector = Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.log_first_entry))
            }
        }
    }
}
