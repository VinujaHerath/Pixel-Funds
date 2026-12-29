package com.folio.app.ui.budgets

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.folio.app.R
import com.folio.app.domain.BudgetCategory
import com.folio.app.domain.BudgetHealth
import com.folio.app.domain.LkrFormatter
import com.folio.app.domain.MonthlyBudgetSnapshot
import com.folio.app.domain.pluralizeCount
import com.folio.app.ui.components.accentColor
import com.folio.app.ui.components.toImageVector
import com.folio.app.ui.motion.FolioAnimatedProgressBar
import com.folio.app.ui.motion.FolioHaptics
import com.folio.app.ui.motion.FolioMorphingPolygonBadge
import com.folio.app.ui.motion.FolioMotionTokens
import com.folio.app.ui.motion.FolioStaggeredEntrance
import com.folio.app.ui.motion.LocalFolioMotionConfig
import com.folio.app.ui.motion.ProvideFolioEntranceScope
import com.folio.app.ui.motion.folioPressable
import com.folio.app.ui.theme.FolioDisplayFontFamily
import com.folio.app.ui.theme.FolioNumericStyles
import com.folio.app.ui.theme.FolioTheme

@Composable
fun BudgetsScreen(
    snapshot: MonthlyBudgetSnapshot,
    sortedCategories: List<BudgetCategory>,
    canGoPrevious: Boolean,
    canGoNext: Boolean,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onOpenMonthPicker: () -> Unit,
    onEditMonthlyBudget: () -> Unit,
    onEditCategory: (BudgetCategory) -> Unit,
    onCreateCategory: () -> Unit,
    onAddExpenseForCategory: (String) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = FolioTheme.semantic
    val view = LocalView.current
    val overCount = remember(sortedCategories) {
        sortedCategories.count { it.health == BudgetHealth.EXCEEDED }
    }

    ProvideFolioEntranceScope(scopeKey = "budgets_${snapshot.yearMonth}") {
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface),
            contentPadding = PaddingValues(bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Soft Lavender Hero Header with Circular % Used Ring (Docsiv Screen 7)
            item(key = "budgets_hero", contentType = "hero") {
                BudgetsLavenderHero(
                    snapshot = snapshot,
                    canGoPrevious = canGoPrevious,
                    canGoNext = canGoNext,
                    onPreviousMonth = onPreviousMonth,
                    onNextMonth = onNextMonth,
                    onOpenMonthPicker = onOpenMonthPicker,
                    onEditMonthlyBudget = onEditMonthlyBudget,
                    onCreateCategory = onCreateCategory,
                    onOpenSettings = onOpenSettings
                )
            }

            // 2. "By category" header + warning badge + bordered category rows
            item(key = "budgets_list", contentType = "list") {
                FolioStaggeredEntrance(index = 0, itemKey = "budgets_list") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "By category",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            if (overCount > 0) {
                                Surface(
                                    shape = CircleShape,
                                    color = semantic.approachingContainer
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.WarningAmber,
                                            contentDescription = null,
                                            tint = semantic.onApproachingContainer,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "$overCount over",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = semantic.onApproachingContainer
                                        )
                                    }
                                }
                            }
                        }

                        if (sortedCategories.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, semantic.cardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "No categories yet",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Add a category below to set spending limits.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        } else {
                            // Material 3 Expressive connected segmented cards (20dp outer, 6dp inner, 3dp seam)
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                sortedCategories.forEachIndexed { idx, category ->
                                    val rowShape = when {
                                        sortedCategories.size == 1 -> RoundedCornerShape(20.dp)
                                        idx == 0 -> RoundedCornerShape(
                                            topStart = 20.dp,
                                            topEnd = 20.dp,
                                            bottomStart = 6.dp,
                                            bottomEnd = 6.dp
                                        )
                                        idx == sortedCategories.lastIndex -> RoundedCornerShape(
                                            topStart = 6.dp,
                                            topEnd = 6.dp,
                                            bottomStart = 20.dp,
                                            bottomEnd = 20.dp
                                        )
                                        else -> RoundedCornerShape(6.dp)
                                    }
                                    Surface(
                                        shape = rowShape,
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, semantic.cardBorder),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        BudgetCategoryProgressRow(
                                            category = category,
                                            onEdit = { onEditCategory(category) }
                                        )
                                    }
                                }
                            }
                        }

                        // Dashed violet "+ Add a category" button (Docsiv Screen 5)
                        DashedAddCategoryButton(
                            onClick = {
                                FolioHaptics.tap(view)
                                onCreateCategory()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BudgetsLavenderHero(
    snapshot: MonthlyBudgetSnapshot,
    canGoPrevious: Boolean,
    canGoNext: Boolean,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onOpenMonthPicker: () -> Unit,
    onEditMonthlyBudget: () -> Unit,
    onCreateCategory: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val config = LocalFolioMotionConfig.current
    val semantic = FolioTheme.semantic
    val view = LocalView.current

    val settingsInteraction = remember { MutableInteractionSource() }
    val addInteraction = remember { MutableInteractionSource() }
    val monthInteraction = remember { MutableInteractionSource() }
    val editInteraction = remember { MutableInteractionSource() }

    val cdPrev = stringResource(R.string.cd_previous_month)
    val cdNext = stringResource(R.string.cd_next_month)
    val cdSettings = stringResource(R.string.cd_open_settings)

    val animatedRing by animateFloatAsState(
        targetValue = snapshot.spendRatio.coerceIn(0f, 1f),
        animationSpec = FolioMotionTokens.spatialExpressive(config),
        label = "budgetsHeroRing"
    )

    val heroBrush = remember(semantic.heroGradientTop, semantic.heroGradientBottom) {
        Brush.verticalGradient(
            colors = listOf(semantic.heroGradientTop, semantic.heroGradientBottom)
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(heroBrush)
            .statusBarsPadding()
    ) {
        // Top utility bar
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

                    Text(
                        text = "Budgets · ${snapshot.shortMonthDisplay}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = semantic.onHero,
                        maxLines = 1,
                        softWrap = false,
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
                    )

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

            Surface(
                shape = CircleShape,
                color = semantic.heroPillSurface,
                modifier = Modifier
                    .size(40.dp)
                    .folioPressable(addInteraction, pressedScale = 0.93f)
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = addInteraction,
                        indication = null,
                        role = Role.Button,
                        onClick = {
                            FolioHaptics.tap(view)
                            onCreateCategory()
                        }
                    )
                    .semantics { contentDescription = "Add category" }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = semantic.onHero,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }

        // Circular % used ring + Left to spend summary
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Box(
                modifier = Modifier.size(98.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokePx = 9.dp.toPx()
                    drawArc(
                        color = Color.White.copy(alpha = 0.28f),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                    if (animatedRing > 0.005f) {
                        drawArc(
                            color = Color.White,
                            startAngle = -90f,
                            sweepAngle = 360f * animatedRing,
                            useCenter = false,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${snapshot.spendPercent}%",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = FolioDisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum, lnum"
                        ),
                        color = semantic.onHero
                    )
                    Text(
                        text = "used",
                        style = MaterialTheme.typography.labelSmall,
                        color = semantic.onHero.copy(alpha = 0.82f)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .folioPressable(editInteraction, pressedScale = 0.98f)
                    .clickable(
                        interactionSource = editInteraction,
                        indication = null,
                        role = Role.Button,
                        onClick = {
                            FolioHaptics.tap(view)
                            onEditMonthlyBudget()
                        }
                    )
                    .padding(vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = if (snapshot.remainingCents >= 0L) "Left to spend" else "Over budget",
                    style = MaterialTheme.typography.bodySmall,
                    color = semantic.onHero.copy(alpha = 0.82f)
                )

                val remainingDisplay = remember(snapshot.remainingCents, LkrFormatter.activeCurrency) {
                    LkrFormatter.format(snapshot.remainingCents)
                }
                Text(
                    text = remainingDisplay,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = FolioDisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (remainingDisplay.length > 11) 22.sp else 28.sp,
                        fontFeatureSettings = "tnum, lnum"
                    ),
                    color = semantic.onHero,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = "${LkrFormatter.formatCompact(snapshot.totalSpentCents)} of ${LkrFormatter.formatCompact(snapshot.totalBudgetCents)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = semantic.onHero.copy(alpha = 0.88f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                Surface(
                    shape = CircleShape,
                    color = semantic.heroPillSurface
                ) {
                    Text(
                        text = "${pluralizeCount(snapshot.daysRemaining, "day")} left · Tap to edit",
                        style = MaterialTheme.typography.labelSmall,
                        color = semantic.onHero,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp)
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(MaterialTheme.colorScheme.surface)
        )
    }
}

@Composable
private fun BudgetCategoryProgressRow(
    category: BudgetCategory,
    onEdit: () -> Unit
) {
    val semantic = FolioTheme.semantic
    val view = LocalView.current
    val interaction = remember { MutableInteractionSource() }
    val health = category.health
    val accent = health.accentColor()

    val badgeBg = if (health == BudgetHealth.EXCEEDED) {
        semantic.exceededContainer
    } else {
        semantic.categoryContainers[category.accentIndex % semantic.categoryContainers.size]
    }
    val badgeFg = if (health == BudgetHealth.EXCEEDED) {
        semantic.onExceededContainer
    } else {
        semantic.onCategoryContainers[category.accentIndex % semantic.onCategoryContainers.size]
    }

    val barColor = if (health == BudgetHealth.EXCEEDED) {
        semantic.exceeded
    } else {
        semantic.categoryAccents[category.accentIndex % semantic.categoryAccents.size]
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .folioPressable(interaction, pressedScale = 0.985f)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = {
                    FolioHaptics.tap(view)
                    onEdit()
                }
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FolioMorphingPolygonBadge(
            icon = category.iconKey.toImageVector(),
            contentDescription = category.name,
            restShape = category.polygonKind,
            containerColor = badgeBg,
            contentColor = badgeFg,
            size = 40.dp,
            iconSize = 18.dp
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = category.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(8.dp))

                val ratioLabel = remember(category.spentCents, category.limitCents, health, accent, LkrFormatter.activeCurrency) {
                    buildAnnotatedString {
                        withStyle(
                            SpanStyle(
                                color = if (health == BudgetHealth.EXCEEDED) accent else Color.Unspecified,
                                fontWeight = FontWeight.Bold
                            )
                        ) {
                            append(LkrFormatter.formatCompact(category.spentCents))
                        }
                        append(" / ${LkrFormatter.formatCompact(category.limitCents)}")
                    }
                }
                Text(
                    text = ratioLabel,
                    style = FolioNumericStyles.microMetric.copy(fontSize = 13.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            FolioAnimatedProgressBar(
                progress = category.progressRatio,
                indicatorColor = barColor,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                height = 6.dp,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun DashedAddCategoryButton(
    onClick: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val interaction = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .folioPressable(interaction, pressedScale = 0.98f)
            .clip(CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 1.4.dp.toPx()
            drawRoundRect(
                color = primary.copy(alpha = 0.45f),
                style = Stroke(
                    width = strokePx,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                ),
                cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                tint = primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "Add a category",
                style = MaterialTheme.typography.labelLarge,
                color = primary
            )
        }
    }
}
