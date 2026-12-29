package com.folio.app.ui.recurring

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.folio.app.R
import com.folio.app.domain.BudgetCategory
import com.folio.app.domain.LkrFormatter
import com.folio.app.domain.MonthlyBudgetSnapshot
import com.folio.app.domain.RecurringExpense
import com.folio.app.domain.RecurringKind
import com.folio.app.domain.RecurringSummary
import com.folio.app.domain.formatDueRelativeLabel
import com.folio.app.ui.components.toImageVector
import com.folio.app.ui.motion.FolioHaptics
import com.folio.app.ui.motion.FolioMorphingPolygonBadge
import com.folio.app.ui.motion.FolioMotionTokens
import com.folio.app.ui.motion.FolioStaggeredEntrance
import com.folio.app.ui.motion.LocalFolioMotionConfig
import com.folio.app.ui.motion.ProvideFolioEntranceScope
import com.folio.app.ui.motion.folioPressable
import com.folio.app.ui.theme.FolioDisplayFontFamily
import com.folio.app.ui.theme.FolioNumericStyles
import com.folio.app.ui.theme.FolioPolygonKind
import com.folio.app.ui.theme.FolioTheme
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

private data class RecurringRowState(
    val item: RecurringExpense,
    val dueDate: LocalDate,
    val daysUntilDue: Int,
    val isPaidThisMonth: Boolean,
    val isOverdue: Boolean,
    val isDueSoon: Boolean
)

private enum class RecurringFilterTab(val label: String) {
    ALL("All"),
    SUBSCRIPTIONS("Subscriptions"),
    BILLS("Bills"),
    PAUSED("Paused")
}

@Composable
fun RecurringScreen(
    snapshot: MonthlyBudgetSnapshot,
    recurringItems: List<RecurringExpense>,
    summary: RecurringSummary,
    canGoPrevious: Boolean,
    canGoNext: Boolean,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onOpenMonthPicker: () -> Unit,
    onCreateRecurring: () -> Unit,
    onEditRecurring: (RecurringExpense) -> Unit,
    onLogRecurringNow: (String) -> Unit,
    onUnmarkRecurringPaid: (String) -> Unit,
    onToggleRecurringActive: (String) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val semantic = FolioTheme.semantic
    var activeFilter by remember { mutableStateOf(RecurringFilterTab.ALL) }
    var showAnnualTotal by remember { mutableStateOf(false) }

    val categoriesById = remember(snapshot.categories) {
        snapshot.categories.associateBy { it.id }
    }

    val activeRowStates = remember(recurringItems, snapshot.yearMonth, snapshot.dayOfMonth, snapshot.daysInMonth) {
        val refDate = snapshot.yearMonth.atDay(snapshot.dayOfMonth.coerceIn(1, snapshot.daysInMonth))
        recurringItems
            .filter { it.isActive }
            .map { item ->
                val dueDate = item.dueDateIn(snapshot.yearMonth)
                val delta = ChronoUnit.DAYS.between(refDate, dueDate).toInt()
                val paid = item.isPaidFor(snapshot.yearMonth)
                RecurringRowState(
                    item = item,
                    dueDate = dueDate,
                    daysUntilDue = delta,
                    isPaidThisMonth = paid,
                    isOverdue = !paid && delta < 0,
                    isDueSoon = !paid && delta in 0..3
                )
            }
            .sortedWith(
                compareBy<RecurringRowState> { it.isPaidThisMonth }
                    .thenBy { it.daysUntilDue }
                    .thenBy { it.item.name.lowercase() }
            )
    }

    val filteredStatuses = remember(activeRowStates, activeFilter) {
        when (activeFilter) {
            RecurringFilterTab.ALL -> activeRowStates
            RecurringFilterTab.SUBSCRIPTIONS -> activeRowStates.filter {
                it.item.kind == RecurringKind.SUBSCRIPTION
            }
            RecurringFilterTab.BILLS -> activeRowStates.filter {
                it.item.kind == RecurringKind.BILL
            }
            RecurringFilterTab.PAUSED -> emptyList()
        }
    }

    val pausedItems = remember(recurringItems) {
        recurringItems.filter { !it.isActive }.sortedBy { it.name.lowercase() }
    }

    ProvideFolioEntranceScope(scopeKey = "recurring_${snapshot.yearMonth}") {
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface),
            contentPadding = PaddingValues(bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Soft Lavender Hero Header with Paid Ring
            item(key = "recurring_hero", contentType = "hero") {
                RecurringLavenderHero(
                    snapshot = snapshot,
                    summary = summary,
                    showAnnualTotal = showAnnualTotal,
                    canGoPrevious = canGoPrevious,
                    canGoNext = canGoNext,
                    onTogglePeriod = { showAnnualTotal = !showAnnualTotal },
                    onPreviousMonth = onPreviousMonth,
                    onNextMonth = onNextMonth,
                    onOpenMonthPicker = onOpenMonthPicker,
                    onCreateRecurring = onCreateRecurring,
                    onOpenSettings = onOpenSettings
                )
            }

            // 2. Filter chips (Deep Violet active, 1dp bordered white inactive)
            item(key = "recurring_filters", contentType = "filters") {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(RecurringFilterTab.entries, key = { it.name }) { tab ->
                        val isSelected = tab == activeFilter
                        val chipInteraction = remember { MutableInteractionSource() }
                        Surface(
                            shape = CircleShape,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            border = if (isSelected) null else BorderStroke(1.dp, semantic.cardBorder),
                            modifier = Modifier
                                .folioPressable(chipInteraction, pressedScale = 0.96f)
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = chipInteraction,
                                    indication = null,
                                    role = Role.Tab,
                                    onClick = {
                                        FolioHaptics.tap(view)
                                        activeFilter = tab
                                    }
                                )
                                .semantics { selected = isSelected }
                        ) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }

            // 3. Bordered Recurring Cards
            item(key = "recurring_list", contentType = "list") {
                FolioStaggeredEntrance(index = 0, itemKey = "recurring_list") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (activeFilter == RecurringFilterTab.PAUSED) {
                            if (pausedItems.isEmpty()) {
                                RecurringEmptyCard(
                                    title = "No paused bills",
                                    body = "Paused subscriptions appear here without counting toward monthly bills.",
                                    showAddButton = false,
                                    onAddClick = onCreateRecurring
                                )
                            } else {
                                pausedItems.forEach { item ->
                                    OutlinedPausedRecurringCard(
                                        item = item,
                                        category = categoriesById[item.categoryId],
                                        onEdit = { onEditRecurring(item) },
                                        onResume = { onToggleRecurringActive(item.id) }
                                    )
                                }
                            }
                        } else if (filteredStatuses.isEmpty()) {
                            RecurringEmptyCard(
                                title = if (recurringItems.isEmpty()) "No bills yet" else "Nothing in ${activeFilter.label.lowercase()}",
                                body = if (recurringItems.isEmpty()) {
                                    "Add rent, internet, or subscriptions to log them in one tap."
                                } else {
                                    "Tap + above to add a ${activeFilter.label.lowercase()} item."
                                },
                                showAddButton = true,
                                onAddClick = onCreateRecurring
                            )
                        } else {
                            filteredStatuses.forEach { status ->
                                OutlinedRecurringCard(
                                    item = status.item,
                                    category = categoriesById[status.item.categoryId],
                                    isPaid = status.isPaidThisMonth,
                                    isOverdue = status.isOverdue,
                                    isDueSoon = status.isDueSoon,
                                    daysUntilDue = status.daysUntilDue,
                                    dueDate = status.dueDate,
                                    onEdit = { onEditRecurring(status.item) },
                                    onLogNow = { onLogRecurringNow(status.item.id) },
                                    onUnmarkPaid = { onUnmarkRecurringPaid(status.item.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecurringLavenderHero(
    snapshot: MonthlyBudgetSnapshot,
    summary: RecurringSummary,
    showAnnualTotal: Boolean,
    canGoPrevious: Boolean,
    canGoNext: Boolean,
    onTogglePeriod: () -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onOpenMonthPicker: () -> Unit,
    onCreateRecurring: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val config = LocalFolioMotionConfig.current
    val semantic = FolioTheme.semantic
    val view = LocalView.current

    val settingsInteraction = remember { MutableInteractionSource() }
    val addInteraction = remember { MutableInteractionSource() }
    val monthInteraction = remember { MutableInteractionSource() }
    val toggleInteraction = remember { MutableInteractionSource() }

    val cdPrev = stringResource(R.string.cd_previous_month)
    val cdNext = stringResource(R.string.cd_next_month)
    val cdSettings = stringResource(R.string.cd_open_settings)

    val paidRatio = if (summary.activeCount > 0) {
        (summary.paidThisMonthCount.toFloat() / summary.activeCount.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val paidPercent = (paidRatio * 100f).roundToInt()

    val animatedRing by animateFloatAsState(
        targetValue = paidRatio,
        animationSpec = FolioMotionTokens.spatialExpressive(config),
        label = "recurringHeroRing"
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
                        text = "Bills · ${snapshot.shortMonthDisplay}",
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
                            onCreateRecurring()
                        }
                    )
                    .semantics { contentDescription = "Add recurring bill" }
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

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Box(
                modifier = Modifier.size(94.dp),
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
                        text = "$paidPercent%",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = FolioDisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum, lnum"
                        ),
                        color = semantic.onHero
                    )
                    Text(
                        text = "paid",
                        style = MaterialTheme.typography.labelSmall,
                        color = semantic.onHero.copy(alpha = 0.82f)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .folioPressable(toggleInteraction, pressedScale = 0.98f)
                    .clickable(
                        interactionSource = toggleInteraction,
                        indication = null,
                        role = Role.Button,
                        onClick = {
                            FolioHaptics.tap(view)
                            onTogglePeriod()
                        }
                    )
                    .padding(vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AnimatedContent(
                    targetState = showAnnualTotal,
                    transitionSpec = {
                        fadeIn(FolioMotionTokens.effectsFast(config))
                            .togetherWith(fadeOut(FolioMotionTokens.effectsFast(config)))
                    },
                    label = "recurringPeriodTitle"
                ) { annual ->
                    Text(
                        text = if (annual) "Yearly total" else "Monthly bills",
                        style = MaterialTheme.typography.bodySmall,
                        color = semantic.onHero.copy(alpha = 0.82f)
                    )
                }

                val amountCents = if (showAnnualTotal) summary.yearlyTotalCents else summary.monthlyTotalCents
                val formatted = remember(amountCents, LkrFormatter.activeCurrency) {
                    LkrFormatter.format(amountCents)
                }
                Text(
                    text = formatted,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = FolioDisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (formatted.length > 11) 22.sp else 28.sp,
                        fontFeatureSettings = "tnum, lnum"
                    ),
                    color = semantic.onHero,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = "${summary.paidThisMonthCount} of ${summary.activeCount} paid this month",
                    style = MaterialTheme.typography.bodySmall,
                    color = semantic.onHero.copy(alpha = 0.88f)
                )

                Spacer(modifier = Modifier.height(4.dp))

                Surface(
                    shape = CircleShape,
                    color = semantic.heroPillSurface
                ) {
                    Text(
                        text = if (summary.remainingDueThisMonthCents > 0L) {
                            "${LkrFormatter.formatCompact(summary.remainingDueThisMonthCents)} still due"
                        } else {
                            "All bills settled"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = semantic.onHero,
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
private fun OutlinedRecurringCard(
    item: RecurringExpense,
    category: BudgetCategory?,
    isPaid: Boolean,
    isOverdue: Boolean,
    isDueSoon: Boolean,
    daysUntilDue: Int,
    dueDate: LocalDate,
    onEdit: () -> Unit,
    onLogNow: () -> Unit,
    onUnmarkPaid: () -> Unit
) {
    val semantic = FolioTheme.semantic
    val view = LocalView.current
    val rowInteraction = remember { MutableInteractionSource() }
    val actionInteraction = remember { MutableInteractionSource() }

    val accentIdx = category?.accentIndex ?: 0
    val badgeBg = semantic.categoryContainers[accentIdx % semantic.categoryContainers.size]
    val badgeFg = semantic.onCategoryContainers[accentIdx % semantic.onCategoryContainers.size]

    val statusText = if (isPaid) {
        "Paid this month"
    } else {
        formatDueRelativeLabel(daysUntilDue, dueDate)
    }
    val statusColor = when {
        isPaid -> semantic.underBudget
        isOverdue -> semantic.exceeded
        isDueSoon -> semantic.approaching
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val config = LocalFolioMotionConfig.current
    val isPressed by rowInteraction.collectIsPressedAsState()
    val cardCorner by animateDpAsState(
        targetValue = if (isPressed && !config.reducedMotion) 14.dp else 20.dp,
        animationSpec = FolioMotionTokens.spatialSnappy(config),
        label = "recurringCardMorph_${item.id}"
    )
    val cardShape = RoundedCornerShape(cardCorner)

    Surface(
        shape = cardShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, semantic.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .folioPressable(rowInteraction, pressedScale = 0.985f)
            .clip(cardShape)
            .clickable(
                interactionSource = rowInteraction,
                indication = null,
                role = Role.Button,
                onClick = {
                    FolioHaptics.tap(view)
                    onEdit()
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
                icon = category?.iconKey?.toImageVector() ?: Icons.Rounded.EventRepeat,
                contentDescription = item.name,
                restShape = category?.polygonKind ?: FolioPolygonKind.COOKIE_6,
                containerColor = badgeBg,
                contentColor = badgeFg,
                size = 42.dp,
                iconSize = 19.dp
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodySmall,
                    color = statusColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = LkrFormatter.format(item.amountCents),
                    style = FolioNumericStyles.cardAmount.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false
                )

                Surface(
                    shape = CircleShape,
                    color = if (isPaid) semantic.underBudgetContainer else semantic.obsidianSurface,
                    modifier = Modifier
                        .folioPressable(actionInteraction, pressedScale = 0.94f)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = actionInteraction,
                            indication = null,
                            role = Role.Button,
                            onClick = {
                                if (isPaid) {
                                    FolioHaptics.tap(view)
                                    onUnmarkPaid()
                                } else {
                                    FolioHaptics.confirm(view)
                                    onLogNow()
                                }
                            }
                        )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (isPaid) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = semantic.onUnderBudgetContainer,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Text(
                            text = if (isPaid) "Paid" else "Log",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isPaid) semantic.onUnderBudgetContainer else semantic.onObsidian
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OutlinedPausedRecurringCard(
    item: RecurringExpense,
    category: BudgetCategory?,
    onEdit: () -> Unit,
    onResume: () -> Unit
) {
    val semantic = FolioTheme.semantic
    val view = LocalView.current
    val rowInteraction = remember { MutableInteractionSource() }
    val resumeInteraction = remember { MutableInteractionSource() }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, semantic.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .folioPressable(rowInteraction, pressedScale = 0.985f)
            .clip(RoundedCornerShape(20.dp))
            .clickable(
                interactionSource = rowInteraction,
                indication = null,
                role = Role.Button,
                onClick = {
                    FolioHaptics.tap(view)
                    onEdit()
                }
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = category?.iconKey?.toImageVector() ?: Icons.Rounded.EventRepeat,
                    contentDescription = item.name,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Paused",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier
                    .folioPressable(resumeInteraction, pressedScale = 0.94f)
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = resumeInteraction,
                        indication = null,
                        role = Role.Button,
                        onClick = {
                            FolioHaptics.confirm(view)
                            onResume()
                        }
                    )
            ) {
                Text(
                    text = "Resume",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun RecurringEmptyCard(
    title: String,
    body: String,
    showAddButton: Boolean,
    onAddClick: () -> Unit
) {
    val view = LocalView.current
    val semantic = FolioTheme.semantic

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, semantic.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (showAddButton) {
                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = {
                        FolioHaptics.tap(view)
                        onAddClick()
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = semantic.obsidianSurface,
                        contentColor = semantic.onObsidian
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add bill")
                }
            }
        }
    }
}
