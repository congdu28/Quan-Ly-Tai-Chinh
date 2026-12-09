package com.congdu28.quanlytaichinh

import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import java.time.LocalDate

private data class FilterChoice<T>(val value: T?, val label: String)

@Composable
internal fun HistoryFilterSheet(
    initial: HistoryFilter,
    wallets: List<Wallet>,
    dismiss: () -> Unit,
    categoryCatalog: CategoryCatalog = CategoryCatalog(),
    apply: (HistoryFilter) -> Unit
) {
    var draft by rememberSaveable { mutableStateOf(initial) }
    val walletChoices = listOf(FilterChoice<Long>(null, "Tất cả ví")) + wallets.map { FilterChoice(it.id, walletLabel(it)) }
    val typeChoices = listOf(FilterChoice<EntryType>(null, "Tất cả loại")) + EntryType.entries.map { FilterChoice(it, it.label) }
    val categories = draft.type?.let(categoryCatalog::categoriesFor)
        ?: (categoryCatalog.categoriesFor(EntryType.EXPENSE) + categoryCatalog.categoriesFor(EntryType.INCOME)).distinct()
    val categoryChoices = listOf(FilterChoice<String>(null, "Tất cả danh mục")) + categories.map { FilterChoice(it, it) }
    val today = LocalDate.now().toEpochDay()
    FinanceSheet(onDismissRequest = dismiss, title = { Text("Lọc giao dịch") },
        text = {
            DialogFields {
                Choice("Ví", walletChoices.find { it.value == draft.walletId } ?: walletChoices.first(), walletChoices, { it.label }) {
                    draft = draft.copy(walletId = it.value)
                }
                Choice("Loại giao dịch", typeChoices.first { it.value == draft.type }, typeChoices, { it.label }) {
                    draft = draft.copy(type = it.value, category = draft.category?.takeIf { category ->
                        it.value == null || category in categoryCatalog.categoriesFor(it.value)
                    })
                }
                if (categories.isNotEmpty()) Choice("Danh mục", categoryChoices.find { it.value == draft.category } ?: categoryChoices.first(),
                    categoryChoices, { it.label }) { draft = draft.copy(category = it.value) }
                DateField("Từ ngày", draft.firstDay, latest = draft.lastDay ?: today) { draft = draft.copy(firstDay = it) }
                DateField("Đến ngày", draft.lastDay, earliest = draft.firstDay, latest = today) { draft = draft.copy(lastDay = it) }
                if (draft.firstDay != null || draft.lastDay != null) TextButton(onClick = { draft = draft.copy(firstDay = null, lastDay = null) }) {
                    Text("Xóa khoảng ngày")
                }
            }
        },
        confirmButton = { Button(onClick = { apply(draft) }) { Text("Áp dụng") } },
        dismissButton = { TextButton(onClick = dismiss) { Text("Hủy") } })
}
