package com.congdu28.quanlytaichinh

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
internal fun UpdateSettingsCard(updates: UpdateModel, notificationsEnabled: Boolean,
                                enableNotifications: () -> Unit, install: () -> Unit) {
    val status by updates.status.collectAsStateWithLifecycle()
    SettingsPanel(Icons.Default.Refresh, "Cập nhật ứng dụng", "Phiên bản đang dùng v${BuildConfig.VERSION_NAME}") {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            when (val value = status) {
                UpdateStatus.Idle -> Unit
                UpdateStatus.Checking -> Text("Đang kiểm tra trên GitHub…")
                UpdateStatus.Current -> Text("Bạn đang dùng phiên bản mới nhất.")
                is UpdateStatus.Available -> {
                    Text("Đã có v${value.update.versionName}", fontWeight = FontWeight.SemiBold)
                    value.message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    Button(onClick = updates::download) { Text("Tải APK từ GitHub") }
                }
                is UpdateStatus.Downloading -> {
                    Text("Đang tải v${value.update.versionName} · ${value.percent}%")
                    LinearProgressIndicator(progress = { value.percent / 100f }, modifier = Modifier.fillMaxWidth())
                }
                is UpdateStatus.Ready -> {
                    Text("v${value.update.versionName} đã tải xong")
                    value.message?.let { Text(it) }
                    Button(onClick = install) { Text("Cài đặt") }
                }
                is UpdateStatus.Error -> Text(value.message, color = MaterialTheme.colorScheme.error)
            }
            FinanceSecondaryButton("Kiểm tra bản mới", { updates.check(force = true) },
                enabled = status !is UpdateStatus.Checking && status !is UpdateStatus.Downloading)
            if (notificationsEnabled) Text("Thông báo bản mới đã bật.")
            else {
                Text("Bật thông báo để biết khi có bản mới.")
                TextButton(onClick = enableNotifications) { Text("Bật thông báo cập nhật") }
            }
        }
    }
}
