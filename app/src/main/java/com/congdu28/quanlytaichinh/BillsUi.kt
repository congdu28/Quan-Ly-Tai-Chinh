package com.congdu28.quanlytaichinh

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import java.time.LocalDate

@Composable
internal fun BillsShortcut(bills: List<Bill>, currentDate: LocalDate, open: () -> Unit) {
    val today = currentDate.toEpochDay()
    val next = bills.firstOrNull { it.paidEntryId == null }
    val overdue = bills.count { it.paidEntryId == null && it.dueDay < today }
    val detail = when {
        next == null -> "Chưa có hóa đơn chờ thanh toán"
        overdue > 0 -> "$overdue hóa đơn quá hạn"
        next.dueDay == today -> "Hôm nay · ${next.title}"
        else -> "Sắp đến · ${next.title} · ${dateText(next.dueDay)}"
    }
    SettingsPanel(Icons.Default.DateRange, "Hóa đơn", detail) {
        FinanceSecondaryButton("Xem hóa đơn", open)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BillCard(bill: Bill, entry: Entry?, currentDate: LocalDate, canPay: Boolean, edit: () -> Unit, pay: () -> Unit, undo: () -> Unit) {
    val today = currentDate.toEpochDay()
    val colors = MaterialTheme.colorScheme
    val detail = when {
        entry != null -> "Đã trả ${dateTimeText(entry.day, entry.effectiveTimeMinutes())} · Kỳ ${dateText(bill.dueDay)}"
        bill.dueDay < today -> "Quá hạn từ ${dateText(bill.dueDay)}"
        bill.dueDay == today -> "Đến hạn hôm nay"
        else -> "Đến hạn ${dateText(bill.dueDay)}"
    }
    FinanceCard {
        Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                FinanceSymbol(if (entry == null) Icons.Default.DateRange else Icons.Default.Check, colors.primaryContainer, colors.onPrimaryContainer)
                Text(bill.title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            }
            Text(money(entry?.amount ?: bill.amount), style = MaterialTheme.typography.titleLarge)
            Text(detail, style = MaterialTheme.typography.bodyMedium,
                color = if (entry == null && bill.dueDay < today) colors.error else colors.onSurfaceVariant)
            if (bill.repeat != BillRepeat.ONCE) Text(bill.repeat.label, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (entry == null) {
                    if (canPay) {
                        Button(onClick = pay, modifier = Modifier.align(Alignment.CenterVertically)) {
                            Text("Thanh toán")
                        }
                    }
                    FinanceSecondaryButton("Sửa", edit, Modifier.align(Alignment.CenterVertically))
                } else {
                    TextButton(onClick = undo) { Text("Hủy thanh toán") }
                }
            }
            if (!canPay && entry == null) Text("Tạo ví trước khi ghi thanh toán.", color = colors.onSurfaceVariant)
        }
    }
}

@Composable
internal fun BillEditor(bill: Bill?, dismiss: () -> Unit, delete: () -> Unit, save: (Bill, () -> Unit) -> Unit) {
    val keyboard = LocalSoftwareKeyboardController.current
    val today = LocalDate.now().toEpochDay()
    var title by rememberSaveable { mutableStateOf(bill?.title.orEmpty()) }
    var amount by rememberSaveable { mutableStateOf(bill?.amount?.toString().orEmpty()) }
    var day by rememberSaveable { mutableLongStateOf(bill?.dueDay ?: today) }
    var repeat by rememberSaveable { mutableStateOf(bill?.repeat ?: BillRepeat.ONCE) }
    var busy by remember { mutableStateOf(false) }
    val amountValue = amount.toLongOrNull()?.takeIf { it in 1..MAX_AMOUNT }
    FinanceSheet(onDismissRequest = dismiss, allowDismiss = !busy,
        title = { Text(if (bill == null) "Thêm hóa đơn" else "Sửa hóa đơn") },
        text = {
            DialogFields {
                FinanceField(title, { title = it.take(70) }, "Tên hóa đơn", Modifier.testTag("bill-title"),
                    placeholder = { Text("Tiền nhà, tiền điện…") })
                AmountField(amount, { amount = it }, "Số tiền dự kiến", Modifier.testTag("bill-amount"))
                DateField("Ngày đến hạn", day) { day = it }
                if (bill?.nextCreated == true) {
                    Text("Lịch lặp tiếp theo đã được tạo. Bạn có thể chỉnh lịch ở hóa đơn kế tiếp.")
                } else Choice("Lặp lại", repeat, BillRepeat.entries, BillRepeat::label) { repeat = it }
                if (bill != null) TextButton(onClick = delete, enabled = !busy) {
                    Text("Xóa hóa đơn", color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(enabled = !busy && title.isNotBlank() && amountValue != null, onClick = {
                busy = true
                keyboard?.hide()
                val anchor = if (bill != null && bill.dueDay == day && bill.repeat == repeat) bill.monthAnchor
                    else LocalDate.ofEpochDay(day).dayOfMonth
                save(Bill(bill?.id ?: 0, title.trim(), requireNotNull(amountValue), day, repeat, anchor)) { busy = false }
            }) { Text("Lưu hóa đơn") }
        },
        dismissButton = { TextButton(onClick = dismiss, enabled = !busy) { Text("Hủy") } })
}

@Composable
internal fun BillPaymentSheet(bill: Bill, wallets: List<Wallet>, dismiss: () -> Unit,
                              defaultWalletId: Long? = null,
                              pay: (Long, Long, Long, Int, () -> Unit) -> Unit) {
    val keyboard = LocalSoftwareKeyboardController.current
    val today = LocalDate.now().toEpochDay()
    var walletId by rememberSaveable { mutableStateOf(resolveDefaultWalletId(wallets, defaultWalletId) ?: wallets.singleOrNull()?.id) }
    var amount by rememberSaveable { mutableStateOf(bill.amount.toString()) }
    var paymentDay by rememberSaveable { mutableLongStateOf(today) }
    var paymentTime by rememberSaveable { mutableIntStateOf(currentTimeMinutes()) }
    var busy by remember { mutableStateOf(false) }
    val wallet = wallets.find { it.id == walletId }
    val amountValue = amount.toLongOrNull()?.takeIf { it in 1..MAX_AMOUNT }
    FinanceSheet(onDismissRequest = dismiss, allowDismiss = !busy, title = { Text("Thanh toán hóa đơn") },
        text = {
            DialogFields {
                Text(bill.title, style = MaterialTheme.typography.titleMedium)
                Text("Hạn ${dateText(bill.dueDay)} · Dự kiến ${money(bill.amount)}")
                AmountField(amount, { amount = it }, "Số tiền đã trả", Modifier.testTag("bill-payment-amount"))
                Choice("Ví thanh toán", wallet, wallets, Wallet::name) { walletId = it.id }
                DateField("Ngày thanh toán", paymentDay, latest = today) { paymentDay = it }
                TimeField("Giờ thanh toán", paymentTime) { paymentTime = it }
            }
        },
        confirmButton = {
            Button(enabled = !busy && amountValue != null && wallet != null, onClick = {
                busy = true
                keyboard?.hide()
                pay(requireNotNull(wallet).id, requireNotNull(amountValue), paymentDay, paymentTime) { busy = false }
            }) { Text("Ghi thanh toán") }
        },
        dismissButton = { TextButton(onClick = dismiss, enabled = !busy) { Text("Hủy") } })
}
