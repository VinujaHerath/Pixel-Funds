package com.folio.app.domain

import androidx.compose.runtime.Immutable

enum class TransactionType(val label: String) {
    EXPENSE("Expense"),
    INCOME("Income"),
    TRANSFER("Transfer")
}

enum class AccountType(val label: String) {
    CASH("Cash"),
    CARD("Card"),
    BANK("Bank"),
    SAVINGS("Savings"),
    EWALLET("Wallet");

    companion object {
        fun fromRaw(raw: String?): AccountType {
            val upper = raw?.trim()?.uppercase().orEmpty()
            return when {
                upper == "CASH" || upper.contains("CASH") -> CASH
                upper == "CARD" || upper.contains("CARD") || upper.contains("CREDIT") || upper.contains("DEBIT") -> CARD
                upper == "BANK" || upper.contains("BANK") || upper.contains("CHECK") -> BANK
                upper == "SAVINGS" || upper.contains("SAVING") -> SAVINGS
                upper == "EWALLET" || upper.contains("WALLET") -> EWALLET
                else -> CARD
            }
        }
    }
}

@Immutable
data class WalletAccount(
    val id: String,
    val name: String,
    val type: AccountType = AccountType.CARD,
    val initialBalanceCents: Long = 0L,
    val isArchived: Boolean = false
)

@Immutable
data class WalletAccountBalance(
    val account: WalletAccount,
    val currentBalanceCents: Long,
    val totalInCents: Long,
    val totalOutCents: Long
)

@Immutable
data class WalletSummary(
    val balances: List<WalletAccountBalance>,
    val totalBalanceCents: Long
) {
    val activeBalances: List<WalletAccountBalance>
        get() = balances.filterNot { it.account.isArchived }
}

/**
 * Computes live balances for every wallet account across all monthly snapshots:
 * balance = initialBalance + income - expense + transfersIn - transfersOut.
 */
fun computeWalletSummary(
    accounts: List<WalletAccount>,
    allSnapshots: List<MonthlyBudgetSnapshot>
): WalletSummary {
    if (accounts.isEmpty()) {
        return WalletSummary(balances = emptyList(), totalBalanceCents = 0L)
    }

    val inByAccount = mutableMapOf<String, Long>()
    val outByAccount = mutableMapOf<String, Long>()

    for (snapshot in allSnapshots) {
        for (category in snapshot.categories) {
            for (tx in category.transactions) {
                val accId = tx.accountId
                when (tx.type) {
                    TransactionType.EXPENSE -> {
                        if (accId != null) {
                            outByAccount[accId] = (outByAccount[accId] ?: 0L) + tx.amountCents
                        }
                    }
                    TransactionType.INCOME -> {
                        if (accId != null) {
                            inByAccount[accId] = (inByAccount[accId] ?: 0L) + tx.amountCents
                        }
                    }
                    TransactionType.TRANSFER -> {
                        if (accId != null) {
                            outByAccount[accId] = (outByAccount[accId] ?: 0L) + tx.amountCents
                        }
                        val toId = tx.transferToAccountId
                        if (toId != null) {
                            inByAccount[toId] = (inByAccount[toId] ?: 0L) + tx.amountCents
                        }
                    }
                }
            }
        }
    }

    val balances = accounts.map { account ->
        val totalIn = inByAccount[account.id] ?: 0L
        val totalOut = outByAccount[account.id] ?: 0L
        WalletAccountBalance(
            account = account,
            currentBalanceCents = account.initialBalanceCents + totalIn - totalOut,
            totalInCents = totalIn,
            totalOutCents = totalOut
        )
    }

    val totalBalance = balances
        .filterNot { it.account.isArchived }
        .sumOf { it.currentBalanceCents }

    return WalletSummary(
        balances = balances,
        totalBalanceCents = totalBalance
    )
}
