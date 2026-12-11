package com.congdu28.quanlytaichinh

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SettingsTitleRow(
    title: String,
    badge: String? = null,
    badgeActive: Boolean = false,
    style: TextStyle = MaterialTheme.typography.titleMedium
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = title,
            style = style,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        if (!badge.isNullOrBlank()) {
            Box(Modifier.align(Alignment.CenterVertically)) {
                StatusBadge(badge, badgeActive)
            }
        }
    }
}

@Composable
internal fun SettingsAccordionCard(
    title: String,
    subtitle: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    icon: ImageVector? = null,
    iconPainter: Painter? = null,
    badge: String? = null,
    badgeActive: Boolean = false,
    highlightIcon: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val compact = LocalFinanceAppearance.current.density == UiDensity.COMPACT
    val pad = if (compact) 12.dp else 16.dp
    val activeTone = expanded || highlightIcon

    FinanceCard(modifier) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(horizontal = pad, vertical = if (compact) 11.dp else 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (activeTone) colors.primaryContainer else colors.secondaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    val tint = if (activeTone) colors.onPrimaryContainer else colors.onSecondaryContainer
                    when {
                        icon != null -> Icon(icon, null, Modifier.size(20.dp), tint = tint)
                        iconPainter != null -> Icon(iconPainter, null, Modifier.size(20.dp), tint = tint)
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    SettingsTitleRow(title, badge, badgeActive)
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = if (expanded) "Thu gọn $title" else "Mở rộng $title",
                    tint = if (expanded) colors.primary else colors.onSurfaceVariant
                )
            }
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(Modifier.fillMaxWidth()) {
                    HorizontalDivider(
                        Modifier.padding(horizontal = pad),
                        color = colors.outlineVariant.copy(alpha = 0.65f)
                    )
                    content()
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SecuritySettingsCard(
    lockConfig: AppLockConfig,
    privacy: PrivacyPreferences,
    authMessage: String?,
    onToggleLock: () -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onUpdateTimeout: (LockTimeout) -> Unit,
    onToggleHideWalletBalances: (Boolean) -> Unit,
    onToggleHideSpendingAmounts: (Boolean) -> Unit,
    onOpenPassword: (PasswordDialogMode) -> Unit,
    expanded: Boolean = true,
    onToggleExpand: () -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme
    val compact = LocalFinanceAppearance.current.density == UiDensity.COMPACT
    val pad = if (compact) 12.dp else 16.dp
    val largeFont = LocalDensity.current.fontScale > 1.3f
    val privacyActive = privacy.hideWalletBalances || privacy.hideSpendingAmounts
    val headerBadge = when {
        lockConfig.active -> "Đang khóa"
        privacyActive -> "Đang ẩn"
        else -> "Tắt"
    }
    val headerSubtitle = buildList {
        add(if (lockConfig.active) lockConfig.methodSummary() else "Chưa bật khóa")
        if (privacy.hideWalletBalances) add("Ẩn số dư")
        if (privacy.hideSpendingAmounts) add("Ẩn thu chi")
    }.joinToString(" · ")

    SettingsAccordionCard(
        title = "Bảo mật & Riêng tư",
        subtitle = headerSubtitle,
        expanded = expanded,
        onToggle = onToggleExpand,
        icon = Icons.Default.Lock,
        badge = headerBadge,
        badgeActive = lockConfig.active || privacyActive
    ) {
        // Row 1: Master App Lock Switch
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleLock)
                .padding(horizontal = pad, vertical = pad),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                SettingsTitleRow(
                    title = "Khóa khi rời ứng dụng",
                    badge = if (lockConfig.active) "Đang bật" else "Đang tắt",
                    badgeActive = lockConfig.active,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium)
                )
                Text(
                    lockConfig.methodSummary(),
                    style = MaterialTheme.typography.labelMedium,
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
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    SettingsTitleRow(
                        title = "Mật khẩu ứng dụng",
                        badge = if (lockConfig.hasPassword) "Đã đặt" else null,
                        badgeActive = true,
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium)
                    )
                    Text(
                        if (lockConfig.hasPassword) "Dùng mật khẩu riêng để mở khóa ứng dụng bất cứ lúc nào"
                        else "Đặt mật khẩu riêng (4–32 ký tự) để dùng kèm hoặc thay sinh trắc học",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant
                    )
                }
                if (!lockConfig.hasPassword) {
                    FilledTonalButton(
                        onClick = { onOpenPassword(PasswordDialogMode.SET) },
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp).testTag("set-app-password")
                    ) { Text("Đặt mật khẩu ứng dụng") }
                } else if (largeFont) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            onClick = { onOpenPassword(PasswordDialogMode.CHANGE) },
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp).testTag("change-app-password")
                        ) { Text("Đổi mật khẩu", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        OutlinedButton(
                            onClick = { onOpenPassword(PasswordDialogMode.REMOVE) },
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp).testTag("remove-app-password")
                        ) { Text("Xóa mật khẩu", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    }
                } else {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { onOpenPassword(PasswordDialogMode.CHANGE) },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f).heightIn(min = 44.dp).testTag("change-app-password"),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        ) { Text("Đổi mật khẩu", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        OutlinedButton(
                            onClick = { onOpenPassword(PasswordDialogMode.REMOVE) },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f).heightIn(min = 44.dp).testTag("remove-app-password"),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        ) { Text("Xóa mật khẩu", maxLines = 1, overflow = TextOverflow.Ellipsis) }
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

            // Row 5: Privacy Mode — Hide Wallet Balances
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { onToggleHideWalletBalances(!privacy.hideWalletBalances) }
                    .padding(horizontal = pad, vertical = if (compact) 10.dp else 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Ẩn số dư ví", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    Text(
                        "Che tổng số dư, kế hoạch và số dư từng ví",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant
                    )
                }
                Switch(
                    checked = privacy.hideWalletBalances,
                    onCheckedChange = onToggleHideWalletBalances,
                    modifier = Modifier.testTag("privacy-hide-wallet-switch")
                )
            }

            HorizontalDivider(
                Modifier.padding(horizontal = pad),
                color = colors.outlineVariant.copy(alpha = 0.65f)
            )

            // Row 6: Privacy Mode — Hide Spending / Transactions
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { onToggleHideSpendingAmounts(!privacy.hideSpendingAmounts) }
                    .padding(horizontal = pad, vertical = if (compact) 10.dp else 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Ẩn số tiền thu chi", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    Text(
                        "Che số tiền giao dịch, thu chi tháng và biểu đồ",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant
                    )
                }
                Switch(
                    checked = privacy.hideSpendingAmounts,
                    onCheckedChange = onToggleHideSpendingAmounts,
                    modifier = Modifier.testTag("privacy-hide-spending-switch")
                )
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
    onPickDataFile: (FinanceFileAction) -> Unit,
    expanded: Boolean = true,
    onToggleExpand: () -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme
    val compact = LocalFinanceAppearance.current.density == UiDensity.COMPACT
    val pad = if (compact) 12.dp else 16.dp
    val largeFont = LocalDensity.current.fontScale > 1.3f

    SettingsAccordionCard(
        title = "Tài chính & Dữ liệu",
        subtitle = "Ví chính, danh mục, kỳ lương, sao lưu JSON & CSV",
        expanded = expanded,
        onToggle = onToggleExpand,
        iconPainter = painterResource(R.drawable.ic_wallet_outline),
        badge = defaultWallet?.name,
        badgeActive = defaultWallet != null
    ) {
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
                    SettingsTitleRow("Ví chính mặc định", defaultWallet?.name, true)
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
                    SettingsTitleRow(
                        title = "Danh mục thu / chi",
                        badge = if (customCategoryCount > 0) "+$customCategoryCount riêng" else null,
                        badgeActive = true
                    )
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
                        "${plan.payday?.let(::dateText) ?: "Chưa chọn ngày"} · ${displayMoney(plan.reserve, LocalPrivacy.current.hideWalletBalances)}",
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
                        ) { Text("Khôi phục từ tệp", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        OutlinedButton(
                            enabled = !dataFileState.busy,
                            onClick = { onPickDataFile(FinanceFileAction.CSV) },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        ) { Text("Xuất CSV", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    }
                }
                if (dataFileState.busy) {
                    Text("Đang xử lý tệp…", style = MaterialTheme.typography.labelMedium, color = colors.primary)
                }
            }
    }
}

@Composable
internal fun AboutAppCard(
    expanded: Boolean = true,
    onToggleExpand: () -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme
    val compact = LocalFinanceAppearance.current.density == UiDensity.COMPACT
    val pad = if (compact) 12.dp else 16.dp
    val corners = LocalFinanceAppearance.current.corners

    SettingsAccordionCard(
        title = "Giới thiệu ứng dụng",
        subtitle = "Tính năng chính & thông tin v${BuildConfig.VERSION_NAME}",
        expanded = expanded,
        onToggle = onToggleExpand,
        icon = Icons.Default.Info,
        badge = "Tác giả: CD",
        badgeActive = true
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(pad),
            verticalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 12.dp)
        ) {
            Text(
                "Quản lý tài chính cá nhân nhanh gọn, riêng tư và hoạt động hoàn toàn trên thiết bị.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(corners.smallDp.dp),
                color = colors.surfaceContainerLow,
                border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.6f))
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            "Tác giả",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurfaceVariant
                        )
                        Text(
                            "CD",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.primary
                        )
                    }
                    StatusBadge("Offline · Riêng tư", active = false)
                }
            }

            HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.65f))

            Text(
                "Tính năng chính",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = colors.primary
            )

            Column(verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)) {
                AboutFeatureRow(
                    icon = Icons.Default.Add,
                    title = "Ghi thu chi đa dạng & có giờ",
                    detail = "Ghi tay kèm ngày giờ HH:mm, nói hoặc gõ tiếng Việt, quét VietQR và đọc ảnh hóa đơn."
                )
                AboutFeatureRow(
                    icon = Icons.Default.Notifications,
                    title = "Tự động đọc thông báo ngân hàng",
                    detail = "Bắt biến động số dư ngân hàng / ví điện tử, duyệt nhanh hoặc tự động lưu vào Ví chính."
                )
                AboutFeatureRow(
                    icon = Icons.Default.DateRange,
                    title = "Đa ví, hóa đơn & thống kê",
                    detail = "Quản lý nhiều ví, đặt Ví chính mặc định, nhắc hóa đơn định kỳ và xem thống kê tuần · tháng · năm."
                )
                AboutFeatureRow(
                    icon = Icons.Default.Star,
                    title = "Kế hoạch chi tiêu & giao diện",
                    detail = "Tính hạn mức chi đến kỳ lương, đặt ngân sách danh mục và tùy biến giao diện Sáng / Tối."
                )
                AboutFeatureRow(
                    icon = Icons.Default.Lock,
                    title = "Bảo mật & sao lưu dữ liệu",
                    detail = "Khóa app bằng sinh trắc học hoặc mật khẩu, ẩn số dư/thu chi độc lập, sao lưu JSON và xuất CSV."
                )
            }
        }
    }
}

@Composable
private fun AboutFeatureRow(icon: ImageVector, title: String, detail: String) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            Modifier
                .padding(top = 2.dp)
                .size(30.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(colors.secondaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, Modifier.size(16.dp), tint = colors.onSecondaryContainer)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface
            )
            Text(
                detail,
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant
            )
        }
    }
}
