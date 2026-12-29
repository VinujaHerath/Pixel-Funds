package com.folio.app.data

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
import com.folio.app.ui.theme.FolioThemeMode
import java.time.LocalDate
import java.time.YearMonth

data class PersistedFolioState(
    val snapshots: List<MonthlyBudgetSnapshot>,
    val selectedMonthIndex: Int,
    val themeMode: FolioThemeMode,
    val dynamicColorEnabled: Boolean,
    val currency: FolioCurrency = FolioCurrency.LKR,
    val hasCompletedOnboarding: Boolean = false,
    val hasCompletedTutorial: Boolean = false,
    val isSampleDataLoaded: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val reducedMotionEnabled: Boolean = false,
    val warningThresholdPercent: Int = 75,
    val recurringItems: List<RecurringExpense> = emptyList(),
    val hasPersistedRecurring: Boolean = true,
    val accounts: List<WalletAccount> = emptyList(),
    val hasPersistedAccounts: Boolean = true
)

object FolioStateSerializer {

    internal fun parseJsonObject(json: String): Map<*, *>? = runCatching {
        if (json.isBlank()) null else JsonReader(json).parseValue() as? Map<*, *>
    }.getOrNull()

    fun encode(state: PersistedFolioState): String = buildString {
        append('{')
        appendKey("version"); append(5); append(',')
        appendKey("selectedMonthIndex"); append(state.selectedMonthIndex); append(',')
        appendKey("themeMode"); appendJsonString(state.themeMode.name); append(',')
        appendKey("dynamicColorEnabled"); append(state.dynamicColorEnabled); append(',')
        appendKey("currency"); appendJsonString(state.currency.code); append(',')
        appendKey("hasCompletedOnboarding"); append(state.hasCompletedOnboarding); append(',')
        appendKey("hasCompletedTutorial"); append(state.hasCompletedTutorial); append(',')
        appendKey("isSampleDataLoaded"); append(state.isSampleDataLoaded); append(',')
        appendKey("hapticsEnabled"); append(state.hapticsEnabled); append(',')
        appendKey("reducedMotionEnabled"); append(state.reducedMotionEnabled); append(',')
        appendKey("warningThresholdPercent"); append(state.warningThresholdPercent); append(',')
        appendKey("accounts"); append('[')
        state.accounts.forEachIndexed { aIdx, account ->
            if (aIdx > 0) append(',')
            encodeAccount(account)
        }
        append("],")
        appendKey("recurringItems"); append('[')
        state.recurringItems.forEachIndexed { rIdx, item ->
            if (rIdx > 0) append(',')
            encodeRecurringItem(item)
        }
        append("],")
        appendKey("snapshots"); append('[')
        state.snapshots.forEachIndexed { sIdx, snap ->
            if (sIdx > 0) append(',')
            encodeSnapshot(snap)
        }
        append(']')
        append('}')
    }

    fun decode(json: String): PersistedFolioState? = runCatching {
        if (json.isBlank()) return null
        val root = JsonReader(json).parseValue() as? Map<*, *> ?: return null
        val snapshotsRaw = root["snapshots"] as? List<*> ?: return null
        val snapshots = snapshotsRaw.mapNotNull { decodeSnapshot(it as? Map<*, *>) }
        if (snapshots.isEmpty()) return null

        val selectedMonthIndex = root.intValue("selectedMonthIndex", snapshots.lastIndex)
            .coerceIn(0, snapshots.lastIndex)
        val themeName = root.stringOrNull("themeMode")
        val themeMode = enumValueOrNull<FolioThemeMode>(themeName) ?: FolioThemeMode.SYSTEM
        val dynamicColor = root.booleanValue("dynamicColorEnabled", false)
        val currency = FolioCurrency.fromCode(root.stringOrNull("currency"))
        val hasCompletedOnboarding = root.booleanValue("hasCompletedOnboarding", false)
        val hasCompletedTutorial = root.booleanValue("hasCompletedTutorial", false)
        val isSampleDataLoaded = root.booleanValue("isSampleDataLoaded", true)
        val hapticsEnabled = root.booleanValue("hapticsEnabled", true)
        val reducedMotionEnabled = root.booleanValue("reducedMotionEnabled", false)
        val warningThresholdPercent = root.intValue("warningThresholdPercent", 75).coerceIn(50, 95)

        val hasPersistedRecurring = root.containsKey("recurringItems")
        val recurringRaw = root["recurringItems"] as? List<*>
        val recurringItems = recurringRaw
            ?.mapNotNull { decodeRecurringItem(it as? Map<*, *>) }
            ?: emptyList()

        val hasPersistedAccounts = root.containsKey("accounts")
        val accountsRaw = root["accounts"] as? List<*>
        val accounts = accountsRaw
            ?.mapNotNull { decodeAccount(it as? Map<*, *>) }
            ?: emptyList()

        PersistedFolioState(
            snapshots = snapshots,
            selectedMonthIndex = selectedMonthIndex,
            themeMode = themeMode,
            dynamicColorEnabled = dynamicColor,
            currency = currency,
            hasCompletedOnboarding = hasCompletedOnboarding,
            hasCompletedTutorial = hasCompletedTutorial,
            isSampleDataLoaded = isSampleDataLoaded,
            hapticsEnabled = hapticsEnabled,
            reducedMotionEnabled = reducedMotionEnabled,
            warningThresholdPercent = warningThresholdPercent,
            recurringItems = recurringItems,
            hasPersistedRecurring = hasPersistedRecurring,
            accounts = accounts,
            hasPersistedAccounts = hasPersistedAccounts
        )
    }.getOrNull()

    private fun StringBuilder.encodeAccount(account: WalletAccount) {
        append('{')
        appendKey("id"); appendJsonString(account.id); append(',')
        appendKey("name"); appendJsonString(account.name); append(',')
        appendKey("type"); appendJsonString(account.type.name); append(',')
        appendKey("initialBalanceCents"); append(account.initialBalanceCents); append(',')
        appendKey("isArchived"); append(account.isArchived)
        append('}')
    }

    private fun decodeAccount(map: Map<*, *>?): WalletAccount? {
        if (map == null) return null
        val id = map.stringOrNull("id") ?: return null
        val name = map.stringOrNull("name")?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val type = enumValueOrNull<AccountType>(map.stringOrNull("type")) ?: AccountType.CARD
        val initialBalanceCents = map.longValue("initialBalanceCents") ?: 0L
        val isArchived = map.booleanValue("isArchived", false)
        return WalletAccount(
            id = id,
            name = name,
            type = type,
            initialBalanceCents = initialBalanceCents,
            isArchived = isArchived
        )
    }

    private fun StringBuilder.encodeRecurringItem(item: RecurringExpense) {
        append('{')
        appendKey("id"); appendJsonString(item.id); append(',')
        appendKey("name"); appendJsonString(item.name); append(',')
        appendKey("amountCents"); append(item.amountCents); append(',')
        appendKey("categoryId"); appendJsonString(item.categoryId); append(',')
        appendKey("kind"); appendJsonString(item.kind.name); append(',')
        appendKey("billingCycle"); appendJsonString(item.billingCycle.name); append(',')
        appendKey("billingDayOfMonth"); append(item.billingDayOfMonth); append(',')
        appendKey("isActive"); append(item.isActive); append(',')
        appendKey("autoPay"); append(item.autoPay); append(',')
        appendKey("note")
        if (item.note == null) append("null") else appendJsonString(item.note)
        append(',')
        appendKey("paidMonths"); append('[')
        item.paidMonths.sorted().forEachIndexed { idx, ym ->
            if (idx > 0) append(',')
            appendJsonString(ym)
        }
        append(']')
        append('}')
    }

    private fun decodeRecurringItem(map: Map<*, *>?): RecurringExpense? {
        if (map == null) return null
        val id = map.stringOrNull("id") ?: return null
        val name = map.stringOrNull("name")?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val amountCents = map.longValue("amountCents")?.takeIf { it > 0L } ?: return null
        val categoryId = map.stringOrNull("categoryId") ?: "utilities"
        val kind = enumValueOrNull<RecurringKind>(map.stringOrNull("kind")) ?: RecurringKind.SUBSCRIPTION
        val billingCycle = enumValueOrNull<BillingCycle>(map.stringOrNull("billingCycle")) ?: BillingCycle.MONTHLY
        val billingDayOfMonth = map.intValue("billingDayOfMonth", 1).coerceIn(1, 31)
        val isActive = map.booleanValue("isActive", true)
        val autoPay = map.booleanValue("autoPay", true)
        val note = map.stringOrNull("note")
        val paidMonths = (map["paidMonths"] as? List<*>)
            ?.mapNotNull { it as? String }
            ?.toSet()
            ?: emptySet()

        return RecurringExpense(
            id = id,
            name = name,
            amountCents = amountCents,
            categoryId = categoryId,
            kind = kind,
            billingCycle = billingCycle,
            billingDayOfMonth = billingDayOfMonth,
            isActive = isActive,
            autoPay = autoPay,
            note = note,
            paidMonths = paidMonths
        )
    }

    private fun StringBuilder.encodeSnapshot(snap: MonthlyBudgetSnapshot) {
        append('{')
        appendKey("yearMonth"); appendJsonString(snap.yearMonth.toString()); append(',')
        appendKey("monthDisplay"); appendJsonString(snap.monthDisplay); append(',')
        appendKey("shortMonthDisplay"); appendJsonString(snap.shortMonthDisplay); append(',')
        appendKey("totalBudgetCents"); append(snap.totalBudgetCents); append(',')
        appendKey("dayOfMonth"); append(snap.dayOfMonth); append(',')
        appendKey("daysInMonth"); append(snap.daysInMonth); append(',')
        appendKey("dailySpendTotalsCents"); append('[')
        snap.dailySpendTotalsCents.forEachIndexed { idx, v ->
            if (idx > 0) append(',')
            append(v)
        }
        append("],")
        appendKey("categories"); append('[')
        snap.categories.forEachIndexed { cIdx, cat ->
            if (cIdx > 0) append(',')
            encodeCategory(cat)
        }
        append(']')
        append('}')
    }

    private fun StringBuilder.encodeCategory(cat: BudgetCategory) {
        append('{')
        appendKey("id"); appendJsonString(cat.id); append(',')
        appendKey("name"); appendJsonString(cat.name); append(',')
        appendKey("iconKey"); appendJsonString(cat.iconKey.name); append(',')
        appendKey("polygonKind"); appendJsonString(cat.polygonKind.name); append(',')
        appendKey("accentIndex"); append(cat.accentIndex); append(',')
        appendKey("limitCents"); append(cat.limitCents); append(',')
        appendKey("kind"); appendJsonString(cat.kind.name); append(',')
        appendKey("transactions"); append('[')
        cat.transactions.forEachIndexed { tIdx, tx ->
            if (tIdx > 0) append(',')
            encodeTransaction(tx)
        }
        append(']')
        append('}')
    }

    private fun StringBuilder.encodeTransaction(tx: ExpenseTransaction) {
        append('{')
        appendKey("id"); appendJsonString(tx.id); append(',')
        appendKey("categoryId"); appendJsonString(tx.categoryId); append(',')
        appendKey("title"); appendJsonString(tx.title); append(',')
        appendKey("merchant"); appendJsonString(tx.merchant); append(',')
        appendKey("amountCents"); append(tx.amountCents); append(',')
        appendKey("date"); appendJsonString(tx.date.toString()); append(',')
        appendKey("type"); appendJsonString(tx.type.name); append(',')
        appendKey("accountId")
        if (tx.accountId == null) append("null") else appendJsonString(tx.accountId)
        append(',')
        appendKey("transferToAccountId")
        if (tx.transferToAccountId == null) append("null") else appendJsonString(tx.transferToAccountId)
        append(',')
        appendKey("note")
        if (tx.note == null) append("null") else appendJsonString(tx.note)
        append('}')
    }

    private fun decodeSnapshot(map: Map<*, *>?): MonthlyBudgetSnapshot? {
        if (map == null) return null
        val ymStr = map.stringOrNull("yearMonth") ?: return null
        val yearMonth = YearMonth.parse(ymStr)
        val monthDisplay = map.stringOrNull("monthDisplay") ?: return null
        val shortMonthDisplay = map.stringOrNull("shortMonthDisplay") ?: return null
        val totalBudgetCents = map.longValue("totalBudgetCents") ?: return null
        val dayOfMonth = map.intValue("dayOfMonth", 1)
        val daysInMonth = map.intValue("daysInMonth", yearMonth.lengthOfMonth())
        val dailyTotals = (map["dailySpendTotalsCents"] as? List<*>)
            ?.mapNotNull { (it as? Number)?.toLong() }
            ?: emptyList()
        val categoriesRaw = map["categories"] as? List<*> ?: return null
        val categories = categoriesRaw.mapNotNull { decodeCategory(it as? Map<*, *>) }
        if (categories.isEmpty()) return null

        return MonthlyBudgetSnapshot(
            yearMonth = yearMonth,
            monthDisplay = monthDisplay,
            shortMonthDisplay = shortMonthDisplay,
            totalBudgetCents = totalBudgetCents,
            dayOfMonth = dayOfMonth,
            daysInMonth = daysInMonth,
            dailySpendTotalsCents = dailyTotals,
            categories = categories
        )
    }

    private fun decodeCategory(map: Map<*, *>?): BudgetCategory? {
        if (map == null) return null
        val id = map.stringOrNull("id") ?: return null
        val name = map.stringOrNull("name") ?: return null
        val iconKey = enumValueOrNull<CategoryIconKey>(map.stringOrNull("iconKey"))
            ?: CategoryIconKey.OTHER
        val polygonKind = enumValueOrNull<FolioPolygonKind>(map.stringOrNull("polygonKind"))
            ?: FolioPolygonKind.CIRCLE
        val accentIndex = map.intValue("accentIndex", 0)
        val limitCents = map.longValue("limitCents") ?: return null
        val kind = enumValueOrNull<TransactionType>(map.stringOrNull("kind")) ?: TransactionType.EXPENSE
        val txRaw = map["transactions"] as? List<*> ?: emptyList<Any>()
        val transactions = txRaw.mapNotNull { decodeTransaction(it as? Map<*, *>) }

        return BudgetCategory(
            id = id,
            name = name,
            iconKey = iconKey,
            polygonKind = polygonKind,
            accentIndex = accentIndex,
            limitCents = limitCents,
            transactions = transactions,
            kind = kind
        )
    }

    private fun decodeTransaction(map: Map<*, *>?): ExpenseTransaction? {
        if (map == null) return null
        val id = map.stringOrNull("id") ?: return null
        val categoryId = map.stringOrNull("categoryId") ?: return null
        val title = map.stringOrNull("title") ?: ""
        val merchant = map.stringOrNull("merchant") ?: ""
        val amountCents = map.longValue("amountCents") ?: return null
        val dateStr = map.stringOrNull("date") ?: return null
        val date = LocalDate.parse(dateStr)
        val note = map.stringOrNull("note")
        val type = enumValueOrNull<TransactionType>(map.stringOrNull("type")) ?: TransactionType.EXPENSE
        val accountId = map.stringOrNull("accountId")
        val transferToAccountId = map.stringOrNull("transferToAccountId")

        return ExpenseTransaction(
            id = id,
            categoryId = categoryId,
            title = title,
            merchant = merchant,
            amountCents = amountCents,
            date = date,
            note = note,
            type = type,
            accountId = accountId,
            transferToAccountId = transferToAccountId
        )
    }

    private fun StringBuilder.appendKey(key: String) {
        appendJsonString(key)
        append(':')
    }

    private fun StringBuilder.appendJsonString(value: String) {
        append('"')
        for (ch in value) {
            when (ch) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                else -> if (ch.code < 0x20) {
                    append("\\u")
                    append(ch.code.toString(16).padStart(4, '0'))
                } else {
                    append(ch)
                }
            }
        }
        append('"')
    }

    private fun Map<*, *>.stringOrNull(key: String): String? = this[key] as? String

    private fun Map<*, *>.longValue(key: String): Long? = (this[key] as? Number)?.toLong()

    private fun Map<*, *>.intValue(key: String, default: Int): Int =
        (this[key] as? Number)?.toInt() ?: default

    private fun Map<*, *>.booleanValue(key: String, default: Boolean): Boolean =
        (this[key] as? Boolean) ?: default

    private inline fun <reified T : Enum<T>> enumValueOrNull(name: String?): T? {
        if (name == null) return null
        return enumValues<T>().firstOrNull { it.name == name }
    }

    private class JsonReader(private val input: String) {
        private var pos = 0

        fun parseValue(): Any? {
            skipWhitespace()
            if (pos >= input.length) error("Unexpected EOF")
            return when (val ch = input[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't', 'f' -> parseBoolean()
                'n' -> parseNull()
                '-', in '0'..'9' -> parseNumber()
                else -> error("Unexpected char '$ch' at $pos")
            }
        }

        private fun parseObject(): Map<String, Any?> {
            expect('{')
            val map = LinkedHashMap<String, Any?>()
            skipWhitespace()
            if (peek('}')) {
                pos++
                return map
            }
            while (true) {
                skipWhitespace()
                val key = parseString()
                skipWhitespace()
                expect(':')
                val value = parseValue()
                map[key] = value
                skipWhitespace()
                if (peek('}')) {
                    pos++
                    return map
                }
                expect(',')
            }
        }

        private fun parseArray(): List<Any?> {
            expect('[')
            val list = ArrayList<Any?>()
            skipWhitespace()
            if (peek(']')) {
                pos++
                return list
            }
            while (true) {
                list.add(parseValue())
                skipWhitespace()
                if (peek(']')) {
                    pos++
                    return list
                }
                expect(',')
            }
        }

        private fun parseString(): String {
            expect('"')
            val sb = StringBuilder()
            while (pos < input.length) {
                val ch = input[pos++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= input.length) error("Unterminated escape")
                        when (val esc = input[pos++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (pos + 4 > input.length) error("Invalid unicode escape")
                                val hex = input.substring(pos, pos + 4)
                                pos += 4
                                sb.append(hex.toInt(16).toChar())
                            }
                            else -> error("Unknown escape \\$esc")
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            error("Unterminated string")
        }

        private fun parseNumber(): Number {
            val start = pos
            if (input[pos] == '-') pos++
            while (pos < input.length && input[pos].isDigit()) pos++
            var isFloat = false
            if (pos < input.length && input[pos] == '.') {
                isFloat = true
                pos++
                while (pos < input.length && input[pos].isDigit()) pos++
            }
            if (pos < input.length && (input[pos] == 'e' || input[pos] == 'E')) {
                isFloat = true
                pos++
                if (pos < input.length && (input[pos] == '+' || input[pos] == '-')) pos++
                while (pos < input.length && input[pos].isDigit()) pos++
            }
            val raw = input.substring(start, pos)
            return if (isFloat) raw.toDouble() else raw.toLong()
        }

        private fun parseBoolean(): Boolean {
            return if (input.startsWith("true", pos)) {
                pos += 4
                true
            } else if (input.startsWith("false", pos)) {
                pos += 5
                false
            } else {
                error("Invalid boolean at $pos")
            }
        }

        private fun parseNull(): Any? {
            if (input.startsWith("null", pos)) {
                pos += 4
                return null
            }
            error("Invalid null at $pos")
        }

        private fun skipWhitespace() {
            while (pos < input.length && input[pos].isWhitespace()) pos++
        }

        private fun peek(expected: Char): Boolean = pos < input.length && input[pos] == expected

        private fun expect(expected: Char) {
            if (pos >= input.length || input[pos] != expected) {
                error("Expected '$expected' at $pos")
            }
            pos++
        }
    }
}
