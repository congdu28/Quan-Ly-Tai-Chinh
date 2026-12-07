package com.congdu28.quanlytaichinh

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class LedgerTest {
    private val today = LocalDate.of(2026, 12, 7)
    private val wallets = listOf(Wallet(1, "Tiền mặt", 800_000), Wallet(2, "Ngân hàng", 1_000_000))

    @Test fun transferChangesBothWalletsAndLeavesTotalsUnchanged() {
        val ledger = Ledger(wallets, listOf(Entry(type = EntryType.TRANSFER, amount = 500_000,
            walletId = 1, targetId = 2, day = today.toEpochDay())))
        assertEquals(mapOf(1L to 300_000L, 2L to 1_500_000L), ledger.balances)
        assertEquals(1_800_000L, ledger.total)
        assertEquals(0L, ledger.monthTotal(EntryType.EXPENSE, today))
        assertEquals(0L, ledger.monthTotal(EntryType.INCOME, today))
    }

    @Test fun editingAndDeletingExpensesRecalculatesWalletBalance() {
        val expense = Entry(1, EntryType.EXPENSE, 55_000, 1, day = today.toEpochDay())
        assertEquals(745_000L, Ledger(wallets, listOf(expense)).balances[1L])
        assertEquals(730_000L, Ledger(wallets, listOf(expense.copy(amount = 70_000))).balances[1L])
        assertEquals(800_000L, Ledger(wallets).balances[1L])
    }

    @Test fun monthlyTotalsExcludeEarlierAndFutureEntries() {
        val income = Entry(type = EntryType.INCOME, amount = 500_000, walletId = 2, day = today.toEpochDay())
        val earlier = income.copy(day = today.minusMonths(1).toEpochDay())
        val future = income.copy(day = today.plusDays(1).toEpochDay())
        assertEquals(500_000L, Ledger(wallets, listOf(income, earlier, future)).monthTotal(EntryType.INCOME, today))
    }

    @Test fun reservedFundsReduceAvailableAmountAndCanRevealShortfall() {
        assertEquals(1_400_000L, Ledger(wallets).available(BalancePlan(reserve = 400_000)))
        assertEquals(-200_000L, Ledger(wallets).available(BalancePlan(reserve = 2_000_000)))
    }
}
