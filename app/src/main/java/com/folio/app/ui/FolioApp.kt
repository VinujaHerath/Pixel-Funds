package com.folio.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.folio.app.ui.budgets.BudgetsScreen
import com.folio.app.ui.budgets.CategoryBudgetEditorSheet
import com.folio.app.ui.components.EditMonthlyBudgetSheet
import com.folio.app.ui.components.FolioFloatingNavDock
import com.folio.app.ui.components.MonthPickerSheet
import com.folio.app.ui.components.WalletAccountEditorSheet
import com.folio.app.ui.dashboard.DashboardScreen
import com.folio.app.ui.dashboard.DashboardViewModel
import com.folio.app.ui.expense.ExpenseAddedBanner
import com.folio.app.ui.expense.ExpenseEntrySheet
import com.folio.app.ui.insights.InsightsScreen
import com.folio.app.ui.motion.FolioMotionTokens
import com.folio.app.ui.motion.LocalFolioMotionConfig
import com.folio.app.ui.onboarding.OnboardingScreen
import com.folio.app.ui.recurring.RecurringEditorSheet
import com.folio.app.ui.recurring.RecurringScreen
import com.folio.app.ui.settings.CurrencyPickerSheet
import com.folio.app.ui.settings.SettingsScreen
import com.folio.app.ui.settings.WalletImportPreviewSheet
import com.folio.app.ui.theme.FolioTheme
import com.folio.app.ui.transactions.TransactionsScreen
import com.folio.app.ui.tutorial.AppTutorialScreen
import java.time.LocalDate

private enum class RootStage {
    ONBOARDING,
    TUTORIAL,
    MAIN
}

@Composable
fun FolioApp(
    viewModel: DashboardViewModel = viewModel(
        factory = DashboardViewModel.factory(LocalContext.current)
    )
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedDestination by remember { mutableStateOf(FolioDestination.DASHBOARD) }
    var activityCategoryFilter by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(selectedDestination) {
        if (selectedDestination != FolioDestination.DASHBOARD && uiState.expandedCategory != null) {
            viewModel.closeCategory()
        }
    }

    FolioTheme(
        themeMode = uiState.themeMode,
        dynamicColor = uiState.dynamicColorEnabled,
        reducedMotionOverride = if (uiState.reducedMotionEnabled) true else null
    ) {
        val config = LocalFolioMotionConfig.current

        Surface(
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxSize()
        ) {
            val rootStage = when {
                !uiState.hasCompletedOnboarding -> RootStage.ONBOARDING
                uiState.isTutorialOpen -> RootStage.TUTORIAL
                else -> RootStage.MAIN
            }

            AnimatedContent(
                targetState = rootStage,
                transitionSpec = {
                    fadeIn(FolioMotionTokens.effectsDefault(config))
                        .togetherWith(fadeOut(FolioMotionTokens.effectsFast(config)))
                },
                label = "onboardingGate",
                modifier = Modifier.fillMaxSize()
            ) { stage ->
                when (stage) {
                    RootStage.ONBOARDING -> {
                        OnboardingScreen(
                            initialCurrency = uiState.currency,
                            initialThemeMode = uiState.themeMode,
                            initialDynamicColor = uiState.dynamicColorEnabled,
                            initialLoadSampleData = uiState.isSampleDataLoaded,
                            onPreviewThemeMode = viewModel::setThemeMode,
                            onPreviewDynamicColor = viewModel::setDynamicColor,
                            onOpenCurrencyPicker = viewModel::openCurrencyPicker,
                            onImportFileBytes = viewModel::stageImportFromBytes,
                            onSkipWithDefaults = { currency, themeMode, dynamicColor, startingBudgetCents ->
                                viewModel.completeOnboarding(
                                    currency = currency,
                                    themeMode = themeMode,
                                    dynamicColor = dynamicColor,
                                    loadSampleData = false,
                                    startingBudgetCents = startingBudgetCents,
                                    skippedWithDefaults = true
                                )
                            },
                            onComplete = { currency, themeMode, dynamicColor, loadSampleData, startingBudgetCents ->
                                viewModel.completeOnboarding(
                                    currency = currency,
                                    themeMode = themeMode,
                                    dynamicColor = dynamicColor,
                                    loadSampleData = loadSampleData,
                                    startingBudgetCents = startingBudgetCents,
                                    skippedWithDefaults = false
                                )
                            }
                        )
                    }

                    RootStage.TUTORIAL -> {
                        AppTutorialScreen(
                            currency = uiState.currency,
                            isReplay = uiState.hasCompletedTutorial,
                            onComplete = viewModel::completeTutorial
                        )
                    }

                    RootStage.MAIN -> {
                        Box(modifier = Modifier.fillMaxSize()) {
                            AnimatedContent(
                                targetState = selectedDestination,
                                transitionSpec = {
                                    if (config.reducedMotion) {
                                        fadeIn(FolioMotionTokens.effectsFast(config))
                                            .togetherWith(fadeOut(FolioMotionTokens.effectsFast(config)))
                                    } else {
                                        val forward = targetState.ordinal >= initialState.ordinal
                                        val enterSlide = slideInHorizontally(
                                            animationSpec = FolioMotionTokens.spatialSnappy(config),
                                            initialOffsetX = { width -> if (forward) width / 24 else -width / 24 }
                                        )
                                        val exitSlide = slideOutHorizontally(
                                            animationSpec = FolioMotionTokens.spatialSnappy(config),
                                            targetOffsetX = { width -> if (forward) -width / 28 else width / 28 }
                                        )
                                        (enterSlide + fadeIn(FolioMotionTokens.effectsFast(config)))
                                            .togetherWith(exitSlide + fadeOut(FolioMotionTokens.effectsFast(config)))
                                    }
                                },
                                label = "folioRootTabs",
                                modifier = Modifier.fillMaxSize()
                            ) { destination ->
                                when (destination) {
                                    FolioDestination.DASHBOARD -> {
                                        DashboardScreen(
                                            uiState = uiState,
                                            onPreviousMonth = viewModel::selectPreviousMonth,
                                            onNextMonth = viewModel::selectNextMonth,
                                            onOpenMonthPicker = viewModel::openMonthPicker,
                                            onEditMonthlyBudget = viewModel::openMonthlyBudgetSheet,
                                            onOpenCategory = viewModel::openCategory,
                                            onCloseCategory = viewModel::closeCategory,
                                            onViewAllBudgets = {
                                                selectedDestination = FolioDestination.BUDGETS
                                            },
                                            onOpenRecurring = {
                                                selectedDestination = FolioDestination.RECURRING
                                            },
                                            onOpenInsights = {
                                                selectedDestination = FolioDestination.INSIGHTS
                                            },
                                            onOpenSettings = viewModel::openSettings,
                                            onAddCategoryExpense = { catId ->
                                                viewModel.openExpenseSheet(preselectedCategoryId = catId)
                                            },
                                            onEditCategoryLimit = viewModel::openEditCategory,
                                            onEditTransaction = viewModel::openEditExpense,
                                            onOpenEditAccount = viewModel::openEditAccount,
                                            onOpenCreateAccount = viewModel::openCreateAccount,
                                            onOpenTutorial = viewModel::openTutorial,
                                            onDismissTutorial = viewModel::completeTutorial
                                        )
                                    }

                                    FolioDestination.BUDGETS -> {
                                        BudgetsScreen(
                                            snapshot = uiState.snapshot,
                                            sortedCategories = uiState.sortedCategories,
                                            canGoPrevious = uiState.canGoPrevious,
                                            canGoNext = uiState.canGoNext,
                                            onPreviousMonth = viewModel::selectPreviousMonth,
                                            onNextMonth = viewModel::selectNextMonth,
                                            onOpenMonthPicker = viewModel::openMonthPicker,
                                            onEditMonthlyBudget = viewModel::openMonthlyBudgetSheet,
                                            onEditCategory = viewModel::openEditCategory,
                                            onCreateCategory = viewModel::openCreateCategory,
                                            onAddExpenseForCategory = { catId ->
                                                viewModel.openExpenseSheet(preselectedCategoryId = catId)
                                            },
                                            onOpenSettings = viewModel::openSettings
                                        )
                                    }

                                    FolioDestination.RECURRING -> {
                                        RecurringScreen(
                                            snapshot = uiState.snapshot,
                                            recurringItems = uiState.recurringItems,
                                            summary = uiState.recurringSummary,
                                            canGoPrevious = uiState.canGoPrevious,
                                            canGoNext = uiState.canGoNext,
                                            onPreviousMonth = viewModel::selectPreviousMonth,
                                            onNextMonth = viewModel::selectNextMonth,
                                            onOpenMonthPicker = viewModel::openMonthPicker,
                                            onCreateRecurring = viewModel::openCreateRecurring,
                                            onEditRecurring = viewModel::openEditRecurring,
                                            onLogRecurringNow = viewModel::logRecurringNow,
                                            onUnmarkRecurringPaid = viewModel::unmarkRecurringPaid,
                                            onToggleRecurringActive = viewModel::toggleRecurringActive,
                                            onOpenSettings = viewModel::openSettings
                                        )
                                    }

                                    FolioDestination.TRANSACTIONS -> {
                                        TransactionsScreen(
                                            snapshot = uiState.snapshot,
                                            accounts = uiState.accounts,
                                            canGoPrevious = uiState.canGoPrevious,
                                            canGoNext = uiState.canGoNext,
                                            initialCategoryFilter = activityCategoryFilter,
                                            onConsumeCategoryFilter = { activityCategoryFilter = null },
                                            onPreviousMonth = viewModel::selectPreviousMonth,
                                            onNextMonth = viewModel::selectNextMonth,
                                            onOpenMonthPicker = viewModel::openMonthPicker,
                                            onEditTransaction = viewModel::openEditExpense,
                                            onDeleteTransaction = viewModel::deleteExpense,
                                            onAddExpense = { catId ->
                                                viewModel.openExpenseSheet(preselectedCategoryId = catId)
                                            },
                                            onOpenSettings = viewModel::openSettings
                                        )
                                    }

                                    FolioDestination.INSIGHTS -> {
                                        InsightsScreen(
                                            snapshot = uiState.snapshot,
                                            previousSnapshot = uiState.previousMonthSnapshot,
                                            allSnapshots = uiState.allSnapshots,
                                            selectedMonthIndex = uiState.selectedMonthIndex,
                                            canGoPrevious = uiState.canGoPrevious,
                                            canGoNext = uiState.canGoNext,
                                            onPreviousMonth = viewModel::selectPreviousMonth,
                                            onNextMonth = viewModel::selectNextMonth,
                                            onOpenMonthPicker = viewModel::openMonthPicker,
                                            onSelectMonthIndex = viewModel::selectMonth,
                                            onFilterActivityCategory = { catId ->
                                                activityCategoryFilter = catId
                                                selectedDestination = FolioDestination.TRANSACTIONS
                                            },
                                            onEditTransaction = viewModel::openEditExpense,
                                            onOpenBudgets = {
                                                selectedDestination = FolioDestination.BUDGETS
                                            },
                                            onOpenSettings = viewModel::openSettings
                                        )
                                    }
                                }
                            }

                            AnimatedVisibility(
                                visible = uiState.isSettingsOpen,
                                enter = if (config.reducedMotion) {
                                    fadeIn(FolioMotionTokens.effectsFast(config))
                                } else {
                                    slideInVertically(
                                        animationSpec = FolioMotionTokens.spatialExpressive(config),
                                        initialOffsetY = { it / 10 }
                                    ) + fadeIn(FolioMotionTokens.effectsDefault(config))
                                },
                                exit = if (config.reducedMotion) {
                                    fadeOut(FolioMotionTokens.effectsFast(config))
                                } else {
                                    slideOutVertically(
                                        animationSpec = FolioMotionTokens.spatialSnappy(config),
                                        targetOffsetY = { it / 12 }
                                    ) + fadeOut(FolioMotionTokens.effectsFast(config))
                                }
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    SettingsScreen(
                                        uiState = uiState,
                                        onBack = viewModel::closeSettings,
                                        onSelectThemeMode = viewModel::setThemeMode,
                                        onToggleDynamicColor = viewModel::setDynamicColor,
                                        onToggleHaptics = viewModel::setHapticsEnabled,
                                        onToggleReducedMotion = viewModel::setReducedMotion,
                                        onOpenCurrencyPicker = viewModel::openCurrencyPicker,
                                        onEditMonthlyBudget = viewModel::openMonthlyBudgetSheet,
                                        onOpenBudgets = {
                                            selectedDestination = FolioDestination.BUDGETS
                                        },
                                        onSelectWarningThreshold = viewModel::setWarningThreshold,
                                        onToggleSampleData = viewModel::setSampleDataEnabled,
                                        onClearAllData = viewModel::clearAllData,
                                        onOpenTutorial = viewModel::openTutorial,
                                        onReplayOnboarding = viewModel::replayOnboarding,
                                        onBuildExportBackupJson = viewModel::buildExportBackupJson,
                                        onImportFileBytes = viewModel::stageImportFromBytes,
                                        onAddWalletAccount = viewModel::openCreateAccount,
                                        onShowMessage = viewModel::showBannerMessage
                                    )
                                }
                            }

                            ExpenseAddedBanner(
                                feedback = uiState.bannerFeedback,
                                onUndo = viewModel::undoBannerAction,
                                onDismiss = viewModel::dismissBannerFeedback,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .navigationBarsPadding()
                                    .padding(
                                        horizontal = 16.dp,
                                        vertical = if (uiState.isSettingsOpen) 20.dp else 92.dp
                                    )
                            )

                            AnimatedVisibility(
                                visible = !uiState.isSettingsOpen,
                                enter = fadeIn(FolioMotionTokens.effectsFast(config)),
                                exit = fadeOut(FolioMotionTokens.effectsFast(config)),
                                modifier = Modifier.align(Alignment.BottomCenter)
                            ) {
                                val isRecurringEditorOpen = uiState.isCreatingRecurring ||
                                    uiState.editingRecurringItem != null
                                FolioFloatingNavDock(
                                    selectedDestination = selectedDestination,
                                    onSelectDestination = { destination ->
                                        if (destination == FolioDestination.DASHBOARD &&
                                            selectedDestination == FolioDestination.DASHBOARD &&
                                            uiState.expandedCategory != null
                                        ) {
                                            viewModel.closeCategory()
                                        } else {
                                            selectedDestination = destination
                                        }
                                    },
                                    isSheetOpen = uiState.isExpenseSheetOpen || isRecurringEditorOpen,
                                    onFabClick = {
                                        if (selectedDestination == FolioDestination.RECURRING) {
                                            if (isRecurringEditorOpen) {
                                                viewModel.closeRecurringEditor()
                                            } else {
                                                viewModel.openCreateRecurring()
                                            }
                                        } else if (uiState.isExpenseSheetOpen) {
                                            viewModel.closeExpenseSheet()
                                        } else {
                                            viewModel.openExpenseSheet(
                                                preselectedCategoryId = uiState.expandedCategory?.id
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (uiState.isExpenseSheetOpen) {
                val defaultEntryDate = uiState.snapshot.yearMonth.atDay(
                    uiState.snapshot.dayOfMonth.coerceIn(1, uiState.snapshot.daysInMonth)
                )
                val initialCategory = uiState.preselectedCategoryId
                    ?: uiState.expandedCategory?.id
                    ?: uiState.lastUsedCategoryId
                    ?: uiState.snapshot.categories.firstOrNull()?.id
                val accountBalances = remember(uiState.walletSummary.activeBalances) {
                    uiState.walletSummary.activeBalances.associate { it.account.id to it.currentBalanceCents }
                }
                val editing = uiState.editingExpense

                ExpenseEntrySheet(
                    categories = uiState.snapshot.categories,
                    defaultDate = defaultEntryDate,
                    referenceToday = LocalDate.now(),
                    initialCategoryId = initialCategory,
                    initialAccountId = uiState.lastUsedAccountId,
                    accountBalances = accountBalances,
                    accounts = uiState.accounts,
                    editingTarget = editing,
                    onDeleteExpense = { target ->
                        viewModel.deleteExpense(
                            categoryId = target.categoryId,
                            transactionId = target.transaction.id
                        )
                    },
                    onDismiss = viewModel::closeExpenseSheet,
                    onSaveTransaction = { catId, amountCents, date, note, txType, accId, toAccId ->
                        if (editing != null) {
                            viewModel.saveEditedExpense(
                                target = editing,
                                categoryId = catId,
                                amountCents = amountCents,
                                date = date,
                                note = note,
                                type = txType,
                                accountId = accId,
                                transferToAccountId = toAccId
                            )
                        } else {
                            viewModel.addExpense(
                                categoryId = catId,
                                amountCents = amountCents,
                                date = date,
                                note = note,
                                type = txType,
                                accountId = accId,
                                transferToAccountId = toAccId
                            )
                        }
                    }
                )
            }

            if (uiState.isMonthlyBudgetSheetOpen) {
                EditMonthlyBudgetSheet(
                    snapshot = uiState.snapshot,
                    onSaveBudget = viewModel::updateMonthlyBudget,
                    onDismiss = viewModel::closeMonthlyBudgetSheet
                )
            }

            if (uiState.isMonthPickerOpen) {
                MonthPickerSheet(
                    snapshots = uiState.allSnapshots,
                    selectedMonthIndex = uiState.selectedMonthIndex,
                    onSelectYearMonth = viewModel::selectOrCreateYearMonth,
                    onResetDemoData = viewModel::resetDemoData,
                    onDismiss = viewModel::closeMonthPicker
                )
            }

            if (uiState.isCurrencyPickerOpen) {
                CurrencyPickerSheet(
                    selectedCurrency = uiState.currency,
                    onSelectCurrency = viewModel::setCurrency,
                    onDismiss = viewModel::closeCurrencyPicker
                )
            }

            if (uiState.isCreatingCategory || uiState.editingCategoryBudget != null) {
                CategoryBudgetEditorSheet(
                    existingCategory = uiState.editingCategoryBudget,
                    canDelete = uiState.snapshot.categories.size > 1,
                    defaultAccentIndex = uiState.snapshot.categories.size,
                    onSave = viewModel::saveCategory,
                    onDelete = viewModel::deleteCategory,
                    onDismiss = viewModel::closeCategoryEditor
                )
            }

            if (uiState.isCreatingRecurring || uiState.editingRecurringItem != null) {
                RecurringEditorSheet(
                    existingItem = uiState.editingRecurringItem,
                    categories = uiState.snapshot.categories,
                    onSave = viewModel::saveRecurring,
                    onDelete = viewModel::deleteRecurring,
                    onDismiss = viewModel::closeRecurringEditor
                )
            }

            if (uiState.isCreatingAccount || uiState.editingAccount != null) {
                WalletAccountEditorSheet(
                    editingAccount = uiState.editingAccount,
                    canDelete = uiState.accounts.size > 1,
                    onDismiss = viewModel::closeAccountEditor,
                    onSave = { name, type, initialBalanceCents ->
                        viewModel.saveAccount(
                            editingId = uiState.editingAccount?.id,
                            name = name,
                            type = type,
                            initialBalanceCents = initialBalanceCents
                        )
                    },
                    onDelete = viewModel::deleteAccount
                )
            }

            uiState.pendingImportPreview?.let { importPreview ->
                WalletImportPreviewSheet(
                    preview = importPreview,
                    onDismiss = viewModel::dismissImportPreview,
                    onConfirm = viewModel::confirmImport
                )
            }
        }
    }
}
