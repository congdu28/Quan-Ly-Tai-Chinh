package com.congdu28.quanlytaichinh

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.StringWriter
import java.time.LocalDate
import java.time.ZoneId

class FinanceV20FeaturesTest {
    @Test fun privacyPreferencesMaskWalletAndSpendingIndependently() {
        val walletOnly = PrivacyPreferences(hideWalletBalances = true, hideSpendingAmounts = false)
        assertTrue(walletOnly.hideWalletBalances)
        assertFalse(walletOnly.hideSpendingAmounts)
        assertEquals("•••••• ₫", displayMoney(5_000_000L, walletOnly.hideWalletBalances))
        assertEquals(money(45_000L), displayMoney(45_000L, walletOnly.hideSpendingAmounts))

        val spendingOnly = PrivacyPreferences(hideWalletBalances = false, hideSpendingAmounts = true)
        assertEquals(money(5_000_000L), displayMoney(5_000_000L, spendingOnly.hideWalletBalances))
        assertEquals("•••••• ₫", displayMoney(45_000L, spendingOnly.hideSpendingAmounts))
    }

    @Test fun periodReportComputesWeeklyMonthlyAndYearlyAnalytics() {
        val wallet = Wallet(id = 1, name = "Tiền mặt", opening = 0)
        // Wednesday 2026-12-09 (Monday of that week is 2026-12-07)
        val today = LocalDate.of(2026, 12, 9)
        val ledger = Ledger(
            wallets = listOf(wallet),
            entries = listOf(
                // This week: Mon Dec 7 & Wed Dec 9
                Entry(1, EntryType.INCOME, 2_000_000, wallet.id, category = "Lương", day = LocalDate.of(2026, 12, 7).toEpochDay()),
                Entry(2, EntryType.EXPENSE, 120_000, wallet.id, category = "Ăn uống", day = LocalDate.of(2026, 12, 7).toEpochDay()),
                Entry(3, EntryType.EXPENSE, 80_000, wallet.id, category = "Đi lại", day = LocalDate.of(2026, 12, 9).toEpochDay()),
                // Last week: Mon Nov 30 & Wed Dec 2
                Entry(4, EntryType.EXPENSE, 100_000, wallet.id, category = "Ăn uống", day = LocalDate.of(2026, 12, 2).toEpochDay()),
                // Earlier in year 2026: Mar 2026
                Entry(5, EntryType.INCOME, 8_000_000, wallet.id, category = "Thưởng", day = LocalDate.of(2026, 3, 15).toEpochDay()),
                Entry(6, EntryType.EXPENSE, 500_000, wallet.id, category = "Mua sắm", day = LocalDate.of(2026, 3, 20).toEpochDay()),
                // Previous year 2025: same period Jan 1..Dec 9, 2025
                Entry(7, EntryType.EXPENSE, 300_000, wallet.id, category = "Mua sắm", day = LocalDate.of(2025, 5, 10).toEpochDay()),
                // Out of range later in Dec 2025 (should not be included in previousStart..previousEnd)
                Entry(8, EntryType.EXPENSE, 999_000, wallet.id, category = "Mua sắm", day = LocalDate.of(2025, 12, 20).toEpochDay())
            )
        )

        val weekly = ledger.periodReport(StatsPeriod.WEEK, today)
        assertEquals(LocalDate.of(2026, 12, 7), weekly.start)
        assertEquals(today, weekly.end)
        assertEquals(LocalDate.of(2026, 11, 30), weekly.previousStart)
        assertEquals(LocalDate.of(2026, 12, 2), weekly.previousEnd)
        assertEquals(2_000_000L, weekly.totalIncome)
        assertEquals(200_000L, weekly.totalExpense)
        assertEquals(1_800_000L, weekly.net)
        assertEquals(7, weekly.trend.size)
        assertEquals(listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN"), weekly.trend.map { it.label })
        assertEquals(2_000_000L, weekly.trend[0].income)
        assertEquals(120_000L, weekly.trend[0].expense)
        assertFalse(weekly.trend[0].highlight)
        assertEquals(80_000L, weekly.trend[2].expense)
        assertTrue(weekly.trend[2].highlight)
        assertEquals(100_000L, weekly.categories.first { it.category == "Ăn uống" }.previous)

        val monthly = ledger.periodReport(StatsPeriod.MONTH, today)
        assertEquals(LocalDate.of(2026, 12, 1), monthly.start)
        assertEquals(6, monthly.trend.size)
        assertTrue(monthly.trend.last().highlight)
        assertEquals(2_000_000L, monthly.totalIncome)
        assertEquals(300_000L, monthly.totalExpense)

        val yearly = ledger.periodReport(StatsPeriod.YEAR, today)
        assertEquals(LocalDate.of(2026, 1, 1), yearly.start)
        assertEquals(LocalDate.of(2025, 1, 1), yearly.previousStart)
        assertEquals(LocalDate.of(2025, 12, 9), yearly.previousEnd)
        assertEquals(10_000_000L, yearly.totalIncome)
        assertEquals(800_000L, yearly.totalExpense)
        assertEquals(12, yearly.trend.size)
        assertEquals((1..12).map(Int::toString), yearly.trend.map { it.label })
        assertEquals(8_000_000L, yearly.trend[2].income)
        assertEquals(500_000L, yearly.trend[2].expense)
        assertTrue(yearly.trend[11].highlight)
        assertEquals(300_000L, yearly.categories.first { it.category == "Mua sắm" }.previous)

        // Leap day clamped to non-leap previous year
        val leapDay = LocalDate.of(2024, 2, 29)
        val leapYearReport = ledger.periodReport(StatsPeriod.YEAR, leapDay)
        assertEquals(LocalDate.of(2023, 2, 28), leapYearReport.previousEnd)
    }

    @Test fun autoCaptureSelectsWalletDeduplicatesAndConvertsToEntry() {
        val archived = Wallet(id = 1, name = "Ví cũ", opening = 0, archived = true)
        val cash = Wallet(id = 2, name = "Tiền mặt", opening = 0)
        val bank = Wallet(id = 3, name = "Ngân hàng", opening = 0)

        assertEquals(3L, selectAutoCaptureWalletId(listOf(archived, cash, bank), preferredDefaultId = 3L))
        assertEquals(2L, selectAutoCaptureWalletId(listOf(archived, cash, bank), preferredDefaultId = 1L))
        assertEquals(2L, selectAutoCaptureWalletId(listOf(archived, cash, bank), preferredDefaultId = null))
        assertNull(selectAutoCaptureWalletId(listOf(archived), preferredDefaultId = 1L))
        assertNull(selectAutoCaptureWalletId(emptyList(), preferredDefaultId = null))

        val (firstList, addedFirst) = appendDedupKey(emptyList(), "k1", maxSize = 2)
        assertTrue(addedFirst)
        assertEquals(listOf("k1"), firstList)

        val (dupList, addedDup) = appendDedupKey(firstList, "k1", maxSize = 2)
        assertFalse(addedDup)
        assertEquals(listOf("k1"), dupList)

        val (secondList, addedSecond) = appendDedupKey(firstList, "k2", maxSize = 2)
        assertTrue(addedSecond)
        val (cappedList, addedThird) = appendDedupKey(secondList, "k3", maxSize = 2)
        assertTrue(addedThird)
        assertEquals(listOf("k3", "k2"), cappedList)

        val pending = PendingTransaction(
            id = "p1",
            sourceApp = "Vietcombank",
            type = EntryType.EXPENSE,
            amount = 75_000L,
            category = "Ăn uống",
            note = "Vietcombank: Cơm trưa",
            day = 20_000L,
            createdAtMs = 1_000L,
            dedupKey = "k3"
        )
        val entry = pending.toEntry(walletId = 3L)
        assertEquals(EntryType.EXPENSE, entry.type)
        assertEquals(75_000L, entry.amount)
        assertEquals(3L, entry.walletId)
        assertEquals("Ăn uống", entry.category)
        assertEquals("Vietcombank: Cơm trưa", entry.note)
        assertEquals(20_000L, entry.day)
        assertEquals(-1, entry.timeMinutes)
    }

    @Test fun timeFormattingAndParsingHandlesValidAndLegacyValues() {
        assertEquals("00:05", timeText(5))
        assertEquals("14:35", timeText(14 * 60 + 35))
        assertEquals("", timeText(-1))
        assertEquals("", timeText(1440))

        val day = LocalDate.of(2026, 12, 10).toEpochDay()
        assertEquals("14:35 · 10/12/2026", dateTimeText(day, 14 * 60 + 35))
        assertEquals("10/12/2026", dateTimeText(day, -1))

        assertEquals(0, parseTimeDigits("0000"))
        assertEquals(23 * 60 + 59, parseTimeDigits("2359"))
        assertNull(parseTimeDigits("2400"))
        assertNull(parseTimeDigits("1260"))
        assertNull(parseTimeDigits("123"))
        assertNull(parseTimeDigits("12ab"))
    }

    @Test fun backupPreservesTimeMinutesRejectsInvalidAndCsvIncludesTimeColumn() {
        val wallet = Wallet(1, "Tiền mặt", 500_000)
        val day = LocalDate.of(2026, 12, 10).toEpochDay()
        val morning = Entry(1, EntryType.EXPENSE, 35_000, wallet.id, category = "Ăn uống", note = "Phở", day = day, timeMinutes = 7 * 60 + 15)
        val afternoon = Entry(2, EntryType.EXPENSE, 50_000, wallet.id, category = "Đi lại", note = "Xăng", day = day, timeMinutes = 16 * 60 + 40)
        val snapshot = FinanceSnapshot(Ledger(listOf(wallet), listOf(afternoon, morning)))

        val encoded = FinanceBackup.encode(snapshot)
        assertEquals(snapshot, FinanceBackup.decode(encoded))

        // Legacy backup without timeMinutes field defaults to -1
        val legacyJson = JSONObject(encoded).apply {
            getJSONArray("entries").getJSONObject(0).remove("timeMinutes")
        }.toString()
        val decodedLegacy = FinanceBackup.decode(legacyJson)
        assertEquals(-1, decodedLegacy.ledger.entries.first { it.id == 2L }.timeMinutes)

        // Invalid timeMinutes >= 1440 is rejected
        val invalidTimeJson = JSONObject(encoded).apply {
            getJSONArray("entries").getJSONObject(0).put("timeMinutes", 1440)
        }.toString()
        assertThrows(IllegalArgumentException::class.java) { FinanceBackup.decode(invalidTimeJson) }

        // Non-object root throws IllegalArgumentException cleanly
        assertThrows(IllegalArgumentException::class.java) { FinanceBackup.decode("[]") }

        // CSV includes "Giờ" column and formats HH:mm
        val csv = StringWriter()
        snapshot.ledger.writeCsv(csv)
        val lines = csv.toString().lines()
        assertTrue(lines[0].contains("\"Ngày\",\"Giờ\",\"Loại\",\"Số tiền (VND)\""))
        assertTrue(lines[1].contains("\"2026-12-10\",\"16:40\",\"Khoản chi\",\"50000\""))
    }

    @Test fun bankNotificationCapturesTimeAndStripsVietcombankBalanceWithoutColon() {
        val zone = ZoneId.of("Asia/Ho_Chi_Minh")
        val ts = LocalDate.of(2026, 12, 10).atTime(14, 16).atZone(zone).toInstant().toEpochMilli()
        val parsed = BankNotificationParser.parse(
            packageName = "com.VCB",
            title = "Biến động số dư",
            body = "TK 0011xxxx +40,000 VND luc 10-12-2026 14:16:08. Số dư TK 12,345,000 VND. Ref: Chuyen tien",
            timestampMs = ts,
            zone = zone
        )
        assertNotNull(parsed)
        assertEquals(14 * 60 + 16, parsed!!.timeMinutes)
        assertEquals(EntryType.INCOME, parsed.type)
        assertEquals(40_000L, parsed.amount)
        assertFalse(parsed.note.contains("12,345,000"))

        val delayedTs = LocalDate.of(2026, 12, 10).atTime(15, 45).atZone(zone).toInstant().toEpochMilli()
        val delayedParsed = BankNotificationParser.parse(
            packageName = "com.VCB",
            title = "Biến động số dư",
            body = "TK 0011xxxx +40,000 VND luc 10-12-2026 14:16:08. Số dư TK 12,345,000 VND.",
            timestampMs = delayedTs,
            zone = zone
        )
        assertNotNull(delayedParsed)
        assertEquals(14 * 60 + 16, delayedParsed!!.timeMinutes)
    }

    @Test fun extractsEmbeddedTransactionTimesAndFallsBackCleanly() {
        val wallet = Wallet(1, "Ví 1", 0)
        val day = LocalDate.of(2026, 12, 10).toEpochDay()

        assertEquals(14 * 60 + 16, extractTimeMinutesFromText("Vietcombank: lúc 10-12-2026 14:16:08. Ref"))
        assertEquals(14 * 60 + 15, extractTimeMinutesFromText("Vietcombank: với lời chúc (.). Thời gian 10/12/2026 14:15:30"))
        assertEquals(18 * 60 + 52, extractTimeMinutesFromText("Vietcombank: lúc 09-12-2026 18:52:5"))
        assertNull(extractTimeMinutesFromText("bun bo Hue"))

        val legacyVcbEntry = Entry(
            id = 10,
            type = EntryType.INCOME,
            amount = 40_000L,
            walletId = wallet.id,
            note = "Vietcombank: lúc 10-12-2026 14:14:37",
            day = day,
            timeMinutes = -1
        )
        assertEquals(14 * 60 + 14, legacyVcbEntry.effectiveTimeMinutes())

        val editedVcbEntry = legacyVcbEntry.copy(timeMinutes = 9 * 60 + 5)
        assertEquals(9 * 60 + 5, editedVcbEntry.effectiveTimeMinutes())
    }

    @Test fun inAppUpdatePromptBannerAndReleaseNotesWorkCorrectly() {
        val update14 = AppUpdate(
            versionName = "2.3",
            versionCode = 14,
            apk = ReleaseAsset("https://example.com/app.apk", 72_931_291L, "a".repeat(64)),
            notes = "\uFEFF## Điểm mới\n- **Giờ giao dịch:** Hiện đầy đủ HH:mm\n- Giao diện cập nhật mới"
        )
        val available = UpdateStatus.Available(update14)
        val downloading = UpdateStatus.Downloading(update14, 45)
        val ready = UpdateStatus.Ready(update14, java.io.File("dummy.apk"))

        assertEquals(update14, shouldShowUpdatePrompt(available, dismissedPromptCode = 0))
        assertEquals(update14, shouldShowUpdatePrompt(ready, dismissedPromptCode = 13))
        assertNull(shouldShowUpdatePrompt(available, dismissedPromptCode = 14))
        assertNull(shouldShowUpdatePrompt(downloading, dismissedPromptCode = 0))
        assertNull(shouldShowUpdatePrompt(UpdateStatus.Current, dismissedPromptCode = 0))

        val update15 = update14.copy(versionName = "2.4", versionCode = 15)
        assertEquals(update15, shouldShowUpdatePrompt(UpdateStatus.Available(update15), dismissedPromptCode = 14))

        assertTrue(shouldShowUpdateBanner(available, dismissedBannerCode = 0))
        assertFalse(shouldShowUpdateBanner(available, dismissedBannerCode = 14))
        assertTrue(shouldShowUpdateBanner(downloading, dismissedBannerCode = 14))
        assertTrue(shouldShowUpdateBanner(ready, dismissedBannerCode = 14))

        assertTrue(hasPendingAppUpdate(available))
        assertTrue(hasPendingAppUpdate(ready))
        assertFalse(hasPendingAppUpdate(downloading))
        assertFalse(hasPendingAppUpdate(UpdateStatus.Current))

        assertEquals(
            listOf("Giờ giao dịch: Hiện đầy đủ HH:mm", "Giao diện cập nhật mới"),
            formatReleaseNotesPreview(update14.notes)
        )
        assertEquals("69.6 MB", formatApkSizeMb(72_931_291L))
        assertEquals("< 1 MB", formatApkSizeMb(512_000L))

        val metaJson = "{\"versionName\":\"2.3\",\"versionCode\":14}\n"
        val metaHash = java.security.MessageDigest.getInstance("SHA-256")
            .digest(metaJson.toByteArray())
            .joinToString("") { "%02x".format(it.toInt() and 255) }
        val base = "https://github.com/congdu28/Quan-Ly-Tai-Chinh/releases/download/v2.3"
        val releaseJson = JSONObject()
            .put("tag_name", "v2.3")
            .put("body", "\uFEFF## Điểm mới\n- Cập nhật mới")
            .put(
                "assets",
                org.json.JSONArray()
                    .put(
                        JSONObject()
                            .put("name", "update.json")
                            .put("browser_download_url", "$base/update.json")
                            .put("size", metaJson.toByteArray().size)
                            .put("digest", "sha256:$metaHash")
                    )
                    .put(
                        JSONObject()
                            .put("name", "Quan-Ly-Tai-Chinh-v2.3.apk")
                            .put("browser_download_url", "$base/Quan-Ly-Tai-Chinh-v2.3.apk")
                            .put("size", 72_931_291L)
                            .put("digest", "sha256:${"b".repeat(64)}")
                    )
            )
        val parsed = readGitHubUpdate(releaseJson, currentCode = 13) { metaJson }
        assertNotNull(parsed)
        assertEquals("## Điểm mới\n- Cập nhật mới", parsed!!.notes)
    }

    @Test fun bankNotificationParserHandlesComplexVietnameseBankFormatsAccurately() {
        val zone = ZoneId.of("Asia/Ho_Chi_Minh")
        val ts = LocalDate.of(2026, 12, 10).atTime(14, 16).atZone(zone).toInstant().toEpochMilli()

        // 1. Vietcombank delta wording containing "Số dư TK ... thay đổi -50,000 VND"
        val vcbDeltaExpense = BankNotificationParser.parse(
            packageName = "com.VCB",
            title = "Biến động số dư",
            body = "Số dư TK VCB 0011xxxx thay đổi -50,000 VND lúc 10-12-2026 14:16:08. Số dư 12,345,000 VND.",
            timestampMs = ts,
            zone = zone
        )
        assertNotNull(vcbDeltaExpense)
        assertEquals(EntryType.EXPENSE, vcbDeltaExpense!!.type)
        assertEquals(50_000L, vcbDeltaExpense.amount)
        assertTrue(vcbDeltaExpense.highConfidence)

        // 2. Vietcombank delta income
        val vcbDeltaIncome = BankNotificationParser.parse(
            packageName = "com.VCB",
            title = "Biến động số dư",
            body = "Số dư TK VCB 0011xxxx thay đổi +40,000 VND lúc 10-12-2026 14:16:08. Số dư 12,385,000 VND.",
            timestampMs = ts,
            zone = zone
        )
        assertNotNull(vcbDeltaIncome)
        assertEquals(EntryType.INCOME, vcbDeltaIncome!!.type)
        assertEquals(40_000L, vcbDeltaIncome.amount)
        assertTrue(vcbDeltaIncome.highConfidence)

        // 3. Incoming transfer whose user memo mentions expense words & date contains "-2026"
        val incomingWithExpenseMemo = BankNotificationParser.parse(
            packageName = "com.vnpay.bidv",
            title = "Thông báo giao dịch",
            body = "Bạn vừa nhận được 150.000đ từ NGUYEN A lúc 10-12-2026. Nội dung: chuyen tien thanh toan mua hang",
            timestampMs = ts,
            zone = zone
        )
        assertNotNull(incomingWithExpenseMemo)
        assertEquals(EntryType.INCOME, incomingWithExpenseMemo!!.type)
        assertEquals(150_000L, incomingWithExpenseMemo.amount)
        assertTrue(incomingWithExpenseMemo.highConfidence)

        // 4. Outgoing transfer
        val outgoingTransfer = BankNotificationParser.parse(
            packageName = "vn.com.techcombank.bb.app",
            title = "Chuyển tiền",
            body = "Chuyển tiền thành công 200.000đ đến NGUYEN B lúc 10-12-2026",
            timestampMs = ts,
            zone = zone
        )
        assertNotNull(outgoingTransfer)
        assertEquals(EntryType.EXPENSE, outgoingTransfer!!.type)
        assertEquals(200_000L, outgoingTransfer.amount)

        // 5. MB Bank pipe-delimited format
        val mbIncome = BankNotificationParser.parse(
            packageName = "com.mbmobile",
            title = "Biến động số dư",
            body = "TK 09xxxx|GD: +200,000VND 10/12/26 14:20 |SD: 5,000,000VND|ND: Luong",
            timestampMs = ts,
            zone = zone
        )
        assertNotNull(mbIncome)
        assertEquals(EntryType.INCOME, mbIncome!!.type)
        assertEquals(200_000L, mbIncome.amount)
        assertTrue(mbIncome.note.contains("Luong"))

        // 6. Failed payment notification must be ignored
        val failedPayment = BankNotificationParser.parse(
            packageName = "com.mservice.momotransfer",
            title = "Thanh toán",
            body = "Thanh toán không thành công 120.000đ tại Cửa hàng A",
            timestampMs = ts,
            zone = zone
        )
        assertNull(failedPayment)

        // 7. Decimal .00 must not multiply amount by 100
        val decimalNotification = BankNotificationParser.parse(
            packageName = "mobile.acb.com.vn",
            title = "ACB",
            body = "TK 123456 -1,250,000.00 VND. Balance: 9,000,000.00 VND",
            timestampMs = ts,
            zone = zone
        )
        assertNotNull(decimalNotification)
        assertEquals(EntryType.EXPENSE, decimalNotification!!.type)
        assertEquals(1_250_000L, decimalNotification.amount)

        // 8. Account number with hyphen & date must not be parsed as negative amount
        val hyphenAccountIncome = BankNotificationParser.parse(
            packageName = "com.tpb.mb",
            title = "Biến động",
            body = "GD 10-12-2026 TK 1903-202688 bạn vừa nhận được 300,000 VND",
            timestampMs = ts,
            zone = zone
        )
        assertNotNull(hyphenAccountIncome)
        assertEquals(EntryType.INCOME, hyphenAccountIncome!!.type)
        assertEquals(300_000L, hyphenAccountIncome.amount)

        // 9. Promo term inside user memo on real debit must NOT drop the transaction
        val memoWithVoucherWord = BankNotificationParser.parse(
            packageName = "com.VCB",
            title = "Biến động số dư",
            body = "TK 0011xxxx -50,000 VND. SD: 5,000,000 VND. ND: mua voucher cafe",
            timestampMs = ts,
            zone = zone
        )
        assertNotNull(memoWithVoucherWord)
        assertEquals(EntryType.EXPENSE, memoWithVoucherWord!!.type)
        assertEquals(50_000L, memoWithVoucherWord.amount)
    }

    @Test fun expandedBankCatalogAndSmsBankingCaptureWorkSafely() {
        val zone = ZoneId.of("Asia/Ho_Chi_Minh")
        val ts = LocalDate.of(2026, 12, 11).atTime(10, 30).atZone(zone).toInstant().toEpochMilli()

        assertTrue(BankNotificationParser.supportedCount() >= 45)
        assertEquals("VPBank", BankNotificationParser.sourceLabel("com.vpb.neo"))
        assertEquals("Agribank", BankNotificationParser.sourceLabel("com.vnpay.agribankplus"))
        assertEquals("LPBank", BankNotificationParser.sourceLabel("com.lpbank.mobile"))
        assertEquals("OCB", BankNotificationParser.sourceLabel("com.ocb.omni"))
        assertEquals("MSB", BankNotificationParser.sourceLabel("msb.com.mbank"))
        assertEquals("Shinhan Bank", BankNotificationParser.sourceLabel("com.shinhan.vn.sol"))
        assertEquals("Woori Bank", BankNotificationParser.sourceLabel("vn.com.woori.smart"))
        assertEquals("UOB TMRW", BankNotificationParser.sourceLabel("com.uob.uobtmrwvn"))
        assertEquals("VNPT Money", BankNotificationParser.sourceLabel("com.vnpt.vnptpay"))
        assertEquals("TNEX", BankNotificationParser.sourceLabel("vn.tnex.consumer"))

        val vcbSms = BankNotificationParser.parse(
            packageName = "com.google.android.apps.messaging",
            title = "Vietcombank",
            body = "Số dư TK VCB 0011xxxx thay đổi -120,000 VND lúc 11-12-2026 10:30:00. Số dư 8,000,000 VND.",
            timestampMs = ts,
            zone = zone
        )
        assertNotNull(vcbSms)
        assertEquals("Vietcombank (SMS)", vcbSms!!.sourceApp)
        assertEquals(EntryType.EXPENSE, vcbSms.type)
        assertEquals(120_000L, vcbSms.amount)

        val lpbSms = BankNotificationParser.parse(
            packageName = "com.samsung.android.messaging",
            title = "LPBank",
            body = "TK 0123xxxx +500,000 VND. ND: Thanh toan hoa don",
            timestampMs = ts,
            zone = zone
        )
        assertNotNull(lpbSms)
        assertEquals("LPBank (SMS)", lpbSms!!.sourceApp)
        assertEquals(EntryType.INCOME, lpbSms.type)
        assertEquals(500_000L, lpbSms.amount)

        val personalSms = BankNotificationParser.parse(
            packageName = "com.google.android.apps.messaging",
            title = "Anh Minh",
            body = "Chuyển trả -50,000 VND nha",
            timestampMs = ts,
            zone = zone
        )
        assertNull(personalSms)
    }

    @Test fun multiBankDirectionIntelligenceAndBalanceDeltaWorkAccurately() {
        val zone = ZoneId.of("Asia/Ho_Chi_Minh")
        val ts = LocalDate.of(2026, 12, 11).atTime(15, 10).atZone(zone).toInstant().toEpochMilli()

        // 1. Unicode minus (\u2212)
        val unicodeMinus = BankNotificationParser.parse(
            packageName = "com.vcb",
            title = "Biến động số dư",
            body = "TK 0011xxxx −75,000 VND. Số dư: 4,000,000 VND",
            timestampMs = ts,
            zone = zone
        )
        assertNotNull(unicodeMinus)
        assertEquals(EntryType.EXPENSE, unicodeMinus!!.type)
        assertEquals(75_000L, unicodeMinus.amount)

        // 2. Vietnamese accounting terms "Ghi có" / "Ghi nợ"
        val creditEntry = BankNotificationParser.parse(
            packageName = "com.vietinbank.ipay",
            title = "VietinBank iPay",
            body = "TK 1080xxxx Ghi có 3.200.000 VND lúc 15:10. Nội dung: Thanh toan hop dong",
            timestampMs = ts,
            zone = zone
        )
        assertNotNull(creditEntry)
        assertEquals(EntryType.INCOME, creditEntry!!.type)
        assertEquals(3_200_000L, creditEntry.amount)
        assertTrue(creditEntry.highConfidence)

        val debitEntry = BankNotificationParser.parse(
            packageName = "com.sacombank",
            title = "Sacombank Pay",
            body = "TK 0600xxxx Ghi nợ 450,000 VND. Số dư: 1,500,000 VND",
            timestampMs = ts,
            zone = zone
        )
        assertNotNull(debitEntry)
        assertEquals(EntryType.EXPENSE, debitEntry!!.type)
        assertEquals(450_000L, debitEntry.amount)

        // 3. Foreign bank English + prefix currency
        val hsbcDebit = BankNotificationParser.parse(
            packageName = "com.hsbc.mobile.vn",
            title = "HSBC Alert",
            body = "Your account has been debited VND 180,000 at STARBUCKS COFFEE",
            timestampMs = ts,
            zone = zone
        )
        assertNotNull(hsbcDebit)
        assertEquals(EntryType.EXPENSE, hsbcDebit!!.type)
        assertEquals(180_000L, hsbcDebit.amount)

        val uobCredit = BankNotificationParser.parse(
            packageName = "com.uob.uobtmrwvn",
            title = "UOB TMRW",
            body = "Your account has been credited with VND 2,500,000",
            timestampMs = ts,
            zone = zone
        )
        assertNotNull(uobCredit)
        assertEquals(EntryType.INCOME, uobCredit!!.type)
        assertEquals(2_500_000L, uobCredit.amount)

        // 4. Mobile top-up with "thành công" must be EXPENSE, never INCOME
        val mobileTopUp = BankNotificationParser.parse(
            packageName = "com.mservice.momotransfer",
            title = "MoMo",
            body = "Nạp tiền điện thoại thành công 100.000đ cho số 090xxxx",
            timestampMs = ts,
            zone = zone
        )
        assertNotNull(mobileTopUp)
        assertEquals(EntryType.EXPENSE, mobileTopUp!!.type)
        assertEquals(100_000L, mobileTopUp.amount)

        // 5. Mathematical Balance-Delta cross-check resolves completely neutral wording
        val ambiguousIn = BankNotificationParser.parse(
            packageName = "com.vcb",
            title = "Thông báo giao dịch",
            body = "TB GD TK 00112233: 500,000 VND. Số dư: 12,845,000 VND",
            timestampMs = ts,
            zone = zone,
            previousBalance = 12_345_000L
        )
        assertNotNull(ambiguousIn)
        assertEquals(EntryType.INCOME, ambiguousIn!!.type)
        assertEquals(500_000L, ambiguousIn.amount)
        assertEquals(12_845_000L, ambiguousIn.remainingBalance)
        assertTrue(ambiguousIn.highConfidence)

        val ambiguousOut = BankNotificationParser.parse(
            packageName = "com.vcb",
            title = "Thông báo giao dịch",
            body = "TB GD TK 00112233: 500,000 VND. Số dư: 11,845,000 VND",
            timestampMs = ts,
            zone = zone,
            previousBalance = 12_345_000L
        )
        assertNotNull(ambiguousOut)
        assertEquals(EntryType.EXPENSE, ambiguousOut!!.type)
        assertEquals(500_000L, ambiguousOut.amount)
        assertTrue(ambiguousOut.highConfidence)

        // 6. Prepositional grammar cues
        val fromSender = BankNotificationParser.parse(
            packageName = "com.tpb.mb",
            title = "TPBank",
            body = "TK 0123xxxx: 40.000đ từ NGUYEN VAN A",
            timestampMs = ts,
            zone = zone
        )
        assertNotNull(fromSender)
        assertEquals(EntryType.INCOME, fromSender!!.type)
        assertEquals(40_000L, fromSender.amount)

        val atMerchant = BankNotificationParser.parse(
            packageName = "com.vib.myvib",
            title = "MyVIB",
            body = "Thẻ xxxx: 45.000đ tại HIGHLANDS",
            timestampMs = ts,
            zone = zone
        )
        assertNotNull(atMerchant)
        assertEquals(EntryType.EXPENSE, atMerchant!!.type)
        assertEquals(45_000L, atMerchant.amount)
    }

    @Test fun upgradedReceiptScannerHandles2DRowsAndBankScreenshots() {
        val today = LocalDate.of(2026, 12, 11)

        // 1. 2D OCR column layout: labels on left, amounts on right (at identical Y)
        val merged2D = reconstructOcrRows(
            listOf(
                PositionedOcrLine("Tạm tính", 10, 100, 120, 125),
                PositionedOcrLine("65,000 đ", 300, 102, 420, 127),
                PositionedOcrLine("Khách phải trả", 10, 150, 180, 175),
                PositionedOcrLine("70,000 đ", 300, 148, 420, 174),
                PositionedOcrLine("Tiền khách đưa", 10, 200, 180, 225),
                PositionedOcrLine("100,000 đ", 300, 199, 420, 224),
                PositionedOcrLine("Tiền thừa", 10, 250, 140, 275),
                PositionedOcrLine("30,000 đ", 300, 249, 420, 274)
            )
        )
        val parsed2D = parseReceiptDetailed(merged2D, today)
        assertEquals(70_000L, parsed2D.draft.amount)

        // 2. Bank transfer screenshot without "Tổng thanh toán" label + multi-line note + short year
        val bankTransferShot = """
            Chuyển tiền thành công
            150,000 VND
            10/12/26 14:20
            Người thụ hưởng: NGUYEN VAN A
            Nội dung:
            Tiền ăn trưa
        """.trimIndent()
        val parsedBank = parseReceiptDetailed(bankTransferShot, today)
        assertEquals(150_000L, parsedBank.draft.amount)
        assertEquals(LocalDate.of(2026, 12, 10).toEpochDay(), parsedBank.draft.day)
        assertEquals(14 * 60 + 20, parsedBank.timeMinutes)
        assertEquals("Tiền ăn trưa", parsedBank.draft.note)
        assertEquals(EntryType.EXPENSE, parsedBank.suggestedType)

        // 3. Store header merchant fallback + "Grand Total" + 2-digit year
        val paperReceipt = """
            HIGHLANDS COFFEE
            Hóa đơn bán hàng
            Ngày: 11/12/26 09:15
            Trà sen vàng   55,000 đ
            Grand Total: 55,000 VND
        """.trimIndent()
        val parsedPaper = parseReceiptDetailed(paperReceipt, today)
        assertEquals(55_000L, parsedPaper.draft.amount)
        assertEquals(LocalDate.of(2026, 12, 11).toEpochDay(), parsedPaper.draft.day)
        assertEquals(9 * 60 + 15, parsedPaper.timeMinutes)
        assertEquals("HIGHLANDS COFFEE", parsedPaper.draft.note)

        // 4. Incoming transfer screenshot sets suggestedType = INCOME
        val incomingShot = """
            Nhận tiền thành công
            +250,000 VND
            11/12/2026 16:05
        """.trimIndent()
        val parsedIncoming = parseReceiptDetailed(incomingShot, today)
        assertEquals(250_000L, parsedIncoming.draft.amount)
        assertEquals(EntryType.INCOME, parsedIncoming.suggestedType)

        // 5. OCR-garbled "Hóa đoơn" header should still be ignored as merchant note
        val ocrHeaderReceipt = """
            Hóa đoơn
            Tạm tính: 120.000 VND
            Tổng thanh toán: 132.000 VND
            28/03/2026
        """.trimIndent()
        val parsedOcrHeader = parseReceiptDetailed(ocrHeaderReceipt, today)
        assertEquals(132_000L, parsedOcrHeader.draft.amount)
        assertEquals("", parsedOcrHeader.draft.note)
        assertEquals(EntryType.EXPENSE, parsedOcrHeader.suggestedType)
    }
}
