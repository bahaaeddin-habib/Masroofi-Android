package com.masroofy.presentation.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Work
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

fun categoryIcon(iconKey: String): ImageVector = when (iconKey.lowercase()) {
    "restaurant", "food" -> Icons.Filled.Restaurant
    "car", "transport" -> Icons.Filled.DirectionsCar
    "receipt", "bills" -> Icons.Filled.ReceiptLong
    "shop", "shopping" -> Icons.Filled.ShoppingBag
    "medical", "health" -> Icons.Filled.LocalHospital
    "school", "education" -> Icons.Filled.School
    "movie", "entertainment" -> Icons.Filled.Movie
    "salary", "income" -> Icons.Filled.Payments
    "work", "freelance" -> Icons.Filled.Work
    "transfer" -> Icons.Filled.SwapHoriz
    else -> Icons.Filled.Category
}

fun accountIcon(iconKey: String, type: String = ""): ImageVector = when {
    iconKey.equals("bank", true) || type.equals("bank", true) -> Icons.Filled.AccountBalance
    iconKey.equals("cash", true) || type.equals("cash", true) -> Icons.Filled.Payments
    else -> Icons.Filled.AccountBalanceWallet
}

fun parseHexColorSafe(hex: String, fallback: Color = Color(0xFF16B98A)): Color =
    runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(fallback)
