package com.masroofy.data

import com.masroofy.data.models.Category

/**
 * Pure planner for category deduplication.
 * Groups by the normalized (name, type) key, keeping the lowest id per group.
 * Result: duplicateId -> canonicalId.
 */
object CategoryDeduplicator {

    fun normalizedKey(name: String, type: String): Pair<String, String> =
        name.trim().lowercase() to type.trim().uppercase()

    fun keyOf(category: Category): Pair<String, String> =
        normalizedKey(category.name, category.type)

    /**
     * Returns a map of duplicate category id -> canonical (lowest) id for every
     * group sharing the same normalized (name, type) key.
     * Groups with a single member are omitted; expense vs income never collide
     * because the type is part of the key.
     */
    fun plan(categories: List<Category>): Map<Int, Int> {
        val duplicates = mutableMapOf<Int, Int>()
        categories
            .groupBy { keyOf(it) }
            .values
            .filter { it.size > 1 }
            .forEach { group ->
                val canonical = group.minOf { it.id }
                group.forEach { if (it.id != canonical) duplicates[it.id] = canonical }
            }
        return duplicates
    }
}
