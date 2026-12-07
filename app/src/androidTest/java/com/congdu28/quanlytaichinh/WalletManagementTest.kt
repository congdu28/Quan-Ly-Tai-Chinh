package com.congdu28.quanlytaichinh

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.time.LocalDate
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WalletManagementTest {
    @Test fun archiveAndAdjustmentPreserveHistoryAndRejectStaleChanges() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.inMemoryDatabaseBuilder(context, FinanceDatabase::class.java).build()
        try {
            val dao = db.finance()
            val today = LocalDate.now().toEpochDay()
            dao.insert(Wallet(1, "Tiền mặt", 500_000))
            dao.insert(Wallet(2, "Ngân hàng", 100_000))
            assertTrue(db.saveLedgerEntry(Entry(type = EntryType.TRANSFER, amount = 100_000, walletId = 1, targetId = 2, day = today)))
            val transfer = dao.entries().single()
            assertEquals(400_000L, dao.walletBalance(1))
            assertEquals(200_000L, dao.walletBalance(2))
            assertFalse(db.setWalletArchived(1, true))
            assertEquals(1, dao.renameWallet(1, "Quỹ tiền mặt"))
            assertEquals(transfer, dao.entry(transfer.id))

            val attempts = List(2) { async { db.adjustWallet(1, 400_000, 0, "Đối soát ví", today) } }
            assertEquals(1, attempts.count { it.await() })
            assertTrue(db.setWalletArchived(1, true))
            val archived = db.readFinance().ledger
            assertEquals(listOf(2L), archived.activeWallets.map(Wallet::id))
            assertEquals(0L, archived.balances[1])
            val adjustment = archived.entries.single { it.type == EntryType.ADJUSTMENT }
            assertEquals(-400_000L, adjustment.amount)
            assertEquals("Đối soát ví", adjustment.note)
            assertFalse(db.saveLedgerEntry(adjustment.copy(type = EntryType.INCOME, amount = 400_000)))
            assertFalse(deleteEntryAndReopenBill(db, adjustment.id))
            assertFalse(db.saveLedgerEntry(Entry(type = EntryType.INCOME, amount = 100_000, walletId = 1, day = today)))
            assertFalse(db.saveLedgerEntry(Entry(type = EntryType.TRANSFER, amount = 100_000, walletId = 2, targetId = 1, day = today)))
            val payment = Bill(title = "Điện", amount = 100_000, dueDay = today, repeat = BillRepeat.ONCE, monthAnchor = 1)
            val bill = payment.copy(id = dao.insertBill(payment))
            assertFalse(payBill(db, bill, 1, 100_000, today))
            assertTrue(db.saveLedgerEntry(transfer.copy(note = "Chuyển sang ngân hàng")))
            assertTrue(requireNotNull(dao.wallet(1)).archived)

            assertTrue(deleteEntryAndReopenBill(db, transfer.id))
            assertFalse(requireNotNull(dao.wallet(1)).archived)
            assertEquals(100_000L, dao.walletBalance(1))
            assertTrue(db.adjustWallet(1, 100_000, -50_000, "Kiểm kê", today))
            assertFalse(db.setWalletArchived(1, true))
            assertEquals(-50_000L, db.readFinance().ledger.balances[1])
        } finally {
            db.close()
        }
    }
}
