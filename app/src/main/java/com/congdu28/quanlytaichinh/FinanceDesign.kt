package com.congdu28.quanlytaichinh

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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val LightColors = lightColorScheme(
    primary = Color(0xFF4338CA), onPrimary = Color.White, primaryContainer = Color(0xFFE7E7FF),
    onPrimaryContainer = Color(0xFF29227A), secondaryContainer = Color(0xFFE4EBFF),
    onSecondaryContainer = Color(0xFF202D64), background = Color(0xFFF1F4FB), onBackground = Color(0xFF17203A),
    surface = Color(0xFFFCFDFF), onSurface = Color(0xFF17203A), surfaceVariant = Color(0xFFEDF0F8),
    onSurfaceVariant = Color(0xFF4F5870), outline = Color(0xFF7B859F), outlineVariant = Color(0xFFDCE2F0),
    surfaceContainerLow = Color(0xFFF4F6FD), surfaceContainer = Color(0xFFEEF1FA), surfaceContainerHigh = Color(0xFFE9EDF7),
    surfaceContainerHighest = Color(0xFFE4E9F6),
    error = Color(0xFFA0313B), errorContainer = Color(0xFFFFE8EA), onErrorContainer = Color(0xFF741D26)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFC2BCFF), onPrimary = Color(0xFF211D60), primaryContainer = Color(0xFF352E77),
    onPrimaryContainer = Color(0xFFEAE8FF), secondaryContainer = Color(0xFF2E3A66),
    onSecondaryContainer = Color(0xFFDFE8FF), background = Color(0xFF11162A), onBackground = Color(0xFFF2F4FF),
    surface = Color(0xFF1B233A), onSurface = Color(0xFFF2F4FF), surfaceVariant = Color(0xFF262F4A),
    onSurfaceVariant = Color(0xFFC0C8E1), outline = Color(0xFF8794B6), outlineVariant = Color(0xFF343F5E),
    surfaceContainerLow = Color(0xFF192138), surfaceContainer = Color(0xFF222B43), surfaceContainerHigh = Color(0xFF29334D),
    surfaceContainerHighest = Color(0xFF323D59),
    error = Color(0xFFFFB2BB), errorContainer = Color(0xFF532632), onErrorContainer = Color(0xFFFFDDE1)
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

@Composable
fun FinanceTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalFinanceDark provides dark) {
        MaterialTheme(
            colorScheme = if (dark) DarkColors else LightColors,
            typography = FinanceTypography,
            shapes = Shapes(small = RoundedCornerShape(12.dp), medium = RoundedCornerShape(18.dp),
                large = RoundedCornerShape(24.dp), extraLarge = RoundedCornerShape(30.dp)),
            content = content
        )
    }
}

@Composable
internal fun FinanceBackdrop() {
    val dark = LocalFinanceDark.current
    val base = MaterialTheme.colorScheme.background
    Canvas(Modifier.fillMaxSize().background(base)) {
        val left = if (dark) Color(0xFF203B58) else Color(0xFFDAE9FF)
        val right = if (dark) Color(0xFF342B5B) else Color(0xFFE5DCFF)
        drawRect(Brush.radialGradient(listOf(left, Color.Transparent), Offset(0f, size.height * .06f), size.width * .85f))
        drawRect(Brush.radialGradient(listOf(right, Color.Transparent), Offset(size.width, size.height * .34f), size.width * .88f))
    }
}

@Composable
internal fun FinanceCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(23.dp), color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = .76f))) {
        Column(Modifier.fillMaxWidth(), content = content)
    }
}

@Composable
internal fun FinanceSymbol(image: ImageVector, container: Color, tint: Color, modifier: Modifier = Modifier) {
    Box(modifier.size(42.dp).background(container, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
        Icon(image, null, Modifier.size(21.dp), tint)
    }
}

@Composable
internal fun FinanceSymbol(icon: Int, container: Color, tint: Color, modifier: Modifier = Modifier) {
    Box(modifier.size(42.dp).background(container, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
        Icon(painterResource(icon), null, Modifier.size(21.dp), tint)
    }
}

@Composable
internal fun FinanceSecondaryButton(label: String, action: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    FilledTonalButton(onClick = action, modifier = modifier.heightIn(min = 48.dp), enabled = enabled,
        shape = CircleShape, contentPadding = PaddingValues(horizontal = 17.dp, vertical = 10.dp)) { Text(label) }
}
