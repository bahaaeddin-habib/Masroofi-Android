package com.masroofy.data

import com.masroofy.data.models.Account
import com.masroofy.data.models.Transaction

/**
 * Pure, DB-free computation of an account's correct balance from its transactions.
 *
 * This is the source of truth that `reconcileAccountBalances()` uses to detect and heal
 * drift between the denormalized `Account.balance` cache and the `transactions` table.
 * Kept free of Room so it can be unit-tested with plain JUnit (no Robolectric).
 *
 * Formula:
 *   balance = initialBalance
 *             + Σ income        (accountId == this account)
 *             − Σ expense       (accountId == this account)
 *             − Σ transfer_out.amount
 *             + Σ transfer_in.credited
 *
 * where `credited` for a transfer is `originalCurrencyAmount` when > 0 (cross-currency
 * stored value) otherwise `amount` (same-currency), exactly mirroring how
 * [TransactionDao.recordTransfer] / `deleteAndReverseById` apply balance deltas.
 */
object BalanceReconciler {

    /**
     * Returns the expected balance for [account] given the full [transactions] list.
     * Pass the entire transaction set (or any superset that includes this account's
     * rows); the function selects only the relevant rows by [account.id].
     */
    fun expectedBalance(account: Account, transactions: List<Transaction>): Double {
        var balance = account.initialBalance
        for (t in transactions) {
            when (t.type) {
                "income" -> {
                    if (t.accountId == account.id) balance += t.amount
                }
                "expense" -> {
                    if (t.accountId == account.id) balance -= t.amount
                }
                "transfer" -> {
                    if (t.accountId == account.id) balance -= t.amount
                    if (t.toAccountId == account.id) {
                        val credited = if (t.originalCurrencyAmount > 0.0) t.originalCurrencyAmount else t.amount
                        balance += credited
                    }
                }
            }
        }
        return balance
    }

    /** True when [account]'s cached [Account.balance] differs from its recomputed value. */
    fun isDrifted(account: Account, transactions: List<Transaction>): Boolean {
        val expected = expectedBalance(account, transactions)
        // Tolerate tiny floating-point accumulation error from repeated += adjustments.
        return kotlin.math.abs(expected - account.balance) > 1e-9
    }
}
