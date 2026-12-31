@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.masroofy.presentation.screens

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.masroofy.R
import com.masroofy.data.models.Account
import com.masroofy.presentation.navigation.Routes
import com.masroofy.presentation.viewmodels.MainViewModel

private val DeepNavy = Color(0xFF101D35)
private val EmeraldGreen = Color(0xFF16B98A)

private data class PickerOption(
    val key: String,
    @StringRes val titleRes: Int,
    @StringRes val subtitleRes: Int,
    val canonicalTitleAr: String,
    val type: String,
    val colorHex: String,
    val accent: Color,
    val icon: String,
    val logoRes: Int? = null,
    val emoji: String? = null,
)

@Composable
fun AccountPickerScreen(navController: NavHostController) {
    val viewModel: MainViewModel = hiltViewModel()
    val homeCurrency by viewModel.homeCurrency.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val options = remember {
        listOf(
            PickerOption(
                key = "bop",
                titleRes = R.string.bank_bop,
                subtitleRes = R.string.picker_sub_bank,
                canonicalTitleAr = "بنك فلسطين",
                type = "bank",
                colorHex = "#8E0E3B",
                accent = Color(0xFF8E0E3B),
                icon = "bank",
                logoRes = R.drawable.logo_bop,
            ),
            PickerOption(
                key = "aib",
                titleRes = R.string.bank_aib,
                subtitleRes = R.string.picker_sub_bank,
                canonicalTitleAr = "البنك الإسلامي العربي",
                type = "bank",
                colorHex = "#7A1B6E",
                accent = Color(0xFFA62694),
                icon = "aib",
                logoRes = R.drawable.logo_aib,
            ),
            PickerOption(
                key = "pib",
                titleRes = R.string.bank_pib,
                subtitleRes = R.string.picker_sub_bank,
                canonicalTitleAr = "البنك الإسلامي الفلسطيني",
                type = "bank",
                colorHex = "#1E3A6D",
                accent = Color(0xFFF5B700),
                icon = "pib",
                logoRes = R.drawable.logo_pib,
            ),
            PickerOption(
                key = "palpay",
                titleRes = R.string.wallet_palpay_full,
                subtitleRes = R.string.picker_sub_wallet,
                canonicalTitleAr = "بال باي - محفظتي",
                type = "digital",
                colorHex = "#8E24AA",
                accent = Color(0xFF8E24AA),
                icon = "palpay",
                logoRes = R.drawable.logo_palpay,
            ),
            PickerOption(
                key = "jawwalpay",
                titleRes = R.string.wallet_jawwalpay,
                subtitleRes = R.string.picker_sub_wallet,
                canonicalTitleAr = "جوال باي بلس",
                type = "digital",
                colorHex = "#6AB82D",
                accent = Color(0xFF6AB82D),
                icon = "jawwalpay",
                logoRes = R.drawable.logo_jawwalpay,
            ),
            PickerOption(
                key = "cash",
                titleRes = R.string.account_type_cash,
                subtitleRes = R.string.picker_sub_cash,
                canonicalTitleAr = "كاش",
                type = "cash",
                colorHex = "#16B98A",
                accent = EmeraldGreen,
                icon = "cash",
                emoji = "💵",
            ),
        )
    }

    var selectedKeys by remember { mutableStateOf(setOf<String>()) }
    var bankSubtypes by remember {
        mutableStateOf(mapOf("bop" to "جاري", "aib" to "جاري", "pib" to "جاري"))
    }
    var isSaving by remember { mutableStateOf(false) }

    fun navigateToDashboard() {
        navController.navigate(Routes.DASHBOARD) {
            popUpTo(0) { inclusive = true }
        }
    }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(68.dp)
                    .clip(CircleShape)
                    .background(EmeraldGreen.copy(alpha = 0.14f))
            ) {
                Icon(
                    imageVector = Icons.Filled.AccountBalanceWallet,
                    contentDescription = null,
                    tint = EmeraldGreen,
                    modifier = Modifier.size(34.dp)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(R.string.picker_headline),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.picker_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.outline,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            options.forEach { option ->
                val title = stringResource(option.titleRes)
                val subtitle = stringResource(option.subtitleRes)
                val isSelected = selectedKeys.contains(option.key)
                val borderColor by animateColorAsState(
                    targetValue = if (isSelected) option.accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
                    animationSpec = tween(200),
                    label = "pickerBorder_${option.key}"
                )
                val bgColor by animateColorAsState(
                    targetValue = if (isSelected) option.accent.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface,
                    animationSpec = tween(200),
                    label = "pickerBg_${option.key}"
                )

                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = bgColor),
                    elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 3.dp else 1.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = borderColor,
                            shape = RoundedCornerShape(18.dp)
                        )
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(enabled = !isSaving) {
                            selectedKeys = if (isSelected) {
                                selectedKeys - option.key
                            } else {
                                selectedKeys + option.key
                            }
                        }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            when {
                                option.logoRes != null -> {
                                    Image(
                                        painter = painterResource(id = option.logoRes),
                                        contentDescription = title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color.White)
                                    )
                                }
                                option.emoji != null -> {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(option.accent.copy(alpha = 0.16f))
                                    ) {
                                        Text(option.emoji, fontSize = 24.sp)
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.outline
                                )
                            }

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(if (isSelected) option.accent else Color.Transparent)
                                    .border(
                                        width = 2.dp,
                                        color = if (isSelected) option.accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                        shape = CircleShape
                                    )
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = stringResource(R.string.picker_selected),
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        // Optional subtype picker for banks (BoP, AIB, PIB)
                        AnimatedVisibility(visible = option.type == "bank" && isSelected) {
                            val currentSubtype = bankSubtypes[option.key] ?: "جاري"
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.picker_subtype_label),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.outline
                                )
                                listOf(
                                    "جاري" to R.string.subtype_checking,
                                    "توفير" to R.string.subtype_savings
                                ).forEach { (sub, labelRes) ->
                                    val subSelected = currentSubtype == sub
                                    FilterChip(
                                        selected = subSelected,
                                        onClick = {
                                            bankSubtypes = bankSubtypes + (option.key to sub)
                                        },
                                        label = {
                                            Text(
                                                text = stringResource(labelRes),
                                                fontWeight = if (subSelected) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = DeepNavy,
                                            selectedLabelColor = Color.White
                                        ),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            Button(
                onClick = {
                    if (isSaving || selectedKeys.isEmpty()) return@Button
                    isSaving = true
                    val selectedAccounts = options
                        .filter { selectedKeys.contains(it.key) }
                        .map { opt ->
                            val isBank = opt.type == "bank"
                            val chosenSubtype = if (isBank) (bankSubtypes[opt.key] ?: "جاري") else ""
                            val localizedTitle = context.getString(opt.titleRes)
                            val localizedSub = if (chosenSubtype == "توفير") {
                                context.getString(R.string.subtype_savings)
                            } else {
                                context.getString(R.string.subtype_checking)
                            }
                            val finalName = if (isBank) {
                                "$localizedTitle - $localizedSub"
                            } else {
                                localizedTitle
                            }
                            Account(
                                name = finalName,
                                type = opt.type,
                                subtype = chosenSubtype,
                                balance = 0.0,
                                initialBalance = 0.0,
                                currency = homeCurrency,
                                color = opt.colorHex,
                                icon = opt.icon,
                            )
                        }
                    viewModel.saveSelectedAccountsAndFinishPicker(selectedAccounts) {
                        navigateToDashboard()
                    }
                },
                enabled = selectedKeys.isNotEmpty() && !isSaving,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldGreen,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.picker_saving))
                } else {
                    Text(
                        text = if (selectedKeys.isEmpty()) {
                            stringResource(R.string.picker_add_selected)
                        } else {
                            stringResource(R.string.picker_add_selected_count, selectedKeys.size)
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            TextButton(
                onClick = {
                    if (isSaving) return@TextButton
                    isSaving = true
                    viewModel.skipAccountPicker {
                        navigateToDashboard()
                    }
                },
                enabled = !isSaving,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.picker_skip),
                    color = MaterialTheme.colorScheme.outline,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
