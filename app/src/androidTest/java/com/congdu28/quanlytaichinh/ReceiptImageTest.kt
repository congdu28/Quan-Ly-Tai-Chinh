package com.congdu28.quanlytaichinh

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ReceiptImageTest {
    @Test fun readsThePaymentTotalFromAStoredReceiptImage() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val bitmap = Bitmap.createBitmap(1200, 520, Bitmap.Config.ARGB_8888)
        val file = File.createTempFile("receipt-test-", ".png", context.cacheDir)
        try {
            val canvas = Canvas(bitmap)
            canvas.drawColor(Color.WHITE)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 54f
                typeface = Typeface.create("sans-serif", Typeface.NORMAL)
                color = Color.BLACK
            }
            val lines = listOf("Hóa đơn", "Tạm tính: 120.000 VND", "Tổng thanh toán: 132.000 VND", "28/03/2026")
            lines.forEachIndexed { index, line -> canvas.drawText(line, 70f, 100f + 100f * index, paint) }
            file.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }

            val today = LocalDate.of(2026, 3, 30)
            val result = scanReceipt(context, Uri.fromFile(file), today)
            assertEquals(
                ReceiptImport.Ready(
                    draft = ReceiptDraft(132_000, today.minusDays(2).toEpochDay(), ""),
                    timeMinutes = -1,
                    suggestedType = EntryType.EXPENSE
                ),
                result
            )
        } finally {
            bitmap.recycle()
            file.delete()
        }
        Unit
    }
}
