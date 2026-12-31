package com.masroofy.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ArabicExpenseVoiceParserTest {

    private val parser = ArabicExpenseVoiceParser()

    @Test
    fun `convertArabicIndicDigits_arabicIndicToAscii`() {
        assertEquals("0", parser.convertArabicIndicDigits("٠"))
        assertEquals("1", parser.convertArabicIndicDigits("١"))
        assertEquals("2", parser.convertArabicIndicDigits("٢"))
        assertEquals("3", parser.convertArabicIndicDigits("٣"))
        assertEquals("4", parser.convertArabicIndicDigits("٤"))
        assertEquals("5", parser.convertArabicIndicDigits("٥"))
        assertEquals("6", parser.convertArabicIndicDigits("٦"))
        assertEquals("7", parser.convertArabicIndicDigits("٧"))
        assertEquals("8", parser.convertArabicIndicDigits("٨"))
        assertEquals("9", parser.convertArabicIndicDigits("٩"))

        assertEquals("123", parser.convertArabicIndicDigits("١٢٣"))
        assertEquals("price 50", parser.convertArabicIndicDigits("price ٥٠"))
        assertNull(parser.convertArabicIndicDigits(null))
        assertNull(parser.convertArabicIndicDigits(""))
    }

    @Test
    fun `convertArabicIndicDigits_preservesNonDigits`() {
        assertEquals("hello world", parser.convertArabicIndicDigits("hello world"))
        assertEquals("test-123", parser.convertArabicIndicDigits("test-123"))
    }

    @Test
    fun `parse_expenseWithCurrencyAndCategoryHint`() {
        val result = parser.parse("صرفت 35 شيكل غداء مطعم")
        assertNotNull(result)
        assertEquals("expense", result?.type)
        assertEquals(35.0, result!!.amount, 0.001)
        assertEquals("ILS", result.currency)
        assertEquals("طعام", result.categoryHint)
    }

    @Test
    fun `parse_incomeSalaryWithUsd`() {
        val result = parser.parse("قبضت راتب 1500 دولار بنك فلسطين")
        assertNotNull(result)
        assertEquals("income", result?.type)
        assertEquals(1500.0, result!!.amount, 0.001)
        assertEquals("USD", result.currency)
        assertEquals("bop", result.accountHint)
        assertEquals("راتب", result.categoryHint)
    }

    @Test
    fun `parse_arabicIndicDigitsAndDecimalComma`() {
        val result = parser.parse("دفعت ٢٥,٥٠ شيكل قهوة كاش")
        assertNotNull(result)
        assertEquals("expense", result?.type)
        assertEquals(25.5, result!!.amount, 0.001)
        assertEquals("ILS", result.currency)
        assertEquals("cash", result.accountHint)
        assertEquals("طعام", result.categoryHint)
    }

    @Test
    fun `parse_arabicDecimalSeparator`() {
        val result = parser.parse("اشتريت بنزين ١٢٫٧٥ دينار")
        assertNotNull(result)
        assertEquals("expense", result?.type)
        assertEquals(12.75, result!!.amount, 0.001)
        assertEquals("JOD", result.currency)
        assertEquals("مواصلات", result.categoryHint)
    }

    @Test
    fun `parse_palPayAccountHint`() {
        val result = parser.parse("دفعت فاتورة إنترنت 120 شيكل بال باي")
        assertNotNull(result)
        assertEquals("expense", result?.type)
        assertEquals(120.0, result!!.amount, 0.001)
        assertEquals("ILS", result.currency)
        assertEquals("palpay", result.accountHint)
        assertEquals("فواتير", result.categoryHint)
    }

    @Test
    fun `parse_thousandsCommaAndDecimalDot`() {
        val result = parser.parse("استلمت عمل حر 1,250.50 دولار")
        assertNotNull(result)
        assertEquals("income", result?.type)
        assertEquals(1250.5, result!!.amount, 0.001)
        assertEquals("USD", result.currency)
        assertEquals("عمل حر", result.categoryHint)
    }

    @Test
    fun `parse_emptyAndBlankReturnNull`() {
        assertNull(parser.parse(null))
        assertNull(parser.parse(""))
        assertNull(parser.parse("   "))
    }

    @Test
    fun `parse_unparseableTextWithoutNumberReturnsNull`() {
        assertNull(parser.parse("مرحبا كيف حالك اليوم"))
        assertNull(parser.parse("صرفت شيكل غداء"))
    }

    @Test
    fun `parse_zeroAmountReturnsNull`() {
        assertNull(parser.parse("صرفت 0 شيكل"))
        assertNull(parser.parse("دفعت ٠ دولار"))
    }

    @Test
    fun `parse_englishExpenseAndIncomePhrases`() {
        val lunch = parser.parse("spent 25 shekels lunch cash")
        assertNotNull(lunch)
        assertEquals("expense", lunch?.type)
        assertEquals(25.0, lunch!!.amount, 0.001)
        assertEquals("ILS", lunch.currency)
        assertEquals("cash", lunch.accountHint)
        assertEquals("طعام", lunch.categoryHint)

        val palpay = parser.parse("paid 15 USD PalPay")
        assertNotNull(palpay)
        assertEquals("expense", palpay?.type)
        assertEquals(15.0, palpay!!.amount, 0.001)
        assertEquals("USD", palpay.currency)
        assertEquals("palpay", palpay.accountHint)

        val salary = parser.parse("received 1000 dollars salary BoP")
        assertNotNull(salary)
        assertEquals("income", salary?.type)
        assertEquals(1000.0, salary!!.amount, 0.001)
        assertEquals("USD", salary.currency)
        assertEquals("bop", salary.accountHint)
        assertEquals("راتب", salary.categoryHint)
    }

    @Test
    fun `parse_mixedArabicAndEnglishVoicePhrase`() {
        val mixed = parser.parse("paid ٥٠٫٥٠ شيكل coffee كاش")
        assertNotNull(mixed)
        assertEquals("expense", mixed?.type)
        assertEquals(50.5, mixed!!.amount, 0.001)
        assertEquals("ILS", mixed.currency)
        assertEquals("cash", mixed.accountHint)
        assertEquals("طعام", mixed.categoryHint)
    }

    @Test
    fun `parse_bopAndCashHintsDistinct`() {
        val bop = parser.parse("دفعت 80 شيكل بنك فلسطين")
        val cash = parser.parse("دفعت 20 شيكل كاش")
        assertEquals("bop", bop?.accountHint)
        assertEquals("cash", cash?.accountHint)
    }
}
