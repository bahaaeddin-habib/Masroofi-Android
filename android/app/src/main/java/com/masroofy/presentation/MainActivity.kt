package com.masroofy.presentation

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.view.WindowManager
import java.util.Locale
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import com.masroofy.R
import com.masroofy.data.auth.GoogleAuthManager
import com.masroofy.data.preferences.UserPreferences
import com.masroofy.presentation.navigation.NavHostGraph
import com.masroofy.presentation.screens.AppLockScreen
import com.masroofy.presentation.theme.MasroofiTheme
import com.masroofy.presentation.widget.BankNotificationListenerService
import com.masroofy.presentation.widget.MasroofiWidgetProvider
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Immutable launch request emitted when the user taps either:
 * - the Home Screen Widget's «+ مصروف» button, or
 * - a Bank/PalPay confirmation notification's «إضافة لمصروفي» action.
 */
data class QuickAddLaunchRequest(
    val id: Long = System.nanoTime(),
    val type: String = "expense",
    val amount: String = "",
    val description: String = "",
    val currency: String? = null,
    val accountHint: String? = null,
)

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var userPreferences: UserPreferences

    @Inject
    lateinit var authManager: GoogleAuthManager

    private var isLocked by mutableStateOf(false)
    private var lockError by mutableStateOf<String?>(null)
    private var wentToBackground = false
    private var cancellationSignal: CancellationSignal? = null
    private var pendingQuickAddRequest by mutableStateOf<QuickAddLaunchRequest?>(null)

    override fun attachBaseContext(newBase: Context) {
        val prefs = newBase.getSharedPreferences("masroofy_prefs", Context.MODE_PRIVATE)
        val lang = prefs.getString("app_language", "ar")?.takeIf { it == "ar" || it == "en" } ?: "ar"
        val locale = Locale(lang)
        Locale.setDefault(locale)
        val config = Configuration(newBase.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Ensure fields are initialized even when the Hilt Gradle plugin is disabled in app/build.gradle.kts.
        if (!::userPreferences.isInitialized) {
            userPreferences = UserPreferences(applicationContext)
        }
        if (!::authManager.isInitialized) {
            authManager = GoogleAuthManager()
        }

        handleQuickAddIntent(intent)
        isLocked = shouldRequireLock()

        setContent {
            val hideBalances by userPreferences.hideBalances.collectAsStateWithLifecycle()
            LaunchedEffect(hideBalances, isLocked) {
                if (hideBalances || isLocked || shouldRequireLock()) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }
            val appLanguage by userPreferences.appLanguage.collectAsStateWithLifecycle()
            LaunchedEffect(appLanguage) {
                val currentLang = resources.configuration.locales.get(0)?.language
                if (currentLang != null && !currentLang.equals(appLanguage, ignoreCase = true)) {
                    recreate()
                }
            }
            MasroofiTheme(languageCode = appLanguage) {
                if (isLocked) {
                    val hasPin = userPreferences.hasPin.value
                    val biometricReady = userPreferences.biometricEnabled.value && canUseBiometric()

                    LaunchedEffect(isLocked, biometricReady) {
                        if (isLocked && biometricReady) {
                            promptBiometric()
                        }
                    }

                    AppLockScreen(
                        hasPin = hasPin,
                        showBiometricButton = biometricReady,
                        errorMessage = lockError,
                        lockoutUntilMs = userPreferences.getPinLockoutUntilMs(),
                        failedAttempts = userPreferences.getPinFailedAttempts(),
                        onVerifyPin = { pin -> userPreferences.verifyPin(pin) },
                        onRequestBiometric = { promptBiometric() },
                        onUnlocked = {
                            lockError = null
                            isLocked = false
                        }
                    )
                } else {
                    NavHostGraph(
                        modifier = Modifier.fillMaxSize(),
                        quickAddRequest = pendingQuickAddRequest,
                        onQuickAddRequestConsumed = { pendingQuickAddRequest = null },
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleQuickAddIntent(intent)
    }

    private fun handleQuickAddIntent(intent: Intent?) {
        if (intent == null) return
        when {
            intent.action == BankNotificationListenerService.ACTION_OPEN_QUICK_ADD_FROM_NOTIF -> {
                pendingQuickAddRequest = QuickAddLaunchRequest(
                    type = intent.getStringExtra(BankNotificationListenerService.EXTRA_NOTIF_TYPE) ?: "expense",
                    amount = intent.getStringExtra(BankNotificationListenerService.EXTRA_NOTIF_AMOUNT).orEmpty(),
                    description = intent.getStringExtra(BankNotificationListenerService.EXTRA_NOTIF_DESCRIPTION).orEmpty(),
                    currency = intent.getStringExtra(BankNotificationListenerService.EXTRA_NOTIF_CURRENCY),
                    accountHint = intent.getStringExtra(BankNotificationListenerService.EXTRA_NOTIF_SOURCE),
                )
                intent.action = null
            }
            intent.getBooleanExtra(MasroofiWidgetProvider.EXTRA_OPEN_QUICK_ADD, false) -> {
                pendingQuickAddRequest = QuickAddLaunchRequest(type = "expense")
                intent.removeExtra(MasroofiWidgetProvider.EXTRA_OPEN_QUICK_ADD)
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations && shouldRequireLock()) {
            wentToBackground = true
        }
        cancellationSignal?.cancel()
        cancellationSignal = null
    }

    override fun onStart() {
        super.onStart()
        if (wentToBackground && shouldRequireLock()) {
            wentToBackground = false
            lockError = null
            isLocked = true
        }
    }

    private fun shouldRequireLock(): Boolean {
        if (authManager.currentUser.value == null) return false
        val hasPin = userPreferences.hasPin.value
        val bio = userPreferences.biometricEnabled.value && canUseBiometric()
        return hasPin || bio
    }

    private fun canUseBiometric(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val manager = getSystemService(BiometricManager::class.java) ?: return false
            val authenticators =
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
            manager.canAuthenticate(authenticators) == BiometricManager.BIOMETRIC_SUCCESS
        } else if (Build.VERSION.SDK_INT == Build.VERSION_CODES.Q) {
            val manager = getSystemService(BiometricManager::class.java) ?: return false
            @Suppress("DEPRECATION")
            manager.canAuthenticate() == BiometricManager.BIOMETRIC_SUCCESS
        } else {
            @Suppress("DEPRECATION")
            packageManager.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT)
        }
    }

    private fun promptBiometric() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
        if (!canUseBiometric()) {
            if (!userPreferences.hasPin.value) {
                isLocked = false
            }
            return
        }

        cancellationSignal?.cancel()
        val signal = CancellationSignal()
        cancellationSignal = signal
        lockError = null

        val executor = ContextCompat.getMainExecutor(this)
        val builder = BiometricPrompt.Builder(this)
            .setTitle(getString(R.string.biometric_prompt_title))
            .setSubtitle(getString(R.string.biometric_prompt_subtitle))

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
        } else if (Build.VERSION.SDK_INT == Build.VERSION_CODES.Q) {
            @Suppress("DEPRECATION")
            builder.setDeviceCredentialAllowed(true)
        } else {
            builder.setNegativeButton(getString(R.string.action_cancel), executor) { _, _ ->
                lockError = getString(R.string.biometric_cancelled)
            }
        }

        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                lockError = null
                isLocked = false
            }

            override fun onAuthenticationFailed() {
                lockError = getString(R.string.biometric_failed)
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                if (errorCode != BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED &&
                    errorCode != BiometricPrompt.BIOMETRIC_ERROR_CANCELED
                ) {
                    lockError = errString?.toString() ?: getString(R.string.biometric_error_default)
                }
            }
        }

        runCatching {
            builder.build().authenticate(signal, executor, callback)
        }.onFailure {
            lockError = getString(R.string.biometric_unavailable)
            if (!userPreferences.hasPin.value) {
                isLocked = false
            }
        }
    }
}
