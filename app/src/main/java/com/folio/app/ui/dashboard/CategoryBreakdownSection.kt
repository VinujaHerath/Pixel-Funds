package com.folio.app.ui.dashboard

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.folio.app.domain.BudgetCategory
import com.folio.app.domain.BudgetHealth
import com.folio.app.domain.LkrFormatter
import com.folio.app.ui.components.accentColor
import com.folio.app.ui.components.toImageVector
import com.folio.app.ui.motion.FolioAnimatedProgressBar
import com.folio.app.ui.motion.FolioHaptics
import com.folio.app.ui.motion.FolioMorphingPolygonBadge
import com.folio.app.ui.motion.FolioMotionTokens
import com.folio.app.ui.motion.LocalFolioMotionConfig
import com.folio.app.ui.motion.folioPressable
import com.folio.app.ui.theme.FolioNumericStyles
import com.folio.app.ui.theme.FolioTheme
import kotlin.math.abs

@Composable
fun CategoryBreakdownHeader(
    onViewAllClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val semantic = FolioTheme.semantic
    val interaction = remember { MutableInteractionSource() }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Top budgets",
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
                        onViewAllClick()
                    }
                )
        ) {
            Row(
                modifier = Modifier.padding(start = 12.dp, end = 8.dp, top = 5.dp, bottom = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "See all",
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

/**
 * Outlined individual category budget cards (1dp hairline border, crisp white fill,
 * pastel rounded icon tile, progress bar, and highlighted left/over status line)
 * matching the Docsiv Screen 1 "Groceries" card.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun CategoryBreakdownCardGroup(
    categories: List<BudgetCategory>,
    totalMonthSpentCents: Long = 0L,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onCategoryClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        categories.forEach { category ->
            OutlinedCategoryBudgetCard(
                category = category,
                totalMonthSpentCents = totalMonthSpentCents,
                sharedTransitionScope = sharedTransitionScope,
                animatedVisibilityScope = animatedVisibilityScope,
                onClick = { onCategoryClick(category.id) }
            )
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun OutlinedCategoryBudgetCard(
    category: BudgetCategory,
    totalMonthSpentCents: Long,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onClick: () -> Unit
) {
    val config = LocalFolioMotionConfig.current
    val semantic = FolioTheme.semantic
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }

    val health = category.health
    val accentColor = health.accentColor()

    val badgeContainer = if (health == BudgetHealth.EXCEEDED) {
        semantic.exceededContainer
    } else {
        semantic.categoryContainers[category.accentIndex % semantic.categoryContainers.size]
    }
    val badgeContent = if (health == BudgetHealth.EXCEEDED) {
        semantic.onExceededContainer
    } else {
        semantic.onCategoryContainers[category.accentIndex % semantic.onCategoryContainers.size]
    }

    val sharePercent = remember(category.spentCents, totalMonthSpentCents) {
        if (totalMonthSpentCents > 0L) {
            ((category.spentCents * 100L) / totalMonthSpentCents).toInt().coerceIn(0, 100)
        } else {
            category.progressPercent.coerceIn(0, 100)
        }
    }

    val isPressed by interactionSource.collectIsPressedAsState()
    val cardCorner by animateDpAsState(
        targetValue = if (isPressed && !config.reducedMotion) 14.dp else 20.dp,
        animationSpec = FolioMotionTokens.spatialSnappy(config),
        label = "catCardMorph_${category.id}"
    )
    val cardShape = RoundedCornerShape(cardCorner)

    val cardModifier = with(sharedTransitionScope) {
        Modifier
            .fillMaxWidth()
            .sharedBounds(
                sharedContentState = rememberSharedContentState(key = "cat_card_${category.id}"),
                animatedVisibilityScope = animatedVisibilityScope,
                boundsTransform = { _, _ -> FolioMotionTokens.spatialBounds(config) }
            )
            .folioPressable(interactionSource, pressedScale = 0.985f)
            .clip(cardShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = {
                    if (health == BudgetHealth.EXCEEDED) {
                        FolioHaptics.warning(view)
                    } else {
                        FolioHaptics.expand(view)
                    }
                    onClick()
                }
            )
    }

    Surface(
        shape = cardShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, semantic.cardBorder),
        modifier = cardModifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val badgeSharedModifier = with(sharedTransitionScope) {
                    Modifier.sharedElement(
                        sharedContentState = rememberSharedContentState(key = "cat_badge_${category.id}"),
                        animatedVisibilityScope = animatedVisibilityScope
                    )
                }

                FolioMorphingPolygonBadge(
                    icon = category.iconKey.toImageVector(),
                    contentDescription = category.name,
                    restShape = category.polygonKind,
                    containerColor = badgeContainer,
                    contentColor = badgeContent,
                    size = 42.dp,
                    iconSize = 19.dp,
                    modifier = badgeSharedModifier
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    val titleSharedModifier = with(sharedTransitionScope) {
                        Modifier.sharedElement(
                            sharedContentState = rememberSharedContentState(key = "cat_title_${category.id}"),
                            animatedVisibilityScope = animatedVisibilityScope
                        )
                    }
                    Text(
                        text = category.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = titleSharedModifier
                    )
                    Text(
                        text = "$sharePercent% of monthly spending",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Text(
                    text = LkrFormatter.format(category.spentCents),
                    style = FolioNumericStyles.cardAmount.copy(fontWeight = FontWeight.Bold),
                    color = if (health == BudgetHealth.EXCEEDED) {
                        accentColor
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    softWrap = false
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            FolioAnimatedProgressBar(
                progress = category.progressRatio,
                indicatorColor = accentColor,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                height = 6.dp,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            val statusText = remember(category.remainingCents, category.limitCents, accentColor, LkrFormatter.activeCurrency) {
                val lead = if (category.remainingCents >= 0L) {
                    "${LkrFormatter.format(category.remainingCents)} left"
                } else {
                    "${LkrFormatter.format(abs(category.remainingCents))} over"
                }
                buildAnnotatedString {
                    withStyle(SpanStyle(color = accentColor, fontWeight = FontWeight.SemiBold)) {
                        append(lead)
                    }
                    append(" of ${LkrFormatter.format(category.limitCents)} budget")
                }
            }

            Text(
                text = statusText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
