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
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.masroofy.R
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.masroofy.data.models.Account
import com.masroofy.data.models.Budget
import com.masroofy.data.models.Category
import com.masroofy.data.models.Transaction
import com.masroofy.presentation.QuickAddLaunchRequest
import com.masroofy.presentation.navigation.Routes
import com.masroofy.presentation.ui.components.AccountBadge
import com.masroofy.presentation.ui.components.EditTransactionDialog
import com.masroofy.presentation.ui.components.LocalizedLabels
import com.masroofy.presentation.ui.components.QuickAddBottomSheet
import com.masroofy.presentation.ui.components.WalletCardStack
import com.masroofy.presentation.ui.components.accountIcon
import com.masroofy.presentation.ui.components.categoryIcon
import com.masroofy.presentation.ui.components.currencySymbol
import com.masroofy.presentation.ui.components.formatAmount
import com.masroofy.presentation.ui.components.formatTransactionAmount
import com.masroofy.presentation.ui.components.parseHexColorSafe
import com.masroofy.presentation.ui.components.shortGreetingName
import com.masroofy.presentation.ui.components.transactionTypeLabel
import com.masroofy.presentation.viewmodels.MainViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.launch

private val NavyStart = Color(0xFF101D35)
private val NavyMid = Color(0xFF17324D)
private val EmeraldEnd = Color(0xFF16B98A)
private val CoralRed = Color(0xFFEF6474)

@Composable
fun DashboardScreen(
    navController: NavHostController,
    quickAddRequest: QuickAddLaunchRequest? = null,
    onQuickAddRequestConsumed: () -> Unit = {},
) {
    val viewModel: MainViewModel = hiltViewModel()
    val accounts by viewModel.activeAccounts.collectAsStateWithLifecycle(emptyList())
    val archivedAccounts by viewModel.archivedAccounts.collectAsStateWithLifecycle(emptyList())
    val transactions by viewModel.allTransactions.collectAsStateWithLifecycle(emptyList())
    val budgets by viewModel.activeBudgets.collectAsStateWithLifecycle(emptyList())
    val categories by viewModel.allCategories.collectAsStateWithLifecycle(emptyList())
    val homeCurrency by viewModel.homeCurrency.collectAsStateWithLifecycle()
    val userName by viewModel.profileName.collectAsStateWithLifecycle()
    val hideBalances by viewModel.hideBalances.collectAsStateWithLifecycle()
    val ratesVersion by viewModel.ratesVersion.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showQuickAdd by remember { mutableStateOf(false) }
    var quickAddInitialType by remember { mutableStateOf("expense") }
    var quickAddInitialAmount by remember { mutableStateOf("") }
    var quickAddInitialDescription by remember { mutableStateOf("") }
    var quickAddInitialCurrency by remember { mutableStateOf<String?>(null) }
    var quickAddInitialAccountHint by remember { mutableStateOf<String?>(null) }
    var editingTransaction by remember { mutableStateOf<Transaction?>(null) }
    var contentVisible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { contentVisible = true }

    LaunchedEffect(quickAddRequest) {
        if (quickAddRequest != null) {
            quickAddInitialType = quickAddRequest.type
            quickAddInitialAmount = quickAddRequest.amount
            quickAddInitialDescription = quickAddRequest.description
            quickAddInitialCurrency = quickAddRequest.currency
            quickAddInitialAccountHint = quickAddRequest.accountHint
            showQuickAdd = true
            onQuickAddRequestConsumed()
        }
    }

    val allAccounts = remember(accounts, archivedAccounts) { accounts + archivedAccounts }
    val symbol = currencySymbol(homeCurrency)

    val totalBalance = remember(accounts, homeCurrency, ratesVersion) {
        accounts.sumOf { viewModel.toHomeCurrency(it.balance, it.currency) }
    }
    val totalIncome = remember(transactions, homeCurrency, ratesVersion) {
        transactions.filter { it.type == "income" }
            .sumOf { viewModel.toHomeCurrency(it.amount, it.currency) }
    }
    val totalExpenses = remember(transactions, homeCurrency, ratesVersion) {
        transactions.filter { it.type == "expense" }
            .sumOf { viewModel.toHomeCurrency(it.amount, it.currency) }
    }
    val netFlow = totalIncome - totalExpenses
    val recent = transactions.take(8)

    val context = LocalContext.current
    val isEn = LocalizedLabels.isEnglish(context)
    val formattedDate = remember(isEn) {
        runCatching {
            val locale = if (isEn) Locale.ENGLISH else Locale("ar")
            LocalDate.now().format(DateTimeFormatter.ofPattern("d MMMM yyyy", locale))
        }.getOrDefault(LocalDate.now().toString())
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    quickAddInitialType = "expense"
                    showQuickAdd = true
                },
                containerColor = EmeraldEnd,
                contentColor = Color.White,
                shape = CircleShape,
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp),
                modifier = Modifier.size(60.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = stringResource(R.string.dashboard_quick_add_cd),
                    modifier = Modifier.size(30.dp)
                )
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .animateContentSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Greeting header
            item {
                AnimatedVisibility(
                    visible = contentVisible,
                    enter = fadeIn(tween(350)) + slideInVertically(tween(350)) { -it / 4 }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            val greetingName = shortGreetingName(userName)
                            Text(
                                text = if (greetingName.isNotBlank()) {
                                    stringResource(R.string.dashboard_greeting_name, greetingName)
                                } else {
                                    stringResource(R.string.dashboard_greeting_default)
                                },
                                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 22.sp),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = formattedDate,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .size(44.dp)
                                .clickable { navController.navigate(Routes.INSIGHTS) }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.BarChart,
                                    contentDescription = stringResource(R.string.dashboard_insights_cd),
                                    tint = EmeraldEnd,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Local-only warning card when not signed in with Google
            if (currentUser == null) {
                item {
                    AnimatedVisibility(
                        visible = contentVisible,
                        enter = fadeIn(tween(450)) + slideInVertically(tween(450)) { it / 5 }
                    ) {
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = Color(0xFFFFB300).copy(alpha = 0.12f)
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Warning,
                                    contentDescription = null,
                                    tint = Color(0xFFB26A00),
                                    modifier = Modifier.size(24.dp)
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    val signInCtx = LocalContext.current
                                    Text(
                                        text = stringResource(R.string.local_cloud_warning),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF8A5A00)
                                    )

                                    TextButton(
                                        onClick = {
                                            viewModel.signInWithGoogle(signInCtx) { res, syncOk ->
                                                val uid = res.getOrNull()?.uid.orEmpty()
                                                if (syncOk && uid.isNotBlank()) {
                                                    scope.launch {
                                                        if (viewModel.shouldShowAccountPickerFor(uid)) {
                                                            navController.navigate(Routes.ACCOUNT_PICKER)
                                                        }
                                                    }
                                                }
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 4.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.google_signin_btn),
                                            color = Color(0xFFB26A00),
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Apple Wallet-style stacked account cards
            item {
                AnimatedVisibility(
                    visible = contentVisible,
                    enter = fadeIn(tween(450)) + slideInVertically(tween(450)) { it / 5 }
                ) {
                    WalletCardStack(
                        totalBalance = totalBalance,
                        netFlow = netFlow,
                        homeCurrency = homeCurrency,
                        accounts = accounts,
                        hideBalances = hideBalances,
                        onToggleHideBalances = { viewModel.toggleHideBalances() },
                        onQuickExpense = {
                            quickAddInitialType = "expense"
                            showQuickAdd = true
                        },
                        onQuickIncome = {
                            quickAddInitialType = "income"
                            showQuickAdd = true
                        },
                        onTransfer = { navController.navigate(Routes.TRANSFER) }
                    )
                }
            }

            // Income vs Expense side-by-side summary cards
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SummaryStatCard(
                        title = stringResource(R.string.dashboard_total_income),
                        amount = totalIncome,
                        currencySymbol = symbol,
                        icon = Icons.Filled.ArrowDownward,
                        accentColor = EmeraldEnd,
                        maskedValue = if (hideBalances) "•••••" else null,
                        modifier = Modifier.weight(1f)
                    )
                    SummaryStatCard(
                        title = stringResource(R.string.dashboard_total_expenses),
                        amount = totalExpenses,
                        currencySymbol = symbol,
                        icon = Icons.Filled.ArrowUpward,
                        accentColor = CoralRed,
                        maskedValue = if (hideBalances) "•••••" else null,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Budget summary (if budgets exist)
            if (budgets.isNotEmpty()) {
                item {
                    BudgetSummaryCard(
                        budgets = budgets.take(3),
                        spentOf = { budget -> viewModel.computeBudgetSpent(budget, transactions) },
                        onSeeAll = { navController.navigate(Routes.BUDGETS) }
                    )
                }
            }

            // Recent transactions header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.dashboard_recent_transactions),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (transactions.isNotEmpty()) {
                        TextButton(onClick = { navController.navigate(Routes.TRANSACTIONS) }) {
                            Text(stringResource(R.string.dashboard_see_all), color = EmeraldEnd, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            if (recent.isEmpty()) {
                item {
                    EmptyTransactionsCard(
                        onAddFirst = {
                            quickAddInitialType = "expense"
                            showQuickAdd = true
                        }
                    )
                }
            } else {
                itemsIndexed(recent, key = { _, tx -> tx.id }) { index, tx ->
                    val category = categories.firstOrNull { it.id == tx.categoryId }
                    val account = allAccounts.firstOrNull { it.id == tx.accountId }
                    AnimatedVisibility(
                        visible = contentVisible,
                        enter = fadeIn(tween(300, delayMillis = (index * 45).coerceAtMost(300))) +
                            slideInVertically(tween(300, delayMillis = (index * 45).coerceAtMost(300))) { it / 4 }
                    ) {
                        ModernTransactionCard(
                            transaction = tx,
                            category = category,
                            account = account,
                            onEdit = { editingTransaction = it },
                            onDelete = {
                                viewModel.deleteTransaction(it.id)
                                scope.launch {
                                    snackbarHostState.showSnackbar(context.getString(R.string.snackbar_tx_deleted))
                                }
                            }
                        )
                    }
                }
                item {
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }

    if (showQuickAdd) {
        QuickAddBottomSheet(
            accounts = accounts,
            categories = categories,
            defaultCurrency = homeCurrency,
            initialType = quickAddInitialType,
            initialAmount = quickAddInitialAmount,
            initialDescription = quickAddInitialDescription,
            initialCurrency = quickAddInitialCurrency,
            initialAccountHint = quickAddInitialAccountHint,
            onDismiss = {
                showQuickAdd = false
                quickAddInitialAmount = ""
                quickAddInitialDescription = ""
                quickAddInitialCurrency = null
                quickAddInitialAccountHint = null
            },
            onSave = { tx ->
                viewModel.addTransaction(tx)
                showQuickAdd = false
                quickAddInitialAmount = ""
                quickAddInitialDescription = ""
                quickAddInitialCurrency = null
                quickAddInitialAccountHint = null
                val typeLabel = transactionTypeLabel(context, tx.type)
                val formattedAmt = "\u200E${formatAmount(tx.amount)} ${currencySymbol(tx.currency)}\u200E"
                scope.launch {
                    snackbarHostState.showSnackbar(
                        context.getString(R.string.snackbar_tx_saved, typeLabel, formattedAmt)
                    )
                }
            }
        )
    }

    editingTransaction?.let { tx ->
        EditTransactionDialog(
            transaction = tx,
            onDismiss = { editingTransaction = null },
            onSave = { updated ->
                viewModel.updateTransaction(updated)
                editingTransaction = null
                scope.launch {
                    snackbarHostState.showSnackbar(context.getString(R.string.snackbar_tx_updated))
                }
            }
        )
    }
}

@Composable
private fun HeroBalanceCard(
    totalBalance: Double,
    netFlow: Double,
    currencySymbol: String,
    accountCount: Int,
    onQuickExpense: () -> Unit,
    onQuickIncome: () -> Unit,
    onTransfer: () -> Unit,
) {
    val animatedBalance by animateFloatAsState(
        targetValue = totalBalance.toFloat(),
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "animatedBalance"
    )

    Card(
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(NavyStart, NavyMid, EmeraldEnd)
                    )
                )
                .padding(22.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.AccountBalanceWallet,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.dashboard_total_balance),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.85f)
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
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Text(
                    text = "$currencySymbol ${formatAmount(animatedBalance.toDouble())}",
                    style = MaterialTheme.typography.displaySmall.copy(fontSize = 36.sp),
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = "${stringResource(R.string.dashboard_net_flow_prefix)} ${if (netFlow >= 0) "+" else ""}$currencySymbol ${formatAmount(netFlow)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.85f)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HeroActionPill(
                        label = stringResource(R.string.expense),
                        icon = Icons.Filled.ArrowUpward,
                        onClick = onQuickExpense,
                        modifier = Modifier.weight(1f)
                    )
                    HeroActionPill(
                        label = stringResource(R.string.income),
                        icon = Icons.Filled.ArrowDownward,
                        onClick = onQuickIncome,
                        modifier = Modifier.weight(1f)
                    )
                    HeroActionPill(
                        label = stringResource(R.string.transfer),
                        icon = Icons.Filled.SwapHoriz,
                        onClick = onTransfer,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroActionPill(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.18f),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SummaryStatCard(
    title: String,
    amount: Double,
    currencySymbol: String,
    icon: ImageVector,
    accentColor: Color,
    maskedValue: String? = null,
    modifier: Modifier = Modifier,
) {
    val animatedAmount by animateFloatAsState(
        targetValue = amount.toFloat(),
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "statAnim"
    )
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.14f))
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.outline
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = maskedValue ?: "$currencySymbol ${formatAmount(animatedAmount.toDouble())}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BudgetSummaryCard(
    budgets: List<Budget>,
    spentOf: (Budget) -> Double,
    onSeeAll: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.dashboard_budget_summary),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = onSeeAll) {
                    Text(stringResource(R.string.dashboard_budget_manage), color = EmeraldEnd)
                }
            }
            budgets.forEach { budget ->
                val spent = spentOf(budget)
                val progress = if (budget.amount > 0.0) (spent / budget.amount).toFloat().coerceIn(0f, 1f) else 0f
                val sym = currencySymbol(budget.currency)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(budget.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text(
                            text = "${formatAmount(spent)} / ${formatAmount(budget.amount)} $sym",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = if (progress < 0.85f) EmeraldEnd else CoralRed,
                        trackColor = MaterialTheme.colorScheme.background,
                        strokeCap = StrokeCap.Round
                    )
                }
            }
        }
    }
}

@Composable
private fun ModernTransactionCard(
    transaction: Transaction,
    category: Category?,
    account: Account?,
    onEdit: (Transaction) -> Unit,
    onDelete: (Transaction) -> Unit,
) {
    val isIncome = transaction.type == "income"
    val isTransfer = transaction.type == "transfer"
    val amountColor = when {
        isIncome -> EmeraldEnd
        isTransfer -> Color(0xFF3E64FF)
        else -> CoralRed
    }
    val prefix = when {
        isIncome -> "+"
        isTransfer -> "⇄"
        else -> "-"
    }
    val iconColor = category?.let { parseHexColorSafe(it.color, amountColor) } ?: amountColor
    val iconVector = if (isTransfer) {
        Icons.Filled.SwapHoriz
    } else {
        categoryIcon(category?.icon ?: transaction.type)
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onEdit(transaction) }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(iconColor.copy(alpha = 0.14f))
            ) {
                Icon(
                    imageVector = iconVector,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val ctx = LocalContext.current
                val fallbackCat = category?.let { LocalizedLabels.categoryName(ctx, it.name) }
                Text(
                    text = transaction.description?.ifBlank { null }
                        ?: fallbackCat
                        ?: transactionTypeLabel(ctx, transaction.type),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (account != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.background
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AccountBadge(
                                    account = account,
                                    size = 16.dp,
                                    cornerRadius = 4.dp,
                                    showShadow = false
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = LocalizedLabels.accountName(ctx, account.name),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.outline
                                )
                            }
                        }
                    }
                    Text(
                        text = transaction.date,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatTransactionAmount(transaction.amount, transaction.currency, prefix),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = amountColor,
                    maxLines = 1
                )
                Row {
                    IconButton(
                        onClick = { onEdit(transaction) },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = stringResource(R.string.action_edit),
                            tint = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    IconButton(
                        onClick = { onDelete(transaction) },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = stringResource(R.string.action_delete),
                            tint = CoralRed.copy(alpha = 0.85f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyTransactionsCard(onAddFirst: () -> Unit) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(EmeraldEnd.copy(alpha = 0.14f))
            ) {
                Icon(
                    imageVector = Icons.Filled.ReceiptLong,
                    contentDescription = null,
                    tint = EmeraldEnd,
                    modifier = Modifier.size(30.dp)
                )
            }
            Text(
                text = stringResource(R.string.dashboard_empty_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.dashboard_empty_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.outline,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onAddFirst,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldEnd,
                    contentColor = Color.White
                )
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.dashboard_add_first), fontWeight = FontWeight.Bold)
            }
        }
    }
}
