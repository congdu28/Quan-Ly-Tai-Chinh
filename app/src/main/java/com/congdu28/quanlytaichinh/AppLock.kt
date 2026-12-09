package com.congdu28.quanlytaichinh

import android.content.SharedPreferences
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

enum class LockTimeout(val millis: Long, val label: String) {
    IMMEDIATE(0L, "Ngay lập tức"),
    SECONDS_30(30_000L, "30 giây"),
    MINUTES_1(60_000L, "1 phút"),
    MINUTES_5(300_000L, "5 phút")
}

internal fun shouldLockAfterBackground(elapsedMs: Long, timeout: LockTimeout): Boolean =
    timeout == LockTimeout.IMMEDIATE || elapsedMs >= timeout.millis

data class AppLockConfig(
    val enabled: Boolean = false,
    val biometricEnabled: Boolean = true,
    val hasPassword: Boolean = false,
    val timeout: LockTimeout = LockTimeout.IMMEDIATE
) {
    val active: Boolean get() = enabled && (biometricEnabled || hasPassword)

    fun methodSummary(): String = when {
        !active -> "Đang tắt · Chưa bảo vệ khi rời ứng dụng"
        biometricEnabled && hasPassword -> "Sinh trắc học / khóa máy và mật khẩu ứng dụng"
        hasPassword -> "Mật khẩu ứng dụng"
        else -> "Sinh trắc học hoặc mã khóa Android"
    }

    companion object {
        private const val KEY_ENABLED = "biometric"
        private const val KEY_BIOMETRIC = "lock_biometric"
        private const val KEY_PASSWORD_HASH = "lock_password_hash"
        private const val KEY_PASSWORD_SALT = "lock_password_salt"
        private const val KEY_TIMEOUT = "lock_timeout"

        fun load(preferences: SharedPreferences): AppLockConfig {
            val enabled = preferences.getBoolean(KEY_ENABLED, false)
            val hasPassword = !preferences.getString(KEY_PASSWORD_HASH, null).isNullOrBlank() &&
                !preferences.getString(KEY_PASSWORD_SALT, null).isNullOrBlank()
            val biometricEnabled = preferences.getBoolean(KEY_BIOMETRIC, !hasPassword || enabled)
            val timeoutName = preferences.getString(KEY_TIMEOUT, null)
            val timeout = LockTimeout.entries.firstOrNull { it.name == timeoutName } ?: LockTimeout.IMMEDIATE
            return AppLockConfig(
                enabled = enabled,
                biometricEnabled = biometricEnabled,
                hasPassword = hasPassword,
                timeout = timeout
            )
        }

        fun saveEnabled(preferences: SharedPreferences, enabled: Boolean) {
            preferences.edit().putBoolean(KEY_ENABLED, enabled).apply()
        }

        fun saveBiometricEnabled(preferences: SharedPreferences, enabled: Boolean) {
            preferences.edit().putBoolean(KEY_BIOMETRIC, enabled).apply()
        }

        fun saveTimeout(preferences: SharedPreferences, timeout: LockTimeout) {
            preferences.edit().putString(KEY_TIMEOUT, timeout.name).apply()
        }

        fun savePassword(preferences: SharedPreferences, password: String) {
            val record = AppPasswordHasher.create(password)
            preferences.edit()
                .putString(KEY_PASSWORD_HASH, record.hash)
                .putString(KEY_PASSWORD_SALT, record.salt)
                .apply()
        }

        fun clearPassword(preferences: SharedPreferences) {
            preferences.edit()
                .remove(KEY_PASSWORD_HASH)
                .remove(KEY_PASSWORD_SALT)
                .apply()
        }

        fun verifyPassword(preferences: SharedPreferences, password: String): Boolean {
            val hash = preferences.getString(KEY_PASSWORD_HASH, null) ?: return false
            val salt = preferences.getString(KEY_PASSWORD_SALT, null) ?: return false
            return AppPasswordHasher.verify(password, PasswordRecord(hash = hash, salt = salt))
        }
    }
}

internal data class PasswordRecord(val hash: String, val salt: String)

internal object AppPasswordHasher {
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 100_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16
    private val random = SecureRandom()

    fun validateNewPassword(password: String, confirm: String): String? = when {
        password.isBlank() -> "Hãy nhập mật khẩu."
        password.length < 4 -> "Mật khẩu cần ít nhất 4 ký tự."
        password.length > 32 -> "Mật khẩu tối đa 32 ký tự."
        password != confirm -> "Mật khẩu nhập lại chưa khớp."
        else -> null
    }

    fun create(password: String): PasswordRecord {
        val salt = ByteArray(SALT_BYTES).also(random::nextBytes)
        val derived = derive(password, salt)
        val encoder = Base64.getEncoder()
        return PasswordRecord(
            hash = encoder.encodeToString(derived),
            salt = encoder.encodeToString(salt)
        )
    }

    fun verify(password: String, record: PasswordRecord): Boolean {
        if (password.isEmpty() || record.hash.isBlank() || record.salt.isBlank()) return false
        return try {
            val decoder = Base64.getDecoder()
            val salt = decoder.decode(record.salt)
            val expected = decoder.decode(record.hash)
            val actual = derive(password, salt)
            MessageDigest.isEqual(expected, actual)
        } catch (_: IllegalArgumentException) {
            false
        }
    }

    private fun derive(password: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
        return try {
            SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}
