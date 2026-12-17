package com.congdu28.quanlytaichinh

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ReceivablesShortcut(
    receivables: List<Receivable>,
    currentDate: LocalDate,
    open: () -> Unit,
    add: () -> Unit
) {
    val today = currentDate.toEpochDay()
    val hidden = LocalPrivacy.current.hideSpendingAmounts
    val summary = remember(receivables, currentDate) { receivables.receivableSummary(currentDate) }
    val tone = entrySemanticColors(EntryType.INCOME)
    val next = summary.nextDue
    val detail = when {
        summary.pendingCount == 0 || next == null -> "Chưa có khoản cho vay hoặc tiền chờ nhận"
        summary.overdueCount > 0 ->
            "${summary.pendingCount} khoản · ${displayMoney(summary.totalPending, hidden)} · ${summary.overdueCount} quá hạn"
        next.dueDay == today ->
            "${summary.pendingCount} khoản · ${displayMoney(summary.totalPending, hidden)} · Hôm nay: ${next.title}"
        next.dueDay != null ->
            "${summary.pendingCount} khoản · ${displayMoney(summary.totalPending, hidden)} · Hẹn ${dateText(next.dueDay)}"
        else -> "${summary.pendingCount} khoản · ${displayMoney(summary.totalPending, hidden)}"
    }
    FinanceCard {
        val compact = LocalFinanceAppearance.current.density == UiDensity.COMPACT
        Column(
            Modifier.fillMaxWidth().padding(if (compact) 12.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(11.dp), verticalAlignment = Alignment.CenterVertically) {
                FinanceSymbol(Icons.Default.KeyboardArrowUp, tone.container, tone.content)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Khoản chờ thu", style = MaterialTheme.typography.titleMedium)
                    Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FinanceSecondaryButton("Xem khoản chờ thu", open, Modifier.align(Alignment.CenterVertically))
                TextButton(onClick = add, modifier = Modifier.align(Alignment.CenterVertically)) {
                    Text("Thêm nhanh")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ReceivablesSummaryCard(summary: ReceivableSummary) {
    if (summary.pendingCount == 0) return
    val hidden = LocalPrivacy.current.hideSpendingAmounts
    val colors = MaterialTheme.colorScheme
    val tone = entrySemanticColors(EntryType.INCOME)
    FinanceCard {
        Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Tổng tiền chờ thu", style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
            Text(
                "+" + displayMoney(summary.totalPending, hidden),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = tone.accent
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("${summary.pendingCount} khoản chưa thu", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                if (summary.overdueCount > 0) {
                    Text(
                        "${summary.overdueCount} khoản quá hạn",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.error
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ReceivableCard(
    receivable: Receivable,
    entry: Entry?,
    walletName: String?,
    currentDate: LocalDate,
    canCollect: Boolean,
    edit: () -> Unit,
    collect: () -> Unit,
    undo: () -> Unit
) {
    val today = currentDate.toEpochDay()
    val hidden = LocalPrivacy.current.hideSpendingAmounts
    val colors = MaterialTheme.colorScheme
    val tone = entrySemanticColors(EntryType.INCOME)
    val overdue = entry == null && receivable.dueDay != null && receivable.dueDay < today
    val dueToday = entry == null && receivable.dueDay == today
    val detail = when {
        entry != null -> {
            val timePart = dateTimeText(entry.day, entry.effectiveTimeMinutes())
            if (!walletName.isNullOrBlank()) "Đã thu $timePart · Vào $walletName" else "Đã thu $timePart"
        }
        overdue -> "Quá hạn thu từ ${dateText(requireNotNull(receivable.dueDay))}"
        dueToday -> "Hẹn thu hôm nay"
        receivable.dueDay != null -> "Dự kiến thu ${dateText(receivable.dueDay)}"
        else -> "Chưa hẹn ngày thu"
    }
    FinanceCard {
        Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                FinanceSymbol(
                    if (entry == null) Icons.Default.KeyboardArrowUp else Icons.Default.Check,
                    tone.container,
                    tone.content
                )
                Text(
                    receivable.title,
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                "+" + displayMoney(entry?.amount ?: receivable.amount, hidden),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = tone.accent
            )
            Text(
                detail,
                style = MaterialTheme.typography.bodyMedium,
                color = when {
                    overdue -> colors.error
                    dueToday -> tone.accent
                    else -> colors.onSurfaceVariant
                },
                fontWeight = if (overdue || dueToday) FontWeight.SemiBold else FontWeight.Normal
            )
            if (entry != null && entry.amount != receivable.amount) {
                Text(
                    "Dự kiến ban đầu ${displayMoney(receivable.amount, hidden)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant
                )
            }
            if (receivable.note.isNotBlank()) {
                Text(
                    receivable.note,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (entry == null) {
                    if (canCollect) {
                        Button(
                            onClick = collect,
                            modifier = Modifier.align(Alignment.CenterVertically),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = tone.accent,
                                contentColor = tone.onAccent
                            )
                        ) {
                            Text("Đã thu")
                        }
                    }
                    FinanceSecondaryButton("Sửa", edit, Modifier.align(Alignment.CenterVertically))
                } else {
                    TextButton(onClick = undo) { Text("Hủy đã thu") }
                }
            }
            if (!canCollect && entry == null) {
                Text("Tạo ví trước khi ghi nhận thu tiền.", color = colors.onSurfaceVariant)
            }
        }
    }
}

@Composable
internal fun ReceivableEditor(
    receivable: Receivable?,
    dismiss: () -> Unit,
    delete: () -> Unit,
    save: (Receivable, () -> Unit) -> Unit
) {
    val keyboard = LocalSoftwareKeyboardController.current
    val tone = entrySemanticColors(EntryType.INCOME)
    var title by rememberSaveable(receivable?.id) { mutableStateOf(receivable?.title.orEmpty()) }
    var amount by rememberSaveable(receivable?.id) { mutableStateOf(receivable?.amount?.toString().orEmpty()) }
    var dueDay by rememberSaveable(receivable?.id) { mutableStateOf(receivable?.dueDay) }
    var note by rememberSaveable(receivable?.id) { mutableStateOf(receivable?.note.orEmpty()) }
    var busy by remember { mutableStateOf(false) }
    val amountValue = amount.toLongOrNull()?.takeIf { it in 1..MAX_AMOUNT }
    FinanceSheet(
        onDismissRequest = dismiss,
        allowDismiss = !busy,
        title = { Text(if (receivable == null) "Thêm khoản chờ thu" else "Sửa khoản chờ thu") },
        text = {
            DialogFields {
                FinanceField(
                    title,
                    { title = it.take(70) },
                    "Tên khoản / Người vay",
                    Modifier.testTag("receivable-title"),
                    placeholder = { Text("Ví dụ: Minh vay tiền, hoàn cọc…") }
                )
                AmountField(
                    amount,
                    { amount = it },
                    "Số tiền chờ thu",
                    Modifier.testTag("receivable-amount"),
                    accentColor = tone.accent,
                    prefixText = "+"
                )
                DateField("Ngày dự kiến thu (tùy chọn)", dueDay) { dueDay = it }
                if (dueDay != null) {
                    TextButton(onClick = { dueDay = null }, enabled = !busy) {
                        Text("Bỏ ngày hẹn")
                    }
                }
                FinanceField(
                    note,
                    { note = it.take(100) },
                    "Ghi chú (tùy chọn)",
                    Modifier.testTag("receivable-note")
                )
                if (receivable != null) {
                    TextButton(onClick = delete, enabled = !busy) {
                        Text("Xóa khoản chờ thu", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy && title.isNotBlank() && amountValue != null,
                colors = ButtonDefaults.buttonColors(
                    containerColor = tone.accent,
                    contentColor = tone.onAccent
                ),
                onClick = {
                    busy = true
                    keyboard?.hide()
                    save(
                        Receivable(
                            id = receivable?.id ?: 0,
                            title = title.trim(),
                            amount = requireNotNull(amountValue),
                            dueDay = dueDay,
                            note = note.trim()
                        )
                    ) { busy = false }
                }
            ) { Text("Lưu khoản chờ thu") }
        },
        dismissButton = { TextButton(onClick = dismiss, enabled = !busy) { Text("Hủy") } }
    )
}

@Composable
internal fun ReceivableCollectionSheet(
    receivable: Receivable,
    wallets: List<Wallet>,
    categoryCatalog: CategoryCatalog,
    dismiss: () -> Unit,
    defaultWalletId: Long? = null,
    collect: (Long, Long, Long, Int, String, Boolean, () -> Unit) -> Unit
) {
    val keyboard = LocalSoftwareKeyboardController.current
    val today = LocalDate.now().toEpochDay()
    val tone = entrySemanticColors(EntryType.INCOME)
    val corners = LocalFinanceAppearance.current.corners
    val incomeCategories = remember(categoryCatalog) {
        categoryCatalog.categoriesFor(EntryType.INCOME).ifEmpty { listOf("Thu nợ") }
    }
    var walletId by rememberSaveable(receivable.id) {
        mutableStateOf(resolveDefaultWalletId(wallets, defaultWalletId) ?: wallets.singleOrNull()?.id)
    }
    var amount by rememberSaveable(receivable.id) { mutableStateOf(receivable.amount.toString()) }
    var category by rememberSaveable(receivable.id) {
        mutableStateOf(incomeCategories.find { it == "Thu nợ" } ?: incomeCategories.first())
    }
    var receivedDay by rememberSaveable(receivable.id) { mutableLongStateOf(today) }
    var receivedTime by rememberSaveable(receivable.id) { mutableIntStateOf(currentTimeMinutes()) }
    var keepRemainder by rememberSaveable(receivable.id) { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    val wallet = wallets.find { it.id == walletId }
    val amountValue = amount.toLongOrNull()?.takeIf { it in 1..MAX_AMOUNT }
    val isPartial = amountValue != null && amountValue < receivable.amount
    FinanceSheet(
        onDismissRequest = dismiss,
        allowDismiss = !busy,
        title = { Text("Ghi nhận đã thu") },
        text = {
            DialogFields {
                Text(receivable.title, style = MaterialTheme.typography.titleMedium)
                val infoParts = buildList {
                    receivable.dueDay?.let { add("Hẹn ${dateText(it)}") }
                    add("Chờ thu ${money(receivable.amount)}")
                }
                Text(infoParts.joinToString(" · "), color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (receivable.note.isNotBlank()) {
                    Text(receivable.note, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                AmountField(
                    amount,
                    { amount = it },
                    "Số tiền đã thu",
                    Modifier.testTag("receivable-collect-amount"),
                    accentColor = tone.accent,
                    prefixText = "+"
                )
                if (isPartial) {
                    val remaining = receivable.amount - requireNotNull(amountValue)
                    Surface(
                        modifier = Modifier.fillMaxWidth().clickable(enabled = !busy) { keepRemainder = !keepRemainder },
                        shape = RoundedCornerShape(corners.smallDp.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Checkbox(checked = keepRemainder, onCheckedChange = { keepRemainder = it }, enabled = !busy)
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Giữ phần còn lại chờ thu tiếp", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(
                                    "Tạo khoản chờ thu mới ${money(remaining)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else if (amountValue != null && amountValue > receivable.amount) {
                    Text(
                        "Thu nhiều hơn dự kiến ${money(amountValue - receivable.amount)}.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tone.accent
                    )
                }
                Choice("Ví nhận tiền", wallet, wallets, Wallet::name) { walletId = it.id }
                Choice("Danh mục", category, incomeCategories, { it }) { category = it }
                DateField("Ngày nhận tiền", receivedDay, latest = today) { receivedDay = it }
                TimeField("Giờ nhận tiền", receivedTime) { receivedTime = it }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy && amountValue != null && wallet != null,
                colors = ButtonDefaults.buttonColors(
                    containerColor = tone.accent,
                    contentColor = tone.onAccent
                ),
                onClick = {
                    busy = true
                    keyboard?.hide()
                    collect(
                        requireNotNull(wallet).id,
                        requireNotNull(amountValue),
                        receivedDay,
                        receivedTime,
                        category,
                        isPartial && keepRemainder
                    ) { busy = false }
                }
            ) { Text("Ghi nhận đã thu") }
        },
        dismissButton = { TextButton(onClick = dismiss, enabled = !busy) { Text("Hủy") } }
    )
}
