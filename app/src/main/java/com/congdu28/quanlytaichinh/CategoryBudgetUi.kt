package com.congdu28.quanlytaichinh

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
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
    val hidden = LocalHideBalances.current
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
                        Text("${displayMoney(spent, hidden)} / ${displayMoney(budget.amount, hidden)}")
                        Text(when {
                            remaining < 0 -> "Vượt ${displayMoney(-remaining, hidden)}"
                            remaining == 0L -> "Đã dùng hết ngân sách"
                            ratio >= .8 -> "Gần chạm giới hạn · Còn ${displayMoney(remaining, hidden)}"
                            else -> "Còn ${displayMoney(remaining, hidden)}"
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
    categoryCatalog: CategoryCatalog = CategoryCatalog(),
    save: (List<CategoryBudget>, () -> Unit) -> Unit
) {
    val categories = remember(categoryCatalog, budgets) {
        (categoryCatalog.categoriesFor(EntryType.EXPENSE) + budgets.map(CategoryBudget::category)).distinct()
    }
    var amounts by rememberSaveable(categories) {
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
internal fun MonthlySpendingSheet(
    today: LocalDate,
    categories: List<CategorySpending>,
    cashflow: List<MonthlyCashflow> = emptyList(),
    dismiss: () -> Unit
) {
    val first = today.withDayOfMonth(1)
    val previous = first.minusMonths(1)
    val previousThrough = previous.withDayOfMonth(minOf(today.dayOfMonth, previous.lengthOfMonth()))
    val totalSpent = categories.sumOf { it.current }
    val shares = remember(categories) { buildCategoryShares(categories) }
    val biggestIncrease = categories.filter { it.change > 0 }.maxByOrNull { it.change }
    val hidden = LocalHideBalances.current
    FinanceSheet(onDismissRequest = dismiss, title = { Text("Tổng kết tháng") },
        text = { DialogFields {
            Text(
                "${dateText(first.toEpochDay())} – ${dateText(today.toEpochDay())} · So với ${dateText(previous.toEpochDay())} – ${dateText(previousThrough.toEpochDay())}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text("Đã chi ${displayMoney(totalSpent, hidden)}", style = MaterialTheme.typography.titleMedium)
            if (shares.isEmpty()) {
                Text("Chưa có khoản chi trong tháng này.")
            } else {
                ExpenseDonutChart(shares, totalSpent)
            }
            biggestIncrease?.let {
                Text(
                    "${it.category.ifBlank { "Chi chưa phân loại" }} tăng nhiều nhất, thêm ${displayMoney(it.change, hidden)} so với cùng kỳ tháng trước.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (cashflow.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                SixMonthCashflowChart(cashflow)
            }
        } },
        dismissButton = { TextButton(onClick = dismiss) { Text("Đóng") } },
        confirmButton = {})
}
