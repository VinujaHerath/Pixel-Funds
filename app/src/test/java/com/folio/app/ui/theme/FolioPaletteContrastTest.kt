package com.folio.app.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

class FolioPaletteContrastTest {

    @Test
    fun lightAndDarkColorSchemes_meetWcagAaTextContrast() {
        listOf(false, true).forEach { isDark ->
            val scheme = buildFolioExpressiveColorScheme(darkTheme = isDark)
            val semantic = buildFolioSemanticColors(darkTheme = isDark, colorScheme = scheme)
            val modeLabel = if (isDark) "Dark" else "Light"

            assertContrastAtLeast45(
                "$modeLabel onPrimary/primary",
                scheme.onPrimary,
                scheme.primary
            )
            assertContrastAtLeast45(
                "$modeLabel onPrimaryContainer/primaryContainer",
                scheme.onPrimaryContainer,
                scheme.primaryContainer
            )
            assertContrastAtLeast45(
                "$modeLabel onSurface/surface",
                scheme.onSurface,
                scheme.surface
            )
            assertContrastAtLeast45(
                "$modeLabel onSurfaceVariant/surfaceContainerLow",
                scheme.onSurfaceVariant,
                scheme.surfaceContainerLow
            )
            assertContrastAtLeast45(
                "$modeLabel onUnderBudgetContainer/underBudgetContainer",
                semantic.onUnderBudgetContainer,
                semantic.underBudgetContainer
            )
            assertContrastAtLeast45(
                "$modeLabel onApproachingContainer/approachingContainer",
                semantic.onApproachingContainer,
                semantic.approachingContainer
            )
            assertContrastAtLeast45(
                "$modeLabel onExceededContainer/exceededContainer",
                semantic.onExceededContainer,
                semantic.exceededContainer
            )
            assertContrastAtLeast45(
                "$modeLabel underBudget/surfaceContainerLowest",
                semantic.underBudget,
                scheme.surfaceContainerLowest
            )
            assertContrastAtLeast45(
                "$modeLabel approaching/surfaceContainerLowest",
                semantic.approaching,
                scheme.surfaceContainerLowest
            )
            assertContrastAtLeast45(
                "$modeLabel exceeded/surfaceContainerLowest",
                semantic.exceeded,
                scheme.surfaceContainerLowest
            )

            semantic.categoryContainers.indices.forEach { idx ->
                assertContrastAtLeast45(
                    "$modeLabel category[$idx] onCategoryContainer/categoryContainer",
                    semantic.onCategoryContainers[idx],
                    semantic.categoryContainers[idx]
                )
            }
        }
    }

    private fun assertContrastAtLeast45(label: String, fg: Color, bg: Color) {
        val ratio = contrastRatio(fg, bg)
        assertTrue(
            "WCAG AA failed for $label: contrast=$ratio (expected >= 4.5)",
            ratio >= 4.5
        )
    }

    private fun contrastRatio(fg: Color, bg: Color): Double {
        val l1 = relativeLuminance(fg)
        val l2 = relativeLuminance(bg)
        val bright = max(l1, l2)
        val dark = min(l1, l2)
        return (bright + 0.05) / (dark + 0.05)
    }

    private fun relativeLuminance(color: Color): Double {
        val r = linearize(color.red.toDouble())
        val g = linearize(color.green.toDouble())
        val b = linearize(color.blue.toDouble())
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    private fun linearize(channel: Double): Double =
        if (channel <= 0.04045) channel / 12.92 else ((channel + 0.055) / 1.055).pow(2.4)
}
