package com.masroofy.data.repositories

import com.masroofy.data.CategoryDeduplicator
import com.masroofy.data.dao.CategoryDao
import com.masroofy.data.models.Category
import kotlinx.coroutines.flow.Flow

class CategoryRepository(private val categoryDao: CategoryDao) {
    val allCategories: Flow<List<Category>> = categoryDao.getAllCategories()
    val rootCategories: Flow<List<Category>> = categoryDao.getRootCategories()
    val customCategories: Flow<List<Category>> = categoryDao.getCustomCategories()

    suspend fun insertCategory(category: Category) =
        categoryDao.insertCategory(category)

    suspend fun updateCategory(category: Category) =
        categoryDao.updateCategory(category)

    suspend fun deleteCategory(id: Int) =
        categoryDao.deleteCategory(id)

    /**
     * Merges duplicate categories (same normalized name + type), remapping every
     * reference in transactions / budgets / recurring_payments before deleting the
     * duplicate rows. No data is lost. Idempotent.
     *
     * @return the number of duplicate category rows removed (0 when already clean).
     */
    suspend fun deduplicateCategories(): Int {
        val plan = CategoryDeduplicator.plan(categoryDao.getAllCategoriesOnce())
        return categoryDao.deduplicateCategories(plan)
    }
}
