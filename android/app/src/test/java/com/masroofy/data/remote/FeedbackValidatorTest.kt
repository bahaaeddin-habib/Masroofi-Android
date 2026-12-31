package com.masroofy.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedbackValidatorTest {

    @Test
    fun `validate_acceptsValidFeedbackWithAllCategoriesAndRatings`() {
        for (cat in FeedbackValidator.VALID_CATEGORIES) {
            for (rating in 0..5) {
                val res = FeedbackValidator.validate(cat, "ملاحظة جيدة جداً حول التطبيق", rating)
                assertTrue("Expected valid for $cat / $rating", res is FeedbackValidator.ValidationResult.Valid)
            }
        }
    }

    @Test
    fun `validate_rejectsEmptyOrWhitespaceMessage`() {
        assertTrue(FeedbackValidator.validate("bug", "", 5) is FeedbackValidator.ValidationResult.Invalid)
        assertTrue(FeedbackValidator.validate("bug", "     ", 5) is FeedbackValidator.ValidationResult.Invalid)
    }

    @Test
    fun `validate_rejectsTooShortMessage`() {
        assertTrue(FeedbackValidator.validate("feature", "abcd", 0) is FeedbackValidator.ValidationResult.Invalid)
        assertTrue(FeedbackValidator.validate("feature", "  abc  ", 0) is FeedbackValidator.ValidationResult.Invalid)
    }

    @Test
    fun `validate_acceptsExactBoundaryLengths`() {
        val minMsg = "12345"
        val maxMsg = "a".repeat(FeedbackValidator.MAX_MESSAGE_LENGTH)
        assertTrue(FeedbackValidator.validate("ui", minMsg, 0) is FeedbackValidator.ValidationResult.Valid)
        assertTrue(FeedbackValidator.validate("other", maxMsg, 5) is FeedbackValidator.ValidationResult.Valid)
    }

    @Test
    fun `validate_rejectsTooLongMessage`() {
        val overMax = "a".repeat(FeedbackValidator.MAX_MESSAGE_LENGTH + 1)
        assertTrue(FeedbackValidator.validate("bug", overMax, 3) is FeedbackValidator.ValidationResult.Invalid)
    }

    @Test
    fun `validate_rejectsInvalidCategory`() {
        assertTrue(FeedbackValidator.validate("spam", "رسالة صحيحة تماماً", 4) is FeedbackValidator.ValidationResult.Invalid)
        assertTrue(FeedbackValidator.validate("", "رسالة صحيحة تماماً", 4) is FeedbackValidator.ValidationResult.Invalid)
    }

    @Test
    fun `validate_rejectsOutOfRangeRating`() {
        assertTrue(FeedbackValidator.validate("bug", "رسالة صحيحة تماماً", -1) is FeedbackValidator.ValidationResult.Invalid)
        assertTrue(FeedbackValidator.validate("bug", "رسالة صحيحة تماماً", 6) is FeedbackValidator.ValidationResult.Invalid)
    }

    @Test
    fun `remainingCooldownSeconds_computesAccurately`() {
        val now = 100_000L
        assertEquals(0, FeedbackValidator.remainingCooldownSeconds(0L, now))
        assertEquals(30, FeedbackValidator.remainingCooldownSeconds(now, now))
        assertEquals(15, FeedbackValidator.remainingCooldownSeconds(now - 15_000L, now))
        assertEquals(0, FeedbackValidator.remainingCooldownSeconds(now - 30_000L, now))
        assertEquals(0, FeedbackValidator.remainingCooldownSeconds(now - 60_000L, now))
    }
}
