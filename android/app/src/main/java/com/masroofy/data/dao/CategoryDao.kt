package com.masroofy.data.dao

import com.masroofy.data.models.Category
import kotlinx.coroutines.flow.Flow
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction as RoomTransaction
import androidx.room.Update

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY sort_order ASC, id ASC")
    suspend fun getAllCategoriesOnce(): List<Category>

    @Query("SELECT * FROM categories ORDER BY sort_order ASC, id ASC")
    fun getAllCategories(): Flow<List<Category>>

    @Query("SELECT * FROM categories WHERE is_custom = 1")
    fun getCustomCategories(): Flow<List<Category>>

    @Query("SELECT * FROM categories WHERE type = :type")
    fun getCategoriesByType(type: String): Flow<List<Category>>

    @Query("SELECT * FROM categories WHERE parent_id IS NULL")
    fun getRootCategories(): Flow<List<Category>>

    @Query("SELECT * FROM categories WHERE parent_id = :parentId")
    fun getSubcategories(parentId: Int): Flow<List<Category>>

    @Query("SELECT * FROM categories WHERE name LIKE :search")
    fun searchCategories(search: String): Flow<List<Category>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: Category)

    @Update
    suspend fun updateCategory(category: Category)

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteCategory(id: Int)

    @Query("SELECT * FROM categories WHERE id = :id")
    suspend fun getCategoryById(id: Int): Category?

    /**
     * Atomic duplicate-category removal. Remaps every row in transactions, budgets and
     * recurring_payments that still points at a removed duplicate id, then deletes the
     * duplicate rows. Runs inside a single SQLite transaction so either all references
     * are repointed and the duplicates disappear, or nothing changes.
     *
     * @return the number of duplicate category rows deleted.
     */
    @RoomTransaction
    suspend fun deduplicateCategories(mappings: Map<Int, Int>): Int {
        if (mappings.isEmpty()) return 0
        for ((fromId, toId) in mappings) {
            remapTransactionsCategory(fromId, toId)
            remapBudgetsCategory(fromId, toId)
            remapRecurringCategory(fromId, toId)
        }
        mappings.keys.forEach { deleteCategory(it) }
        return mappings.size
    }

    // Room allows a @Query to UPDATE other tables; keys are integers so no SQL-injection surface.
    @Query("UPDATE transactions SET category_id = :toId WHERE category_id = :fromId")
    suspend fun remapTransactionsCategory(fromId: Int, toId: Int)

    @Query("UPDATE budgets SET category_id = :toId WHERE category_id = :fromId")
    suspend fun remapBudgetsCategory(fromId: Int, toId: Int)

    @Query("UPDATE recurring_payments SET category_id = :toId WHERE category_id = :fromId")
    suspend fun remapRecurringCategory(fromId: Int, toId: Int)
}