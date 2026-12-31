package com.masroofy.domain

import com.masroofy.data.dao.ExchangeRateDao
import java.util.ArrayDeque
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first

/**
 * Thread-safe currency-conversion service.
 *
 * Rates are kept in a bidirectional in-memory cache. `setRate("USD", "ILS", 3.6)`
 * makes both `USD->ILS` (x3.6) and `ILS->USD` (x1/3.6) immediately available.
 *
 * When no direct edge exists between two currencies (e.g. `JOD -> USD` when only
 * `JOD -> ILS` and `USD -> ILS` are seeded), `convert` performs a BFS across the
 * rate graph to compute a transitive rate.
 */
@Singleton
class CurrencyConverter @Inject constructor() {

    private val rates = ConcurrentHashMap<String, Double>()

    private fun key(from: String, to: String) =
        "${from.uppercase()}>${to.uppercase()}"

    /** Seed the cache from the persisted rate table. */
    suspend fun loadFromDao(dao: ExchangeRateDao) {
        dao.getAllRates().first().forEach { r ->
            setRate(r.fromCurrency, r.toCurrency, r.rate)
        }
    }

    /** Store one direction and its reciprocal. */
    fun setRate(from: String, to: String, rate: Double) {
        require(rate.isFinite() && rate > 0.0) { "Rate must be a positive finite number" }
        val f = from.uppercase()
        val t = to.uppercase()
        if (f == t) return
        rates[key(f, t)] = rate
        rates[key(t, f)] = 1.0 / rate
    }

    /**
     * Convert [amount] from [from] to [to].
     * Supports direct rates, reciprocals, and transitive multi-hop paths (e.g. JOD -> ILS -> USD).
     * Throws [IllegalArgumentException] when no path connects the two currencies.
     */
    fun convert(amount: Double, from: String, to: String): Double {
        val f = from.uppercase()
        val t = to.uppercase()
        if (f == t) return amount
        // Fast path: direct edge (both directions are stored by setRate).
        rates[key(f, t)]?.let { return amount * it }
        rates[key(t, f)]?.let { return amount / it }
        // Transitive fallback: BFS over the bidirectional rate graph.
        val transitiveRate = findTransitiveRate(f, t)
            ?: throw IllegalArgumentException("No exchange rate for $from -> $to")
        return amount * transitiveRate
    }

    private fun findTransitiveRate(start: String, target: String): Double? {
        val adjacency = mutableMapOf<String, MutableList<Pair<String, Double>>>()
        rates.forEach { (edgeKey, edgeRate) ->
            val sep = edgeKey.indexOf('>')
            if (sep <= 0 || sep >= edgeKey.lastIndex) return@forEach
            val src = edgeKey.substring(0, sep)
            val dst = edgeKey.substring(sep + 1)
            adjacency.getOrPut(src) { mutableListOf() }.add(dst to edgeRate)
        }
        val visited = mutableSetOf(start)
        val queue = ArrayDeque<Pair<String, Double>>()
        queue.add(start to 1.0)
        while (queue.isNotEmpty()) {
            val (current, accRate) = queue.removeFirst()
            for ((next, edgeRate) in adjacency[current].orEmpty()) {
                if (!visited.add(next)) continue
                val nextRate = accRate * edgeRate
                if (next == target) return nextRate
                queue.add(next to nextRate)
            }
        }
        return null
    }

    /** Null-safe variant of [convert]; returns null when no rate is available. */
    fun convertOrNull(amount: Double, from: String, to: String): Double? =
        try {
            convert(amount, from, to)
        } catch (_: IllegalArgumentException) {
            null
        }

    /** Convert to [home] currency, falling back to the original amount when unknown. */
    fun toHomeBase(amount: Double, currency: String, home: String): Double =
        convertOrNull(amount, currency, home) ?: amount
}
