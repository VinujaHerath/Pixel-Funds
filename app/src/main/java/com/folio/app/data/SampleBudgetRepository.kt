package com.folio.app.data

import androidx.compose.runtime.Immutable
import com.folio.app.domain.AccountType
import com.folio.app.domain.BillingCycle
import com.folio.app.domain.BudgetCategory
import com.folio.app.domain.CategoryIconKey
import com.folio.app.domain.ExpenseTransaction
import com.folio.app.domain.FolioCurrency
import com.folio.app.domain.MonthlyBudgetSnapshot
import com.folio.app.domain.RecurringExpense
import com.folio.app.domain.RecurringKind
import com.folio.app.domain.TransactionType
import com.folio.app.domain.WalletAccount
import com.folio.app.ui.theme.FolioPolygonKind
import com.folio.app.ui.theme.FolioThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToLong

@Immutable
data class AddedExpenseRecord(
    val transactionId: String,
    val monthIndex: Int,
    val categoryId: String,
    val amountCents: Long,
    val date: LocalDate
)

@Immutable
data class DeletedExpenseRecord(
    val transaction: ExpenseTransaction,
    val monthIndex: Int,
    val categoryId: String,
    val categoryName: String
)

@Immutable
data class LoggedRecurringRecord(
    val recurringId: String,
    val recurringName: String,
    val yearMonth: YearMonth,
    val addedExpense: AddedExpenseRecord
)

class SampleBudgetRepository(
    private val storage: FolioStorage? = null
) {

    private val loadedState: PersistedFolioState? = storage?.load()

    val initialSelectedMonthIndex: Int = loadedState?.selectedMonthIndex
        ?: (loadedState?.snapshots?.lastIndex ?: 2)
    val initialThemeMode: FolioThemeMode = loadedState?.themeMode ?: FolioThemeMode.SYSTEM
    val initialDynamicColor: Boolean = loadedState?.dynamicColorEnabled ?: false
    val initialCurrency: FolioCurrency = loadedState?.currency ?: FolioCurrency.LKR
    val initialHasCompletedOnboarding: Boolean = loadedState?.hasCompletedOnboarding ?: false
    val initialHasCompletedTutorial: Boolean = loadedState?.hasCompletedTutorial ?: false
    val initialIsSampleDataLoaded: Boolean = loadedState?.isSampleDataLoaded ?: true
    val initialHapticsEnabled: Boolean = loadedState?.hapticsEnabled ?: true
    val initialReducedMotionEnabled: Boolean = loadedState?.reducedMotionEnabled ?: false
    val initialWarningThresholdPercent: Int = loadedState?.warningThresholdPercent ?: 75

    private val _snapshots = MutableStateFlow(
        loadedState?.snapshots ?: buildInitialSnapshots()
    )
    val snapshots: StateFlow<List<MonthlyBudgetSnapshot>> = _snapshots.asStateFlow()

    private val _recurringItems = MutableStateFlow(
        when {
            loadedState == null -> buildInitialRecurringItems(initialCurrency)
            !loadedState.hasPersistedRecurring && loadedState.isSampleDataLoaded ->
                buildInitialRecurringItems(initialCurrency)
            else -> loadedState.recurringItems
        }
    )
    val recurringItems: StateFlow<List<RecurringExpense>> = _recurringItems.asStateFlow()

    private val _accounts = MutableStateFlow(
        when {
            loadedState == null -> buildInitialAccounts()
            !loadedState.hasPersistedAccounts -> buildInitialAccounts()
            else -> loadedState.accounts
        }
    )
    val accounts: StateFlow<List<WalletAccount>> = _accounts.asStateFlow()

    fun addAccount(
        name: String,
        type: AccountType,
        initialBalanceCents: Long
    ): WalletAccount? {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return null
        val created = WalletAccount(
            id = "acc_${UUID.randomUUID().toString().take(8)}",
            name = trimmed,
            type = type,
            initialBalanceCents = initialBalanceCents
        )
        _accounts.update { it + created }
        return created
    }

    fun updateAccount(
        accountId: String,
        name: String,
        type: AccountType,
        initialBalanceCents: Long
    ): Boolean {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return false
        var updated = false
        _accounts.update { list ->
            list.map { acc ->
                if (acc.id == accountId) {
                    updated = true
                    acc.copy(
                        name = trimmed,
                        type = type,
                        initialBalanceCents = initialBalanceCents
                    )
                } else {
                    acc
                }
            }
        }
        return updated
    }

    fun deleteAccount(accountId: String): Boolean {
        var removed = false
        _accounts.update { list ->
            val next = list.filterNot { it.id == accountId }
            removed = next.size != list.size
            next
        }
        return removed
    }

    fun applyImport(
        preview: WalletImportPreview,
        mode: WalletImportMode
    ): Int {
        if (preview.snapshots.isEmpty()) return 0

        if (mode == WalletImportMode.REPLACE) {
            _snapshots.value = preview.snapshots.sortedBy { it.yearMonth }
            _accounts.value = if (preview.accounts.isNotEmpty()) {
                preview.accounts
            } else {
                buildInitialAccounts()
            }
            _recurringItems.value = preview.recurringItems
            return (_snapshots.value.size - 1).coerceAtLeast(0)
        }

        // MERGE mode: deduplicate accounts, snapshots, categories, transactions, recurring rules
        val mergedAccounts = _accounts.value.toMutableList()
        val importedAccIdToMergedId = mutableMapOf<String, String>()
        preview.accounts.forEach { impAcc ->
            val existing = mergedAccounts.firstOrNull {
                it.name.equals(impAcc.name, ignoreCase = true)
            }
            if (existing != null) {
                importedAccIdToMergedId[impAcc.id] = existing.id
            } else {
                mergedAccounts += impAcc
                importedAccIdToMergedId[impAcc.id] = impAcc.id
            }
        }
        _accounts.value = mergedAccounts

        val snapshotsByYm = _snapshots.value.associateBy { it.yearMonth }.toMutableMap()
        preview.snapshots.forEach { impSnap ->
            val remappedCats = impSnap.categories.map { cat ->
                cat.copy(
                    transactions = cat.transactions.map { tx ->
                        tx.copy(
                            accountId = tx.accountId?.let { importedAccIdToMergedId[it] ?: it },
                            transferToAccountId = tx.transferToAccountId?.let { importedAccIdToMergedId[it] ?: it }
                        )
                    }
                )
            }
            val existingSnap = snapshotsByYm[impSnap.yearMonth]
            if (existingSnap == null) {
                snapshotsByYm[impSnap.yearMonth] = impSnap.copy(categories = remappedCats)
            } else {
                val mergedCats = existingSnap.categories.toMutableList()
                remappedCats.forEach { impCat ->
                    val existingIdx = mergedCats.indexOfFirst {
                        it.name.equals(impCat.name, ignoreCase = true) && it.kind == impCat.kind
                    }
                    if (existingIdx < 0) {
                        mergedCats += impCat
                    } else {
                        val existingCat = mergedCats[existingIdx]
                        val existingFingerprints = existingCat.transactions.map {
                            "${it.date}|${it.type}|${it.amountCents}|${it.merchant.lowercase()}"
                        }.toHashSet()
                        val newTxs = impCat.transactions
                            .filter { tx ->
                                val fp = "${tx.date}|${tx.type}|${tx.amountCents}|${tx.merchant.lowercase()}"
                                existingFingerprints.add(fp)
                            }
                            .map { it.copy(categoryId = existingCat.id) }
                        mergedCats[existingIdx] = existingCat.copy(
                            transactions = (existingCat.transactions + newTxs).sortedByDescending { it.date }
                        )
                    }
                }
                snapshotsByYm[impSnap.yearMonth] = existingSnap.copy(categories = mergedCats)
            }
        }

        val sortedSnapshots = snapshotsByYm.values.sortedBy { it.yearMonth }
        _snapshots.value = sortedSnapshots

        if (preview.recurringItems.isNotEmpty()) {
            val currentRecs = _recurringItems.value.toMutableList()
            preview.recurringItems.forEach { impRec ->
                val dup = currentRecs.any {
                    it.name.equals(impRec.name, ignoreCase = true) && it.amountCents == impRec.amountCents
                }
                if (!dup) currentRecs += impRec
            }
            _recurringItems.value = currentRecs
        }

        val latestImportedYm = preview.snapshots.maxOfOrNull { it.yearMonth }
        val targetIdx = latestImportedYm?.let { ym ->
            sortedSnapshots.indexOfFirst { it.yearMonth == ym }
        } ?: sortedSnapshots.lastIndex
        return targetIdx.coerceIn(0, (sortedSnapshots.size - 1).coerceAtLeast(0))
    }

    private fun buildInitialAccounts(): List<WalletAccount> = listOf(
        WalletAccount(
            id = "acc_cash",
            name = "Cash",
            type = AccountType.CASH,
            initialBalanceCents = 0L
        ),
        WalletAccount(
            id = "acc_card",
            name = "Main Card",
            type = AccountType.CARD,
            initialBalanceCents = 0L
        )
    )

    fun addExpense(
        monthIndex: Int,
        categoryId: String,
        title: String,
        merchant: String,
        amountCents: Long,
        date: LocalDate? = null,
        note: String? = null,
        type: TransactionType = TransactionType.EXPENSE,
        accountId: String? = null,
        transferToAccountId: String? = null
    ): AddedExpenseRecord? {
        if (amountCents <= 0L) return null

        val transactionId = UUID.randomUUID().toString()
        var addedRecord: AddedExpenseRecord? = null

        _snapshots.update { currentList ->
            if (currentList.isEmpty()) return@update currentList

            val resolvedMonthIndex = resolveMonthIndex(currentList, monthIndex, date)

            currentList.mapIndexed { index, snapshot ->
                if (index != resolvedMonthIndex) {
                    snapshot
                } else {
                    val snapshotRefDate = snapshotRefDate(snapshot)
                    val txDate = date ?: snapshotRefDate
                    val resolvedCatId = if (snapshot.categories.any { it.id == categoryId }) {
                        categoryId
                    } else {
                        snapshot.categories.firstOrNull { it.kind == type }?.id
                            ?: snapshot.categories.firstOrNull()?.id
                            ?: categoryId
                    }
                    val newTx = ExpenseTransaction(
                        id = transactionId,
                        categoryId = resolvedCatId,
                        title = title,
                        merchant = merchant,
                        amountCents = amountCents,
                        date = txDate,
                        note = note,
                        type = type,
                        accountId = accountId,
                        transferToAccountId = transferToAccountId
                    )
                    val updatedCategories = insertTransactionIntoCategory(
                        categories = snapshot.categories,
                        categoryId = resolvedCatId,
                        transaction = newTx
                    )
                    val updatedSparkline = if (type == TransactionType.EXPENSE) {
                        adjustSparklineBucket(
                            dailyTotals = snapshot.dailySpendTotalsCents,
                            snapshotRefDate = snapshotRefDate,
                            txDate = txDate,
                            deltaCents = amountCents
                        )
                    } else {
                        snapshot.dailySpendTotalsCents
                    }
                    addedRecord = AddedExpenseRecord(
                        transactionId = transactionId,
                        monthIndex = resolvedMonthIndex,
                        categoryId = resolvedCatId,
                        amountCents = amountCents,
                        date = txDate
                    )
                    snapshot.copy(
                        categories = updatedCategories,
                        dailySpendTotalsCents = updatedSparkline
                    )
                }
            }
        }
        return addedRecord
    }

    fun removeExpense(
        monthIndex: Int,
        categoryId: String,
        transactionId: String
    ): DeletedExpenseRecord? {
        var deletedRecord: DeletedExpenseRecord? = null
        _snapshots.update { currentList ->
            if (monthIndex !in currentList.indices) return@update currentList
            currentList.mapIndexed { index, snapshot ->
                if (index != monthIndex) {
                    snapshot
                } else {
                    var removedTx: ExpenseTransaction? = null
                    var removedCatName = ""
                    val updatedCategories = snapshot.categories.map { category ->
                        if (category.id == categoryId) {
                            val target = category.transactions.firstOrNull { it.id == transactionId }
                            if (target != null) {
                                removedTx = target
                                removedCatName = category.name
                                category.copy(
                                    transactions = category.transactions.filterNot { it.id == transactionId }
                                )
                            } else {
                                category
                            }
                        } else {
                            category
                        }
                    }
                    val removed = removedTx ?: return@mapIndexed snapshot
                    deletedRecord = DeletedExpenseRecord(
                        transaction = removed,
                        monthIndex = monthIndex,
                        categoryId = categoryId,
                        categoryName = removedCatName
                    )
                    val snapshotRefDate = snapshotRefDate(snapshot)
                    val updatedSparkline = adjustSparklineBucket(
                        dailyTotals = snapshot.dailySpendTotalsCents,
                        snapshotRefDate = snapshotRefDate,
                        txDate = removed.date,
                        deltaCents = -removed.amountCents
                    )
                    snapshot.copy(
                        categories = updatedCategories,
                        dailySpendTotalsCents = updatedSparkline
                    )
                }
            }
        }
        return deletedRecord
    }

    fun restoreExpense(record: DeletedExpenseRecord) {
        _snapshots.update { currentList ->
            if (record.monthIndex !in currentList.indices) return@update currentList
            currentList.mapIndexed { index, snapshot ->
                if (index != record.monthIndex) {
                    snapshot
                } else {
                    val alreadyExists = snapshot.categories.any { cat ->
                        cat.transactions.any { it.id == record.transaction.id }
                    }
                    if (alreadyExists) return@mapIndexed snapshot

                    val updatedCategories = insertTransactionIntoCategory(
                        categories = snapshot.categories,
                        categoryId = record.categoryId,
                        transaction = record.transaction
                    )
                    val updatedSparkline = adjustSparklineBucket(
                        dailyTotals = snapshot.dailySpendTotalsCents,
                        snapshotRefDate = snapshotRefDate(snapshot),
                        txDate = record.transaction.date,
                        deltaCents = record.transaction.amountCents
                    )
                    snapshot.copy(
                        categories = updatedCategories,
                        dailySpendTotalsCents = updatedSparkline
                    )
                }
            }
        }
    }

    fun updateExpense(
        monthIndex: Int,
        originalCategoryId: String,
        transactionId: String,
        newCategoryId: String,
        newAmountCents: Long,
        newDate: LocalDate,
        newTitle: String,
        newMerchant: String,
        newType: TransactionType? = null,
        newAccountId: String? = null,
        newTransferToAccountId: String? = null
    ): AddedExpenseRecord? {
        if (newAmountCents <= 0L) return null
        var resultRecord: AddedExpenseRecord? = null

        _snapshots.update { currentList ->
            if (monthIndex !in currentList.indices) return@update currentList

            var foundOld: ExpenseTransaction? = null
            val listWithoutOld = currentList.mapIndexed { index, snapshot ->
                if (index != monthIndex) {
                    snapshot
                } else {
                    val updatedCategories = snapshot.categories.map { cat ->
                        if (cat.id == originalCategoryId) {
                            val target = cat.transactions.firstOrNull { it.id == transactionId }
                            if (target != null) {
                                foundOld = target
                                cat.copy(transactions = cat.transactions.filterNot { it.id == transactionId })
                            } else {
                                cat
                            }
                        } else {
                            cat
                        }
                    }
                    val oldTx = foundOld
                    if (oldTx != null) {
                        snapshot.copy(
                            categories = updatedCategories,
                            dailySpendTotalsCents = adjustSparklineBucket(
                                dailyTotals = snapshot.dailySpendTotalsCents,
                                snapshotRefDate = snapshotRefDate(snapshot),
                                txDate = oldTx.date,
                                deltaCents = -oldTx.amountCents
                            )
                        )
                    } else {
                        snapshot
                    }
                }
            }

            if (foundOld == null) return@update currentList

            val resolvedMonthIndex = resolveMonthIndex(listWithoutOld, monthIndex, newDate)
            val resolvedType = newType ?: foundOld?.type ?: TransactionType.EXPENSE
            val resolvedAccountId = newAccountId ?: foundOld?.accountId
            val resolvedToAccountId = if (resolvedType == TransactionType.TRANSFER) {
                newTransferToAccountId ?: foundOld?.transferToAccountId
            } else {
                null
            }
            val updatedTx = ExpenseTransaction(
                id = transactionId,
                categoryId = newCategoryId,
                title = newTitle,
                merchant = newMerchant,
                amountCents = newAmountCents,
                date = newDate,
                note = null,
                type = resolvedType,
                accountId = resolvedAccountId,
                transferToAccountId = resolvedToAccountId
            )

            listWithoutOld.mapIndexed { index, snapshot ->
                if (index != resolvedMonthIndex) {
                    snapshot
                } else {
                    val targetCategoryId = if (snapshot.categories.any { it.id == newCategoryId }) {
                        newCategoryId
                    } else {
                        snapshot.categories.firstOrNull()?.id ?: newCategoryId
                    }
                    val finalTx = updatedTx.copy(categoryId = targetCategoryId)
                    val updatedCategories = insertTransactionIntoCategory(
                        categories = snapshot.categories,
                        categoryId = targetCategoryId,
                        transaction = finalTx
                    )
                    val updatedSparkline = adjustSparklineBucket(
                        dailyTotals = snapshot.dailySpendTotalsCents,
                        snapshotRefDate = snapshotRefDate(snapshot),
                        txDate = newDate,
                        deltaCents = newAmountCents
                    )
                    resultRecord = AddedExpenseRecord(
                        transactionId = transactionId,
                        monthIndex = resolvedMonthIndex,
                        categoryId = targetCategoryId,
                        amountCents = newAmountCents,
                        date = newDate
                    )
                    snapshot.copy(
                        categories = updatedCategories,
                        dailySpendTotalsCents = updatedSparkline
                    )
                }
            }
        }
        return resultRecord
    }

    fun updateMonthlyBudget(monthIndex: Int, newBudgetCents: Long) {
        if (newBudgetCents < 100L) return
        _snapshots.update { currentList ->
            if (monthIndex !in currentList.indices) return@update currentList
            currentList.mapIndexed { index, snapshot ->
                if (index == monthIndex) snapshot.copy(totalBudgetCents = newBudgetCents)
                else snapshot
            }
        }
    }

    fun updateCategory(
        monthIndex: Int,
        categoryId: String,
        name: String,
        limitCents: Long,
        iconKey: CategoryIconKey,
        polygonKind: FolioPolygonKind,
        accentIndex: Int
    ) {
        val cleanName = name.trim()
        if (cleanName.isEmpty() || limitCents < 100L) return
        _snapshots.update { currentList ->
            if (monthIndex !in currentList.indices) return@update currentList
            currentList.mapIndexed { index, snapshot ->
                if (index != monthIndex) {
                    snapshot
                } else {
                    snapshot.copy(
                        categories = snapshot.categories.map { cat ->
                            if (cat.id == categoryId) {
                                cat.copy(
                                    name = cleanName,
                                    limitCents = limitCents,
                                    iconKey = iconKey,
                                    polygonKind = polygonKind,
                                    accentIndex = accentIndex
                                )
                            } else {
                                cat
                            }
                        }
                    )
                }
            }
        }
    }

    fun addCategory(
        monthIndex: Int,
        name: String,
        limitCents: Long,
        iconKey: CategoryIconKey,
        polygonKind: FolioPolygonKind,
        accentIndex: Int
    ): BudgetCategory? {
        val cleanName = name.trim()
        if (cleanName.isEmpty() || limitCents < 100L) return null
        val newCat = BudgetCategory(
            id = "cat_${UUID.randomUUID().toString().take(8)}",
            name = cleanName,
            iconKey = iconKey,
            polygonKind = polygonKind,
            accentIndex = accentIndex,
            limitCents = limitCents,
            transactions = emptyList()
        )
        var created: BudgetCategory? = null
        _snapshots.update { currentList ->
            if (monthIndex !in currentList.indices) return@update currentList
            currentList.mapIndexed { index, snapshot ->
                if (index != monthIndex) {
                    snapshot
                } else {
                    created = newCat
                    snapshot.copy(categories = snapshot.categories + newCat)
                }
            }
        }
        return created
    }

    fun deleteCategory(monthIndex: Int, categoryId: String): Boolean {
        var deleted = false
        _snapshots.update { currentList ->
            if (monthIndex !in currentList.indices) return@update currentList
            currentList.mapIndexed { index, snapshot ->
                if (index != monthIndex) {
                    snapshot
                } else if (snapshot.categories.size <= 1) {
                    snapshot
                } else {
                    val filtered = snapshot.categories.filterNot { it.id == categoryId }
                    if (filtered.size < snapshot.categories.size) {
                        deleted = true
                        snapshot.copy(categories = filtered)
                    } else {
                        snapshot
                    }
                }
            }
        }
        return deleted
    }

    fun createNextMonthSnapshot(): Int {
        val last = _snapshots.value.lastOrNull() ?: return -1
        return ensureMonthSnapshot(last.yearMonth.plusMonths(1))
    }

    fun ensureMonthSnapshot(yearMonth: YearMonth): Int {
        var resolvedIndex = -1
        _snapshots.update { currentList ->
            val existingIdx = currentList.indexOfFirst { it.yearMonth == yearMonth }
            if (existingIdx >= 0) {
                resolvedIndex = existingIdx
                return@update currentList
            }
            val template = currentList.minByOrNull { snap ->
                kotlin.math.abs(
                    ChronoUnit.MONTHS.between(snap.yearMonth.atDay(1), yearMonth.atDay(1))
                )
            }
            val todayYm = YearMonth.now()
            val refDay = when {
                yearMonth == todayYm -> LocalDate.now().dayOfMonth.coerceIn(1, yearMonth.lengthOfMonth())
                yearMonth.isBefore(todayYm) -> yearMonth.lengthOfMonth()
                else -> 1
            }
            val newSnapshot = MonthlyBudgetSnapshot(
                yearMonth = yearMonth,
                monthDisplay = yearMonth.format(MonthDisplayFormatter),
                shortMonthDisplay = yearMonth.format(ShortMonthDisplayFormatter),
                totalBudgetCents = template?.totalBudgetCents ?: FolioCurrency.LKR.defaultMonthlyBudgetCents,
                dayOfMonth = refDay,
                daysInMonth = yearMonth.lengthOfMonth(),
                dailySpendTotalsCents = List(7) { 0L },
                categories = (template?.categories ?: buildInitialSnapshots().last().categories).map { cat ->
                    cat.copy(transactions = emptyList())
                }
            )
            val updated = (currentList + newSnapshot).sortedBy { it.yearMonth }
            resolvedIndex = updated.indexOfFirst { it.yearMonth == yearMonth }
            updated
        }
        return resolvedIndex
    }

    fun addRecurringItem(
        name: String,
        amountCents: Long,
        categoryId: String,
        kind: RecurringKind,
        billingCycle: BillingCycle,
        billingDayOfMonth: Int,
        isActive: Boolean = true,
        autoPay: Boolean = true,
        note: String? = null
    ): RecurringExpense? {
        val cleanName = name.trim()
        if (cleanName.isEmpty() || amountCents <= 0L) return null
        val created = RecurringExpense(
            id = "rec_${UUID.randomUUID().toString().take(8)}",
            name = cleanName,
            amountCents = amountCents,
            categoryId = categoryId,
            kind = kind,
            billingCycle = billingCycle,
            billingDayOfMonth = billingDayOfMonth.coerceIn(1, 31),
            isActive = isActive,
            autoPay = autoPay,
            note = note?.trim()?.takeIf { it.isNotEmpty() },
            paidMonths = emptySet()
        )
        _recurringItems.update { it + created }
        return created
    }

    fun updateRecurringItem(
        id: String,
        name: String,
        amountCents: Long,
        categoryId: String,
        kind: RecurringKind,
        billingCycle: BillingCycle,
        billingDayOfMonth: Int,
        isActive: Boolean,
        autoPay: Boolean,
        note: String?
    ): RecurringExpense? {
        val cleanName = name.trim()
        if (cleanName.isEmpty() || amountCents <= 0L) return null
        var updatedItem: RecurringExpense? = null
        _recurringItems.update { list ->
            list.map { item ->
                if (item.id == id) {
                    val next = item.copy(
                        name = cleanName,
                        amountCents = amountCents,
                        categoryId = categoryId,
                        kind = kind,
                        billingCycle = billingCycle,
                        billingDayOfMonth = billingDayOfMonth.coerceIn(1, 31),
                        isActive = isActive,
                        autoPay = autoPay,
                        note = note?.trim()?.takeIf { it.isNotEmpty() }
                    )
                    updatedItem = next
                    next
                } else {
                    item
                }
            }
        }
        return updatedItem
    }

    fun deleteRecurringItem(id: String): RecurringExpense? {
        var removed: RecurringExpense? = null
        _recurringItems.update { list ->
            removed = list.firstOrNull { it.id == id }
            if (removed != null) list.filterNot { it.id == id } else list
        }
        return removed
    }

    fun restoreRecurringItem(item: RecurringExpense) {
        _recurringItems.update { list ->
            if (list.any { it.id == item.id }) list else list + item
        }
    }

    fun toggleRecurringActive(id: String): RecurringExpense? {
        var toggled: RecurringExpense? = null
        _recurringItems.update { list ->
            list.map { item ->
                if (item.id == id) {
                    val next = item.copy(isActive = !item.isActive)
                    toggled = next
                    next
                } else {
                    item
                }
            }
        }
        return toggled
    }

    fun markRecurringPaidForMonth(id: String, yearMonth: YearMonth, paid: Boolean) {
        val ymKey = yearMonth.toString()
        _recurringItems.update { list ->
            list.map { item ->
                if (item.id == id) {
                    val nextPaid = if (paid) item.paidMonths + ymKey else item.paidMonths - ymKey
                    item.copy(paidMonths = nextPaid)
                } else {
                    item
                }
            }
        }
    }

    fun logRecurringChargeToMonth(
        monthIndex: Int,
        recurringId: String
    ): LoggedRecurringRecord? {
        val item = _recurringItems.value.firstOrNull { it.id == recurringId } ?: return null
        val snapshot = _snapshots.value.getOrNull(monthIndex) ?: return null
        val targetCategoryId = if (snapshot.categories.any { it.id == item.categoryId }) {
            item.categoryId
        } else {
            snapshot.categories.firstOrNull()?.id ?: item.categoryId
        }
        val txDate = item.dueDateIn(snapshot.yearMonth)
        val added = addExpense(
            monthIndex = monthIndex,
            categoryId = targetCategoryId,
            title = "${item.billingCycle.label} ${item.kind.label.lowercase(Locale.US)}",
            merchant = item.name,
            amountCents = item.amountCents,
            date = txDate,
            note = item.note
        ) ?: return null
        markRecurringPaidForMonth(recurringId, snapshot.yearMonth, paid = true)
        return LoggedRecurringRecord(
            recurringId = item.id,
            recurringName = item.name,
            yearMonth = snapshot.yearMonth,
            addedExpense = added
        )
    }

    fun undoLoggedRecurringCharge(record: LoggedRecurringRecord) {
        removeExpense(
            monthIndex = record.addedExpense.monthIndex,
            categoryId = record.addedExpense.categoryId,
            transactionId = record.addedExpense.transactionId
        )
        markRecurringPaidForMonth(record.recurringId, record.yearMonth, paid = false)
    }

    fun persistState(
        selectedMonthIndex: Int,
        themeMode: FolioThemeMode,
        dynamicColorEnabled: Boolean,
        currency: FolioCurrency = FolioCurrency.LKR,
        hasCompletedOnboarding: Boolean = false,
        hasCompletedTutorial: Boolean = false,
        isSampleDataLoaded: Boolean = true,
        hapticsEnabled: Boolean = true,
        reducedMotionEnabled: Boolean = false,
        warningThresholdPercent: Int = 75
    ) {
        val currentSnapshots = _snapshots.value
        if (currentSnapshots.isEmpty()) return
        storage?.save(
            PersistedFolioState(
                snapshots = currentSnapshots,
                selectedMonthIndex = selectedMonthIndex.coerceIn(0, currentSnapshots.lastIndex),
                themeMode = themeMode,
                dynamicColorEnabled = dynamicColorEnabled,
                currency = currency,
                hasCompletedOnboarding = hasCompletedOnboarding,
                hasCompletedTutorial = hasCompletedTutorial,
                isSampleDataLoaded = isSampleDataLoaded,
                hapticsEnabled = hapticsEnabled,
                reducedMotionEnabled = reducedMotionEnabled,
                warningThresholdPercent = warningThresholdPercent,
                recurringItems = _recurringItems.value,
                hasPersistedRecurring = true,
                accounts = _accounts.value,
                hasPersistedAccounts = true
            )
        )
    }

    fun exportJson(
        selectedMonthIndex: Int,
        themeMode: FolioThemeMode,
        dynamicColorEnabled: Boolean,
        currency: FolioCurrency,
        hasCompletedOnboarding: Boolean,
        hasCompletedTutorial: Boolean = false,
        isSampleDataLoaded: Boolean,
        hapticsEnabled: Boolean,
        reducedMotionEnabled: Boolean,
        warningThresholdPercent: Int
    ): String {
        val currentSnapshots = _snapshots.value
        return FolioStateSerializer.encode(
            PersistedFolioState(
                snapshots = currentSnapshots,
                selectedMonthIndex = selectedMonthIndex.coerceIn(0, (currentSnapshots.size - 1).coerceAtLeast(0)),
                themeMode = themeMode,
                dynamicColorEnabled = dynamicColorEnabled,
                currency = currency,
                hasCompletedOnboarding = hasCompletedOnboarding,
                hasCompletedTutorial = hasCompletedTutorial,
                isSampleDataLoaded = isSampleDataLoaded,
                hapticsEnabled = hapticsEnabled,
                reducedMotionEnabled = reducedMotionEnabled,
                warningThresholdPercent = warningThresholdPercent,
                recurringItems = _recurringItems.value,
                hasPersistedRecurring = true,
                accounts = _accounts.value,
                hasPersistedAccounts = true
            )
        )
    }

    fun loadSampleData(currency: FolioCurrency = FolioCurrency.LKR) {
        val base = buildInitialSnapshots()
        _recurringItems.value = buildInitialRecurringItems(currency)
        if (currency.demoScale == 1.0) {
            _snapshots.value = base
            return
        }
        val scale = currency.demoScale
        _snapshots.value = base.map { snap ->
            snap.copy(
                totalBudgetCents = scaleBudgetAmount(snap.totalBudgetCents, scale),
                dailySpendTotalsCents = snap.dailySpendTotalsCents.map { scaleSpendAmount(it, scale) },
                categories = snap.categories.map { cat ->
                    cat.copy(
                        limitCents = scaleBudgetAmount(cat.limitCents, scale),
                        transactions = cat.transactions.map { tx ->
                            tx.copy(amountCents = scaleSpendAmount(tx.amountCents, scale))
                        }
                    )
                }
            )
        }
    }

    fun removeSampleData(currency: FolioCurrency = FolioCurrency.LKR) {
        _recurringItems.update { list -> list.filterNot { isSampleRecurringId(it.id) } }
        val cleaned = _snapshots.value.mapNotNull { snap ->
            val updatedCats = snap.categories.map { cat ->
                cat.copy(
                    transactions = cat.transactions.filterNot { isSampleTxId(it.id) }
                )
            }
            val hasUserTx = updatedCats.any { it.transactions.isNotEmpty() }
            val isDefaultSampleMonth = snap.yearMonth == YearMonth.of(2026, 9) ||
                snap.yearMonth == YearMonth.of(2026, 10)
            if (!hasUserTx && isDefaultSampleMonth) {
                null
            } else {
                val refDate = snapshotRefDate(snap)
                val rebuiltSparkline = List(7) { idx ->
                    val targetDate = refDate.minusDays((6 - idx).toLong())
                    updatedCats.sumOf { cat ->
                        cat.transactions.filter { it.date == targetDate }.sumOf { it.amountCents }
                    }
                }
                snap.copy(
                    categories = updatedCats,
                    dailySpendTotalsCents = rebuiltSparkline
                )
            }
        }
        if (cleaned.isEmpty() || cleaned.all { it.totalTransactionCount == 0 }) {
            startFreshLedger(currency)
        } else {
            _snapshots.value = cleaned
        }
    }

    fun startFreshLedger(
        currency: FolioCurrency = FolioCurrency.LKR,
        monthlyBudgetCents: Long? = null
    ) {
        val today = LocalDate.now()
        val ym = YearMonth.from(today)
        val totalCap = monthlyBudgetCents ?: currency.defaultMonthlyBudgetCents
        val defaultCatScale = currency.demoScale

        fun catCap(lkrCents: Long): Long = if (defaultCatScale == 1.0) {
            lkrCents
        } else {
            scaleBudgetAmount(lkrCents, defaultCatScale)
        }

        val freshSnapshot = MonthlyBudgetSnapshot(
            yearMonth = ym,
            monthDisplay = ym.format(MonthDisplayFormatter),
            shortMonthDisplay = ym.format(ShortMonthDisplayFormatter),
            totalBudgetCents = totalCap,
            dayOfMonth = today.dayOfMonth,
            daysInMonth = ym.lengthOfMonth(),
            dailySpendTotalsCents = List(7) { 0L },
            categories = listOf(
                BudgetCategory(
                    id = "dining",
                    name = "Food & Dining",
                    iconKey = CategoryIconKey.DINING,
                    polygonKind = FolioPolygonKind.COOKIE_6,
                    accentIndex = 0,
                    limitCents = catCap(3_500_000L),
                    transactions = emptyList()
                ),
                BudgetCategory(
                    id = "groceries",
                    name = "Groceries",
                    iconKey = CategoryIconKey.GROCERIES,
                    polygonKind = FolioPolygonKind.FLOWER,
                    accentIndex = 1,
                    limitCents = catCap(4_500_000L),
                    transactions = emptyList()
                ),
                BudgetCategory(
                    id = "transport",
                    name = "Transport",
                    iconKey = CategoryIconKey.TRANSPORT,
                    polygonKind = FolioPolygonKind.SOFT_BURST,
                    accentIndex = 2,
                    limitCents = catCap(1_800_000L),
                    transactions = emptyList()
                ),
                BudgetCategory(
                    id = "utilities",
                    name = "Utilities & Bills",
                    iconKey = CategoryIconKey.UTILITIES,
                    polygonKind = FolioPolygonKind.DIAMOND,
                    accentIndex = 3,
                    limitCents = catCap(2_500_000L),
                    transactions = emptyList()
                ),
                BudgetCategory(
                    id = "lifestyle",
                    name = "Shopping & Lifestyle",
                    iconKey = CategoryIconKey.LIFESTYLE,
                    polygonKind = FolioPolygonKind.PUFFY_DIAMOND,
                    accentIndex = 4,
                    limitCents = catCap(2_200_000L),
                    transactions = emptyList()
                )
            )
        )
        _snapshots.value = listOf(freshSnapshot)
        _recurringItems.value = emptyList()
    }

    private fun isSampleTxId(id: String): Boolean =
        id.startsWith("sep-") || id.startsWith("oct-") || id.startsWith("nov-")

    private fun isSampleRecurringId(id: String): Boolean =
        id.startsWith("rec-sample-")

    private fun buildInitialRecurringItems(currency: FolioCurrency = FolioCurrency.LKR): List<RecurringExpense> {
        val scale = currency.demoScale
        fun scaled(lkrCents: Long): Long = if (scale == 1.0) lkrCents else scaleSpendAmount(lkrCents, scale)
        return listOf(
            RecurringExpense(
                id = "rec-sample-spotify",
                name = "Spotify Duo",
                amountCents = scaled(145_000L),
                categoryId = "lifestyle",
                kind = RecurringKind.SUBSCRIPTION,
                billingCycle = BillingCycle.MONTHLY,
                billingDayOfMonth = 22,
                isActive = true,
                autoPay = true,
                note = "Music streaming plan",
                paidMonths = setOf("2026-09", "2026-10")
            ),
            RecurringExpense(
                id = "rec-sample-netflix",
                name = "Netflix Standard",
                amountCents = scaled(290_000L),
                categoryId = "lifestyle",
                kind = RecurringKind.SUBSCRIPTION,
                billingCycle = BillingCycle.MONTHLY,
                billingDayOfMonth = 24,
                isActive = true,
                autoPay = true,
                note = "HD streaming",
                paidMonths = setOf("2026-09", "2026-10")
            ),
            RecurringExpense(
                id = "rec-sample-fibre",
                name = "SLT Fibre Broadband",
                amountCents = scaled(580_000L),
                categoryId = "utilities",
                kind = RecurringKind.BILL,
                billingCycle = BillingCycle.MONTHLY,
                billingDayOfMonth = 5,
                isActive = true,
                autoPay = true,
                note = "Home fiber internet",
                paidMonths = setOf("2026-09", "2026-10", "2026-11")
            ),
            RecurringExpense(
                id = "rec-sample-electricity",
                name = "CEB Electricity",
                amountCents = scaled(690_000L),
                categoryId = "utilities",
                kind = RecurringKind.BILL,
                billingCycle = BillingCycle.MONTHLY,
                billingDayOfMonth = 11,
                isActive = true,
                autoPay = false,
                note = "Monthly power bill",
                paidMonths = setOf("2026-09", "2026-10", "2026-11")
            ),
            RecurringExpense(
                id = "rec-sample-google-one",
                name = "Google One 2TB",
                amountCents = scaled(2_990_000L),
                categoryId = "utilities",
                kind = RecurringKind.SUBSCRIPTION,
                billingCycle = BillingCycle.YEARLY,
                billingDayOfMonth = 28,
                isActive = true,
                autoPay = true,
                note = "Cloud backup & storage",
                paidMonths = emptySet()
            ),
            RecurringExpense(
                id = "rec-sample-gym",
                name = "Fitness Club",
                amountCents = scaled(450_000L),
                categoryId = "lifestyle",
                kind = RecurringKind.SUBSCRIPTION,
                billingCycle = BillingCycle.MONTHLY,
                billingDayOfMonth = 1,
                isActive = false,
                autoPay = false,
                note = "Paused for travel",
                paidMonths = setOf("2026-09")
            )
        )
    }

    private fun scaleBudgetAmount(lkrCents: Long, scale: Double): Long {
        val scaledUnits = ((lkrCents / 100.0) * scale)
        val roundedUnits = ((scaledUnits / 10.0).roundToLong() * 10L).coerceAtLeast(50L)
        return roundedUnits * 100L
    }

    private fun scaleSpendAmount(lkrCents: Long, scale: Double): Long {
        val scaledUnits = ((lkrCents / 100.0) * scale).roundToLong().coerceAtLeast(1L)
        return scaledUnits * 100L
    }

    private fun resolveMonthIndex(
        list: List<MonthlyBudgetSnapshot>,
        fallbackIndex: Int,
        date: LocalDate?
    ): Int {
        if (date != null) {
            val targetYm = YearMonth.from(date)
            val matched = list.indexOfFirst { it.yearMonth == targetYm }
            if (matched >= 0) return matched
        }
        return fallbackIndex.coerceIn(0, list.lastIndex)
    }

    private fun snapshotRefDate(snapshot: MonthlyBudgetSnapshot): LocalDate =
        snapshot.yearMonth.atDay(snapshot.dayOfMonth.coerceIn(1, snapshot.daysInMonth))

    private fun insertTransactionIntoCategory(
        categories: List<BudgetCategory>,
        categoryId: String,
        transaction: ExpenseTransaction
    ): List<BudgetCategory> = categories.map { category ->
        if (category.id == categoryId) {
            val combined = listOf(transaction) + category.transactions
            category.copy(transactions = combined.sortedByDescending { it.date })
        } else {
            category
        }
    }

    private fun adjustSparklineBucket(
        dailyTotals: List<Long>,
        snapshotRefDate: LocalDate,
        txDate: LocalDate,
        deltaCents: Long
    ): List<Long> {
        if (dailyTotals.isEmpty()) return dailyTotals
        val daysAgo = ChronoUnit.DAYS.between(txDate, snapshotRefDate).toInt()
        val targetBucket = when {
            daysAgo in 0 until dailyTotals.size -> dailyTotals.lastIndex - daysAgo
            daysAgo < 0 -> dailyTotals.lastIndex
            else -> -1
        }
        if (targetBucket !in dailyTotals.indices) return dailyTotals
        return dailyTotals.toMutableList().apply {
            this[targetBucket] = (this[targetBucket] + deltaCents).coerceAtLeast(0L)
        }
    }

    fun resetDemoData(currency: FolioCurrency = FolioCurrency.LKR) {
        loadSampleData(currency)
    }

    private companion object {
        val MonthDisplayFormatter: DateTimeFormatter =
            DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US)
        val ShortMonthDisplayFormatter: DateTimeFormatter =
            DateTimeFormatter.ofPattern("MMM yyyy", Locale.US)
    }

    private fun buildInitialSnapshots(): List<MonthlyBudgetSnapshot> {
        return listOf(
            buildSeptemberSnapshot(),
            buildOctoberSnapshot(),
            buildNovemberSnapshot()
        )
    }

    private fun buildNovemberSnapshot(): MonthlyBudgetSnapshot {
        val ym = YearMonth.of(2026, 11)
        val diningTx = listOf(
            ExpenseTransaction("nov-d1", "dining", "Seafood dinner", "Ministry of Crab", 1_190_000L, ym.atDay(18), "Family birthday"),
            ExpenseTransaction("nov-d2", "dining", "Lunch delivery", "PickMe Food", 420_000L, ym.atDay(17)),
            ExpenseTransaction("nov-d3", "dining", "Roast & croissant", "Barista Coffee", 185_000L, ym.atDay(19), "Morning focus brew"),
            ExpenseTransaction("nov-d4", "dining", "Dinner takeout", "Kottu Labs", 365_000L, ym.atDay(12)),
            ExpenseTransaction("nov-d5", "dining", "Weekend brunch", "Department of Coffee", 680_000L, ym.atDay(7))
        )
        val groceryTx = listOf(
            ExpenseTransaction("nov-g1", "groceries", "Weekly produce & pantry", "Keells Super", 1_245_000L, ym.atDay(16)),
            ExpenseTransaction("nov-g2", "groceries", "Household essentials", "Cargills Food City", 985_000L, ym.atDay(9)),
            ExpenseTransaction("nov-g3", "groceries", "Fresh dairy & bakery", "Arpico Supercentre", 890_000L, ym.atDay(3))
        )
        val transportTx = listOf(
            ExpenseTransaction("nov-t1", "transport", "Full tank Octane 95", "Ceypetco Fuel", 780_000L, ym.atDay(15)),
            ExpenseTransaction("nov-t2", "transport", "Airport & client rides", "PickMe Ride", 545_000L, ym.atDay(13)),
            ExpenseTransaction("nov-t3", "transport", "Evening city trips", "Uber Colombo", 410_000L, ym.atDay(8)),
            ExpenseTransaction("nov-t4", "transport", "Highway toll & parking", "Expressway Pass", 250_000L, ym.atDay(4))
        )
        val utilitiesTx = listOf(
            ExpenseTransaction("nov-u1", "utilities", "Monthly electricity bill", "CEB Electricity", 690_000L, ym.atDay(11)),
            ExpenseTransaction("nov-u2", "utilities", "Fibre broadband", "SLT Fibre", 580_000L, ym.atDay(5)),
            ExpenseTransaction("nov-u3", "utilities", "Mobile postpaid", "Dialog Axiata", 380_000L, ym.atDay(2))
        )
        val lifestyleTx = listOf(
            ExpenseTransaction("nov-l1", "lifestyle", "Running sneakers", "One Galle Face", 590_000L, ym.atDay(14)),
            ExpenseTransaction("nov-l2", "lifestyle", "Linen shirt", "Odel", 420_000L, ym.atDay(6)),
            ExpenseTransaction("nov-l3", "lifestyle", "Desk organizer", "Daraz", 240_000L, ym.atDay(1))
        )

        return MonthlyBudgetSnapshot(
            yearMonth = ym,
            monthDisplay = "November 2026",
            shortMonthDisplay = "Nov 2026",
            totalBudgetCents = 18_500_000L,
            dayOfMonth = 19,
            daysInMonth = 30,
            dailySpendTotalsCents = listOf(
                540_000L, 820_000L, 410_000L, 1_150_000L, 620_000L, 930_000L, 1_375_000L
            ),
            categories = listOf(
                BudgetCategory(
                    id = "dining",
                    name = "Food & Dining",
                    iconKey = CategoryIconKey.DINING,
                    polygonKind = FolioPolygonKind.COOKIE_6,
                    accentIndex = 0,
                    limitCents = 3_500_000L,
                    transactions = diningTx
                ),
                BudgetCategory(
                    id = "groceries",
                    name = "Groceries",
                    iconKey = CategoryIconKey.GROCERIES,
                    polygonKind = FolioPolygonKind.FLOWER,
                    accentIndex = 1,
                    limitCents = 4_500_000L,
                    transactions = groceryTx
                ),
                BudgetCategory(
                    id = "transport",
                    name = "Transport",
                    iconKey = CategoryIconKey.TRANSPORT,
                    polygonKind = FolioPolygonKind.SOFT_BURST,
                    accentIndex = 2,
                    limitCents = 1_800_000L,
                    transactions = transportTx
                ),
                BudgetCategory(
                    id = "utilities",
                    name = "Utilities & Bills",
                    iconKey = CategoryIconKey.UTILITIES,
                    polygonKind = FolioPolygonKind.DIAMOND,
                    accentIndex = 3,
                    limitCents = 2_500_000L,
                    transactions = utilitiesTx
                ),
                BudgetCategory(
                    id = "lifestyle",
                    name = "Shopping & Lifestyle",
                    iconKey = CategoryIconKey.LIFESTYLE,
                    polygonKind = FolioPolygonKind.PUFFY_DIAMOND,
                    accentIndex = 4,
                    limitCents = 2_200_000L,
                    transactions = lifestyleTx
                )
            )
        )
    }

    private fun buildOctoberSnapshot(): MonthlyBudgetSnapshot {
        val ym = YearMonth.of(2026, 10)
        return MonthlyBudgetSnapshot(
            yearMonth = ym,
            monthDisplay = "October 2026",
            shortMonthDisplay = "Oct 2026",
            totalBudgetCents = 18_000_000L,
            dayOfMonth = 27,
            daysInMonth = 31,
            dailySpendTotalsCents = listOf(
                910_000L, 1_120_000L, 780_000L, 1_450_000L, 860_000L, 1_290_000L, 1_540_000L
            ),
            categories = listOf(
                BudgetCategory(
                    id = "dining",
                    name = "Food & Dining",
                    iconKey = CategoryIconKey.DINING,
                    polygonKind = FolioPolygonKind.COOKIE_6,
                    accentIndex = 0,
                    limitCents = 3_500_000L,
                    transactions = listOf(
                        ExpenseTransaction("oct-d1", "dining", "Client dinner", "Shangri-La Table One", 1_950_000L, ym.atDay(24)),
                        ExpenseTransaction("oct-d2", "dining", "Coffee & pastries", "Peppermint Cafe", 1_650_000L, ym.atDay(14))
                    )
                ),
                BudgetCategory(
                    id = "groceries",
                    name = "Groceries",
                    iconKey = CategoryIconKey.GROCERIES,
                    polygonKind = FolioPolygonKind.FLOWER,
                    accentIndex = 1,
                    limitCents = 4_500_000L,
                    transactions = listOf(
                        ExpenseTransaction("oct-g1", "groceries", "Monthly dry goods", "Keells Super", 2_620_000L, ym.atDay(19)),
                        ExpenseTransaction("oct-g2", "groceries", "Fresh produce", "Cargills Food City", 1_950_000L, ym.atDay(5))
                    )
                ),
                BudgetCategory(
                    id = "transport",
                    name = "Transport",
                    iconKey = CategoryIconKey.TRANSPORT,
                    polygonKind = FolioPolygonKind.SOFT_BURST,
                    accentIndex = 2,
                    limitCents = 2_000_000L,
                    transactions = listOf(
                        ExpenseTransaction("oct-t1", "transport", "Outstation fuel & service", "Ceypetco Fuel", 1_500_000L, ym.atDay(21)),
                        ExpenseTransaction("oct-t2", "transport", "City commutes", "PickMe Ride", 600_000L, ym.atDay(10))
                    )
                ),
                BudgetCategory(
                    id = "utilities",
                    name = "Utilities & Bills",
                    iconKey = CategoryIconKey.UTILITIES,
                    polygonKind = FolioPolygonKind.DIAMOND,
                    accentIndex = 3,
                    limitCents = 2_500_000L,
                    transactions = listOf(
                        ExpenseTransaction("oct-u1", "utilities", "Power, water & internet", "CEB & SLT", 2_250_000L, ym.atDay(9))
                    )
                ),
                BudgetCategory(
                    id = "lifestyle",
                    name = "Shopping & Lifestyle",
                    iconKey = CategoryIconKey.LIFESTYLE,
                    polygonKind = FolioPolygonKind.PUFFY_DIAMOND,
                    accentIndex = 4,
                    limitCents = 3_500_000L,
                    transactions = listOf(
                        ExpenseTransaction("oct-l1", "lifestyle", "Audio headphones", "Abans", 2_800_000L, ym.atDay(16)),
                        ExpenseTransaction("oct-l2", "lifestyle", "Books & gifts", "Sarasavi Bookshop", 1_500_000L, ym.atDay(4))
                    )
                )
            )
        )
    }

    private fun buildSeptemberSnapshot(): MonthlyBudgetSnapshot {
        val ym = YearMonth.of(2026, 9)
        return MonthlyBudgetSnapshot(
            yearMonth = ym,
            monthDisplay = "September 2026",
            shortMonthDisplay = "Sep 2026",
            totalBudgetCents = 18_000_000L,
            dayOfMonth = 30,
            daysInMonth = 30,
            dailySpendTotalsCents = listOf(
                320_000L, 480_000L, 510_000L, 390_000L, 640_000L, 420_000L, 460_000L
            ),
            categories = listOf(
                BudgetCategory(
                    id = "dining",
                    name = "Food & Dining",
                    iconKey = CategoryIconKey.DINING,
                    polygonKind = FolioPolygonKind.COOKIE_6,
                    accentIndex = 0,
                    limitCents = 3_500_000L,
                    transactions = listOf(
                        ExpenseTransaction("sep-d1", "dining", "Lunch & coffee", "Barista Coffee", 2_340_000L, LocalDate.of(2026, 9, 22))
                    )
                ),
                BudgetCategory(
                    id = "groceries",
                    name = "Groceries",
                    iconKey = CategoryIconKey.GROCERIES,
                    polygonKind = FolioPolygonKind.FLOWER,
                    accentIndex = 1,
                    limitCents = 4_500_000L,
                    transactions = listOf(
                        ExpenseTransaction("sep-g1", "groceries", "Monthly groceries", "Keells Super", 3_480_000L, LocalDate.of(2026, 9, 18))
                    )
                ),
                BudgetCategory(
                    id = "transport",
                    name = "Transport",
                    iconKey = CategoryIconKey.TRANSPORT,
                    polygonKind = FolioPolygonKind.SOFT_BURST,
                    accentIndex = 2,
                    limitCents = 2_000_000L,
                    transactions = listOf(
                        ExpenseTransaction("sep-t1", "transport", "Fuel & rides", "PickMe Ride", 1_450_000L, LocalDate.of(2026, 9, 15))
                    )
                ),
                BudgetCategory(
                    id = "utilities",
                    name = "Utilities & Bills",
                    iconKey = CategoryIconKey.UTILITIES,
                    polygonKind = FolioPolygonKind.DIAMOND,
                    accentIndex = 3,
                    limitCents = 2_500_000L,
                    transactions = listOf(
                        ExpenseTransaction("sep-u1", "utilities", "Utilities bundle", "CEB & Dialog", 1_820_000L, LocalDate.of(2026, 9, 10))
                    )
                ),
                BudgetCategory(
                    id = "lifestyle",
                    name = "Shopping & Lifestyle",
                    iconKey = CategoryIconKey.LIFESTYLE,
                    polygonKind = FolioPolygonKind.PUFFY_DIAMOND,
                    accentIndex = 4,
                    limitCents = 3_000_000L,
                    transactions = listOf(
                        ExpenseTransaction("sep-l1", "lifestyle", "Home studio lamp", "Odel", 2_100_000L, LocalDate.of(2026, 9, 6))
                    )
                )
            )
        )
    }
}
