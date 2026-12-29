package com.folio.app.domain

import com.folio.app.data.SampleBudgetRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InsightsCalculatorTest {

    @Test
    fun filterAndGroupTransactions_filtersByQueryAndCategoryAndSortsDescending() {
        val nov = SampleBudgetRepository().snapshots.value.last()

        val allGrouped = filterAndGroupTransactions(nov, query = "", categoryId = null)
        assertTrue(allGrouped.isNotEmpty())
        val dates = allGrouped.map { it.date }
        assertEquals(dates.sortedDescending(), dates)
        assertEquals(nov.totalTransactionCount, allGrouped.sumOf { it.items.size })
        assertEquals(nov.totalSpentCents, allGrouped.sumOf { it.totalCents })

        val coffeeMatches = filterAndGroupTransactions(nov, query = "coffee", categoryId = null)
        assertEquals(2, coffeeMatches.sumOf { it.items.size })

        val scopedDining = filterAndGroupTransactions(nov, query = "Ministry", categoryId = "dining")
        assertEquals(1, scopedDining.sumOf { it.items.size })
        assertEquals(1_190_000L, scopedDining.first().totalCents)

        val mismatchedCategory = filterAndGroupTransactions(nov, query = "Ministry", categoryId = "groceries")
        assertTrue(mismatchedCategory.isEmpty())
    }

    @Test
    fun computeDailySpendSeries_coversElapsedMonthDaysAndSumsTransactions() {
        val nov = SampleBudgetRepository().snapshots.value.last()
        val series = computeDailySpendSeries(nov)

        assertEquals(nov.dayOfMonth, series.size)
        assertEquals(1, series.first().dayOfMonth)
        assertEquals(nov.dayOfMonth, series.last().dayOfMonth)
        assertEquals(nov.totalSpentCents, series.sumOf { it.totalCents })
        assertEquals(nov.totalTransactionCount, series.sumOf { it.transactionCount })
    }

    @Test
    fun computeCategoryShares_ordersDescendingAndSumsToTotalSpent() {
        val nov = SampleBudgetRepository().snapshots.value.last()
        val shares = computeCategoryShares(nov)

        assertEquals(nov.categories.size, shares.size)
        assertEquals(nov.totalSpentCents, shares.sumOf { it.spentCents })
        assertTrue(shares[0].spentCents >= shares[1].spentCents)
        assertEquals("groceries", shares.first().category.id)
    }

    @Test
    fun momDeltaProjectedAndLargestTransaction_computeAccurately() {
        val snapshots = SampleBudgetRepository().snapshots.value
        val oct = snapshots[1]
        val nov = snapshots[2]

        val delta = computeMonthOverMonthDeltaPercent(nov.totalSpentCents, oct.totalSpentCents)
        assertNotNull(delta)
        assertNull(computeMonthOverMonthDeltaPercent(nov.totalSpentCents, null))
        assertNull(computeMonthOverMonthDeltaPercent(nov.totalSpentCents, 0L))

        val projected = computeProjectedMonthEndCents(nov)
        assertEquals(nov.averageDailySpendCents * nov.daysInMonth, projected)

        val largest = findLargestTransaction(nov)
        assertNotNull(largest)
        assertEquals("Keells Super", largest!!.transaction.merchant)
        assertEquals(1_245_000L, largest.transaction.amountCents)
    }
}
