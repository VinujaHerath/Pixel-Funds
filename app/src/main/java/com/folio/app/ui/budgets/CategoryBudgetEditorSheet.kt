package com.folio.app.ui.budgets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.folio.app.R
import com.folio.app.domain.BudgetCategory
import com.folio.app.domain.BudgetHealth
import com.folio.app.domain.CategoryIconKey
import com.folio.app.domain.LkrFormatter
import com.folio.app.domain.pluralizeCount
import com.folio.app.ui.components.containerColor
import com.folio.app.ui.components.onContainerColor
import com.folio.app.ui.components.toImageVector
import com.folio.app.ui.motion.FolioHaptics
import com.folio.app.ui.motion.FolioMorphingPolygonBadge
import com.folio.app.ui.motion.folioPressable
import com.folio.app.ui.theme.FolioNumericStyles
import com.folio.app.ui.theme.FolioPolygonKind
import com.folio.app.ui.theme.FolioTheme
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CategoryBudgetEditorSheet(
    existingCategory: BudgetCategory?,
    canDelete: Boolean,
    defaultAccentIndex: Int,
    onSave: (
        existingCategoryId: String?,
        name: String,
        limitCents: Long,
        iconKey: CategoryIconKey,
        polygonKind: FolioPolygonKind,
        accentIndex: Int
    ) -> Unit,
    onDelete: (categoryId: String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val semantic = FolioTheme.semantic
    val view = LocalView.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val currency = LkrFormatter.activeCurrency
    val isEditing = existingCategory != null
    val defaultLimitCents = existingCategory?.limitCents ?: currency.defaultCategoryLimitCents

    var name by remember(existingCategory?.id) {
        mutableStateOf(existingCategory?.name ?: "")
    }
    var limitCents by remember(existingCategory?.id, currency) {
        mutableLongStateOf(defaultLimitCents)
    }
    var iconKey by remember(existingCategory?.id) {
        mutableStateOf(existingCategory?.iconKey ?: CategoryIconKey.DINING)
    }
    var polygonKind by remember(existingCategory?.id) {
        mutableStateOf(existingCategory?.polygonKind ?: FolioPolygonKind.COOKIE_6)
    }
    var accentIndex by remember(existingCategory?.id, defaultAccentIndex) {
        mutableIntStateOf(
            (existingCategory?.accentIndex ?: defaultAccentIndex) % semantic.categoryAccents.size
        )
    }
    var showExactLimit by remember { mutableStateOf(false) }
    var exactLimitText by remember(existingCategory?.id, currency) {
        mutableStateOf((defaultLimitCents / 100L).toString())
    }
    var confirmDelete by remember { mutableStateOf(false) }
    val sliderMinUnits = currency.sliderCategoryMin
    val sliderStepUnits = currency.sliderCategoryStep
    var sliderMaxUnits by remember(existingCategory?.id, currency) {
        val currentUnits = (defaultLimitCents / 100L).toFloat()
        mutableFloatStateOf(max(currency.sliderCategoryMax, currentUnits * 1.5f))
    }
    var lastHapticStep by remember(existingCategory?.id, currency) {
        mutableLongStateOf((defaultLimitCents / 100L) / sliderStepUnits)
    }

    val spentCents = existingCategory?.spentCents ?: 0L
    val projectedRatio = if (limitCents > 0L) spentCents.toFloat() / limitCents.toFloat() else 0f
    val projectedHealth = BudgetHealth.fromRatio(projectedRatio)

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
                .imePadding()
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isEditing) "Edit category" else "New category",
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (existingCategory != null && canDelete) {
                        FilledTonalIconButton(
                            onClick = {
                                if (existingCategory.transactions.isEmpty() || confirmDelete) {
                                    FolioHaptics.warning(view)
                                    onDelete(existingCategory.id)
                                } else {
                                    FolioHaptics.tap(view)
                                    confirmDelete = true
                                }
                            },
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = semantic.exceededContainer,
                                contentColor = semantic.onExceededContainer
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete category"
                            )
                        }
                    }

                    FilledTonalIconButton(
                        onClick = {
                            FolioHaptics.tap(view)
                            keyboardController?.hide()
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

            AnimatedVisibility(visible = confirmDelete && existingCategory != null) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = semantic.exceededContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Delete ${existingCategory?.name} & its ${pluralizeCount(existingCategory?.transactions?.size ?: 0, "entry", "entries")}?",
                            style = MaterialTheme.typography.bodyMedium,
                            color = semantic.onExceededContainer,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { confirmDelete = false }) {
                            Text("Cancel", color = semantic.onExceededContainer)
                        }
                        TextButton(
                            onClick = {
                                existingCategory?.let {
                                    FolioHaptics.warning(view)
                                    onDelete(it.id)
                                }
                            }
                        ) {
                            Text("Delete", color = semantic.exceeded)
                        }
                    }
                }
            }

            // Live badge + Name Input Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val badgeBg = semantic.categoryContainers[accentIndex % semantic.categoryContainers.size]
                val badgeFg = semantic.onCategoryContainers[accentIndex % semantic.onCategoryContainers.size]

                FolioMorphingPolygonBadge(
                    icon = iconKey.toImageVector(),
                    contentDescription = null,
                    restShape = polygonKind,
                    containerColor = badgeBg,
                    contentColor = badgeFg,
                    size = 54.dp,
                    iconSize = 24.dp
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 28) name = it },
                    label = { Text("Category name") },
                    placeholder = { Text("e.g. Health & Fitness") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { keyboardController?.hide() }
                    ),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            // Limit Stage + Slider
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Monthly limit",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = LkrFormatter.format(limitCents),
                                style = FolioNumericStyles.bentoMetric,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        if (isEditing) {
                            Surface(
                                shape = CircleShape,
                                color = projectedHealth.containerColor()
                            ) {
                                Text(
                                    text = "${(projectedRatio * 100f).roundToInt()}% used",
                                    style = FolioNumericStyles.microMetric,
                                    color = projectedHealth.onContainerColor(),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    Slider(
                        value = (limitCents / 100f).coerceIn(sliderMinUnits, sliderMaxUnits),
                        onValueChange = { rawUnits ->
                            val step = sliderStepUnits.toFloat()
                            val snappedUnits = ((rawUnits / step).roundToLong() * sliderStepUnits)
                                .coerceIn(sliderMinUnits.toLong(), sliderMaxUnits.toLong())
                            val stepKey = snappedUnits / sliderStepUnits
                            if (stepKey != lastHapticStep) {
                                FolioHaptics.tap(view)
                                lastHapticStep = stepKey
                            }
                            limitCents = snappedUnits * 100L
                            exactLimitText = snappedUnits.toString()
                        },
                        valueRange = sliderMinUnits..sliderMaxUnits,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        currency.quickCategoryDeltas.forEach { (label, delta) ->
                            val interaction = remember { MutableInteractionSource() }
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .folioPressable(interaction, pressedScale = 0.94f)
                                    .clip(CircleShape)
                                    .clickable(
                                        interactionSource = interaction,
                                        indication = null,
                                        role = Role.Button,
                                        onClick = {
                                            FolioHaptics.tap(view)
                                            val minCents = sliderStepUnits * 100L
                                            val updated = (limitCents + delta).coerceAtLeast(minCents)
                                            val updatedUnits = (updated / 100L).toFloat()
                                            if (updatedUnits > sliderMaxUnits) {
                                                sliderMaxUnits = updatedUnits * 1.25f
                                            }
                                            limitCents = updated
                                            exactLimitText = (updated / 100L).toString()
                                        }
                                    )
                            ) {
                                Text(
                                    text = label,
                                    style = FolioNumericStyles.microMetric,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }

                        TextButton(
                            onClick = {
                                FolioHaptics.tap(view)
                                showExactLimit = !showExactLimit
                            }
                        ) {
                            Text(
                                text = if (showExactLimit) "Hide exact" else "Exact",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }

                    AnimatedVisibility(visible = showExactLimit) {
                        OutlinedTextField(
                            value = exactLimitText,
                            onValueChange = { input ->
                                val digits = input.filter { it.isDigit() }.take(9)
                                exactLimitText = digits
                                val units = digits.toLongOrNull()
                                if (units != null && units >= 1L) {
                                    limitCents = units * 100L
                                    if (units.toFloat() > sliderMaxUnits) {
                                        sliderMaxUnits = units.toFloat() * 1.25f
                                    }
                                }
                            },
                            label = { Text("Exact limit (${currency.code})") },
                            prefix = { Text(currency.prefixString()) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = { keyboardController?.hide() }
                            ),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Icon Picker
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Icon",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(CategoryIconKey.entries) { key ->
                        val selected = key == iconKey
                        val interaction = remember { MutableInteractionSource() }
                        Surface(
                            shape = CircleShape,
                            color = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLowest
                            },
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                }
                            ),
                            modifier = Modifier
                                .size(46.dp)
                                .folioPressable(interaction, pressedScale = 0.92f)
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = interaction,
                                    indication = null,
                                    role = Role.RadioButton,
                                    onClick = {
                                        FolioHaptics.tap(view)
                                        iconKey = key
                                    }
                                )
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = key.toImageVector(),
                                    contentDescription = key.name,
                                    tint = if (selected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Organic Shape Picker
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Shape",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(FolioPolygonKind.entries) { kind ->
                        val selected = kind == polygonKind
                        val interaction = remember { MutableInteractionSource() }
                        val containerBg = if (selected) {
                            semantic.categoryContainers[accentIndex % semantic.categoryContainers.size]
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLowest
                        }
                        val contentFg = if (selected) {
                            semantic.onCategoryContainers[accentIndex % semantic.onCategoryContainers.size]
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }

                        Box(
                            modifier = Modifier
                                .folioPressable(interaction, pressedScale = 0.92f)
                                .clickable(
                                    interactionSource = interaction,
                                    indication = null,
                                    role = Role.RadioButton,
                                    onClick = {
                                        FolioHaptics.tap(view)
                                        polygonKind = kind
                                    }
                                )
                        ) {
                            FolioMorphingPolygonBadge(
                                icon = iconKey.toImageVector(),
                                contentDescription = kind.name,
                                restShape = kind,
                                containerColor = containerBg,
                                contentColor = contentFg,
                                size = 46.dp,
                                iconSize = 20.dp
                            )
                        }
                    }
                }
            }

            // Color Accent Picker
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Color",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    semantic.categoryAccents.forEachIndexed { idx, color ->
                        val selected = idx == accentIndex
                        val interaction = remember { MutableInteractionSource() }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .folioPressable(interaction, pressedScale = 0.9f)
                                .clip(CircleShape)
                                .background(color)
                                .then(
                                    if (selected) {
                                        Modifier.border(3.dp, MaterialTheme.colorScheme.surface, CircleShape)
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable(
                                    interactionSource = interaction,
                                    indication = null,
                                    role = Role.RadioButton,
                                    onClick = {
                                        FolioHaptics.tap(view)
                                        accentIndex = idx
                                    }
                                )
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected color",
                                    tint = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            val canSave = name.trim().isNotEmpty() && limitCents >= 1_000L
            Button(
                onClick = {
                    FolioHaptics.confirm(view)
                    keyboardController?.hide()
                    onSave(
                        existingCategory?.id,
                        name.trim(),
                        limitCents,
                        iconKey,
                        polygonKind,
                        accentIndex
                    )
                },
                enabled = canSave,
                shapes = ButtonDefaults.shapes(
                    shape = CircleShape,
                    pressedShape = MaterialTheme.shapes.medium
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .height(56.dp)
            ) {
                Text(
                    text = if (isEditing) "Save category" else "Create category",
                    style = MaterialTheme.typography.titleMediumEmphasized
                )
            }
        }
    }

    LaunchedEffect(showExactLimit) {
        if (!showExactLimit) keyboardController?.hide()
    }
}
