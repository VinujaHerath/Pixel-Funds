package com.folio.app.ui.dashboard

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.folio.app.data.SampleBudgetRepository
import com.folio.app.domain.BudgetCategory
import com.folio.app.domain.ExpenseTransaction
import com.folio.app.domain.FolioCurrency
import com.folio.app.domain.LkrFormatter
import com.folio.app.domain.MonthlyBudgetSnapshot
import com.folio.app.domain.RecurringSummary
import com.folio.app.domain.WalletAccount
import com.folio.app.domain.WalletAccountBalance
import com.folio.app.domain.computeRecurringSummary
import com.folio.app.ui.motion.FolioHaptics
import com.folio.app.ui.motion.FolioMorphingPolygonBadge
import com.folio.app.ui.motion.FolioMotionTokens
import com.folio.app.ui.motion.FolioStaggeredEntrance
import com.folio.app.ui.motion.LocalFolioMotionConfig
import com.folio.app.ui.motion.ProvideFolioEntranceScope
import com.folio.app.ui.motion.folioPressable
import com.folio.app.ui.theme.FolioNumericStyles
import com.folio.app.ui.theme.FolioPolygonKind
import com.folio.app.ui.theme.FolioTheme
import com.folio.app.ui.theme.FolioThemeMode
import kotlin.math.roundToInt

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun DashboardScreen(
    uiState: DashboardUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onOpenMonthPicker: () -> Unit,
    onEditMonthlyBudget: () -> Unit,
    onOpenCategory: (String) -> Unit,
    onCloseCategory: () -> Unit,
    onViewAllBudgets: () -> Unit,
    onOpenRecurring: () -> Unit = {},
    onOpenInsights: () -> Unit,
    onOpenSettings: () -> Unit,
    onAddCategoryExpense: (String) -> Unit,
    onEditCategoryLimit: (BudgetCategory) -> Unit,
    onEditTransaction: (String, ExpenseTransaction) -> Unit,
    onOpenEditAccount: (WalletAccount) -> Unit = {},
    onOpenCreateAccount: () -> Unit = {},
    onOpenTutorial: () -> Unit = {},
    onDismissTutorial: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val config = LocalFolioMotionConfig.current
    val view = LocalView.current
    val listState: LazyListState = rememberLazyListState()
    var showAllCategories by remember(uiState.snapshot.yearMonth) { mutableStateOf(false) }

    val visibleCategories = remember(uiState.sortedCategories, showAllCategories) {
        if (showAllCategories || uiState.sortedCategories.size <= 3) {
            uiState.sortedCategories
        } else {
            uiState.sortedCategories.take(3)
        }
    }

    SharedTransitionLayout(modifier = modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = uiState.expandedCategory,
            contentKey = { it?.id ?: "dashboard_list" },
            transitionSpec = {
                fadeIn(FolioMotionTokens.effectsDefault(config))
                    .togetherWith(fadeOut(FolioMotionTokens.effectsFast(config)))
            },
            modifier = Modifier.fillMaxSize(),
            label = "dashboardCategoryTransition"
        ) { expandedCategory ->
            if (expandedCategory != null) {
                CategoryDetailOverlay(
                    category = expandedCategory,
                    sharedTransitionScope = this@SharedTransitionLayout,
                    animatedVisibilityScope = this,
                    onClose = onCloseCategory,
                    onAddExpense = onAddCategoryExpense,
                    onEditCategoryLimit = onEditCategoryLimit,
                    onEditTransaction = { tx -> onEditTransaction(expandedCategory.id, tx) }
                )
            } else {
                ProvideFolioEntranceScope(scopeKey = "dashboard_${uiState.snapshot.yearMonth}") {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.surface),
                        contentPadding = PaddingValues(bottom = 112.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // 1. Full-bleed Soft Lavender Hero Header with curved white overlap cap
                        item(key = "lavender_hero", contentType = "hero") {
                            HeroBalanceCard(
                                snapshot = uiState.snapshot,
                                walletTotalCents = if (uiState.walletSummary.activeBalances.isNotEmpty()) {
                                    uiState.walletSummary.totalBalanceCents
                                } else {
                                    null
                                },
                                canGoPrevious = uiState.canGoPrevious,
                                canGoNext = uiState.canGoNext,
                                hasDueBills = uiState.recurringSummary.remainingDueThisMonthCents > 0L,
                                onPreviousMonth = onPreviousMonth,
                                onNextMonth = onNextMonth,
                                onOpenMonthPicker = onOpenMonthPicker,
                                onOpenSettings = onOpenSettings,
                                onOpenBills = onOpenRecurring,
                                onEditBudgetClick = onEditMonthlyBudget,
                                onHealthBadgeClick = onOpenInsights
                            )
                        }

                        // 2. "Your money" header + Sky Blue Budget & Soft Peach Expenses tiles
                        item(key = "your_money", contentType = "money_tiles") {
                            FolioStaggeredEntrance(index = 0, itemKey = "your_money") {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    YourMoneyHeader(onDetailsClick = onOpenInsights)

                                    YourMoneyTilesRow(
                                        snapshot = uiState.snapshot,
                                        onBudgetClick = onEditMonthlyBudget,
                                        onExpensesClick = onViewAllBudgets
                                    )
                                }
                            }
                        }

                        // 2b. Compact Wallets / Accounts strip (Cash, Main Card, + Add)
                        if (uiState.walletSummary.activeBalances.isNotEmpty()) {
                            item(key = "wallets_strip", contentType = "wallets") {
                                WalletsHorizontalStrip(
                                    balances = uiState.walletSummary.activeBalances,
                                    onAccountClick = onOpenEditAccount,
                                    onAddAccountClick = onOpenCreateAccount
                                )
                            }
                        }

                        // 3. Dark Obsidian Insight Pill Banner
                        item(key = "insight_pill", contentType = "insight_pill") {
                            FolioStaggeredEntrance(index = 1, itemKey = "insight_pill") {
                                DarkInsightBannerPill(
                                    onClick = onOpenInsights,
                                    modifier = Modifier.padding(horizontal = 20.dp)
                                )
                            }
                        }

                        // 3b. Quiet, dismissible opt-in Quick Tour card
                        if (!uiState.hasCompletedTutorial) {
                            item(key = "quick_tour_card", contentType = "quick_tour") {
                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, FolioTheme.semantic.cardBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.secondaryContainer,
                                            modifier = Modifier.size(38.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.School,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                            }
                                        }

                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = "New to Pixel Budget App?",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "Take a 1-minute interactive tour",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }

                                        TextButton(
                                            onClick = {
                                                FolioHaptics.tap(view)
                                                onOpenTutorial()
                                            },
                                            shape = CircleShape
                                        ) {
                                            Text(
                                                text = "Start tour",
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                        }

                                        IconButton(
                                            onClick = {
                                                FolioHaptics.tap(view)
                                                onDismissTutorial()
                                            },
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Dismiss tour card",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // 4. Outlined Monthly Bills & Subscriptions Card with Circular Progress Ring
                        item(key = "bills_ring_card", contentType = "bills_card") {
                            FolioStaggeredEntrance(index = 2, itemKey = "bills_ring_card") {
                                OutlinedBillsProgressCard(
                                    summary = uiState.recurringSummary,
                                    onClick = onOpenRecurring,
                                    modifier = Modifier.padding(horizontal = 20.dp)
                                )
                            }
                        }

                        // 5. Outlined Category Budget Cards
                        item(key = "categories_section", contentType = "categories") {
                            FolioStaggeredEntrance(index = 3, itemKey = "categories_section") {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CategoryBreakdownHeader(onViewAllClick = onViewAllBudgets)

                                    CategoryBreakdownCardGroup(
                                        categories = visibleCategories,
                                        totalMonthSpentCents = uiState.snapshot.totalSpentCents,
                                        sharedTransitionScope = this@SharedTransitionLayout,
                                        animatedVisibilityScope = this@AnimatedContent,
                                        onCategoryClick = onOpenCategory
                                    )

                                    if (uiState.sortedCategories.size > 3) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            TextButton(
                                                onClick = {
                                                    FolioHaptics.tap(view)
                                                    showAllCategories = !showAllCategories
                                                },
                                                shape = CircleShape
                                            ) {
                                                Text(
                                                    text = if (showAllCategories) {
                                                        "Show less"
                                                    } else {
                                                        "Show all ${uiState.sortedCategories.size} categories"
                                                    },
                                                    style = MaterialTheme.typography.labelLarge
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun YourMoneyHeader(
    onDetailsClick: () -> Unit
) {
    val view = LocalView.current
    val semantic = FolioTheme.semantic
    val interaction = remember { MutableInteractionSource() }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Your money",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )

        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, semantic.cardBorder),
            modifier = Modifier
                .folioPressable(interaction, pressedScale = 0.95f)
                .clip(CircleShape)
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    role = Role.Button,
                    onClick = {
                        FolioHaptics.tap(view)
                        onDetailsClick()
                    }
                )
        ) {
            Row(
                modifier = Modifier.padding(start = 12.dp, end = 8.dp, top = 5.dp, bottom = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Details",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

@Composable
private fun YourMoneyTilesRow(
    snapshot: MonthlyBudgetSnapshot,
    onBudgetClick: () -> Unit,
    onExpensesClick: () -> Unit
) {
    val semantic = FolioTheme.semantic

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val hasIncome = snapshot.totalIncomeCents > 0L
        PastelMoneyTile(
            label = if (hasIncome) "Income" else "Budget",
            amountCents = if (hasIncome) snapshot.totalIncomeCents else snapshot.totalBudgetCents,
            icon = Icons.Outlined.AccountBalanceWallet,
            tileBackground = semantic.incomeTileBg,
            iconTint = semantic.incomeTileIcon,
            onClick = onBudgetClick,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        )

        PastelMoneyTile(
            label = "Expenses",
            amountCents = snapshot.totalSpentCents,
            icon = Icons.Outlined.ShoppingBag,
            tileBackground = semantic.expenseTileBg,
            iconTint = semantic.expenseTileIcon,
            onClick = onExpensesClick,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        )
    }
}

@Composable
private fun PastelMoneyTile(
    label: String,
    amountCents: Long,
    icon: ImageVector,
    tileBackground: Color,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val config = LocalFolioMotionConfig.current
    val semantic = FolioTheme.semantic
    val interaction = remember { MutableInteractionSource() }
    val isPressed by interaction.collectIsPressedAsState()

    val tileCorner by animateDpAsState(
        targetValue = if (isPressed && !config.reducedMotion) 14.dp else 22.dp,
        animationSpec = FolioMotionTokens.spatialSnappy(config),
        label = "moneyTileMorph_$label"
    )
    val tileShape = RoundedCornerShape(tileCorner)

    val rawAmount = remember(amountCents, LkrFormatter.activeCurrency) {
        LkrFormatter.format(amountCents)
    }
    val (displayAmount, amountSize) = remember(rawAmount, amountCents) {
        when {
            rawAmount.length <= 9 -> rawAmount to 20.sp
            rawAmount.length <= 12 -> rawAmount to 17.sp
            else -> LkrFormatter.formatCompact(amountCents) to 19.sp
        }
    }

    Surface(
        shape = tileShape,
        color = tileBackground,
        border = BorderStroke(1.dp, iconTint.copy(alpha = if (semantic.isDark) 0.16f else 0.12f)),
        modifier = modifier
            .heightIn(min = 118.dp)
            .folioPressable(interaction, pressedScale = 0.97f)
            .clip(tileShape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = {
                    FolioHaptics.tap(view)
                    onClick()
                }
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(
                        if (semantic.isDark) Color.White.copy(alpha = 0.12f) else Color.White
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(19.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = displayAmount,
                    style = FolioNumericStyles.bentoMetric.copy(
                        fontSize = amountSize,
                        lineHeight = (amountSize.value + 4f).sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun WalletsHorizontalStrip(
    balances: List<WalletAccountBalance>,
    onAccountClick: (WalletAccount) -> Unit,
    onAddAccountClick: () -> Unit
) {
    val semantic = FolioTheme.semantic
    val view = LocalView.current

    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items(balances, key = { it.account.id }) { bal ->
            val interaction = remember(bal.account.id) { MutableInteractionSource() }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, semantic.cardBorder),
                modifier = Modifier
                    .folioPressable(interaction, pressedScale = 0.96f)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(
                        interactionSource = interaction,
                        indication = null,
                        role = Role.Button,
                        onClick = {
                            FolioHaptics.tap(view)
                            onAccountClick(bal.account)
                        }
                    )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(semantic.lavenderCardBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccountBalanceWallet,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = bal.account.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                        Text(
                            text = LkrFormatter.formatCompact(bal.currentBalanceCents),
                            style = FolioNumericStyles.cardAmount.copy(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        item(key = "add_wallet_chip") {
            val addInteraction = remember { MutableInteractionSource() }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, semantic.cardBorder),
                modifier = Modifier
                    .folioPressable(addInteraction, pressedScale = 0.95f)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(
                        interactionSource = addInteraction,
                        indication = null,
                        role = Role.Button,
                        onClick = {
                            FolioHaptics.tap(view)
                            onAddAccountClick()
                        }
                    )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 15.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Add wallet",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Wallet",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun DarkInsightBannerPill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val config = LocalFolioMotionConfig.current
    val semantic = FolioTheme.semantic
    val interaction = remember { MutableInteractionSource() }
    val isPressed by interaction.collectIsPressedAsState()
    val bannerCorner by animateDpAsState(
        targetValue = if (isPressed && !config.reducedMotion) 14.dp else 26.dp,
        animationSpec = FolioMotionTokens.spatialSnappy(config),
        label = "insightBannerMorph"
    )
    val bannerShape = RoundedCornerShape(bannerCorner)

    Surface(
        shape = bannerShape,
        color = semantic.obsidianSurface,
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .folioPressable(interaction, pressedScale = 0.98f)
            .clip(bannerShape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = {
                    FolioHaptics.tap(view)
                    onClick()
                }
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = semantic.onObsidian,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Your insight is ready",
                    style = MaterialTheme.typography.labelLarge,
                    color = semantic.onObsidian,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Open",
                    style = MaterialTheme.typography.labelMedium,
                    color = semantic.onObsidian.copy(alpha = 0.8f)
                )
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = semantic.onObsidian.copy(alpha = 0.8f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun OutlinedBillsProgressCard(
    summary: RecurringSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val semantic = FolioTheme.semantic
    val config = LocalFolioMotionConfig.current
    val interaction = remember { MutableInteractionSource() }

    val paidRatio = remember(summary.paidThisMonthCount, summary.activeCount) {
        if (summary.activeCount > 0) {
            (summary.paidThisMonthCount.toFloat() / summary.activeCount.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
    }
    val paidPercent = (paidRatio * 100f).roundToInt()

    val animatedProgress by animateFloatAsState(
        targetValue = paidRatio,
        animationSpec = FolioMotionTokens.spatialExpressive(config),
        label = "billsCardRing"
    )

    val ringColor = if (summary.remainingDueThisMonthCents > 0L) {
        semantic.expenseTileIcon
    } else {
        semantic.underBudget
    }

    val isBillsPressed by interaction.collectIsPressedAsState()
    val billsCorner by animateDpAsState(
        targetValue = if (isBillsPressed && !config.reducedMotion) 14.dp else 20.dp,
        animationSpec = FolioMotionTokens.spatialSnappy(config),
        label = "billsCardMorph"
    )
    val billsShape = RoundedCornerShape(billsCorner)

    Surface(
        shape = billsShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, semantic.cardBorder),
        modifier = modifier
            .fillMaxWidth()
            .folioPressable(interaction, pressedScale = 0.985f)
            .clip(billsShape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = {
                    FolioHaptics.tap(view)
                    onClick()
                }
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FolioMorphingPolygonBadge(
                icon = Icons.Rounded.EventRepeat,
                contentDescription = null,
                restShape = FolioPolygonKind.COOKIE_6,
                containerColor = semantic.expenseTileBg,
                contentColor = semantic.expenseTileIcon,
                size = 44.dp,
                iconSize = 20.dp
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Monthly bills",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                val subtitle = when {
                    summary.activeCount == 0 -> "Track subscriptions & rent"
                    summary.nextUpcoming != null -> {
                        "${LkrFormatter.formatCompact(summary.monthlyTotalCents)}/mo · Next: ${summary.nextUpcoming.item.name}"
                    }
                    else -> "${LkrFormatter.formatCompact(summary.monthlyTotalCents)}/mo · All paid"
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Circular progress ring matching the Docsiv goal/bills card
            Box(
                modifier = Modifier.size(48.dp),
                contentAlignment = Alignment.Center
            ) {
                val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokePx = 4.dp.toPx()
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                    if (animatedProgress > 0.005f) {
                        drawArc(
                            color = ringColor,
                            startAngle = -90f,
                            sweepAngle = 360f * animatedProgress,
                            useCenter = false,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                    }
                }
                Text(
                    text = if (summary.activeCount > 0) "$paidPercent%" else "0%",
                    style = FolioNumericStyles.microMetric.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Preview(showBackground = true, heightDp = 920)
@Composable
private fun DashboardScreenLightPreview() {
    val repo = SampleBudgetRepository()
    val all = repo.snapshots.value
    val snap = all.last()
    val recurring = repo.recurringItems.value
    val state = DashboardUiState(
        snapshot = snap,
        allSnapshots = all,
        previousMonthSnapshot = all[1],
        selectedMonthIndex = 2,
        monthCount = 3,
        canGoPrevious = true,
        canGoNext = false,
        expandedCategory = null,
        sortedCategories = snap.categories.sortedByDescending { it.progressRatio },
        themeMode = FolioThemeMode.LIGHT,
        dynamicColorEnabled = false,
        currency = FolioCurrency.LKR,
        hasCompletedOnboarding = true,
        hasCompletedTutorial = true,
        isTutorialOpen = false,
        isSampleDataLoaded = true,
        hapticsEnabled = true,
        reducedMotionEnabled = false,
        warningThresholdPercent = 75,
        isExpenseSheetOpen = false,
        preselectedCategoryId = null,
        editingExpense = null,
        isMonthlyBudgetSheetOpen = false,
        isMonthPickerOpen = false,
        isSettingsOpen = false,
        isCurrencyPickerOpen = false,
        editingCategoryBudget = null,
        isCreatingCategory = false,
        recurringItems = recurring,
        recurringSummary = computeRecurringSummary(recurring, snap),
        editingRecurringItem = null,
        isCreatingRecurring = false,
        bannerFeedback = null
    )
    FolioTheme(themeMode = FolioThemeMode.LIGHT) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            DashboardScreen(
                uiState = state,
                onPreviousMonth = {},
                onNextMonth = {},
                onOpenMonthPicker = {},
                onEditMonthlyBudget = {},
                onOpenCategory = {},
                onCloseCategory = {},
                onViewAllBudgets = {},
                onOpenRecurring = {},
                onOpenInsights = {},
                onOpenSettings = {},
                onAddCategoryExpense = {},
                onEditCategoryLimit = {},
                onEditTransaction = { _, _ -> }
            )
        }
    }
}
