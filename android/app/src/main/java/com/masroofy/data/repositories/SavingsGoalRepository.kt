package com.masroofy.data.repositories

import com.masroofy.data.dao.SavingsGoalDao
import com.masroofy.data.models.SavingsGoal
import kotlinx.coroutines.flow.Flow

class SavingsGoalRepository(private val savingsGoalDao: SavingsGoalDao) {
    val activeGoals: Flow<List<SavingsGoal>> = savingsGoalDao.getActiveGoals()

    suspend fun insertGoal(goal: SavingsGoal) =
        savingsGoalDao.insertGoal(goal)

    suspend fun updateGoal(goal: SavingsGoal) =
        savingsGoalDao.updateGoal(goal)

    suspend fun deleteGoal(id: Int) =
        savingsGoalDao.deleteGoal(id)
}
