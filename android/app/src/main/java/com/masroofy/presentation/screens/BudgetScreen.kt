@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.masroofy.presentation.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.masroofy.R
import com.masroofy.data.models.Budget
import com.masroofy.presentation.ui.components.EmptyState
import com.masroofy.presentation.ui.components.LocalizedLabels
import com.masroofy.presentation.ui.components.formatMoney
import com.masroofy.presentation.ui.components.parsePositiveAmount
import com.masroofy.presentation.viewmodels.MainViewModel
import java.time.Instant
import java.time.YearMonth

@Composable
fun BudgetScreen(navController: NavHostController) {
    val viewModel: MainViewModel = hiltViewModel()
    val budgets by viewModel.activeBudgets.collectAsStateWithLifecycle(emptyList())
    val transactions by viewModel.allTransactions.collectAsStateWithLifecycle(emptyList())
    val categories by viewModel.allCategories.collectAsStateWithLifecycle(emptyList())
    val homeCurrency by viewModel.homeCurrency.collectAsStateWithLifecycle()

    val expenseCategories = categories.filter { it.type == "expense" }

    var showForm by remember { mutableStateOf(false) }
    var budgetName by remember { mutableStateOf("") }
    var budgetAmount by remember { mutableStateOf("") }
    var budgetPeriod by remember { mutableStateOf("month") }
    var selectedCategoryId by remember { mutableStateOf<Int?>(null) }

    val parsedAmount = parsePositiveAmount(budgetAmount)
    val canSave = budgetName.isNotBlank() && parsedAmount != null

    val isEn = LocalizedLabels.isEnglish(LocalContext.current)
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.budgets_title)) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                actions = {
                    IconButton(onClick = { showForm = !showForm }) {
                        Icon(imageVector = Icons.Filled.Add, contentDescription = stringResource(R.string.budgets_add_cd))
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(16.dp)
        ) {
            if (showForm) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.budgets_new_title), fontWeight = FontWeight.SemiBold)
                        OutlinedTextField(
                            value = budgetName,
                            onValueChange = { budgetName = it },
                            label = { Text(stringResource(R.string.budgets_name_label)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = budgetAmount,
                            onValueChange = { budgetAmount = it },
                            label = { Text(stringResource(R.string.budgets_amount_label, homeCurrency)) },
                            isError = budgetAmount.isNotBlank() && parsedAmount == null,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("month" to R.string.budgets_period_month, "week" to R.string.budgets_period_week).forEach { (key, labelRes) ->
                                FilterChip(
                                    selected = budgetPeriod == key,
                                    onClick = { budgetPeriod = key },
                                    label = { Text(stringResource(labelRes)) }
                                )
                            }
                        }
                        if (expenseCategories.isNotEmpty()) {
                            Text(stringResource(R.string.budgets_category_optional), style = MaterialTheme.typography.bodySmall)
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = selectedCategoryId == null,
                                    onClick = { selectedCategoryId = null },
                                    label = { Text(stringResource(R.string.action_all)) }
                                )
                                expenseCategories.forEach { cat ->
                                    FilterChip(
                                        selected = selectedCategoryId == cat.id,
                                        onClick = { selectedCategoryId = cat.id },
                                        label = { Text(LocalizedLabels.categoryName(cat.name, isEn)) }
                                    )
                                }
                            }
                        }
                        Button(
                            onClick = {
                                val amount = parsedAmount ?: return@Button
                                if (budgetName.isBlank()) return@Button
                                val ym = YearMonth.now()
                                val now = Instant.now().toString()
                                viewModel.addBudget(
                                    Budget(
                                        name = budgetName.trim(),
                                        amount = amount,
                                        period = budgetPeriod,
                                        startDate = ym.atDay(1).toString(),
                                        endDate = ym.atEndOfMonth().toString(),
                                        categoryId = selectedCategoryId,
                                        currency = homeCurrency,
                                        createdAt = now,
                                        updatedAt = now
                                    )
                                )
                                budgetName = ""
                                budgetAmount = ""
                                selectedCategoryId = null
                                showForm = false
                            },
                            enabled = canSave,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(stringResource(R.string.budgets_save)) }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (budgets.isEmpty()) {
                    EmptyState(
                        icon = "savings",
                        title = stringResource(R.string.budgets_empty_title),
                        description = stringResource(R.string.budgets_empty_desc),
                        actionLabel = if (showForm) null else stringResource(R.string.budgets_add_cd),
                        onAction = if (showForm) null else ({ showForm = true })
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(4.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(budgets, key = { it.id }) { budget ->
                            val spent = viewModel.computeBudgetSpent(budget, transactions)
                            val catName = budget.categoryId?.let { id ->
                                categories.firstOrNull { it.id == id }?.let { LocalizedLabels.categoryName(it.name, isEn) }
                            }
                            BudgetCard(
                                budget = budget,
                                spentAmount = spent,
                                categoryName = catName,
                                onDelete = { viewModel.deleteBudget(budget.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BudgetCard(
    budget: Budget,
    spentAmount: Double,
    categoryName: String?,
    onDelete: () -> Unit
) {
    val progress = if (budget.amount > 0.0) (spentAmount / budget.amount).toFloat().coerceIn(0f, 1f) else 0f
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = budget.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (categoryName != null) {
                        Text(
                            text = stringResource(R.string.budgets_category_prefix, categoryName),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = stringResource(R.string.budgets_delete_cd),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(R.string.budgets_spent_prefix, formatMoney(spentAmount, budget.currency)), style = MaterialTheme.typography.bodySmall)
                Text(stringResource(R.string.budgets_limit_prefix, formatMoney(budget.amount, budget.currency)), style = MaterialTheme.typography.bodySmall)
            }
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = if (progress < 0.9f) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                strokeCap = StrokeCap.Round
            )
        }
    }
}
