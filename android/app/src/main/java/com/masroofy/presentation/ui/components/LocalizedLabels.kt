package com.masroofy.presentation.ui.components

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/**
 * Display-only localization helpers for built-in Arabic database/seed labels.
 *
 * Room entities and Firestore documents are NEVER modified — translation happens
 * purely at render time when the active UI language is English (`"en"`).
 * Custom user-entered names pass through untouched.
 */
object LocalizedLabels {

    private val CATEGORY_MAP = mapOf(
        "طعام" to "Food",
        "غذاء" to "Food",
        "مواصلات" to "Transport",
        "فواتير" to "Bills",
        "تسوق" to "Shopping",
        "ملابس" to "Clothes",
        "صحة" to "Health",
        "ترفيه" to "Entertainment",
        "تعليم" to "Education",
        "راتب" to "Salary",
        "عمل حر" to "Freelance",
        "مكافأة" to "Bonus",
        "أخرى" to "Other",
        "اخرى" to "Other",
    )

    private val ACCOUNT_NAME_MAP = mapOf(
        "كاش" to "Cash",
        "نقدي" to "Cash",
        "بنكي" to "Bank",
        "محفظة" to "Wallet",
        "محفظتي" to "My Wallet",
        "حساب بنكي" to "Bank Account",
        "محفظة إلكترونية" to "E-Wallet",
        "بنك فلسطين" to "Bank of Palestine",
        "بال باي" to "PalPay",
        "بال باي - محفظتي" to "PalPay - Mahfazati",
        "جوال باي بلس" to "Jawwal Pay+",
        "البنك الإسلامي العربي" to "Arab Islamic Bank",
        "البنك الإسلامي الفلسطيني" to "Palestine Islamic Bank",
    )

    private val SUBTYPE_MAP = mapOf(
        "جاري" to "Checking",
        "توفير" to "Savings",
        "checking" to "Checking",
        "savings" to "Savings",
    )

    private val ACCOUNT_TYPE_MAP = mapOf(
        "cash" to "Cash",
        "bank" to "Bank Account",
        "digital" to "E-Wallet",
        "wallet" to "E-Wallet",
        "savings" to "Savings",
        "other" to "Other",
    )

    private val ACCOUNT_TYPE_AR_MAP = mapOf(
        "cash" to "نقدي",
        "bank" to "حساب بنكي",
        "digital" to "محفظة إلكترونية",
        "wallet" to "محفظة إلكترونية",
        "savings" to "توفير",
        "other" to "أخرى",
    )

    fun isEnglish(context: Context): Boolean {
        val lang = context.resources.configuration.locales.get(0)?.language
            ?: Locale.getDefault().language
        return lang.equals("en", ignoreCase = true)
    }

    fun localizedContext(context: Context, languageCode: String): Context {
        val lang = if (languageCode.equals("en", ignoreCase = true)) "en" else "ar"
        val locale = Locale(lang)
        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return context.createConfigurationContext(config)
    }

    fun categoryName(rawName: String, isEnglish: Boolean): String {
        if (!isEnglish) return rawName
        return CATEGORY_MAP[rawName.trim()] ?: rawName
    }

    fun categoryName(context: Context, rawName: String): String =
        categoryName(rawName, isEnglish(context))

    fun accountName(rawName: String, isEnglish: Boolean): String {
        if (!isEnglish) return rawName
        val trimmed = rawName.trim()
        ACCOUNT_NAME_MAP[trimmed]?.let { return it }
        // Handle composite names like "بنك فلسطين - جاري" or "البنك الإسلامي العربي - توفير"
        if (trimmed.contains(" - ")) {
            val parts = trimmed.split(" - ", limit = 2)
            val left = ACCOUNT_NAME_MAP[parts[0].trim()]
            val right = SUBTYPE_MAP[parts[1].trim()] ?: parts[1].trim()
            if (left != null) return "$left - $right"
        }
        return rawName
    }

    fun accountName(context: Context, rawName: String): String =
        accountName(rawName, isEnglish(context))

    fun subtypeLabel(rawSubtype: String, isEnglish: Boolean): String {
        val trimmed = rawSubtype.trim()
        if (trimmed.isEmpty()) return ""
        return if (isEnglish) {
            SUBTYPE_MAP[trimmed] ?: SUBTYPE_MAP[trimmed.lowercase(Locale.ROOT)] ?: trimmed
        } else {
            when {
                trimmed.contains("جاري") || trimmed.equals("checking", ignoreCase = true) -> "جاري"
                trimmed.contains("توفير") || trimmed.equals("savings", ignoreCase = true) -> "توفير"
                else -> trimmed
            }
        }
    }

    fun accountTypeLabel(rawType: String, isEnglish: Boolean): String {
        val key = rawType.trim().lowercase(Locale.ROOT)
        return if (isEnglish) {
            ACCOUNT_TYPE_MAP[key] ?: "Account"
        } else {
            ACCOUNT_TYPE_AR_MAP[key] ?: "حساب"
        }
    }

    fun transactionTypeLabel(rawType: String, isEnglish: Boolean): String = when (rawType.trim().lowercase(Locale.ROOT)) {
        "expense" -> if (isEnglish) "Expense" else "مصروف"
        "income" -> if (isEnglish) "Income" else "دخل"
        "transfer" -> if (isEnglish) "Transfer" else "تحويل"
        else -> rawType
    }

    fun transactionTypeLabel(context: Context, rawType: String): String =
        transactionTypeLabel(rawType, isEnglish(context))
}
