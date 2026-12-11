package com.congdu28.quanlytaichinh

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.io.Serializable
import java.time.LocalDate

private data class EditableExpense(
    val amount: String,
    val note: String,
    val category: String,
    val day: Long,
    val walletId: Long?,
    val timeMinutes: Int = currentTimeMinutes()
) : Serializable

@Composable
internal fun QuickExpenseDialog(
    wallets: List<Wallet>,
    dismiss: () -> Unit,
    defaultWalletId: Long? = null,
    categoryCatalog: CategoryCatalog = CategoryCatalog(),
    save: (List<Entry>, () -> Unit) -> Unit
) {
    var input by rememberSaveable { mutableStateOf("") }
    var livePartial by remember { mutableStateOf("") }
    var listening by remember { mutableStateOf(false) }
    var drafts by rememberSaveable { mutableStateOf<List<EditableExpense>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    var issue by rememberSaveable { mutableStateOf<String?>(null) }
    val reviewing = drafts.isNotEmpty()
    val expenseCategories = remember(categoryCatalog) { categoryCatalog.categoriesFor(EntryType.EXPENSE) }
    val effectiveInput = remember(input, livePartial) {
        if (livePartial.isNotBlank()) mergeSpeechTranscript(input, livePartial) else input
    }
    val liveSuggestions = remember(effectiveInput, wallets, defaultWalletId, categoryCatalog) {
        if (effectiveInput.isBlank()) emptyList()
        else suggestExpenses(effectiveInput, wallets, LocalDate.now(), defaultWalletId, categoryCatalog).items.take(8)
    }
    val canSave = drafts.all { draft -> wallets.any { it.id == draft.walletId } && (draft.amount.toLongOrNull() ?: 0) in 1..MAX_AMOUNT }

    fun generate() {
        val textToParse = effectiveInput
        if (livePartial.isNotBlank()) {
            input = textToParse
            livePartial = ""
        }
        val suggestions = suggestExpenses(textToParse, wallets, LocalDate.now(), defaultWalletId, categoryCatalog)
        if (suggestions.items.size > 8) {
            issue = "Hãy nhập tối đa 8 khoản mỗi lần."
            return
        }
        if (suggestions.items.isEmpty()) {
            issue = "Hãy nhập tên khoản chi và số tiền."
            return
        }
        val nowMinutes = currentTimeMinutes()
        drafts = ArrayList(suggestions.items.map {
            EditableExpense(it.amount?.toString().orEmpty(), it.note, it.category, it.day, it.walletId, nowMinutes)
        })
        issue = null
    }

    fun edit(index: Int, change: (EditableExpense) -> EditableExpense) {
        drafts = drafts.toMutableList().also { it[index] = change(it[index]) }
    }

    FinanceSheet(
        allowDismiss = !busy,
        onDismissRequest = { if (!busy) dismiss() },
        title = { Text(if (reviewing) "Kiểm tra khoản chi" else "Nói hoặc gõ khoản chi") },
        text = {
            DialogFields {
                if (!reviewing) {
                    Text("Ví dụ: Cơm 55k, gửi xe 10k, đều tiền mặt.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    SpeechInputPanel(
                        hasExistingInput = input.isNotBlank(),
                        onLivePartial = { partial ->
                            livePartial = partial
                            if (partial.isNotBlank()) issue = null
                        },
                        onFinalTranscript = { transcript ->
                            input = mergeSpeechTranscript(input, transcript)
                            livePartial = ""
                            issue = null
                        },
                        onListeningChanged = { listening = it }
                    )
                    FinanceField(
                        value = effectiveInput,
                        change = {
                            livePartial = ""
                            input = it.take(500)
                            issue = null
                        },
                        label = "Nội dung khoản chi",
                        modifier = Modifier.testTag("quick-expense-input"),
                        minLines = 2
                    )
                    if (liveSuggestions.isNotEmpty()) {
                        LiveExpensePreview(liveSuggestions, wallets, listening)
                    }
                    issue?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                } else {
                    drafts.forEachIndexed { index, draft ->
                        HorizontalDivider()
                        Text("Khoản chi ${index + 1}", fontWeight = FontWeight.SemiBold)
                        Choice("Ví", wallets.find { it.id == draft.walletId }, wallets, Wallet::name) { wallet ->
                            edit(index) { it.copy(walletId = wallet.id) }
                        }
                        FinanceField(draft.note, { value -> edit(index) { it.copy(note = value.take(100)) } }, "Ghi chú")
                        AmountField(
                            draft.amount,
                            { value -> edit(index) { it.copy(amount = value) } },
                            "Số tiền",
                            accentColor = entrySemanticColors(EntryType.EXPENSE).accent,
                            prefixText = "−"
                        )
                        if (draft.amount.isBlank()) Text("Hãy kiểm tra và nhập số tiền.", color = MaterialTheme.colorScheme.error)
                        Choice("Danh mục", draft.category, expenseCategories, { it }) { value ->
                            edit(index) { it.copy(category = value) }
                        }
                        DateField("Ngày giao dịch", draft.day, latest = LocalDate.now().toEpochDay()) { value ->
                            edit(index) { it.copy(day = value) }
                        }
                        TimeField("Giờ giao dịch", draft.timeMinutes) { value ->
                            edit(index) { it.copy(timeMinutes = value) }
                        }
                        if (drafts.size > 1) TextButton(enabled = !busy, onClick = {
                            drafts = ArrayList(drafts.filterIndexed { position, _ -> position != index })
                        }) { Text("Bỏ khoản này") }
                    }
                }
            }
        },
        confirmButton = {
            if (reviewing) Button(enabled = canSave && !busy, onClick = {
                busy = true
                save(drafts.map { Entry(type = EntryType.EXPENSE, amount = it.amount.toLong(),
                    walletId = requireNotNull(it.walletId), category = it.category, note = it.note.trim(), day = it.day, timeMinutes = it.timeMinutes) }) { busy = false }
            }) { Text(if (drafts.size == 1) "Lưu khoản chi" else "Lưu ${drafts.size} khoản chi") }
            else Button(enabled = effectiveInput.isNotBlank(), onClick = ::generate) { Text("Xem bản nháp") }
        },
        dismissButton = {
            TextButton(enabled = !busy, onClick = { if (reviewing) drafts = emptyList() else dismiss() }) {
                Text(if (reviewing) "Sửa câu" else "Quay về nhập tay")
            }
        }
    )
}

@Composable
private fun LiveExpensePreview(
    items: List<ExpenseSuggestion>,
    wallets: List<Wallet>,
    listening: Boolean
) {
    val colors = MaterialTheme.colorScheme
    val corners = LocalFinanceAppearance.current.corners
    Column(
        Modifier.fillMaxWidth().testTag("live-expense-preview"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = if (listening) "Nhận diện trực tiếp (${items.size} khoản)" else "Xem nhanh (${items.size} khoản)",
            style = MaterialTheme.typography.labelLarge,
            color = colors.primary
        )
        items.forEach { item ->
            val walletName = wallets.find { it.id == item.walletId }?.name
            val meta = listOfNotNull(item.category.takeIf { it.isNotBlank() }, walletName).joinToString(" · ")
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(corners.smallDp.dp),
                color = colors.surfaceContainerLow,
                border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.7f))
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 11.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            item.note.ifBlank { item.category },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (meta.isNotEmpty()) {
                            Text(meta, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                        }
                    }
                    Text(
                        text = item.amount?.let(::money) ?: "Chưa rõ số tiền",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (item.amount != null) colors.onSurface else colors.error
                    )
                }
            }
        }
    }
}
