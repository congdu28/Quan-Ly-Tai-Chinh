package com.congdu28.quanlytaichinh

import android.content.SharedPreferences

enum class ThemeMode(val label: String) {
    SYSTEM("Hệ thống"),
    LIGHT("Sáng"),
    DARK("Tối")
}

enum class ThemePalette(val label: String) {
    INDIGO("Chàm cổ điển"),
    EMERALD("Ngọc lục bảo"),
    OCEAN("Xanh đại dương"),
    AMBER("Hổ phách ấm"),
    ROSE("Hồng san hô"),
    SLATE("Tối giản")
}

enum class CornerStyle(val label: String, val cardDp: Int, val mediumDp: Int, val smallDp: Int, val largeDp: Int) {
    SOFT("Mềm mại", cardDp = 23, mediumDp = 18, smallDp = 12, largeDp = 26),
    BALANCED("Cân đối", cardDp = 15, mediumDp = 12, smallDp = 9, largeDp = 18),
    SHARP("Vuông vức", cardDp = 7, mediumDp = 6, smallDp = 4, largeDp = 10)
}

enum class BackdropStyle(val label: String) {
    GLOW("Ánh sáng dịu"),
    MESH("Sắc màu"),
    SOLID("Phẳng")
}

enum class UiDensity(val label: String) {
    COMFORTABLE("Thoáng đãng"),
    COMPACT("Gọn gàng")
}

data class AppearancePreferences(
    val mode: ThemeMode = ThemeMode.SYSTEM,
    val palette: ThemePalette = ThemePalette.INDIGO,
    val useDynamicColor: Boolean = false,
    val corners: CornerStyle = CornerStyle.SOFT,
    val backdrop: BackdropStyle = BackdropStyle.GLOW,
    val density: UiDensity = UiDensity.COMFORTABLE
) {
    fun resolveDark(systemDark: Boolean): Boolean = when (mode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    fun summary(dynamicSupported: Boolean): String {
        val colorLabel = if (useDynamicColor && dynamicSupported) "Theo hình nền" else palette.label
        return "${mode.label} · $colorLabel · ${corners.label}"
    }

    companion object {
        private const val KEY_MODE = "appearance_mode"
        private const val KEY_PALETTE = "appearance_palette"
        private const val KEY_DYNAMIC = "appearance_dynamic"
        private const val KEY_CORNERS = "appearance_corners"
        private const val KEY_BACKDROP = "appearance_backdrop"
        private const val KEY_DENSITY = "appearance_density"

        fun load(preferences: SharedPreferences): AppearancePreferences = AppearancePreferences(
            mode = enumOrDefault(preferences.getString(KEY_MODE, null), ThemeMode.SYSTEM),
            palette = enumOrDefault(preferences.getString(KEY_PALETTE, null), ThemePalette.INDIGO),
            useDynamicColor = preferences.getBoolean(KEY_DYNAMIC, false),
            corners = enumOrDefault(preferences.getString(KEY_CORNERS, null), CornerStyle.SOFT),
            backdrop = enumOrDefault(preferences.getString(KEY_BACKDROP, null), BackdropStyle.GLOW),
            density = enumOrDefault(preferences.getString(KEY_DENSITY, null), UiDensity.COMFORTABLE)
        )

        fun save(preferences: SharedPreferences, value: AppearancePreferences) {
            preferences.edit()
                .putString(KEY_MODE, value.mode.name)
                .putString(KEY_PALETTE, value.palette.name)
                .putBoolean(KEY_DYNAMIC, value.useDynamicColor)
                .putString(KEY_CORNERS, value.corners.name)
                .putString(KEY_BACKDROP, value.backdrop.name)
                .putString(KEY_DENSITY, value.density.name)
                .apply()
        }

        private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, fallback: T): T =
            raw?.let { name -> enumValues<T>().firstOrNull { it.name == name } } ?: fallback
    }
}

data class PrivacyPreferences(
    val hideWalletBalances: Boolean = false,
    val hideSpendingAmounts: Boolean = false
) {
    companion object {
        private const val KEY_HIDE_WALLET = "hide_wallet_balances"
        private const val KEY_HIDE_SPENDING = "hide_spending_amounts"
        private const val LEGACY_KEY_HIDE_ALL = "hide_balances"

        fun load(preferences: SharedPreferences): PrivacyPreferences {
            val legacy = preferences.getBoolean(LEGACY_KEY_HIDE_ALL, false)
            return PrivacyPreferences(
                hideWalletBalances = if (preferences.contains(KEY_HIDE_WALLET)) preferences.getBoolean(KEY_HIDE_WALLET, false) else legacy,
                hideSpendingAmounts = if (preferences.contains(KEY_HIDE_SPENDING)) preferences.getBoolean(KEY_HIDE_SPENDING, false) else legacy
            )
        }

        fun save(preferences: SharedPreferences, value: PrivacyPreferences) {
            preferences.edit()
                .putBoolean(KEY_HIDE_WALLET, value.hideWalletBalances)
                .putBoolean(KEY_HIDE_SPENDING, value.hideSpendingAmounts)
                .apply()
        }
    }
}
