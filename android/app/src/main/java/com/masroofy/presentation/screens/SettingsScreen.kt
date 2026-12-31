@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.masroofy.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.masroofy.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.masroofy.data.sync.SyncState
import com.masroofy.presentation.navigation.Routes
import com.masroofy.presentation.viewmodels.MainViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val EmeraldColor = Color(0xFF16B98A)
private val DeepNavyColor = Color(0xFF101D35)

@Composable
fun SettingsScreen(navController: NavHostController) {
    val viewModel: MainViewModel = hiltViewModel()
    val context = LocalContext.current

    val biometricEnabled by viewModel.biometricEnabled.collectAsStateWithLifecycle()
    val hasPin by viewModel.hasPin.collectAsStateWithLifecycle()
    val homeCurrency by viewModel.homeCurrency.collectAsStateWithLifecycle()
    val profileName by viewModel.profileName.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()
    val lastSyncTs by viewModel.lastSyncTimestamp.collectAsStateWithLifecycle()
    val hideBalances by viewModel.hideBalances.collectAsStateWithLifecycle()
    val appLanguage by viewModel.appLanguage.collectAsStateWithLifecycle()
    val bankAutoDetectEnabled by viewModel.bankAutoDetectEnabled.collectAsStateWithLifecycle()

    val lifecycleOwner = LocalLifecycleOwner.current
    var hasNotificationAccess by remember {
        mutableStateOf(
            NotificationManagerCompat.getEnabledListenerPackages(context)
                .contains(context.packageName)
        )
    }
    var hasPostNotifPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }
    val postNotifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPostNotifPermission = granted
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotificationAccess = NotificationManagerCompat
                    .getEnabledListenerPackages(context)
                    .contains(context.packageName)
                hasPostNotifPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                } else {
                    true
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var pinCode by remember { mutableStateOf("") }
    var isPinVisible by remember { mutableStateOf(false) }
    var pinSavedMessage by remember { mutableStateOf<String?>(null) }
    var showResetDialog by remember { mutableStateOf(false) }
    var showEditNameDialog by remember { mutableStateOf(false) }
    var showNotificationDisclosureDialog by remember { mutableStateOf(false) }
    var isSigningIn by remember { mutableStateOf(false) }
    var authMessage by remember { mutableStateOf<String?>(null) }
    var authIsError by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val currencies = listOf("ILS", "USD", "JOD", "EUR")

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(title = { Text(stringResource(R.string.settings_title)) })
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (currentUser != null && profileName.isNotBlank()) {
                        stringResource(R.string.settings_welcome_user, profileName)
                    } else {
                        stringResource(R.string.settings_welcome_default)
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { showEditNameDialog = true }) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = stringResource(R.string.settings_edit_name),
                        tint = EmeraldColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.settings_edit_name), color = EmeraldColor, fontWeight = FontWeight.SemiBold)
                }
            }

            // Google Sign-In & Cloud Sync Card
            Text(
                text = stringResource(R.string.settings_cloud_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val user = currentUser
                    if (user == null) {
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF8E1)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CloudUpload,
                                    contentDescription = null,
                                    tint = Color(0xFFFFB300),
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = stringResource(R.string.local_cloud_warning),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF7A5800),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(DeepNavyColor.copy(alpha = 0.08f))
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CloudUpload,
                                    contentDescription = null,
                                    tint = EmeraldColor,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.settings_cloud_save_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = stringResource(R.string.settings_cloud_save_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.outline
                                )
                            }
                        }

                        Button(
                            onClick = {
                                isSigningIn = true
                                authMessage = null
                                authIsError = false
                                viewModel.signInWithGoogle(context) { result, syncOk ->
                                    isSigningIn = false
                                    result.onSuccess { user ->
                                        authIsError = false
                                        authMessage = context.getString(R.string.settings_cloud_linked_success)
                                        if (syncOk && user.uid.isNotBlank()) {
                                            scope.launch {
                                                if (viewModel.shouldShowAccountPickerFor(user.uid)) {
                                                    navController.navigate(Routes.ACCOUNT_PICKER)
                                                }
                                            }
                                        }
                                    }.onFailure { err ->
                                        authIsError = true
                                        authMessage = err.message ?: context.getString(R.string.settings_cloud_signin_error)
                                    }
                                }
                            },
                            enabled = !isSigningIn,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DeepNavyColor,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            if (isSigningIn) {
                                CircularProgressIndicator(
                                    color = EmeraldColor,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.google_connecting))
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.AccountCircle,
                                    contentDescription = null,
                                    tint = EmeraldColor,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.google_link_btn), fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(EmeraldColor.copy(alpha = 0.14f))
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CloudDone,
                                    contentDescription = null,
                                    tint = EmeraldColor,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = profileName.ifBlank { user.displayName?.ifBlank { null } ?: stringResource(R.string.settings_cloud_linked_fallback) },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Filled.Edit,
                                        contentDescription = stringResource(R.string.settings_edit_name),
                                        tint = EmeraldColor,
                                        modifier = Modifier
                                            .size(17.dp)
                                            .clickable { showEditNameDialog = true }
                                    )
                                }
                                user.email?.let { email ->
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = email,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.outline
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(
                                            imageVector = Icons.Filled.Lock,
                                            contentDescription = stringResource(R.string.label_readonly),
                                            tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                            }
                        }

                        val syncStatusText = when (val s = syncState) {
                            is SyncState.Syncing -> stringResource(R.string.settings_sync_syncing)
                            is SyncState.Synced -> stringResource(R.string.settings_sync_last, formatSyncTime(s.timestamp))
                            is SyncState.Error -> stringResource(R.string.settings_sync_error, s.message)
                            is SyncState.Idle -> {
                                if (lastSyncTs > 0L) stringResource(R.string.settings_sync_last, formatSyncTime(lastSyncTs))
                                else stringResource(R.string.settings_sync_never)
                            }
                        }
                        Text(
                            text = syncStatusText,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (syncState is SyncState.Error) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.outline
                            }
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = {
                                    authMessage = null
                                    viewModel.syncNow { res ->
                                        res.onSuccess {
                                            authIsError = false
                                            authMessage = context.getString(R.string.settings_sync_success)
                                        }.onFailure { err ->
                                            authIsError = true
                                            authMessage = err.message ?: context.getString(R.string.settings_sync_failed)
                                        }
                                    }
                                },
                                enabled = syncState !is SyncState.Syncing,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EmeraldColor,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                if (syncState is SyncState.Syncing) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.settings_sync_in_progress))
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.CloudSync,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.settings_sync_now), fontWeight = FontWeight.SemiBold)
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    viewModel.signOutGoogle(context) {
                                        authIsError = false
                                        authMessage = null
                                        navController.navigate(Routes.PROFILE) {
                                            popUpTo(0) { inclusive = true }
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Logout,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.settings_sign_out))
                            }
                        }

                        Text(
                            text = stringResource(R.string.settings_local_note),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }

                    authMessage?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (authIsError) MaterialTheme.colorScheme.error else EmeraldColor
                        )
                    }
                }
            }

            Text(stringResource(R.string.settings_sections), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column {
                    MenuRow(stringResource(R.string.settings_add_expense), Icons.Filled.RemoveCircleOutline) {
                        navController.navigate(Routes.ADD_EXPENSE)
                    }
                    HorizontalDivider()
                    MenuRow(stringResource(R.string.settings_add_income), Icons.Filled.AddCircleOutline) {
                        navController.navigate(Routes.ADD_INCOME)
                    }
                    HorizontalDivider()
                    MenuRow(stringResource(R.string.settings_transfer), Icons.Filled.SwapHoriz) {
                        navController.navigate(Routes.TRANSFER)
                    }
                    HorizontalDivider()
                    MenuRow(stringResource(R.string.settings_budgets), Icons.Filled.PieChart) {
                        navController.navigate(Routes.BUDGETS)
                    }
                    HorizontalDivider()
                    MenuRow(stringResource(R.string.settings_goals), Icons.Filled.Savings) {
                        navController.navigate(Routes.GOALS)
                    }
                    HorizontalDivider()
                    MenuRow(stringResource(R.string.settings_recurring), Icons.Filled.Schedule) {
                        navController.navigate(Routes.RECURRING)
                    }
                    HorizontalDivider()
                    MenuRow(stringResource(R.string.settings_categories), Icons.Filled.Category) {
                        navController.navigate(Routes.CATEGORIES)
                    }
                    HorizontalDivider()
                    MenuRow(stringResource(R.string.settings_insights), Icons.Filled.Insights) {
                        navController.navigate(Routes.INSIGHTS)
                    }
                    HorizontalDivider()
                    MenuRow(stringResource(R.string.nav_privacy_policy), Icons.Filled.Lock) {
                        navController.navigate(Routes.PRIVACY_POLICY)
                    }
                    HorizontalDivider()
                    MenuRow(stringResource(R.string.settings_feedback), Icons.Filled.RateReview) {
                        navController.navigate(Routes.FEEDBACK)
                    }
                }
            }

            // Language Switcher (العربية / English)
            Text(stringResource(R.string.settings_language_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = appLanguage == "ar",
                    onClick = { viewModel.setAppLanguage("ar") },
                    label = { Text(stringResource(R.string.settings_language_ar), fontWeight = if (appLanguage == "ar") FontWeight.Bold else FontWeight.Normal) }
                )
                FilterChip(
                    selected = appLanguage == "en",
                    onClick = { viewModel.setAppLanguage("en") },
                    label = { Text(stringResource(R.string.settings_language_en), fontWeight = if (appLanguage == "en") FontWeight.Bold else FontWeight.Normal) }
                )
            }

            Text(stringResource(R.string.settings_home_currency), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                currencies.forEach { code ->
                    FilterChip(
                        selected = homeCurrency == code,
                        onClick = { viewModel.userPreferences.setHomeCurrency(code) },
                        label = { Text(code) }
                    )
                }
            }

            Text(stringResource(R.string.settings_security), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_biometric_title), style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = stringResource(R.string.settings_biometric_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = biometricEnabled,
                    onCheckedChange = { viewModel.setBiometricEnabled(it) }
                )
            }

            OutlinedTextField(
                value = pinCode,
                onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) pinCode = it },
                label = { Text(stringResource(if (hasPin) R.string.settings_pin_update else R.string.settings_pin_set)) },
                visualTransformation = if (isPinVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { isPinVisible = !isPinVisible },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(if (isPinVisible) R.string.settings_pin_hide else R.string.settings_pin_show))
                }
                Button(
                    onClick = {
                        viewModel.setPin(pinCode)
                        pinSavedMessage = context.getString(
                            if (pinCode.isEmpty()) R.string.settings_pin_removed_msg else R.string.settings_pin_saved_msg
                        )
                        pinCode = ""
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(if (pinCode.isEmpty() && hasPin) R.string.settings_pin_remove else R.string.settings_pin_save))
                }
            }
            pinSavedMessage?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(stringResource(R.string.settings_local_data), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

            Button(
                onClick = { showResetDialog = true },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.settings_reset_local))
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Privacy Eye toggle
            Text(stringResource(R.string.settings_privacy_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.settings_privacy_toggle_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = stringResource(R.string.settings_privacy_toggle_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = hideBalances,
                        onCheckedChange = { viewModel.toggleHideBalances() }
                    )
                }
            }

            // Bank of Palestine & PalPay Notification Reader (strictly opt-in)
            Text(stringResource(R.string.settings_bank_detect_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.settings_bank_detect_item_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = stringResource(R.string.settings_bank_detect_item_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = bankAutoDetectEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled) {
                                    if (!hasNotificationAccess) {
                                        // Google Play Prominent Disclosure before opening system listener settings
                                        showNotificationDisclosureDialog = true
                                    } else {
                                        viewModel.setBankAutoDetectEnabled(true)
                                        viewModel.setNotificationListenerEnabled(true)
                                    }
                                } else {
                                    viewModel.setBankAutoDetectEnabled(false)
                                    viewModel.setNotificationListenerEnabled(false)
                                }
                            }
                        )
                    }

                    val statusText = when {
                        bankAutoDetectEnabled && hasNotificationAccess ->
                            stringResource(R.string.settings_bank_status_granted)
                        bankAutoDetectEnabled && !hasNotificationAccess ->
                            stringResource(R.string.settings_bank_status_missing)
                        else ->
                            stringResource(R.string.settings_bank_status_disabled)
                    }
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodySmall,
                        color = when {
                            bankAutoDetectEnabled && hasNotificationAccess -> EmeraldColor
                            bankAutoDetectEnabled && !hasNotificationAccess -> Color(0xFFB26A00)
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )

                    if (bankAutoDetectEnabled && !hasNotificationAccess) {
                        OutlinedButton(
                            onClick = { showNotificationDisclosureDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(stringResource(R.string.settings_bank_open_access))
                        }
                    }

                    if (bankAutoDetectEnabled && !hasPostNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        Text(
                            text = stringResource(R.string.settings_post_notif_warning),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFB26A00)
                        )
                        OutlinedButton(
                            onClick = {
                                postNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(stringResource(R.string.settings_post_notif_btn))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    if (showEditNameDialog) {
        var editedName by remember {
            mutableStateOf(profileName.ifBlank { currentUser?.displayName.orEmpty() })
        }
        val isNameValid = editedName.trim().isNotEmpty()
        AlertDialog(
            onDismissRequest = { showEditNameDialog = false },
            shape = RoundedCornerShape(22.dp),
            title = { Text(stringResource(R.string.settings_edit_name_title), fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = editedName,
                        onValueChange = { editedName = it },
                        label = { Text(stringResource(R.string.settings_name_label)) },
                        singleLine = true,
                        isError = editedName.isNotEmpty() && !isNameValid,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    currentUser?.email?.let { email ->
                        Text(
                            text = stringResource(R.string.settings_email_readonly_prefix, email),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = editedName.trim()
                        if (trimmed.isNotEmpty()) {
                            viewModel.updateDisplayName(trimmed)
                            showEditNameDialog = false
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    context.getString(R.string.settings_name_updated, trimmed)
                                )
                            }
                        }
                    },
                    enabled = isNameValid,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldColor,
                        contentColor = Color.White
                    )
                ) {
                    Text(stringResource(R.string.action_save), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditNameDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (showNotificationDisclosureDialog) {
        AlertDialog(
            onDismissRequest = { showNotificationDisclosureDialog = false },
            shape = RoundedCornerShape(22.dp),
            title = {
                Text(
                    text = stringResource(R.string.settings_notif_disclosure_title),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.settings_notif_disclosure_body),
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = stringResource(R.string.settings_notif_disclosure_privacy),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = EmeraldColor
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showNotificationDisclosureDialog = false
                        viewModel.setBankAutoDetectEnabled(true)
                        viewModel.setNotificationListenerEnabled(true)
                        runCatching {
                            context.startActivity(
                                Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                            )
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldColor,
                        contentColor = Color.White
                    )
                ) {
                    Text(stringResource(R.string.settings_notif_disclosure_confirm), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showNotificationDisclosureDialog = false
                        if (!hasNotificationAccess) {
                            viewModel.setBankAutoDetectEnabled(false)
                            viewModel.setNotificationListenerEnabled(false)
                        }
                    }
                ) {
                    Text(stringResource(R.string.settings_notif_disclosure_cancel))
                }
            }
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text(stringResource(R.string.settings_reset_title)) },
            text = { Text(stringResource(R.string.settings_reset_msg)) },
            confirmButton = {
                Button(
                    onClick = {
                        showResetDialog = false
                        viewModel.resetAllData {
                            navController.navigate(Routes.SPLASH) {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text(stringResource(R.string.settings_reset_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

private fun formatSyncTime(timestamp: Long): String {
    if (timestamp <= 0L) return ""
    return runCatching {
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(timestamp))
    }.getOrDefault("")
}

@Composable
private fun MenuRow(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.size(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = Icons.Filled.ChevronLeft,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
