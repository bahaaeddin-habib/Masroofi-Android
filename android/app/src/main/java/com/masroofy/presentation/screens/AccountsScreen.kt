@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.masroofy.presentation.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.masroofy.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.masroofy.data.models.Account
import com.masroofy.presentation.navigation.Routes
import com.masroofy.domain.DigitNormalizer
import com.masroofy.presentation.ui.components.AccountBadge
import com.masroofy.presentation.ui.components.EmptyState
import com.masroofy.presentation.ui.components.LocalizedLabels
import com.masroofy.presentation.ui.components.SubtypeBadge
import com.masroofy.presentation.ui.components.accountBrandStyle
import com.masroofy.presentation.ui.components.formatSignedAmount
import com.masroofy.presentation.viewmodels.MainViewModel
import kotlin.math.abs

private val EmeraldAccent = Color(0xFF16B98A)
private val CoralNegative = Color(0xFFEF6474)
private val NavyHeroStart = Color(0xFF101D35)
private val NavyHeroMid = Color(0xFF17324D)

@Composable
fun AccountsScreen(navController: NavHostController) {
    val viewModel: MainViewModel = hiltViewModel()
    val activeAccounts by viewModel.activeAccounts.collectAsStateWithLifecycle(emptyList())
    val archivedAccounts by viewModel.archivedAccounts.collectAsStateWithLifecycle(emptyList())
    val homeCurrency by viewModel.homeCurrency.collectAsStateWithLifecycle()
    val ratesVersion by viewModel.ratesVersion.collectAsStateWithLifecycle()

    var pendingDelete by remember { mutableStateOf<Account?>(null) }
    var pendingOpeningBalance by remember { mutableStateOf<Account?>(null) }
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { visible = true }

    val totalBalance = remember(activeAccounts, homeCurrency, ratesVersion) {
        activeAccounts.sumOf { viewModel.toHomeCurrency(it.balance, it.currency) }
    }

    val distributionSegments = remember(activeAccounts, homeCurrency, ratesVersion) {
        val entries = activeAccounts.map { account ->
            val style = accountBrandStyle(account)
            val weight = abs(viewModel.toHomeCurrency(account.balance, account.currency)).coerceAtLeast(0.0)
            Triple(account.name, style.accentColor, weight)
        }
        val totalAbs = entries.sumOf { it.third }
        if (totalAbs <= 0.0) emptyList() else entries.filter { it.third > 0.0 }
    }

    val hideBalances by viewModel.hideBalances.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            // Styled Top Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.accounts_title),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Button(
                    onClick = { navController.navigate(Routes.ADD_ACCOUNT) },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldAccent,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.accounts_new),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (activeAccounts.isEmpty() && archivedAccounts.isEmpty()) {
                EmptyState(
                    icon = "account_balance_wallet",
                    title = stringResource(R.string.accounts_empty_title),
                    description = stringResource(R.string.accounts_empty_desc),
                    actionLabel = stringResource(R.string.accounts_add_action),
                    onAction = { navController.navigate(Routes.ADD_ACCOUNT) },
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .animateContentSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Hero Total Balance Card with distribution bar
                    item {
                        AnimatedVisibility(
                            visible = visible,
                            enter = fadeIn(tween(380)) + slideInVertically(tween(380)) { -it / 5 }
                        ) {
                            AccountsHeroCard(
                                totalBalance = totalBalance,
                                homeCurrency = homeCurrency,
                                accountCount = activeAccounts.size,
                                segments = distributionSegments,
                                hideBalances = hideBalances,
                                onToggleHideBalances = { viewModel.toggleHideBalances() }
                            )
                        }
                    }

                    if (activeAccounts.isNotEmpty()) {
                        item {
                            Text(
                                text = stringResource(R.string.accounts_active),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                            )
                        }
                        itemsIndexed(activeAccounts, key = { _, a -> a.id }) { index, account ->
                            AnimatedVisibility(
                                visible = visible,
                                enter = fadeIn(tween(320, delayMillis = (index * 70).coerceAtMost(350))) +
                                    slideInVertically(tween(320, delayMillis = (index * 70).coerceAtMost(350))) { it / 4 }
                            ) {
                                BrandedAccountCard(
                                    account = account,
                                    hideBalances = hideBalances,
                                    onTransfer = { navController.navigate(Routes.TRANSFER) },
                                    onSetOpeningBalance = { pendingOpeningBalance = account },
                                    onDelete = { pendingDelete = account }
                                )
                            }
                        }
                    }

                    if (archivedAccounts.isNotEmpty()) {
                        item {
                            Text(
                                text = stringResource(R.string.accounts_archived),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.outline,
                                modifier = Modifier.padding(top = 10.dp, bottom = 2.dp)
                            )
                        }
                        itemsIndexed(archivedAccounts, key = { _, a -> "arch_${a.id}" }) { _, account ->
                            BrandedAccountCard(
                                account = account,
                                isArchived = true,
                                hideBalances = hideBalances,
                                onTransfer = null,
                                onSetOpeningBalance = { pendingOpeningBalance = account },
                                onDelete = { pendingDelete = account }
                            )
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { account ->
        val isEn = LocalizedLabels.isEnglish(LocalContext.current)
        val displayAccName = LocalizedLabels.accountName(account.name, isEn)
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            shape = RoundedCornerShape(22.dp),
            icon = { AccountBadge(account = account, size = 48.dp) },
            title = { Text(stringResource(R.string.accounts_delete_title), fontWeight = FontWeight.Bold) },
            text = {
                Text(stringResource(R.string.accounts_delete_msg, displayAccName))
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteAccount(account.id)
                        pendingDelete = null
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CoralNegative,
                        contentColor = Color.White
                    )
                ) {
                    Text(stringResource(R.string.action_delete), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    pendingOpeningBalance?.let { account ->
        OpeningBalanceDialog(
            account = account,
            onSaved = { pendingOpeningBalance = null },
            onDismiss = { pendingOpeningBalance = null }
        )
    }
}

@Composable
private fun OpeningBalanceDialog(
    account: Account,
    onSaved: () -> Unit,
    onDismiss: () -> Unit,
) {
    val viewModel: MainViewModel = hiltViewModel()
    var input by remember { mutableStateOf(formatOpeningBalanceInput(account.initialBalance)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        icon = { AccountBadge(account = account, size = 44.dp, cornerRadius = 12.dp) },
        title = { Text(stringResource(R.string.accounts_opening_balance), fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.accounts_opening_balance_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.outline
                )
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    singleLine = true,
                    label = { Text(stringResource(R.string.accounts_current_balance_label, account.currency.uppercase())) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            val parsed = parseOpeningBalanceInput(input)
            Button(
                onClick = {
                    if (parsed != null) {
                        viewModel.setOpeningBalance(account.id, parsed)
                        onSaved()
                    }
                },
                enabled = parsed != null,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldAccent,
                    contentColor = Color.White
                )
            ) {
                Text(stringResource(R.string.action_save), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

private fun formatOpeningBalanceInput(value: Double): String =
    if (value == 0.0) "" else value.toString()

private fun parseOpeningBalanceInput(raw: String): Double? {
    val cleaned = raw.trim()
    if (cleaned.isEmpty()) return 0.0
    val parsed = DigitNormalizer.parseDecimal(cleaned) ?: return null
    return if (parsed >= 0.0) parsed else null
}

@Composable
private fun AccountsHeroCard(
    totalBalance: Double,
    homeCurrency: String,
    accountCount: Int,
    segments: List<Triple<String, Color, Double>>,
    hideBalances: Boolean = false,
    onToggleHideBalances: () -> Unit = {},
) {
    val animatedTotal by animateFloatAsState(
        targetValue = totalBalance.toFloat(),
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "accountsTotalAnim"
    )

    Card(
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = EmeraldAccent.copy(alpha = 0.25f),
                shape = RoundedCornerShape(24.dp)
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(NavyHeroStart, NavyHeroMid, EmeraldAccent)
                    )
                )
        ) {
            // Subtle decorative glow circle
            Box(
                modifier = Modifier
                    .size(150.dp)
                    .align(Alignment.TopEnd)
                    .offset(x = 40.dp, y = (-48).dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f))
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.AccountBalanceWallet,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.dashboard_total_balance),
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White.copy(alpha = 0.9f),
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color.White.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = homeCurrency.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color.White.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = stringResource(R.string.dashboard_accounts_count, accountCount),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                        if (hideBalances) {
                            IconButton(
                                onClick = onToggleHideBalances,
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Visibility,
                                    contentDescription = stringResource(R.string.show_balances_cd),
                                    tint = Color.White
                                )
                            }
                        } else {
                            IconButton(
                                onClick = onToggleHideBalances,
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.VisibilityOff,
                                    contentDescription = stringResource(R.string.hide_balances_cd),
                                    tint = Color.White
                                )
                            }
                        }
                    }
                }

                Text(
                    text = if (hideBalances) "•••••" else formatSignedAmount(animatedTotal.toDouble(), homeCurrency),
                    style = MaterialTheme.typography.displaySmall.copy(fontSize = 34.sp),
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                // Segmented horizontal distribution bar
                if (segments.isNotEmpty()) {
                    val sumWeight = segments.sumOf { it.third }.coerceAtLeast(1.0)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color.White.copy(alpha = 0.18f)),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            segments.forEach { (_, color, value) ->
                                val fraction = (value / sumWeight).toFloat().coerceAtLeast(0.04f)
                                Box(
                                    modifier = Modifier
                                        .weight(fraction)
                                        .fillMaxHeight()
                                        .background(color)
                                )
                            }
                        }
                        val isEn = LocalizedLabels.isEnglish(LocalContext.current)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            segments.take(3).forEach { (label, color, _) ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(color)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = LocalizedLabels.accountName(label, isEn),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.85f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BrandedAccountCard(
    account: Account,
    isArchived: Boolean = false,
    hideBalances: Boolean = false,
    onTransfer: (() -> Unit)?,
    onSetOpeningBalance: () -> Unit,
    onDelete: () -> Unit,
) {
    val style = accountBrandStyle(account)
    val animatedBalance by animateFloatAsState(
        targetValue = account.balance.toFloat(),
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "accBal_${account.id}"
    )
    val balanceColor = when {
        isArchived -> MaterialTheme.colorScheme.outline
        account.balance < 0.0 -> CoralNegative
        else -> MaterialTheme.colorScheme.onSurface
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isArchived) 0.dp else 2.5.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (isArchived) {
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                } else {
                    style.borderColor
                },
                shape = RoundedCornerShape(20.dp)
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            style.tintBackground.copy(alpha = if (isArchived) 0.03f else 0.14f),
                            Color.Transparent
                        )
                    )
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Start (RTL right): 52.dp rounded logo thumbnail
                AccountBadge(
                    account = account,
                    size = 52.dp,
                    cornerRadius = 15.dp,
                    showShadow = !isArchived
                )

                Spacer(modifier = Modifier.width(12.dp))

                // Middle: Account name + type pill + currency chip
                val isEn = LocalizedLabels.isEnglish(LocalContext.current)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = LocalizedLabels.accountName(account.name, isEn),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isArchived) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = stringResource(R.string.accounts_archived_badge),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = style.accentColor.copy(alpha = 0.13f)
                        ) {
                            Text(
                                text = LocalizedLabels.accountTypeLabel(account.type, isEn),
                                style = MaterialTheme.typography.labelSmall,
                                color = style.accentColor,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                        SubtypeBadge(account = account)
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.background
                        ) {
                            Text(
                                text = account.currency.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.outline,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // End (RTL left): Animated balance + quick Transfer & Delete actions
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = if (hideBalances) "•••••" else formatSignedAmount(animatedBalance.toDouble(), account.currency),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = balanceColor,
                        maxLines = 1
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onSetOpeningBalance,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AccountBalanceWallet,
                                contentDescription = stringResource(R.string.accounts_opening_balance),
                                tint = style.accentColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        if (onTransfer != null) {
                            IconButton(
                                onClick = onTransfer,
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.SwapHoriz,
                                    contentDescription = stringResource(R.string.transfer),
                                    tint = style.accentColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = stringResource(R.string.accounts_delete_cd),
                                tint = CoralNegative.copy(alpha = 0.85f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
