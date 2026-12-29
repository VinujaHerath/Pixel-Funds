package com.folio.app.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.folio.app.BuildConfig
import com.folio.app.R
import com.folio.app.domain.LkrFormatter
import com.folio.app.domain.pluralizeCount
import com.folio.app.ui.dashboard.DashboardUiState
import com.folio.app.ui.motion.FolioHaptics
import com.folio.app.ui.motion.FolioMorphingPolygonBadge
import com.folio.app.ui.motion.FolioMotionTokens
import com.folio.app.ui.motion.LocalFolioMotionConfig
import com.folio.app.ui.motion.folioPressable
import com.folio.app.ui.theme.FolioNumericStyles
import com.folio.app.ui.theme.FolioPolygonKind
import com.folio.app.ui.theme.FolioTheme
import com.folio.app.ui.theme.FolioThemeMode

private const val SUPPORT_EMAIL = "herathvinuja@gmail.com"

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsScreen(
    uiState: DashboardUiState,
    onBack: () -> Unit,
    onSelectThemeMode: (FolioThemeMode) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleReducedMotion: (Boolean) -> Unit,
    onOpenCurrencyPicker: () -> Unit,
    onEditMonthlyBudget: () -> Unit,
    onOpenBudgets: () -> Unit,
    onSelectWarningThreshold: (Int) -> Unit,
    onToggleSampleData: (Boolean) -> Unit,
    onClearAllData: () -> Unit,
    onOpenTutorial: () -> Unit,
    onReplayOnboarding: () -> Unit,
    onBuildExportBackupJson: () -> String,
    onImportFileBytes: (bytes: ByteArray, fileName: String?) -> Unit = { _, _ -> },
    onAddWalletAccount: () -> Unit = {},
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(enabled = true) {
        onBack()
    }

    val config = LocalFolioMotionConfig.current
    val context = LocalContext.current
    val view = LocalView.current
    val semantic = FolioTheme.semantic

    val importDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val fileName = runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
            }.getOrNull()
            val bytes = runCatching {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }.getOrNull()
            if (bytes != null) {
                onImportFileBytes(bytes, fileName)
            } else {
                onShowMessage("Could not read the selected file")
            }
        }
    }

    var confirmRemoveSample by remember { mutableStateOf(false) }
    var confirmClearAll by remember { mutableStateOf(false) }

    val totalEntriesAllMonths = remember(uiState.allSnapshots) {
        uiState.allSnapshots.sumOf { it.totalTransactionCount }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = 12.dp,
            bottom = 48.dp
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item(key = "settings_topbar") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalIconButton(
                    onClick = {
                        FolioHaptics.tap(view)
                        onBack()
                    },
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    )
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_navigate_back)
                    )
                }

                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineMediumEmphasized,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // Section 1: Appearance & Experience
        item(key = "settings_appearance") {
            SettingsSection(title = "Appearance & motion") {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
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
                            val selected = mode == uiState.themeMode
                            val interaction = remember { MutableInteractionSource() }
                            Surface(
                                shape = CircleShape,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                border = if (selected) {
                                    BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
                                } else {
                                    null
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .folioPressable(interaction, pressedScale = 0.95f)
                                    .clip(CircleShape)
                                    .clickable(
                                        interactionSource = interaction,
                                        indication = null,
                                        role = Role.RadioButton,
                                        onClick = {
                                            FolioHaptics.tap(view)
                                            onSelectThemeMode(mode)
                                        }
                                    )
                                    .semantics { this.selected = selected }
                            ) {
                                BoxTextCentered(
                                    text = mode.label,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }
                }

                SettingsDivider()

                SettingsSwitchRow(
                    icon = Icons.Rounded.Palette,
                    title = "Material You colors",
                    subtitle = "Match your Pixel wallpaper palette",
                    checked = uiState.dynamicColorEnabled,
                    onCheckedChange = { enabled ->
                        FolioHaptics.tap(view)
                        onToggleDynamicColor(enabled)
                    }
                )

                SettingsDivider()

                SettingsSwitchRow(
                    icon = Icons.Rounded.Vibration,
                    title = "Tactile haptics",
                    subtitle = "Crisp vibration on taps, sliders & saves",
                    checked = uiState.hapticsEnabled,
                    onCheckedChange = { enabled ->
                        onToggleHaptics(enabled)
                        if (enabled) FolioHaptics.tap(view)
                    }
                )

                SettingsDivider()

                SettingsSwitchRow(
                    icon = Icons.Rounded.Animation,
                    title = "Reduce motion",
                    subtitle = "Use quick fades instead of spatial motion",
                    checked = uiState.reducedMotionEnabled,
                    onCheckedChange = { enabled ->
                        FolioHaptics.tap(view)
                        onToggleReducedMotion(enabled)
                    }
                )
            }
        }

        // Section 2: Currency & Budgeting
        item(key = "settings_currency_budget") {
            SettingsSection(title = "Currency & budgets") {
                SettingsActionRow(
                    icon = Icons.Rounded.CurrencyExchange,
                    title = "Currency",
                    subtitle = "${uiState.currency.displayName} (${uiState.currency.code})",
                    trailingBadge = uiState.currency.symbol,
                    onClick = {
                        FolioHaptics.tap(view)
                        onOpenCurrencyPicker()
                    }
                )

                SettingsDivider()

                SettingsActionRow(
                    icon = Icons.Rounded.AccountBalanceWallet,
                    title = "Monthly budget cap",
                    subtitle = "${uiState.snapshot.monthDisplay} · ${LkrFormatter.format(uiState.snapshot.totalBudgetCents)}",
                    onClick = {
                        FolioHaptics.tap(view)
                        onEditMonthlyBudget()
                    }
                )

                SettingsDivider()

                SettingsActionRow(
                    icon = Icons.Rounded.Category,
                    title = "Manage categories",
                    subtitle = pluralizeCount(uiState.snapshot.categories.size, "active category", "active categories"),
                    onClick = {
                        FolioHaptics.tap(view)
                        onBack()
                        onOpenBudgets()
                    }
                )

                SettingsDivider()

                SettingsActionRow(
                    icon = Icons.Rounded.AccountBalanceWallet,
                    title = "Add wallet or account",
                    subtitle = "${pluralizeCount(uiState.accounts.size, "wallet")} tracked (${uiState.accounts.take(2).joinToString(", ") { it.name }.ifEmpty { "None" }})",
                    onClick = {
                        FolioHaptics.tap(view)
                        onAddWalletAccount()
                    }
                )

                SettingsDivider()

                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Budget warning alert",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Shifts status to amber once spent hits",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = semantic.approachingContainer
                        ) {
                            Text(
                                text = "${uiState.warningThresholdPercent}%",
                                style = FolioNumericStyles.microMetric,
                                color = semantic.onApproachingContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(70, 75, 80, 85).forEach { pct ->
                            val selected = pct == uiState.warningThresholdPercent
                            val interaction = remember { MutableInteractionSource() }
                            Surface(
                                shape = CircleShape,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .folioPressable(interaction, pressedScale = 0.95f)
                                    .clip(CircleShape)
                                    .clickable(
                                        interactionSource = interaction,
                                        indication = null,
                                        role = Role.RadioButton,
                                        onClick = {
                                            FolioHaptics.tap(view)
                                            onSelectWarningThreshold(pct)
                                        }
                                    )
                                    .semantics { this.selected = selected }
                            ) {
                                BoxTextCentered(
                                    text = "$pct%",
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Section 3: Demo & Data Management
        item(key = "settings_demo_data") {
            SettingsSection(title = "Demo & data") {
                SettingsSwitchRow(
                    icon = Icons.Rounded.Science,
                    title = "Sample demo data",
                    subtitle = if (uiState.isSampleDataLoaded) {
                        "3 months of sample expenses loaded for demos"
                    } else {
                        "Toggle on anytime to load sample expenses"
                    },
                    checked = uiState.isSampleDataLoaded,
                    onCheckedChange = { wantSample ->
                        if (wantSample) {
                            FolioHaptics.confirm(view)
                            confirmRemoveSample = false
                            onToggleSampleData(true)
                        } else {
                            FolioHaptics.tap(view)
                            confirmRemoveSample = true
                        }
                    }
                )

                AnimatedVisibility(
                    visible = confirmRemoveSample && uiState.isSampleDataLoaded,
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
                        shape = RoundedCornerShape(14.dp),
                        color = semantic.approachingContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Remove sample entries?",
                                style = MaterialTheme.typography.bodyMedium,
                                color = semantic.onApproachingContainer,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { confirmRemoveSample = false }) {
                                Text("Keep", color = semantic.onApproachingContainer)
                            }
                            TextButton(
                                onClick = {
                                    FolioHaptics.warning(view)
                                    confirmRemoveSample = false
                                    onToggleSampleData(false)
                                }
                            ) {
                                Text("Remove", color = semantic.exceeded)
                            }
                        }
                    }
                }

                SettingsDivider()

                SettingsActionRow(
                    icon = Icons.Rounded.CloudDownload,
                    title = "Import CSV or backup ZIP",
                    subtitle = "Migrate from another wallet app (.csv, .pbbackup.zip, .json)",
                    onClick = {
                        FolioHaptics.tap(view)
                        importDocumentLauncher.launch(arrayOf("*/*"))
                    }
                )

                SettingsDivider()

                SettingsActionRow(
                    icon = Icons.Rounded.FileUpload,
                    title = "Export JSON backup",
                    subtitle = "Share or save your ledger data",
                    onClick = {
                        FolioHaptics.tap(view)
                        val json = onBuildExportBackupJson()
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "application/json"
                            putExtra(Intent.EXTRA_SUBJECT, "Pixel Budget App Backup")
                            putExtra(Intent.EXTRA_TEXT, json)
                        }
                        runCatching {
                            context.startActivity(Intent.createChooser(shareIntent, "Export Pixel Budget App backup"))
                        }.onFailure {
                            copyToClipboard(context, "Pixel Budget App backup", json)
                            onShowMessage("Backup copied to clipboard")
                        }
                    }
                )

                SettingsDivider()

                SettingsActionRow(
                    icon = Icons.Rounded.Explore,
                    title = "Replay welcome setup",
                    subtitle = "Re-run setup for currency, theme & sample data",
                    onClick = {
                        FolioHaptics.tap(view)
                        onReplayOnboarding()
                    }
                )

                SettingsDivider()

                SettingsActionRow(
                    icon = Icons.Rounded.DeleteSweep,
                    title = "Start fresh (clear all data)",
                    subtitle = if (confirmClearAll) {
                        "Tap Confirm below to erase all entries"
                    } else {
                        "Reset to an empty ledger for this month"
                    },
                    titleColor = semantic.exceeded,
                    onClick = {
                        FolioHaptics.warning(view)
                        confirmClearAll = !confirmClearAll
                    }
                )

                AnimatedVisibility(
                    visible = confirmClearAll,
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
                        shape = RoundedCornerShape(14.dp),
                        color = semantic.exceededContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Erase all ${pluralizeCount(totalEntriesAllMonths, "entry", "entries")}?",
                                style = MaterialTheme.typography.bodyMedium,
                                color = semantic.onExceededContainer,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { confirmClearAll = false }) {
                                Text("Cancel", color = semantic.onExceededContainer)
                            }
                            TextButton(
                                onClick = {
                                    FolioHaptics.warning(view)
                                    confirmClearAll = false
                                    onClearAllData()
                                }
                            ) {
                                Text("Erase", color = semantic.exceeded)
                            }
                        }
                    }
                }
            }
        }

        // Section 4: Help & Support
        item(key = "settings_help_support") {
            SettingsSection(title = "Help & support") {
                SettingsActionRow(
                    icon = Icons.Rounded.School,
                    title = "App tutorial",
                    subtitle = "Quick guide to budgeting & bills",
                    onClick = {
                        FolioHaptics.tap(view)
                        onOpenTutorial()
                    }
                )

                SettingsDivider()

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        FolioMorphingPolygonBadge(
                            icon = Icons.Rounded.SupportAgent,
                            contentDescription = null,
                            restShape = FolioPolygonKind.COOKIE_6,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            size = 44.dp,
                            iconSize = 20.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Need help or have feedback?",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = SUPPORT_EMAIL,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilledTonalButton(
                            onClick = {
                                FolioHaptics.tap(view)
                                val mailIntent = Intent(Intent.ACTION_SENDTO).apply {
                                    data = Uri.parse("mailto:$SUPPORT_EMAIL")
                                    putExtra(Intent.EXTRA_EMAIL, arrayOf(SUPPORT_EMAIL))
                                    putExtra(Intent.EXTRA_SUBJECT, "Pixel Budget App — Help & Feedback")
                                }
                                runCatching {
                                    context.startActivity(mailIntent)
                                }.onFailure {
                                    copyToClipboard(context, "Support email", SUPPORT_EMAIL)
                                    onShowMessage("No email app found · Copied $SUPPORT_EMAIL")
                                }
                            },
                            shapes = ButtonDefaults.shapes(
                                shape = CircleShape,
                                pressedShape = MaterialTheme.shapes.small
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Email,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Email support",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                FolioHaptics.tap(view)
                                copyToClipboard(context, "Support email", SUPPORT_EMAIL)
                                onShowMessage("Copied $SUPPORT_EMAIL")
                            },
                            shapes = ButtonDefaults.shapes(
                                shape = CircleShape,
                                pressedShape = MaterialTheme.shapes.small
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = stringResource(R.string.cd_copy_email),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Copy email",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }

        // Section 5: Privacy & About
        item(key = "settings_about") {
            SettingsSection(title = "Privacy & about") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FolioMorphingPolygonBadge(
                        icon = Icons.Rounded.Shield,
                        contentDescription = null,
                        restShape = FolioPolygonKind.FLOWER,
                        containerColor = semantic.underBudgetContainer,
                        contentColor = semantic.onUnderBudgetContainer,
                        size = 44.dp,
                        iconSize = 20.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Pixel Budget App · v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${pluralizeCount(uiState.allSnapshots.size, "month")} · ${pluralizeCount(totalEntriesAllMonths, "entry", "entries")} · ${pluralizeCount(uiState.recurringItems.size, "recurring plan")} stored offline",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                content()
            }
        }
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f),
        modifier = Modifier.padding(horizontal = 16.dp)
    )
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Switch,
                onClick = { onCheckedChange(!checked) }
            )
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailingBadge: String? = null,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .folioPressable(interaction, pressedScale = 0.985f)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (titleColor == MaterialTheme.colorScheme.onSurface) {
                MaterialTheme.colorScheme.primary
            } else {
                titleColor
            },
            modifier = Modifier.size(22.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = titleColor
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (trailingBadge != null) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = trailingBadge,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun BoxTextCentered(
    text: String,
    color: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = color
        )
    }
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
}
