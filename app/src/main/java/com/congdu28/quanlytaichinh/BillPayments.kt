package com.congdu28.quanlytaichinh

import androidx.room.withTransaction
import java.time.LocalDate

internal suspend fun payBill(database: FinanceDatabase, expected: Bill, walletId: Long,
                             amount: Long, paymentDay: Long, paymentTimeMinutes: Int = -1): Boolean {
    if (amount !in 1..MAX_AMOUNT || paymentDay > LocalDate.now().toEpochDay()) return false
    val dao = database.finance()
    return database.withTransaction {
        val bill = dao.bill(expected.id) ?: return@withTransaction false
        if (bill != expected || bill.paidEntryId != null) return@withTransaction false
        if (dao.wallet(walletId)?.archived == true) return@withTransaction false
        val entryId = dao.insert(Entry(type = EntryType.EXPENSE, amount = amount, walletId = walletId,
            category = "Hóa đơn", note = bill.title, day = paymentDay, timeMinutes = paymentTimeMinutes))
        val nextDay = if (bill.nextCreated) null else bill.nextDue()
        if (nextDay != null) dao.insertBill(bill.copy(id = 0, dueDay = nextDay, paidEntryId = null, nextCreated = false))
        dao.updateBill(bill.copy(paidEntryId = entryId, nextCreated = bill.nextCreated || nextDay != null))
        true
    }
}

internal suspend fun deleteEntryAndReopenBill(database: FinanceDatabase, entryId: Long): Boolean {
    val dao = database.finance()
    return database.withTransaction {
        val entry = dao.entry(entryId) ?: return@withTransaction false
        if (entry.type == EntryType.ADJUSTMENT) return@withTransaction false
        dao.billForEntry(entryId)?.let { dao.updateBill(it.copy(paidEntryId = null)) }
        dao.receivableForEntry(entryId)?.let { dao.updateReceivable(it.copy(receivedEntryId = null)) }
        if (dao.deleteEntry(entryId) == 0) return@withTransaction false
        dao.reopenChangedWallets(listOfNotNull(entry.walletId, entry.targetId))
        true
    }
}
