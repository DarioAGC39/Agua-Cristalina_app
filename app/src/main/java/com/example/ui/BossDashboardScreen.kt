package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.DeliveryDining
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AuthorizedDriver
import com.example.data.BossReportData
import com.example.data.CompanyPricing
import com.example.data.DriverPerformanceRow
import com.example.data.ReportPeriod
import com.example.data.UiState
import com.example.data.WaterProduct
import com.example.data.buildBossReportSnapshot
import com.example.data.formatCop
import com.example.data.formatDayLabel
import com.example.util.ReportExporter

private enum class BossSectionTab(val label: String) {
    SUMMARY("Resumen"),
    DRIVERS("Domiciliarios"),
    STATS("Estadísticas"),
}

@Composable
fun BossDashboardScreen(
    selectedPeriod: ReportPeriod,
    reportState: UiState<BossReportData>,
    driversState: UiState<List<AuthorizedDriver>>,
    pricing: CompanyPricing,
    onSelectPeriod: (ReportPeriod) -> Unit,
    onRefresh: () -> Unit,
    onExportMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableStateOf(BossSectionTab.SUMMARY) }

    LaunchedEffect(Unit) {
        if (reportState is UiState.Loading) {
            onSelectPeriod(selectedPeriod)
        }
    }

    val reportData = (reportState as? UiState.Success)?.data
    val allOrders = reportData?.orders.orEmpty()
    val allOfficeSales = reportData?.officeSales.orEmpty()
    val allDrivers = (driversState as? UiState.Success)?.data.orEmpty()
    val activeRange = remember(selectedPeriod, reportData) {
        if (reportData != null) reportData.startDayKey to reportData.endDayKey
        else selectedPeriod.dateRange()
    }
    val rangeLabel = remember(activeRange) {
        if (activeRange.first == activeRange.second) formatDayLabel(activeRange.first)
        else "${formatDayLabel(activeRange.first)} — ${formatDayLabel(activeRange.second)}"
    }

    val snapshot = remember(selectedPeriod, allOrders, allOfficeSales, allDrivers, pricing) {
        buildBossReportSnapshot(
            period = selectedPeriod,
            allOfficeSales = allOfficeSales,
            allOrders = allOrders,
            authorizedDrivers = allDrivers,
            pricing = pricing,
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Panel ejecutivo de Jefe",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Rango: $rangeLabel · Ventas de oficina, domiciliarios y contratos.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("boss_refresh_report"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = "Actualizar reporte",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ReportPeriod.entries.forEach { period ->
                    FilterChip(
                        selected = selectedPeriod == period,
                        onClick = { onSelectPeriod(period) },
                        label = { Text(period.label) },
                        modifier = Modifier.testTag("boss_period_${period.name.lowercase()}"),
                    )
                }
            }
        }

        if (reportState is UiState.Loading) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(24.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "Cargando movimientos de «${selectedPeriod.label}»…",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
            return@LazyColumn
        }

        if (reportState is UiState.Error) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.Analytics,
                    title = "No se pudo cargar el reporte",
                    subtitle = reportState.message,
                    actionLabel = "Reintentar",
                    onAction = onRefresh,
                )
            }
            return@LazyColumn
        }

        if (reportData?.ordersHitLimit == true || reportData?.officeSalesHitLimit == true) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Este periodo alcanzó el tope de lectura gratuita (${selectedPeriod.maxOrders} pedidos / ${selectedPeriod.maxOfficeSales} ventas de oficina). Usa un rango más corto para ver el 100%.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
        }

        // Export action strip (PDF accounting book, Print, Excel CSV)
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Exportar para libro de contabilidad",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = {
                                runCatching {
                                    val pdf = ReportExporter.generateAccountingPdf(context, snapshot)
                                    ReportExporter.shareFile(
                                        context,
                                        pdf,
                                        "application/pdf",
                                        "Compartir reporte PDF contable",
                                    )
                                }.onSuccess {
                                    onExportMessage("PDF contable generado listo para compartir o fotocopiar.")
                                }.onFailure {
                                    onExportMessage("No se pudo generar el PDF: ${it.localizedMessage}")
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("boss_export_pdf"),
                        ) {
                            Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("PDF")
                        }
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    val pdf = ReportExporter.generateAccountingPdf(context, snapshot)
                                    ReportExporter.printPdf(context, pdf)
                                }.onSuccess {
                                    onExportMessage("Abriendo vista de impresión para libro físico.")
                                }.onFailure {
                                    onExportMessage("No se pudo imprimir: ${it.localizedMessage}")
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("boss_print_pdf"),
                        ) {
                            Icon(Icons.Outlined.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Imprimir")
                        }
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    val csv = ReportExporter.generateExcelCsv(context, snapshot)
                                    ReportExporter.shareFile(
                                        context,
                                        csv,
                                        "text/csv",
                                        "Compartir reporte Excel (CSV)",
                                    )
                                }.onSuccess {
                                    onExportMessage("Archivo Excel (CSV) generado correctamente.")
                                }.onFailure {
                                    onExportMessage("No se pudo exportar Excel: ${it.localizedMessage}")
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("boss_export_excel"),
                        ) {
                            Icon(Icons.Outlined.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Excel")
                        }
                    }
                }
            }
        }

        // Hero executive summary card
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
                        text = "Movimiento total · ${selectedPeriod.label}",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White.copy(alpha = 0.88f),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = formatCop(snapshot.grandTotalRevenue),
                        style = MaterialTheme.typography.displayMedium,
                        color = Color.White,
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        BossMiniPill("Unidades", snapshot.grandTotalUnits.toString(), Modifier.weight(1f))
                        BossMiniPill("Oficina", formatCop(snapshot.totalOfficeAmount), Modifier.weight(1.3f))
                        BossMiniPill("Gan. dom.", formatCop(snapshot.totalDriverEarnings), Modifier.weight(1.3f))
                    }
                }
            }
        }

        // Sub-tabs
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BossSectionTab.entries.forEach { tab ->
                    FilterChip(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        label = { Text(tab.label) },
                        modifier = Modifier.testTag("boss_tab_${tab.name.lowercase()}"),
                    )
                }
            }
        }

        when (selectedTab) {
            BossSectionTab.SUMMARY -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        BossKpiCard(
                            icon = Icons.Outlined.Storefront,
                            label = "Ventas oficina",
                            value = formatCop(snapshot.totalOfficeAmount),
                            sub = "${snapshot.officeSales.size} ventas · ${snapshot.totalOfficeUnits} und.",
                            modifier = Modifier.weight(1f),
                        )
                        BossKpiCard(
                            icon = Icons.Outlined.DeliveryDining,
                            label = "Domiciliarios ef.",
                            value = formatCop(snapshot.totalDriverCashAmount),
                            sub = "${snapshot.deliveredCashOrders.size} ped. · ${snapshot.totalDriverCashUnits} und.",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        BossKpiCard(
                            icon = Icons.Outlined.Business,
                            label = "Contratos (ref.)",
                            value = formatCop(snapshot.totalContractAmount),
                            sub = "${snapshot.deliveredContractOrders.size} ent. · dom. ${formatCop(snapshot.totalContractFeesToDrivers)}",
                            modifier = Modifier.weight(1f),
                        )
                        BossKpiCard(
                            icon = Icons.Outlined.Analytics,
                            label = "Costo empresa",
                            value = formatCop(snapshot.totalProductCostToCompany + snapshot.totalMotoRentals - snapshot.totalContractFeesToDrivers),
                            sub = "Prod. + motos - cont.",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                item {
                    ConsolidatedProductsTableCard(productRows = snapshot.productRows)
                }
                item {
                    ChannelMixCard(snapshot = snapshot)
                }
                if (snapshot.officeSales.isNotEmpty()) {
                    item {
                        Text(
                            text = "Últimas ventas en oficina (${snapshot.officeSales.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    items(snapshot.officeSales.take(15), key = { "off_${it.id}" }) { sale ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(sale.customerName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        "${formatDayLabel(sale.dayKey)} · ${sale.itemsSummary()}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    formatCop(sale.totalAmount),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }

            BossSectionTab.DRIVERS -> {
                if (snapshot.driverRows.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.DeliveryDining,
                            title = "Sin entregas en este periodo",
                            subtitle = "Cuando los domiciliarios entreguen pedidos o contratos, aquí verás su desglose de productos y ganancias.",
                        )
                    }
                } else {
                    items(snapshot.driverRows, key = { it.driverKey }) { row ->
                        DriverPerformanceCard(row = row)
                    }
                }
            }

            BossSectionTab.STATS -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        BossKpiCard(
                            icon = Icons.Outlined.Analytics,
                            label = "Ticket promedio",
                            value = formatCop(snapshot.averageTicket),
                            sub = "${snapshot.officeSales.size + snapshot.deliveredCashOrders.size + snapshot.deliveredContractOrders.size} mov.",
                            modifier = Modifier.weight(1f),
                        )
                        BossKpiCard(
                            icon = Icons.Outlined.Business,
                            label = "% en contratos",
                            value = "${snapshot.contractSharePercent}%",
                            sub = "Del total de domicilios",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Indicadores clave del negocio",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text("• Producto estrella: ${snapshot.topProductName}", style = MaterialTheme.typography.bodySmall)
                            Text("• Domiciliario líder: ${snapshot.topDriverName}", style = MaterialTheme.typography.bodySmall)
                            Text("• Hora pico de pedidos: ${snapshot.peakHourLabel}", style = MaterialTheme.typography.bodySmall)
                            Text("• Alquileres de moto acumulados: ${formatCop(snapshot.totalMotoRentals)}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                item { DailyTrendChartCard(dailySeries = snapshot.dailySeries) }
                item { HourlyDemandChartCard(hourlyStats = snapshot.hourlyStats, peakHourLabel = snapshot.peakHourLabel) }
                item { ProductRankingChartCard(productRows = snapshot.productRows) }
            }
        }
    }
}

@Composable
private fun BossMiniPill(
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
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun BossKpiCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    sub: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
private fun DriverPerformanceCard(row: DriverPerformanceRow) {
    val nonZeroProducts = WaterProduct.entries.mapNotNull { product ->
        val qty = row.productQuantities[product] ?: 0
        if (qty > 0) "${product.title}: $qty" else null
    }.joinToString(" · ")

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(row.driverName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = "${row.cashOrdersCount} ef. · ${row.contractOrdersCount} contratos · ${row.activeDaysCount} día(s) · ${row.totalUnits} und.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (row.driverNetWithContractsAndMoto >= 0L) {
                        MaterialTheme.colorScheme.tertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.errorContainer
                    },
                ) {
                    Text(
                        text = formatCop(row.driverNetWithContractsAndMoto),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (row.driverNetWithContractsAndMoto >= 0L) {
                            MaterialTheme.colorScheme.onTertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.onErrorContainer
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }

            if (nonZeroProducts.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = nonZeroProducts,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Venta efectivo:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(formatCop(row.grossCashSales), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Ganancia por productos:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(formatCop(row.driverProductProfit), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
            }
            if (row.contractDeliveryEarnings > 0L) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("(+) Domicilios de contrato:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
                    Text("+${formatCop(row.contractDeliveryEarnings)}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.tertiary)
                }
            }
            if (row.motoRentalTotal > 0L) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("(-) Alquiler de moto (${row.activeDaysCount}d):", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                    Text("-${formatCop(row.motoRentalTotal)}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.secondary)
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Debe entregar a empresa:", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                Text(formatCop(row.totalToCompany), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}
