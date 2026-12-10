package com.congdu28.quanlytaichinh

import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.time.LocalDate
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BillDatabaseTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    @get:Rule val migration = MigrationTestHelper(instrumentation, FinanceDatabase::class.java)

    @Test fun migrationKeepsWalletsAndTransactionsFromVersionOne() {
        val name = "migration-bill-test"
        instrumentation.targetContext.deleteDatabase(name)
        migration.createDatabase(name, 1).use { old ->
            old.execSQL("INSERT INTO `Wallet` (`id`, `name`, `opening`) VALUES (1, 'Tiền mặt', 500000)")
            old.execSQL("INSERT INTO `Entry` (`id`, `type`, `amount`, `walletId`, `category`, `note`, `day`) VALUES (1, 'EXPENSE', 55000, 1, 'Ăn uống', 'Cơm', 20000)")
        }
        migration.runMigrationsAndValidate(name, 2, true, FinanceDatabase.MIGRATION_1_2).use { upgraded ->
            upgraded.query("SELECT opening FROM Wallet WHERE id = 1").use { assertTrue(it.moveToFirst()); assertEquals(500_000L, it.getLong(0)) }
            upgraded.query("SELECT amount, note FROM Entry WHERE id = 1").use {
                assertTrue(it.moveToFirst())
                assertEquals(55_000L, it.getLong(0))
                assertEquals("Cơm", it.getString(1))
            }
            upgraded.query("SELECT COUNT(*) FROM Bill").use { assertTrue(it.moveToFirst()); assertEquals(0, it.getInt(0)) }
        }
    }

    @Test fun repeatedPaymentAndRepaymentCreateOneNextCycle() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(instrumentation.targetContext, FinanceDatabase::class.java).build()
        try {
            val dao = db.finance()
            dao.insert(Wallet(name = "Ví", opening = 500_000))
            val today = LocalDate.now()
            val draft = Bill(title = "Điện", amount = 100_000, dueDay = today.toEpochDay(), repeat = BillRepeat.MONTHLY, monthAnchor = today.dayOfMonth)
            val bill = draft.copy(id = dao.insertBill(draft))
            val attempts = listOf(async { payBill(db, bill, 1, 95_000, today.toEpochDay()) }, async { payBill(db, bill, 1, 95_000, today.toEpochDay()) })
            assertEquals(1, attempts.count { it.await() })
            val paid = dao.entries().single()
            assertEquals(95_000L, paid.amount)
            assertEquals("Hóa đơn", paid.category)
            assertEquals(405_000L, Ledger(dao.wallets(), dao.entries()).total)
            assertEquals(2, dao.bills().size)
            assertEquals(bill.nextDue(), dao.bills().last().dueDay)
            assertEquals(100_000L, dao.bills().last().amount)

            assertTrue(deleteEntryAndReopenBill(db, paid.id))
            assertTrue(dao.entries().isEmpty())
            val reopened = requireNotNull(dao.bill(bill.id))
            assertNull(reopened.paidEntryId)
            assertEquals(100_000L, reopened.amountDueThrough(today.plusMonths(3).toEpochDay()))
            assertTrue(payBill(db, reopened, 1, 100_000, today.toEpochDay()))
            assertEquals(2, dao.bills().size)
            assertEquals(1, dao.entries().size)
            assertFalse(payBill(db, reopened, 1, 100_000, today.toEpochDay()))
        } finally { db.close() }
    }

    @Test fun upgradingAndRestoringKeepsFinancialDataConsistent() = runBlocking {
        val name = "migration-finance-restore-test"
        val context = instrumentation.targetContext
        context.deleteDatabase(name)
        migration.createDatabase(name, 2).use { old ->
            old.execSQL("INSERT INTO Wallet (id, name, opening) VALUES (1, 'Tiền mặt', 500000)")
            old.execSQL("INSERT INTO Entry (id, type, amount, walletId, category, note, day) VALUES (1, 'EXPENSE', 55000, 1, 'Hóa đơn', 'Điện', 20000)")
            old.execSQL("INSERT INTO Bill (id, title, amount, dueDay, repeat, monthAnchor, paidEntryId, nextCreated) VALUES (1, 'Điện', 55000, 20000, 'ONCE', 1, 1, 0)")
        }
        migration.runMigrationsAndValidate(name, 5, true, FinanceDatabase.MIGRATION_2_3, FinanceDatabase.MIGRATION_3_4, FinanceDatabase.MIGRATION_4_5).close()
        val db = Room.databaseBuilder(context, FinanceDatabase::class.java, name).build()
        try {
            val oldPlan = BalancePlan(20002, 100_000)
            val original = db.readFinance(oldPlan)
            assertEquals(445_000L, original.ledger.total)
            assertFalse(original.ledger.wallets.single().archived)
            assertEquals(1L, original.bills.single().paidEntryId)
            val backup = original.copy(budgets = listOf(CategoryBudget("Hóa đơn", 200_000)))
            val badBackup = backup.copy(bills = listOf(backup.bills.single().copy(paidEntryId = 2)))
            try {
                db.replaceFinance(badBackup)
                fail("Expected the invalid bill link to roll back the restore")
            } catch (_: SQLiteConstraintException) {
                assertEquals(original, db.readFinance(oldPlan))
            }
            repeat(2) { db.replaceFinance(backup) }
            assertEquals(backup, db.readFinance())
        } finally { db.close() }
    }

    @Test fun invalidWalletCannotRecordPaymentOrCreateFutureBill() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(instrumentation.targetContext, FinanceDatabase::class.java).build()
        try {
            val dao = db.finance()
            val today = LocalDate.now()
            val draft = Bill(title = "Điện", amount = 100_000, dueDay = today.toEpochDay(), repeat = BillRepeat.MONTHLY, monthAnchor = today.dayOfMonth)
            val bill = draft.copy(id = dao.insertBill(draft))
            try {
                payBill(db, bill, 999, 100_000, today.toEpochDay())
                fail("Unexpected payment with a missing wallet")
            } catch (_: SQLiteConstraintException) {
                assertTrue(dao.entries().isEmpty())
                assertEquals(bill, dao.bills().single())
            }
        } finally { db.close() }
    }
}
