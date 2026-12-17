package com.congdu28.quanlytaichinh

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import androidx.room.Upsert
import androidx.room.migration.Migration
import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

enum class EntryType(val label: String, val categories: List<String>) {
    EXPENSE("Khoản chi", listOf("Ăn uống", "Đi lại", "Mua sắm", "Hóa đơn", "Sức khỏe", "Khác")),
    INCOME("Khoản thu", listOf("Lương", "Thưởng", "Thu nợ", "Thu nhập thêm", "Khác")),
    TRANSFER("Chuyển ví", emptyList()),
    ADJUSTMENT("Điều chỉnh số dư", emptyList())
}

@Entity
data class Wallet(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val opening: Long,
    @ColumnInfo(defaultValue = "0") val archived: Boolean = false
)

@Entity(
    foreignKeys = [
        ForeignKey(entity = Wallet::class, parentColumns = ["id"], childColumns = ["walletId"]),
        ForeignKey(entity = Wallet::class, parentColumns = ["id"], childColumns = ["targetId"])
    ],
    indices = [Index("walletId"), Index("targetId")]
)
data class Entry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: EntryType,
    val amount: Long,
    val walletId: Long,
    val targetId: Long? = null,
    val category: String = "",
    val note: String = "",
    val day: Long = LocalDate.now().toEpochDay(),
    @ColumnInfo(defaultValue = "-1") val timeMinutes: Int = -1
)

@Dao
interface FinanceDao {
    @Query("SELECT * FROM Wallet ORDER BY id") suspend fun wallets(): List<Wallet>
    @Query("SELECT * FROM Wallet WHERE id = :id") suspend fun wallet(id: Long): Wallet?
    @Query("UPDATE Wallet SET name = :name WHERE id = :id") suspend fun renameWallet(id: Long, name: String): Int
    @Query("UPDATE Wallet SET archived = :archived WHERE id = :id") suspend fun setWalletArchived(id: Long, archived: Boolean): Int
    @Query("""
        SELECT opening + COALESCE((
            SELECT SUM(CASE
                WHEN type = 'TRANSFER' AND targetId = :id THEN amount
                WHEN type IN ('INCOME', 'ADJUSTMENT') THEN amount
                ELSE -amount
            END)
            FROM Entry WHERE walletId = :id OR (type = 'TRANSFER' AND targetId = :id)
        ), 0) FROM Wallet WHERE id = :id
    """)
    suspend fun walletBalance(id: Long): Long?
    @Query("SELECT * FROM Entry ORDER BY day DESC, timeMinutes DESC, id DESC") suspend fun entries(): List<Entry>
    @Query("SELECT * FROM Entry WHERE id = :id") suspend fun entry(id: Long): Entry?
    @Query("SELECT * FROM Entry WHERE timeMinutes = -1") suspend fun entriesMissingTime(): List<Entry>
    @Query("UPDATE Entry SET timeMinutes = :timeMinutes WHERE id = :id") suspend fun updateEntryTime(id: Long, timeMinutes: Int): Int
    @Query("SELECT * FROM Bill ORDER BY dueDay, id") suspend fun bills(): List<Bill>
    @Query("SELECT * FROM Bill WHERE id = :id") suspend fun bill(id: Long): Bill?
    @Query("SELECT * FROM Bill WHERE paidEntryId = :entryId") suspend fun billForEntry(entryId: Long): Bill?
    @Query("SELECT COUNT(*) FROM Bill WHERE paidEntryId IS NULL AND dueDay <= :today") suspend fun dueBillCount(today: Long): Int
    @Insert suspend fun insert(wallet: Wallet)
    @Insert suspend fun insert(entry: Entry): Long
    @Insert suspend fun insert(entries: List<Entry>)
    @Update suspend fun update(entry: Entry): Int
    @Query("DELETE FROM Entry WHERE id = :entryId") suspend fun deleteEntry(entryId: Long): Int
    @Insert suspend fun insertBill(bill: Bill): Long
    @Insert suspend fun insertWallets(wallets: List<Wallet>)
    @Insert suspend fun insertBills(bills: List<Bill>)
    @Query("DELETE FROM Bill") suspend fun clearBills()
    @Query("DELETE FROM Entry") suspend fun clearEntries()
    @Query("DELETE FROM Wallet") suspend fun clearWallets()
    @Query("SELECT * FROM SavedPlan WHERE id = 1") suspend fun savedPlan(): SavedPlan?
    @Upsert suspend fun savePlan(plan: SavedPlan)
    @Query("SELECT * FROM CategoryBudget ORDER BY category") suspend fun budgets(): List<CategoryBudget>
    @Upsert suspend fun saveBudgets(budgets: List<CategoryBudget>)
    @Query("DELETE FROM CategoryBudget") suspend fun clearBudgets()
    @Update suspend fun updateBill(bill: Bill)
    @Query("DELETE FROM Bill WHERE id = :id AND paidEntryId IS NULL") suspend fun deleteUnpaidBill(id: Long): Int
    @Query("SELECT * FROM Receivable ORDER BY CASE WHEN dueDay IS NULL THEN 1 ELSE 0 END, dueDay, id") suspend fun receivables(): List<Receivable>
    @Query("SELECT * FROM Receivable WHERE id = :id") suspend fun receivable(id: Long): Receivable?
    @Query("SELECT * FROM Receivable WHERE receivedEntryId = :entryId") suspend fun receivableForEntry(entryId: Long): Receivable?
    @Query("SELECT COUNT(*) FROM Receivable WHERE receivedEntryId IS NULL AND dueDay IS NOT NULL AND dueDay <= :today") suspend fun dueReceivableCount(today: Long): Int
    @Insert suspend fun insertReceivable(receivable: Receivable): Long
    @Insert suspend fun insertReceivables(receivables: List<Receivable>)
    @Update suspend fun updateReceivable(receivable: Receivable)
    @Query("DELETE FROM Receivable WHERE id = :id AND receivedEntryId IS NULL") suspend fun deletePendingReceivable(id: Long): Int
    @Query("DELETE FROM Receivable") suspend fun clearReceivables()
}

@Database(entities = [Wallet::class, Entry::class, Bill::class, Receivable::class, SavedPlan::class, CategoryBudget::class], version = 6)
abstract class FinanceDatabase : RoomDatabase() {
    abstract fun finance(): FinanceDao

    companion object {
        @Volatile private var instance: FinanceDatabase? = null

        internal val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `Bill` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `amount` INTEGER NOT NULL,
                        `dueDay` INTEGER NOT NULL, `repeat` TEXT NOT NULL, `monthAnchor` INTEGER NOT NULL,
                        `paidEntryId` INTEGER, `nextCreated` INTEGER NOT NULL,
                        FOREIGN KEY(`paidEntryId`) REFERENCES `Entry`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT
                    )
                """.trimIndent())
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_Bill_paidEntryId` ON `Bill` (`paidEntryId`)")
            }
        }

        internal val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS SavedPlan (id INTEGER NOT NULL PRIMARY KEY, payday INTEGER, reserve INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS CategoryBudget (category TEXT NOT NULL PRIMARY KEY, amount INTEGER NOT NULL)")
            }
        }

        internal val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE Wallet ADD COLUMN archived INTEGER NOT NULL DEFAULT 0")
            }
        }

        internal val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE Entry ADD COLUMN timeMinutes INTEGER NOT NULL DEFAULT -1")
            }
        }

        internal val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `Receivable` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `amount` INTEGER NOT NULL,
                        `dueDay` INTEGER, `note` TEXT NOT NULL, `receivedEntryId` INTEGER,
                        FOREIGN KEY(`receivedEntryId`) REFERENCES `Entry`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT
                    )
                """.trimIndent())
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_Receivable_receivedEntryId` ON `Receivable` (`receivedEntryId`)")
            }
        }

        internal fun get(context: android.content.Context): FinanceDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, FinanceDatabase::class.java, "finance.db")
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6).build().also { instance = it }
        }
    }
}

internal suspend fun FinanceDatabase.backfillLegacyEntryTimes(): Int = withTransaction {
    val dao = finance()
    var updated = 0
    for (entry in dao.entriesMissingTime()) {
        val recovered = extractTimeMinutesFromText(entry.note) ?: continue
        if (dao.updateEntryTime(entry.id, recovered) > 0) updated++
    }
    updated
}

data class BalancePlan(val payday: Long? = null, val reserve: Long = 0)

@Entity
data class SavedPlan(@PrimaryKey val id: Int = 1, val payday: Long?, val reserve: Long) {
    internal fun toPlan() = BalancePlan(payday, reserve)
}

@Entity
data class CategoryBudget(@PrimaryKey val category: String, val amount: Long)

internal data class FinanceSnapshot(
    val ledger: Ledger = Ledger(),
    val bills: List<Bill> = emptyList(),
    val plan: BalancePlan = BalancePlan(),
    val budgets: List<CategoryBudget> = emptyList(),
    val receivables: List<Receivable> = emptyList()
)

internal enum class SpendingKind(val title: String) {
    TOTAL("Tổng số dư"), AFTER_RESERVE("Còn sau khi để dành"), UNTIL_PAYDAY("Có thể chi đến kỳ lương"), SHORTFALL("Thiếu")
}

internal data class SpendingSummary(val kind: SpendingKind, val amount: Long, val paydayExpired: Boolean, val heldBills: Long = 0)

data class Ledger(val wallets: List<Wallet> = emptyList(), val entries: List<Entry> = emptyList()) {
    val activeWallets: List<Wallet> get() = wallets.filterNot(Wallet::archived)
    val balances: Map<Long, Long> = wallets.associate { it.id to it.opening }.toMutableMap().apply {
        for (entry in this@Ledger.entries) {
            val delta = when (entry.type) {
                EntryType.INCOME, EntryType.ADJUSTMENT -> entry.amount
                EntryType.EXPENSE, EntryType.TRANSFER -> -entry.amount
            }
            computeIfPresent(entry.walletId) { _, balance -> balance + delta }
            if (entry.type == EntryType.TRANSFER) {
                entry.targetId?.let { target -> computeIfPresent(target) { _, balance -> balance + entry.amount } }
            }
        }
    }
    val total = balances.values.sum()
    fun monthTotal(type: EntryType, today: LocalDate): Long {
        val start = today.withDayOfMonth(1).toEpochDay()
        return entries.filter { it.type == type && it.day in start..today.toEpochDay() }.sumOf { it.amount }
    }
    fun available(plan: BalancePlan): Long = total - plan.reserve

    internal fun spendingSummary(plan: BalancePlan, today: LocalDate, bills: List<Bill> = emptyList()): SpendingSummary {
        val currentDay = today.toEpochDay()
        val paydayActive = plan.payday?.let { it >= currentDay } ?: false
        val paydayExpired = plan.payday?.let { it < currentDay } ?: false
        val heldBills = plan.payday?.takeIf { paydayActive }?.let { due -> bills.sumOf { it.amountDueThrough(due) } } ?: 0
        val remaining = available(plan) - heldBills
        val kind = when {
            remaining < 0 && (paydayActive || plan.reserve > 0) -> SpendingKind.SHORTFALL
            paydayActive -> SpendingKind.UNTIL_PAYDAY
            plan.reserve > 0 -> SpendingKind.AFTER_RESERVE
            else -> SpendingKind.TOTAL
        }
        return SpendingSummary(kind, if (kind == SpendingKind.SHORTFALL) -remaining else remaining, paydayExpired, heldBills)
    }
}

const val MAX_AMOUNT = 999_999_999_999L

internal fun resolveDefaultWalletId(wallets: List<Wallet>, preferredId: Long?): Long? =
    preferredId?.takeIf { id -> wallets.any { !it.archived && it.id == id } }

class FinanceModel(application: Application) : AndroidViewModel(application) {
    private val database = FinanceDatabase.get(application)
    private val dao = database.finance()
    private val preferences = application.getSharedPreferences("finance_settings", 0)
    private val legacyPlan = BalancePlan(
        preferences.getLong("payday", Long.MIN_VALUE).takeUnless { it == Long.MIN_VALUE },
        preferences.getLong("reserve", 0)
    )
    internal val snapshot = database.invalidationTracker.createFlow("Wallet", "Entry", "Bill", "Receivable", "SavedPlan", "CategoryBudget")
        .map { database.readFinance(legacyPlan) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FinanceSnapshot(plan = legacyPlan))
    val lockConfig = MutableStateFlow(AppLockConfig.load(preferences))
    val lockEnabled = MutableStateFlow(lockConfig.value.active)
    val privacy = MutableStateFlow(PrivacyPreferences.load(preferences))
    val appearance = MutableStateFlow(AppearancePreferences.load(preferences))
    val defaultWalletId = MutableStateFlow(preferences.getLong("default_wallet_id", -1L).takeIf { it > 0L })
    val categoryCatalog = MutableStateFlow(CategoryCatalog.load(preferences))
    val autoCaptureEnabled = MutableStateFlow(PendingTransactionStore.isEnabled(preferences))
    val autoCaptureAutoSave = MutableStateFlow(PendingTransactionStore.isAutoSaveEnabled(preferences))
    val pendingTransactions = MutableStateFlow(PendingTransactionStore.load(preferences))
    internal val today = MutableStateFlow(LocalDate.now())

    private val preferenceListener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == PendingTransactionStore.KEY_QUEUE) {
            pendingTransactions.value = PendingTransactionStore.load(preferences)
        }
    }

    init {
        preferences.registerOnSharedPreferenceChangeListener(preferenceListener)
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { database.backfillLegacyEntryTimes() }
        }
    }

    override fun onCleared() {
        preferences.unregisterOnSharedPreferenceChangeListener(preferenceListener)
        super.onCleared()
    }
    internal val vietQrImport = MutableStateFlow<VietQrImport>(VietQrImport.Idle)
    internal val receiptImport = MutableStateFlow<ReceiptImport>(ReceiptImport.Idle)
    private val dataFileController = FinanceDataFiles(application, viewModelScope, ::readFinance, ::restoreFinance)
    internal val dataFiles = dataFileController.state
    internal fun openDataFile(uri: android.net.Uri, action: FinanceFileAction) = dataFileController.open(uri, action)
    internal fun dataFilePickerUnavailable() = dataFileController.unavailable()
    internal fun confirmRestore() = dataFileController.restore()
    internal fun dismissRestore() = dataFileController.dismissRestore()
    internal fun consumeFileMessage(message: String) = dataFileController.consumeMessage(message)
    private var qrScan: Job? = null
    private var receiptScan: Job? = null

    internal fun scanVietQrPhoto(photo: android.net.Uri) {
        qrScan?.cancel()
        vietQrImport.value = VietQrImport.Reading
        qrScan = viewModelScope.launch {
            vietQrImport.value = scanVietQr(getApplication(), photo)
        }
    }

    internal fun clearVietQr() {
        qrScan?.cancel()
        vietQrImport.value = VietQrImport.Idle
    }

    internal fun scanReceiptPhoto(photo: android.net.Uri) {
        receiptScan?.cancel()
        receiptImport.value = ReceiptImport.Reading
        receiptScan = viewModelScope.launch {
            receiptImport.value = scanReceipt(getApplication(), photo, today.value)
        }
    }

    internal fun clearReceipt() {
        receiptScan?.cancel()
        receiptImport.value = ReceiptImport.Idle
    }

    fun addWallet(name: String, opening: Long, complete: (Boolean) -> Unit) =
        write(complete) { dao.insert(Wallet(name = name, opening = opening)) }

    internal fun renameWallet(walletId: Long, name: String, complete: (Boolean) -> Unit) = mutate(complete) {
        val trimmed = name.trim()
        trimmed.length in 1..45 && dao.renameWallet(walletId, trimmed) > 0
    }

    internal fun setWalletArchived(walletId: Long, archived: Boolean, complete: (Boolean) -> Unit) =
        mutate({ ok ->
            if (ok && archived && defaultWalletId.value == walletId) setDefaultWallet(null)
            complete(ok)
        }) { database.setWalletArchived(walletId, archived) }

    internal fun adjustWallet(walletId: Long, expected: Long, actual: Long, reason: String, complete: (Boolean) -> Unit) =
        mutate(complete) {
            database.adjustWallet(walletId, expected, actual, reason, LocalDate.now().toEpochDay(), currentTimeMinutes())
        }

    fun save(entry: Entry, complete: (Boolean) -> Unit) = mutate(complete) { database.saveLedgerEntry(entry) }

    fun saveExpenses(entries: List<Entry>, complete: (Boolean) -> Unit) = mutate(complete) {
        database.withTransaction {
            if (entries.any { it.id != 0L || it.type != EntryType.EXPENSE || it.amount !in 1..MAX_AMOUNT ||
                    it.targetId != null || dao.wallet(it.walletId)?.archived != false }) {
                return@withTransaction false
            }
            dao.insert(entries)
            true
        }
    }

    fun remove(entry: Entry, complete: (Boolean) -> Unit) = mutate({ ok ->
        if (ok) {
            BillNotifications.checkSoon(getApplication())
            ReceivableNotifications.checkSoon(getApplication())
        }
        complete(ok)
    }) { deleteEntryAndReopenBill(database, entry.id) }

    internal fun saveBill(request: Bill, complete: (Boolean) -> Unit) = mutateBills(complete) {
        if (request.title.isBlank() || request.amount !in 1..MAX_AMOUNT || request.monthAnchor !in 1..31) return@mutateBills false
        database.withTransaction {
            if (request.id == 0L) {
                dao.insertBill(request)
            } else {
                val current = dao.bill(request.id) ?: return@withTransaction false
                if (current.paidEntryId != null) return@withTransaction false
                dao.updateBill(current.copy(title = request.title, amount = request.amount, dueDay = request.dueDay,
                    repeat = request.repeat, monthAnchor = request.monthAnchor))
            }
            true
        }
    }

    internal fun markBillPaid(bill: Bill, walletId: Long, amount: Long, day: Long, timeMinutes: Int = -1, complete: (Boolean) -> Unit) =
        mutateBills(complete) { payBill(database, bill, walletId, amount, day, timeMinutes) }

    internal fun removeBill(bill: Bill, complete: (Boolean) -> Unit) = mutateBills(complete) { dao.deleteUnpaidBill(bill.id) > 0 }

    internal fun saveReceivable(request: Receivable, complete: (Boolean) -> Unit) = mutateReceivables(complete) {
        val title = request.title.trim()
        val note = request.note.trim()
        if (title.isBlank() || title.length > 70 || request.amount !in 1..MAX_AMOUNT || note.length > 100) {
            return@mutateReceivables false
        }
        database.withTransaction {
            if (request.id == 0L) {
                dao.insertReceivable(request.copy(title = title, note = note, receivedEntryId = null))
            } else {
                val current = dao.receivable(request.id) ?: return@withTransaction false
                if (current.receivedEntryId != null) return@withTransaction false
                dao.updateReceivable(current.copy(title = title, amount = request.amount, dueDay = request.dueDay, note = note))
            }
            true
        }
    }

    internal fun markReceivableCollected(
        receivable: Receivable,
        walletId: Long,
        amount: Long,
        day: Long,
        timeMinutes: Int = -1,
        category: String = "Thu nợ",
        keepRemainder: Boolean = false,
        complete: (Boolean) -> Unit
    ) = mutateReceivables(complete) {
        collectReceivable(database, receivable, walletId, amount, day, timeMinutes, category, keepRemainder)
    }

    internal fun removeReceivable(receivable: Receivable, complete: (Boolean) -> Unit) =
        mutateReceivables(complete) { dao.deletePendingReceivable(receivable.id) > 0 }

    fun updatePlan(value: BalancePlan, complete: (Boolean) -> Unit) =
        write(complete) { dao.savePlan(SavedPlan(payday = value.payday, reserve = value.reserve)) }

    internal fun saveBudgets(budgets: List<CategoryBudget>, complete: (Boolean) -> Unit) = write(complete) {
        database.withTransaction {
            dao.clearBudgets()
            dao.saveBudgets(budgets)
        }
    }

    internal suspend fun readFinance(): FinanceSnapshot = database.readFinance(legacyPlan)

    internal fun restoreFinance(backup: FinanceSnapshot, complete: (Boolean) -> Unit) =
        mutate({ ok ->
            if (ok) {
                BillNotifications.checkSoon(getApplication())
                ReceivableNotifications.checkSoon(getApplication())
            }
            complete(ok)
        }) {
            database.replaceFinance(backup)
            database.backfillLegacyEntryTimes()
            if (resolveDefaultWalletId(backup.ledger.wallets, defaultWalletId.value) == null) {
                setDefaultWallet(null)
            }
            true
        }

    fun updateLock(enabled: Boolean) {
        AppLockConfig.saveEnabled(preferences, enabled)
        if (enabled && !lockConfig.value.hasPassword && !lockConfig.value.biometricEnabled) {
            AppLockConfig.saveBiometricEnabled(preferences, true)
        }
        refreshLockConfig()
    }

    fun updateBiometricLock(enabled: Boolean) {
        AppLockConfig.saveBiometricEnabled(preferences, enabled)
        if (!enabled && !lockConfig.value.hasPassword) {
            AppLockConfig.saveEnabled(preferences, false)
        }
        refreshLockConfig()
    }

    fun updateLockTimeout(timeout: LockTimeout) {
        AppLockConfig.saveTimeout(preferences, timeout)
        refreshLockConfig()
    }

    fun setHideWalletBalances(hidden: Boolean) {
        val next = privacy.value.copy(hideWalletBalances = hidden)
        PrivacyPreferences.save(preferences, next)
        privacy.value = next
    }

    fun setHideSpendingAmounts(hidden: Boolean) {
        val next = privacy.value.copy(hideSpendingAmounts = hidden)
        PrivacyPreferences.save(preferences, next)
        privacy.value = next
    }

    fun updateCategoryCatalog(catalog: CategoryCatalog) {
        CategoryCatalog.save(preferences, catalog)
        categoryCatalog.value = catalog
    }

    fun setAutoCaptureEnabled(enabled: Boolean) {
        PendingTransactionStore.setEnabled(preferences, enabled)
        autoCaptureEnabled.value = enabled
    }

    fun setAutoCaptureAutoSave(enabled: Boolean) {
        PendingTransactionStore.setAutoSaveEnabled(preferences, enabled)
        autoCaptureAutoSave.value = enabled
    }

    fun dismissPendingTransaction(id: String) {
        pendingTransactions.value = PendingTransactionStore.remove(preferences, id)
    }

    fun togglePendingTransactionType(id: String) {
        pendingTransactions.value = PendingTransactionStore.toggleType(preferences, id, categoryCatalog.value)
    }

    fun refreshPendingTransactions() {
        pendingTransactions.value = PendingTransactionStore.load(preferences)
    }

    fun setAppPassword(password: String, enableLock: Boolean = true) {
        AppLockConfig.savePassword(preferences, password)
        if (enableLock) AppLockConfig.saveEnabled(preferences, true)
        refreshLockConfig()
    }

    fun removeAppPassword() {
        AppLockConfig.clearPassword(preferences)
        if (!lockConfig.value.biometricEnabled) {
            AppLockConfig.saveEnabled(preferences, false)
        }
        refreshLockConfig()
    }

    fun verifyAppPassword(password: String): Boolean = AppLockConfig.verifyPassword(preferences, password)

    private fun refreshLockConfig() {
        val next = AppLockConfig.load(preferences)
        lockConfig.value = next
        lockEnabled.value = next.active
    }

    fun updateAppearance(value: AppearancePreferences) {
        AppearancePreferences.save(preferences, value)
        appearance.value = value
    }

    fun setDefaultWallet(walletId: Long?) {
        preferences.edit().apply {
            if (walletId == null || walletId <= 0L) remove("default_wallet_id")
            else putLong("default_wallet_id", walletId)
        }.apply()
        defaultWalletId.value = walletId?.takeIf { it > 0L }
    }

    private fun write(complete: (Boolean) -> Unit, operation: suspend () -> Unit) = mutate(complete) { operation(); true }

    private fun mutateBills(complete: (Boolean) -> Unit, operation: suspend () -> Boolean) = mutate({ ok ->
        if (ok) BillNotifications.checkSoon(getApplication())
        complete(ok)
    }, operation)

    private fun mutateReceivables(complete: (Boolean) -> Unit, operation: suspend () -> Boolean) = mutate({ ok ->
        if (ok) ReceivableNotifications.checkSoon(getApplication())
        complete(ok)
    }, operation)

    private fun mutate(complete: (Boolean) -> Unit, operation: suspend () -> Boolean) {
        viewModelScope.launch {
            val saved = try {
                operation()
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (_: android.database.sqlite.SQLiteException) {
                false
            }
            complete(saved)
        }
    }
}
