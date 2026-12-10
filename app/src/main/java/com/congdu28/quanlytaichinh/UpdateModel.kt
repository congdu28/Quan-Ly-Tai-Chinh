package com.congdu28.quanlytaichinh

import android.app.Application
import android.content.Context
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.io.File
import java.io.IOException
import java.util.Locale
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal sealed interface UpdateStatus {
    data object Idle : UpdateStatus
    data object Checking : UpdateStatus
    data object Current : UpdateStatus
    data class Available(val update: AppUpdate, val message: String? = null) : UpdateStatus
    data class Downloading(val update: AppUpdate, val percent: Int) : UpdateStatus
    data class Ready(val update: AppUpdate, val apk: File, val message: String? = null) : UpdateStatus
    data class Error(val message: String) : UpdateStatus
}

internal fun shouldShowUpdatePrompt(status: UpdateStatus, dismissedPromptCode: Int): AppUpdate? = when (status) {
    is UpdateStatus.Available -> status.update.takeIf { it.versionCode > dismissedPromptCode }
    is UpdateStatus.Ready -> status.update.takeIf { it.versionCode > dismissedPromptCode }
    else -> null
}

internal fun shouldShowUpdateBanner(status: UpdateStatus, dismissedBannerCode: Int): Boolean = when (status) {
    is UpdateStatus.Downloading, is UpdateStatus.Ready -> true
    is UpdateStatus.Available -> status.update.versionCode > dismissedBannerCode
    else -> false
}

internal fun hasPendingAppUpdate(status: UpdateStatus): Boolean =
    status is UpdateStatus.Available || status is UpdateStatus.Ready

internal fun formatReleaseNotesPreview(raw: String): List<String> = raw
    .lineSequence()
    .map { it.removePrefix("\uFEFF").trim() }
    .filter { it.isNotEmpty() && !it.startsWith("#") }
    .map { line ->
        line.removePrefix("- ")
            .removePrefix("* ")
            .removePrefix("• ")
            .replace("**", "")
            .trim()
    }
    .filter { it.isNotEmpty() }
    .take(6)
    .toList()

internal fun formatApkSizeMb(bytes: Long): String {
    if (bytes < 1024L * 1024L) return "< 1 MB"
    val mb = bytes / (1024.0 * 1024.0)
    return String.format(Locale.US, "%.1f MB", mb)
}

internal class UpdateModel(application: Application) : AndroidViewModel(application) {
    private val updatePrefs = application.getSharedPreferences("app-updates", Context.MODE_PRIVATE)
    private val mutableStatus = MutableStateFlow<UpdateStatus>(UpdateStatus.Idle)
    val status = mutableStatus.asStateFlow()
    private val mutableDismissedPromptCode = MutableStateFlow(updatePrefs.getInt("dismissed_prompt_code", 0))
    val dismissedPromptCode = mutableDismissedPromptCode.asStateFlow()
    private val mutableDismissedBannerCode = MutableStateFlow(0)
    val dismissedBannerCode = mutableDismissedBannerCode.asStateFlow()
    private var lastCheck: Long? = null
    private var task: Job? = null

    fun dismissInAppPrompt(versionCode: Int) {
        if (versionCode > mutableDismissedPromptCode.value) {
            mutableDismissedPromptCode.value = versionCode
            updatePrefs.edit().putInt("dismissed_prompt_code", versionCode).apply()
        }
    }

    fun dismissInAppBanner(versionCode: Int) {
        if (versionCode > mutableDismissedBannerCode.value) {
            mutableDismissedBannerCode.value = versionCode
        }
    }

    fun check(force: Boolean = false) {
        if (task?.isActive == true || (!force && status.value is UpdateStatus.Ready)) return
        val now = SystemClock.elapsedRealtime()
        if (!force && lastCheck?.let { now - it < 30 * 60 * 1000L } == true) return
        lastCheck = now
        if (force) mutableDismissedBannerCode.value = 0
        val existing = status.value as? UpdateStatus.Ready
        mutableStatus.value = UpdateStatus.Checking
        task = viewModelScope.launch {
            try {
                val update = latestGitHubUpdate()
                mutableStatus.value = when {
                    update == null -> UpdateStatus.Current
                    existing?.update == update && existing.apk.isFile -> existing
                    else -> UpdateStatus.Available(update)
                }
                if (!force && update != null) UpdateNotifications.show(getApplication(), update)
            } catch (_: IOException) {
                if (!force && existing == null) {
                    lastCheck = null
                    mutableStatus.value = UpdateStatus.Idle
                } else {
                    mutableStatus.value = existing ?: UpdateStatus.Error("Chưa kiểm tra được. Hãy kiểm tra kết nối và thử lại.")
                }
            }
        }
    }

    fun download() {
        val request = status.value as? UpdateStatus.Available ?: return
        if (task?.isActive == true) return
        mutableStatus.value = UpdateStatus.Downloading(request.update, 0)
        task = viewModelScope.launch {
            mutableStatus.value = try {
                val apk = downloadGitHubUpdate(getApplication(), request.update) { percent ->
                    mutableStatus.value = UpdateStatus.Downloading(request.update, percent)
                }
                UpdateStatus.Ready(request.update, apk)
            } catch (_: InvalidUpdate) {
                request.copy(message = "APK không vượt qua kiểm tra. Hãy kiểm tra bản mới và thử lại.")
            } catch (_: IOException) {
                request.copy(message = "Tải chưa hoàn tất. Hãy kiểm tra kết nối hoặc dung lượng trống rồi thử lại.")
            } catch (_: SecurityException) {
                request.copy(message = "Android chưa cho phép đọc APK. Hãy thử tải lại.")
            }
        }
    }

    fun readyToInstall(): File? = (status.value as? UpdateStatus.Ready)?.apk?.takeIf(File::isFile)

    fun installationMessage(message: String) {
        val ready = status.value as? UpdateStatus.Ready ?: return
        mutableStatus.value = if (ready.apk.isFile) ready.copy(message = message) else UpdateStatus.Available(ready.update, message)
    }
}
