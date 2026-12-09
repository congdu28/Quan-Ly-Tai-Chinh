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
        onPrimaryContainer = Color(0xFF29227A), secondaryContainer = Color(0xFFE4EBFF),
        onSecondaryContainer = Color(0xFF202D64), background = Color(0xFFF1F4FB), onBackground = Color(0xFF17203A),
        surface = Color(0xFFFCFDFF), onSurface = Color(0xFF17203A), surfaceVariant = Color(0xFFEDF0F8),
        onSurfaceVariant = Color(0xFF4F5870), outline = Color(0xFF7B859F), outlineVariant = Color(0xFFDCE2F0),
        surfaceContainerLow = Color(0xFFF4F6FD), surfaceContainer = Color(0xFFEEF1FA), surfaceContainerHigh = Color(0xFFE9EDF7),
        surfaceContainerHighest = Color(0xFFE4E9F6),
        error = Color(0xFFA0313B), errorContainer = Color(0xFFFFE8EA), onErrorContainer = Color(0xFF741D26)
    ),
    dark = darkColorScheme(
        primary = Color(0xFFC2BCFF), onPrimary = Color(0xFF211D60), primaryContainer = Color(0xFF352E77),
        onPrimaryContainer = Color(0xFFEAE8FF), secondaryContainer = Color(0xFF2E3A66),
        onSecondaryContainer = Color(0xFFDFE8FF), background = Color(0xFF11162A), onBackground = Color(0xFFF2F4FF),
        surface = Color(0xFF1B233A), onSurface = Color(0xFFF2F4FF), surfaceVariant = Color(0xFF262F4A),
        onSurfaceVariant = Color(0xFFC0C8E1), outline = Color(0xFF8794B6), outlineVariant = Color(0xFF343F5E),
        surfaceContainerLow = Color(0xFF192138), surfaceContainer = Color(0xFF222B43), surfaceContainerHigh = Color(0xFF29334D),
        surfaceContainerHighest = Color(0xFF323D59),
        error = Color(0xFFFFB2BB), errorContainer = Color(0xFF532632), onErrorContainer = Color(0xFFFFDDE1)
    ),
    swatch = Color(0xFF4338CA),
    backdropLeftLight = Color(0xFFDAE9FF), backdropRightLight = Color(0xFFE5DCFF),
    backdropLeftDark = Color(0xFF203B58), backdropRightDark = Color(0xFF342B5B),
    heroStart = Color(0xFF18244C), heroMid = Color(0xFF2B367B), heroEnd = Color(0xFF4146A5),
    heroGlow = Color(0xFF86A9FF), heroFaint = Color(0xFFE1E8FF)
)

private val EmeraldSpec = FinancePaletteSpec(
    light = lightColorScheme(
        primary = Color(0xFF0F766E), onPrimary = Color.White, primaryContainer = Color(0xFFD5F5EE),
        onPrimaryContainer = Color(0xFF094944), secondaryContainer = Color(0xFFDDF3EC),
        onSecondaryContainer = Color(0xFF134B40), background = Color(0xFFF1F8F6), onBackground = Color(0xFF132A27),
        surface = Color(0xFFFBFFFE), onSurface = Color(0xFF132A27), surfaceVariant = Color(0xFFEAF3F0),
        onSurfaceVariant = Color(0xFF47625D), outline = Color(0xFF728E88), outlineVariant = Color(0xFFD4E5E0),
        surfaceContainerLow = Color(0xFFF3FAF8), surfaceContainer = Color(0xFFECF5F2), surfaceContainerHigh = Color(0xFFE5F0EC),
        surfaceContainerHighest = Color(0xFFDFECE7),
        error = Color(0xFFA0313B), errorContainer = Color(0xFFFFE8EA), onErrorContainer = Color(0xFF741D26)
    ),
    dark = darkColorScheme(
        primary = Color(0xFF7FE6D4), onPrimary = Color(0xFF073B35), primaryContainer = Color(0xFF135049),
        onPrimaryContainer = Color(0xFFD8FAF3), secondaryContainer = Color(0xFF1F4944),
        onSecondaryContainer = Color(0xFFD5F3EE), background = Color(0xFF0E1D1B), onBackground = Color(0xFFECF8F5),
        surface = Color(0xFF162A27), onSurface = Color(0xFFECF8F5), surfaceVariant = Color(0xFF213834),
        onSurfaceVariant = Color(0xFFB3CFC9), outline = Color(0xFF7E9D97), outlineVariant = Color(0xFF2E4B46),
        surfaceContainerLow = Color(0xFF142724), surfaceContainer = Color(0xFF1C322E), surfaceContainerHigh = Color(0xFF233B37),
        surfaceContainerHighest = Color(0xFF2B4540),
        error = Color(0xFFFFB2BB), errorContainer = Color(0xFF532632), onErrorContainer = Color(0xFFFFDDE1)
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
        onPrimaryContainer = Color(0xFF094266), secondaryContainer = Color(0xFFDFEEFA),
        onSecondaryContainer = Color(0xFF164261), background = Color(0xFFF0F6FB), onBackground = Color(0xFF122638),
        surface = Color(0xFFFBFEFF), onSurface = Color(0xFF122638), surfaceVariant = Color(0xFFE9F1F8),
        onSurfaceVariant = Color(0xFF496074), outline = Color(0xFF748CA1), outlineVariant = Color(0xFFD5E3EF),
        surfaceContainerLow = Color(0xFFF3F8FD), surfaceContainer = Color(0xFFECF3FA), surfaceContainerHigh = Color(0xFFE5EEF6),
        surfaceContainerHighest = Color(0xFFDFEAF4),
        error = Color(0xFFA0313B), errorContainer = Color(0xFFFFE8EA), onErrorContainer = Color(0xFF741D26)
    ),
    dark = darkColorScheme(
        primary = Color(0xFF8CD3FF), onPrimary = Color(0xFF073452), primaryContainer = Color(0xFF104B73),
        onPrimaryContainer = Color(0xFFDDF3FF), secondaryContainer = Color(0xFF1E4460),
        onSecondaryContainer = Color(0xFFD9EEFF), background = Color(0xFF0D1A26), onBackground = Color(0xFFEDF6FD),
        surface = Color(0xFF152738), onSurface = Color(0xFFEDF6FD), surfaceVariant = Color(0xFF20354A),
        onSurfaceVariant = Color(0xFFB5CADC), outline = Color(0xFF7D97B0), outlineVariant = Color(0xFF2D465E),
        surfaceContainerLow = Color(0xFF132434), surfaceContainer = Color(0xFF1B2F42), surfaceContainerHigh = Color(0xFF22384D),
        surfaceContainerHighest = Color(0xFF2B4259),
        error = Color(0xFFFFB2BB), errorContainer = Color(0xFF532632), onErrorContainer = Color(0xFFFFDDE1)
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
        onPrimaryContainer = Color(0xFF6B2D03), secondaryContainer = Color(0xFFFBEBD8),
        onSecondaryContainer = Color(0xFF5D3615), background = Color(0xFFFBF6F0), onBackground = Color(0xFF2E1F13),
        surface = Color(0xFFFFFDFA), onSurface = Color(0xFF2E1F13), surfaceVariant = Color(0xFFF6EDE3),
        onSurfaceVariant = Color(0xFF6A5645), outline = Color(0xFF96806D), outlineVariant = Color(0xFFEADCCF),
        surfaceContainerLow = Color(0xFFFDF8F2), surfaceContainer = Color(0xFFF8F0E7), surfaceContainerHigh = Color(0xFFF3E9DE),
        surfaceContainerHighest = Color(0xFFEEE2D5),
        error = Color(0xFFA0313B), errorContainer = Color(0xFFFFE8EA), onErrorContainer = Color(0xFF741D26)
    ),
    dark = darkColorScheme(
        primary = Color(0xFFFFC982), onPrimary = Color(0xFF4D2300), primaryContainer = Color(0xFF6E3809),
        onPrimaryContainer = Color(0xFFFFEDD6), secondaryContainer = Color(0xFF533923),
        onSecondaryContainer = Color(0xFFFAE6D2), background = Color(0xFF1F1610), onBackground = Color(0xFFFCF3EA),
        surface = Color(0xFF2C2017), onSurface = Color(0xFFFCF3EA), surfaceVariant = Color(0xFF3C2D22),
        onSurfaceVariant = Color(0xFFD8C2AF), outline = Color(0xFFA48C78), outlineVariant = Color(0xFF513E30),
        surfaceContainerLow = Color(0xFF291E15), surfaceContainer = Color(0xFF34271D), surfaceContainerHigh = Color(0xFF3E3024),
        surfaceContainerHighest = Color(0xFF49392C),
        error = Color(0xFFFFB2BB), errorContainer = Color(0xFF532632), onErrorContainer = Color(0xFFFFDDE1)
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
        onPrimaryContainer = Color(0xFF6E0B34), secondaryContainer = Color(0xFFFBE4EE),
        onSecondaryContainer = Color(0xFF5F1D3A), background = Color(0xFFFBF3F7), onBackground = Color(0xFF2F1722),
        surface = Color(0xFFFFFCFD), onSurface = Color(0xFF2F1722), surfaceVariant = Color(0xFFF6EAF0),
        onSurfaceVariant = Color(0xFF6B4F5C), outline = Color(0xFF987B89), outlineVariant = Color(0xFFEAD7E0),
        surfaceContainerLow = Color(0xFFFDF5F9), surfaceContainer = Color(0xFFF8EDF2), surfaceContainerHigh = Color(0xFFF3E5EC),
        surfaceContainerHighest = Color(0xFFEEDEE6),
        error = Color(0xFFA0313B), errorContainer = Color(0xFFFFE8EA), onErrorContainer = Color(0xFF741D26)
    ),
    dark = darkColorScheme(
        primary = Color(0xFFFFB1CE), onPrimary = Color(0xFF570829), primaryContainer = Color(0xFF7C1742),
        onPrimaryContainer = Color(0xFFFFE4EE), secondaryContainer = Color(0xFF58293E),
        onSecondaryContainer = Color(0xFFFCE0EC), background = Color(0xFF201119), onBackground = Color(0xFFFDF1F6),
        surface = Color(0xFF2D1A24), onSurface = Color(0xFFFDF1F6), surfaceVariant = Color(0xFF3D2632),
        onSurfaceVariant = Color(0xFFD9BCC9), outline = Color(0xFFA68695), outlineVariant = Color(0xFF543645),
        surfaceContainerLow = Color(0xFF2A1821), surfaceContainer = Color(0xFF35202B), surfaceContainerHigh = Color(0xFF402834),
        surfaceContainerHighest = Color(0xFF4B303E),
        error = Color(0xFFFFB2BB), errorContainer = Color(0xFF532632), onErrorContainer = Color(0xFFFFDDE1)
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
        onPrimaryContainer = Color(0xFF1E293B), secondaryContainer = Color(0xFFE6EBF2),
        onSecondaryContainer = Color(0xFF263345), background = Color(0xFFF4F6F8), onBackground = Color(0xFF18202A),
        surface = Color(0xFFFFFFFF), onSurface = Color(0xFF18202A), surfaceVariant = Color(0xFFECEFF3),
        onSurfaceVariant = Color(0xFF526071), outline = Color(0xFF7D8B9C), outlineVariant = Color(0xFFD8DFE8),
        surfaceContainerLow = Color(0xFFF7F9FB), surfaceContainer = Color(0xFFF0F3F6), surfaceContainerHigh = Color(0xFFEAEFF4),
        surfaceContainerHighest = Color(0xFFE3E9F0),
        error = Color(0xFFA0313B), errorContainer = Color(0xFFFFE8EA), onErrorContainer = Color(0xFF741D26)
    ),
    dark = darkColorScheme(
        primary = Color(0xFFCBD5E1), onPrimary = Color(0xFF1E293B), primaryContainer = Color(0xFF334155),
        onPrimaryContainer = Color(0xFFF1F5F9), secondaryContainer = Color(0xFF2D3848),
        onSecondaryContainer = Color(0xFFE2E8F0), background = Color(0xFF11151B), onBackground = Color(0xFFF1F5F9),
        surface = Color(0xFF1A2029), onSurface = Color(0xFFF1F5F9), surfaceVariant = Color(0xFF252D39),
        onSurfaceVariant = Color(0xFFBAC4D1), outline = Color(0xFF8692A2), outlineVariant = Color(0xFF343F4F),
        surfaceContainerLow = Color(0xFF181E26), surfaceContainer = Color(0xFF202732), surfaceContainerHigh = Color(0xFF27303D),
        surfaceContainerHighest = Color(0xFF303A49),
        error = Color(0xFFFFB2BB), errorContainer = Color(0xFF532632), onErrorContainer = Color(0xFFFFDDE1)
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
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(corners.cardDp.dp),
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = .76f))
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
