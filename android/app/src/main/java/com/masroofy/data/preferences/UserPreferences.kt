package com.masroofy.data.preferences

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Singleton
class UserPreferences @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _homeCurrency = MutableStateFlow(
        prefs.getString(KEY_DEFAULT_CURRENCY, null)
            ?: prefs.getString(KEY_LEGACY_HOME_CURRENCY, "ILS")
            ?: "ILS"
    )
    val homeCurrency: StateFlow<String> = _homeCurrency.asStateFlow()

    private val _profileName = MutableStateFlow(
        prefs.getString(KEY_USER_NAME, null)
            ?: prefs.getString(KEY_LEGACY_PROFILE_NAME, "")
            ?: ""
    )
    val profileName: StateFlow<String> = _profileName.asStateFlow()

    private val _biometricEnabled = MutableStateFlow(prefs.getBoolean(KEY_BIOMETRIC_ENABLED, false))
    val biometricEnabled: StateFlow<Boolean> = _biometricEnabled.asStateFlow()

    private val _hasPin = MutableStateFlow(!prefs.getString(KEY_PIN_HASH, null).isNullOrEmpty())
    val hasPin: StateFlow<Boolean> = _hasPin.asStateFlow()

    private val _lastSyncTimestamp = MutableStateFlow(prefs.getLong(KEY_LAST_SYNC_TIMESTAMP, 0L))
    val lastSyncTimestamp: StateFlow<Long> = _lastSyncTimestamp.asStateFlow()

    private val _appLanguage = MutableStateFlow(
        prefs.getString(KEY_APP_LANGUAGE, "ar")?.takeIf { it == "ar" || it == "en" } ?: "ar"
    )
    val appLanguage: StateFlow<String> = _appLanguage.asStateFlow()

    fun setAppLanguage(language: String) {
        val normalized = if (language.equals("en", ignoreCase = true)) "en" else "ar"
        prefs.edit().putString(KEY_APP_LANGUAGE, normalized).apply()
        _appLanguage.value = normalized
    }

    private val _hideBalances = MutableStateFlow(prefs.getBoolean(KEY_HIDE_BALANCES, false))
    val hideBalances: StateFlow<Boolean> = _hideBalances.asStateFlow()

    fun setHideBalances(hide: Boolean) {
        prefs.edit().putBoolean(KEY_HIDE_BALANCES, hide).apply()
        _hideBalances.value = hide
    }

    private val _bankAutoDetectEnabled = MutableStateFlow(prefs.getBoolean(KEY_BANK_AUTO_DETECT_ENABLED, false))
    val bankAutoDetectEnabled: StateFlow<Boolean> = _bankAutoDetectEnabled.asStateFlow()

    fun setBankAutoDetectEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BANK_AUTO_DETECT_ENABLED, enabled).apply()
        _bankAutoDetectEnabled.value = enabled
    }

    private val _notificationListenerEnabled = MutableStateFlow(prefs.getBoolean(KEY_NOTIFICATION_LISTENER_ENABLED, false))
    val notificationListenerEnabled: StateFlow<Boolean> = _notificationListenerEnabled.asStateFlow()

    fun setNotificationListenerEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_NOTIFICATION_LISTENER_ENABLED, enabled).apply()
        _notificationListenerEnabled.value = enabled
    }

    fun saveWidgetSnapshot(totalLine: String, lastTxLine: String) {
        prefs.edit()
            .putString(KEY_WIDGET_SNAPSHOT_TOTAL, totalLine)
            .putString(KEY_WIDGET_SNAPSHOT_LAST_TX, lastTxLine)
            .apply()
    }

    fun getWidgetSnapshot(): Pair<String, String>? {
        val total = prefs.getString(KEY_WIDGET_SNAPSHOT_TOTAL, "").takeIf { !it.isNullOrEmpty() }
        val lastTx = prefs.getString(KEY_WIDGET_SNAPSHOT_LAST_TX, "").takeIf { !it.isNullOrEmpty() }
        return if (total != null && lastTx != null) total to lastTx else null
    }

    fun getLastFeedbackTimestamp(): Long = prefs.getLong(KEY_LAST_FEEDBACK_TIMESTAMP, 0L)

    fun setLastFeedbackTimestamp(timestamp: Long) {
        prefs.edit().putLong(KEY_LAST_FEEDBACK_TIMESTAMP, timestamp).apply()
    }

    fun getLastSyncedUid(): String? = prefs.getString(KEY_LAST_SYNCED_UID, null)

    fun setLastSyncedUid(uid: String) {
        prefs.edit().putString(KEY_LAST_SYNCED_UID, uid).apply()
    }

    fun isAccountPickerDoneFor(uid: String): Boolean {
        if (uid.isBlank()) return true
        return prefs.getBoolean("$KEY_ACCOUNT_PICKER_DONE_PREFIX$uid", false)
    }

    fun markAccountPickerDoneFor(uid: String) {
        if (uid.isBlank()) return
        prefs.edit().putBoolean("$KEY_ACCOUNT_PICKER_DONE_PREFIX$uid", true).apply()
    }

    fun setLastSyncTimestamp(timestamp: Long) {
        prefs.edit().putLong(KEY_LAST_SYNC_TIMESTAMP, timestamp).apply()
        _lastSyncTimestamp.value = timestamp
    }

    fun isOnboardingCompleted(): Boolean =
        prefs.getBoolean(KEY_ONBOARDING_COMPLETED, prefs.getBoolean(KEY_LEGACY_SETUP_COMPLETED, false))

    fun setOnboardingCompleted(completed: Boolean = true) {
        prefs.edit().putBoolean(KEY_ONBOARDING_COMPLETED, completed).apply()
    }

    fun isProfileCompleted(): Boolean =
        prefs.getBoolean(KEY_PROFILE_COMPLETED, prefs.getBoolean(KEY_LEGACY_SETUP_COMPLETED, false))

    fun markProfileIncomplete() {
        prefs.edit().putBoolean(KEY_PROFILE_COMPLETED, false).apply()
    }

    fun isSetupCompleted(): Boolean = isOnboardingCompleted() && isProfileCompleted()

    fun hasCustomName(): Boolean = prefs.getBoolean(KEY_HAS_CUSTOM_NAME, false)

    fun saveProfile(name: String, currency: String, markCustomName: Boolean = false) {
        val cleanName = name.trim()
        val cleanCurrency = currency.uppercase().ifBlank { "ILS" }
        val editor = prefs.edit()
            .putString(KEY_USER_NAME, cleanName)
            .putString(KEY_DEFAULT_CURRENCY, cleanCurrency)
            .putString(KEY_LEGACY_PROFILE_NAME, cleanName)
            .putString(KEY_LEGACY_HOME_CURRENCY, cleanCurrency)
            .putBoolean(KEY_ONBOARDING_COMPLETED, true)
            .putBoolean(KEY_PROFILE_COMPLETED, true)
            .putBoolean(KEY_LEGACY_SETUP_COMPLETED, true)
        if (markCustomName) {
            editor.putBoolean(KEY_HAS_CUSTOM_NAME, true)
        }
        editor.apply()
        _profileName.value = cleanName
        _homeCurrency.value = cleanCurrency
    }

    fun updateDisplayName(name: String, markCustom: Boolean = true) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        val editor = prefs.edit()
            .putString(KEY_USER_NAME, cleanName)
            .putString(KEY_LEGACY_PROFILE_NAME, cleanName)
        if (markCustom) {
            editor.putBoolean(KEY_HAS_CUSTOM_NAME, true)
        }
        editor.apply()
        _profileName.value = cleanName
    }

    fun setHomeCurrency(currency: String) {
        val cleanCurrency = currency.uppercase().ifBlank { "ILS" }
        prefs.edit()
            .putString(KEY_DEFAULT_CURRENCY, cleanCurrency)
            .putString(KEY_LEGACY_HOME_CURRENCY, cleanCurrency)
            .apply()
        _homeCurrency.value = cleanCurrency
    }

    fun setBiometricEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BIOMETRIC_ENABLED, enabled).apply()
        _biometricEnabled.value = enabled
    }

    fun setPin(pin: String) {
        val trimmed = pin.trim()
        if (trimmed.isEmpty()) {
            prefs.edit().remove(KEY_PIN_HASH).apply()
            _hasPin.value = false
        } else {
            prefs.edit().putString(KEY_PIN_HASH, PinSecurity.hashPin(trimmed)).apply()
            _hasPin.value = true
        }
    }

    fun verifyPin(pin: String): Boolean {
        if (PinLockoutPolicy.isLockedOut(getPinLockoutUntilMs(), System.currentTimeMillis())) {
            return false
        }
        val stored = prefs.getString(KEY_PIN_HASH, null) ?: return false
        val trimmed = pin.trim()
        val matched = PinSecurity.verifyPin(trimmed, stored)
        if (matched) {
            clearPinLockout()
            if (PinSecurity.needsUpgrade(stored)) {
                // Silently upgrade legacy static-salt SHA-256 PIN hash to salted PBKDF2-HMAC-SHA256
                prefs.edit().putString(KEY_PIN_HASH, PinSecurity.hashPin(trimmed)).apply()
            }
            return true
        }
        val newCount = getPinFailedAttempts() + 1
        val editor = prefs.edit().putInt(KEY_PIN_FAILED_ATTEMPTS, newCount)
        val durationMs = PinLockoutPolicy.lockoutDurationMsForFailure(newCount)
        if (durationMs > 0L) {
            editor.putLong(KEY_PIN_LOCKOUT_UNTIL_MS, System.currentTimeMillis() + durationMs)
        }
        editor.apply()
        return false
    }

    fun getPinFailedAttempts(): Int = prefs.getInt(KEY_PIN_FAILED_ATTEMPTS, 0)

    fun getPinLockoutUntilMs(): Long = prefs.getLong(KEY_PIN_LOCKOUT_UNTIL_MS, 0L)

    fun clearPinLockout() {
        prefs.edit()
            .remove(KEY_PIN_FAILED_ATTEMPTS)
            .remove(KEY_PIN_LOCKOUT_UNTIL_MS)
            .apply()
    }

    fun clearAll() {
        prefs.edit().clear().apply()
        _homeCurrency.value = "ILS"
        _profileName.value = ""
        _biometricEnabled.value = false
        _hasPin.value = false
        _lastSyncTimestamp.value = 0L
        _hideBalances.value = false
        _bankAutoDetectEnabled.value = false
        _notificationListenerEnabled.value = false
        _appLanguage.value = "ar"
    }

    companion object {
        private const val PREFS_NAME = "masroofy_prefs"
        private const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
        private const val KEY_PROFILE_COMPLETED = "profile_completed"
        private const val KEY_USER_NAME = "user_name"
        private const val KEY_DEFAULT_CURRENCY = "default_currency"
        private const val KEY_LEGACY_PROFILE_NAME = "profile_name"
        private const val KEY_LEGACY_HOME_CURRENCY = "home_currency"
        private const val KEY_LEGACY_SETUP_COMPLETED = "setup_completed"
        private const val KEY_BIOMETRIC_ENABLED = "biometric_enabled"
        private const val KEY_PIN_HASH = "pin_hash"
        private const val KEY_LAST_SYNC_TIMESTAMP = "last_sync_timestamp"
        private const val KEY_LAST_SYNCED_UID = "last_synced_uid"
        private const val KEY_HAS_CUSTOM_NAME = "has_custom_name"
        private const val KEY_HIDE_BALANCES = "hide_balances"
        private const val KEY_BANK_AUTO_DETECT_ENABLED = "bank_auto_detect_enabled"
        private const val KEY_NOTIFICATION_LISTENER_ENABLED = "notification_listener_enabled"
        private const val KEY_WIDGET_SNAPSHOT_TOTAL = "widget_snapshot_total"
        private const val KEY_WIDGET_SNAPSHOT_LAST_TX = "widget_snapshot_last_tx"
        private const val KEY_ACCOUNT_PICKER_DONE_PREFIX = "account_picker_done_"
        private const val KEY_LAST_FEEDBACK_TIMESTAMP = "last_feedback_timestamp"
        private const val KEY_APP_LANGUAGE = "app_language"
        private const val KEY_PIN_FAILED_ATTEMPTS = "pin_failed_attempts"
        private const val KEY_PIN_LOCKOUT_UNTIL_MS = "pin_lockout_until_ms"
    }
}
