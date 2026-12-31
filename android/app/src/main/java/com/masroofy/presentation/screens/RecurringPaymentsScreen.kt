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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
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
import com.masroofy.data.models.RecurringPayment
import com.masroofy.presentation.ui.components.EmptyState
import com.masroofy.presentation.ui.components.LocalizedLabels
import com.masroofy.presentation.ui.components.formatMoney
import com.masroofy.presentation.ui.components.isValidIsoDate
import com.masroofy.presentation.ui.components.parsePositiveAmount
import com.masroofy.presentation.viewmodels.MainViewModel
import java.time.Instant
import java.time.LocalDate

@Composable
fun RecurringPaymentsScreen(navController: NavHostController) {
    val viewModel: MainViewModel = hiltViewModel()
    val recurring by viewModel.activeRecurring.collectAsStateWithLifecycle(emptyList())
    val accounts by viewModel.activeAccounts.collectAsStateWithLifecycle(emptyList())
    val homeCurrency by viewModel.homeCurrency.collectAsStateWithLifecycle()

    val today = LocalDate.now()
    val todayStr = today.toString()

    var showForm by remember { mutableStateOf(false) }
    var paymentName by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var frequency by remember { mutableStateOf("monthly") }
    var nextDueDate by remember { mutableStateOf(today.plusMonths(1).toString()) }
    var selectedAccountId by remember { mutableStateOf(0) }

    LaunchedEffect(accounts) {
        if (selectedAccountId == 0 && accounts.isNotEmpty()) {
            selectedAccountId = accounts.first().id
        }
    }

    val parsedAmount = parsePositiveAmount(amount)
    val dateValid = isValidIsoDate(nextDueDate)
    val canSave = paymentName.isNotBlank() && parsedAmount != null && dateValid && selectedAccountId != 0

    val (upcoming, later) = remember(recurring, today) {
        val sorted = recurring.sortedBy { it.nextDueDate.replace('/', '-') }
        sorted.partition { payment ->
            val normalized = payment.nextDueDate.trim().replace('/', '-')
            runCatching { !LocalDate.parse(normalized).isAfter(today) }.getOrDefault(false)
        }
    }

    val isEn = LocalizedLabels.isEnglish(LocalContext.current)
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.recurring_title)) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                actions = {
                    IconButton(onClick = { showForm = !showForm }) {
                        Icon(imageVector = Icons.Filled.Add, contentDescription = stringResource(R.string.recurring_add_cd))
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
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(stringResource(R.string.recurring_new_title), fontWeight = FontWeight.SemiBold)
                        OutlinedTextField(
                            value = paymentName,
                            onValueChange = { paymentName = it },
                            label = { Text(stringResource(R.string.recurring_name_label)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = amount,
                                onValueChange = { amount = it },
                                label = { Text(stringResource(R.string.label_amount)) },
                                isError = amount.isNotBlank() && parsedAmount == null,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = nextDueDate,
                                onValueChange = { nextDueDate = it },
                                label = { Text("YYYY-MM-DD") },
                                isError = nextDueDate.isNotBlank() && !dateValid,
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                "weekly" to R.string.recurring_freq_weekly,
                                "monthly" to R.string.recurring_freq_monthly,
                                "yearly" to R.string.recurring_freq_yearly
                            ).forEach { (key, labelRes) ->
                                FilterChip(
                                    selected = frequency == key,
                                    onClick = { frequency = key },
                                    label = { Text(stringResource(labelRes)) }
                                )
                            }
                        }
                        if (accounts.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                accounts.forEach { account ->
                                    FilterChip(
                                        selected = selectedAccountId == account.id,
                                        onClick = { selectedAccountId = account.id },
                                        label = { Text(LocalizedLabels.accountName(account.name, isEn)) }
                                    )
                                }
                            }
                        }
                        Button(
                            onClick = {
                                val validAmount = parsedAmount ?: return@Button
                                if (!canSave) return@Button
                                val chosenAccount = accounts.firstOrNull { it.id == selectedAccountId }
                                val now = Instant.now().toString()
                                viewModel.addRecurringPayment(
                                    RecurringPayment(
                                        name = paymentName.trim(),
                                        amount = validAmount,
                                        frequency = frequency,
                                        nextDueDate = nextDueDate.trim(),
                                        startDate = todayStr,
                                        accountId = selectedAccountId,
                                        currency = chosenAccount?.currency ?: homeCurrency,
                                        createdAt = now,
                                        updatedAt = now
                                    )
                                )
                                paymentName = ""
                                amount = ""
                                showForm = false
                            },
                            enabled = canSave,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(stringResource(R.string.recurring_save)) }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (recurring.isEmpty()) {
                    EmptyState(
                        icon = "schedule",
                        title = stringResource(R.string.recurring_empty_title),
                        description = stringResource(R.string.recurring_empty_desc),
                        actionLabel = if (showForm) null else stringResource(R.string.recurring_add_cd),
                        onAction = if (showForm) null else ({ showForm = true })
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(4.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (upcoming.isNotEmpty()) {
                            item {
                                Text(
                                    stringResource(R.string.recurring_due_now),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            items(upcoming, key = { "due_${it.id}" }) { payment ->
                                RecurringPaymentCard(
                                    payment = payment,
                                    onDelete = { viewModel.deleteRecurringPayment(payment.id) }
                                )
                            }
                        }
                        if (later.isNotEmpty()) {
                            item {
                                Text(
                                    stringResource(R.string.recurring_upcoming),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            items(later, key = { "later_${it.id}" }) { payment ->
                                RecurringPaymentCard(
                                    payment = payment,
                                    onDelete = { viewModel.deleteRecurringPayment(payment.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun frequencyLabel(frequency: String): String = when (frequency) {
    "daily" -> stringResource(R.string.recurring_freq_daily)
    "weekly" -> stringResource(R.string.recurring_freq_weekly)
    "monthly" -> stringResource(R.string.recurring_freq_monthly)
    "yearly" -> stringResource(R.string.recurring_freq_yearly)
    else -> frequency
}

@Composable
private fun RecurringPaymentCard(payment: RecurringPayment, onDelete: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(end = 8.dp)
                )
                Text(
                    text = payment.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = stringResource(R.string.recurring_delete_cd),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(R.string.recurring_amount_prefix, formatMoney(payment.amount, payment.currency)), style = MaterialTheme.typography.bodySmall)
                Text(frequencyLabel(payment.frequency), style = MaterialTheme.typography.bodySmall)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.recurring_next_due, payment.nextDueDate),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
