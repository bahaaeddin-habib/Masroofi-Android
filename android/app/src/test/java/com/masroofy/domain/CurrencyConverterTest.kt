package com.masroofy.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CurrencyConverterTest {

    @Test
    fun convert_identity_when_same_currency() {
        val c = CurrencyConverter()
        assertEquals(100.0, c.convert(100.0, "USD", "USD"), 1e-9)
    }

    @Test
    fun convert_uses_seeded_rate_directly() {
        val c = CurrencyConverter()
        c.setRate("USD", "ILS", 3.6)
        assertEquals(36.0, c.convert(10.0, "USD", "ILS"), 1e-9)
    }

    @Test
    fun convert_uses_reciprocal_when_reverse_direction() {
        val c = CurrencyConverter()
        c.setRate("USD", "ILS", 3.6)
        // Only USD->ILS was seeded; ILS->USD must come from the reciprocal 1/3.6.
        assertEquals(10.0, c.convert(36.0, "ILS", "USD"), 1e-9)
    }

    @Test
    fun currency_codes_are_case_insensitive() {
        val c = CurrencyConverter()
        c.setRate("usd", "ils", 3.6)
        assertEquals(36.0, c.convert(10.0, "USD", "ILS"), 1e-9)
    }

    @Test
    fun convert_throws_when_no_rate_available() {
        val c = CurrencyConverter()
        val thrown = runCatching { c.convert(5.0, "AED", "GBP") }.exceptionOrNull()
        assertTrue(thrown is IllegalArgumentException)
    }

    @Test
    fun convert_or_null_returns_null_when_no_rate() {
        val c = CurrencyConverter()
        assertNull(c.convertOrNull(5.0, "AED", "GBP"))
    }

    @Test
    fun to_home_base_falls_back_to_original_when_unknown() {
        val c = CurrencyConverter()
        assertEquals(7.0, c.toHomeBase(7.0, "XOF", "ILS"), 1e-9)
    }

    @Test
    fun to_home_base_converts_when_rate_known() {
        val c = CurrencyConverter()
        c.setRate("USD", "ILS", 3.6)
        assertEquals(3.6, c.toHomeBase(1.0, "USD", "ILS"), 1e-9)
    }

    @Test
    fun set_rate_rejects_non_positive_rate() {
        val c = CurrencyConverter()
        val thrown = runCatching { c.setRate("USD", "ILS", 0.0) }.exceptionOrNull()
        assertTrue(thrown is IllegalArgumentException)
    }

    @Test
    fun convert_supports_transitive_two_hop_path() {
        val c = CurrencyConverter()
        c.setRate("USD", "ILS", 3.6)
        c.setRate("JOD", "ILS", 5.04)
        // 10 JOD = 50.4 ILS = 14 USD
        assertEquals(14.0, c.convert(10.0, "JOD", "USD"), 1e-6)
        // Reverse direction works as well: 14 USD = 10 JOD
        assertEquals(10.0, c.convert(14.0, "USD", "JOD"), 1e-6)
    }

    @Test
    fun convert_supports_transitive_three_hop_path() {
        val c = CurrencyConverter()
        c.setRate("EUR", "USD", 1.1)
        c.setRate("USD", "ILS", 3.5)
        c.setRate("JOD", "ILS", 5.0)
        // 10 EUR -> 11 USD -> 38.5 ILS -> 7.7 JOD
        assertEquals(7.7, c.convert(10.0, "EUR", "JOD"), 1e-6)
    }

    @Test
    fun convert_throws_for_disconnected_currencies() {
        val c = CurrencyConverter()
        c.setRate("USD", "ILS", 3.6)
        c.setRate("JPY", "KRW", 9.0)
        val thrown = runCatching { c.convert(10.0, "USD", "JPY") }.exceptionOrNull()
        assertTrue(thrown is IllegalArgumentException)
    }

    @Test
    fun set_rate_updates_existing_pair_cleanly() {
        val c = CurrencyConverter()
        c.setRate("USD", "ILS", 3.5)
        c.setRate("USD", "ILS", 3.8)
        assertEquals(38.0, c.convert(10.0, "USD", "ILS"), 1e-9)
        assertEquals(10.0, c.convert(38.0, "ILS", "USD"), 1e-9)
    }
}
