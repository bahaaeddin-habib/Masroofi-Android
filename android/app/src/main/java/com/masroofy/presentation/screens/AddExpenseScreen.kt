@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.masroofy.presentation.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.masroofy.R
import com.masroofy.data.CategoryDeduplicator
import com.masroofy.data.models.Account
import com.masroofy.data.models.Category
import com.masroofy.data.models.Transaction
import com.masroofy.presentation.ui.components.LocalizedLabels
import com.masroofy.presentation.ui.components.currencySymbol
import com.masroofy.presentation.ui.components.isValidIsoDate
import com.masroofy.presentation.ui.components.parsePositiveAmount
import com.masroofy.presentation.viewmodels.MainViewModel
import java.time.Instant
import java.time.LocalDate

@Composable
fun AddExpenseScreen(navController: NavHostController) {
    val viewModel: MainViewModel = hiltViewModel()
    var amount by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var selectedAccount by remember { mutableStateOf<Account?>(null) }
    var selectedCategory by remember { mutableStateOf<Category?>(null) }
    var date by remember { mutableStateOf(LocalDate.now().toString()) }
    var isRecurring by remember { mutableStateOf(false) }

    val accounts by viewModel.activeAccounts.collectAsStateWithLifecycle(emptyList())
    val categories by viewModel.allCategories.collectAsStateWithLifecycle(emptyList())

    val expenseCategories = categories
        .filter { it.type == "expense" }
        .distinctBy { CategoryDeduplicator.normalizedKey(it.name, it.type) }
    val parsedAmount = parsePositiveAmount(amount)
    val dateValid = isValidIsoDate(date)
    val canSave = parsedAmount != null && dateValid && selectedAccount != null && selectedCategory != null

    fun save() {
        val validAmount = parsedAmount ?: return
        val account = selectedAccount ?: return
        val category = selectedCategory ?: return
        if (!dateValid) return
        val now = Instant.now().toString()
        val expense = Transaction(
            type = "expense",
            amount = validAmount,
            description = description.trim().ifEmpty { null },
            notes = notes.trim().ifEmpty { null },
            date = date.trim(),
            receiptPath = null,
            isRecurring = isRecurring,
            recurringId = null,
            accountId = account.id,
            categoryId = category.id,
            source = null,
            currency = account.currency,
            originalCurrencyAmount = 0.0,
            createdAt = now,
            updatedAt = now,
        )
        viewModel.addTransaction(expense)
        navController.popBackStack()
    }

    val isEn = LocalizedLabels.isEnglish(LocalContext.current)
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.add_expense_title)) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            OutlinedTextField(
                value = amount,
                onValueChange = { amount = it },
                label = {
                    val sym = selectedAccount?.let { " (${currencySymbol(it.currency)})" } ?: ""
                    Text("${stringResource(R.string.label_amount)}$sym")
                },
                placeholder = { Text("0.00") },
                isError = amount.isNotBlank() && parsedAmount == null,
                supportingText = if (amount.isNotBlank() && parsedAmount == null) {
                    { Text(stringResource(R.string.error_positive_amount)) }
                } else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text(stringResource(R.string.label_description)) },
                placeholder = { Text(stringResource(R.string.add_expense_desc_placeholder)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(stringResource(R.string.label_notes)) },
                placeholder = { Text(stringResource(R.string.label_optional_notes)) },
                modifier = Modifier.fillMaxWidth(),
            )

            Text(stringResource(R.string.add_expense_choose_account), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            if (accounts.isEmpty()) {
                Text(stringResource(R.string.error_no_accounts), style = MaterialTheme.typography.bodySmall)
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    accounts.forEach { account ->
                        FilterChip(
                            selected = selectedAccount?.id == account.id,
                            onClick = { selectedAccount = account },
                            label = { Text("${LocalizedLabels.accountName(account.name, isEn)} (${currencySymbol(account.currency)})") },
                        )
                    }
                }
            }

            Text(stringResource(R.string.add_expense_choose_category), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            if (expenseCategories.isEmpty()) {
                Text(stringResource(R.string.error_no_categories), style = MaterialTheme.typography.bodySmall)
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    expenseCategories.forEach { category ->
                        FilterChip(
                            selected = selectedCategory?.id == category.id,
                            onClick = { selectedCategory = category },
                            label = { Text(LocalizedLabels.categoryName(category.name, isEn)) },
                        )
                    }
                }
            }

            OutlinedTextField(
                value = date,
                onValueChange = { date = it },
                label = { Text(stringResource(R.string.label_date_format)) },
                isError = date.isNotBlank() && !dateValid,
                supportingText = if (date.isNotBlank() && !dateValid) {
                    { Text(stringResource(R.string.error_date_format)) }
                } else null,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(R.string.add_expense_recurring), style = MaterialTheme.typography.bodyMedium)
                FilterChip(
                    selected = isRecurring,
                    onClick = { isRecurring = !isRecurring },
                    label = { Text(stringResource(if (isRecurring) R.string.action_yes else R.string.action_no)) },
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = { save() },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                enabled = canSave,
            ) {
                Text(stringResource(R.string.add_expense_save), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
