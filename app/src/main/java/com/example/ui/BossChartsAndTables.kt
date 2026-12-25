package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BossReportSnapshot
import com.example.data.DailyRevenuePoint
import com.example.data.HourlyStat
import com.example.data.ProductConsolidatedRow
import com.example.data.formatCop

@Composable
fun ChannelMixCard(snapshot: BossReportSnapshot) {
    val total = snapshot.grandTotalRevenue.coerceAtLeast(1L).toFloat()
    val officeColor = MaterialTheme.colorScheme.primary
    val cashColor = MaterialTheme.colorScheme.tertiary
    val contractColor = MaterialTheme.colorScheme.secondary

    val segments = listOf(
        Triple("Oficina (Admin)", snapshot.totalOfficeAmount, officeColor),
        Triple("Dom. efectivo", snapshot.totalDriverCashAmount, cashColor),
        Triple("Contratos", snapshot.totalContractAmount, contractColor),
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "Distribución por canal de venta",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )

            // Stacked horizontal bar
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(20.dp)
                    .clip(RoundedCornerShape(10.dp)),
            ) {
                if (snapshot.grandTotalRevenue <= 0L) {
                    drawRect(color = Color.LightGray.copy(alpha = 0.3f))
                } else {
                    var startX = 0f
                    segments.forEach { (_, amount, color) ->
                        val w = (amount / total) * size.width
                        if (w > 0f) {
                            drawRect(
                                color = color,
                                topLeft = Offset(startX, 0f),
                                size = Size(w, size.height),
                            )
                            startX += w
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                segments.forEach { (label, amount, color) ->
                    val pct = if (snapshot.grandTotalRevenue > 0L) {
                        ((amount * 100) / snapshot.grandTotalRevenue).toInt()
                    } else 0
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(color),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(label, style = MaterialTheme.typography.bodyMedium)
                        }
                        Text(
                            text = "${formatCop(amount)} ($pct%)",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ConsolidatedProductsTableCard(productRows: List<ProductConsolidatedRow>) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Productos vendidos (Oficina vs. Domiciliarios)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Column(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Producto", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.width(126.dp))
                    Text("Ofic.", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.width(46.dp))
                    Text("Dom.", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.width(46.dp))
                    Text("Cont.", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.width(46.dp))
                    Text("Total", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.width(48.dp))
                    Text("Valor ref.", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.width(84.dp))
                }
                productRows.forEachIndexed { idx, row ->
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = row.product.title,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.width(126.dp),
                        )
                        Text(row.officeQty.toString(), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.End, modifier = Modifier.width(46.dp))
                        Text(row.driverCashQty.toString(), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.End, modifier = Modifier.width(46.dp))
                        Text(row.contractQty.toString(), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.End, modifier = Modifier.width(46.dp))
                        Text(
                            text = row.totalQty.toString(),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.End,
                            modifier = Modifier.width(48.dp),
                        )
                        Text(
                            text = formatCop(row.totalAmount),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.End,
                            modifier = Modifier.width(84.dp),
                        )
                    }
                    if (idx < productRows.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    }
                }
            }
        }
    }
}

@Composable
fun ProductRankingChartCard(productRows: List<ProductConsolidatedRow>) {
    val maxQty = (productRows.maxOfOrNull { it.totalQty } ?: 0).coerceAtLeast(1)
    val barColor = MaterialTheme.colorScheme.primary

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Ranking de demanda por producto",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            productRows.sortedByDescending { it.totalQty }.forEach { row ->
                val ratio = row.totalQty.toFloat() / maxQty.toFloat()
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(row.product.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                        Text(
                            text = "${row.totalQty} und. · ${formatCop(row.totalAmount)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp),
                    ) {
                        drawRoundRect(
                            color = Color.LightGray.copy(alpha = 0.25f),
                            cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
                        )
                        if (ratio > 0f) {
                            drawRoundRect(
                                color = barColor,
                                size = Size(size.width * ratio.coerceAtLeast(0.03f), size.height),
                                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HourlyDemandChartCard(hourlyStats: List<HourlyStat>, peakHourLabel: String) {
    val maxCount = (hourlyStats.maxOfOrNull { it.ordersCount } ?: 0).coerceAtLeast(1)
    val activeColor = MaterialTheme.colorScheme.tertiary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Actividad por hora",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Pico: $peakHourLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.tertiary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp),
            ) {
                val count = hourlyStats.size.coerceAtLeast(1)
                val gap = 4.dp.toPx()
                val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(4f)
                hourlyStats.forEachIndexed { i, stat ->
                    val x = i * (barWidth + gap)
                    val hRatio = stat.ordersCount.toFloat() / maxCount.toFloat()
                    val barH = (size.height * hRatio).coerceAtLeast(if (stat.ordersCount > 0) 6.dp.toPx() else 2.dp.toPx())
                    drawRoundRect(
                        color = if (stat.ordersCount > 0) activeColor else trackColor,
                        topLeft = Offset(x, size.height - barH),
                        size = Size(barWidth, barH),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("6 AM", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("12 PM", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("5 PM", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("9 PM", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun DailyTrendChartCard(dailySeries: List<DailyRevenuePoint>) {
    val maxVal = (dailySeries.maxOfOrNull { it.totalRevenue } ?: 0L).coerceAtLeast(1L)
    val barColor = MaterialTheme.colorScheme.secondary

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Tendencia de ingresos diarios",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            if (dailySeries.isEmpty()) {
                Text(
                    text = "Aún no hay movimientos registrados en este periodo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp),
                ) {
                    val count = dailySeries.size
                    val gap = 6.dp.toPx()
                    val barW = ((size.width - gap * (count - 1)) / count).coerceAtLeast(8f)
                    dailySeries.forEachIndexed { idx, pt ->
                        val ratio = pt.totalRevenue.toFloat() / maxVal.toFloat()
                        val h = (size.height * ratio).coerceAtLeast(4.dp.toPx())
                        val x = idx * (barW + gap)
                        drawRoundRect(
                            color = barColor,
                            topLeft = Offset(x, size.height - h),
                            size = Size(barW, h),
                            cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        dailySeries.first().shortLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (dailySeries.size > 2) {
                        Text(
                            dailySeries[dailySeries.size / 2].shortLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        dailySeries.last().shortLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
