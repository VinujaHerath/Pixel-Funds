package com.folio.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.folio.app.R
import com.folio.app.domain.LkrFormatter
import com.folio.app.domain.MonthlyBudgetSnapshot
import com.folio.app.ui.motion.FolioHaptics
import com.folio.app.ui.motion.folioPressable
import com.folio.app.ui.theme.FolioNumericStyles
import com.folio.app.ui.theme.FolioTheme
import java.time.Month
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MonthPickerSheet(
    snapshots: List<MonthlyBudgetSnapshot>,
    selectedMonthIndex: Int,
    onSelectYearMonth: (YearMonth) -> Unit,
    onResetDemoData: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val view = LocalView.current
    val semantic = FolioTheme.semantic

    val selectedSnapshot = snapshots.getOrNull(selectedMonthIndex) ?: snapshots.lastOrNull()
    val currentYm = remember { YearMonth.now() }
    var displayedYear by remember(selectedSnapshot?.yearMonth) {
        mutableIntStateOf(selectedSnapshot?.yearMonth?.year ?: currentYm.year)
    }
    var confirmReset by remember { mutableStateOf(false) }

    val snapshotMap = remember(snapshots) { snapshots.associateBy { it.yearMonth } }
    val activeYears = remember(snapshots) {
        snapshots
            .filter { it.totalTransactionCount > 0 }
            .map { it.yearMonth.year }
            .distinct()
            .sortedDescending()
    }
    val yearActiveCount = remember(snapshots, displayedYear) {
        snapshots.count { it.yearMonth.year == displayedYear && it.totalTransactionCount > 0 }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Jump to month",
                        style = MaterialTheme.typography.headlineSmallEmphasized,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Colored tiles highlight months with logged entries",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalButton(
                        onClick = {
                            FolioHaptics.tap(view)
                            displayedYear = currentYm.year
                            onSelectYearMonth(currentYm)
                        },
                        shape = CircleShape
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Today,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Today", style = MaterialTheme.typography.labelMedium)
                    }

                    FilledTonalIconButton(
                        onClick = {
                            FolioHaptics.tap(view)
                            onDismiss()
                        },
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_close_expense_entry)
                        )
                    }
                }
            }

            // Year Switcher Bar
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            FolioHaptics.tap(view)
                            if (displayedYear > 1990) displayedYear -= 1
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = "Previous year"
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = displayedYear.toString(),
                            style = FolioNumericStyles.bentoMetric,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (yearActiveCount == 0) {
                                "No entries in $displayedYear"
                            } else {
                                "$yearActiveCount ${if (yearActiveCount == 1) "month" else "months"} with entries"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (yearActiveCount > 0) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }

                    IconButton(
                        onClick = {
                            FolioHaptics.tap(view)
                            if (displayedYear < 2100) displayedYear += 1
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Next year"
                        )
                    }
                }
            }

            // Quick-jump chips for years with entries
            if (activeYears.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Active years:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    activeYears.forEach { yr ->
                        val isDisplayed = yr == displayedYear
                        val interaction = remember { MutableInteractionSource() }
                        Surface(
                            shape = CircleShape,
                            color = if (isDisplayed) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            modifier = Modifier
                                .folioPressable(interaction, pressedScale = 0.94f)
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = interaction,
                                    indication = null,
                                    role = Role.Button,
                                    onClick = {
                                        FolioHaptics.tap(view)
                                        displayedYear = yr
                                    }
                                )
                        ) {
                            Text(
                                text = yr.toString(),
                                style = FolioNumericStyles.microMetric,
                                color = if (isDisplayed) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            // 4x3 Calendar Month Grid
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val months = Month.entries
                for (rowIdx in 0 until 4) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (colIdx in 0 until 3) {
                            val month = months[rowIdx * 3 + colIdx]
                            val ym = YearMonth.of(displayedYear, month)
                            val snap = snapshotMap[ym]
                            val isSelected = selectedSnapshot?.yearMonth == ym
                            val isTodayMonth = ym == currentYm

                            CalendarMonthCell(
                                month = month,
                                snapshot = snap,
                                isSelected = isSelected,
                                isTodayMonth = isTodayMonth,
                                onClick = {
                                    FolioHaptics.tap(view)
                                    onSelectYearMonth(ym)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Legend Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendPill(dotColor = semantic.underBudget, label = "Under budget")
                LegendPill(dotColor = semantic.approaching, label = "Near limit")
                LegendPill(dotColor = semantic.exceeded, label = "Over limit")
            }

            OutlinedButton(
                onClick = {
                    if (!confirmReset) {
                        FolioHaptics.tap(view)
                        confirmReset = true
                    } else {
                        FolioHaptics.warning(view)
                        onResetDemoData()
                    }
                },
                shapes = ButtonDefaults.shapes(
                    shape = CircleShape,
                    pressedShape = MaterialTheme.shapes.small
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (confirmReset) "Tap again to reset sample data" else "Reset sample data",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (confirmReset) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }
    }
}

@Composable
private fun CalendarMonthCell(
    month: Month,
    snapshot: MonthlyBudgetSnapshot?,
    isSelected: Boolean,
    isTodayMonth: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasEntries = snapshot != null && snapshot.totalTransactionCount > 0
    val health = snapshot?.overallHealth
    val interaction = remember { MutableInteractionSource() }

    val bgColor = when {
        isSelected -> MaterialTheme.colorScheme.primary
        hasEntries && health != null -> health.containerColor()
        snapshot != null -> MaterialTheme.colorScheme.surfaceContainerHigh
        else -> MaterialTheme.colorScheme.surfaceContainerLowest
    }

    val fgColor = when {
        isSelected -> MaterialTheme.colorScheme.onPrimary
        hasEntries && health != null -> health.onContainerColor()
        snapshot != null -> MaterialTheme.colorScheme.onSurface
        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
    }

    val borderStroke = when {
        isSelected -> BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        hasEntries && health != null -> BorderStroke(1.2.dp, health.accentColor().copy(alpha = 0.65f))
        isTodayMonth -> BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
        else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
    }

    val dotColor = when {
        isSelected -> MaterialTheme.colorScheme.onPrimary
        hasEntries && health != null -> health.accentColor()
        isTodayMonth -> MaterialTheme.colorScheme.primary
        else -> Color.Transparent
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = bgColor,
        border = borderStroke,
        modifier = modifier
            .height(72.dp)
            .folioPressable(interaction, pressedScale = 0.94f)
            .clip(RoundedCornerShape(20.dp))
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 9.dp)
        ) {
            if (dotColor != Color.Transparent) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .align(Alignment.TopEnd)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }

            Column(
                modifier = Modifier.align(Alignment.BottomStart),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = month.getDisplayName(TextStyle.SHORT, Locale.US),
                    style = MaterialTheme.typography.titleMedium,
                    color = fgColor,
                    maxLines = 1
                )
                Text(
                    text = when {
                        hasEntries && snapshot != null -> LkrFormatter.formatCompact(snapshot.totalSpentCents)
                        snapshot != null -> "Empty"
                        else -> "Tap to open"
                    },
                    style = FolioNumericStyles.microMetric,
                    color = fgColor.copy(alpha = if (hasEntries || isSelected) 0.92f else 0.6f),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun LegendPill(
    dotColor: Color,
    label: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
