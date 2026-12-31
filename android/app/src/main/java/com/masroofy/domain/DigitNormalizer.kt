package com.masroofy.domain

/**
 * Shared pure-Kotlin utility for normalizing Arabic-Indic (٠-٩),
 * Extended Arabic-Indic / Persian (۰-۹), and Arabic numeric separators
 * into standard ASCII digits and decimals.
 */
object DigitNormalizer {

    /** Hidden Unicode bidi / RTL control characters injected by Android/iOS text engines. */
    private val BIDI_MARKS_REGEX = Regex("[\\u200E\\u200F\\u202A-\\u202E\\u2066-\\u2069\\uFEFF]")

    /** Strips hidden Unicode bidi/RTL control marks from [text]. */
    fun stripBidiMarks(text: String): String = BIDI_MARKS_REGEX.replace(text, "")

    /**
     * Converts Arabic-Indic digits (٠-٩), Persian digits (۰-۹),
     * Arabic decimal separator (٫ → .), and Arabic thousands separator (٬ → ,).
     */
    fun normalizeDigits(text: String): String {
        val sb = StringBuilder(text.length)
        for (ch in text) {
            val mapped = when (ch) {
                '٠', '۰' -> '0'
                '١', '۱' -> '1'
                '٢', '۲' -> '2'
                '٣', '۳' -> '3'
                '٤', '۴' -> '4'
                '٥', '۵' -> '5'
                '٦', '۶' -> '6'
                '٧', '۷' -> '7'
                '٨', '۸' -> '8'
                '٩', '۹' -> '9'
                '٫' -> '.'
                '٬' -> ','
                else -> ch
            }
            sb.append(mapped)
        }
        return sb.toString()
    }

    /**
     * Strips bidi marks, normalizes Arabic/Persian digits & separators,
     * and collapses newlines/extra whitespace.
     */
    fun normalizeText(text: String): String {
        val stripped = stripBidiMarks(text)
        return normalizeDigits(stripped)
            .replace('\n', ' ')
            .replace('\r', ' ')
            .replace('\t', ' ')
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    /**
     * Normalizes a single numeric token (e.g., `"1,250.50"`, `"١٬٢٥٠٫٥٠"`, `"25,5"`)
     * into a plain ASCII decimal string (e.g., `"1250.50"`, `"25.5"`).
     */
    fun normalizeNumberToken(raw: String): String {
        val cleaned = normalizeDigits(stripBidiMarks(raw)).trim()
        if (cleaned.isEmpty()) return ""
        return when {
            cleaned.contains(',') && cleaned.contains('.') -> cleaned.replace(",", "")
            cleaned.contains(',') -> {
                val afterComma = cleaned.substringAfterLast(',')
                // Single comma followed by 1-2 digits is treated as a decimal comma (e.g. 25,5 or 25,50)
                if (cleaned.count { it == ',' } == 1 && afterComma.length in 1..2) {
                    cleaned.replace(',', '.')
                } else {
                    cleaned.replace(",", "")
                }
            }
            else -> cleaned
        }
    }

    /**
     * Safely parses a user-entered or extracted numeric string containing
     * Arabic/Persian/ASCII digits and optional commas/decimal separators.
     * Returns `null` for blank, malformed, NaN, or infinite inputs.
     */
    fun parseDecimal(raw: String?): Double? {
        if (raw.isNullOrBlank()) return null
        val normalized = normalizeNumberToken(raw)
        if (normalized.isEmpty()) return null
        val value = normalized.toDoubleOrNull() ?: return null
        return if (value.isFinite()) value else null
    }
}
