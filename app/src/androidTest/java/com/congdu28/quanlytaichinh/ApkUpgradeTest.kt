package com.congdu28.quanlytaichinh

import android.app.Application
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ApkUpgradeTest {
    @Test fun preservesDataAfterInstallingOverVersion16() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("verifyUpgrade") == "true")
        val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as Application
        val model = FinanceModel(app)
        val snapshot = runBlocking { model.readFinance() }

        assertEquals("Tiền mặt", snapshot.ledger.wallets.single().name)
        assertFalse(snapshot.ledger.wallets.single().archived)
        assertEquals(290_000L, snapshot.ledger.total)
        assertEquals(listOf(10_000L, 45_000L, 55_000L, 100_000L), snapshot.ledger.entries.map(Entry::amount).sorted())
        assertEquals(600_000L, snapshot.plan.reserve)
        val bill = snapshot.bills.single()
        assertEquals("Tiền điện", bill.title)
        assertEquals(100_000L, snapshot.ledger.entries.single { it.id == bill.paidEntryId }.amount)
    }
}
