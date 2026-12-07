package com.congdu28.quanlytaichinh

import java.io.StringWriter
import java.time.LocalDate
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class FinanceImprovementsTest {
    private val today = LocalDate.of(2026, 3, 30)
    private val day = today.toEpochDay()
    private val wallet = Wallet(1, "Tiền mặt", 1_000_000)

    @Test fun backupPreservesPaidBillLinksPlanAndBudget() {
        val payment = Entry(1, EntryType.EXPENSE, 250_000, wallet.id, category = "Hóa đơn", note = "Tiền điện", day = day)
        val data = FinanceSnapshot(
            Ledger(listOf(wallet), listOf(payment)),
            listOf(Bill(1, "Điện", 250_000, day, BillRepeat.MONTHLY, 30, payment.id, true)),
            BalancePlan(day + 3, 100_000),
            listOf(CategoryBudget("Hóa đơn", 400_000))
        )
        val encoded = FinanceBackup.encode(data)
        assertEquals(data, FinanceBackup.decode(encoded))
        val broken = JSONObject(encoded)
        broken.getJSONArray("bills").getJSONObject(0).put("paidEntryId", 501)
        assertThrows(IllegalArgumentException::class.java) { FinanceBackup.decode(broken.toString()) }
        assertThrows(IllegalArgumentException::class.java) { FinanceBackup.decode(encoded + "{}") }
        broken.getJSONArray("bills").getJSONObject(0).put("paidEntryId", payment.id)
        broken.put("version", 3)
        assertThrows(IllegalArgumentException::class.java) { FinanceBackup.decode(broken.toString()) }
    }

    @Test fun backupSupportsArchivedWalletsAndReadsOlderFiles() {
        val adjustment = Entry(1, EntryType.ADJUSTMENT, -1_000_000, wallet.id, note = "Đối soát cuối ngày", day = day)
        val current = FinanceSnapshot(Ledger(listOf(wallet.copy(archived = true)), listOf(adjustment)))
        assertEquals(current, FinanceBackup.decode(FinanceBackup.encode(current)))

        val earlier = FinanceSnapshot(Ledger(listOf(wallet), emptyList()))
        val legacyFile = JSONObject(FinanceBackup.encode(earlier)).put("version", 1)
        legacyFile.getJSONArray("wallets").getJSONObject(0).remove("archived")
        assertEquals(earlier, FinanceBackup.decode(legacyFile.toString()))

        val corrupt = JSONObject(FinanceBackup.encode(current))
        corrupt.getJSONArray("entries").getJSONObject(0).put("amount", -950_000)
        assertThrows(IllegalArgumentException::class.java) { FinanceBackup.decode(corrupt.toString()) }
    }

    @Test fun adjustmentChangesTheBalanceAndExportsAsANumericAmount() {
        val adjustment = Entry(type = EntryType.ADJUSTMENT, amount = -125_000, walletId = wallet.id, day = day)
        val ledger = Ledger(listOf(wallet), listOf(adjustment))
        assertEquals(875_000L, ledger.total)
        assertEquals(0L, ledger.monthTotal(EntryType.EXPENSE, today))
        assertEquals(0L, ledger.monthTotal(EntryType.INCOME, today))
        assertTrue(ledger.monthlySpending(today).isEmpty())
        val csv = StringWriter()
        ledger.writeCsv(csv)
        assertTrue(csv.toString().contains("\"Điều chỉnh số dư\",\"-125000\""))
        assertEquals(-125_000L, walletDifference(1_000_000, 875_000))
        assertEquals(null, walletDifference(MAX_AMOUNT, -MAX_AMOUNT))
    }

    @Test fun csvEscapesVietnameseTextAndSuppressesSpreadsheetFormulas() {
        val entry = Entry(1, EntryType.EXPENSE, 45_000, wallet.id, note = "=A1,\"ghi chú\"\nDòng hai", day = day)
        val result = StringWriter()
        Ledger(listOf(wallet), listOf(entry)).writeCsv(result)
        assertTrue(result.toString().startsWith("\uFEFF\"Ngày\""))
        assertTrue(result.toString().contains("\"'=A1,\"\"ghi chú\"\"\nDòng hai\""))
    }

    @Test fun comparesEqualElapsedDaysClampedToShorterPreviousMonth() {
        fun expense(date: LocalDate, amount: Long) = Entry(type = EntryType.EXPENSE, amount = amount,
            walletId = wallet.id, category = "Ăn uống", day = date.toEpochDay())
        val ledger = Ledger(listOf(wallet), listOf(
            expense(today, 80_000), expense(today.plusDays(1), 90_000), expense(LocalDate.of(2026, 2, 28), 30_000),
            Entry(type = EntryType.TRANSFER, amount = 100_000, walletId = wallet.id, category = "Ăn uống", day = day),
            Entry(type = EntryType.INCOME, amount = 200_000, walletId = wallet.id, category = "Ăn uống", day = day)
        ))
        assertEquals(CategorySpending("Ăn uống", 80_000, 30_000), ledger.monthlySpending(today).single())
        assertEquals(0L, ledger.monthlySpending(today.withDayOfMonth(10)).singleOrNull()?.previous ?: 0L)
    }

    @Test fun historyCanCombineAccentInsensitiveSearchWithCategoryAndDates() {
        val filter = HistoryFilter(type = EntryType.EXPENSE, firstDay = day, lastDay = day, category = "Hóa đơn", query = "  TIEN DIEN  ")
        val entry = Entry(type = EntryType.EXPENSE, amount = 100_000, walletId = wallet.id,
            category = "Hóa đơn", note = "Đóng tiền điện tháng này", day = day)
        assertTrue(filter.matches(entry))
        assertFalse(filter.matches(entry.copy(category = "Khác")))
        assertFalse(filter.matches(entry.copy(day = day - 1)))
    }

    @Test fun receiptUsesPaymentTotalAndRecognizesVietnameseDateAndNote() {
        val draft = parseReceiptText("""
            Tạm tính: 120.000 ₫
            VAT: 12.000 ₫
            Tổng thanh toán
            132.000 VND
            Tiền khách đưa: 200.000 ₫
            28/03/2026 12:00
            Nội dung: Tiền điện tháng 3
        """.trimIndent(), today)
        assertEquals(ReceiptDraft(132_000, LocalDate.of(2026, 3, 28).toEpochDay(), "Tiền điện tháng 3"), draft)
    }

    @Test fun receiptLeavesConflictingTotalsAndDatesForManualReview() {
        val draft = parseReceiptText("Tổng cộng: 65.000 đ\nSố tiền giao dịch: 66.000 đ\n20/03/2026\n21/03/2026", today)
        assertEquals(ReceiptDraft(null, null, ""), draft)
    }
}
