@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.masroofy.presentation.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.masroofy.R
import com.masroofy.data.models.Category
import com.masroofy.presentation.ui.components.EmptyState
import com.masroofy.presentation.ui.components.LocalizedLabels
import com.masroofy.presentation.viewmodels.MainViewModel
import java.time.Instant

@Composable
fun CategoriesScreen(navController: NavHostController) {
    val viewModel: MainViewModel = hiltViewModel()
    val allCategories by viewModel.allCategories.collectAsStateWithLifecycle(emptyList())
    val customCategories = allCategories.filter { it.isCustom }
    val systemCategories = allCategories.filter { !it.isCustom }
    val homeCurrency by viewModel.homeCurrency.collectAsStateWithLifecycle()

    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.categories_title)) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                actions = {
                    IconButton(onClick = { showAddDialog = true }) {
                        Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.categories_add_cd))
                    }
                }
            )
        }
    ) { padding ->
        if (allCategories.isEmpty()) {
            EmptyState(
                icon = "category",
                title = stringResource(R.string.categories_empty_title),
                description = stringResource(R.string.categories_empty_desc),
                actionLabel = stringResource(R.string.categories_add_cd),
                onAction = { showAddDialog = true },
                modifier = Modifier.padding(padding)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .padding(16.dp),
                contentPadding = PaddingValues(4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    SectionHeader(stringResource(R.string.categories_custom_section))
                }
                if (customCategories.isEmpty()) {
                    item { EmptySectionNote(stringResource(R.string.categories_custom_empty)) }
                } else {
                    items(customCategories, key = { it.id }) { category ->
                        CategoryCard(
                            category = category,
                            onDelete = { viewModel.deleteCategory(category.id) }
                        )
                    }
                }
                item {
                    SectionHeader(stringResource(R.string.categories_system_section), topPadding = true)
                }
                if (systemCategories.isEmpty()) {
                    item { EmptySectionNote(stringResource(R.string.categories_system_empty)) }
                } else {
                    items(systemCategories, key = { it.id }) { category ->
                        CategoryCard(category = category, onDelete = null)
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddCategoryDialog(
            onDismiss = { showAddDialog = false },
            onSave = { name, type, color ->
                val now = Instant.now().toString()
                viewModel.addCategory(
                    Category(
                        name = name,
                        type = type,
                        color = color,
                        icon = if (type == "income") "salary" else "category",
                        isCustom = true,
                        currency = homeCurrency,
                        createdAt = now,
                        updatedAt = now
                    )
                )
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun AddCategoryDialog(
    onDismiss: () -> Unit,
    onSave: (name: String, type: String, color: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("expense") }
    var color by remember { mutableStateOf("#3E64FF") }
    val colors = listOf(
        "#3E64FF" to R.string.color_blue,
        "#2E7D32" to R.string.color_green,
        "#F57C00" to R.string.color_orange,
        "#C2185B" to R.string.color_pink,
        "#7B1FA2" to R.string.color_purple,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.categories_new_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.categories_name_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = type == "expense",
                        onClick = { type = "expense" },
                        label = { Text(stringResource(R.string.expense)) }
                    )
                    FilterChip(
                        selected = type == "income",
                        onClick = { type = "income" },
                        label = { Text(stringResource(R.string.income)) }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    colors.forEach { (hex, labelRes) ->
                        FilterChip(
                            selected = color == hex,
                            onClick = { color = hex },
                            label = { Text(stringResource(labelRes)) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onSave(name.trim(), type, color) },
                enabled = name.isNotBlank()
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}

@Composable
private fun SectionHeader(title: String, topPadding: Boolean = false) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        modifier = if (topPadding) Modifier.padding(top = 12.dp) else Modifier
    )
}

@Composable
private fun EmptySectionNote(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun CategoryCard(
    category: Category,
    onDelete: (() -> Unit)?
) {
    val isIncome = category.type == "income"
    val displayName = LocalizedLabels.categoryName(LocalContext.current, category.name)
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(parseCategoryColor(category.color)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = displayName.take(1).ifEmpty { "?" },
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            if (isIncome) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.error
                        )
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = stringResource(if (isIncome) R.string.income else R.string.expense),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White
                    )
                }
            }
            if (onDelete != null) {
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = stringResource(R.string.categories_delete_cd),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

private fun parseCategoryColor(value: String): Color =
    runCatching { Color(android.graphics.Color.parseColor(value)) }.getOrDefault(Color(0xFF3E64FF))
