@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.masroofy.presentation.screens
import androidx.compose.animation.animateContentSize

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.masroofy.R
import com.masroofy.data.models.Category
import com.masroofy.data.models.SavingsGoal
import com.masroofy.data.models.Transaction
import com.masroofy.presentation.navigation.Routes
import com.masroofy.presentation.ui.components.LocalizedLabels
import com.masroofy.presentation.ui.components.formatMoney
import com.masroofy.presentation.ui.components.parseHexColorSafe
import com.masroofy.presentation.viewmodels.MainViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.min

private val EmeraldGreen = Color(0xFF16B98A)
private val CoralRed = Color(0xFFEF5350)
private val Amber = Color(0xFFFFB300)

@Composable
fun SmartInsightsScreen(navController: NavHostController) {
    val viewModel: MainViewModel = hiltViewModel()
    val transactions by viewModel.allTransactions.collectAsStateWithLifecycle(emptyList())
    val goals by viewModel.activeGoals.collectAsStateWithLifecycle(emptyList())
    val categories by viewModel.allCategories.collectAsStateWithLifecycle(emptyList())
    val budgets by viewModel.activeBudgets.collectAsStateWithLifecycle(emptyList())
    val homeCurrency by viewModel.homeCurrency.collectAsStateWithLifecycle()
    val ratesVersion by viewModel.ratesVersion.collectAsStateWithLifecycle()

    val expenses = remember(transactions, ratesVersion, viewModel) {
        transactions.filter { it.type == "expense" }
            .sumOf { viewModel.toHomeCurrency(it.amount, it.currency) }
    }
    val income = remember(transactions, ratesVersion, viewModel) {
        transactions.filter { it.type == "income" }
            .sumOf { viewModel.toHomeCurrency(it.amount, it.currency) }
    }

    val topCategory: Pair<Category, Double>? = remember(transactions, categories, ratesVersion, viewModel) {
        val byCategory = transactions
            .filter { it.type == "expense" && it.categoryId != 0 }
            .groupBy { it.categoryId }
            .mapValues { (_, list) -> list.sumOf { viewModel.toHomeCurrency(it.amount, it.currency) } }
        val best = byCategory.maxByOrNull { it.value }?.toPair() ?: return@remember null
        val category = categories.firstOrNull { it.id == best.first } ?: return@remember null
        category to best.second
    }

    val dailySpending: Pair<Double, Double>? = remember(transactions, expenses, ratesVersion) {
        val expenseDates = transactions
            .filter { it.type == "expense" }
            .mapNotNull { toLocalDate(it.date) }
        val oldest = expenseDates.minOrNull() ?: return@remember null
        val spanDays = (LocalDate.now().toEpochDay() - oldest.toEpochDay() + 1).toInt().coerceIn(1, 366)
        val average = expenses / spanDays
        average to (average * LocalDate.now().lengthOfMonth())
    }

    val topDay: Pair<String, Double>? = remember(transactions, ratesVersion, viewModel) {
        transactions
            .filter { it.type == "expense" }
            .groupBy { it.date.take(10) }
            .mapValues { (_, list) -> list.sumOf { viewModel.toHomeCurrency(it.amount, it.currency) } }
            .maxByOrNull { it.value }?.let { it.key to it.value }
    }

    val budgetAlerts = remember(budgets, transactions, ratesVersion, viewModel) {
        budgets.mapNotNull { budget ->
            if (budget.amount > 0.0) {
                val spent = viewModel.computeBudgetSpent(budget, transactions)
                if (spent / budget.amount >= 0.8) budget to spent else null
            } else null
        }
    }

    val savingsRate: Float? = remember(income, expenses) {
        if (income > 0.0) ((income - expenses) / income * 100.0).toFloat() else null
    }

    val goalProgress: Float? = remember(goals, ratesVersion, viewModel) {
        if (goals.isEmpty()) null
        else (goals.sumOf { goal ->
            val target = viewModel.toHomeCurrency(goal.targetAmount, goal.currency)
            val saved = viewModel.toHomeCurrency(goal.currentAmount, goal.currency)
            (if (target > 0.0) saved / target else 0.0).coerceIn(0.0, 1.0) } / goals.size).toFloat()
    }

    val budgetAdherence: Float? = remember(budgets, transactions, ratesVersion, viewModel) {
        if (budgets.isEmpty()) null
        else {
            val values = budgets.mapNotNull { budget ->
                if (budget.amount > 0.0) {
                    ((budget.amount - viewModel.computeBudgetSpent(budget, transactions)) / budget.amount)
                        .toFloat().coerceIn(0f, 1f)
                } else null
            }
            if (values.isEmpty()) null else values.sum() / values.size
        }
    }

    val score = remember(income, expenses, goalProgress, budgetAdherence) {
        computeFinancialScore(income, expenses, goalProgress, budgetAdherence)
    }

    val context = LocalContext.current
    val isEn = LocalizedLabels.isEnglish(context)
    val hasData = transactions.isNotEmpty()

    val insights = buildList {
        topCategory?.let { (category, total) ->
            val pct = if (expenses > 0.0) (total / expenses * 100).toInt() else 0
            add(
                InsightData(
                    icon = Icons.Filled.Category,
                    color = CoralRed,
                    title = context.getString(R.string.insights_top_category),
                    value = LocalizedLabels.categoryName(category.name, isEn),
                    subtitle = context.getString(
                        R.string.insights_top_category_sub,
                        pct,
                        formatMoney(total, homeCurrency)
                    )
                )
            )
        }
        dailySpending?.let { (average, projected) ->
            add(
                InsightData(
                    icon = Icons.AutoMirrored.Filled.TrendingDown,
                    color = Amber,
                    title = context.getString(R.string.insights_daily_avg),
                    value = formatMoney(average, homeCurrency),
                    subtitle = context.getString(
                        R.string.insights_projected_month,
                        formatMoney(projected, homeCurrency)
                    )
                )
            )
        }
        topDay?.let { (dateStr, amount) ->
            add(
                InsightData(
                    icon = Icons.Filled.Event,
                    color = CoralRed,
                    title = context.getString(R.string.insights_top_day),
                    value = formatLocalizedDay(dateStr, isEn),
                    subtitle = formatMoney(amount, homeCurrency)
                )
            )
        }
        budgetAlerts.take(2).forEach { (budget, spent) ->
            val pct = (spent / budget.amount * 100).toInt()
            val exceeded = spent >= budget.amount
            add(
                InsightData(
                    icon = Icons.Filled.Warning,
                    color = if (exceeded) CoralRed else Amber,
                    title = context.getString(R.string.insights_budget_alert, budget.name),
                    value = context.getString(
                        R.string.insights_budget_of,
                        formatMoney(viewModel.toHomeCurrency(spent, budget.currency), homeCurrency),
                        formatMoney(viewModel.toHomeCurrency(budget.amount, budget.currency), homeCurrency)
                    ),
                    subtitle = context.getString(
                        if (exceeded) R.string.insights_budget_exceeded else R.string.insights_budget_used,
                        pct
                    )
                )
            )
        }
        savingsRate?.let { rate ->
            add(
                InsightData(
                    icon = Icons.Filled.Savings,
                    color = if (rate >= 0f) EmeraldGreen else CoralRed,
                    title = context.getString(R.string.insights_savings_rate),
                    value = "\u200E${rate.toInt()}%\u200E",
                    subtitle = savingsTip(context, rate)
                )
            )
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.insights_title)) },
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
            FinancialHealthGauge(
                score = score,
                hasData = hasData,
                trackColor = MaterialTheme.colorScheme.outlineVariant
            )

            if (!hasData) {
                WelcomeEmptyCard(navController = navController)
                GoalsSection(
                    goals = emptyList(),
                    viewModel = viewModel,
                    homeCurrency = homeCurrency,
                    navController = navController
                )
                return@Scaffold
            }

            AnimatedVisibility(
                visible = true,
                enter = fadeIn(tween(durationMillis = 300)) + slideInVertically(
                    initialOffsetY = { it / 4 },
                    animationSpec = tween(durationMillis = 300)
                )
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.insights_section_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    insights.forEachIndexed { index, data ->
                        AnimatedVisibility(
                            visible = true,
                            enter = fadeIn(
                                tween(durationMillis = 350, delayMillis = index * 110, easing = FastOutSlowInEasing)
                            ) + slideInVertically(
                                initialOffsetY = { it / 3 },
                                animationSpec = tween(durationMillis = 350, delayMillis = index * 110, easing = FastOutSlowInEasing)
                            )
                        ) {
                            InsightCard(data = data, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }

            DynamicSpendingTrendChart(
                transactions = transactions,
                homeCurrency = homeCurrency,
                ratesVersion = ratesVersion,
                viewModel = viewModel
            )

            CategoryBreakdownChart(
                items = buildTopCategoryItems(transactions, categories, expenses, homeCurrency, ratesVersion, viewModel),
                totalExpenses = expenses,
                homeCurrency = homeCurrency
            )

            GoalsSection(
                goals = goals,
                viewModel = viewModel,
                homeCurrency = homeCurrency,
                navController = navController
            )
        }
    }
}

@Composable
private fun buildTopCategoryItems(
    transactions: List<Transaction>,
    categories: List<Category>,
    expenses: Double,
    homeCurrency: String,
    ratesVersion: Int,
    viewModel: MainViewModel
): List<Pair<Category, Double>> = remember(transactions, categories, ratesVersion, viewModel) {
    val byCategory = transactions
        .filter { it.type == "expense" && it.categoryId != 0 }
        .groupBy { it.categoryId }
        .mapValues { (_, list) -> list.sumOf { viewModel.toHomeCurrency(it.amount, it.currency) } }
    byCategory.entries
        .sortedByDescending { it.value }
        .take(5)
        .mapNotNull { (id, total) ->
            categories.firstOrNull { it.id == id }?.let { it to total }
        }
}

@Composable
private fun FinancialHealthGauge(
    score: Float,
    hasData: Boolean,
    trackColor: Color
) {
    val target = if (hasData) score else 0f
    val animatedScore by animateFloatAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
        label = "gaugeScore"
    )

    val statusText = stringResource(
        when {
            !hasData -> R.string.insights_status_waiting
            score >= 80 -> R.string.insights_status_excellent
            score >= 60 -> R.string.insights_status_very_good
            score >= 40 -> R.string.insights_status_balanced
            else -> R.string.insights_status_attention
        }
    )

    val statusColor = when {
        !hasData -> MaterialTheme.colorScheme.outline
        score >= 80 -> EmeraldGreen
        score >= 60 -> Amber
        else -> CoralRed
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.insights_health_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(statusColor.copy(alpha = 0.15f))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = statusColor
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawGaugeArc(
                        fraction = animatedScore / 100f,
                        trackColor = trackColor
                    )
                }
                Column(
                    modifier = Modifier.padding(top = 36.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "${animatedScore.toInt()}",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (hasData) statusColor else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = stringResource(R.string.insights_out_of_100),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = stringResource(
                    when {
                        !hasData -> R.string.insights_health_desc_waiting
                        score >= 80 -> R.string.insights_health_desc_excellent
                        score >= 60 -> R.string.insights_health_desc_very_good
                        score >= 40 -> R.string.insights_health_desc_balanced
                        else -> R.string.insights_health_desc_attention
                    }
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Start
            )
        }
    }
}

private fun DrawScope.drawGaugeArc(fraction: Float, trackColor: Color) {
    val strokeWidth = 14.dp.toPx()
    val centerX = size.width / 2f
    val centerY = size.height - strokeWidth / 2f
    val radius = min(size.width / 2f, size.height) - strokeWidth / 2f
    val oval = Rect(
        left = centerX - radius,
        top = centerY - radius,
        right = centerX + radius,
        bottom = centerY + radius
    )
    val arcStyle = Stroke(width = strokeWidth, cap = StrokeCap.Round)
    drawArc(
        topLeft = oval.topLeft, size = oval.size,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        color = trackColor,
        style = arcStyle
    )
    val gradient = Brush.linearGradient(
        colors = listOf(CoralRed, Amber, EmeraldGreen),
        start = Offset(centerX - radius, 0f),
        end = Offset(centerX + radius, 0f)
    )
    drawArc(
        topLeft = oval.topLeft, size = oval.size,
        startAngle = 180f,
        sweepAngle = fraction.coerceIn(0f, 1f) * 180f,
        useCenter = false,
        brush = gradient,
        style = arcStyle
    )
}

private data class InsightData(
    val icon: ImageVector,
    val color: Color,
    val title: String,
    val value: String,
    val subtitle: String? = null
)

@Composable
private fun InsightCard(data: InsightData, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(data.color.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = data.icon,
                    contentDescription = null,
                    tint = data.color,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = data.title,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = data.value,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                data.subtitle?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun DynamicSpendingTrendChart(
    transactions: List<Transaction>,
    homeCurrency: String,
    ratesVersion: Int,
    viewModel: MainViewModel
) {
    var days by remember { mutableIntStateOf(30) }
    val series = remember(transactions, days, ratesVersion, viewModel) {
        val totals = transactions
            .filter { it.type == "expense" }
            .mapNotNull { toLocalDate(it.date)?.let { d -> d to viewModel.toHomeCurrency(it.amount, it.currency) } }
            .groupBy { it.first }
            .mapValues { (_, list) -> list.sumOf { it.second } }
        val end = LocalDate.now()
        (0 until days).map { i ->
            val date = end.minusDays((days - 1 - i).toLong())
            date to (totals[date] ?: 0.0)
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(20.dp)
                .animateContentSize(tween(durationMillis = 250)),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.insights_trend_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(7, 30).forEach { option ->
                        OutlinedButton(
                            onClick = { days = option },
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = stringResource(if (option == 7) R.string.insights_7_days else R.string.insights_30_days),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (days == option) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (days == option) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp),
                contentAlignment = Alignment.Center
            ) {
                if (series.all { it.second == 0.0 }) {
                    Text(
                        text = stringResource(R.string.insights_trend_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawAreaChart(series, EmeraldGreen)
                    }
                }
            }

            val isEn = LocalizedLabels.isEnglish(LocalContext.current)
            if (series.all { it.second == 0.0 }.not() && series.size >= 2) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = formatShortDay(series.first().first, isEn),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = stringResource(R.string.insights_highest_day, formatMoney(series.maxOf { it.second }, homeCurrency)),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = EmeraldGreen
                    )
                    Text(
                        text = formatShortDay(series.last().first, isEn),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawAreaChart(series: List<Pair<LocalDate, Double>>, accent: Color) {
    val n = series.size
    if (n < 2) return
    val padX = 8.dp.toPx()
    val padTop = 14.dp.toPx()
    val padBottom = 8.dp.toPx()
    val plotWidth = size.width - 2f * padX
    val plotHeight = size.height - padTop - padBottom
    val baseline = padTop + plotHeight
    val maxValue = series.maxOf { it.second }.coerceAtLeast(1.0)

    val points = series.mapIndexed { i, (_, value) ->
        val x = padX + (if (n == 1) plotWidth / 2f else i * plotWidth / (n - 1).toFloat())
        val y = padTop + (1f - (value / maxValue).toFloat()) * plotHeight
        Offset(x, y)
    }

    val line = Path().apply {
        moveTo(points.first().x, points.first().y)
        for (i in 1 until n) {
            val p0 = points.getOrNull(i - 2) ?: points[i - 1]
            val p1 = points[i - 1]
            val p2 = points[i]
            val p3 = points.getOrNull(i + 1) ?: p2
            cubicTo(
                p1.x + (p2.x - p0.x) / 6f,
                p1.y + (p2.y - p0.y) / 6f,
                p2.x - (p3.x - p1.x) / 6f,
                p2.y - (p3.y - p1.y) / 6f,
                p2.x,
                p2.y
            )
        }
    }

    val area = Path().apply {
        addPath(line)
        lineTo(points.last().x, baseline)
        lineTo(points.first().x, baseline)
        close()
    }

    drawPath(
        path = area,
        brush = Brush.verticalGradient(
            colors = listOf(accent.copy(alpha = 0.30f), accent.copy(alpha = 0.02f)),
            startY = 0f, endY = size.height
        )
    )
    drawPath(
        path = line,
        color = accent,
        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
    )

    val last = points.last()
    drawCircle(color = accent, radius = 5.dp.toPx(), center = last)
    drawCircle(color = Color(0xFFFFFFFF), radius = 2.dp.toPx(), center = last)
}

@Composable
private fun CategoryBreakdownChart(
    items: List<Pair<Category, Double>>,
    totalExpenses: Double,
    homeCurrency: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(20.dp)
                .animateContentSize(tween(durationMillis = 250)),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.insights_category_breakdown),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.insights_top_5),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (items.isEmpty()) {
                Text(
                    text = stringResource(R.string.insights_category_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    items.forEachIndexed { index, (category, total) ->
                        AnimatedCategoryBar(
                            category = category,
                            total = total,
                            share = if (totalExpenses > 0.0) (total / totalExpenses).toFloat() else 0.0f,
                            homeCurrency = homeCurrency,
                            delayMs = index * 120
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AnimatedCategoryBar(
    category: Category,
    total: Double,
    share: Float,
    homeCurrency: String,
    delayMs: Int
) {
    val color = remember(category.color) { parseHexColorSafe(category.color) }
    val animatedShare by animateFloatAsState(
        targetValue = share,
        animationSpec = tween(durationMillis = 900, delayMillis = delayMs, easing = FastOutSlowInEasing),
        label = "categoryBar"
    )
    val percent = (share * 100).toInt()

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(color)
                )
                Text(
                    text = LocalizedLabels.categoryName(LocalContext.current, category.name),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(color.copy(alpha = 0.14f))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "\u200E$percent%\u200E",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = color
                    )
                }
                Text(
                    text = formatMoney(total, homeCurrency),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        LinearProgressIndicator(
            progress = { animatedShare.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = color,
            trackColor = color.copy(alpha = 0.15f),
            strokeCap = StrokeCap.Round
        )
    }
}

@Composable
private fun GoalsSection(
    goals: List<SavingsGoal>,
    viewModel: MainViewModel,
    homeCurrency: String,
    navController: NavHostController
) {
    AnimatedVisibility(
        visible = true,
        enter = fadeIn(tween(durationMillis = 400, easing = FastOutSlowInEasing)) + slideInVertically(
            initialOffsetY = { it / 4 },
            animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing)
        )
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.insights_goals_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    OutlinedButton(
                        onClick = { navController.navigate(Routes.GOALS) },
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = stringResource(if (goals.isEmpty()) R.string.goals_add_cd else R.string.dashboard_see_all),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                if (goals.isEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(EmeraldGreen.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Savings,
                                contentDescription = null,
                                tint = EmeraldGreen,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Text(
                            text = stringResource(R.string.insights_goals_empty_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.insights_goals_empty_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    goals
                        .sortedByDescending {
                            if (it.targetAmount > 0.0) it.currentAmount / it.targetAmount else 0.0
                        }
                        .take(3)
                        .forEachIndexed { index, goal ->
                            AnimatedVisibility(
                                visible = true,
                                enter = fadeIn(
                                    tween(durationMillis = 350, delayMillis = index * 120, easing = FastOutSlowInEasing)
                                ) + slideInVertically(
                                    initialOffsetY = { it / 3 },
                                    animationSpec = tween(durationMillis = 350, delayMillis = index * 120, easing = FastOutSlowInEasing)
                                )
                            ) {
                                GoalRingCard(
                                    goal = goal,
                                    viewModel = viewModel,
                                    homeCurrency = homeCurrency,
                                    trackColor = MaterialTheme.colorScheme.outlineVariant
                                )
                            }
                        }
                }
            }
        }
    }
}

@Composable
private fun GoalRingCard(
    goal: SavingsGoal,
    viewModel: MainViewModel,
    homeCurrency: String,
    trackColor: Color
) {
    val saved = remember(goal.currentAmount, goal.currency, viewModel) {
        viewModel.toHomeCurrency(goal.currentAmount, goal.currency)
    }
    val target = remember(goal.targetAmount, goal.currency, viewModel) {
        viewModel.toHomeCurrency(goal.targetAmount, goal.currency)
    }
    val fraction = (if (target > 0.0) saved / target else 0.0).toFloat().coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = fraction,
        animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
        label = "goalRing"
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(72.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 8.dp.toPx()
                    val radius = (size.minDimension - strokeWidth) / 2f
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val oval = Rect(
                        left = center.x - radius,
                        top = center.y - radius,
                        right = center.x + radius,
                        bottom = center.y + radius
                    )
                    val style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    drawArc(topLeft = oval.topLeft, size = oval.size, startAngle = 360f, sweepAngle = 360f, useCenter = false, color = trackColor, style = style)
                    drawArc(
                        topLeft = oval.topLeft, size = oval.size,
                        startAngle = -90f,
                        sweepAngle = animatedFraction * 360f,
                        useCenter = false,
                        color = EmeraldGreen,
                        style = style
                    )
                }
                Text(
                    text = "\u200E${(animatedFraction * 100).toInt()}%\u200E",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = EmeraldGreen
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = goal.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.insights_budget_of, formatMoney(saved, homeCurrency), formatMoney(target, homeCurrency)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(R.string.insights_goal_remaining, formatMoney((target - saved).coerceAtLeast(0.0), homeCurrency)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun WelcomeEmptyCard(navController: NavHostController) {
    AnimatedVisibility(
        visible = true,
        enter = fadeIn(tween(durationMillis = 350)) + slideInVertically(
            initialOffsetY = { it / 4 },
            animationSpec = tween(durationMillis = 350)
        )
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Text(
                    text = stringResource(R.string.insights_welcome_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.insights_welcome_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = { navController.navigate(Routes.ADD_EXPENSE) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(stringResource(R.string.settings_add_expense), color = MaterialTheme.colorScheme.primary)
                    }
                    OutlinedButton(
                        onClick = { navController.navigate(Routes.GOALS) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(stringResource(R.string.goals_add_cd), color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

private fun computeFinancialScore(
    income: Double,
    expenses: Double,
    goalProgress: Float?,
    budgetAdherence: Float?
): Float {
    val savings = if (income > 0.0) {
        ((income - expenses) / income).coerceIn(0.0, 1.0).toFloat()
    } else if (expenses > 0.0) {
        0f
    } else {
        0.5f
    }
    var weight = 0.5f
    var value = 0.5f * savings
    if (budgetAdherence != null) {
        weight += 0.3f
        value += 0.3f * budgetAdherence
    }
    if (goalProgress != null) {
        weight += 0.2f
        value += 0.2f * goalProgress
    }
    return (value / weight * 100f).coerceIn(0f, 100f)
}

private fun savingsTip(context: android.content.Context, rate: Float): String = context.getString(
    when {
        rate < 0f -> R.string.insights_tip_negative
        rate < 15f -> R.string.insights_tip_low
        rate < 30f -> R.string.insights_tip_mid
        else -> R.string.insights_tip_high
    }
)

private fun toLocalDate(date: String): LocalDate? =
    runCatching { LocalDate.parse(date.take(10)) }.getOrNull()

private fun formatLocalizedDay(dateStr: String, isEnglish: Boolean): String =
    runCatching {
        val locale = if (isEnglish) Locale.ENGLISH else Locale("ar")
        LocalDate.parse(dateStr.take(10))
            .format(DateTimeFormatter.ofPattern("d MMMM", locale))
    }.getOrDefault(dateStr)

private fun formatShortDay(date: LocalDate, isEnglish: Boolean): String {
    val locale = if (isEnglish) Locale.ENGLISH else Locale("ar")
    return date.format(DateTimeFormatter.ofPattern("d MMM", locale))
}
