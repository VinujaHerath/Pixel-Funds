package com.folio.app.ui.motion

import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toPath
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.Morph
import com.folio.app.domain.LkrFormatter
import com.folio.app.ui.theme.FolioNumericStyles
import com.folio.app.ui.theme.FolioPolygonKind
import com.folio.app.ui.theme.FolioPolygonPathCache
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Tactile spring press scale applied purely via a Modifier.Node graphics layer without
 * `composed {}`, recomposition, or relayout.
 */
fun Modifier.folioPressable(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.965f
): Modifier = this then FolioPressableElement(
    interactionSource = interactionSource,
    pressedScale = pressedScale
)

private data class FolioPressableElement(
    val interactionSource: InteractionSource,
    val pressedScale: Float
) : ModifierNodeElement<FolioPressableNode>() {

    override fun create(): FolioPressableNode = FolioPressableNode(
        interactionSource = interactionSource,
        pressedScale = pressedScale
    )

    override fun update(node: FolioPressableNode) {
        node.updateParams(interactionSource = interactionSource, pressedScale = pressedScale)
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "folioPressable"
        properties["pressedScale"] = pressedScale
    }
}

private class FolioPressableNode(
    private var interactionSource: InteractionSource,
    private var pressedScale: Float
) : Modifier.Node(), LayoutModifierNode, CompositionLocalConsumerModifierNode {

    private val scale = Animatable(1f)
    private var isPressed = false
    private var collectJob: Job? = null
    private var animJob: Job? = null

    override fun onAttach() {
        startCollecting()
    }

    override fun onDetach() {
        collectJob?.cancel()
        collectJob = null
        animJob?.cancel()
        animJob = null
    }

    fun updateParams(interactionSource: InteractionSource, pressedScale: Float) {
        val sourceChanged = this.interactionSource != interactionSource
        this.interactionSource = interactionSource
        this.pressedScale = pressedScale
        if (sourceChanged && isAttached) {
            isPressed = false
            startCollecting()
            animateToTarget(if (isPressed) pressedScale else 1f)
        }
    }

    private fun startCollecting() {
        collectJob?.cancel()
        collectJob = coroutineScope.launch {
            val activePresses = mutableListOf<PressInteraction.Press>()
            interactionSource.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> activePresses.add(interaction)
                    is PressInteraction.Release -> activePresses.remove(interaction.press)
                    is PressInteraction.Cancel -> activePresses.remove(interaction.press)
                }
                val nextPressed = activePresses.isNotEmpty()
                if (nextPressed != isPressed) {
                    isPressed = nextPressed
                    animateToTarget(if (nextPressed) pressedScale else 1f)
                }
            }
        }
    }

    private fun animateToTarget(target: Float) {
        if (!isAttached) return
        val config = currentValueOf(LocalFolioMotionConfig)
        animJob?.cancel()
        animJob = coroutineScope.launch {
            scale.animateTo(
                targetValue = target,
                animationSpec = FolioMotionTokens.pressSpring(config)
            )
        }
    }

    override fun MeasureScope.measure(
        measurable: Measurable,
        constraints: Constraints
    ): MeasureResult {
        val placeable = measurable.measure(constraints)
        return layout(placeable.width, placeable.height) {
            val s = scale.value
            if (s == 1f) {
                placeable.place(0, 0)
            } else {
                placeable.placeWithLayer(0, 0) {
                    scaleX = s
                    scaleY = s
                }
            }
        }
    }
}

/**
 * Rolling odometer currency display tailored for LKR ("Rs" baseline-aligned prefix
 * paired with large tabular rolling numerals that never wrap or jitter).
 */
@Composable
fun FolioRollingCurrencyText(
    amountCents: Long,
    modifier: Modifier = Modifier,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
    prefixColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    baseStyle: TextStyle = FolioNumericStyles.heroBalance,
    prefixStyle: TextStyle = FolioNumericStyles.heroCurrencyPrefix
) {
    val config = LocalFolioMotionConfig.current
    val currency = LkrFormatter.activeCurrency
    val isNegative = amountCents < 0L
    val digits = remember(amountCents) { LkrFormatter.formatDigitsOnly(amountCents) }

    var previousCents by remember { mutableLongStateOf(amountCents) }
    val movingUp = amountCents >= previousCents
    SideEffect {
        previousCents = amountCents
    }

    val adaptiveFontSize = when {
        digits.length <= 6 -> baseStyle.fontSize
        digits.length <= 8 -> 41.sp
        digits.length <= 10 -> 35.sp
        else -> 30.sp
    }
    val resolvedStyle = baseStyle.copy(
        fontSize = adaptiveFontSize,
        lineHeight = (adaptiveFontSize.value + 4f).sp,
        color = textColor
    )

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Bottom
    ) {
        Text(
            text = if (isNegative) "-${currency.symbol}" else currency.symbol,
            style = prefixStyle,
            color = prefixColor,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.alignByBaseline()
        )
        Spacer(modifier = Modifier.width(if (currency.spaceAfterSymbol) 6.dp else 3.dp))

        if (config.reducedMotion) {
            Text(
                text = digits,
                style = resolvedStyle,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.alignByBaseline()
            )
        } else {
            Row(modifier = Modifier.alignByBaseline()) {
                digits.forEachIndexed { index, ch ->
                    val reverseIndex = digits.length - 1 - index
                    AnimatedContent(
                        targetState = ch,
                        transitionSpec = {
                            val enterOffset = { fullHeight: Int ->
                                if (movingUp) fullHeight / 2 else -fullHeight / 2
                            }
                            val exitOffset = { fullHeight: Int ->
                                if (movingUp) -fullHeight / 2 else fullHeight / 2
                            }
                            (slideInVertically(
                                animationSpec = FolioMotionTokens.spatialSnappy(config),
                                initialOffsetY = enterOffset
                            ) + fadeIn(FolioMotionTokens.effectsFast(config)))
                                .togetherWith(
                                    slideOutVertically(
                                        animationSpec = FolioMotionTokens.spatialSnappy(config),
                                        targetOffsetY = exitOffset
                                    ) + fadeOut(FolioMotionTokens.effectsFast(config))
                                )
                        },
                        label = "digit_$reverseIndex"
                    ) { charToDraw ->
                        Text(
                            text = charToDraw.toString(),
                            style = resolvedStyle,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

private val NonUniformStaggerDelaysMs = longArrayOf(0L, 35L, 62L, 82L, 96L)

class FolioEntranceScope(
    val mountTimeMs: Long,
    var hasCompletedInitialVisit: Boolean = false,
    val revealedKeys: MutableSet<Any> = mutableSetOf()
) {
    fun isInitialWindow(isInspection: Boolean): Boolean {
        if (hasCompletedInitialVisit) return false
        if (isInspection) return true
        return (SystemClock.uptimeMillis() - mountTimeMs) < 320L
    }
}

class FolioEntranceSession {
    private val scopes = mutableMapOf<Any, FolioEntranceScope>()

    fun acquire(scopeKey: Any, nowMs: Long): FolioEntranceScope {
        return scopes.getOrPut(scopeKey) {
            FolioEntranceScope(mountTimeMs = nowMs)
        }
    }
}

val LocalFolioEntranceSession = staticCompositionLocalOf { FolioEntranceSession() }
val LocalFolioEntranceScope = staticCompositionLocalOf<FolioEntranceScope?> { null }

@Composable
fun ProvideFolioEntranceScope(
    scopeKey: Any = Unit,
    content: @Composable () -> Unit
) {
    val isInspection = LocalInspectionMode.current
    val session = LocalFolioEntranceSession.current
    val scope = remember(session, scopeKey) {
        val now = if (isInspection) 0L else SystemClock.uptimeMillis()
        session.acquire(scopeKey = scopeKey, nowMs = now)
    }
    DisposableEffect(scope) {
        onDispose {
            scope.hasCompletedInitialVisit = true
        }
    }
    CompositionLocalProvider(LocalFolioEntranceScope provides scope, content = content)
}

@Composable
fun rememberShouldSkipInitialSweep(): Boolean {
    val config = LocalFolioMotionConfig.current
    val scope = LocalFolioEntranceScope.current
    val isInspection = LocalInspectionMode.current
    return remember(scope, config.reducedMotion) {
        config.reducedMotion || (scope != null && !scope.isInitialWindow(isInspection))
    }
}

/**
 * Staggered spring slide-up + fade entrance for initial screen mount (played once per
 * screen/month scope per session), switching to instant zero-delay entrance for items
 * revealed while scrolling or revisiting tabs.
 */
@Composable
fun FolioStaggeredEntrance(
    index: Int,
    itemKey: Any? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val config = LocalFolioMotionConfig.current
    val scope = LocalFolioEntranceScope.current
    val isInspection = LocalInspectionMode.current

    val alreadyRevealed = scope != null && (
        scope.hasCompletedInitialVisit ||
            (itemKey != null && itemKey in scope.revealedKeys)
        )
    val isInitialMount = remember(scope) {
        scope?.isInitialWindow(isInspection) ?: true
    }

    val startValue = when {
        config.reducedMotion || alreadyRevealed -> 1f
        isInitialMount -> 0f
        else -> 0.35f
    }
    val progress = remember { Animatable(startValue) }

    LaunchedEffect(config.reducedMotion, itemKey) {
        if (scope != null && itemKey != null) {
            scope.revealedKeys.add(itemKey)
        }
        if (config.reducedMotion || alreadyRevealed) {
            if (progress.value < 1f) progress.snapTo(1f)
        } else if (progress.value < 1f) {
            if (isInitialMount) {
                val delayMs = NonUniformStaggerDelaysMs[index.coerceIn(0, NonUniformStaggerDelaysMs.lastIndex)]
                if (delayMs > 0L) delay(delayMs)
                launch {
                    progress.animateTo(1f, FolioMotionTokens.spatialExpressive(config))
                }
            } else {
                launch {
                    progress.animateTo(1f, FolioMotionTokens.spatialSnappy(config))
                }
            }
        }
    }

    Box(
        modifier = modifier.graphicsLayer {
            val p = progress.value
            if (config.reducedMotion || p >= 0.999f) {
                alpha = 1f
                translationY = 0f
            } else if (isInitialMount) {
                alpha = p.coerceIn(0f, 1f)
                translationY = (1f - p) * 14.dp.toPx()
            } else {
                // Keep scrolled items opaque to avoid offscreen alpha layer allocations during 120Hz flings.
                alpha = 1f
                translationY = (1f - p) * 8.dp.toPx()
            }
        }
    ) {
        content()
    }
}

/**
 * Expressive organic polygon badge rendered directly without non-convex outline clipping.
 * Non-interactive callers draw from a shared cached polygon Path with zero animations.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FolioMorphingPolygonBadge(
    icon: ImageVector,
    contentDescription: String?,
    restShape: FolioPolygonKind,
    activeShape: FolioPolygonKind = FolioPolygonKind.CIRCLE,
    isMorphed: Boolean = false,
    containerColor: Color,
    contentColor: Color,
    size: Dp = 48.dp,
    iconSize: Dp = 22.dp,
    modifier: Modifier = Modifier,
    interactive: Boolean = false
) {
    if (!interactive) {
        val shapeKind = if (isMorphed) activeShape else restShape
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .size(size)
                .drawWithCache {
                    val cachedPath = if (shapeKind == FolioPolygonKind.CIRCLE) {
                        null
                    } else {
                        FolioPolygonPathCache.scaledPath(
                            kind = shapeKind,
                            width = this.size.width,
                            height = this.size.height
                        )
                    }
                    onDrawBehind {
                        if (cachedPath == null) {
                            drawCircle(color = containerColor)
                        } else {
                            drawPath(path = cachedPath, color = containerColor)
                        }
                    }
                }
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = contentColor,
                modifier = Modifier.size(iconSize)
            )
        }
        return
    }

    val config = LocalFolioMotionConfig.current
    val morph = remember(restShape, activeShape) {
        Morph(restShape.toRoundedPolygon(), activeShape.toRoundedPolygon())
    }
    val reusablePath = remember { Path() }
    val reusableMatrix = remember { Matrix() }

    val progress by animateFloatAsState(
        targetValue = if (isMorphed) 1f else 0f,
        animationSpec = FolioMotionTokens.spatialBouncy(config),
        label = "polygonMorph"
    )
    val animatedContainer by animateColorAsState(
        targetValue = containerColor,
        animationSpec = FolioMotionTokens.effectsDefault(config),
        label = "polygonBadgeBg"
    )
    val animatedContent by animateColorAsState(
        targetValue = contentColor,
        animationSpec = FolioMotionTokens.effectsDefault(config),
        label = "polygonBadgeFg"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .drawBehind {
                val p = progress.coerceIn(0f, 1f)
                when {
                    p <= 0.005f && restShape == FolioPolygonKind.CIRCLE -> {
                        drawCircle(color = animatedContainer)
                    }
                    p <= 0.005f -> {
                        val path = FolioPolygonPathCache.scaledPath(
                            kind = restShape,
                            width = this.size.width,
                            height = this.size.height,
                            outPath = reusablePath
                        )
                        drawPath(path = path, color = animatedContainer)
                    }
                    p >= 0.995f && activeShape == FolioPolygonKind.CIRCLE -> {
                        drawCircle(color = animatedContainer)
                    }
                    p >= 0.995f -> {
                        val path = FolioPolygonPathCache.scaledPath(
                            kind = activeShape,
                            width = this.size.width,
                            height = this.size.height,
                            outPath = reusablePath
                        )
                        drawPath(path = path, color = animatedContainer)
                    }
                    else -> {
                        reusablePath.rewind()
                        morph.toPath(progress = p, path = reusablePath)
                        reusableMatrix.reset()
                        reusableMatrix.scale(this.size.width, this.size.height)
                        reusablePath.transform(reusableMatrix)
                        drawPath(path = reusablePath, color = animatedContainer)
                    }
                }
            }
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = animatedContent,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Draw-only spring-animated pill progress bar (zero relayout or child Box clipping).
 */
@Composable
fun FolioAnimatedProgressBar(
    progress: Float,
    indicatorColor: Color,
    trackColor: Color,
    modifier: Modifier = Modifier,
    height: Dp = 10.dp
) {
    val config = LocalFolioMotionConfig.current
    val target = progress.coerceIn(0f, 1f)
    val skipInitialSweep = rememberShouldSkipInitialSweep()

    val animatedFill = remember {
        Animatable(if (skipInitialSweep) target else 0f)
    }

    LaunchedEffect(target, config.reducedMotion) {
        if (config.reducedMotion) {
            animatedFill.snapTo(target)
        } else if (animatedFill.value != target) {
            animatedFill.animateTo(
                targetValue = target,
                animationSpec = FolioMotionTokens.spatialGentle(config)
            )
        }
    }

    val animatedColor by animateColorAsState(
        targetValue = indicatorColor,
        animationSpec = FolioMotionTokens.effectsDefault(config),
        label = "progressIndicatorColor"
    )
    val animatedTrack by animateColorAsState(
        targetValue = trackColor,
        animationSpec = FolioMotionTokens.effectsDefault(config),
        label = "progressTrackColor"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        val radius = size.height / 2f
        val corner = CornerRadius(radius, radius)

        drawRoundRect(
            color = animatedTrack,
            cornerRadius = corner
        )

        val fraction = animatedFill.value.coerceIn(0f, 1f)
        if (fraction > 0f) {
            val fillWidth = (size.width * fraction)
                .coerceAtLeast(size.height)
                .coerceAtMost(size.width)
            drawRoundRect(
                color = animatedColor,
                size = Size(fillWidth, size.height),
                cornerRadius = corner
            )
        }
    }
}
