package com.folio.app.data

import com.folio.app.domain.BillingCycle
import com.folio.app.domain.CategoryIconKey
import com.folio.app.domain.FolioCurrency
import com.folio.app.domain.RecurringExpense
import com.folio.app.domain.RecurringKind
import com.folio.app.ui.theme.FolioPolygonKind
import com.folio.app.ui.theme.FolioThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class FolioStateSerializerTest {

    @Test
    fun encodeDecode_roundTripsSnapshotsNotesAndPreferences() {
        val repo = SampleBudgetRepository()
        repo.addExpense(
            monthIndex = 2,
            categoryId = "dining",
            title = "Food & Dining",
            merchant = "Cafe \"Kumbuk\" \\ Colombo\nPatio",
            amountCents = 245_050L,
            date = LocalDate.of(2026, 11, 19)
        )
        repo.addCategory(
            monthIndex = 2,
            name = "Health",
            limitCents = 1_500_000L,
            iconKey = CategoryIconKey.HEALTH,
            polygonKind = FolioPolygonKind.SUNNY,
            accentIndex = 5
        )
        val original = PersistedFolioState(
            snapshots = repo.snapshots.value,
            selectedMonthIndex = 1,
            themeMode = FolioThemeMode.DARK,
            dynamicColorEnabled = true,
            currency = FolioCurrency.USD,
            hasCompletedOnboarding = true,
            hasCompletedTutorial = true,
            isSampleDataLoaded = false,
            hapticsEnabled = false,
            reducedMotionEnabled = true,
            warningThresholdPercent = 80
        )

        val encoded = FolioStateSerializer.encode(original)
        val decoded = FolioStateSerializer.decode(encoded)

        assertNotNull(decoded)
        assertEquals(original, decoded)
        assertEquals(FolioCurrency.USD, decoded!!.currency)
        assertTrue(decoded.hasCompletedOnboarding)
        assertTrue(decoded.hasCompletedTutorial)
        assertFalse(decoded.isSampleDataLoaded)
        assertFalse(decoded.hapticsEnabled)
        assertTrue(decoded.reducedMotionEnabled)
        assertEquals(80, decoded.warningThresholdPercent)
    }

    @Test
    fun decode_legacyStateWithoutTutorialFlag_defaultsToFalse() {
        val repo = SampleBudgetRepository()
        val encoded = FolioStateSerializer.encode(
            PersistedFolioState(
                snapshots = repo.snapshots.value,
                selectedMonthIndex = 2,
                themeMode = FolioThemeMode.SYSTEM,
                dynamicColorEnabled = false,
                currency = FolioCurrency.LKR,
                hasCompletedOnboarding = true,
                hasCompletedTutorial = true
            )
        ).replace("\"hasCompletedTutorial\":true,", "")

        val decoded = FolioStateSerializer.decode(encoded)
        assertNotNull(decoded)
        assertTrue(decoded!!.hasCompletedOnboarding)
        assertFalse(decoded.hasCompletedTutorial)
    }

    @Test
    fun encodeDecode_roundTripsRecurringItemsAndLegacyCompatibility() {
        val repo = SampleBudgetRepository()
        val recurring = listOf(
            RecurringExpense(
                id = "rec-1",
                name = "Netflix \"4K\" Plan",
                amountCents = 290_000L,
                categoryId = "lifestyle",
                kind = RecurringKind.SUBSCRIPTION,
                billingCycle = BillingCycle.MONTHLY,
                billingDayOfMonth = 24,
                isActive = true,
                autoPay = true,
                note = "Shared household",
                paidMonths = setOf("2026-10", "2026-11")
            ),
            RecurringExpense(
                id = "rec-2",
                name = "Cloud Backup",
                amountCents = 2_990_000L,
                categoryId = "utilities",
                kind = RecurringKind.BILL,
                billingCycle = BillingCycle.YEARLY,
                billingDayOfMonth = 15,
                isActive = false,
                autoPay = false,
                note = null,
                paidMonths = emptySet()
            )
        )
        val state = PersistedFolioState(
            snapshots = repo.snapshots.value,
            selectedMonthIndex = 2,
            themeMode = FolioThemeMode.LIGHT,
            dynamicColorEnabled = false,
            currency = FolioCurrency.LKR,
            recurringItems = recurring,
            hasPersistedRecurring = true
        )

        val encoded = FolioStateSerializer.encode(state)
        val decoded = FolioStateSerializer.decode(encoded)

        assertNotNull(decoded)
        assertTrue(decoded!!.hasPersistedRecurring)
        assertEquals(recurring, decoded.recurringItems)

        // Legacy v3 payload without recurringItems key decodes cleanly with hasPersistedRecurring = false
        val legacyJson = encoded.replace(Regex("\"recurringItems\":\\[.*?],\"snapshots\""), "\"snapshots\"")
        val legacyDecoded = FolioStateSerializer.decode(legacyJson)
        assertNotNull(legacyDecoded)
        assertFalse(legacyDecoded!!.hasPersistedRecurring)
        assertTrue(legacyDecoded.recurringItems.isEmpty())
    }

    @Test
    fun decode_malformedInput_returnsNullSafely() {
        assertNull(FolioStateSerializer.decode(""))
        assertNull(FolioStateSerializer.decode("not json"))
        assertNull(FolioStateSerializer.decode("{\"snapshots\":[]}"))
    }
}
