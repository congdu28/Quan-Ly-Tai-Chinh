package com.congdu28.quanlytaichinh

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal enum class FinanceFileAction { BACKUP, CSV, RESTORE }

internal data class FinanceDataFileState(
    val busy: Boolean = false,
    val pendingRestore: FinanceSnapshot? = null,
    val restored: Boolean = false,
    val message: String? = null
)

internal class FinanceDataFiles(
    context: Context,
    private val scope: CoroutineScope,
    private val snapshot: suspend () -> FinanceSnapshot,
    private val replace: (FinanceSnapshot, (Boolean) -> Unit) -> Unit
) {
    private val resolver = context.contentResolver
    private val mutableState = MutableStateFlow(FinanceDataFileState())
    val state = mutableState.asStateFlow()

    fun open(uri: Uri, action: FinanceFileAction) {
        if (state.value.busy) return
        mutableState.value = FinanceDataFileState(busy = true)
        scope.launch {
            mutableState.value = try {
                withContext(Dispatchers.IO) {
                    when (action) {
                        FinanceFileAction.BACKUP -> {
                            val json = FinanceBackup.encode(snapshot())
                            openWritableStream(uri).bufferedWriter(Charsets.UTF_8).use {
                                it.write(json)
                                it.flush()
                            }
                            FinanceDataFileState(message = "Đã lưu bản sao lưu")
                        }
                        FinanceFileAction.CSV -> {
                            val ledger = snapshot().ledger
                            openWritableStream(uri).bufferedWriter(Charsets.UTF_8).use {
                                ledger.writeCsv(it)
                                it.flush()
                            }
                            FinanceDataFileState(message = "Đã xuất lịch sử giao dịch")
                        }
                        FinanceFileAction.RESTORE -> FinanceDataFileState(
                            pendingRestore = FinanceBackup.read(requireNotNull(resolver.openInputStream(uri)))
                        )
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                FinanceDataFileState(message = when (action) {
                    FinanceFileAction.BACKUP -> "Chưa lưu được bản sao lưu. Hãy thử một vị trí khác."
                    FinanceFileAction.CSV -> "Chưa xuất được CSV. Hãy thử một vị trí khác."
                    FinanceFileAction.RESTORE -> "Không đọc được bản sao lưu. Hãy chọn tệp JSON do ứng dụng xuất."
                })
            }
        }
    }

    fun restore() {
        val current = state.value
        if (current.busy) return
        val backup = current.pendingRestore ?: return
        mutableState.value = current.copy(busy = true)
        replace(backup) { ok ->
            mutableState.value = if (ok) FinanceDataFileState(restored = true, message = "Đã khôi phục dữ liệu")
            else current.copy(message = "Chưa khôi phục được dữ liệu. Hãy thử lại.")
        }
    }

    fun dismissRestore() = mutableState.update { if (it.busy) it else FinanceDataFileState() }
    fun consumeMessage(message: String) = mutableState.update { if (it.message == message) it.copy(message = null, restored = false) else it }
    fun unavailable() = mutableState.update { it.copy(message = "Thiết bị chưa mở được trình chọn tệp.") }

    private fun openWritableStream(uri: Uri) =
        listOf("wt", "w", null).firstNotNullOfOrNull { mode ->
            runCatching {
                if (mode == null) resolver.openOutputStream(uri) else resolver.openOutputStream(uri, mode)
            }.getOrNull()
        } ?: throw IllegalStateException("Cannot open output stream for $uri")
}
