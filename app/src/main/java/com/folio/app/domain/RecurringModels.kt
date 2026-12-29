package com.folio.app.domain

import androidx.compose.runtime.Immutable
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.roundToLong

enum class RecurringKind(val label: String, val pluralLabel: String) {
    SUBSCRIPTION("Subscription", "Subscriptions"),
    BILL("Recurring bill", "Bills")
}

enum class BillingCycle(val label: String, val shortSuffix: String) {
    WEEKLY("Weekly", "/wk"),
    MONTHLY("Monthly", "/mo"),
    QUARTERLY("Quarterly", "/qtr"),
    YEARLY("Yearly", "/yr");

    fun monthlyEquivalentCents(amountCents: Long): Long {
        if (amountCents <= 0L) return 0L
        return when (this) {
            WEEKLY -> ((amountCents * 52.0) / 12.0).roundToLong()
            MONTHLY -> amountCents
            QUARTERLY -> (amountCents / 3.0).roundToLong()
            YEARLY -> (amountCents / 12.0).roundToLong()
        }
    }

    fun yearlyEquivalentCents(amountCents: Long): Long {
        if (amountCents <= 0L) return 0L
        return when (this) {
            WEEKLY -> amountCents * 52L
            MONTHLY -> amountCents * 12L
            QUARTERLY -> amountCents * 4L
            YEARLY -> amountCents
        }
    }
}

@Immutable
data class RecurringExpense(
    val id: String,
    val name: String,
    val amountCents: Long,
    val categoryId: String,
    val kind: RecurringKind = RecurringKind.SUBSCRIPTION,
    val billingCycle: BillingCycle = BillingCycle.MONTHLY,
    val billingDayOfMonth: Int = 1,
    val isActive: Boolean = true,
    val autoPay: Boolean = true,
    val note: String? = null,
    val paidMonths: Set<String> = emptySet()
) {
    val monthlyEquivalentCents: Long
        get() = billingCycle.monthlyEquivalentCents(amountCents)

    val yearlyEquivalentCents: Long
        get() = billingCycle.yearlyEquivalentCents(amountCents)

    fun isPaidFor(yearMonth: YearMonth): Boolean = yearMonth.toString() in paidMonths

    fun dueDateIn(yearMonth: YearMonth): LocalDate {
        val safeDay = billingDayOfMonth.coerceIn(1, yearMonth.lengthOfMonth())
        return yearMonth.atDay(safeDay)
    }
}

@Immutable
data class UpcomingRecurringInfo(
    val item: RecurringExpense,
    val dueDate: LocalDate,
    val daysDelta: Int
)

@Immutable
data class RecurringSummary(
    val activeCount: Int,
    val pausedCount: Int,
    val subscriptionCount: Int,
    val billCount: Int,
    val paidThisMonthCount: Int,
    val monthlyTotalCents: Long,
    val yearlyTotalCents: Long,
    val paidThisMonthCents: Long,
    val remainingDueThisMonthCents: Long,
    val budgetSharePercent: Int,
    val nextUpcoming: UpcomingRecurringInfo?
) {
    val budgetShareRatio: Float
        get() = (budgetSharePercent / 100f).coerceIn(0f, 1f)
}

private val DueShortDateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMM d", Locale.US)

fun computeRecurringSummary(
    items: List<RecurringExpense>,
    snapshot: MonthlyBudgetSnapshot
): RecurringSummary {
    val active = items.filter { it.isActive }
    val pausedCount = items.size - active.size
    val subscriptionCount = active.count { it.kind == RecurringKind.SUBSCRIPTION }
    val billCount = active.count { it.kind == RecurringKind.BILL }

    val monthlyTotalCents = active.sumOf { it.monthlyEquivalentCents }
    val yearlyTotalCents = active.sumOf { it.yearlyEquivalentCents }

    val paidActive = active.filter { it.isPaidFor(snapshot.yearMonth) }
    val unpaidActive = active.filterNot { it.isPaidFor(snapshot.yearMonth) }

    val paidThisMonthCents = paidActive.sumOf { it.amountCents }
    val remainingDueCents = unpaidActive.sumOf { it.amountCents }

    val budgetSharePercent = if (snapshot.totalBudgetCents > 0L) {
        ((monthlyTotalCents.toDouble() / snapshot.totalBudgetCents.toDouble()) * 100.0)
            .roundToInt()
            .coerceAtLeast(0)
    } else {
        0
    }

    val refDate = snapshot.yearMonth.atDay(snapshot.dayOfMonth.coerceIn(1, snapshot.daysInMonth))
    val upcomingCandidates = unpaidActive.map { item ->
        val dueDate = item.dueDateIn(snapshot.yearMonth)
        val delta = ChronoUnit.DAYS.between(refDate, dueDate).toInt()
        UpcomingRecurringInfo(item = item, dueDate = dueDate, daysDelta = delta)
    }

    // Prefer the soonest upcoming (daysDelta >= 0), otherwise the most urgent overdue bill
    val nextUpcoming = upcomingCandidates
        .filter { it.daysDelta >= 0 }
        .minByOrNull { it.daysDelta }
        ?: upcomingCandidates.minByOrNull { it.daysDelta }

    return RecurringSummary(
        activeCount = active.size,
        pausedCount = pausedCount,
        subscriptionCount = subscriptionCount,
        billCount = billCount,
        paidThisMonthCount = paidActive.size,
        monthlyTotalCents = monthlyTotalCents,
        yearlyTotalCents = yearlyTotalCents,
        paidThisMonthCents = paidThisMonthCents,
        remainingDueThisMonthCents = remainingDueCents,
        budgetSharePercent = budgetSharePercent,
        nextUpcoming = nextUpcoming
    )
}

fun formatDueRelativeLabel(daysDelta: Int, dueDate: LocalDate): String {
    val shortDate = dueDate.format(DueShortDateFormatter)
    return when {
        daysDelta == 0 -> "Due today · $shortDate"
        daysDelta == 1 -> "Due tomorrow · $shortDate"
        daysDelta in 2..7 -> "Due in ${pluralizeCount(daysDelta, "day")} · $shortDate"
        daysDelta > 7 -> "Due $shortDate"
        else -> "${pluralizeCount(-daysDelta, "day")} past due · $shortDate"
    }
}
