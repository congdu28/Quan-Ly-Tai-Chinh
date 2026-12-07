package com.congdu28.quanlytaichinh

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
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
        rule.onNodeWithTag("entry-amount").performTextInput("55000")
        rule.onNodeWithText("Lưu giao dịch").performClick()

        rule.waitUntil(10_000) { rule.onAllNodesWithText("445.000 ₫").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("445.000 ₫").assertIsDisplayed()
        rule.onNodeWithText("Lịch sử").performClick()
        rule.onNodeWithText("−55.000 ₫").assertIsDisplayed()

        rule.onNodeWithText("Nói hoặc gõ khoản chi").performClick()
        rule.onNodeWithTag("quick-expense-input").performTextInput("Cơm 45k, gửi xe 10k")
        rule.onNodeWithText("Xem bản nháp").performClick()
        rule.onNodeWithText("Lưu 2 khoản chi").performClick()
        rule.waitUntil(10_000) { rule.onAllNodesWithText("3 giao dịch").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithTag("finance-page").performScrollToNode(hasText("−10.000 ₫"))
        rule.onNodeWithText("−10.000 ₫").assertIsDisplayed()

        rule.activityRule.scenario.recreate()
        rule.onNodeWithTag("finance-page").performScrollToIndex(0)
        rule.waitUntil(10_000) { rule.onAllNodesWithText("3 giao dịch").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithTag("finance-page").performScrollToNode(hasText("−55.000 ₫"))
        rule.onNodeWithText("−55.000 ₫").assertIsDisplayed()

        rule.onNodeWithText("Cài đặt").performClick()
        rule.onNodeWithTag("finance-page").performScrollToNode(hasText("Cập nhật ứng dụng"))
        rule.onNodeWithText("Phiên bản đang dùng v${BuildConfig.VERSION_NAME}").assertIsDisplayed()
    }
}
