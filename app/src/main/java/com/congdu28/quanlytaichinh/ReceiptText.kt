package com.congdu28.quanlytaichinh

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import kotlin.math.abs
import kotlin.math.max

internal data class ReceiptDraft(val amount: Long?, val day: Long?, val note: String)

internal data class ReceiptScanResult(
    val draft: ReceiptDraft,
    val timeMinutes: Int = -1,
    val suggestedType: EntryType? = null
)

internal data class PositionedOcrLine(
    val text: String,
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int
)

private val nonTotalLineTerms = listOf(
    "tam tinh", "subtotal", "sub total", "vat", "thue gtgt", "tax",
    "tien khach dua", "khach dua", "tien mat dua", "tien thua", "tien thoi",
    "tra lai", "change", "tendered", "giam gia", "chiet khau", "discount",
    "so du", "balance", "phi giao dich", "hotline", "dien thoai",
    "ma so thue", "mst", "so tai khoan", "stk"
)

private val primaryTotalLabelRegex = Regex(
    "(?:tong (?:so tien(?: thanh toan)?|thanh toan|cong|tien thanh toan|tien phai tra|hoa don)|khach phai tra|phai thanh toan|can thanh toan|thuc thu|so tien (?:giao dich|chuyen(?: khoan)?|thanh toan)|gia tri giao dich|grand total|total payment|total amount|amount due|net total|total payable)\\b\\s*[:：]?\\s*(.*)$"
)

private val secondaryTotalLabelRegex = Regex(
    "(?:tong tien hang|tong tien|thanh tien|so tien|thanh toan|total|amount)\\b\\s*[:：]?\\s*(.*)$"
)

private val amountTokenRegex = Regex(
    "(?iu)(?<![\\p{L}0-9/\\-])([+−-]\\s*)?(?:(?:vnd|vnđ|₫)\\s*)?([0-9]{1,3}(?:[., ][0-9]{3})+|[0-9]{4,12})(?:[,.]00)?(?:\\s*(?:vnd|vnđ|đồng|dong|đ|₫))?(?![\\p{L}0-9])"
)

private val explicitCurrencyAmountRegex = Regex(
    "(?iu)(?<![\\p{L}0-9/\\-])([+−-]\\s*)?(?:(?:vnd|vnđ|₫)\\s*([0-9]{1,3}(?:[., ][0-9]{3})+|[0-9]{4,12})(?:[,.]00)?|([0-9]{1,3}(?:[., ][0-9]{3})+|[0-9]{4,12})(?:[,.]00)?\\s*(?:vnd|vnđ|đồng|dong|đ|₫))(?![\\p{L}0-9])"
)

private val fullYearDateRegex = Regex("""(?<![0-9])([0-9]{1,2}[/.-][0-9]{1,2}[/.-][0-9]{4})(?![0-9])""")
private val shortYearDateRegex = Regex("""(?<![0-9])([0-9]{1,2}[/.-][0-9]{1,2}[/.-][0-9]{2})(?![0-9])""")
private val isoDateRegex = Regex("""(?<![0-9])([0-9]{4}[/.-][0-9]{1,2}[/.-][0-9]{1,2})(?![0-9])""")
private val vietnameseDateRegex = Regex("""(?iu)ngay\s+([0-9]{1,2})\s+thang\s+([0-9]{1,2})\s+nam\s+([0-9]{4})""")

private val receiptDateFormat = DateTimeFormatter.ofPattern("d/M/uuuu").withResolverStyle(ResolverStyle.STRICT)
private val isoDateFormat = DateTimeFormatter.ofPattern("uuuu/M/d").withResolverStyle(ResolverStyle.STRICT)

private val dateLabelTerms = listOf("ngay", "thoi gian", "luc", "date", "time")

private val memoLabelRegex = Regex(
    "^(?:noi dung(?: chuyen khoan| giao dich| thanh toan)?|loi nhan|dien giai|ghi chu|content|memo)\\s*[:：]?\\s*(.*)$"
)
private val merchantLabelRegex = Regex(
    "^(?:nguoi thu huong|ten nguoi nhan|tai khoan thu huong|don vi chap nhan|nha cung cap|cua hang|diem ban|merchant|beneficiary|tai)\\s*[:：]\\s*(.+)$"
)
private val ignoredHeaderTerms = listOf(
    "hoa don", "phieu thanh toan", "phieu tinh tien", "bien lai", "bien nhan",
    "chi tiet giao dich", "chuyen tien", "giao dich thanh cong", "chuyen khoan",
    "thanh toan thanh cong", "tong cong", "tong thanh toan", "so tien",
    "tam tinh", "vat", "receipt", "invoice"
)
private val ignoredHeaderRegex = Regex("\\bhoa\\s+d[o0]{1,2}n\\b")

internal fun reconstructOcrRows(lines: List<PositionedOcrLine>): String {
    val clean = lines.filter { it.text.isNotBlank() }
    if (clean.isEmpty()) return ""
    val avgHeight = clean.map { (it.bottom - it.top).coerceAtLeast(1) }.average().toFloat()
    val threshold = max(12f, avgHeight * 0.65f)
    val sorted = clean.sortedWith(compareBy<PositionedOcrLine> { (it.top + it.bottom) / 2f }.thenBy { it.left })

    val rows = mutableListOf<Pair<Float, MutableList<PositionedOcrLine>>>()
    for (line in sorted) {
        val cy = (line.top + line.bottom) / 2f
        val last = rows.lastOrNull()
        if (last == null || abs(cy - last.first) > threshold) {
            rows.add(cy to mutableListOf(line))
        } else {
            last.second.add(line)
        }
    }
    return rows.joinToString("\n") { (_, rowLines) ->
        rowLines.sortedBy { it.left }.joinToString("  ") { it.text.trim() }
    }
}

internal fun parseReceiptText(text: String, today: LocalDate): ReceiptDraft =
    parseReceiptDetailed(text, today).draft

internal fun parseReceiptDetailed(text: String, today: LocalDate): ReceiptScanResult {
    val normalizedText = text.replace('\u2212', '-').replace('\u2013', '-').replace('\u2014', '-')
    val lines = normalizedText.lineSequence().map(String::trim).filter(String::isNotEmpty).toList()
    val normalized = lines.map(::foldVietnamese)

    fun extractTokenAmount(candidate: String, minAmount: Long = 1L): Long? {
        val match = amountTokenRegex.find(candidate) ?: return null
        val digits = match.groupValues[2].filter(Char::isDigit)
        return digits.toLongOrNull()?.takeIf { it in minAmount..MAX_AMOUNT }
    }

    fun isExcludedLine(line: String): Boolean = nonTotalLineTerms.any(line::contains)

    fun findLabeledAmounts(labelRegex: Regex): Set<Long> = normalized.mapIndexedNotNull { index, line ->
        if (isExcludedLine(line)) return@mapIndexedNotNull null
        val tail = labelRegex.find(line)?.groupValues?.get(1)?.trim() ?: return@mapIndexedNotNull null
        val fromTail = tail.takeIf { it.isNotEmpty() }?.let { extractTokenAmount(it) }
        val fromNext = if (fromTail == null && tail.isEmpty()) {
            val next = normalized.getOrNull(index + 1).orEmpty()
            val nextNext = normalized.getOrNull(index + 2).orEmpty()
            if (next.isNotEmpty() && !isExcludedLine(next)) extractTokenAmount(next)
            else if (nextNext.isNotEmpty() && !isExcludedLine(nextNext)) extractTokenAmount(nextNext)
            else null
        } else null
        fromTail ?: fromNext
    }.toSet()

    fun findHeroCurrencyAmount(): Pair<Long?, String?> {
        val candidates = mutableListOf<Triple<Long, String?, Boolean>>()
        normalized.forEach { line ->
            if (isExcludedLine(line)) return@forEach
            explicitCurrencyAmountRegex.findAll(line).forEach { match ->
                val sign = match.groupValues[1].trim().takeIf { it.isNotEmpty() }
                val rawDigits = (match.groupValues[2].ifEmpty { match.groupValues[3] }).filter(Char::isDigit)
                val value = rawDigits.toLongOrNull()?.takeIf { it in 1_000L..MAX_AMOUNT } ?: return@forEach
                val strippedRest = line.replace(match.value, "").trim(' ', ':', '-', '.', '|')
                val isStandaloneHero = strippedRest.isEmpty()
                candidates.add(Triple(value, sign, isStandaloneHero))
            }
        }
        val distinctValues = candidates.map { it.first }.distinct()
        if (distinctValues.size == 1) {
            return distinctValues.single() to candidates.first().second
        }
        val heroOnly = candidates.filter { it.third }
        if (heroOnly.isNotEmpty()) {
            val best = heroOnly.maxByOrNull { it.first }!!
            return best.first to best.second
        }
        return null to null
    }

    val tier1Amounts = findLabeledAmounts(primaryTotalLabelRegex)
    val tier2Amounts = if (tier1Amounts.isEmpty()) findLabeledAmounts(secondaryTotalLabelRegex) else emptySet()
    val labeledAmount = when {
        tier1Amounts.isNotEmpty() -> tier1Amounts.singleOrNull()
        tier2Amounts.isNotEmpty() -> tier2Amounts.singleOrNull()
        else -> null
    }
    val (heroAmount, heroSign) = if (tier1Amounts.isEmpty() && tier2Amounts.isEmpty()) findHeroCurrencyAmount() else (null to null)
    val finalAmount = labeledAmount ?: heroAmount

    fun parseDateMatchesOnLine(line: String, foldedLine: String): List<LocalDate> {
        val found = mutableListOf<LocalDate>()
        fullYearDateRegex.findAll(line).forEach { m ->
            runCatching { LocalDate.parse(m.groupValues[1].replace('.', '/').replace('-', '/'), receiptDateFormat) }
                .getOrNull()?.takeUnless { it.isAfter(today) }?.let(found::add)
        }
        isoDateRegex.findAll(line).forEach { m ->
            runCatching { LocalDate.parse(m.groupValues[1].replace('.', '/').replace('-', '/'), isoDateFormat) }
                .getOrNull()?.takeUnless { it.isAfter(today) }?.let(found::add)
        }
        if (found.isEmpty()) {
            shortYearDateRegex.findAll(line).forEach { m ->
                val parts = m.groupValues[1].split('/', '-', '.')
                if (parts.size == 3) {
                    val expanded = "${parts[0]}/${parts[1]}/20${parts[2]}"
                    runCatching { LocalDate.parse(expanded, receiptDateFormat) }
                        .getOrNull()?.takeUnless { it.isAfter(today) }?.let(found::add)
                }
            }
        }
        vietnameseDateRegex.findAll(foldedLine).forEach { m ->
            val candidate = "${m.groupValues[1]}/${m.groupValues[2]}/${m.groupValues[3]}"
            runCatching { LocalDate.parse(candidate, receiptDateFormat) }
                .getOrNull()?.takeUnless { it.isAfter(today) }?.let(found::add)
        }
        return found
    }

    val allDates = mutableSetOf<LocalDate>()
    val labeledDates = mutableSetOf<LocalDate>()
    lines.zip(normalized).forEach { (raw, folded) ->
        val datesOnLine = parseDateMatchesOnLine(raw, folded)
        if (datesOnLine.isNotEmpty()) {
            allDates.addAll(datesOnLine)
            if (dateLabelTerms.any(folded::contains)) labeledDates.addAll(datesOnLine)
        }
    }
    val finalDay = when {
        allDates.size == 1 -> allDates.single().toEpochDay()
        labeledDates.size == 1 -> labeledDates.single().toEpochDay()
        else -> null
    }

    val timeMinutes = extractTimeMinutesFromText(normalizedText) ?: -1

    fun cleanExtractedText(raw: String): String = raw.replace(Regex("\\s+"), " ").trim(' ', ':', '-', '|').take(100)

    val memoNote = lines.indices.firstNotNullOfOrNull { index ->
        val raw = lines[index]
        val folded = normalized[index]
        val match = memoLabelRegex.matchEntire(folded) ?: return@firstNotNullOfOrNull null
        val afterColon = if (':' in raw) raw.substringAfter(':').trim() else match.groupValues[1].trim()
        val candidate = if (afterColon.isNotEmpty()) afterColon else lines.getOrNull(index + 1).orEmpty()
        cleanExtractedText(candidate).takeIf { it.isNotBlank() }
    }

    val merchantNote = if (memoNote == null) {
        lines.indices.firstNotNullOfOrNull { index ->
            val raw = lines[index]
            val folded = normalized[index]
            if (merchantLabelRegex.matchEntire(folded) == null) return@firstNotNullOfOrNull null
            val afterColon = raw.substringAfter(':').trim()
            cleanExtractedText(afterColon).takeIf { it.isNotBlank() }
        }
    } else null

    val headerMerchant = if (memoNote == null && merchantNote == null) {
        lines.take(3).zip(normalized.take(3)).firstOrNull { (raw, folded) ->
            raw.length in 3..45 &&
                raw.any(Char::isLetter) &&
                !ignoredHeaderTerms.any(folded::contains) &&
                !ignoredHeaderRegex.containsMatchIn(folded) &&
                !isExcludedLine(folded) &&
                extractTokenAmount(folded) == null &&
                parseDateMatchesOnLine(raw, folded).isEmpty() &&
                !folded.contains("so dt") &&
                !folded.contains("dia chi")
        }?.first?.let(::cleanExtractedText)
    } else null

    val finalNote = memoNote ?: merchantNote ?: headerMerchant.orEmpty()

    val fullFolded = foldVietnamese(normalizedText)
    val suggestedType = when {
        heroSign == "+" ||
            fullFolded.contains("nhan tien thanh cong") ||
            fullFolded.contains("ban vua nhan") ||
            fullFolded.contains("nhan duoc") ||
            fullFolded.contains("ghi co") -> EntryType.INCOME
        else -> EntryType.EXPENSE
    }

    return ReceiptScanResult(
        draft = ReceiptDraft(finalAmount, finalDay, finalNote),
        timeMinutes = timeMinutes,
        suggestedType = suggestedType
    )
}
