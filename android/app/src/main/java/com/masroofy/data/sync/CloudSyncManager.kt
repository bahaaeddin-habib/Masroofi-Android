package com.masroofy.data.sync

import android.content.Context
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.masroofy.R
import com.masroofy.data.CategoryDeduplicator
import com.masroofy.data.auth.GoogleAuthManager
import com.masroofy.data.dao.AccountDao
import com.masroofy.data.dao.BudgetDao
import com.masroofy.data.dao.CategoryDao
import com.masroofy.data.dao.RecurringPaymentDao
import com.masroofy.data.dao.SavingsGoalDao
import com.masroofy.data.dao.TransactionDao
import com.masroofy.data.models.Account
import com.masroofy.data.models.Budget
import com.masroofy.data.models.Category
import com.masroofy.data.models.RecurringPayment
import com.masroofy.data.models.SavingsGoal
import com.masroofy.data.models.Transaction
import com.masroofy.data.preferences.UserPreferences
import com.masroofy.presentation.ui.components.LocalizedLabels
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

sealed class SyncState {
    object Idle : SyncState()
    object Syncing : SyncState()
    data class Synced(val timestamp: Long) : SyncState()
    data class Error(val message: String) : SyncState()
}

@Singleton
class CloudSyncManager @Inject constructor(
    private val authManager: GoogleAuthManager,
    private val accountDao: AccountDao,
    private val transactionDao: TransactionDao,
    private val categoryDao: CategoryDao,
    private val budgetDao: BudgetDao,
    private val savingsGoalDao: SavingsGoalDao,
    private val recurringPaymentDao: RecurringPaymentDao,
    private val userPreferences: UserPreferences,
    @ApplicationContext private val context: Context,
) {
    private val firestore: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }
    private val syncMutex = Mutex()

    private val _syncState = MutableStateFlow<SyncState>(
        userPreferences.lastSyncTimestamp.value.let { ts ->
            if (ts > 0L) SyncState.Synced(ts) else SyncState.Idle
        }
    )
    val syncState: StateFlow<SyncState> = _syncState.asStateFlow()

    val lastSyncTimestamp: StateFlow<Long> = userPreferences.lastSyncTimestamp

    private fun userDoc(uid: String): DocumentReference =
        firestore.collection("users").document(uid)

    private fun syncErrMsg(resId: Int): String =
        LocalizedLabels.localizedContext(context, userPreferences.appLanguage.value).getString(resId)

    /**
     * Push all local Room entities to Firestore using chunked batched writes.
     * Document IDs match Room primary keys so repeated pushes are idempotent.
     */
    suspend fun pushAllToCloud(uid: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val boundUid = userPreferences.getLastSyncedUid()
            if (!boundUid.isNullOrBlank() && boundUid != uid) {
                return@withContext Result.failure(
                    IllegalStateException(
                        "البيانات المحلية مرتبطة بحساب Google آخر. أعد تسجيل الدخول بنفس الحساب أو أعد تعيين البيانات المحلية أولاً."
                    )
                )
            }
            if (authManager.currentUser.value?.uid != uid) {
                return@withContext Result.failure(
                    IllegalStateException("انتهت جلسة تسجيل الدخول قبل إتمام الرفع.")
                )
            }

            val accounts = accountDao.getAllAccountsOnce()
            val transactions = transactionDao.getAllTransactionsOnce()
            val categories = categoryDao.getAllCategoriesOnce()
            val budgets = budgetDao.getAllBudgetsOnce()
            val goals = savingsGoalDao.getAllGoalsOnce()
            val recurring = recurringPaymentDao.getAllRecurringOnce()

            val operations = mutableListOf<Pair<DocumentReference, Map<String, Any?>>>()
            val root = userDoc(uid)

            accounts.forEach { a ->
                operations.add(
                    root.collection("accounts").document(a.id.toString()) to mapOf(
                        "id" to a.id,
                        "name" to a.name,
                        "type" to a.type,
                        "subtype" to a.subtype,
                        "balance" to a.balance,
                        "initial_balance" to a.initialBalance,
                        "currency" to a.currency,
                        "color" to a.color,
                        "icon" to a.icon,
                        "is_hidden" to a.isHidden,
                        "is_archived" to a.isArchived,
                        "created_at" to a.createdAt,
                        "updated_at" to a.updatedAt,
                    )
                )
            }

            categories.forEach { c ->
                operations.add(
                    root.collection("categories").document(c.id.toString()) to mapOf(
                        "id" to c.id,
                        "name" to c.name,
                        "type" to c.type,
                        "color" to c.color,
                        "icon" to c.icon,
                        "is_custom" to c.isCustom,
                        "parent_id" to c.parentId,
                        "sort_order" to c.sortOrder,
                        "currency" to c.currency,
                        "created_at" to c.createdAt,
                        "updated_at" to c.updatedAt,
                    )
                )
            }

            transactions.forEach { t ->
                operations.add(
                    root.collection("transactions").document(t.id.toString()) to mapOf(
                        "id" to t.id,
                        "type" to t.type,
                        "amount" to t.amount,
                        "description" to t.description,
                        "notes" to t.notes,
                        "date" to t.date,
                        "receipt_path" to t.receiptPath,
                        "is_recurring" to t.isRecurring,
                        "recurring_id" to t.recurringId,
                        "account_id" to t.accountId,
                        "to_account_id" to t.toAccountId,
                        "category_id" to t.categoryId,
                        "source" to t.source,
                        "currency" to t.currency,
                        "original_currency_amount" to t.originalCurrencyAmount,
                        "created_at" to t.createdAt,
                        "updated_at" to t.updatedAt,
                    )
                )
            }

            budgets.forEach { b ->
                operations.add(
                    root.collection("budgets").document(b.id.toString()) to mapOf(
                        "id" to b.id,
                        "name" to b.name,
                        "amount" to b.amount,
                        "period" to b.period,
                        "spent_amount" to b.spentAmount,
                        "start_date" to b.startDate,
                        "end_date" to b.endDate,
                        "category_id" to b.categoryId,
                        "is_active" to b.isActive,
                        "currency" to b.currency,
                        "created_at" to b.createdAt,
                        "updated_at" to b.updatedAt,
                    )
                )
            }

            goals.forEach { g ->
                operations.add(
                    root.collection("goals").document(g.id.toString()) to mapOf(
                        "id" to g.id,
                        "name" to g.name,
                        "target_amount" to g.targetAmount,
                        "current_amount" to g.currentAmount,
                        "target_date" to g.targetDate,
                        "is_active" to g.isActive,
                        "currency" to g.currency,
                        "created_at" to g.createdAt,
                        "updated_at" to g.updatedAt,
                    )
                )
            }

            recurring.forEach { r ->
                operations.add(
                    root.collection("recurring_payments").document(r.id.toString()) to mapOf(
                        "id" to r.id,
                        "name" to r.name,
                        "amount" to r.amount,
                        "frequency" to r.frequency,
                        "next_due_date" to r.nextDueDate,
                        "start_date" to r.startDate,
                        "end_date" to r.endDate,
                        "account_id" to r.accountId,
                        "category_id" to r.categoryId,
                        "is_active" to r.isActive,
                        "currency" to r.currency,
                        "created_at" to r.createdAt,
                        "updated_at" to r.updatedAt,
                    )
                )
            }

            // Commit in chunks of 450 (Firestore limit is 500 writes per batch)
            val nowTs = System.currentTimeMillis()
            root.set(
                mapOf(
                    "display_name" to userPreferences.profileName.value,
                    "default_currency" to userPreferences.homeCurrency.value,
                    "last_synced_at" to nowTs,
                ),
                SetOptions.merge()
            ).await()

            operations.chunked(450).forEach { chunk ->
                val batch = firestore.batch()
                chunk.forEach { (ref, data) ->
                    batch.set(ref, data, SetOptions.merge())
                }
                batch.commit().await()
            }

            Result.success(Unit)
        } catch (_: Exception) {
            Result.failure(Exception(syncErrMsg(R.string.sync_error_upload)))
        }
    }

    /**
     * Download all user documents from Firestore and upsert into local Room database.
     */
    suspend fun pullFromCloud(uid: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val root = userDoc(uid)

            val accountSnap = root.collection("accounts").get().await()
            accountSnap.documents.forEach { doc ->
                val id = doc.getLong("id")?.toInt() ?: doc.id.toIntOrNull() ?: return@forEach
                val account = Account(
                    id = id,
                    name = doc.getString("name") ?: return@forEach,
                    type = doc.getString("type") ?: "cash",
                    subtype = doc.getString("subtype") ?: "",
                    balance = doc.getDouble("balance") ?: 0.0,
                    initialBalance = doc.getDouble("initial_balance") ?: 0.0,
                    currency = doc.getString("currency") ?: "ILS",
                    color = doc.getString("color") ?: "#16B98A",
                    icon = doc.getString("icon") ?: "cash",
                    isHidden = doc.getBoolean("is_hidden") ?: false,
                    isArchived = doc.getBoolean("is_archived") ?: false,
                    createdAt = doc.getString("created_at") ?: "",
                    updatedAt = doc.getString("updated_at") ?: "",
                )
                accountDao.insertAccount(account)
            }

            val categorySnap = root.collection("categories").get().await()
            // Skip cloud categories whose normalized (name, type) key already exists
            // locally, so a cloud pull can never create a same-name duplicate.
            val localCategoryKeys = categoryDao.getAllCategoriesOnce()
                .map { CategoryDeduplicator.normalizedKey(it.name, it.type) }
                .toMutableSet()
            categorySnap.documents.forEach { doc ->
                val id = doc.getLong("id")?.toInt() ?: doc.id.toIntOrNull() ?: return@forEach
                val category = Category(
                    id = id,
                    name = doc.getString("name") ?: return@forEach,
                    type = doc.getString("type") ?: "expense",
                    color = doc.getString("color") ?: "#16B98A",
                    icon = doc.getString("icon") ?: "category",
                    isCustom = doc.getBoolean("is_custom") ?: false,
                    parentId = doc.getLong("parent_id")?.toInt(),
                    sortOrder = doc.getLong("sort_order")?.toInt() ?: 0,
                    currency = doc.getString("currency") ?: "ILS",
                    createdAt = doc.getString("created_at") ?: "",
                    updatedAt = doc.getString("updated_at") ?: "",
                )
                val key = CategoryDeduplicator.keyOf(category)
                if (key in localCategoryKeys) return@forEach
                localCategoryKeys.add(key)
                categoryDao.insertCategory(category)
            }

            val txSnap = root.collection("transactions").get().await()
            txSnap.documents.forEach { doc ->
                val id = doc.getLong("id")?.toInt() ?: doc.id.toIntOrNull() ?: return@forEach
                val tx = Transaction(
                    id = id,
                    type = doc.getString("type") ?: "expense",
                    amount = doc.getDouble("amount") ?: 0.0,
                    description = doc.getString("description"),
                    notes = doc.getString("notes"),
                    date = doc.getString("date") ?: "",
                    receiptPath = doc.getString("receipt_path"),
                    isRecurring = doc.getBoolean("is_recurring") ?: false,
                    recurringId = doc.getLong("recurring_id")?.toInt(),
                    accountId = doc.getLong("account_id")?.toInt() ?: 0,
                    toAccountId = doc.getLong("to_account_id")?.toInt(),
                    categoryId = doc.getLong("category_id")?.toInt() ?: 0,
                    source = doc.getString("source"),
                    currency = doc.getString("currency") ?: "ILS",
                    originalCurrencyAmount = doc.getDouble("original_currency_amount") ?: 0.0,
                    createdAt = doc.getString("created_at") ?: "",
                    updatedAt = doc.getString("updated_at") ?: "",
                )
                transactionDao.insertTransaction(tx)
            }

            val budgetSnap = root.collection("budgets").get().await()
            budgetSnap.documents.forEach { doc ->
                val id = doc.getLong("id")?.toInt() ?: doc.id.toIntOrNull() ?: return@forEach
                val budget = Budget(
                    id = id,
                    name = doc.getString("name") ?: return@forEach,
                    amount = doc.getDouble("amount") ?: 0.0,
                    period = doc.getString("period") ?: "month",
                    spentAmount = doc.getDouble("spent_amount") ?: 0.0,
                    startDate = doc.getString("start_date") ?: "",
                    endDate = doc.getString("end_date") ?: "",
                    categoryId = doc.getLong("category_id")?.toInt(),
                    isActive = doc.getBoolean("is_active") ?: true,
                    currency = doc.getString("currency") ?: "ILS",
                    createdAt = doc.getString("created_at") ?: "",
                    updatedAt = doc.getString("updated_at") ?: "",
                )
                budgetDao.insertBudget(budget)
            }

            val goalSnap = root.collection("goals").get().await()
            goalSnap.documents.forEach { doc ->
                val id = doc.getLong("id")?.toInt() ?: doc.id.toIntOrNull() ?: return@forEach
                val goal = SavingsGoal(
                    id = id,
                    name = doc.getString("name") ?: return@forEach,
                    targetAmount = doc.getDouble("target_amount") ?: 0.0,
                    currentAmount = doc.getDouble("current_amount") ?: 0.0,
                    targetDate = doc.getString("target_date") ?: "",
                    isActive = doc.getBoolean("is_active") ?: true,
                    currency = doc.getString("currency") ?: "ILS",
                    createdAt = doc.getString("created_at") ?: "",
                    updatedAt = doc.getString("updated_at") ?: "",
                )
                savingsGoalDao.insertGoal(goal)
            }

            val recurringSnap = root.collection("recurring_payments").get().await()
            recurringSnap.documents.forEach { doc ->
                val id = doc.getLong("id")?.toInt() ?: doc.id.toIntOrNull() ?: return@forEach
                val payment = RecurringPayment(
                    id = id,
                    name = doc.getString("name") ?: return@forEach,
                    amount = doc.getDouble("amount") ?: 0.0,
                    frequency = doc.getString("frequency") ?: "monthly",
                    nextDueDate = doc.getString("next_due_date") ?: "",
                    startDate = doc.getString("start_date") ?: "",
                    endDate = doc.getString("end_date"),
                    accountId = doc.getLong("account_id")?.toInt() ?: 0,
                    categoryId = doc.getLong("category_id")?.toInt(),
                    isActive = doc.getBoolean("is_active") ?: true,
                    currency = doc.getString("currency") ?: "ILS",
                    createdAt = doc.getString("created_at") ?: "",
                    updatedAt = doc.getString("updated_at") ?: "",
                )
                recurringPaymentDao.insertRecurring(payment)
            }

            // Post-pull safety net: merge any leftover duplicates (references are
            // remapped first, so no data is lost). Idempotent.
            val dedupPlan = CategoryDeduplicator.plan(categoryDao.getAllCategoriesOnce())
            if (dedupPlan.isNotEmpty()) {
                categoryDao.deduplicateCategories(dedupPlan)
            }

            Result.success(Unit)
        } catch (_: Exception) {
            Result.failure(Exception(syncErrMsg(R.string.sync_error_download)))
        }
    }

    /**
     * Full offline-safe sync with strict account-switch protection:
     * - Serialized via [syncMutex] so overlapping syncs cannot interleave.
     * - Blocks pushing/merging if local Room data is already bound to a different Google UID.
     * - Aborts cleanly if the user signs out mid-sync.
     */
    suspend fun syncNow(): Result<Unit> = syncMutex.withLock {
        val user = authManager.currentUser.value
            ?: return@withLock Result.failure(IllegalStateException("يجب تسجيل الدخول بحساب Google أولاً."))
        val uid = user.uid

        val boundUid = userPreferences.getLastSyncedUid()
        if (!boundUid.isNullOrBlank() && boundUid != uid) {
            val msg = "البيانات المحلية مرتبطة بحساب Google آخر. لحماية خصوصيتك، أعد تسجيل الدخول بنفس الحساب أو أعد تعيين البيانات المحلية قبل المزامنة."
            _syncState.value = SyncState.Error(msg)
            return@withLock Result.failure(IllegalStateException(msg))
        }

        _syncState.value = SyncState.Syncing

        val pullResult = pullFromCloud(uid)
        if (pullResult.isFailure) {
            val msg = pullResult.exceptionOrNull()?.message ?: "تعذر المزامنة من السحابة"
            _syncState.value = SyncState.Error(msg)
            return@withLock pullResult
        }

        // Verify user did not sign out or switch accounts during pull.
        if (authManager.currentUser.value?.uid != uid) {
            val msg = "تم إيقاف المزامنة بعد تسجيل الخروج."
            _syncState.value = SyncState.Error(msg)
            return@withLock Result.failure(IllegalStateException(msg))
        }

        val pushResult = pushAllToCloud(uid)
        if (pushResult.isFailure) {
            val msg = pushResult.exceptionOrNull()?.message ?: "تعذر رفع البيانات إلى السحابة"
            _syncState.value = SyncState.Error(msg)
            return@withLock pushResult
        }

        val now = System.currentTimeMillis()
        userPreferences.setLastSyncedUid(uid)
        userPreferences.setLastSyncTimestamp(now)
        _syncState.value = SyncState.Synced(now)
        Result.success(Unit)
    }
}
