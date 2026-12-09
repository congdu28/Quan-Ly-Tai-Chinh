package com.congdu28.quanlytaichinh

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CustomCategoriesSheet(
    catalog: CategoryCatalog,
    onUpdate: (CategoryCatalog) -> Unit,
    dismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var selectedType by remember { mutableStateOf(EntryType.EXPENSE) }
    var editingName by remember { mutableStateOf<String?>(null) }
    var nameInput by remember { mutableStateOf("") }
    var keywordsInput by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    val customItems = remember(catalog, selectedType) { catalog.customFor(selectedType) }

    fun resetForm() {
        editingName = null
        nameInput = ""
        keywordsInput = ""
        error = null
    }

    fun saveCategory() {
        catalog.upsert(selectedType, nameInput, keywordsInput, editingName)
            .onSuccess { updated ->
                onUpdate(updated)
                resetForm()
            }
            .onFailure { ex -> error = ex.message }
    }

    FinanceSheet(
        onDismissRequest = dismiss,
        title = { Text("Danh mục thu / chi") },
        text = {
            DialogFields {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(colors.surfaceContainerLow)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(EntryType.EXPENSE, EntryType.INCOME).forEach { type ->
                        val selected = selectedType == type
                        Box(
                            Modifier
                                .weight(1f)
                                .heightIn(min = 38.dp)
                                .clip(CircleShape)
                                .background(if (selected) colors.primaryContainer else Color.Transparent)
                                .clickable(role = Role.Tab) {
                                    selectedType = type
                                    resetForm()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                type.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                            )
                        }
                    }
                }

                Text(
                    if (editingName == null) "Thêm danh mục riêng" else "Đang sửa: $editingName",
                    style = MaterialTheme.typography.titleMedium
                )
                FinanceField(
                    value = nameInput,
                    change = { nameInput = it.take(36); error = null },
                    label = "Tên danh mục (VD: Cà phê, Học tập)",
                    modifier = Modifier.testTag("custom-category-name")
                )
                FinanceField(
                    value = keywordsInput,
                    change = { keywordsInput = it.take(180); error = null },
                    label = "Từ khóa giọng nói (phân cách dấu phẩy)",
                    modifier = Modifier.testTag("custom-category-keywords"),
                    placeholder = { Text("VD: highland, matcha, trà đá") }
                )
                error?.let { Text(it, color = colors.error, style = MaterialTheme.typography.bodySmall) }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = ::saveCategory,
                        shape = CircleShape,
                        modifier = Modifier.testTag("save-custom-category")
                    ) { Text(if (editingName == null) "Thêm danh mục" else "Lưu thay đổi") }
                    if (editingName != null) {
                        TextButton(onClick = ::resetForm) { Text("Hủy sửa") }
                    }
                }

                HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.65f))

                Text("Danh mục bạn đã tạo (${customItems.size})", style = MaterialTheme.typography.titleMedium)
                if (customItems.isEmpty()) {
                    Text(
                        "Chưa có danh mục tùy chỉnh nào. Từ khóa bạn thêm sẽ giúp tính năng nói khoản chi và đọc thông báo ngân hàng tự chọn đúng danh mục.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                } else {
                    customItems.forEach { item ->
                        Surface(
                            shape = RoundedCornerShape(LocalFinanceAppearance.current.corners.smallDp.dp),
                            color = colors.surfaceContainerLow
                        ) {
                            Column(
                                Modifier.fillMaxWidth().padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(item.name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                                    TextButton(onClick = {
                                        editingName = item.name
                                        nameInput = item.name
                                        keywordsInput = item.keywords.joinToString(", ")
                                        error = null
                                    }) { Text("Sửa") }
                                    TextButton(onClick = {
                                        onUpdate(catalog.remove(selectedType, item.name))
                                        if (editingName == item.name) resetForm()
                                    }) { Text("Xóa", color = colors.error) }
                                }
                                if (item.keywords.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        item.keywords.forEach { kw ->
                                            StatusBadge(kw, false)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Text("Danh mục mặc định", style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    selectedType.categories.forEach { name -> StatusBadge(name, false) }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = dismiss) { Text("Đóng") } }
    )
}
