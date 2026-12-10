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
    val timeMinutes: Int = -1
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
        KnownFinanceApp("com.vnpay.vpbankonline", "VPBank"),
        KnownFinanceApp("vn.com.sacombank", "Sacombank"),
        KnownFinanceApp("com.sacombank", "Sacombank"),
        KnownFinanceApp("com.vib.myvib", "VIB"),
        KnownFinanceApp("com.vnpay.agribank", "Agribank"),
        KnownFinanceApp("com.vnpay.hdbank", "HDBank"),
        KnownFinanceApp("vn.com.ocb", "OCB"),
        KnownFinanceApp("vn.com.msb", "MSB"),
        KnownFinanceApp("io.lifestyle.plus", "Timo"),
        KnownFinanceApp("xyz.be.cake", "Cake"),
        KnownFinanceApp("com.mservice.momotransfer", "MoMo"),
        KnownFinanceApp("vn.com.vng.zalopay", "ZaloPay"),
        KnownFinanceApp("com.beeasy.toppay", "ShopeePay"),
        KnownFinanceApp("com.airpay.vn", "ShopeePay"),
        KnownFinanceApp("com.bplus.vtpay", "Viettel Money"),
        KnownFinanceApp("vn.vnpay.ewallet", "VNPAY")
    )

    private val ignoredTerms = listOf(
        "otp", "ma xac thuc", "ma xac nhan", "smart otp", "khuyen mai", "uu dai",
        "voucher", "hoan xu", "dang nhap", "mat khau", "cap nhat", "quang cao",
        "mo the", "vay tieu dung", "lai suat"
    )

    private val incomeHints = listOf(
        "nhan duoc", "chuyen den", "tang ", "bien dong +", "cong ", "nap tien thanh cong",
        "hoan tien", "tien ve", "duoc cong", "credited"
    )

    private val expenseHints = listOf(
        "thanh toan", "chuyen tien", "giam ", "bien dong -", "tru ", "chi tieu",
        "mua hang", "rut tien", "ban da chuyen", "giao dich the", "da thanh toan", "debited"
    )

    private val balanceSegment = Regex("(?iu)(?:so du|số dư|\\bsd\\b|balance)[^.\\n;]*[0-9][^.\\n;]*")
    private val signedAmountRegex = Regex("(?iu)([+-])\\s*([0-9]{1,3}(?:[.,][0-9]{3})+|[0-9]{4,12})\\s*(?:vnd|vnđ|đồng|dong|đ|₫)?(?![\\p{L}0-9])")
    private val currencyAmountRegex = Regex("(?iu)([0-9]{1,3}(?:[.,][0-9]{3})+|[0-9]{4,12})\\s*(?:vnd|vnđ|đồng|dong|đ|₫)(?![\\p{L}])")
    private val noteMarkerRegex = Regex("(?iu)(?:noi dung|nội dung|nd|ref|mo ta|mô tả|tai|tại)\\s*[:\\-]?\\s*([^\\n]+)")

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
        if (ignoredTerms.any(foldedFull::contains)) return null

        // Strip balance clauses only from the notification body so titles like "Biến động số dư" remain intact.
        val cleanedBody = balanceSegment.replace(cleanBody, " ")
        val withoutBalance = listOf(cleanTitle, cleanedBody).filter { it.isNotEmpty() }.joinToString(" · ")

        val signedMatch = signedAmountRegex.find(withoutBalance)
        val currencyMatch = currencyAmountRegex.find(withoutBalance)
        val rawSign = signedMatch?.groupValues?.get(1)
        val rawDigits = (signedMatch?.groupValues?.get(2) ?: currencyMatch?.groupValues?.get(1))
            ?.filter(Char::isDigit)
            ?: return null
        val amount = rawDigits.toLongOrNull()?.takeIf { it in 1_000L..MAX_AMOUNT } ?: return null

        val type = when {
            rawSign == "+" -> EntryType.INCOME
            rawSign == "-" -> EntryType.EXPENSE
            incomeHints.any(foldedFull::contains) && !expenseHints.any(foldedFull::contains) -> EntryType.INCOME
            expenseHints.any(foldedFull::contains) -> EntryType.EXPENSE
            else -> return null
        }

        val extractedNote = extractNote(cleanBody, source)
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
            timeMinutes = timeMinutes
        )
    }

    private fun extractNote(body: String, source: String): String {
        val cleaned = balanceSegment.replace(body, " ").trim()
        val marker = noteMarkerRegex.find(cleaned)?.groupValues?.get(1)?.trim()
        val candidate = (marker ?: cleaned)
            .replace(Regex("\\s+"), " ")
            .trim(' ', '.', ',', ';', '-', ':')
        return if (candidate.isBlank()) "Giao dịch $source" else "$source: $candidate".take(100)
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
                            timeMinutes = resolvedTime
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

    fun remove(preferences: SharedPreferences, id: String): List<PendingTransaction> {
        val updated = load(preferences).filterNot { it.id == id }
        save(preferences, updated)
        return updated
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
        })
        preferences.edit().putString(KEY_QUEUE, array.toString()).apply()
    }
}
