package com.masroofy.data.models

import androidx.room.ColumnInfo
import androidx.room.Entity

@Entity(
    tableName = "exchange_rates",
    primaryKeys = ["from_currency", "to_currency"]
)
data class ExchangeRate(
    @ColumnInfo(name = "from_currency")
    val fromCurrency: String,

    @ColumnInfo(name = "to_currency")
    val toCurrency: String,

    @ColumnInfo(name = "rate")
    val rate: Double,

    @ColumnInfo(name = "last_updated")
    val lastUpdated: String
)