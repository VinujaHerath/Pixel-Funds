package com.folio.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.folio.app.R
import com.folio.app.ui.FolioDestination
import com.folio.app.ui.motion.FolioHaptics
import com.folio.app.ui.motion.FolioMotionTokens
import com.folio.app.ui.motion.LocalFolioMotionConfig
import com.folio.app.ui.motion.folioPressable
import com.folio.app.ui.theme.FolioTheme

/**
 * Clean full-width bottom navigation bar blending the Soft Lavender layout with
 * Pixel Material 3 Expressive craft: crisp top hairline border, M3 Expressive tonal
 * active pill indicator behind the active tab icon, and a raised center obsidian `+`
 * button that smoothly shape-morphs from circle to expressive squircle on press/open.
 */
@Composable
fun FolioFloatingNavDock(
    selectedDestination: FolioDestination,
    onSelectDestination: (FolioDestination) -> Unit,
    isSheetOpen: Boolean,
    onFabClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = FolioTheme.semantic
    val view = LocalView.current

    val fabCd = if (selectedDestination == FolioDestination.RECURRING) {
        stringResource(R.string.cd_quick_add_recurring)
    } else {
        stringResource(R.string.cd_quick_add_expense)
    }

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                HorizontalDivider(
                    thickness = 1.dp,
                    color = semantic.cardBorder
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    BottomNavIconSlot(
                        destination = FolioDestination.DASHBOARD,
                        selected = selectedDestination == FolioDestination.DASHBOARD,
                        onClick = {
                            FolioHaptics.tap(view)
                            onSelectDestination(FolioDestination.DASHBOARD)
                        },
                        modifier = Modifier.weight(1f)
                    )

                    BottomNavIconSlot(
                        destination = FolioDestination.TRANSACTIONS,
                        selected = selectedDestination == FolioDestination.TRANSACTIONS,
                        onClick = {
                            FolioHaptics.tap(view)
                            onSelectDestination(FolioDestination.TRANSACTIONS)
                        },
                        modifier = Modifier.weight(1f)
                    )

                    Spacer(modifier = Modifier.width(72.dp))

                    BottomNavIconSlot(
                        destination = FolioDestination.INSIGHTS,
                        selected = selectedDestination == FolioDestination.INSIGHTS,
                        onClick = {
                            FolioHaptics.tap(view)
                            onSelectDestination(FolioDestination.INSIGHTS)
                        },
                        modifier = Modifier.weight(1f)
                    )

                    BottomNavIconSlot(
                        destination = FolioDestination.BUDGETS,
                        selected = selectedDestination == FolioDestination.BUDGETS ||
                            selectedDestination == FolioDestination.RECURRING,
                        onClick = {
                            FolioHaptics.tap(view)
                            onSelectDestination(FolioDestination.BUDGETS)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Raised center `+` button with M3 Expressive circle-to-squircle shape morph
        CenterRaisedAddButton(
            isSheetOpen = isSheetOpen,
            contentDescription = fabCd,
            onClick = {
                FolioHaptics.confirm(view)
                onFabClick()
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .offset(y = (-20).dp)
        )
    }
}

@Composable
private fun BottomNavIconSlot(
    destination: FolioDestination,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val config = LocalFolioMotionConfig.current
    val interactionSource = remember { MutableInteractionSource() }

    val iconTint by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
        },
        animationSpec = FolioMotionTokens.effectsFast(config),
        label = "navIconTint_${destination.route}"
    )

    val pillProgress by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = if (config.reducedMotion) {
            tween(durationMillis = 100)
        } else {
            spring(
                dampingRatio = 0.86f,
                stiffness = 620f
            )
        },
        label = "navExpressivePill_${destination.route}"
    )

    Box(
        modifier = modifier
            .height(54.dp)
            .clip(CircleShape)
            .folioPressable(interactionSource, pressedScale = 0.92f)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = onClick
            )
            .semantics {
                this.selected = selected
                contentDescription = destination.label
            },
        contentAlignment = Alignment.Center
    ) {
        // Material 3 Expressive tonal active capsule expanding smoothly horizontally
        Box(
            modifier = Modifier
                .size(width = 50.dp, height = 34.dp)
                .graphicsLayer {
                    scaleX = 0.45f + 0.55f * pillProgress
                    scaleY = 0.85f + 0.15f * pillProgress
                    alpha = pillProgress
                }
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f))
        )

        Icon(
            imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(23.dp)
        )
    }
}

@Composable
private fun CenterRaisedAddButton(
    isSheetOpen: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val config = LocalFolioMotionConfig.current
    val semantic = FolioTheme.semantic
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    // M3 Expressive shape morph: circle (28dp) -> tactile squircle (16dp) on press or open
    val cornerRadius by animateDpAsState(
        targetValue = when {
            isPressed && !config.reducedMotion -> 15.dp
            isSheetOpen -> 17.dp
            else -> 28.dp
        },
        animationSpec = FolioMotionTokens.spatialExpressive(config),
        label = "centerFabMorphCorner"
    )

    val rotation by animateFloatAsState(
        targetValue = if (isSheetOpen) 45f else 0f,
        animationSpec = if (config.reducedMotion) {
            tween(durationMillis = 120)
        } else {
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = 620f
            )
        },
        label = "centerFabRotate"
    )

    val containerColor by animateColorAsState(
        targetValue = if (isSheetOpen) {
            MaterialTheme.colorScheme.primary
        } else {
            semantic.obsidianSurface
        },
        animationSpec = FolioMotionTokens.effectsFast(config),
        label = "centerFabBg"
    )

    val fabShape = RoundedCornerShape(cornerRadius)

    Surface(
        shape = fabShape,
        color = containerColor,
        shadowElevation = if (semantic.isDark) 6.dp else 10.dp,
        tonalElevation = 0.dp,
        modifier = modifier
            .size(56.dp)
            .folioPressable(interactionSource, pressedScale = 0.92f)
            .clip(fabShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .semantics { this.contentDescription = contentDescription }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                tint = semantic.onObsidian,
                modifier = Modifier
                    .size(26.dp)
                    .graphicsLayer {
                        rotationZ = rotation
                    }
            )
        }
    }
}
