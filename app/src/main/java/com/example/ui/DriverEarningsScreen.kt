package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocalGasStation
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.CompanyPricing
import com.example.data.DailyExpense
import com.example.data.DailySummary
import com.example.data.DriverAccessoryPricing
import com.example.data.ExpenseCategory
import com.example.data.OrderQuantities
import com.example.data.UiState
import com.example.data.WaterProduct
import com.example.data.formatCop
import com.example.data.formatDayLabel

@Composable
fun DriverEarningsScreen(
    dayKey: String,
    summary: DailySummary,
    companyPricing: CompanyPricing,
    accessoryPricing: DriverAccessoryPricing,
    expensesState: UiState<List<DailyExpense>>,
    isBusy: Boolean,
    onPrevDay: () -> Unit,
    onNextDay: () -> Unit,
    onSelectToday: () -> Unit,
    onSaveAccessoryPricing: (DriverAccessoryPricing, () -> Unit) -> Unit,
    onAddExpense: (ExpenseCategory, String, Long, () -> Unit) -> Unit,
    onDeleteExpense: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showExpenseSheet by remember { mutableStateOf(false) }
    var showAccessorySheet by remember { mutableStateOf(false) }

    val expensesToday = (expensesState as? UiState.Success)?.data.orEmpty()
        .filter { it.dayKey == dayKey }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Ganancias",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                OutlinedButton(
                    onClick = { showAccessorySheet = true },
                    modifier = Modifier.height(48.dp).testTag("edit_accessory_pricing_button"),
                ) {
                    Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Mis accesorios")
                }
            }
            Spacer(Modifier.height(10.dp))
            DaySelectorBar(
                dayKey = dayKey,
                onPrevDay = onPrevDay,
                onNextDay = onNextDay,
                onSelectToday = onSelectToday,
            )
        }

        item {
            val isProfitable = summary.netProfit >= 0L
            val gradientStart = if (isProfitable) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error
            val gradientEnd = if (isProfitable) MaterialTheme.colorScheme.secondary else Color(0xFFB91C1C)

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(colors = listOf(gradientStart, gradientEnd))),
            ) {
                Column(modifier = Modifier.padding(22.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Tu ganancia neta · ${formatDayLabel(dayKey)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.9f),
                        )
                        Surface(
                            color = Color.White.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(50),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.TrendingUp,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "${summary.marginPercent}% margen",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = formatCop(summary.netProfit),
                        style = MaterialTheme.typography.displayMedium,
                        color = Color.White,
                    )
                    Spacer(Modifier.height(14.dp))
                    EquationBreakdownBar(
                        productCost = summary.productCost,
                        motoRentalCost = summary.motoRentalCost,
                        operatingExpenses = summary.operatingExpenses,
                        netProfit = summary.netProfit.coerceAtLeast(0L),
                    )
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
                        text = "Balance del día",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    BalanceLine("(+) Total cobrado al cliente", formatCop(summary.grossSales), MaterialTheme.colorScheme.primary)
                    if (summary.contractDeliveryEarnings > 0L || summary.contractOrdersCount > 0) {
                        BalanceLine(
                            "(+) Domicilios de contrato (${summary.contractOrdersCount})",
                            "+${formatCop(summary.contractDeliveryEarnings)}",
                            MaterialTheme.colorScheme.tertiary,
                        )
                    }
                    BalanceLine("(-) Costo productos (efectivo)", "-${formatCop(summary.productCost)}", MaterialTheme.colorScheme.onSurfaceVariant)
                    if (summary.motoRentalCost > 0L) {
                        BalanceLine(
                            "(-) Alquiler de moto (fijo)",
                            "-${formatCop(summary.motoRentalCost)}",
                            MaterialTheme.colorScheme.secondary,
                        )
                    }
                    BalanceLine("(-) Gastos operativos", "-${formatCop(summary.operatingExpenses)}", MaterialTheme.colorScheme.error)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(MaterialTheme.colorScheme.outlineVariant),
                    )
                    BalanceLine(
                        "(=) Tu ganancia neta",
                        formatCop(summary.netProfit),
                        if (summary.netProfit >= 0L) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error,
                        bold = true,
                    )
                    if (summary.contractOrdersCount > 0) {
                        Text(
                            text = "Agua de contratos descontada ($0). Liquidación final a la empresa: ${formatCop(summary.totalToCompany)}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Fixed official company margins table (read-only for drivers)
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Tarifas oficiales y tu ganancia por unidad",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    MarginTableRow(WaterProduct.BOTELLON.title, companyPricing.botellonPrice, companyPricing.botellonCost)
                    MarginTableRow(WaterProduct.PACA_24.title, companyPricing.paca24Price, companyPricing.paca24Cost)
                    MarginTableRow(WaterProduct.BOLSA_6L.title, companyPricing.bolsa6lPrice, companyPricing.bolsa6lCost)
                    MarginTableRow(WaterProduct.HIELO_3KG.title, companyPricing.hielo3kgPrice, companyPricing.hielo3kgCost)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                    )
                    Text(
                        text = "Tus precios de accesorios (editables)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                    MarginTableRow(WaterProduct.BOTELLON_NUEVO.title, accessoryPricing.botellonNuevoPrice, accessoryPricing.botellonNuevoCost)
                    MarginTableRow(WaterProduct.VALVULA.title, accessoryPricing.valvulaPrice, accessoryPricing.valvulaCost)
                    MarginTableRow(WaterProduct.BASE_BOTELLON.title, accessoryPricing.basePrice, accessoryPricing.baseCost)
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Gastos del día (${expensesToday.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Button(
                    onClick = { showExpenseSheet = true },
                    modifier = Modifier.height(48.dp).testTag("add_expense_button"),
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Gasto")
                }
            }
        }

        if (summary.motoRentalCost > 0L) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth().testTag("fixed_moto_rental_card"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = "Costo fijo asignado",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Alquiler de moto (fijo diario)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "Valor fijo asignado por el administrador",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Text(
                            text = "-${formatCop(summary.motoRentalCost)}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                }
            }
        }

        if (expensesToday.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.LocalGasStation,
                    title = "Sin otros gastos registrados",
                    subtitle = "Agrega gasolina, parqueadero o mantenimiento para ver tu utilidad real del día.",
                )
            }
        } else {
            items(expensesToday, key = { it.id }) { expense ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(expense.description, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                expense.parsedCategory.label,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = "-${formatCop(expense.amount)}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                        IconButton(onClick = { onDeleteExpense(expense.id) }) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Eliminar gasto",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        item {
            QuickProfitSimulatorCard(
                companyPricing = companyPricing,
                accessoryPricing = accessoryPricing,
                motoRentalCost = summary.motoRentalCost,
            )
        }
    }

    if (showExpenseSheet) {
        AddExpenseSheet(
            isBusy = isBusy,
            onDismiss = { showExpenseSheet = false },
            onSave = { category, description, amount ->
                onAddExpense(category, description, amount) { showExpenseSheet = false }
            },
        )
    }

    if (showAccessorySheet) {
        EditAccessoryPricingSheet(
            current = accessoryPricing,
            isBusy = isBusy,
            onDismiss = { showAccessorySheet = false },
            onSave = { updated ->
                onSaveAccessoryPricing(updated) { showAccessorySheet = false }
            },
        )
    }
}

@Composable
private fun MarginTableRow(title: String, price: Long, cost: Long) {
    val gain = price - cost
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(
                text = "Cliente ${formatCop(price)} · Entregar empresa ${formatCop(cost)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Surface(
            color = if (gain >= 0L) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.errorContainer,
            shape = RoundedCornerShape(50),
        ) {
            Text(
                text = "Ganas ${formatCop(gain)}",
                style = MaterialTheme.typography.labelMedium,
                color = if (gain >= 0L) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onErrorContainer,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun EquationBreakdownBar(
    productCost: Long,
    motoRentalCost: Long,
    operatingExpenses: Long,
    netProfit: Long,
) {
    val total = (productCost + motoRentalCost + operatingExpenses + netProfit).coerceAtLeast(1L)
    val costColor = Color.White.copy(alpha = 0.42f)
    val motoColor = Color(0xFFFDE047)
    val expColor = Color(0xFFFCA5A5)
    val profitColor = Color.White

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp),
        ) {
            val radius = CornerRadius(size.height / 2f, size.height / 2f)
            drawRoundRect(color = Color.Black.copy(alpha = 0.18f), size = size, cornerRadius = radius)
            val costW = size.width * (productCost.toFloat() / total.toFloat())
            val motoW = size.width * (motoRentalCost.toFloat() / total.toFloat())
            val expW = size.width * (operatingExpenses.toFloat() / total.toFloat())
            val profW = size.width * (netProfit.toFloat() / total.toFloat())

            var x = 0f
            if (profW > 0f) {
                drawRoundRect(color = profitColor, topLeft = Offset(x, 0f), size = Size(profW, size.height), cornerRadius = radius)
                x += profW
            }
            if (costW > 0f) {
                drawRect(color = costColor, topLeft = Offset(x, 0f), size = Size(costW, size.height))
                x += costW
            }
            if (motoW > 0f) {
                drawRect(color = motoColor, topLeft = Offset(x, 0f), size = Size(motoW, size.height))
                x += motoW
            }
            if (expW > 0f) {
                drawRect(color = expColor, topLeft = Offset(x, 0f), size = Size(expW, size.height))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BarLegend(profitColor, "Tu ganancia")
            BarLegend(costColor, "Empresa")
            if (motoRentalCost > 0L) {
                BarLegend(motoColor, "Moto")
            }
            BarLegend(expColor, "Gastos")
        }
    }
}

@Composable
private fun BarLegend(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.9f))
    }
}

@Composable
private fun BalanceLine(label: String, value: String, valueColor: Color, bold: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        )
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleSmall,
            color = valueColor,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
        )
    }
}

@Composable
private fun QuickProfitSimulatorCard(
    companyPricing: CompanyPricing,
    accessoryPricing: DriverAccessoryPricing,
    motoRentalCost: Long,
) {
    var simQty by remember {
        mutableStateOf(
            OrderQuantities(botellonQty = 10, paca24Qty = 3, bolsa6lQty = 5, hielo3kgQty = 2)
        )
    }
    var extraExpenseText by remember { mutableStateOf("10000") }

    val extraExpense = extraExpenseText.filter { it.isDigit() }.toLongOrNull() ?: 0L
    val simSales = companyPricing.calculateTotal(simQty, accessoryPricing)
    val simCost = companyPricing.calculateCost(simQty, accessoryPricing)
    val simProfit = simSales - simCost - motoRentalCost - extraExpense

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Calculate,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text("Calculadora rápida", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Proyecta tu ganancia diaria con los 7 productos",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            WaterProduct.entries.forEach { product ->
                val qty = simQty.qtyOf(product)
                SimRow(
                    label = product.title,
                    qty = qty,
                    onDec = { simQty = simQty.withQty(product, qty - 1) },
                    onInc = { simQty = simQty.withQty(product, qty + 1) },
                )
            }
            OutlinedTextField(
                value = extraExpenseText,
                onValueChange = { extraExpenseText = it.filter(Char::isDigit).take(8) },
                label = { Text("Gasto estimado (gasolina, etc. en COP)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (simProfit >= 0L) {
                    MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
                } else {
                    MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "Cobras: ${formatCop(simSales)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "Entregar a empresa: ${formatCop(simCost)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (motoRentalCost > 0L) {
                            Text(
                                text = "Alquiler moto (fijo): ${formatCop(motoRentalCost)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Tu ganancia estimada", style = MaterialTheme.typography.labelSmall)
                        Text(
                            text = formatCop(simProfit),
                            style = MaterialTheme.typography.headlineSmall,
                            color = if (simProfit >= 0L) {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.onErrorContainer
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SimRow(label: String, qty: Int, onDec: () -> Unit, onInc: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        QuantityStepper(quantity = qty, onDecrement = onDec, onIncrement = onInc)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddExpenseSheet(
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (ExpenseCategory, String, Long) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var category by remember { mutableStateOf(ExpenseCategory.FUEL) }
    var description by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Registrar gasto del día", style = MaterialTheme.typography.headlineSmall)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ExpenseCategory.entries.take(3).forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat.label, maxLines = 1) },
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ExpenseCategory.entries.drop(3).forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat.label, maxLines = 1) },
                    )
                }
            }
            OutlinedTextField(
                value = description,
                onValueChange = {
                    if (it.length <= 100) description = it
                    error = null
                },
                label = { Text("Descripción *") },
                placeholder = { Text("Ej: Gasolina moto ruta sur") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("expense_desc_input"),
            )
            OutlinedTextField(
                value = amountText,
                onValueChange = {
                    amountText = it.filter(Char::isDigit).take(8)
                    error = null
                },
                label = { Text("Valor en COP *") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                isError = error != null,
                supportingText = error?.let { msg -> { Text(msg) } },
                modifier = Modifier.fillMaxWidth().testTag("expense_amount_input"),
            )
            Button(
                onClick = {
                    val amount = amountText.toLongOrNull() ?: 0L
                    when {
                        description.trim().isBlank() -> error = "Escribe una descripción."
                        amount <= 0L -> error = "Ingresa un monto mayor a 0."
                        else -> onSave(category, description, amount)
                    }
                },
                enabled = !isBusy,
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_expense_button"),
            ) {
                Text("Guardar gasto")
            }
            TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text("Cancelar")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditAccessoryPricingSheet(
    current: DriverAccessoryPricing,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (DriverAccessoryPricing) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var bnCost by remember { mutableStateOf(current.botellonNuevoCost.toString()) }
    var bnPrice by remember { mutableStateOf(current.botellonNuevoPrice.toString()) }
    var vCost by remember { mutableStateOf(current.valvulaCost.toString()) }
    var vPrice by remember { mutableStateOf(current.valvulaPrice.toString()) }
    var bCost by remember { mutableStateOf(current.baseCost.toString()) }
    var bPrice by remember { mutableStateOf(current.basePrice.toString()) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Precios de tus accesorios", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Los 4 productos principales tienen precio oficial fijo por el administrador. Aquí defines el precio que cobras a tus clientes en botellones nuevos, válvulas y bases.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            PricePairFields(WaterProduct.BOTELLON_NUEVO.title, bnCost, { bnCost = it }, bnPrice, { bnPrice = it })
            PricePairFields(WaterProduct.VALVULA.title, vCost, { vCost = it }, vPrice, { vPrice = it })
            PricePairFields(WaterProduct.BASE_BOTELLON.title, bCost, { bCost = it }, bPrice, { bPrice = it })

            Button(
                onClick = {
                    onSave(
                        current.copy(
                            botellonNuevoCost = bnCost.toLongOrNull() ?: current.botellonNuevoCost,
                            botellonNuevoPrice = bnPrice.toLongOrNull() ?: current.botellonNuevoPrice,
                            valvulaCost = vCost.toLongOrNull() ?: current.valvulaCost,
                            valvulaPrice = vPrice.toLongOrNull() ?: current.valvulaPrice,
                            baseCost = bCost.toLongOrNull() ?: current.baseCost,
                            basePrice = bPrice.toLongOrNull() ?: current.basePrice,
                        )
                    )
                },
                enabled = !isBusy,
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_accessory_pricing_button"),
            ) {
                Text("Guardar mis precios")
            }
            TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text("Cancelar")
            }
        }
    }
}

@Composable
fun PricePairFields(
    title: String,
    cost: String,
    onCostChange: (String) -> Unit,
    price: String,
    onPriceChange: (String) -> Unit,
) {
    val cVal = cost.toLongOrNull() ?: 0L
    val pVal = price.toLongOrNull() ?: 0L
    val margin = pVal - cVal

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(
                text = "Ganancia dom.: ${formatCop(margin)}",
                style = MaterialTheme.typography.labelSmall,
                color = if (margin >= 0L) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error,
                fontWeight = FontWeight.Bold,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = cost,
                onValueChange = { onCostChange(it.filter(Char::isDigit).take(7)) },
                label = { Text("Entrega empresa COP") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = price,
                onValueChange = { onPriceChange(it.filter(Char::isDigit).take(7)) },
                label = { Text("Venta cliente COP") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
        }
    }
}
