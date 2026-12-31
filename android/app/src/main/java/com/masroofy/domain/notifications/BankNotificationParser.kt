package com.masroofy.domain.notifications

import com.masroofy.domain.DigitNormalizer
import java.util.Locale

/**
 * Bilingual (Arabic / English / mixed) parser for Bank of Palestine (`com.pcnc.bop`),
 * PalPay (`com.pcnc.wallet`), AIB (`com.pcnc.aib`), and PIB (`com.icsfs.pibank`) notifications.
 *
 * 100% local processing — no Firebase/Firestore upload, no network calls,
 * and ZERO raw notification text or amounts logged.
 * Strictly ignores OTP, verification codes, password alerts, and promotional messages.
 * Does NOT request READ_SMS permission.
 */
object BankNotificationParser {

    /** Known Google Play package names for Palestinian bank & wallet apps */
    const val PKG_PALPAY = "com.pcnc.wallet"
    const val PKG_BOP = "com.pcnc.bop"
    const val PKG_AIB = "com.pcnc.aib"
    const val PKG_PIB = "com.icsfs.pibank"

    /** Bank of Palestine notification keywords (fallback when packageName is unavailable) */
    private val BOP_KEYWORDS = listOf("بنك فلسطين", "bank of palestine", "bop")

    /** PalPay notification keywords (fallback when packageName is unavailable) */
    private val PALPAY_KEYWORDS = listOf("بال باي", "بالباي", "palpay", "pal pay")

    /** Strictly ignored OTP / verification / promo keywords (Arabic & English) */
    private val IGNORED_KEYWORDS = listOf(
        "otp", "verification", "verify", "code", "pin", "password",
        "passcode", "security code", "one-time", "one time",
        "promo", "promotion", "offer",
        "رمز", "كود", "تحقق", "كلمة مرور", "كلمة سر", "عرض", "خصم حصري", "استبيان"
    )

    /** Outgoing / debit / expense keywords (Arabic & English) */
    private val DEBIT_KEYWORDS = listOf(
        // Arabic
        "الدفع لصديق", "تحويل دفع لصديق", "دفع لصديق",
        "تحويل لمستفيد", "تحويل إلى مستفيد", "موبايل: تحويل بنكي", "تحويل بنكي",
        "دفع لتاجر", "شحن رصيد", "دفع فاتورة", "سحب نقدي", "تم الدفع",
        "سحب", "خصم", "شراء", "إنفاق", "انفاق", "دفع",
        "حوالة صادرة", "تحويل صادر", "مدفوعات", "تسديد",
        // English
        "pay to friend", "transfer to beneficiary", "bank transfer",
        "bill payment", "top up", "top-up",
        "payment", "paid", "purchase", "debit", "debited",
        "withdrawn", "withdrawal", "withdraw", "sent", "spent"
    )

    /** Incoming / credit / income keywords (Arabic & English) */
    private val CREDIT_KEYWORDS = listOf(
        // Arabic
        "تم استلام", "استلام", "إيداع", "ايداع",
        "حوالة واردة", "تحويل وارد", "إضافة", "اضافة",
        "مستلم", "وارد", "راتب", "مرتجع",
        // English
        "received", "deposit", "deposited", "credit", "credited",
        "incoming", "salary", "refund"
    )

    /** Currency-anchored amount regexes (high confidence, both orders) */
    private val AMOUNT_WITH_CURRENCY_BEFORE = Regex(
        "(?:₪|\\$|€|ils|nis|usd|jod|eur|شيكل|شيقل|شواكل|شاقل|دولار|دينار|يورو|د\\.أ)\\s*(\\d{1,3}(?:,\\d{3})*(?:\\.\\d{1,2})?|\\d+(?:[.,]\\d{1,2})?)",
        RegexOption.IGNORE_CASE
    )
    private val AMOUNT_WITH_CURRENCY_AFTER = Regex(
        "(\\d{1,3}(?:,\\d{3})*(?:\\.\\d{1,2})?|\\d+(?:[.,]\\d{1,2})?)\\s*(?:₪|\\$|€|ils|nis|usd|jod|eur|شيكل|شيقل|شواكل|شاقل|دولار|دينار|يورو|د\\.أ|ريال)",
        RegexOption.IGNORE_CASE
    )
    /** Fallback numeric regex (supports thousands commas and decimals) */
    private val AMOUNT_FALLBACK_REGEX = Regex(
        "(?<![*#\\d])(\\d{1,3}(?:,\\d{3})*(?:\\.\\d{1,2})?|\\d+(?:[.,]\\d{1,2})?)(?![*#\\d])"
    )
    private val BENEFICIARY_REGEX = Regex(":\\s*([^,:،\\n]+?)\\s*[,،]\\s*بمبلغ", RegexOption.IGNORE_CASE)

    /** Maps a known Android package name directly to a Masroofi source/account hint. */
    fun sourceFromPackage(packageName: String?): String? {
        if (packageName.isNullOrBlank()) return null
        return when (packageName.trim().lowercase(Locale.ROOT)) {
            PKG_BOP -> "bank_palestine"
            PKG_PALPAY -> "pal_pay"
            PKG_AIB -> "aib"
            PKG_PIB -> "pib"
            else -> null
        }
    }

    /** Delegates to [DigitNormalizer.normalizeText] (strips bidi marks, normalizes digits & whitespace). */
    internal fun normalizeText(text: String): String = DigitNormalizer.normalizeText(text)

    /** Returns true if the message looks like an OTP, verification code, password, or promo. */
    fun isIgnoredMessage(text: String?): Boolean {
        if (text.isNullOrBlank()) return true
        val lower = normalizeText(text).lowercase(Locale.ROOT)
        return IGNORED_KEYWORDS.any { lower.contains(it) }
    }

    /** Extract normalized ASCII amount string from notification text, or null if absent. */
    fun extractAmount(text: String?): String? {
        if (text.isNullOrBlank()) return null
        val normalized = normalizeText(text)

        val match = AMOUNT_WITH_CURRENCY_BEFORE.find(normalized)
            ?: AMOUNT_WITH_CURRENCY_AFTER.find(normalized)
            ?: AMOUNT_FALLBACK_REGEX.find(normalized)
            ?: return null

        val raw = match.groupValues.getOrNull(1)?.trim() ?: return null
        val cleaned = DigitNormalizer.normalizeNumberToken(raw)
        val value = cleaned.toDoubleOrNull() ?: return null
        return if (value.isFinite() && value > 0.0) cleaned else null
    }

    /** Detect currency code from notification text (supports before & after amount). */
    fun extractCurrency(text: String?): String {
        if (text.isNullOrBlank()) return "ILS"
        val lower = normalizeText(text).lowercase(Locale.ROOT)
        return when {
            lower.contains("usd") || lower.contains("دولار") || lower.contains("dollar") || lower.contains("$") -> "USD"
            lower.contains("jod") || lower.contains("دينار") || lower.contains("dinar") || lower.contains("د.أ") -> "JOD"
            lower.contains("eur") || lower.contains("يورو") || lower.contains("euro") || lower.contains("€") -> "EUR"
            lower.contains("ils") || lower.contains("nis") || lower.contains("شيكل") ||
                lower.contains("شيقل") || lower.contains("شواكل") || lower.contains("shekel") || lower.contains("₪") -> "ILS"
            else -> "ILS"
        }
    }

    /** Detect transaction type ("income" vs "expense") from notification text. */
    fun extractType(text: String?): String {
        if (text.isNullOrBlank()) return "expense"
        val lower = normalizeText(text).lowercase(Locale.ROOT)
        val isCredit = CREDIT_KEYWORDS.any { lower.contains(it) }
        val isDebit = DEBIT_KEYWORDS.any { lower.contains(it) }
        return if (isCredit && !isDebit) "income" else "expense"
    }

    /** Extract description from notification text (prefers beneficiary name when present). */
    fun extractDescription(text: String?): String? {
        if (text.isNullOrBlank()) return null
        val normalized = normalizeText(text)
        val beneficiaryMatch = BENEFICIARY_REGEX.findAll(normalized).lastOrNull()
        val beneficiary = beneficiaryMatch?.groupValues?.getOrNull(1)?.trim()
        if (!beneficiary.isNullOrBlank()) return beneficiary

        val amount = extractAmount(text) ?: return normalized.trim().ifEmpty { null }
        val withoutAmount = normalized.replaceFirst(amount, "")
            .replace(Regex("\\s+"), " ")
            .trim(' ', '-', ':', '،', ',')
        return withoutAmount.ifEmpty { null }
    }

    /** Check if this is a Bank of Palestine notification */
    fun isBankPalestine(text: String?): Boolean {
        if (text.isNullOrBlank()) return false
        val lower = normalizeText(text).lowercase(Locale.ROOT)
        return BOP_KEYWORDS.any { lower.contains(it) }
    }

    /** Check if this is a PalPay notification */
    fun isPalPay(text: String?): Boolean {
        if (text.isNullOrBlank()) return false
        val lower = normalizeText(text).lowercase(Locale.ROOT)
        return PALPAY_KEYWORDS.any { lower.contains(it) }
    }

    /** Parsed transaction result (never uploaded or logged). */
    data class ParsedTransaction(
        val source: String,           // "bank_palestine", "pal_pay", "aib", or "pib"
        val amount: String,           // Normalized ASCII positive numeric amount
        val description: String?,     // Optional sanitized description
        val type: String = "expense", // "expense" or "income"
        val currency: String = "ILS", // "ILS", "USD", "JOD", "EUR"
    )

    /**
     * Parses a notification from a known bank/wallet package (preferred) or by text keywords.
     */
    fun parse(
        title: String?,
        body: String?,
        packageName: String? = null,
    ): ParsedTransaction? {
        val combined = listOfNotNull(title, body)
            .map { normalizeText(it) }
            .filter { it.isNotBlank() }
            .joinToString(" ")
        return parseTransaction(combined, packageName)
    }

    /**
     * Parses an Arabic, English, or mixed notification from a supported provider.
     * Returns `null` if blank, ignored (OTP/promo), unknown provider, or missing valid positive amount.
     */
    fun parseTransaction(text: String?, packageName: String? = null): ParsedTransaction? {
        if (text.isNullOrBlank()) return null
        if (isIgnoredMessage(text)) return null

        val source = sourceFromPackage(packageName) ?: when {
            isBankPalestine(text) -> "bank_palestine"
            isPalPay(text) -> "pal_pay"
            else -> return null
        }

        val amount = extractAmount(text) ?: return null
        val description = extractDescription(text)
        val type = extractType(text)
        val currency = extractCurrency(text)

        return ParsedTransaction(
            source = source,
            amount = amount,
            description = description,
            type = type,
            currency = currency,
        )
    }
}
