package com.folio.app.domain

import androidx.compose.runtime.Immutable
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

@Immutable
data class ExpenseAmountInput(
    val rawInput: String = ""
) {
    val cents: Long
        get() {
            if (rawInput.isEmpty()) return 0L
            val dotIndex = rawInput.indexOf('.')
            val wholePart = if (dotIndex >= 0) rawInput.substring(0, dotIndex) else rawInput
            val fracPart = if (dotIndex >= 0) rawInput.substring(dotIndex + 1) else ""
            val wholeRupees = wholePart.toLongOrNull() ?: 0L
            val paddedFrac = fracPart.padEnd(MAX_DECIMAL_DIGITS, '0').take(MAX_DECIMAL_DIGITS)
            val fracCents = paddedFrac.toLongOrNull() ?: 0L
            return wholeRupees * 100L + fracCents
        }

    val isEmpty: Boolean
        get() = rawInput.isEmpty()

    val isValidPositive: Boolean
        get() = cents > 0L

    val formattedDigits: String
        get() {
            if (rawInput.isEmpty()) return "0"
            val dotIndex = rawInput.indexOf('.')
            val wholePart = if (dotIndex >= 0) rawInput.substring(0, dotIndex) else rawInput
            val wholeValue = wholePart.toLongOrNull() ?: 0L
            val formattedWhole = DecimalFormat("#,##0", DecimalFormatSymbols(Locale.US)).format(wholeValue)
            return if (dotIndex >= 0) {
                val fracPart = rawInput.substring(dotIndex + 1)
                "$formattedWhole.$fracPart"
            } else {
                formattedWhole
            }
        }

    fun appendDigit(digit: Char): ExpenseAmountInput {
        if (!digit.isDigit()) return this
        val dotIndex = rawInput.indexOf('.')
        return if (dotIndex >= 0) {
            val fracLength = rawInput.length - dotIndex - 1
            if (fracLength >= MAX_DECIMAL_DIGITS) this
            else copy(rawInput = rawInput + digit)
        } else {
            when {
                rawInput == "0" && digit == '0' -> this
                rawInput == "0" -> copy(rawInput = digit.toString())
                rawInput.length >= MAX_WHOLE_DIGITS -> this
                else -> copy(rawInput = rawInput + digit)
            }
        }
    }

    fun appendDecimal(): ExpenseAmountInput {
        if (rawInput.contains('.')) return this
        val next = if (rawInput.isEmpty()) "0." else "$rawInput."
        return copy(rawInput = next)
    }

    fun backspace(): ExpenseAmountInput {
        if (rawInput.isEmpty()) return this
        return copy(rawInput = rawInput.dropLast(1))
    }

    fun clear(): ExpenseAmountInput = ExpenseAmountInput("")

    companion object {
        const val MAX_WHOLE_DIGITS = 8
        const val MAX_DECIMAL_DIGITS = 2

        fun fromCents(cents: Long): ExpenseAmountInput {
            if (cents <= 0L) return ExpenseAmountInput("")
            val whole = cents / 100L
            val frac = cents % 100L
            val raw = if (frac == 0L) {
                whole.toString()
            } else {
                "$whole.${frac.toString().padStart(2, '0')}"
            }
            return ExpenseAmountInput(raw)
        }
    }
}

private val SameYearDateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMM d", Locale.US)

private val CrossYearDateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US)

fun LocalDate.toUtcMidnightMillis(): Long =
    atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

fun utcMillisToLocalDate(millis: Long): LocalDate =
    Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()

fun formatExpenseDateChip(
    date: LocalDate,
    referenceToday: LocalDate
): String = when (date) {
    referenceToday -> "Today"
    referenceToday.minusDays(1) -> "Yesterday"
    else -> if (date.year == referenceToday.year) {
        date.format(SameYearDateFormatter)
    } else {
        date.format(CrossYearDateFormatter)
    }
}

fun buildExpenseTitleAndMerchant(
    categoryName: String,
    rawNote: String?
): Pair<String, String> {
    val trimmed = rawNote?.trim().orEmpty()
    return if (trimmed.isEmpty()) {
        "Logged expense" to categoryName
    } else {
        categoryName to trimmed
    }
}

fun extractEditableNote(
    tx: ExpenseTransaction,
    categoryName: String
): String {
    if (!tx.note.isNullOrBlank()) return tx.note.trim()
    if (tx.merchant.isNotBlank() && !tx.merchant.equals(categoryName, ignoreCase = true)) {
        return tx.merchant
    }
    return ""
}

fun isValidTransferAccounts(
    fromAccountId: String?,
    toAccountId: String?,
    activeAccountCount: Int
): Boolean =
    activeAccountCount >= 2 &&
        !fromAccountId.isNullOrBlank() &&
        !toAccountId.isNullOrBlank() &&
        fromAccountId != toAccountId

fun computeBudgetSharePercent(
    amountCents: Long,
    limitCents: Long
): Int {
    if (amountCents <= 0L || limitCents <= 0L) return 0
    return ((amountCents * 100.0) / limitCents).roundToInt().coerceAtLeast(1)
}

fun recentNotesForCategory(
    category: BudgetCategory?,
    maxCount: Int = 3
): List<String> {
    if (category == null || maxCount <= 0) return emptyList()
    val seen = LinkedHashSet<String>()
    val genericExpenseLabel = "${category.name} expense"
    category.transactions
        .sortedByDescending { it.date }
        .forEach { tx ->
            val candidate = extractEditableNote(tx, category.name).trim()
            if (candidate.isNotEmpty() &&
                !candidate.equals(category.name, ignoreCase = true) &&
                !candidate.equals(genericExpenseLabel, ignoreCase = true) &&
                !candidate.equals("Logged expense", ignoreCase = true)
            ) {
                val key = candidate.lowercase(Locale.ROOT)
                if (seen.none { it.lowercase(Locale.ROOT) == key }) {
                    seen.add(candidate)
                    if (seen.size >= maxCount) return seen.toList()
                }
            }
        }
    return seen.toList()
}
