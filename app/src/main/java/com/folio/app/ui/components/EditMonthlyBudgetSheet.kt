package com.folio.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.folio.app.R
import com.folio.app.domain.BudgetHealth
import com.folio.app.domain.LkrFormatter
import com.folio.app.domain.MonthlyBudgetSnapshot
import com.folio.app.ui.motion.FolioHaptics
import com.folio.app.ui.motion.FolioRollingCurrencyText
import com.folio.app.ui.motion.folioPressable
import com.folio.app.ui.theme.FolioNumericStyles
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun EditMonthlyBudgetSheet(
    snapshot: MonthlyBudgetSnapshot,
    onSaveBudget: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val view = LocalView.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val currency = LkrFormatter.activeCurrency

    var draftBudgetCents by remember(snapshot.yearMonth, snapshot.totalBudgetCents, currency) {
        mutableLongStateOf(snapshot.totalBudgetCents.coerceAtLeast(currency.sliderBudgetStep * 100L))
    }
    var showCustomField by remember { mutableStateOf(false) }
    var customUnitsText by remember(snapshot.yearMonth, snapshot.totalBudgetCents, currency) {
        mutableStateOf((draftBudgetCents / 100L).toString())
    }
    val sliderMinUnits = currency.sliderBudgetMin
    val sliderStepUnits = currency.sliderBudgetStep
    var sliderMaxUnits by remember(snapshot.yearMonth, currency) {
        val initialUnits = (snapshot.totalBudgetCents / 100L).toFloat()
        mutableFloatStateOf(max(currency.sliderBudgetMax, initialUnits * 1.4f))
    }
    var lastHapticStep by remember(snapshot.yearMonth, currency) {
        mutableLongStateOf((draftBudgetCents / 100L) / sliderStepUnits)
    }

    val projectedRemaining = draftBudgetCents - snapshot.totalSpentCents
    val projectedRatio = if (draftBudgetCents > 0L) {
        snapshot.totalSpentCents.toFloat() / draftBudgetCents.toFloat()
    } else {
        0f
    }
    val projectedHealth = BudgetHealth.fromRatio(projectedRatio)
    val projectedSafeDaily = if (projectedRemaining <= 0L) {
        0L
    } else {
        ((projectedRemaining / 100.0) / snapshot.daysRemaining).roundToLong() * 100L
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
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Monthly budget",
                        style = MaterialTheme.typography.headlineSmallEmphasized,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = snapshot.monthDisplay,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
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

            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FolioRollingCurrencyText(
                        amountCents = draftBudgetCents,
                        textColor = MaterialTheme.colorScheme.onSurface,
                        prefixColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = projectedHealth.containerColor()
                        ) {
                            Text(
                                text = if (projectedRemaining >= 0L) {
                                    "${LkrFormatter.format(projectedRemaining)} left"
                                } else {
                                    "Over by ${LkrFormatter.format(abs(projectedRemaining))}"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = projectedHealth.onContainerColor(),
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                            )
                        }

                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Text(
                                text = "${LkrFormatter.format(projectedSafeDaily)}/day safe",
                                style = FolioNumericStyles.microMetric,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            Slider(
                value = (draftBudgetCents / 100f).coerceIn(sliderMinUnits, sliderMaxUnits),
                onValueChange = { rawUnits ->
                    val step = sliderStepUnits.toFloat()
                    val snappedUnits = ((rawUnits / step).roundToLong() * sliderStepUnits)
                        .coerceIn(sliderMinUnits.toLong(), sliderMaxUnits.toLong())
                    val newCents = snappedUnits * 100L
                    val stepKey = snappedUnits / sliderStepUnits
                    if (stepKey != lastHapticStep) {
                        FolioHaptics.tap(view)
                        lastHapticStep = stepKey
                    }
                    draftBudgetCents = newCents
                    customUnitsText = snappedUnits.toString()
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
                currency.quickBudgetDeltas.forEach { (label, deltaCents) ->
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
                                    val updated = (draftBudgetCents + deltaCents).coerceAtLeast(minCents)
                                    val updatedUnits = (updated / 100L).toFloat()
                                    if (updatedUnits > sliderMaxUnits) {
                                        sliderMaxUnits = updatedUnits * 1.25f
                                    }
                                    draftBudgetCents = updated
                                    customUnitsText = (updated / 100L).toString()
                                }
                            )
                    ) {
                        Text(
                            text = label,
                            style = FolioNumericStyles.microMetric,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }

                TextButton(
                    onClick = {
                        FolioHaptics.tap(view)
                        showCustomField = !showCustomField
                    },
                    shape = CircleShape
                ) {
                    Text(
                        text = if (showCustomField) "Hide exact" else "Exact",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            AnimatedVisibility(visible = showCustomField) {
                OutlinedTextField(
                    value = customUnitsText,
                    onValueChange = { input ->
                        val digitsOnly = input.filter { it.isDigit() }.take(9)
                        customUnitsText = digitsOnly
                        val units = digitsOnly.toLongOrNull()
                        if (units != null && units >= 1L) {
                            draftBudgetCents = units * 100L
                            if (units.toFloat() > sliderMaxUnits) {
                                sliderMaxUnits = units.toFloat() * 1.25f
                            }
                        }
                    },
                    label = { Text("Budget amount (${currency.code})") },
                    prefix = { Text(currency.prefixString()) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { keyboardController?.hide() }
                    ),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            LaunchedEffect(showCustomField) {
                if (!showCustomField) keyboardController?.hide()
            }

            Button(
                onClick = {
                    FolioHaptics.confirm(view)
                    keyboardController?.hide()
                    onSaveBudget(draftBudgetCents)
                },
                enabled = draftBudgetCents >= 100L,
                shapes = ButtonDefaults.shapes(
                    shape = CircleShape,
                    pressedShape = MaterialTheme.shapes.medium
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Text(
                    text = "Save ${LkrFormatter.format(draftBudgetCents)}",
                    style = MaterialTheme.typography.titleMediumEmphasized
                )
            }
        }
    }
}
