package com.masroofy.data.dao

import com.masroofy.data.models.RecurringPayment
import kotlinx.coroutines.flow.Flow
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

@Dao
interface RecurringPaymentDao {
    @Query("SELECT * FROM recurring_payments")
    suspend fun getAllRecurringOnce(): List<RecurringPayment>

    @Query("SELECT * FROM recurring_payments WHERE is_active = 1")
    fun getActiveRecurring(): Flow<List<RecurringPayment>>

    @Query("SELECT * FROM recurring_payments WHERE account_id = :accountId")
    fun getRecurringByAccount(accountId: Int): Flow<List<RecurringPayment>>

    @Query("SELECT * FROM recurring_payments WHERE name LIKE :search")
    fun searchRecurring(search: String): Flow<List<RecurringPayment>>

    @Query("SELECT * FROM recurring_payments WHERE next_due_date <= :date AND is_active = 1")
    fun getUpcomingDueByDate(date: String): Flow<List<RecurringPayment>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecurring(recurring: RecurringPayment)

    @Update
    suspend fun updateRecurring(recurring: RecurringPayment)

    @Query("DELETE FROM recurring_payments WHERE id = :id")
    suspend fun deleteRecurring(id: Int)
}