package com.congdu28.quanlytaichinh

import androidx.room.withTransaction

internal fun walletDifference(current: Long, actual: Long): Long? {
    if (actual !in -MAX_AMOUNT..MAX_AMOUNT || current !in (actual - MAX_AMOUNT)..(actual + MAX_AMOUNT)) return null
    return actual - current
}

internal suspend fun FinanceDatabase.setWalletArchived(walletId: Long, archived: Boolean): Boolean = withTransaction {
    val dao = finance()
    if (archived && dao.walletBalance(walletId) != 0L) return@withTransaction false
    dao.setWalletArchived(walletId, archived) > 0
}

internal suspend fun FinanceDatabase.adjustWallet(walletId: Long, expected: Long, actual: Long, reason: String, day: Long, timeMinutes: Int = -1): Boolean {
    val note = reason.trim()
    val difference = walletDifference(expected, actual)
    if (difference == null || difference == 0L || note.length !in 1..100) return false
    return withTransaction {
        val dao = finance()
        if (dao.wallet(walletId)?.archived != false || dao.walletBalance(walletId) != expected) return@withTransaction false
        dao.insert(Entry(type = EntryType.ADJUSTMENT, amount = difference, walletId = walletId, note = note, day = day, timeMinutes = timeMinutes))
        true
    }
}

internal suspend fun FinanceDatabase.saveLedgerEntry(entry: Entry): Boolean = withTransaction {
    val dao = finance()
    if (entry.type == EntryType.ADJUSTMENT || entry.amount !in 1..MAX_AMOUNT) return@withTransaction false
    if (entry.type == EntryType.TRANSFER) {
        if (entry.targetId == null || entry.targetId == entry.walletId) return@withTransaction false
    } else if (entry.targetId != null) return@withTransaction false
    val previous = if (entry.id == 0L) null else dao.entry(entry.id) ?: return@withTransaction false
    if (previous?.type == EntryType.ADJUSTMENT) return@withTransaction false
    val previousWallets = listOfNotNull(previous?.walletId, previous?.targetId)
    val walletIds = listOfNotNull(entry.walletId, entry.targetId)
    for (id in walletIds) {
        val wallet = dao.wallet(id) ?: return@withTransaction false
        if (wallet.archived && id !in previousWallets) return@withTransaction false
    }
    if (previous == null) {
        dao.insert(entry)
    } else {
        if (entry.type != EntryType.EXPENSE && dao.billForEntry(entry.id) != null) return@withTransaction false
        if (entry.type != EntryType.INCOME && dao.receivableForEntry(entry.id) != null) return@withTransaction false
        if (dao.update(entry) == 0) return@withTransaction false
        dao.reopenChangedWallets((previousWallets + walletIds).distinct())
    }
    true
}

internal suspend fun FinanceDao.reopenChangedWallets(walletIds: List<Long>) {
    for (id in walletIds) {
        if (wallet(id)?.archived == true && walletBalance(id) != 0L) setWalletArchived(id, false)
    }
}
