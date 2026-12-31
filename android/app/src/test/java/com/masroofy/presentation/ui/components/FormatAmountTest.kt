package com.masroofy.presentation.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class FormatAmountTest {

    @Test
    fun small_amount_gets_two_decimals() {
        assertEquals("9.50", formatAmount(9.5))
        assertEquals("12.34", formatAmount(12.34))
    }

    @Test
    fun large_amount_gets_no_decimals() {
        assertEquals("1000", formatAmount(1000.0))
        assertEquals("12346", formatAmount(12345.67))
    }

    @Test
    fun boundary_uses_no_decimals_at_1000() {
        assertEquals("999.99", formatAmount(999.99))
        assertEquals("1000", formatAmount(1000.0))
    }

    @Test
    fun negative_amounts_preserved() {
        assertEquals("-15.00", formatAmount(-15.0))
        assertEquals("-1500", formatAmount(-1500.0))
    }
}
