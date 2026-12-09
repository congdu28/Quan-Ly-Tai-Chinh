package com.congdu28.quanlytaichinh

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLockTest {
    @Test fun hashAndVerifyPasswordWithUniqueSalt() {
        val first = AppPasswordHasher.create("123456")
        val second = AppPasswordHasher.create("123456")
        assertNotEquals(first.salt, second.salt)
        assertNotEquals(first.hash, second.hash)
        assertTrue(AppPasswordHasher.verify("123456", first))
        assertTrue(AppPasswordHasher.verify("123456", second))
        assertFalse(AppPasswordHasher.verify("654321", first))
        assertFalse(AppPasswordHasher.verify("", first))
    }

    @Test fun validateNewPasswordChecksLengthAndConfirmation() {
        assertNotNull(AppPasswordHasher.validateNewPassword("", ""))
        assertNotNull(AppPasswordHasher.validateNewPassword("123", "123"))
        assertNotNull(AppPasswordHasher.validateNewPassword("a".repeat(33), "a".repeat(33)))
        assertNotNull(AppPasswordHasher.validateNewPassword("1234", "1235"))
        assertNull(AppPasswordHasher.validateNewPassword("1234", "1234"))
        assertNull(AppPasswordHasher.validateNewPassword("MatKhau@2026", "MatKhau@2026"))
    }

    @Test fun appLockConfigActiveAndSummaryReflectMethods() {
        assertFalse(AppLockConfig(enabled = false, biometricEnabled = true, hasPassword = true).active)
        assertFalse(AppLockConfig(enabled = true, biometricEnabled = false, hasPassword = false).active)
        assertTrue(AppLockConfig(enabled = true, biometricEnabled = false, hasPassword = true).active)
        assertTrue(AppLockConfig(enabled = true, biometricEnabled = true, hasPassword = false).active)

        assertEquals(
            "Sinh trắc học / khóa máy và mật khẩu ứng dụng",
            AppLockConfig(enabled = true, biometricEnabled = true, hasPassword = true).methodSummary()
        )
        assertEquals(
            "Mật khẩu ứng dụng",
            AppLockConfig(enabled = true, biometricEnabled = false, hasPassword = true).methodSummary()
        )
    }
}
