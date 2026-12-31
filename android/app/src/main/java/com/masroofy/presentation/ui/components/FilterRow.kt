package com.masroofy.presentation.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.masroofy.data.models.Account
import com.masroofy.data.models.Category

@Composable
fun TypeFilterRow(
    labels: Map<String, String>,
    selectedType: String,
    onTypeSelected: (String) -> Unit,
) {
    if (labels.isEmpty()) return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        labels.forEach { (key, label) ->
            FilterChip(
                selected = selectedType == key,
                onClick = { onTypeSelected(key) },
                label = { Text(label) },
            )
        }
    }
}

@Composable
fun CategoryFilterRow(
    categories: List<Category>,
    selectedCategoryId: Int?,
    onCategorySelected: (Int) -> Unit,
) {
    if (categories.isEmpty()) return
    val isEn = LocalizedLabels.isEnglish(LocalContext.current)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        categories.forEach { category ->
            FilterChip(
                selected = selectedCategoryId == category.id,
                onClick = { onCategorySelected(category.id) },
                label = { Text(LocalizedLabels.categoryName(category.name, isEn)) },
            )
        }
    }
}

@Composable
fun AccountFilterRow(
    accounts: List<Account>,
    selectedAccountId: Int?,
    onAccountSelected: (Int) -> Unit,
) {
    if (accounts.isEmpty()) return
    val isEn = LocalizedLabels.isEnglish(LocalContext.current)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        accounts.forEach { account ->
            FilterChip(
                selected = selectedAccountId == account.id,
                onClick = { onAccountSelected(account.id) },
                label = { Text(LocalizedLabels.accountName(account.name, isEn)) },
            )
        }
    }
}

@Composable
fun FilterRow(
    typeLabels: Map<String, String>,
    selectedType: String,
    onTypeSelected: (String) -> Unit,
    categories: List<Category> = emptyList(),
    selectedCategoryId: Int? = null,
    onCategorySelected: ((Int) -> Unit)? = null,
    accounts: List<Account> = emptyList(),
    selectedAccountId: Int? = null,
    onAccountSelected: ((Int) -> Unit)? = null,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TypeFilterRow(labels = typeLabels, selectedType = selectedType, onTypeSelected = onTypeSelected)
        if (categories.isNotEmpty()) {
            CategoryFilterRow(categories, selectedCategoryId, onCategorySelected ?: {})
        }
        if (accounts.isNotEmpty()) {
            AccountFilterRow(accounts, selectedAccountId, onAccountSelected ?: {})
        }
    }
}
