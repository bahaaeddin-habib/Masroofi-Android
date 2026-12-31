package com.masroofy.data.preferences

object PinLockoutPolicy {
    /** Maximum consecutive failed PIN attempts before lockout is triggered. */
    const val MAX_PIN_ATTEMPTS = 5

    /** Base lockout duration in milliseconds after exactly MAX_PIN_ATTEMPTS failures. */
    const val LOCKOUT_DURATION_BASE_MS = 30000L
    /** Step increment in milliseconds for each additional group of MAX_PIN_ATTEMPTS failures. */
    const val LOCKOUT_STEP_MS = 30000L

    /**
     * Returns the lockout duration in milliseconds for the given total failure count.
     * - Failures 1–4: no lockout (0 ms)
     * - Failure 5: 30 seconds
     * - Failures 6–9: no new lockout (0 ms)
     * - Failure 10: 2 minutes (120 seconds)
     * - Failures 11–14: no new lockout (0 ms)
     * - Failure 15+: 5 minutes (300 seconds)
     * Every 5th failure starting at 5 triggers a lockout.
     */
    fun lockoutDurationMsForFailure(failureCount: Int): Long {
        if (failureCount <= 0) return 0L
        if (failureCount % MAX_PIN_ATTEMPTS != 0) return 0L
        val unit = LOCKOUT_DURATION_BASE_MS + LOCKOUT_STEP_MS
        return when (failureCount / MAX_PIN_ATTEMPTS) {
            1 -> LOCKOUT_DURATION_BASE_MS   // 5 failures  → 30 s
            2 -> 2 * unit                    // 10 failures → 2 min
            else -> 5 * unit                  // 15, 20, …  → 5 min
        }
    }

    /**
     * Returns the remaining lockout seconds given the lockoutUntilMs and current time.
     * Returns 0 if not locked out or lockout has expired.
     */
    fun remainingLockoutSeconds(lockoutUntilMs: Long, nowMs: Long): Long {
        if (!isLockedOut(lockoutUntilMs, nowMs)) return 0L
        return maxOf(0L, (lockoutUntilMs - nowMs) / 1000)
    }

    /**
     * Returns true if currently locked out (nowMs < lockoutUntilMs).
     * Returns false if lockout has expired or never been set.
     */
    fun isLockedOut(lockoutUntilMs: Long, nowMs: Long): Boolean {
        return nowMs < lockoutUntilMs
    }
}