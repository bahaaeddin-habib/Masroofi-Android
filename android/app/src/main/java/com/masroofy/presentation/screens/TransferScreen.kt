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
import com.masroofy.data.models.Account
import com.masroofy.data.models.Transaction
import com.masroofy.presentation.ui.components.LocalizedLabels
import com.masroofy.presentation.ui.components.currencySymbol
import com.masroofy.presentation.ui.components.formatMoney
import com.masroofy.presentation.ui.components.parsePositiveAmount
import com.masroofy.presentation.viewmodels.MainViewModel
import java.time.Instant
import java.time.LocalDate

@Composable
fun TransferScreen(navController: NavHostController) {
    val viewModel: MainViewModel = hiltViewModel()
    var fromAccount by remember { mutableStateOf<Account?>(null) }
    var toAccount by remember { mutableStateOf<Account?>(null) }
    var amount by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }

    val context = LocalContext.current
    val isEn = LocalizedLabels.isEnglish(context)
    val accounts by viewModel.activeAccounts.collectAsStateWithLifecycle(emptyList())
    val parsedAmount = parsePositiveAmount(amount)

    val fromAcc = fromAccount
    val toAcc = toAccount
    val isCrossCurrency = fromAcc != null && toAcc != null &&
        !fromAcc.currency.equals(toAcc.currency, ignoreCase = true)
    val convertedAmount = if (parsedAmount != null && fromAcc != null && toAcc != null && isCrossCurrency) {
        viewModel.convertAmount(parsedAmount, fromAcc.currency, toAcc.currency)
    } else {
        parsedAmount
    }
    val canSave = parsedAmount != null && fromAcc != null && toAcc != null &&
        fromAcc.id != toAcc.id

    fun save() {
        val validAmount = parsedAmount ?: return
        val from = fromAccount ?: return
        val to = toAccount ?: return
        if (from.id == to.id) return
        val credited = convertedAmount ?: validAmount
        val now = Instant.now().toString()
        val transfer = Transaction(
            type = "transfer",
            amount = validAmount,
            description = description.trim().ifEmpty {
                context.getString(
                    R.string.transfer_default_desc,
                    LocalizedLabels.accountName(from.name, isEn),
                    LocalizedLabels.accountName(to.name, isEn)
                )
            },
            notes = null,
            date = LocalDate.now().toString(),
            receiptPath = null,
            isRecurring = false,
            recurringId = null,
            accountId = from.id,
            toAccountId = to.id,
            categoryId = 0,
            source = null,
            currency = from.currency,
            originalCurrencyAmount = if (isCrossCurrency) credited else 0.0,
            createdAt = now,
            updatedAt = now,
        )
        viewModel.addTransaction(transfer, creditedAmount = credited)
        navController.popBackStack()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.transfer_title)) },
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
            Text(stringResource(R.string.transfer_from), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            if (accounts.size < 2) {
                Text(stringResource(R.string.transfer_need_two), style = MaterialTheme.typography.bodySmall)
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    accounts.forEach { account ->
                        FilterChip(
                            selected = fromAccount?.id == account.id,
                            onClick = {
                                fromAccount = account
                                if (toAccount?.id == account.id) toAccount = null
                            },
                            label = { Text("${LocalizedLabels.accountName(account.name, isEn)} (${currencySymbol(account.currency)})") },
                        )
                    }
                }
            }

            Text(stringResource(R.string.transfer_to), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                accounts.forEach { account ->
                    FilterChip(
                        selected = toAccount?.id == account.id,
                        onClick = { toAccount = account },
                        label = { Text("${LocalizedLabels.accountName(account.name, isEn)} (${currencySymbol(account.currency)})") },
                        enabled = account.id != fromAccount?.id,
                    )
                }
            }

            OutlinedTextField(
                value = amount,
                onValueChange = { amount = it },
                label = {
                    val sym = fromAccount?.let { " (${currencySymbol(it.currency)})" } ?: ""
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

            if (isCrossCurrency && parsedAmount != null && convertedAmount != null && toAcc != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(
                            R.string.transfer_credit_preview,
                            formatMoney(convertedAmount, toAcc.currency),
                            LocalizedLabels.accountName(toAcc.name, isEn)
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text(stringResource(R.string.transfer_desc_optional)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = { save() },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                enabled = canSave,
            ) {
                Text(stringResource(R.string.transfer_submit), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
