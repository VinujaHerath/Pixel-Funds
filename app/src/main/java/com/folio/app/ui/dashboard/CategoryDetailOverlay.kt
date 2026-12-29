package com.folio.app.ui.dashboard

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.folio.app.R
import com.folio.app.domain.BudgetCategory
import com.folio.app.domain.BudgetHealth
import com.folio.app.domain.ExpenseTransaction
import com.folio.app.domain.LkrFormatter
import com.folio.app.domain.pluralizeCount
import com.folio.app.ui.components.accentColor
import com.folio.app.ui.components.toImageVector
import com.folio.app.ui.motion.FolioAnimatedProgressBar
import com.folio.app.ui.motion.FolioHaptics
import com.folio.app.ui.motion.FolioMorphingPolygonBadge
import com.folio.app.ui.motion.FolioMotionTokens
import com.folio.app.ui.motion.FolioRollingCurrencyText
import com.folio.app.ui.motion.LocalFolioMotionConfig
import com.folio.app.ui.motion.folioPressable
import com.folio.app.ui.theme.FolioExpressiveShapes
import com.folio.app.ui.theme.FolioNumericStyles
import com.folio.app.ui.theme.FolioPolygonKind
import com.folio.app.ui.theme.FolioTheme
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

private val TxDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.US)

@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CategoryDetailOverlay(
    category: BudgetCategory,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onClose: () -> Unit,
    onAddExpense: (categoryId: String) -> Unit,
    onEditCategoryLimit: (BudgetCategory) -> Unit = {},
    onEditTransaction: (ExpenseTransaction) -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler(enabled = true) {
        onClose()
    }

    val config = LocalFolioMotionConfig.current
    val semantic = FolioTheme.semantic
    val view = LocalView.current
    val health = category.health
    val accentColor = health.accentColor()
    val cdClose = stringResource(R.string.cd_close_category_detail)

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

    val heroCardModifier = with(sharedTransitionScope) {
        Modifier
            .fillMaxWidth()
            .sharedBounds(
                sharedContentState = rememberSharedContentState(key = "cat_card_${category.id}"),
                animatedVisibilityScope = animatedVisibilityScope,
                boundsTransform = { _, _ -> FolioMotionTokens.spatialBounds(config) }
            )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = 14.dp,
            bottom = 120.dp
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item(key = "detail_header") {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, semantic.cardBorder),
                modifier = heroCardModifier
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp)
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
                            contentDescription = null,
                            restShape = category.polygonKind,
                            activeShape = FolioPolygonKind.CIRCLE,
                            isMorphed = true,
                            containerColor = badgeContainer,
                            contentColor = badgeContent,
                            size = 44.dp,
                            iconSize = 20.dp,
                            modifier = badgeSharedModifier
                        )

                        Spacer(modifier = Modifier.width(12.dp))

                        val titleSharedModifier = with(sharedTransitionScope) {
                            Modifier
                                .weight(1f)
                                .sharedElement(
                                    sharedContentState = rememberSharedContentState(key = "cat_title_${category.id}"),
                                    animatedVisibilityScope = animatedVisibilityScope
                                )
                        }
                        Text(
                            text = category.name,
                            style = MaterialTheme.typography.headlineSmallEmphasized,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = titleSharedModifier
                        )

                        IconButton(
                            onClick = {
                                FolioHaptics.tap(view)
                                onClose()
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = cdClose,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Text(
                        text = if (category.remainingCents >= 0L) "Remaining" else "Over limit",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    FolioRollingCurrencyText(
                        amountCents = abs(category.remainingCents),
                        textColor = if (category.remainingCents >= 0L) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            accentColor
                        },
                        prefixColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    FolioAnimatedProgressBar(
                        progress = category.progressRatio.coerceIn(0f, 1f),
                        indicatorColor = accentColor,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        height = 6.dp,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${LkrFormatter.format(category.spentCents)} spent",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val limitInteraction = remember { MutableInteractionSource() }
                        Text(
                            text = "${LkrFormatter.format(category.limitCents)} limit",
                            style = FolioNumericStyles.microMetric,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = limitInteraction,
                                    indication = null,
                                    role = Role.Button,
                                    onClick = {
                                        FolioHaptics.tap(view)
                                        onEditCategoryLimit(category)
                                    }
                                )
                                .padding(vertical = 2.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    FilledTonalButton(
                        onClick = {
                            FolioHaptics.tap(view)
                            onAddExpense(category.id)
                        },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = semantic.obsidianSurface,
                            contentColor = semantic.onObsidian
                        ),
                        shapes = ButtonDefaults.shapes(
                            shape = CircleShape,
                            pressedShape = MaterialTheme.shapes.small
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Add expense",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        item(key = "detail_tx_section") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Activity",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = pluralizeCount(category.transactions.size, "entry", "entries"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (category.transactions.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, semantic.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No expenses in this category yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, semantic.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            category.transactions.forEachIndexed { idx, tx ->
                                CategoryTransactionRow(
                                    transaction = tx,
                                    onClick = {
                                        FolioHaptics.tap(view)
                                        onEditTransaction(tx)
                                    }
                                )
                                if (idx < category.transactions.lastIndex) {
                                    HorizontalDivider(
                                        color = semantic.cardBorder,
                                        modifier = Modifier.padding(horizontal = 18.dp)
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

@Composable
private fun CategoryTransactionRow(
    transaction: ExpenseTransaction,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .folioPressable(interactionSource, pressedScale = 0.985f)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = transaction.merchant,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = transaction.date.format(TxDateFormatter),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Text(
            text = "-${LkrFormatter.format(transaction.amountCents)}",
            style = FolioNumericStyles.cardAmount,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            softWrap = false
        )
    }
}
