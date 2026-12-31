package com.masroofy.data.dao

import com.masroofy.data.models.Budget
import kotlinx.coroutines.flow.Flow
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

@Dao
interface BudgetDao {
    @Query("SELECT * FROM budgets")
    suspend fun getAllBudgetsOnce(): List<Budget>

    @Query("SELECT * FROM budgets WHERE is_active = 1")
    fun getActiveBudgets(): Flow<List<Budget>>

    @Query("SELECT * FROM budgets WHERE category_id = :categoryId")
    fun getBudgetsByCategory(categoryId: Int): Flow<List<Budget>>

    @Query("SELECT * FROM budgets WHERE period = :period")
    fun getBudgetsByPeriod(period: String): Flow<List<Budget>>

    @Query("SELECT * FROM budgets WHERE start_date <= :date AND end_date >= :date")
    suspend fun getCurrentBudget(date: String): Budget?

    @Query("SELECT * FROM budgets WHERE name = :name")
    suspend fun getBudgetByName(name: String): Budget?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBudget(budget: Budget)

    @Update
    suspend fun updateBudget(budget: Budget)

    @Query("DELETE FROM budgets WHERE id = :id")
    suspend fun deleteBudget(id: Int)
}