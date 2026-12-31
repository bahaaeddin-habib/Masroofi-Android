package com.masroofy.data

import com.masroofy.data.models.Category
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CategoryDeduplicatorTest {

    private fun cat(id: Int, name: String, type: String) =
        Category(id = id, name = name, type = type, color = "#000000", icon = "category")

    @Test
    fun duplicatesOfSameNameAndTypeMapToLowestId() {
        val categories = listOf(
            cat(11, "ترفيه", "expense"),
            cat(1, "ترفيه", "expense"),
            cat(2, "طعام", "expense"),
        )
        val plan = CategoryDeduplicator.plan(categories)
        assertEquals(mapOf(11 to 1), plan)
    }

    @Test
    fun planIsDeterministicRegardlessOfInputOrder() {
        val group = listOf(
            cat(11, "أخرى", "expense"),
            cat(1, "أخرى", "expense"),
            cat(21, "أخرى", "expense"),
        )
        assertEquals(mapOf(11 to 1, 21 to 1), CategoryDeduplicator.plan(group))
        assertEquals(mapOf(11 to 1, 21 to 1), CategoryDeduplicator.plan(group.asReversed()))
    }

    @Test
    fun expenseAndIncomeWithSameNameNeverCollide() {
        val categories = listOf(
            cat(5, "أخرى", "expense"),
            cat(9, "أخرى", "income"),
        )
        assertTrue(CategoryDeduplicator.plan(categories).isEmpty())
    }

    @Test
    fun duplicateIncomeCategoriesStillMergeWithinIncome() {
        val categories = listOf(
            cat(9, "أخرى", "income"),
            cat(5, "أخرى", "expense"),
            cat(42, "أخرى", "income"),
        )
        // Only the two income rows merge (42 -> 9); the expense row is untouched.
        assertEquals(mapOf(42 to 9), CategoryDeduplicator.plan(categories))
    }

    @Test
    fun normalizedKeyTreatsTrimAndCaseAsEqual() {
        val categories = listOf(
            cat(1, "Entertainment", "expense"),
            cat(2, "entertainment ", "expense"),
            cat(3, "ENTERTAINMENT", "EXPENSE"),
        )
        val plan = CategoryDeduplicator.plan(categories)
        assertEquals(mapOf(2 to 1, 3 to 1), plan)
    }

    @Test
    fun uniqueCategoriesProduceEmptyPlan() {
        val categories = listOf(
            cat(1, "طعام", "expense"),
            cat(2, "مواصلات", "expense"),
            cat(3, "أخرى", "income"),
        )
        assertTrue(CategoryDeduplicator.plan(categories).isEmpty())
        assertTrue(CategoryDeduplicator.plan(emptyList()).isEmpty())
    }

    @Test
    fun normalizedKeySeparatesType() {
        val expenseKey = CategoryDeduplicator.normalizedKey("أخرى", "expense")
        val incomeKey = CategoryDeduplicator.normalizedKey("أخرى", "income")
        assertEquals("أخرى" to "EXPENSE", expenseKey)
        assertEquals("أخرى" to "INCOME", incomeKey)
        assertTrue(expenseKey != incomeKey)
    }
}
