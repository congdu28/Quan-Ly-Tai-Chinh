package com.congdu28.quanlytaichinh

import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal data class FinancePaletteSpec(
    val light: ColorScheme,
    val dark: ColorScheme,
    val swatch: Color,
    val backdropLeftLight: Color,
    val backdropRightLight: Color,
    val backdropLeftDark: Color,
    val backdropRightDark: Color,
    val heroStart: Color,
    val heroMid: Color,
    val heroEnd: Color,
    val heroGlow: Color,
    val heroFaint: Color
)

private val IndigoSpec = FinancePaletteSpec(
    light = lightColorScheme(
        primary = Color(0xFF4338CA), onPrimary = Color.White, primaryContainer = Color(0xFFE7E7FF),
        onPrimaryContainer = Color(0xFF29227A),
        secondary = Color(0xFF4F5D8A), onSecondary = Color.White, secondaryContainer = Color(0xFFE4EBFF),
        onSecondaryContainer = Color(0xFF202D64),
        tertiary = Color(0xFFB45309), onTertiary = Color.White, tertiaryContainer = Color(0xFFFFE9CC),
        onTertiaryContainer = Color(0xFF6B2D03),
        background = Color(0xFFF1F4FB), onBackground = Color(0xFF17203A),
        surface = Color(0xFFFCFDFF), onSurface = Color(0xFF17203A), surfaceVariant = Color(0xFFEDF0F8),
        onSurfaceVariant = Color(0xFF47506A), outline = Color(0xFF707B96), outlineVariant = Color(0xFFD4DCEE),
        surfaceContainerLow = Color(0xFFF4F6FD), surfaceContainer = Color(0xFFEEF1FA), surfaceContainerHigh = Color(0xFFE7ECF7),
        surfaceContainerHighest = Color(0xFFE0E6F5),
        inverseSurface = Color(0xFF1E2740), inverseOnSurface = Color(0xFFF4F6FF), inversePrimary = Color(0xFFC2BCFF),
        surfaceTint = Color(0xFF4338CA), scrim = Color(0xFF0F172A),
        error = Color(0xFFA0313B), onError = Color.White, errorContainer = Color(0xFFFFE8EA), onErrorContainer = Color(0xFF741D26)
    ),
    dark = darkColorScheme(
        primary = Color(0xFFC2BCFF), onPrimary = Color(0xFF211D60), primaryContainer = Color(0xFF352E77),
        onPrimaryContainer = Color(0xFFEAE8FF),
        secondary = Color(0xFFB4C4F5), onSecondary = Color(0xFF1D2950), secondaryContainer = Color(0xFF2C3863),
        onSecondaryContainer = Color(0xFFDFE8FF),
        tertiary = Color(0xFFFBBF24), onTertiary = Color(0xFF422006), tertiaryContainer = Color(0xFF5C3612),
        onTertiaryContainer = Color(0xFFFFEDD5),
        background = Color(0xFF101526), onBackground = Color(0xFFF2F4FF),
        surface = Color(0xFF182036), onSurface = Color(0xFFF2F4FF), surfaceVariant = Color(0xFF232C46),
        onSurfaceVariant = Color(0xFFC4CCE6), outline = Color(0xFF8B98BA), outlineVariant = Color(0xFF384466),
        surfaceContainerLow = Color(0xFF1E2740), surfaceContainer = Color(0xFF242E4B), surfaceContainerHigh = Color(0xFF2B3757),
        surfaceContainerHighest = Color(0xFF344166),
        inverseSurface = Color(0xFFF1F4FB), inverseOnSurface = Color(0xFF17203A), inversePrimary = Color(0xFF4338CA),
        surfaceTint = Color(0xFFC2BCFF), scrim = Color.Black,
        error = Color(0xFFFFB2BB), onError = Color(0xFF5F111E), errorContainer = Color(0xFF5A2531), onErrorContainer = Color(0xFFFFDDE1)
    ),
    swatch = Color(0xFF4338CA),
    backdropLeftLight = Color(0xFFDAE9FF), backdropRightLight = Color(0xFFE5DCFF),
    backdropLeftDark = Color(0xFF1E3754), backdropRightDark = Color(0xFF312859),
    heroStart = Color(0xFF18244C), heroMid = Color(0xFF2B367B), heroEnd = Color(0xFF4146A5),
    heroGlow = Color(0xFF86A9FF), heroFaint = Color(0xFFE1E8FF)
)

private val EmeraldSpec = FinancePaletteSpec(
    light = lightColorScheme(
        primary = Color(0xFF0F766E), onPrimary = Color.White, primaryContainer = Color(0xFFD5F5EE),
        onPrimaryContainer = Color(0xFF094944),
        secondary = Color(0xFF3B665D), onSecondary = Color.White, secondaryContainer = Color(0xFFDDF3EC),
        onSecondaryContainer = Color(0xFF134B40),
        tertiary = Color(0xFFB45309), onTertiary = Color.White, tertiaryContainer = Color(0xFFFFE9CC),
        onTertiaryContainer = Color(0xFF6B2D03),
        background = Color(0xFFF1F8F6), onBackground = Color(0xFF132A27),
        surface = Color(0xFFFBFFFE), onSurface = Color(0xFF132A27), surfaceVariant = Color(0xFFEAF3F0),
        onSurfaceVariant = Color(0xFF415B56), outline = Color(0xFF6D8983), outlineVariant = Color(0xFFCCE0DA),
        surfaceContainerLow = Color(0xFFF3FAF8), surfaceContainer = Color(0xFFECF5F2), surfaceContainerHigh = Color(0xFFE4EFEA),
        surfaceContainerHighest = Color(0xFFDCEAE4),
        inverseSurface = Color(0xFF19312D), inverseOnSurface = Color(0xFFECF8F5), inversePrimary = Color(0xFF7FE6D4),
        surfaceTint = Color(0xFF0F766E), scrim = Color(0xFF0F172A),
        error = Color(0xFFA0313B), onError = Color.White, errorContainer = Color(0xFFFFE8EA), onErrorContainer = Color(0xFF741D26)
    ),
    dark = darkColorScheme(
        primary = Color(0xFF7FE6D4), onPrimary = Color(0xFF073B35), primaryContainer = Color(0xFF135049),
        onPrimaryContainer = Color(0xFFD8FAF3),
        secondary = Color(0xFFA5D2C7), onSecondary = Color(0xFF123831), secondaryContainer = Color(0xFF1F4944),
        onSecondaryContainer = Color(0xFFD5F3EE),
        tertiary = Color(0xFFFBBF24), onTertiary = Color(0xFF422006), tertiaryContainer = Color(0xFF5C3612),
        onTertiaryContainer = Color(0xFFFFEDD5),
        background = Color(0xFF0D1B19), onBackground = Color(0xFFECF8F5),
        surface = Color(0xFF152825), onSurface = Color(0xFFECF8F5), surfaceVariant = Color(0xFF1F3632),
        onSurfaceVariant = Color(0xFFB8D4CE), outline = Color(0xFF83A29C), outlineVariant = Color(0xFF32514C),
        surfaceContainerLow = Color(0xFF1A302C), surfaceContainer = Color(0xFF203935), surfaceContainerHigh = Color(0xFF26423D),
        surfaceContainerHighest = Color(0xFF2E4D48),
        inverseSurface = Color(0xFFF1F8F6), inverseOnSurface = Color(0xFF132A27), inversePrimary = Color(0xFF0F766E),
        surfaceTint = Color(0xFF7FE6D4), scrim = Color.Black,
        error = Color(0xFFFFB2BB), onError = Color(0xFF5F111E), errorContainer = Color(0xFF5A2531), onErrorContainer = Color(0xFFFFDDE1)
    ),
    swatch = Color(0xFF0F766E),
    backdropLeftLight = Color(0xFFCFF5EA), backdropRightLight = Color(0xFFDCEEEB),
    backdropLeftDark = Color(0xFF15453E), backdropRightDark = Color(0xFF1C3D4A),
    heroStart = Color(0xFF0E3430), heroMid = Color(0xFF115E59), heroEnd = Color(0xFF0D7A6E),
    heroGlow = Color(0xFF6EE7D5), heroFaint = Color(0xFFD6FAF2)
)

private val OceanSpec = FinancePaletteSpec(
    light = lightColorScheme(
        primary = Color(0xFF0369A1), onPrimary = Color.White, primaryContainer = Color(0xFFD9F0FF),
        onPrimaryContainer = Color(0xFF094266),
        secondary = Color(0xFF3E617E), onSecondary = Color.White, secondaryContainer = Color(0xFFDFEEFA),
        onSecondaryContainer = Color(0xFF164261),
        tertiary = Color(0xFFB45309), onTertiary = Color.White, tertiaryContainer = Color(0xFFFFE9CC),
        onTertiaryContainer = Color(0xFF6B2D03),
        background = Color(0xFFF0F6FB), onBackground = Color(0xFF122638),
        surface = Color(0xFFFBFEFF), onSurface = Color(0xFF122638), surfaceVariant = Color(0xFFE9F1F8),
        onSurfaceVariant = Color(0xFF42596D), outline = Color(0xFF6E869C), outlineVariant = Color(0xFFCFDFED),
        surfaceContainerLow = Color(0xFFF3F8FD), surfaceContainer = Color(0xFFECF3FA), surfaceContainerHigh = Color(0xFFE4EDF6),
        surfaceContainerHighest = Color(0xFFDCE8F3),
        inverseSurface = Color(0xFF172B3E), inverseOnSurface = Color(0xFFEDF6FD), inversePrimary = Color(0xFF8CD3FF),
        surfaceTint = Color(0xFF0369A1), scrim = Color(0xFF0F172A),
        error = Color(0xFFA0313B), onError = Color.White, errorContainer = Color(0xFFFFE8EA), onErrorContainer = Color(0xFF741D26)
    ),
    dark = darkColorScheme(
        primary = Color(0xFF8CD3FF), onPrimary = Color(0xFF073452), primaryContainer = Color(0xFF104B73),
        onPrimaryContainer = Color(0xFFDDF3FF),
        secondary = Color(0xFFA9CBE6), onSecondary = Color(0xFF13334B), secondaryContainer = Color(0xFF1E4460),
        onSecondaryContainer = Color(0xFFD9EEFF),
        tertiary = Color(0xFFFBBF24), onTertiary = Color(0xFF422006), tertiaryContainer = Color(0xFF5C3612),
        onTertiaryContainer = Color(0xFFFFEDD5),
        background = Color(0xFF0C1824), onBackground = Color(0xFFEDF6FD),
        surface = Color(0xFF142536), onSurface = Color(0xFFEDF6FD), surfaceVariant = Color(0xFF1E3347),
        onSurfaceVariant = Color(0xFFBACFE1), outline = Color(0xFF819BB4), outlineVariant = Color(0xFF324C66),
        surfaceContainerLow = Color(0xFF192C40), surfaceContainer = Color(0xFF1F354C), surfaceContainerHigh = Color(0xFF253E58),
        surfaceContainerHighest = Color(0xFF2E4966),
        inverseSurface = Color(0xFFF0F6FB), inverseOnSurface = Color(0xFF122638), inversePrimary = Color(0xFF0369A1),
        surfaceTint = Color(0xFF8CD3FF), scrim = Color.Black,
        error = Color(0xFFFFB2BB), onError = Color(0xFF5F111E), errorContainer = Color(0xFF5A2531), onErrorContainer = Color(0xFFFFDDE1)
    ),
    swatch = Color(0xFF0369A1),
    backdropLeftLight = Color(0xFFCDE9FF), backdropRightLight = Color(0xFFDCE7FF),
    backdropLeftDark = Color(0xFF133E5E), backdropRightDark = Color(0xFF1E3259),
    heroStart = Color(0xFF0C2B46), heroMid = Color(0xFF0E4D78), heroEnd = Color(0xFF0277BD),
    heroGlow = Color(0xFF7DD3FC), heroFaint = Color(0xFFDDF3FF)
)

private val AmberSpec = FinancePaletteSpec(
    light = lightColorScheme(
        primary = Color(0xFFB45309), onPrimary = Color.White, primaryContainer = Color(0xFFFFE9CC),
        onPrimaryContainer = Color(0xFF6B2D03),
        secondary = Color(0xFF7A593E), onSecondary = Color.White, secondaryContainer = Color(0xFFFBEBD8),
        onSecondaryContainer = Color(0xFF5D3615),
        tertiary = Color(0xFF0F766E), onTertiary = Color.White, tertiaryContainer = Color(0xFFD5F5EE),
        onTertiaryContainer = Color(0xFF094944),
        background = Color(0xFFFBF6F0), onBackground = Color(0xFF2E1F13),
        surface = Color(0xFFFFFDFA), onSurface = Color(0xFF2E1F13), surfaceVariant = Color(0xFFF6EDE3),
        onSurfaceVariant = Color(0xFF624E3E), outline = Color(0xFF8E7866), outlineVariant = Color(0xFFE5D4C5),
        surfaceContainerLow = Color(0xFFFDF8F2), surfaceContainer = Color(0xFFF8F0E7), surfaceContainerHigh = Color(0xFFF2E7DB),
        surfaceContainerHighest = Color(0xFFECE0D2),
        inverseSurface = Color(0xFF36261A), inverseOnSurface = Color(0xFFFCF3EA), inversePrimary = Color(0xFFFFC982),
        surfaceTint = Color(0xFFB45309), scrim = Color(0xFF1C130C),
        error = Color(0xFFA0313B), onError = Color.White, errorContainer = Color(0xFFFFE8EA), onErrorContainer = Color(0xFF741D26)
    ),
    dark = darkColorScheme(
        primary = Color(0xFFFFC982), onPrimary = Color(0xFF4D2300), primaryContainer = Color(0xFF6E3809),
        onPrimaryContainer = Color(0xFFFFEDD6),
        secondary = Color(0xFFE2C3A6), onSecondary = Color(0xFF3E2816), secondaryContainer = Color(0xFF533923),
        onSecondaryContainer = Color(0xFFFAE6D2),
        tertiary = Color(0xFF7FE6D4), onTertiary = Color(0xFF073B35), tertiaryContainer = Color(0xFF135049),
        onTertiaryContainer = Color(0xFFD8FAF3),
        background = Color(0xFF1C140E), onBackground = Color(0xFFFCF3EA),
        surface = Color(0xFF291E15), onSurface = Color(0xFFFCF3EA), surfaceVariant = Color(0xFF392B20),
        onSurfaceVariant = Color(0xFFDCC7B5), outline = Color(0xFFA9917D), outlineVariant = Color(0xFF584334),
        surfaceContainerLow = Color(0xFF31241A), surfaceContainer = Color(0xFF3A2B20), surfaceContainerHigh = Color(0xFF443326),
        surfaceContainerHighest = Color(0xFF503C2E),
        inverseSurface = Color(0xFFFBF6F0), inverseOnSurface = Color(0xFF2E1F13), inversePrimary = Color(0xFFB45309),
        surfaceTint = Color(0xFFFFC982), scrim = Color.Black,
        error = Color(0xFFFFB2BB), onError = Color(0xFF5F111E), errorContainer = Color(0xFF5A2531), onErrorContainer = Color(0xFFFFDDE1)
    ),
    swatch = Color(0xFFB45309),
    backdropLeftLight = Color(0xFFFFE5C2), backdropRightLight = Color(0xFFFCE0D2),
    backdropLeftDark = Color(0xFF543318), backdropRightDark = Color(0xFF4C2922),
    heroStart = Color(0xFF43210B), heroMid = Color(0xFF7C380C), heroEnd = Color(0xFFB45309),
    heroGlow = Color(0xFFFCD34D), heroFaint = Color(0xFFFFECD1)
)

private val RoseSpec = FinancePaletteSpec(
    light = lightColorScheme(
        primary = Color(0xFFBE185D), onPrimary = Color.White, primaryContainer = Color(0xFFFFE1EE),
        onPrimaryContainer = Color(0xFF6E0B34),
        secondary = Color(0xFF7E4D64), onSecondary = Color.White, secondaryContainer = Color(0xFFFBE4EE),
        onSecondaryContainer = Color(0xFF5F1D3A),
        tertiary = Color(0xFFB45309), onTertiary = Color.White, tertiaryContainer = Color(0xFFFFE9CC),
        onTertiaryContainer = Color(0xFF6B2D03),
        background = Color(0xFFFBF3F7), onBackground = Color(0xFF2F1722),
        surface = Color(0xFFFFFCFD), onSurface = Color(0xFF2F1722), surfaceVariant = Color(0xFFF6EAF0),
        onSurfaceVariant = Color(0xFF634855), outline = Color(0xFF8F7381), outlineVariant = Color(0xFFE6D0DA),
        surfaceContainerLow = Color(0xFFFDF5F9), surfaceContainer = Color(0xFFF8EDF2), surfaceContainerHigh = Color(0xFFF2E3EA),
        surfaceContainerHighest = Color(0xFFECDCE4),
        inverseSurface = Color(0xFF381E2A), inverseOnSurface = Color(0xFFFDF1F6), inversePrimary = Color(0xFFFFB1CE),
        surfaceTint = Color(0xFFBE185D), scrim = Color(0xFF1F0F17),
        error = Color(0xFFA0313B), onError = Color.White, errorContainer = Color(0xFFFFE8EA), onErrorContainer = Color(0xFF741D26)
    ),
    dark = darkColorScheme(
        primary = Color(0xFFFFB1CE), onPrimary = Color(0xFF570829), primaryContainer = Color(0xFF7C1742),
        onPrimaryContainer = Color(0xFFFFE4EE),
        secondary = Color(0xFFE3B9CC), onSecondary = Color(0xFF421C2E), secondaryContainer = Color(0xFF58293E),
        onSecondaryContainer = Color(0xFFFCE0EC),
        tertiary = Color(0xFFFBBF24), onTertiary = Color(0xFF422006), tertiaryContainer = Color(0xFF5C3612),
        onTertiaryContainer = Color(0xFFFFEDD5),
        background = Color(0xFF1D1017), onBackground = Color(0xFFFDF1F6),
        surface = Color(0xFF2A1821), onSurface = Color(0xFFFDF1F6), surfaceVariant = Color(0xFF3A242F),
        onSurfaceVariant = Color(0xFFDDC1CE), outline = Color(0xFFAA8A99), outlineVariant = Color(0xFF593949),
        surfaceContainerLow = Color(0xFF321E28), surfaceContainer = Color(0xFF3C2530), surfaceContainerHigh = Color(0xFF462C39),
        surfaceContainerHighest = Color(0xFF523443),
        inverseSurface = Color(0xFFFBF3F7), inverseOnSurface = Color(0xFF2F1722), inversePrimary = Color(0xFFBE185D),
        surfaceTint = Color(0xFFFFB1CE), scrim = Color.Black,
        error = Color(0xFFFFB2BB), onError = Color(0xFF5F111E), errorContainer = Color(0xFF5A2531), onErrorContainer = Color(0xFFFFDDE1)
    ),
    swatch = Color(0xFFBE185D),
    backdropLeftLight = Color(0xFFFFD8EA), backdropRightLight = Color(0xFFEDE0FF),
    backdropLeftDark = Color(0xFF571E3A), backdropRightDark = Color(0xFF3D2352),
    heroStart = Color(0xFF48102B), heroMid = Color(0xFF831843), heroEnd = Color(0xFFBE185D),
    heroGlow = Color(0xFFF9A8D4), heroFaint = Color(0xFFFFE2EE)
)

private val SlateSpec = FinancePaletteSpec(
    light = lightColorScheme(
        primary = Color(0xFF334155), onPrimary = Color.White, primaryContainer = Color(0xFFE2E8F0),
        onPrimaryContainer = Color(0xFF1E293B),
        secondary = Color(0xFF475569), onSecondary = Color.White, secondaryContainer = Color(0xFFE6EBF2),
        onSecondaryContainer = Color(0xFF263345),
        tertiary = Color(0xFFB45309), onTertiary = Color.White, tertiaryContainer = Color(0xFFFFE9CC),
        onTertiaryContainer = Color(0xFF6B2D03),
        background = Color(0xFFF4F6F8), onBackground = Color(0xFF18202A),
        surface = Color(0xFFFFFFFF), onSurface = Color(0xFF18202A), surfaceVariant = Color(0xFFECEFF3),
        onSurfaceVariant = Color(0xFF4B596A), outline = Color(0xFF768496), outlineVariant = Color(0xFFD2DAE4),
        surfaceContainerLow = Color(0xFFF7F9FB), surfaceContainer = Color(0xFFF0F3F6), surfaceContainerHigh = Color(0xFFE8EEF4),
        surfaceContainerHighest = Color(0xFFE0E7EF),
        inverseSurface = Color(0xFF1F2732), inverseOnSurface = Color(0xFFF1F5F9), inversePrimary = Color(0xFFCBD5E1),
        surfaceTint = Color(0xFF334155), scrim = Color(0xFF0F172A),
        error = Color(0xFFA0313B), onError = Color.White, errorContainer = Color(0xFFFFE8EA), onErrorContainer = Color(0xFF741D26)
    ),
    dark = darkColorScheme(
        primary = Color(0xFFCBD5E1), onPrimary = Color(0xFF1E293B), primaryContainer = Color(0xFF334155),
        onPrimaryContainer = Color(0xFFF1F5F9),
        secondary = Color(0xFFB6C2D1), onSecondary = Color(0xFF1F2937), secondaryContainer = Color(0xFF2D3848),
        onSecondaryContainer = Color(0xFFE2E8F0),
        tertiary = Color(0xFFFBBF24), onTertiary = Color(0xFF422006), tertiaryContainer = Color(0xFF5C3612),
        onTertiaryContainer = Color(0xFFFFEDD5),
        background = Color(0xFF10141A), onBackground = Color(0xFFF1F5F9),
        surface = Color(0xFF192029), onSurface = Color(0xFFF1F5F9), surfaceVariant = Color(0xFF232C38),
        onSurfaceVariant = Color(0xFFC0CAD7), outline = Color(0xFF8A96A6), outlineVariant = Color(0xFF384454),
        surfaceContainerLow = Color(0xFF1F2733), surfaceContainer = Color(0xFF252F3D), surfaceContainerHigh = Color(0xFF2D3848),
        surfaceContainerHighest = Color(0xFF364356),
        inverseSurface = Color(0xFFF4F6F8), inverseOnSurface = Color(0xFF18202A), inversePrimary = Color(0xFF334155),
        surfaceTint = Color(0xFFCBD5E1), scrim = Color.Black,
        error = Color(0xFFFFB2BB), onError = Color(0xFF5F111E), errorContainer = Color(0xFF5A2531), onErrorContainer = Color(0xFFFFDDE1)
    ),
    swatch = Color(0xFF334155),
    backdropLeftLight = Color(0xFFDDE5EE), backdropRightLight = Color(0xFFE5E9F0),
    backdropLeftDark = Color(0xFF24303F), backdropRightDark = Color(0xFF2C3442),
    heroStart = Color(0xFF141B24), heroMid = Color(0xFF253244), heroEnd = Color(0xFF3B4C63),
    heroGlow = Color(0xFF94A3B8), heroFaint = Color(0xFFE2E8F0)
)

internal fun paletteSpec(palette: ThemePalette): FinancePaletteSpec = when (palette) {
    ThemePalette.INDIGO -> IndigoSpec
    ThemePalette.EMERALD -> EmeraldSpec
    ThemePalette.OCEAN -> OceanSpec
    ThemePalette.AMBER -> AmberSpec
    ThemePalette.ROSE -> RoseSpec
    ThemePalette.SLATE -> SlateSpec
}

internal data class FinanceHeroStyle(
    val start: Color,
    val mid: Color,
    val end: Color,
    val glow: Color,
    val faint: Color
)

private val FinanceTypography = Typography(
    displaySmall = TextStyle(fontSize = 42.sp, lineHeight = 48.sp, fontWeight = FontWeight.Bold, letterSpacing = (-1.2).sp),
    headlineLarge = TextStyle(fontSize = 34.sp, lineHeight = 40.sp, fontWeight = FontWeight.Bold, letterSpacing = (-.8).sp),
    headlineSmall = TextStyle(fontSize = 24.sp, lineHeight = 31.sp, fontWeight = FontWeight.Bold, letterSpacing = (-.3).sp),
    titleLarge = TextStyle(fontSize = 21.sp, lineHeight = 27.sp, fontWeight = FontWeight.Bold, letterSpacing = (-.25).sp),
    titleMedium = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 23.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium)
)

internal val LocalFinanceDark = staticCompositionLocalOf { false }
internal val LocalFinanceAppearance = staticCompositionLocalOf { AppearancePreferences() }
internal val LocalFinanceHero = staticCompositionLocalOf {
    FinanceHeroStyle(IndigoSpec.heroStart, IndigoSpec.heroMid, IndigoSpec.heroEnd, IndigoSpec.heroGlow, IndigoSpec.heroFaint)
}
internal val LocalPrivacy = staticCompositionLocalOf { PrivacyPreferences() }

internal data class EntrySemanticColors(
    val container: Color,
    val content: Color,
    val accent: Color,
    val onAccent: Color,
    val border: Color
)

@Composable
internal fun entrySemanticColors(type: EntryType, amount: Long = 1L): EntrySemanticColors {
    val dark = LocalFinanceDark.current
    return when {
        type == EntryType.INCOME || (type == EntryType.ADJUSTMENT && amount > 0L) -> EntrySemanticColors(
            container = if (dark) Color(0xFF1D4538) else Color(0xFFDCF5E8),
            content = if (dark) Color(0xFF8EF0C6) else Color(0xFF0E6B4D),
            accent = if (dark) Color(0xFF6FE3B3) else Color(0xFF107A57),
            onAccent = if (dark) Color(0xFF0A241B) else Color.White,
            border = if (dark) Color(0xFF2E6E58) else Color(0xFFA7DFC5)
        )
        type == EntryType.EXPENSE || (type == EntryType.ADJUSTMENT && amount < 0L) -> EntrySemanticColors(
            container = if (dark) Color(0xFF52282E) else Color(0xFFFFE6E3),
            content = if (dark) Color(0xFFFFB4AC) else Color(0xFFB3261E),
            accent = if (dark) Color(0xFFFF9B91) else Color(0xFFC62E26),
            onAccent = if (dark) Color(0xFF331015) else Color.White,
            border = if (dark) Color(0xFF803D47) else Color(0xFFF5BDB7)
        )
        else -> EntrySemanticColors(
            container = if (dark) Color(0xFF213B54) else Color(0xFFE1F0FE),
            content = if (dark) Color(0xFF9ACBFF) else Color(0xFF155E9E),
            accent = if (dark) Color(0xFF7EBDFC) else Color(0xFF1A6BB5),
            onAccent = if (dark) Color(0xFF0C2238) else Color.White,
            border = if (dark) Color(0xFF345B82) else Color(0xFFB6D8FA)
        )
    }
}

@Composable
fun FinanceTheme(
    appearance: AppearancePreferences = AppearancePreferences(),
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val dark = appearance.resolveDark(systemDark)
    val context = LocalContext.current
    val spec = paletteSpec(appearance.palette)
    val dynamicActive = appearance.useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val colorScheme = when {
        dynamicActive && dark -> dynamicDarkColorScheme(context)
        dynamicActive -> dynamicLightColorScheme(context)
        dark -> spec.dark
        else -> spec.light
    }
    val hero = if (dynamicActive) {
        val base = colorScheme.primary
        val deep = Color(
            red = (base.red * 0.34f).coerceIn(0f, 1f),
            green = (base.green * 0.34f).coerceIn(0f, 1f),
            blue = (base.blue * 0.34f).coerceIn(0f, 1f),
            alpha = 1f
        )
        val mid = Color(
            red = (base.red * 0.54f).coerceIn(0f, 1f),
            green = (base.green * 0.54f).coerceIn(0f, 1f),
            blue = (base.blue * 0.54f).coerceIn(0f, 1f),
            alpha = 1f
        )
        val end = Color(
            red = (base.red * 0.76f).coerceIn(0f, 1f),
            green = (base.green * 0.76f).coerceIn(0f, 1f),
            blue = (base.blue * 0.76f).coerceIn(0f, 1f),
            alpha = 1f
        )
        FinanceHeroStyle(deep, mid, end, colorScheme.primaryContainer, Color.White.copy(alpha = 0.86f))
    } else {
        FinanceHeroStyle(spec.heroStart, spec.heroMid, spec.heroEnd, spec.heroGlow, spec.heroFaint)
    }
    val corners = appearance.corners
    CompositionLocalProvider(
        LocalFinanceDark provides dark,
        LocalFinanceAppearance provides appearance,
        LocalFinanceHero provides hero
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = FinanceTypography,
            shapes = Shapes(
                small = RoundedCornerShape(corners.smallDp.dp),
                medium = RoundedCornerShape(corners.mediumDp.dp),
                large = RoundedCornerShape(corners.largeDp.dp),
                extraLarge = RoundedCornerShape((corners.largeDp + 4).dp)
            ),
            content = content
        )
    }
}

@Composable
internal fun FinanceBackdrop() {
    val dark = LocalFinanceDark.current
    val appearance = LocalFinanceAppearance.current
    val base = MaterialTheme.colorScheme.background
    val spec = paletteSpec(appearance.palette)
    val dynamicActive = appearance.useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val left = when {
        dynamicActive -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (dark) .46f else .75f)
        dark -> spec.backdropLeftDark
        else -> spec.backdropLeftLight
    }
    val right = when {
        dynamicActive -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = if (dark) .42f else .72f)
        dark -> spec.backdropRightDark
        else -> spec.backdropRightLight
    }
    Canvas(Modifier.fillMaxSize().background(base)) {
        when (appearance.backdrop) {
            BackdropStyle.SOLID -> Unit
            BackdropStyle.GLOW -> {
                drawRect(Brush.radialGradient(listOf(left, Color.Transparent), Offset(0f, size.height * .06f), size.width * .85f))
                drawRect(Brush.radialGradient(listOf(right, Color.Transparent), Offset(size.width, size.height * .34f), size.width * .88f))
            }
            BackdropStyle.MESH -> {
                drawRect(Brush.radialGradient(listOf(left, Color.Transparent), Offset(0f, size.height * .04f), size.width * 1.05f))
                drawRect(Brush.radialGradient(listOf(right, Color.Transparent), Offset(size.width, size.height * .28f), size.width * 1.05f))
                drawRect(Brush.radialGradient(listOf(left.copy(alpha = .65f), Color.Transparent), Offset(size.width * .25f, size.height * .78f), size.width * .95f))
            }
        }
    }
}

@Composable
internal fun FinanceCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val corners = LocalFinanceAppearance.current.corners
    val dark = LocalFinanceDark.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(corners.cardDp.dp),
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (dark) .90f else .82f)
        )
    ) {
        Column(Modifier.fillMaxWidth(), content = content)
    }
}

@Composable
internal fun FinanceSymbol(image: ImageVector, container: Color, tint: Color, modifier: Modifier = Modifier) {
    val radius = (LocalFinanceAppearance.current.corners.smallDp + 2).dp
    Box(modifier.size(42.dp).background(container, RoundedCornerShape(radius)), contentAlignment = Alignment.Center) {
        Icon(image, null, Modifier.size(21.dp), tint)
    }
}

@Composable
internal fun FinanceSymbol(icon: Int, container: Color, tint: Color, modifier: Modifier = Modifier) {
    val radius = (LocalFinanceAppearance.current.corners.smallDp + 2).dp
    Box(modifier.size(42.dp).background(container, RoundedCornerShape(radius)), contentAlignment = Alignment.Center) {
        Icon(painterResource(icon), null, Modifier.size(21.dp), tint)
    }
}

@Composable
internal fun FinanceSecondaryButton(label: String, action: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    FilledTonalButton(
        onClick = action,
        modifier = modifier.heightIn(min = 48.dp),
        enabled = enabled,
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = 17.dp, vertical = 10.dp)
    ) { Text(label) }
}
