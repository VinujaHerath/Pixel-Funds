package com.folio.app.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.materialkolor.palettes.TonalPalette

enum class FolioThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark");

    fun next(): FolioThemeMode = when (this) {
        SYSTEM -> LIGHT
        LIGHT -> DARK
        DARK -> SYSTEM
    }
}

object FolioSeedColors {
    const val SOFT_LAVENDER_ARGB = 0xFF9E8CED.toInt()
    const val DEEP_VIOLET_ARGB = 0xFF5B47C4.toInt()
    const val OBSIDIAN_ARGB = 0xFF16141F.toInt()
    const val EMERALD_ARGB = 0xFF137A50.toInt()
    const val CORAL_ALERT_ARGB = 0xFFC83A2B.toInt()
}

@Immutable
data class FolioSemanticColors(
    val isDark: Boolean,
    val underBudget: Color,
    val underBudgetContainer: Color,
    val onUnderBudgetContainer: Color,
    val approaching: Color,
    val approachingContainer: Color,
    val onApproachingContainer: Color,
    val exceeded: Color,
    val exceededContainer: Color,
    val onExceededContainer: Color,
    val paceMarker: Color,
    val paceTrack: Color,
    val sparklineStroke: Color,
    val sparklineFillTop: Color,
    val categoryAccents: List<Color>,
    val categoryContainers: List<Color>,
    val onCategoryContainers: List<Color>,
    // Soft Lavender Budget UI tokens
    val heroGradientTop: Color,
    val heroGradientBottom: Color,
    val onHero: Color,
    val onHeroMuted: Color,
    val heroPillSurface: Color,
    val cardBorder: Color,
    val obsidianSurface: Color,
    val onObsidian: Color,
    val incomeTileBg: Color,
    val incomeTileIcon: Color,
    val expenseTileBg: Color,
    val expenseTileIcon: Color,
    val lavenderCardBg: Color
)

/**
 * Builds the Soft Lavender & Crisp White ColorScheme inspired by modern airy
 * personal budgeting UI (Soft Lavender #9E8CED, Deep Violet #5B47C4, Obsidian #16141F).
 */
fun buildFolioExpressiveColorScheme(darkTheme: Boolean): ColorScheme {
    return if (darkTheme) {
        darkColorScheme(
            primary = Color(0xFFB8ACFF),
            onPrimary = Color(0xFF1B104E),
            primaryContainer = Color(0xFF3C2E85),
            onPrimaryContainer = Color(0xFFEFEAFF),
            inversePrimary = Color(0xFF5B47C4),
            secondary = Color(0xFFF3F1FA),
            onSecondary = Color(0xFF16141F),
            secondaryContainer = Color(0xFF262335),
            onSecondaryContainer = Color(0xFFE8E5F5),
            tertiary = Color(0xFF8CC7FF),
            onTertiary = Color(0xFF0A2C4A),
            tertiaryContainer = Color(0xFF183047),
            onTertiaryContainer = Color(0xFFD5EBFF),
            background = Color(0xFF12111A),
            onBackground = Color(0xFFF3F1FA),
            surface = Color(0xFF12111A),
            onSurface = Color(0xFFF3F1FA),
            surfaceVariant = Color(0xFF222030),
            onSurfaceVariant = Color(0xFFB2ADC7),
            surfaceTint = Color(0xFFB8ACFF),
            inverseSurface = Color(0xFFF3F1FA),
            inverseOnSurface = Color(0xFF16141F),
            error = Color(0xFFFF8677),
            onError = Color(0xFF4F0E08),
            errorContainer = Color(0xFF441F1C),
            onErrorContainer = Color(0xFFFFDAD5),
            outline = Color(0xFF57526E),
            outlineVariant = Color(0xFF2E2B3E),
            scrim = Color(0xFF000000),
            surfaceBright = Color(0xFF353247),
            surfaceDim = Color(0xFF0E0D15),
            surfaceContainer = Color(0xFF201E2C),
            surfaceContainerHigh = Color(0xFF282537),
            surfaceContainerHighest = Color(0xFF343046),
            surfaceContainerLow = Color(0xFF191724),
            surfaceContainerLowest = Color(0xFF0D0C14)
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF5B47C4),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFEBE6FF),
            onPrimaryContainer = Color(0xFF22156B),
            inversePrimary = Color(0xFFB8ACFF),
            secondary = Color(0xFF16141F),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFF3F1FA),
            onSecondaryContainer = Color(0xFF16141F),
            tertiary = Color(0xFF2270B8),
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFE2F0FE),
            onTertiaryContainer = Color(0xFF10375E),
            background = Color(0xFFFFFFFF),
            onBackground = Color(0xFF16141F),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF16141F),
            surfaceVariant = Color(0xFFF4F2FA),
            onSurfaceVariant = Color(0xFF5F5B73),
            surfaceTint = Color(0xFF5B47C4),
            inverseSurface = Color(0xFF16141F),
            inverseOnSurface = Color(0xFFFFFFFF),
            error = Color(0xFFC83A2B),
            onError = Color(0xFFFFFFFF),
            errorContainer = Color(0xFFFFE5E2),
            onErrorContainer = Color(0xFF6B150E),
            outline = Color(0xFFC9C5DC),
            outlineVariant = Color(0xFFE7E5F0),
            scrim = Color(0xFF000000),
            surfaceBright = Color(0xFFFFFFFF),
            surfaceDim = Color(0xFFECEAF4),
            surfaceContainer = Color(0xFFF2F0F9),
            surfaceContainerHigh = Color(0xFFECEAF5),
            surfaceContainerHighest = Color(0xFFE4E1F0),
            surfaceContainerLow = Color(0xFFF7F6FC),
            surfaceContainerLowest = Color(0xFFFFFFFF)
        )
    }
}

/**
 * Generates high-contrast semantic financial tokens plus pastel category accents
 * matching the Soft Lavender Budget UI system.
 */
fun buildFolioSemanticColors(
    darkTheme: Boolean,
    colorScheme: ColorScheme,
    dynamicColor: Boolean = false
): FolioSemanticColors {
    val categoryPalettes = listOf(
        TonalPalette.fromHueAndChroma(36.0, 56.0),  // Peach / Amber Dining
        TonalPalette.fromHueAndChroma(152.0, 44.0), // Mint Green Groceries
        TonalPalette.fromHueAndChroma(266.0, 48.0), // Soft Lavender Transport
        TonalPalette.fromHueAndChroma(224.0, 48.0), // Sky Blue Utilities / Bills
        TonalPalette.fromHueAndChroma(342.0, 48.0), // Soft Rose Shopping / Lifestyle
        TonalPalette.fromHueAndChroma(82.0, 48.0)   // Warm Butter Going out / Misc
    )

    val underBudget = if (darkTheme) Color(0xFF57D69A) else Color(0xFF137A50)
    val underBudgetContainer = if (darkTheme) Color(0xFF163829) else Color(0xFFE0F5EB)
    val onUnderBudgetContainer = if (darkTheme) Color(0xFFC9F7DF) else Color(0xFF0C4D32)

    val approaching = if (darkTheme) Color(0xFFFFB857) else Color(0xFF9C5900)
    val approachingContainer = if (darkTheme) Color(0xFF3E290F) else Color(0xFFFFF1DC)
    val onApproachingContainer = if (darkTheme) Color(0xFFFFE4BC) else Color(0xFF5C3300)

    val exceeded = if (darkTheme) Color(0xFFFF7D6E) else Color(0xFFC83A2B)
    val exceededContainer = if (darkTheme) Color(0xFF421F1D) else Color(0xFFFFE5E2)
    val onExceededContainer = if (darkTheme) Color(0xFFFFD8D3) else Color(0xFF6B150E)

    val heroTop = when {
        dynamicColor && darkTheme -> colorScheme.primaryContainer
        dynamicColor && !darkTheme -> colorScheme.primary
        darkTheme -> Color(0xFF372C66)
        else -> Color(0xFFA797F2)
    }
    val heroBottom = when {
        dynamicColor && darkTheme -> colorScheme.secondaryContainer
        dynamicColor && !darkTheme -> colorScheme.primary.copy(alpha = 0.86f)
        darkTheme -> Color(0xFF241D44)
        else -> Color(0xFF917EE6)
    }
    val heroFg = when {
        dynamicColor && darkTheme -> colorScheme.onPrimaryContainer
        dynamicColor && !darkTheme -> colorScheme.onPrimary
        else -> Color(0xFFFFFFFF)
    }
    val cardBorderColor = if (dynamicColor) {
        colorScheme.outlineVariant
    } else {
        if (darkTheme) Color(0xFF2E2B3E) else Color(0xFFE7E5F0)
    }
    val softTintCardBg = if (dynamicColor) {
        colorScheme.surfaceContainerLow
    } else {
        if (darkTheme) Color(0xFF211E33) else Color(0xFFF3F1FC)
    }

    return FolioSemanticColors(
        isDark = darkTheme,
        underBudget = underBudget,
        underBudgetContainer = underBudgetContainer,
        onUnderBudgetContainer = onUnderBudgetContainer,
        approaching = approaching,
        approachingContainer = approachingContainer,
        onApproachingContainer = onApproachingContainer,
        exceeded = exceeded,
        exceededContainer = exceededContainer,
        onExceededContainer = onExceededContainer,
        paceMarker = colorScheme.onSurface,
        paceTrack = colorScheme.surfaceContainerHighest,
        sparklineStroke = colorScheme.primary,
        sparklineFillTop = colorScheme.primary.copy(alpha = if (darkTheme) 0.28f else 0.16f),
        categoryAccents = categoryPalettes.map { Color(it.tone(if (darkTheme) 76 else 42)) },
        categoryContainers = categoryPalettes.map { Color(it.tone(if (darkTheme) 24 else 94)) },
        onCategoryContainers = categoryPalettes.map { Color(it.tone(if (darkTheme) 92 else 28)) },
        heroGradientTop = heroTop,
        heroGradientBottom = heroBottom,
        onHero = heroFg,
        onHeroMuted = heroFg.copy(alpha = 0.72f),
        heroPillSurface = heroFg.copy(alpha = if (darkTheme) 0.14f else 0.22f),
        cardBorder = cardBorderColor,
        obsidianSurface = if (darkTheme) Color(0xFF28243B) else Color(0xFF16141F),
        onObsidian = Color(0xFFFFFFFF),
        incomeTileBg = if (darkTheme) Color(0xFF172C40) else Color(0xFFE2F0FE),
        incomeTileIcon = if (darkTheme) Color(0xFF7BC0FF) else Color(0xFF2374C7),
        expenseTileBg = if (darkTheme) Color(0xFF3C1F20) else Color(0xFFFFE5E2),
        expenseTileIcon = if (darkTheme) Color(0xFFFF8B7C) else Color(0xFFD94632),
        lavenderCardBg = softTintCardBg
    )
}
