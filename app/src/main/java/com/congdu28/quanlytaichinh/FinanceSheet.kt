package com.congdu28.quanlytaichinh

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun FinanceSheet(
    onDismissRequest: () -> Unit,
    title: @Composable () -> Unit,
    text: @Composable () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: @Composable () -> Unit,
    allowDismiss: Boolean = true
) {
    val canDismiss by rememberUpdatedState(allowDismiss)
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true,
        confirmValueChange = { it != SheetValue.Hidden || canDismiss })
    val colors = MaterialTheme.colorScheme
    val dark = LocalFinanceDark.current
    val corners = LocalFinanceAppearance.current.corners
    ModalBottomSheet(
        onDismissRequest = { if (canDismiss) onDismissRequest() },
        sheetState = state,
        sheetMaxWidth = 560.dp,
        shape = RoundedCornerShape(topStart = (corners.largeDp + 4).dp, topEnd = (corners.largeDp + 4).dp),
        scrimColor = if (dark) Color.Black.copy(alpha = .64f) else Color(0xFF0F172A).copy(alpha = .42f),
        containerColor = colors.surface,
        contentColor = colors.onSurface,
        tonalElevation = 0.dp,
        dragHandle = {
            Box(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 11.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.size(34.dp, 4.dp).background(colors.outlineVariant, CircleShape))
            }
        }
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            ProvideTextStyle(MaterialTheme.typography.headlineSmall) { title() }
            Box(Modifier.weight(1f, fill = false).fillMaxWidth().padding(top = 12.dp, bottom = 12.dp)) {
                ProvideTextStyle(MaterialTheme.typography.bodyMedium) { text() }
            }
            HorizontalDivider(color = colors.outlineVariant)
            FlowRow(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                dismissButton()
                confirmButton()
            }
        }
    }
}
