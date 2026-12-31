package com.masroofy.data.repositories

import com.masroofy.data.dao.AccountDao
import com.masroofy.data.models.Account
import kotlinx.coroutines.flow.Flow

class AccountRepository(private val accountDao: AccountDao) {
    val activeAccounts: Flow<List<Account>> = accountDao.getActiveAccounts()
    val archivedAccounts: Flow<List<Account>> = accountDao.getArchivedAccounts()

    suspend fun insertAccount(account: Account) =
        accountDao.insertAccount(account)

    suspend fun updateAccount(account: Account) =
        accountDao.updateAccount(account)

    suspend fun deleteAccount(id: Int) =
        accountDao.deleteAccount(id)

    suspend fun getAccountById(id: Int): Account? =
        accountDao.getAccountById(id)

    // Atomically heal drift between cached account balances and the transactions table.
    // Returns how many accounts were corrected. Safe to run on startup and after a cloud pull.
    suspend fun reconcileAccountBalances(): Int =
        accountDao.reconcileAccountBalances()
}
