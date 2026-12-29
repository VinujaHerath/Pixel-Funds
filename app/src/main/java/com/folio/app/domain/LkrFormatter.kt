package com.folio.app.domain

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

/**
 * Formats integer currency cents (100L == 1.00 unit) with crisp ASCII comma grouping
 * and optional compact notation for chart axes / micro pills, reactive to [activeCurrency].
 */
object LkrFormatter {

    var activeCurrency: FolioCurrency by mutableStateOf(FolioCurrency.LKR)

    private val integerFormatter: DecimalFormat
        get() = DecimalFormat("#,##0", DecimalFormatSymbols(Locale.US))

    fun format(
        cents: Long,
        includePrefix: Boolean = true,
        currency: FolioCurrency = activeCurrency
    ): String {
        val isNegative = cents < 0L
        val digits = formatDigitsOnly(cents)
        val sign = if (isNegative) "-" else ""
        return if (includePrefix) "${sign}${currency.prefixString()}$digits" else "$sign$digits"
    }

    fun formatDigitsOnly(cents: Long): String {
        val safeAbs = if (cents == Long.MIN_VALUE) Long.MAX_VALUE else abs(cents)
        val wholeUnits = safeAbs / 100L
        val remainderCents = safeAbs % 100L
        val wholeText = integerFormatter.format(wholeUnits)
        return if (remainderCents == 0L) {
            wholeText
        } else {
            "$wholeText.${remainderCents.toString().padStart(2, '0')}"
        }
    }

    fun formatCompact(
        cents: Long,
        currency: FolioCurrency = activeCurrency
    ): String {
        val isNegative = cents < 0L
        val safeAbs = if (cents == Long.MIN_VALUE) Long.MAX_VALUE else abs(cents)
        val units = safeAbs / 100.0
        val sign = if (isNegative) "-" else ""
        val prefix = currency.prefixString()
        return when {
            units >= 1_000_000.0 -> {
                val scaled = ((units / 100_000.0).roundToLong()) / 10.0
                val text = if (scaled % 1.0 == 0.0) scaled.toLong().toString() else scaled.toString()
                "${sign}${prefix}${text}M"
            }
            units >= 1_000.0 -> {
                val scaled = ((units / 100.0).roundToLong()) / 10.0
                val text = if (scaled % 1.0 == 0.0) scaled.toLong().toString() else scaled.toString()
                "${sign}${prefix}${text}k"
            }
            else -> "${sign}${prefix}${integerFormatter.format(units.roundToLong())}"
        }
    }

    fun formatSignedDelta(
        cents: Long,
        currency: FolioCurrency = activeCurrency
    ): String = when {
        cents > 0L -> "+${format(cents, currency = currency)}"
        cents < 0L -> format(cents, currency = currency)
        else -> "${currency.prefixString()}0"
    }
}

fun pluralizeCount(
    count: Int,
    singular: String,
    plural: String = "${singular}s"
): String = if (count == 1) "1 $singular" else "$count $plural"
