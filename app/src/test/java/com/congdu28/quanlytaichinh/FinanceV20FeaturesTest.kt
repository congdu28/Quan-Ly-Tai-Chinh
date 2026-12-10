package com.congdu28.quanlytaichinh

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.StringWriter
import java.time.LocalDate
import java.time.ZoneId

class FinanceV20FeaturesTest {
    @Test fun privacyPreferencesMaskWalletAndSpendingIndependently() {
        val walletOnly = PrivacyPreferences(hideWalletBalances = true, hideSpendingAmounts = false)
        assertTrue(walletOnly.hideWalletBalances)
        assertFalse(walletOnly.hideSpendingAmounts)
        assertEquals("•••••• ₫", displayMoney(5_000_000L, walletOnly.hideWalletBalances))
        assertEquals(money(45_000L), displayMoney(45_000L, walletOnly.hideSpendingAmounts))

        val spendingOnly = PrivacyPreferences(hideWalletBalances = false, hideSpendingAmounts = true)
        assertEquals(money(5_000_000L), displayMoney(5_000_000L, spendingOnly.hideWalletBalances))
        assertEquals("•••••• ₫", displayMoney(45_000L, spendingOnly.hideSpendingAmounts))
    }

    @Test fun periodReportComputesWeeklyMonthlyAndYearlyAnalytics() {
        val wallet = Wallet(id = 1, name = "Tiền mặt", opening = 0)
        // Wednesday 2026-12-09 (Monday of that week is 2026-12-07)
        val today = LocalDate.of(2026, 12, 9)
        val ledger = Ledger(
            wallets = listOf(wallet),
            entries = listOf(
                // This week: Mon Dec 7 & Wed Dec 9
                Entry(1, EntryType.INCOME, 2_000_000, wallet.id, category = "Lương", day = LocalDate.of(2026, 12, 7).toEpochDay()),
                Entry(2, EntryType.EXPENSE, 120_000, wallet.id, category = "Ăn uống", day = LocalDate.of(2026, 12, 7).toEpochDay()),
                Entry(3, EntryType.EXPENSE, 80_000, wallet.id, category = "Đi lại", day = LocalDate.of(2026, 12, 9).toEpochDay()),
                // Last week: Mon Nov 30 & Wed Dec 2
                Entry(4, EntryType.EXPENSE, 100_000, wallet.id, category = "Ăn uống", day = LocalDate.of(2026, 12, 2).toEpochDay()),
                // Earlier in year 2026: Mar 2026
                Entry(5, EntryType.INCOME, 8_000_000, wallet.id, category = "Thưởng", day = LocalDate.of(2026, 3, 15).toEpochDay()),
                Entry(6, EntryType.EXPENSE, 500_000, wallet.id, category = "Mua sắm", day = LocalDate.of(2026, 3, 20).toEpochDay()),
                // Previous year 2025: same period Jan 1..Dec 9, 2025
                Entry(7, EntryType.EXPENSE, 300_000, wallet.id, category = "Mua sắm", day = LocalDate.of(2025, 5, 10).toEpochDay()),
                // Out of range later in Dec 2025 (should not be included in previousStart..previousEnd)
                Entry(8, EntryType.EXPENSE, 999_000, wallet.id, category = "Mua sắm", day = LocalDate.of(2025, 12, 20).toEpochDay())
            )
        )

        val weekly = ledger.periodReport(StatsPeriod.WEEK, today)
        assertEquals(LocalDate.of(2026, 12, 7), weekly.start)
        assertEquals(today, weekly.end)
        assertEquals(LocalDate.of(2026, 11, 30), weekly.previousStart)
        assertEquals(LocalDate.of(2026, 12, 2), weekly.previousEnd)
        assertEquals(2_000_000L, weekly.totalIncome)
        assertEquals(200_000L, weekly.totalExpense)
        assertEquals(1_800_000L, weekly.net)
        assertEquals(7, weekly.trend.size)
        assertEquals(listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN"), weekly.trend.map { it.label })
        assertEquals(2_000_000L, weekly.trend[0].income)
        assertEquals(120_000L, weekly.trend[0].expense)
        assertFalse(weekly.trend[0].highlight)
        assertEquals(80_000L, weekly.trend[2].expense)
        assertTrue(weekly.trend[2].highlight)
        assertEquals(100_000L, weekly.categories.first { it.category == "Ăn uống" }.previous)

        val monthly = ledger.periodReport(StatsPeriod.MONTH, today)
        assertEquals(LocalDate.of(2026, 12, 1), monthly.start)
        assertEquals(6, monthly.trend.size)
        assertTrue(monthly.trend.last().highlight)
        assertEquals(2_000_000L, monthly.totalIncome)
        assertEquals(300_000L, monthly.totalExpense)

        val yearly = ledger.periodReport(StatsPeriod.YEAR, today)
        assertEquals(LocalDate.of(2026, 1, 1), yearly.start)
        assertEquals(LocalDate.of(2025, 1, 1), yearly.previousStart)
        assertEquals(LocalDate.of(2025, 12, 9), yearly.previousEnd)
        assertEquals(10_000_000L, yearly.totalIncome)
        assertEquals(800_000L, yearly.totalExpense)
        assertEquals(12, yearly.trend.size)
        assertEquals((1..12).map(Int::toString), yearly.trend.map { it.label })
        assertEquals(8_000_000L, yearly.trend[2].income)
        assertEquals(500_000L, yearly.trend[2].expense)
        assertTrue(yearly.trend[11].highlight)
        assertEquals(300_000L, yearly.categories.first { it.category == "Mua sắm" }.previous)

        // Leap day clamped to non-leap previous year
        val leapDay = LocalDate.of(2024, 2, 29)
        val leapYearReport = ledger.periodReport(StatsPeriod.YEAR, leapDay)
        assertEquals(LocalDate.of(2023, 2, 28), leapYearReport.previousEnd)
    }

    @Test fun autoCaptureSelectsWalletDeduplicatesAndConvertsToEntry() {
        val archived = Wallet(id = 1, name = "Ví cũ", opening = 0, archived = true)
        val cash = Wallet(id = 2, name = "Tiền mặt", opening = 0)
        val bank = Wallet(id = 3, name = "Ngân hàng", opening = 0)

        assertEquals(3L, selectAutoCaptureWalletId(listOf(archived, cash, bank), preferredDefaultId = 3L))
        assertEquals(2L, selectAutoCaptureWalletId(listOf(archived, cash, bank), preferredDefaultId = 1L))
        assertEquals(2L, selectAutoCaptureWalletId(listOf(archived, cash, bank), preferredDefaultId = null))
        assertNull(selectAutoCaptureWalletId(listOf(archived), preferredDefaultId = 1L))
        assertNull(selectAutoCaptureWalletId(emptyList(), preferredDefaultId = null))

        val (firstList, addedFirst) = appendDedupKey(emptyList(), "k1", maxSize = 2)
        assertTrue(addedFirst)
        assertEquals(listOf("k1"), firstList)

        val (dupList, addedDup) = appendDedupKey(firstList, "k1", maxSize = 2)
        assertFalse(addedDup)
        assertEquals(listOf("k1"), dupList)

        val (secondList, addedSecond) = appendDedupKey(firstList, "k2", maxSize = 2)
        assertTrue(addedSecond)
        val (cappedList, addedThird) = appendDedupKey(secondList, "k3", maxSize = 2)
        assertTrue(addedThird)
        assertEquals(listOf("k3", "k2"), cappedList)

        val pending = PendingTransaction(
            id = "p1",
            sourceApp = "Vietcombank",
            type = EntryType.EXPENSE,
            amount = 75_000L,
            category = "Ăn uống",
            note = "Vietcombank: Cơm trưa",
            day = 20_000L,
            createdAtMs = 1_000L,
            dedupKey = "k3"
        )
        val entry = pending.toEntry(walletId = 3L)
        assertEquals(EntryType.EXPENSE, entry.type)
        assertEquals(75_000L, entry.amount)
        assertEquals(3L, entry.walletId)
        assertEquals("Ăn uống", entry.category)
        assertEquals("Vietcombank: Cơm trưa", entry.note)
        assertEquals(20_000L, entry.day)
        assertEquals(-1, entry.timeMinutes)
    }

    @Test fun timeFormattingAndParsingHandlesValidAndLegacyValues() {
        assertEquals("00:05", timeText(5))
        assertEquals("14:35", timeText(14 * 60 + 35))
        assertEquals("", timeText(-1))
        assertEquals("", timeText(1440))

        val day = LocalDate.of(2026, 12, 10).toEpochDay()
        assertEquals("14:35 · 10/12/2026", dateTimeText(day, 14 * 60 + 35))
        assertEquals("10/12/2026", dateTimeText(day, -1))

        assertEquals(0, parseTimeDigits("0000"))
        assertEquals(23 * 60 + 59, parseTimeDigits("2359"))
        assertNull(parseTimeDigits("2400"))
        assertNull(parseTimeDigits("1260"))
        assertNull(parseTimeDigits("123"))
        assertNull(parseTimeDigits("12ab"))
    }

    @Test fun backupPreservesTimeMinutesRejectsInvalidAndCsvIncludesTimeColumn() {
        val wallet = Wallet(1, "Tiền mặt", 500_000)
        val day = LocalDate.of(2026, 12, 10).toEpochDay()
        val morning = Entry(1, EntryType.EXPENSE, 35_000, wallet.id, category = "Ăn uống", note = "Phở", day = day, timeMinutes = 7 * 60 + 15)
        val afternoon = Entry(2, EntryType.EXPENSE, 50_000, wallet.id, category = "Đi lại", note = "Xăng", day = day, timeMinutes = 16 * 60 + 40)
        val snapshot = FinanceSnapshot(Ledger(listOf(wallet), listOf(afternoon, morning)))

        val encoded = FinanceBackup.encode(snapshot)
        assertEquals(snapshot, FinanceBackup.decode(encoded))

        // Legacy backup without timeMinutes field defaults to -1
        val legacyJson = JSONObject(encoded).apply {
            getJSONArray("entries").getJSONObject(0).remove("timeMinutes")
        }.toString()
        val decodedLegacy = FinanceBackup.decode(legacyJson)
        assertEquals(-1, decodedLegacy.ledger.entries.first { it.id == 2L }.timeMinutes)

        // Invalid timeMinutes >= 1440 is rejected
        val invalidTimeJson = JSONObject(encoded).apply {
            getJSONArray("entries").getJSONObject(0).put("timeMinutes", 1440)
        }.toString()
        assertThrows(IllegalArgumentException::class.java) { FinanceBackup.decode(invalidTimeJson) }

        // Non-object root throws IllegalArgumentException cleanly
        assertThrows(IllegalArgumentException::class.java) { FinanceBackup.decode("[]") }

        // CSV includes "Giờ" column and formats HH:mm
        val csv = StringWriter()
        snapshot.ledger.writeCsv(csv)
        val lines = csv.toString().lines()
        assertTrue(lines[0].contains("\"Ngày\",\"Giờ\",\"Loại\",\"Số tiền (VND)\""))
        assertTrue(lines[1].contains("\"2026-12-10\",\"16:40\",\"Khoản chi\",\"50000\""))
    }

    @Test fun bankNotificationCapturesTimeAndStripsVietcombankBalanceWithoutColon() {
        val zone = ZoneId.of("Asia/Ho_Chi_Minh")
        val ts = LocalDate.of(2026, 12, 10).atTime(14, 16).atZone(zone).toInstant().toEpochMilli()
        val parsed = BankNotificationParser.parse(
            packageName = "com.VCB",
            title = "Biến động số dư",
            body = "TK 0011xxxx +40,000 VND luc 10-12-2026 14:16:08. Số dư TK 12,345,000 VND. Ref: Chuyen tien",
            timestampMs = ts,
            zone = zone
        )
        assertNotNull(parsed)
        assertEquals(14 * 60 + 16, parsed!!.timeMinutes)
        assertEquals(EntryType.INCOME, parsed.type)
        assertEquals(40_000L, parsed.amount)
        assertFalse(parsed.note.contains("12,345,000"))
    }
}
