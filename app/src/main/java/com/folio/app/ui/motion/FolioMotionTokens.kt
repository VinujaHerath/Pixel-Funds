package com.folio.app.ui.motion

import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode

@Immutable
data class FolioMotionConfig(
    val reducedMotion: Boolean = false
)

val LocalFolioMotionConfig = staticCompositionLocalOf { FolioMotionConfig() }

object FolioMotionTokens {

    fun <T> spatialSnappy(
        config: FolioMotionConfig,
        visibilityThreshold: T? = null
    ): FiniteAnimationSpec<T> {
        if (config.reducedMotion) {
            return tween(durationMillis = 90, easing = FastOutSlowInEasing)
        }
        return spring(
            dampingRatio = 0.96f,
            stiffness = 900f,
            visibilityThreshold = visibilityThreshold
        )
    }

    fun <T> spatialExpressive(
        config: FolioMotionConfig,
        visibilityThreshold: T? = null
    ): FiniteAnimationSpec<T> {
        if (config.reducedMotion) {
            return tween(durationMillis = 120, easing = FastOutSlowInEasing)
        }
        return spring(
            dampingRatio = 0.94f,
            stiffness = 480f,
            visibilityThreshold = visibilityThreshold
        )
    }

    fun <T> spatialBouncy(
        config: FolioMotionConfig,
        visibilityThreshold: T? = null
    ): FiniteAnimationSpec<T> {
        if (config.reducedMotion) {
            return tween(durationMillis = 110, easing = FastOutSlowInEasing)
        }
        return spring(
            dampingRatio = 0.74f,
            stiffness = 520f,
            visibilityThreshold = visibilityThreshold
        )
    }

    fun <T> spatialGentle(
        config: FolioMotionConfig,
        visibilityThreshold: T? = null
    ): FiniteAnimationSpec<T> {
        if (config.reducedMotion) {
            return tween(durationMillis = 140, easing = FastOutSlowInEasing)
        }
        return spring(
            dampingRatio = 0.96f,
            stiffness = 300f,
            visibilityThreshold = visibilityThreshold
        )
    }

    fun spatialBounds(config: FolioMotionConfig): FiniteAnimationSpec<Rect> {
        if (config.reducedMotion) {
            return tween(durationMillis = 120, easing = FastOutSlowInEasing)
        }
        return spring(
            dampingRatio = 0.94f,
            stiffness = 460f
        )
    }

    fun <T> effectsFast(
        config: FolioMotionConfig,
        easing: Easing = FastOutSlowInEasing
    ): FiniteAnimationSpec<T> = tween(
        durationMillis = if (config.reducedMotion) 80 else 160,
        easing = easing
    )

    fun <T> effectsDefault(
        config: FolioMotionConfig,
        easing: Easing = FastOutSlowInEasing
    ): FiniteAnimationSpec<T> = tween(
        durationMillis = if (config.reducedMotion) 110 else 260,
        easing = easing
    )

    fun <T> effectsSlow(
        config: FolioMotionConfig,
        easing: Easing = FastOutSlowInEasing
    ): FiniteAnimationSpec<T> = tween(
        durationMillis = if (config.reducedMotion) 140 else 380,
        easing = easing
    )

    fun <T> pressSpring(config: FolioMotionConfig): FiniteAnimationSpec<T> {
        if (config.reducedMotion) {
            return spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessHigh
            )
        }
        return spring(
            dampingRatio = 0.95f,
            stiffness = 1150f
        )
    }
}

@Composable
fun ProvideFolioMotion(
    reducedMotionOverride: Boolean? = null,
    content: @Composable () -> Unit
) {
    val systemReduced = rememberSystemReducedMotion(reducedMotionOverride)
    val config = remember(systemReduced) {
        FolioMotionConfig(reducedMotion = systemReduced)
    }
    val entranceSession = remember { FolioEntranceSession() }
    CompositionLocalProvider(
        LocalFolioMotionConfig provides config,
        LocalFolioEntranceSession provides entranceSession,
        content = content
    )
}

@Composable
private fun rememberSystemReducedMotion(override: Boolean?): Boolean {
    if (override != null) return override
    if (LocalInspectionMode.current) return false

    val context = LocalContext.current
    var reduced by remember(context) {
        mutableStateOf(readAnimatorReduced(context))
    }

    DisposableEffect(context) {
        val resolver = context.contentResolver
        val uri = Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE)
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                reduced = readAnimatorReduced(context)
            }
        }
        runCatching {
            if (uri != null) {
                resolver.registerContentObserver(uri, false, observer)
            }
        }
        reduced = readAnimatorReduced(context)
        onDispose {
            runCatching { resolver.unregisterContentObserver(observer) }
        }
    }

    return reduced
}

private fun readAnimatorReduced(context: Context): Boolean {
    val scale = runCatching {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1.0f
        )
    }.getOrDefault(1.0f)
    return scale <= 0f
}

@Composable
fun animateFolioColorScheme(
    target: ColorScheme,
    config: FolioMotionConfig
): ColorScheme {
    val spec = FolioMotionTokens.effectsDefault<Color>(config)
    val primary by animateColorAsState(target.primary, spec, label = "f_primary")
    val onPrimary by animateColorAsState(target.onPrimary, spec, label = "f_onPrimary")
    val primaryContainer by animateColorAsState(target.primaryContainer, spec, label = "f_primaryContainer")
    val onPrimaryContainer by animateColorAsState(target.onPrimaryContainer, spec, label = "f_onPrimaryContainer")
    val inversePrimary by animateColorAsState(target.inversePrimary, spec, label = "f_inversePrimary")
    val secondary by animateColorAsState(target.secondary, spec, label = "f_secondary")
    val onSecondary by animateColorAsState(target.onSecondary, spec, label = "f_onSecondary")
    val secondaryContainer by animateColorAsState(target.secondaryContainer, spec, label = "f_secondaryContainer")
    val onSecondaryContainer by animateColorAsState(target.onSecondaryContainer, spec, label = "f_onSecondaryContainer")
    val tertiary by animateColorAsState(target.tertiary, spec, label = "f_tertiary")
    val onTertiary by animateColorAsState(target.onTertiary, spec, label = "f_onTertiary")
    val tertiaryContainer by animateColorAsState(target.tertiaryContainer, spec, label = "f_tertiaryContainer")
    val onTertiaryContainer by animateColorAsState(target.onTertiaryContainer, spec, label = "f_onTertiaryContainer")
    val background by animateColorAsState(target.background, spec, label = "f_background")
    val onBackground by animateColorAsState(target.onBackground, spec, label = "f_onBackground")
    val surface by animateColorAsState(target.surface, spec, label = "f_surface")
    val onSurface by animateColorAsState(target.onSurface, spec, label = "f_onSurface")
    val surfaceVariant by animateColorAsState(target.surfaceVariant, spec, label = "f_surfaceVariant")
    val onSurfaceVariant by animateColorAsState(target.onSurfaceVariant, spec, label = "f_onSurfaceVariant")
    val surfaceTint by animateColorAsState(target.surfaceTint, spec, label = "f_surfaceTint")
    val inverseSurface by animateColorAsState(target.inverseSurface, spec, label = "f_inverseSurface")
    val inverseOnSurface by animateColorAsState(target.inverseOnSurface, spec, label = "f_inverseOnSurface")
    val error by animateColorAsState(target.error, spec, label = "f_error")
    val onError by animateColorAsState(target.onError, spec, label = "f_onError")
    val errorContainer by animateColorAsState(target.errorContainer, spec, label = "f_errorContainer")
    val onErrorContainer by animateColorAsState(target.onErrorContainer, spec, label = "f_onErrorContainer")
    val outline by animateColorAsState(target.outline, spec, label = "f_outline")
    val outlineVariant by animateColorAsState(target.outlineVariant, spec, label = "f_outlineVariant")
    val scrim by animateColorAsState(target.scrim, spec, label = "f_scrim")
    val surfaceBright by animateColorAsState(target.surfaceBright, spec, label = "f_surfaceBright")
    val surfaceDim by animateColorAsState(target.surfaceDim, spec, label = "f_surfaceDim")
    val surfaceContainer by animateColorAsState(target.surfaceContainer, spec, label = "f_surfaceContainer")
    val surfaceContainerHigh by animateColorAsState(target.surfaceContainerHigh, spec, label = "f_surfaceContainerHigh")
    val surfaceContainerHighest by animateColorAsState(target.surfaceContainerHighest, spec, label = "f_surfaceContainerHighest")
    val surfaceContainerLow by animateColorAsState(target.surfaceContainerLow, spec, label = "f_surfaceContainerLow")
    val surfaceContainerLowest by animateColorAsState(target.surfaceContainerLowest, spec, label = "f_surfaceContainerLowest")

    return target.copy(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        inversePrimary = inversePrimary,
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = tertiary,
        onTertiary = onTertiary,
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = onTertiaryContainer,
        background = background,
        onBackground = onBackground,
        surface = surface,
        onSurface = onSurface,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = onSurfaceVariant,
        surfaceTint = surfaceTint,
        inverseSurface = inverseSurface,
        inverseOnSurface = inverseOnSurface,
        error = error,
        onError = onError,
        errorContainer = errorContainer,
        onErrorContainer = onErrorContainer,
        outline = outline,
        outlineVariant = outlineVariant,
        scrim = scrim,
        surfaceBright = surfaceBright,
        surfaceDim = surfaceDim,
        surfaceContainer = surfaceContainer,
        surfaceContainerHigh = surfaceContainerHigh,
        surfaceContainerHighest = surfaceContainerHighest,
        surfaceContainerLow = surfaceContainerLow,
        surfaceContainerLowest = surfaceContainerLowest
    )
}
