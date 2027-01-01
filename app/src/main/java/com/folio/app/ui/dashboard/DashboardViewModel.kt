package com.folio.app.ui.dashboard

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.folio.app.data.AndroidFileFolioStorage
import com.folio.app.data.DeletedExpenseRecord
import com.folio.app.data.LoggedRecurringRecord
import com.folio.app.data.SampleBudgetRepository
import com.folio.app.data.WalletDataImporter
import com.folio.app.data.WalletImportMode
import com.folio.app.data.WalletImportPreview
import com.folio.app.data.WalletImportResult
import com.folio.app.domain.AccountType
import com.folio.app.domain.BillingCycle
import com.folio.app.domain.BudgetCategory
import com.folio.app.domain.BudgetHealth
import com.folio.app.domain.CategoryIconKey
import com.folio.app.domain.ExpenseTransaction
import com.folio.app.domain.FolioCurrency
import com.folio.app.domain.LkrFormatter
import com.folio.app.domain.MonthlyBudgetSnapshot
import com.folio.app.domain.RecurringExpense
import com.folio.app.domain.RecurringKind
import com.folio.app.domain.RecurringSummary
import com.folio.app.domain.TransactionType
import com.folio.app.domain.WalletAccount
import com.folio.app.domain.WalletSummary
import com.folio.app.domain.buildExpenseTitleAndMerchant
import com.folio.app.domain.computeRecurringSummary
import com.folio.app.domain.computeWalletSummary
import com.folio.app.ui.motion.FolioHaptics
import com.folio.app.ui.theme.FolioPolygonKind
import com.folio.app.ui.theme.FolioThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID

@Immutable
data class EditingExpenseTarget(
    val monthIndex: Int,
    val categoryId: String,
    val transaction: ExpenseTransaction
)

@Immutable
sealed interface BannerUndoAction {
    data class RemoveAdded(
        val monthIndex: Int,
        val categoryId: String,
        val transactionId: String
    ) : BannerUndoAction

    data class RestoreDeleted(
        val record: DeletedExpenseRecord
    ) : BannerUndoAction

    data class RestoreDeletedRecurring(
        val item: RecurringExpense
    ) : BannerUndoAction

    data class UndoLoggedRecurring(
        val record: LoggedRecurringRecord
    ) : BannerUndoAction
}

@Immutable
data class FolioBannerFeedback(
    val id: String,
    val message: String,
    val undoAction: BannerUndoAction? = null
)

@Immutable
data class DashboardUiState(
    val snapshot: MonthlyBudgetSnapshot,
    val allSnapshots: List<MonthlyBudgetSnapshot>,
    val previousMonthSnapshot: MonthlyBudgetSnapshot?,
    val selectedMonthIndex: Int,
    val monthCount: Int,
    val canGoPrevious: Boolean,
    val canGoNext: Boolean,
    val expandedCategory: BudgetCategory?,
    val sortedCategories: List<BudgetCategory>,
    val themeMode: FolioThemeMode,
    val dynamicColorEnabled: Boolean,
    val currency: FolioCurrency,
    val hasCompletedOnboarding: Boolean,
    val hasCompletedTutorial: Boolean,
    val isTutorialOpen: Boolean,
    val isSampleDataLoaded: Boolean,
    val hapticsEnabled: Boolean,
    val reducedMotionEnabled: Boolean,
    val warningThresholdPercent: Int,
    val isExpenseSheetOpen: Boolean,
    val preselectedCategoryId: String?,
    val editingExpense: EditingExpenseTarget?,
    val isMonthlyBudgetSheetOpen: Boolean,
    val isMonthPickerOpen: Boolean,
    val isSettingsOpen: Boolean,
    val isCurrencyPickerOpen: Boolean,
    val editingCategoryBudget: BudgetCategory?,
    val isCreatingCategory: Boolean,
    val recurringItems: List<RecurringExpense>,
    val recurringSummary: RecurringSummary,
    val editingRecurringItem: RecurringExpense?,
    val isCreatingRecurring: Boolean,
    val bannerFeedback: FolioBannerFeedback?,
    val accounts: List<WalletAccount> = emptyList(),
    val walletSummary: WalletSummary = WalletSummary(emptyList(), 0L),
    val editingAccount: WalletAccount? = null,
    val isCreatingAccount: Boolean = false,
    val pendingImportPreview: WalletImportPreview? = null,
    val lastUsedCategoryId: String? = null,
    val lastUsedAccountId: String? = null
)

private data class DashboardControlState(
    val selectedMonthIndex: Int = 2,
    val expandedCategoryId: String? = null,
    val themeMode: FolioThemeMode = FolioThemeMode.SYSTEM,
    val dynamicColorEnabled: Boolean = false,
    val currency: FolioCurrency = FolioCurrency.LKR,
    val hasCompletedOnboarding: Boolean = false,
    val hasCompletedTutorial: Boolean = false,
    val isTutorialOpen: Boolean = false,
    val isSampleDataLoaded: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val reducedMotionEnabled: Boolean = false,
    val warningThresholdPercent: Int = 75,
    val isExpenseSheetOpen: Boolean = false,
    val preselectedCategoryId: String? = null,
    val editingExpense: EditingExpenseTarget? = null,
    val isMonthlyBudgetSheetOpen: Boolean = false,
    val isMonthPickerOpen: Boolean = false,
    val isSettingsOpen: Boolean = false,
    val isCurrencyPickerOpen: Boolean = false,
    val editingCategoryBudgetId: String? = null,
    val isCreatingCategory: Boolean = false,
    val editingRecurringId: String? = null,
    val isCreatingRecurring: Boolean = false,
    val editingAccountId: String? = null,
    val isCreatingAccount: Boolean = false,
    val pendingImportPreview: WalletImportPreview? = null,
    val bannerFeedback: FolioBannerFeedback? = null,
    val lastUsedCategoryId: String? = null,
    val lastUsedAccountId: String? = null
)

private data class PersistSlice(
    val snapshots: List<MonthlyBudgetSnapshot>,
    val recurringItems: List<RecurringExpense>,
    val accounts: List<WalletAccount>,
    val selectedMonthIndex: Int,
    val themeMode: FolioThemeMode,
    val dynamicColorEnabled: Boolean,
    val currency: FolioCurrency,
    val hasCompletedOnboarding: Boolean,
    val hasCompletedTutorial: Boolean,
    val isSampleDataLoaded: Boolean,
    val hapticsEnabled: Boolean,
    val reducedMotionEnabled: Boolean,
    val warningThresholdPercent: Int
)

class DashboardViewModel(
    private val repository: SampleBudgetRepository = SampleBudgetRepository()
) : ViewModel() {

    private val controls = MutableStateFlow(
        DashboardControlState(
            selectedMonthIndex = repository.initialSelectedMonthIndex,
            themeMode = repository.initialThemeMode,
            dynamicColorEnabled = repository.initialDynamicColor,
            currency = repository.initialCurrency,
            hasCompletedOnboarding = repository.initialHasCompletedOnboarding,
            hasCompletedTutorial = repository.initialHasCompletedTutorial,
            isSampleDataLoaded = repository.initialIsSampleDataLoaded,
            hapticsEnabled = repository.initialHapticsEnabled,
            reducedMotionEnabled = repository.initialReducedMotionEnabled,
            warningThresholdPercent = repository.initialWarningThresholdPercent
        )
    )

    init {
        LkrFormatter.activeCurrency = repository.initialCurrency
        FolioHaptics.enabled = repository.initialHapticsEnabled
        BudgetHealth.approachingThreshold = repository.initialWarningThresholdPercent / 100f

        viewModelScope.launch(Dispatchers.IO) {
            combine(
                repository.snapshots,
                repository.recurringItems,
                repository.accounts,
                controls
            ) { snapshots, recurring, accounts, ctrl ->
                PersistSlice(
                    snapshots = snapshots,
                    recurringItems = recurring,
                    accounts = accounts,
                    selectedMonthIndex = ctrl.selectedMonthIndex,
                    themeMode = ctrl.themeMode,
                    dynamicColorEnabled = ctrl.dynamicColorEnabled,
                    currency = ctrl.currency,
                    hasCompletedOnboarding = ctrl.hasCompletedOnboarding,
                    hasCompletedTutorial = ctrl.hasCompletedTutorial,
                    isSampleDataLoaded = ctrl.isSampleDataLoaded,
                    hapticsEnabled = ctrl.hapticsEnabled,
                    reducedMotionEnabled = ctrl.reducedMotionEnabled,
                    warningThresholdPercent = ctrl.warningThresholdPercent
                )
            }
                .distinctUntilChanged()
                .drop(1)
                .collect { slice ->
                    repository.persistState(
                        selectedMonthIndex = slice.selectedMonthIndex,
                        themeMode = slice.themeMode,
                        dynamicColorEnabled = slice.dynamicColorEnabled,
                        currency = slice.currency,
                        hasCompletedOnboarding = slice.hasCompletedOnboarding,
                        hasCompletedTutorial = slice.hasCompletedTutorial,
                        isSampleDataLoaded = slice.isSampleDataLoaded,
                        hapticsEnabled = slice.hapticsEnabled,
                        reducedMotionEnabled = slice.reducedMotionEnabled,
                        warningThresholdPercent = slice.warningThresholdPercent
                    )
                }
        }
    }

    val uiState: StateFlow<DashboardUiState> = combine(
        repository.snapshots,
        repository.recurringItems,
        repository.accounts,
        controls
    ) { snapshots, recurringItems, accounts, ctrl ->
        val safeIndex = ctrl.selectedMonthIndex.coerceIn(0, (snapshots.size - 1).coerceAtLeast(0))
        val snapshot = snapshots[safeIndex]
        val prevSnapshot = snapshots.getOrNull(safeIndex - 1)
        val sorted = snapshot.expenseCategories.sortedByDescending { it.progressRatio }
        val expanded = ctrl.expandedCategoryId?.let { id ->
            snapshot.categories.firstOrNull { it.id == id }
        }
        val editingCategory = ctrl.editingCategoryBudgetId?.let { id ->
            snapshot.categories.firstOrNull { it.id == id }
        }
        val editingRecurring = ctrl.editingRecurringId?.let { id ->
            recurringItems.firstOrNull { it.id == id }
        }
        val editingAccount = ctrl.editingAccountId?.let { id ->
            accounts.firstOrNull { it.id == id }
        }
        val recurringSummary = computeRecurringSummary(recurringItems, snapshot)
        val walletSummary = computeWalletSummary(accounts, snapshots)
        DashboardUiState(
            snapshot = snapshot,
            allSnapshots = snapshots,
            previousMonthSnapshot = prevSnapshot,
            selectedMonthIndex = safeIndex,
            monthCount = snapshots.size,
            canGoPrevious = safeIndex > 0,
            canGoNext = safeIndex < snapshots.lastIndex,
            expandedCategory = expanded,
            sortedCategories = sorted,
            themeMode = ctrl.themeMode,
            dynamicColorEnabled = ctrl.dynamicColorEnabled,
            currency = ctrl.currency,
            hasCompletedOnboarding = ctrl.hasCompletedOnboarding,
            hasCompletedTutorial = ctrl.hasCompletedTutorial,
            isTutorialOpen = ctrl.isTutorialOpen,
            isSampleDataLoaded = ctrl.isSampleDataLoaded,
            hapticsEnabled = ctrl.hapticsEnabled,
            reducedMotionEnabled = ctrl.reducedMotionEnabled,
            warningThresholdPercent = ctrl.warningThresholdPercent,
            isExpenseSheetOpen = ctrl.isExpenseSheetOpen,
            preselectedCategoryId = ctrl.preselectedCategoryId,
            editingExpense = ctrl.editingExpense,
            isMonthlyBudgetSheetOpen = ctrl.isMonthlyBudgetSheetOpen,
            isMonthPickerOpen = ctrl.isMonthPickerOpen,
            isSettingsOpen = ctrl.isSettingsOpen,
            isCurrencyPickerOpen = ctrl.isCurrencyPickerOpen,
            editingCategoryBudget = editingCategory,
            isCreatingCategory = ctrl.isCreatingCategory,
            recurringItems = recurringItems,
            recurringSummary = recurringSummary,
            editingRecurringItem = editingRecurring,
            isCreatingRecurring = ctrl.isCreatingRecurring,
            bannerFeedback = ctrl.bannerFeedback,
            accounts = accounts,
            walletSummary = walletSummary,
            editingAccount = editingAccount,
            isCreatingAccount = ctrl.isCreatingAccount,
            pendingImportPreview = ctrl.pendingImportPreview,
            lastUsedCategoryId = ctrl.lastUsedCategoryId,
            lastUsedAccountId = ctrl.lastUsedAccountId
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = run {
            val snapshots = repository.snapshots.value
            val recurring = repository.recurringItems.value
            val accounts = repository.accounts.value
            val safeIdx = repository.initialSelectedMonthIndex
                .coerceIn(0, (snapshots.size - 1).coerceAtLeast(0))
            val snap = snapshots[safeIdx]
            DashboardUiState(
                snapshot = snap,
                allSnapshots = snapshots,
                previousMonthSnapshot = snapshots.getOrNull(safeIdx - 1),
                selectedMonthIndex = safeIdx,
                monthCount = snapshots.size,
                canGoPrevious = safeIdx > 0,
                canGoNext = safeIdx < snapshots.lastIndex,
                expandedCategory = null,
                sortedCategories = snap.expenseCategories.sortedByDescending { it.progressRatio },
                themeMode = repository.initialThemeMode,
                dynamicColorEnabled = repository.initialDynamicColor,
                currency = repository.initialCurrency,
                hasCompletedOnboarding = repository.initialHasCompletedOnboarding,
                hasCompletedTutorial = repository.initialHasCompletedTutorial,
                isTutorialOpen = false,
                isSampleDataLoaded = repository.initialIsSampleDataLoaded,
                hapticsEnabled = repository.initialHapticsEnabled,
                reducedMotionEnabled = repository.initialReducedMotionEnabled,
                warningThresholdPercent = repository.initialWarningThresholdPercent,
                isExpenseSheetOpen = false,
                preselectedCategoryId = null,
                editingExpense = null,
                isMonthlyBudgetSheetOpen = false,
                isMonthPickerOpen = false,
                isSettingsOpen = false,
                isCurrencyPickerOpen = false,
                editingCategoryBudget = null,
                isCreatingCategory = false,
                recurringItems = recurring,
                recurringSummary = computeRecurringSummary(recurring, snap),
                editingRecurringItem = null,
                isCreatingRecurring = false,
                bannerFeedback = null,
                accounts = accounts,
                walletSummary = computeWalletSummary(accounts, snapshots)
            )
        }
    )

    fun stageImportFromBytes(bytes: ByteArray, fileNameHint: String?) {
        when (val result = WalletDataImporter.importFromBytes(bytes, fileNameHint)) {
            is WalletImportResult.Success -> {
                controls.update { it.copy(pendingImportPreview = result.preview) }
            }
            is WalletImportResult.Error -> {
                showBannerMessage(result.message)
            }
        }
    }

    fun dismissImportPreview() {
        controls.update { it.copy(pendingImportPreview = null) }
    }

    fun confirmImport(mode: WalletImportMode) {
        val preview = controls.value.pendingImportPreview ?: return
        LkrFormatter.activeCurrency = preview.currency
        val targetMonthIdx = repository.applyImport(preview, mode)
        controls.update {
            it.copy(
                selectedMonthIndex = targetMonthIdx,
                currency = preview.currency,
                hasCompletedOnboarding = true,
                isTutorialOpen = false,
                isSampleDataLoaded = if (mode == WalletImportMode.REPLACE) false else it.isSampleDataLoaded,
                expandedCategoryId = null,
                pendingImportPreview = null,
                isSettingsOpen = false,
                bannerFeedback = FolioBannerFeedback(
                    id = UUID.randomUUID().toString(),
                    message = "Imported ${preview.transactionCount} entries across ${preview.snapshots.size} months",
                    undoAction = null
                )
            )
        }
    }

    fun openCreateAccount() {
        controls.update { it.copy(isCreatingAccount = true, editingAccountId = null) }
    }

    fun openEditAccount(account: WalletAccount) {
        controls.update { it.copy(isCreatingAccount = false, editingAccountId = account.id) }
    }

    fun closeAccountEditor() {
        controls.update { it.copy(isCreatingAccount = false, editingAccountId = null) }
    }

    fun saveAccount(
        editingId: String?,
        name: String,
        type: AccountType,
        initialBalanceCents: Long
    ) {
        val label = name.trim()
        if (label.isEmpty()) return
        if (editingId == null) {
            repository.addAccount(label, type, initialBalanceCents)
        } else {
            repository.updateAccount(editingId, label, type, initialBalanceCents)
        }
        controls.update {
            it.copy(
                isCreatingAccount = false,
                editingAccountId = null,
                bannerFeedback = FolioBannerFeedback(
                    id = UUID.randomUUID().toString(),
                    message = if (editingId == null) "Added wallet · $label" else "Updated wallet · $label",
                    undoAction = null
                )
            )
        }
    }

    fun deleteAccount(accountId: String) {
        val name = repository.accounts.value.firstOrNull { it.id == accountId }?.name ?: "Wallet"
        repository.deleteAccount(accountId)
        controls.update {
            it.copy(
                isCreatingAccount = false,
                editingAccountId = null,
                bannerFeedback = FolioBannerFeedback(
                    id = UUID.randomUUID().toString(),
                    message = "Removed wallet · $name",
                    undoAction = null
                )
            )
        }
    }

    fun openSettings() {
        controls.update { it.copy(isSettingsOpen = true) }
    }

    fun closeSettings() {
        controls.update { it.copy(isSettingsOpen = false) }
    }

    fun openCurrencyPicker() {
        controls.update { it.copy(isCurrencyPickerOpen = true) }
    }

    fun closeCurrencyPicker() {
        controls.update { it.copy(isCurrencyPickerOpen = false) }
    }

    fun setCurrency(currency: FolioCurrency) {
        LkrFormatter.activeCurrency = currency
        controls.update {
            it.copy(
                currency = currency,
                isCurrencyPickerOpen = false,
                bannerFeedback = FolioBannerFeedback(
                    id = UUID.randomUUID().toString(),
                    message = "Currency changed to ${currency.code} (${currency.symbol})",
                    undoAction = null
                )
            )
        }
    }

    fun setThemeMode(mode: FolioThemeMode) {
        controls.update { it.copy(themeMode = mode) }
    }

    fun setDynamicColor(enabled: Boolean) {
        controls.update { it.copy(dynamicColorEnabled = enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        FolioHaptics.enabled = enabled
        controls.update { it.copy(hapticsEnabled = enabled) }
    }

    fun setReducedMotion(enabled: Boolean) {
        controls.update { it.copy(reducedMotionEnabled = enabled) }
    }

    fun setWarningThreshold(percent: Int) {
        val clamped = percent.coerceIn(50, 95)
        BudgetHealth.approachingThreshold = clamped / 100f
        controls.update { it.copy(warningThresholdPercent = clamped) }
    }

    fun setSampleDataEnabled(enabled: Boolean) {
        val activeCurrency = controls.value.currency
        if (enabled) {
            repository.loadSampleData(activeCurrency)
        } else {
            repository.removeSampleData(activeCurrency)
        }
        val lastIdx = (repository.snapshots.value.size - 1).coerceAtLeast(0)
        controls.update {
            it.copy(
                selectedMonthIndex = lastIdx,
                expandedCategoryId = null,
                isSampleDataLoaded = enabled,
                bannerFeedback = FolioBannerFeedback(
                    id = UUID.randomUUID().toString(),
                    message = if (enabled) {
                        "Sample demo data loaded (${activeCurrency.code})"
                    } else {
                        "Sample data removed"
                    },
                    undoAction = null
                )
            )
        }
    }

    fun clearAllData() {
        val activeCurrency = controls.value.currency
        repository.startFreshLedger(currency = activeCurrency)
        controls.update {
            it.copy(
                selectedMonthIndex = 0,
                expandedCategoryId = null,
                isSampleDataLoaded = false,
                bannerFeedback = FolioBannerFeedback(
                    id = UUID.randomUUID().toString(),
                    message = "Started a clean ledger",
                    undoAction = null
                )
            )
        }
    }

    fun completeOnboarding(
        currency: FolioCurrency,
        themeMode: FolioThemeMode,
        dynamicColor: Boolean,
        loadSampleData: Boolean,
        startingBudgetCents: Long,
        skippedWithDefaults: Boolean = false
    ) {
        LkrFormatter.activeCurrency = currency
        if (loadSampleData) {
            repository.loadSampleData(currency)
        } else {
            repository.startFreshLedger(
                currency = currency,
                monthlyBudgetCents = startingBudgetCents
            )
        }
        val lastIdx = (repository.snapshots.value.size - 1).coerceAtLeast(0)
        controls.update {
            it.copy(
                selectedMonthIndex = lastIdx,
                expandedCategoryId = null,
                currency = currency,
                themeMode = themeMode,
                dynamicColorEnabled = dynamicColor,
                hasCompletedOnboarding = true,
                isTutorialOpen = false,
                isSampleDataLoaded = loadSampleData,
                isSettingsOpen = false,
                bannerFeedback = if (skippedWithDefaults) {
                    FolioBannerFeedback(
                        id = UUID.randomUUID().toString(),
                        message = "Using ${currency.code} · Change anytime in Settings",
                        undoAction = null
                    )
                } else {
                    it.bannerFeedback
                }
            )
        }
    }

    fun openTutorial() {
        controls.update {
            it.copy(
                isSettingsOpen = false,
                isTutorialOpen = true
            )
        }
    }

    fun completeTutorial() {
        controls.update {
            it.copy(
                hasCompletedTutorial = true,
                isTutorialOpen = false
            )
        }
    }

    fun replayOnboarding() {
        controls.update {
            it.copy(
                isSettingsOpen = false,
                hasCompletedOnboarding = false,
                hasCompletedTutorial = false,
                isTutorialOpen = false
            )
        }
    }

    fun buildExportBackupJson(): String {
        val ctrl = controls.value
        return repository.exportJson(
            selectedMonthIndex = ctrl.selectedMonthIndex,
            themeMode = ctrl.themeMode,
            dynamicColorEnabled = ctrl.dynamicColorEnabled,
            currency = ctrl.currency,
            hasCompletedOnboarding = ctrl.hasCompletedOnboarding,
            hasCompletedTutorial = ctrl.hasCompletedTutorial,
            isSampleDataLoaded = ctrl.isSampleDataLoaded,
            hapticsEnabled = ctrl.hapticsEnabled,
            reducedMotionEnabled = ctrl.reducedMotionEnabled,
            warningThresholdPercent = ctrl.warningThresholdPercent
        )
    }

    fun showBannerMessage(message: String) {
        controls.update {
            it.copy(
                bannerFeedback = FolioBannerFeedback(
                    id = UUID.randomUUID().toString(),
                    message = message,
                    undoAction = null
                )
            )
        }
    }

    fun selectMonth(index: Int) {
        val maxIndex = (repository.snapshots.value.size - 1).coerceAtLeast(0)
        val clamped = index.coerceIn(0, maxIndex)
        controls.update {
            it.copy(
                selectedMonthIndex = clamped,
                expandedCategoryId = null,
                isMonthPickerOpen = false
            )
        }
    }

    fun selectPreviousMonth() {
        controls.update { current ->
            if (current.selectedMonthIndex > 0) {
                current.copy(
                    selectedMonthIndex = current.selectedMonthIndex - 1,
                    expandedCategoryId = null
                )
            } else {
                current
            }
        }
    }

    fun selectNextMonth() {
        val maxIndex = (repository.snapshots.value.size - 1).coerceAtLeast(0)
        controls.update { current ->
            if (current.selectedMonthIndex < maxIndex) {
                current.copy(
                    selectedMonthIndex = current.selectedMonthIndex + 1,
                    expandedCategoryId = null
                )
            } else {
                current
            }
        }
    }

    fun createNextMonth() {
        val createdIndex = repository.createNextMonthSnapshot()
        if (createdIndex >= 0) {
            val createdName = repository.snapshots.value.getOrNull(createdIndex)?.monthDisplay ?: "New month"
            controls.update {
                it.copy(
                    selectedMonthIndex = createdIndex,
                    expandedCategoryId = null,
                    isMonthPickerOpen = false,
                    bannerFeedback = FolioBannerFeedback(
                        id = UUID.randomUUID().toString(),
                        message = "Started $createdName",
                        undoAction = null
                    )
                )
            }
        }
    }

    fun openMonthPicker() {
        controls.update { it.copy(isMonthPickerOpen = true) }
    }

    fun closeMonthPicker() {
        controls.update { it.copy(isMonthPickerOpen = false) }
    }

    fun selectOrCreateYearMonth(yearMonth: YearMonth) {
        val existedBefore = repository.snapshots.value.any { it.yearMonth == yearMonth }
        val targetIdx = repository.ensureMonthSnapshot(yearMonth)
        if (targetIdx >= 0) {
            val targetName = repository.snapshots.value.getOrNull(targetIdx)?.monthDisplay ?: yearMonth.toString()
            controls.update {
                it.copy(
                    selectedMonthIndex = targetIdx,
                    expandedCategoryId = null,
                    isMonthPickerOpen = false,
                    bannerFeedback = if (!existedBefore) {
                        FolioBannerFeedback(
                            id = UUID.randomUUID().toString(),
                            message = "Opened $targetName",
                            undoAction = null
                        )
                    } else {
                        it.bannerFeedback
                    }
                )
            }
        }
    }

    fun openMonthlyBudgetSheet() {
        controls.update { it.copy(isMonthlyBudgetSheetOpen = true) }
    }

    fun closeMonthlyBudgetSheet() {
        controls.update { it.copy(isMonthlyBudgetSheetOpen = false) }
    }

    fun updateMonthlyBudget(newBudgetCents: Long) {
        val idx = controls.value.selectedMonthIndex
        repository.updateMonthlyBudget(monthIndex = idx, newBudgetCents = newBudgetCents)
        controls.update {
            it.copy(
                isMonthlyBudgetSheetOpen = false,
                bannerFeedback = FolioBannerFeedback(
                    id = UUID.randomUUID().toString(),
                    message = "Monthly budget set to ${LkrFormatter.format(newBudgetCents)}",
                    undoAction = null
                )
            )
        }
    }

    fun openCategory(categoryId: String) {
        controls.update { it.copy(expandedCategoryId = categoryId) }
    }

    fun closeCategory() {
        controls.update { it.copy(expandedCategoryId = null) }
    }

    fun cycleThemeMode() {
        controls.update { it.copy(themeMode = it.themeMode.next()) }
    }

    fun toggleDynamicColor() {
        controls.update { it.copy(dynamicColorEnabled = !it.dynamicColorEnabled) }
    }

    fun openExpenseSheet(preselectedCategoryId: String? = null) {
        controls.update {
            it.copy(
                isExpenseSheetOpen = true,
                preselectedCategoryId = preselectedCategoryId,
                editingExpense = null
            )
        }
    }

    fun openEditExpense(categoryId: String, tx: ExpenseTransaction) {
        val idx = controls.value.selectedMonthIndex
        controls.update {
            it.copy(
                isExpenseSheetOpen = true,
                preselectedCategoryId = categoryId,
                editingExpense = EditingExpenseTarget(
                    monthIndex = idx,
                    categoryId = categoryId,
                    transaction = tx
                )
            )
        }
    }

    fun closeExpenseSheet() {
        controls.update {
            it.copy(
                isExpenseSheetOpen = false,
                preselectedCategoryId = null,
                editingExpense = null
            )
        }
    }

    fun addExpense(
        categoryId: String,
        amountCents: Long,
        date: LocalDate,
        note: String?,
        type: TransactionType = TransactionType.EXPENSE,
        accountId: String? = null,
        transferToAccountId: String? = null
    ) {
        val snapshots = repository.snapshots.value
        val currentIdx = controls.value.selectedMonthIndex.coerceIn(0, (snapshots.size - 1).coerceAtLeast(0))
        val categoryName = if (type == TransactionType.TRANSFER) {
            "Transfer"
        } else {
            resolveCategoryName(snapshots, currentIdx, categoryId)
        }

        val (title, merchant) = buildExpenseTitleAndMerchant(categoryName, note)
        val added = repository.addExpense(
            monthIndex = currentIdx,
            categoryId = categoryId,
            title = title,
            merchant = merchant,
            amountCents = amountCents,
            date = date,
            note = note?.trim()?.takeIf { it.isNotEmpty() },
            type = type,
            accountId = accountId,
            transferToAccountId = transferToAccountId
        ) ?: return

        val switchedMonthDisplay = if (added.monthIndex != currentIdx) {
            repository.snapshots.value.getOrNull(added.monthIndex)?.shortMonthDisplay
        } else {
            null
        }
        val verb = when (type) {
            TransactionType.INCOME -> "Logged income"
            TransactionType.TRANSFER -> "Transferred"
            TransactionType.EXPENSE -> "Added"
        }
        val msg = if (switchedMonthDisplay != null) {
            "$verb ${LkrFormatter.format(added.amountCents)} to $switchedMonthDisplay · $categoryName"
        } else {
            "$verb ${LkrFormatter.format(added.amountCents)} · $categoryName"
        }

        controls.update { current ->
            current.copy(
                selectedMonthIndex = added.monthIndex,
                expandedCategoryId = if (added.monthIndex != currentIdx) null else current.expandedCategoryId,
                isExpenseSheetOpen = false,
                preselectedCategoryId = null,
                editingExpense = null,
                lastUsedCategoryId = if (type != TransactionType.TRANSFER) categoryId else current.lastUsedCategoryId,
                lastUsedAccountId = accountId ?: current.lastUsedAccountId,
                bannerFeedback = FolioBannerFeedback(
                    id = UUID.randomUUID().toString(),
                    message = msg,
                    undoAction = BannerUndoAction.RemoveAdded(
                        monthIndex = added.monthIndex,
                        categoryId = added.categoryId,
                        transactionId = added.transactionId
                    )
                )
            )
        }
    }

    fun saveEditedExpense(
        target: EditingExpenseTarget,
        categoryId: String,
        amountCents: Long,
        date: LocalDate,
        note: String?,
        type: TransactionType = target.transaction.type,
        accountId: String? = target.transaction.accountId,
        transferToAccountId: String? = target.transaction.transferToAccountId
    ) {
        val snapshots = repository.snapshots.value
        val categoryName = if (type == TransactionType.TRANSFER) {
            "Transfer"
        } else {
            resolveCategoryName(snapshots, target.monthIndex, categoryId)
        }
        val (title, merchant) = buildExpenseTitleAndMerchant(categoryName, note)
        val updated = repository.updateExpense(
            monthIndex = target.monthIndex,
            originalCategoryId = target.categoryId,
            transactionId = target.transaction.id,
            newCategoryId = categoryId,
            newAmountCents = amountCents,
            newDate = date,
            newTitle = title,
            newMerchant = merchant,
            newType = type,
            newAccountId = accountId,
            newTransferToAccountId = transferToAccountId
        ) ?: return

        controls.update { current ->
            current.copy(
                selectedMonthIndex = updated.monthIndex,
                expandedCategoryId = if (updated.monthIndex != target.monthIndex) null else current.expandedCategoryId,
                isExpenseSheetOpen = false,
                preselectedCategoryId = null,
                editingExpense = null,
                lastUsedCategoryId = if (type != TransactionType.TRANSFER) categoryId else current.lastUsedCategoryId,
                lastUsedAccountId = accountId ?: current.lastUsedAccountId,
                bannerFeedback = FolioBannerFeedback(
                    id = UUID.randomUUID().toString(),
                    message = "Updated ${LkrFormatter.format(updated.amountCents)} · $categoryName",
                    undoAction = null
                )
            )
        }
    }

    fun deleteExpense(categoryId: String, transactionId: String) {
        val currentIdx = controls.value.selectedMonthIndex
        val deleted = repository.removeExpense(
            monthIndex = currentIdx,
            categoryId = categoryId,
            transactionId = transactionId
        ) ?: return

        controls.update { current ->
            current.copy(
                isExpenseSheetOpen = false,
                preselectedCategoryId = null,
                editingExpense = null,
                bannerFeedback = FolioBannerFeedback(
                    id = UUID.randomUUID().toString(),
                    message = "Deleted ${LkrFormatter.format(deleted.transaction.amountCents)} · ${deleted.categoryName}",
                    undoAction = BannerUndoAction.RestoreDeleted(deleted)
                )
            )
        }
    }

    fun undoBannerAction() {
        val feedback = controls.value.bannerFeedback ?: return
        val action = feedback.undoAction ?: return
        when (action) {
            is BannerUndoAction.RemoveAdded -> {
                repository.removeExpense(
                    monthIndex = action.monthIndex,
                    categoryId = action.categoryId,
                    transactionId = action.transactionId
                )
            }
            is BannerUndoAction.RestoreDeleted -> {
                repository.restoreExpense(action.record)
            }
            is BannerUndoAction.RestoreDeletedRecurring -> {
                repository.restoreRecurringItem(action.item)
            }
            is BannerUndoAction.UndoLoggedRecurring -> {
                repository.undoLoggedRecurringCharge(action.record)
            }
        }
        controls.update { current ->
            if (current.bannerFeedback?.id == feedback.id) {
                current.copy(bannerFeedback = null)
            } else {
                current
            }
        }
    }

    fun dismissBannerFeedback() {
        controls.update { it.copy(bannerFeedback = null) }
    }

    fun openEditCategory(category: BudgetCategory) {
        controls.update {
            it.copy(
                editingCategoryBudgetId = category.id,
                isCreatingCategory = false
            )
        }
    }

    fun openCreateCategory() {
        controls.update {
            it.copy(
                editingCategoryBudgetId = null,
                isCreatingCategory = true
            )
        }
    }

    fun closeCategoryEditor() {
        controls.update {
            it.copy(
                editingCategoryBudgetId = null,
                isCreatingCategory = false
            )
        }
    }

    fun saveCategory(
        existingCategoryId: String?,
        name: String,
        limitCents: Long,
        iconKey: CategoryIconKey,
        polygonKind: FolioPolygonKind,
        accentIndex: Int
    ) {
        val idx = controls.value.selectedMonthIndex
        if (existingCategoryId != null) {
            repository.updateCategory(
                monthIndex = idx,
                categoryId = existingCategoryId,
                name = name,
                limitCents = limitCents,
                iconKey = iconKey,
                polygonKind = polygonKind,
                accentIndex = accentIndex
            )
        } else {
            repository.addCategory(
                monthIndex = idx,
                name = name,
                limitCents = limitCents,
                iconKey = iconKey,
                polygonKind = polygonKind,
                accentIndex = accentIndex
            )
        }
        controls.update {
            it.copy(
                editingCategoryBudgetId = null,
                isCreatingCategory = false,
                bannerFeedback = FolioBannerFeedback(
                    id = UUID.randomUUID().toString(),
                    message = if (existingCategoryId != null) {
                        "Updated ${name.trim()} limit"
                    } else {
                        "Added ${name.trim()} category"
                    },
                    undoAction = null
                )
            )
        }
    }

    fun deleteCategory(categoryId: String) {
        val idx = controls.value.selectedMonthIndex
        val deleted = repository.deleteCategory(monthIndex = idx, categoryId = categoryId)
        controls.update { current ->
            current.copy(
                editingCategoryBudgetId = null,
                isCreatingCategory = false,
                expandedCategoryId = if (current.expandedCategoryId == categoryId) null else current.expandedCategoryId,
                bannerFeedback = if (deleted) {
                    FolioBannerFeedback(
                        id = UUID.randomUUID().toString(),
                        message = "Category deleted",
                        undoAction = null
                    )
                } else {
                    current.bannerFeedback
                }
            )
        }
    }

    fun openCreateRecurring() {
        controls.update {
            it.copy(
                editingRecurringId = null,
                isCreatingRecurring = true
            )
        }
    }

    fun openEditRecurring(item: RecurringExpense) {
        controls.update {
            it.copy(
                editingRecurringId = item.id,
                isCreatingRecurring = false
            )
        }
    }

    fun closeRecurringEditor() {
        controls.update {
            it.copy(
                editingRecurringId = null,
                isCreatingRecurring = false
            )
        }
    }

    fun saveRecurring(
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
    ) {
        if (existingId != null) {
            repository.updateRecurringItem(
                id = existingId,
                name = name,
                amountCents = amountCents,
                categoryId = categoryId,
                kind = kind,
                billingCycle = billingCycle,
                billingDayOfMonth = billingDayOfMonth,
                isActive = isActive,
                autoPay = autoPay,
                note = note
            )
        } else {
            repository.addRecurringItem(
                name = name,
                amountCents = amountCents,
                categoryId = categoryId,
                kind = kind,
                billingCycle = billingCycle,
                billingDayOfMonth = billingDayOfMonth,
                isActive = isActive,
                autoPay = autoPay,
                note = note
            )
        }
        controls.update {
            it.copy(
                editingRecurringId = null,
                isCreatingRecurring = false,
                bannerFeedback = FolioBannerFeedback(
                    id = UUID.randomUUID().toString(),
                    message = if (existingId != null) {
                        "Updated ${name.trim()}"
                    } else {
                        "Added ${name.trim()} (${LkrFormatter.format(amountCents)}${billingCycle.shortSuffix})"
                    },
                    undoAction = null
                )
            )
        }
    }

    fun deleteRecurring(id: String) {
        val removed = repository.deleteRecurringItem(id) ?: return
        controls.update {
            it.copy(
                editingRecurringId = null,
                isCreatingRecurring = false,
                bannerFeedback = FolioBannerFeedback(
                    id = UUID.randomUUID().toString(),
                    message = "Removed ${removed.name}",
                    undoAction = BannerUndoAction.RestoreDeletedRecurring(removed)
                )
            )
        }
    }

    fun toggleRecurringActive(id: String) {
        val updated = repository.toggleRecurringActive(id) ?: return
        controls.update {
            it.copy(
                bannerFeedback = FolioBannerFeedback(
                    id = UUID.randomUUID().toString(),
                    message = if (updated.isActive) {
                        "Resumed ${updated.name}"
                    } else {
                        "Paused ${updated.name}"
                    },
                    undoAction = null
                )
            )
        }
    }

    fun logRecurringNow(recurringId: String) {
        val idx = controls.value.selectedMonthIndex
        val logged = repository.logRecurringChargeToMonth(
            monthIndex = idx,
            recurringId = recurringId
        ) ?: return
        controls.update {
            it.copy(
                bannerFeedback = FolioBannerFeedback(
                    id = UUID.randomUUID().toString(),
                    message = "Logged ${logged.recurringName} (${LkrFormatter.format(logged.addedExpense.amountCents)})",
                    undoAction = BannerUndoAction.UndoLoggedRecurring(logged)
                )
            )
        }
    }

    fun unmarkRecurringPaid(recurringId: String) {
        val idx = controls.value.selectedMonthIndex
        val snap = repository.snapshots.value.getOrNull(idx) ?: return
        val itemName = repository.recurringItems.value.firstOrNull { it.id == recurringId }?.name ?: "Bill"
        repository.markRecurringPaidForMonth(recurringId, snap.yearMonth, paid = false)
        controls.update {
            it.copy(
                bannerFeedback = FolioBannerFeedback(
                    id = UUID.randomUUID().toString(),
                    message = "Marked $itemName unpaid for ${snap.shortMonthDisplay}",
                    undoAction = null
                )
            )
        }
    }

    fun resetDemoData() {
        val activeCurrency = controls.value.currency
        repository.resetDemoData(activeCurrency)
        val lastIdx = (repository.snapshots.value.size - 1).coerceAtLeast(0)
        controls.update {
            it.copy(
                selectedMonthIndex = lastIdx,
                isSampleDataLoaded = true,
                isExpenseSheetOpen = false,
                preselectedCategoryId = null,
                editingExpense = null,
                expandedCategoryId = null,
                isMonthlyBudgetSheetOpen = false,
                isMonthPickerOpen = false,
                editingCategoryBudgetId = null,
                isCreatingCategory = false,
                editingRecurringId = null,
                isCreatingRecurring = false,
                bannerFeedback = FolioBannerFeedback(
                    id = UUID.randomUUID().toString(),
                    message = "Restored sample data (${activeCurrency.code})",
                    undoAction = null
                )
            )
        }
    }

    private fun resolveCategoryName(
        snapshots: List<MonthlyBudgetSnapshot>,
        monthIndex: Int,
        categoryId: String
    ): String {
        return snapshots.getOrNull(monthIndex)?.categories
            ?.firstOrNull { it.id == categoryId }
            ?.name
            ?: snapshots.flatMap { it.categories }.firstOrNull { it.id == categoryId }?.name
            ?: "Expense"
    }

    companion object {
        fun factory(context: Context): ViewModelProvider.Factory {
            val appContext = context.applicationContext
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    val repo = SampleBudgetRepository(
                        storage = AndroidFileFolioStorage(appContext)
                    )
                    return DashboardViewModel(repository = repo) as T
                }
            }
        }
    }
}
