package com.folio.app.data

import androidx.compose.runtime.Immutable
import com.folio.app.domain.AccountType
import com.folio.app.domain.BillingCycle
import com.folio.app.domain.BudgetCategory
import com.folio.app.domain.CategoryIconKey
import com.folio.app.domain.ExpenseTransaction
import com.folio.app.domain.FolioCurrency
import com.folio.app.domain.MonthlyBudgetSnapshot
import com.folio.app.domain.RecurringExpense
import com.folio.app.domain.RecurringKind
import com.folio.app.domain.TransactionType
import com.folio.app.domain.WalletAccount
import com.folio.app.ui.theme.FolioPolygonKind
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.math.BigDecimal
import java.math.RoundingMode
import java.nio.charset.StandardCharsets
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID
import java.util.zip.ZipInputStream
import kotlin.math.abs
import kotlin.math.ceil

enum class WalletImportMode {
    REPLACE,
    MERGE
}

@Immutable
data class WalletImportPreview(
    val sourceFormatLabel: String,
    val currency: FolioCurrency,
    val snapshots: List<MonthlyBudgetSnapshot>,
    val accounts: List<WalletAccount>,
    val recurringItems: List<RecurringExpense>,
    val transactionCount: Int,
    val expenseCount: Int,
    val incomeCount: Int,
    val transferCount: Int,
    val categoryCount: Int,
    val monthRangeLabel: String,
    val skippedRowCount: Int = 0
)

sealed interface WalletImportResult {
    data class Success(val preview: WalletImportPreview) : WalletImportResult
    data class Error(val message: String) : WalletImportResult
}

/**
 * Universal importer supporting:
 * 1) `.pbbackup.zip` archives containing `ledger.json` (`format = "pixel-budget-backup"`)
 * 2) Raw `ledger.json` (`pixel-budget-backup`) or native Pixel Budget App JSON backups
 * 3) Standard wallet CSV exports (`Date,Type,Amount,Currency,Account,To Account,Category,Note,Installment,Loan`)
 */
object WalletDataImporter {

    private val FullMonthFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US)
    private val ShortMonthFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("MMM yyyy", Locale.US)

    private val PolygonRotation = listOf(
        FolioPolygonKind.COOKIE_6,
        FolioPolygonKind.SOFT_BURST,
        FolioPolygonKind.FLOWER,
        FolioPolygonKind.DIAMOND,
        FolioPolygonKind.PUFFY_DIAMOND,
        FolioPolygonKind.ARCH,
        FolioPolygonKind.SUNNY
    )

    fun importFromStream(
        inputStream: InputStream,
        fileNameHint: String? = null
    ): WalletImportResult {
        val bytes = runCatching { inputStream.readBytes() }.getOrElse {
            return WalletImportResult.Error("Could not read file: ${it.message ?: "unknown error"}")
        }
        return importFromBytes(bytes, fileNameHint)
    }

    fun importFromBytes(
        bytes: ByteArray,
        fileNameHint: String? = null
    ): WalletImportResult {
        if (bytes.isEmpty()) {
            return WalletImportResult.Error("Selected file is empty.")
        }

        val isZip = (bytes.size >= 2 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte()) ||
            fileNameHint?.lowercase(Locale.US)?.endsWith(".zip") == true

        if (isZip) {
            return importFromZip(bytes)
        }

        val text = String(bytes, StandardCharsets.UTF_8).removePrefix("\uFEFF")
        return importFromText(text, fileNameHint)
    }

    fun importFromText(
        rawText: String,
        fileNameHint: String? = null
    ): WalletImportResult {
        val text = rawText.removePrefix("\uFEFF").trim()
        if (text.isEmpty()) {
            return WalletImportResult.Error("File has no readable content.")
        }

        if (text.startsWith("{")) {
            val root = FolioStateSerializer.parseJsonObject(text)
                ?: return WalletImportResult.Error("Invalid JSON backup file.")

            val format = root["format"] as? String
            if (format == "pixel-budget-backup") {
                return parsePixelBudgetBackupJson(root, sourceLabel = fileNameHint ?: "Backup JSON")
            }

            val native = FolioStateSerializer.decode(text)
            if (native != null) {
                return buildNativeBackupPreview(native, sourceLabel = fileNameHint ?: "Pixel Budget JSON")
            }

            return WalletImportResult.Error("Unrecognized JSON backup structure.")
        }

        return parseWalletCsv(text, sourceLabel = fileNameHint ?: "Wallet CSV")
    }

    private fun importFromZip(bytes: ByteArray): WalletImportResult {
        var ledgerJsonText: String? = null
        var fallbackJsonText: String? = null
        var fallbackCsvText: String? = null

        val readResult = runCatching {
            ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory) {
                        val lower = entry.name.lowercase(Locale.US)
                        when {
                            lower == "ledger.json" || lower.endsWith("/ledger.json") -> {
                                ledgerJsonText = String(zis.readBytes(), StandardCharsets.UTF_8)
                            }
                            lower.endsWith(".json") && fallbackJsonText == null -> {
                                fallbackJsonText = String(zis.readBytes(), StandardCharsets.UTF_8)
                            }
                            lower.endsWith(".csv") && fallbackCsvText == null -> {
                                fallbackCsvText = String(zis.readBytes(), StandardCharsets.UTF_8)
                            }
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        }

        if (readResult.isFailure) {
            return WalletImportResult.Error("Could not open ZIP archive.")
        }

        val jsonPayload = ledgerJsonText ?: fallbackJsonText
        if (jsonPayload != null) {
            val root = FolioStateSerializer.parseJsonObject(jsonPayload.removePrefix("\uFEFF"))
            if (root != null && root["format"] == "pixel-budget-backup") {
                return parsePixelBudgetBackupJson(root, sourceLabel = "Backup ZIP (.pbbackup.zip)")
            }
            return importFromText(jsonPayload, fileNameHint = "Backup ZIP")
        }

        val csvPayload = fallbackCsvText
        if (csvPayload != null) {
            return parseWalletCsv(csvPayload, sourceLabel = "ZIP CSV export")
        }

        return WalletImportResult.Error("No ledger.json or CSV file found inside this ZIP.")
    }

    private fun parsePixelBudgetBackupJson(
        root: Map<*, *>,
        sourceLabel: String
    ): WalletImportResult {
        val settings = root["settings"] as? Map<*, *>
        val currency = FolioCurrency.fromCode(settings?.get("currencyCode") as? String)
        val overallMonthlyBudget = (settings?.get("overallMonthlyBudgetMinor") as? Number)?.toLong()

        // 1. Parse accounts
        val rawAccounts = (root["accounts"] as? List<*>) ?: emptyList<Any>()
        val accountIdMap = mutableMapOf<Long, String>()
        val accounts = mutableListOf<WalletAccount>()
        rawAccounts.forEachIndexed { idx, item ->
            val map = item as? Map<*, *> ?: return@forEachIndexed
            val oldId = (map["id"] as? Number)?.toLong() ?: (idx + 1).toLong()
            val name = (map["name"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: "Account ${idx + 1}"
            val type = AccountType.fromRaw(map["type"] as? String)
            val initialBalance = (map["initialBalanceMinor"] as? Number)?.toLong() ?: 0L
            val isArchived = (map["isArchived"] as? Boolean) ?: false
            val newId = "acc_${slugify(name)}_$oldId"
            accountIdMap[oldId] = newId
            accounts += WalletAccount(
                id = newId,
                name = name,
                type = type,
                initialBalanceCents = initialBalance,
                isArchived = isArchived
            )
        }

        // 2. Parse categories
        val rawCategories = (root["categories"] as? List<*>) ?: emptyList<Any>()
        data class ImportedCategoryMeta(
            val id: String,
            val name: String,
            val kind: TransactionType,
            val monthlyBudgetCents: Long?,
            val iconKey: CategoryIconKey,
            val polygonKind: FolioPolygonKind,
            val accentIndex: Int
        )

        val categoryIdMap = mutableMapOf<Long, ImportedCategoryMeta>()
        val categoryMetas = mutableListOf<ImportedCategoryMeta>()
        rawCategories.forEachIndexed { idx, item ->
            val map = item as? Map<*, *> ?: return@forEachIndexed
            val oldId = (map["id"] as? Number)?.toLong() ?: (idx + 1).toLong()
            val name = (map["name"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: "Category ${idx + 1}"
            val rawType = (map["type"] as? String)?.uppercase(Locale.US)
            val kind = if (rawType == "INCOME") TransactionType.INCOME else TransactionType.EXPENSE
            val monthlyBudget = (map["monthlyBudgetMinor"] as? Number)?.toLong()?.takeIf { it > 0L }
            val meta = ImportedCategoryMeta(
                id = "cat_${slugify(name)}_$oldId",
                name = name,
                kind = kind,
                monthlyBudgetCents = monthlyBudget,
                iconKey = inferIconKey(name, kind),
                polygonKind = PolygonRotation[idx % PolygonRotation.size],
                accentIndex = idx % 6
            )
            categoryIdMap[oldId] = meta
            categoryMetas += meta
        }

        // Ensure a fallback uncategorized category exists if needed
        val fallbackCategory = categoryMetas.firstOrNull {
            it.name.equals("Uncategorized", ignoreCase = true)
        } ?: ImportedCategoryMeta(
            id = "cat_uncategorized",
            name = "Uncategorized",
            kind = TransactionType.EXPENSE,
            monthlyBudgetCents = null,
            iconKey = CategoryIconKey.OTHER,
            polygonKind = FolioPolygonKind.ARCH,
            accentIndex = 5
        ).also { categoryMetas += it }

        // 3. Parse transactions
        val rawTransactions = (root["transactions"] as? List<*>) ?: emptyList<Any>()
        val parsedTxs = mutableListOf<ExpenseTransaction>()
        var skipped = 0

        rawTransactions.forEach { item ->
            val map = item as? Map<*, *>
            if (map == null) {
                skipped++
                return@forEach
            }
            val amountMinor = (map["amountMinor"] as? Number)?.toLong()?.let(::abs) ?: 0L
            val dateStr = (map["date"] as? String)?.trim()
            val date = parseFlexibleDate(dateStr)
            if (amountMinor <= 0L || date == null) {
                skipped++
                return@forEach
            }

            val txType = parseTransactionType(map["type"] as? String)
            val oldCatId = (map["categoryId"] as? Number)?.toLong()
            val catMeta = oldCatId?.let { categoryIdMap[it] } ?: fallbackCategory
            val oldAccId = (map["accountId"] as? Number)?.toLong()
            val oldToAccId = (map["transferToAccountId"] as? Number)?.toLong()
            val noteRaw = (map["note"] as? String)?.trim()?.takeIf { it.isNotEmpty() }
            val displayTitle = noteRaw ?: catMeta.name

            parsedTxs += ExpenseTransaction(
                id = "imp_${(map["id"] as? Number)?.toLong() ?: UUID.randomUUID()}",
                categoryId = catMeta.id,
                title = displayTitle,
                merchant = displayTitle,
                amountCents = amountMinor,
                date = date,
                note = noteRaw,
                type = txType,
                accountId = oldAccId?.let { accountIdMap[it] },
                transferToAccountId = oldToAccId?.let { accountIdMap[it] }
            )
        }

        if (parsedTxs.isEmpty() && accounts.isEmpty()) {
            return WalletImportResult.Error("Backup contains no transactions or accounts to import.")
        }

        // 4. Group transactions into monthly snapshots
        val months = parsedTxs
            .map { YearMonth.from(it.date) }
            .distinct()
            .sorted()
            .ifEmpty { listOf(YearMonth.now()) }

        // Compute smart default category limits for expense categories with null monthlyBudgetMinor
        val maxSpendByCat = mutableMapOf<String, Long>()
        months.forEach { ym ->
            val monthTxs = parsedTxs.filter { YearMonth.from(it.date) == ym && it.type == TransactionType.EXPENSE }
            monthTxs.groupBy { it.categoryId }.forEach { (cid, list) ->
                val sum = list.sumOf { it.amountCents }
                val prev = maxSpendByCat[cid] ?: 0L
                if (sum > prev) maxSpendByCat[cid] = sum
            }
        }

        val snapshots = buildSnapshotsFromTransactions(
            months = months,
            allTxs = parsedTxs,
            categoriesTemplate = categoryMetas.map { meta ->
                val smartLimit = when {
                    meta.kind == TransactionType.INCOME -> 0L
                    meta.monthlyBudgetCents != null -> meta.monthlyBudgetCents
                    else -> roundUpBudgetCents(
                        ((maxSpendByCat[meta.id] ?: 0L) * 1.25).toLong().coerceAtLeast(currency.defaultMonthlyBudgetCents / 10L),
                        currency
                    )
                }
                BudgetCategory(
                    id = meta.id,
                    name = meta.name,
                    iconKey = meta.iconKey,
                    polygonKind = meta.polygonKind,
                    accentIndex = meta.accentIndex,
                    limitCents = smartLimit,
                    transactions = emptyList(),
                    kind = meta.kind
                )
            },
            explicitMonthlyBudgetCents = overallMonthlyBudget,
            currency = currency
        )

        // 5. Parse recurring rules into RecurringExpense (with paidMonths inferred from imported txs!)
        val rawRecurring = (root["recurringRules"] as? List<*>) ?: emptyList<Any>()
        val recurringItems = rawRecurring.mapIndexedNotNull { idx, item ->
            val map = item as? Map<*, *> ?: return@mapIndexedNotNull null
            val amountMinor = (map["amountMinor"] as? Number)?.toLong()?.takeIf { it > 0L } ?: return@mapIndexedNotNull null
            val oldCatId = (map["categoryId"] as? Number)?.toLong()
            val catMeta = oldCatId?.let { categoryIdMap[it] } ?: fallbackCategory
            val name = (map["note"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: catMeta.name
            val isSub = (map["isSubscription"] as? Boolean) ?: (catMeta.name.contains("sub", ignoreCase = true))
            val cycle = when ((map["frequency"] as? String)?.uppercase(Locale.US)) {
                "WEEKLY" -> BillingCycle.WEEKLY
                "QUARTERLY" -> BillingCycle.QUARTERLY
                "YEARLY", "ANNUAL" -> BillingCycle.YEARLY
                else -> BillingCycle.MONTHLY
            }
            val dueDate = parseFlexibleDate(map["nextDueDate"] as? String)
                ?: parseFlexibleDate(map["startDate"] as? String)
            val billingDay = (dueDate?.dayOfMonth ?: 1).coerceIn(1, 31)
            val isActive = (map["isActive"] as? Boolean) ?: true

            // Match already-paid months from imported transactions
            val paidMonths = parsedTxs
                .asSequence()
                .filter { tx ->
                    tx.type == TransactionType.EXPENSE &&
                        (tx.merchant.equals(name, ignoreCase = true) ||
                            tx.note?.equals(name, ignoreCase = true) == true)
                }
                .map { YearMonth.from(it.date).toString() }
                .toSet()

            RecurringExpense(
                id = "rec_imp_${(map["id"] as? Number)?.toLong() ?: idx}",
                name = name,
                amountCents = amountMinor,
                categoryId = catMeta.id,
                kind = if (isSub) RecurringKind.SUBSCRIPTION else RecurringKind.BILL,
                billingCycle = cycle,
                billingDayOfMonth = billingDay,
                isActive = isActive,
                autoPay = true,
                note = "Imported from backup",
                paidMonths = paidMonths
            )
        }

        return WalletImportResult.Success(
            buildPreview(
                sourceFormatLabel = sourceLabel,
                currency = currency,
                snapshots = snapshots,
                accounts = accounts,
                recurringItems = recurringItems,
                allTxs = parsedTxs,
                categoryCount = categoryMetas.size,
                skippedRowCount = skipped
            )
        )
    }

    private fun parseWalletCsv(
        csvText: String,
        sourceLabel: String
    ): WalletImportResult {
        val rows = parseRfc4180Csv(csvText)
        if (rows.size < 2) {
            return WalletImportResult.Error("CSV file has no data rows.")
        }

        val header = rows.first().map { it.trim().lowercase(Locale.US) }
        fun colIndex(vararg aliases: String): Int =
            header.indexOfFirst { h -> aliases.any { h == it } }

        val dateCol = colIndex("date", "transaction date", "day")
        val typeCol = colIndex("type", "transaction type", "kind")
        val amountCol = colIndex("amount", "value", "total")
        val currencyCol = colIndex("currency", "currency code")
        val accountCol = colIndex("account", "wallet", "from account", "paid with")
        val toAccountCol = colIndex("to account", "transfer to", "destination account")
        val categoryCol = colIndex("category", "group")
        val noteCol = colIndex("note", "notes", "description", "merchant", "memo", "title")
        val installmentCol = colIndex("installment", "installments")
        val loanCol = colIndex("loan", "loans")

        if (dateCol < 0 || amountCol < 0) {
            return WalletImportResult.Error("CSV must contain at least Date and Amount columns.")
        }

        var detectedCurrency: FolioCurrency? = null
        val accountsByName = linkedMapOf<String, WalletAccount>()
        data class CsvCatTracker(
            val id: String,
            val name: String,
            var hasExpense: Boolean = false,
            var hasIncome: Boolean = false,
            val orderIndex: Int
        )
        val categoriesByName = linkedMapOf<String, CsvCatTracker>()
        val parsedTxs = mutableListOf<ExpenseTransaction>()
        var skipped = 0

        fun getOrCreateAccount(rawName: String?): WalletAccount? {
            val cleaned = rawName?.trim()?.takeIf { it.isNotEmpty() } ?: return null
            val key = cleaned.lowercase(Locale.US)
            return accountsByName.getOrPut(key) {
                WalletAccount(
                    id = "acc_${slugify(cleaned)}_${accountsByName.size + 1}",
                    name = cleaned,
                    type = AccountType.fromRaw(cleaned),
                    initialBalanceCents = 0L
                )
            }
        }

        fun getOrCreateCategory(rawName: String?, txType: TransactionType): CsvCatTracker {
            val cleaned = rawName?.trim()?.takeIf { it.isNotEmpty() } ?: "Uncategorized"
            val key = cleaned.lowercase(Locale.US)
            val tracker = categoriesByName.getOrPut(key) {
                CsvCatTracker(
                    id = "cat_${slugify(cleaned)}_${categoriesByName.size + 1}",
                    name = cleaned,
                    orderIndex = categoriesByName.size
                )
            }
            if (txType == TransactionType.INCOME) {
                tracker.hasIncome = true
            } else {
                tracker.hasExpense = true
            }
            return tracker
        }

        rows.drop(1).forEachIndexed { rowIdx, cells ->
            if (cells.all { it.isBlank() }) return@forEachIndexed

            val dateStr = cells.getOrNull(dateCol)?.trim()
            val date = parseFlexibleDate(dateStr)
            val amountCents = parseAmountToCents(cells.getOrNull(amountCol))
            if (date == null || amountCents == null || amountCents <= 0L) {
                skipped++
                return@forEachIndexed
            }

            if (detectedCurrency == null && currencyCol >= 0) {
                val rawCurr = cells.getOrNull(currencyCol)?.trim()
                if (!rawCurr.isNullOrEmpty()) {
                    detectedCurrency = FolioCurrency.fromCode(rawCurr)
                }
            }

            val txType = parseTransactionType(if (typeCol >= 0) cells.getOrNull(typeCol) else null)
            val account = if (accountCol >= 0) getOrCreateAccount(cells.getOrNull(accountCol)) else null
            val toAccount = if (toAccountCol >= 0) getOrCreateAccount(cells.getOrNull(toAccountCol)) else null
            val catTracker = getOrCreateCategory(
                rawName = if (categoryCol >= 0) cells.getOrNull(categoryCol) else null,
                txType = txType
            )

            val rawNote = if (noteCol >= 0) cells.getOrNull(noteCol)?.trim()?.takeIf { it.isNotEmpty() } else null
            val installmentTag = if (installmentCol >= 0) cells.getOrNull(installmentCol)?.trim()?.takeIf { it.isNotEmpty() } else null
            val loanTag = if (loanCol >= 0) cells.getOrNull(loanCol)?.trim()?.takeIf { it.isNotEmpty() } else null

            val combinedNote = buildList {
                if (rawNote != null) add(rawNote)
                if (installmentTag != null) add("Installment: $installmentTag")
                if (loanTag != null) add("Loan: $loanTag")
            }.joinToString(" · ").takeIf { it.isNotEmpty() }

            val title = rawNote ?: catTracker.name

            parsedTxs += ExpenseTransaction(
                id = "csv_${rowIdx}_${UUID.randomUUID().toString().take(8)}",
                categoryId = catTracker.id,
                title = title,
                merchant = title,
                amountCents = amountCents,
                date = date,
                note = combinedNote,
                type = txType,
                accountId = account?.id,
                transferToAccountId = toAccount?.id
            )
        }

        if (parsedTxs.isEmpty()) {
            return WalletImportResult.Error("No valid transactions found in the CSV file.")
        }

        val currency = detectedCurrency ?: FolioCurrency.LKR
        val months = parsedTxs.map { YearMonth.from(it.date) }.distinct().sorted()

        val maxSpendByCat = mutableMapOf<String, Long>()
        months.forEach { ym ->
            parsedTxs
                .filter { YearMonth.from(it.date) == ym && it.type == TransactionType.EXPENSE }
                .groupBy { it.categoryId }
                .forEach { (cid, list) ->
                    val sum = list.sumOf { it.amountCents }
                    if (sum > (maxSpendByCat[cid] ?: 0L)) maxSpendByCat[cid] = sum
                }
        }

        val categoryTemplates = categoriesByName.values.map { tracker ->
            val kind = if (tracker.hasIncome && !tracker.hasExpense) {
                TransactionType.INCOME
            } else {
                TransactionType.EXPENSE
            }
            val limit = if (kind == TransactionType.INCOME) {
                0L
            } else {
                roundUpBudgetCents(
                    ((maxSpendByCat[tracker.id] ?: 0L) * 1.25).toLong()
                        .coerceAtLeast(currency.defaultMonthlyBudgetCents / 10L),
                    currency
                )
            }
            BudgetCategory(
                id = tracker.id,
                name = tracker.name,
                iconKey = inferIconKey(tracker.name, kind),
                polygonKind = PolygonRotation[tracker.orderIndex % PolygonRotation.size],
                accentIndex = tracker.orderIndex % 6,
                limitCents = limit,
                transactions = emptyList(),
                kind = kind
            )
        }

        val snapshots = buildSnapshotsFromTransactions(
            months = months,
            allTxs = parsedTxs,
            categoriesTemplate = categoryTemplates,
            explicitMonthlyBudgetCents = null,
            currency = currency
        )

        return WalletImportResult.Success(
            buildPreview(
                sourceFormatLabel = sourceLabel,
                currency = currency,
                snapshots = snapshots,
                accounts = accountsByName.values.toList(),
                recurringItems = emptyList(),
                allTxs = parsedTxs,
                categoryCount = categoryTemplates.size,
                skippedRowCount = skipped
            )
        )
    }

    private fun buildNativeBackupPreview(
        state: PersistedFolioState,
        sourceLabel: String
    ): WalletImportResult {
        val allTxs = state.snapshots.flatMap { snap -> snap.categories.flatMap { it.transactions } }
        return WalletImportResult.Success(
            buildPreview(
                sourceFormatLabel = sourceLabel,
                currency = state.currency,
                snapshots = state.snapshots,
                accounts = state.accounts,
                recurringItems = state.recurringItems,
                allTxs = allTxs,
                categoryCount = state.snapshots.lastOrNull()?.categories?.size ?: 0,
                skippedRowCount = 0
            )
        )
    }

    private fun buildSnapshotsFromTransactions(
        months: List<YearMonth>,
        allTxs: List<ExpenseTransaction>,
        categoriesTemplate: List<BudgetCategory>,
        explicitMonthlyBudgetCents: Long?,
        currency: FolioCurrency
    ): List<MonthlyBudgetSnapshot> {
        val today = LocalDate.now()
        val currentYm = YearMonth.from(today)

        return months.map { ym ->
            val monthTxs = allTxs.filter { YearMonth.from(it.date) == ym }
            val txsByCat = monthTxs.groupBy { it.categoryId }

            val categories = categoriesTemplate.map { template ->
                val catTxs = (txsByCat[template.id] ?: emptyList())
                    .sortedByDescending { it.date }
                template.copy(transactions = catTxs)
            }

            val totalMonthSpend = categories.sumOf { it.spentCents }
            val computedBudget = roundUpBudgetCents(
                (totalMonthSpend * 1.2).toLong().coerceAtLeast(currency.defaultMonthlyBudgetCents),
                currency
            )
            val totalBudget = when {
                explicitMonthlyBudgetCents != null && explicitMonthlyBudgetCents >= totalMonthSpend && explicitMonthlyBudgetCents >= 100L ->
                    explicitMonthlyBudgetCents
                explicitMonthlyBudgetCents != null && totalMonthSpend == 0L && explicitMonthlyBudgetCents >= 100L ->
                    explicitMonthlyBudgetCents
                else -> computedBudget
            }

            val daysInMonth = ym.lengthOfMonth()
            val dayOfMonth = when {
                ym == currentYm -> today.dayOfMonth.coerceIn(1, daysInMonth)
                ym.isBefore(currentYm) -> daysInMonth
                else -> 1
            }

            // Build 7-day sparkline ending on refDate
            val refDate = ym.atDay(dayOfMonth)
            val dailyBuckets = (6 downTo 0).map { offset ->
                val d = refDate.minusDays(offset.toLong())
                monthTxs
                    .asSequence()
                    .filter { it.type == TransactionType.EXPENSE && it.date == d }
                    .sumOf { it.amountCents }
            }

            MonthlyBudgetSnapshot(
                yearMonth = ym,
                monthDisplay = ym.format(FullMonthFormatter),
                shortMonthDisplay = ym.format(ShortMonthFormatter),
                totalBudgetCents = totalBudget,
                dayOfMonth = dayOfMonth,
                daysInMonth = daysInMonth,
                dailySpendTotalsCents = dailyBuckets,
                categories = categories
            )
        }
    }

    private fun buildPreview(
        sourceFormatLabel: String,
        currency: FolioCurrency,
        snapshots: List<MonthlyBudgetSnapshot>,
        accounts: List<WalletAccount>,
        recurringItems: List<RecurringExpense>,
        allTxs: List<ExpenseTransaction>,
        categoryCount: Int,
        skippedRowCount: Int
    ): WalletImportPreview {
        val monthRange = when {
            snapshots.isEmpty() -> "No months"
            snapshots.size == 1 -> snapshots.first().shortMonthDisplay
            else -> "${snapshots.first().shortMonthDisplay} – ${snapshots.last().shortMonthDisplay}"
        }
        return WalletImportPreview(
            sourceFormatLabel = sourceFormatLabel,
            currency = currency,
            snapshots = snapshots,
            accounts = accounts,
            recurringItems = recurringItems,
            transactionCount = allTxs.size,
            expenseCount = allTxs.count { it.type == TransactionType.EXPENSE },
            incomeCount = allTxs.count { it.type == TransactionType.INCOME },
            transferCount = allTxs.count { it.type == TransactionType.TRANSFER },
            categoryCount = categoryCount,
            monthRangeLabel = monthRange,
            skippedRowCount = skippedRowCount
        )
    }

    internal fun parseRfc4180Csv(input: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0
        val n = input.length

        while (i < n) {
            val ch = input[i]
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < n && input[i + 1] == '"') {
                        field.append('"')
                        i += 2
                        continue
                    } else {
                        inQuotes = false
                    }
                } else {
                    field.append(ch)
                }
            } else {
                when (ch) {
                    '"' -> inQuotes = true
                    ',' -> {
                        currentRow.add(field.toString())
                        field.setLength(0)
                    }
                    '\r' -> {
                        if (i + 1 < n && input[i + 1] == '\n') i++
                        currentRow.add(field.toString())
                        field.setLength(0)
                        rows.add(currentRow.toList())
                        currentRow.clear()
                    }
                    '\n' -> {
                        currentRow.add(field.toString())
                        field.setLength(0)
                        rows.add(currentRow.toList())
                        currentRow.clear()
                    }
                    else -> field.append(ch)
                }
            }
            i++
        }

        if (field.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(field.toString())
            rows.add(currentRow.toList())
        }
        return rows
    }

    private fun parseTransactionType(raw: String?): TransactionType {
        return when (raw?.trim()?.uppercase(Locale.US)) {
            "INCOME", "CREDIT", "DEPOSIT" -> TransactionType.INCOME
            "TRANSFER" -> TransactionType.TRANSFER
            else -> TransactionType.EXPENSE
        }
    }

    private fun parseAmountToCents(raw: String?): Long? {
        if (raw.isNullOrBlank()) return null
        val cleaned = raw.trim().replace(",", "").replace(" ", "")
        return runCatching {
            BigDecimal(cleaned)
                .abs()
                .movePointRight(2)
                .setScale(0, RoundingMode.HALF_UP)
                .toLong()
        }.getOrNull()
    }

    private fun parseFlexibleDate(raw: String?): LocalDate? {
        if (raw.isNullOrBlank()) return null
        val trimmed = raw.trim().substringBefore("T").substringBefore(" ")
        return runCatching { LocalDate.parse(trimmed) }.getOrNull()
    }

    private fun inferIconKey(name: String, kind: TransactionType): CategoryIconKey {
        val lower = name.lowercase(Locale.US)
        return when {
            lower.contains("food") || lower.contains("dining") || lower.contains("eat") || lower.contains("coffee") ->
                CategoryIconKey.DINING
            lower.contains("grocer") || lower.contains("market") ->
                CategoryIconKey.GROCERIES
            lower.contains("transport") || lower.contains("uber") || lower.contains("fuel") || lower.contains("taxi") ->
                CategoryIconKey.TRANSPORT
            lower.contains("bill") || lower.contains("util") || lower.contains("phone") || lower.contains("sub") || lower.contains("rent") ->
                CategoryIconKey.UTILITIES
            lower.contains("shop") || lower.contains("cloth") || lower.contains("life") ->
                CategoryIconKey.LIFESTYLE
            lower.contains("health") || lower.contains("hospital") || lower.contains("med") ->
                CategoryIconKey.HEALTH
            lower.contains("fun") || lower.contains("entertain") || lower.contains("game") || lower.contains("movie") ->
                CategoryIconKey.ENTERTAINMENT
            lower.contains("travel") || lower.contains("flight") || lower.contains("trip") ->
                CategoryIconKey.TRAVEL
            kind == TransactionType.INCOME || lower.contains("save") || lower.contains("interest") || lower.contains("repay") || lower.contains("dad") ->
                CategoryIconKey.SAVINGS
            else -> CategoryIconKey.OTHER
        }
    }

    private fun roundUpBudgetCents(rawCents: Long, currency: FolioCurrency): Long {
        val step = (currency.defaultMonthlyBudgetCents / 30L).coerceAtLeast(100_00L)
        if (rawCents <= step) return step
        return (ceil(rawCents.toDouble() / step.toDouble()).toLong() * step)
    }

    private fun slugify(name: String): String =
        name.lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .ifEmpty { "item" }
}
