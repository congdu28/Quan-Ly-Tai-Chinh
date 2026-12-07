package com.congdu28.quanlytaichinh

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.io.Serializable
import java.time.LocalDate

private data class EditableExpense(val amount: String, val note: String, val category: String, val day: Long) : Serializable

@Composable
internal fun QuickExpenseDialog(
    wallets: List<Wallet>,
    dismiss: () -> Unit,
    save: (List<Entry>, () -> Unit) -> Unit
) {
    var input by rememberSaveable { mutableStateOf("") }
    var drafts by rememberSaveable { mutableStateOf<List<EditableExpense>>(emptyList()) }
    var walletId by rememberSaveable { mutableStateOf<Long?>(wallets.singleOrNull()?.id) }
    var busy by remember { mutableStateOf(false) }
    var issue by rememberSaveable { mutableStateOf<String?>(null) }
    val currentWallet = wallets.find { it.id == walletId }
    val reviewing = drafts.isNotEmpty()
    val canSave = currentWallet != null && drafts.all { (it.amount.toLongOrNull() ?: 0) in 1..MAX_AMOUNT }

    fun generate() {
        val suggestions = suggestExpenses(input, wallets, LocalDate.now())
        if (suggestions.items.size > 8) {
            issue = "Hãy nhập tối đa 8 khoản mỗi lần."
            return
        }
        if (suggestions.items.isEmpty()) {
            issue = "Hãy nhập tên khoản chi và số tiền."
            return
        }
        drafts = suggestions.items.map { EditableExpense(it.amount?.toString().orEmpty(), it.note, it.category, it.day) }
        walletId = suggestions.walletId ?: walletId
        issue = null
    }

    fun edit(index: Int, change: (EditableExpense) -> EditableExpense) {
        drafts = drafts.toMutableList().also { it[index] = change(it[index]) }
    }

    AlertDialog(
        onDismissRequest = { if (!busy) dismiss() },
        title = { Text(if (reviewing) "Kiểm tra khoản chi" else "Nói hoặc gõ khoản chi") },
        text = {
            DialogFields {
                if (!reviewing) {
                    Text("Ví dụ: Cơm 55k, gửi xe 10k, đều tiền mặt.")
                    SpeechInputButton { transcript -> input = transcript.take(500); issue = null }
                    OutlinedTextField(input, { input = it.take(500); issue = null },
                        Modifier.fillMaxWidth().testTag("quick-expense-input"), label = { Text("Nội dung khoản chi") }, minLines = 2)
                    issue?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                } else {
                    Choice("Ví cho các khoản này", currentWallet, wallets, Wallet::name) { walletId = it.id }
                    drafts.forEachIndexed { index, draft ->
                        HorizontalDivider()
                        Text("Khoản chi ${index + 1}", fontWeight = FontWeight.SemiBold)
                        OutlinedTextField(draft.note, { value -> edit(index) { it.copy(note = value.take(100)) } },
                            Modifier.fillMaxWidth(), label = { Text("Ghi chú") }, singleLine = true)
                        AmountField(draft.amount, { value -> edit(index) { it.copy(amount = value) } }, "Số tiền")
                        if (draft.amount.isBlank()) Text("Hãy kiểm tra và nhập số tiền.", color = MaterialTheme.colorScheme.error)
                        Choice("Danh mục", draft.category, EntryType.EXPENSE.categories, { it }) { value ->
                            edit(index) { it.copy(category = value) }
                        }
                        DateField("Ngày giao dịch", draft.day, latest = LocalDate.now().toEpochDay()) { value ->
                            edit(index) { it.copy(day = value) }
                        }
                        if (drafts.size > 1) TextButton(enabled = !busy, onClick = {
                            drafts = drafts.filterIndexed { position, _ -> position != index }
                        }) { Text("Bỏ khoản này") }
                    }
                }
            }
        },
        confirmButton = {
            if (reviewing) Button(enabled = canSave && !busy, onClick = {
                val selectedWallet = currentWallet ?: return@Button
                busy = true
                save(drafts.map { Entry(type = EntryType.EXPENSE, amount = it.amount.toLong(),
                    walletId = selectedWallet.id, category = it.category, note = it.note.trim(), day = it.day) }) { busy = false }
            }) { Text(if (drafts.size == 1) "Lưu khoản chi" else "Lưu ${drafts.size} khoản chi") }
            else Button(enabled = input.isNotBlank(), onClick = ::generate) { Text("Xem bản nháp") }
        },
        dismissButton = {
            TextButton(enabled = !busy, onClick = { if (reviewing) drafts = emptyList() else dismiss() }) {
                Text(if (reviewing) "Sửa câu" else "Hủy")
            }
        }
    )
}
