package com.masroofy.data.preferences

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Pure-Kotlin PIN hashing & constant-time verification helper.
 *
 * Uses per-PIN 16-byte random salt + PBKDF2WithHmacSHA256 (120,000 iterations),
 * while supporting backward-compatible verification of legacy static-salt SHA-256
 * hashes so existing users can seamlessly upgrade on next unlock.
 */
object PinSecurity {
    private const val PBKDF2_PREFIX = "pbkdf2_v2"
    private const val PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val DEFAULT_ITERATIONS = 120_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16
    private const val LEGACY_SALT_PREFIX = "masroofy_v1:"

    private val secureRandom = SecureRandom()

    /** Generates a salted PBKDF2-HMAC-SHA256 encoded hash string. */
    fun hashPin(pin: String): String {
        val clean = pin.trim()
        val salt = ByteArray(SALT_BYTES)
        secureRandom.nextBytes(salt)
        val derived = pbkdf2(clean.toCharArray(), salt, DEFAULT_ITERATIONS, KEY_LENGTH_BITS)
        val b64 = Base64.getEncoder()
        return "$PBKDF2_PREFIX:$DEFAULT_ITERATIONS:${b64.encodeToString(salt)}:${b64.encodeToString(derived)}"
    }

    /**
     * Verifies [pin] against [storedHash] using constant-time comparison.
     * Supports both `pbkdf2_v2:...` and legacy `SHA-256` hex hashes.
     */
    fun verifyPin(pin: String, storedHash: String?): Boolean {
        if (storedHash.isNullOrBlank()) return false
        val clean = pin.trim()
        if (clean.isEmpty()) return false

        if (storedHash.startsWith("$PBKDF2_PREFIX:")) {
            val parts = storedHash.split(":")
            if (parts.size != 4) return false
            val iterations = parts[1].toIntOrNull()?.takeIf { it > 0 } ?: return false
            val salt = runCatching { Base64.getDecoder().decode(parts[2]) }.getOrNull() ?: return false
            val expected = runCatching { Base64.getDecoder().decode(parts[3]) }.getOrNull() ?: return false
            if (salt.isEmpty() || expected.isEmpty()) return false

            val actual = pbkdf2(clean.toCharArray(), salt, iterations, expected.size * 8)
            return MessageDigest.isEqual(actual, expected)
        }

        // Legacy static-salt SHA-256 compatibility check
        val legacyExpected = legacyHash(clean).toByteArray(Charsets.UTF_8)
        val storedBytes = storedHash.toByteArray(Charsets.UTF_8)
        return MessageDigest.isEqual(legacyExpected, storedBytes)
    }

    /** True when [storedHash] uses the legacy format and should be upgraded to PBKDF2 on unlock. */
    fun needsUpgrade(storedHash: String?): Boolean =
        !storedHash.isNullOrBlank() && !storedHash.startsWith("$PBKDF2_PREFIX:")

    internal fun legacyHash(pin: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(("$LEGACY_SALT_PREFIX${pin.trim()}").toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun pbkdf2(chars: CharArray, salt: ByteArray, iterations: Int, keyLengthBits: Int): ByteArray {
        val spec = PBEKeySpec(chars, salt, iterations, keyLengthBits)
        return try {
            SecretKeyFactory.getInstance(PBKDF2_ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}
