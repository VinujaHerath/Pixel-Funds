package com.folio.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class LkrFormatterTest {

    @Test
    fun format_wholeRupees_formatsWithPrefixAndCommas() {
        assertEquals("Rs 0", LkrFormatter.format(0L))
        assertEquals("Rs 850", LkrFormatter.format(85_000L))
        assertEquals("Rs 76,550", LkrFormatter.format(7_655_000L))
        assertEquals("Rs 1,245,000", LkrFormatter.format(124_500_000L))
    }

    @Test
    fun format_fractionalCents_includesTwoDecimals() {
        assertEquals("Rs 1,450.50", LkrFormatter.format(145_050L))
        assertEquals("Rs 99.05", LkrFormatter.format(9_905L))
    }

    @Test
    fun format_negativeAmount_placesSignBeforePrefix() {
        assertEquals("-Rs 1,850", LkrFormatter.format(-185_000L))
        assertEquals("-Rs 42.50", LkrFormatter.format(-4_250L))
    }

    @Test
    fun formatDigitsOnly_stripsPrefixAndSign() {
        assertEquals("76,550", LkrFormatter.formatDigitsOnly(7_655_000L))
        assertEquals("1,850", LkrFormatter.formatDigitsOnly(-185_000L))
        assertEquals("76,550.25", LkrFormatter.formatDigitsOnly(7_655_025L))
    }

    @Test
    fun formatCompact_scalesThousandsAndMillionsCleanly() {
        assertEquals("Rs 850", LkrFormatter.formatCompact(85_000L))
        assertEquals("Rs 76.6k", LkrFormatter.formatCompact(7_655_000L))
        assertEquals("Rs 1.2M", LkrFormatter.formatCompact(120_000_000L))
        assertEquals("-Rs 1.5k", LkrFormatter.formatCompact(-150_000L))
    }

    @Test
    fun formatSignedDelta_prefixesPlusMinusOrZero() {
        assertEquals("+Rs 1,450", LkrFormatter.formatSignedDelta(145_000L))
        assertEquals("-Rs 950", LkrFormatter.formatSignedDelta(-95_000L))
        assertEquals("Rs 0", LkrFormatter.formatSignedDelta(0L))
    }

    @Test
    fun pluralizeCount_handlesSingularZeroAndIrregularPlurals() {
        assertEquals("0 days", pluralizeCount(0, "day"))
        assertEquals("1 day", pluralizeCount(1, "day"))
        assertEquals("14 days", pluralizeCount(14, "day"))
        assertEquals("0 entries", pluralizeCount(0, "entry", "entries"))
        assertEquals("1 entry", pluralizeCount(1, "entry", "entries"))
        assertEquals("3 entries", pluralizeCount(3, "entry", "entries"))
        assertEquals("1 active category", pluralizeCount(1, "active category", "active categories"))
        assertEquals("5 active categories", pluralizeCount(5, "active category", "active categories"))
    }
}
