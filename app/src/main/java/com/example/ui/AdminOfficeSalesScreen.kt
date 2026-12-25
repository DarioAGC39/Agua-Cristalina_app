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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.CompanyPricing
import com.example.data.OfficeSale
import com.example.data.OrderQuantities
import com.example.data.UiState
import com.example.data.WaterProduct
import com.example.data.formatCop
import com.example.data.formatDayLabel
import com.example.data.formatTimeShort

@Composable
fun AdminOfficeSalesScreen(
    dayKey: String,
    pricing: CompanyPricing,
    officeSalesState: UiState<List<OfficeSale>>,
    isBusy: Boolean,
    onPrevDay: () -> Unit,
    onNextDay: () -> Unit,
    onSelectToday: () -> Unit,
    onCreateSale: (
        customerName: String,
        notes: String,
        quantities: OrderQuantities,
        customTotalOverride: Long?,
        onSuccess: () -> Unit,
    ) -> Unit,
    onDeleteSale: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showCreateSheet by remember { mutableStateOf(false) }
    var saleToDelete by remember { mutableStateOf<OfficeSale?>(null) }

    val allSales = (officeSalesState as? UiState.Success)?.data.orEmpty()
    val salesToday = allSales.filter { it.dayKey == dayKey }
    val dayTotal = salesToday.sumOf { it.totalAmount }
    val dayUnits = salesToday.sumOf { it.totalItems.toInt() }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(
                    text = "Ventas en oficina",
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text(
                    text = "Mostrador con precios especiales de oficina (ajustables cada año en Precios).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                    shape = RoundedCornerShape(22.dp),
                    color = Color.Transparent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.tertiary,
                                )
                            )
                        ),
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "Vendido en oficina · ${formatDayLabel(dayKey)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.9f),
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = formatCop(dayTotal),
                            style = MaterialTheme.typography.displayMedium,
                            color = Color.White,
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            HeroMiniStat("Ventas", salesToday.size.toString(), Modifier.weight(1f))
                            HeroMiniStat("Unidades", dayUnits.toString(), Modifier.weight(1f))
                        }
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Storefront,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Precios vigentes en oficina",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OfficePricePill("Botellón", pricing.officeBotellonPrice, Modifier.weight(1f))
                            OfficePricePill("Hielo 3kg", pricing.officeHielo3kgPrice, Modifier.weight(1f))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OfficePricePill("Bolsa 6L", pricing.officeBolsa6lPrice, Modifier.weight(1f))
                            OfficePricePill("Paca x24", pricing.officePaca24Price, Modifier.weight(1f))
                        }
                    }
                }
            }

            when (officeSalesState) {
                is UiState.Loading -> item {
                    Box(modifier = Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> item {
                    EmptyStateCard(
                        icon = Icons.Outlined.Storefront,
                        title = "Error al cargar",
                        subtitle = officeSalesState.message,
                    )
                }
                is UiState.Success -> {
                    if (salesToday.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Outlined.Storefront,
                                title = "Sin ventas en oficina",
                                subtitle = "Registra aquí cada compra de mostrador para que quede contabilizada en el informe del Jefe.",
                                actionLabel = "Registrar venta",
                                onAction = { showCreateSheet = true },
                            )
                        }
                    } else {
                        items(salesToday, key = { it.id }) { sale ->
                            OfficeSaleCard(
                                sale = sale,
                                onDelete = { saleToDelete = sale },
                            )
                        }
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { showCreateSheet = true },
            icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
            text = { Text("Venta oficina") },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_office_sale_fab"),
        )
    }

    if (showCreateSheet) {
        NewOfficeSaleSheet(
            pricing = pricing,
            isBusy = isBusy,
            onDismiss = { showCreateSheet = false },
            onSave = { customer, notes, qty, customTotal ->
                onCreateSale(customer, notes, qty, customTotal) {
                    showCreateSheet = false
                }
            },
        )
    }

    saleToDelete?.let { sale ->
        AlertDialog(
            onDismissRequest = { saleToDelete = null },
            title = { Text("Eliminar venta de oficina") },
            text = {
                Text("¿Eliminar ${sale.itemsSummary()} (${formatCop(sale.totalAmount)}) de ${sale.customerName}?")
            },
            confirmButton = {
                Button(onClick = {
                    onDeleteSale(sale.id)
                    saleToDelete = null
                }) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { saleToDelete = null }) { Text("Cancelar") }
            },
        )
    }
}

@Composable
private fun OfficePricePill(label: String, price: Long, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                formatCop(price),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun OfficeSaleCard(sale: OfficeSale, onDelete: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth().testTag("office_sale_card_${sale.id}"),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "${sale.customerName} · ${formatTimeShort(sale.createdAt)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = sale.itemsSummary(),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                if (sale.notes.isNotBlank()) {
                    Text(
                        text = sale.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatCop(sale.totalAmount),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.tertiary,
                )
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Eliminar venta",
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NewOfficeSaleSheet(
    pricing: CompanyPricing,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (customerName: String, notes: String, qty: OrderQuantities, customTotal: Long?) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var quantities by remember { mutableStateOf(OrderQuantities(botellonQty = 1)) }
    var customerName by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var customTotalText by remember { mutableStateOf("") }

    val totalItems = quantities.totalItems
    val computedTotal = pricing.calculateOfficeTotal(quantities)
    val customOverride = customTotalText.toLongOrNull()
    val effectiveTotal = customOverride ?: computedTotal

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Registrar venta en oficina", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Usa automáticamente los precios de mostrador vigentes.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            WaterProduct.entries.forEach { product ->
                val qty = quantities.qtyOf(product)
                val unitPrice = pricing.officePriceOf(product)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(product.title, style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Oficina: ${formatCop(unitPrice)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    QuantityStepper(
                        quantity = qty,
                        onDecrement = { quantities = quantities.withQty(product, qty - 1) },
                        onIncrement = { quantities = quantities.withQty(product, qty + 1) },
                    )
                }
            }

            OutlinedTextField(
                value = customTotalText,
                onValueChange = { customTotalText = it.filter(Char::isDigit).take(8) },
                label = { Text("Ajustar total COP (opcional)") },
                placeholder = { Text("Calculado: ${formatCop(computedTotal)}") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = customerName,
                onValueChange = { if (it.length <= 80) customerName = it },
                label = { Text("Cliente (opcional)") },
                placeholder = { Text("Cliente en oficina") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = notes,
                onValueChange = { if (it.length <= 200) notes = it },
                label = { Text("Notas (opcional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Button(
                onClick = { onSave(customerName, notes, quantities, customOverride) },
                enabled = totalItems > 0 && !isBusy,
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_office_sale_button"),
            ) {
                Text(
                    if (totalItems > 0) "Registrar venta · ${formatCop(effectiveTotal)}" else "Selecciona un producto",
                    fontWeight = FontWeight.Bold,
                )
            }
            TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text("Cancelar")
            }
        }
    }
}
