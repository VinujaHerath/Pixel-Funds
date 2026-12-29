package com.folio.app.domain

import com.folio.app.data.SampleBudgetRepository
import com.folio.app.ui.theme.FolioPolygonKind
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class BudgetPaceCalculatorTest {

    @Test
    fun budgetHealth_thresholdBoundaries_classifyAccurately() {
        assertEquals(BudgetHealth.UNDER_BUDGET, BudgetHealth.fromRatio(0.0f))
        assertEquals(BudgetHealth.UNDER_BUDGET, BudgetHealth.fromRatio(0.749f))
        assertEquals(BudgetHealth.APPROACHING_LIMIT, BudgetHealth.fromRatio(0.75f))
        assertEquals(BudgetHealth.APPROACHING_LIMIT, BudgetHealth.fromRatio(0.999f))
        assertEquals(BudgetHealth.EXCEEDED, BudgetHealth.fromRatio(1.0f))
        assertEquals(BudgetHealth.EXCEEDED, BudgetHealth.fromRatio(1.15f))
    }

    @Test
    fun spendPaceStatus_comparesSpendRatioAgainstElapsedMonth() {
        assertEquals(
            SpendPaceStatus.AHEAD_OF_PLAN,
            SpendPaceStatus.fromRatios(spendRatio = 0.45f, elapsedRatio = 0.60f)
        )
        assertEquals(
            SpendPaceStatus.ON_TRACK,
            SpendPaceStatus.fromRatios(spendRatio = 0.59f, elapsedRatio = 0.63f)
        )
        assertEquals(
            SpendPaceStatus.BURNING_FAST,
            SpendPaceStatus.fromRatios(spendRatio = 0.80f, elapsedRatio = 0.60f)
        )
    }

    @Test
    fun monthlySnapshot_day1AndEndOfMonth_handleDivisionSafely() {
        val ym = YearMonth.of(2026, 11)
        val cat = BudgetCategory(
            id = "test",
            name = "Test",
            iconKey = CategoryIconKey.DINING,
            polygonKind = FolioPolygonKind.CIRCLE,
            accentIndex = 0,
            limitCents = 10_000_000L,
            transactions = listOf(
                ExpenseTransaction("1", "test", "Item", "Shop", 3_000_000L, LocalDate.of(2026, 11, 1))
            )
        )

        val day1 = MonthlyBudgetSnapshot(
            yearMonth = ym,
            monthDisplay = "November 2026",
            shortMonthDisplay = "Nov 2026",
            totalBudgetCents = 10_000_000L,
            dayOfMonth = 1,
            daysInMonth = 30,
            dailySpendTotalsCents = listOf(3_000_000L),
            categories = listOf(cat)
        )
        assertEquals(29, day1.daysRemaining)
        assertEquals(3_000_000L, day1.averageDailySpendCents)

        val endOfMonth = day1.copy(dayOfMonth = 30)
        assertEquals(1, endOfMonth.daysRemaining)
        assertEquals(7_000_000L, endOfMonth.safeDailySpendCents)
    }

    @Test
    fun sampleRepository_novemberTotals_matchFlagshipDemoState() {
        val repo = SampleBudgetRepository()
        val nov = repo.snapshots.value.last()

        assertEquals(18_500_000L, nov.totalBudgetCents)
        assertEquals(10_845_000L, nov.totalSpentCents)
        assertEquals(7_655_000L, nov.remainingCents)
        assertEquals(18, nov.totalTransactionCount)
        assertEquals(BudgetHealth.UNDER_BUDGET, nov.overallHealth)
        assertEquals(SpendPaceStatus.ON_TRACK, nov.paceStatus)
        assertEquals(695_900L, nov.safeDailySpendCents)
        assertEquals(570_800L, nov.averageDailySpendCents)
    }
}
