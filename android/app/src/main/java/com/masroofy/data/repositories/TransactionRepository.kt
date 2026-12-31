package com.masroofy.data.repositories

import com.masroofy.data.dao.TransactionDao
import com.masroofy.data.models.Transaction
import kotlinx.coroutines.flow.Flow

class TransactionRepository(private val transactionDao: TransactionDao) {
    val allTransactions: Flow<List<Transaction>> = transactionDao.getAllTransactions()
    val expenses: Flow<List<Transaction>> = transactionDao.getTransactionsByType("expense")
    val incomes: Flow<List<Transaction>> = transactionDao.getTransactionsByType("income")

    suspend fun insertTransaction(transaction: Transaction): Long =
        transactionDao.insertTransaction(transaction)

    // Atomic: inserts the transaction and adjusts the affected account balance(s) in one Room transaction.
    suspend fun insertExpense(transaction: Transaction): Long =
        transactionDao.recordExpense(transaction)

    suspend fun insertIncome(transaction: Transaction): Long =
        transactionDao.recordIncome(transaction)

    suspend fun insertTransfer(transaction: Transaction, creditedAmount: Double = transaction.amount): Long =
        transactionDao.recordTransfer(transaction, creditedAmount)

    // Atomic: fetches DB row, deletes it, and reverses its balance effect in one Room transaction.
    suspend fun deleteAndReverse(id: Int): Boolean =
        transactionDao.deleteAndReverseById(id)

    suspend fun getTransactionById(id: Int): Transaction? =
        transactionDao.getTransactionById(id)

    // Atomic: fetches DB row, reverses old balance effect, applies update, and applies new balance effect.
    suspend fun updateTransactionBalanced(updated: Transaction): Boolean =
        transactionDao.updateTransactionBalancedById(updated)

    suspend fun deleteAllTransactions() =
        transactionDao.deleteAllTransactions()

    // Returns the number of existing rows sharing type + description + amount + date + account.
    suspend fun hasDuplicate(transaction: Transaction): Int =
        transactionDao.countDuplicate(
            type = transaction.type,
            description = transaction.description,
            amount = transaction.amount,
            date = transaction.date,
            accountId = transaction.accountId
        )
}
