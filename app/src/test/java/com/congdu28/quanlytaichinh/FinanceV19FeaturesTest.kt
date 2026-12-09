package com.congdu28.quanlytaichinh

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class FinanceV19FeaturesTest {
    @Test fun lockTimeoutRespectsElapsedTime() {
        assertTrue(shouldLockAfterBackground(0L, LockTimeout.IMMEDIATE))
        assertFalse(shouldLockAfterBackground(15_000L, LockTimeout.SECONDS_30))
        assertTrue(shouldLockAfterBackground(30_000L, LockTimeout.SECONDS_30))
        assertFalse(shouldLockAfterBackground(59_999L, LockTimeout.MINUTES_1))
        assertTrue(shouldLockAfterBackground(60_000L, LockTimeout.MINUTES_1))
        assertFalse(shouldLockAfterBackground(299_000L, LockTimeout.MINUTES_5))
        assertTrue(shouldLockAfterBackground(300_000L, LockTimeout.MINUTES_5))
    }

    @Test fun displayMoneyMasksWhenPrivacyEnabled() {
        assertEquals("•••••• ₫", displayMoney(1_500_000L, hidden = true))
        assertEquals(money(1_500_000L), displayMoney(1_500_000L, hidden = false))
    }

    @Test fun customCategoriesPersistAndMatchVoiceKeywords() {
        val initial = CategoryCatalog()
        val added = initial.upsert(EntryType.EXPENSE, "Cà phê", "highland, matcha, phuc long").getOrThrow()
        assertTrue("Cà phê" in added.categoriesFor(EntryType.EXPENSE))
        assertEquals("Khác", added.categoriesFor(EntryType.EXPENSE).last())

        val decoded = CategoryCatalog.decode(added.encode())
        assertEquals(added, decoded)

        val wallet = Wallet(id = 1, name = "Tiền mặt", opening = 0)
        val parsed = suggestExpenses("Uống matcha 45k", listOf(wallet), LocalDate.of(2026, 12, 9), categoryCatalog = decoded)
        assertEquals("Cà phê", parsed.items.single().category)

        assertTrue(decoded.upsert(EntryType.EXPENSE, "Ăn uống", "").isFailure)
        assertTrue(decoded.remove(EntryType.EXPENSE, "Cà phê").custom.isEmpty())
    }

    @Test fun analyticsComputesCategorySharesAndSixMonthCashflow() {
        val wallet = Wallet(id = 1, name = "Tiền mặt", opening = 0)
        val today = LocalDate.of(2026, 12, 9)
        val ledger = Ledger(
            wallets = listOf(wallet),
            entries = listOf(
                Entry(1, EntryType.INCOME, 10_000_000, wallet.id, category = "Lương", day = LocalDate.of(2026, 12, 1).toEpochDay()),
                Entry(2, EntryType.EXPENSE, 600_000, wallet.id, category = "Ăn uống", day = LocalDate.of(2026, 12, 5).toEpochDay()),
                Entry(3, EntryType.EXPENSE, 400_000, wallet.id, category = "Đi lại", day = LocalDate.of(2026, 12, 6).toEpochDay()),
                Entry(4, EntryType.EXPENSE, 500_000, wallet.id, category = "Ăn uống", day = LocalDate.of(2026, 11, 5).toEpochDay()),
                Entry(5, EntryType.EXPENSE, 200_000, wallet.id, category = "Mua sắm", day = LocalDate.of(2026, 7, 15).toEpochDay())
            )
        )
        val shares = buildCategoryShares(ledger.monthlySpending(today))
        assertEquals(2, shares.size)
        assertEquals("Ăn uống", shares[0].category)
        assertEquals(60f, shares[0].sharePercent, 0.1f)
        assertEquals(20, shares[0].changePercent)
        assertEquals("Đi lại", shares[1].category)
        assertEquals(40f, shares[1].sharePercent, 0.1f)
        assertNull(shares[1].changePercent)

        val cashflow = ledger.sixMonthCashflow(today)
        assertEquals(6, cashflow.size)
        assertEquals("T7", cashflow.first().label)
        assertEquals(200_000L, cashflow.first().expense)
        assertEquals("T12", cashflow.last().label)
        assertEquals(10_000_000L, cashflow.last().income)
        assertEquals(1_000_000L, cashflow.last().expense)
        assertEquals(9_000_000L, cashflow.last().net)
    }

    @Test fun bankNotificationParserExtractsTransactionsAndIgnoresNoise() {
        val zone = ZoneId.of("Asia/Ho_Chi_Minh")
        val ts = LocalDate.of(2026, 12, 9).atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
        val catalog = CategoryCatalog().upsert(EntryType.EXPENSE, "Cà phê", "highland").getOrThrow()

        val vcbExpense = BankNotificationParser.parse(
            packageName = "com.VCB",
            title = "Biến động số dư",
            body = "TK 0011xxxx -55,000 VND luc 12:00. SD: 12,345,000 VND. ND: Thanh toan Highland Coffee",
            timestampMs = ts,
            categoryCatalog = catalog,
            zone = zone
        )
        assertNotNull(vcbExpense)
        assertEquals(EntryType.EXPENSE, vcbExpense!!.type)
        assertEquals(55_000L, vcbExpense.amount)
        assertEquals("Vietcombank", vcbExpense.sourceApp)
        assertEquals("Cà phê", vcbExpense.category)

        val tcbIncome = BankNotificationParser.parse(
            packageName = "vn.com.techcombank.bb.app",
            title = "Techcombank",
            body = "Tài khoản +15,000,000 VND. Số dư: 25,000,000 VND. Nội dung: Tra luong thang 12",
            timestampMs = ts,
            categoryCatalog = catalog,
            zone = zone
        )
        assertNotNull(tcbIncome)
        assertEquals(EntryType.INCOME, tcbIncome!!.type)
        assertEquals(15_000_000L, tcbIncome.amount)

        val momoExpense = BankNotificationParser.parse(
            packageName = "com.mservice.momotransfer",
            title = "Thanh toán thành công",
            body = "Bạn đã thanh toán 45.000đ tại Cơm Tấm Sài Gòn",
            timestampMs = ts,
            categoryCatalog = catalog,
            zone = zone
        )
        assertNotNull(momoExpense)
        assertEquals(EntryType.EXPENSE, momoExpense!!.type)
        assertEquals(45_000L, momoExpense.amount)
        assertEquals("Ăn uống", momoExpense.category)

        val otpIgnored = BankNotificationParser.parse(
            packageName = "com.VCB",
            title = "Mã xác thực OTP",
            body = "Ma OTP cua quy khach la 482910 cho giao dich 500,000 VND",
            timestampMs = ts,
            zone = zone
        )
        assertNull(otpIgnored)

        val unknownAppIgnored = BankNotificationParser.parse(
            packageName = "com.example.chatapp",
            title = "Tin nhắn",
            body = "-50,000 VND",
            timestampMs = ts,
            zone = zone
        )
        assertNull(unknownAppIgnored)
    }
}
