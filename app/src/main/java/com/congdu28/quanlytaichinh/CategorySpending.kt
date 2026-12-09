package com.congdu28.quanlytaichinh

import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.roundToInt

internal fun Ledger.expensesByCategory(first: LocalDate, last: LocalDate): Map<String, Long> {
    val days = first.toEpochDay()..last.toEpochDay()
    return entries.asSequence()
        .filter { it.type == EntryType.EXPENSE && it.day in days }
        .groupingBy { it.category }
        .fold(0L) { total, entry -> total + entry.amount }
}

internal data class CategorySpending(val category: String, val current: Long, val previous: Long) {
    val change: Long get() = current - previous
}

internal data class CategoryShare(
    val category: String,
    val current: Long,
    val previous: Long,
    val sharePercent: Float,
    val changePercent: Int?
)

internal data class MonthlyCashflow(
    val yearMonth: YearMonth,
    val label: String,
    val income: Long,
    val expense: Long
) {
    val net: Long get() = income - expense
}

internal fun Ledger.monthlySpending(today: LocalDate): List<CategorySpending> {
    val first = today.withDayOfMonth(1)
    val previousFirst = first.minusMonths(1)
    val previousLast = previousFirst.withDayOfMonth(minOf(today.dayOfMonth, previousFirst.lengthOfMonth()))
    val current = expensesByCategory(first, today)
    val previous = expensesByCategory(previousFirst, previousLast)
    return (current.keys + previous.keys).map { CategorySpending(it, current[it] ?: 0, previous[it] ?: 0) }
        .sortedWith(compareByDescending<CategorySpending> { it.current }.thenBy { it.category })
}

internal fun buildCategoryShares(spending: List<CategorySpending>): List<CategoryShare> {
    val active = spending.filter { it.current > 0 }
    val total = active.sumOf { it.current }
    if (total <= 0L) return emptyList()
    return active.map { item ->
        val share = (item.current.toDouble() / total.toDouble() * 100.0).toFloat()
        val changePct = if (item.previous > 0L) {
            ((item.current - item.previous).toDouble() / item.previous.toDouble() * 100.0).roundToInt()
        } else null
        CategoryShare(
            category = item.category.ifBlank { "Chưa phân loại" },
            current = item.current,
            previous = item.previous,
            sharePercent = share,
            changePercent = changePct
        )
    }
}

internal fun Ledger.sixMonthCashflow(today: LocalDate, months: Int = 6): List<MonthlyCashflow> {
    val endMonth = YearMonth.from(today)
    val monthList = (months - 1 downTo 0).map { offset -> endMonth.minusMonths(offset.toLong()) }
    return monthList.map { ym ->
        val start = ym.atDay(1).toEpochDay()
        val end = if (ym == endMonth) today.toEpochDay() else ym.atEndOfMonth().toEpochDay()
        var income = 0L
        var expense = 0L
        for (entry in entries) {
            if (entry.day in start..end) {
                when (entry.type) {
                    EntryType.INCOME -> income += entry.amount
                    EntryType.EXPENSE -> expense += entry.amount
                    else -> Unit
                }
            }
        }
        MonthlyCashflow(ym, "T${ym.monthValue}", income, expense)
    }
}
