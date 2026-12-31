package com.masroofy.data.repositories

import com.masroofy.data.dao.BudgetDao
import com.masroofy.data.models.Budget
import kotlinx.coroutines.flow.Flow

class BudgetRepository(private val budgetDao: BudgetDao) {
    val activeBudgets: Flow<List<Budget>> = budgetDao.getActiveBudgets()

    suspend fun insertBudget(budget: Budget) =
        budgetDao.insertBudget(budget)

    suspend fun updateBudget(budget: Budget) =
        budgetDao.updateBudget(budget)

    suspend fun deleteBudget(id: Int) =
        budgetDao.deleteBudget(id)
}
