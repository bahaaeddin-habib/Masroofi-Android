@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.masroofy.presentation.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Savings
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
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.annotation.StringRes
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.masroofy.R
import com.masroofy.data.export.PdfReportGenerator
import com.masroofy.data.export.ReportPdfRequest
import com.masroofy.data.models.Account
import com.masroofy.data.models.Category
import com.masroofy.data.models.Transaction
import com.masroofy.presentation.ui.components.AccountBadge
import com.masroofy.presentation.ui.components.LocalizedLabels
import com.masroofy.presentation.ui.components.accountBrandStyle
import com.masroofy.presentation.ui.components.currencySymbol
import com.masroofy.presentation.ui.components.formatAmount
import com.masroofy.presentation.ui.components.formatSignedAmount
import com.masroofy.presentation.ui.components.parseHexColorSafe
import com.masroofy.presentation.viewmodels.MainViewModel
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private val RepNavy = Color(0xFF101D35)
private val RepNavyMid = Color(0xFF17324D)
private val RepEmerald = Color(0xFF16B98A)
private val RepCoral = Color(0xFFEF6474)

private val DonutPalette = listOf(
    Color(0xFF16B98A),
    Color(0xFFEF6474),
    Color(0xFF3E64FF),
    Color(0xFFF59E0B),
    Color(0xFF8E24AA),
    Color(0xFF00ACC1),
    Color(0xFFEC407A),
    Color(0xFF5C6BC0),
)

private enum class ReportPeriod(@StringRes val labelRes: Int) {
    WEEK(R.string.reports_period_week),
    MONTH(R.string.reports_period_month),
    THREE_MONTHS(R.string.reports_period_3months),
    ALL(R.string.reports_period_all),
}

private fun filterByPeriod(transactions: List<Transaction>, period: ReportPeriod): List<Transaction> {
    if (period == ReportPeriod.ALL) return transactions
    val today = LocalDate.now()
    val startDate = when (period) {
        ReportPeriod.WEEK -> today.minusDays(6)
        ReportPeriod.MONTH -> YearMonth.now().atDay(1)
        ReportPeriod.THREE_MONTHS -> today.minusMonths(3).withDayOfMonth(1)
        ReportPeriod.ALL -> return transactions
    }
    val startStr = startDate.toString()
    return transactions.filter { tx ->
        val normalized = tx.date.trim().replace('/', '-')
        normalized >= startStr
    }
}

private data class CategorySlice(
    val categoryId: Int,
    val name: String,
    val color: Color,
    val amount: Double,
    val percent: Float,
)

private data class AccountSpend(
    val account: Account?,
    val accountId: Int,
    val name: String,
    val color: Color,
    val amount: Double,
    val percent: Float,
)

@Composable
fun ReportsScreen(navController: NavHostController) {
    val viewModel: MainViewModel = hiltViewModel()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val allTransactions by viewModel.allTransactions.collectAsStateWithLifecycle(emptyList())
    val activeAccounts by viewModel.activeAccounts.collectAsStateWithLifecycle(emptyList())
    val archivedAccounts by viewModel.archivedAccounts.collectAsStateWithLifecycle(emptyList())
    val categories by viewModel.allCategories.collectAsStateWithLifecycle(emptyList())
    val homeCurrency by viewModel.homeCurrency.collectAsStateWithLifecycle()
    val userName by viewModel.profileName.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val ratesVersion by viewModel.ratesVersion.collectAsStateWithLifecycle()

    var selectedPeriod by remember { mutableStateOf(ReportPeriod.MONTH) }
    var highlightedCategoryId by remember { mutableStateOf<Int?>(null) }
    var isExportingPdf by remember { mutableStateOf(false) }
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { visible = true }

    val allAccounts = remember(activeAccounts, archivedAccounts) { activeAccounts + archivedAccounts }
    val filteredTransactions = remember(allTransactions, selectedPeriod) {
        filterByPeriod(allTransactions, selectedPeriod)
    }

    // Strict transfer exclusion from all Income/Expense KPIs and charts
    val totalIncome = remember(filteredTransactions, homeCurrency, ratesVersion) {
        filteredTransactions.filter { it.type == "income" }
            .sumOf { viewModel.toHomeCurrency(it.amount, it.currency) }
    }
    val totalExpenses = remember(filteredTransactions, homeCurrency, ratesVersion) {
        filteredTransactions.filter { it.type == "expense" }
            .sumOf { viewModel.toHomeCurrency(it.amount, it.currency) }
    }
    val netSavings = totalIncome - totalExpenses
    val savingsRate = if (totalIncome > 0.0) {
        ((netSavings / totalIncome) * 100.0).coerceIn(-999.0, 100.0)
    } else 0.0

    val isEn = LocalizedLabels.isEnglish(context)
    val categorySlices = remember(filteredTransactions, categories, homeCurrency, ratesVersion, isEn) {
        val grouped = filteredTransactions
            .filter { it.type == "expense" && it.categoryId != 0 }
            .groupBy { it.categoryId }
            .map { (id, list) ->
                id to list.sumOf { viewModel.toHomeCurrency(it.amount, it.currency) }
            }
            .sortedByDescending { it.second }
        val total = grouped.sumOf { it.second }.coerceAtLeast(1.0)
        grouped.mapIndexed { idx, (id, amount) ->
            val cat = categories.firstOrNull { it.id == id }
            val fallback = DonutPalette[idx % DonutPalette.size]
            val color = cat?.let { parseHexColorSafe(it.color, fallback) } ?: fallback
            CategorySlice(
                categoryId = id,
                name = cat?.let { LocalizedLabels.categoryName(it.name, isEn) }
                    ?: context.getString(R.string.reports_category_fallback, id),
                color = color,
                amount = amount,
                percent = (amount / total).toFloat().coerceIn(0f, 1f)
            )
        }
    }

    val accountBreakdown = remember(filteredTransactions, allAccounts, homeCurrency, ratesVersion, isEn) {
        val grouped = filteredTransactions
            .filter { it.type == "expense" }
            .groupBy { it.accountId }
            .map { (id, list) ->
                id to list.sumOf { viewModel.toHomeCurrency(it.amount, it.currency) }
            }
            .sortedByDescending { it.second }
        val total = grouped.sumOf { it.second }.coerceAtLeast(1.0)
        grouped.mapIndexed { idx, (id, amount) ->
            val acc = allAccounts.firstOrNull { it.id == id }
            val color = acc?.let { accountBrandStyle(it).accentColor } ?: DonutPalette[idx % DonutPalette.size]
            AccountSpend(
                account = acc,
                accountId = id,
                name = acc?.let { LocalizedLabels.accountName(it.name, isEn) }
                    ?: context.getString(R.string.reports_account_fallback, id),
                color = color,
                amount = amount,
                percent = (amount / total).toFloat().coerceIn(0f, 1f)
            )
        }
    }

    fun exportPdf() {
        if (isExportingPdf) return
        isExportingPdf = true
        val resolvedName = userName.ifBlank { currentUser?.displayName ?: context.getString(R.string.reports_default_user) }
        val request = ReportPdfRequest(
            userName = resolvedName,
            userEmail = currentUser?.email,
            periodLabel = context.getString(selectedPeriod.labelRes),
            homeCurrency = homeCurrency,
            totalIncome = totalIncome,
            totalExpenses = totalExpenses,
            netSavings = netSavings,
            categoryBreakdown = categorySlices.map { Triple(it.name, it.color.toArgb(), it.amount) },
            accountBreakdown = accountBreakdown.map { Triple(it.name, it.color.toArgb(), it.amount) },
            transactions = filteredTransactions,
            categoryNameMap = categories.associate { it.id to LocalizedLabels.categoryName(it.name, isEn) },
            accountNameMap = allAccounts.associate { it.id to LocalizedLabels.accountName(it.name, isEn) },
            convertToHome = { amt, cur -> viewModel.toHomeCurrency(amt, cur) }
        )
        scope.launch {
            val result = PdfReportGenerator.generateReportPdf(context, request)
            isExportingPdf = false
            result.onSuccess { saved ->
                val locationMessage = if (saved is PdfReportGenerator.SavedReport.AppFile) {
                    context.getString(R.string.reports_pdf_saved_app)
                } else {
                    context.getString(R.string.reports_pdf_saved_downloads)
                }
                val snackbarAction = snackbarHostState.showSnackbar(
                    message = locationMessage,
                    actionLabel = context.getString(R.string.action_open),
                    duration = SnackbarDuration.Long
                )
                if (snackbarAction == SnackbarResult.ActionPerformed) {
                    PdfReportGenerator.openPdf(context, saved).onFailure { err ->
                        snackbarHostState.showSnackbar(err.message ?: context.getString(R.string.reports_pdf_open_error))
                    }
                }
            }.onFailure { err ->
                snackbarHostState.showSnackbar(err.message ?: context.getString(R.string.reports_pdf_create_error))
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            // Modern Top Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.reports_title),
                    style = MaterialTheme.typography.headlineMedium.copy(fontSize = 22.sp),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = { exportPdf() },
                    enabled = !isExportingPdf,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RepEmerald,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp)
                ) {
                    if (isExportingPdf) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.PictureAsPdf,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.reports_export_pdf),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Period filter chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReportPeriod.entries.forEach { period ->
                    val selected = selectedPeriod == period
                    FilterChip(
                        selected = selected,
                        onClick = {
                            selectedPeriod = period
                            highlightedCategoryId = null
                        },
                        label = {
                            Text(
                                text = stringResource(period.labelRes),
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RepNavy,
                            selectedLabelColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .animateContentSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // KPI Summary Strip
                item {
                    AnimatedVisibility(
                        visible = visible,
                        enter = fadeIn(tween(350)) + slideInVertically(tween(350)) { -it / 6 }
                    ) {
                        val periodLabel = stringResource(selectedPeriod.labelRes)
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            NetSavingsHeroCard(
                                netSavings = netSavings,
                                savingsRate = savingsRate,
                                currency = homeCurrency,
                                periodLabel = periodLabel
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ReportStatCard(
                                    label = stringResource(R.string.dashboard_total_income),
                                    amount = totalIncome,
                                    currency = homeCurrency,
                                    icon = Icons.Filled.ArrowDownward,
                                    accent = RepEmerald,
                                    modifier = Modifier.weight(1f)
                                )
                                ReportStatCard(
                                    label = stringResource(R.string.dashboard_total_expenses),
                                    amount = totalExpenses,
                                    currency = homeCurrency,
                                    icon = Icons.Filled.ArrowUpward,
                                    accent = RepCoral,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                if (filteredTransactions.none { it.type == "income" || it.type == "expense" }) {
                    item {
                        ReportsEmptyCard(periodLabel = stringResource(selectedPeriod.labelRes))
                    }
                } else {
                    // 1. Donut / Ring Chart — Expenses by Category
                    item {
                        DonutCategoryCard(
                            slices = categorySlices,
                            totalExpenses = totalExpenses,
                            currency = homeCurrency,
                            highlightedCategoryId = highlightedCategoryId,
                            onSelectCategory = { id ->
                                highlightedCategoryId = if (highlightedCategoryId == id) null else id
                            }
                        )
                    }

                    // 2. Vertical Bar Chart — Income vs Expenses
                    item {
                        IncomeExpenseBarCard(
                            totalIncome = totalIncome,
                            totalExpenses = totalExpenses,
                            savingsRate = savingsRate,
                            topCategory = categorySlices.firstOrNull(),
                            currency = homeCurrency
                        )
                    }

                    // 3. Branded Account Breakdown
                    if (accountBreakdown.isNotEmpty()) {
                        item {
                            AccountBreakdownCard(
                                items = accountBreakdown,
                                currency = homeCurrency
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NetSavingsHeroCard(
    netSavings: Double,
    savingsRate: Double,
    currency: String,
    periodLabel: String,
) {
    val animatedNet by animateFloatAsState(
        targetValue = netSavings.toFloat(),
        animationSpec = tween(650, easing = FastOutSlowInEasing),
        label = "netSavingsAnim"
    )
    val gradient = if (netSavings >= 0.0) {
        listOf(RepNavy, RepNavyMid, RepEmerald)
    } else {
        listOf(RepNavy, Color(0xFF4A1828), RepCoral)
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(gradient))
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Savings,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.reports_net_savings, periodLabel),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
                Text(
                    text = formatSignedAmount(animatedNet.toDouble(), currency, forcePlus = true),
                    style = MaterialTheme.typography.headlineMedium.copy(fontSize = 28.sp),
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.White.copy(alpha = 0.18f)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.reports_savings_rate),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    Text(
                        text = "\u200E${savingsRate.roundToInt()}%\u200E",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun ReportStatCard(
    label: String,
    amount: Double,
    currency: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val animatedVal by animateFloatAsState(
        targetValue = amount.toFloat(),
        animationSpec = tween(600, easing = FastOutSlowInEasing),
        label = "reportStat_$label"
    )
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f))
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.outline
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = formatSignedAmount(animatedVal.toDouble(), currency),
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
private fun DonutCategoryCard(
    slices: List<CategorySlice>,
    totalExpenses: Double,
    currency: String,
    highlightedCategoryId: Int?,
    onSelectCategory: (Int) -> Unit,
) {
    val sweepProgress by animateFloatAsState(
        targetValue = if (slices.isNotEmpty()) 1f else 0f,
        animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
        label = "donutSweep"
    )
    val selectedSlice = slices.firstOrNull { it.categoryId == highlightedCategoryId }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(R.string.reports_by_category),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            if (slices.isEmpty()) {
                Text(
                    text = stringResource(R.string.reports_no_expenses_period),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.outline
                )
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                ) {
                    val trackColor = MaterialTheme.colorScheme.background
                    Canvas(modifier = Modifier.size(190.dp)) {
                        val strokeW = 28.dp.toPx()
                        val inset = strokeW / 2f
                        val arcSize = Size(size.width - strokeW, size.height - strokeW)
                        val topLeft = Offset(inset, inset)

                        // Background track ring
                        drawArc(
                            color = trackColor,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeW)
                        )

                        var startAngle = -90f
                        val gapAngle = if (slices.size > 1) 3f else 0f
                        slices.forEach { slice ->
                            val rawSweep = slice.percent * 360f * sweepProgress
                            val drawSweep = (rawSweep - gapAngle).coerceAtLeast(1f)
                            val isHighlighted = highlightedCategoryId == null || highlightedCategoryId == slice.categoryId
                            drawArc(
                                color = if (isHighlighted) slice.color else slice.color.copy(alpha = 0.25f),
                                startAngle = startAngle,
                                sweepAngle = drawSweep,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(
                                    width = if (highlightedCategoryId == slice.categoryId) strokeW + 6.dp.toPx() else strokeW,
                                    cap = StrokeCap.Round
                                )
                            )
                            startAngle += rawSweep
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = selectedSlice?.name ?: stringResource(R.string.dashboard_total_expenses),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.outline,
                            maxLines = 1
                        )
                        Text(
                            text = formatSignedAmount(selectedSlice?.amount ?: totalExpenses, currency),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = selectedSlice?.color ?: MaterialTheme.colorScheme.onSurface
                        )
                        if (selectedSlice != null) {
                            Text(
                                text = "\u200E${(selectedSlice.percent * 100f).roundToInt()}%\u200E",
                                style = MaterialTheme.typography.labelSmall,
                                color = selectedSlice.color,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // Interactive legend rows
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    slices.forEach { slice ->
                        val isSelected = highlightedCategoryId == slice.categoryId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isSelected) slice.color.copy(alpha = 0.12f) else Color.Transparent
                                )
                                .border(
                                    width = if (isSelected) 1.dp else 0.dp,
                                    color = if (isSelected) slice.color.copy(alpha = 0.4f) else Color.Transparent,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { onSelectCategory(slice.categoryId) }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(11.dp)
                                    .clip(CircleShape)
                                    .background(slice.color)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = slice.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = slice.color.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = "\u200E${(slice.percent * 100f).roundToInt()}%\u200E",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = slice.color,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = formatSignedAmount(slice.amount, currency),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IncomeExpenseBarCard(
    totalIncome: Double,
    totalExpenses: Double,
    savingsRate: Double,
    topCategory: CategorySlice?,
    currency: String,
) {
    val maxVal = maxOf(totalIncome, totalExpenses, 1.0)
    val incomeRatio by animateFloatAsState(
        targetValue = (totalIncome / maxVal).toFloat().coerceIn(0f, 1f),
        animationSpec = tween(750, easing = FastOutSlowInEasing),
        label = "incomeBar"
    )
    val expenseRatio by animateFloatAsState(
        targetValue = (totalExpenses / maxVal).toFloat().coerceIn(0f, 1f),
        animationSpec = tween(750, easing = FastOutSlowInEasing),
        label = "expenseBar"
    )

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(R.string.reports_income_vs_expense),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .padding(horizontal = 24.dp)
            ) {
                val h = size.height
                val w = size.width
                // Horizontal subtle gridlines
                listOf(0.25f, 0.5f, 0.75f, 1f).forEach { frac ->
                    val gy = h * (1f - frac)
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, gy),
                        end = Offset(w, gy),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                val barWidth = (w * 0.24f).coerceIn(36.dp.toPx(), 72.dp.toPx())
                val incomeX = w * 0.30f - barWidth / 2f
                val expenseX = w * 0.70f - barWidth / 2f
                val corner = CornerRadius(12.dp.toPx(), 12.dp.toPx())

                val incomeH = (h * incomeRatio).coerceAtLeast(if (totalIncome > 0) 6.dp.toPx() else 0f)
                val expenseH = (h * expenseRatio).coerceAtLeast(if (totalExpenses > 0) 6.dp.toPx() else 0f)

                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(RepEmerald, Color(0xFF0E8F6B))),
                    topLeft = Offset(incomeX, h - incomeH),
                    size = Size(barWidth, incomeH),
                    cornerRadius = corner
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(RepCoral, Color(0xFFD64556))),
                    topLeft = Offset(expenseX, h - expenseH),
                    size = Size(barWidth, expenseH),
                    cornerRadius = corner
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.income),
                        style = MaterialTheme.typography.labelMedium,
                        color = RepEmerald,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = formatSignedAmount(totalIncome, currency),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.transactions_filter_expense),
                        style = MaterialTheme.typography.labelMedium,
                        color = RepCoral,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = formatSignedAmount(totalExpenses, currency),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Concise insight line
            val ctx = LocalContext.current
            val insightText = buildString {
                if (totalIncome > 0.0) {
                    append(ctx.getString(R.string.reports_savings_rate_insight, savingsRate.roundToInt()))
                }
                if (topCategory != null) {
                    if (isNotEmpty()) append("  •  ")
                    append(
                        ctx.getString(
                            R.string.reports_top_category_insight,
                            topCategory.name,
                            (topCategory.percent * 100f).roundToInt()
                        )
                    )
                }
            }
            if (insightText.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.background,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = insightText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AccountBreakdownCard(
    items: List<AccountSpend>,
    currency: String,
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(R.string.reports_by_account),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            items.forEach { item ->
                val animatedPercent by animateFloatAsState(
                    targetValue = item.percent,
                    animationSpec = tween(700, easing = FastOutSlowInEasing),
                    label = "accBar_${item.accountId}"
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (item.account != null) {
                            AccountBadge(
                                account = item.account,
                                size = 34.dp,
                                cornerRadius = 10.dp,
                                showShadow = false
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                        }
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "\u200E${(item.percent * 100f).roundToInt()}%\u200E",
                            style = MaterialTheme.typography.labelSmall,
                            color = item.color,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = formatSignedAmount(item.amount, currency),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(MaterialTheme.colorScheme.background)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(animatedPercent.coerceIn(0f, 1f))
                                .clip(RoundedCornerShape(4.dp))
                                .background(item.color)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportsEmptyCard(periodLabel: String) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(RepEmerald.copy(alpha = 0.14f))
            ) {
                Icon(
                    imageVector = Icons.Filled.BarChart,
                    contentDescription = null,
                    tint = RepEmerald,
                    modifier = Modifier.size(30.dp)
                )
            }
            Text(
                text = stringResource(R.string.reports_empty_title, periodLabel),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.reports_empty_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.outline,
                textAlign = TextAlign.Center
            )
        }
    }
}
