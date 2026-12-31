package com.masroofy.presentation.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CurrencyUtilsTest {

    @Test
    fun currency_symbols_match_expected_codes() {
        assertEquals("₪", currencySymbol("ILS"))
        assertEquals("$", currencySymbol("usd"))
        assertEquals("د.أ", currencySymbol("JOD"))
        assertEquals("€", currencySymbol("EUR"))
        assertEquals("GBP", currencySymbol("gbp"))
    }

    @Test
    fun parse_positive_amount_accepts_valid_decimals_and_comma() {
        assertEquals(12.5, parsePositiveAmount("12.5")!!, 1e-9)
        assertEquals(12.5, parsePositiveAmount(" 12,50 ")!!, 1e-9)
        assertNull(parsePositiveAmount("0"))
        assertNull(parsePositiveAmount("-5"))
        assertNull(parsePositiveAmount("abc"))
        assertNull(parsePositiveAmount("NaN"))
        assertNull(parsePositiveAmount("Infinity"))
    }

    @Test
    fun parse_non_negative_amount_allows_blank_and_zero() {
        assertEquals(0.0, parseNonNegativeAmount("")!!, 1e-9)
        assertEquals(0.0, parseNonNegativeAmount("0")!!, 1e-9)
        assertEquals(250.75, parseNonNegativeAmount("250.75")!!, 1e-9)
        assertNull(parseNonNegativeAmount("-0.01"))
        assertNull(parseNonNegativeAmount("xyz"))
    }

    @Test
    fun iso_date_validation_accepts_only_valid_dates() {
        assertTrue(isValidIsoDate("2026-12-28"))
        assertTrue(isValidIsoDate(" 2024-02-29 "))
        assertFalse(isValidIsoDate("2026/12/28"))
        assertFalse(isValidIsoDate("2026-02-30"))
        assertFalse(isValidIsoDate("not-a-date"))
    }
}
