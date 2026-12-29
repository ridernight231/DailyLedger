package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CurrencyOption
import com.example.data.LedgerCategories
import com.example.data.LedgerFormatters
import com.example.data.LedgerTransaction
import com.example.data.TransactionType
import com.example.ui.theme.DayLedgerThemeTokens
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionSheet(
    editing: LedgerTransaction?,
    initialType: TransactionType,
    initialDateKey: String,
    currency: CurrencyOption,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (TransactionType, Long, String, String, String) -> Unit,
    onDelete: (Long) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val ledgerColors = DayLedgerThemeTokens.ledgerColors

    var type by remember(editing?.id, initialType) {
        mutableStateOf(editing?.transactionType ?: initialType)
    }
    var amountText by remember(editing?.id) {
        mutableStateOf(editing?.let { LedgerFormatters.centsToInputText(it.amountCents) } ?: "")
    }
    var category by remember(editing?.id, initialType) {
        mutableStateOf(
            editing?.category ?: LedgerCategories.forType(initialType).first().name
        )
    }
    var note by remember(editing?.id) {
        mutableStateOf(editing?.note ?: "")
    }
    var dateKey by remember(editing?.id, initialDateKey) {
        mutableStateOf(editing?.dateKey ?: initialDateKey)
    }
    var validationError by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val activeAccent by animateColorAsState(
        targetValue = if (type == TransactionType.INCOME) ledgerColors.income else ledgerColors.expense,
        animationSpec = spring(),
        label = "entryAccent",
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp)
                .navigationBarsPadding()
                .imePadding()
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Sheet Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(if (editing == null) R.string.add_entry else R.string.edit_entry),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (editing != null) {
                    IconButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.testTag("delete_entry_icon_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.delete_entry),
                            tint = ledgerColors.expense,
                        )
                    }
                }
            }

            // Segmented Earned / Spent Toggle
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    TypeTogglePill(
                        label = stringResource(R.string.earned),
                        icon = Icons.Rounded.ArrowDownward,
                        selected = type == TransactionType.INCOME,
                        selectedColor = ledgerColors.income,
                        onClick = {
                            if (type != TransactionType.INCOME) {
                                type = TransactionType.INCOME
                                category = LedgerCategories.income.first().name
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("type_income_button"),
                    )
                    TypeTogglePill(
                        label = stringResource(R.string.spent),
                        icon = Icons.Rounded.ArrowUpward,
                        selected = type == TransactionType.EXPENSE,
                        selectedColor = ledgerColors.expense,
                        onClick = {
                            if (type != TransactionType.EXPENSE) {
                                type = TransactionType.EXPENSE
                                category = LedgerCategories.expense.first().name
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("type_expense_button"),
                    )
                }
            }

            // Amount Input
            OutlinedTextField(
                value = amountText,
                onValueChange = { raw ->
                    val filtered = raw.filter { it.isDigit() || it == '.' }
                    if (filtered.count { it == '.' } <= 1) {
                        amountText = filtered
                        validationError = null
                    }
                },
                label = { Text(stringResource(R.string.amount_label)) },
                prefix = {
                    Text(
                        text = "${currency.symbol} ",
                        style = MaterialTheme.typography.headlineSmall,
                        color = activeAccent,
                    )
                },
                textStyle = MaterialTheme.typography.headlineSmall.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                ),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(16.dp),
                isError = validationError != null,
                supportingText = validationError?.let { msg -> { Text(msg) } },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("entry_amount_input"),
            )

            // Quick amount add chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val quickValues = listOf(10, 25, 50, 100)
                quickValues.forEach { amt ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                val currentCents = LedgerFormatters.parseAmountToCents(amountText) ?: 0L
                                val nextCents = (currentCents + amt * 100L).coerceAtMost(9_999_999_999L)
                                amountText = LedgerFormatters.centsToInputText(nextCents)
                                validationError = null
                            }
                            .testTag("quick_amount_$amt"),
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "+${currency.symbol}$amt",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            // Category Selection
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.category_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    LedgerCategories.forType(type).forEach { meta ->
                        val isSelected = category.equals(meta.name, ignoreCase = true)
                        FilterChip(
                            selected = isSelected,
                            onClick = { category = meta.name },
                            label = { Text(meta.name) },
                            leadingIcon = {
                                Icon(
                                    imageVector = meta.icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = if (type == TransactionType.INCOME) {
                                    ledgerColors.incomeContainer
                                } else {
                                    ledgerColors.expenseContainer
                                },
                                selectedLabelColor = if (type == TransactionType.INCOME) {
                                    ledgerColors.onIncomeContainer
                                } else {
                                    ledgerColors.onExpenseContainer
                                },
                                selectedLeadingIconColor = if (type == TransactionType.INCOME) {
                                    ledgerColors.onIncomeContainer
                                } else {
                                    ledgerColors.onExpenseContainer
                                },
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("category_chip_${meta.name.lowercase()}"),
                        )
                    }
                }
            }

            // Date row
            OutlinedButton(
                onClick = { showDatePicker = true },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, ledgerColors.cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("entry_date_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = stringResource(R.string.choose_date),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = LedgerFormatters.displayDateLabel(dateKey),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            // Note input
            OutlinedTextField(
                value = note,
                onValueChange = { if (it.length <= 160) note = it },
                label = { Text(stringResource(R.string.note_label)) },
                maxLines = 2,
                supportingText = {
                    Text(
                        text = "${note.length}/160",
                        style = MaterialTheme.typography.bodySmall,
                    )
                },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("entry_note_input"),
            )

            // Action Buttons
            Button(
                onClick = {
                    val cents = LedgerFormatters.parseAmountToCents(amountText)
                    if (cents == null || cents <= 0L) {
                        validationError = "Enter an amount greater than 0."
                    } else {
                        onSave(type, cents, category, note.trim(), dateKey)
                    }
                },
                enabled = !isSaving,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = activeAccent,
                    contentColor = if (type == TransactionType.INCOME) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSecondary
                    },
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_entry_button"),
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Text(
                        text = if (editing == null) {
                            if (type == TransactionType.INCOME) "Save Earning" else "Save Expense"
                        } else {
                            "Update Entry"
                        },
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        val initialMillis = remember(dateKey) {
            val utcFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            try {
                utcFormat.parse(dateKey)?.time
            } catch (_: Exception) {
                System.currentTimeMillis()
            }
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val selectedMillis = datePickerState.selectedDateMillis
                        if (selectedMillis != null) {
                            val utcFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                                timeZone = TimeZone.getTimeZone("UTC")
                            }
                            dateKey = utcFormat.format(Date(selectedMillis))
                        }
                        showDatePicker = false
                    }
                ) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showDeleteConfirm && editing != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(stringResource(R.string.delete_confirm_title)) },
            text = { Text(stringResource(R.string.delete_confirm_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(editing.id)
                    },
                    modifier = Modifier.testTag("confirm_delete_button"),
                ) {
                    Text(
                        text = stringResource(R.string.delete_entry),
                        color = ledgerColors.expense,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun TypeTogglePill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    selectedColor: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg by animateColorAsState(
        targetValue = if (selected) selectedColor else androidx.compose.ui.graphics.Color.Transparent,
        animationSpec = spring(),
        label = "pillBg",
    )
    val fg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.surfaceContainerLowest else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = spring(),
        label = "pillFg",
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
            Text(text = label, style = MaterialTheme.typography.labelLarge, color = fg)
        }
    }
}
