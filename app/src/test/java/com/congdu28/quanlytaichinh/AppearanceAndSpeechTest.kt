package com.congdu28.quanlytaichinh

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class AppearanceAndSpeechTest {
    @Test fun resolveDarkHonorsThemeMode() {
        assertFalse(AppearancePreferences(mode = ThemeMode.LIGHT).resolveDark(systemDark = true))
        assertTrue(AppearancePreferences(mode = ThemeMode.DARK).resolveDark(systemDark = false))
        assertTrue(AppearancePreferences(mode = ThemeMode.SYSTEM).resolveDark(systemDark = true))
        assertFalse(AppearancePreferences(mode = ThemeMode.SYSTEM).resolveDark(systemDark = false))
    }

    @Test fun appearanceSummaryReflectsDynamicSupport() {
        val dynamic = AppearancePreferences(mode = ThemeMode.DARK, palette = ThemePalette.EMERALD, useDynamicColor = true, corners = CornerStyle.SHARP)
        assertEquals("Tối · Theo hình nền · Vuông vức", dynamic.summary(dynamicSupported = true))
        assertEquals("Tối · Ngọc lục bảo · Vuông vức", dynamic.summary(dynamicSupported = false))
    }

    @Test fun normalizeRmsLevelClampsRange() {
        assertEquals(0f, normalizeRmsLevel(-5f), 0.0001f)
        assertEquals(0f, normalizeRmsLevel(-2f), 0.0001f)
        assertEquals(0.5f, normalizeRmsLevel(4f), 0.0001f)
        assertEquals(1f, normalizeRmsLevel(10f), 0.0001f)
        assertEquals(1f, normalizeRmsLevel(25f), 0.0001f)
    }

    @Test fun extractPartialTranscriptAvoidsDuplicateTail() {
        assertEquals("Cơm trưa" to "45k", extractPartialTranscript("Cơm trưa", "45k"))
        assertEquals("Cơm trưa 45k" to "", extractPartialTranscript("Cơm trưa 45k", "45k"))
        assertEquals("" to "đang nói", extractPartialTranscript(null, "đang nói"))
        assertEquals("Cơm 45k" to "", extractPartialTranscript("Cơm 45k", null))
    }

    @Test fun mergeSpeechTranscriptAppendsCleanly() {
        assertEquals("Cơm 45k", mergeSpeechTranscript("", "Cơm 45k"))
        assertEquals("Cơm 45k, gửi xe 10k", mergeSpeechTranscript("Cơm 45k", "gửi xe 10k"))
        assertEquals("Cơm 45k, gửi xe 10k", mergeSpeechTranscript("Cơm 45k,", "gửi xe 10k"))
        assertEquals("Cơm 45k", mergeSpeechTranscript("Cơm 45k", "   "))
    }

    @Test fun defaultWalletResolvesActiveAndAppliesToQuickExpense() {
        val cash = Wallet(id = 1, name = "Tiền mặt", opening = 0)
        val bank = Wallet(id = 2, name = "Ngân hàng", opening = 0)
        val archived = Wallet(id = 3, name = "Ví cũ", opening = 0, archived = true)
        val wallets = listOf(cash, bank, archived)

        assertEquals(2L, resolveDefaultWalletId(wallets, 2L))
        assertNull(resolveDefaultWalletId(wallets, 3L))
        assertNull(resolveDefaultWalletId(wallets, 99L))

        val active = listOf(cash, bank)
        val today = LocalDate.of(2026, 12, 9)
        val defaulted = suggestExpenses("Cơm 45k, gửi xe 10k", active, today, defaultWalletId = bank.id)
        assertEquals(listOf(bank.id, bank.id), defaulted.items.map { it.walletId })

        val overridden = suggestExpenses("Cơm 45k bằng Tiền mặt, gửi xe 10k", active, today, defaultWalletId = bank.id)
        assertEquals(listOf(cash.id, bank.id), overridden.items.map { it.walletId })
    }
}
