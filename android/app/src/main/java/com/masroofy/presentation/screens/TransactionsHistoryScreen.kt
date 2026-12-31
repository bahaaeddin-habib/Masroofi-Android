@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.masroofy.presentation.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.masroofy.R
import com.masroofy.data.CategoryDeduplicator
import com.masroofy.data.models.Transaction
import com.masroofy.presentation.navigation.Routes
import com.masroofy.presentation.ui.components.EditTransactionDialog
import com.masroofy.presentation.ui.components.EmptyState
import com.masroofy.presentation.ui.components.FilterRow
import com.masroofy.presentation.ui.components.TransactionList
import com.masroofy.presentation.viewmodels.MainViewModel

@Composable
fun TransactionsHistoryScreen(navController: NavHostController) {
    val viewModel: MainViewModel = hiltViewModel()

    var selectedType by remember { mutableStateOf("all") }
    var selectedCategory by remember { mutableStateOf<Int?>(null) }
    var editingTransaction by remember { mutableStateOf<Transaction?>(null) }

    val allTransactions by viewModel.allTransactions.collectAsStateWithLifecycle(emptyList())
    val categories by viewModel.allCategories.collectAsStateWithLifecycle(emptyList())

    // UI safety net: never present the user two same-name categories of one type.
    val dedupedCategories = categories.distinctBy {
        CategoryDeduplicator.normalizedKey(it.name, it.type)
    }

    val typeLabels = mapOf(
        "all" to stringResource(R.string.transactions_filter_all),
        "expense" to stringResource(R.string.transactions_filter_expense),
        "income" to stringResource(R.string.transactions_filter_income),
        "transfer" to stringResource(R.string.transactions_filter_transfer),
    )

    val filteredTransactions = allTransactions
        .filter { selectedType == "all" || it.type == selectedType }
        .filter { selectedCategory == null || it.categoryId == selectedCategory }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.transactions_title)) }
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            FilterRow(
                typeLabels = typeLabels,
                selectedType = selectedType,
                onTypeSelected = { selectedType = it },
                categories = dedupedCategories,
                selectedCategoryId = selectedCategory,
                onCategorySelected = { id ->
                    selectedCategory = if (selectedCategory == id) null else id
                },
            )

            Spacer(modifier = Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (filteredTransactions.isEmpty()) {
                    EmptyState(
                        icon = "history",
                        title = stringResource(R.string.transactions_empty_title),
                        description = stringResource(R.string.transactions_empty_desc),
                        actionLabel = stringResource(R.string.transactions_add_action),
                        onAction = { navController.navigate(Routes.ADD_EXPENSE) },
                    )
                } else {
                    TransactionList(
                        transactions = filteredTransactions,
                        onEdit = { editingTransaction = it },
                        onDelete = { transaction -> viewModel.deleteTransaction(transaction.id) },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = { navController.navigate(Routes.ADD_EXPENSE) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.transactions_add_new_btn))
            }
        }
    }

    editingTransaction?.let { tx ->
        EditTransactionDialog(
            transaction = tx,
            onDismiss = { editingTransaction = null },
            onSave = { updated ->
                viewModel.updateTransaction(updated)
                editingTransaction = null
            }
        )
    }
}
