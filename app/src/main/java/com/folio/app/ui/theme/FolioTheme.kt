package com.folio.app.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.folio.app.ui.motion.LocalFolioMotionConfig
import com.folio.app.ui.motion.ProvideFolioMotion
import com.folio.app.ui.motion.animateFolioColorScheme

val LocalFolioSemanticColors = staticCompositionLocalOf<FolioSemanticColors> {
    error("LocalFolioSemanticColors must be provided inside FolioTheme")
}

object FolioTheme {
    val semantic: FolioSemanticColors
        @Composable
        @ReadOnlyComposable
        get() = LocalFolioSemanticColors.current
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FolioTheme(
    themeMode: FolioThemeMode = FolioThemeMode.SYSTEM,
    dynamicColor: Boolean = false,
    reducedMotionOverride: Boolean? = null,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        FolioThemeMode.SYSTEM -> isSystemInDarkTheme()
        FolioThemeMode.LIGHT -> false
        FolioThemeMode.DARK -> true
    }

    val context = LocalContext.current
    val targetScheme = remember(darkTheme, dynamicColor, context) {
        if (dynamicColor) {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        } else {
            buildFolioExpressiveColorScheme(darkTheme = darkTheme)
        }
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            view.isForceDarkAllowed = false
            view.rootView.isForceDarkAllowed = false
            context.findActivity()?.window?.let { window ->
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    ProvideFolioMotion(reducedMotionOverride = reducedMotionOverride) {
        val motionConfig = LocalFolioMotionConfig.current
        val animatedScheme = animateFolioColorScheme(target = targetScheme, config = motionConfig)
        val semanticColors = remember(darkTheme, dynamicColor, targetScheme) {
            buildFolioSemanticColors(
                darkTheme = darkTheme,
                colorScheme = targetScheme,
                dynamicColor = dynamicColor
            )
        }

        CompositionLocalProvider(LocalFolioSemanticColors provides semanticColors) {
            MaterialExpressiveTheme(
                colorScheme = animatedScheme,
                shapes = FolioShapes,
                typography = FolioTypography,
                motionScheme = MotionScheme.expressive(),
                content = content
            )
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
