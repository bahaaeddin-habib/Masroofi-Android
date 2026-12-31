package com.masroofy.presentation.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.masroofy.R
import com.masroofy.data.models.Account
import kotlin.math.abs
import kotlin.math.roundToInt

private val TotalGradient = listOf(Color(0xFF101D35), Color(0xFF17324D), Color(0xFF16B98A))
private val AccountGradients = listOf(
    listOf(Color(0xFF0F172A), Color(0xFF1E3A5F), Color(0xFF3B82F6)), // Midnight Blue -> Slate Blue
    listOf(Color(0xFF0A2E2E), Color(0xFF0F5C52), Color(0xFF16B98A)), // Deep Teal -> Emerald
    listOf(Color(0xFF1E1B3A), Color(0xFF2E346E), Color(0xFF4F6EDB)), // Charcoal Indigo -> Royal Blue
    listOf(Color(0xFF261C2C), Color(0xFF3A3D5C), Color(0xFF16988A)), // Dark Plum/Slate -> Teal
)
private val EmeraldPill = Color(0xFF16B98A)
private val CoralPill = Color(0xFFEF6474)
private val BluePill = Color(0xFF3E64FF)

private sealed class WalletDeckItem {
    data class Total(
        val totalBalance: Double,
        val netFlow: Double,
        val currency: String,
        val accountCount: Int,
    ) : WalletDeckItem()

    data class AccountCard(
        val account: Account,
        val gradientIndex: Int,
    ) : WalletDeckItem()
}

/**
 * Interactive Apple Wallet-style stacked card deck for the Dashboard.
 * Index 0 is the Total Balance card, followed by one card per active account.
 * Supports vertical swipe cycling, tapping peeking edges, spring depth transitions,
 * animated balances, and subtle dot indicators.
 */
@Composable
fun WalletCardStack(
    totalBalance: Double,
    netFlow: Double,
    homeCurrency: String,
    accounts: List<Account>,
    onQuickExpense: () -> Unit,
    onQuickIncome: () -> Unit,
    onTransfer: () -> Unit,
    hideBalances: Boolean = false,
    onToggleHideBalances: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val deck = remember(totalBalance, netFlow, homeCurrency, accounts) {
        buildList {
            add(
                WalletDeckItem.Total(
                    totalBalance = totalBalance,
                    netFlow = netFlow,
                    currency = homeCurrency,
                    accountCount = accounts.size
                )
            )
            accounts.forEachIndexed { idx, account ->
                add(WalletDeckItem.AccountCard(account = account, gradientIndex = idx))
            }
        }
    }

    var activeIndex by remember { mutableIntStateOf(0) }
    var dragOffsetPx by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(deck.size) {
        if (activeIndex >= deck.size) activeIndex = 0
    }

    val density = LocalDensity.current
    val swipeThresholdPx = with(density) { 48.dp.toPx() }
    val cardHeight = 168.dp
    val peekStep = 32.dp
    val maxPeeking = (deck.size - 1).coerceAtMost(3)
    val stackTotalHeight = cardHeight + (peekStep * maxPeeking)

    val springSpec = spring<Float>(
        dampingRatio = 0.8f,
        stiffness = Spring.StiffnessMediumLow
    )
    val dpSpringSpec = spring<androidx.compose.ui.unit.Dp>(
        dampingRatio = 0.8f,
        stiffness = Spring.StiffnessMediumLow
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Stacked Card Deck
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(stackTotalHeight)
                .pointerInput(deck.size) {
                    if (deck.size <= 1) return@pointerInput
                    detectVerticalDragGestures(
                        onDragEnd = {
                            if (dragOffsetPx > swipeThresholdPx) {
                                // Swipe down -> previous / next card smoothly
                                activeIndex = (activeIndex + 1) % deck.size
                            } else if (dragOffsetPx < -swipeThresholdPx) {
                                // Swipe up -> cycle backward
                                activeIndex = (activeIndex - 1 + deck.size) % deck.size
                            }
                            dragOffsetPx = 0f
                        },
                        onDragCancel = { dragOffsetPx = 0f },
                        onVerticalDrag = { change, dragAmount ->
                            if (abs(dragOffsetPx + dragAmount) > 6f) {
                                change.consume()
                            }
                            dragOffsetPx = (dragOffsetPx + dragAmount).coerceIn(-180f, 180f)
                        }
                    )
                }
        ) {
            // Render cards ordered from back (depth = max) to front (depth = 0)
            deck.indices.forEach { index ->
                val depth = (index - activeIndex + deck.size) % deck.size
                val isFront = depth == 0
                val visibleDepth = depth.coerceAtMost(maxPeeking)

                // Back cards peek above the front card (iPhone Wallet feel)
                val targetY = peekStep * (maxPeeking - visibleDepth)
                val animatedY by animateDpAsState(
                    targetValue = targetY,
                    animationSpec = dpSpringSpec,
                    label = "cardOffsetY_$index"
                )
                val targetScale = (1f - visibleDepth * 0.045f).coerceAtLeast(0.84f)
                val animatedScale by animateFloatAsState(
                    targetValue = targetScale,
                    animationSpec = springSpec,
                    label = "cardScale_$index"
                )
                val targetAlpha = if (depth > maxPeeking) 0f else (1f - visibleDepth * 0.08f).coerceAtLeast(0.7f)
                val animatedAlpha by animateFloatAsState(
                    targetValue = targetAlpha,
                    animationSpec = tween(260),
                    label = "cardAlpha_$index"
                )
                val interactiveDragY = if (isFront) (dragOffsetPx * 0.45f).roundToInt() else 0

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(cardHeight)
                        .zIndex((deck.size - depth).toFloat())
                        .offset {
                            IntOffset(
                                x = 0,
                                y = animatedY.roundToPx() + interactiveDragY
                            )
                        }
                        .scale(animatedScale)
                        .alpha(animatedAlpha)
                        .clickable(enabled = !isFront && deck.size > 1) {
                            activeIndex = index
                        }
                ) {
                    when (val item = deck[index]) {
                        is WalletDeckItem.Total -> TotalBalanceDeckCard(
                            totalBalance = item.totalBalance,
                            netFlow = item.netFlow,
                            currency = item.currency,
                            accountCount = item.accountCount,
                            isFront = isFront,
                            hideBalances = hideBalances,
                            onToggleHideBalances = onToggleHideBalances
                        )
                        is WalletDeckItem.AccountCard -> SingleAccountDeckCard(
                            account = item.account,
                            isFront = isFront,
                            hideBalances = hideBalances,
                            onToggleHideBalances = onToggleHideBalances
                        )
                    }
                }
            }
        }

        // Subtle dot/pill indicators
        if (deck.size > 1) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                deck.indices.forEach { index ->
                    val selected = index == activeIndex
                    val pillWidth by animateDpAsState(
                        targetValue = if (selected) 22.dp else 7.dp,
                        animationSpec = dpSpringSpec,
                        label = "dotWidth_$index"
                    )
                    val pillColor by animateColorAsState(
                        targetValue = if (selected) EmeraldPill else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                        animationSpec = tween(200),
                        label = "dotColor_$index"
                    )
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .height(7.dp)
                            .width(pillWidth)
                            .clip(CircleShape)
                            .background(pillColor)
                            .clickable { activeIndex = index }
                    )
                }
            }
        }

        // Quick actions right below the front card
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            WalletActionButton(
                label = stringResource(R.string.expense),
                icon = Icons.Filled.ArrowUpward,
                accentColor = CoralPill,
                onClick = onQuickExpense,
                modifier = Modifier.weight(1f)
            )
            WalletActionButton(
                label = stringResource(R.string.income),
                icon = Icons.Filled.ArrowDownward,
                accentColor = EmeraldPill,
                onClick = onQuickIncome,
                modifier = Modifier.weight(1f)
            )
            WalletActionButton(
                label = stringResource(R.string.transfer),
                icon = Icons.Filled.SwapHoriz,
                accentColor = BluePill,
                onClick = onTransfer,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun TotalBalanceDeckCard(
    totalBalance: Double,
    netFlow: Double,
    currency: String,
    accountCount: Int,
    isFront: Boolean,
    hideBalances: Boolean,
    onToggleHideBalances: () -> Unit,
) {
    val animatedBalance by animateFloatAsState(
        targetValue = totalBalance.toFloat(),
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "totalBalanceAnim"
    )
    Card(
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isFront) 10.dp else 4.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        modifier = Modifier.fillMaxWidth().height(168.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(168.dp)
                .background(Brush.linearGradient(TotalGradient))
        ) {
            // Decorative card motif
            Box(
                modifier = Modifier
                    .size(150.dp)
                    .align(Alignment.TopEnd)
                    .offset(x = 42.dp, y = (-48).dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f))
            )
            Box(
                modifier = Modifier
                    .size(95.dp)
                    .align(Alignment.BottomStart)
                    .offset(x = (-24).dp, y = 32.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.06f))
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.AccountBalanceWallet,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.dashboard_total_balance),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White.copy(alpha = 0.92f)
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color.White.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = stringResource(R.string.dashboard_accounts_count, accountCount),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        IconButton(
                            onClick = onToggleHideBalances,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = if (hideBalances) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = stringResource(
                                    if (hideBalances) R.string.show_balances_cd else R.string.hide_balances_cd
                                ),
                                tint = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = if (hideBalances) "•••••" else formatSignedAmount(animatedBalance.toDouble(), currency),
                    style = MaterialTheme.typography.displaySmall.copy(fontSize = 34.sp),
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val netFlowPrefix = stringResource(R.string.dashboard_net_flow_prefix)
                    Text(
                        text = if (hideBalances) {
                            "$netFlowPrefix •••••"
                        } else {
                            "$netFlowPrefix ${formatSignedAmount(netFlow, currency, forcePlus = true)}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 1
                    )
                    Text(
                        text = stringResource(R.string.dashboard_swipe_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.65f)
                    )
                }
            }
        }
    }
}

@Composable
private fun SingleAccountDeckCard(
    account: Account,
    isFront: Boolean,
    hideBalances: Boolean,
    onToggleHideBalances: () -> Unit,
) {
    val brandStyle = accountBrandStyle(account)
    val animatedBalance by animateFloatAsState(
        targetValue = account.balance.toFloat(),
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "accountBalance_${account.id}"
    )
    Card(
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isFront) 10.dp else 4.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        modifier = Modifier.fillMaxWidth().height(168.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(168.dp)
                .background(Brush.linearGradient(brandStyle.cardGradient))
        ) {
            Box(
                modifier = Modifier
                    .size(135.dp)
                    .align(Alignment.TopEnd)
                    .offset(x = 36.dp, y = (-42).dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f))
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val isEn = LocalizedLabels.isEnglish(LocalContext.current)
                        AccountBadge(
                            account = account,
                            size = 34.dp,
                            cornerRadius = 10.dp,
                            showShadow = false
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = LocalizedLabels.accountName(account.name, isEn),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val isEn = LocalizedLabels.isEnglish(LocalContext.current)
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color.White.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = LocalizedLabels.accountTypeLabel(account.type, isEn),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        bopSubtypeLabel(account, isEn)?.let { subtypeLabel ->
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = brandStyle.accentColor
                            ) {
                                Text(
                                    text = subtypeLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = onToggleHideBalances,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = if (hideBalances) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = stringResource(
                                    if (hideBalances) R.string.show_balances_cd else R.string.hide_balances_cd
                                ),
                                tint = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = if (hideBalances) "•••••" else formatSignedAmount(animatedBalance.toDouble(), account.currency),
                    style = MaterialTheme.typography.displaySmall.copy(fontSize = 32.sp),
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = account.currency.uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                    Text(
                        text = "•••• ${account.id.toString().padStart(4, '0')}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.65f)
                    )
                }
            }
        }
    }
}

@Composable
private fun WalletActionButton(
    label: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp,
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(vertical = 11.dp, horizontal = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.14f))
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(15.dp)
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}
