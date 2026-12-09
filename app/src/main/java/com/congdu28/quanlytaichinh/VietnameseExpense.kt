package com.congdu28.quanlytaichinh

import java.math.BigDecimal
import java.text.Normalizer
import java.time.LocalDate
import java.util.Locale

internal data class ExpenseSuggestion(val amount: Long?, val note: String, val category: String, val day: Long, val walletId: Long?)

internal data class ExpenseSuggestions(val items: List<ExpenseSuggestion>) {
    val walletId: Long? get() = items.map(ExpenseSuggestion::walletId).distinct().singleOrNull()
}

private val separator = Regex("[;\\n]+|(?<![0-9]),|,(?![0-9])|\\s+(?:và|rồi|cộng với)\\s+", RegexOption.IGNORE_CASE)
private val walletMarker = Regex("(?iu)(?:^|\\s)(đều(?: qua)?|trả bằng(?: ví)?|bằng(?: ví)?|qua(?: ví)?|từ ví|ví)\\s+(.+)$")
private val wordBoundary = Regex("\\s+")
private val number = "(?:[0-9]{1,3}(?: [0-9]{3})+|[0-9]+(?:[.,][0-9]+)*)"
private const val million = "triệu|trieu|tr"
private const val thousand = "nghìn|nghin|ngàn|ngan|k"
private val moneyText = Regex("(?iu)(?<![\\p{L}0-9/.-])($number)\\s*($million|$thousand|đồng|dong|₫|vnd)(?![\\p{L}])(?:\\s+([0-9]{1,3})(?=\\s*$))?")
private val groupedVnd = Regex("(?<![\\p{L}0-9/.-])[0-9]{1,3}(?:[., ][0-9]{3})+(?![0-9.,/])")
private val spokenUnit = Regex("(?iu)\\b(triệu|nghìn|ngàn|đồng)\\b")
private val quantityWords = setOf("không", "một", "mốt", "hai", "ba", "bốn", "tư", "năm", "lăm", "sáu", "bảy", "tám", "chín", "mười", "mươi", "trăm", "lẻ", "linh")
private val digitWords = mapOf("không" to 0, "một" to 1, "mốt" to 1, "hai" to 2, "ba" to 3, "bốn" to 4, "tư" to 4, "năm" to 5, "lăm" to 5, "sáu" to 6, "bảy" to 7, "tám" to 8, "chín" to 9)

internal fun suggestExpenses(
    input: String,
    wallets: List<Wallet>,
    today: LocalDate,
    defaultWalletId: Long? = null,
    categoryCatalog: CategoryCatalog = CategoryCatalog()
): ExpenseSuggestions {
    val parts = separator.split(Normalizer.normalize(input.trim(), Normalizer.Form.NFC)).filter { it.isNotBlank() }
    val walletsByName = wallets.groupBy { foldVietnamese(it.name) }
    val fallbackWalletId = resolveDefaultWalletId(wallets, defaultWalletId) ?: wallets.singleOrNull()?.id
    val clauses = parts.map { parseExpenseClause(it.trim().trimEnd('.', '!', '?'), walletsByName) }
    val sharedName = clauses.filter { it.shared }.mapNotNull { it.walletName }.distinct().singleOrNull()
    val items = clauses.flatMap { (text, walletName, shared) ->
        if (text.isBlank()) return@flatMap emptyList()
        val name = if (shared) sharedName else walletName ?: sharedName
        val walletId = walletsByName[name]?.singleOrNull()?.id ?: fallbackWalletId
        val candidates = findAmounts(text).sortedBy { it.range.first }
        if (candidates.size > 1) {
            var start = 0
            val phrases = candidates.map { amount ->
                val phrase = text.substring(start, amount.range.first).trim()
                start = amount.range.last + 1
                phrase to amount.value
            }
            if (text.substring(start).isBlank() && phrases.all { (phrase, value) ->
                    phrase.any(Char::isLetter) && value != null && foldVietnamese(phrase) !in setOf("le", "linh")
                }) {
                return@flatMap phrases.map { (note, value) -> suggestion(note, value, today, walletId, categoryCatalog) }
            }
        }
        val amount = candidates.singleOrNull()
        val note = (amount?.let { text.removeRange(it.range) } ?: text).trim().replace(Regex("\\s+"), " ")
        listOf(suggestion(note, amount?.value, today, walletId, categoryCatalog))
    }
    return ExpenseSuggestions(items)
}

private data class ExpenseClause(val text: String, val walletName: String? = null, val shared: Boolean = false)

private fun parseExpenseClause(text: String, walletsByName: Map<String, List<Wallet>>): ExpenseClause {
    val marker = walletMarker.findAll(text).firstOrNull {
        val name = foldVietnamese(it.groupValues[2].trim())
        name in walletsByName || name == "chuyen khoan" || name == "ngan hang" ||
            (foldVietnamese(it.groupValues[1]).startsWith("deu") && findAmounts(it.groupValues[2]).isEmpty())
    }
    if (marker != null) {
        val prefix = text.substring(0, marker.range.first).trim()
        val name = foldVietnamese(marker.groupValues[2].trim())
        return ExpenseClause(prefix, name, prefix.isEmpty() || foldVietnamese(marker.groupValues[1]).startsWith("deu"))
    }
    val suffix = wordBoundary.findAll(text).firstOrNull {
        val name = foldVietnamese(text.substring(it.range.last + 1))
        (name in walletsByName || name == "chuyen khoan" || name == "tien mat") &&
            findAmounts(text.substring(0, it.range.first)).isNotEmpty()
    }
    return if (suffix == null) ExpenseClause(text) else ExpenseClause(
        text.substring(0, suffix.range.first), foldVietnamese(text.substring(suffix.range.last + 1))
    )
}

private fun suggestion(
    note: String,
    amount: Long?,
    today: LocalDate,
    walletId: Long?,
    categoryCatalog: CategoryCatalog
): ExpenseSuggestion {
    val day = if (foldVietnamese(note).contains("hom qua")) today.minusDays(1) else today
    return ExpenseSuggestion(amount, note.take(100), categoryCatalog.suggestCategory(note, EntryType.EXPENSE), day.toEpochDay(), walletId)
}

private data class AmountMatch(val range: IntRange, val value: Long?)

private fun findAmounts(text: String): List<AmountMatch> {
    val explicit = moneyText.findAll(text).map { match ->
        val (_, raw, unit, tail) = match.groupValues
        val scale = scale(unit)
        val value = readNumber(raw.replace(" ", "."), scale != 1L)?.multiply(BigDecimal.valueOf(scale))?.let {
            if (tail.isNotEmpty() && scale == 1_000_000L) it + BigDecimal(tail).movePointLeft(tail.length) * BigDecimal.valueOf(scale)
            else it
        }
        AmountMatch(match.range, if (tail.isNotEmpty() && scale != 1_000_000L) null else validAmount(value))
    }.toList()
    val words = spokenUnit.findAll(text).mapNotNull { match ->
        if (explicit.any { match.range.first in it.range }) return@mapNotNull null
        val prefix = text.substring(0, match.range.first).trimEnd()
        val tokens = Regex("[\\p{L}]+").findAll(prefix).toList()
        val numbers = tokens.asReversed().takeWhile { it.value.lowercase(Locale.ROOT) in quantityWords }.asReversed()
        if (numbers.isEmpty() || prefix.substring(numbers.first().range.first).any { !it.isLetter() && !it.isWhitespace() }) return@mapNotNull null
        val value = readSpoken(numbers.map { it.value.lowercase(Locale.ROOT) })?.let { it * scale(match.value) }
        AmountMatch(numbers.first().range.first..match.range.last, value?.takeIf { it > 0 })
    }.toList()
    val grouped = groupedVnd.findAll(text).filter { match -> explicit.none { match.range.first <= it.range.last && it.range.first <= match.range.last } }
        .map { AmountMatch(it.range, validAmount(readNumber(it.value.replace(" ", "."), false))) }.toList()
    return explicit + words + grouped
}

private fun scale(unit: String): Long = when (foldVietnamese(unit)) {
    "trieu", "tr" -> 1_000_000
    "nghin", "ngan", "k" -> 1_000
    else -> 1
}

private fun readNumber(raw: String, decimalAllowed: Boolean): BigDecimal? = when {
    raw.all(Char::isDigit) -> raw.toBigDecimalOrNull()
    raw.matches(Regex("[0-9]{1,3}(?:[.,][0-9]{3})+")) -> raw.filter(Char::isDigit).toBigDecimalOrNull()
    decimalAllowed && raw.matches(Regex("[0-9]+[.,][0-9]{1,2}")) -> raw.replace(',', '.').toBigDecimalOrNull()
    else -> null
}

private fun validAmount(value: BigDecimal?): Long? {
    if (value == null || value < BigDecimal.ONE || value > BigDecimal.valueOf(MAX_AMOUNT)) return null
    return try { value.longValueExact() } catch (_: ArithmeticException) { null }
}

private fun readSpoken(words: List<String>): Int? {
    val hundred = if (words.getOrNull(1) == "trăm") digitWords[words.first()] ?: return null else 0
    val rest = if (words.getOrNull(1) == "trăm") words.drop(2) else words
    val remainder = when {
        rest.isEmpty() -> 0
        rest.size == 1 && rest.first() == "mười" -> 10
        rest.size == 1 -> digitWords[rest.first()]
        rest.size == 2 && rest.first() in setOf("lẻ", "linh") && hundred > 0 -> digitWords[rest[1]]
        rest.size == 2 && rest.first() == "mười" -> digitWords[rest[1]]?.plus(10)
        rest.size in 2..3 && rest[1] == "mươi" -> {
            val tens = digitWords[rest.first()] ?: return null
            val units = if (rest.size == 3) digitWords[rest[2]] ?: return null else 0
            tens * 10 + units
        }
        else -> null
    }
    return remainder?.plus(hundred * 100)
}

internal fun suggestCategory(note: String): String {
    val folded = foldVietnamese(note)
    return when {
        listOf("gui xe", "xang", "taxi", "xe buyt", "di lai").any(folded::contains) -> "Đi lại"
        listOf("an ", "com", "ca phe", "pho", "bun", "tra sua").any(folded::contains) -> "Ăn uống"
        listOf("tien nha", "tien dien", "tien nuoc", "internet", "hoa don").any(folded::contains) -> "Hóa đơn"
        listOf("thuoc", "kham benh", "benh vien").any(folded::contains) -> "Sức khỏe"
        listOf("mua sam", "quan ao", "giay dep", "sieu thi").any(folded::contains) -> "Mua sắm"
        else -> "Khác"
    }
}

internal fun foldVietnamese(value: String): String = Normalizer.normalize(value.lowercase(Locale.ROOT), Normalizer.Form.NFD)
    .replace(Regex("\\p{M}+"), "").replace('đ', 'd')
