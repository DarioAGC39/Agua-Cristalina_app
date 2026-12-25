package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.BuildCircle
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CompanyPricing
import com.example.data.DailySummary
import com.example.data.DriverAccessoryPricing
import com.example.data.OrderStatus
import com.example.data.UiState
import com.example.data.WaterOrder
import com.example.data.WaterProduct
import com.example.data.formatCop
import com.example.data.formatDayLabel
import com.example.data.formatTimeShort
import com.example.util.shareOrderReceipt

@Composable
fun DriverSalesScreen(
    dayKey: String,
    summary: DailySummary,
    companyPricing: CompanyPricing,
    accessoryPricing: DriverAccessoryPricing,
    driverOrdersState: UiState<List<WaterOrder>>,
    onPrevDay: () -> Unit,
    onNextDay: () -> Unit,
    onSelectToday: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val deliveredToday = (driverOrdersState as? UiState.Success)?.data.orEmpty()
        .filter { it.dayKey == dayKey && it.parsedStatus == OrderStatus.DELIVERED }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text(
                text = "Ventas del día",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(10.dp))
            DaySelectorBar(
                dayKey = dayKey,
                onPrevDay = onPrevDay,
                onNextDay = onNextDay,
                onSelectToday = onSelectToday,
            )
        }

        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.secondary,
                            )
                        )
                    ),
            ) {
                Column(modifier = Modifier.padding(22.dp)) {
                    Text(
                        text = "Ingresos en efectivo · ${formatDayLabel(dayKey).lowercase()}",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White.copy(alpha = 0.88f),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = formatCop(summary.grossSales),
                        style = MaterialTheme.typography.displayMedium,
                        color = Color.White,
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        HeroMiniStat(
                            label = "Entregas",
                            value = summary.deliveredOrdersCount.toString(),
                            modifier = Modifier.weight(1f),
                        )
                        HeroMiniStat(
                            label = "Unidades",
                            value = summary.totalUnits.toString(),
                            modifier = Modifier.weight(1f),
                        )
                        HeroMiniStat(
                            label = "Ticket prom.",
                            value = formatCop(
                                if (summary.deliveredOrdersCount > 0) summary.grossSales / summary.deliveredOrdersCount else 0L
                            ),
                            modifier = Modifier.weight(1.3f),
                        )
                    }
                }
            }
        }

        item {
            val driverGainAfterCompany = summary.gainAfterCompany
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Resumen para liquidar",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier.weight(1f),
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "Entregar a la empresa",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = formatCop(summary.totalToCompany),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (driverGainAfterCompany >= 0L) {
                                MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
                            } else {
                                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "Tu ganancia",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (driverGainAfterCompany >= 0L) {
                                        MaterialTheme.colorScheme.onTertiaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    },
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = formatCop(driverGainAfterCompany),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (driverGainAfterCompany >= 0L) {
                                        MaterialTheme.colorScheme.onTertiaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    },
                                )
                            }
                        }
                    }
                    if (summary.contractOrdersCount > 0 || summary.contractDeliveryEarnings > 0L) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp).fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "(+) Domicilios de contrato (${summary.contractOrdersCount})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                )
                                Text(
                                    text = "+${formatCop(summary.contractDeliveryEarnings)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                )
                            }
                        }
                    }
                    if (summary.motoRentalCost > 0L) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Alquiler de moto (fijo diario)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    )
                                    Text(
                                        text = formatCop(summary.motoRentalCost),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    )
                                }
                                Text(
                                    text = if (summary.contractDeliveryEarnings > 0L) {
                                        "Liquidación: productos + moto - contratos = ${formatCop(summary.totalToCompany)}"
                                    } else {
                                        "Total a entregar (productos + moto): ${formatCop(summary.totalToCompany)}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    if (summary.operatingExpenses > 0L) {
                        Text(
                            text = "Gastos del día: -${formatCop(summary.operatingExpenses)} · Ganancia neta: ${formatCop(summary.netProfit)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Payments,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Solo efectivo contra entrega",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Para evitar fraudes sin pagar pasarelas bancarias, todos los cobros se verifican en efectivo.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Unidades vendidas",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    ProductSaleRow(WaterProduct.BOTELLON, summary.botellonUnits, companyPricing.botellonPrice)
                    ProductSaleRow(WaterProduct.PACA_24, summary.paca24Units, companyPricing.paca24Price)
                    ProductSaleRow(WaterProduct.BOLSA_6L, summary.bolsa6lUnits, companyPricing.bolsa6lPrice)
                    ProductSaleRow(WaterProduct.HIELO_3KG, summary.hielo3kgUnits, companyPricing.hielo3kgPrice)
                    ProductSaleRow(WaterProduct.BOTELLON_NUEVO, summary.botellonNuevoUnits, accessoryPricing.botellonNuevoPrice)
                    ProductSaleRow(WaterProduct.VALVULA, summary.valvulaUnits, accessoryPricing.valvulaPrice)
                    ProductSaleRow(WaterProduct.BASE_BOTELLON, summary.baseUnits, accessoryPricing.basePrice)
                }
            }
        }

        item {
            Text(
                text = "Entregas contabilizadas (${deliveredToday.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        if (deliveredToday.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.PointOfSale,
                    title = "Sin ventas este día",
                    subtitle = "Marca tus pedidos como entregados o registra una venta directa en «Pedidos».",
                )
            }
        } else {
            items(deliveredToday, key = { it.id }) { order ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = order.customerName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "${order.itemsSummary()} · ${formatTimeShort(order.deliveredAt ?: order.updatedAt)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = if (order.isContract) {
                                    "+${formatCop(order.contractDeliveryFee)}"
                                } else {
                                    formatCop(order.totalAmount)
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = if (order.isContract) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary,
                            )
                            Text(
                                text = if (order.isContract) "Contrato · Dom." else "Efectivo",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { shareOrderReceipt(context, order) }) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = "Compartir comprobante",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun HeroMiniStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.18f),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.85f),
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
        }
    }
}

@Composable
private fun ProductSaleRow(
    product: WaterProduct,
    qty: Int,
    unitPrice: Long,
) {
    val icon = when (product) {
        WaterProduct.HIELO_3KG -> Icons.Outlined.AcUnit
        WaterProduct.VALVULA -> Icons.Outlined.BuildCircle
        WaterProduct.BASE_BOTELLON -> Icons.Outlined.Layers
        else -> Icons.Outlined.WaterDrop
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Column {
                Text(product.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    "$qty und. × ${formatCop(unitPrice)}${if (product.variablePrice) " (ref.)" else ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Text(
            text = formatCop(qty * unitPrice),
            style = MaterialTheme.typography.titleSmall,
            color = if (qty > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
