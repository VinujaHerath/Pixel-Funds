package com.folio.app.ui.recurring

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.folio.app.R
import com.folio.app.domain.BillingCycle
import com.folio.app.domain.BudgetCategory
import com.folio.app.domain.LkrFormatter
import com.folio.app.domain.RecurringExpense
import com.folio.app.domain.RecurringKind
import com.folio.app.ui.components.toImageVector
import com.folio.app.ui.motion.FolioHaptics
import com.folio.app.ui.motion.FolioMorphingPolygonBadge
import com.folio.app.ui.motion.FolioMotionTokens
import com.folio.app.ui.motion.LocalFolioMotionConfig
import com.folio.app.ui.motion.folioPressable
import com.folio.app.ui.theme.FolioNumericStyles
import com.folio.app.ui.theme.FolioPolygonKind
import com.folio.app.ui.theme.FolioTheme
import kotlin.math.roundToInt
import kotlin.math.roundToLong

private data class RecurringTemplate(
    val name: String,
    val kind: RecurringKind,
    val cycle: BillingCycle,
    val preferredCategoryId: String,
    val autoPay: Boolean
)

private val QuickRecurringTemplates = listOf(
    RecurringTemplate("Netflix", RecurringKind.SUBSCRIPTION, BillingCycle.MONTHLY, "lifestyle", true),
    RecurringTemplate("Spotify", RecurringKind.SUBSCRIPTION, BillingCycle.MONTHLY, "lifestyle", true),
    RecurringTemplate("Google One", RecurringKind.SUBSCRIPTION, BillingCycle.YEARLY, "utilities", true),
    RecurringTemplate("Internet", RecurringKind.BILL, BillingCycle.MONTHLY, "utilities", true),
    RecurringTemplate("Electricity", RecurringKind.BILL, BillingCycle.MONTHLY, "utilities", false),
    RecurringTemplate("Mobile Plan", RecurringKind.BILL, BillingCycle.MONTHLY, "utilities", true),
    RecurringTemplate("Rent", RecurringKind.BILL, BillingCycle.MONTHLY, "utilities", false),
    RecurringTemplate("Gym", RecurringKind.SUBSCRIPTION, BillingCycle.MONTHLY, "lifestyle", true)
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun RecurringEditorSheet(
    existingItem: RecurringExpense?,
    categories: List<BudgetCategory>,
    onSave: (
        existingId: String?,
        name: String,
        amountCents: Long,
        categoryId: String,
        kind: RecurringKind,
        billingCycle: BillingCycle,
        billingDayOfMonth: Int,
        isActive: Boolean,
        autoPay: Boolean,
        note: String?
    ) -> Unit,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val config = LocalFolioMotionConfig.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val semantic = FolioTheme.semantic
    val view = LocalView.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val currency = LkrFormatter.activeCurrency

    val isEditing = existingItem != null
    val defaultCatId = existingItem?.categoryId?.takeIf { id -> categories.any { it.id == id } }
        ?: categories.firstOrNull { it.id == "utilities" }?.id
        ?: categories.firstOrNull()?.id.orEmpty()

    var name by remember(existingItem?.id) { mutableStateOf(existingItem?.name ?: "") }
    var amountText by remember(existingItem?.id) {
        mutableStateOf(
            if (existingItem != null) {
                val whole = existingItem.amountCents / 100L
                val frac = existingItem.amountCents % 100L
                if (frac == 0L) whole.toString()
                else "$whole.${frac.toString().padStart(2, '0')}"
            } else {
                ""
            }
        )
    }
    var kind by remember(existingItem?.id) {
        mutableStateOf(existingItem?.kind ?: RecurringKind.SUBSCRIPTION)
    }
    var billingCycle by remember(existingItem?.id) {
        mutableStateOf(existingItem?.billingCycle ?: BillingCycle.MONTHLY)
    }
    var billingDay by remember(existingItem?.id) {
        mutableIntStateOf(existingItem?.billingDayOfMonth ?: 1)
    }
    var selectedCategoryId by remember(existingItem?.id, categories) {
        mutableStateOf(defaultCatId)
    }
    var autoPay by remember(existingItem?.id) {
        mutableStateOf(existingItem?.autoPay ?: true)
    }
    var isActive by remember(existingItem?.id) {
        mutableStateOf(existingItem?.isActive ?: true)
    }
    var note by remember(existingItem?.id) {
        mutableStateOf(existingItem?.note ?: "")
    }
    var confirmDelete by remember { mutableStateOf(false) }

    val parsedAmountCents = parseDecimalAmountToCents(amountText)
    val canSave = name.trim().isNotEmpty() && parsedAmountCents > 0L && selectedCategoryId.isNotEmpty()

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
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isEditing) "Edit recurring" else "New recurring",
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (existingItem != null) {
                        FilledTonalIconButton(
                            onClick = {
                                if (confirmDelete) {
                                    FolioHaptics.warning(view)
                                    onDelete(existingItem.id)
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
                                contentDescription = stringResource(R.string.cd_delete_recurring)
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

            // Delete confirmation banner
            AnimatedVisibility(
                visible = confirmDelete && existingItem != null,
                enter = if (config.reducedMotion) {
                    fadeIn(FolioMotionTokens.effectsFast(config))
                } else {
                    expandVertically(FolioMotionTokens.spatialExpressive(config)) +
                        fadeIn(FolioMotionTokens.effectsFast(config))
                },
                exit = if (config.reducedMotion) {
                    fadeOut(FolioMotionTokens.effectsFast(config))
                } else {
                    shrinkVertically(FolioMotionTokens.spatialSnappy(config)) +
                        fadeOut(FolioMotionTokens.effectsFast(config))
                }
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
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
                            text = "Remove ${existingItem?.name}?",
                            style = MaterialTheme.typography.bodyMedium,
                            color = semantic.onExceededContainer,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { confirmDelete = false }) {
                            Text("Cancel", color = semantic.onExceededContainer)
                        }
                        TextButton(
                            onClick = {
                                existingItem?.let {
                                    FolioHaptics.warning(view)
                                    onDelete(it.id)
                                }
                            }
                        ) {
                            Text("Remove", color = semantic.exceeded)
                        }
                    }
                }
            }

            // Quick templates when creating a new recurring item
            if (!isEditing) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Quick presets",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickRecurringTemplates.forEach { preset ->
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
                                            name = preset.name
                                            kind = preset.kind
                                            billingCycle = preset.cycle
                                            autoPay = preset.autoPay
                                            if (categories.any { it.id == preset.preferredCategoryId }) {
                                                selectedCategoryId = preset.preferredCategoryId
                                            }
                                        }
                                    )
                            ) {
                                Text(
                                    text = preset.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Name & Amount inputs
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 36) name = it },
                    label = { Text("Service or bill name") },
                    placeholder = { Text("e.g. Netflix, Internet, Rent") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    ),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { input ->
                        amountText = sanitizeDecimalInput(input)
                    },
                    label = { Text("Amount (${currency.code})") },
                    prefix = { Text(currency.prefixString()) },
                    supportingText = if (parsedAmountCents > 0L && billingCycle != BillingCycle.MONTHLY) {
                        {
                            val monthlyEq = billingCycle.monthlyEquivalentCents(parsedAmountCents)
                            Text(
                                text = "Monthly equivalent: ${LkrFormatter.format(monthlyEq)}/mo",
                                style = FolioNumericStyles.microMetric
                            )
                        }
                    } else {
                        null
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { keyboardController?.hide() }
                    ),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Kind & Billing Cycle selector card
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
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Type",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RecurringKind.entries.forEach { option ->
                                val isSelected = option == kind
                                val interaction = remember { MutableInteractionSource() }
                                Surface(
                                    shape = CircleShape,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    },
                                    border = if (isSelected) {
                                        BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
                                    } else {
                                        null
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .folioPressable(interaction, pressedScale = 0.96f)
                                        .clip(CircleShape)
                                        .clickable(
                                            interactionSource = interaction,
                                            indication = null,
                                            role = Role.RadioButton,
                                            onClick = {
                                                FolioHaptics.tap(view)
                                                kind = option
                                            }
                                        )
                                        .semantics { selected = isSelected }
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(vertical = 10.dp)
                                    ) {
                                        Text(
                                            text = option.label,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Billing cycle",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            BillingCycle.entries.forEach { cycle ->
                                val isSelected = cycle == billingCycle
                                val interaction = remember { MutableInteractionSource() }
                                Surface(
                                    shape = CircleShape,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .folioPressable(interaction, pressedScale = 0.95f)
                                        .clip(CircleShape)
                                        .clickable(
                                            interactionSource = interaction,
                                            indication = null,
                                            role = Role.RadioButton,
                                            onClick = {
                                                FolioHaptics.tap(view)
                                                billingCycle = cycle
                                            }
                                        )
                                        .semantics { selected = isSelected }
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(vertical = 9.dp)
                                    ) {
                                        Text(
                                            text = cycle.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Billing day",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Day $billingDay of the month",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilledTonalIconButton(
                                    onClick = {
                                        if (billingDay > 1) {
                                            FolioHaptics.tap(view)
                                            billingDay -= 1
                                        }
                                    },
                                    enabled = billingDay > 1,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Remove,
                                        contentDescription = "Earlier day",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                FilledTonalIconButton(
                                    onClick = {
                                        if (billingDay < 31) {
                                            FolioHaptics.tap(view)
                                            billingDay += 1
                                        }
                                    },
                                    enabled = billingDay < 31,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = "Later day",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Slider(
                            value = billingDay.toFloat(),
                            onValueChange = { raw ->
                                val nextDay = raw.roundToInt().coerceIn(1, 31)
                                if (nextDay != billingDay) {
                                    FolioHaptics.tap(view)
                                    billingDay = nextDay
                                }
                            },
                            valueRange = 1f..31f,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Linked Category picker
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Budget category",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(categories, key = { it.id }) { cat ->
                        val isSelected = cat.id == selectedCategoryId
                        val accentIdx = cat.accentIndex % semantic.categoryContainers.size
                        val bg = semantic.categoryContainers[accentIdx]
                        val fg = semantic.onCategoryContainers[accentIdx]
                        val accent = semantic.categoryAccents[accentIdx]
                        val interaction = remember { MutableInteractionSource() }

                        Surface(
                            shape = CircleShape,
                            color = if (isSelected) bg else MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isSelected) {
                                    accent.copy(alpha = 0.65f)
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                }
                            ),
                            modifier = Modifier
                                .folioPressable(interaction, pressedScale = 0.94f)
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = interaction,
                                    indication = null,
                                    role = Role.RadioButton,
                                    onClick = {
                                        FolioHaptics.tap(view)
                                        selectedCategoryId = cat.id
                                    }
                                )
                                .semantics { selected = isSelected }
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 6.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FolioMorphingPolygonBadge(
                                    icon = cat.iconKey.toImageVector(),
                                    contentDescription = null,
                                    restShape = cat.polygonKind,
                                    activeShape = FolioPolygonKind.CIRCLE,
                                    isMorphed = isSelected,
                                    containerColor = if (isSelected) accent else bg,
                                    contentColor = if (isSelected) MaterialTheme.colorScheme.surface else fg,
                                    size = 28.dp,
                                    iconSize = 15.dp
                                )
                                Text(
                                    text = cat.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isSelected) fg else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            // Auto-pay & Active toggles
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.38f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Switch) {
                                FolioHaptics.tap(view)
                                autoPay = !autoPay
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Auto-pay enabled",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Marks this charge as automatic on its due date",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = autoPay,
                            onCheckedChange = {
                                FolioHaptics.tap(view)
                                autoPay = it
                            }
                        )
                    }

                    if (isEditing) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f),
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(role = Role.Switch) {
                                    FolioHaptics.tap(view)
                                    isActive = !isActive
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Active plan",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Pause to keep the record without counting it toward totals",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = isActive,
                                onCheckedChange = {
                                    FolioHaptics.tap(view)
                                    isActive = it
                                }
                            )
                        }
                    }
                }
            }

            // Optional note
            OutlinedTextField(
                value = note,
                onValueChange = { if (it.length <= 60) note = it },
                label = { Text("Note (optional)") },
                placeholder = { Text("e.g. Shared family plan, account #") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = { keyboardController?.hide() }
                ),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            )

            // Primary CTA
            Button(
                onClick = {
                    FolioHaptics.confirm(view)
                    keyboardController?.hide()
                    onSave(
                        existingItem?.id,
                        name.trim(),
                        parsedAmountCents,
                        selectedCategoryId,
                        kind,
                        billingCycle,
                        billingDay,
                        isActive,
                        autoPay,
                        note.trim().takeIf { it.isNotEmpty() }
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
                    text = when {
                        !canSave -> if (isEditing) "Save changes" else "Add recurring"
                        isEditing -> "Save ${LkrFormatter.format(parsedAmountCents)}${billingCycle.shortSuffix}"
                        else -> "Add ${LkrFormatter.format(parsedAmountCents)}${billingCycle.shortSuffix}"
                    },
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

private fun sanitizeDecimalInput(raw: String): String {
    var seenDot = false
    var wholeCount = 0
    var fracCount = 0
    val sb = StringBuilder()
    for (ch in raw) {
        when {
            ch.isDigit() -> {
                if (!seenDot && wholeCount < 9) {
                    sb.append(ch)
                    wholeCount++
                } else if (seenDot && fracCount < 2) {
                    sb.append(ch)
                    fracCount++
                }
            }
            ch == '.' && !seenDot -> {
                seenDot = true
                if (sb.isEmpty()) sb.append('0')
                sb.append('.')
            }
        }
    }
    return sb.toString()
}

private fun parseDecimalAmountToCents(raw: String): Long {
    val parsed = raw.toDoubleOrNull() ?: return 0L
    if (parsed <= 0.0) return 0L
    return (parsed * 100.0).roundToLong()
}
