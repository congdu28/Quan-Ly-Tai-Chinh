package com.congdu28.quanlytaichinh

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import com.google.mlkit.common.MlKitException
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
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
    data class Ready(
        val draft: ReceiptDraft,
        val timeMinutes: Int = -1,
        val suggestedType: EntryType? = null
    ) : ReceiptImport
    data class Issue(val message: String) : ReceiptImport
}

internal suspend fun scanReceipt(context: Context, photo: Uri, today: LocalDate): ReceiptImport {
    val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    return try {
        val initialImage = withContext(Dispatchers.IO) { InputImage.fromFilePath(context, photo) }
        val initialResult = recognizer.process(initialImage).await()
        var best = evaluateVisionText(initialResult, today)

        if (best == null || best.draft.amount == null) {
            val bitmap = withContext(Dispatchers.IO) { decodeScaledBitmap(context, photo, maxSide = 2048) }
            if (bitmap != null) {
                try {
                    if (best == null) {
                        val baseBitmapResult = recognizer.process(InputImage.fromBitmap(bitmap, 0)).await()
                        best = pickBetterScan(best, evaluateVisionText(baseBitmapResult, today))
                    }
                    if (best == null || best.draft.amount == null) {
                        for (angle in listOf(90f, 270f)) {
                            val rotated = rotateBitmap(bitmap, angle)
                            try {
                                val rotResult = recognizer.process(InputImage.fromBitmap(rotated, 0)).await()
                                best = pickBetterScan(best, evaluateVisionText(rotResult, today))
                                if (best?.draft?.amount != null) break
                            } finally {
                                rotated.recycle()
                            }
                        }
                    }
                } finally {
                    bitmap.recycle()
                }
            }
        }

        val resolved = best
        if (resolved == null) ReceiptImport.Issue("Không tìm thấy chữ trong ảnh. Hãy chọn ảnh rõ hơn.")
        else ReceiptImport.Ready(resolved.draft, resolved.timeMinutes, resolved.suggestedType)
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

private fun evaluateVisionText(visionText: Text, today: LocalDate): ReceiptScanResult? {
    val positioned = visionText.textBlocks.flatMap { block ->
        block.lines.mapNotNull { line ->
            val box = line.boundingBox ?: return@mapNotNull null
            val clean = line.text.trim()
            if (clean.isEmpty()) null else PositionedOcrLine(clean, box.left, box.top, box.right, box.bottom)
        }
    }
    val rowText = reconstructOcrRows(positioned)
    val rawText = visionText.text
    if (rowText.isBlank() && rawText.isBlank()) return null
    val fromRows = if (rowText.isNotBlank()) parseReceiptDetailed(rowText, today) else null
    val fromRaw = if (rawText.isNotBlank()) parseReceiptDetailed(rawText, today) else null
    return pickBetterScan(fromRows, fromRaw)
}

private fun pickBetterScan(first: ReceiptScanResult?, second: ReceiptScanResult?): ReceiptScanResult? {
    if (first == null) return second
    if (second == null) return first
    fun score(result: ReceiptScanResult): Int {
        var points = 0
        if (result.draft.amount != null) points += 4
        if (result.draft.day != null) points += 2
        if (result.draft.note.isNotBlank()) points += 1
        if (result.timeMinutes in 0..1439) points += 1
        return points
    }
    return if (score(second) > score(first)) second else first
}

internal fun decodeScaledBitmap(context: Context, uri: Uri, maxSide: Int): Bitmap? {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            val largest = maxOf(info.size.width, info.size.height)
            if (largest > maxSide) {
                val ratio = maxSide.toFloat() / largest
                decoder.setTargetSize(
                    (info.size.width * ratio).toInt().coerceAtLeast(1),
                    (info.size.height * ratio).toInt().coerceAtLeast(1)
                )
            }
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
    }
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    val largest = maxOf(bounds.outWidth, bounds.outHeight)
    if (largest <= 0) return null
    var sample = 1
    while (largest / (sample * 2) >= maxSide) {
        sample *= 2
    }
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    return context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
}

private fun rotateBitmap(bitmap: Bitmap, degrees: Float): Bitmap {
    val matrix = Matrix().apply { postRotate(degrees) }
    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
}
