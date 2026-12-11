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
    val highConfidence: Boolean = true,
    val remainingBalance: Long? = null,
    val accountKey: String? = null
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
internal data class SupportedBankGroup(val title: String, val names: List<String>)

internal object BankNotificationParser {
    private val domesticBankApps = listOf(
        KnownFinanceApp("com.vcb", "Vietcombank"),
        KnownFinanceApp("vn.com.techcombank", "Techcombank"),
        KnownFinanceApp("com.mbmobile", "MB Bank"),
        KnownFinanceApp("com.vnpay.bidv", "BIDV"),
        KnownFinanceApp("com.vietinbank.ipay", "VietinBank"),
        KnownFinanceApp("com.vnpay.agribank", "Agribank"),
        KnownFinanceApp("com.vnpay.agribankplus", "Agribank"),
        KnownFinanceApp("mobile.acb.com.vn", "ACB"),
        KnownFinanceApp("com.vpb.neo", "VPBank"),
        KnownFinanceApp("com.vnpay.vpbankonline", "VPBank"),
        KnownFinanceApp("vn.com.vpbank", "VPBank"),
        KnownFinanceApp("com.tpb.mb", "TPBank"),
        KnownFinanceApp("vn.tpb.mb.gprsandroid", "TPBank"),
        KnownFinanceApp("com.tpb", "TPBank"),
        KnownFinanceApp("com.sacombank", "Sacombank"),
        KnownFinanceApp("vn.com.sacombank", "Sacombank"),
        KnownFinanceApp("com.vib.myvib", "VIB"),
        KnownFinanceApp("com.vn.vib.mobileapp", "VIB"),
        KnownFinanceApp("com.vnpay.hdbank", "HDBank"),
        KnownFinanceApp("com.hdbank", "HDBank"),
        KnownFinanceApp("com.vnpay.shb", "SHB"),
        KnownFinanceApp("vn.shb", "SHB"),
        KnownFinanceApp("com.lpbank", "LPBank"),
        KnownFinanceApp("com.lpb.lienviet24h", "LPBank"),
        KnownFinanceApp("com.vnpay.lpbank", "LPBank"),
        KnownFinanceApp("msb.com.mbank", "MSB"),
        KnownFinanceApp("vn.com.msb", "MSB"),
        KnownFinanceApp("com.ocb.omni", "OCB"),
        KnownFinanceApp("vn.com.ocb", "OCB"),
        KnownFinanceApp("com.vnpay.seabank", "SeABank"),
        KnownFinanceApp("vn.com.seabank", "SeABank"),
        KnownFinanceApp("com.vnpay.eximbank", "Eximbank"),
        KnownFinanceApp("com.eximbank", "Eximbank"),
        KnownFinanceApp("com.vnpay.namabank", "Nam A Bank"),
        KnownFinanceApp("com.namabank", "Nam A Bank"),
        KnownFinanceApp("com.vnpay.abbank", "ABBank"),
        KnownFinanceApp("com.abbank", "ABBank"),
        KnownFinanceApp("com.pvcombank", "PVcomBank"),
        KnownFinanceApp("vn.com.pvcombank", "PVcomBank"),
        KnownFinanceApp("com.vnpay.pvcombank", "PVcomBank"),
        KnownFinanceApp("com.bvbank", "BVBank"),
        KnownFinanceApp("vn.bvbank", "BVBank"),
        KnownFinanceApp("vn.com.vietcapitalbank", "BVBank"),
        KnownFinanceApp("com.vnpay.vietcapitalbank", "BVBank"),
        KnownFinanceApp("com.vnpay.bacabank", "Bắc Á Bank"),
        KnownFinanceApp("com.bacabank", "Bắc Á Bank"),
        KnownFinanceApp("com.kienlongbank", "KienlongBank"),
        KnownFinanceApp("com.vnpay.kienlongbank", "KienlongBank"),
        KnownFinanceApp("com.ncb.izimobile", "NCB"),
        KnownFinanceApp("com.vnpay.ncb", "NCB"),
        KnownFinanceApp("com.vnpay.vietbank", "VietBank"),
        KnownFinanceApp("com.vietbank", "VietBank"),
        KnownFinanceApp("com.vnpay.vietabank", "VietABank"),
        KnownFinanceApp("com.vietabank", "VietABank"),
        KnownFinanceApp("com.vnpay.pgbank", "PGBank"),
        KnownFinanceApp("com.pgbank", "PGBank"),
        KnownFinanceApp("com.vnpay.saigonbank", "Saigonbank"),
        KnownFinanceApp("com.saigonbank", "Saigonbank"),
        KnownFinanceApp("com.vnpay.baovietbank", "BaoViet Bank"),
        KnownFinanceApp("com.baovietbank", "BaoViet Bank"),
        KnownFinanceApp("com.vnpay.gpbank", "GPBank"),
        KnownFinanceApp("com.vnpay.oceanbank", "OceanBank / MBV"),
        KnownFinanceApp("com.mbv", "OceanBank / MBV"),
        KnownFinanceApp("com.vnpay.cbbank", "CBBank / VCBNeo"),
        KnownFinanceApp("com.vcbneo", "CBBank / VCBNeo"),
        KnownFinanceApp("com.vnpay.coopbank", "Co-opBank"),
        KnownFinanceApp("com.vnpay.vrb", "VRB"),
        KnownFinanceApp("com.vnpay.ivb", "Indovina Bank"),
        KnownFinanceApp("com.pbvn", "Public Bank"),
        KnownFinanceApp("com.vnpay.publicbank", "Public Bank")
    )

    private val digitalBankApps = listOf(
        KnownFinanceApp("io.lifestyle.plus", "Timo"),
        KnownFinanceApp("vn.timo", "Timo"),
        KnownFinanceApp("xyz.be.cake", "Cake by VPBank"),
        KnownFinanceApp("com.liobank", "Liobank"),
        KnownFinanceApp("vn.tnex", "TNEX"),
        KnownFinanceApp("com.tnex", "TNEX"),
        KnownFinanceApp("com.umee", "UMEE"),
        KnownFinanceApp("com.vikki", "Vikki")
    )

    private val foreignBankApps = listOf(
        KnownFinanceApp("com.shinhan.vn", "Shinhan Bank"),
        KnownFinanceApp("com.shinhan", "Shinhan Bank"),
        KnownFinanceApp("vn.com.woori", "Woori Bank"),
        KnownFinanceApp("com.woori", "Woori Bank"),
        KnownFinanceApp("com.hsbc", "HSBC"),
        KnownFinanceApp("vn.hsbc", "HSBC"),
        KnownFinanceApp("com.scb", "Standard Chartered"),
        KnownFinanceApp("com.standardchartered", "Standard Chartered"),
        KnownFinanceApp("com.uob", "UOB TMRW"),
        KnownFinanceApp("com.cimb", "CIMB"),
        KnownFinanceApp("vn.cimb", "CIMB"),
        KnownFinanceApp("com.hlb", "Hong Leong Bank")
    )

    private val walletApps = listOf(
        KnownFinanceApp("com.mservice.momotransfer", "MoMo"),
        KnownFinanceApp("vn.com.vng.zalopay", "ZaloPay"),
        KnownFinanceApp("com.beeasy.toppay", "ShopeePay"),
        KnownFinanceApp("com.airpay.vn", "ShopeePay"),
        KnownFinanceApp("com.bplus.vtpay", "Viettel Money"),
        KnownFinanceApp("com.vnpt.vnptpay", "VNPT Money"),
        KnownFinanceApp("vn.vnpt.vnptpay", "VNPT Money"),
        KnownFinanceApp("vn.vnpay.ewallet", "VNPAY"),
        KnownFinanceApp("com.vnpay.ewallet", "VNPAY"),
        KnownFinanceApp("vn.payoo", "Payoo"),
        KnownFinanceApp("com.appota.pay", "AppotaPay"),
        KnownFinanceApp("vn.fpt.foxpay", "Foxpay"),
        KnownFinanceApp("com.google.android.apps.walletnfcrel", "Google Wallet"),
        KnownFinanceApp("com.samsung.android.spay", "Samsung Wallet")
    )

    private val knownApps = domesticBankApps + digitalBankApps + foreignBankApps + walletApps

    private val smsPackagePrefixes = listOf(
        "com.google.android.apps.messaging",
        "com.samsung.android.messaging",
        "com.android.mms",
        "com.coloros.mms",
        "com.oplus.mms",
        "com.vivo.message",
        "com.miui.mms",
        "com.sonyericsson.conversations",
        "com.oneplus.mms"
    )

    private val smsSenderAliases: Map<String, String> = buildMap {
        fun add(label: String, vararg keys: String) {
            keys.forEach { put(it, label) }
        }
        add("Vietcombank", "vcb", "vietcombank", "vcbdigibank")
        add("Techcombank", "tcb", "techcombank")
        add("MB Bank", "mbbank", "mb", "quandoi")
        add("BIDV", "bidv")
        add("VietinBank", "vietinbank", "ctg")
        add("Agribank", "agribank")
        add("ACB", "acb")
        add("VPBank", "vpbank", "vpb", "vpbankneo")
        add("TPBank", "tpbank", "tpb")
        add("Sacombank", "sacombank", "stb")
        add("VIB", "vib")
        add("HDBank", "hdbank", "hdb")
        add("SHB", "shb")
        add("LPBank", "lpbank", "lpb", "lienvietpostbank")
        add("MSB", "msb", "maritimebank")
        add("OCB", "ocb")
        add("SeABank", "seabank")
        add("Eximbank", "eximbank", "eib")
        add("Nam A Bank", "namabank", "nab")
        add("ABBank", "abbank", "abb")
        add("PVcomBank", "pvcombank")
        add("BVBank", "bvbank", "vietcapitalbank", "banviet")
        add("Bắc Á Bank", "bacabank", "bab")
        add("KienlongBank", "kienlongbank", "klb")
        add("NCB", "ncb")
        add("VietBank", "vietbank")
        add("VietABank", "vietabank", "vab")
        add("PGBank", "pgbank")
        add("Saigonbank", "saigonbank", "sgb")
        add("BaoViet Bank", "baovietbank", "bvb")
        add("GPBank", "gpbank")
        add("OceanBank / MBV", "oceanbank", "mbv")
        add("CBBank / VCBNeo", "cbbank", "vcbneo")
        add("Co-opBank", "coopbank")
        add("VRB", "vrb")
        add("Indovina Bank", "indovina", "ivb")
        add("Public Bank", "publicbank", "pbvn")
        add("Timo", "timo")
        add("Cake by VPBank", "cake")
        add("Liobank", "liobank")
        add("TNEX", "tnex")
        add("UMEE", "umee")
        add("Vikki", "vikki")
        add("Shinhan Bank", "shinhan", "shinhanbank")
        add("Woori Bank", "woori", "wooribank")
        add("HSBC", "hsbc")
        add("Standard Chartered", "scb", "standardchartered")
        add("UOB", "uob", "uobtmrw")
        add("CIMB", "cimb")
        add("Hong Leong Bank", "hongleong", "hlb")
        add("MoMo", "momo")
        add("ZaloPay", "zalopay")
        add("Viettel Money", "viettelmoney", "viettelpay")
        add("VNPT Money", "vnptmoney", "vnptpay")
    }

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
        "ghi co", "phat sinh co", "ps co", "gd co", "nhan luong", "tra luong",
        "nhan lai", "lai suat nhap goc", "tien lai", "huy giao dich hoan tien",
        "duoc chuyen", "co tien ve", "deposit", "incoming transfer", "credit transaction",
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
        "ghi no", "phat sinh no", "ps no", "gd no", "trich no",
        "nap dien thoai", "nap the", "nap data", "mua ma the",
        "thanh toan hoa don", "thanh toan du no", "thanh toan the", "tra gop",
        "phi thuong nien", "phi quan ly", "phi sms", "phi dich vu",
        "rut tien ve ngan hang", "chuyen khoan ra", "outgoing transfer",
        "debit transaction", "card transaction", "you have spent", "you paid",
        "you transferred", "atm withdrawal", "fee charged", "spent",
        "debited", "payment", "purchase", "withdrawal"
    )

    private val mediumExpenseHints = listOf(
        "thanh toan", "chi tieu", "mua hang", "chuyen di", "chuyen cho",
        "da chuyen", "vua chuyen", "quet ma", "paid"
    )

    private val mobileTopUpTerms = listOf(
        "nap dien thoai", "nap the", "nap data", "nap game", "nap tien dien thoai"
    )

    private val plusVerbRegex = Regex("\\b(?:tang|(?<!thanh\\s)cong)\\s+(?:them\\s+)?[0-9]")
    private val minusVerbRegex = Regex("\\b(?:giam|tru)\\s+[0-9]")
    private val creditCodeRegex = Regex("\\b(?:cr|co)\\s*[:=]?\\s*(?:vnd|vnđ|đ|₫|[0-9]{1,3}(?:[.,][0-9]{3})+|[0-9]{4,12})|\\(\\s*cr\\s*\\)|\\bps\\s*co\\b")
    private val debitCodeRegex = Regex("\\b(?:dr)\\s*[:=]?\\s*(?:vnd|vnđ|đ|₫|[0-9]{1,3}(?:[.,][0-9]{3})+|[0-9]{4,12})|\\(\\s*dr\\s*\\)|\\bps\\s*no\\b")
    private val fromSenderRegex = Regex("(?:[0-9]|vnd|d)\\s+tu\\s+(?!(?:tai khoan|tk|vi|the|ngan hang)\\b)[a-z]")
    private val atMerchantRegex = Regex("(?:[0-9]|vnd|d)\\s+(?:tai|at)\\s+[a-z0-9]")
    private val toRecipientRegex = Regex("\\bchuyen\\b.{0,40}\\bden\\s+(?!(?:tai khoan cua ban|tk cua ban)\\b)[a-z0-9]")

    // Strip only static remaining-balance clauses (unsigned value), never delta statements like "Số dư TK ... thay đổi -50,000 VND".
    private val remainingBalanceRegex = Regex(
        "(?iu)(?:(?:so du|số dư)(?:\\s+(?:hien tai|hiện tại|kha dung|khả dụng|moi|mới|cuoi|cuối|tk|tai khoan|tài khoản))?(?:\\s+[0-9xX*]{4,20})?|(?:\\bsd\\b|balance)(?:\\s+(?:tk|hien tai|kha dung|hiện tại|khả dụng))?)\\s*(?:[:=]|la|là)?\\s*(?![+-])(?:(?:vnd|vnđ|₫)\\s*)?([0-9]{1,3}(?:[.,][0-9]{3})+|[0-9]{1,12})(?:[.,]00)?\\s*(?:vnd|vnđ|đồng|dong|đ|₫)?(?![\\p{L}0-9])"
    )

    private val memoMarkerRegex = Regex(
        "(?iu)(?:^|[.|;\\n]\\s*|\\s+)(?:noi dung|nội dung|\\bnd\\b|\\bref\\b|mo ta|mô tả|dien giai|diễn giải|loi nhan|lời nhắn|loi chuc|lời chúc|voi loi chuc|với lời chúc|ghi chu|ghi chú)\\s*[:\\-]?\\s*(.+)$",
        setOf(RegexOption.DOT_MATCHES_ALL)
    )

    private val dateTokenRegex = Regex("(?<!\\d)\\d{1,4}[-/]\\d{1,2}[-/]\\d{2,4}(?!\\d)")
    private val timeTokenRegex = Regex("(?<!\\d)\\d{1,2}:\\d{2}(?::\\d{2})?(?!\\d)")
    private val accountOrRefRegex = Regex(
        "(?iu)\\b(?:tk|stk|tai khoan|tài khoản|so the|số thẻ|ma gd|mã gd|ft|account)\\s*[:#]?\\s*(?:(?:vcb|tcb|mb|bidv|acb|tpb|vib|vpb|shb|ocb|msb)\\s+)?([a-z0-9xX*]+(?:-[a-z0-9xX*]+)*)"
    )

    private val signedCurrencyRegex = Regex(
        "(?iu)(?<![\\p{L}0-9/\\-])([+-])\\s*([0-9]{1,3}(?:[.,][0-9]{3})+|[0-9]{4,12})(?:[.,]00)?\\s*(?:vnd|vnđ|đồng|dong|đ|₫)(?![\\p{L}0-9])"
    )
    private val signedPrefixCurrencyRegex = Regex(
        "(?iu)(?<![\\p{L}0-9/\\-])([+-])\\s*(?:vnd|vnđ|đ|₫)\\s*([0-9]{1,3}(?:[.,][0-9]{3})+|[0-9]{4,12})(?:[.,]00)?(?![\\p{L}0-9])"
    )
    private val signedGroupedRegex = Regex(
        "(?iu)(?<![\\p{L}0-9/\\-])([+-])\\s*([0-9]{1,3}(?:[.,][0-9]{3})+)(?:[.,]00)?(?![\\p{L}0-9.,])"
    )
    private val signedLabeledRegex = Regex(
        "(?iu)(?:gd|giao\\s*dich|giao\\s*dịch|ps|phat\\s*sinh|phát\\s*sinh|thay\\s*doi|thay\\s*đổi|bien\\s*dong|biến\\s*động|so\\s*tien|số\\s*tiền)\\s*[:=]?\\s*([+-])\\s*([0-9]{4,12})(?:[.,]00)?(?![\\p{L}0-9])"
    )
    private val trailingSignCurrencyRegex = Regex(
        "(?iu)(?<![\\p{L}0-9/\\-])([0-9]{1,3}(?:[.,][0-9]{3})+|[0-9]{4,12})(?:[.,]00)?\\s*(?:vnd|vnđ|đồng|dong|đ|₫)\\s*\\(\\s*([+-])\\s*\\)"
    )
    private val parenCurrencyRegex = Regex(
        "(?iu)\\(\\s*([0-9]{1,3}(?:[.,][0-9]{3})+|[0-9]{4,12})(?:[.,]00)?\\s*(?:vnd|vnđ|đồng|dong|đ|₫)\\s*\\)"
    )
    private val currencyAmountRegex = Regex(
        "(?iu)(?<![\\p{L}0-9/\\-])([0-9]{1,3}(?:[.,][0-9]{3})+|[0-9]{4,12})(?:[.,]00)?\\s*(?:vnd|vnđ|đồng|dong|đ|₫)(?![\\p{L}0-9])"
    )
    private val prefixCurrencyAmountRegex = Regex(
        "(?iu)(?<![\\p{L}0-9/\\-])(?:vnd|vnđ|₫)\\s*([0-9]{1,3}(?:[.,][0-9]{3})+|[0-9]{4,12})(?:[.,]00)?(?![\\p{L}0-9])"
    )

    fun sourceLabel(packageName: String): String? {
        val lower = packageName.lowercase()
        return knownApps.firstOrNull { lower == it.packagePrefix || lower.startsWith("${it.packagePrefix}.") }?.label
    }

    fun isSmsPackage(packageName: String): Boolean {
        val lower = packageName.lowercase()
        return smsPackagePrefixes.any { lower == it || lower.startsWith("$it.") }
    }

    fun resolveSource(packageName: String, title: String?): String? {
        sourceLabel(packageName)?.let { return it }
        if (!isSmsPackage(packageName) || title.isNullOrBlank()) return null
        val normalized = foldVietnamese(title).replace(Regex("[^a-z0-9]"), "")
        val matchedBank = smsSenderAliases[normalized] ?: return null
        return "$matchedBank (SMS)"
    }

    fun balanceKey(packageName: String, title: String?, body: String?): String? {
        val baseSource = resolveSource(packageName, title)?.removeSuffix(" (SMS)") ?: return null
        val normalizedBody = normalizeSigns(body.orEmpty())
        val rawAccount = accountOrRefRegex.findAll(normalizedBody)
            .map { it.groupValues[1].lowercase().replace(Regex("[^a-z0-9]"), "") }
            .firstOrNull { it.length >= 4 }
        val suffix = rawAccount?.takeLast(4) ?: "default"
        return "$baseSource|$suffix"
    }

    fun supportedGroups(): List<SupportedBankGroup> = listOf(
        SupportedBankGroup("Ngân hàng trong nước (${domesticBankApps.map { it.label }.distinct().size})",
            domesticBankApps.map { it.label }.distinct()),
        SupportedBankGroup("Ngân hàng số (${digitalBankApps.map { it.label }.distinct().size})",
            digitalBankApps.map { it.label }.distinct()),
        SupportedBankGroup("Ngân hàng nước ngoài tại VN (${foreignBankApps.map { it.label }.distinct().size})",
            foreignBankApps.map { it.label }.distinct()),
        SupportedBankGroup("Ví điện tử & Thanh toán (${walletApps.map { it.label }.distinct().size})",
            walletApps.map { it.label }.distinct()),
        SupportedBankGroup("SMS Banking (theo tên người gửi Brandname)",
            listOf("Google Tin nhắn", "Samsung Messages", "Tin nhắn OPPO / Xiaomi / Vivo"))
    )

    fun supportedCount(): Int = knownApps.map { it.label }.distinct().size

    fun parse(
        packageName: String,
        title: String?,
        body: String?,
        timestampMs: Long,
        categoryCatalog: CategoryCatalog = CategoryCatalog(),
        zone: ZoneId = ZoneId.systemDefault(),
        previousBalance: Long? = null
    ): PendingTransaction? {
        val source = resolveSource(packageName, title) ?: return null
        val cleanTitle = normalizeSigns(title?.trim().orEmpty())
        val cleanBody = normalizeSigns(body?.trim().orEmpty())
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

        val remainingBalance = extractRemainingBalance(cleanBody)
        val accountKey = balanceKey(packageName, title, cleanBody)

        val cleanedCore = remainingBalanceRegex.replace(coreBody, " ")
        val sanitizedCore = sanitizeForAmountScan(listOf(cleanTitle, cleanedCore).filter { it.isNotEmpty() }.joinToString(" · "))
        val cleanedFullBody = remainingBalanceRegex.replace(cleanBody, " ")
        val sanitizedFull = sanitizeForAmountScan(listOf(cleanTitle, cleanedFullBody).filter { it.isNotEmpty() }.joinToString(" · "))

        val (rawSign, amount) = extractAmount(sanitizedCore) ?: extractAmount(sanitizedFull) ?: return null
        val (type, highConfidence) = classifyDirection(
            rawSign = rawSign,
            foldedTitle = foldedTitle,
            foldedCore = foldedCore,
            amount = amount,
            previousBalance = previousBalance,
            remainingBalance = remainingBalance
        ) ?: return null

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
            highConfidence = highConfidence,
            remainingBalance = remainingBalance,
            accountKey = accountKey
        )
    }

    private fun normalizeSigns(text: String): String = text
        .replace('\u2212', '-')
        .replace('\u2013', '-')
        .replace('\u2014', '-')
        .replace('\uFF0D', '-')
        .replace('\uFF0B', '+')

    private fun extractRemainingBalance(body: String): Long? = remainingBalanceRegex.findAll(body)
        .lastOrNull()
        ?.groupValues
        ?.getOrNull(1)
        ?.filter(Char::isDigit)
        ?.toLongOrNull()
        ?.takeIf { it in 0L..MAX_AMOUNT }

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
            ?: signedPrefixCurrencyRegex.find(text)
            ?: signedGroupedRegex.find(text)
            ?: signedLabeledRegex.find(text)
        if (signedMatch != null) {
            val sign = signedMatch.groupValues[1]
            val amount = signedMatch.groupValues[2].filter(Char::isDigit).toLongOrNull()
                ?.takeIf { it in 1_000L..MAX_AMOUNT }
            if (amount != null) return sign to amount
        }
        trailingSignCurrencyRegex.find(text)?.let { match ->
            val amount = match.groupValues[1].filter(Char::isDigit).toLongOrNull()
                ?.takeIf { it in 1_000L..MAX_AMOUNT }
            if (amount != null) return match.groupValues[2] to amount
        }
        parenCurrencyRegex.find(text)?.let { match ->
            val amount = match.groupValues[1].filter(Char::isDigit).toLongOrNull()
                ?.takeIf { it in 1_000L..MAX_AMOUNT }
            if (amount != null) return "-" to amount
        }
        val currencyMatch = currencyAmountRegex.find(text) ?: prefixCurrencyAmountRegex.find(text) ?: return null
        val amount = currencyMatch.groupValues[1].filter(Char::isDigit).toLongOrNull()
            ?.takeIf { it in 1_000L..MAX_AMOUNT }
            ?: return null
        return null to amount
    }

    private fun classifyDirection(
        rawSign: String?,
        foldedTitle: String,
        foldedCore: String,
        amount: Long,
        previousBalance: Long?,
        remainingBalance: Long?
    ): Pair<EntryType, Boolean>? {
        if (rawSign == "+") return EntryType.INCOME to true
        if (rawSign == "-") return EntryType.EXPENSE to true

        if (previousBalance != null && remainingBalance != null && previousBalance != remainingBalance) {
            val delta = remainingBalance - previousBalance
            if (delta == amount) return EntryType.INCOME to true
            if (delta == -amount) return EntryType.EXPENSE to true
        }

        var incomeScore = 0
        var expenseScore = 0
        val isTopUp = mobileTopUpTerms.any(foldedCore::contains)
        if (isTopUp) expenseScore += 5

        if (previousBalance != null && remainingBalance != null && previousBalance != remainingBalance) {
            val delta = remainingBalance - previousBalance
            if (delta < 0 && kotlin.math.abs((-delta) - amount) <= 100_000L) expenseScore += 8
            if (delta > 0 && kotlin.math.abs(delta - amount) <= 100_000L) incomeScore += 8
        }

        for (hint in strongIncomeHints) {
            if (isTopUp && (hint == "nap tien thanh cong" || hint == "nap vao vi")) continue
            if (foldedTitle.contains(hint)) incomeScore += 2
            if (foldedCore.contains(hint)) incomeScore += 5
        }
        for (hint in mediumIncomeHints) {
            if (foldedTitle.contains(hint)) incomeScore += 2
            if (foldedCore.contains(hint)) incomeScore += 3
        }
        if (plusVerbRegex.containsMatchIn(foldedCore)) incomeScore += 5
        if (creditCodeRegex.containsMatchIn(foldedCore)) incomeScore += 5

        for (hint in strongExpenseHints) {
            if (foldedTitle.contains(hint)) expenseScore += 2
            if (foldedCore.contains(hint)) expenseScore += 5
        }
        for (hint in mediumExpenseHints) {
            if (foldedTitle.contains(hint)) expenseScore += 2
            if (foldedCore.contains(hint)) expenseScore += 3
        }
        if (minusVerbRegex.containsMatchIn(foldedCore)) expenseScore += 5
        if (debitCodeRegex.containsMatchIn(foldedCore)) expenseScore += 5

        if (fromSenderRegex.containsMatchIn(foldedCore)) incomeScore += 3
        if (atMerchantRegex.containsMatchIn(foldedCore)) expenseScore += 3
        if (toRecipientRegex.containsMatchIn(foldedCore)) expenseScore += 3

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
    private const val KEY_LAST_BALANCES = "pending_bank_last_balances_json"
    private const val MAX_ITEMS = 30
    private const val MAX_BALANCES = 25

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

    fun lastBalance(preferences: SharedPreferences, accountKey: String): Long? = synchronized(this) {
        val raw = preferences.getString(KEY_LAST_BALANCES, null) ?: return null
        return try {
            val obj = JSONObject(raw)
            if (!obj.has(accountKey) || obj.isNull(accountKey)) null
            else obj.optLong(accountKey, -1L).takeIf { it in 0L..MAX_AMOUNT }
        } catch (_: Exception) {
            null
        }
    }

    fun saveLastBalance(preferences: SharedPreferences, accountKey: String, balance: Long) = synchronized(this) {
        if (balance !in 0L..MAX_AMOUNT) return
        val obj = try {
            preferences.getString(KEY_LAST_BALANCES, null)?.let(::JSONObject) ?: JSONObject()
        } catch (_: Exception) {
            JSONObject()
        }
        obj.put(accountKey, balance)
        val keys = obj.keys().asSequence().toList()
        if (keys.size > MAX_BALANCES) {
            keys.take(keys.size - MAX_BALANCES).forEach { key ->
                if (key != accountKey) obj.remove(key)
            }
        }
        preferences.edit().putString(KEY_LAST_BALANCES, obj.toString()).apply()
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
