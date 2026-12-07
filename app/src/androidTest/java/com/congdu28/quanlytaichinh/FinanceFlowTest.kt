package com.congdu28.quanlytaichinh

import android.graphics.Bitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.semantics.SemanticsActions
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.time.LocalDate
import org.junit.Rule
import org.junit.Test

class FinanceFlowTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    @Test fun createWalletRecordExpenseAndCheckBalance() {
        rule.onNodeWithText("Tạo ví đầu tiên").performClick()
        rule.onNodeWithTag("wallet-name").performTextInput("Tiền mặt")
        rule.onNodeWithTag("wallet-opening").performTextInput("500000")
        rule.onNodeWithText("Lưu ví").performClick()

        rule.waitUntil(10_000) { rule.onAllNodesWithText("Lưu giao dịch").fetchSemanticsNodes().isNotEmpty() }
        capture("entry")
        rule.onNodeWithText("Ngày giao dịch").performScrollTo().performClick()
        rule.onNodeWithTag("date-input").assertTextContains(dateText(LocalDate.now().toEpochDay()))
        capture("date")
        rule.onNodeWithText("Chọn ngày").performClick()
        rule.onNodeWithTag("entry-amount").performScrollTo()
        rule.onNodeWithTag("entry-amount").performTextInput("55000")
        rule.onNodeWithText("Lưu giao dịch").performClick()

        rule.waitUntil(10_000) { rule.onAllNodes(hasTestTag("available-balance") and hasText("445.000 ₫")).fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithTag("available-balance").assertIsDisplayed()
        rule.onNodeWithText("Lịch sử").performClick()
        rule.onNodeWithTag("finance-page").performScrollToNode(hasText("−55.000 ₫"))
        rule.onNodeWithText("−55.000 ₫").assertIsDisplayed()

        rule.onNodeWithTag("finance-page").performScrollToIndex(0)
        rule.onNodeWithText("Ghi giao dịch").performClick()
        rule.onNodeWithTag("entry-amount").performTextInput("10000")
        rule.onNodeWithText("Nói hoặc gõ khoản chi").performScrollTo().performClick()
        rule.onNodeWithText("Quay về nhập tay").performClick()
        rule.onNodeWithTag("entry-amount").assertTextContains("10000")
        rule.onNodeWithText("Nói hoặc gõ khoản chi").performScrollTo().performClick()
        rule.onNodeWithTag("quick-expense-input").performTextInput("Cơm 45k, gửi xe 10k")
        rule.onNodeWithText("Xem bản nháp").performClick()
        rule.onNodeWithText("Lưu 2 khoản chi").performClick()
        rule.waitUntil(10_000) { rule.onAllNodesWithText("3 giao dịch").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithTag("finance-page").performScrollToNode(hasText("−10.000 ₫"))
        rule.onNodeWithText("−10.000 ₫").assertIsDisplayed()

        rule.onNodeWithTag("finance-page").performScrollToIndex(0)
        rule.onNodeWithText("Bộ lọc").performClick()
        rule.onNodeWithText("Tất cả loại").performClick()
        rule.onNodeWithText("Khoản thu").performClick()
        capture("filter")
        rule.onNodeWithText("Áp dụng").performClick()
        rule.onNodeWithText("0/3 giao dịch").assertIsDisplayed()
        rule.onNodeWithTag("finance-page").performScrollToNode(hasText("Không có giao dịch phù hợp"))
        rule.onNodeWithText("Không có giao dịch phù hợp").assertIsDisplayed()
        rule.onNodeWithTag("finance-page").performScrollToNode(hasText("Bỏ lọc"))
        rule.onNodeWithText("Bỏ lọc").performClick()

        rule.activityRule.scenario.recreate()
        rule.onNodeWithTag("finance-page").performScrollToIndex(0)
        rule.waitUntil(10_000) { rule.onAllNodesWithText("3 giao dịch").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithTag("finance-page").performScrollToNode(hasText("−55.000 ₫"))
        rule.onNodeWithText("−55.000 ₫").assertIsDisplayed()
        rule.onNodeWithTag("finance-page").performScrollToIndex(0)
        capture("history")

        rule.onNodeWithText("Cài đặt").performClick()
        rule.onNodeWithTag("finance-page").performScrollToNode(hasText("Cập nhật ứng dụng"))
        rule.onNodeWithText("Phiên bản đang dùng v${BuildConfig.VERSION_NAME}").assertIsDisplayed()
        capture("settings")

        rule.onNodeWithText("Ví").performClick()
        rule.onNodeWithTag("finance-page").performScrollToIndex(0)
        rule.onNodeWithText("Tiền mặt").assertIsDisplayed()
        capture("wallets")

        rule.onNodeWithText("Tổng quan").performClick()
        rule.onNodeWithTag("finance-page").performScrollToIndex(0)
        // Capture after the wallet and all three fixture transactions are displayed.
        rule.onNodeWithTag("available-balance").assertTextEquals("390.000 ₫").assertIsDisplayed()
        rule.onNodeWithTag("balance-title").assertTextEquals("Tổng số dư")
        capture("home")
        rule.onNodeWithText("Lập kế hoạch").performClick()
        rule.onNodeWithTag("plan-reserve").performTextInput("600000")
        rule.onNodeWithText("Lưu kế hoạch").performClick()
        rule.waitUntil(10_000) { rule.onAllNodes(hasTestTag("balance-title") and hasText("Thiếu")).fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithTag("balance-title").assertTextEquals("Thiếu")
        rule.onNodeWithTag("available-balance").assertTextEquals("210.000 ₫").assertIsDisplayed()
        capture("shortfall")

        rule.onNodeWithTag("finance-page").performScrollToNode(hasText("Xem hóa đơn"))
        rule.onNodeWithText("Xem hóa đơn").performSemanticsAction(SemanticsActions.OnClick)
        rule.waitUntil(10_000) { rule.onAllNodesWithText("Thêm hóa đơn").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Thêm hóa đơn").performClick()
        rule.onNodeWithTag("bill-title").performTextInput("Tiền điện")
        rule.onNodeWithTag("bill-amount").performTextInput("100000")
        rule.onNodeWithText("Lưu hóa đơn").performClick()
        rule.waitUntil(10_000) { rule.onAllNodesWithText("1 khoản chờ thanh toán").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Thanh toán").performClick()
        rule.onNodeWithTag("bill-payment-amount").assertTextContains("100000")
        rule.onNodeWithText("Ghi thanh toán").performClick()
        rule.waitUntil(10_000) { rule.onAllNodesWithText("0 khoản chờ thanh toán").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithTag("finance-page").performScrollToNode(hasText("Hủy thanh toán"))
        rule.onNodeWithText("Tiền điện").assertIsDisplayed()
        capture("bills")
        rule.onNodeWithTag("finance-page").performScrollToIndex(0)
        rule.onNodeWithText("Về Tổng quan").performClick()
        rule.onNodeWithTag("available-balance").assertTextEquals("310.000 ₫")

        rule.onNodeWithText("Ví").performClick()
        rule.onNodeWithText("Tiền mặt").performClick()
        rule.onNodeWithText("Đổi tên ví").performClick()
        rule.onNodeWithTag("wallet-name").performTextReplacement("Quỹ tiền mặt")
        rule.onNodeWithText("Lưu ví").performSemanticsAction(SemanticsActions.OnClick)
        rule.waitUntil(10_000) {
            rule.onAllNodesWithTag("wallet-name").fetchSemanticsNodes().isEmpty() &&
                rule.onAllNodesWithText("Quỹ tiền mặt").fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithText("Quỹ tiền mặt").performClick()
        rule.onNodeWithText("Điều chỉnh số dư").performClick()
        rule.onNodeWithTag("wallet-actual-balance").performScrollTo().performTextInput("0")
        rule.onNodeWithTag("wallet-adjustment-reason").performScrollTo().performTextInput("Đối soát cuối ngày")
        rule.onNodeWithText("Lưu điều chỉnh").assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick)
        rule.waitUntil(10_000) {
            rule.onAllNodesWithTag("wallet-adjustment-reason").fetchSemanticsNodes().isEmpty() &&
                rule.onAllNodesWithText("Tổng số dư 0 ₫").fetchSemanticsNodes().isNotEmpty()
        }

        rule.onNodeWithText("Quỹ tiền mặt").performClick()
        rule.onNodeWithText("Cất ví").assertIsEnabled().performClick()
        rule.onNode(hasText("Cất ví") and hasClickAction()).performSemanticsAction(SemanticsActions.OnClick)
        rule.waitUntil(10_000) { rule.onAllNodesWithText("Ví đã cất (1)").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Ví đã cất (1)").performClick()
        rule.onNodeWithTag("finance-page").performScrollToNode(hasText("Quỹ tiền mặt"))
        rule.onNodeWithText("Quỹ tiền mặt").performClick()
        rule.onNodeWithText("Xem lịch sử ví").performClick()
        rule.onNodeWithTag("finance-page").performScrollToNode(hasText("Đối soát cuối ngày"))
        rule.onNodeWithText("Đối soát cuối ngày").assertIsDisplayed()
    }

    private fun capture(screen: String) {
        rule.waitForIdle()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val bitmap = instrumentation.uiAutomation.takeScreenshot() ?: error("Unable to capture $screen")
        try {
            val directory = InstrumentationRegistry.getArguments().getString("additionalTestOutputDir")?.let(::File)
                ?: instrumentation.targetContext.filesDir
            check(directory.isDirectory || directory.mkdirs())
            val output = File(directory, "preview-$screen.png")
            output.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        } finally {
            bitmap.recycle()
        }
    }
}
