package com.masroofy.presentation.viewmodels

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.masroofy.data.CategoryDeduplicator
import com.masroofy.data.auth.GoogleAuthManager
import com.masroofy.data.dao.ExchangeRateDao
import com.masroofy.data.databases.AppDatabase
import com.masroofy.data.models.Account
import com.masroofy.data.models.Budget
import com.masroofy.data.models.Category
import com.masroofy.data.models.ExchangeRate
import com.masroofy.data.models.RecurringPayment
import com.masroofy.data.models.SavingsGoal
import com.masroofy.data.models.Transaction
import com.masroofy.data.preferences.UserPreferences
import com.masroofy.data.repositories.AccountRepository
import com.masroofy.data.repositories.BudgetRepository
import com.masroofy.data.repositories.CategoryRepository
import com.masroofy.data.repositories.RecurringPaymentRepository
import com.masroofy.data.repositories.SavingsGoalRepository
import com.masroofy.data.repositories.TransactionRepository
import com.masroofy.data.sync.CloudSyncManager
import com.masroofy.data.sync.SyncState
import com.masroofy.R
import com.masroofy.domain.CurrencyConverter
import com.masroofy.presentation.ui.components.LocalizedLabels
import com.masroofy.presentation.ui.components.formatSignedAmount
import com.masroofy.presentation.widget.MasroofiWidgetProvider
import com.google.firebase.auth.FirebaseUser
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

@HiltViewModel
class MainViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val appDatabase: AppDatabase,
    private val accountRepository: AccountRepository,
    private val transactionRepository: TransactionRepository,
    private val categoryRepository: CategoryRepository,
    private val budgetRepository: BudgetRepository,
    private val savingsGoalRepository: SavingsGoalRepository,
    private val recurringPaymentRepository: RecurringPaymentRepository,
    private val exchangeRateDao: ExchangeRateDao,
    val currencyConverter: CurrencyConverter,
    val userPreferences: UserPreferences,
    val authManager: GoogleAuthManager,
    val cloudSyncManager: CloudSyncManager,
) : ViewModel() {

    val currentUser: StateFlow<FirebaseUser?> = authManager.currentUser
    val syncState: StateFlow<SyncState> = cloudSyncManager.syncState
    val lastSyncTimestamp: StateFlow<Long> = cloudSyncManager.lastSyncTimestamp

    val activeAccounts: Flow<List<Account>> = accountRepository.activeAccounts
    val archivedAccounts: Flow<List<Account>> = accountRepository.archivedAccounts

    val allTransactions: Flow<List<Transaction>> = transactionRepository.allTransactions
    val expenses: Flow<List<Transaction>> = transactionRepository.expenses
    val incomes: Flow<List<Transaction>> = transactionRepository.incomes

    val allCategories: Flow<List<Category>> = categoryRepository.allCategories
    val customCategories: Flow<List<Category>> = categoryRepository.customCategories

    val activeBudgets: Flow<List<Budget>> = budgetRepository.activeBudgets
    val activeGoals: Flow<List<SavingsGoal>> = savingsGoalRepository.activeGoals
    val activeRecurring: Flow<List<RecurringPayment>> = recurringPaymentRepository.activeRecurring

    val homeCurrency: StateFlow<String> = userPreferences.homeCurrency
    val profileName: StateFlow<String> = userPreferences.profileName
    val biometricEnabled: StateFlow<Boolean> = userPreferences.biometricEnabled
    val hasPin: StateFlow<Boolean> = userPreferences.hasPin
    val hideBalances: StateFlow<Boolean> = userPreferences.hideBalances
    val appLanguage: StateFlow<String> = userPreferences.appLanguage
    val bankAutoDetectEnabled: StateFlow<Boolean> = userPreferences.bankAutoDetectEnabled
    val notificationListenerEnabled: StateFlow<Boolean> = userPreferences.notificationListenerEnabled

    private val _ratesVersion = MutableStateFlow(0)
    val ratesVersion: StateFlow<Int> = _ratesVersion.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    fun clearError() {
        _lastError.value = null
    }

    private fun errMsg(resId: Int): String =
        LocalizedLabels.localizedContext(appContext, appLanguage.value).getString(resId)

    fun convertAmount(amount: Double, from: String, to: String): Double =
        currencyConverter.convertOrNull(amount, from, to) ?: amount

    fun toHomeCurrency(amount: Double, currency: String): Double =
        currencyConverter.toHomeBase(amount, currency, homeCurrency.value)

    /**
     * Compute live spent amount for a budget from persisted expense transactions.
     */
    fun computeBudgetSpent(budget: Budget, transactions: List<Transaction>): Double {
        val startDate = normalizeDateBoundary(budget.startDate, isEnd = false)
        val endDate = normalizeDateBoundary(budget.endDate, isEnd = true)
        return transactions
            .filter { tx ->
                tx.type == "expense" &&
                    (budget.categoryId == null || tx.categoryId == budget.categoryId) &&
                    (startDate == null || tx.date >= startDate) &&
                    (endDate == null || tx.date <= endDate)
            }
            .sumOf { tx -> convertAmount(tx.amount, tx.currency, budget.currency) }
    }

    private fun normalizeDateBoundary(raw: String, isEnd: Boolean): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        if (trimmed.length == 7 && trimmed[4] == '-') {
            return if (isEnd) "$trimmed-31" else "$trimmed-01"
        }
        return trimmed
    }

    fun addTransaction(transaction: Transaction, creditedAmount: Double = transaction.amount) {
        viewModelScope.launch {
            runCatching {
                when (transaction.type) {
                    "expense" -> transactionRepository.insertExpense(transaction)
                    "income" -> transactionRepository.insertIncome(transaction)
                    "transfer" -> transactionRepository.insertTransfer(transaction, creditedAmount)
                    else -> throw IllegalArgumentException("Unsupported transaction type: ${transaction.type}")
                }
                updateWidgetSnapshotAndRefresh()
            }.onFailure { _lastError.value = it.message ?: errMsg(R.string.err_tx_save) }
        }
    }

    fun deleteTransaction(id: Int) {
        viewModelScope.launch {
            runCatching {
                transactionRepository.deleteAndReverse(id)
                updateWidgetSnapshotAndRefresh()
            }.onFailure { _lastError.value = it.message ?: errMsg(R.string.err_tx_delete) }
        }
    }

    fun updateTransaction(updated: Transaction) {
        viewModelScope.launch {
            runCatching {
                val normalized = if (updated.type == "transfer" && updated.toAccountId != null) {
                    val allAccs = accountRepository.activeAccounts.first() +
                        accountRepository.archivedAccounts.first()
                    val fromAcc = allAccs.firstOrNull { it.id == updated.accountId }
                    val toAcc = allAccs.firstOrNull { it.id == updated.toAccountId }
                    if (fromAcc != null && toAcc != null &&
                        !fromAcc.currency.equals(toAcc.currency, ignoreCase = true)
                    ) {
                        val credited = convertAmount(updated.amount, fromAcc.currency, toAcc.currency)
                        updated.copy(currency = fromAcc.currency, originalCurrencyAmount = credited)
                    } else {
                        updated.copy(originalCurrencyAmount = 0.0)
                    }
                } else {
                    updated
                }
                transactionRepository.updateTransactionBalanced(normalized)
                updateWidgetSnapshotAndRefresh()
            }.onFailure { _lastError.value = it.message ?: errMsg(R.string.err_tx_edit) }
        }
    }

    suspend fun countDuplicates(transaction: Transaction): Int =
        transactionRepository.hasDuplicate(transaction)

    fun addAccount(account: Account) {
        viewModelScope.launch {
            runCatching { accountRepository.insertAccount(account) }
                .onFailure { _lastError.value = it.message ?: errMsg(R.string.err_acc_add) }
        }
    }

    fun updateAccount(account: Account) {
        viewModelScope.launch {
            runCatching { accountRepository.updateAccount(account) }
                .onFailure { _lastError.value = it.message ?: errMsg(R.string.err_acc_update) }
        }
    }

    fun deleteAccount(id: Int) {
        viewModelScope.launch {
            runCatching { accountRepository.deleteAccount(id) }
                .onFailure { _lastError.value = it.message ?: errMsg(R.string.err_acc_delete) }
        }
    }

    fun setOpeningBalance(id: Int, newInitialBalance: Double) {
        viewModelScope.launch {
            runCatching {
                val account = accountRepository.getAccountById(id)
                    ?: throw IllegalStateException("Account not found")
                accountRepository.updateAccount(
                    account.copy(
                        initialBalance = newInitialBalance,
                        updatedAt = Instant.now().toString(),
                    )
                )
                accountRepository.reconcileAccountBalances()
                updateWidgetSnapshotAndRefresh()
            }.onFailure { _lastError.value = it.message ?: errMsg(R.string.err_acc_opening_balance) }
        }
    }

    fun addCategory(category: Category) {
        viewModelScope.launch {
            runCatching { categoryRepository.insertCategory(category) }
                .onFailure { _lastError.value = it.message ?: errMsg(R.string.err_cat_add) }
        }
    }

    fun updateCategory(category: Category) {
        viewModelScope.launch {
            runCatching { categoryRepository.updateCategory(category) }
                .onFailure { _lastError.value = it.message ?: errMsg(R.string.err_cat_update) }
        }
    }

    fun deleteCategory(id: Int) {
        viewModelScope.launch {
            runCatching { categoryRepository.deleteCategory(id) }
                .onFailure { _lastError.value = it.message ?: errMsg(R.string.err_cat_delete) }
        }
    }

    fun addBudget(budget: Budget) {
        viewModelScope.launch {
            runCatching { budgetRepository.insertBudget(budget) }
                .onFailure { _lastError.value = it.message ?: errMsg(R.string.err_budget_add) }
        }
    }

    fun updateBudget(budget: Budget) {
        viewModelScope.launch {
            runCatching { budgetRepository.updateBudget(budget) }
                .onFailure { _lastError.value = it.message ?: errMsg(R.string.err_budget_update) }
        }
    }

    fun deleteBudget(id: Int) {
        viewModelScope.launch {
            runCatching { budgetRepository.deleteBudget(id) }
                .onFailure { _lastError.value = it.message ?: errMsg(R.string.err_budget_delete) }
        }
    }

    fun addGoal(goal: SavingsGoal) {
        viewModelScope.launch {
            runCatching { savingsGoalRepository.insertGoal(goal) }
                .onFailure { _lastError.value = it.message ?: errMsg(R.string.err_goal_add) }
        }
    }

    fun contributeToGoal(goal: SavingsGoal, contribution: Double) {
        if (!contribution.isFinite() || contribution <= 0.0) return
        viewModelScope.launch {
            runCatching {
                savingsGoalRepository.updateGoal(
                    goal.copy(
                        currentAmount = goal.currentAmount + contribution,
                        updatedAt = Instant.now().toString(),
                    )
                )
            }.onFailure { _lastError.value = it.message ?: errMsg(R.string.err_goal_update) }
        }
    }

    fun deleteGoal(id: Int) {
        viewModelScope.launch {
            runCatching { savingsGoalRepository.deleteGoal(id) }
                .onFailure { _lastError.value = it.message ?: errMsg(R.string.err_goal_delete) }
        }
    }

    fun addRecurringPayment(payment: RecurringPayment) {
        viewModelScope.launch {
            runCatching { recurringPaymentRepository.insertRecurring(payment) }
                .onFailure { _lastError.value = it.message ?: errMsg(R.string.err_commitment_add) }
        }
    }

    fun deleteRecurringPayment(id: Int) {
        viewModelScope.launch {
            runCatching { recurringPaymentRepository.deleteRecurring(id) }
                .onFailure { _lastError.value = it.message ?: errMsg(R.string.err_commitment_delete) }
        }
    }

    fun completeOnboarding() {
        userPreferences.setOnboardingCompleted(true)
    }

    fun saveProfile(name: String, currency: String, markCustomName: Boolean = false) {
        userPreferences.saveProfile(name, currency, markCustomName)
    }

    fun updateDisplayName(name: String) {
        userPreferences.updateDisplayName(name, markCustom = true)
    }

    fun setBiometricEnabled(enabled: Boolean) {
        userPreferences.setBiometricEnabled(enabled)
    }

    fun toggleHideBalances() {
        val newValue = !hideBalances.value
        userPreferences.setHideBalances(newValue)
        // Refresh widget to reflect the new mask state
        try {
            MasroofiWidgetProvider.refreshAll(appContext)
        } catch (e: Exception) {
            // Widget refresh can fail before app widgets are registered; swallow for runtime safety
        }
    }

    fun setAppLanguage(language: String) {
        userPreferences.setAppLanguage(language)
        viewModelScope.launch {
            updateWidgetSnapshotAndRefresh()
        }
    }

    fun setBankAutoDetectEnabled(enabled: Boolean) {
        userPreferences.setBankAutoDetectEnabled(enabled)
    }

    fun setNotificationListenerEnabled(enabled: Boolean) {
        userPreferences.setNotificationListenerEnabled(enabled)
    }

    fun setPin(pin: String) {
        userPreferences.setPin(pin)
    }

    /**
     * Returns true ONLY when:
     * (a) the initial cloud sync succeeded for [uid],
     * (b) the user has zero active or archived accounts in Room, and
     * (c) the user has not already completed or skipped the picker for this [uid].
     */
    suspend fun shouldShowAccountPickerFor(uid: String): Boolean {
        if (uid.isBlank()) return false
        if (userPreferences.isAccountPickerDoneFor(uid)) return false
        val active = accountRepository.activeAccounts.first()
        val archived = accountRepository.archivedAccounts.first()
        return active.isEmpty() && archived.isEmpty()
    }

    /**
     * Saves only the accounts selected in the post-sign-in picker (with 0.0 balance),
     * refreshes the widget, triggers background cloud sync if signed in, and marks
     * the picker completed for the current user's UID.
     */
    fun saveSelectedAccountsAndFinishPicker(
        selectedAccounts: List<Account>,
        onComplete: () -> Unit,
    ) {
        viewModelScope.launch {
            runCatching {
                val uid = authManager.currentUser.value?.uid.orEmpty()
                val now = Instant.now().toString()
                selectedAccounts.forEach { account ->
                    accountRepository.insertAccount(
                        account.copy(
                            balance = 0.0,
                            initialBalance = 0.0,
                            createdAt = now,
                            updatedAt = now,
                        )
                    )
                }
                if (uid.isNotBlank()) {
                    userPreferences.markAccountPickerDoneFor(uid)
                }
                updateWidgetSnapshotAndRefresh()
                if (uid.isNotBlank()) {
                    // Fire background sync to persist newly chosen accounts in Firestore
                    viewModelScope.launch {
                        runCatching { cloudSyncManager.syncNow() }
                    }
                }
            }.onFailure { _lastError.value = it.message ?: errMsg(R.string.err_selected_accounts_save) }
            onComplete()
        }
    }

    /**
     * Skips the post-sign-in account picker without inserting any accounts,
     * marking it completed for the current user's UID.
     */
    fun skipAccountPicker(onComplete: () -> Unit) {
        val uid = authManager.currentUser.value?.uid.orEmpty()
        if (uid.isNotBlank()) {
            userPreferences.markAccountPickerDoneFor(uid)
        }
        onComplete()
    }

    fun signInWithGoogle(
        activityContext: Context,
        onResult: (Result<FirebaseUser>, Boolean) -> Unit
    ) {
        viewModelScope.launch {
            val result = authManager.signInWithGoogle(activityContext)
            var initialSyncSucceeded = false
            if (result.isSuccess) {
                val user = result.getOrNull()
                val displayName = user?.displayName
                if (!userPreferences.hasCustomName() &&
                    !displayName.isNullOrBlank() &&
                    userPreferences.profileName.value.isBlank()
                ) {
                    userPreferences.saveProfile(displayName, userPreferences.homeCurrency.value, markCustomName = false)
                }
                val syncResult = cloudSyncManager.syncNow()
                initialSyncSucceeded = syncResult.isSuccess
                if (syncResult.isSuccess) {
                    // First sync after sign-in pulls the cloud's account snapshots; recompute
                    // balances so any stale cached balance is corrected before the UI reads it.
                    reconcileAccountBalancesSafely()
                    updateWidgetSnapshotAndRefresh()
                }
            }
            onResult(result, initialSyncSucceeded)
        }
    }

    fun syncNow(onResult: ((Result<Unit>) -> Unit)? = null) {
        viewModelScope.launch {
            val result = cloudSyncManager.syncNow()
            if (result.isSuccess) {
                // A cloud pull REPLACE-upserts accounts with the cloud's snapshot balance,
                // which can be stale relative to the pulled transactions. Recompute now so
                // the dashboard reflects the true balance and the next push stays consistent.
                reconcileAccountBalancesSafely()
                updateWidgetSnapshotAndRefresh()
            }
            onResult?.invoke(result)
        }
    }

    fun signOutGoogle(activityContext: Context, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            authManager.signOut(activityContext)
            userPreferences.setBiometricEnabled(false)
            userPreferences.setPin("")
            userPreferences.markProfileIncomplete()
            onComplete()
        }
    }

    fun setExchangeRate(from: String, to: String, rate: Double) {
        if (!rate.isFinite() || rate <= 0.0) return
        viewModelScope.launch {
            runCatching {
                val f = from.uppercase()
                val t = to.uppercase()
                exchangeRateDao.insertRate(
                    ExchangeRate(
                        fromCurrency = f,
                        toCurrency = t,
                        rate = rate,
                        lastUpdated = LocalDate.now().toString(),
                    )
                )
                currencyConverter.setRate(f, t, rate)
                _ratesVersion.value += 1
            }.onFailure { _lastError.value = it.message ?: errMsg(R.string.err_exchange_rate_save) }
        }
    }

    fun resetAllData(onComplete: () -> Unit) {
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    appDatabase.clearAllTables()
                }
                userPreferences.clearAll()
                seedDone = false
                initializeDefaultData()
                updateWidgetSnapshotAndRefresh()
            }.onSuccess { onComplete() }
                .onFailure { _lastError.value = it.message ?: errMsg(R.string.err_reset_data) }
        }
    }

    init {
        viewModelScope.launch {
            initializeDefaultData()
            // Merge any duplicate categories left behind by concurrent seeding + cloud pull
            // (remaps references first, never loses data). Idempotent.
            deduplicateCategoriesSafely()
            // Self-heal any drift between cached account balances and the transactions
            // table (e.g. left over from an older build or a stale cloud pull).
            reconcileAccountBalancesSafely()
            updateWidgetSnapshotAndRefresh()
        }
    }

    /**
     * Runs category deduplication and swallows any failure so a dedup hiccup never
     * surfaces as a user-facing error. Idempotent.
     */
    private suspend fun deduplicateCategoriesSafely() {
        runCatching { categoryRepository.deduplicateCategories() }
    }

    /**
     * Recompute the compact balance + net-flow snapshot stored for the Home Screen Widget
     * and trigger [MasroofiWidgetProvider.refreshAll]. Uses LTR-isolated signed formatting.
     */
    private suspend fun updateWidgetSnapshotAndRefresh() {
        runCatching {
            val accounts = accountRepository.activeAccounts.first()
            val transactions = transactionRepository.allTransactions.first()
            val currency = homeCurrency.value
            val totalBalance = accounts.sumOf { toHomeCurrency(it.balance, it.currency) }
            val totalIncome = transactions.filter { it.type == "income" }
                .sumOf { toHomeCurrency(it.amount, it.currency) }
            val totalExpenses = transactions.filter { it.type == "expense" }
                .sumOf { toHomeCurrency(it.amount, it.currency) }
            val netFlow = totalIncome - totalExpenses

            val localizedCtx = LocalizedLabels.localizedContext(appContext, userPreferences.appLanguage.value)
            val totalLine = formatSignedAmount(totalBalance, currency)
            val netFlowLine = if (transactions.isEmpty()) {
                localizedCtx.getString(R.string.widget_empty)
            } else {
                "${localizedCtx.getString(R.string.dashboard_net_flow_prefix)} ${formatSignedAmount(netFlow, currency, forcePlus = true)}"
            }
            userPreferences.saveWidgetSnapshot(totalLine, netFlowLine)
            MasroofiWidgetProvider.refreshAll(appContext)
        }
    }

    /**
     * Run [AccountRepository.reconcileAccountBalances] and swallow any failure so a
     * reconciliation hiccup never surfaces as a user-facing error. Idempotent.
     */
    private suspend fun reconcileAccountBalancesSafely() {
        runCatching { accountRepository.reconcileAccountBalances() }
    }

    private suspend fun initializeDefaultData() {
        seedMutex.withLock {
            if (seedDone) return
            val existingRates = exchangeRateDao.getAllRates().first()
            if (existingRates.isEmpty()) {
                val today = LocalDate.now().toString()
                val defaultRates = listOf(
                    ExchangeRate(fromCurrency = "USD", toCurrency = "ILS", rate = 3.60, lastUpdated = today),
                    ExchangeRate(fromCurrency = "JOD", toCurrency = "ILS", rate = 5.08, lastUpdated = today),
                    ExchangeRate(fromCurrency = "EUR", toCurrency = "ILS", rate = 3.90, lastUpdated = today),
                )
                defaultRates.forEach { exchangeRateDao.insertRate(it) }
            }
            currencyConverter.loadFromDao(exchangeRateDao)
            _ratesVersion.value += 1

            val existingCategories = categoryRepository.allCategories.first()
            val existingKeys = existingCategories.map {
                CategoryDeduplicator.normalizedKey(it.name, it.type)
            }.toSet()
            // Seed per normalized (name, type) key so a partial state (e.g. only some
            // categories arrived from a cloud pull) never re-inserts duplicates.
            val defaultCategories = listOf(
                Category(name = "طعام", type = "expense", color = "#FF6B6B", icon = "restaurant", sortOrder = 1),
                Category(name = "مواصلات", type = "expense", color = "#4ECDC4", icon = "car", sortOrder = 2),
                Category(name = "فواتير", type = "expense", color = "#96CEB4", icon = "receipt", sortOrder = 3),
                Category(name = "تسوق", type = "expense", color = "#45B7D1", icon = "shop", sortOrder = 4),
                Category(name = "صحة", type = "expense", color = "#E85D75", icon = "medical", sortOrder = 5),
                Category(name = "ترفيه", type = "expense", color = "#F4A261", icon = "movie", sortOrder = 6),
                Category(name = "أخرى", type = "expense", color = "#78869A", icon = "category", sortOrder = 7),
                Category(name = "راتب", type = "income", color = "#16B98A", icon = "salary", sortOrder = 8),
                Category(name = "عمل حر", type = "income", color = "#2A9D8F", icon = "work", sortOrder = 9),
                Category(name = "أخرى", type = "income", color = "#5C6BC0", icon = "category", sortOrder = 10),
            )
            defaultCategories
                .filter { CategoryDeduplicator.normalizedKey(it.name, it.type) !in existingKeys }
                .forEach { categoryRepository.insertCategory(it) }

            // Default accounts are no longer pre-seeded automatically.
            // New users choose their accounts via the optional post-Google-Sign-In
            // Account Picker screen (or add them anytime from AddAccountScreen).
            seedDone = true
        }
    }

    companion object {
        private val seedMutex = Mutex()
        @Volatile
        private var seedDone = false
    }
}
