package com.folio.app.domain

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import com.folio.app.ui.theme.FolioPolygonKind
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.roundToInt
import kotlin.math.roundToLong

enum class BudgetHealth(val label: String) {
    UNDER_BUDGET("Under budget"),
    APPROACHING_LIMIT("Approaching limit"),
    EXCEEDED("Over budget");

    companion object {
        var approachingThreshold: Float by mutableFloatStateOf(0.75f)

        fun fromRatio(
            ratio: Float,
            threshold: Float = approachingThreshold
        ): BudgetHealth = when {
            ratio >= 1.0f -> EXCEEDED
            ratio >= threshold -> APPROACHING_LIMIT
            else -> UNDER_BUDGET
        }
    }
}

enum class SpendPaceStatus(val badgeLabel: String) {
    AHEAD_OF_PLAN("Ahead of plan"),
    ON_TRACK("On pace"),
    BURNING_FAST("Burning fast");

    companion object {
        fun fromRatios(spendRatio: Float, elapsedRatio: Float): SpendPaceStatus {
            val delta = spendRatio - elapsedRatio
            return when {
                delta <= -0.06f -> AHEAD_OF_PLAN
                delta >= 0.06f -> BURNING_FAST
                else -> ON_TRACK
            }
        }
    }
}

enum class CategoryIconKey {
    DINING,
    GROCERIES,
    TRANSPORT,
    UTILITIES,
    LIFESTYLE,
    OTHER,
    HEALTH,
    ENTERTAINMENT,
    SAVINGS,
    TRAVEL
}

@Immutable
data class ExpenseTransaction(
    val id: String,
    val categoryId: String,
    val title: String,
    val merchant: String,
    val amountCents: Long,
    val date: LocalDate,
    val note: String? = null,
    val type: TransactionType = TransactionType.EXPENSE,
    val accountId: String? = null,
    val transferToAccountId: String? = null
)

@Immutable
data class BudgetCategory(
    val id: String,
    val name: String,
    val iconKey: CategoryIconKey,
    val polygonKind: FolioPolygonKind,
    val accentIndex: Int,
    val limitCents: Long,
    val transactions: List<ExpenseTransaction>,
    val kind: TransactionType = TransactionType.EXPENSE
) {
    val spentCents: Long
        get() = transactions
            .asSequence()
            .filter { it.type == TransactionType.EXPENSE }
            .sumOf { it.amountCents }

    val incomeCents: Long
        get() = transactions
            .asSequence()
            .filter { it.type == TransactionType.INCOME }
            .sumOf { it.amountCents }

    val remainingCents: Long
        get() = limitCents - spentCents

    val progressRatio: Float
        get() = if (limitCents > 0L) spentCents.toFloat() / limitCents.toFloat() else 0f

    val progressPercent: Int
        get() = (progressRatio * 100f).roundToInt()

    val health: BudgetHealth
        get() = BudgetHealth.fromRatio(progressRatio)
}

@Immutable
data class MonthlyBudgetSnapshot(
    val yearMonth: YearMonth,
    val monthDisplay: String,
    val shortMonthDisplay: String,
    val totalBudgetCents: Long,
    val dayOfMonth: Int,
    val daysInMonth: Int,
    val dailySpendTotalsCents: List<Long>,
    val categories: List<BudgetCategory>
) {
    val totalSpentCents: Long
        get() = categories.sumOf { it.spentCents }

    val totalIncomeCents: Long
        get() = categories.sumOf { it.incomeCents }

    val netCashFlowCents: Long
        get() = totalIncomeCents - totalSpentCents

    val expenseCategories: List<BudgetCategory>
        get() = categories.filter { it.kind == TransactionType.EXPENSE }

    val incomeCategories: List<BudgetCategory>
        get() = categories.filter { it.kind == TransactionType.INCOME }

    val remainingCents: Long
        get() = totalBudgetCents - totalSpentCents

    val spendRatio: Float
        get() = if (totalBudgetCents > 0L) {
            totalSpentCents.toFloat() / totalBudgetCents.toFloat()
        } else {
            0f
        }

    val spendPercent: Int
        get() = (spendRatio * 100f).roundToInt()

    val elapsedMonthRatio: Float
        get() = if (daysInMonth > 0) {
            dayOfMonth.coerceIn(1, daysInMonth).toFloat() / daysInMonth.toFloat()
        } else {
            0f
        }

    val paceDeltaPercent: Int
        get() = ((spendRatio - elapsedMonthRatio) * 100f).roundToInt()

    val paceStatus: SpendPaceStatus
        get() = SpendPaceStatus.fromRatios(spendRatio, elapsedMonthRatio)

    val overallHealth: BudgetHealth
        get() = BudgetHealth.fromRatio(spendRatio)

    val daysRemaining: Int
        get() = (daysInMonth - dayOfMonth).coerceAtLeast(1)

    val safeDailySpendCents: Long
        get() {
            if (remainingCents <= 0L) return 0L
            val roundedRupees = ((remainingCents / 100.0) / daysRemaining).roundToLong()
            return roundedRupees * 100L
        }

    val averageDailySpendCents: Long
        get() {
            val elapsedDays = dayOfMonth.coerceAtLeast(1)
            val roundedRupees = ((totalSpentCents / 100.0) / elapsedDays).roundToLong()
            return roundedRupees * 100L
        }

    val totalTransactionCount: Int
        get() = categories.sumOf { it.transactions.size }
}
