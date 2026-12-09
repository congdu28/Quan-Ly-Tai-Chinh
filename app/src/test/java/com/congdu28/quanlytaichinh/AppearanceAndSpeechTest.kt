package com.congdu28.quanlytaichinh

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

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
}
