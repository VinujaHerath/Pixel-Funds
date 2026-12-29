package com.folio.app.ui.expense

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.folio.app.ui.dashboard.FolioBannerFeedback
import com.folio.app.ui.motion.FolioHaptics
import com.folio.app.ui.motion.FolioMotionTokens
import com.folio.app.ui.motion.LocalFolioMotionConfig
import kotlinx.coroutines.delay

@Composable
fun ExpenseAddedBanner(
    feedback: FolioBannerFeedback?,
    onUndo: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val config = LocalFolioMotionConfig.current
    val view = LocalView.current

    var displayedFeedback by remember { mutableStateOf(feedback) }
    if (feedback != null) {
        displayedFeedback = feedback
    }

    LaunchedEffect(feedback?.id) {
        if (feedback != null) {
            delay(4_000L)
            onDismiss()
        }
    }

    AnimatedVisibility(
        visible = feedback != null,
        enter = if (config.reducedMotion) {
            fadeIn(FolioMotionTokens.effectsFast(config))
        } else {
            slideInVertically(
                animationSpec = FolioMotionTokens.spatialExpressive(config),
                initialOffsetY = { it }
            ) + fadeIn(FolioMotionTokens.effectsFast(config))
        },
        exit = if (config.reducedMotion) {
            fadeOut(FolioMotionTokens.effectsFast(config))
        } else {
            slideOutVertically(
                animationSpec = FolioMotionTokens.spatialSnappy(config),
                targetOffsetY = { it }
            ) + fadeOut(FolioMotionTokens.effectsFast(config))
        },
        modifier = modifier
    ) {
        val item = displayedFeedback
        if (item != null) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.inverseSurface,
                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                shadowElevation = 6.dp,
                tonalElevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { liveRegion = LiveRegionMode.Polite }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = 16.dp,
                            end = if (item.undoAction != null) 8.dp else 16.dp,
                            top = if (item.undoAction != null) 6.dp else 12.dp,
                            bottom = if (item.undoAction != null) 6.dp else 12.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.inversePrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = item.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.inverseOnSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (item.undoAction != null) {
                        TextButton(
                            onClick = {
                                FolioHaptics.tap(view)
                                onUndo()
                            },
                            shape = CircleShape
                        ) {
                            Text(
                                text = "Undo",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.inversePrimary
                            )
                        }
                    }
                }
            }
        }
    }
}
