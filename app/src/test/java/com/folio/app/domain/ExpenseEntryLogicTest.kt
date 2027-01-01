package com.folio.app.domain

import com.folio.app.data.SampleBudgetRepository
import com.folio.app.ui.theme.FolioPolygonKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class ExpenseEntryLogicTest {

    @Test
    fun amountInput_emptyAndZero_areNotValidPositive() {
        val empty = ExpenseAmountInput()
        assertTrue(empty.isEmpty)
        assertFalse(empty.isValidPositive)
        assertEquals(0L, empty.cents)
        assertEquals("0", empty.formattedDigits)

        val zero = empty.appendDigit('0')
        assertFalse(zero.isEmpty)
        assertFalse(zero.isValidPositive)
        assertEquals(0L, zero.cents)
        assertEquals("0", zero.formattedDigits)

        val stillZero = zero.appendDigit('0')
        assertEquals("0", stillZero.rawInput)

        val replaced = zero.appendDigit('5')
        assertEquals("5", replaced.rawInput)
        assertEquals(500L, replaced.cents)
        assertTrue(replaced.isValidPositive)
    }

    @Test
    fun amountInput_decimalAndDigitCaps_computeExactCentsAndFormatting() {
        var input = ExpenseAmountInput().appendDecimal()
        assertEquals("0.", input.rawInput)
        assertEquals("0.", input.formattedDigits)
        assertEquals(0L, input.cents)

        input = input.appendDecimal()
        assertEquals("0.", input.rawInput)

        input = input.appendDigit('0').appendDigit('5')
        assertEquals(5L, input.cents)
        assertEquals("0.05", input.formattedDigits)

        val extraFrac = input.appendDigit('9')
        assertEquals("0.05", extraFrac.rawInput)

        var half = ExpenseAmountInput().appendDecimal().appendDigit('5')
        assertEquals(50L, half.cents)
        assertEquals("0.5", half.formattedDigits)

        var nineteen = ExpenseAmountInput()
            .appendDigit('1').appendDigit('9')
            .appendDecimal()
            .appendDigit('9').appendDigit('9')
        assertEquals(1999L, nineteen.cents)
        assertEquals("19.99", nineteen.formattedDigits)

        var grouped = ExpenseAmountInput()
            .appendDigit('1').appendDigit('4').appendDigit('5').appendDigit('0')
        assertEquals(145_000L, grouped.cents)
        assertEquals("1,450", grouped.formattedDigits)
        assertEquals("1,450.", grouped.appendDecimal().formattedDigits)
        assertEquals("1,450.5", grouped.appendDecimal().appendDigit('5').formattedDigits)
        assertEquals("1,450.50", grouped.appendDecimal().appendDigit('5').appendDigit('0').formattedDigits)

        var maxWhole = ExpenseAmountInput()
        repeat(10) { maxWhole = maxWhole.appendDigit('9') }
        assertEquals(8, maxWhole.rawInput.length)
        assertEquals("99,999,999", maxWhole.formattedDigits)
    }

    @Test
    fun amountInput_backspaceAndClear_updateStateCleanly() {
        val input = ExpenseAmountInput("12.5")
        assertEquals("12.", input.backspace().rawInput)
        assertEquals("12", input.backspace().backspace().rawInput)
        assertEquals("", input.clear().rawInput)
        assertEquals("", ExpenseAmountInput("").backspace().rawInput)
    }

    @Test
    fun dateHelpers_utcRoundTripAndChipLabels_workAcrossBoundaries() {
        val refToday = LocalDate.of(2026, 11, 19)
        assertEquals(refToday, utcMillisToLocalDate(refToday.toUtcMidnightMillis()))

        val edgeDate = LocalDate.of(2026, 1, 1)
        assertEquals(edgeDate, utcMillisToLocalDate(edgeDate.toUtcMidnightMillis()))

        assertEquals("Today", formatExpenseDateChip(refToday, refToday))
        assertEquals("Yesterday", formatExpenseDateChip(refToday.minusDays(1), refToday))
        assertEquals("Nov 12", formatExpenseDateChip(LocalDate.of(2026, 11, 12), refToday))
        assertEquals("Dec 25, 2025", formatExpenseDateChip(LocalDate.of(2025, 12, 25), refToday))
    }

    @Test
    fun buildExpenseTitleAndMerchant_handlesBlankAndCustomNotes() {
        assertEquals("Logged expense" to "Food & Dining", buildExpenseTitleAndMerchant("Food & Dining", null))
        assertEquals("Logged expense" to "Food & Dining", buildExpenseTitleAndMerchant("Food & Dining", "   "))
        assertEquals("Food & Dining" to "Barista Coffee", buildExpenseTitleAndMerchant("Food & Dining", "  Barista Coffee "))
    }

    @Test
    fun repository_addExpenseWithDateAndUndo_routesMonthOrdersAndRestoresTotals() {
        val repo = SampleBudgetRepository()
        val initialSnapshots = repo.snapshots.value
        val initialOct = initialSnapshots[1]
        val initialNov = initialSnapshots[2]

        // Route to October 2026 even if called while viewing November (index 2)
        val octDate = LocalDate.of(2026, 10, 20)
        val addedOct = repo.addExpense(
            monthIndex = 2,
            categoryId = "dining",
            title = "Food & Dining",
            merchant = "Galle Face Bistro",
            amountCents = 250_000L,
            date = octDate
        )
        assertNotNull(addedOct)
        assertEquals(1, addedOct!!.monthIndex)

        val updatedOct = repo.snapshots.value[1]
        assertEquals(initialOct.totalSpentCents + 250_000L, updatedOct.totalSpentCents)
        assertEquals(initialOct.totalTransactionCount + 1, updatedOct.totalTransactionCount)
        assertEquals(initialNov.totalSpentCents, repo.snapshots.value[2].totalSpentCents)

        val octDiningDates = updatedOct.categories.first { it.id == "dining" }.transactions.map { it.date }
        assertEquals(listOf(LocalDate.of(2026, 10, 24), octDate, LocalDate.of(2026, 10, 14)), octDiningDates)

        // Add to November sparkline window (Nov 18 = 1 day before Nov 19 refDate)
        val novSparkSize = initialNov.dailySpendTotalsCents.size
        val addedNov = repo.addExpense(
            monthIndex = 2,
            categoryId = "dining",
            title = "Logged expense",
            merchant = "Food & Dining",
            amountCents = 150_000L,
            date = LocalDate.of(2026, 11, 18)
        )
        assertNotNull(addedNov)
        assertEquals(2, addedNov!!.monthIndex)
        val afterNovAdd = repo.snapshots.value[2]
        assertEquals(
            initialNov.dailySpendTotalsCents[novSparkSize - 2] + 150_000L,
            afterNovAdd.dailySpendTotalsCents[novSparkSize - 2]
        )

        // Undo both additions and confirm exact restoration
        repo.removeExpense(addedOct.monthIndex, addedOct.categoryId, addedOct.transactionId)
        repo.removeExpense(addedNov.monthIndex, addedNov.categoryId, addedNov.transactionId)

        val restoredOct = repo.snapshots.value[1]
        val restoredNov = repo.snapshots.value[2]
        assertEquals(initialOct.totalSpentCents, restoredOct.totalSpentCents)
        assertEquals(initialOct.totalTransactionCount, restoredOct.totalTransactionCount)
        assertEquals(initialNov.totalSpentCents, restoredNov.totalSpentCents)
        assertEquals(initialNov.dailySpendTotalsCents, restoredNov.dailySpendTotalsCents)
    }

    @Test
    fun fromCentsAndExtractEditableNote_handleZeroWholeAndFractionalValues() {
        assertEquals("", ExpenseAmountInput.fromCents(0L).rawInput)
        assertEquals("1450", ExpenseAmountInput.fromCents(145_000L).rawInput)
        assertEquals("1450.05", ExpenseAmountInput.fromCents(145_005L).rawInput)
        assertEquals("99.50", ExpenseAmountInput.fromCents(9_950L).rawInput)

        val genericTx = ExpenseTransaction("1", "dining", "Logged expense", "Food & Dining", 10_000L, LocalDate.of(2026, 11, 19))
        assertEquals("", extractEditableNote(genericTx, "Food & Dining"))

        val merchantTx = ExpenseTransaction("2", "dining", "Food & Dining", "Barista Coffee", 10_000L, LocalDate.of(2026, 11, 19))
        assertEquals("Barista Coffee", extractEditableNote(merchantTx, "Food & Dining"))

        val noteTx = ExpenseTransaction("3", "dining", "Dinner", "Ministry of Crab", 10_000L, LocalDate.of(2026, 11, 19), note = "Birthday")
        assertEquals("Birthday", extractEditableNote(noteTx, "Food & Dining"))
    }

    @Test
    fun repository_editRestoreBudgetAndCategoryLifecycle_behaveConsistently() {
        val repo = SampleBudgetRepository()
        val initialNov = repo.snapshots.value[2]
        val diningTx = initialNov.categories.first { it.id == "dining" }.transactions.first()

        // Edit transaction to move it to groceries with a higher amount
        val updated = repo.updateExpense(
            monthIndex = 2,
            originalCategoryId = "dining",
            transactionId = diningTx.id,
            newCategoryId = "groceries",
            newAmountCents = diningTx.amountCents + 100_000L,
            newDate = LocalDate.of(2026, 11, 19),
            newTitle = "Groceries",
            newMerchant = "Updated Shop"
        )
        assertNotNull(updated)
        val afterEdit = repo.snapshots.value[2]
        assertEquals(initialNov.totalSpentCents + 100_000L, afterEdit.totalSpentCents)
        assertFalse(afterEdit.categories.first { it.id == "dining" }.transactions.any { it.id == diningTx.id })
        assertTrue(afterEdit.categories.first { it.id == "groceries" }.transactions.any { it.id == diningTx.id })

        // Delete and restore via Undo
        val deletedRecord = repo.removeExpense(2, "groceries", diningTx.id)
        assertNotNull(deletedRecord)
        assertEquals(afterEdit.totalSpentCents - (diningTx.amountCents + 100_000L), repo.snapshots.value[2].totalSpentCents)

        repo.restoreExpense(deletedRecord!!)
        assertEquals(afterEdit.totalSpentCents, repo.snapshots.value[2].totalSpentCents)

        // Update monthly budget
        repo.updateMonthlyBudget(2, 20_000_000L)
        assertEquals(20_000_000L, repo.snapshots.value[2].totalBudgetCents)

        // Add, update, and delete category
        val createdCat = repo.addCategory(
            monthIndex = 2,
            name = "Wellness",
            limitCents = 1_200_000L,
            iconKey = CategoryIconKey.HEALTH,
            polygonKind = FolioPolygonKind.SUNNY,
            accentIndex = 5
        )
        assertNotNull(createdCat)
        assertEquals(6, repo.snapshots.value[2].categories.size)

        repo.updateCategory(
            monthIndex = 2,
            categoryId = createdCat!!.id,
            name = "Fitness",
            limitCents = 1_800_000L,
            iconKey = CategoryIconKey.HEALTH,
            polygonKind = FolioPolygonKind.FLOWER,
            accentIndex = 1
        )
        val updatedCat = repo.snapshots.value[2].categories.first { it.id == createdCat.id }
        assertEquals("Fitness", updatedCat.name)
        assertEquals(1_800_000L, updatedCat.limitCents)

        assertTrue(repo.deleteCategory(2, createdCat.id))
        assertEquals(5, repo.snapshots.value[2].categories.size)

        // Start next month
        val newIdx = repo.createNextMonthSnapshot()
        assertEquals(3, newIdx)
        val dec = repo.snapshots.value[newIdx]
        assertEquals(YearMonth.of(2026, 12), dec.yearMonth)
        assertEquals(0L, dec.totalSpentCents)
        assertEquals(20_000_000L, dec.totalBudgetCents)
        assertEquals(5, dec.categories.size)
    }

    @Test
    fun isValidTransferAccounts_guardsSelfTransfersAndMissingWallets() {
        assertTrue(isValidTransferAccounts("acc_cash", "acc_bank", 2))
        assertFalse(isValidTransferAccounts("acc_cash", "acc_cash", 2))
        assertFalse(isValidTransferAccounts("acc_cash", "acc_bank", 1))
        assertFalse(isValidTransferAccounts(null, "acc_bank", 2))
        assertFalse(isValidTransferAccounts("acc_cash", null, 2))
        assertFalse(isValidTransferAccounts("", "acc_bank", 2))
    }

    @Test
    fun computeBudgetSharePercent_returnsHonestRoundedShare() {
        assertEquals(0, computeBudgetSharePercent(0L, 100_000L))
        assertEquals(0, computeBudgetSharePercent(10_000L, 0L))
        assertEquals(1, computeBudgetSharePercent(50L, 100_000L))
        assertEquals(8, computeBudgetSharePercent(120_000L, 1_500_000L))
        assertEquals(100, computeBudgetSharePercent(1_500_000L, 1_500_000L))
        assertEquals(125, computeBudgetSharePercent(1_875_000L, 1_500_000L))
    }

    @Test
    fun recentNotesForCategory_deduplicatesSkipsDefaultsAndRespectsMaxCount() {
        val category = BudgetCategory(
            id = "dining",
            name = "Food & Dining",
            limitCents = 1_500_000L,
            iconKey = CategoryIconKey.DINING,
            polygonKind = FolioPolygonKind.COOKIE_6,
            accentIndex = 0,
            transactions = listOf(
                ExpenseTransaction("1", "dining", "Logged expense", "Food & Dining", 10_000L, LocalDate.of(2026, 11, 20)),
                ExpenseTransaction("2", "dining", "Food & Dining expense", "Food & Dining expense", 10_000L, LocalDate.of(2026, 11, 19)),
                ExpenseTransaction("3", "dining", "Food & Dining", "Cafe Central", 12_000L, LocalDate.of(2026, 11, 18)),
                ExpenseTransaction("4", "dining", "Lunch", "Corner Bakery", 8_000L, LocalDate.of(2026, 11, 17), note = "Corner Bakery"),
                ExpenseTransaction("5", "dining", "Coffee", "cafe central", 5_000L, LocalDate.of(2026, 11, 16), note = "cafe central"),
                ExpenseTransaction("6", "dining", "Dinner", "Market Grill", 20_000L, LocalDate.of(2026, 11, 15)),
                ExpenseTransaction("7", "dining", "Snacks", "Fresh Mart", 6_000L, LocalDate.of(2026, 11, 14))
            )
        )

        assertEquals(
            listOf("Cafe Central", "Corner Bakery", "Market Grill"),
            recentNotesForCategory(category, maxCount = 3)
        )
        assertEquals(emptyList<String>(), recentNotesForCategory(null))
        assertEquals(emptyList<String>(), recentNotesForCategory(category, maxCount = 0))
    }
}
