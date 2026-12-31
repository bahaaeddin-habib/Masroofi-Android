package com.masroofy.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DigitNormalizerTest {

    @Test
    fun `normalizeDigits_convertsArabicIndicAndPersianDigits`() {
        assertEquals("0123456789", DigitNormalizer.normalizeDigits("٠١٢٣٤٥٦٧٨٩"))
        assertEquals("0123456789", DigitNormalizer.normalizeDigits("۰۱۲۳۴۵۶۷۸۹"))
        assertEquals("1,250.50", DigitNormalizer.normalizeDigits("١٬٢٥٠٫٥٠"))
        assertEquals("price 50", DigitNormalizer.normalizeDigits("price ٥٠"))
    }

    @Test
    fun `normalizeText_stripsBidiMarksAndCollapsesWhitespace`() {
        val raw = "\u200Fبمبلغ\n\u200EILS ٥٫٠٠\u202C"
        assertEquals("بمبلغ ILS 5.00", DigitNormalizer.normalizeText(raw))
    }

    @Test
    fun `parseDecimal_handlesStandardArabicPersianAndMixedFormats`() {
        assertEquals(1250.5, DigitNormalizer.parseDecimal("1,250.50")!!, 0.001)
        assertEquals(1250.5, DigitNormalizer.parseDecimal("١٬٢٥٠٫٥٠")!!, 0.001)
        assertEquals(25.5, DigitNormalizer.parseDecimal("25,5")!!, 0.001)
        assertEquals(25.5, DigitNormalizer.parseDecimal("٢٥,٥٠")!!, 0.001)
        assertEquals(99.95, DigitNormalizer.parseDecimal("۹۹٫۹۵")!!, 0.001)
        assertEquals(-5.0, DigitNormalizer.parseDecimal("-5.00")!!, 0.001)
    }

    @Test
    fun `parseDecimal_returnsNullForInvalidInputs`() {
        assertNull(DigitNormalizer.parseDecimal(null))
        assertNull(DigitNormalizer.parseDecimal(""))
        assertNull(DigitNormalizer.parseDecimal("   "))
        assertNull(DigitNormalizer.parseDecimal("abc"))
        assertNull(DigitNormalizer.parseDecimal("NaN"))
        assertNull(DigitNormalizer.parseDecimal("Infinity"))
    }
}
