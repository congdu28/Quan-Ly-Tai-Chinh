package com.congdu28.quanlytaichinh

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.time.LocalDate

@Composable
internal fun CategoryBudgetsCard(
    budgets: List<CategoryBudget>,
    spentByCategory: Map<String, Long>,
    edit: () -> Unit,
    openCategory: (String) -> Unit
) {
    val hidden = LocalPrivacy.current.hideSpendingAmounts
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
            FinanceSecondaryButton(if (budgets.isEmpty()) "Đặt ngân sách" else "Chỉnh ngân sách", edit)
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
    ledger: Ledger,
    today: LocalDate,
    dismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val dark = LocalFinanceDark.current
    val hidden = LocalPrivacy.current.hideSpendingAmounts
    var period by rememberSaveable { mutableStateOf(StatsPeriod.MONTH) }
    val report = remember(ledger, period, today) { ledger.periodReport(period, today) }
    val shares = remember(report.categories) { buildCategoryShares(report.categories) }
    val biggestIncrease = report.categories.filter { it.change > 0 }.maxByOrNull { it.change }
    val incomeTint = if (dark) Color(0xFF6EE7B7) else Color(0xFF0F766E)
    val expenseTint = if (dark) Color(0xFFFCA5A5) else Color(0xFFC2413B)

    FinanceSheet(
        onDismissRequest = dismiss,
        title = { Text("Thống kê thu chi") },
        text = {
            DialogFields {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(colors.surfaceContainerLow)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    StatsPeriod.entries.forEach { item ->
                        val selected = period == item
                        Box(
                            Modifier
                                .weight(1f)
                                .heightIn(min = 38.dp)
                                .clip(CircleShape)
                                .background(if (selected) colors.primaryContainer else Color.Transparent)
                                .clickable(role = Role.Tab) { period = item }
                                .testTag("stats-period-${item.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                item.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                            )
                        }
                    }
                }

                Text(
                    "${dateText(report.start.toEpochDay())} – ${dateText(report.end.toEpochDay())} · So với ${dateText(report.previousStart.toEpochDay())} – ${dateText(report.previousEnd.toEpochDay())}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PeriodStatPill(
                        label = "Tổng thu",
                        value = displayMoney(report.totalIncome, hidden),
                        tint = incomeTint,
                        modifier = Modifier.weight(1f)
                    )
                    PeriodStatPill(
                        label = "Tổng chi",
                        value = displayMoney(report.totalExpense, hidden),
                        tint = expenseTint,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (shares.isEmpty()) {
                    Text("Chưa có khoản chi trong kỳ này.", color = colors.onSurfaceVariant)
                } else {
                    ExpenseDonutChart(shares, report.totalExpense)
                }

                biggestIncrease?.let {
                    Text(
                        "${it.category.ifBlank { "Chi chưa phân loại" }} tăng nhiều nhất, thêm ${displayMoney(it.change, hidden)} so với cùng kỳ trước.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }

                HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.65f))
                val netLabel = when (period) {
                    StatsPeriod.WEEK -> "Chênh lệch tuần này"
                    StatsPeriod.MONTH -> "Chênh lệch tháng ${today.monthValue}"
                    StatsPeriod.YEAR -> "Chênh lệch năm ${today.year}"
                }
                CashflowBarChart(report.trendTitle, report.trend, netLabel, report.net)
            }
        },
        dismissButton = { TextButton(onClick = dismiss) { Text("Đóng") } },
        confirmButton = {}
    )
}

@Composable
private fun PeriodStatPill(
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(LocalFinanceAppearance.current.corners.smallDp.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 11.dp, vertical = 9.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(value, style = MaterialTheme.typography.titleMedium, color = tint, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
