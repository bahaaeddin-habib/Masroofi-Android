package com.masroofy.domain

import java.util.Locale

/**
 * Result of parsing an Arabic, English, or mixed voice utterance
 * into structured transaction fields for QuickAddBottomSheet pre-fill.
 *
 * Processing is 100% local — no Firebase/Firestore upload, no network calls.
 * Never auto-saves without user confirmation.
 */
data class ParsedVoiceExpense(
    val type: String,                 // "expense" or "income"
    val amount: Double,               // Always > 0 and finite
    val currency: String? = null,     // "ILS", "USD", "JOD", "EUR" or null if unspecified
    val accountHint: String? = null,  // "bop", "aib", "pib", "palpay", "jawwalpay", "cash", "bank", "wallet" or null
    val description: String,          // Cleaned user description
    val categoryHint: String? = null, // Suggested Arabic category name or null
)

/**
 * Parses Arabic, English, and mixed speech input from the voice recognizer
 * and extracts structured transaction fields.
 *
 * Processing is 100% local — no Firebase/Firestore upload, no network calls.
 * Does NOT request READ_SMS permission.
 */
class ArabicExpenseVoiceParser {

    /**
     * Parses a raw speech transcript into a [ParsedVoiceExpense], or returns `null`
     * if the text is blank or does not contain a valid positive numeric amount.
     */
    fun parse(rawText: String?): ParsedVoiceExpense? {
        if (rawText.isNullOrBlank()) return null

        val normalized = DigitNormalizer.normalizeText(rawText)
        if (normalized.isEmpty()) return null

        // Extract first positive numeric value (supports 1,250.50, 25,5, 25.50, 120)
        val amountMatch = AMOUNT_REGEX.find(normalized) ?: return null
        val rawNumber = amountMatch.value
        val amount = DigitNormalizer.parseDecimal(rawNumber) ?: return null
        if (!amount.isFinite() || amount <= 0.0) return null

        val lower = normalized.lowercase(Locale.ROOT)

        val type = detectType(lower)
        val currency = detectCurrency(lower)
        val accountHint = detectAccountHint(lower)
        val categoryHint = detectCategoryHint(lower, type)
        val description = buildDescription(normalized, rawNumber)

        return ParsedVoiceExpense(
            type = type,
            amount = amount,
            currency = currency,
            accountHint = accountHint,
            description = description,
            categoryHint = categoryHint,
        )
    }

    /** Converts Arabic-Indic (٠-٩) and Persian (۰-۹) digits to ASCII (0-9). */
    internal fun convertArabicIndicDigits(text: String?): String? {
        if (text.isNullOrEmpty()) return null
        return DigitNormalizer.normalizeDigits(text)
    }

    private fun detectType(lower: String): String {
        val isIncome = INCOME_KEYWORDS.any { lower.contains(it) }
        val isExpense = EXPENSE_KEYWORDS.any { lower.contains(it) }
        return when {
            isIncome && !isExpense -> "income"
            else -> "expense"
        }
    }

    private fun detectCurrency(lower: String): String? = when {
        USD_KEYWORDS.any { lower.contains(it) } -> "USD"
        JOD_KEYWORDS.any { lower.contains(it) } -> "JOD"
        EUR_KEYWORDS.any { lower.contains(it) } -> "EUR"
        ILS_KEYWORDS.any { lower.contains(it) } -> "ILS"
        else -> null
    }

    private fun detectAccountHint(lower: String): String? = when {
        AIB_KEYWORDS.any { lower.contains(it) } -> "aib"
        PIB_KEYWORDS.any { lower.contains(it) } -> "pib"
        JAWWALPAY_KEYWORDS.any { lower.contains(it) } -> "jawwalpay"
        PALPAY_KEYWORDS.any { lower.contains(it) } -> "palpay"
        BOP_KEYWORDS.any { lower.contains(it) } -> "bop"
        CASH_KEYWORDS.any { lower.contains(it) } -> "cash"
        BANK_KEYWORDS.any { lower.contains(it) } -> "bank"
        WALLET_KEYWORDS.any { lower.contains(it) } -> "wallet"
        else -> null
    }

    private fun detectCategoryHint(lower: String, type: String): String? {
        if (type == "income") {
            return when {
                lower.contains("راتب") || lower.contains("معاش") || lower.contains("salary") -> "راتب"
                lower.contains("عمل حر") || lower.contains("فريلانس") || lower.contains("freelance") -> "عمل حر"
                else -> "أخرى"
            }
        }
        return CATEGORY_RULES.firstOrNull { (_, keywords) ->
            keywords.any { lower.contains(it) }
        }?.first
    }

    private fun buildDescription(normalized: String, rawNumber: String): String {
        var cleaned = normalized.replaceFirst(rawNumber, " ")
        for (token in STRIP_WORDS) {
            cleaned = cleaned.replace(
                Regex("(?<![\\p{L}\\p{N}])${Regex.escape(token)}(?![\\p{L}\\p{N}])", RegexOption.IGNORE_CASE),
                " "
            )
        }
        cleaned = cleaned
            .replace(Regex("[₪\$€]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim(' ', '-', ':', '،', ',', '.')
        return cleaned.ifBlank { normalized.trim() }
    }

    companion object {
        private val AMOUNT_REGEX = Regex("\\d+(?:[.,]\\d+)*")

        private val INCOME_KEYWORDS = listOf(
            // Arabic
            "راتب", "معاش", "دخل", "قبضت", "استلمت", "أخذت", "اخذت",
            "إيداع", "ايداع", "مكافأة", "مكافاه", "عمل حر", "فريلانس",
            "تحويل وارد", "جاني", "وصلني",
            // English
            "income", "salary", "received", "deposit", "freelance", "earned", "refund", "bonus"
        )

        private val EXPENSE_KEYWORDS = listOf(
            // Arabic
            "صرفت", "دفعت", "اشتريت", "شريت", "حاسبت", "مصروف", "دفعة",
            "شراء", "خصم", "سحب",
            // English
            "expense", "spent", "paid", "bought", "purchase", "payment", "pay"
        )

        private val ILS_KEYWORDS = listOf("شيكل", "شيقل", "شواكل", "شاقل", "₪", "ils", "nis", "shekel", "shekels")
        private val USD_KEYWORDS = listOf("دولار", "دولارات", "$", "usd", "dollar", "dollars")
        private val JOD_KEYWORDS = listOf("دينار", "دنانير", "د.أ", "jod", "dinar", "dinars")
        private val EUR_KEYWORDS = listOf("يورو", "€", "eur", "euro", "euros")

        private val AIB_KEYWORDS = listOf("الإسلامي العربي", "الاسلامي العربي", "arab islamic", "aib")
        private val PIB_KEYWORDS = listOf("الإسلامي الفلسطيني", "الاسلامي الفلسطيني", "palestine islamic", "islami", "pib")
        private val BOP_KEYWORDS = listOf("بنك فلسطين", "bop", "bank of palestine")
        private val JAWWALPAY_KEYWORDS = listOf("جوال باي", "jawwal pay", "jawwalpay")
        private val PALPAY_KEYWORDS = listOf("بال باي", "بالباي", "palpay", "pal pay")
        private val CASH_KEYWORDS = listOf("كاش", "نقد", "نقدي", "نقداً", "cash")
        private val BANK_KEYWORDS = listOf("بنكي", "البنك", "بطاقة", "فيزا", "bank")
        private val WALLET_KEYWORDS = listOf("محفظة", "محفظتي", "wallet")

        private val CATEGORY_RULES: List<Pair<String, List<String>>> = listOf(
            "طعام" to listOf(
                "طعام", "أكل", "اكل", "مطعم", "غداء", "عشاء", "فطور", "قهوة", "شاي",
                "سوبرماركت", "بقالة", "خبز", "خضار", "لحم", "فلافل", "شاورما", "بيتزا",
                "food", "lunch", "dinner", "breakfast", "coffee", "restaurant", "grocery", "groceries"
            ),
            "مواصلات" to listOf(
                "مواصلات", "تاكسي", "مواصلة", "بنزين", "سولار", "باص", "سيارة", "سرفيس", "أوبر", "اوبر", "وقود",
                "taxi", "bus", "fuel", "gas", "transport", "uber", "car"
            ),
            "فواتير" to listOf(
                "فواتير", "فاتورة", "كهرباء", "مياه", "ماء", "إنترنت", "انترنت", "نت", "جوال", "اتصالات", "إيجار", "ايجار", "غاز",
                "bill", "bills", "electricity", "water", "internet", "rent", "phone"
            ),
            "تسوق" to listOf(
                "تسوق", "ملابس", "حذاء", "مول", "سوق", "شراء", "هدايا", "هدية",
                "shopping", "clothes", "shoes", "mall", "gift"
            ),
            "صحة" to listOf(
                "صحة", "دواء", "صيدلية", "دكتور", "طبيب", "مستشفى", "عيادة", "تحليل", "علاج",
                "health", "medicine", "pharmacy", "doctor", "hospital", "clinic"
            ),
            "ترفيه" to listOf(
                "ترفيه", "سينما", "لعبة", "العاب", "كافيه", "رحلة", "نادي", "جيم", "اشتراك",
                "entertainment", "cinema", "game", "cafe", "trip", "gym", "subscription"
            ),
        )

        private val STRIP_WORDS = listOf(
            "شيكل", "شيقل", "شواكل", "شاقل", "ils", "nis", "shekel", "shekels",
            "دولار", "دولارات", "usd", "dollar", "dollars",
            "دينار", "دنانير", "jod", "dinar", "dinars",
            "يورو", "eur", "euro", "euros",
            "بنك فلسطين", "bop", "بال باي", "بالباي", "palpay", "pal pay",
            "جوال باي", "jawwal pay", "jawwalpay", "aib", "pib",
            "كاش", "نقدي", "نقداً", "نقد", "cash",
            "من", "في", "على", "بـ", "بواسطة", "عن طريق", "عبر",
            "spent", "paid", "received", "with", "via", "from", "for", "on", "in", "by"
        )
    }
}
