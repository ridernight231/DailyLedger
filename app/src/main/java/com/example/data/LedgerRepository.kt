package com.example.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private const val MAX_AMOUNT_CENTS = 9_999_999_999L
private const val MAX_CATEGORY_LENGTH = 40
private const val MAX_NOTE_LENGTH = 160
private val DATE_KEY_REGEX = Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")

class LedgerRepository(
    private val dao: LedgerDao,
) {
    fun observeTransactions(): Flow<List<LedgerTransaction>> =
        dao.observeAllTransactions().map { entities ->
            entities.map { it.toDomain() }
        }

    fun observePreferences(): Flow<UserPreferences> =
        dao.observePreferences().map { entity ->
            if (entity == null) {
                UserPreferences()
            } else {
                UserPreferences(
                    currencyCode = entity.currencyCode,
                    dailyBudgetCents = entity.dailyBudgetCents,
                    dailyEarnGoalCents = entity.dailyEarnGoalCents,
                )
            }
        }

    suspend fun addTransaction(
        type: TransactionType,
        amountCents: Long,
        category: String,
        note: String,
        dateKey: String,
    ): Result<Unit> = try {
        val cleanCategory = category.trim()
        val cleanNote = note.trim()
        require(amountCents in 1L..MAX_AMOUNT_CENTS) { "Enter an amount greater than 0." }
        require(cleanCategory.length in 1..MAX_CATEGORY_LENGTH) { "Choose a valid category." }
        require(cleanNote.length <= MAX_NOTE_LENGTH) { "Note must be $MAX_NOTE_LENGTH characters or fewer." }
        require(DATE_KEY_REGEX.matches(dateKey)) { "Choose a valid calendar date." }

        val now = System.currentTimeMillis()
        dao.insertTransaction(
            TransactionEntity(
                type = type.name,
                amountCents = amountCents,
                category = cleanCategory,
                note = cleanNote,
                dateKey = dateKey,
                createdAtMillis = now,
                updatedAtMillis = now,
            )
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun updateTransaction(
        transactionId: Long,
        type: TransactionType,
        amountCents: Long,
        category: String,
        note: String,
        dateKey: String,
    ): Result<Unit> = try {
        require(transactionId > 0L) { "Invalid transaction ID." }
        val cleanCategory = category.trim()
        val cleanNote = note.trim()
        require(amountCents in 1L..MAX_AMOUNT_CENTS) { "Enter an amount greater than 0." }
        require(cleanCategory.length in 1..MAX_CATEGORY_LENGTH) { "Choose a valid category." }
        require(cleanNote.length <= MAX_NOTE_LENGTH) { "Note must be $MAX_NOTE_LENGTH characters or fewer." }
        require(DATE_KEY_REGEX.matches(dateKey)) { "Choose a valid calendar date." }

        val existing = dao.getTransactionById(transactionId)
            ?: return Result.failure(IllegalStateException("Entry not found."))
        dao.updateTransaction(
            existing.copy(
                type = type.name,
                amountCents = amountCents,
                category = cleanCategory,
                note = cleanNote,
                dateKey = dateKey,
                updatedAtMillis = System.currentTimeMillis(),
            )
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deleteTransaction(transactionId: Long): Result<Unit> = try {
        require(transactionId > 0L) { "Invalid transaction ID." }
        dao.deleteTransactionById(transactionId)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun savePreferences(
        currency: CurrencyOption,
        dailyBudgetCents: Long,
        dailyEarnGoalCents: Long,
    ): Result<Unit> = try {
        require(dailyBudgetCents in 0L..MAX_AMOUNT_CENTS) { "Daily budget is out of range." }
        require(dailyEarnGoalCents in 0L..MAX_AMOUNT_CENTS) { "Daily goal is out of range." }

        dao.upsertPreferences(
            PreferencesEntity(
                id = 1,
                currencyCode = currency.code,
                dailyBudgetCents = dailyBudgetCents,
                dailyEarnGoalCents = dailyEarnGoalCents,
            )
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    private fun TransactionEntity.toDomain(): LedgerTransaction = LedgerTransaction(
        id = id,
        type = type,
        amountCents = amountCents,
        category = category,
        note = note,
        dateKey = dateKey,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis,
    )
}
