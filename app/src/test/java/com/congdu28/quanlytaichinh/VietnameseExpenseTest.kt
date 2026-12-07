package com.congdu28.quanlytaichinh

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VietnameseExpenseTest {
    private val today = LocalDate.of(2026, 12, 7)
    private val wallets = listOf(Wallet(1, "Tiền mặt", 0), Wallet(2, "Ngân hàng", 0))

    @Test fun understandsSeveralExpensesAndCommonWallet() {
        val result = suggestExpenses("Trưa nay ăn cơm 55k, gửi xe 10k, đều tiền mặt", wallets, today)
        assertEquals(1L, result.walletId)
        assertEquals(listOf(55_000L, 10_000L), result.items.map { it.amount })
        assertEquals(listOf("Ăn uống", "Đi lại"), result.items.map { it.category })
    }

    @Test fun understandsUnpunctuatedSpeech() {
        val result = suggestExpenses("Cơm 55 nghìn gửi xe 10 nghìn", wallets, today)
        assertEquals(listOf("Cơm", "gửi xe"), result.items.map { it.note })
        assertEquals(listOf(55_000L, 10_000L), result.items.map { it.amount })
        assertNull(result.walletId)
    }

    @Test fun acceptsVietnameseAmountFormats() {
        listOf("1,2 triệu" to 1_200_000L, "1 triệu 2" to 1_200_000L,
            "55 000 đồng" to 55_000L, "1.200.000 ₫" to 1_200_000L,
            "năm mươi lăm nghìn" to 55_000L, "một trăm lẻ năm nghìn" to 105_000L
        ).forEach { (input, expected) ->
            assertEquals(input, expected, suggestExpenses("Mua $input", wallets, today).items.single().amount)
        }
    }

    @Test fun leavesUnclearOrInvalidAmountsBlank() {
        listOf("Ăn cơm", "Ăn cơm 0k", "Ăn cơm -55k", "Cơm 55k 10", "Mua 1 triệu 2 nghìn")
            .forEach { assertNull(it, suggestExpenses(it, wallets, today).items.single().amount) }
    }

    @Test fun appliesExpenseDateWhenYesterdayIsStated() {
        assertEquals(today.minusDays(1).toEpochDay(), suggestExpenses("Hôm qua cà phê 45k", wallets, today).items.single().day)
    }

    @Test fun keepsPaymentAmountAfterTheWordBangInAnItemDescription() {
        assertEquals(20_000L, suggestExpenses("Đồ chơi bằng gỗ 20k", wallets, today).items.single().amount)
    }

    @Test fun assignsSeparateWalletsAndLeavesAmbiguousTransferUnselected() {
        val items = suggestExpenses("Ăn bún 45k tiền mặt, đóng tiền điện 850k qua ngân hàng, mua đồ 20k chuyển khoản", wallets, today).items
        assertEquals(listOf(1L, 2L, null), items.map { it.walletId })
        assertEquals(listOf(45_000L, 850_000L, 20_000L), items.map { it.amount })
    }

    @Test fun explicitWalletOverridesTheSharedWallet() {
        val items = suggestExpenses("Ăn bún 45k tiền mặt, đóng tiền điện 850k, đều ngân hàng", wallets, today).items
        assertEquals(listOf(1L, 2L), items.map { it.walletId })
    }
}
