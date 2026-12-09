package com.congdu28.quanlytaichinh

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.roundToInt

enum class StatsPeriod(val label: String) {
    WEEK("Tuần"),
    MONTH("Tháng"),
    YEAR("Năm")
}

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

internal data class CashflowBucket(
    val label: String,
    val income: Long,
    val expense: Long,
    val highlight: Boolean = false
) {
    val net: Long get() = income - expense
}

internal data class PeriodReport(
    val period: StatsPeriod,
    val start: LocalDate,
    val end: LocalDate,
    val previousStart: LocalDate,
    val previousEnd: LocalDate,
    val totalIncome: Long,
    val totalExpense: Long,
    val categories: List<CategorySpending>,
    val trendTitle: String,
    val trend: List<CashflowBucket>
) {
    val net: Long get() = totalIncome - totalExpense
}

internal fun Ledger.monthlySpending(today: LocalDate): List<CategorySpending> {
    val first = today.withDayOfMonth(1)
    val previousFirst = first.minusMonths(1)
    val previousLast = previousFirst.withDayOfMonth(minOf(today.dayOfMonth, previousFirst.lengthOfMonth()))
    return spendingBetween(first, today, previousFirst, previousLast)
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
        val (income, expense) = totalsBetween(start, end)
        MonthlyCashflow(ym, "T${ym.monthValue}", income, expense)
    }
}

internal fun Ledger.periodReport(period: StatsPeriod, today: LocalDate): PeriodReport = when (period) {
    StatsPeriod.WEEK -> {
        val start = today.with(DayOfWeek.MONDAY)
        val previousStart = start.minusWeeks(1)
        val previousEnd = today.minusWeeks(1)
        val (income, expense) = totalsBetween(start.toEpochDay(), today.toEpochDay())
        val weekLabels = listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN")
        val buckets = (0L..6L).map { offset ->
            val date = start.plusDays(offset)
            val epoch = date.toEpochDay()
            val (dayIncome, dayExpense) = if (date.isAfter(today)) 0L to 0L else totalsBetween(epoch, epoch)
            CashflowBucket(weekLabels[offset.toInt()], dayIncome, dayExpense, highlight = date == today)
        }
        PeriodReport(
            period = StatsPeriod.WEEK,
            start = start,
            end = today,
            previousStart = previousStart,
            previousEnd = previousEnd,
            totalIncome = income,
            totalExpense = expense,
            categories = spendingBetween(start, today, previousStart, previousEnd),
            trendTitle = "Thu – Chi theo ngày trong tuần",
            trend = buckets
        )
    }
    StatsPeriod.MONTH -> {
        val start = today.withDayOfMonth(1)
        val previousStart = start.minusMonths(1)
        val previousEnd = previousStart.withDayOfMonth(minOf(today.dayOfMonth, previousStart.lengthOfMonth()))
        val (income, expense) = totalsBetween(start.toEpochDay(), today.toEpochDay())
        val monthly = sixMonthCashflow(today)
        val buckets = monthly.mapIndexed { idx, item ->
            CashflowBucket(item.label, item.income, item.expense, highlight = idx == monthly.lastIndex)
        }
        PeriodReport(
            period = StatsPeriod.MONTH,
            start = start,
            end = today,
            previousStart = previousStart,
            previousEnd = previousEnd,
            totalIncome = income,
            totalExpense = expense,
            categories = spendingBetween(start, today, previousStart, previousEnd),
            trendTitle = "Thu – Chi 6 tháng gần đây",
            trend = buckets
        )
    }
    StatsPeriod.YEAR -> {
        val start = today.withDayOfYear(1)
        val previousYear = today.year - 1
        val previousStart = LocalDate.of(previousYear, 1, 1)
        val previousEnd = LocalDate.of(previousYear, today.monthValue, minOf(today.dayOfMonth, YearMonth.of(previousYear, today.monthValue).lengthOfMonth()))
        val (income, expense) = totalsBetween(start.toEpochDay(), today.toEpochDay())
        val buckets = (1..12).map { month ->
            val ym = YearMonth.of(today.year, month)
            val mStart = ym.atDay(1).toEpochDay()
            val mEnd = if (month == today.monthValue) today.toEpochDay() else ym.atEndOfMonth().toEpochDay()
            val (mIncome, mExpense) = if (month > today.monthValue) 0L to 0L else totalsBetween(mStart, mEnd)
            CashflowBucket("$month", mIncome, mExpense, highlight = month == today.monthValue)
        }
        PeriodReport(
            period = StatsPeriod.YEAR,
            start = start,
            end = today,
            previousStart = previousStart,
            previousEnd = previousEnd,
            totalIncome = income,
            totalExpense = expense,
            categories = spendingBetween(start, today, previousStart, previousEnd),
            trendTitle = "Thu – Chi năm ${today.year}",
            trend = buckets
        )
    }
}

private fun Ledger.spendingBetween(
    first: LocalDate,
    last: LocalDate,
    previousFirst: LocalDate,
    previousLast: LocalDate
): List<CategorySpending> {
    val current = expensesByCategory(first, last)
    val previous = expensesByCategory(previousFirst, previousLast)
    return (current.keys + previous.keys)
        .map { CategorySpending(it, current[it] ?: 0, previous[it] ?: 0) }
        .sortedWith(compareByDescending<CategorySpending> { it.current }.thenBy { it.category })
}

private fun Ledger.totalsBetween(startDay: Long, endDay: Long): Pair<Long, Long> {
    var income = 0L
    var expense = 0L
    for (entry in entries) {
        if (entry.day in startDay..endDay) {
            when (entry.type) {
                EntryType.INCOME -> income += entry.amount
                EntryType.EXPENSE -> expense += entry.amount
                else -> Unit
            }
        }
    }
    return income to expense
}
