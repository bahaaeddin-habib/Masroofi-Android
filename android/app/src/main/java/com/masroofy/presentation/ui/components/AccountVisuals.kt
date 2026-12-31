package com.masroofy.presentation.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.masroofy.R
import com.masroofy.data.models.Account
import java.util.Locale

enum class AccountBrand {
    BANK_OF_PALESTINE,
    AIB,
    PIB,
    JAWWAL_PAY,
    PALPAY,
    CASH,
    CUSTOM,
}

data class AccountBrandStyle(
    val brand: AccountBrand,
    val gradientStart: Color,
    val gradientEnd: Color,
    val accentColor: Color,
    val tintBackground: Color,
    val borderColor: Color,
    @DrawableRes val logoRes: Int? = null,
    val emoji: String? = null,
) {
    val cardGradient: List<Color> get() = listOf(gradientStart, gradientEnd)
}

fun accountBrandStyle(account: Account): AccountBrandStyle {
    val name = account.name.trim().lowercase(Locale.ROOT)
    val type = account.type.trim().lowercase(Locale.ROOT)
    val icon = account.icon.trim().lowercase(Locale.ROOT)

    return when {
        // Arab Islamic Bank / البنك الإسلامي العربي (checked BEFORE BoP)
        name.contains("الإسلامي العربي") ||
            name.contains("الاسلامي العربي") ||
            name.contains("arab islamic") ||
            name.contains("aib") ||
            icon == "aib" -> AccountBrandStyle(
            brand = AccountBrand.AIB,
            gradientStart = Color(0xFF7A1B6E),
            gradientEnd = Color(0xFF2B0D31),
            accentColor = Color(0xFFE04F1F),
            tintBackground = Color(0xFF8E1B7E).copy(alpha = 0.09f),
            borderColor = Color(0xFF8E1B7E).copy(alpha = 0.28f),
            logoRes = R.drawable.logo_aib,
        )

        // Palestine Islamic Bank / البنك الإسلامي الفلسطيني (checked BEFORE BoP — contains "فلسطين")
        name.contains("الإسلامي الفلسطيني") ||
            name.contains("الاسلامي الفلسطيني") ||
            name.contains("palestine islamic") ||
            name.contains("islami") ||
            name.contains("pib") ||
            icon == "pib" -> AccountBrandStyle(
            brand = AccountBrand.PIB,
            gradientStart = Color(0xFF1E3A6D),
            gradientEnd = Color(0xFF0F1F3E),
            accentColor = Color(0xFFF5B700),
            tintBackground = Color(0xFF1F3A6E).copy(alpha = 0.09f),
            borderColor = Color(0xFF1F3A6E).copy(alpha = 0.28f),
            logoRes = R.drawable.logo_pib,
        )

        // Bank of Palestine / بنكي
        name.contains("فلسطين") ||
            name.contains("بنك") ||
            name.contains("bank") ||
            type == "bank" -> AccountBrandStyle(
            brand = AccountBrand.BANK_OF_PALESTINE,
            gradientStart = Color(0xFF8E0E3B),
            gradientEnd = Color(0xFF4A0923),
            accentColor = Color(0xFFAD1457),
            tintBackground = Color(0xFF8E0E3B).copy(alpha = 0.08f),
            borderColor = Color(0xFF8E0E3B).copy(alpha = 0.25f),
            logoRes = R.drawable.logo_bop,
        )

        // Jawwal Pay+ / جوال باي بلس (checked BEFORE PalPay)
        name.contains("جوال") ||
            name.contains("jawwal") ||
            icon == "jawwalpay" -> AccountBrandStyle(
            brand = AccountBrand.JAWWAL_PAY,
            gradientStart = Color(0xFF5CA824),
            gradientEnd = Color(0xFF2B5E10),
            accentColor = Color(0xFF6AB82D),
            tintBackground = Color(0xFF6AB82D).copy(alpha = 0.10f),
            borderColor = Color(0xFF4E9A1D).copy(alpha = 0.30f),
            logoRes = R.drawable.logo_jawwalpay,
        )

        // PalPay / محفظتي / بال باي / Wallet
        name.contains("بال باي") ||
            name.contains("محفظ") ||
            name.contains("palpay") ||
            name.contains("wallet") ||
            type == "digital" ||
            type == "wallet" -> AccountBrandStyle(
            brand = AccountBrand.PALPAY,
            gradientStart = Color(0xFF8E24AA),
            gradientEnd = Color(0xFF3A0E5C),
            accentColor = Color(0xFF9C27B0),
            tintBackground = Color(0xFF8E24AA).copy(alpha = 0.08f),
            borderColor = Color(0xFF8E24AA).copy(alpha = 0.26f),
            logoRes = R.drawable.logo_palpay,
        )

        // Cash / كاش / نقدي
        name.contains("كاش") ||
            name.contains("نقد") ||
            name.contains("cash") ||
            type == "cash" -> AccountBrandStyle(
            brand = AccountBrand.CASH,
            gradientStart = Color(0xFF16B98A),
            gradientEnd = Color(0xFF0D4F40),
            accentColor = Color(0xFF16B98A),
            tintBackground = Color(0xFF16B98A).copy(alpha = 0.09f),
            borderColor = Color(0xFF16B98A).copy(alpha = 0.30f),
            emoji = "💵",
        )

        // Custom / fallback account
        else -> AccountBrandStyle(
            brand = AccountBrand.CUSTOM,
            gradientStart = Color(0xFF101D35),
            gradientEnd = Color(0xFF16697A),
            accentColor = Color(0xFF16B98A),
            tintBackground = Color(0xFF101D35).copy(alpha = 0.06f),
            borderColor = Color(0xFF101D35).copy(alpha = 0.16f),
        )
    }
}

/**
 * Returns «جاري» / «توفير» for a Bank of Palestine account that carries a subtype,
 * or null when no subtype should be shown.
 */
fun bopSubtypeLabel(account: Account, isEnglish: Boolean = false): String? {
    val st = account.subtype.trim()
    if (st.isEmpty()) return null
    val brand = accountBrandStyle(account).brand
    if (brand != AccountBrand.BANK_OF_PALESTINE &&
        brand != AccountBrand.AIB &&
        brand != AccountBrand.PIB
    ) return null
    val label = LocalizedLabels.subtypeLabel(st, isEnglish)
    return if (label == "جاري" || label == "توفير" || label == "Checking" || label == "Savings") label else null
}

/**
 * Small pill showing the BoP/AIB/PIB account subtype («جاري» / «توفير» or Checking / Savings).
 */
@Composable
fun SubtypeBadge(
    account: Account,
    modifier: Modifier = Modifier,
) {
    val isEn = LocalizedLabels.isEnglish(LocalContext.current)
    val label = bopSubtypeLabel(account, isEn) ?: return
    val style = accountBrandStyle(account)
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = style.accentColor,
        modifier = modifier
    ) {
        Text(
            text = label,
            style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

/**
 * Reusable branded account badge used consistently across AccountsScreen,
 * WalletCardStack, QuickAddBottomSheet, and Dashboard recent transactions.
 */
@Composable
fun AccountBadge(
    account: Account,
    size: Dp = 48.dp,
    cornerRadius: Dp = (size * 0.28f),
    showShadow: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val style = accountBrandStyle(account)
    val shape = RoundedCornerShape(cornerRadius)

    Surface(
        shape = shape,
        shadowElevation = if (showShadow) 4.dp else 0.dp,
        color = Color.Transparent,
        modifier = modifier.size(size)
    ) {
        when {
            style.logoRes != null -> {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(shape)
                        .background(Color.White)
                ) {
                    Image(
                        painter = painterResource(id = style.logoRes),
                        contentDescription = account.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            style.emoji != null -> {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(shape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(Color(0xFF16B98A), Color(0xFF0D4F40))
                            )
                        )
                        .border(
                            width = 1.dp,
                            color = Color.White.copy(alpha = 0.28f),
                            shape = shape
                        )
                ) {
                    Text(
                        text = style.emoji,
                        fontSize = (size.value * 0.52f).sp,
                        modifier = Modifier.padding(1.dp)
                    )
                }
            }

            else -> {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(shape)
                        .background(Brush.linearGradient(style.cardGradient))
                ) {
                    Icon(
                        imageVector = Icons.Filled.AccountBalanceWallet,
                        contentDescription = account.name,
                        tint = Color.White,
                        modifier = Modifier.size(size * 0.52f)
                    )
                }
            }
        }
    }
}
