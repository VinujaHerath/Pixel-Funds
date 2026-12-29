package com.folio.app.ui.dashboard

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.folio.app.R
import com.folio.app.data.SampleBudgetRepository
import com.folio.app.domain.LkrFormatter
import com.folio.app.domain.MonthlyBudgetSnapshot
import com.folio.app.domain.pluralizeCount
import com.folio.app.ui.motion.FolioHaptics
import com.folio.app.ui.motion.FolioMotionTokens
import com.folio.app.ui.motion.FolioRollingCurrencyText
import com.folio.app.ui.motion.LocalFolioMotionConfig
import com.folio.app.ui.motion.folioPressable
import com.folio.app.ui.theme.FolioDisplayFontFamily
import com.folio.app.ui.theme.FolioNumericStyles
import com.folio.app.ui.theme.FolioTheme
import com.folio.app.ui.theme.FolioThemeMode

/**
 * Full-bleed Soft Lavender hero header matching the Docsiv Overview screen:
 * frosted avatar/settings button, centered month selector pill, bills alert button,
 * centered large balance with subtle decimal hierarchy, frosted pace pill, and a
 * curved overlapping white sheet cap at the bottom.
 */
@Composable
fun HeroBalanceCard(
    snapshot: MonthlyBudgetSnapshot,
    walletTotalCents: Long? = null,
    canGoPrevious: Boolean = true,
    canGoNext: Boolean = false,
    hasDueBills: Boolean = false,
    onPreviousMonth: () -> Unit = {},
    onNextMonth: () -> Unit = {},
    onOpenMonthPicker: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenBills: () -> Unit = {},
    onEditBudgetClick: () -> Unit = {},
    onHealthBadgeClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val config = LocalFolioMotionConfig.current
    val semantic = FolioTheme.semantic
    val view = LocalView.current

    val cdPrev = stringResource(R.string.cd_previous_month)
    val cdNext = stringResource(R.string.cd_next_month)
    val cdSettings = stringResource(R.string.cd_open_settings)
    val cdMonthPicker = stringResource(R.string.cd_open_month_picker)

    // 0 = Wallet total (when wallets have balance) or Left to spend, 1 = Budget left / Wallet total, 2 = Spent this month
    var balanceMode by remember(walletTotalCents != null) {
        mutableStateOf(if (walletTotalCents != null && walletTotalCents != 0L) 0 else 1)
    }

    val balanceInteraction = remember { MutableInteractionSource() }
    val monthInteraction = remember { MutableInteractionSource() }
    val paceInteraction = remember { MutableInteractionSource() }
    val settingsInteraction = remember { MutableInteractionSource() }
    val billsInteraction = remember { MutableInteractionSource() }

    val heroBrush = remember(semantic.heroGradientTop, semantic.heroGradientBottom) {
        Brush.verticalGradient(
            colors = listOf(
                semantic.heroGradientTop,
                semantic.heroGradientBottom
            )
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(heroBrush)
            .statusBarsPadding()
    ) {
        // 1. Top utility bar: Settings avatar | Frosted Month Pill | Bills button with alert dot
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = semantic.heroPillSurface,
                border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.42f)),
                modifier = Modifier
                    .size(40.dp)
                    .folioPressable(settingsInteraction, pressedScale = 0.93f)
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = settingsInteraction,
                        indication = null,
                        role = Role.Button,
                        onClick = {
                            FolioHaptics.tap(view)
                            onOpenSettings()
                        }
                    )
                    .semantics { contentDescription = cdSettings }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = semantic.onHero,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Frosted month selector pill with quick prev/next chevrons + calendar picker tap
            Surface(
                shape = CircleShape,
                color = semantic.heroPillSurface,
                modifier = Modifier.height(38.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 4.dp)
                ) {
                    IconButton(
                        onClick = {
                            FolioHaptics.tap(view)
                            onPreviousMonth()
                        },
                        enabled = canGoPrevious,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = cdPrev,
                            tint = if (canGoPrevious) semantic.onHero else semantic.onHero.copy(alpha = 0.35f),
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier
                            .clip(CircleShape)
                            .folioPressable(monthInteraction, pressedScale = 0.96f)
                            .clickable(
                                interactionSource = monthInteraction,
                                indication = null,
                                role = Role.Button,
                                onClick = {
                                    FolioHaptics.tap(view)
                                    onOpenMonthPicker()
                                }
                            )
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                            .semantics { contentDescription = cdMonthPicker }
                    ) {
                        AnimatedContent(
                            targetState = snapshot.monthDisplay,
                            transitionSpec = {
                                fadeIn(FolioMotionTokens.effectsFast(config))
                                    .togetherWith(fadeOut(FolioMotionTokens.effectsFast(config)))
                            },
                            label = "heroMonthPill"
                        ) { label ->
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = semantic.onHero,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = null,
                            tint = semantic.onHero.copy(alpha = 0.85f),
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            FolioHaptics.tap(view)
                            onNextMonth()
                        },
                        enabled = canGoNext,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = cdNext,
                            tint = if (canGoNext) semantic.onHero else semantic.onHero.copy(alpha = 0.35f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Bills & subscriptions quick button with unread coral indicator dot
            Box(modifier = Modifier.size(40.dp)) {
                Surface(
                    shape = CircleShape,
                    color = semantic.heroPillSurface,
                    modifier = Modifier
                        .size(40.dp)
                        .folioPressable(billsInteraction, pressedScale = 0.93f)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = billsInteraction,
                            indication = null,
                            role = Role.Button,
                            onClick = {
                                FolioHaptics.tap(view)
                                onOpenBills()
                            }
                        )
                        .semantics { contentDescription = "Open bills and subscriptions" }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.EventRepeat,
                            contentDescription = null,
                            tint = semantic.onHero,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                if (hasDueBills) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 3.dp, end = 3.dp)
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFE0533F))
                    )
                }
            }
        }

        // 2. Centered balance hero
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AnimatedContent(
                targetState = balanceMode,
                transitionSpec = {
                    fadeIn(FolioMotionTokens.effectsFast(config))
                        .togetherWith(fadeOut(FolioMotionTokens.effectsFast(config)))
                },
                label = "heroBalanceCaption"
            ) { mode ->
                val caption = when {
                    mode == 0 && walletTotalCents != null -> "Total wallet balance"
                    mode == 2 -> "Spent this month"
                    snapshot.remainingCents >= 0L -> "Left to spend"
                    else -> "Over monthly budget"
                }
                Text(
                    text = caption,
                    style = MaterialTheme.typography.bodyMedium,
                    color = semantic.onHero.copy(alpha = 0.84f),
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            val displayedCents = when {
                balanceMode == 0 && walletTotalCents != null -> walletTotalCents
                balanceMode == 2 -> snapshot.totalSpentCents
                else -> snapshot.remainingCents
            }

            // M3 Expressive rolling odometer digits directly inside the Soft Lavender hero
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .folioPressable(balanceInteraction, pressedScale = 0.97f)
                    .clickable(
                        interactionSource = balanceInteraction,
                        indication = null,
                        role = Role.Button,
                        onClick = {
                            FolioHaptics.tap(view)
                            balanceMode = if (walletTotalCents != null) {
                                (balanceMode + 1) % 3
                            } else {
                                if (balanceMode == 1) 2 else 1
                            }
                        }
                    )
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                FolioRollingCurrencyText(
                    amountCents = displayedCents,
                    textColor = semantic.onHero,
                    prefixColor = semantic.onHeroMuted,
                    baseStyle = FolioNumericStyles.heroBalance.copy(
                        fontSize = 42.sp,
                        lineHeight = 48.sp
                    ),
                    prefixStyle = FolioNumericStyles.heroCurrencyPrefix.copy(
                        fontSize = 20.sp
                    )
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Frosted translucent pace pill with M3 Expressive press corner morph
            val isPacePressed by paceInteraction.collectIsPressedAsState()
            val paceCorner by animateDpAsState(
                targetValue = if (isPacePressed && !config.reducedMotion) 11.dp else 20.dp,
                animationSpec = FolioMotionTokens.spatialSnappy(config),
                label = "heroPaceCorner"
            )
            val paceShape = RoundedCornerShape(paceCorner)
            Surface(
                shape = paceShape,
                color = semantic.heroPillSurface,
                modifier = Modifier
                    .folioPressable(paceInteraction, pressedScale = 0.96f)
                    .clip(paceShape)
                    .clickable(
                        interactionSource = paceInteraction,
                        indication = null,
                        role = Role.Button,
                        onClick = {
                            FolioHaptics.tap(view)
                            onEditBudgetClick()
                        }
                    )
            ) {
                val paceText = if (snapshot.remainingCents >= 0L) {
                    "Safe ${LkrFormatter.formatCompact(snapshot.safeDailySpendCents)}/day · ${pluralizeCount(snapshot.daysRemaining, "day")} left"
                } else {
                    "${LkrFormatter.formatCompact(-snapshot.remainingCents)} over · Tap to adjust budget"
                }
                Text(
                    text = paceText,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Medium
                    ),
                    color = semantic.onHero,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 3. Curved overlapping white sheet cap (creates seamless rounded transition into page body)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp)
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(MaterialTheme.colorScheme.surface)
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun HeroBalanceCardLightPreview() {
    val snapshot = SampleBudgetRepository().snapshots.value.last()
    FolioTheme(themeMode = FolioThemeMode.LIGHT) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            HeroBalanceCard(
                snapshot = snapshot,
                hasDueBills = true
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HeroBalanceCardDarkPreview() {
    val snapshot = SampleBudgetRepository().snapshots.value[1]
    FolioTheme(themeMode = FolioThemeMode.DARK) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            HeroBalanceCard(
                snapshot = snapshot,
                hasDueBills = true
            )
        }
    }
}
