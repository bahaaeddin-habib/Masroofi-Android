package com.masroofy.data

import com.masroofy.data.models.Account
import com.masroofy.data.models.Transaction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Plain-JUnit (no Robolectric) tests for [BalanceReconciler], the pure source of truth
 * that `AccountDao.reconcileAccountBalances()` uses to heal drift between the cached
 * `Account.balance` and the `transactions` table.
 *
 * The scenario mirrors the real bug on the dashboard:
 *   +400 income (PalPay), -10 expense (PalPay), -80 expense (Bank)
 *   => Bank = -80, PalPay = 390, Total = 310, Income = 400, Expense = 90, Net = 310.
 */
class BalanceReconcilerTest {

    private val bank = Account(id = 1, name = "بنكي", type = "bank", balance = 0.0, initialBalance = 0.0, color = "#3E64FF", icon = "bank")
    private val palPay = Account(id = 2, name = "محفظة", type = "digital", balance = 0.0, initialBalance = 0.0, color = "#F59E0B", icon = "wallet")

    private fun exp(accountId: Int, amount: Double, id: Int) =
        Transaction(id = id, type = "expense", amount = amount, description = null, notes = null, date = "2026-12-28", receiptPath = null, accountId = accountId, categoryId = 1, source = null)
    private fun inc(accountId: Int, amount: Double, id: Int) =
        Transaction(id = id, type = "income", amount = amount, description = null, notes = null, date = "2026-12-28", receiptPath = null, accountId = accountId, categoryId = 8, source = null)
    private fun transfer(accountId: Int, toAccountId: Int, amount: Double, original: Double = 0.0, id: Int) =
        Transaction(id = id, type = "transfer", amount = amount, description = null, notes = null, date = "2026-12-28", receiptPath = null, toAccountId = toAccountId, accountId = accountId, categoryId = 1, source = null, originalCurrencyAmount = original)

    private fun txs(vararg t: Transaction) = t.toList()

    @Test
    fun exact_dashboard_scenario_total_is_310() {
        val transactions = txs(
            inc(2, 400.0, id = 10),  // +400 income, PalPay
            exp(2, 10.0, id = 11),   // -10 expense, PalPay
            exp(1, 80.0, id = 12),   // -80 expense, Bank
        )
        val bankBalance = BalanceReconciler.expectedBalance(bank, transactions)
        val palBalance = BalanceReconciler.expectedBalance(palPay, transactions)

        assertEquals(-80.0, bankBalance, 1e-9)
        assertEquals(390.0, palBalance, 1e-9)
        assertEquals(310.0, bankBalance + palBalance, 1e-9)

        // The cached balances that drifted to 400.0 are, by construction, "drifted".
        val driftedBank = bank.copy(balance = 400.0)
        assertTrue(BalanceReconciler.isDrifted(driftedBank, transactions))
        // A correct cached balance is NOT drifted.
        assertFalse(BalanceReconciler.isDrifted(bank.copy(balance = -80.0), transactions))
    }

    @Test
    fun income_expense_net_flow_match_400_90_310() {
        val transactions = txs(
            inc(2, 400.0, id = 10),
            exp(2, 10.0, id = 11),
            exp(1, 80.0, id = 12),
        )
        val totalIncome = transactions.filter { it.type == "income" }.sumOf { it.amount }
        val totalExpense = transactions.filter { it.type == "expense" }.sumOf { it.amount }
        val netFlow = totalIncome - totalExpense
        assertEquals(400.0, totalIncome, 1e-9)
        assertEquals(90.0, totalExpense, 1e-9)
        assertEquals(310.0, netFlow, 1e-9)
        // And the reconciled total balance equals the net flow when opening balances are 0.
        assertEquals(netFlow, BalanceReconciler.expectedBalance(bank, transactions) + BalanceReconciler.expectedBalance(palPay, transactions), 1e-9)
    }

    @Test
    fun same_currency_transfer_leaves_total_unchanged() {
        // Move 200 Bank -> PalPay same-currency. Source -200, target +200, net 0.
        val transactions = txs(transfer(1, 2, 200.0, original = 0.0, id = 1))
        val bankBalance = BalanceReconciler.expectedBalance(bank, transactions)
        val palBalance = BalanceReconciler.expectedBalance(palPay, transactions)
        assertEquals(-200.0, bankBalance, 1e-9)
        assertEquals(200.0, palBalance, 1e-9)
        assertEquals(0.0, bankBalance + palBalance, 1e-9)
    }

    @Test
    fun cross_currency_transfer_uses_credited_amount_for_target() {
        // 100 "USD-ish" out of source, credited as 360 into target (original > 0).
        val transactions = txs(transfer(1, 2, 100.0, original = 360.0, id = 1))
        val bankBalance = BalanceReconciler.expectedBalance(bank, transactions)
        val palBalance = BalanceReconciler.expectedBalance(palPay, transactions)
        assertEquals(-100.0, bankBalance, 1e-9)
        assertEquals(360.0, palBalance, 1e-9)
    }

    @Test
    fun deleting_a_transaction_restores_the_prior_balance() {
        // Full history: income 400 (PalPay), expense 10 (PalPay), expense 80 (Bank).
        val full = txs(inc(2, 400.0, 10), exp(2, 10.0, 11), exp(1, 80.0, 12))
        assertEquals(-80.0, BalanceReconciler.expectedBalance(bank, full), 1e-9)

        // Deleting the Bank expense (id 12) removes its row; recompute from remaining rows.
        val afterDelete = full.filterNot { it.id == 12 }
        assertEquals(0.0, BalanceReconciler.expectedBalance(bank, afterDelete), 1e-9)
        // PalPay is untouched by deleting a Bank expense.
        assertEquals(390.0, BalanceReconciler.expectedBalance(palPay, afterDelete), 1e-9)
    }

    @Test
    fun editing_a_transaction_reverses_old_and_applies_new() {
        // Edit the Bank expense from 80 to 30: remove the old row, add a new one.
        val oldRows = txs(exp(1, 80.0, 12))
        val newRows = txs(exp(1, 30.0, 12))
        assertEquals(-80.0, BalanceReconciler.expectedBalance(bank, oldRows), 1e-9)
        assertEquals(-30.0, BalanceReconciler.expectedBalance(bank, newRows), 1e-9)
        // Editing the expense 80 -> 30 changes the bank balance by exactly +50
        // (reverse the old -80 effect, apply the new -30 effect): new - old.
        val editDelta = BalanceReconciler.expectedBalance(bank, newRows) - BalanceReconciler.expectedBalance(bank, oldRows)
        assertEquals(50.0, editDelta, 1e-9)
    }

    @Test
    fun opening_balance_is_included_in_expected() {
        // Bank opens at 100, then one 80 expense => 20.
        val openedBank = bank.copy(initialBalance = 100.0)
        val transactions = txs(exp(1, 80.0, 12))
        assertEquals(20.0, BalanceReconciler.expectedBalance(openedBank, transactions), 1e-9)
    }
}
