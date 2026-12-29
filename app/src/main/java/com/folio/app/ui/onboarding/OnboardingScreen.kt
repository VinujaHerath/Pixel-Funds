package com.folio.app.ui.onboarding

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.folio.app.domain.FolioCurrency
import com.folio.app.domain.LkrFormatter
import com.folio.app.ui.motion.FolioHaptics
import com.folio.app.ui.motion.FolioMorphingPolygonBadge
import com.folio.app.ui.motion.FolioMotionTokens
import com.folio.app.ui.motion.LocalFolioMotionConfig
import com.folio.app.ui.motion.folioPressable
import com.folio.app.ui.theme.FolioExpressiveShapes
import com.folio.app.ui.theme.FolioNumericStyles
import com.folio.app.ui.theme.FolioPolygonKind
import com.folio.app.ui.theme.FolioTheme
import com.folio.app.ui.theme.FolioThemeMode
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun OnboardingScreen(
    initialCurrency: FolioCurrency,
    initialThemeMode: FolioThemeMode,
    initialDynamicColor: Boolean,
    initialLoadSampleData: Boolean,
    onPreviewThemeMode: (FolioThemeMode) -> Unit,
    onPreviewDynamicColor: (Boolean) -> Unit,
    onOpenCurrencyPicker: () -> Unit,
    onComplete: (
        currency: FolioCurrency,
        themeMode: FolioThemeMode,
        dynamicColor: Boolean,
        loadSampleData: Boolean,
        startingBudgetCents: Long
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val config = LocalFolioMotionConfig.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(pageCount = { 3 })

    var selectedCurrency by remember(initialCurrency) { mutableStateOf(initialCurrency) }
    var selectedThemeMode by remember { mutableStateOf(initialThemeMode) }
    var dynamicColor by remember { mutableStateOf(initialDynamicColor) }
    var loadSampleData by remember { mutableStateOf(initialLoadSampleData) }
    var startingBudgetCents by remember(selectedCurrency) {
        mutableLongStateOf(selectedCurrency.defaultMonthlyBudgetCents)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        // Top Brand + Skip Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FolioMorphingPolygonBadge(
                    icon = Icons.Rounded.AccountBalanceWallet,
                    contentDescription = null,
                    restShape = FolioPolygonKind.COOKIE_6,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    size = 36.dp,
                    iconSize = 18.dp
                )
                Text(
                    text = "Pixel Budget App",
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            TextButton(
                onClick = {
                    FolioHaptics.tap(view)
                    onComplete(
                        selectedCurrency,
                        selectedThemeMode,
                        dynamicColor,
                        loadSampleData,
                        startingBudgetCents
                    )
                },
                shape = CircleShape
            ) {
                Text(
                    text = "Skip",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        // Pager Content
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { page ->
            when (page) {
                0 -> OnboardingWelcomePage()
                1 -> OnboardingAppearancePage(
                    selectedCurrency = selectedCurrency,
                    selectedThemeMode = selectedThemeMode,
                    dynamicColor = dynamicColor,
                    onSelectCurrency = { newCurrency ->
                        selectedCurrency = newCurrency
                        LkrFormatter.activeCurrency = newCurrency
                    },
                    onOpenCurrencyPicker = onOpenCurrencyPicker,
                    onSelectThemeMode = { mode ->
                        selectedThemeMode = mode
                        onPreviewThemeMode(mode)
                    },
                    onToggleDynamicColor = { enabled ->
                        dynamicColor = enabled
                        onPreviewDynamicColor(enabled)
                    }
                )
                else -> OnboardingStartChoicePage(
                    currency = selectedCurrency,
                    loadSampleData = loadSampleData,
                    startingBudgetCents = startingBudgetCents,
                    onSelectSampleMode = { useSample -> loadSampleData = useSample },
                    onBudgetCentsChange = { startingBudgetCents = it }
                )
            }
        }

        // Bottom Stepper Controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Animated Pill Dots
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(3) { index ->
                    val isCurrent = pagerState.currentPage == index
                    val width by animateDpAsState(
                        targetValue = if (isCurrent) 24.dp else 8.dp,
                        animationSpec = FolioMotionTokens.spatialExpressive(config),
                        label = "onboardDotW_$index"
                    )
                    val color by animateColorAsState(
                        targetValue = if (isCurrent) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHighest
                        },
                        animationSpec = FolioMotionTokens.effectsFast(config),
                        label = "onboardDotC_$index"
                    )
                    Box(
                        modifier = Modifier
                            .height(8.dp)
                            .width(width)
                            .clip(CircleShape)
                            .background(color)
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (pagerState.currentPage > 0) {
                    TextButton(
                        onClick = {
                            FolioHaptics.tap(view)
                            scope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage - 1)
                            }
                        },
                        shape = CircleShape
                    ) {
                        Text("Back", style = MaterialTheme.typography.labelLarge)
                    }
                }

                Button(
                    onClick = {
                        if (pagerState.currentPage < 2) {
                            FolioHaptics.tap(view)
                            scope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                            }
                        } else {
                            FolioHaptics.confirm(view)
                            onComplete(
                                selectedCurrency,
                                selectedThemeMode,
                                dynamicColor,
                                loadSampleData,
                                startingBudgetCents
                            )
                        }
                    },
                    shapes = ButtonDefaults.shapes(
                        shape = CircleShape,
                        pressedShape = MaterialTheme.shapes.small
                    ),
                    contentPadding = ButtonDefaults.ContentPadding
                ) {
                    Text(
                        text = if (pagerState.currentPage < 2) "Next" else "Continue",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun OnboardingWelcomePage() {
    val semantic = FolioTheme.semantic

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Expressive organic badge cluster
        Row(
            horizontalArrangement = Arrangement.spacedBy((-10).dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FolioMorphingPolygonBadge(
                icon = Icons.Rounded.Insights,
                contentDescription = null,
                restShape = FolioPolygonKind.SOFT_BURST,
                containerColor = semantic.categoryContainers[0],
                contentColor = semantic.onCategoryContainers[0],
                size = 56.dp,
                iconSize = 24.dp
            )
            FolioMorphingPolygonBadge(
                icon = Icons.Rounded.AccountBalanceWallet,
                contentDescription = null,
                restShape = FolioPolygonKind.FLOWER,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                size = 82.dp,
                iconSize = 36.dp
            )
            FolioMorphingPolygonBadge(
                icon = Icons.Rounded.Bolt,
                contentDescription = null,
                restShape = FolioPolygonKind.PUFFY_DIAMOND,
                containerColor = semantic.categoryContainers[3],
                contentColor = semantic.onCategoryContainers[3],
                size = 56.dp,
                iconSize = 24.dp
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Meet Pixel Budget App",
            style = MaterialTheme.typography.displaySmallEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Personal budgeting and subscription tracking crafted to feel calm, tactile, and clear every day.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 12.dp)
        )

        Spacer(modifier = Modifier.height(24.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OnboardingFeatureCard(
                icon = Icons.Rounded.Insights,
                title = "Live spend pace",
                description = "See how your spending compares against days elapsed in the month.",
                polygon = FolioPolygonKind.FLOWER,
                accentIdx = 1
            )
            OnboardingFeatureCard(
                icon = Icons.Rounded.TouchApp,
                title = "Frictionless entry",
                description = "Log an expense in seconds with an amount-first numpad and one-tap categories.",
                polygon = FolioPolygonKind.COOKIE_6,
                accentIdx = 0
            )
            OnboardingFeatureCard(
                icon = Icons.Rounded.Lock,
                title = "Private on your phone",
                description = "Your budgets and entries stay offline in local storage, with no account needed.",
                polygon = FolioPolygonKind.DIAMOND,
                accentIdx = 3
            )
        }
    }
}

@Composable
private fun OnboardingFeatureCard(
    icon: ImageVector,
    title: String,
    description: String,
    polygon: FolioPolygonKind,
    accentIdx: Int
) {
    val semantic = FolioTheme.semantic
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            FolioMorphingPolygonBadge(
                icon = icon,
                contentDescription = null,
                restShape = polygon,
                containerColor = semantic.categoryContainers[accentIdx % semantic.categoryContainers.size],
                contentColor = semantic.onCategoryContainers[accentIdx % semantic.onCategoryContainers.size],
                size = 44.dp,
                iconSize = 20.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
private fun OnboardingAppearancePage(
    selectedCurrency: FolioCurrency,
    selectedThemeMode: FolioThemeMode,
    dynamicColor: Boolean,
    onSelectCurrency: (FolioCurrency) -> Unit,
    onOpenCurrencyPicker: () -> Unit,
    onSelectThemeMode: (FolioThemeMode) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit
) {
    val view = LocalView.current
    val displayedCurrencies = remember(selectedCurrency) {
        if (FolioCurrency.popular.any { it.code == selectedCurrency.code }) {
            FolioCurrency.popular
        } else {
            listOf(selectedCurrency) + FolioCurrency.popular
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column {
            Text(
                text = "Make it yours",
                style = MaterialTheme.typography.headlineLargeEmphasized,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Pick your currency and visual style. You can change these anytime in Settings.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Live preview card
        Surface(
            shape = FolioExpressiveShapes.HeroSquircle,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Preview budget",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                    )
                    Text(
                        text = LkrFormatter.format(
                            selectedCurrency.defaultMonthlyBudgetCents,
                            currency = selectedCurrency
                        ),
                        style = FolioNumericStyles.bentoMetric,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
                ) {
                    Text(
                        text = selectedCurrency.code,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Currency Selector
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Currency",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                displayedCurrencies.forEach { currency ->
                    val isSelected = currency.code == selectedCurrency.code
                    val interaction = remember { MutableInteractionSource() }
                    Surface(
                        shape = CircleShape,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                            }
                        ),
                        modifier = Modifier
                            .folioPressable(interaction, pressedScale = 0.94f)
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = interaction,
                                indication = null,
                                role = Role.RadioButton,
                                onClick = {
                                    FolioHaptics.tap(view)
                                    onSelectCurrency(currency)
                                }
                            )
                    ) {
                        Text(
                            text = "${currency.symbol}  ${currency.code}",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp)
                        )
                    }
                }

                val moreInteraction = remember { MutableInteractionSource() }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier
                        .folioPressable(moreInteraction, pressedScale = 0.94f)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = moreInteraction,
                            indication = null,
                            role = Role.Button,
                            onClick = {
                                FolioHaptics.tap(view)
                                onOpenCurrencyPicker()
                            }
                        )
                ) {
                    Text(
                        text = "All ${FolioCurrency.entries.size} currencies…",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // Theme & Material You
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Theme",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FolioThemeMode.entries.forEach { mode ->
                        val isSelected = mode == selectedThemeMode
                        Surface(
                            shape = CircleShape,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .clickable {
                                    FolioHaptics.tap(view)
                                    onSelectThemeMode(mode)
                                }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 10.dp)
                            ) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            FolioHaptics.tap(view)
                            onToggleDynamicColor(!dynamicColor)
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Material You colors",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Use your device wallpaper tones",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = dynamicColor,
                        onCheckedChange = {
                            FolioHaptics.tap(view)
                            onToggleDynamicColor(it)
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun OnboardingStartChoicePage(
    currency: FolioCurrency,
    loadSampleData: Boolean,
    startingBudgetCents: Long,
    onSelectSampleMode: (Boolean) -> Unit,
    onBudgetCentsChange: (Long) -> Unit
) {
    val config = LocalFolioMotionConfig.current
    val view = LocalView.current
    val semantic = FolioTheme.semantic

    val sliderMin = currency.sliderBudgetMin
    val sliderStep = currency.sliderBudgetStep
    var sliderMax by remember(currency) {
        mutableFloatStateOf(max(currency.sliderBudgetMax, (startingBudgetCents / 100L).toFloat() * 1.4f))
    }
    var lastStep by remember(currency) {
        mutableLongStateOf((startingBudgetCents / 100L) / sliderStep)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column {
            Text(
                text = "How should we begin?",
                style = MaterialTheme.typography.headlineLargeEmphasized,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Start with realistic demo expenses to explore charts, or start with a clean slate.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        StartModeChoiceCard(
            icon = Icons.Rounded.Science,
            title = "Explore with sample data",
            description = "Loads 3 months of expenses in ${currency.code} so you can test Insights, Budgets, and Activity right away.",
            badgeText = "Great for demos",
            selected = loadSampleData,
            accentBg = semantic.categoryContainers[1],
            accentFg = semantic.onCategoryContainers[1],
            onClick = {
                FolioHaptics.tap(view)
                onSelectSampleMode(true)
            }
        )

        StartModeChoiceCard(
            icon = Icons.Rounded.AccountBalanceWallet,
            title = "Start with a clean slate",
            description = "Begins with an empty ledger for this month and 5 ready-to-customize categories.",
            badgeText = null,
            selected = !loadSampleData,
            accentBg = semantic.categoryContainers[3],
            accentFg = semantic.onCategoryContainers[3],
            onClick = {
                FolioHaptics.tap(view)
                onSelectSampleMode(false)
            }
        )

        AnimatedVisibility(
            visible = !loadSampleData,
            enter = if (config.reducedMotion) {
                fadeIn(FolioMotionTokens.effectsFast(config))
            } else {
                expandVertically(FolioMotionTokens.spatialExpressive(config)) +
                    fadeIn(FolioMotionTokens.effectsFast(config))
            },
            exit = if (config.reducedMotion) {
                fadeOut(FolioMotionTokens.effectsFast(config))
            } else {
                shrinkVertically(FolioMotionTokens.spatialSnappy(config)) +
                    fadeOut(FolioMotionTokens.effectsFast(config))
            }
        ) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Starting monthly budget",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = LkrFormatter.format(startingBudgetCents, currency = currency),
                        style = FolioNumericStyles.bentoMetric,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Slider(
                        value = (startingBudgetCents / 100f).coerceIn(sliderMin, sliderMax),
                        onValueChange = { raw ->
                            val stepF = sliderStep.toFloat()
                            val snapped = ((raw / stepF).roundToLong() * sliderStep)
                                .coerceIn(sliderMin.toLong(), sliderMax.toLong())
                            val stepKey = snapped / sliderStep
                            if (stepKey != lastStep) {
                                FolioHaptics.tap(view)
                                lastStep = stepKey
                            }
                            onBudgetCentsChange(snapped * 100L)
                        },
                        valueRange = sliderMin..sliderMax,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun StartModeChoiceCard(
    icon: ImageVector,
    title: String,
    description: String,
    badgeText: String?,
    selected: Boolean,
    accentBg: androidx.compose.ui.graphics.Color,
    accentFg: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.48f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .folioPressable(interaction, pressedScale = 0.975f)
            .clip(RoundedCornerShape(26.dp))
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.RadioButton,
                onClick = onClick
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            FolioMorphingPolygonBadge(
                icon = icon,
                contentDescription = null,
                restShape = FolioPolygonKind.FLOWER,
                isMorphed = selected,
                containerColor = accentBg,
                contentColor = accentFg,
                size = 48.dp,
                iconSize = 22.dp
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (badgeText != null) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (selected) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Selected",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier
                            .padding(5.dp)
                            .size(16.dp)
                    )
                }
            }
        }
    }
}
