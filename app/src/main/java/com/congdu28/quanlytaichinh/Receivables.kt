package com.congdu28.quanlytaichinh

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.withTransaction
import java.time.LocalDate

@Entity(
    foreignKeys = [ForeignKey(entity = Entry::class, parentColumns = ["id"], childColumns = ["receivedEntryId"], onDelete = ForeignKey.RESTRICT)],
    indices = [Index(value = ["receivedEntryId"], unique = true)]
)
data class Receivable(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val amount: Long,
    val dueDay: Long? = null,
    val note: String = "",
    val receivedEntryId: Long? = null
)

internal data class ReceivableSummary(
    val pendingCount: Int,
    val totalPending: Long,
    val overdueCount: Int,
    val nextDue: Receivable?
)

internal fun List<Receivable>.sortedReceivables(): List<Receivable> =
    sortedWith(compareBy<Receivable> { it.dueDay == null }.thenBy { it.dueDay ?: Long.MAX_VALUE }.thenBy { it.id })

internal fun List<Receivable>.receivableSummary(today: LocalDate): ReceivableSummary {
    val todayEpoch = today.toEpochDay()
    val pending = filter { it.receivedEntryId == null }
    return ReceivableSummary(
        pendingCount = pending.size,
        totalPending = pending.sumOf { it.amount },
        overdueCount = pending.count { it.dueDay != null && it.dueDay < todayEpoch },
        nextDue = sortedReceivables().firstOrNull { it.receivedEntryId == null }
    )
}

internal fun receivableEntryNote(receivable: Receivable): String =
    if (receivable.note.isNotBlank()) "${receivable.title} · ${receivable.note}".take(100)
    else receivable.title.take(100)

internal suspend fun collectReceivable(
    database: FinanceDatabase,
    expected: Receivable,
    walletId: Long,
    amount: Long,
    receivedDay: Long,
    receivedTimeMinutes: Int = -1,
    category: String = "Thu nợ",
    keepRemainder: Boolean = false
): Boolean {
    if (amount !in 1..MAX_AMOUNT || receivedDay > LocalDate.now().toEpochDay() || receivedTimeMinutes !in -1..1439) return false
    val dao = database.finance()
    return database.withTransaction {
        val current = dao.receivable(expected.id) ?: return@withTransaction false
        if (current != expected || current.receivedEntryId != null) return@withTransaction false
        val wallet = dao.wallet(walletId) ?: return@withTransaction false
        if (wallet.archived) return@withTransaction false
        val entryId = dao.insert(
            Entry(
                type = EntryType.INCOME,
                amount = amount,
                walletId = walletId,
                category = category.trim().ifBlank { "Thu nợ" },
                note = receivableEntryNote(current),
                day = receivedDay,
                timeMinutes = receivedTimeMinutes
            )
        )
        if (keepRemainder && amount < current.amount) {
            val remaining = current.amount - amount
            dao.updateReceivable(current.copy(amount = amount, receivedEntryId = entryId))
            dao.insertReceivable(Receivable(title = current.title, amount = remaining, dueDay = current.dueDay, note = current.note))
        } else {
            dao.updateReceivable(current.copy(receivedEntryId = entryId))
        }
        true
    }
}
