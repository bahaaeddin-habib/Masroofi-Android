package com.masroofy.presentation.ui.components

import android.content.Context
import com.masroofy.domain.DigitNormalizer
import java.time.LocalDate

fun currencySymbol(code: String): String = when (code.uppercase()) {
    "ILS" -> "₪"
    "USD" -> "$"
    "JOD" -> "د.أ"
    "EUR" -> "€"
    else -> code.uppercase()
}

fun formatMoney(amount: Double, currency: String): String =
    "\u200E${currencySymbol(currency)} ${formatAmount(amount)}\u200E"

/**
 * Formats a signed amount with explicit LTR isolation so `-` / `+` always stay
 * on the left side of the number in RTL Arabic layouts (e.g., `-95.00 ₪`).
 */
fun formatSignedAmount(amount: Double, currency: String, forcePlus: Boolean = false): String {
    val sign = when {
        amount < 0.0 -> "-"
        forcePlus && amount > 0.0 -> "+"
        else -> ""
    }
    return "\u200E$sign${formatAmount(kotlin.math.abs(amount))} ${currencySymbol(currency)}\u200E"
}

/**
 * Formats a transaction display amount with an explicit prefix (`+`, `-`, `⇄`)
 * kept cleanly on the left side of the digits inside RTL layouts.
 */
fun formatTransactionAmount(amount: Double, currency: String, prefix: String): String =
    "\u200E$prefix${formatAmount(kotlin.math.abs(amount))} ${currencySymbol(currency)}\u200E"

/**
 * Returns a short, friendly greeting name (first 1–2 words) so long display names
 * from Google Sign-In do not awkwardly truncate in the dashboard header.
 */
fun shortGreetingName(fullName: String): String {
    val words = fullName.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return when {
        words.isEmpty() -> ""
        words.size == 1 -> words[0]
        else -> "${words[0]} ${words[1]}"
    }
}

fun parsePositiveAmount(raw: String): Double? {
    val value = DigitNormalizer.parseDecimal(raw) ?: return null
    return if (value > 0.0) value else null
}

fun parseNonNegativeAmount(raw: String): Double? {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return 0.0
    val value = DigitNormalizer.parseDecimal(trimmed) ?: return null
    return if (value >= 0.0) value else null
}

fun isValidIsoDate(raw: String): Boolean =
    runCatching { LocalDate.parse(raw.trim()) }.isSuccess

fun transactionTypeLabel(context: Context, type: String): String =
    LocalizedLabels.transactionTypeLabel(context, type)
