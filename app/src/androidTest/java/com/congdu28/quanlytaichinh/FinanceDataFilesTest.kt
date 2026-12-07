package com.congdu28.quanlytaichinh

import android.net.Uri
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FinanceDataFilesTest {
    @Test fun restoresAnExportedFileOnlyAfterConfirmation() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.inMemoryDatabaseBuilder(context, FinanceDatabase::class.java).build()
        val file = File.createTempFile("finance-backup-test-", ".json", context.cacheDir)
        try {
            val files = FinanceDataFiles(context, this, { db.readFinance() }) { snapshot, complete ->
                launch {
                    db.replaceFinance(snapshot)
                    complete(true)
                }
            }
            db.finance().insert(Wallet(name = "Tiền mặt", opening = 500_000))
            val initial = db.readFinance()
            val uri = Uri.fromFile(file)
            files.open(uri, FinanceFileAction.BACKUP)
            withTimeout(10_000) { files.state.first { !it.busy } }
            assertEquals(initial, FinanceBackup.decode(file.readText()))

            db.finance().insert(Wallet(name = "Ngân hàng", opening = 900_000))
            val modified = db.readFinance()
            files.open(uri, FinanceFileAction.RESTORE)
            val preview = withTimeout(10_000) { files.state.first { !it.busy } }
            assertNotNull(preview.pendingRestore)
            assertNotEquals(initial, modified)
            assertEquals(modified, db.readFinance())

            files.restore()
            withTimeout(10_000) { files.state.first { it.restored } }
            assertEquals(initial, db.readFinance())
        } finally {
            db.close()
            file.delete()
        }
        Unit
    }
}
