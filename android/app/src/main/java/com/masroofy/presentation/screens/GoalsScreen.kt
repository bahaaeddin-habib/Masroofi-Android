@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.masroofy.presentation.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.masroofy.R
import com.masroofy.data.models.SavingsGoal
import com.masroofy.presentation.ui.components.EmptyState
import com.masroofy.presentation.ui.components.formatMoney
import com.masroofy.presentation.ui.components.isValidIsoDate
import com.masroofy.presentation.ui.components.parsePositiveAmount
import com.masroofy.presentation.viewmodels.MainViewModel
import java.time.Instant
import java.time.LocalDate
import kotlin.math.roundToInt

@Composable
fun GoalsScreen(navController: NavHostController) {
    val viewModel: MainViewModel = hiltViewModel()
    val goals by viewModel.activeGoals.collectAsStateWithLifecycle(emptyList())
    val homeCurrency by viewModel.homeCurrency.collectAsStateWithLifecycle()

    var showForm by remember { mutableStateOf(false) }
    var goalName by remember { mutableStateOf("") }
    var targetAmount by remember { mutableStateOf("") }
    var targetDate by remember { mutableStateOf(LocalDate.now().plusMonths(6).toString()) }
    var contributingGoal by remember { mutableStateOf<SavingsGoal?>(null) }

    val parsedTarget = parsePositiveAmount(targetAmount)
    val dateValid = isValidIsoDate(targetDate)
    val canSave = goalName.isNotBlank() && parsedTarget != null && dateValid

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.goals_title)) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                actions = {
                    IconButton(onClick = { showForm = !showForm }) {
                        Icon(imageVector = Icons.Filled.Add, contentDescription = stringResource(R.string.goals_add_cd))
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
                        Text(stringResource(R.string.goals_new_title), fontWeight = FontWeight.SemiBold)
                        OutlinedTextField(
                            value = goalName,
                            onValueChange = { goalName = it },
                            label = { Text(stringResource(R.string.goals_name_label)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = targetAmount,
                                onValueChange = { targetAmount = it },
                                label = { Text(stringResource(R.string.budgets_amount_label, homeCurrency)) },
                                isError = targetAmount.isNotBlank() && parsedTarget == null,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = targetDate,
                                onValueChange = { targetDate = it },
                                label = { Text("YYYY-MM-DD") },
                                isError = targetDate.isNotBlank() && !dateValid,
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Button(
                            onClick = {
                                val amount = parsedTarget ?: return@Button
                                if (!canSave) return@Button
                                val now = Instant.now().toString()
                                viewModel.addGoal(
                                    SavingsGoal(
                                        name = goalName.trim(),
                                        targetAmount = amount,
                                        currentAmount = 0.0,
                                        targetDate = targetDate.trim(),
                                        currency = homeCurrency,
                                        createdAt = now,
                                        updatedAt = now
                                    )
                                )
                                goalName = ""
                                targetAmount = ""
                                showForm = false
                            },
                            enabled = canSave,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(stringResource(R.string.goals_save)) }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (goals.isEmpty()) {
                    EmptyState(
                        icon = "savings",
                        title = stringResource(R.string.goals_empty_title),
                        description = stringResource(R.string.goals_empty_desc),
                        actionLabel = if (showForm) null else stringResource(R.string.goals_add_cd),
                        onAction = if (showForm) null else ({ showForm = true })
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(4.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(goals, key = { it.id }) { goal ->
                            GoalCard(
                                goal = goal,
                                onContribute = { contributingGoal = goal },
                                onDelete = { viewModel.deleteGoal(goal.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    contributingGoal?.let { goal ->
        ContributeGoalDialog(
            goal = goal,
            onDismiss = { contributingGoal = null },
            onConfirm = { amount ->
                viewModel.contributeToGoal(goal, amount)
                contributingGoal = null
            }
        )
    }
}

@Composable
private fun ContributeGoalDialog(
    goal: SavingsGoal,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit
) {
    var amountText by remember { mutableStateOf("") }
    val parsed = parsePositiveAmount(amountText)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.goals_contribute_title, goal.name)) },
        text = {
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it },
                label = { Text(stringResource(R.string.budgets_amount_label, goal.currency)) },
                isError = amountText.isNotBlank() && parsed == null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { parsed?.let(onConfirm) },
                enabled = parsed != null
            ) {
                Text(stringResource(R.string.action_add))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}

@Composable
private fun GoalCard(
    goal: SavingsGoal,
    onContribute: () -> Unit,
    onDelete: () -> Unit
) {
    val progress =
        if (goal.targetAmount > 0.0) (goal.currentAmount / goal.targetAmount).toFloat().coerceIn(0f, 1f) else 0f

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = goal.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onContribute) {
                    Text(stringResource(R.string.goals_deposit_btn))
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = stringResource(R.string.goals_delete_cd),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.goals_saved_prefix, formatMoney(goal.currentAmount, goal.currency)), style = MaterialTheme.typography.bodySmall)
                Text(stringResource(R.string.goals_target_prefix, formatMoney(goal.targetAmount, goal.currency)), style = MaterialTheme.typography.bodySmall)
                Text(
                    text = "${(progress * 100).roundToInt()}%",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = if (progress >= 1.0f) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                strokeCap = StrokeCap.Round
            )
            if (goal.targetDate.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.goals_due_prefix, goal.targetDate),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
