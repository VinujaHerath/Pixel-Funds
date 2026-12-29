package com.folio.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.folio.app.R
import com.folio.app.ui.motion.FolioHaptics
import com.folio.app.ui.motion.FolioMotionTokens
import com.folio.app.ui.motion.LocalFolioMotionConfig
import com.folio.app.ui.motion.folioPressable

/**
 * Quiet, borderless single-row header shared across all root tabs.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AppTabHeader(
    title: String,
    monthDisplay: String,
    canGoPrevious: Boolean,
    canGoNext: Boolean,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onOpenMonthPicker: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    extraAction: (@Composable () -> Unit)? = null
) {
    val config = LocalFolioMotionConfig.current
    val view = LocalView.current
    val cdPrev = stringResource(R.string.cd_previous_month)
    val cdNext = stringResource(R.string.cd_next_month)
    val cdSettings = stringResource(R.string.cd_open_settings)
    val cdMonthPicker = stringResource(R.string.cd_open_month_picker)
    val monthInteraction = remember { MutableInteractionSource() }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (extraAction != null) {
                extraAction()
            }

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            FolioHaptics.tap(view)
                            onPreviousMonth()
                        },
                        enabled = canGoPrevious,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = cdPrev,
                            tint = if (canGoPrevious) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                            },
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .heightIn(min = 34.dp)
                            .folioPressable(monthInteraction, pressedScale = 0.96f)
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = monthInteraction,
                                indication = null,
                                role = Role.Button,
                                onClick = {
                                    FolioHaptics.tap(view)
                                    onOpenMonthPicker()
                                }
                            )
                            .padding(horizontal = 6.dp)
                            .semantics { contentDescription = cdMonthPicker }
                    ) {
                        AnimatedContent(
                            targetState = monthDisplay,
                            transitionSpec = {
                                fadeIn(FolioMotionTokens.effectsFast(config))
                                    .togetherWith(fadeOut(FolioMotionTokens.effectsFast(config)))
                            },
                            label = "appMonthTitle"
                        ) { monthLabel ->
                            Text(
                                text = monthLabel,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            FolioHaptics.tap(view)
                            onNextMonth()
                        },
                        enabled = canGoNext,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = cdNext,
                            tint = if (canGoNext) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                            },
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            IconButton(
                onClick = {
                    FolioHaptics.tap(view)
                    onOpenSettings()
                },
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = cdSettings,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
    }
}
