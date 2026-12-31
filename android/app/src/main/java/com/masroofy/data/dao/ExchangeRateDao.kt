package com.masroofy.data.dao

import com.masroofy.data.models.ExchangeRate
import kotlinx.coroutines.flow.Flow
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface ExchangeRateDao {
    @Query("SELECT * FROM exchange_rates WHERE from_currency = :from AND to_currency = :to")
    fun getRate(from: String, to: String): Flow<ExchangeRate?>

    @Query("SELECT * FROM exchange_rates")
    fun getAllRates(): Flow<List<ExchangeRate>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRate(rate: ExchangeRate)

    @Query("DELETE FROM exchange_rates WHERE from_currency = :from AND to_currency = :to")
    suspend fun deleteRate(from: String, to: String)
}