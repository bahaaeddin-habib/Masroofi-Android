package com.masroofy.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction as RoomTransaction
import androidx.room.Update
import com.masroofy.data.models.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY date DESC, id DESC")
    suspend fun getAllTransactionsOnce(): List<Transaction>

    @Query("SELECT * FROM transactions ORDER BY date DESC, id DESC")
    fun getAllTransactions(): Flow<List<Transaction>>

    @Query("SELECT * FROM transactions WHERE type = :type ORDER BY date DESC, id DESC")
    fun getTransactionsByType(type: String): Flow<List<Transaction>>

    @Query("SELECT * FROM transactions WHERE account_id = :accountId ORDER BY date DESC, id DESC")
    fun getTransactionsByAccount(accountId: Int): Flow<List<Transaction>>

    @Query("SELECT * FROM transactions WHERE category_id = :categoryId ORDER BY date DESC, id DESC")
    fun getTransactionsByCategory(categoryId: Int): Flow<List<Transaction>>

    @Query("SELECT * FROM transactions WHERE date >= :startDate AND date <= :endDate ORDER BY date DESC, id DESC")
    fun getTransactionsByDateRange(startDate: String, endDate: String): Flow<List<Transaction>>

    @Query("SELECT * FROM transactions WHERE is_recurring = 1")
    fun getRecurringTransactions(): Flow<List<Transaction>>

    @Query("SELECT COUNT(*) FROM transactions WHERE type = :type")
    fun getTransactionCountByType(type: String): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: Transaction): Long

    @Update
    suspend fun updateTransaction(transaction: Transaction)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteTransaction(id: Int): Int

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun getTransactionById(id: Int): Transaction?

    @Query("DELETE FROM transactions")
    suspend fun deleteAllTransactions()

    // User-level duplicate check: same account, type, description, amount, and date.
    // `IS :param` binds null correctly (matches rows whose description is NULL).
    @Query(
        "SELECT COUNT(*) FROM transactions WHERE type = :type AND description IS :description " +
            "AND amount = :amount AND date = :date AND account_id = :accountId"
    )
    suspend fun countDuplicate(
        type: String,
        description: String?,
        amount: Double,
        date: String,
        accountId: Int
    ): Int

    // Cross-table balance adjustment; Room allows a @Query to UPDATE another table.
    @Query("UPDATE accounts SET balance = balance + :delta WHERE id = :accountId")
    suspend fun adjustAccountBalance(accountId: Int, delta: Double)

    @RoomTransaction
    suspend fun recordExpense(transaction: Transaction): Long {
        require(transaction.amount.isFinite() && transaction.amount > 0.0) {
            "Expense amount must be a positive finite number"
        }
        val id = insertTransaction(transaction)
        adjustAccountBalance(transaction.accountId, -transaction.amount)
        return id
    }

    @RoomTransaction
    suspend fun recordIncome(transaction: Transaction): Long {
        require(transaction.amount.isFinite() && transaction.amount > 0.0) {
            "Income amount must be a positive finite number"
        }
        val id = insertTransaction(transaction)
        adjustAccountBalance(transaction.accountId, transaction.amount)
        return id
    }

    /**
     * Record a transfer atomically.
     * [creditedAmount] is the amount added to the destination account (for cross-currency
     * transfers this is the converted value; for same-currency transfers it equals amount).
     * We store [creditedAmount] in `originalCurrencyAmount` when different so reversal is exact.
     */
    @RoomTransaction
    suspend fun recordTransfer(transaction: Transaction, creditedAmount: Double = transaction.amount): Long {
        require(transaction.amount.isFinite() && transaction.amount > 0.0) {
            "Transfer amount must be a positive finite number"
        }
        require(creditedAmount.isFinite() && creditedAmount > 0.0) {
            "Credited transfer amount must be a positive finite number"
        }
        val targetId = requireNotNull(transaction.toAccountId) {
            "Transfer destination account is required"
        }
        require(targetId != transaction.accountId) {
            "Source and destination accounts must be different"
        }
        val normalized = transaction.copy(
            originalCurrencyAmount = if (creditedAmount != transaction.amount) creditedAmount else 0.0
        )
        val id = insertTransaction(normalized)
        adjustAccountBalance(normalized.accountId, -normalized.amount)
        adjustAccountBalance(targetId, creditedAmount)
        return id
    }

    /**
     * Atomically look up the persisted row, delete it, and reverse its balance effect.
     * Uses only DB-stored values so a stale UI click or double-tap can never double-reverse.
     */
    @RoomTransaction
    suspend fun deleteAndReverseById(id: Int): Boolean {
        val existing = getTransactionById(id) ?: return false
        val deletedRows = deleteTransaction(id)
        if (deletedRows == 0) return false
        when (existing.type) {
            "expense" -> adjustAccountBalance(existing.accountId, existing.amount)
            "income" -> adjustAccountBalance(existing.accountId, -existing.amount)
            "transfer" -> {
                adjustAccountBalance(existing.accountId, existing.amount)
                val credited = if (existing.originalCurrencyAmount > 0.0) {
                    existing.originalCurrencyAmount
                } else {
                    existing.amount
                }
                existing.toAccountId?.let { adjustAccountBalance(it, -credited) }
            }
        }
        return true
    }

    /**
     * Atomically read the existing row from DB, reverse its balance effect, persist the
     * update, and apply the new balance effect in a single SQLite transaction.
     */
    @RoomTransaction
    suspend fun updateTransactionBalancedById(updated: Transaction): Boolean {
        require(updated.amount.isFinite() && updated.amount > 0.0) {
            "Transaction amount must be a positive finite number"
        }
        val old = getTransactionById(updated.id) ?: return false
        when (old.type) {
            "expense" -> adjustAccountBalance(old.accountId, old.amount)
            "income" -> adjustAccountBalance(old.accountId, -old.amount)
            "transfer" -> {
                adjustAccountBalance(old.accountId, old.amount)
                val oldCredited = if (old.originalCurrencyAmount > 0.0) {
                    old.originalCurrencyAmount
                } else {
                    old.amount
                }
                old.toAccountId?.let { adjustAccountBalance(it, -oldCredited) }
            }
        }
        updateTransaction(updated)
        when (updated.type) {
            "expense" -> adjustAccountBalance(updated.accountId, -updated.amount)
            "income" -> adjustAccountBalance(updated.accountId, updated.amount)
            "transfer" -> {
                val targetId = updated.toAccountId
                require(targetId != null && targetId != updated.accountId) {
                    "Valid destination account is required for transfer"
                }
                val newCredited = if (updated.originalCurrencyAmount > 0.0) {
                    updated.originalCurrencyAmount
                } else {
                    updated.amount
                }
                adjustAccountBalance(updated.accountId, -updated.amount)
                adjustAccountBalance(targetId, newCredited)
            }
        }
        return true
    }
}
