package com.folio.app.data

import com.folio.app.domain.AccountType
import com.folio.app.domain.FolioCurrency
import com.folio.app.domain.WalletAccount
import com.folio.app.domain.computeWalletSummary
import com.folio.app.ui.theme.FolioThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class WalletDataImporterTest {

    @Test
    fun importCsv_parsesMultiMonthExpensesIncomeAccountsAndTags() {
        val csv = """
            Date,Type,Amount,Currency,Account,To Account,Category,Note,Installment,Loan
            2026-09-04,INCOME,25000.00,LKR,Main Card,,Allowance,,,
            2026-09-17,EXPENSE,1850.00,LKR,Main Card,,Food,,,
            2026-09-26,INCOME,1200.00,LKR,Cash,,Friends Repayment,Alex,,
            2026-10-01,EXPENSE,3425.14,LKR,Main Card,,Shopping,"Shop, Essentials",,
            2026-12-10,EXPENSE,15000.00,LKR,Main Card,,Uncategorized,Family Loan,,Family
            2026-12-11,TRANSFER,5000.00,LKR,Main Card,Cash,Transfer,ATM Withdrawal,,
        """.trimIndent()

        val result = WalletDataImporter.importFromText(csv, "pixel_budget_sample.csv")
        assertTrue(result is WalletImportResult.Success)
        val preview = (result as WalletImportResult.Success).preview

        assertEquals(FolioCurrency.LKR, preview.currency)
        assertEquals(6, preview.transactionCount)
        assertEquals(3, preview.expenseCount)
        assertEquals(2, preview.incomeCount)
        assertEquals(1, preview.transferCount)
        assertEquals(3, preview.snapshots.size)
        assertEquals("Sep 2026 – Dec 2026", preview.monthRangeLabel)
        assertEquals(2, preview.accounts.size)

        val mainCard = preview.accounts.first { it.name == "Main Card" }
        val cash = preview.accounts.first { it.name == "Cash" }
        assertEquals(AccountType.CARD, mainCard.type)
        assertEquals(AccountType.CASH, cash.type)

        // Verify live wallet balance math across INCOME, EXPENSE, and TRANSFER
        val walletSummary = computeWalletSummary(preview.accounts, preview.snapshots)
        val mainCardBal = walletSummary.balances.first { it.account.id == mainCard.id }.currentBalanceCents
        val cashBal = walletSummary.balances.first { it.account.id == cash.id }.currentBalanceCents

        // Main Card: +25000.00 - 1850.00 - 3425.14 - 15000.00 - 5000.00 = -275.14 (-27514 cents)
        assertEquals(-27514L, mainCardBal)
        // Cash: +1200.00 + 5000.00 = +6200.00 (620000 cents)
        assertEquals(620000L, cashBal)

        // Verify embedded comma in quoted CSV field & loan tag preservation
        val octTxs = preview.snapshots[1].categories.flatMap { it.transactions }
        assertEquals("Shop, Essentials", octTxs.first().merchant)
        val decLoanTx = preview.snapshots[2].categories.flatMap { it.transactions }
            .first { it.merchant == "Family Loan" }
        assertTrue(decLoanTx.note!!.contains("Loan: Family"))
    }

    @Test
    fun importPbBackupZip_extractsLedgerJsonWithInitialBalancesAndRecurringRules() {
        val ledgerJson = """
            {
              "format":"pixel-budget-backup",
              "formatVersion":1,
              "settings":{"currencyCode":"LKR","overallMonthlyBudgetMinor":1000000},
              "accounts":[
                {"id":1,"name":"Cash","type":"CASH","initialBalanceMinor":100000,"isArchived":false},
                {"id":2,"name":"Main Card","type":"CARD","initialBalanceMinor":5000000,"isArchived":false}
              ],
              "categories":[
                {"id":2,"name":"Bills","type":"EXPENSE","monthlyBudgetMinor":null},
                {"id":6,"name":"Allowance","type":"INCOME","monthlyBudgetMinor":null},
                {"id":10,"name":"Subscriptions","type":"EXPENSE","monthlyBudgetMinor":null}
              ],
              "transactions":[
                {"id":7,"amountMinor":2500000,"type":"INCOME","accountId":2,"transferToAccountId":null,"categoryId":6,"date":"2026-09-04","note":null},
                {"id":50,"amountMinor":129900,"type":"EXPENSE","accountId":2,"transferToAccountId":null,"categoryId":10,"date":"2026-11-23","note":"Music Plan"},
                {"id":69,"amountMinor":160000,"type":"EXPENSE","accountId":2,"transferToAccountId":null,"categoryId":10,"date":"2026-12-15","note":"Cloud Plan"}
              ],
              "recurringRules":[
                {"id":5,"amountMinor":129900,"type":"EXPENSE","accountId":2,"categoryId":10,"note":"Music Plan","frequency":"MONTHLY","startDate":"2026-11-23","nextDueDate":"2026-12-23","isActive":true,"isSubscription":false},
                {"id":6,"amountMinor":160000,"type":"EXPENSE","accountId":2,"categoryId":10,"note":"Cloud Plan","frequency":"MONTHLY","startDate":"2026-12-15","nextDueDate":"2027-01-15","isActive":true,"isSubscription":true}
              ]
            }
        """.trimIndent()

        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            zos.putNextEntry(ZipEntry("ledger.json"))
            zos.write(ledgerJson.toByteArray(StandardCharsets.UTF_8))
            zos.closeEntry()
        }

        val result = WalletDataImporter.importFromBytes(baos.toByteArray(), "pixel_budget_sample.pbbackup.zip")
        assertTrue(result is WalletImportResult.Success)
        val preview = (result as WalletImportResult.Success).preview

        assertEquals(FolioCurrency.LKR, preview.currency)
        assertEquals(2, preview.accounts.size)
        assertEquals(100000L, preview.accounts[0].initialBalanceCents)
        assertEquals(5000000L, preview.accounts[1].initialBalanceCents)
        assertEquals(3, preview.transactionCount)
        assertEquals(2, preview.recurringItems.size)

        // Verify paidMonths was inferred automatically for Cloud Plan in 2026-12
        val cloudPlan = preview.recurringItems.first { it.name == "Cloud Plan" }
        assertTrue("2026-12" in cloudPlan.paidMonths)
        assertEquals(15, cloudPlan.billingDayOfMonth)

        // Verify live balance math includes initialBalanceMinor
        val walletSummary = computeWalletSummary(preview.accounts, preview.snapshots)
        val mainCardBal = walletSummary.balances.first { it.account.name == "Main Card" }.currentBalanceCents
        assertEquals(5000000L + 2500000L - 129900L - 160000L, mainCardBal)
    }

    @Test
    fun serializerRoundTrip_preservesV5AccountsAndTransactionTypes() {
        val repo = SampleBudgetRepository()
        val accounts = listOf(
            WalletAccount("acc_1", "Cash", AccountType.CASH, 100000L),
            WalletAccount("acc_2", "Main Card", AccountType.CARD, 5000000L)
        )
        val state = PersistedFolioState(
            snapshots = repo.snapshots.value,
            selectedMonthIndex = 2,
            themeMode = FolioThemeMode.LIGHT,
            dynamicColorEnabled = false,
            currency = FolioCurrency.LKR,
            accounts = accounts
        )
        val encoded = FolioStateSerializer.encode(state)
        val decoded = FolioStateSerializer.decode(encoded)
        assertTrue(decoded != null)
        assertEquals(2, decoded!!.accounts.size)
        assertEquals("Main Card", decoded.accounts[1].name)
        assertEquals(5000000L, decoded.accounts[1].initialBalanceCents)
    }
}
