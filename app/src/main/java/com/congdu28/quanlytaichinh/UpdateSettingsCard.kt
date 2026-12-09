package com.congdu28.quanlytaichinh

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun UpdateSettingsCard(
    updates: UpdateModel,
    notificationsEnabled: Boolean,
    enableNotifications: () -> Unit,
    install: () -> Unit
) {
    val status by updates.status.collectAsStateWithLifecycle()
    val colors = MaterialTheme.colorScheme
    val compact = LocalFinanceAppearance.current.density == UiDensity.COMPACT
    val pad = if (compact) 12.dp else 16.dp
    FinanceCard {
        Column(
            Modifier.fillMaxWidth().padding(pad),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FinanceSymbol(Icons.Default.Refresh, colors.secondaryContainer, colors.onSecondaryContainer)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Text("Cập nhật ứng dụng", style = MaterialTheme.typography.titleMedium)
                        StatusBadge("v${BuildConfig.VERSION_NAME}", false)
                    }
                    Text(
                        "Phiên bản đang dùng v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                }
            }

            if (status !is UpdateStatus.Idle) {
                Surface(
                    shape = RoundedCornerShape(LocalFinanceAppearance.current.corners.smallDp.dp),
                    color = colors.surfaceContainerLow
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        when (val value = status) {
                            UpdateStatus.Idle -> Unit
                            UpdateStatus.Checking -> Text("Đang kiểm tra trên GitHub…")
                            UpdateStatus.Current -> Text("Bạn đang dùng phiên bản mới nhất.", color = colors.primary, fontWeight = FontWeight.Medium)
                            is UpdateStatus.Available -> {
                                Text("Đã có v${value.update.versionName}", fontWeight = FontWeight.SemiBold)
                                value.message?.let { Text(it, color = colors.error) }
                                Button(onClick = updates::download, shape = CircleShape) { Text("Tải APK từ GitHub") }
                            }
                            is UpdateStatus.Downloading -> {
                                Text("Đang tải v${value.update.versionName} · ${value.percent}%")
                                LinearProgressIndicator(progress = { value.percent / 100f }, modifier = Modifier.fillMaxWidth())
                            }
                            is UpdateStatus.Ready -> {
                                Text("v${value.update.versionName} đã tải xong", fontWeight = FontWeight.SemiBold)
                                value.message?.let { Text(it) }
                                Button(onClick = install, shape = CircleShape) { Text("Cài đặt") }
                            }
                            is UpdateStatus.Error -> Text(value.message, color = colors.error)
                        }
                    }
                }
            }

            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FinanceSecondaryButton(
                    "Kiểm tra bản mới",
                    { updates.check(force = true) },
                    enabled = status !is UpdateStatus.Checking && status !is UpdateStatus.Downloading
                )
                Box(Modifier.align(Alignment.CenterVertically)) {
                    if (notificationsEnabled) {
                        StatusBadge("Thông báo đã bật", true)
                    } else {
                        TextButton(onClick = enableNotifications) { Text("Bật thông báo cập nhật") }
                    }
                }
            }
        }
    }
}
