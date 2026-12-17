package com.congdu28.quanlytaichinh

import java.time.LocalDate
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class ReceivablesTest {
    private fun day(year: Int, month: Int, date: Int) = LocalDate.of(year, month, date).toEpochDay()

    @Test fun sortedReceivablesPlacesDatedChronologicallyBeforeUndated() {
        val undatedLow = Receivable(id = 1, title = "Không hẹn 1", amount = 100_000, dueDay = null)
        val later = Receivable(id = 2, title = "Sau", amount = 200_000, dueDay = day(2026, 12, 20))
        val earlierSecond = Receivable(id = 4, title = "Trước B", amount = 150_000, dueDay = day(2026, 12, 10))
        val earlierFirst = Receivable(id = 3, title = "Trước A", amount = 50_000, dueDay = day(2026, 12, 10))
        val undatedHigh = Receivable(id = 5, title = "Không hẹn 2", amount = 300_000, dueDay = null)

        val sorted = listOf(undatedHigh, later, earlierSecond, undatedLow, earlierFirst).sortedReceivables()
        assertEquals(listOf(3L, 4L, 2L, 1L, 5L), sorted.map(Receivable::id))
    }

    @Test fun receivableSummaryComputesPendingTotalsOverdueAndNextDue() {
        val today = LocalDate.of(2026, 12, 17)
        val overdue = Receivable(id = 1, title = "Minh", amount = 500_000, dueDay = day(2026, 12, 10))
        val dueToday = Receivable(id = 2, title = "Lan", amount = 200_000, dueDay = today.toEpochDay())
        val undated = Receivable(id = 3, title = "Hoàn cọc", amount = 300_000, dueDay = null)
        val collected = Receivable(id = 4, title = "Đã thu", amount = 900_000, dueDay = day(2026, 12, 1), receivedEntryId = 10)

        val summary = listOf(undated, collected, dueToday, overdue).receivableSummary(today)
        assertEquals(3, summary.pendingCount)
        assertEquals(1_000_000L, summary.totalPending)
        assertEquals(1, summary.overdueCount)
        assertEquals(overdue, summary.nextDue)

        val allCollected = listOf(collected).receivableSummary(today)
        assertEquals(0, allCollected.pendingCount)
        assertEquals(0L, allCollected.totalPending)
        assertEquals(0, allCollected.overdueCount)
        assertNull(allCollected.nextDue)
    }

    @Test fun receivableEntryNoteFormatsTitleAndOptionalNoteWithinLimit() {
        assertEquals("Minh vay", receivableEntryNote(Receivable(title = "Minh vay", amount = 100_000)))
        assertEquals(
            "Minh vay · Tiền ăn trưa",
            receivableEntryNote(Receivable(title = "Minh vay", amount = 100_000, note = "Tiền ăn trưa"))
        )
        val longTitle = "A".repeat(70)
        val longNote = "B".repeat(60)
        val formatted = receivableEntryNote(Receivable(title = longTitle, amount = 100_000, note = longNote))
        assertEquals(100, formatted.length)
    }

    @Test fun backupPreservesReceivablesSupportsLegacyAndRejectsInvalidLinks() {
        val wallet = Wallet(1, "Ngân hàng", 1_000_000)
        val today = day(2026, 12, 17)
        val income = Entry(1, EntryType.INCOME, 500_000, wallet.id, category = "Thu nợ", note = "Minh trả nợ", day = today)
        val expense = Entry(2, EntryType.EXPENSE, 100_000, wallet.id, category = "Ăn uống", note = "Cơm", day = today)
        val pending = Receivable(1, "Lan vay", 300_000, today + 5, "Cuối tháng trả")
        val collected = Receivable(2, "Minh vay", 500_000, null, "", income.id)

        val snapshot = FinanceSnapshot(
            ledger = Ledger(listOf(wallet), listOf(expense, income)),
            receivables = listOf(pending, collected)
        )
        val encoded = FinanceBackup.encode(snapshot)
        assertEquals(snapshot, FinanceBackup.decode(encoded))

        // Legacy backup without "receivables" field decodes with empty receivables
        val legacyJson = JSONObject(encoded).apply { remove("receivables") }.toString()
        assertEquals(emptyList<Receivable>(), FinanceBackup.decode(legacyJson).receivables)

        // Blank title rejected
        val blankTitle = JSONObject(encoded).apply {
            getJSONArray("receivables").getJSONObject(0).put("title", "   ")
        }.toString()
        assertThrows(IllegalArgumentException::class.java) { FinanceBackup.decode(blankTitle) }

        // Out-of-range amount rejected
        val badAmount = JSONObject(encoded).apply {
            getJSONArray("receivables").getJSONObject(0).put("amount", 0)
        }.toString()
        assertThrows(IllegalArgumentException::class.java) { FinanceBackup.decode(badAmount) }

        // receivedEntryId pointing to EXPENSE rejected
        val expenseLink = JSONObject(encoded).apply {
            getJSONArray("receivables").getJSONObject(0).put("receivedEntryId", expense.id)
        }.toString()
        assertThrows(IllegalArgumentException::class.java) { FinanceBackup.decode(expenseLink) }

        // receivedEntryId pointing to nonexistent entry rejected
        val missingLink = JSONObject(encoded).apply {
            getJSONArray("receivables").getJSONObject(0).put("receivedEntryId", 999)
        }.toString()
        assertThrows(IllegalArgumentException::class.java) { FinanceBackup.decode(missingLink) }

        // Duplicate id rejected
        val duplicateId = JSONObject(encoded).apply {
            getJSONArray("receivables").getJSONObject(1).put("id", 1)
        }.toString()
        assertThrows(IllegalArgumentException::class.java) { FinanceBackup.decode(duplicateId) }

        // Duplicate receivedEntryId rejected
        val duplicateEntryLink = JSONObject(encoded).apply {
            getJSONArray("receivables").getJSONObject(0).put("receivedEntryId", income.id)
        }.toString()
        assertThrows(IllegalArgumentException::class.java) { FinanceBackup.decode(duplicateEntryLink) }
    }
}
