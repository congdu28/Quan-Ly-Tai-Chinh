package com.congdu28.quanlytaichinh

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoryFilterTest {
    private val incoming = Entry(1, EntryType.INCOME, 500_000, 1, day = 100)
    private val expense = Entry(2, EntryType.EXPENSE, 60_000, 2, day = 103)
    private val transfer = Entry(3, EntryType.TRANSFER, 100_000, 1, targetId = 2, day = 105)
    private val entries = listOf(transfer, expense, incoming)

    @Test fun walletIncludesOutgoingAndIncomingTransfers() {
        assertEquals(listOf(transfer, incoming), entries.filter(HistoryFilter(walletId = 1)::matches))
        assertEquals(listOf(transfer, expense), entries.filter(HistoryFilter(walletId = 2)::matches))
    }

    @Test fun combinesWalletTypeAndInclusiveDates() {
        assertEquals(listOf(transfer), entries.filter(HistoryFilter(2, EntryType.TRANSFER, 105, 105)::matches))
        assertEquals(listOf(expense), entries.filter(HistoryFilter(2, EntryType.EXPENSE, 100, 103)::matches))
        assertTrue(entries.filter(HistoryFilter(2, EntryType.INCOME, 100, 105)::matches).isEmpty())
    }

    @Test fun emptyCriteriaPreserveAllResultsAndOrder() {
        val filter = HistoryFilter()
        assertFalse(filter.isActive)
        assertEquals(entries, entries.filter(filter::matches))
        assertTrue(HistoryFilter(firstDay = 101).isActive)
    }
}
