package com.folio.app.ui.dashboard

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.folio.app.data.SampleBudgetRepository
import com.folio.app.domain.LkrFormatter
import com.folio.app.domain.MonthlyBudgetSnapshot
import com.folio.app.domain.SpendPaceStatus
import com.folio.app.domain.pluralizeCount
import com.folio.app.ui.components.containerColor
import com.folio.app.ui.components.onContainerColor
import com.folio.app.ui.motion.FolioHaptics
import com.folio.app.ui.motion.FolioMotionTokens
import com.folio.app.ui.motion.LocalFolioMotionConfig
import com.folio.app.ui.motion.folioPressable
import com.folio.app.ui.motion.rememberShouldSkipInitialSweep
import com.folio.app.ui.theme.FolioExpressiveShapes
import com.folio.app.ui.theme.FolioNumericStyles
import com.folio.app.ui.theme.FolioPolygonKind
import com.folio.app.ui.theme.FolioPolygonPathCache
import com.folio.app.ui.theme.FolioTheme
import com.folio.app.ui.theme.FolioThemeMode
import kotlinx.coroutines.launch

@Composable
fun SpendPaceBentoGrid(
    snapshot: MonthlyBudgetSnapshot,
    onSpendPaceClick: () -> Unit = {},
    onSafeDailyClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        MonthlySpendPaceTile(
            snapshot = snapshot,
            onClick = onSpendPaceClick,
            modifier = Modifier
                .weight(1.25f)
                .heightIn(min = 148.dp)
                .fillMaxHeight()
        )
        SafeDailySpendTile(
            snapshot = snapshot,
            onClick = onSafeDailyClick,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 148.dp)
                .fillMaxHeight()
        )
    }
}

@Composable
private fun MonthlySpendPaceTile(
    snapshot: MonthlyBudgetSnapshot,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val config = LocalFolioMotionConfig.current
    val semantic = FolioTheme.semantic
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }

    val paceAccent = when (snapshot.paceStatus) {
        SpendPaceStatus.AHEAD_OF_PLAN -> semantic.underBudget
        SpendPaceStatus.ON_TRACK -> MaterialTheme.colorScheme.primary
        SpendPaceStatus.BURNING_FAST -> semantic.exceeded
    }
    val paceContainer = when (snapshot.paceStatus) {
        SpendPaceStatus.AHEAD_OF_PLAN -> semantic.underBudgetContainer
        SpendPaceStatus.ON_TRACK -> MaterialTheme.colorScheme.primaryContainer
        SpendPaceStatus.BURNING_FAST -> semantic.exceededContainer
    }
    val paceOnContainer = when (snapshot.paceStatus) {
        SpendPaceStatus.AHEAD_OF_PLAN -> semantic.onUnderBudgetContainer
        SpendPaceStatus.ON_TRACK -> MaterialTheme.colorScheme.onPrimaryContainer
        SpendPaceStatus.BURNING_FAST -> semantic.onExceededContainer
    }

    val animatedPaceColor by animateColorAsState(
        targetValue = paceAccent,
        animationSpec = FolioMotionTokens.effectsDefault(config),
        label = "paceBarColor"
    )

    val skipInitialSweep = rememberShouldSkipInitialSweep()
    val initialSpend = snapshot.spendRatio.coerceIn(0f, 1f)
    val initialElapsed = snapshot.elapsedMonthRatio.coerceIn(0f, 1f)
    val spendFill = remember { Animatable(if (skipInitialSweep) initialSpend else 0f) }
    val elapsedPin = remember { Animatable(if (skipInitialSweep) initialElapsed else 0f) }

    LaunchedEffect(snapshot.yearMonth, snapshot.totalSpentCents, snapshot.totalBudgetCents, config.reducedMotion) {
        val targetSpend = snapshot.spendRatio.coerceIn(0f, 1f)
        val targetElapsed = snapshot.elapsedMonthRatio.coerceIn(0f, 1f)
        if (config.reducedMotion) {
            spendFill.snapTo(targetSpend)
            elapsedPin.snapTo(targetElapsed)
        } else {
            if (spendFill.value != targetSpend) {
                launch { spendFill.animateTo(targetSpend, FolioMotionTokens.spatialGentle(config)) }
            }
            if (elapsedPin.value != targetElapsed) {
                launch { elapsedPin.animateTo(targetElapsed, FolioMotionTokens.spatialExpressive(config)) }
            }
        }
    }

    val trackColor = semantic.paceTrack
    val markerColor = semantic.paceMarker

    Surface(
        shape = FolioExpressiveShapes.BentoPrimaryShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
        modifier = modifier
            .folioPressable(interactionSource, pressedScale = 0.97f)
            .clip(FolioExpressiveShapes.BentoPrimaryShape)
            .clickable(
                interactionSource = interactionSource,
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Spend pace",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = paceContainer
                ) {
                    Text(
                        text = snapshot.paceStatus.badgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = paceOnContainer,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            // Dual-track Pace Gauge (Actual spend vs. Today pin)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp)
            ) {
                val barHeight = 9.dp.toPx()
                val barTop = (size.height - barHeight) / 2f
                val radius = barHeight / 2f

                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(0f, barTop),
                    size = Size(size.width, barHeight),
                    cornerRadius = CornerRadius(radius, radius)
                )

                val fillW = (size.width * spendFill.value).coerceAtLeast(barHeight)
                if (spendFill.value > 0f) {
                    drawRoundRect(
                        color = animatedPaceColor,
                        topLeft = Offset(0f, barTop),
                        size = Size(fillW.coerceAtMost(size.width), barHeight),
                        cornerRadius = CornerRadius(radius, radius)
                    )
                }

                val pinX = (size.width * elapsedPin.value).coerceIn(4.dp.toPx(), size.width - 4.dp.toPx())
                drawLine(
                    color = markerColor,
                    start = Offset(pinX, 2.dp.toPx()),
                    end = Offset(pinX, size.height - 2.dp.toPx()),
                    strokeWidth = 2.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = markerColor,
                    radius = 3.2.dp.toPx(),
                    center = Offset(pinX, 3.dp.toPx())
                )
            }

            Text(
                text = "Day ${snapshot.dayOfMonth}/${snapshot.daysInMonth} · ${LkrFormatter.formatCompact(snapshot.averageDailySpendCents)}/day",
                style = FolioNumericStyles.microMetric,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SafeDailySpendTile(
    snapshot: MonthlyBudgetSnapshot,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val config = LocalFolioMotionConfig.current
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val health = snapshot.overallHealth
    val bgColor by animateColorAsState(
        targetValue = health.containerColor(),
        animationSpec = FolioMotionTokens.effectsDefault(config),
        label = "safeDailyBg"
    )
    val fgColor by animateColorAsState(
        targetValue = health.onContainerColor(),
        animationSpec = FolioMotionTokens.effectsDefault(config),
        label = "safeDailyFg"
    )

    Surface(
        shape = FolioExpressiveShapes.BentoSecondaryShape,
        color = bgColor,
        modifier = modifier
            .folioPressable(interactionSource, pressedScale = 0.965f)
            .clip(FolioExpressiveShapes.BentoSecondaryShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = {
                    FolioHaptics.tap(view)
                    onClick()
                }
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val wmSize = 84.dp.toPx()
                    val watermarkPath = FolioPolygonPathCache.scaledPath(
                        kind = FolioPolygonKind.FLOWER,
                        width = wmSize,
                        height = wmSize
                    )
                    val tx = size.width - wmSize + 20.dp.toPx()
                    val ty = size.height - wmSize + 20.dp.toPx()
                    onDrawBehind {
                        translate(left = tx, top = ty) {
                            drawPath(
                                path = watermarkPath,
                                color = fgColor.copy(alpha = 0.09f)
                            )
                        }
                    }
                }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Safe / day",
                        style = MaterialTheme.typography.labelLarge,
                        color = fgColor.copy(alpha = 0.85f),
                        maxLines = 1,
                        softWrap = false
                    )
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Adjust monthly budget",
                        tint = fgColor.copy(alpha = 0.65f),
                        modifier = Modifier.size(13.dp)
                    )
                }

                val rawSafeAmount = remember(snapshot.safeDailySpendCents, LkrFormatter.activeCurrency) {
                    LkrFormatter.format(snapshot.safeDailySpendCents)
                }
                val (safeDisplayAmount, safeFontSize) = remember(rawSafeAmount, snapshot.safeDailySpendCents) {
                    when {
                        rawSafeAmount.length <= 8 -> rawSafeAmount to 24.sp
                        rawSafeAmount.length <= 10 -> rawSafeAmount to 20.sp
                        rawSafeAmount.length <= 13 -> rawSafeAmount to 17.sp
                        else -> LkrFormatter.formatCompact(snapshot.safeDailySpendCents) to 22.sp
                    }
                }

                Text(
                    text = safeDisplayAmount,
                    style = FolioNumericStyles.bentoMetric.copy(
                        fontSize = safeFontSize,
                        lineHeight = (safeFontSize.value + 4f).sp
                    ),
                    color = fgColor,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = "${pluralizeCount(snapshot.daysRemaining, "day")} left",
                    style = FolioNumericStyles.microMetric,
                    color = fgColor.copy(alpha = 0.82f),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SpendPaceBentoGridPreview() {
    val snapshot = SampleBudgetRepository().snapshots.value.last()
    FolioTheme(themeMode = FolioThemeMode.LIGHT) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            SpendPaceBentoGrid(
                snapshot = snapshot,
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}
