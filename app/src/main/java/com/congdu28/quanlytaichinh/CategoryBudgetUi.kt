package com.congdu28.quanlytaichinh

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.time.LocalDate

@Composable
internal fun CategoryBudgetsCard(
    budgets: List<CategoryBudget>,
    spentByCategory: Map<String, Long>,
    edit: () -> Unit,
    openCategory: (String) -> Unit
) {
    FinanceCard {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Ngân sách tháng", style = MaterialTheme.typography.titleLarge)
            if (budgets.isEmpty()) Text("Đặt giới hạn chi cho những danh mục bạn muốn theo dõi.")
            budgets.forEach { budget ->
                val spent = spentByCategory[budget.category] ?: 0L
                val remaining = budget.amount - spent
                val ratio = spent.toDouble() / budget.amount
                OutlinedButton(onClick = { openCategory(budget.category) }, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(budget.category, style = MaterialTheme.typography.titleSmall)
                        LinearProgressIndicator(progress = { ratio.coerceIn(0.0, 1.0).toFloat() }, modifier = Modifier.fillMaxWidth(),
                            color = when {
                                ratio >= 1 -> MaterialTheme.colorScheme.error
                                ratio >= .8 -> MaterialTheme.colorScheme.tertiary
                                else -> MaterialTheme.colorScheme.primary
                            })
                        Text("${money(spent)} / ${money(budget.amount)}")
                        Text(when {
                            remaining < 0 -> "Vượt ${money(-remaining)}"
                            remaining == 0L -> "Đã dùng hết ngân sách"
                            ratio >= .8 -> "Gần chạm giới hạn · Còn ${money(remaining)}"
                            else -> "Còn ${money(remaining)}"
                        })
                    }
                }
            }
            TextButton(onClick = edit) { Text(if (budgets.isEmpty()) "Đặt ngân sách" else "Chỉnh ngân sách") }
        }
    }
}

@Composable
internal fun CategoryBudgetEditor(
    budgets: List<CategoryBudget>,
    dismiss: () -> Unit,
    save: (List<CategoryBudget>, () -> Unit) -> Unit
) {
    val categories = EntryType.EXPENSE.categories
    var amounts by rememberSaveable {
        mutableStateOf<List<String>>(ArrayList(categories.map { category -> budgets.find { it.category == category }?.amount?.toString().orEmpty() }))
    }
    var busy by remember { mutableStateOf(false) }
    FinanceSheet(onDismissRequest = dismiss, allowDismiss = !busy, title = { Text("Ngân sách theo danh mục") },
        text = { DialogFields {
            Text("Giới hạn áp dụng lại mỗi tháng. Để trống mục bạn không muốn giới hạn.")
            categories.forEachIndexed { index, category ->
                AmountField(amounts[index], { amount -> amounts = ArrayList(amounts).apply { set(index, amount) } }, category)
            }
        } },
        confirmButton = { Button(enabled = !busy, onClick = {
            busy = true
            save(categories.mapIndexedNotNull { index, category ->
                amounts[index].toLongOrNull()?.takeIf { it > 0 }?.let { CategoryBudget(category, it) }
            }) { busy = false }
        }) { Text("Lưu ngân sách") } },
        dismissButton = { TextButton(enabled = !busy, onClick = dismiss) { Text("Hủy") } })
}

@Composable
internal fun MonthlySpendingSheet(today: LocalDate, categories: List<CategorySpending>, dismiss: () -> Unit) {
    val first = today.withDayOfMonth(1)
    val previous = first.minusMonths(1)
    val previousThrough = previous.withDayOfMonth(minOf(today.dayOfMonth, previous.lengthOfMonth()))
    val top = categories.filter { it.current > 0 }.take(3)
    val biggestIncrease = categories.filter { it.change > 0 }.maxByOrNull { it.change }
    FinanceSheet(onDismissRequest = dismiss, title = { Text("Tổng kết tháng") },
        text = { DialogFields {
            Text("${dateText(first.toEpochDay())} – ${dateText(today.toEpochDay())}")
            Text("So với ${dateText(previous.toEpochDay())} – ${dateText(previousThrough.toEpochDay())}")
            Text("Đã chi ${money(categories.sumOf { it.current })}", style = MaterialTheme.typography.titleMedium)
            if (top.isEmpty()) Text("Chưa có khoản chi trong tháng này.")
            top.forEach { Text("${it.category.ifBlank { "Chưa phân loại" }} · ${money(it.current)}") }
            biggestIncrease?.let {
                Text("${it.category.ifBlank { "Chi chưa phân loại" }} tăng nhiều nhất, thêm ${money(it.change)} so với cùng kỳ tháng trước.")
            }
        } },
        dismissButton = { TextButton(onClick = dismiss) { Text("Đóng") } },
        confirmButton = {})
}
