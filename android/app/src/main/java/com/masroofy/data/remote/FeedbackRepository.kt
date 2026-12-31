package com.masroofy.data.remote

import android.content.Context
import android.os.Build
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.masroofy.data.preferences.UserPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * Pure, Android-free validation logic for the In-App Feedback & Suggestions Portal.
 */
object FeedbackValidator {
    val VALID_CATEGORIES = setOf("bug", "feature", "ui", "other")
    const val MIN_MESSAGE_LENGTH = 5
    const val MAX_MESSAGE_LENGTH = 1000
    const val MAX_EMAIL_LENGTH = 120
    const val COOLDOWN_MS = 30_000L

    sealed interface ValidationResult {
        data object Valid : ValidationResult
        data class Invalid(val errorArabic: String) : ValidationResult
    }

    fun validate(category: String, rawMessage: String, rating: Int): ValidationResult {
        if (category !in VALID_CATEGORIES) {
            return ValidationResult.Invalid("يرجى اختيار نوع الملاحظة.")
        }
        val trimmed = rawMessage.trim()
        if (trimmed.isEmpty()) {
            return ValidationResult.Invalid("يرجى كتابة ملاحظتك أو اقتراحك.")
        }
        if (trimmed.length < MIN_MESSAGE_LENGTH) {
            return ValidationResult.Invalid("يجب أن تحتوي الملاحظة على $MIN_MESSAGE_LENGTH أحرف على الأقل.")
        }
        if (trimmed.length > MAX_MESSAGE_LENGTH) {
            return ValidationResult.Invalid("يجب ألا تتجاوز الملاحظة $MAX_MESSAGE_LENGTH حرف.")
        }
        if (rating !in 0..5) {
            return ValidationResult.Invalid("التقييم يجب أن يكون بين 1 و 5.")
        }
        return ValidationResult.Valid
    }

    fun remainingCooldownSeconds(lastSentMs: Long, nowMs: Long = System.currentTimeMillis()): Int {
        if (lastSentMs <= 0L) return 0
        val elapsed = nowMs - lastSentMs
        if (elapsed >= COOLDOWN_MS || elapsed < 0L) return 0
        return ((COOLDOWN_MS - elapsed + 999L) / 1000L).toInt()
    }
}

/**
 * Handles privacy-preserving submission of user feedback and suggestions to
 * Cloud Firestore (`feedback/{autoId}`).
 *
 * NEVER includes balances, transactions, account names, or raw bank notifications.
 * Email is included ONLY when the user explicitly opts in via [includeEmail].
 */
@Singleton
class FeedbackRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val userPreferences: UserPreferences,
) {
    private val firestore: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }
    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }

    val isSignedIn: Boolean
        get() = auth.currentUser != null

    val currentUserEmail: String?
        get() = auth.currentUser?.email?.takeIf { it.isNotBlank() }

    fun remainingCooldownSeconds(): Int =
        FeedbackValidator.remainingCooldownSeconds(userPreferences.getLastFeedbackTimestamp())

    suspend fun submitFeedback(
        category: String,
        message: String,
        rating: Int,
        includeEmail: Boolean,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val user = auth.currentUser
            ?: return@withContext Result.failure(
                IllegalStateException("يرجى تسجيل الدخول بحساب Google أولاً لإرسال الملاحظة.")
            )

        val cooldown = remainingCooldownSeconds()
        if (cooldown > 0) {
            return@withContext Result.failure(
                IllegalStateException("يرجى الانتظار $cooldown ثانية قبل إرسال ملاحظة جديدة.")
            )
        }

        when (val check = FeedbackValidator.validate(category, message, rating)) {
            is FeedbackValidator.ValidationResult.Invalid -> {
                return@withContext Result.failure(IllegalArgumentException(check.errorArabic))
            }
            FeedbackValidator.ValidationResult.Valid -> Unit
        }

        val safeEmail = if (includeEmail) {
            user.email.orEmpty().trim().take(FeedbackValidator.MAX_EMAIL_LENGTH)
        } else {
            ""
        }

        val appVersion = runCatching {
            val pInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            pInfo.versionName ?: "1.0"
        }.getOrDefault("1.0")

        val payload = hashMapOf<String, Any>(
            "uid" to user.uid,
            "category" to category,
            "message" to message.trim(),
            "rating" to rating,
            "appVersion" to appVersion,
            "androidVersion" to "API ${Build.VERSION.SDK_INT}",
            "deviceModel" to "${Build.MANUFACTURER} ${Build.MODEL}".trim(),
            "contactEmail" to safeEmail,
            "status" to "new",
            "createdAt" to FieldValue.serverTimestamp(),
        )

        try {
            firestore.collection("feedback").add(payload).await()
            userPreferences.setLastFeedbackTimestamp(System.currentTimeMillis())
            Result.success(Unit)
        } catch (_: Exception) {
            Result.failure(
                Exception("تعذر إرسال الملاحظة حالياً. تحقق من اتصال الإنترنت وحاول مرة أخرى.")
            )
        }
    }
}
