package com.congdu28.quanlytaichinh

import androidx.room.withTransaction
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class Version16FixtureTest {
    @Test fun writesSampleDataUsingVersion16Storage() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("seedVersion16") == "true")
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = FinanceDatabase.get(context)
        val day = LocalDate.of(2026, 3, 28).toEpochDay()
        runBlocking {
            database.withTransaction {
                val dao = database.finance()
                dao.insert(Wallet(name = "Tiền mặt", opening = 500_000))
                val wallet = dao.wallets().single()
                dao.insert(listOf(10_000L, 45_000L, 55_000L).map {
                    Entry(type = EntryType.EXPENSE, amount = it, walletId = wallet.id, category = "Ăn uống", day = day)
                })
                val paymentId = dao.insert(
                    Entry(type = EntryType.EXPENSE, amount = 100_000, walletId = wallet.id, category = "Hóa đơn", note = "Tiền điện", day = day)
                )
                dao.insertBill(Bill(title = "Tiền điện", amount = 100_000, dueDay = day, repeat = BillRepeat.ONCE,
                    monthAnchor = 28, paidEntryId = paymentId))
            }
        }
        check(context.getSharedPreferences("finance_settings", 0).edit().putLong("reserve", 600_000).commit())
    }
}
