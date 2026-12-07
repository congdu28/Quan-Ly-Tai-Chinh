package com.congdu28.quanlytaichinh

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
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
import androidx.room.migration.Migration
import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlinx.coroutines.Job

enum class EntryType(val label: String, val categories: List<String>) {
    EXPENSE("Khoản chi", listOf("Ăn uống", "Đi lại", "Mua sắm", "Hóa đơn", "Sức khỏe", "Khác")),
    INCOME("Khoản thu", listOf("Lương", "Thưởng", "Thu nhập thêm", "Khác")),
    TRANSFER("Chuyển ví", emptyList())
}

@Entity
data class Wallet(@PrimaryKey(autoGenerate = true) val id: Long = 0, val name: String, val opening: Long)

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
    val day: Long = LocalDate.now().toEpochDay()
)

@Dao
interface FinanceDao {
    @Query("SELECT * FROM Wallet ORDER BY id") suspend fun wallets(): List<Wallet>
    @Query("SELECT * FROM Entry ORDER BY day DESC, id DESC") suspend fun entries(): List<Entry>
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
    @Update suspend fun updateBill(bill: Bill)
    @Query("DELETE FROM Bill WHERE id = :id AND paidEntryId IS NULL") suspend fun deleteUnpaidBill(id: Long): Int
}

@Database(entities = [Wallet::class, Entry::class, Bill::class], version = 2)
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

        internal fun get(context: android.content.Context): FinanceDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, FinanceDatabase::class.java, "finance.db")
                .addMigrations(MIGRATION_1_2).build().also { instance = it }
        }
    }
}

internal data class FinanceSnapshot(val ledger: Ledger = Ledger(), val bills: List<Bill> = emptyList())

data class BalancePlan(val payday: Long? = null, val reserve: Long = 0)

internal enum class SpendingKind(val title: String) {
    TOTAL("Tổng số dư"), AFTER_RESERVE("Còn sau khi để dành"), UNTIL_PAYDAY("Có thể chi đến kỳ lương"), SHORTFALL("Thiếu")
}

internal data class SpendingSummary(val kind: SpendingKind, val amount: Long, val paydayExpired: Boolean, val heldBills: Long = 0)

data class Ledger(val wallets: List<Wallet> = emptyList(), val entries: List<Entry> = emptyList()) {
    val balances: Map<Long, Long> = wallets.associate { it.id to it.opening }.toMutableMap().apply {
        for (entry in this@Ledger.entries) {
            val delta = if (entry.type == EntryType.INCOME) entry.amount else -entry.amount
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

class FinanceModel(application: Application) : AndroidViewModel(application) {
    private val database = FinanceDatabase.get(application)
    private val dao = database.finance()
    private val preferences = application.getSharedPreferences("finance_settings", 0)
    internal val snapshot = database.invalidationTracker.createFlow("Wallet", "Entry", "Bill").map {
        database.withTransaction { FinanceSnapshot(Ledger(dao.wallets(), dao.entries()), dao.bills()) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FinanceSnapshot())
    val plan = MutableStateFlow(BalancePlan(
        preferences.getLong("payday", Long.MIN_VALUE).takeUnless { it == Long.MIN_VALUE },
        preferences.getLong("reserve", 0)
    ))
    val lockEnabled = MutableStateFlow(preferences.getBoolean("biometric", false))
    internal val today = MutableStateFlow(LocalDate.now())
    internal val vietQrImport = MutableStateFlow<VietQrImport>(VietQrImport.Idle)
    private var qrScan: Job? = null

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

    fun addWallet(name: String, opening: Long, complete: (Boolean) -> Unit) =
        write(complete) { dao.insert(Wallet(name = name, opening = opening)) }

    fun save(entry: Entry, complete: (Boolean) -> Unit) = mutate(complete) {
        database.withTransaction {
            if (entry.id == 0L) {
                dao.insert(entry)
                true
            } else if (entry.type != EntryType.EXPENSE && dao.billForEntry(entry.id) != null) false
            else dao.update(entry) > 0
        }
    }

    fun saveExpenses(entries: List<Entry>, complete: (Boolean) -> Unit) = write(complete) { dao.insert(entries) }

    fun remove(entry: Entry, complete: (Boolean) -> Unit) = mutateBills(complete) { deleteEntryAndReopenBill(database, entry.id) }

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

    internal fun markBillPaid(bill: Bill, walletId: Long, amount: Long, day: Long, complete: (Boolean) -> Unit) =
        mutateBills(complete) { payBill(database, bill, walletId, amount, day) }

    internal fun removeBill(bill: Bill, complete: (Boolean) -> Unit) = mutateBills(complete) { dao.deleteUnpaidBill(bill.id) > 0 }

    fun updatePlan(value: BalancePlan) {
        preferences.edit().putLong("payday", value.payday ?: Long.MIN_VALUE).putLong("reserve", value.reserve).apply()
        plan.value = value
    }

    fun updateLock(enabled: Boolean) {
        preferences.edit().putBoolean("biometric", enabled).apply()
        lockEnabled.value = enabled
    }

    private fun write(complete: (Boolean) -> Unit, operation: suspend () -> Unit) = mutate(complete) { operation(); true }

    private fun mutateBills(complete: (Boolean) -> Unit, operation: suspend () -> Boolean) = mutate({ ok ->
        if (ok) BillNotifications.checkSoon(getApplication())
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
