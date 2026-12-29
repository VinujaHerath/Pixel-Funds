package com.folio.app.domain

import androidx.compose.runtime.Immutable
import java.time.LocalDate
import kotlin.math.roundToInt

@Immutable
data class TransactionWithCategory(
    val transaction: ExpenseTransaction,
    val category: BudgetCategory
)

@Immutable
data class DailyTransactionGroup(
    val date: LocalDate,
    val items: List<TransactionWithCategory>,
    val totalCents: Long
)

@Immutable
data class DailySpendPoint(
    val dayOfMonth: Int,
    val date: LocalDate,
    val totalCents: Long,
    val transactionCount: Int
)

@Immutable
data class CategoryShareSlice(
    val category: BudgetCategory,
    val spentCents: Long,
    val shareFraction: Float,
    val sharePercent: Int
)

@Immutable
data class MonthComparisonBar(
    val monthIndex: Int,
    val shortLabel: String,
    val spentCents: Long,
    val budgetCents: Long
)

fun filterAndGroupTransactions(
    snapshot: MonthlyBudgetSnapshot,
    query: String,
    categoryId: String?,
    typeFilter: TransactionType? = null
): List<DailyTransactionGroup> {
    val trimmed = query.trim()
    val filtered = snapshot.categories
        .asSequence()
        .filter { categoryId == null || it.id == categoryId }
        .flatMap { category ->
            category.transactions.asSequence().map { tx ->
                TransactionWithCategory(transaction = tx, category = category)
            }
        }
        .filter { (tx, _) -> typeFilter == null || tx.type == typeFilter }
        .filter { (tx, category) ->
            trimmed.isEmpty() ||
                tx.merchant.contains(trimmed, ignoreCase = true) ||
                tx.title.contains(trimmed, ignoreCase = true) ||
                (tx.note?.contains(trimmed, ignoreCase = true) == true) ||
                category.name.contains(trimmed, ignoreCase = true)
        }
        .toList()

    if (filtered.isEmpty()) return emptyList()

    return filtered
        .groupBy { it.transaction.date }
        .entries
        .sortedByDescending { it.key }
        .map { (date, items) ->
            DailyTransactionGroup(
                date = date,
                items = items,
                totalCents = items
                    .filter { it.transaction.type == TransactionType.EXPENSE }
                    .sumOf { it.transaction.amountCents }
            )
        }
}

fun computeDailySpendSeries(
    snapshot: MonthlyBudgetSnapshot
): List<DailySpendPoint> {
    val maxDay = snapshot.dayOfMonth.coerceIn(1, snapshot.daysInMonth.coerceAtLeast(1))
    val totalsByDate = mutableMapOf<LocalDate, Pair<Long, Int>>()
    for (category in snapshot.categories) {
        for (tx in category.transactions) {
            if (tx.type != TransactionType.EXPENSE) continue
            val prev = totalsByDate[tx.date]
            val newTotal = (prev?.first ?: 0L) + tx.amountCents
            val newCount = (prev?.second ?: 0) + 1
            totalsByDate[tx.date] = newTotal to newCount
        }
    }

    return (1..maxDay).map { day ->
        val date = snapshot.yearMonth.atDay(day)
        val entry = totalsByDate[date]
        DailySpendPoint(
            dayOfMonth = day,
            date = date,
            totalCents = entry?.first ?: 0L,
            transactionCount = entry?.second ?: 0
        )
    }
}

fun computeCategoryShares(
    snapshot: MonthlyBudgetSnapshot
): List<CategoryShareSlice> {
    val active = snapshot.categories
        .filter { it.spentCents > 0L }
        .sortedByDescending { it.spentCents }
    val total = active.sumOf { it.spentCents }
    if (total <= 0L) return emptyList()

    return active.map { category ->
        val fraction = category.spentCents.toFloat() / total.toFloat()
        CategoryShareSlice(
            category = category,
            spentCents = category.spentCents,
            shareFraction = fraction,
            sharePercent = (fraction * 100f).roundToInt()
        )
    }
}

fun computeMonthOverMonthDeltaPercent(
    currentSpentCents: Long,
    previousSpentCents: Long?
): Int? {
    if (previousSpentCents == null || previousSpentCents <= 0L) return null
    val ratio = (currentSpentCents - previousSpentCents).toDouble() / previousSpentCents.toDouble()
    return (ratio * 100.0).roundToInt()
}

fun computeProjectedMonthEndCents(
    snapshot: MonthlyBudgetSnapshot
): Long = snapshot.averageDailySpendCents * snapshot.daysInMonth.coerceAtLeast(1)

fun findLargestTransaction(
    snapshot: MonthlyBudgetSnapshot
): TransactionWithCategory? = snapshot.categories
    .asSequence()
    .flatMap { category ->
        category.transactions.asSequence().map { tx ->
            TransactionWithCategory(transaction = tx, category = category)
        }
    }
    .maxByOrNull { it.transaction.amountCents }
