package com.congdu28.quanlytaichinh

import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

data class PendingTransaction(
    val id: String,
    val sourceApp: String,
    val type: EntryType,
    val amount: Long,
    val category: String,
    val note: String,
    val day: Long,
    val createdAtMs: Long,
    val dedupKey: String,
    val timeMinutes: Int = -1,
    val highConfidence: Boolean = true
) {
    fun toEntry(walletId: Long): Entry = Entry(
        type = type,
        amount = amount,
        walletId = walletId,
        category = category,
        note = note,
        day = day,
        timeMinutes = timeMinutes
    )
}

internal fun selectAutoCaptureWalletId(wallets: List<Wallet>, preferredDefaultId: Long?): Long? =
    resolveDefaultWalletId(wallets, preferredDefaultId) ?: wallets.firstOrNull { !it.archived }?.id

internal fun appendDedupKey(existing: List<String>, key: String, maxSize: Int = 50): Pair<List<String>, Boolean> {
    if (key in existing) return existing to false
    return ((listOf(key) + existing).take(maxSize)) to true
}

internal data class KnownFinanceApp(val packagePrefix: String, val label: String)

internal object BankNotificationParser {
    private val knownApps = listOf(
        KnownFinanceApp("com.vcb", "Vietcombank"),
        KnownFinanceApp("vn.com.techcombank", "Techcombank"),
        KnownFinanceApp("com.mbmobile", "MB Bank"),
        KnownFinanceApp("com.vnpay.bidv", "BIDV"),
        KnownFinanceApp("com.vietinbank.ipay", "VietinBank"),
        KnownFinanceApp("mobile.acb.com.vn", "ACB"),
        KnownFinanceApp("com.tpb.mb", "TPBank"),
        KnownFinanceApp("vn.tpb.mb.gprsandroid", "TPBank"),
        KnownFinanceApp("com.vnpay.vpbankonline", "VPBank"),
        KnownFinanceApp("vn.com.vpbank", "VPBank"),
        KnownFinanceApp("vn.com.sacombank", "Sacombank"),
        KnownFinanceApp("com.sacombank", "Sacombank"),
        KnownFinanceApp("com.vib.myvib", "VIB"),
        KnownFinanceApp("com.vnpay.agribank", "Agribank"),
        KnownFinanceApp("com.vnpay.hdbank", "HDBank"),
        KnownFinanceApp("vn.com.ocb", "OCB"),
        KnownFinanceApp("vn.com.msb", "MSB"),
        KnownFinanceApp("com.vnpay.seabank", "SeABank"),
        KnownFinanceApp("com.vnpay.eximbank", "Eximbank"),
        KnownFinanceApp("com.vnpay.shb", "SHB"),
        KnownFinanceApp("com.vnpay.abbank", "ABBank"),
        KnownFinanceApp("com.vnpay.namabank", "Nam A Bank"),
        KnownFinanceApp("io.lifestyle.plus", "Timo"),
        KnownFinanceApp("xyz.be.cake", "Cake"),
        KnownFinanceApp("com.liobank", "Liobank"),
        KnownFinanceApp("com.mservice.momotransfer", "MoMo"),
        KnownFinanceApp("vn.com.vng.zalopay", "ZaloPay"),
        KnownFinanceApp("com.beeasy.toppay", "ShopeePay"),
        KnownFinanceApp("com.airpay.vn", "ShopeePay"),
        KnownFinanceApp("com.bplus.vtpay", "Viettel Money"),
        KnownFinanceApp("vn.vnpay.ewallet", "VNPAY")
    )

    private val securityTerms = listOf(
        "otp", "ma xac thuc", "ma xac nhan", "smart otp", "dang nhap",
        "mat khau", "ma pin", "kich hoat"
    )

    private val promoAndFailureTerms = listOf(
        "khuyen mai", "uu dai", "voucher", "hoan xu", "quang cao",
        "mo the", "vay tieu dung", "lai suat", "san deal", "tich diem",
        "khong thanh cong", "that bai", "bi tu choi", "da huy",
        "khong du so du", "so du khong du", "failed", "declined",
        "cancelled", "canceled", "unsuccessful", "rejected"
    )

    private val strongIncomeHints = listOf(
        "nhan duoc", "vua nhan", "da nhan", "nhan tien", "nhan li xi", "nhan qua",
        "nhan chuyen khoan", "nhan chuyen tien", "tien ve", "duoc cong",
        "cong vao tai khoan", "hoan tien", "hoan tra", "nap tien thanh cong",
        "nap vao vi", "bien dong +", "thay doi tang", "bien dong tang", "tang so du",
        "credited", "received", "refund", "cashback"
    )

    private val mediumIncomeHints = listOf(
        "chuyen den tai khoan", "gd chuyen den", "giao dich chuyen den",
        "tien chuyen den", "lai tien gui", "co tuc", "tra lai"
    )

    private val strongExpenseHints = listOf(
        "ban da chuyen", "ban vua chuyen", "ban da thanh toan", "ban vua thanh toan",
        "thanh toan thanh cong", "chuyen tien thanh cong", "chuyen khoan thanh cong",
        "giao dich the", "rut tien", "bi tru", "da tru", "tru tien", "khau tru",
        "thu phi", "thay doi giam", "bien dong giam", "bien dong -", "giam so du",
        "debited", "payment", "purchase", "withdrawal"
    )

    private val mediumExpenseHints = listOf(
        "thanh toan", "chi tieu", "mua hang", "chuyen di", "chuyen cho",
        "da chuyen", "vua chuyen", "quet ma", "paid"
    )

    private val plusVerbRegex = Regex("\\b(?:tang|(?<!thanh\\s)cong)\\s+(?:them\\s+)?[0-9]")
    private val minusVerbRegex = Regex("\\b(?:giam|tru)\\s+[0-9]")

    // Strip only static remaining-balance clauses (unsigned value), never delta statements like "Số dư TK ... thay đổi -50,000 VND".
    private val remainingBalanceRegex = Regex(
        "(?iu)(?:(?:so du|số dư)(?:\\s+(?:hien tai|hiện tại|kha dung|khả dụng|moi|mới|cuoi|cuối|tk|tai khoan|tài khoản))?(?:\\s+[0-9xX*]{4,20})?|(?:\\bsd\\b|balance)(?:\\s+(?:tk|hien tai|kha dung))?)\\s*(?:[:=]|la|là)?\\s*(?![+-])(?:[0-9]{1,3}(?:[.,][0-9]{3})+|[0-9]{1,12})(?:[.,]00)?\\s*(?:vnd|vnđ|đồng|dong|đ|₫)?(?![\\p{L}0-9])"
    )

    private val memoMarkerRegex = Regex(
        "(?iu)(?:^|[.|;\\n]\\s*|\\s+)(?:noi dung|nội dung|\\bnd\\b|\\bref\\b|mo ta|mô tả|dien giai|diễn giải|loi nhan|lời nhắn|loi chuc|lời chúc|voi loi chuc|với lời chúc|ghi chu|ghi chú)\\s*[:\\-]?\\s*(.+)$",
        setOf(RegexOption.DOT_MATCHES_ALL)
    )

    private val dateTokenRegex = Regex("(?<!\\d)\\d{1,4}[-/]\\d{1,2}[-/]\\d{2,4}(?!\\d)")
    private val timeTokenRegex = Regex("(?<!\\d)\\d{1,2}:\\d{2}(?::\\d{2})?(?!\\d)")
    private val accountOrRefRegex = Regex(
        "(?iu)\\b(?:tk|stk|tai khoan|tài khoản|so the|số thẻ|ma gd|mã gd|ft)\\s*[:#]?\\s*(?:(?:vcb|tcb|mb|bidv|acb|tpb|vib|vpb)\\s+)?[a-z0-9xX*]+(?:-[a-z0-9xX*]+)*"
    )

    private val signedCurrencyRegex = Regex(
        "(?iu)(?<![\\p{L}0-9/\\-])([+-])\\s*([0-9]{1,3}(?:[.,][0-9]{3})+|[0-9]{4,12})(?:[.,]00)?\\s*(?:vnd|vnđ|đồng|dong|đ|₫)(?![\\p{L}0-9])"
    )
    private val signedGroupedRegex = Regex(
        "(?iu)(?<![\\p{L}0-9/\\-])([+-])\\s*([0-9]{1,3}(?:[.,][0-9]{3})+)(?:[.,]00)?(?![\\p{L}0-9.,])"
    )
    private val signedLabeledRegex = Regex(
        "(?iu)(?:gd|giao\\s*dich|giao\\s*dịch|ps|phat\\s*sinh|phát\\s*sinh|thay\\s*doi|thay\\s*đổi|bien\\s*dong|biến\\s*động|so\\s*tien|số\\s*tiền)\\s*[:=]?\\s*([+-])\\s*([0-9]{4,12})(?:[.,]00)?(?![\\p{L}0-9])"
    )
    private val currencyAmountRegex = Regex(
        "(?iu)(?<![\\p{L}0-9/\\-])([0-9]{1,3}(?:[.,][0-9]{3})+|[0-9]{4,12})(?:[.,]00)?\\s*(?:vnd|vnđ|đồng|dong|đ|₫)(?![\\p{L}0-9])"
    )

    fun sourceLabel(packageName: String): String? {
        val lower = packageName.lowercase()
        return knownApps.firstOrNull { lower == it.packagePrefix || lower.startsWith("${it.packagePrefix}.") }?.label
    }

    fun parse(
        packageName: String,
        title: String?,
        body: String?,
        timestampMs: Long,
        categoryCatalog: CategoryCatalog = CategoryCatalog(),
        zone: ZoneId = ZoneId.systemDefault()
    ): PendingTransaction? {
        val source = sourceLabel(packageName) ?: return null
        val cleanTitle = title?.trim().orEmpty()
        val cleanBody = body?.trim().orEmpty()
        val full = listOf(cleanTitle, cleanBody).filter { it.isNotEmpty() }.joinToString(" · ")
        if (full.isBlank()) return null

        val foldedFull = foldVietnamese(full)
        if (securityTerms.any(foldedFull::contains)) return null

        val (coreBody, memoBody) = splitCoreAndMemo(cleanBody)
        val headerAndCore = listOf(cleanTitle, coreBody).filter { it.isNotEmpty() }.joinToString(" · ")
        val foldedTitle = foldVietnamese(cleanTitle)
        val foldedCore = foldVietnamese(coreBody)
        val foldedHeaderAndCore = foldVietnamese(headerAndCore)
        if (promoAndFailureTerms.any(foldedHeaderAndCore::contains)) return null

        val cleanedCore = remainingBalanceRegex.replace(coreBody, " ")
        val sanitizedCore = sanitizeForAmountScan(listOf(cleanTitle, cleanedCore).filter { it.isNotEmpty() }.joinToString(" · "))
        val cleanedFullBody = remainingBalanceRegex.replace(cleanBody, " ")
        val sanitizedFull = sanitizeForAmountScan(listOf(cleanTitle, cleanedFullBody).filter { it.isNotEmpty() }.joinToString(" · "))

        val (rawSign, amount) = extractAmount(sanitizedCore) ?: extractAmount(sanitizedFull) ?: return null
        val (type, highConfidence) = classifyDirection(rawSign, foldedTitle, foldedCore) ?: return null

        val extractedNote = extractNote(coreBody, memoBody, source)
        val category = if (type == EntryType.EXPENSE) {
            categoryCatalog.suggestCategory(extractedNote, EntryType.EXPENSE)
        } else {
            categoryCatalog.suggestCategory(extractedNote, EntryType.INCOME).ifBlank {
                categoryCatalog.categoriesFor(EntryType.INCOME).firstOrNull().orEmpty()
            }
        }
        val zoned = Instant.ofEpochMilli(timestampMs).atZone(zone)
        val day = zoned.toLocalDate().toEpochDay()
        val timeMinutes = extractTimeMinutesFromText(cleanBody) ?: zoned.toLocalTime().let { it.hour * 60 + it.minute }
        val minuteBucket = timestampMs / 60_000L
        val dedupKey = "$packageName|${type.name}|$amount|$minuteBucket|${foldVietnamese(extractedNote).take(24)}"

        return PendingTransaction(
            id = UUID.randomUUID().toString(),
            sourceApp = source,
            type = type,
            amount = amount,
            category = category,
            note = extractedNote,
            day = day,
            createdAtMs = timestampMs,
            dedupKey = dedupKey,
            timeMinutes = timeMinutes,
            highConfidence = highConfidence
        )
    }

    private fun splitCoreAndMemo(body: String): Pair<String, String> {
        val match = memoMarkerRegex.find(body) ?: return body to ""
        val core = body.substring(0, match.range.first).trim()
        val memo = match.groupValues[1].trim()
        return core to memo
    }

    private fun sanitizeForAmountScan(text: String): String {
        var cleaned = accountOrRefRegex.replace(text, " ")
        cleaned = dateTokenRegex.replace(cleaned, " ")
        cleaned = timeTokenRegex.replace(cleaned, " ")
        return cleaned
    }

    private fun extractAmount(text: String): Pair<String?, Long>? {
        val signedMatch = signedCurrencyRegex.find(text)
            ?: signedGroupedRegex.find(text)
            ?: signedLabeledRegex.find(text)
        if (signedMatch != null) {
            val sign = signedMatch.groupValues[1]
            val amount = signedMatch.groupValues[2].filter(Char::isDigit).toLongOrNull()
                ?.takeIf { it in 1_000L..MAX_AMOUNT }
            if (amount != null) return sign to amount
        }
        val currencyMatch = currencyAmountRegex.find(text) ?: return null
        val amount = currencyMatch.groupValues[1].filter(Char::isDigit).toLongOrNull()
            ?.takeIf { it in 1_000L..MAX_AMOUNT }
            ?: return null
        return null to amount
    }

    private fun classifyDirection(rawSign: String?, foldedTitle: String, foldedCore: String): Pair<EntryType, Boolean>? {
        if (rawSign == "+") return EntryType.INCOME to true
        if (rawSign == "-") return EntryType.EXPENSE to true

        var incomeScore = 0
        var expenseScore = 0

        for (hint in strongIncomeHints) {
            if (foldedTitle.contains(hint)) incomeScore += 2
            if (foldedCore.contains(hint)) incomeScore += 5
        }
        for (hint in mediumIncomeHints) {
            if (foldedTitle.contains(hint)) incomeScore += 2
            if (foldedCore.contains(hint)) incomeScore += 3
        }
        if (plusVerbRegex.containsMatchIn(foldedCore)) incomeScore += 5

        for (hint in strongExpenseHints) {
            if (foldedTitle.contains(hint)) expenseScore += 2
            if (foldedCore.contains(hint)) expenseScore += 5
        }
        for (hint in mediumExpenseHints) {
            if (foldedTitle.contains(hint)) expenseScore += 2
            if (foldedCore.contains(hint)) expenseScore += 3
        }
        if (minusVerbRegex.containsMatchIn(foldedCore)) expenseScore += 5

        return when {
            incomeScore == expenseScore -> null
            incomeScore > expenseScore -> EntryType.INCOME to (incomeScore - expenseScore >= 4)
            else -> EntryType.EXPENSE to (expenseScore - incomeScore >= 4)
        }
    }

    private fun extractNote(coreBody: String, memoBody: String, source: String): String {
        val raw = memoBody.ifBlank { coreBody }
        val cleaned = remainingBalanceRegex.replace(raw, " ")
            .replace(Regex("\\s+"), " ")
            .trim(' ', '.', ',', ';', '-', ':', '|')
        return if (cleaned.isBlank()) "Giao dịch $source" else "$source: $cleaned".take(100)
    }
}

internal object PendingTransactionStore {
    const val KEY_ENABLED = "auto_capture_notifications"
    const val KEY_AUTO_SAVE = "auto_capture_auto_save"
    const val KEY_QUEUE = "pending_bank_transactions_json"
    private const val KEY_RECENT_DEDUP = "pending_bank_dedup_keys_json"
    private const val MAX_ITEMS = 30

    fun isEnabled(preferences: SharedPreferences): Boolean =
        preferences.getBoolean(KEY_ENABLED, false)

    fun setEnabled(preferences: SharedPreferences, enabled: Boolean) {
        preferences.edit().putBoolean(KEY_ENABLED, enabled).apply()
    }

    fun isAutoSaveEnabled(preferences: SharedPreferences): Boolean =
        preferences.getBoolean(KEY_AUTO_SAVE, false)

    fun setAutoSaveEnabled(preferences: SharedPreferences, enabled: Boolean) {
        preferences.edit().putBoolean(KEY_AUTO_SAVE, enabled).apply()
    }

    fun markSeenIfNew(preferences: SharedPreferences, dedupKey: String): Boolean = synchronized(this) {
        val current = loadDedupKeys(preferences)
        val (updated, added) = appendDedupKey(current, dedupKey)
        if (!added) return false
        preferences.edit().putString(KEY_RECENT_DEDUP, JSONArray(updated).toString()).apply()
        true
    }

    private fun loadDedupKeys(preferences: SharedPreferences): List<String> {
        val raw = preferences.getString(KEY_RECENT_DEDUP, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    array.optString(i).takeIf { it.isNotBlank() }?.let(::add)
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun load(preferences: SharedPreferences): List<PendingTransaction> {
        val raw = preferences.getString(KEY_QUEUE, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val type = runCatching { EntryType.valueOf(obj.optString("type")) }.getOrNull() ?: continue
                    val amount = obj.optLong("amount", 0L)
                    if (amount !in 1..MAX_AMOUNT) continue
                    val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val note = obj.optString("note", "")
                    val createdAtMs = obj.optLong("createdAtMs", 0L)
                    val storedTime = obj.optInt("timeMinutes", -1).takeIf { it in 0..1439 }
                    val resolvedTime = storedTime
                        ?: extractTimeMinutesFromText(note)
                        ?: createdAtMs.takeIf { it > 0L }?.let {
                            Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalTime().let { t -> t.hour * 60 + t.minute }
                        }
                        ?: -1
                    add(
                        PendingTransaction(
                            id = id,
                            sourceApp = obj.optString("sourceApp", "Ngân hàng"),
                            type = type,
                            amount = amount,
                            category = obj.optString("category", ""),
                            note = note,
                            day = obj.optLong("day", LocalDate.now().toEpochDay()),
                            createdAtMs = createdAtMs,
                            dedupKey = obj.optString("dedupKey", id),
                            timeMinutes = resolvedTime,
                            highConfidence = obj.optBoolean("highConfidence", true)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun enqueue(preferences: SharedPreferences, item: PendingTransaction): Boolean = synchronized(this) {
        val current = load(preferences)
        if (current.any { it.dedupKey == item.dedupKey }) return false
        val updated = (listOf(item) + current).take(MAX_ITEMS)
        save(preferences, updated)
        true
    }

    fun toggleType(preferences: SharedPreferences, id: String, catalog: CategoryCatalog): List<PendingTransaction> =
        synchronized(this) {
            val updated = load(preferences).map { item ->
                if (item.id != id) item
                else {
                    val nextType = if (item.type == EntryType.INCOME) EntryType.EXPENSE else EntryType.INCOME
                    val nextCategory = catalog.suggestCategory(item.note, nextType).ifBlank {
                        catalog.categoriesFor(nextType).firstOrNull().orEmpty()
                    }
                    item.copy(type = nextType, category = nextCategory, highConfidence = true)
                }
            }
            save(preferences, updated)
            updated
        }

    fun remove(preferences: SharedPreferences, id: String): List<PendingTransaction> = synchronized(this) {
        val updated = load(preferences).filterNot { it.id == id }
        save(preferences, updated)
        updated
    }

    fun clear(preferences: SharedPreferences) {
        save(preferences, emptyList())
    }

    private fun save(preferences: SharedPreferences, items: List<PendingTransaction>) {
        val array = JSONArray(items.map { item ->
            JSONObject()
                .put("id", item.id)
                .put("sourceApp", item.sourceApp)
                .put("type", item.type.name)
                .put("amount", item.amount)
                .put("category", item.category)
                .put("note", item.note)
                .put("day", item.day)
                .put("createdAtMs", item.createdAtMs)
                .put("dedupKey", item.dedupKey)
                .put("timeMinutes", item.timeMinutes)
                .put("highConfidence", item.highConfidence)
        })
        preferences.edit().putString(KEY_QUEUE, array.toString()).apply()
    }
}
