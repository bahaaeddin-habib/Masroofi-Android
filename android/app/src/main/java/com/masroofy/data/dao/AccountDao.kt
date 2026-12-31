package com.masroofy.data.dao

import com.masroofy.data.BalanceReconciler
import com.masroofy.data.models.Account
import com.masroofy.data.models.Transaction
import kotlinx.coroutines.flow.Flow
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction as RoomTransaction
import androidx.room.Update

@Dao
interface AccountDao {
    @Query("SELECT * FROM accounts")
    suspend fun getAllAccountsOnce(): List<Account>

    @Query("SELECT * FROM accounts WHERE is_hidden = 0 AND is_archived = 0")
    fun getActiveAccounts(): Flow<List<Account>>

    @Query("SELECT * FROM accounts WHERE is_archived = 1")
    fun getArchivedAccounts(): Flow<List<Account>>

    @Query("SELECT * FROM accounts WHERE name LIKE :search")
    fun searchAccounts(search: String): Flow<List<Account>>

    @Query("SELECT * FROM accounts WHERE id = :id")
    suspend fun getAccountById(id: Int): Account?

    @Query("UPDATE accounts SET balance = balance + :delta WHERE id = :accountId")
    suspend fun adjustBalance(accountId: Int, delta: Double)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccount(account: Account)

    @Update
    suspend fun updateAccount(account: Account)

    @Query("DELETE FROM accounts WHERE id = :id")
    suspend fun deleteAccount(id: Int)

    @Query("UPDATE accounts SET balance = :balance WHERE id = :accountId")
    suspend fun setBalance(accountId: Int, balance: Double)

    @Query("SELECT * FROM transactions")
    suspend fun getAllTransactionsOnce(): List<Transaction>

    /**
     * Atomically heal balance drift: every account's cached `balance` is recomputed from
     * the source-of-truth `transactions` table via [BalanceReconciler] and only the rows
     * that actually drifted are written back. No user data is ever deleted.
     * Returns the number of accounts whose balance was corrected.
     */
    @RoomTransaction
    suspend fun reconcileAccountBalances(): Int {
        val transactions = getAllTransactionsOnce()
        val accounts = getAllAccountsOnce()
        var corrected = 0
        for (account in accounts) {
            val expected = BalanceReconciler.expectedBalance(account, transactions)
            if (BalanceReconciler.isDrifted(account, transactions)) {
                setBalance(account.id, expected)
                corrected++
            }
        }
        return corrected
    }
}
