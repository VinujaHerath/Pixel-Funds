package com.folio.app.domain

import com.folio.app.data.SampleBudgetRepository
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.YearMonth

class FolioCurrencyTest {

    @After
    fun resetStatics() {
        LkrFormatter.activeCurrency = FolioCurrency.LKR
        BudgetHealth.approachingThreshold = 0.75f
    }

    @Test
    fun currencyCatalog_containsComprehensiveUniqueWorldCurrenciesAndSearchMatches() {
        assertTrue(FolioCurrency.entries.size >= 140)
        val uniqueCodes = FolioCurrency.entries.map { it.code }.toSet()
        assertEquals(FolioCurrency.entries.size, uniqueCodes.size)

        assertTrue(FolioCurrency.search("rupee").any { it.code == "LKR" })
        assertTrue(FolioCurrency.search("USD").any { it.code == "USD" })
        assertTrue(FolioCurrency.search("japan").any { it.code == "JPY" })
        assertTrue(FolioCurrency.search("€").any { it.code == "EUR" })
        assertTrue(FolioCurrency.search("brazil").any { it.code == "BRL" })
    }

    @Test
    fun format_multipleCurrencies_usesCorrectPrefixAndSpacing() {
        assertEquals("Rs 1,450", LkrFormatter.format(145_000L, currency = FolioCurrency.LKR))
        assertEquals("$1,450", LkrFormatter.format(145_000L, currency = FolioCurrency.USD))
        assertEquals("-$42.50", LkrFormatter.format(-4_250L, currency = FolioCurrency.USD))
        assertEquals("€1.2k", LkrFormatter.formatCompact(120_000L, currency = FolioCurrency.EUR))
        assertEquals("£850", LkrFormatter.format(85_000L, currency = FolioCurrency.GBP))
        assertEquals("₹76,550", LkrFormatter.format(7_655_000L, currency = FolioCurrency.INR))
        assertEquals("¥25,000", LkrFormatter.format(2_500_000L, currency = FolioCurrency.JPY))
        assertEquals("AED 0", LkrFormatter.formatSignedDelta(0L, currency = FolioCurrency.AED))
    }

    @Test
    fun sampleDataLifecycle_loadRemoveAndFreshLedger_workAcrossCurrencies() {
        val repo = SampleBudgetRepository()

        repo.loadSampleData(FolioCurrency.USD)
        val usdSnap = repo.snapshots.value.last()
        assertEquals(3, repo.snapshots.value.size)
        assertTrue(usdSnap.totalBudgetCents in 100_000L..300_000L)
        assertTrue(usdSnap.totalTransactionCount > 0)

        // Add one user-entered transaction and verify removeSampleData preserves it
        repo.addExpense(
            monthIndex = 2,
            categoryId = "dining",
            title = "Food & Dining",
            merchant = "User Cafe",
            amountCents = 1_250L
        )
        repo.removeSampleData(FolioCurrency.USD)
        assertEquals(1, repo.snapshots.value.size)
        assertEquals(1_250L, repo.snapshots.value.first().totalSpentCents)

        // Removing when only sample data exists yields clean fresh ledger with 0 entries
        repo.loadSampleData(FolioCurrency.EUR)
        repo.removeSampleData(FolioCurrency.EUR)
        assertEquals(1, repo.snapshots.value.size)
        assertEquals(0L, repo.snapshots.value.first().totalSpentCents)
        assertEquals(0, repo.snapshots.value.first().totalTransactionCount)
    }

    @Test
    fun ensureMonthSnapshot_insertsPastAndFutureMonthsChronologicallyWithoutDuplicates() {
        val repo = SampleBudgetRepository()
        val pastIdx = repo.ensureMonthSnapshot(YearMonth.of(2025, 3))
        assertEquals(0, pastIdx)
        assertEquals(4, repo.snapshots.value.size)

        val futureIdx = repo.ensureMonthSnapshot(YearMonth.of(2027, 2))
        assertEquals(4, futureIdx)
        assertEquals(5, repo.snapshots.value.size)

        // Calling again for existing month returns same index without duplicating
        val existingOctIdx = repo.ensureMonthSnapshot(YearMonth.of(2026, 10))
        assertEquals(2, existingOctIdx)
        assertEquals(5, repo.snapshots.value.size)

        val orderedMonths = repo.snapshots.value.map { it.yearMonth }
        assertEquals(orderedMonths.sorted(), orderedMonths)
    }

    @Test
    fun budgetHealth_customThreshold_shiftsBoundaryAccurately() {
        assertEquals(BudgetHealth.UNDER_BUDGET, BudgetHealth.fromRatio(0.78f, threshold = 0.80f))
        assertEquals(BudgetHealth.APPROACHING_LIMIT, BudgetHealth.fromRatio(0.80f, threshold = 0.80f))
        assertEquals(BudgetHealth.EXCEEDED, BudgetHealth.fromRatio(1.0f, threshold = 0.80f))
    }
}
