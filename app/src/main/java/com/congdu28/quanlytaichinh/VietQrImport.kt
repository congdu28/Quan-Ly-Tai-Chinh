package com.congdu28.quanlytaichinh

import android.content.Context
import android.net.Uri
import com.google.mlkit.common.MlKitException
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

internal sealed interface VietQrImport {
    data object Idle : VietQrImport
    data object Reading : VietQrImport
    data class Ready(val qr: VietQr) : VietQrImport
    data class Issue(val message: String) : VietQrImport
}

internal suspend fun scanVietQr(context: Context, photo: Uri): VietQrImport {
    val options = BarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build()
    val scanner = BarcodeScanning.getClient(options)
    return try {
        val image = withContext(Dispatchers.IO) { InputImage.fromFilePath(context, photo) }
        var codes = scanner.process(image).await().mapNotNull(Barcode::getRawValue).map(String::trim).distinct()
        if (codes.isEmpty()) {
            val bitmap = withContext(Dispatchers.IO) { decodeScaledBitmap(context, photo, maxSide = 1600) }
            if (bitmap != null) {
                try {
                    codes = scanner.process(InputImage.fromBitmap(bitmap, 0)).await()
                        .mapNotNull(Barcode::getRawValue)
                        .map(String::trim)
                        .distinct()
                } finally {
                    bitmap.recycle()
                }
            }
        }
        val payments = codes.mapNotNull(::parseVietQr)
        when {
            payments.size > 1 -> VietQrImport.Issue("Ảnh có nhiều mã VietQR. Hãy cắt ảnh để chỉ còn mã bạn muốn nhập.")
            payments.isNotEmpty() -> VietQrImport.Ready(payments.first())
            codes.isEmpty() -> VietQrImport.Issue("Chưa tìm thấy mã QR. Hãy chọn ảnh rõ và có đủ bốn góc của mã.")
            else -> VietQrImport.Issue("Hãy chọn ảnh có mã VietQR chuyển khoản hợp lệ.")
        }
    } catch (_: IOException) {
        VietQrImport.Issue("Chưa mở được ảnh. Hãy chọn lại ảnh đã lưu trên máy.")
    } catch (_: IllegalArgumentException) {
        VietQrImport.Issue("Ảnh này chưa đọc được. Hãy chọn một ảnh khác.")
    } catch (_: SecurityException) {
        VietQrImport.Issue("Ứng dụng cần quyền đọc ảnh đã chọn. Hãy thử chọn lại ảnh.")
    } catch (_: MlKitException) {
        VietQrImport.Issue("Chưa đọc được mã QR trong ảnh này. Hãy thử một ảnh khác.")
    } finally {
        scanner.close()
    }
}
