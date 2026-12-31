package com.masroofy.data.models

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "accounts")
data class Account(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    @ColumnInfo(name = "name")
    val name: String,

    @ColumnInfo(name = "type")
    val type: String,

    @ColumnInfo(name = "balance")
    var balance: Double = 0.0,

    @ColumnInfo(name = "initial_balance")
    val initialBalance: Double = 0.0,

    @ColumnInfo(name = "subtype")
    val subtype: String = "",

    @ColumnInfo(name = "currency")
    val currency: String = "ILS",

    @ColumnInfo(name = "color")
    val color: String,

    @ColumnInfo(name = "icon")
    val icon: String,

    @ColumnInfo(name = "is_hidden")
    val isHidden: Boolean = false,

    @ColumnInfo(name = "is_archived")
    val isArchived: Boolean = false,

    @ColumnInfo(name = "created_at")
    val createdAt: String = "",

    @ColumnInfo(name = "updated_at")
    var updatedAt: String = ""
)