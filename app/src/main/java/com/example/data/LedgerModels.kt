package com.example.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Paid
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.ui.graphics.vector.ImageVector
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Currency
import java.util.Date
import java.util.Locale
import kotlin.math.abs

enum class TransactionType {
    INCOME,
    EXPENSE;

    companion object {
        fun fromRaw(raw: String?): TransactionType =
            entries.firstOrNull { it.name == raw } ?: EXPENSE
    }
}

enum class CurrencyOption(
    val code: String,
    val symbol: String,
    val displayName: String,
    val usesDecimals: Boolean = true,
) {
    USD("USD", "$", "US Dollar"),
    BDT("BDT", "৳", "Bangladeshi Taka"),
    EUR("EUR", "€", "Euro"),
    GBP("GBP", "£", "British Pound"),
    INR("INR", "₹", "Indian Rupee"),
    JPY("JPY", "¥", "Japanese Yen", usesDecimals = false),
    CAD("CAD", "CA$", "Canadian Dollar"),
    AUD("AUD", "A$", "Australian Dollar");

    companion object {
        fun fromCode(code: String?): CurrencyOption =
            entries.firstOrNull { it.code == code } ?: USD
    }
}

data class CategoryMeta(
    val name: String,
    val type: TransactionType,
    val icon: ImageVector,
)

object LedgerCategories {
    val income = listOf(
        CategoryMeta("Salary", TransactionType.INCOME, Icons.Rounded.AccountBalanceWallet),
        CategoryMeta("Freelance", TransactionType.INCOME, Icons.Rounded.WorkOutline),
        CategoryMeta("Business", TransactionType.INCOME, Icons.Rounded.Storefront),
        CategoryMeta("Bonus", TransactionType.INCOME, Icons.Rounded.TrendingUp),
        CategoryMeta("Gift", TransactionType.INCOME, Icons.Rounded.CardGiftcard),
        CategoryMeta("Other", TransactionType.INCOME, Icons.Rounded.Paid),
    )

    val expense = listOf(
        CategoryMeta("Food", TransactionType.EXPENSE, Icons.Rounded.Restaurant),
        CategoryMeta("Transport", TransactionType.EXPENSE, Icons.Rounded.DirectionsBus),
        CategoryMeta("Bills", TransactionType.EXPENSE, Icons.Rounded.ReceiptLong),
        CategoryMeta("Shopping", TransactionType.EXPENSE, Icons.Rounded.ShoppingBag),
        CategoryMeta("Health", TransactionType.EXPENSE, Icons.Rounded.LocalHospital),
        CategoryMeta("Other", TransactionType.EXPENSE, Icons.Rounded.Category),
    )

    fun forType(type: TransactionType): List<CategoryMeta> =
        if (type == TransactionType.INCOME) income else expense

    fun iconFor(category: String, type: TransactionType): ImageVector =
        forType(type).firstOrNull { it.name.equals(category, ignoreCase = true) }?.icon
            ?: if (type == TransactionType.INCOME) Icons.Rounded.Paid else Icons.Rounded.Category
}

data class LedgerTransaction(
    val id: Long = 0L,
    val type: String = TransactionType.EXPENSE.name,
    val amountCents: Long = 0L,
    val category: String = "Other",
    val note: String = "",
    val dateKey: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
) {
    val transactionType: TransactionType
        get() = TransactionType.fromRaw(type)
}

data class UserPreferences(
    val currencyCode: String = CurrencyOption.USD.code,
    val dailyBudgetCents: Long = 0L,
    val dailyEarnGoalCents: Long = 0L,
) {
    val currency: CurrencyOption
        get() = CurrencyOption.fromCode(currencyCode)
}

data class DailySummary(
    val dateKey: String,
    val earnedCents: Long,
    val spentCents: Long,
) {
    val netCents: Long get() = earnedCents - spentCents
}

data class CategoryBreakdown(
    val category: String,
    val type: TransactionType,
    val totalCents: Long,
    val percentage: Float,
    val count: Int,
)

object LedgerFormatters {
    private const val DATE_KEY_PATTERN = "yyyy-MM-dd"
    private const val MONTH_KEY_PATTERN = "yyyy-MM"

    fun todayKey(): String = formatDateKey(Calendar.getInstance().time)

    fun formatDateKey(date: Date): String =
        SimpleDateFormat(DATE_KEY_PATTERN, Locale.US).format(date)

    fun formatMonthKey(dateKey: String): String =
        if (dateKey.length >= 7) dateKey.substring(0, 7) else todayKey().substring(0, 7)

    fun parseDateKey(dateKey: String): Date? = try {
        SimpleDateFormat(DATE_KEY_PATTERN, Locale.US).apply { isLenient = false }.parse(dateKey)
    } catch (_: Exception) {
        null
    }

    fun shiftDateKey(dateKey: String, deltaDays: Int): String {
        val cal = Calendar.getInstance()
        val parsed = parseDateKey(dateKey)
        if (parsed != null) cal.time = parsed
        cal.add(Calendar.DAY_OF_YEAR, deltaDays)
        return formatDateKey(cal.time)
    }

    fun shiftMonthKey(monthKey: String, deltaMonths: Int): String {
        val cal = Calendar.getInstance()
        val parsed = parseDateKey("$monthKey-01")
        if (parsed != null) cal.time = parsed
        cal.add(Calendar.MONTH, deltaMonths)
        return SimpleDateFormat(MONTH_KEY_PATTERN, Locale.US).format(cal.time)
    }

    fun displayDateLabel(dateKey: String): String {
        val today = todayKey()
        val yesterday = shiftDateKey(today, -1)
        val tomorrow = shiftDateKey(today, 1)
        val date = parseDateKey(dateKey) ?: return dateKey
        val shortDate = SimpleDateFormat("MMM d", Locale.getDefault()).format(date)
        return when (dateKey) {
            today -> "Today, $shortDate"
            yesterday -> "Yesterday, $shortDate"
            tomorrow -> "Tomorrow, $shortDate"
            else -> SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(date)
        }
    }

    fun displayDayHeader(dateKey: String): String {
        val today = todayKey()
        val yesterday = shiftDateKey(today, -1)
        val date = parseDateKey(dateKey) ?: return dateKey
        val full = SimpleDateFormat("EEE, MMM d, yyyy", Locale.getDefault()).format(date)
        return when (dateKey) {
            today -> "Today · ${SimpleDateFormat("MMM d", Locale.getDefault()).format(date)}"
            yesterday -> "Yesterday · ${SimpleDateFormat("MMM d", Locale.getDefault()).format(date)}"
            else -> full
        }
    }

    fun displayShortWeekday(dateKey: String): String {
        val date = parseDateKey(dateKey) ?: return dateKey.takeLast(2)
        return SimpleDateFormat("EE", Locale.getDefault()).format(date).take(2)
    }

    fun displayMonthLabel(monthKey: String): String {
        val date = parseDateKey("$monthKey-01") ?: return monthKey
        return SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(date)
    }

    fun displayTime(timestampMillis: Long): String {
        val date = Date(timestampMillis)
        return SimpleDateFormat("h:mm a", Locale.getDefault()).format(date)
    }

    fun formatMoney(amountCents: Long, currency: CurrencyOption, showSign: Boolean = false): String {
        val negative = amountCents < 0L
        val absCents = abs(amountCents)
        val majorValue = absCents / 100.0
        val formatted = if (currency == CurrencyOption.BDT) {
            val nf = NumberFormat.getNumberInstance(Locale.US).apply {
                minimumFractionDigits = 2
                maximumFractionDigits = 2
            }
            "${currency.symbol}${nf.format(majorValue)}"
        } else {
            val formatter = NumberFormat.getCurrencyInstance(Locale.US).apply {
                this.currency = Currency.getInstance(currency.code)
                minimumFractionDigits = if (currency.usesDecimals) 2 else 0
                maximumFractionDigits = if (currency.usesDecimals) 2 else 0
            }
            formatter.format(majorValue)
        }
        return when {
            negative -> "-$formatted"
            showSign && amountCents > 0L -> "+$formatted"
            else -> formatted
        }
    }

    fun formatCompactMoney(amountCents: Long, currency: CurrencyOption): String {
        val absCents = abs(amountCents)
        val major = absCents / 100.0
        val sign = if (amountCents < 0L) "-" else ""
        val valueStr = when {
            major >= 1_000_000 -> String.format(Locale.US, "%.1fM", major / 1_000_000.0)
            major >= 1_000 -> String.format(Locale.US, "%.1fk", major / 1_000.0)
            else -> String.format(Locale.US, "%.0f", major)
        }
        return "$sign${currency.symbol}$valueStr"
    }

    fun parseAmountToCents(raw: String): Long? {
        val cleaned = raw.trim().replace(",", "")
        if (cleaned.isEmpty()) return null
        val doubleVal = cleaned.toDoubleOrNull() ?: return null
        if (!doubleVal.isFinite() || doubleVal < 0.0) return null
        val cents = kotlin.math.round(doubleVal * 100.0).toLong()
        return cents.takeIf { it <= 9_999_999_999L }
    }

    fun centsToInputText(cents: Long): String {
        if (cents <= 0L) return ""
        val major = cents / 100L
        val minor = cents % 100L
        return if (minor == 0L) major.toString() else String.format(Locale.US, "%d.%02d", major, minor)
    }
}
