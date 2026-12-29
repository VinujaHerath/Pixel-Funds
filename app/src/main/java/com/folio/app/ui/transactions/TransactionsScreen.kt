package com.folio.app.ui.transactions

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.folio.app.R
import com.folio.app.domain.BudgetCategory
import com.folio.app.domain.ExpenseTransaction
import com.folio.app.domain.LkrFormatter
import com.folio.app.domain.MonthlyBudgetSnapshot
import com.folio.app.domain.TransactionType
import com.folio.app.domain.TransactionWithCategory
import com.folio.app.domain.WalletAccount
import com.folio.app.domain.filterAndGroupTransactions
import com.folio.app.ui.components.AppTabHeader
import com.folio.app.ui.components.toImageVector
import com.folio.app.ui.motion.FolioHaptics
import com.folio.app.ui.motion.FolioMorphingPolygonBadge
import com.folio.app.ui.motion.FolioMotionTokens
import com.folio.app.ui.motion.FolioStaggeredEntrance
import com.folio.app.ui.motion.LocalFolioMotionConfig
import com.folio.app.ui.motion.ProvideFolioEntranceScope
import com.folio.app.ui.motion.folioPressable
import com.folio.app.ui.theme.FolioDisplayFontFamily
import com.folio.app.ui.theme.FolioNumericStyles
import com.folio.app.ui.theme.FolioTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

private val GroupHeaderFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEE, d MMM", Locale.US)

private val SingleRowShape = RoundedCornerShape(18.dp)
private val FirstRowShape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
private val MiddleRowShape = RoundedCornerShape(6.dp)
private val LastRowShape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 18.dp, bottomEnd = 18.dp)

@Composable
fun TransactionsScreen(
    snapshot: MonthlyBudgetSnapshot,
    accounts: List<WalletAccount> = emptyList(),
    canGoPrevious: Boolean,
    canGoNext: Boolean,
    initialCategoryFilter: String?,
    onConsumeCategoryFilter: () -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onOpenMonthPicker: () -> Unit,
    onEditTransaction: (categoryId: String, tx: ExpenseTransaction) -> Unit,
    onDeleteTransaction: (categoryId: String, transactionId: String) -> Unit,
    onAddExpense: (categoryId: String?) -> Unit,
    onOpenSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val semantic = FolioTheme.semantic
    val view = LocalView.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryId by remember(snapshot.yearMonth) { mutableStateOf<String?>(null) }
    var selectedTypeFilter by remember(snapshot.yearMonth) { mutableStateOf<TransactionType?>(null) }
    val accountNamesById = remember(accounts) { accounts.associate { it.id to it.name } }

    LaunchedEffect(initialCategoryFilter) {
        if (initialCategoryFilter != null) {
            selectedCategoryId = initialCategoryFilter
            onConsumeCategoryFilter()
        }
    }

    val grouped = remember(snapshot, searchQuery, selectedCategoryId, selectedTypeFilter) {
        filterAndGroupTransactions(
            snapshot = snapshot,
            query = searchQuery,
            categoryId = selectedCategoryId,
            typeFilter = selectedTypeFilter
        )
    }

    val filteredTotalCents = remember(grouped) {
        grouped.sumOf { it.totalCents }
    }

    ProvideFolioEntranceScope(scopeKey = "activity_${snapshot.yearMonth}") {
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
                .statusBarsPadding(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 12.dp,
                bottom = 112.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "activity_header", contentType = "header") {
                FolioStaggeredEntrance(index = 0, itemKey = "activity_header") {
                    AppTabHeader(
                        title = "Transactions",
                        monthDisplay = snapshot.shortMonthDisplay,
                        canGoPrevious = canGoPrevious,
                        canGoNext = canGoNext,
                        onPreviousMonth = onPreviousMonth,
                        onNextMonth = onNextMonth,
                        onOpenMonthPicker = onOpenMonthPicker,
                        onOpenSettings = onOpenSettings
                    )
                }
            }

            item(key = "activity_search", contentType = "search") {
                FolioStaggeredEntrance(index = 1, itemKey = "activity_search") {
                    TransactionsSearchBar(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        onClear = { searchQuery = "" }
                    )
                }
            }

            item(key = "activity_chips", contentType = "chips") {
                FolioStaggeredEntrance(index = 2, itemKey = "activity_chips") {
                    TransactionsCategoryFilterRow(
                        categories = snapshot.categories,
                        selectedCategoryId = selectedCategoryId,
                        selectedTypeFilter = selectedTypeFilter,
                        onSelectType = { type ->
                            FolioHaptics.tap(view)
                            selectedTypeFilter = type
                        },
                        onSelectCategory = { catId ->
                            FolioHaptics.tap(view)
                            selectedCategoryId = if (selectedCategoryId == catId) null else catId
                        }
                    )
                }
            }

            // Soft Lavender Summary Banner (Docsiv Screen 3)
            item(key = "activity_summary", contentType = "summary") {
                FolioStaggeredEntrance(index = 3, itemKey = "activity_summary") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = semantic.lavenderCardBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = if (selectedCategoryId != null || searchQuery.isNotBlank()) {
                                        "Filtered spend"
                                    } else {
                                        "Spent in ${snapshot.shortMonthDisplay}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = LkrFormatter.format(filteredTotalCents),
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontFamily = FolioDisplayFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum, lnum"
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }

                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = if (snapshot.remainingCents >= 0L) "Left in budget" else "Over budget",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = LkrFormatter.formatCompact(abs(snapshot.remainingCents)),
                                    style = FolioNumericStyles.cardAmount.copy(fontWeight = FontWeight.Bold),
                                    color = if (snapshot.remainingCents >= 0L) {
                                        semantic.underBudget
                                    } else {
                                        semantic.exceeded
                                    },
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            if (grouped.isEmpty()) {
                item(key = "activity_empty", contentType = "empty") {
                    TransactionsEmptyCard(
                        hasFilter = searchQuery.isNotBlank() || selectedCategoryId != null,
                        onClearFilter = {
                            searchQuery = ""
                            selectedCategoryId = null
                        },
                        onAddExpense = { onAddExpense(selectedCategoryId) }
                    )
                }
            } else {
                grouped.forEach { dayGroup ->
                    item(key = "day_header_${dayGroup.date}", contentType = "day_header") {
                        DayGroupHeader(
                            date = dayGroup.date,
                            dayTotalCents = dayGroup.totalCents,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }

                    itemsIndexed(
                        items = dayGroup.items,
                        key = { _, item -> "tx_${item.transaction.id}" },
                        contentType = { _, _ -> "tx_row" }
                    ) { index, item ->
                        val shape = when {
                            dayGroup.items.size == 1 -> SingleRowShape
                            index == 0 -> FirstRowShape
                            index == dayGroup.items.lastIndex -> LastRowShape
                            else -> MiddleRowShape
                        }

                        SwipeableTransactionRow(
                            item = item,
                            accountNamesById = accountNamesById,
                            shape = shape,
                            onEdit = { onEditTransaction(item.category.id, item.transaction) },
                            onDelete = { onDeleteTransaction(item.category.id, item.transaction.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TransactionsSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit
) {
    val keyboard = LocalSoftwareKeyboardController.current
    val semantic = FolioTheme.semantic

    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, semantic.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(19.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = "Search shops, notes or amounts",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = onClear,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_clear_search),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TransactionsCategoryFilterRow(
    categories: List<BudgetCategory>,
    selectedCategoryId: String?,
    selectedTypeFilter: TransactionType?,
    onSelectType: (TransactionType?) -> Unit,
    onSelectCategory: (String?) -> Unit
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item(key = "filter_all") {
            CategoryFilterPill(
                label = "All",
                selected = selectedCategoryId == null && selectedTypeFilter == null,
                onClick = {
                    onSelectType(null)
                    onSelectCategory(null)
                }
            )
        }
        item(key = "filter_type_expense") {
            CategoryFilterPill(
                label = "Expenses",
                selected = selectedTypeFilter == TransactionType.EXPENSE,
                onClick = {
                    onSelectType(if (selectedTypeFilter == TransactionType.EXPENSE) null else TransactionType.EXPENSE)
                }
            )
        }
        item(key = "filter_type_income") {
            CategoryFilterPill(
                label = "Income",
                selected = selectedTypeFilter == TransactionType.INCOME,
                onClick = {
                    onSelectType(if (selectedTypeFilter == TransactionType.INCOME) null else TransactionType.INCOME)
                }
            )
        }
        item(key = "filter_type_transfer") {
            CategoryFilterPill(
                label = "Transfers",
                selected = selectedTypeFilter == TransactionType.TRANSFER,
                onClick = {
                    onSelectType(if (selectedTypeFilter == TransactionType.TRANSFER) null else TransactionType.TRANSFER)
                }
            )
        }
        items(categories, key = { "filter_${it.id}" }) { cat ->
            CategoryFilterPill(
                label = cat.name,
                selected = selectedCategoryId == cat.id,
                onClick = { onSelectCategory(cat.id) }
            )
        }
    }
}

@Composable
private fun CategoryFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val semantic = FolioTheme.semantic
    val interaction = remember { MutableInteractionSource() }

    Surface(
        shape = CircleShape,
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        border = if (selected) null else BorderStroke(1.dp, semantic.cardBorder),
        modifier = Modifier
            .folioPressable(interaction, pressedScale = 0.96f)
            .clip(CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Tab,
                onClick = onClick
            )
            .semantics { this.selected = selected }
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 15.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun DayGroupHeader(
    date: LocalDate,
    dayTotalCents: Long,
    modifier: Modifier = Modifier
) {
    val today = remember { LocalDate.now() }
    val label = remember(date, today) {
        when (date) {
            today -> "Today, ${date.format(GroupHeaderFormatter)}"
            today.minusDays(1) -> "Yesterday, ${date.format(GroupHeaderFormatter)}"
            else -> date.format(GroupHeaderFormatter)
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = "-${LkrFormatter.format(dayTotalCents)}",
            style = FolioNumericStyles.microMetric.copy(fontSize = 13.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SwipeableTransactionRow(
    item: TransactionWithCategory,
    accountNamesById: Map<String, String>,
    shape: RoundedCornerShape,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val config = LocalFolioMotionConfig.current
    val semantic = FolioTheme.semantic
    val view = LocalView.current
    val interaction = remember { MutableInteractionSource() }

    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                FolioHaptics.warning(view)
                onDelete()
                true
            } else {
                false
            }
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = true,
        backgroundContent = {
            val bgColor by animateColorAsState(
                targetValue = if (dismissState.targetValue == SwipeToDismissBoxValue.EndToStart) {
                    semantic.exceeded
                } else {
                    semantic.exceededContainer
                },
                animationSpec = FolioMotionTokens.effectsFast(config),
                label = "txSwipeBg"
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape)
                    .background(bgColor)
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete transaction",
                    tint = if (dismissState.targetValue == SwipeToDismissBoxValue.EndToStart) {
                        Color.White
                    } else {
                        semantic.onExceededContainer
                    },
                    modifier = Modifier.size(21.dp)
                )
            }
        }
    ) {
        val accentIdx = item.category.accentIndex % semantic.categoryContainers.size
        val badgeBg = semantic.categoryContainers[accentIdx]
        val badgeFg = semantic.onCategoryContainers[accentIdx]

        Surface(
            shape = shape,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, semantic.cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .folioPressable(interaction, pressedScale = 0.985f)
                .clip(shape)
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    role = Role.Button,
                    onClick = {
                        FolioHaptics.tap(view)
                        onEdit()
                    }
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FolioMorphingPolygonBadge(
                    icon = item.category.iconKey.toImageVector(),
                    contentDescription = item.category.name,
                    restShape = item.category.polygonKind,
                    containerColor = badgeBg,
                    contentColor = badgeFg,
                    size = 40.dp,
                    iconSize = 19.dp
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = item.transaction.merchant.ifBlank { item.transaction.title },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val fromAccName = item.transaction.accountId?.let { accountNamesById[it] }
                    val toAccName = item.transaction.transferToAccountId?.let { accountNamesById[it] }
                    val subtitle = buildString {
                        if (item.transaction.type == TransactionType.TRANSFER && fromAccName != null && toAccName != null) {
                            append("$fromAccName → $toAccName")
                        } else {
                            append(item.category.name)
                            if (fromAccName != null) {
                                append(" · ")
                                append(fromAccName)
                            }
                        }
                        if (!item.transaction.note.isNullOrBlank() &&
                            !item.transaction.note.equals(item.transaction.merchant, ignoreCase = true)
                        ) {
                            append(" · ")
                            append(item.transaction.note)
                        }
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                val (amountLabel, amountColor) = when (item.transaction.type) {
                    TransactionType.INCOME -> "+${LkrFormatter.format(item.transaction.amountCents)}" to semantic.underBudget
                    TransactionType.TRANSFER -> "⇄ ${LkrFormatter.format(item.transaction.amountCents)}" to MaterialTheme.colorScheme.primary
                    TransactionType.EXPENSE -> "-${LkrFormatter.format(item.transaction.amountCents)}" to MaterialTheme.colorScheme.onSurface
                }

                Text(
                    text = amountLabel,
                    style = FolioNumericStyles.cardAmount.copy(fontWeight = FontWeight.Bold),
                    color = amountColor,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun TransactionsEmptyCard(
    hasFilter: Boolean,
    onClearFilter: () -> Unit,
    onAddExpense: () -> Unit
) {
    val view = LocalView.current
    val semantic = FolioTheme.semantic

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, semantic.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = if (hasFilter) "No matching expenses" else "No expenses this month",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (hasFilter) {
                    "Try a different search term or clear your category filter."
                } else {
                    "Tap the + button below to record your first expense."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Button(
                onClick = {
                    FolioHaptics.tap(view)
                    if (hasFilter) onClearFilter() else onAddExpense()
                },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = semantic.obsidianSurface,
                    contentColor = semantic.onObsidian
                )
            ) {
                Text(if (hasFilter) "Reset filters" else "Add expense")
            }
        }
    }
}
