package com.masroofy.presentation.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
import com.masroofy.data.preferences.PinLockoutPolicy
import com.masroofy.R

@Composable
fun AppLockScreen(
    hasPin: Boolean,
    showBiometricButton: Boolean,
    errorMessage: String?,
    lockoutUntilMs: Long,
    failedAttempts: Int,
    onVerifyPin: (String) -> Boolean,
    onRequestBiometric: () -> Unit,
    onUnlocked: () -> Unit,
) {
    val context = LocalContext.current
    var pinInput by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }
    var lockoutUntil by remember { mutableStateOf(lockoutUntilMs) }
    var failedCount by remember { mutableStateOf(failedAttempts) }
    var lockoutSecondsLeft by remember {
        mutableStateOf(PinLockoutPolicy.remainingLockoutSeconds(lockoutUntilMs, System.currentTimeMillis()))
    }

    LaunchedEffect(lockoutUntil) {
        while (true) {
            lockoutSecondsLeft = PinLockoutPolicy.remainingLockoutSeconds(lockoutUntil, System.currentTimeMillis())
            if (lockoutSecondsLeft <= 0L) {
                localError = null
                break
            }
            delay(1000L)
        }
    }

    val isLockedOut = lockoutSecondsLeft > 0L
    val displayedError = if (isLockedOut) null else (localError ?: errorMessage)

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.lock_title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(if (hasPin) R.string.lock_subtitle_pin else R.string.lock_subtitle_bio),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            if (hasPin) {
                Spacer(modifier = Modifier.height(24.dp))
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = {
                        if (it.length <= 8 && it.all(Char::isDigit)) {
                            pinInput = it
                            localError = null
                        }
                    },
                    label = { Text(stringResource(R.string.lock_pin_label)) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.NumberPassword,
                        imeAction = ImeAction.Done
                    ),
                    singleLine = true,
                    enabled = !isLockedOut,
                    isError = displayedError != null,
                    supportingText = displayedError?.let { msg -> { Text(msg) } },
                    modifier = Modifier.fillMaxWidth()
                )
                if (isLockedOut) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = context.getString(R.string.pin_lockout_too_many_attempts, lockoutSecondsLeft.toInt()),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        if (onVerifyPin(pinInput)) {
                            localError = null
                            onUnlocked()
                        } else {
                            pinInput = ""
                            failedCount++
                            val durationMs = PinLockoutPolicy.lockoutDurationMsForFailure(failedCount)
                            if (durationMs > 0L) {
                                lockoutUntil = System.currentTimeMillis() + durationMs
                            }
                            val remaining = PinLockoutPolicy.MAX_PIN_ATTEMPTS - failedCount
                            localError = if (remaining > 0) {
                                context.getString(R.string.pin_lockout_remaining_attempts, remaining)
                            } else {
                                context.getString(R.string.lock_wrong_pin)
                            }
                        }
                    },
                    enabled = pinInput.isNotEmpty() && !isLockedOut,
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) {
                    Text(stringResource(R.string.lock_unlock), fontWeight = FontWeight.SemiBold)
                }
            } else if (displayedError != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = displayedError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center
                )
            }

            if (showBiometricButton) {
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedButton(
                    onClick = onRequestBiometric,
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Fingerprint,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(stringResource(R.string.lock_biometric_btn), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
