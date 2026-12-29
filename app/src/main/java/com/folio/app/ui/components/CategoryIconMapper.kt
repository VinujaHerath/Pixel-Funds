package com.folio.app.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.folio.app.domain.BudgetHealth
import com.folio.app.domain.CategoryIconKey
import com.folio.app.ui.theme.FolioTheme

fun CategoryIconKey.toImageVector(): ImageVector = when (this) {
    CategoryIconKey.DINING -> Icons.Rounded.Restaurant
    CategoryIconKey.GROCERIES -> Icons.Rounded.ShoppingCart
    CategoryIconKey.TRANSPORT -> Icons.Rounded.DirectionsCar
    CategoryIconKey.UTILITIES -> Icons.Rounded.Bolt
    CategoryIconKey.LIFESTYLE -> Icons.Rounded.ShoppingBag
    CategoryIconKey.OTHER -> Icons.Rounded.Category
    CategoryIconKey.HEALTH -> Icons.Rounded.Favorite
    CategoryIconKey.ENTERTAINMENT -> Icons.Rounded.Movie
    CategoryIconKey.SAVINGS -> Icons.Rounded.Savings
    CategoryIconKey.TRAVEL -> Icons.Rounded.Flight
}

@Composable
fun BudgetHealth.accentColor(): Color {
    val semantic = FolioTheme.semantic
    return when (this) {
        BudgetHealth.UNDER_BUDGET -> semantic.underBudget
        BudgetHealth.APPROACHING_LIMIT -> semantic.approaching
        BudgetHealth.EXCEEDED -> semantic.exceeded
    }
}

@Composable
fun BudgetHealth.containerColor(): Color {
    val semantic = FolioTheme.semantic
    return when (this) {
        BudgetHealth.UNDER_BUDGET -> semantic.underBudgetContainer
        BudgetHealth.APPROACHING_LIMIT -> semantic.approachingContainer
        BudgetHealth.EXCEEDED -> semantic.exceededContainer
    }
}

@Composable
fun BudgetHealth.onContainerColor(): Color {
    val semantic = FolioTheme.semantic
    return when (this) {
        BudgetHealth.UNDER_BUDGET -> semantic.onUnderBudgetContainer
        BudgetHealth.APPROACHING_LIMIT -> semantic.onApproachingContainer
        BudgetHealth.EXCEEDED -> semantic.onExceededContainer
    }
}
