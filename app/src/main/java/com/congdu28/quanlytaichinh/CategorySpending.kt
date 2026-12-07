package com.congdu28.quanlytaichinh

import java.time.LocalDate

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

internal fun Ledger.monthlySpending(today: LocalDate): List<CategorySpending> {
    val first = today.withDayOfMonth(1)
    val previousFirst = first.minusMonths(1)
    val previousLast = previousFirst.withDayOfMonth(minOf(today.dayOfMonth, previousFirst.lengthOfMonth()))
    val current = expensesByCategory(first, today)
    val previous = expensesByCategory(previousFirst, previousLast)
    return (current.keys + previous.keys).map { CategorySpending(it, current[it] ?: 0, previous[it] ?: 0) }
        .sortedWith(compareByDescending<CategorySpending> { it.current }.thenBy { it.category })
}
