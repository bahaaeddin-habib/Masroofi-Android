@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.masroofy.presentation.ui.components

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.masroofy.R
import com.masroofy.data.CategoryDeduplicator
import com.masroofy.data.models.Account
import com.masroofy.data.models.Category
import com.masroofy.data.models.Transaction
import com.masroofy.domain.ArabicExpenseVoiceParser
import java.time.Instant
import java.time.LocalDate
import java.util.Locale

private val EmeraldAccent = Color(0xFF16B98A)
private val CoralExpense = Color(0xFFEF6474)

@Composable
fun QuickAddBottomSheet(
    accounts: List<Account>,
    categories: List<Category>,
    defaultCurrency: String,
    initialType: String = "expense",
    initialAmount: String = "",
    initialDescription: String = "",
    initialCurrency: String? = null,
    initialAccountHint: String? = null,
    initialCategoryHint: String? = null,
    onDismiss: () -> Unit,
    onSave: (Transaction) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val isEn = LocalizedLabels.isEnglish(context)
    val voiceParser = remember { ArabicExpenseVoiceParser() }

    var selectedType by remember { mutableStateOf(initialType) }
    var amountText by remember { mutableStateOf(initialAmount) }
    var description by remember { mutableStateOf(initialDescription) }
    var selectedAccountId by remember {
        mutableStateOf(
            findBestAccount(accounts, initialAccountHint, initialCurrency)?.id
                ?: accounts.firstOrNull()?.id
                ?: 0
        )
    }
    var selectedCategoryId by remember { mutableStateOf(0) }
    var pendingCategoryHint by remember { mutableStateOf(initialCategoryHint) }
    var voiceFeedback by remember { mutableStateOf<String?>(null) }
    var voiceFeedbackIsError by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }

    val speechLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode != Activity.RESULT_OK) {
            return@rememberLauncherForActivityResult
        }
        val spokenText = result.data
            ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            ?.firstOrNull()
            ?.trim()

        if (spokenText.isNullOrEmpty()) {
            voiceFeedbackIsError = true
            voiceFeedback = context.getString(R.string.quick_add_voice_empty)
            return@rememberLauncherForActivityResult
        }

        val parsed = voiceParser.parse(spokenText)
        if (parsed == null) {
            description = spokenText
            voiceFeedbackIsError = true
            voiceFeedback = context.getString(R.string.quick_add_voice_no_amount)
            return@rememberLauncherForActivityResult
        }

        // Auto-fill fields cleanly (NEVER auto-save without user confirmation)
        selectedType = parsed.type
        amountText = formatParsedAmount(parsed.amount)
        description = parsed.description

        findBestAccount(accounts, parsed.accountHint, parsed.currency)?.let { matchedAcc ->
            selectedAccountId = matchedAcc.id
        }

        val matchingCats = categories.filter { it.type == parsed.type }
        val matchedCat = findBestCategory(matchingCats, parsed.categoryHint)
        if (matchedCat != null) {
            selectedCategoryId = matchedCat.id
            pendingCategoryHint = null
        } else {
            pendingCategoryHint = parsed.categoryHint
        }

        voiceFeedbackIsError = false
        voiceFeedback = context.getString(R.string.quick_add_voice_filled)
    }

    val filteredCategories = remember(categories, selectedType) {
        categories
            .filter { it.type == selectedType }
            .distinctBy { CategoryDeduplicator.normalizedKey(it.name, it.type) }
    }

    LaunchedEffect(accounts) {
        if (selectedAccountId == 0 && accounts.isNotEmpty()) {
            selectedAccountId = findBestAccount(accounts, initialAccountHint, initialCurrency)?.id
                ?: accounts.first().id
        }
    }

    LaunchedEffect(filteredCategories, pendingCategoryHint) {
        val hint = pendingCategoryHint
        if (!hint.isNullOrBlank()) {
            val matched = findBestCategory(filteredCategories, hint)
            if (matched != null) {
                selectedCategoryId = matched.id
                pendingCategoryHint = null
                return@LaunchedEffect
            }
        }
        if (filteredCategories.none { it.id == selectedCategoryId }) {
            selectedCategoryId = filteredCategories.firstOrNull()?.id ?: 0
        }
    }

    val selectedAccount = accounts.firstOrNull { it.id == selectedAccountId }
    val activeCurrency = selectedAccount?.currency ?: defaultCurrency
    val parsedAmount = parsePositiveAmount(amountText)
    val accentColor by animateColorAsState(
        targetValue = if (selectedType == "income") EmeraldAccent else CoralExpense,
        animationSpec = tween(250),
        label = "accentColor"
    )
    val canSave = parsedAmount != null && selectedAccount != null && selectedCategoryId != 0

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .animateContentSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(
                    if (selectedType == "income") R.string.quick_add_income_title else R.string.quick_add_expense_title
                ),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )

            // Animated segmented toggle
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TypeSegmentButton(
                        label = stringResource(R.string.expense),
                        icon = Icons.Filled.ArrowUpward,
                        selected = selectedType == "expense",
                        selectedColor = CoralExpense,
                        onClick = { selectedType = "expense" },
                        modifier = Modifier.weight(1f)
                    )
                    TypeSegmentButton(
                        label = stringResource(R.string.income),
                        icon = Icons.Filled.ArrowDownward,
                        selected = selectedType == "income",
                        selectedColor = EmeraldAccent,
                        onClick = { selectedType = "income" },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Large numeric amount input
            OutlinedTextField(
                value = amountText,
                onValueChange = { input ->
                    if (input.length <= 12) amountText = input
                },
                placeholder = {
                    Text(
                        text = "0.00",
                        style = MaterialTheme.typography.displaySmall,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                textStyle = MaterialTheme.typography.displaySmall.copy(
                    textAlign = TextAlign.Center,
                    color = accentColor,
                    fontWeight = FontWeight.Bold
                ),
                prefix = {
                    Text(
                        text = currencySymbol(activeCurrency),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = accentColor
                    )
                },
                isError = amountText.isNotBlank() && parsedAmount == null,
                supportingText = if (amountText.isNotBlank() && parsedAmount == null) {
                    { Text(stringResource(R.string.error_positive_amount)) }
                } else null,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Next
                ),
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accentColor,
                    cursorColor = accentColor
                ),
                modifier = Modifier.fillMaxWidth()
            )

            // Description field
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = {
                    Text(
                        stringResource(
                            if (selectedType == "income") R.string.quick_add_income_hint else R.string.quick_add_expense_hint
                        )
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                modifier = Modifier.fillMaxWidth()
            )

            // Voice input button
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = {
                        voiceFeedback = null
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (isEn) "en-US" else "ar-PS")
                            putExtra(
                                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                            )
                            putExtra(
                                RecognizerIntent.EXTRA_PROMPT,
                                context.getString(R.string.quick_add_voice_prompt)
                            )
                        }
                        try {
                            speechLauncher.launch(intent)
                        } catch (_: ActivityNotFoundException) {
                            voiceFeedbackIsError = true
                            voiceFeedback = context.getString(R.string.quick_add_voice_unavailable)
                        } catch (_: Exception) {
                            voiceFeedbackIsError = true
                            voiceFeedback = context.getString(R.string.quick_add_voice_mic_error)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Mic,
                        contentDescription = null,
                        tint = EmeraldAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.quick_add_voice_btn))
                }

                voiceFeedback?.let { feedback ->
                    Text(
                        text = feedback,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (voiceFeedbackIsError) MaterialTheme.colorScheme.error else EmeraldAccent,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Account / payment method selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.quick_add_payment_method),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (accounts.isEmpty()) {
                    Text(
                        text = stringResource(R.string.error_no_accounts),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        accounts.forEach { account ->
                            val isSelected = selectedAccountId == account.id
                            val brandStyle = accountBrandStyle(account)
                            FilterChip(
                                selected = isSelected,
                                onClick = { selectedAccountId = account.id },
                                leadingIcon = {
                                    AccountBadge(
                                        account = account,
                                        size = 22.dp,
                                        cornerRadius = 6.dp,
                                        showShadow = false
                                    )
                                },
                                label = {
                                    Text(
                                        text = "${LocalizedLabels.accountName(account.name, isEn)} (${currencySymbol(account.currency)})",
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = brandStyle.gradientStart,
                                    selectedLabelColor = Color.White
                                ),
                                shape = RoundedCornerShape(12.dp)
                            )
                        }
                    }
                }
            }

            // Colorful circular category icon chips
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.quick_add_category),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    filteredCategories.forEach { category ->
                        val catColor = parseHexColorSafe(category.color, accentColor)
                        val isSelected = selectedCategoryId == category.id
                        val displayCatName = LocalizedLabels.categoryName(category.name, isEn)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(66.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedCategoryId = category.id }
                                .padding(vertical = 4.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) catColor else catColor.copy(alpha = 0.16f)
                                    )
                                    .border(
                                        width = if (isSelected) 2.5.dp else 0.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                        shape = CircleShape
                                    )
                            ) {
                                Icon(
                                    imageVector = categoryIcon(category.icon),
                                    contentDescription = displayCatName,
                                    tint = if (isSelected) Color.White else catColor,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = displayCatName,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.outline
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Prominent full-width Save button
            Button(
                onClick = {
                    if (isSaving) return@Button
                    val amount = parsedAmount ?: return@Button
                    val account = selectedAccount ?: return@Button
                    if (selectedCategoryId == 0) return@Button
                    isSaving = true
                    val catName = filteredCategories.firstOrNull { it.id == selectedCategoryId }?.name
                    val now = Instant.now().toString()
                    val cleanDesc = description.trim().ifEmpty { catName }
                    val tx = Transaction(
                        type = selectedType,
                        amount = amount,
                        description = cleanDesc,
                        notes = null,
                        date = LocalDate.now().toString(),
                        receiptPath = null,
                        isRecurring = false,
                        recurringId = null,
                        accountId = account.id,
                        toAccountId = null,
                        categoryId = selectedCategoryId,
                        source = if (selectedType == "income") cleanDesc else null,
                        currency = account.currency,
                        originalCurrencyAmount = 0.0,
                        createdAt = now,
                        updatedAt = now,
                    )
                    onSave(tx)
                },
                enabled = canSave && !isSaving,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldAccent,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.quick_add_save_btn),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

private fun formatParsedAmount(amount: Double): String {
    return if (amount % 1.0 == 0.0) {
        amount.toLong().toString()
    } else {
        String.format(Locale.US, "%.2f", amount).trimEnd('0').trimEnd('.')
    }
}

private fun findBestAccount(
    accounts: List<Account>,
    accountHint: String?,
    currency: String?,
): Account? {
    if (accounts.isEmpty()) return null
    val hint = accountHint?.lowercase(Locale.ROOT)
    val curr = currency?.uppercase(Locale.ROOT)

    fun matchesHint(acc: Account): Boolean {
        if (hint.isNullOrBlank()) return false
        val nameLower = acc.name.lowercase(Locale.ROOT)
        val typeLower = acc.type.lowercase(Locale.ROOT)
        return when (hint) {
            "aib", "الإسلامي العربي", "الاسلامي العربي" -> nameLower.contains("الإسلامي العربي") || nameLower.contains("الاسلامي العربي") || nameLower.contains("arab islamic") || nameLower.contains("aib") || acc.icon.equals("aib", ignoreCase = true)
            "pib", "الإسلامي الفلسطيني", "الاسلامي الفلسطيني", "إسلامي", "اسلامي" -> nameLower.contains("الإسلامي الفلسطيني") || nameLower.contains("الاسلامي الفلسطيني") || nameLower.contains("palestine islamic") || nameLower.contains("islami") || nameLower.contains("pib") || acc.icon.equals("pib", ignoreCase = true)
            "bop", "bank_palestine" -> (nameLower.contains("فلسطين") && !nameLower.contains("الإسلامي") && !nameLower.contains("الاسلامي")) || nameLower.contains("bop") || (typeLower == "bank" && !acc.icon.equals("aib", ignoreCase = true) && !acc.icon.equals("pib", ignoreCase = true))
            "jawwalpay", "jawwal" -> nameLower.contains("جوال") || nameLower.contains("jawwal") || acc.icon.equals("jawwalpay", ignoreCase = true)
            "palpay", "pal_pay" -> nameLower.contains("بال باي") || nameLower.contains("palpay") || (nameLower.contains("محفظ") && !nameLower.contains("جوال"))
            "cash" -> nameLower.contains("كاش") || nameLower.contains("نقد") || typeLower == "cash"
            "bank" -> typeLower == "bank" || nameLower.contains("بنك")
            "wallet" -> typeLower == "digital" || typeLower == "wallet" || nameLower.contains("محفظ")
            else -> nameLower.contains(hint)
        }
    }

    if (hint != null && curr != null) {
        accounts.firstOrNull { matchesHint(it) && it.currency.equals(curr, ignoreCase = true) }?.let { return it }
    }
    if (hint != null) {
        accounts.firstOrNull { matchesHint(it) }?.let { return it }
    }
    if (curr != null) {
        accounts.firstOrNull { it.currency.equals(curr, ignoreCase = true) }?.let { return it }
    }
    return null
}

private fun findBestCategory(
    categories: List<Category>,
    categoryHint: String?,
): Category? {
    if (categoryHint.isNullOrBlank() || categories.isEmpty()) return null
    return categories.firstOrNull { it.name.equals(categoryHint, ignoreCase = true) }
        ?: categories.firstOrNull { it.name.contains(categoryHint, ignoreCase = true) }
}

@Composable
private fun TypeSegmentButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    selectedColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) selectedColor else Color.Transparent,
        animationSpec = tween(220),
        label = "segmentBg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) Color.White else MaterialTheme.colorScheme.outline,
        animationSpec = tween(220),
        label = "segmentContent"
    )

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = contentColor
        )
    }
}
