package com.congdu28.quanlytaichinh

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class VietQrImageTest {
    @Test fun readsAStoredQrImageOnDevice() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals(PackageManager.PERMISSION_DENIED, context.packageManager.checkPermission(Manifest.permission.INTERNET, context.packageName))
        val code = "00020101021238570010A00000072701270006970403011300110123456780208QRIBFTTA" +
            "530370454061800005802VN62340107NPS68690819thanh toan don hang63042E2E"
        val size = 600
        val qr = QRCodeWriter().encode(code, BarcodeFormat.QR_CODE, size, size)
        val pixels = IntArray(size * size) { if (qr[it % size, it / size]) Color.BLACK else Color.WHITE }
        val image = Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
        val file = File.createTempFile("vietqr", ".png", context.cacheDir)
        try {
            file.outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
            val scanned = scanVietQr(context, Uri.fromFile(file))
            assertEquals(VietQrImport.Ready(VietQr("970403", "•••• 5678", 180_000L, "thanh toan don hang")), scanned)
        } finally {
            image.recycle()
            file.delete()
        }
    }
}
