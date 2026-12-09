package com.congdu28.quanlytaichinh

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

private val ChartPaletteLight = listOf(
    Color(0xFF4338CA), Color(0xFF0F766E), Color(0xFFD97706),
    Color(0xFFBE185D), Color(0xFF0284C7), Color(0xFF7C3AED),
    Color(0xFF059669), Color(0xFFE11D48)
)

private val ChartPaletteDark = listOf(
    Color(0xFFA5B4FC), Color(0xFF5EEAD4), Color(0xFFFCD34D),
    Color(0xFFF9A8D4), Color(0xFF7DD3FC), Color(0xFFC4B5FD),
    Color(0xFF6EE7B7), Color(0xFFFDA4AF)
)

@Composable
internal fun ExpenseDonutChart(
    shares: List<CategoryShare>,
    totalSpent: Long,
    modifier: Modifier = Modifier
) {
    val dark = LocalFinanceDark.current
    val colors = MaterialTheme.colorScheme
    val palette = if (dark) ChartPaletteDark else ChartPaletteLight
    val hidden = LocalPrivacy.current.hideSpendingAmounts

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            Modifier.fillMaxWidth().height(190.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.size(174.dp)) {
                val strokeWidth = 26.dp.toPx()
                val inset = strokeWidth / 2f
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                val topLeft = Offset(inset, inset)
                if (shares.isEmpty()) {
                    drawArc(
                        color = colors.surfaceContainerHighest,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth)
                    )
                } else {
                    var start = -90f
                    val gap = if (shares.size > 1) 2.5f else 0f
                    shares.forEachIndexed { index, item ->
                        val sweep = (item.sharePercent / 100f * 360f - gap).coerceAtLeast(1.5f)
                        drawArc(
                            color = palette[index % palette.size],
                            startAngle = start,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                        )
                        start += item.sharePercent / 100f * 360f
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Tổng chi", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                Text(
                    displayMoney(totalSpent, hidden),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }
        }

        if (shares.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                shares.forEachIndexed { index, item ->
                    val swatch = palette[index % palette.size]
                    val deltaLabel = when {
                        item.changePercent == null -> "Mới"
                        item.changePercent > 0 -> "+${item.changePercent}%"
                        else -> "${item.changePercent}%"
                    }
                    val deltaColor = when {
                        item.changePercent == null -> colors.primary
                        item.changePercent > 0 -> colors.error
                        item.changePercent < 0 -> if (dark) Color(0xFF6EE7B7) else Color(0xFF0F766E)
                        else -> colors.onSurfaceVariant
                    }
                    Surface(
                        shape = RoundedCornerShape(LocalFinanceAppearance.current.corners.smallDp.dp),
                        color = colors.surfaceContainerLow
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 11.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            Box(Modifier.size(11.dp).clip(CircleShape).background(swatch))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    item.category,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${item.sharePercent.roundToInt()}% · So kỳ trước: $deltaLabel",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = deltaColor
                                )
                            }
                            Text(
                                displayMoney(item.current, hidden),
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun CashflowBarChart(
    title: String,
    buckets: List<CashflowBucket>,
    netLabel: String,
    netAmount: Long,
    modifier: Modifier = Modifier
) {
    val dark = LocalFinanceDark.current
    val colors = MaterialTheme.colorScheme
    val hidden = LocalPrivacy.current.hideSpendingAmounts
    val incomeColor = if (dark) Color(0xFF6EE7B7) else Color(0xFF0F766E)
    val expenseColor = if (dark) Color(0xFFFCA5A5) else Color(0xFFC2413B)
    val maxVal = buckets.maxOfOrNull { maxOf(it.income, it.expense) }?.coerceAtLeast(1L) ?: 1L
    val dense = buckets.size >= 10

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                ChartLegendDot(incomeColor, "Thu")
                ChartLegendDot(expenseColor, "Chi")
            }
        }

        Surface(
            shape = RoundedCornerShape(LocalFinanceAppearance.current.corners.mediumDp.dp),
            color = colors.surfaceContainerLow
        ) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = if (dense) 8.dp else 12.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Canvas(Modifier.fillMaxWidth().height(132.dp)) {
                    val gridColor = colors.outlineVariant.copy(alpha = 0.5f)
                    for (step in 0..2) {
                        val y = size.height * (step / 2f)
                        drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                    }
                    if (buckets.isEmpty()) return@Canvas
                    val slotWidth = size.width / buckets.size
                    val barWidth = (slotWidth * (if (dense) 0.34f else 0.28f))
                        .coerceIn(if (dense) 4.dp.toPx() else 8.dp.toPx(), if (dense) 10.dp.toPx() else 18.dp.toPx())
                    val gap = if (dense) 2.dp.toPx() else 4.dp.toPx()
                    val radius = CornerRadius((if (dense) 2.5.dp else 4.dp).toPx(), (if (dense) 2.5.dp else 4.dp).toPx())

                    buckets.forEachIndexed { index, bucket ->
                        val centerX = slotWidth * index + slotWidth / 2f
                        val incomeHeight = (bucket.income.toFloat() / maxVal.toFloat() * (size.height - 6.dp.toPx()))
                            .coerceAtLeast(if (bucket.income > 0) 4.dp.toPx() else 0f)
                        val expenseHeight = (bucket.expense.toFloat() / maxVal.toFloat() * (size.height - 6.dp.toPx()))
                            .coerceAtLeast(if (bucket.expense > 0) 4.dp.toPx() else 0f)

                        if (incomeHeight > 0f) {
                            drawRoundRect(
                                color = incomeColor,
                                topLeft = Offset(centerX - gap / 2f - barWidth, size.height - incomeHeight),
                                size = Size(barWidth, incomeHeight),
                                cornerRadius = radius
                            )
                        }
                        if (expenseHeight > 0f) {
                            drawRoundRect(
                                color = expenseColor,
                                topLeft = Offset(centerX + gap / 2f, size.height - expenseHeight),
                                size = Size(barWidth, expenseHeight),
                                cornerRadius = radius
                            )
                        }
                    }
                }
                Row(Modifier.fillMaxWidth()) {
                    buckets.forEach { bucket ->
                        Text(
                            bucket.label,
                            Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            softWrap = false,
                            fontWeight = if (bucket.highlight) FontWeight.Bold else FontWeight.Normal,
                            color = if (bucket.highlight) colors.primary else colors.onSurfaceVariant
                        )
                    }
                }
            }
        }

        val netPositive = netAmount >= 0L
        Surface(
            shape = RoundedCornerShape(LocalFinanceAppearance.current.corners.smallDp.dp),
            color = colors.surfaceContainerLow
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(netLabel, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                Text(
                    if (hidden) "•••••• ₫" else (if (netPositive) "+" else "−") + money(kotlin.math.abs(netAmount)),
                    style = MaterialTheme.typography.titleMedium,
                    color = if (netPositive) incomeColor else expenseColor
                )
            }
        }
    }
}

@Composable
private fun ChartLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
