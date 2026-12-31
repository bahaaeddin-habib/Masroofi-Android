package com.masroofy.data.preferences

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PinSecurityTest {

    @Test
    fun `hashPin_usesSaltedPbkdf2AndRandomSalts`() {
        val hash1 = PinSecurity.hashPin("1234")
        val hash2 = PinSecurity.hashPin("1234")

        assertTrue(hash1.startsWith("pbkdf2_v2:"))
        assertTrue(hash2.startsWith("pbkdf2_v2:"))
        assertNotEquals(hash1, hash2)
        assertFalse(PinSecurity.needsUpgrade(hash1))
    }

    @Test
    fun `verifyPin_acceptsCorrectPinAndRejectsWrongPin`() {
        val stored = PinSecurity.hashPin("2468")
        assertTrue(PinSecurity.verifyPin("2468", stored))
        assertTrue(PinSecurity.verifyPin(" 2468 ", stored))
        assertFalse(PinSecurity.verifyPin("1234", stored))
        assertFalse(PinSecurity.verifyPin("", stored))
        assertFalse(PinSecurity.verifyPin("2468", null))
        assertFalse(PinSecurity.verifyPin("2468", "corrupted:hash"))
    }

    @Test
    fun `verifyPin_supportsLegacySha256AndFlagsUpgrade`() {
        val legacy = PinSecurity.legacyHash("9876")
        assertTrue(PinSecurity.needsUpgrade(legacy))
        assertTrue(PinSecurity.verifyPin("9876", legacy))
        assertFalse(PinSecurity.verifyPin("0000", legacy))
    }
}
