package com.congdu28.quanlytaichinh

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun SettingsSectionLabel(title: String) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelMedium.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp
        ),
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 6.dp, top = 4.dp)
    )
}

@Composable
internal fun StatusBadge(text: String, active: Boolean) {
    val colors = MaterialTheme.colorScheme
    Box(
        Modifier
            .clip(CircleShape)
            .background(if (active) colors.primaryContainer else colors.surfaceContainerHighest)
            .padding(horizontal = 9.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = if (active) colors.onPrimaryContainer else colors.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SecuritySettingsCard(
    lockConfig: AppLockConfig,
    hideBalances: Boolean,
    authMessage: String?,
    onToggleLock: () -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onUpdateTimeout: (LockTimeout) -> Unit,
    onToggleHideBalances: (Boolean) -> Unit,
    onOpenPassword: (PasswordDialogMode) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val compact = LocalFinanceAppearance.current.density == UiDensity.COMPACT
    val pad = if (compact) 12.dp else 16.dp
    FinanceCard {
        Column(Modifier.fillMaxWidth()) {
            // Row 1: Master App Lock Switch
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleLock)
                    .padding(horizontal = pad, vertical = pad),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FinanceSymbol(Icons.Default.Lock, colors.primaryContainer, colors.onPrimaryContainer)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Text("Khóa khi rời ứng dụng", style = MaterialTheme.typography.titleMedium)
                        StatusBadge(if (lockConfig.active) "Đang bật" else "Đang tắt", lockConfig.active)
                    }
                    Text(
                        lockConfig.methodSummary(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                }
                Switch(
                    checked = lockConfig.active,
                    onCheckedChange = { onToggleLock() },
                    modifier = Modifier.testTag("lock-master-switch")
                )
            }

            HorizontalDivider(
                Modifier.padding(horizontal = pad),
                color = colors.outlineVariant.copy(alpha = 0.65f)
            )

            // Row 2: Biometric / Android Device Lock
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { onToggleBiometric(!lockConfig.biometricEnabled) }
                    .padding(horizontal = pad, vertical = if (compact) 10.dp else 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Sinh trắc học / khóa máy", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    Text(
                        "Mở nhanh bằng vân tay, khuôn mặt hoặc PIN Android",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant
                    )
                }
                Switch(
                    checked = lockConfig.biometricEnabled,
                    onCheckedChange = onToggleBiometric,
                    modifier = Modifier.testTag("lock-biometric-switch")
                )
            }

            HorizontalDivider(
                Modifier.padding(horizontal = pad),
                color = colors.outlineVariant.copy(alpha = 0.65f)
            )

            // Row 3: App Password
            Column(
                Modifier.fillMaxWidth().padding(horizontal = pad, vertical = if (compact) 10.dp else 13.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Text("Mật khẩu ứng dụng", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                            if (lockConfig.hasPassword) StatusBadge("Đã đặt", true)
                        }
                        Text(
                            if (lockConfig.hasPassword) "Dùng mật khẩu riêng để mở khóa ứng dụng bất cứ lúc nào"
                            else "Đặt mật khẩu riêng (4–32 ký tự) để dùng kèm hoặc thay sinh trắc học",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
                if (!lockConfig.hasPassword) {
                    FilledTonalButton(
                        onClick = { onOpenPassword(PasswordDialogMode.SET) },
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp).testTag("set-app-password")
                    ) { Text("Đặt mật khẩu ứng dụng") }
                } else {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { onOpenPassword(PasswordDialogMode.CHANGE) },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f).heightIn(min = 44.dp).testTag("change-app-password")
                        ) { Text("Đổi mật khẩu") }
                        OutlinedButton(
                            onClick = { onOpenPassword(PasswordDialogMode.REMOVE) },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f).heightIn(min = 44.dp).testTag("remove-app-password")
                        ) { Text("Xóa mật khẩu") }
                    }
                }
                authMessage?.let {
                    Surface(
                        shape = RoundedCornerShape(LocalFinanceAppearance.current.corners.smallDp.dp),
                        color = colors.errorContainer
                    ) {
                        Text(
                            it,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onErrorContainer,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 11.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            HorizontalDivider(
                Modifier.padding(horizontal = pad),
                color = colors.outlineVariant.copy(alpha = 0.65f)
            )

            // Row 4: Lock Timeout
            Column(
                Modifier.fillMaxWidth().padding(horizontal = pad, vertical = if (compact) 10.dp else 13.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Text("Tự khóa sau khi rời ứng dụng", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LockTimeout.entries.forEach { option ->
                        FilterChip(
                            selected = lockConfig.timeout == option,
                            onClick = { onUpdateTimeout(option) },
                            label = { Text(option.label) },
                            modifier = Modifier.testTag("lock-timeout-${option.name.lowercase()}")
                        )
                    }
                }
            }

            HorizontalDivider(
                Modifier.padding(horizontal = pad),
                color = colors.outlineVariant.copy(alpha = 0.65f)
            )

            // Row 5: Privacy Mode (Hide Balances)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { onToggleHideBalances(!hideBalances) }
                    .padding(horizontal = pad, vertical = if (compact) 10.dp else 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Ẩn số dư trên màn hình", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    Text(
                        "Che số tiền thành •••••• ₫ để đảm bảo riêng tư nơi đông người",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant
                    )
                }
                Switch(
                    checked = hideBalances,
                    onCheckedChange = onToggleHideBalances,
                    modifier = Modifier.testTag("privacy-hide-balances-switch")
                )
            }
        }
    }
}

@Composable
internal fun FinanceDataSettingsCard(
    plan: BalancePlan,
    defaultWallet: Wallet?,
    hasActiveWallets: Boolean,
    customCategoryCount: Int,
    dataFileState: FinanceDataFileState,
    onSelectDefaultWallet: () -> Unit,
    onManageCategories: () -> Unit,
    onEditPlan: () -> Unit,
    onPickDataFile: (FinanceFileAction) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val compact = LocalFinanceAppearance.current.density == UiDensity.COMPACT
    val pad = if (compact) 12.dp else 16.dp
    val largeFont = LocalDensity.current.fontScale > 1.3f

    FinanceCard {
        Column(Modifier.fillMaxWidth()) {
            // Row 0: Default Primary Wallet
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(enabled = hasActiveWallets, onClick = onSelectDefaultWallet)
                    .padding(horizontal = pad, vertical = pad)
                    .testTag("settings-default-wallet"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FinanceSymbol(R.drawable.ic_wallet_outline, colors.primaryContainer, colors.onPrimaryContainer)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Text("Ví chính mặc định", style = MaterialTheme.typography.titleMedium)
                        if (defaultWallet != null) StatusBadge(defaultWallet.name, true)
                    }
                    Text(
                        when {
                            defaultWallet != null -> "Tự động chọn sẵn khi ghi chi tiêu"
                            hasActiveWallets -> "Chưa đặt · Chạm để chọn ví dùng thường xuyên"
                            else -> "Tạo ví trước để đặt ví chính mặc định"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                }
                if (hasActiveWallets) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Chọn ví chính",
                        tint = colors.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider(
                Modifier.padding(horizontal = pad),
                color = colors.outlineVariant.copy(alpha = 0.65f)
            )

            // Row 0.5: Custom Categories
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onManageCategories)
                    .padding(horizontal = pad, vertical = pad)
                    .testTag("settings-custom-categories"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FinanceSymbol(Icons.AutoMirrored.Filled.List, colors.secondaryContainer, colors.onSecondaryContainer)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Text("Danh mục thu / chi", style = MaterialTheme.typography.titleMedium)
                        if (customCategoryCount > 0) StatusBadge("+$customCategoryCount riêng", true)
                    }
                    Text(
                        "Tự thêm danh mục và từ khóa nhận diện cho giọng nói",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                }
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Quản lý danh mục",
                    tint = colors.onSurfaceVariant
                )
            }

            HorizontalDivider(
                Modifier.padding(horizontal = pad),
                color = colors.outlineVariant.copy(alpha = 0.65f)
            )

            // Row 1: Payday & Reserve Plan
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onEditPlan)
                    .padding(horizontal = pad, vertical = pad),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FinanceSymbol(Icons.Default.DateRange, colors.secondaryContainer, colors.onSecondaryContainer)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Kỳ lương và khoản để dành", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${plan.payday?.let(::dateText) ?: "Chưa chọn ngày"} · ${money(plan.reserve)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                }
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Chỉnh sửa",
                    tint = colors.onSurfaceVariant
                )
            }

            HorizontalDivider(
                Modifier.padding(horizontal = pad),
                color = colors.outlineVariant.copy(alpha = 0.65f)
            )

            // Row 2: Backup, Restore, Export CSV
            Column(
                Modifier.fillMaxWidth().padding(horizontal = pad, vertical = pad),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FinanceSymbol(Icons.Default.Settings, colors.primaryContainer, colors.onPrimaryContainer)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Sao lưu và xuất dữ liệu", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Lưu tệp JSON ở nơi riêng tư hoặc xuất bảng giao dịch CSV.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
                Button(
                    enabled = !dataFileState.busy,
                    onClick = { onPickDataFile(FinanceFileAction.BACKUP) },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp)
                ) { Text("Sao lưu dữ liệu") }
                if (largeFont) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            enabled = !dataFileState.busy,
                            onClick = { onPickDataFile(FinanceFileAction.RESTORE) },
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp)
                        ) { Text("Khôi phục từ tệp") }
                        OutlinedButton(
                            enabled = !dataFileState.busy,
                            onClick = { onPickDataFile(FinanceFileAction.CSV) },
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp)
                        ) { Text("Xuất giao dịch CSV") }
                    }
                } else {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            enabled = !dataFileState.busy,
                            onClick = { onPickDataFile(FinanceFileAction.RESTORE) },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        ) { Text("Khôi phục từ tệp", maxLines = 1) }
                        OutlinedButton(
                            enabled = !dataFileState.busy,
                            onClick = { onPickDataFile(FinanceFileAction.CSV) },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        ) { Text("Xuất CSV", maxLines = 1) }
                    }
                }
                if (dataFileState.busy) {
                    Text("Đang xử lý tệp…", style = MaterialTheme.typography.labelMedium, color = colors.primary)
                }
            }
        }
    }
}
