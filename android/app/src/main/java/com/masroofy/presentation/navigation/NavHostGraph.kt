package com.masroofy.presentation.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import com.masroofy.presentation.QuickAddLaunchRequest
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.masroofy.R
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.masroofy.presentation.screens.AccountPickerScreen
import com.masroofy.presentation.screens.AccountsScreen
import com.masroofy.presentation.screens.AddAccountScreen
import com.masroofy.presentation.screens.AddExpenseScreen
import com.masroofy.presentation.screens.AddIncomeScreen
import com.masroofy.presentation.screens.BudgetScreen
import com.masroofy.presentation.screens.CategoriesScreen
import com.masroofy.presentation.screens.DashboardScreen
import com.masroofy.presentation.screens.FeedbackScreen
import com.masroofy.presentation.screens.PrivacyPolicyScreen
import com.masroofy.presentation.screens.GoalsScreen
import com.masroofy.presentation.screens.OnboardingScreen
import com.masroofy.presentation.screens.ProfileSetupScreen
import com.masroofy.presentation.screens.RecurringPaymentsScreen
import com.masroofy.presentation.screens.ReportsScreen
import com.masroofy.presentation.screens.SettingsScreen
import com.masroofy.presentation.screens.SmartInsightsScreen
import com.masroofy.presentation.screens.SplashScreen
import com.masroofy.presentation.screens.TransactionsHistoryScreen
import com.masroofy.presentation.screens.TransferScreen

object Routes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val PROFILE = "profile"
    const val ACCOUNT_PICKER = "account-picker"
    const val DASHBOARD = "dashboard"
    const val ADD_EXPENSE = "add-expense"
    const val ADD_INCOME = "add-income"
    const val TRANSFER = "transfer"
    const val TRANSACTIONS = "transactions"
    const val ACCOUNTS = "accounts"
    const val ADD_ACCOUNT = "add-account"
    const val CATEGORIES = "categories"
    const val BUDGETS = "budgets"
    const val REPORTS = "reports"
    const val RECURRING = "recurring"
    const val GOALS = "goals"
    const val INSIGHTS = "insights"
    const val SETTINGS = "settings"
    const val FEEDBACK = "feedback"
    const val PRIVACY_POLICY = "privacy-policy"
}

@Composable
fun NavHostGraph(
    modifier: Modifier = Modifier,
    quickAddRequest: QuickAddLaunchRequest? = null,
    onQuickAddRequestConsumed: () -> Unit = {},
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    // If user is already inside the app on another tab/screen and taps widget/notification,
    // route them straight to Dashboard so QuickAddBottomSheet opens immediately.
    LaunchedEffect(quickAddRequest, currentRoute) {
        if (quickAddRequest != null &&
            currentRoute != null &&
            currentRoute !in setOf(Routes.SPLASH, Routes.ONBOARDING, Routes.PROFILE, Routes.ACCOUNT_PICKER, Routes.DASHBOARD)
        ) {
            navController.navigate(Routes.DASHBOARD) {
                popUpTo(Routes.DASHBOARD) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    val bottomBarVisible = currentRoute in setOf(
        Routes.DASHBOARD,
        Routes.TRANSACTIONS,
        Routes.REPORTS,
        Routes.ACCOUNTS,
        Routes.SETTINGS,
    )

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (bottomBarVisible) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 6.dp
                ) {
                    BottomNavItem(
                        navController = navController,
                        currentRoute = currentRoute,
                        route = Routes.DASHBOARD,
                        icon = Icons.Filled.Home,
                        label = stringResource(R.string.nav_home),
                    )
                    BottomNavItem(
                        navController = navController,
                        currentRoute = currentRoute,
                        route = Routes.TRANSACTIONS,
                        icon = Icons.Filled.Receipt,
                        label = stringResource(R.string.nav_transactions),
                    )
                    BottomNavItem(
                        navController = navController,
                        currentRoute = currentRoute,
                        route = Routes.REPORTS,
                        icon = Icons.Filled.BarChart,
                        label = stringResource(R.string.nav_reports),
                    )
                    BottomNavItem(
                        navController = navController,
                        currentRoute = currentRoute,
                        route = Routes.ACCOUNTS,
                        icon = Icons.Filled.AccountBalanceWallet,
                        label = stringResource(R.string.nav_accounts),
                    )
                    BottomNavItem(
                        navController = navController,
                        currentRoute = currentRoute,
                        route = Routes.SETTINGS,
                        icon = Icons.Filled.MoreVert,
                        label = stringResource(R.string.nav_more),
                    )
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Routes.SPLASH,
            enterTransition = {
                fadeIn(tween(260)) + slideInHorizontally(tween(260)) { it / 12 }
            },
            exitTransition = {
                fadeOut(tween(200)) + slideOutHorizontally(tween(200)) { -it / 16 }
            },
            popEnterTransition = {
                fadeIn(tween(240)) + slideInHorizontally(tween(240)) { -it / 12 }
            },
            popExitTransition = {
                fadeOut(tween(200)) + slideOutHorizontally(tween(200)) { it / 12 }
            },
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            composable(Routes.SPLASH) { SplashScreen(navController = navController) }
            composable(Routes.ONBOARDING) { OnboardingScreen(navController = navController) }
            composable(Routes.PROFILE) { ProfileSetupScreen(navController = navController) }
            composable(Routes.ACCOUNT_PICKER) { AccountPickerScreen(navController = navController) }
            composable(Routes.DASHBOARD) {
                DashboardScreen(
                    navController = navController,
                    quickAddRequest = quickAddRequest,
                    onQuickAddRequestConsumed = onQuickAddRequestConsumed,
                )
            }
            composable(Routes.ADD_EXPENSE) { AddExpenseScreen(navController = navController) }
            composable(Routes.ADD_INCOME) { AddIncomeScreen(navController = navController) }
            composable(Routes.TRANSFER) { TransferScreen(navController = navController) }
            composable(Routes.TRANSACTIONS) { TransactionsHistoryScreen(navController = navController) }
            composable(Routes.ACCOUNTS) { AccountsScreen(navController = navController) }
            composable(Routes.ADD_ACCOUNT) { AddAccountScreen(navController = navController) }
            composable(Routes.CATEGORIES) { CategoriesScreen(navController = navController) }
            composable(Routes.BUDGETS) { BudgetScreen(navController = navController) }
            composable(Routes.REPORTS) { ReportsScreen(navController = navController) }
            composable(Routes.RECURRING) { RecurringPaymentsScreen(navController = navController) }
            composable(Routes.GOALS) { GoalsScreen(navController = navController) }
            composable(Routes.INSIGHTS) { SmartInsightsScreen(navController = navController) }
            composable(Routes.SETTINGS) { SettingsScreen(navController = navController) }
            composable(Routes.FEEDBACK) { FeedbackScreen(navController = navController) }
            composable(Routes.PRIVACY_POLICY) { PrivacyPolicyScreen(navController = navController) }
        }
    }
}

@Composable
private fun RowScope.BottomNavItem(
    navController: NavHostController,
    currentRoute: String?,
    route: String,
    icon: ImageVector,
    label: String,
) {
    val selected = currentRoute == route
    NavigationBarItem(
        selected = selected,
        onClick = {
            if (currentRoute != route) {
                navController.navigate(route) {
                    popUpTo(navController.graph.startDestinationId) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            }
        },
        icon = { Icon(icon, contentDescription = label) },
        label = {
            Text(
                text = label,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        },
        colors = NavigationBarItemDefaults.colors(
            selectedIconColor = Color(0xFF16B98A),
            selectedTextColor = Color(0xFF16B98A),
            indicatorColor = Color(0xFF16B98A).copy(alpha = 0.14f),
            unselectedIconColor = MaterialTheme.colorScheme.outline,
            unselectedTextColor = MaterialTheme.colorScheme.outline,
        )
    )
}
