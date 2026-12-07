package com.congdu28.quanlytaichinh

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle

internal data class ReceiptDraft(val amount: Long?, val day: Long?, val note: String)

private val paymentLabel = Regex("""^(?:tong (?:so tien|thanh toan|cong|tien(?: thanh toan)?)|so tien (?:giao dich|chuyen(?: khoan)?|thanh toan))\b\s*[:：]?\s*(.*)$""")
private val amountLabel = Regex("""^so tien\b\s*[:：]?\s*(.*)$""")
private val dongAmount = Regex("""^[+−-]?\s*([0-9]{1,3}(?:[., ][0-9]{3})+|[0-9]{1,12})(?:[,.]00)?\s*(?:₫|vnd|d|dong)?$""")
private val receiptDate = Regex("""(?<![0-9])([0-9]{1,2}[/.-][0-9]{1,2}[/.-][0-9]{4})(?![0-9])""")
private val receiptDateFormat = DateTimeFormatter.ofPattern("d/M/uuuu").withResolverStyle(ResolverStyle.STRICT)

internal fun parseReceiptText(text: String, today: LocalDate): ReceiptDraft {
    val lines = text.lineSequence().map(String::trim).filter(String::isNotEmpty).toList()
    val normalized = lines.map(::foldVietnamese)
    fun findAmounts(label: Regex): Set<Long> = normalized.mapIndexedNotNull { index, line ->
        val tail = label.matchEntire(line)?.groupValues?.get(1) ?: return@mapIndexedNotNull null
        val number = dongAmount.matchEntire(tail.ifEmpty { normalized.getOrNull(index + 1).orEmpty() })
            ?.groupValues?.get(1) ?: return@mapIndexedNotNull null
        number.filter(Char::isDigit).toLongOrNull()?.takeIf { it in 1..MAX_AMOUNT }
    }.toSet()

    val amounts = findAmounts(paymentLabel).ifEmpty { findAmounts(amountLabel) }
    val dates = receiptDate.findAll(text).mapNotNull { match ->
        runCatching { LocalDate.parse(match.value.replace('.', '/').replace('-', '/'), receiptDateFormat) }.getOrNull()
    }.toSet()
    val note = lines.zip(normalized).firstOrNull { (_, line) ->
        line.startsWith("noi dung:") || line.startsWith("noi dung chuyen khoan:")
    }?.first?.substringAfter(':')?.trim()?.take(100).orEmpty()
    return ReceiptDraft(amounts.singleOrNull(), dates.singleOrNull()?.takeUnless { it.isAfter(today) }?.toEpochDay(), note)
}
