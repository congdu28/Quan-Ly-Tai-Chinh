package com.congdu28.quanlytaichinh

import android.content.Context
import android.net.Uri
import com.google.mlkit.common.MlKitException
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

internal sealed interface ReceiptImport {
    data object Idle : ReceiptImport
    data object Reading : ReceiptImport
    data class Ready(val draft: ReceiptDraft) : ReceiptImport
    data class Issue(val message: String) : ReceiptImport
}

internal suspend fun scanReceipt(context: Context, photo: Uri, today: LocalDate): ReceiptImport {
    val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    return try {
        val image = withContext(Dispatchers.IO) { InputImage.fromFilePath(context, photo) }
        val text = recognizer.process(image).await().text
        if (text.isBlank()) ReceiptImport.Issue("Không tìm thấy chữ trong ảnh. Hãy chọn ảnh rõ hơn.")
        else ReceiptImport.Ready(parseReceiptText(text, today))
    } catch (_: IOException) {
        ReceiptImport.Issue("Chưa mở được ảnh. Hãy chọn lại ảnh đã lưu trên máy.")
    } catch (_: IllegalArgumentException) {
        ReceiptImport.Issue("Định dạng ảnh này chưa đọc được. Hãy chọn ảnh khác.")
    } catch (_: SecurityException) {
        ReceiptImport.Issue("Ứng dụng cần quyền đọc ảnh đã chọn. Hãy thử chọn lại ảnh.")
    } catch (_: MlKitException) {
        ReceiptImport.Issue("Chưa đọc được chữ trong ảnh. Hãy chọn ảnh khác hoặc nhập tay.")
    } finally {
        recognizer.close()
    }
}
