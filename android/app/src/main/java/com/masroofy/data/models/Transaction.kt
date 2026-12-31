package com.masroofy.data.models

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "transactions")
data class Transaction(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    @ColumnInfo(name = "type")
    val type: String, // "expense", "income", or "transfer"

    @ColumnInfo(name = "amount")
    val amount: Double,

    @ColumnInfo(name = "description")
    val description: String?,

    @ColumnInfo(name = "notes")
    val notes: String?,

    @ColumnInfo(name = "date")
    val date: String,

    @ColumnInfo(name = "receipt_path")
    val receiptPath: String?,

    @ColumnInfo(name = "is_recurring")
    val isRecurring: Boolean = false,

    @ColumnInfo(name = "recurring_id")
    var recurringId: Int? = null,

    @ColumnInfo(name = "account_id")
    val accountId: Int,

    @ColumnInfo(name = "to_account_id", defaultValue = "NULL")
    val toAccountId: Int? = null,

    @ColumnInfo(name = "category_id")
    val categoryId: Int,

    @ColumnInfo(name = "source")
    val source: String?, // for income source

    @ColumnInfo(name = "currency")
    val currency: String = "ILS",

    @ColumnInfo(name = "original_currency_amount")
    val originalCurrencyAmount: Double = 0.0,

    @ColumnInfo(name = "created_at")
    val createdAt: String = "",

    @ColumnInfo(name = "updated_at")
    var updatedAt: String = ""
)