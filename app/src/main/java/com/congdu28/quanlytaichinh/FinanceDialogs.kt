package com.congdu28.quanlytaichinh

import android.app.DatePickerDialog
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.time.LocalDate

@Composable
fun WalletDialog(dismiss: () -> Unit, save: (String, Long, () -> Unit) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var opening by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val amount = if (opening.isEmpty()) 0 else opening.toLongOrNull()
    AlertDialog(
        onDismissRequest = { if (!busy) dismiss() }, title = { Text("Thêm ví") },
        text = {
            DialogFields {
                OutlinedTextField(name, { name = it.take(45) }, Modifier.fillMaxWidth().testTag("wallet-name"),
                    label = { Text("Tên ví") }, placeholder = { Text("Ví dụ: Tiền mặt") }, singleLine = true)
                AmountField(opening, { opening = it }, "Số dư ban đầu", Modifier.testTag("wallet-opening"))
                Text("Để trống số dư nếu bắt đầu từ 0 ₫.", style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(enabled = !busy && name.isNotBlank() && amount != null, onClick = {
                busy = true
                save(name.trim(), requireNotNull(amount)) { busy = false }
            }) { Text("Lưu ví") }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = dismiss) { Text("Hủy") } }
    )
}

@Composable
fun PlanDialog(plan: BalancePlan, dismiss: () -> Unit, save: (BalancePlan) -> Unit) {
    var payday by rememberSaveable { mutableStateOf(plan.payday) }
    var reserve by rememberSaveable { mutableStateOf(plan.reserve.takeIf { it > 0 }?.toString().orEmpty()) }
    val today = LocalDate.now().toEpochDay()
    AlertDialog(onDismissRequest = dismiss, title = { Text("Kế hoạch đến kỳ lương") },
        text = {
            DialogFields {
                DateField("Ngày nhận lương", payday, earliest = today) { payday = it }
                AmountField(reserve, { reserve = it }, "Số tiền cần để dành")
                Text("Nhập tổng tiền cần giữ cho hóa đơn hoặc tiết kiệm. App trừ số này khỏi số dư để tính tiền có thể chi.")
                if (payday != null) TextButton(onClick = { payday = null }) { Text("Bỏ ngày đã chọn") }
            }
        },
        confirmButton = {
            Button(enabled = payday?.let { it >= today } ?: true, onClick = {
                save(BalancePlan(payday, reserve.toLongOrNull() ?: 0))
            }) { Text("Lưu kế hoạch") }
        },
        dismissButton = { TextButton(onClick = dismiss) { Text("Hủy") } })
}

@Composable
internal fun EntryDialog(wallets: List<Wallet>, entry: Entry?, dismiss: () -> Unit,
                         qr: VietQr? = null, save: (Entry, () -> Unit) -> Unit, delete: () -> Unit) {
    var type by rememberSaveable(entry?.id) { mutableStateOf(entry?.type ?: EntryType.EXPENSE) }
    var amountText by rememberSaveable(entry?.id) { mutableStateOf((entry?.amount ?: qr?.amount)?.toString().orEmpty()) }
    var walletId by rememberSaveable(entry?.id) { mutableLongStateOf(entry?.walletId ?: wallets.first().id) }
    var targetId by rememberSaveable(entry?.id) { mutableStateOf(entry?.targetId) }
    var category by rememberSaveable(entry?.id) { mutableStateOf(entry?.category ?: qr?.let { suggestCategory(it.note) } ?: EntryType.EXPENSE.categories.first()) }
    var note by rememberSaveable(entry?.id) { mutableStateOf(entry?.note ?: qr?.note.orEmpty()) }
    var day by rememberSaveable(entry?.id) { mutableLongStateOf(entry?.day ?: LocalDate.now().toEpochDay()) }
    var busy by remember { mutableStateOf(false) }
    val targets = wallets.filter { it.id != walletId }
    val activeTarget = targets.find { it.id == targetId } ?: targets.firstOrNull()
    val amount = amountText.toLongOrNull()
    val transfer = type == EntryType.TRANSFER
    val valid = amount != null && amount in 1..MAX_AMOUNT && (!transfer || activeTarget != null)
    AlertDialog(onDismissRequest = { if (!busy) dismiss() },
        title = { Text(when { qr != null -> "Kiểm tra khoản chi từ VietQR"; entry == null -> "Ghi giao dịch"; else -> "Sửa giao dịch" }) },
        text = {
            DialogFields {
                if (qr != null) {
                    Text("Người nhận ${qr.maskedRecipient} · Mã ngân hàng ${qr.bankCode}")
                    Text("Hãy xác nhận số tiền thực tế sau khi thanh toán.")
                    if (qr.amount == null) Text("Mã này để trống số tiền. Hãy nhập số tiền đã thanh toán.")
                } else {
                    Choice("Loại giao dịch", type, EntryType.entries, { it.label }) {
                        type = it
                        category = it.categories.firstOrNull().orEmpty()
                    }
                }
                AmountField(amountText, { amountText = it }, "Số tiền", Modifier.testTag("entry-amount"))
                Choice(if (transfer) "Ví chuyển đi" else "Ví", wallets.find { it.id == walletId }, wallets, Wallet::name) { walletId = it.id }
                if (transfer) {
                    if (activeTarget == null) Text("Tạo thêm một ví để chuyển tiền giữa các ví.")
                    else Choice("Ví nhận", activeTarget, targets, Wallet::name) { targetId = it.id }
                } else {
                    Choice("Danh mục", category, type.categories, { it }) { category = it }
                }
                DateField("Ngày giao dịch", day, latest = LocalDate.now().toEpochDay()) { day = it }
                OutlinedTextField(note, { note = it.take(100) }, Modifier.fillMaxWidth(),
                    label = { Text("Ghi chú (tùy chọn)") }, singleLine = true)
                if (entry != null) TextButton(enabled = !busy, onClick = delete) {
                    Text("Xóa giao dịch", color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(enabled = valid && !busy, onClick = {
                busy = true
                save(Entry(entry?.id ?: 0, type, requireNotNull(amount), walletId,
                    if (transfer) activeTarget?.id else null, category, note.trim(), day)) { busy = false }
            }) { Text("Lưu giao dịch") }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = dismiss) { Text("Hủy") } })
}

@Composable
internal fun DialogFields(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
}

@Composable
internal fun AmountField(value: String, change: (String) -> Unit, label: String, modifier: Modifier = Modifier) {
    OutlinedTextField(value, { input ->
        if (input.all { it in '0'..'9' } && input.length <= 12) change(input)
    }, modifier.fillMaxWidth(), label = { Text(label) }, suffix = { Text("₫") }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        supportingText = if (value.isNotEmpty()) ({ Text(money(value.toLongOrNull() ?: 0)) }) else null)
}

@Composable
internal fun <T> Choice(label: String, current: T?, options: List<T>, text: (T) -> String, select: (T) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Box(Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(current?.let(text) ?: "Chọn $label")
            }
            DropdownMenu(expanded, { expanded = false }) {
                options.forEach { option ->
                    DropdownMenuItem(text = { Text(text(option)) }, onClick = { select(option); expanded = false })
                }
            }
        }
    }
}

@Composable
internal fun DateField(label: String, value: Long?, earliest: Long? = null, latest: Long? = null, change: (Long) -> Unit) {
    val context = LocalContext.current
    val zone = java.time.ZoneId.systemDefault()
    Column(Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        OutlinedButton(modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), onClick = {
            val day = LocalDate.ofEpochDay((value ?: LocalDate.now().toEpochDay()).coerceIn(earliest ?: Long.MIN_VALUE, latest ?: Long.MAX_VALUE))
            DatePickerDialog(context, { _, year, month, date ->
                change(LocalDate.of(year, month + 1, date).toEpochDay())
            }, day.year, day.monthValue - 1, day.dayOfMonth).apply {
                earliest?.let { datePicker.minDate = LocalDate.ofEpochDay(it).atStartOfDay(zone).toInstant().toEpochMilli() }
                latest?.let { datePicker.maxDate = LocalDate.ofEpochDay(it).atStartOfDay(zone).toInstant().toEpochMilli() }
            }.show()
        }) { Text(value?.let(::dateText) ?: "Chọn ngày") }
    }
}
