package com.masroofy.data.preferences

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PinLockoutPolicyTest {

    @Test
    fun `failures one to four do not trigger lockout`() {
        for (n in 1..4) {
            assertEquals(0L, PinLockoutPolicy.lockoutDurationMsForFailure(n))
        }
    }

    @Test
    fun `failure five triggers 30 second lockout`() {
        assertEquals(30_000L, PinLockoutPolicy.lockoutDurationMsForFailure(5))
    }

    @Test
    fun `failures six to nine do not trigger new lockout`() {
        for (n in 6..9) {
            assertEquals(0L, PinLockoutPolicy.lockoutDurationMsForFailure(n))
        }
    }

    @Test
    fun `failure ten triggers 2 minute lockout`() {
        assertEquals(120_000L, PinLockoutPolicy.lockoutDurationMsForFailure(10))
    }

    @Test
    fun `failures fifteen and twenty trigger 5 minute lockout`() {
        assertEquals(300_000L, PinLockoutPolicy.lockoutDurationMsForFailure(15))
        assertEquals(300_000L, PinLockoutPolicy.lockoutDurationMsForFailure(20))
    }

    @Test
    fun `failure zero or negative returns no lockout`() {
        assertEquals(0L, PinLockoutPolicy.lockoutDurationMsForFailure(0))
        assertEquals(0L, PinLockoutPolicy.lockoutDurationMsForFailure(-1))
    }

    @Test
    fun `isLockedOut before expiry`() {
        assertTrue(PinLockoutPolicy.isLockedOut(lockoutUntilMs = 1000L, nowMs = 500L))
    }

    @Test
    fun `isLockedOut at exact expiry returns false`() {
        assertFalse(PinLockoutPolicy.isLockedOut(lockoutUntilMs = 1000L, nowMs = 1000L))
    }

    @Test
    fun `isLockedOut after expiry returns false`() {
        assertFalse(PinLockoutPolicy.isLockedOut(lockoutUntilMs = 1000L, nowMs = 2000L))
    }

    @Test
    fun `isLockedOut when never set returns false`() {
        assertFalse(PinLockoutPolicy.isLockedOut(lockoutUntilMs = 0L, nowMs = 1000L))
    }

    @Test
    fun `remainingLockoutSeconds before expiry`() {
        assertEquals(30L, PinLockoutPolicy.remainingLockoutSeconds(
            lockoutUntilMs = 40_000L, nowMs = 10_000L
        ))
    }

    @Test
    fun `remainingLockoutSeconds at or past expiry is zero`() {
        assertEquals(0L, PinLockoutPolicy.remainingLockoutSeconds(
            lockoutUntilMs = 10_000L, nowMs = 10_000L
        ))
        assertEquals(0L, PinLockoutPolicy.remainingLockoutSeconds(
            lockoutUntilMs = 10_000L, nowMs = 11_000L
        ))
    }
}
