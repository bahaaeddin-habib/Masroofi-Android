package com.masroofy.data.dao

import com.masroofy.data.models.SavingsGoal
import kotlinx.coroutines.flow.Flow
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

@Dao
interface SavingsGoalDao {
    @Query("SELECT * FROM savings_goals")
    suspend fun getAllGoalsOnce(): List<SavingsGoal>

    @Query("SELECT * FROM savings_goals WHERE is_active = 1")
    fun getActiveGoals(): Flow<List<SavingsGoal>>

    @Query("SELECT * FROM savings_goals WHERE name = :name")
    suspend fun getGoalByName(name: String): SavingsGoal?

    @Query("SELECT * FROM savings_goals WHERE id = :id")
    suspend fun getGoalById(id: Int): SavingsGoal?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoal(goal: SavingsGoal)

    @Update
    suspend fun updateGoal(goal: SavingsGoal)

    @Query("DELETE FROM savings_goals WHERE id = :id")
    suspend fun deleteGoal(id: Int)
}