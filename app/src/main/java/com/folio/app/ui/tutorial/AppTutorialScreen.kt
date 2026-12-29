package com.folio.app.ui.tutorial

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.folio.app.domain.FolioCurrency
import com.folio.app.domain.LkrFormatter
import com.folio.app.ui.motion.FolioHaptics
import com.folio.app.ui.motion.FolioMorphingPolygonBadge
import com.folio.app.ui.motion.FolioMotionTokens
import com.folio.app.ui.motion.LocalFolioMotionConfig
import com.folio.app.ui.motion.folioPressable
import com.folio.app.ui.theme.FolioExpressiveShapes
import com.folio.app.ui.theme.FolioNumericStyles
import com.folio.app.ui.theme.FolioPolygonKind
import com.folio.app.ui.theme.FolioTheme
import kotlinx.coroutines.launch

private const val TUTORIAL_PAGE_COUNT = 5

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AppTutorialScreen(
    currency: FolioCurrency,
    isReplay: Boolean,
    onComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val config = LocalFolioMotionConfig.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(pageCount = { TUTORIAL_PAGE_COUNT })

    BackHandler(enabled = true) {
        when {
            pagerState.currentPage > 0 -> {
                scope.launch {
                    pagerState.animateScrollToPage(pagerState.currentPage - 1)
                }
            }
            isReplay -> onComplete()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        // Top header bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FolioMorphingPolygonBadge(
                    icon = Icons.Rounded.School,
                    contentDescription = null,
                    restShape = FolioPolygonKind.FLOWER,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    size = 36.dp,
                    iconSize = 18.dp
                )
                Column {
                    Text(
                        text = "How Pixel Budget App works",
                        style = MaterialTheme.typography.titleMediumEmphasized,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Step ${pagerState.currentPage + 1} of $TUTORIAL_PAGE_COUNT",
                        style = FolioNumericStyles.microMetric,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            TextButton(
                onClick = {
                    FolioHaptics.tap(view)
                    onComplete()
                },
                shape = CircleShape
            ) {
                Text(
                    text = if (isReplay) "Close" else "Skip",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        // Tutorial pages
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { page ->
            when (page) {
                0 -> TutorialHomePage(currency = currency)
                1 -> TutorialQuickAddPage(currency = currency)
                2 -> TutorialBudgetsPage()
                3 -> TutorialActivitySwipesPage(currency = currency)
                else -> TutorialInsightsHelpPage()
            }
        }

        // Bottom dots + Back/Next CTA
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(TUTORIAL_PAGE_COUNT) { index ->
                    val isCurrent = pagerState.currentPage == index
                    val width by animateDpAsState(
                        targetValue = if (isCurrent) 24.dp else 8.dp,
                        animationSpec = FolioMotionTokens.spatialExpressive(config),
                        label = "tutDotW_$index"
                    )
                    val color by animateColorAsState(
                        targetValue = if (isCurrent) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHighest
                        },
                        animationSpec = FolioMotionTokens.effectsFast(config),
                        label = "tutDotC_$index"
                    )
                    Box(
                        modifier = Modifier
                            .height(8.dp)
                            .width(width)
                            .clip(CircleShape)
                            .background(color)
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (pagerState.currentPage > 0) {
                    TextButton(
                        onClick = {
                            FolioHaptics.tap(view)
                            scope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage - 1)
                            }
                        },
                        shape = CircleShape
                    ) {
                        Text("Back", style = MaterialTheme.typography.labelLarge)
                    }
                }

                val isLast = pagerState.currentPage >= TUTORIAL_PAGE_COUNT - 1
                Button(
                    onClick = {
                        if (!isLast) {
                            FolioHaptics.tap(view)
                            scope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                            }
                        } else {
                            FolioHaptics.confirm(view)
                            onComplete()
                        }
                    },
                    shapes = ButtonDefaults.shapes(
                        shape = CircleShape,
                        pressedShape = MaterialTheme.shapes.small
                    ),
                    contentPadding = ButtonDefaults.ContentPadding
                ) {
                    Text(
                        text = when {
                            !isLast -> "Next"
                            isReplay -> "Done"
                            else -> "Start budgeting"
                        },
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TutorialPageLayout(
    title: String,
    subtitle: String,
    previewContent: @Composable () -> Unit,
    tips: List<TutorialTip>
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineLargeEmphasized,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        previewContent()

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            tips.forEach { tip ->
                TutorialTipRow(tip = tip)
            }
        }
    }
}

private data class TutorialTip(
    val icon: ImageVector,
    val title: String,
    val description: String,
    val accentIdx: Int
)

@Composable
private fun TutorialTipRow(tip: TutorialTip) {
    val semantic = FolioTheme.semantic
    val idx = tip.accentIdx % semantic.categoryContainers.size

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FolioMorphingPolygonBadge(
                icon = tip.icon,
                contentDescription = null,
                restShape = FolioPolygonKind.COOKIE_6,
                containerColor = semantic.categoryContainers[idx],
                contentColor = semantic.onCategoryContainers[idx],
                size = 40.dp,
                iconSize = 18.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tip.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = tip.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun TutorialHomePage(currency: FolioCurrency) {
    val view = LocalView.current
    val semantic = FolioTheme.semantic
    val interaction = remember { MutableInteractionSource() }
    var showSpent by remember { mutableStateOf(false) }

    val capCents = currency.defaultMonthlyBudgetCents
    val spentCents = (capCents * 0.28).toLong().coerceAtLeast(100L)
    val leftCents = (capCents - spentCents).coerceAtLeast(0L)

    TutorialPageLayout(
        title = "Your Home snapshot",
        subtitle = "Everything you need for this month sits cleanly at the top.",
        previewContent = {
            Surface(
                shape = FolioExpressiveShapes.HeroSquircle,
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .folioPressable(interaction, pressedScale = 0.975f)
                    .clip(FolioExpressiveShapes.HeroSquircle)
                    .clickable(
                        interactionSource = interaction,
                        indication = null,
                        role = Role.Button,
                        onClick = {
                            FolioHaptics.tap(view)
                            showSpent = !showSpent
                        }
                    )
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = if (showSpent) "Spent" else "Remaining",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Icon(
                                imageVector = Icons.Rounded.SwapVert,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                        }

                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "Tap card to try",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    AnimatedContent(
                        targetState = showSpent,
                        label = "tutorialHeroFlip"
                    ) { spentMode ->
                        Text(
                            text = LkrFormatter.format(
                                cents = if (spentMode) spentCents else leftCents,
                                currency = currency
                            ),
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    val barColor = semantic.underBudget
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                    ) {
                        val r = size.height / 2f
                        drawRoundRect(trackColor, cornerRadius = CornerRadius(r, r))
                        drawRoundRect(
                            color = barColor,
                            size = Size(size.width * 0.28f, size.height),
                            cornerRadius = CornerRadius(r, r)
                        )
                    }

                    Text(
                        text = if (showSpent) {
                            "Showing total spent · Tap again to switch back"
                        } else {
                            "28% used of ${LkrFormatter.format(capCents, currency = currency)}"
                        },
                        style = FolioNumericStyles.microMetric,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        tips = listOf(
            TutorialTip(
                icon = Icons.Rounded.SwapVert,
                title = "Flip Remaining or Spent",
                description = "Tap the balance card on Home anytime to switch between what is left and what you spent.",
                accentIdx = 1
            ),
            TutorialTip(
                icon = Icons.Rounded.Edit,
                title = "Adjust your monthly limit",
                description = "Tap the budget amount on the balance card or Safe / day to resize your monthly cap.",
                accentIdx = 0
            ),
            TutorialTip(
                icon = Icons.Rounded.CalendarMonth,
                title = "Jump across months & years",
                description = "Tap the month at the top to open a calendar highlighting every active month.",
                accentIdx = 3
            )
        )
    )
}

@Composable
private fun TutorialQuickAddPage(currency: FolioCurrency) {
    val semantic = FolioTheme.semantic
    val sampleAmount = (currency.defaultMonthlyBudgetCents / 45L).coerceAtLeast(100L)

    TutorialPageLayout(
        title = "Log expenses in seconds",
        subtitle = "No long forms. Just enter an amount and tap a category.",
        previewContent = {
            Surface(
                shape = FolioExpressiveShapes.HeroSquircle,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Mock floating dock + glowing + FAB
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = "Home",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Text(
                                    text = "Budgets · Bills · Activity · Insights",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.primary,
                            shadowElevation = 4.dp,
                            modifier = Modifier.size(50.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    }

                    // Sample quick-entry chips
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = semantic.categoryContainers[0]
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Restaurant,
                                    contentDescription = null,
                                    tint = semantic.onCategoryContainers[0],
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Dining",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = semantic.onCategoryContainers[0]
                                )
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ShoppingBag,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = LkrFormatter.format(sampleAmount, currency = currency),
                                    style = FolioNumericStyles.microMetric,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        },
        tips = listOf(
            TutorialTip(
                icon = Icons.Rounded.TouchApp,
                title = "Tap the + button anywhere",
                description = "The floating + button opens a fast number pad with live budget impact before you save.",
                accentIdx = 0
            ),
            TutorialTip(
                icon = Icons.Rounded.CalendarMonth,
                title = "Backdate past purchases",
                description = "Pick Today, Yesterday, or any date from the calendar. Pixel Budget App files it under that month automatically.",
                accentIdx = 1
            ),
            TutorialTip(
                icon = Icons.Rounded.Check,
                title = "Instant Undo safety net",
                description = "Added something by accident? Tap Undo on the confirmation pill right after saving.",
                accentIdx = 2
            )
        )
    )
}

@Composable
private fun TutorialBudgetsPage() {
    val semantic = FolioTheme.semantic

    TutorialPageLayout(
        title = "Color signals & budgets",
        subtitle = "See how each category is doing at a single glance.",
        previewContent = {
            Surface(
                shape = FolioExpressiveShapes.HeroSquircle,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TutorialHealthBarRow(
                        label = "Groceries · On track",
                        percent = "46%",
                        ratio = 0.46f,
                        barColor = semantic.underBudget,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    )
                    TutorialHealthBarRow(
                        label = "Dining · Approaching",
                        percent = "82%",
                        ratio = 0.82f,
                        barColor = semantic.approaching,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    )
                    TutorialHealthBarRow(
                        label = "Transport · Over budget",
                        percent = "108%",
                        ratio = 1f,
                        barColor = semantic.exceeded,
                        trackColor = semantic.exceededContainer
                    )
                }
            }
        },
        tips = listOf(
            TutorialTip(
                icon = Icons.Rounded.Category,
                title = "Create or edit categories",
                description = "In the Budgets tab, tap + or \"Add category\", or tap any card to change its limit, icon, shape, or color.",
                accentIdx = 1
            ),
            TutorialTip(
                icon = Icons.Rounded.AccountBalanceWallet,
                title = "Green, amber & coral cues",
                description = "Bars shift automatically as you approach your alert threshold (customizable in Settings).",
                accentIdx = 0
            ),
            TutorialTip(
                icon = Icons.Rounded.TouchApp,
                title = "Track subscriptions & bills",
                description = "Open the Bills tab to monitor recurring plans, pause unused ones, and log due bills to your budget in one tap.",
                accentIdx = 4
            )
        )
    )
}

@Composable
private fun TutorialHealthBarRow(
    label: String,
    percent: String,
    ratio: Float,
    barColor: Color,
    trackColor: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = percent,
                style = FolioNumericStyles.microMetric,
                color = barColor
            )
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
        ) {
            val r = size.height / 2f
            drawRoundRect(trackColor, cornerRadius = CornerRadius(r, r))
            drawRoundRect(
                color = barColor,
                size = Size(size.width * ratio.coerceIn(0f, 1f), size.height),
                cornerRadius = CornerRadius(r, r)
            )
        }
    }
}

@Composable
private fun TutorialActivitySwipesPage(currency: FolioCurrency) {
    val semantic = FolioTheme.semantic
    val coffeeCents = (currency.defaultMonthlyBudgetCents / 90L).coerceAtLeast(100L)

    TutorialPageLayout(
        title = "Swipes & fast search",
        subtitle = "Clean up or edit entries cleanly in the Activity tab.",
        previewContent = {
            Surface(
                shape = FolioExpressiveShapes.HeroSquircle,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FolioMorphingPolygonBadge(
                                icon = Icons.Rounded.Restaurant,
                                contentDescription = null,
                                restShape = FolioPolygonKind.COOKIE_6,
                                containerColor = semantic.categoryContainers[0],
                                contentColor = semantic.onCategoryContainers[0],
                                size = 40.dp,
                                iconSize = 18.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Coffee & Bakery",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Food & Dining",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "-${LkrFormatter.format(coffeeCents, currency = currency)}",
                                style = FolioNumericStyles.cardAmount,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Swipe right · Edit",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = semantic.exceededContainer,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = null,
                                    tint = semantic.onExceededContainer,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Left · Delete",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = semantic.onExceededContainer
                                )
                            }
                        }
                    }
                }
            }
        },
        tips = listOf(
            TutorialTip(
                icon = Icons.Rounded.SwapHoriz,
                title = "Quick row swipes",
                description = "Swipe any row right (or tap it) to edit details; swipe left to delete with an Undo option.",
                accentIdx = 2
            ),
            TutorialTip(
                icon = Icons.Rounded.Search,
                title = "Search & filter chips",
                description = "Filter your Activity list instantly by merchant, note, or category chip.",
                accentIdx = 3
            )
        )
    )
}

@Composable
private fun TutorialInsightsHelpPage() {
    val semantic = FolioTheme.semantic
    val strokeColor = semantic.sparklineStroke
    val fillTop = semantic.sparklineFillTop

    TutorialPageLayout(
        title = "Charts & Settings help",
        subtitle = "Explore spending patterns and customize Pixel Budget App anytime.",
        previewContent = {
            Surface(
                shape = FolioExpressiveShapes.HeroSquircle,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Canvas(
                        modifier = Modifier
                            .weight(1f)
                            .height(74.dp)
                    ) {
                        val pts = listOf(0.32f, 0.58f, 0.40f, 0.78f, 0.52f, 0.88f, 0.68f)
                        val stepX = size.width / (pts.size - 1)
                        val coords = pts.mapIndexed { idx, v ->
                            Offset(idx * stepX, size.height * (1f - v))
                        }
                        val line = Path().apply {
                            moveTo(coords.first().x, coords.first().y)
                            for (i in 0 until coords.lastIndex) {
                                val p0 = coords[i]
                                val p1 = coords[i + 1]
                                val midX = (p0.x + p1.x) / 2f
                                cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                            }
                        }
                        val fill = Path().apply {
                            addPath(line)
                            lineTo(coords.last().x, size.height)
                            lineTo(coords.first().x, size.height)
                            close()
                        }
                        drawPath(
                            path = fill,
                            brush = Brush.verticalGradient(listOf(fillTop, Color.Transparent))
                        )
                        drawPath(
                            path = line,
                            color = strokeColor,
                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                        val highlight = coords[5]
                        drawCircle(strokeColor.copy(alpha = 0.25f), radius = 8.dp.toPx(), center = highlight)
                        drawCircle(strokeColor, radius = 4.dp.toPx(), center = highlight)
                    }

                    // Mini donut illustration
                    val donutColors = semantic.categoryAccents
                    Canvas(modifier = Modifier.size(68.dp)) {
                        val sw = 11.dp.toPx()
                        val pad = sw / 2f
                        val arcSize = Size(size.width - sw, size.height - sw)
                        val sweeps = listOf(130f, 90f, 70f, 52f)
                        var start = -90f
                        sweeps.forEachIndexed { i, sweep ->
                            drawArc(
                                color = donutColors[i % donutColors.size],
                                startAngle = start,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = Offset(pad, pad),
                                size = arcSize,
                                style = Stroke(width = sw, cap = StrokeCap.Round)
                            )
                            start += sweep + 4.5f
                        }
                    }
                }
            }
        },
        tips = listOf(
            TutorialTip(
                icon = Icons.Rounded.Insights,
                title = "Scrub trends & explore categories",
                description = "In Insights, drag along the Daily trend or tap any category row to jump straight to its entries.",
                accentIdx = 3
            ),
            TutorialTip(
                icon = Icons.Rounded.Settings,
                title = "Replay anytime in Settings",
                description = "Tap the gear icon on any tab and choose Help & support → App tutorial whenever you want a refresher.",
                accentIdx = 1
            ),
            TutorialTip(
                icon = Icons.Rounded.DeleteOutline,
                title = "Switch currency or sample data",
                description = "In Settings you can also pick from 157 world currencies, turn sample demo data on or off, or email support.",
                accentIdx = 4
            )
        )
    )
}
