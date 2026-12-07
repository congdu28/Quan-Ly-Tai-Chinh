package com.congdu28.quanlytaichinh

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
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
    @Query("SELECT * FROM Wallet ORDER BY id") fun wallets(): Flow<List<Wallet>>
    @Query("SELECT * FROM Entry ORDER BY day DESC, id DESC") fun entries(): Flow<List<Entry>>
    @Insert suspend fun insert(wallet: Wallet)
    @Insert suspend fun insert(entry: Entry)
    @Insert suspend fun insert(entries: List<Entry>)
    @Update suspend fun update(entry: Entry)
    @Delete suspend fun delete(entry: Entry)
}

@Database(entities = [Wallet::class, Entry::class], version = 1)
abstract class FinanceDatabase : RoomDatabase() {
    abstract fun finance(): FinanceDao
}

data class BalancePlan(val payday: Long? = null, val reserve: Long = 0)

internal enum class SpendingKind(val title: String) {
    TOTAL("Tổng số dư"), AFTER_RESERVE("Còn sau khi để dành"), UNTIL_PAYDAY("Có thể chi đến kỳ lương"), SHORTFALL("Thiếu")
}

internal data class SpendingSummary(val kind: SpendingKind, val amount: Long, val paydayExpired: Boolean)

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

    internal fun spendingSummary(plan: BalancePlan, today: LocalDate): SpendingSummary {
        val currentDay = today.toEpochDay()
        val paydayActive = plan.payday?.let { it >= currentDay } ?: false
        val paydayExpired = plan.payday?.let { it < currentDay } ?: false
        val remaining = available(plan)
        val kind = when {
            remaining < 0 && (paydayActive || plan.reserve > 0) -> SpendingKind.SHORTFALL
            paydayActive -> SpendingKind.UNTIL_PAYDAY
            plan.reserve > 0 -> SpendingKind.AFTER_RESERVE
            else -> SpendingKind.TOTAL
        }
        return SpendingSummary(kind, if (kind == SpendingKind.SHORTFALL) -remaining else remaining, paydayExpired)
    }
}

const val MAX_AMOUNT = 999_999_999_999L

class FinanceModel(application: Application) : AndroidViewModel(application) {
    private val database = Room.databaseBuilder(application, FinanceDatabase::class.java, "finance.db").build()
    private val dao = database.finance()
    private val preferences = application.getSharedPreferences("finance_settings", 0)
    val ledger = combine(dao.wallets(), dao.entries(), ::Ledger)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Ledger())
    val plan = MutableStateFlow(BalancePlan(
        preferences.getLong("payday", Long.MIN_VALUE).takeUnless { it == Long.MIN_VALUE },
        preferences.getLong("reserve", 0)
    ))
    val lockEnabled = MutableStateFlow(preferences.getBoolean("biometric", false))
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

    fun save(entry: Entry, complete: (Boolean) -> Unit) = write(complete) {
        if (entry.id == 0L) dao.insert(entry) else dao.update(entry)
    }

    fun saveExpenses(entries: List<Entry>, complete: (Boolean) -> Unit) = write(complete) { dao.insert(entries) }

    fun remove(entry: Entry, complete: (Boolean) -> Unit) = write(complete) { dao.delete(entry) }

    fun updatePlan(value: BalancePlan) {
        preferences.edit().putLong("payday", value.payday ?: Long.MIN_VALUE).putLong("reserve", value.reserve).apply()
        plan.value = value
    }

    fun updateLock(enabled: Boolean) {
        preferences.edit().putBoolean("biometric", enabled).apply()
        lockEnabled.value = enabled
    }

    private fun write(complete: (Boolean) -> Unit, operation: suspend () -> Unit) {
        viewModelScope.launch {
            val saved = try {
                operation()
                true
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (_: android.database.sqlite.SQLiteException) {
                false
            }
            complete(saved)
        }
    }
}
