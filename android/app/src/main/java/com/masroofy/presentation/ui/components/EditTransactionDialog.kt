package com.masroofy.presentation.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.masroofy.R
import com.masroofy.data.models.Transaction
import java.time.Instant

@Composable
fun EditTransactionDialog(
    transaction: Transaction,
    onDismiss: () -> Unit,
    onSave: (Transaction) -> Unit,
) {
    val context = LocalContext.current
    var amountText by remember(transaction.id) { mutableStateOf(transaction.amount.toString()) }
    var description by remember(transaction.id) { mutableStateOf(transaction.description ?: "") }
    var notes by remember(transaction.id) { mutableStateOf(transaction.notes ?: "") }
    var date by remember(transaction.id) { mutableStateOf(transaction.date) }

    val parsedAmount = parsePositiveAmount(amountText)
    val dateValid = isValidIsoDate(date)
    val canSave = parsedAmount != null && dateValid

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.edit_tx_title, transactionTypeLabel(context, transaction.type))) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("${stringResource(R.string.label_amount)} (${currencySymbol(transaction.currency)})") },
                    isError = amountText.isNotBlank() && parsedAmount == null,
                    supportingText = if (amountText.isNotBlank() && parsedAmount == null) {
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
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(stringResource(R.string.label_notes)) },
                    modifier = Modifier.fillMaxWidth(),
                )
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
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = parsedAmount ?: return@Button
                    if (!dateValid) return@Button
                    onSave(
                        transaction.copy(
                            amount = amount,
                            description = description.trim().ifEmpty { null },
                            notes = notes.trim().ifEmpty { null },
                            date = date.trim(),
                            updatedAt = Instant.now().toString(),
                        )
                    )
                },
                enabled = canSave,
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}
