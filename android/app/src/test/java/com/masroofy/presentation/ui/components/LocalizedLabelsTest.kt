package com.masroofy.presentation.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalizedLabelsTest {

    @Test
    fun `categoryName_translatesBuiltInsInEnglishAndPreservesCustomNames`() {
        assertEquals("Food", LocalizedLabels.categoryName("طعام", isEnglish = true))
        assertEquals("Food", LocalizedLabels.categoryName("غذاء", isEnglish = true))
        assertEquals("Transport", LocalizedLabels.categoryName("مواصلات", isEnglish = true))
        assertEquals("Bills", LocalizedLabels.categoryName("فواتير", isEnglish = true))
        assertEquals("Shopping", LocalizedLabels.categoryName("تسوق", isEnglish = true))
        assertEquals("Health", LocalizedLabels.categoryName("صحة", isEnglish = true))
        assertEquals("Entertainment", LocalizedLabels.categoryName("ترفيه", isEnglish = true))
        assertEquals("Salary", LocalizedLabels.categoryName("راتب", isEnglish = true))
        assertEquals("Freelance", LocalizedLabels.categoryName("عمل حر", isEnglish = true))
        assertEquals("Other", LocalizedLabels.categoryName("أخرى", isEnglish = true))

        // Preserves custom names and keeps Arabic untouched in Arabic mode
        assertEquals("قهوة صباحية", LocalizedLabels.categoryName("قهوة صباحية", isEnglish = true))
        assertEquals("طعام", LocalizedLabels.categoryName("طعام", isEnglish = false))
    }

    @Test
    fun `accountName_translatesBuiltInsAndCompositeBankSubtypes`() {
        assertEquals("Cash", LocalizedLabels.accountName("كاش", isEnglish = true))
        assertEquals("Bank", LocalizedLabels.accountName("بنكي", isEnglish = true))
        assertEquals("Wallet", LocalizedLabels.accountName("محفظة", isEnglish = true))
        assertEquals("Bank of Palestine", LocalizedLabels.accountName("بنك فلسطين", isEnglish = true))
        assertEquals("Arab Islamic Bank", LocalizedLabels.accountName("البنك الإسلامي العربي", isEnglish = true))
        assertEquals("Palestine Islamic Bank", LocalizedLabels.accountName("البنك الإسلامي الفلسطيني", isEnglish = true))
        assertEquals("PalPay - Mahfazati", LocalizedLabels.accountName("بال باي - محفظتي", isEnglish = true))
        assertEquals("Jawwal Pay+", LocalizedLabels.accountName("جوال باي بلس", isEnglish = true))

        // Composite bank + subtype names
        assertEquals(
            "Bank of Palestine - Checking",
            LocalizedLabels.accountName("بنك فلسطين - جاري", isEnglish = true)
        )
        assertEquals(
            "Arab Islamic Bank - Savings",
            LocalizedLabels.accountName("البنك الإسلامي العربي - توفير", isEnglish = true)
        )

        // Custom user account stays untouched
        assertEquals("حساب السفر الخاص", LocalizedLabels.accountName("حساب السفر الخاص", isEnglish = true))
    }

    @Test
    fun `subtypeAndTransactionType_translateCleanly`() {
        assertEquals("Checking", LocalizedLabels.subtypeLabel("جاري", isEnglish = true))
        assertEquals("Savings", LocalizedLabels.subtypeLabel("توفير", isEnglish = true))
        assertEquals("Expense", LocalizedLabels.transactionTypeLabel("expense", isEnglish = true))
        assertEquals("Income", LocalizedLabels.transactionTypeLabel("income", isEnglish = true))
        assertEquals("Transfer", LocalizedLabels.transactionTypeLabel("transfer", isEnglish = true))
        assertEquals("مصروف", LocalizedLabels.transactionTypeLabel("expense", isEnglish = false))
    }
}
