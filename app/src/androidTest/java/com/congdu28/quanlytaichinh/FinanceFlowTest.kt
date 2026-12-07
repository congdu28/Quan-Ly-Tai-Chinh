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

        rule.activityRule.scenario.recreate()
        rule.waitUntil(10_000) { rule.onAllNodesWithText("−55.000 ₫").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("−55.000 ₫").assertIsDisplayed()
    }
}
