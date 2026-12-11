package com.congdu28.quanlytaichinh

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PendingTransactionsCard(
    items: List<PendingTransaction>,
    defaultWalletName: String?,
    canQuickSave: Boolean,
    onQuickSave: (PendingTransaction) -> Unit,
    onEdit: (PendingTransaction) -> Unit,
    onDismiss: (PendingTransaction) -> Unit,
    onToggleType: (PendingTransaction) -> Unit = {}
) {
    if (items.isEmpty()) return
    val colors = MaterialTheme.colorScheme
    val hidden = LocalPrivacy.current.hideSpendingAmounts
    val corners = LocalFinanceAppearance.current.corners

    FinanceCard(Modifier.testTag("pending-transactions-card")) {
        Column(
            Modifier.fillMaxWidth().padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FinanceSymbol(Icons.Default.Notifications, colors.primaryContainer, colors.onPrimaryContainer)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    SettingsTitleRow("Giao dịch chờ duyệt", "${items.size}", true)
                    Text(
                        if (defaultWalletName != null) "Đọc từ thông báo · Lưu nhanh vào $defaultWalletName"
                        else "Đọc từ thông báo ngân hàng / ví điện tử",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant
                    )
                }
            }

            items.take(4).forEach { item ->
                val isIncome = item.type == EntryType.INCOME
                val tone = entrySemanticColors(item.type)
                Surface(
                    shape = RoundedCornerShape(corners.smallDp.dp),
                    color = colors.surfaceContainerLow,
                    border = BorderStroke(1.dp, tone.border.copy(alpha = 0.75f))
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(11.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(Modifier.align(Alignment.CenterVertically)) {
                                        StatusBadge(item.sourceApp, false)
                                    }
                                    Box(
                                        Modifier
                                            .align(Alignment.CenterVertically)
                                            .clip(CircleShape)
                                            .background(tone.container)
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            item.type.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = tone.content,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                    Text(
                                        listOfNotNull(
                                            item.category.takeIf { it.isNotBlank() },
                                            timeText(item.timeMinutes).takeIf { it.isNotEmpty() }
                                        ).joinToString(" · "),
                                        Modifier.align(Alignment.CenterVertically),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.onSurfaceVariant
                                    )
                                }
                                Text(
                                    item.note,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!item.highConfidence) {
                                    Text(
                                        "Hãy kiểm tra lại loại Thu / Chi trước khi lưu.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.error
                                    )
                                }
                            }
                            Text(
                                (if (isIncome) "+" else "−") + displayMoney(item.amount, hidden),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = tone.accent
                            )
                        }
                        FlowRow(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            TextButton(onClick = { onToggleType(item) }) {
                                Text(if (isIncome) "Đổi sang Chi" else "Đổi sang Thu", color = tone.accent)
                            }
                            TextButton(onClick = { onDismiss(item) }) { Text("Bỏ qua") }
                            OutlinedButton(
                                onClick = { onEdit(item) },
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) { Text("Sửa") }
                            Button(
                                enabled = canQuickSave,
                                onClick = { onQuickSave(item) },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = tone.accent,
                                    contentColor = tone.onAccent
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                            ) { Text("Lưu nhanh") }
                        }
                    }
                }
            }
            if (items.size > 4) {
                Text(
                    "Còn ${items.size - 4} thông báo khác sẽ hiển thị sau khi bạn duyệt.",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AutoCaptureSettingsCard(
    enabled: Boolean,
    accessGranted: Boolean,
    autoSaveEnabled: Boolean,
    defaultWalletName: String?,
    pendingCount: Int,
    onToggle: (Boolean) -> Unit,
    onToggleAutoSave: (Boolean) -> Unit,
    onOpenAccessSettings: () -> Unit,
    onViewSupportedBanks: () -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme
    val compact = LocalFinanceAppearance.current.density == UiDensity.COMPACT
    val pad = if (compact) 12.dp else 16.dp
    val active = enabled && accessGranted
    val supportedCount = BankNotificationParser.supportedCount()
    FinanceCard {
        Column(Modifier.fillMaxWidth()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable {
                        if (!accessGranted) onOpenAccessSettings() else onToggle(!enabled)
                    }
                    .padding(horizontal = pad, vertical = pad),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FinanceSymbol(Icons.Default.Notifications, colors.primaryContainer, colors.onPrimaryContainer)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    SettingsTitleRow(
                        title = "Đọc thông báo ngân hàng",
                        badge = if (active) "Đang bật" else if (accessGranted) "Đang tắt" else "Cần cấp quyền",
                        badgeActive = active
                    )
                    Text(
                        "Hỗ trợ hơn $supportedCount ngân hàng trong/ngoài nước, ngân hàng số, ví điện tử và SMS Banking.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                }
                Switch(
                    checked = active,
                    onCheckedChange = { want ->
                        if (want && !accessGranted) onOpenAccessSettings()
                        else onToggle(want)
                    },
                    modifier = Modifier.testTag("auto-capture-switch")
                )
            }

            HorizontalDivider(
                Modifier.padding(horizontal = pad),
                color = colors.outlineVariant.copy(alpha = 0.65f)
            )

            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(enabled = active) { onToggleAutoSave(!autoSaveEnabled) }
                    .padding(horizontal = pad, vertical = if (compact) 10.dp else 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    SettingsTitleRow(
                        title = "Tự động lưu giao dịch ngay",
                        badge = if (active && autoSaveEnabled) "Tự lưu" else null,
                        badgeActive = true,
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium)
                    )
                    Text(
                        if (defaultWalletName != null) {
                            "Tự ghi thẳng vào ví $defaultWalletName, không cần mở app xác nhận."
                        } else {
                            "Tự ghi vào ví đang dùng đầu tiên (nên đặt Ví chính mặc định)."
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant
                    )
                }
                Switch(
                    checked = autoSaveEnabled,
                    enabled = active,
                    onCheckedChange = onToggleAutoSave,
                    modifier = Modifier.testTag("auto-capture-autosave-switch")
                )
            }

            HorizontalDivider(
                Modifier.padding(horizontal = pad),
                color = colors.outlineVariant.copy(alpha = 0.65f)
            )

            Column(
                Modifier.fillMaxWidth().padding(horizontal = pad, vertical = if (compact) 10.dp else 13.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Xử lý 100% ngoại tuyến trên điện thoại, tự bỏ qua mã OTP & quảng cáo, không gửi thông báo ra ngoài.",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant
                )
                FlowRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FinanceSecondaryButton(
                        if (accessGranted) "Quản lý quyền đọc thông báo" else "Cấp quyền đọc thông báo",
                        onOpenAccessSettings,
                        Modifier.testTag("open-notification-access")
                    )
                    Box(Modifier.align(Alignment.CenterVertically)) {
                        TextButton(onClick = onViewSupportedBanks) {
                            Text("Danh sách hỗ trợ ($supportedCount+)")
                        }
                    }
                    if (pendingCount > 0) {
                        Box(Modifier.align(Alignment.CenterVertically)) {
                            StatusBadge("$pendingCount chờ duyệt", true)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SupportedBanksSheet(dismiss: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val corners = LocalFinanceAppearance.current.corners
    val groups = BankNotificationParser.supportedGroups()
    FinanceSheet(
        onDismissRequest = dismiss,
        title = { Text("Ngân hàng & ví được hỗ trợ") },
        text = {
            DialogFields {
                Text(
                    "Hỗ trợ tự đọc biến động số dư từ hơn ${BankNotificationParser.supportedCount()} ứng dụng tài chính và tin nhắn SMS Brandname của ngân hàng.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
                groups.forEach { group ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            group.title,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.primary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            group.names.forEach { name ->
                                Surface(
                                    shape = RoundedCornerShape(corners.smallDp.dp),
                                    color = colors.surfaceContainerLow,
                                    border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.65f))
                                ) {
                                    Text(
                                        name,
                                        Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = dismiss) { Text("Đóng") } }
    )
}
