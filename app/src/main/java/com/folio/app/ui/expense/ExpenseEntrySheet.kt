package com.folio.app.ui.expense

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditCalendar
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.folio.app.R
import com.folio.app.data.SampleBudgetRepository
import com.folio.app.domain.BudgetCategory
import com.folio.app.domain.BudgetHealth
import com.folio.app.domain.ExpenseAmountInput
import com.folio.app.domain.LkrFormatter
import com.folio.app.domain.TransactionType
import com.folio.app.domain.WalletAccount
import com.folio.app.domain.computeBudgetSharePercent
import com.folio.app.domain.extractEditableNote
import com.folio.app.domain.formatExpenseDateChip
import com.folio.app.domain.isValidTransferAccounts
import com.folio.app.domain.recentNotesForCategory
import com.folio.app.domain.toUtcMidnightMillis
import com.folio.app.domain.utcMillisToLocalDate
import com.folio.app.ui.components.containerColor
import com.folio.app.ui.components.onContainerColor
import com.folio.app.ui.components.toImageVector
import com.folio.app.ui.dashboard.EditingExpenseTarget
import com.folio.app.ui.motion.FolioHaptics
import com.folio.app.ui.motion.FolioMorphingPolygonBadge
import com.folio.app.ui.motion.FolioMotionTokens
import com.folio.app.ui.motion.LocalFolioMotionConfig
import com.folio.app.ui.motion.folioPressable
import com.folio.app.ui.theme.FolioNumericStyles
import com.folio.app.ui.theme.FolioPolygonKind
import com.folio.app.ui.theme.FolioTheme
import com.folio.app.ui.theme.FolioThemeMode
import java.time.LocalDate
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseEntrySheet(
    categories: List<BudgetCategory>,
    defaultDate: LocalDate,
    referenceToday: LocalDate,
    initialCategoryId: String?,
    initialAccountId: String? = null,
    accountBalances: Map<String, Long> = emptyMap(),
    accounts: List<WalletAccount> = emptyList(),
    editingTarget: EditingExpenseTarget? = null,
    onDeleteExpense: ((EditingExpenseTarget) -> Unit)? = null,
    onDismiss: () -> Unit,
    onSaveExpense: (categoryId: String, amountCents: Long, date: LocalDate, note: String?) -> Unit = { _, _, _, _ -> },
    onSaveTransaction: ((categoryId: String, amountCents: Long, date: LocalDate, note: String?, type: TransactionType, accountId: String?, transferToAccountId: String?) -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp)
    ) {
        ExpenseEntrySheetContent(
            categories = categories,
            defaultDate = defaultDate,
            referenceToday = referenceToday,
            initialCategoryId = initialCategoryId,
            initialAccountId = initialAccountId,
            accountBalances = accountBalances,
            accounts = accounts,
            editingTarget = editingTarget,
            onDeleteExpense = onDeleteExpense,
            onDismiss = onDismiss,
            onSaveExpense = onSaveExpense,
            onSaveTransaction = onSaveTransaction
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ExpenseEntrySheetContent(
    categories: List<BudgetCategory>,
    defaultDate: LocalDate,
    referenceToday: LocalDate,
    initialCategoryId: String?,
    initialAccountId: String? = null,
    accountBalances: Map<String, Long> = emptyMap(),
    accounts: List<WalletAccount> = emptyList(),
    editingTarget: EditingExpenseTarget? = null,
    onDeleteExpense: ((EditingExpenseTarget) -> Unit)? = null,
    onDismiss: () -> Unit,
    onSaveExpense: (categoryId: String, amountCents: Long, date: LocalDate, note: String?) -> Unit = { _, _, _, _ -> },
    onSaveTransaction: ((categoryId: String, amountCents: Long, date: LocalDate, note: String?, type: TransactionType, accountId: String?, transferToAccountId: String?) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val config = LocalFolioMotionConfig.current
    val semantic = FolioTheme.semantic
    val view = LocalView.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val isEditing = editingTarget != null
    val activeAccounts = remember(accounts) { accounts.filterNot { it.isArchived } }
    var selectedType by remember(editingTarget?.transaction?.id) {
        mutableStateOf(editingTarget?.transaction?.type ?: TransactionType.EXPENSE)
    }
    var selectedAccountId by remember(editingTarget?.transaction?.id, initialAccountId, activeAccounts) {
        mutableStateOf(
            editingTarget?.transaction?.accountId
                ?: initialAccountId?.takeIf { id -> activeAccounts.any { it.id == id } }
                ?: activeAccounts.firstOrNull()?.id
        )
    }
    var selectedToAccountId by remember(editingTarget?.transaction?.id, activeAccounts) {
        val defaultFrom = editingTarget?.transaction?.accountId
            ?: initialAccountId?.takeIf { id -> activeAccounts.any { it.id == id } }
            ?: activeAccounts.firstOrNull()?.id
        mutableStateOf(
            editingTarget?.transaction?.transferToAccountId
                ?: activeAccounts.firstOrNull { it.id != defaultFrom }?.id
        )
    }

    val activeCategories = remember(categories, selectedType) {
        when (selectedType) {
            TransactionType.INCOME -> categories.filter { it.kind == TransactionType.INCOME }
                .ifEmpty { categories }
            TransactionType.EXPENSE -> categories.filter { it.kind == TransactionType.EXPENSE }
                .ifEmpty { categories }
            TransactionType.TRANSFER -> categories
        }
    }

    val initialCatId = editingTarget?.categoryId
        ?: initialCategoryId?.takeIf { id -> activeCategories.any { it.id == id } }
        ?: activeCategories.firstOrNull()?.id
        ?: categories.firstOrNull()?.id.orEmpty()
    val initialCatName = categories.firstOrNull { it.id == initialCatId }?.name.orEmpty()

    var amountInput by remember(editingTarget?.transaction?.id) {
        mutableStateOf(
            if (editingTarget != null) {
                ExpenseAmountInput.fromCents(editingTarget.transaction.amountCents)
            } else {
                ExpenseAmountInput()
            }
        )
    }
    var selectedCategoryId by remember(editingTarget?.transaction?.id, initialCategoryId, activeCategories) {
        mutableStateOf(
            if (activeCategories.any { it.id == initialCatId }) initialCatId
            else activeCategories.firstOrNull()?.id.orEmpty()
        )
    }
    var selectedDate by remember(editingTarget?.transaction?.id, defaultDate) {
        mutableStateOf(editingTarget?.transaction?.date ?: defaultDate)
    }
    var note by remember(editingTarget?.transaction?.id) {
        mutableStateOf(
            if (editingTarget != null) {
                extractEditableNote(editingTarget.transaction, initialCatName)
            } else {
                ""
            }
        )
    }
    var isEditingNote by remember { mutableStateOf(false) }
    var isDateStripExpanded by remember { mutableStateOf(false) }
    var showCalendarDialog by remember { mutableStateOf(false) }
    var rejectPulse by remember { mutableIntStateOf(0) }

    val selectedCategory = categories.firstOrNull { it.id == selectedCategoryId }

    val cdClose = stringResource(R.string.cd_close_expense_entry)
    val cdSelectDate = stringResource(R.string.cd_select_expense_date)
    val cdClearNote = stringResource(R.string.cd_clear_note)
    val cdBackspace = stringResource(R.string.cd_numpad_backspace)
    val cdDeleteExpense = stringResource(R.string.cd_delete_expense)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .imePadding()
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Header Row: Title, Date Pill, Delete (when editing), Close Button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val headerTitle = if (isEditing) {
                when (selectedType) {
                    TransactionType.EXPENSE -> "Edit expense"
                    TransactionType.INCOME -> "Edit income"
                    TransactionType.TRANSFER -> "Edit transfer"
                }
            } else {
                when (selectedType) {
                    TransactionType.EXPENSE -> "New expense"
                    TransactionType.INCOME -> "New income"
                    TransactionType.TRANSFER -> "New transfer"
                }
            }
            Text(
                text = headerTitle,
                style = MaterialTheme.typography.headlineSmallEmphasized,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DateSelectorPill(
                    label = formatExpenseDateChip(selectedDate, referenceToday),
                    isExpanded = isDateStripExpanded,
                    contentDescription = cdSelectDate,
                    onClick = {
                        FolioHaptics.tap(view)
                        if (isEditingNote) {
                            isEditingNote = false
                            keyboardController?.hide()
                        }
                        isDateStripExpanded = !isDateStripExpanded
                    }
                )

                if (editingTarget != null && onDeleteExpense != null) {
                    FilledTonalIconButton(
                        onClick = {
                            FolioHaptics.warning(view)
                            keyboardController?.hide()
                            onDeleteExpense(editingTarget)
                        },
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = semantic.exceededContainer,
                            contentColor = semantic.onExceededContainer
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = cdDeleteExpense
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
                        contentDescription = cdClose
                    )
                }
            }
        }

        // 2. Expandable Quick-Date Strip
        AnimatedVisibility(
            visible = isDateStripExpanded,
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
            QuickDateChipRow(
                selectedDate = selectedDate,
                referenceToday = referenceToday,
                onSelectQuickDate = { newDate ->
                    FolioHaptics.tap(view)
                    selectedDate = newDate
                    isDateStripExpanded = false
                },
                onOpenCalendar = {
                    FolioHaptics.tap(view)
                    showCalendarDialog = true
                }
            )
        }

        // 3. Hero Amount Stage + Live Budget / Wallet Impact Pill
        val existingAmountInSelectedCat = if (editingTarget?.categoryId == selectedCategoryId) {
            editingTarget.transaction.amountCents
        } else {
            0L
        }
        val selectedAccount = activeAccounts.firstOrNull { it.id == selectedAccountId }
        val selectedToAccount = activeAccounts.firstOrNull { it.id == selectedToAccountId }
        AmountDisplayStage(
            amountInput = amountInput,
            selectedType = selectedType,
            selectedCategory = selectedCategory,
            selectedAccount = selectedAccount,
            selectedToAccount = selectedToAccount,
            accountBalances = accountBalances,
            activeAccountCount = activeAccounts.size,
            existingAmountInCategoryCents = existingAmountInSelectedCat,
            rejectPulse = rejectPulse,
            modifier = Modifier.padding(horizontal = 20.dp)
        )

        // 3b. Transaction Type Switcher (Expense | Income | Transfer)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TransactionType.entries.forEach { txType ->
                val isSelected = txType == selectedType
                val typeInteraction = remember(txType) { MutableInteractionSource() }
                Surface(
                    shape = CircleShape,
                    color = if (isSelected) semantic.obsidianSurface else MaterialTheme.colorScheme.surface,
                    border = if (isSelected) null else BorderStroke(1.dp, semantic.cardBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .folioPressable(typeInteraction, pressedScale = 0.96f)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = typeInteraction,
                            indication = null,
                            role = Role.Tab,
                            onClick = {
                                FolioHaptics.tap(view)
                                selectedType = txType
                                if (txType == TransactionType.TRANSFER &&
                                    (selectedToAccountId == null || selectedToAccountId == selectedAccountId)
                                ) {
                                    selectedToAccountId = activeAccounts.firstOrNull { it.id != selectedAccountId }?.id
                                }
                                val nextCats = when (txType) {
                                    TransactionType.INCOME -> categories.filter { it.kind == TransactionType.INCOME }.ifEmpty { categories }
                                    TransactionType.EXPENSE -> categories.filter { it.kind == TransactionType.EXPENSE }.ifEmpty { categories }
                                    TransactionType.TRANSFER -> categories
                                }
                                if (nextCats.none { it.id == selectedCategoryId }) {
                                    selectedCategoryId = nextCats.firstOrNull()?.id.orEmpty()
                                }
                            }
                        )
                        .semantics { selected = isSelected }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = txType.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isSelected) semantic.onObsidian else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 3c. Wallet Account Selector Strip
        if (activeAccounts.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                item(key = "wallet_label") {
                    Text(
                        text = if (selectedType == TransactionType.TRANSFER) "From:" else "Wallet:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                items(activeAccounts, key = { "from_${it.id}" }) { account ->
                    val isSelected = account.id == selectedAccountId
                    val accInteraction = remember(account.id) { MutableInteractionSource() }
                    val balanceLabel = accountBalances[account.id]?.let { " · ${LkrFormatter.format(it)}" }.orEmpty()
                    Surface(
                        shape = CircleShape,
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) MaterialTheme.colorScheme.primary else semantic.cardBorder
                        ),
                        modifier = Modifier
                            .folioPressable(accInteraction, pressedScale = 0.96f)
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = accInteraction,
                                indication = null,
                                role = Role.RadioButton,
                                onClick = {
                                    FolioHaptics.tap(view)
                                    selectedAccountId = account.id
                                    if (selectedType == TransactionType.TRANSFER && selectedToAccountId == account.id) {
                                        selectedToAccountId = activeAccounts.firstOrNull { it.id != account.id }?.id
                                    }
                                }
                            )
                    ) {
                        Text(
                            text = "${account.name}$balanceLabel",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            if (selectedType == TransactionType.TRANSFER && activeAccounts.size >= 2) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    item(key = "wallet_to_label") {
                        Text(
                            text = "To:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    items(activeAccounts, key = { "to_${it.id}" }) { account ->
                        val isSelected = account.id == selectedToAccountId
                        val accInteraction = remember("to_${account.id}") { MutableInteractionSource() }
                        val balanceLabel = accountBalances[account.id]?.let { " · ${LkrFormatter.format(it)}" }.orEmpty()
                        Surface(
                            shape = CircleShape,
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary else semantic.cardBorder
                            ),
                            modifier = Modifier
                                .folioPressable(accInteraction, pressedScale = 0.96f)
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = accInteraction,
                                    indication = null,
                                    role = Role.RadioButton,
                                    onClick = {
                                        FolioHaptics.tap(view)
                                        selectedToAccountId = account.id
                                    }
                                )
                        ) {
                            Text(
                                text = "${account.name}$balanceLabel",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // 4. One-Tap Morphing Category Chips (hidden for direct wallet Transfers)
        if (selectedType != TransactionType.TRANSFER) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(
                    items = activeCategories,
                    key = { it.id }
                ) { category ->
                    CategorySelectorChip(
                        category = category,
                        isSelected = category.id == selectedCategoryId,
                        onClick = {
                            FolioHaptics.tap(view)
                            selectedCategoryId = category.id
                        }
                    )
                }
            }
        }

        // 5. Optional Note Strip (toggles inline editor without colliding with numpad)
        val recentNotes = remember(selectedCategory, selectedType) {
            if (selectedType == TransactionType.TRANSFER) emptyList()
            else recentNotesForCategory(selectedCategory)
        }
        NoteInputStrip(
            note = note,
            isEditing = isEditingNote,
            recentNotes = recentNotes,
            cdClearNote = cdClearNote,
            onStartEditing = {
                FolioHaptics.tap(view)
                isDateStripExpanded = false
                isEditingNote = true
            },
            onNoteChange = { note = it },
            onSelectSuggestion = { suggestion ->
                FolioHaptics.tap(view)
                note = suggestion
                keyboardController?.hide()
                isEditingNote = false
            },
            onClearNote = {
                FolioHaptics.tap(view)
                note = ""
            },
            onFinishEditing = {
                FolioHaptics.tap(view)
                keyboardController?.hide()
                isEditingNote = false
            },
            modifier = Modifier.padding(horizontal = 20.dp)
        )

        // 6. Tactile Expressive Numpad (collapses smoothly when typing a note)
        AnimatedVisibility(
            visible = !isEditingNote,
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
            ExpressiveNumpad(
                cdBackspace = cdBackspace,
                onDigit = { digit ->
                    val next = amountInput.appendDigit(digit)
                    if (next != amountInput) {
                        FolioHaptics.tap(view)
                        amountInput = next
                    } else {
                        FolioHaptics.warning(view)
                        rejectPulse++
                    }
                },
                onDecimal = {
                    val next = amountInput.appendDecimal()
                    if (next != amountInput) {
                        FolioHaptics.tap(view)
                        amountInput = next
                    } else {
                        FolioHaptics.warning(view)
                        rejectPulse++
                    }
                },
                onBackspace = {
                    if (!amountInput.isEmpty) {
                        FolioHaptics.tap(view)
                        amountInput = amountInput.backspace()
                    }
                },
                onClearAll = {
                    if (!amountInput.isEmpty) {
                        FolioHaptics.warning(view)
                        amountInput = amountInput.clear()
                    }
                },
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        }

        // 7. Primary Expressive Pill CTA
        val hasValidTransfer = isValidTransferAccounts(
            fromAccountId = selectedAccountId,
            toAccountId = selectedToAccountId,
            activeAccountCount = activeAccounts.size
        )
        val canSave = amountInput.isValidPositive &&
            if (selectedType == TransactionType.TRANSFER) {
                hasValidTransfer
            } else {
                selectedCategoryId.isNotEmpty()
            }
        Button(
            onClick = {
                FolioHaptics.confirm(view)
                keyboardController?.hide()
                val cleanedNote = note.takeIf { it.isNotBlank() }
                val finalCatId = selectedCategoryId.ifEmpty { categories.firstOrNull()?.id.orEmpty() }
                if (onSaveTransaction != null) {
                    onSaveTransaction(
                        finalCatId,
                        amountInput.cents,
                        selectedDate,
                        cleanedNote,
                        selectedType,
                        selectedAccountId,
                        if (selectedType == TransactionType.TRANSFER) selectedToAccountId else null
                    )
                } else {
                    onSaveExpense(
                        finalCatId,
                        amountInput.cents,
                        selectedDate,
                        cleanedNote
                    )
                }
            },
            enabled = canSave,
            colors = ButtonDefaults.buttonColors(
                containerColor = semantic.obsidianSurface,
                contentColor = semantic.onObsidian
            ),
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
                    selectedType == TransactionType.TRANSFER && activeAccounts.size < 2 -> "Add a second wallet first"
                    selectedType == TransactionType.TRANSFER && !hasValidTransfer -> "Pick two different wallets"
                    !amountInput.isValidPositive -> "Enter an amount"
                    isEditing -> "Save ${LkrFormatter.format(amountInput.cents)}"
                    selectedType == TransactionType.INCOME -> "Add income ${LkrFormatter.format(amountInput.cents)}"
                    selectedType == TransactionType.TRANSFER -> "Transfer ${LkrFormatter.format(amountInput.cents)}"
                    else -> "Add ${LkrFormatter.format(amountInput.cents)}"
                },
                style = MaterialTheme.typography.titleMediumEmphasized,
                maxLines = 1,
                softWrap = false
            )
        }
    }

    if (showCalendarDialog) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = selectedDate.toUtcMidnightMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showCalendarDialog = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            selectedDate = utcMillisToLocalDate(millis)
                        }
                        FolioHaptics.tap(view)
                        showCalendarDialog = false
                        isDateStripExpanded = false
                    }
                ) {
                    Text("Select")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        FolioHaptics.tap(view)
                        showCalendarDialog = false
                    }
                ) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun DateSelectorPill(
    label: String,
    isExpanded: Boolean,
    contentDescription: String,
    onClick: () -> Unit
) {
    val config = LocalFolioMotionConfig.current
    val interactionSource = remember { MutableInteractionSource() }
    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = FolioMotionTokens.spatialSnappy(config),
        label = "dateChevronRotation"
    )
    val bgColor by animateColorAsState(
        targetValue = if (isExpanded) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        animationSpec = FolioMotionTokens.effectsFast(config),
        label = "datePillBg"
    )
    val fgColor by animateColorAsState(
        targetValue = if (isExpanded) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        animationSpec = FolioMotionTokens.effectsFast(config),
        label = "datePillFg"
    )

    Surface(
        shape = CircleShape,
        color = bgColor,
        modifier = Modifier
            .folioPressable(interactionSource, pressedScale = 0.94f)
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .semantics { this.contentDescription = contentDescription }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.CalendarToday,
                contentDescription = null,
                tint = fgColor,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = fgColor,
                maxLines = 1,
                softWrap = false
            )
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = fgColor,
                modifier = Modifier
                    .size(16.dp)
                    .graphicsLayer { rotationZ = chevronRotation }
            )
        }
    }
}

@Composable
private fun QuickDateChipRow(
    selectedDate: LocalDate,
    referenceToday: LocalDate,
    onSelectQuickDate: (LocalDate) -> Unit,
    onOpenCalendar: () -> Unit
) {
    val quickOptions = remember(referenceToday) {
        listOf(
            "Today" to referenceToday,
            "Yesterday" to referenceToday.minusDays(1),
            "2 days ago" to referenceToday.minusDays(2)
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        quickOptions.forEach { (label, date) ->
            val isSelected = selectedDate == date
            val interactionSource = remember { MutableInteractionSource() }
            Surface(
                shape = CircleShape,
                color = if (isSelected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLowest
                },
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    }
                ),
                modifier = Modifier
                    .folioPressable(interactionSource, pressedScale = 0.94f)
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.RadioButton,
                        onClick = { onSelectQuickDate(date) }
                    )
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }

        val calendarInteraction = remember { MutableInteractionSource() }
        val isCustomDate = quickOptions.none { it.second == selectedDate }
        Surface(
            shape = CircleShape,
            color = if (isCustomDate) {
                MaterialTheme.colorScheme.tertiaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            },
            modifier = Modifier
                .folioPressable(calendarInteraction, pressedScale = 0.94f)
                .clip(CircleShape)
                .clickable(
                    interactionSource = calendarInteraction,
                    indication = null,
                    role = Role.Button,
                    onClick = onOpenCalendar
                )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.EditCalendar,
                    contentDescription = null,
                    tint = if (isCustomDate) {
                        MaterialTheme.colorScheme.onTertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Pick date",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isCustomDate) {
                        MaterialTheme.colorScheme.onTertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun AmountDisplayStage(
    amountInput: ExpenseAmountInput,
    selectedType: TransactionType,
    selectedCategory: BudgetCategory?,
    selectedAccount: WalletAccount?,
    selectedToAccount: WalletAccount?,
    accountBalances: Map<String, Long>,
    activeAccountCount: Int,
    existingAmountInCategoryCents: Long,
    rejectPulse: Int = 0,
    modifier: Modifier = Modifier
) {
    val config = LocalFolioMotionConfig.current
    val digits = amountInput.formattedDigits
    val digitPop = remember { Animatable(1f) }
    val shakeOffsetDp = remember { Animatable(0f) }

    LaunchedEffect(amountInput.rawInput, config.reducedMotion) {
        if (!config.reducedMotion && amountInput.rawInput.isNotEmpty()) {
            digitPop.snapTo(1.03f)
            digitPop.animateTo(1f, FolioMotionTokens.spatialSnappy(config))
        } else {
            digitPop.snapTo(1f)
        }
    }

    LaunchedEffect(rejectPulse, config.reducedMotion) {
        if (rejectPulse > 0 && !config.reducedMotion) {
            shakeOffsetDp.snapTo(0f)
            shakeOffsetDp.animateTo(7f, tween(45, easing = FastOutSlowInEasing))
            shakeOffsetDp.animateTo(-6f, tween(55, easing = FastOutSlowInEasing))
            shakeOffsetDp.animateTo(3.5f, tween(55, easing = FastOutSlowInEasing))
            shakeOffsetDp.animateTo(0f, tween(55, easing = FastOutSlowInEasing))
        } else {
            shakeOffsetDp.snapTo(0f)
        }
    }

    val adaptiveFontSize = when {
        digits.length <= 6 -> FolioNumericStyles.heroBalance.fontSize
        digits.length <= 8 -> 40.sp
        digits.length <= 10 -> 34.sp
        else -> 30.sp
    }

    val numeralColor = if (amountInput.isEmpty) {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.52f)
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    val prefixColor = if (amountInput.isEmpty) {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.52f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val currency = LkrFormatter.activeCurrency
            Row(
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier.graphicsLayer {
                    val s = digitPop.value
                    scaleX = s
                    scaleY = s
                    translationX = shakeOffsetDp.value.dp.toPx()
                }
            ) {
                Text(
                    text = currency.symbol,
                    style = FolioNumericStyles.heroCurrencyPrefix,
                    color = prefixColor,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.alignByBaseline()
                )
                Spacer(modifier = Modifier.width(if (currency.spaceAfterSymbol) 8.dp else 3.dp))
                Text(
                    text = digits,
                    style = FolioNumericStyles.heroBalance.copy(
                        fontSize = adaptiveFontSize,
                        lineHeight = (adaptiveFontSize.value + 4f).sp
                    ),
                    color = numeralColor,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.alignByBaseline()
                )
            }

            val showImpactPill = when (selectedType) {
                TransactionType.EXPENSE -> selectedCategory != null
                TransactionType.INCOME -> selectedAccount != null
                TransactionType.TRANSFER -> true
            }
            if (showImpactPill) {
                Spacer(modifier = Modifier.height(10.dp))
                LiveBudgetImpactBadge(
                    selectedType = selectedType,
                    category = selectedCategory,
                    selectedAccount = selectedAccount,
                    selectedToAccount = selectedToAccount,
                    accountBalances = accountBalances,
                    activeAccountCount = activeAccountCount,
                    pendingAmountCents = amountInput.cents,
                    existingAmountInCategoryCents = existingAmountInCategoryCents
                )
            }
        }
    }
}

@Composable
private fun LiveBudgetImpactBadge(
    selectedType: TransactionType,
    category: BudgetCategory?,
    selectedAccount: WalletAccount?,
    selectedToAccount: WalletAccount?,
    accountBalances: Map<String, Long>,
    activeAccountCount: Int,
    pendingAmountCents: Long,
    existingAmountInCategoryCents: Long
) {
    val config = LocalFolioMotionConfig.current
    val semantic = FolioTheme.semantic

    val targetContainer: Color
    val targetText: Color
    val impactText: String

    when (selectedType) {
        TransactionType.EXPENSE -> {
            val cat = category ?: return
            val baseSpent = (cat.spentCents - existingAmountInCategoryCents).coerceAtLeast(0L)
            val projectedSpent = baseSpent + pendingAmountCents
            val projectedRemaining = cat.limitCents - projectedSpent
            val projectedRatio = if (cat.limitCents > 0L) {
                projectedSpent.toFloat() / cat.limitCents.toFloat()
            } else {
                0f
            }
            val projectedHealth = BudgetHealth.fromRatio(projectedRatio)
            targetContainer = projectedHealth.containerColor()
            targetText = projectedHealth.onContainerColor()
            impactText = if (pendingAmountCents <= 0L) {
                if (cat.remainingCents >= 0L) {
                    "${cat.name} · ${LkrFormatter.format(cat.remainingCents)} left"
                } else {
                    "${cat.name} · ${LkrFormatter.format(abs(cat.remainingCents))} over ${LkrFormatter.format(cat.limitCents)} cap"
                }
            } else {
                if (projectedRemaining >= 0L) {
                    val sharePart = if (cat.limitCents > 0L) {
                        "${computeBudgetSharePercent(pendingAmountCents, cat.limitCents)}% of cap · "
                    } else {
                        ""
                    }
                    "${cat.name} · $sharePart${LkrFormatter.format(projectedRemaining)} left"
                } else {
                    "${cat.name} · ${LkrFormatter.format(abs(projectedRemaining))} over ${LkrFormatter.format(cat.limitCents)} cap"
                }
            }
        }

        TransactionType.INCOME -> {
            val acc = selectedAccount ?: return
            val currentBalance = accountBalances[acc.id] ?: acc.initialBalanceCents
            targetContainer = semantic.underBudgetContainer
            targetText = semantic.onUnderBudgetContainer
            impactText = if (pendingAmountCents <= 0L) {
                "Adds to ${acc.name} · ${LkrFormatter.format(currentBalance)}"
            } else {
                "${acc.name} · ${LkrFormatter.format(currentBalance)} → ${LkrFormatter.format(currentBalance + pendingAmountCents)}"
            }
        }

        TransactionType.TRANSFER -> {
            val isValid = isValidTransferAccounts(
                fromAccountId = selectedAccount?.id,
                toAccountId = selectedToAccount?.id,
                activeAccountCount = activeAccountCount
            )
            if (!isValid || selectedAccount == null || selectedToAccount == null) {
                targetContainer = semantic.approachingContainer
                targetText = semantic.onApproachingContainer
                impactText = if (activeAccountCount < 2) {
                    "Add a second wallet to transfer"
                } else {
                    "Pick two different wallets"
                }
            } else {
                val fromBal = accountBalances[selectedAccount.id] ?: selectedAccount.initialBalanceCents
                val toBal = accountBalances[selectedToAccount.id] ?: selectedToAccount.initialBalanceCents
                targetContainer = MaterialTheme.colorScheme.surfaceContainerHigh
                targetText = MaterialTheme.colorScheme.onSurface
                impactText = if (pendingAmountCents <= 0L) {
                    "${selectedAccount.name} → ${selectedToAccount.name}"
                } else {
                    "${selectedAccount.name} ${LkrFormatter.format(fromBal - pendingAmountCents)} → ${selectedToAccount.name} ${LkrFormatter.format(toBal + pendingAmountCents)}"
                }
            }
        }
    }

    val badgeContainer by animateColorAsState(
        targetValue = targetContainer,
        animationSpec = FolioMotionTokens.effectsDefault(config),
        label = "impactBadgeBg"
    )
    val badgeText by animateColorAsState(
        targetValue = targetText,
        animationSpec = FolioMotionTokens.effectsDefault(config),
        label = "impactBadgeFg"
    )

    Surface(
        shape = CircleShape,
        color = badgeContainer
    ) {
        Text(
            text = impactText,
            style = MaterialTheme.typography.labelMedium,
            color = badgeText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun CategorySelectorChip(
    category: BudgetCategory,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val config = LocalFolioMotionConfig.current
    val semantic = FolioTheme.semantic
    val interactionSource = remember { MutableInteractionSource() }

    val accentIndex = category.accentIndex % semantic.categoryContainers.size
    val selectedContainer = semantic.categoryContainers[accentIndex]
    val selectedOnContainer = semantic.onCategoryContainers[accentIndex]
    val selectedAccent = semantic.categoryAccents[accentIndex]

    val containerColor by animateColorAsState(
        targetValue = if (isSelected) {
            selectedContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        animationSpec = FolioMotionTokens.effectsFast(config),
        label = "catChipBg_${category.id}"
    )
    val labelColor by animateColorAsState(
        targetValue = if (isSelected) {
            selectedOnContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        animationSpec = FolioMotionTokens.effectsFast(config),
        label = "catChipFg_${category.id}"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) {
            selectedAccent.copy(alpha = 0.65f)
        } else {
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        },
        animationSpec = FolioMotionTokens.effectsFast(config),
        label = "catChipBorder_${category.id}"
    )

    Surface(
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .folioPressable(interactionSource, pressedScale = 0.94f)
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.RadioButton,
                onClick = onClick
            )
            .semantics { this.selected = isSelected }
    ) {
        Row(
            modifier = Modifier.padding(start = 6.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FolioMorphingPolygonBadge(
                icon = category.iconKey.toImageVector(),
                contentDescription = null,
                restShape = category.polygonKind,
                activeShape = FolioPolygonKind.CIRCLE,
                isMorphed = isSelected,
                containerColor = if (isSelected) selectedAccent else selectedContainer,
                contentColor = if (isSelected) MaterialTheme.colorScheme.surface else selectedOnContainer,
                size = 28.dp,
                iconSize = 15.dp
            )
            Text(
                text = category.name,
                style = MaterialTheme.typography.labelLarge,
                color = labelColor,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun NoteInputStrip(
    note: String,
    isEditing: Boolean,
    recentNotes: List<String>,
    cdClearNote: String,
    onStartEditing: () -> Unit,
    onNoteChange: (String) -> Unit,
    onSelectSuggestion: (String) -> Unit,
    onClearNote: () -> Unit,
    onFinishEditing: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (isEditing) {
        val focusRequester = remember { FocusRequester() }
        LaunchedEffect(Unit) {
            focusRequester.requestFocus()
        }

        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = note,
                    onValueChange = { updated ->
                        if (updated.length <= 60) onNoteChange(updated)
                    },
                    placeholder = {
                        Text(
                            text = "Merchant or note (e.g. Coffee Shop)",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { onFinishEditing() }
                    ),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester)
                )

                FilledTonalButton(
                    onClick = onFinishEditing,
                    shape = CircleShape
                ) {
                    Text(
                        text = "Done",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            if (recentNotes.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(recentNotes, key = { "note_sug_$it" }) { suggestion ->
                        val interaction = remember(suggestion) { MutableInteractionSource() }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier
                                .folioPressable(interaction, pressedScale = 0.95f)
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = interaction,
                                    indication = null,
                                    role = Role.Button,
                                    onClick = { onSelectSuggestion(suggestion) }
                                )
                        ) {
                            Text(
                                text = suggestion,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    } else {
        val interactionSource = remember { MutableInteractionSource() }
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = modifier
                .fillMaxWidth()
                .folioPressable(interactionSource, pressedScale = 0.98f)
                .clip(RoundedCornerShape(20.dp))
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onStartEditing
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EditNote,
                        contentDescription = null,
                        tint = if (note.isNotBlank()) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = note.ifBlank { "Add a note (optional)" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (note.isNotBlank()) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (note.isNotBlank()) {
                    IconButton(
                        onClick = onClearNote,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = cdClearNote,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpressiveNumpad(
    cdBackspace: String,
    onDigit: (Char) -> Unit,
    onDecimal: () -> Unit,
    onBackspace: () -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val digitRows = listOf(
            listOf('1', '2', '3'),
            listOf('4', '5', '6'),
            listOf('7', '8', '9')
        )
        digitRows.forEach { rowDigits ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowDigits.forEach { digit ->
                    NumpadKey(
                        label = digit.toString(),
                        onClick = { onDigit(digit) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            NumpadKey(
                label = ".",
                onClick = onDecimal,
                modifier = Modifier.weight(1f)
            )
            NumpadKey(
                label = "0",
                onClick = { onDigit('0') },
                modifier = Modifier.weight(1f)
            )
            NumpadBackspaceKey(
                contentDescription = cdBackspace,
                onClick = onBackspace,
                onLongClick = onClearAll,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

private val NumpadKeyShape = RoundedCornerShape(24.dp)

@Composable
private fun NumpadKey(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }

    Surface(
        shape = NumpadKeyShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
        modifier = modifier
            .height(54.dp)
            .folioPressable(interactionSource, pressedScale = 0.94f)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = FolioNumericStyles.bentoMetric,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NumpadBackspaceKey(
    contentDescription: String,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }

    Surface(
        shape = NumpadKeyShape,
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = modifier
            .height(54.dp)
            .folioPressable(interactionSource, pressedScale = 0.94f)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .semantics { this.contentDescription = contentDescription }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Backspace,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ExpenseEntrySheetLightPreview() {
    val snap = SampleBudgetRepository().snapshots.value.last()
    FolioTheme(themeMode = FolioThemeMode.LIGHT) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
            ExpenseEntrySheetContent(
                categories = snap.categories,
                defaultDate = snap.yearMonth.atDay(snap.dayOfMonth),
                referenceToday = snap.yearMonth.atDay(snap.dayOfMonth),
                initialCategoryId = snap.categories.first().id,
                onDismiss = {},
                onSaveExpense = { _, _, _, _ -> }
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ExpenseEntrySheetDarkPreview() {
    val snap = SampleBudgetRepository().snapshots.value.last()
    FolioTheme(themeMode = FolioThemeMode.DARK) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
            ExpenseEntrySheetContent(
                categories = snap.categories,
                defaultDate = snap.yearMonth.atDay(snap.dayOfMonth),
                referenceToday = snap.yearMonth.atDay(snap.dayOfMonth),
                initialCategoryId = snap.categories.first().id,
                onDismiss = {},
                onSaveExpense = { _, _, _, _ -> }
            )
        }
    }
}
