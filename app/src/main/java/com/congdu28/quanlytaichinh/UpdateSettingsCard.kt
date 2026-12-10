package com.congdu28.quanlytaichinh

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
internal fun UpdateSettingsCard(
    updates: UpdateModel,
    notificationsEnabled: Boolean,
    enableNotifications: () -> Unit,
    install: () -> Unit
) {
    val status by updates.status.collectAsStateWithLifecycle()
    val colors = MaterialTheme.colorScheme
    val dark = LocalFinanceDark.current
    val compact = LocalFinanceAppearance.current.density == UiDensity.COMPACT
    val pad = if (compact) 12.dp else 16.dp
    val corners = LocalFinanceAppearance.current.corners

    val (badgeText, badgeActive) = when (val value = status) {
        UpdateStatus.Idle -> "v${BuildConfig.VERSION_NAME}" to false
        UpdateStatus.Checking -> "Đang kiểm tra" to false
        UpdateStatus.Current -> "Mới nhất" to true
        is UpdateStatus.Available -> "Có v${value.update.versionName}" to true
        is UpdateStatus.Downloading -> "${value.percent}%" to true
        is UpdateStatus.Ready -> "Sẵn sàng cài" to true
        is UpdateStatus.Error -> "v${BuildConfig.VERSION_NAME}" to false
    }
    val hasPending = hasPendingAppUpdate(status)

    FinanceCard {
        Column(Modifier.fillMaxWidth()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = pad, vertical = pad),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FinanceSymbol(
                    Icons.Default.Refresh,
                    if (hasPending) colors.primaryContainer else colors.secondaryContainer,
                    if (hasPending) colors.onPrimaryContainer else colors.onSecondaryContainer
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    SettingsTitleRow("Cập nhật ứng dụng", badge = badgeText, badgeActive = badgeActive)
                    Text(
                        "Đang dùng v${BuildConfig.VERSION_NAME} (bản dựng ${BuildConfig.VERSION_CODE})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                }
            }

            val boxColor = when (status) {
                is UpdateStatus.Available, is UpdateStatus.Ready ->
                    colors.primaryContainer.copy(alpha = if (dark) 0.34f else 0.44f)
                UpdateStatus.Current ->
                    colors.primaryContainer.copy(alpha = if (dark) 0.24f else 0.36f)
                is UpdateStatus.Error ->
                    colors.errorContainer.copy(alpha = if (dark) 0.38f else 0.55f)
                else -> colors.surfaceContainerLow
            }
            val boxBorder = when (status) {
                is UpdateStatus.Available, is UpdateStatus.Ready ->
                    BorderStroke(1.dp, colors.primary.copy(alpha = 0.35f))
                UpdateStatus.Current ->
                    BorderStroke(1.dp, colors.primary.copy(alpha = 0.22f))
                else -> BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.5f))
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = pad),
                shape = RoundedCornerShape(corners.smallDp.dp),
                color = boxColor,
                border = boxBorder
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 11.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    when (val value = status) {
                        UpdateStatus.Idle -> {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Info, null, Modifier.size(16.dp), tint = colors.onSurfaceVariant)
                                Text(
                                    "Tự động kiểm tra bản phát hành mới từ GitHub.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurfaceVariant
                                )
                            }
                        }
                        UpdateStatus.Checking -> {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                                Text(
                                    "Đang kiểm tra bản phát hành mới trên GitHub…",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                        UpdateStatus.Current -> {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Check, null, Modifier.size(17.dp), tint = colors.onPrimaryContainer)
                                Text(
                                    "Bạn đang dùng phiên bản mới nhất.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onPrimaryContainer,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                        is UpdateStatus.Available -> {
                            val notesPreview = formatReleaseNotesPreview(value.update.notes).take(3)
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "Đã có phiên bản mới v${value.update.versionName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.onPrimaryContainer
                                )
                                Text(
                                    formatApkSizeMb(value.update.apk.size),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.onPrimaryContainer.copy(alpha = 0.8f)
                                )
                            }
                            if (notesPreview.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    notesPreview.forEach { line ->
                                        Text(
                                            "• $line",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.onPrimaryContainer.copy(alpha = 0.9f),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            value.message?.let {
                                Text(it, style = MaterialTheme.typography.bodyMedium, color = colors.error)
                            }
                            Button(
                                onClick = updates::download,
                                shape = CircleShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 46.dp)
                            ) {
                                Text("Tải bản cập nhật v${value.update.versionName}")
                            }
                        }
                        is UpdateStatus.Downloading -> {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Đang tải v${value.update.versionName}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    "${value.percent}%",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            LinearProgressIndicator(
                                progress = { value.percent / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(CircleShape)
                            )
                        }
                        is UpdateStatus.Ready -> {
                            Text(
                                "v${value.update.versionName} đã tải xong",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onPrimaryContainer
                            )
                            value.message?.let {
                                Text(it, style = MaterialTheme.typography.bodyMedium, color = colors.onPrimaryContainer)
                            }
                            Button(
                                onClick = install,
                                shape = CircleShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 46.dp)
                            ) {
                                Text("Cài đặt ngay")
                            }
                        }
                        is UpdateStatus.Error -> {
                            Text(
                                value.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onErrorContainer
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(if (compact) 10.dp else 12.dp))
            HorizontalDivider(
                Modifier.padding(horizontal = pad),
                color = colors.outlineVariant.copy(alpha = 0.65f)
            )

            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = pad, vertical = if (compact) 10.dp else 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "Thông báo cập nhật",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        "Báo ngay trong app và qua thông báo máy khi có bản mới",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant
                    )
                }
                if (notificationsEnabled) {
                    StatusBadge("Đã bật", true)
                } else {
                    OutlinedButton(
                        onClick = enableNotifications,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, colors.outlineVariant),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text("Bật")
                    }
                }
            }

            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(start = pad, end = pad, bottom = pad)
            ) {
                val canCheck = status !is UpdateStatus.Checking && status !is UpdateStatus.Downloading
                if (hasPending) {
                    OutlinedButton(
                        onClick = { updates.check(force = true) },
                        enabled = canCheck,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, colors.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 44.dp)
                    ) {
                        Text("Kiểm tra lại")
                    }
                } else {
                    FilledTonalButton(
                        onClick = { updates.check(force = true) },
                        enabled = canCheck,
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 46.dp)
                    ) {
                        Icon(Icons.Default.Refresh, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Kiểm tra bản mới")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun InAppUpdateBanner(
    status: UpdateStatus,
    onDownload: () -> Unit,
    onInstall: () -> Unit,
    onDetails: () -> Unit,
    onDismiss: (Int) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val dark = LocalFinanceDark.current
    val corners = LocalFinanceAppearance.current.corners
    val compact = LocalFinanceAppearance.current.density == UiDensity.COMPACT
    val pad = if (compact) 12.dp else 14.dp

    val update = when (status) {
        is UpdateStatus.Available -> status.update
        is UpdateStatus.Downloading -> status.update
        is UpdateStatus.Ready -> status.update
        else -> return
    }

    val title = when (status) {
        is UpdateStatus.Available -> "Có bản cập nhật mới v${update.versionName}"
        is UpdateStatus.Downloading -> "Đang tải v${update.versionName} · ${status.percent}%"
        is UpdateStatus.Ready -> "v${update.versionName} sẵn sàng cài đặt"
        else -> ""
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("in-app-update-banner"),
        shape = RoundedCornerShape(corners.mediumDp.dp),
        color = colors.primaryContainer.copy(alpha = if (dark) 0.42f else 0.56f),
        border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.38f)),
        shadowElevation = if (dark) 0.dp else 1.dp
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(pad),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FinanceSymbol(Icons.Default.Refresh, colors.primary, colors.onPrimary)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onPrimaryContainer
                    )
                    Text(
                        "Đang dùng v${BuildConfig.VERSION_NAME} · ${formatApkSizeMb(update.apk.size)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onPrimaryContainer.copy(alpha = 0.85f)
                    )
                }
                if (status is UpdateStatus.Available) {
                    IconButton(
                        onClick = { onDismiss(update.versionCode) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Ẩn thông báo cập nhật",
                            modifier = Modifier.size(18.dp),
                            tint = colors.onPrimaryContainer
                        )
                    }
                }
            }

            if (status is UpdateStatus.Downloading) {
                LinearProgressIndicator(
                    progress = { status.percent / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                )
            }

            if (status is UpdateStatus.Available || status is UpdateStatus.Ready) {
                val largeFont = LocalDensity.current.fontScale > 1.3f
                if (largeFont) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = if (status is UpdateStatus.Ready) onInstall else onDownload,
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (status is UpdateStatus.Ready) "Cài đặt ngay" else "Tải ngay")
                        }
                        if (status is UpdateStatus.Available) {
                            TextButton(onClick = onDetails, modifier = Modifier.fillMaxWidth()) {
                                Text("Xem điểm mới", color = colors.onPrimaryContainer)
                            }
                        }
                    }
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Button(
                            onClick = if (status is UpdateStatus.Ready) onInstall else onDownload,
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Text(if (status is UpdateStatus.Ready) "Cài đặt ngay" else "Tải ngay")
                        }
                        if (status is UpdateStatus.Available) {
                            Box(Modifier.align(Alignment.CenterVertically)) {
                                TextButton(onClick = onDetails) {
                                    Text("Xem điểm mới", color = colors.onPrimaryContainer)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun InAppUpdateSheet(
    status: UpdateStatus,
    onDownload: () -> Unit,
    onInstall: () -> Unit,
    onDismiss: (Int) -> Unit
) {
    val update = when (status) {
        is UpdateStatus.Available -> status.update
        is UpdateStatus.Downloading -> status.update
        is UpdateStatus.Ready -> status.update
        else -> return
    }
    val colors = MaterialTheme.colorScheme
    val corners = LocalFinanceAppearance.current.corners
    val notes = formatReleaseNotesPreview(update.notes)

    FinanceSheet(
        onDismissRequest = { onDismiss(update.versionCode) },
        title = { Text("Có bản cập nhật mới v${update.versionName}") },
        text = {
            DialogFields {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(Modifier.align(Alignment.CenterVertically)) {
                        StatusBadge("v${BuildConfig.VERSION_NAME}", false)
                    }
                    Text(
                        "→",
                        Modifier.align(Alignment.CenterVertically),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.onSurfaceVariant
                    )
                    Box(Modifier.align(Alignment.CenterVertically)) {
                        StatusBadge("v${update.versionName}", true)
                    }
                    Text(
                        formatApkSizeMb(update.apk.size),
                        Modifier.align(Alignment.CenterVertically),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant
                    )
                }

                if (notes.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(corners.smallDp.dp),
                        color = colors.surfaceContainerLow,
                        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.6f))
                    ) {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                "Điểm mới",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.primary
                            )
                            notes.forEach { line ->
                                Text(
                                    "• $line",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurface
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        "Phiên bản mới đã sẵn sàng trên GitHub. Cập nhật trực tiếp vẫn giữ nguyên toàn bộ dữ liệu hiện có.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                }

                when (status) {
                    is UpdateStatus.Downloading -> {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                "Đang tải APK… ${status.percent}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.primary
                            )
                            LinearProgressIndicator(
                                progress = { status.percent / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(CircleShape)
                            )
                        }
                    }
                    is UpdateStatus.Available -> {
                        status.message?.let {
                            Text(it, style = MaterialTheme.typography.bodyMedium, color = colors.error)
                        }
                    }
                    is UpdateStatus.Ready -> {
                        status.message?.let {
                            Text(it, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                        }
                    }
                    else -> Unit
                }
            }
        },
        confirmButton = {
            when (status) {
                is UpdateStatus.Available -> Button(onClick = onDownload) { Text("Tải và cập nhật") }
                is UpdateStatus.Downloading -> Button(enabled = false, onClick = {}) { Text("Đang tải ${status.percent}%") }
                is UpdateStatus.Ready -> Button(onClick = onInstall) { Text("Cài đặt ngay") }
                else -> Unit
            }
        },
        dismissButton = {
            TextButton(onClick = { onDismiss(update.versionCode) }) {
                Text(if (status is UpdateStatus.Downloading) "Thu gọn" else "Để sau")
            }
        }
    )
}
