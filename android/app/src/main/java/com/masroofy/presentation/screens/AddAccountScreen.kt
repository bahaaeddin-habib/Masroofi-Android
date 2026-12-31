@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.masroofy.presentation.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.masroofy.R
import com.masroofy.data.models.Account
import com.masroofy.presentation.ui.components.parseNonNegativeAmount
import com.masroofy.presentation.viewmodels.MainViewModel
import java.time.Instant

private data class AccountPreset(
    val key: String,
    @StringRes val labelRes: Int,
    val defaultNameAr: String,
    val type: String,
    val color: String,
    val icon: String,
    val accent: Color,
    val logoRes: Int? = null,
    val emoji: String? = null,
)

@Composable
fun AddAccountScreen(navController: NavHostController) {
    val viewModel: MainViewModel = hiltViewModel()

    var selectedPreset by remember { mutableStateOf<String?>(null) }
    var accountName by remember { mutableStateOf("") }
    var accountType by remember { mutableStateOf("cash") }
    var accountIcon by remember { mutableStateOf("account_balance_wallet") }
    var currency by remember { mutableStateOf("ILS") }
    var color by remember { mutableStateOf("#16B98A") }
    var initialBalance by remember { mutableStateOf("") }
    var bopSubtype by remember { mutableStateOf("") }

    val presets = listOf(
        AccountPreset(
            key = "bop",
            labelRes = R.string.bank_bop,
            defaultNameAr = "بنك فلسطين",
            type = "bank",
            color = "#8E0E3B",
            icon = "bank",
            accent = Color(0xFF8E0E3B),
            logoRes = R.drawable.logo_bop,
        ),
        AccountPreset(
            key = "aib",
            labelRes = R.string.bank_aib,
            defaultNameAr = "البنك الإسلامي العربي",
            type = "bank",
            color = "#7A1B6E",
            icon = "aib",
            accent = Color(0xFFA62694),
            logoRes = R.drawable.logo_aib,
        ),
        AccountPreset(
            key = "pib",
            labelRes = R.string.bank_pib,
            defaultNameAr = "البنك الإسلامي الفلسطيني",
            type = "bank",
            color = "#1E3A6D",
            icon = "pib",
            accent = Color(0xFFF5B700),
            logoRes = R.drawable.logo_pib,
        ),
        AccountPreset(
            key = "palpay",
            labelRes = R.string.wallet_palpay,
            defaultNameAr = "بال باي - محفظتي",
            type = "digital",
            color = "#8E24AA",
            icon = "palpay",
            accent = Color(0xFF8E24AA),
            logoRes = R.drawable.logo_palpay,
        ),
        AccountPreset(
            key = "jawwalpay",
            labelRes = R.string.wallet_jawwalpay,
            defaultNameAr = "جوال باي بلس",
            type = "digital",
            color = "#6AB82D",
            icon = "jawwalpay",
            accent = Color(0xFF6AB82D),
            logoRes = R.drawable.logo_jawwalpay,
        ),
        AccountPreset(
            key = "cash",
            labelRes = R.string.account_type_cash,
            defaultNameAr = "كاش",
            type = "cash",
            color = "#16B98A",
            icon = "cash",
            accent = Color(0xFF16B98A),
            emoji = "💵",
        ),
    )

    val accountTypes = listOf(
        "cash" to R.string.account_type_cash,
        "bank" to R.string.account_type_bank,
        "digital" to R.string.account_type_digital,
        "savings" to R.string.account_type_savings,
        "other" to R.string.account_type_other,
    )
    val currencies = listOf("ILS", "USD", "JOD", "EUR")
    val colors = listOf(
        "#16B98A" to R.string.color_emerald,
        "#6AB82D" to R.string.color_jawwal_green,
        "#8E0E3B" to R.string.color_maroon,
        "#7A1B6E" to R.string.color_aib_purple,
        "#1E3A6D" to R.string.color_pib_navy,
        "#8E24AA" to R.string.color_purple,
        "#3E64FF" to R.string.color_blue,
        "#F57C00" to R.string.color_orange,
    )

    val parsedBalance = parseNonNegativeAmount(initialBalance)
    val selectedPresetObj = presets.firstOrNull { it.key == selectedPreset }
    val defaultBopName = if (accountType == "bank" && bopSubtype.isNotBlank()) {
        val bankTitle = if (selectedPresetObj?.type == "bank") {
            stringResource(selectedPresetObj.labelRes)
        } else {
            stringResource(R.string.bank_bop)
        }
        val subDisplay = if (bopSubtype == "توفير") {
            stringResource(R.string.subtype_savings)
        } else {
            stringResource(R.string.subtype_checking)
        }
        "$bankTitle - $subDisplay"
    } else ""
    val canSave = parsedBalance != null && (accountName.isNotBlank() || defaultBopName.isNotBlank())

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.add_account_title)) },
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(stringResource(R.string.add_account_quick_pick), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                presets.forEach { preset ->
                    val isSelected = selectedPreset == preset.key
                    val label = stringResource(preset.labelRes)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) preset.accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
                        shadowElevation = if (isSelected) 2.dp else 1.dp,
                        modifier = Modifier
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) preset.accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                selectedPreset = preset.key
                                accountType = preset.type
                                color = preset.color
                                accountIcon = preset.icon
                                accountName = label
                                bopSubtype = if (preset.type == "bank") "جاري" else ""
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            when {
                                preset.logoRes != null -> {
                                    Image(
                                        painter = painterResource(id = preset.logoRes),
                                        contentDescription = label,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color.White)
                                    )
                                }
                                preset.emoji != null -> {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(preset.accent.copy(alpha = 0.16f))
                                    ) {
                                        Text(preset.emoji, fontSize = 15.sp)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = accountName,
                onValueChange = { accountName = it },
                label = { Text(stringResource(R.string.add_account_name_label)) },
                placeholder = if (defaultBopName.isNotBlank()) {
                    { Text(defaultBopName) }
                } else {
                    { Text(stringResource(R.string.add_account_name_placeholder)) }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text(stringResource(R.string.add_account_type_label), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                accountTypes.forEach { (key, labelRes) ->
                    FilterChip(
                        selected = accountType == key,
                        onClick = {
                            accountType = key
                            if (key != "bank") bopSubtype = ""
                        },
                        label = { Text(stringResource(labelRes)) }
                    )
                }
            }

            if (accountType == "bank") {
                Text(stringResource(R.string.add_account_bank_subtype), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = bopSubtype == "جاري",
                        onClick = { bopSubtype = "جاري" },
                        label = { Text(stringResource(R.string.subtype_checking)) }
                    )
                    FilterChip(
                        selected = bopSubtype == "توفير",
                        onClick = { bopSubtype = "توفير" },
                        label = { Text(stringResource(R.string.subtype_savings)) }
                    )
                }
            }

            Text(stringResource(R.string.add_account_currency), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                currencies.forEach { c ->
                    FilterChip(
                        selected = currency == c,
                        onClick = { currency = c },
                        label = { Text(c) }
                    )
                }
            }

            Text(stringResource(R.string.add_account_color), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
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

            OutlinedTextField(
                value = initialBalance,
                onValueChange = { initialBalance = it },
                label = { Text(stringResource(R.string.add_account_opening_optional)) },
                placeholder = { Text("0.00") },
                isError = initialBalance.isNotBlank() && parsedBalance == null,
                supportingText = if (initialBalance.isNotBlank() && parsedBalance == null) {
                    { Text(stringResource(R.string.error_non_negative_amount)) }
                } else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = {
                    val balance = parsedBalance ?: return@Button
                    val finalName = accountName.trim().ifBlank { defaultBopName }
                    if (finalName.isBlank()) return@Button
                    val now = Instant.now().toString()
                    viewModel.addAccount(
                        Account(
                            name = finalName,
                            type = accountType,
                            balance = balance,
                            initialBalance = balance,
                            currency = currency,
                            color = color,
                            subtype = if (accountType == "bank") bopSubtype else "",
                            icon = accountIcon,
                            createdAt = now,
                            updatedAt = now
                        )
                    )
                    navController.popBackStack()
                },
                enabled = canSave,
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text(stringResource(R.string.add_account_create_btn), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
