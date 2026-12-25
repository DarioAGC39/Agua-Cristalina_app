package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.WaterOrder
import com.example.data.formatCop
import com.example.data.summarizeOrdersLoad

@Composable
fun MultiOrderSelectionHeader(
    totalPendingCount: Int,
    selectedCount: Int,
    onToggleSelectAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val allSelected = totalPendingCount > 0 && selectedCount == totalPendingCount
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selectedCount > 0) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (selectedCount > 0) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            },
        ),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = Icons.Outlined.SelectAll,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (selectedCount > 0) {
                        "$selectedCount de $totalPendingCount seleccionado(s) para esta salida"
                    } else {
                        "Marca varios pedidos para llevarlos en una sola salida"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = if (selectedCount > 0) FontWeight.SemiBold else FontWeight.Normal,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            TextButton(
                onClick = onToggleSelectAll,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("select_all_pending_button"),
            ) {
                Text(
                    text = if (allSelected) "Quitar" else "Todos",
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
fun BatchClaimBottomBar(
    selectedOrders: List<WaterOrder>,
    isBusy: Boolean,
    onClearSelection: () -> Unit,
    onClaimSelected: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val count = selectedOrders.size
    val totalAmount = selectedOrders.sumOf { it.totalAmount }
    val loadSummary = summarizeOrdersLoad(selectedOrders)

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 8.dp,
        shadowElevation = 10.dp,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (count == 1) {
                            "1 pedido seleccionado · ${formatCop(totalAmount)}"
                        } else {
                            "$count pedidos en tu salida · ${formatCop(totalAmount)}"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (loadSummary.isNotBlank()) {
                        Text(
                            text = "Carga total: $loadSummary",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                IconButton(
                    onClick = onClearSelection,
                    enabled = !isBusy,
                    modifier = Modifier.testTag("clear_selected_orders_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Quitar selección",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Button(
                onClick = onClaimSelected,
                enabled = count > 0 && !isBusy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("claim_selected_orders_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.LocalShipping,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = when {
                        isBusy -> "Asignando pedidos..."
                        count == 1 -> "Tomar pedido"
                        else -> "Tomar $count pedidos juntos"
                    },
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
fun ActiveRouteLoadCard(
    enRouteOrders: List<WaterOrder>,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val totalCash = enRouteOrders.sumOf { it.totalAmount }
    val loadSummary = summarizeOrdersLoad(enRouteOrders)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("active_route_load_card"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Inventory2,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Carga de tu salida (${enRouteOrders.size} paradas)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Total a recaudar en efectivo: ${formatCop(totalCash)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IconButton(
                    onClick = { copyTripSummaryToClipboard(context, enRouteOrders, loadSummary, totalCash) },
                    modifier = Modifier.testTag("copy_trip_load_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = "Copiar resumen de carga",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = loadSummary.ifBlank { "Sin productos" },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                )
            }
        }
    }
}

private fun copyTripSummaryToClipboard(
    context: Context,
    orders: List<WaterOrder>,
    loadSummary: String,
    totalCash: Long,
) {
    val lines = buildString {
        appendLine("Resumen de salida Agua Cristalina (${orders.size} paradas)")
        appendLine("Carga total: $loadSummary")
        appendLine("Efectivo total: ${formatCop(totalCash)}")
        appendLine()
        orders.forEachIndexed { index, order ->
            appendLine("${index + 1}. ${order.customerName} — ${order.deliveryAddress}")
            appendLine("   ${order.itemsSummary()} (${formatCop(order.totalAmount)})")
        }
    }.trim()
    val clipboard = context.getSystemService(ClipboardManager::class.java)
    clipboard?.setPrimaryClip(ClipData.newPlainText("Resumen de salida", lines))
    Toast.makeText(context, "Resumen de carga copiado", Toast.LENGTH_SHORT).show()
}
