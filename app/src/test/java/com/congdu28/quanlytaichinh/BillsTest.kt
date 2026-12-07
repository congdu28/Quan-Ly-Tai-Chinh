package com.congdu28.quanlytaichinh

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class BillsTest {
    private fun day(year: Int, month: Int, date: Int) = LocalDate.of(year, month, date).toEpochDay()

    @Test fun monthEndRecurrenceReturnsToOriginalDayAfterFebruary() {
        val january = Bill(title = "Tiền nhà", amount = 10_000, dueDay = day(2028, 1, 31), repeat = BillRepeat.MONTHLY, monthAnchor = 31)
        val february = requireNotNull(january.nextDue())
        assertEquals(day(2028, 2, 29), february)
        assertEquals(day(2028, 3, 31), january.copy(dueDay = february).nextDue())
        assertEquals(20_000L, january.amountDueThrough(day(2028, 3, 30)))
        assertEquals(30_000L, january.amountDueThrough(day(2028, 3, 31)))
    }

    @Test fun weeklyBillsIncludeOverdueAndPaydayButSkipAlreadyPaidOrCreatedPeriods() {
        val weekly = Bill(title = "Định kỳ", amount = 1000, dueDay = day(2026, 12, 1), repeat = BillRepeat.WEEKLY, monthAnchor = 1)
        val cutoff = day(2026, 12, 15)
        assertEquals(3000L, weekly.amountDueThrough(cutoff))
        assertEquals(0L, weekly.copy(paidEntryId = 10).amountDueThrough(cutoff))
        assertEquals(1000L, weekly.copy(nextCreated = true).amountDueThrough(cutoff))
        assertEquals(0L, weekly.amountDueThrough(day(2026, 11, 30)))
    }

    @Test fun activePaydaySeparatesBillsFromSavingsAndPaymentDoesNotChargeBoth() {
        val today = LocalDate.of(2026, 12, 7)
        val ledger = Ledger(listOf(Wallet(1, "Ví", 500_000)))
        val rent = Bill(title = "Tiền nhà", amount = 150_000, dueDay = today.toEpochDay(), repeat = BillRepeat.ONCE, monthAnchor = 7)
        val plan = BalancePlan(today.toEpochDay(), 100_000)
        assertEquals(SpendingSummary(SpendingKind.UNTIL_PAYDAY, 250_000, false, 150_000), ledger.spendingSummary(plan, today, listOf(rent)))
        val entry = Entry(id = 8, type = EntryType.EXPENSE, amount = 150_000, walletId = 1, day = today.toEpochDay())
        val after = ledger.copy(entries = listOf(entry)).spendingSummary(plan, today, listOf(rent.copy(paidEntryId = entry.id)))
        assertEquals(SpendingSummary(SpendingKind.UNTIL_PAYDAY, 250_000, false), after)
        assertEquals(SpendingSummary(SpendingKind.AFTER_RESERVE, 400_000, false), ledger.spendingSummary(plan.copy(payday = null), today, listOf(rent)))
    }
}
