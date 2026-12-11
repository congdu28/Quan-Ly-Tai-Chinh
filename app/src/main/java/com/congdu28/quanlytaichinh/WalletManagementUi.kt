package com.congdu28.quanlytaichinh

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

internal fun walletLabel(wallet: Wallet): String = if (wallet.archived) "${wallet.name} (đã cất)" else wallet.name

@Composable
internal fun WalletCard(wallet: Wallet, balance: Long, isDefault: Boolean = false, manage: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    FinanceCard {
        Row(Modifier.fillMaxWidth().clickable(role = Role.Button, onClickLabel = "Quản lý ví", onClick = manage).padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            FinanceSymbol(R.drawable.ic_wallet_outline, colors.primaryContainer, colors.onPrimaryContainer)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Text(wallet.name, style = MaterialTheme.typography.titleMedium)
                    if (isDefault) StatusBadge("Ví chính", true)
                }
                Text(displayMoney(balance, LocalPrivacy.current.hideWalletBalances), style = MaterialTheme.typography.titleLarge)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = colors.onSurfaceVariant)
        }
    }
}

@Composable
internal fun WalletActionsSheet(
    wallet: Wallet, balance: Long, isDefault: Boolean = false, dismiss: () -> Unit,
    toggleDefault: () -> Unit = {}, rename: () -> Unit,
    history: () -> Unit, adjust: () -> Unit, toggleArchive: () -> Unit
) {
    FinanceSheet(onDismissRequest = dismiss, title = { Text(walletLabel(wallet)) }, text = {
        DialogFields {
            Text("Số dư hiện tại ${money(balance)}", style = MaterialTheme.typography.titleMedium)
            if (!wallet.archived) {
                if (isDefault) {
                    Text(
                        "Đang là ví chính mặc định — tự động chọn sẵn khi ghi chi tiêu.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                FinanceSecondaryButton(
                    if (isDefault) "Bỏ đặt ví chính mặc định" else "Đặt làm ví chính mặc định",
                    toggleDefault,
                    Modifier.fillMaxWidth().testTag("toggle-default-wallet")
                )
            }
            FinanceSecondaryButton("Đổi tên ví", rename, Modifier.fillMaxWidth())
            FinanceSecondaryButton("Xem lịch sử ví", history, Modifier.fillMaxWidth())
            if (!wallet.archived) FinanceSecondaryButton("Điều chỉnh số dư", adjust, Modifier.fillMaxWidth())
            FinanceSecondaryButton(if (wallet.archived) "Dùng lại ví" else "Cất ví", toggleArchive,
                Modifier.fillMaxWidth(), enabled = wallet.archived || balance == 0L)
            if (!wallet.archived && balance != 0L) Text("Ví có thể cất khi số dư về 0 ₫.")
        }
    }, confirmButton = {}, dismissButton = { TextButton(onClick = dismiss) { Text("Đóng") } })
}

@Composable
internal fun DefaultWalletPickerSheet(
    wallets: List<Wallet>,
    defaultWalletId: Long?,
    onSelect: (Long?) -> Unit,
    dismiss: () -> Unit
) {
    val activeDefault = resolveDefaultWalletId(wallets, defaultWalletId)
    FinanceSheet(
        onDismissRequest = dismiss,
        title = { Text("Chọn ví chính mặc định") },
        text = {
            DialogFields {
                Text(
                    "Ví chính sẽ được chọn sẵn khi ghi khoản chi, nói khoản chi, quét hóa đơn hoặc thanh toán hóa đơn.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (wallets.isEmpty()) {
                    Text("Hãy tạo ít nhất một ví đang dùng trước khi chọn ví chính.")
                } else {
                    wallets.forEach { wallet ->
                        val selected = wallet.id == activeDefault
                        FinanceCard {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelect(wallet.id) }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(wallet.name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                                if (selected) StatusBadge("Đang chọn", true)
                            }
                        }
                    }
                    if (activeDefault != null) {
                        TextButton(
                            onClick = { onSelect(null) },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Bỏ chọn ví chính mặc định") }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = dismiss) { Text("Đóng") } }
    )
}

@Composable
internal fun WalletArchiveSheet(wallet: Wallet, dismiss: () -> Unit, save: (() -> Unit) -> Unit) {
    var busy by remember { mutableStateOf(false) }
    val label = if (wallet.archived) "Dùng lại ví" else "Cất ví"
    FinanceSheet(onDismissRequest = dismiss, allowDismiss = !busy, title = { Text(label) }, text = {
        Text(if (wallet.archived) "${wallet.name} sẽ xuất hiện lại khi chọn ví cho giao dịch mới."
            else "${wallet.name} sẽ chuyển sang mục Ví đã cất. Các giao dịch cũ vẫn xem được trong Lịch sử.")
    }, confirmButton = {
        Button(enabled = !busy, onClick = {
            busy = true
            save { busy = false }
        }) { Text(label) }
    }, dismissButton = { TextButton(enabled = !busy, onClick = dismiss) { Text("Quay lại") } })
}

@Composable
internal fun WalletAdjustmentSheet(
    wallet: Wallet, balance: Long, dismiss: () -> Unit, save: (Long, String, () -> Unit) -> Unit
) {
    val keyboard = LocalSoftwareKeyboardController.current
    var amount by rememberSaveable(wallet.id) { mutableStateOf("") }
    var negative by rememberSaveable(wallet.id) { mutableStateOf(balance < 0) }
    var reason by rememberSaveable(wallet.id) { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val actual = amount.toLongOrNull()?.let { if (negative) -it else it }
    val delta = actual?.let { walletDifference(balance, it) }
    FinanceSheet(onDismissRequest = dismiss, allowDismiss = !busy, title = { Text("Điều chỉnh số dư") }, text = {
        DialogFields {
            Text("${wallet.name} · Đang ghi ${money(balance)}", style = MaterialTheme.typography.titleMedium)
            Choice("Dấu số dư", negative, listOf(false, true), { if (it) "Âm" else "Dương hoặc bằng 0" }) { negative = it }
            AmountField(amount, { amount = it }, "Số dư thực tế", Modifier.testTag("wallet-actual-balance"))
            FinanceField(reason, { reason = it.take(100) }, "Lý do điều chỉnh", Modifier.testTag("wallet-adjustment-reason"))
            if (actual != null) Text(when {
                delta == null -> "Chênh lệch vượt giới hạn một lần điều chỉnh."
                delta == 0L -> "Số dư thực tế khớp với số dư đang ghi."
                delta > 0 -> "Sẽ ghi tăng ${money(delta)}."
                else -> "Sẽ ghi giảm ${money(-delta)}."
            })
            Text("Điều chỉnh được lưu riêng trong Lịch sử và chỉ thay đổi số dư ví.")
        }
    }, confirmButton = {
        Button(enabled = !busy && delta != null && delta != 0L && reason.isNotBlank(), onClick = {
            keyboard?.hide()
            busy = true
            save(requireNotNull(actual), reason) { busy = false }
        }) { Text("Lưu điều chỉnh") }
    }, dismissButton = { TextButton(enabled = !busy, onClick = dismiss) { Text("Quay lại") } })
}

@Composable
internal fun AdjustmentDetailsSheet(entry: Entry, wallet: Wallet?, dismiss: () -> Unit) {
    val tone = entrySemanticColors(EntryType.ADJUSTMENT, entry.amount)
    FinanceSheet(onDismissRequest = dismiss, title = { Text("Điều chỉnh số dư") }, text = {
        DialogFields {
            Text(wallet?.let(::walletLabel).orEmpty(), style = MaterialTheme.typography.titleMedium)
            Text(
                if (entry.amount > 0) "Tăng ${money(entry.amount)}" else "Giảm ${money(-entry.amount)}",
                color = tone.accent,
                fontWeight = FontWeight.SemiBold
            )
            Text(dateTimeText(entry.day, entry.effectiveTimeMinutes()))
            Text(entry.note)
        }
    }, confirmButton = {}, dismissButton = { TextButton(onClick = dismiss) { Text("Đóng") } })
}
