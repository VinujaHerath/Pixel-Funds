package com.folio.app.ui.insights

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.folio.app.domain.CategoryShareSlice
import com.folio.app.domain.ExpenseTransaction
import com.folio.app.domain.LkrFormatter
import com.folio.app.domain.MonthlyBudgetSnapshot
import com.folio.app.domain.computeCategoryShares
import com.folio.app.domain.computeDailySpendSeries
import com.folio.app.ui.components.AppTabHeader
import com.folio.app.ui.motion.FolioHaptics
import com.folio.app.ui.motion.FolioMotionTokens
import com.folio.app.ui.motion.FolioStaggeredEntrance
import com.folio.app.ui.motion.LocalFolioMotionConfig
import com.folio.app.ui.motion.ProvideFolioEntranceScope
import com.folio.app.ui.motion.folioPressable
import com.folio.app.ui.motion.rememberShouldSkipInitialSweep
import com.folio.app.ui.theme.FolioDisplayFontFamily
import com.folio.app.ui.theme.FolioNumericStyles
import com.folio.app.ui.theme.FolioTheme
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class StatsRangeMode(val label: String) {
    WEEK("Daily"),
    MONTH("Monthly")
}

@Composable
fun InsightsScreen(
    snapshot: MonthlyBudgetSnapshot,
    previousSnapshot: MonthlyBudgetSnapshot?,
    allSnapshots: List<MonthlyBudgetSnapshot>,
    selectedMonthIndex: Int,
    canGoPrevious: Boolean,
    canGoNext: Boolean,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onOpenMonthPicker: () -> Unit,
    onSelectMonthIndex: (Int) -> Unit,
    onFilterActivityCategory: (String) -> Unit,
    onEditTransaction: (categoryId: String, tx: ExpenseTransaction) -> Unit,
    onOpenBudgets: () -> Unit,
    onOpenSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val categoryShares = remember(snapshot) { computeCategoryShares(snapshot) }
    var rangeMode by remember { mutableStateOf(StatsRangeMode.MONTH) }

    ProvideFolioEntranceScope(scopeKey = "insights_${snapshot.yearMonth}") {
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
                .statusBarsPadding(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 12.dp,
                bottom = 112.dp
            ),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item(key = "stats_header", contentType = "header") {
                FolioStaggeredEntrance(index = 0, itemKey = "stats_header") {
                    AppTabHeader(
                        title = "Statistics",
                        monthDisplay = snapshot.shortMonthDisplay,
                        canGoPrevious = canGoPrevious,
                        canGoNext = canGoNext,
                        onPreviousMonth = onPreviousMonth,
                        onNextMonth = onNextMonth,
                        onOpenMonthPicker = onOpenMonthPicker,
                        onOpenSettings = onOpenSettings
                    )
                }
            }

            // Segmented mode pills (Obsidian active pill — Docsiv Screen 6)
            item(key = "stats_segment", contentType = "segment") {
                FolioStaggeredEntrance(index = 1, itemKey = "stats_segment") {
                    StatsModeSegmentedBar(
                        mode = rangeMode,
                        onSelectMode = { rangeMode = it }
                    )
                }
            }

            // Multi-segment Category Donut Chart + 2-column percentage legend (Docsiv Screen 6)
            item(key = "stats_donut", contentType = "donut") {
                FolioStaggeredEntrance(index = 2, itemKey = "stats_donut") {
                    CategoryDonutSection(
                        snapshot = snapshot,
                        slices = categoryShares,
                        onCategoryClick = onFilterActivityCategory
                    )
                }
            }

            // Soft Lavender-Gray Trend Bar Chart Card (Docsiv Screen 6)
            item(key = "stats_bars", contentType = "bars") {
                FolioStaggeredEntrance(index = 3, itemKey = "stats_bars") {
                    BudgetVsSpentBarsCard(
                        mode = rangeMode,
                        snapshot = snapshot,
                        allSnapshots = allSnapshots,
                        selectedMonthIndex = selectedMonthIndex,
                        onSelectMonthIndex = onSelectMonthIndex
                    )
                }
            }
        }
    }
}

@Composable
private fun StatsModeSegmentedBar(
    mode: StatsRangeMode,
    onSelectMode: (StatsRangeMode) -> Unit
) {
    val config = LocalFolioMotionConfig.current
    val semantic = FolioTheme.semantic
    val view = LocalView.current
    val entries = StatsRangeMode.entries
    val selectedIndex = entries.indexOf(mode).coerceAtLeast(0)

    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, semantic.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .height(46.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp)
        ) {
            val slotWidth = maxWidth / entries.size
            val slotWidthPx = with(LocalDensity.current) { slotWidth.toPx() }
            val animatedIdx by animateFloatAsState(
                targetValue = selectedIndex.toFloat(),
                animationSpec = if (config.reducedMotion) {
                    tween(durationMillis = 120)
                } else {
                    spring(dampingRatio = 0.88f, stiffness = 560f)
                },
                label = "statsSegmentSlide"
            )

            // Smooth GPU-translated obsidian sliding pill
            Box(
                modifier = Modifier
                    .width(slotWidth)
                    .fillMaxHeight()
                    .graphicsLayer {
                        translationX = animatedIdx * slotWidthPx
                    }
                    .clip(CircleShape)
                    .background(semantic.obsidianSurface)
            )

            Row(modifier = Modifier.fillMaxSize()) {
                entries.forEach { option ->
                    val isSelected = option == mode
                    val interaction = remember(option) { MutableInteractionSource() }
                    val textColor by animateColorAsState(
                        targetValue = if (isSelected) {
                            semantic.onObsidian
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        animationSpec = FolioMotionTokens.effectsFast(config),
                        label = "statsSegmentText_${option.name}"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .folioPressable(interaction, pressedScale = 0.97f)
                            .clickable(
                                interactionSource = interaction,
                                indication = null,
                                role = Role.Tab,
                                onClick = {
                                    if (!isSelected) {
                                        FolioHaptics.tap(view)
                                        onSelectMode(option)
                                    }
                                }
                            )
                            .semantics { selected = isSelected },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = textColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryDonutSection(
    snapshot: MonthlyBudgetSnapshot,
    slices: List<CategoryShareSlice>,
    onCategoryClick: (String) -> Unit
) {
    val config = LocalFolioMotionConfig.current
    val semantic = FolioTheme.semantic
    val view = LocalView.current
    val skipSweep = rememberShouldSkipInitialSweep()
    val sweepProgress = remember(snapshot.yearMonth) { Animatable(if (skipSweep) 1f else 0f) }

    LaunchedEffect(snapshot.yearMonth, config.reducedMotion) {
        if (config.reducedMotion || skipSweep) {
            sweepProgress.snapTo(1f)
        } else {
            sweepProgress.snapTo(0f)
            sweepProgress.animateTo(1f, FolioMotionTokens.spatialExpressive(config))
        }
    }

    val nonZeroSlices = remember(slices) { slices.filter { it.spentCents > 0L } }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, semantic.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Centered multi-segment category donut ring
            Box(
                modifier = Modifier.size(204.dp),
                contentAlignment = Alignment.Center
            ) {
                val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                val surfaceBg = MaterialTheme.colorScheme.surface
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokePx = 22.dp.toPx()
                    val inset = strokePx / 2f
                    val arcSize = Size(size.width - strokePx, size.height - strokePx)
                    val topLeft = Offset(inset, inset)

                    if (nonZeroSlices.isEmpty()) {
                        drawArc(
                            color = trackColor,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx)
                        )
                    } else {
                        val gapDeg = if (nonZeroSlices.size > 1) 2.5f else 0f
                        var startAngle = -90f
                        val totalProgress = sweepProgress.value

                        nonZeroSlices.forEach { slice ->
                            val sliceSweep = (slice.shareFraction * 360f * totalProgress)
                            val color = semantic.categoryAccents[
                                slice.category.accentIndex % semantic.categoryAccents.size
                            ]
                            if (sliceSweep > gapDeg) {
                                drawArc(
                                    color = color,
                                    startAngle = startAngle + gapDeg / 2f,
                                    sweepAngle = (sliceSweep - gapDeg).coerceAtLeast(1f),
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokePx, cap = StrokeCap.Butt)
                                )
                            }
                            startAngle += sliceSweep
                        }

                        // Thin inner/outer crispness ring
                        drawCircle(
                            color = surfaceBg,
                            radius = (size.minDimension / 2f) - strokePx - 1.dp.toPx()
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 28.dp)
                ) {
                    Text(
                        text = "Spent in ${snapshot.shortMonthDisplay.substringBefore(" ")}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    val spentStr = LkrFormatter.formatCompact(snapshot.totalSpentCents)
                    Text(
                        text = spentStr,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = FolioDisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (spentStr.length > 9) 19.sp else 23.sp,
                            fontFeatureSettings = "tnum, lnum"
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = "of ${LkrFormatter.formatCompact(snapshot.totalBudgetCents)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }

            // 2-column compact percentage legend (Docsiv Screen 6)
            if (nonZeroSlices.isEmpty()) {
                Text(
                    text = "Add expenses to see your category breakdown",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            } else {
                val rows = remember(nonZeroSlices) { nonZeroSlices.chunked(2) }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rows.forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            pair.forEach { slice ->
                                val dotColor = semantic.categoryAccents[
                                    slice.category.accentIndex % semantic.categoryAccents.size
                                ]
                                val interaction = remember(slice.category.id) { MutableInteractionSource() }
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .folioPressable(interaction, pressedScale = 0.97f)
                                        .clickable(
                                            interactionSource = interaction,
                                            indication = null,
                                            role = Role.Button,
                                            onClick = {
                                                FolioHaptics.tap(view)
                                                onCategoryClick(slice.category.id)
                                            }
                                        )
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(9.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(dotColor)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = slice.category.name,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "${slice.sharePercent}%",
                                        style = FolioNumericStyles.microMetric.copy(
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BudgetVsSpentBarsCard(
    mode: StatsRangeMode,
    snapshot: MonthlyBudgetSnapshot,
    allSnapshots: List<MonthlyBudgetSnapshot>,
    selectedMonthIndex: Int,
    onSelectMonthIndex: (Int) -> Unit
) {
    val semantic = FolioTheme.semantic
    val view = LocalView.current

    val budgetBarColor = Color(0xFF9E8CED)
    val spentBarColor = semantic.obsidianSurface

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = semantic.lavenderCardBg,
        border = BorderStroke(1.dp, semantic.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (mode == StatsRangeMode.MONTH) "Budget & spent" else "Recent daily spend",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (mode == StatsRangeMode.MONTH) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LegendDot(color = budgetBarColor, label = "Budget")
                        LegendDot(color = spentBarColor, label = "Spent")
                    }
                }
            }

            if (mode == StatsRangeMode.MONTH) {
                val windowSnapshots = remember(allSnapshots, selectedMonthIndex) {
                    if (allSnapshots.size <= 6) {
                        allSnapshots.mapIndexed { idx, snap -> idx to snap }
                    } else {
                        val end = (selectedMonthIndex + 1).coerceIn(6, allSnapshots.size)
                        val start = (end - 6).coerceAtLeast(0)
                        (start until end).map { idx -> idx to allSnapshots[idx] }
                    }
                }

                val maxVal = remember(windowSnapshots) {
                    windowSnapshots.maxOfOrNull { (_, s) ->
                        maxOf(s.totalBudgetCents, s.totalSpentCents)
                    }?.coerceAtLeast(100L) ?: 100L
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.Bottom
                ) {
                    windowSnapshots.forEach { (origIdx, itemSnap) ->
                        val isSelected = origIdx == selectedMonthIndex
                        val interaction = remember(itemSnap.yearMonth) { MutableInteractionSource() }
                        val budgetFraction = (itemSnap.totalBudgetCents.toFloat() / maxVal.toFloat()).coerceIn(0.08f, 1f)
                        val spentFraction = (itemSnap.totalSpentCents.toFloat() / maxVal.toFloat()).coerceIn(0.08f, 1f)

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .folioPressable(interaction, pressedScale = 0.95f)
                                .clickable(
                                    interactionSource = interaction,
                                    indication = null,
                                    role = Role.Button,
                                    onClick = {
                                        FolioHaptics.tap(view)
                                        onSelectMonthIndex(origIdx)
                                    }
                                )
                                .padding(vertical = 4.dp)
                        ) {
                            Canvas(
                                modifier = Modifier
                                    .width(26.dp)
                                    .height(104.dp)
                            ) {
                                val barW = 10.dp.toPx()
                                val gap = 4.dp.toPx()
                                val startX = (size.width - (barW * 2f + gap)) / 2f
                                val r = CornerRadius(barW / 2f, barW / 2f)

                                val budgetH = size.height * budgetFraction
                                drawRoundRect(
                                    color = if (isSelected) budgetBarColor else budgetBarColor.copy(alpha = 0.55f),
                                    topLeft = Offset(startX, size.height - budgetH),
                                    size = Size(barW, budgetH),
                                    cornerRadius = r
                                )

                                val spentH = size.height * spentFraction
                                drawRoundRect(
                                    color = if (isSelected) spentBarColor else spentBarColor.copy(alpha = 0.55f),
                                    topLeft = Offset(startX + barW + gap, size.height - spentH),
                                    size = Size(barW, spentH),
                                    cornerRadius = r
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                text = itemSnap.shortMonthDisplay.substringBefore(" "),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1
                            )
                        }
                    }
                }
            } else {
                // Recent 7-day pill bar view
                val dailySeries = remember(snapshot) {
                    val all = computeDailySpendSeries(snapshot)
                    if (all.size <= 7) all else all.takeLast(7)
                }
                val maxDay = remember(dailySeries) {
                    dailySeries.maxOfOrNull { it.totalCents }?.coerceAtLeast(100L) ?: 100L
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.Bottom
                ) {
                    dailySeries.forEach { pt ->
                        val frac = (pt.totalCents.toFloat() / maxDay.toFloat()).coerceIn(0.08f, 1f)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom,
                            modifier = Modifier.weight(1f)
                        ) {
                            Canvas(
                                modifier = Modifier
                                    .width(14.dp)
                                    .height(104.dp)
                            ) {
                                val barH = size.height * frac
                                val r = CornerRadius(size.width / 2f, size.width / 2f)
                                drawRoundRect(
                                    color = if (pt.totalCents > 0L) budgetBarColor else budgetBarColor.copy(alpha = 0.25f),
                                    topLeft = Offset(0f, size.height - barH),
                                    size = Size(size.width, barH),
                                    cornerRadius = r
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = pt.date.dayOfMonth.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Friendly summary takeaway sentence (Docsiv Screen 6)
            val summaryText = remember(snapshot, semantic.underBudget, semantic.exceeded, LkrFormatter.activeCurrency) {
                val monthName = snapshot.monthDisplay.substringBefore(" ")
                buildAnnotatedString {
                    if (snapshot.remainingCents >= 0L) {
                        append("You kept ")
                        withStyle(SpanStyle(color = semantic.underBudget, fontWeight = FontWeight.Bold)) {
                            append(LkrFormatter.format(snapshot.remainingCents))
                        }
                        append(" under budget in $monthName so far.")
                    } else {
                        append("Spending is ")
                        withStyle(SpanStyle(color = semantic.exceeded, fontWeight = FontWeight.Bold)) {
                            append(LkrFormatter.format(abs(snapshot.remainingCents)))
                        }
                        append(" over budget in $monthName.")
                    }
                }
            }

            Text(
                text = summaryText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
