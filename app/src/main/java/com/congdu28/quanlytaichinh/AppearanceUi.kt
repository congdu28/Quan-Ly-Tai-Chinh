package com.congdu28.quanlytaichinh

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AppearanceSettingsCard(
    appearance: AppearancePreferences,
    onUpdate: (AppearancePreferences) -> Unit,
    onCustomize: () -> Unit
) {
    val dynamicSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val colors = MaterialTheme.colorScheme
    val compact = LocalFinanceAppearance.current.density == UiDensity.COMPACT
    val pad = if (compact) 12.dp else 16.dp
    FinanceCard {
        Column(Modifier.fillMaxWidth()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onCustomize)
                    .padding(horizontal = pad, vertical = pad)
                    .testTag("open-appearance-sheet"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FinanceSymbol(Icons.Default.Star, colors.primaryContainer, colors.onPrimaryContainer)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Giao diện và màu sắc", style = MaterialTheme.typography.titleMedium)
                    Text(
                        appearance.summary(dynamicSupported),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                }
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Tùy chỉnh chi tiết",
                    tint = colors.onSurfaceVariant
                )
            }

            HorizontalDivider(
                Modifier.padding(horizontal = pad),
                color = colors.outlineVariant.copy(alpha = 0.65f)
            )

            Column(
                Modifier.fillMaxWidth().padding(horizontal = pad, vertical = if (compact) 10.dp else 13.dp),
                verticalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                // Full-width segmented mode picker
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(colors.surfaceContainerLow)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ThemeMode.entries.forEach { mode ->
                        val selected = appearance.mode == mode
                        Box(
                            Modifier
                                .weight(1f)
                                .heightIn(min = 38.dp)
                                .clip(CircleShape)
                                .background(if (selected) colors.primaryContainer else Color.Transparent)
                                .clickable(role = Role.RadioButton) { onUpdate(appearance.copy(mode = mode)) }
                                .testTag("theme-mode-${mode.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                mode.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                            )
                        }
                    }
                }

                // Balanced color swatch strip + customize pill
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FlowRow(
                        Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ThemePalette.entries.forEach { palette ->
                            val selected = !appearance.useDynamicColor && appearance.palette == palette
                            PaletteDot(
                                color = paletteSpec(palette).swatch,
                                selected = selected,
                                onClick = { onUpdate(appearance.copy(palette = palette, useDynamicColor = false)) }
                            )
                        }
                    }
                    TextButton(
                        onClick = onCustomize,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) { Text("Chi tiết", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AppearanceCustomizationSheet(
    appearance: AppearancePreferences,
    onUpdate: (AppearancePreferences) -> Unit,
    dismiss: () -> Unit
) {
    val dynamicSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    FinanceSheet(
        onDismissRequest = dismiss,
        title = { Text("Tùy chỉnh giao diện") },
        text = {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                AppearancePreview(appearance)

                OptionSection("Chế độ sáng / tối") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = appearance.mode == mode,
                                onClick = { onUpdate(appearance.copy(mode = mode)) },
                                label = { Text(mode.label) }
                            )
                        }
                    }
                }

                OptionSection("Bảng màu chủ đạo") {
                    if (dynamicSupported) {
                        Row(
                            Modifier.fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onUpdate(appearance.copy(useDynamicColor = !appearance.useDynamicColor)) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("Màu theo hình nền (Material You)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text("Tự đồng bộ tông màu với hệ thống Android", style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = appearance.useDynamicColor,
                                onCheckedChange = { onUpdate(appearance.copy(useDynamicColor = it)) }
                            )
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemePalette.entries.forEach { palette ->
                            val selected = !appearance.useDynamicColor && appearance.palette == palette
                            val spec = paletteSpec(palette)
                            Surface(
                                onClick = { onUpdate(appearance.copy(palette = palette, useDynamicColor = false)) },
                                shape = CircleShape,
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Box(
                                        Modifier.size(18.dp).background(spec.swatch, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (selected) Icon(Icons.Default.Check, null, Modifier.size(12.dp), tint = Color.White)
                                    }
                                    Text(
                                        palette.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                OptionSection("Độ bo góc thẻ") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        CornerStyle.entries.forEach { style ->
                            FilterChip(
                                selected = appearance.corners == style,
                                onClick = { onUpdate(appearance.copy(corners = style)) },
                                label = { Text(style.label) }
                            )
                        }
                    }
                }

                OptionSection("Phong cách nền") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        BackdropStyle.entries.forEach { style ->
                            FilterChip(
                                selected = appearance.backdrop == style,
                                onClick = { onUpdate(appearance.copy(backdrop = style)) },
                                label = { Text(style.label) }
                            )
                        }
                    }
                }

                OptionSection("Mật độ hiển thị") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        UiDensity.entries.forEach { density ->
                            FilterChip(
                                selected = appearance.density == density,
                                onClick = { onUpdate(appearance.copy(density = density)) },
                                label = { Text(density.label) }
                            )
                        }
                    }
                }
            }
        },
        dismissButton = {
            if (appearance != AppearancePreferences()) {
                TextButton(onClick = { onUpdate(AppearancePreferences()) }) { Text("Đặt lại mặc định") }
            }
        },
        confirmButton = {
            Button(onClick = dismiss) { Text("Xong") }
        }
    )
}

@Composable
private fun OptionSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        content()
    }
}

@Composable
private fun PaletteDot(color: Color, selected: Boolean, onClick: () -> Unit) {
    val ring = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
    Box(
        Modifier.size(30.dp)
            .clip(CircleShape)
            .border(2.dp, ring, CircleShape)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(3.5.dp)
            .background(color, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (selected) Icon(Icons.Default.Check, null, Modifier.size(13.dp), tint = Color.White)
    }
}

@Composable
private fun AppearancePreview(appearance: AppearancePreferences) {
    val hero = LocalFinanceHero.current
    val colors = MaterialTheme.colorScheme
    val cardShape = RoundedCornerShape(appearance.corners.cardDp.dp)
    val itemPad = if (appearance.density == UiDensity.COMPACT) 9.dp else 13.dp
    Column(
        Modifier.fillMaxWidth()
            .clip(cardShape)
            .background(colors.background)
            .border(1.dp, colors.outlineVariant, cardShape)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(if (appearance.density == UiDensity.COMPACT) 7.dp else 10.dp)
    ) {
        Box(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(appearance.corners.largeDp.dp))
                .background(Brush.linearGradient(listOf(hero.start, hero.mid, hero.end)))
                .padding(horizontal = 14.dp, vertical = 11.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Tổng số dư · Xem trước", style = MaterialTheme.typography.labelMedium, color = hero.faint)
                Text("12.450.000 ₫", style = MaterialTheme.typography.titleLarge, color = Color.White)
            }
        }
        Surface(
            shape = cardShape,
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = .76f))
        ) {
            Row(
                Modifier.fillMaxWidth().padding(itemPad),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    Modifier.size(34.dp).background(colors.secondaryContainer, RoundedCornerShape((appearance.corners.smallDp + 2).dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.KeyboardArrowDown, null, Modifier.size(18.dp), tint = colors.onSecondaryContainer)
                }
                Column(Modifier.weight(1f)) {
                    Text("Cà phê sáng", style = MaterialTheme.typography.labelLarge, color = colors.onSurface)
                    Text("Ăn uống · Tiền mặt", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                }
                Text("−35.000 ₫", style = MaterialTheme.typography.labelLarge, color = colors.onSurface)
            }
        }
    }
}
