package com.congdu28.quanlytaichinh

import androidx.room.withTransaction
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.io.InputStream
import java.io.Writer
import java.time.LocalDate

internal suspend fun FinanceDatabase.readFinance(legacyPlan: BalancePlan = BalancePlan()): FinanceSnapshot = withTransaction {
    val dao = finance()
    FinanceSnapshot(Ledger(dao.wallets(), dao.entries()), dao.bills(), dao.savedPlan()?.toPlan() ?: legacyPlan, dao.budgets(), dao.receivables())
}

internal suspend fun FinanceDatabase.replaceFinance(backup: FinanceSnapshot) = withTransaction {
    val dao = finance()
    dao.clearBills()
    dao.clearReceivables()
    dao.clearEntries()
    dao.clearWallets()
    dao.clearBudgets()
    dao.insertWallets(backup.ledger.wallets)
    dao.insert(backup.ledger.entries)
    dao.insertBills(backup.bills)
    dao.insertReceivables(backup.receivables)
    dao.saveBudgets(backup.budgets)
    dao.savePlan(SavedPlan(payday = backup.plan.payday, reserve = backup.plan.reserve))
}

internal object FinanceBackup {
    private const val FORMAT = "quan-ly-tai-chinh"
    private const val VERSION = 2
    private const val MAX_CHARS = 32 * 1024 * 1024

    fun encode(data: FinanceSnapshot): String = JSONObject()
        .put("format", FORMAT)
        .put("version", VERSION)
        .put("wallets", JSONArray(data.ledger.wallets.map {
            JSONObject().put("id", it.id).put("name", it.name).put("opening", it.opening).put("archived", it.archived)
        }))
        .put("entries", JSONArray(data.ledger.entries.map {
            JSONObject().put("id", it.id).put("type", it.type.name).put("amount", it.amount)
                .put("walletId", it.walletId).put("targetId", it.targetId ?: JSONObject.NULL)
                .put("category", it.category).put("note", it.note).put("day", it.day)
                .put("timeMinutes", it.timeMinutes)
        }))
        .put("bills", JSONArray(data.bills.map {
            JSONObject().put("id", it.id).put("title", it.title).put("amount", it.amount)
                .put("dueDay", it.dueDay).put("repeat", it.repeat.name).put("monthAnchor", it.monthAnchor)
                .put("paidEntryId", it.paidEntryId ?: JSONObject.NULL).put("nextCreated", it.nextCreated)
        }))
        .put("plan", JSONObject().put("payday", data.plan.payday ?: JSONObject.NULL).put("reserve", data.plan.reserve))
        .put("budgets", JSONArray(data.budgets.map { JSONObject().put("category", it.category).put("amount", it.amount) }))
        .put("receivables", JSONArray(data.receivables.map {
            JSONObject().put("id", it.id).put("title", it.title).put("amount", it.amount)
                .put("dueDay", it.dueDay ?: JSONObject.NULL).put("note", it.note)
                .put("receivedEntryId", it.receivedEntryId ?: JSONObject.NULL)
        }))
        .toString().also { require(it.length <= MAX_CHARS) }

    fun read(input: InputStream): FinanceSnapshot {
        val source = input.bufferedReader(Charsets.UTF_8).use { reader ->
            buildString {
                val buffer = CharArray(8_192)
                while (true) {
                    val count = reader.read(buffer)
                    if (count == -1) break
                    require(length + count <= MAX_CHARS)
                    append(buffer, 0, count)
                }
            }
        }
        return decode(source.removePrefix("\uFEFF"))
    }

    fun decode(source: String): FinanceSnapshot {
        require(source.length <= MAX_CHARS)
        val tokener = JSONTokener(source)
        val root = tokener.nextValue() as? JSONObject ?: throw IllegalArgumentException("root")
        val version = root.integer("version")
        require(tokener.nextClean() == '\u0000' && root.getString("format") == FORMAT && version in 1..VERSION.toLong())
        val wallets = root.objects("wallets") {
            Wallet(integer("id"), getString("name"), integer("opening"), archived = version >= 2 && getBoolean("archived")).also {
                require(it.id > 0 && it.name.isNotBlank() && it.opening in 0..MAX_AMOUNT)
            }
        }
        val walletIds = wallets.map(Wallet::id).toSet()
        require(walletIds.size == wallets.size)
        val entries = root.objects("entries") {
            val timeMinutes = if (has("timeMinutes") && !isNull("timeMinutes")) integer("timeMinutes").toInt() else -1
            Entry(integer("id"), EntryType.valueOf(getString("type")), integer("amount"), integer("walletId"),
                optionalInteger("targetId"), getString("category"), getString("note"), integer("day"), timeMinutes).also {
                require(it.id > 0 && it.walletId in walletIds && it.timeMinutes in -1..1439)
                if (it.type == EntryType.ADJUSTMENT) {
                    require(version >= 2 && it.amount in -MAX_AMOUNT..MAX_AMOUNT && it.amount != 0L && it.note.isNotBlank())
                } else require(it.amount in 1..MAX_AMOUNT)
                require(if (it.type == EntryType.TRANSFER) it.targetId in walletIds && it.targetId != it.walletId else it.targetId == null)
                LocalDate.ofEpochDay(it.day)
            }
        }
        val entriesById = entries.associateBy(Entry::id)
        require(entriesById.size == entries.size)
        val bills = root.objects("bills") {
            val anchor = integer("monthAnchor")
            require(anchor in 1..31)
            Bill(integer("id"), getString("title"), integer("amount"), integer("dueDay"),
                BillRepeat.valueOf(getString("repeat")), anchor.toInt(), optionalInteger("paidEntryId"), getBoolean("nextCreated")).also {
                require(it.id > 0 && it.title.isNotBlank() && it.amount in 1..MAX_AMOUNT)
                require(it.paidEntryId == null || entriesById[it.paidEntryId]?.type == EntryType.EXPENSE)
                LocalDate.ofEpochDay(it.dueDay)
            }
        }
        require(bills.distinctBy(Bill::id).size == bills.size)
        val payments = bills.mapNotNull(Bill::paidEntryId)
        require(payments.toSet().size == payments.size)
        val plan = root.getJSONObject("plan").run {
            BalancePlan(optionalInteger("payday"), integer("reserve")).also {
                require(it.reserve in 0..MAX_AMOUNT)
                it.payday?.let(LocalDate::ofEpochDay)
            }
        }
        val budgets = root.objects("budgets") {
            CategoryBudget(getString("category"), integer("amount")).also {
                require(it.category.isNotBlank() && it.category.length <= 40 && it.amount in 1..MAX_AMOUNT)
            }
        }
        require(budgets.distinctBy(CategoryBudget::category).size == budgets.size)
        val receivables = if (root.has("receivables") && !root.isNull("receivables")) {
            root.objects("receivables") {
                Receivable(
                    integer("id"),
                    getString("title"),
                    integer("amount"),
                    optionalInteger("dueDay"),
                    getString("note"),
                    optionalInteger("receivedEntryId")
                ).also {
                    require(it.id > 0 && it.title.isNotBlank() && it.title.length <= 70 && it.amount in 1..MAX_AMOUNT && it.note.length <= 100)
                    require(it.receivedEntryId == null || entriesById[it.receivedEntryId]?.type == EntryType.INCOME)
                    it.dueDay?.let(LocalDate::ofEpochDay)
                }
            }
        } else emptyList()
        require(receivables.distinctBy(Receivable::id).size == receivables.size)
        val collections = receivables.mapNotNull(Receivable::receivedEntryId)
        require(collections.toSet().size == collections.size)
        val ledger = Ledger(
            wallets.sortedBy(Wallet::id),
            entries.sortedWith(compareByDescending<Entry> { it.day }.thenByDescending { it.timeMinutes }.thenByDescending { it.id })
        )
        require(ledger.wallets.none { it.archived && ledger.balances[it.id] != 0L })
        return FinanceSnapshot(
            ledger,
            bills.sortedWith(compareBy<Bill> { it.dueDay }.thenBy { it.id }),
            plan,
            budgets.sortedBy(CategoryBudget::category),
            receivables.sortedReceivables()
        )
    }

    private fun JSONObject.integer(key: String): Long = when (val value = get(key)) {
        is Int -> value.toLong()
        is Long -> value
        else -> throw IllegalArgumentException(key)
    }

    private fun JSONObject.optionalInteger(key: String): Long? =
        if (get(key) == JSONObject.NULL) null else integer(key)

    private fun <T> JSONObject.objects(key: String, transform: JSONObject.() -> T): List<T> =
        getJSONArray(key).let { array -> List(array.length()) { index -> array.getJSONObject(index).transform() } }
}

internal fun Ledger.writeCsv(writer: Writer) {
    val walletNames = wallets.associate { it.id to it.name }
    fun row(values: List<String>, amountColumn: Int? = null) {
        writer.write(values.mapIndexed { index, cell ->
            val prefix = if (index != amountColumn &&
                (cell.firstOrNull() in listOf('\t', '\r', '\n') || cell.trimStart().firstOrNull() in listOf('=', '+', '-', '@'))) "'" else ""
            "\"$prefix${cell.replace("\"", "\"\"")}\""
        }.joinToString(","))
        writer.write("\r\n")
    }

    writer.write("\uFEFF")
    row(listOf("Ngày", "Giờ", "Loại", "Số tiền (VND)", "Ví", "Ví nhận", "Danh mục", "Ghi chú"))
    entries.forEach {
        row(listOf(LocalDate.ofEpochDay(it.day).toString(), timeText(it.effectiveTimeMinutes()), it.type.label, it.amount.toString(),
            walletNames[it.walletId].orEmpty(), walletNames[it.targetId].orEmpty(), it.category, it.note), amountColumn = 3)
    }
}
