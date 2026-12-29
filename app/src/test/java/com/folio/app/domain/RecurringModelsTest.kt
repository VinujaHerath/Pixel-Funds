package com.folio.app.domain

import com.folio.app.data.SampleBudgetRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class RecurringModelsTest {

    @Test
    fun billingCycle_computesMonthlyAndYearlyEquivalents() {
        assertEquals(100_000L, BillingCycle.MONTHLY.monthlyEquivalentCents(100_000L))
        assertEquals(1_200_000L, BillingCycle.MONTHLY.yearlyEquivalentCents(100_000L))

        assertEquals(100_000L, BillingCycle.YEARLY.monthlyEquivalentCents(1_200_000L))
        assertEquals(1_200_000L, BillingCycle.YEARLY.yearlyEquivalentCents(1_200_000L))

        assertEquals(100_000L, BillingCycle.QUARTERLY.monthlyEquivalentCents(300_000L))
        assertEquals(1_200_000L, BillingCycle.QUARTERLY.yearlyEquivalentCents(300_000L))

        assertEquals(520_000L, BillingCycle.WEEKLY.yearlyEquivalentCents(10_000L))
        assertEquals(43_333L, BillingCycle.WEEKLY.monthlyEquivalentCents(10_000L))
    }

    @Test
    fun dueDateIn_clamps31stSafelyForShorterAndLeapMonths() {
        val item = RecurringExpense(
            id = "r1",
            name = "Rent",
            amountCents = 5_000_000L,
            categoryId = "utilities",
            billingDayOfMonth = 31
        )
        assertEquals(LocalDate.of(2026, 2, 28), item.dueDateIn(YearMonth.of(2026, 2)))
        assertEquals(LocalDate.of(2024, 2, 29), item.dueDateIn(YearMonth.of(2024, 2)))
        assertEquals(LocalDate.of(2026, 4, 30), item.dueDateIn(YearMonth.of(2026, 4)))
        assertEquals(LocalDate.of(2026, 10, 31), item.dueDateIn(YearMonth.of(2026, 10)))
    }

    @Test
    fun computeRecurringSummary_excludesPausedAndTracksUpcomingAndPaid() {
        val repo = SampleBudgetRepository()
        val novSnap = repo.snapshots.value.last() // Nov 2026, dayOfMonth = 19, budget = 18_500_000L
        val items = listOf(
            RecurringExpense(
                id = "a",
                name = "Paid Fibre",
                amountCents = 500_000L,
                categoryId = "utilities",
                kind = RecurringKind.BILL,
                billingCycle = BillingCycle.MONTHLY,
                billingDayOfMonth = 5,
                isActive = true,
                paidMonths = setOf("2026-11")
            ),
            RecurringExpense(
                id = "b",
                name = "Spotify",
                amountCents = 200_000L,
                categoryId = "lifestyle",
                kind = RecurringKind.SUBSCRIPTION,
                billingCycle = BillingCycle.MONTHLY,
                billingDayOfMonth = 22,
                isActive = true
            ),
            RecurringExpense(
                id = "c",
                name = "Cloud Yearly",
                amountCents = 1_200_000L,
                categoryId = "utilities",
                kind = RecurringKind.SUBSCRIPTION,
                billingCycle = BillingCycle.YEARLY,
                billingDayOfMonth = 28,
                isActive = true
            ),
            RecurringExpense(
                id = "d",
                name = "Paused Gym",
                amountCents = 900_000L,
                categoryId = "lifestyle",
                kind = RecurringKind.SUBSCRIPTION,
                billingCycle = BillingCycle.MONTHLY,
                billingDayOfMonth = 20,
                isActive = false
            )
        )

        val summary = computeRecurringSummary(items, novSnap)

        assertEquals(3, summary.activeCount)
        assertEquals(1, summary.pausedCount)
        assertEquals(2, summary.subscriptionCount)
        assertEquals(1, summary.billCount)
        assertEquals(1, summary.paidThisMonthCount)
        // Monthly eq: 500k + 200k + (1.2M / 12 = 100k) = 800k
        assertEquals(800_000L, summary.monthlyTotalCents)
        assertEquals(500_000L, summary.paidThisMonthCents)
        assertEquals(1_400_000L, summary.remainingDueThisMonthCents)
        assertNotNull(summary.nextUpcoming)
        assertEquals("Spotify", summary.nextUpcoming!!.item.name)
        assertEquals(3, summary.nextUpcoming!!.daysDelta)
    }

    @Test
    fun formatDueRelativeLabel_handlesTodayTomorrowFutureAndPastDue() {
        val date = LocalDate.of(2026, 11, 22)
        assertEquals("Due today · Nov 22", formatDueRelativeLabel(0, date))
        assertEquals("Due tomorrow · Nov 22", formatDueRelativeLabel(1, date))
        assertEquals("Due in 4 days · Nov 22", formatDueRelativeLabel(4, date))
        assertEquals("Due Nov 22", formatDueRelativeLabel(10, date))
        assertEquals("1 day past due · Nov 22", formatDueRelativeLabel(-1, date))
        assertEquals("3 days past due · Nov 22", formatDueRelativeLabel(-3, date))
    }

    @Test
    fun repository_logAndUndoRecurringCharge_updatesSnapshotAndPaidState() {
        val repo = SampleBudgetRepository()
        val initialMonthIdx = 2
        val initialTxCount = repo.snapshots.value[initialMonthIdx].totalTransactionCount
        val target = repo.recurringItems.value.first { !it.isPaidFor(YearMonth.of(2026, 11)) && it.isActive }

        val logged = repo.logRecurringChargeToMonth(initialMonthIdx, target.id)
        assertNotNull(logged)
        assertEquals(initialTxCount + 1, repo.snapshots.value[initialMonthIdx].totalTransactionCount)
        assertTrue(
            repo.recurringItems.value.first { it.id == target.id }.isPaidFor(YearMonth.of(2026, 11))
        )

        repo.undoLoggedRecurringCharge(logged!!)
        assertEquals(initialTxCount, repo.snapshots.value[initialMonthIdx].totalTransactionCount)
        assertFalse(
            repo.recurringItems.value.first { it.id == target.id }.isPaidFor(YearMonth.of(2026, 11))
        )
    }
}
