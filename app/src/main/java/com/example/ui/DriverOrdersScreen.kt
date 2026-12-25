package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeliveryDining
import androidx.compose.material.icons.outlined.Directions
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Notes
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.CompanyPricing
import com.example.data.ContractCompany
import com.example.data.DriverAccessoryPricing
import com.example.data.OrderQuantities
import com.example.data.OrderStatus
import com.example.data.UiState
import com.example.data.WaterOrder
import com.example.data.WaterProduct
import com.example.data.formatCop
import com.example.data.formatDayLabel
import com.example.data.formatTimeShort
import com.example.util.AguaNotificationHelper
import com.example.util.copyAddressToClipboard
import com.example.util.dialCustomer
import com.example.util.openInMapChooser
import com.example.util.openTurnByTurnNavigation
import com.example.util.openWhatsAppCustomer
import com.example.util.shareOrderReceipt
import java.util.Locale

private enum class DriverOrderFilter(val label: String) {
    PENDING("Disponibles"),
    EN_ROUTE("En curso"),
    DELIVERED("Entregados"),
}

@Composable
fun DriverOrdersScreen(
    pendingOrdersState: UiState<List<WaterOrder>>,
    driverOrdersState: UiState<List<WaterOrder>>,
    companyPricing: CompanyPricing,
    accessoryPricing: DriverAccessoryPricing,
    contractCompanies: List<ContractCompany> = emptyList(),
    isBusy: Boolean,
    onClaimOrder: (orderId: String, onSuccess: () -> Unit) -> Unit,
    onClaimOrders: (orderIds: List<String>, onSuccess: () -> Unit) -> Unit,
    onDeliverOrder: (order: WaterOrder, finalTotalAmount: Long) -> Unit,
    onCancelOrder: (String) -> Unit,
    onDeleteCancelledManual: (String) -> Unit,
    onLogManualOrder: (
        customerName: String,
        address: String,
        phone: String,
        notes: String,
        markDeliveredNow: Boolean,
        quantities: OrderQuantities,
        customTotalOverride: Long?,
        onSuccess: () -> Unit,
    ) -> Unit,
    onLogContractDelivery: (
        company: ContractCompany,
        notes: String,
        markDeliveredNow: Boolean,
        quantities: OrderQuantities,
        onSuccess: () -> Unit,
    ) -> Unit = { _, _, _, _, _ -> },
    modifier: Modifier = Modifier,
) {
    var selectedFilter by remember { mutableStateOf(DriverOrderFilter.PENDING) }
    var showManualSheet by remember { mutableStateOf(false) }
    var orderToDeliver by remember { mutableStateOf<WaterOrder?>(null) }
    var selectedOrderForRoute by remember { mutableStateOf<WaterOrder?>(null) }
    var selectedOrderIds by remember { mutableStateOf(emptySet<String>()) }

    val pendingList = (pendingOrdersState as? UiState.Success)?.data.orEmpty()
    val driverList = (driverOrdersState as? UiState.Success)?.data.orEmpty()
    val enRouteList = driverList.filter { it.parsedStatus == OrderStatus.EN_ROUTE }
    val deliveredOrCancelled = driverList.filter {
        it.parsedStatus == OrderStatus.DELIVERED || it.parsedStatus == OrderStatus.CANCELLED
    }
    val activeSelectedOrders = remember(pendingList, selectedOrderIds) {
        pendingList.filter { it.id in selectedOrderIds }
    }
    val showBatchBar = selectedFilter == DriverOrderFilter.PENDING && activeSelectedOrders.isNotEmpty()

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = if (showBatchBar) 168.dp else 92.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                val driverWish = remember { AguaNotificationHelper.driverGoodWishOfMoment() }
                Text(
                    text = "Pedidos y domicilios",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "Toca cualquier pedido para ver datos del cliente y guía de ruta",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FavoriteBorder,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = driverWish,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DriverOrderFilter.entries.forEach { filter ->
                        val count = when (filter) {
                            DriverOrderFilter.PENDING -> pendingList.size
                            DriverOrderFilter.EN_ROUTE -> enRouteList.size
                            DriverOrderFilter.DELIVERED -> deliveredOrCancelled.size
                        }
                        FilterChip(
                            selected = selectedFilter == filter,
                            onClick = { selectedFilter = filter },
                            label = { Text("${filter.label} ($count)") },
                            modifier = Modifier.testTag("driver_filter_${filter.name.lowercase()}"),
                        )
                    }
                }
            }

            when (selectedFilter) {
                DriverOrderFilter.PENDING -> {
                    when (pendingOrdersState) {
                        is UiState.Loading -> item { LoadingPlaceholder() }
                        is UiState.Error -> item {
                            EmptyStateCard(
                                icon = Icons.Outlined.DeliveryDining,
                                title = "Error al cargar",
                                subtitle = pendingOrdersState.message,
                            )
                        }
                        is UiState.Success -> {
                            if (pendingList.isEmpty()) {
                                item {
                                    EmptyStateCard(
                                        icon = Icons.Outlined.DeliveryDining,
                                        title = "Sin pedidos pendientes",
                                        subtitle = "Los pedidos de clientes aparecerán aquí en tiempo real. También puedes registrar una venta directa.",
                                        actionLabel = "Registrar venta",
                                        onAction = { showManualSheet = true },
                                    )
                                }
                            } else {
                                if (pendingList.size >= 2 || activeSelectedOrders.isNotEmpty()) {
                                    item(key = "multi_select_header") {
                                        MultiOrderSelectionHeader(
                                            totalPendingCount = pendingList.size,
                                            selectedCount = activeSelectedOrders.size,
                                            onToggleSelectAll = {
                                                selectedOrderIds = if (activeSelectedOrders.size == pendingList.size) {
                                                    emptySet()
                                                } else {
                                                    pendingList.map { it.id }.toSet()
                                                }
                                            },
                                        )
                                    }
                                }
                                items(pendingList, key = { it.id }) { order ->
                                    val isSelected = order.id in selectedOrderIds
                                    DriverOrderCard(
                                        order = order,
                                        isBusy = isBusy,
                                        isSelectable = pendingList.size >= 2 || activeSelectedOrders.isNotEmpty(),
                                        isSelected = isSelected,
                                        stopNumber = null,
                                        onToggleSelect = {
                                            selectedOrderIds = if (isSelected) {
                                                selectedOrderIds - order.id
                                            } else {
                                                selectedOrderIds + order.id
                                            }
                                        },
                                        onOpenDetails = { selectedOrderForRoute = order },
                                        onClaim = {
                                            onClaimOrder(order.id) {
                                                selectedOrderIds = selectedOrderIds - order.id
                                                selectedFilter = DriverOrderFilter.EN_ROUTE
                                            }
                                        },
                                        onDeliver = {},
                                        onCancel = {},
                                        onDelete = {},
                                    )
                                }
                            }
                        }
                    }
                }
                DriverOrderFilter.EN_ROUTE -> {
                    when (driverOrdersState) {
                        is UiState.Loading -> item { LoadingPlaceholder() }
                        is UiState.Error -> item {
                            EmptyStateCard(
                                icon = Icons.Outlined.DeliveryDining,
                                title = "Error al cargar",
                                subtitle = driverOrdersState.message,
                            )
                        }
                        is UiState.Success -> {
                            if (enRouteList.isEmpty()) {
                                item {
                                    EmptyStateCard(
                                        icon = Icons.Outlined.DeliveryDining,
                                        title = "Nada en camino",
                                        subtitle = "Toma uno o varios pedidos en «Disponibles» o registra uno manual para comenzar tu ruta.",
                                    )
                                }
                            } else {
                                if (enRouteList.size >= 2) {
                                    item(key = "active_route_load") {
                                        ActiveRouteLoadCard(enRouteOrders = enRouteList)
                                    }
                                }
                                itemsIndexed(enRouteList, key = { _, order -> order.id }) { index, order ->
                                    DriverOrderCard(
                                        order = order,
                                        isBusy = isBusy,
                                        isSelectable = false,
                                        isSelected = false,
                                        stopNumber = if (enRouteList.size >= 2) index + 1 else null,
                                        onToggleSelect = {},
                                        onOpenDetails = { selectedOrderForRoute = order },
                                        onClaim = {},
                                        onDeliver = { orderToDeliver = order },
                                        onCancel = { onCancelOrder(order.id) },
                                        onDelete = {},
                                    )
                                }
                            }
                        }
                    }
                }
                DriverOrderFilter.DELIVERED -> {
                    when (driverOrdersState) {
                        is UiState.Loading -> item { LoadingPlaceholder() }
                        is UiState.Error -> item {
                            EmptyStateCard(
                                icon = Icons.Outlined.CheckCircle,
                                title = "Error al cargar",
                                subtitle = driverOrdersState.message,
                            )
                        }
                        is UiState.Success -> {
                            if (deliveredOrCancelled.isEmpty()) {
                                item {
                                    EmptyStateCard(
                                        icon = Icons.Outlined.CheckCircle,
                                        title = "Sin entregas registradas",
                                        subtitle = "Cuando completes pedidos, aparecerán aquí y sumarán en tus ventas del día.",
                                    )
                                }
                            } else {
                                items(deliveredOrCancelled, key = { it.id }) { order ->
                                    DriverOrderCard(
                                        order = order,
                                        isBusy = isBusy,
                                        isSelectable = false,
                                        isSelected = false,
                                        stopNumber = null,
                                        onToggleSelect = {},
                                        onOpenDetails = { selectedOrderForRoute = order },
                                        onClaim = {},
                                        onDeliver = {},
                                        onCancel = {},
                                        onDelete = { onDeleteCancelledManual(order.id) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = !showBatchBar,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
        ) {
            ExtendedFloatingActionButton(
                onClick = { showManualSheet = true },
                icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                text = { Text("Venta directa") },
                modifier = Modifier.testTag("add_manual_order_fab"),
            )
        }

        AnimatedVisibility(
            visible = showBatchBar,
            enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            BatchClaimBottomBar(
                selectedOrders = activeSelectedOrders,
                isBusy = isBusy,
                onClearSelection = { selectedOrderIds = emptySet() },
                onClaimSelected = {
                    onClaimOrders(activeSelectedOrders.map { it.id }) {
                        selectedOrderIds = emptySet()
                        selectedFilter = DriverOrderFilter.EN_ROUTE
                    }
                },
            )
        }
    }

    selectedOrderForRoute?.let { order ->
        OrderDetailRouteSheet(
            order = order,
            isBusy = isBusy,
            onDismiss = { selectedOrderForRoute = null },
            onClaim = {
                onClaimOrder(order.id) {
                    selectedOrderForRoute = null
                    selectedFilter = DriverOrderFilter.EN_ROUTE
                }
            },
            onDeliver = {
                selectedOrderForRoute = null
                orderToDeliver = order
            },
            onCancel = {
                onCancelOrder(order.id)
                selectedOrderForRoute = null
            },
        )
    }

    if (showManualSheet) {
        ManualOrderSheet(
            companyPricing = companyPricing,
            accessoryPricing = accessoryPricing,
            contractCompanies = contractCompanies.filter { it.active },
            isBusy = isBusy,
            onDismiss = { showManualSheet = false },
            onSave = { name, address, phone, notes, markDelivered, qty, customTotal ->
                onLogManualOrder(name, address, phone, notes, markDelivered, qty, customTotal) {
                    showManualSheet = false
                }
            },
            onSaveContract = { company, notes, markDelivered, qty ->
                onLogContractDelivery(company, notes, markDelivered, qty) {
                    showManualSheet = false
                }
            },
        )
    }

    orderToDeliver?.let { order ->
        val suggestedTotal = if (order.hasVariableAccessories) {
            companyPricing.calculateTotal(order.toQuantities(), accessoryPricing)
        } else {
            order.totalAmount
        }
        DeliverConfirmSheet(
            order = order,
            suggestedTotal = suggestedTotal,
            isBusy = isBusy,
            onDismiss = { orderToDeliver = null },
            onConfirm = { finalTotal ->
                onDeliverOrder(order, finalTotal)
                orderToDeliver = null
            },
        )
    }
}

@Composable
private fun LoadingPlaceholder() {
    Box(
        modifier = Modifier.fillMaxWidth().padding(48.dp),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator()
    }
}

@Composable
private fun DriverOrderCard(
    order: WaterOrder,
    isBusy: Boolean,
    isSelectable: Boolean,
    isSelected: Boolean,
    stopNumber: Int?,
    onToggleSelect: () -> Unit,
    onOpenDetails: () -> Unit,
    onClaim: () -> Unit,
    onDeliver: () -> Unit,
    onCancel: () -> Unit,
    onDelete: () -> Unit,
) {
    val context = LocalContext.current

    Surface(
        onClick = onOpenDetails,
        shape = RoundedCornerShape(20.dp),
        color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
            },
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("driver_order_card_${order.id}"),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isSelectable) {
                    Checkbox(
                        checked = isSelected,
                        onCheckedChange = { onToggleSelect() },
                        enabled = !isBusy,
                        modifier = Modifier.testTag("select_order_checkbox_${order.id}"),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (stopNumber != null) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primary,
                            ) {
                                Text(
                                    text = "Parada $stopNumber",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Text(
                            text = order.customerName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(
                        text = "${formatDayLabel(order.dayKey)} · ${formatTimeShort(order.createdAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                StatusPill(order.parsedStatus)
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = order.itemsSummary(),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    if (order.isContract) {
                        Column(horizontalAlignment = Alignment.End) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                            ) {
                                Text(
                                    text = "Contrato · Sin cobro",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                )
                            }
                            if (order.contractDeliveryFee > 0L) {
                                Text(
                                    text = "Domicilio +${formatCop(order.contractDeliveryFee)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.tertiary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    } else {
                        Text(
                            text = formatCop(order.totalAmount),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (order.hasGpsLocation) Icons.Outlined.MyLocation else Icons.Outlined.LocationOn,
                    contentDescription = null,
                    tint = if (order.hasGpsLocation) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (order.hasGpsLocation) "${order.deliveryAddress} · GPS" else order.deliveryAddress,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            if (order.customerPhone.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Phone,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = order.customerPhone,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (order.notes.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Notes,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = order.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = onOpenDetails,
                    modifier = Modifier.height(48.dp).testTag("route_guide_${order.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Directions,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Ver ruta")
                }

                when (order.parsedStatus) {
                    OrderStatus.PENDING -> Button(
                        onClick = onClaim,
                        enabled = !isBusy,
                        modifier = Modifier.height(48.dp).testTag("claim_order_${order.id}"),
                    ) {
                        Text(if (isBusy) "Asignando..." else "Tomar pedido")
                    }
                    OrderStatus.EN_ROUTE -> Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        IconButton(
                            onClick = { openTurnByTurnNavigation(context, order) },
                            modifier = Modifier.testTag("quick_nav_${order.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Map,
                                contentDescription = "Abrir navegación",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Button(
                            onClick = onDeliver,
                            modifier = Modifier.height(48.dp).testTag("deliver_order_${order.id}"),
                        ) {
                            Text("Entregado")
                        }
                    }
                    OrderStatus.CANCELLED -> if (order.manualOrder) {
                        IconButton(onClick = onDelete) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Eliminar registro cancelado",
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                    OrderStatus.DELIVERED -> TextButton(
                        onClick = { shareOrderReceipt(context, order) },
                        modifier = Modifier.height(48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Recibo")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OrderDetailRouteSheet(
    order: WaterOrder,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onClaim: () -> Unit,
    onDeliver: () -> Unit,
    onCancel: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Cliente y guía de ruta",
                    style = MaterialTheme.typography.headlineSmall,
                )
                StatusPill(order.parsedStatus)
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = order.customerName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (order.customerPhone.isNotBlank()) order.customerPhone else "Sin teléfono registrado",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { dialCustomer(context, order.customerPhone) },
                            enabled = order.customerPhone.isNotBlank(),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("call_customer_button"),
                        ) {
                            Icon(Icons.Outlined.Phone, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Llamar")
                        }
                        OutlinedButton(
                            onClick = { openWhatsAppCustomer(context, order) },
                            enabled = order.customerPhone.isNotBlank(),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("whatsapp_customer_button"),
                        ) {
                            Icon(Icons.Outlined.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("WhatsApp")
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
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
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = if (order.hasGpsLocation) Icons.Outlined.MyLocation else Icons.Outlined.LocationOn,
                                contentDescription = null,
                                tint = if (order.hasGpsLocation) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Dirección de entrega",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = order.deliveryAddress,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                        IconButton(onClick = { copyAddressToClipboard(context, order.deliveryAddress) }) {
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = "Copiar dirección",
                            )
                        }
                    }

                    if (order.hasGpsLocation) {
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "GPS exacto disponible: %.5f, %.5f",
                                    order.customerLat,
                                    order.customerLng,
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }

                    if (order.notes.isNotBlank()) {
                        Text(
                            text = "Referencias: ${order.notes}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Text(
                        text = if (order.isContract) {
                            "${order.itemsSummary()} · Contrato sin cobro (domicilio +${formatCop(order.contractDeliveryFee)})"
                        } else {
                            "${order.itemsSummary()} · Efectivo (${formatCop(order.totalAmount)})"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Guía de ruta (sin costo de API)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    RouteStepRow("1", "Verifica los productos: ${order.itemsSummary()}.")
                    RouteStepRow(
                        "2",
                        if (order.customerPhone.isNotBlank()) {
                            "Si lo necesitas, avisa por WhatsApp o llamada antes de salir."
                        } else {
                            "Revisa las referencias de la dirección antes de salir."
                        },
                    )
                    RouteStepRow(
                        "3",
                        if (order.hasGpsLocation) {
                            "Inicia navegación directa al punto GPS exacto del cliente."
                        } else {
                            "Abre tu app de mapas favorita para guiarte hasta la dirección."
                        },
                    )
                    RouteStepRow(
                        "4",
                        if (order.isContract) {
                            "Empresa con contrato: no cobres al cliente. Marca Entregado para descontar el agua y sumar tu domicilio."
                        } else {
                            "Cobra en efectivo contra entrega y marca Entregado para generar comprobante."
                        },
                    )
                }
            }

            Button(
                onClick = { openTurnByTurnNavigation(context, order) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("start_navigation_button"),
            ) {
                Icon(Icons.Outlined.Directions, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Iniciar ruta hacia el cliente", fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = { openInMapChooser(context, order) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("open_map_chooser_button"),
            ) {
                Icon(Icons.Outlined.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Elegir app de mapas (Waze / Maps)")
            }

            when (order.parsedStatus) {
                OrderStatus.PENDING -> Button(
                    onClick = onClaim,
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sheet_claim_button"),
                ) {
                    Text(if (isBusy) "Asignando..." else "Tomar este pedido")
                }
                OrderStatus.EN_ROUTE -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onCancel,
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Text("Cancelar")
                    }
                    Button(
                        onClick = onDeliver,
                        modifier = Modifier.weight(1.4f).height(48.dp).testTag("sheet_deliver_button"),
                    ) {
                        Text("Marcar entregado")
                    }
                }
                OrderStatus.DELIVERED -> Button(
                    onClick = { shareOrderReceipt(context, order) },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Compartir comprobante")
                }
                else -> Unit
            }

            TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text("Cerrar")
            }
        }
    }
}

@Composable
private fun RouteStepRow(stepNumber: String, text: String) {
    Row(verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stepNumber,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimary,
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DeliverConfirmSheet(
    order: WaterOrder,
    suggestedTotal: Long,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (finalTotalAmount: Long) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var finalTotalText by remember(order.id, suggestedTotal) {
        mutableStateOf(suggestedTotal.toString())
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = if (order.isContract) "Confirmar entrega de contrato" else "Confirmar entrega en efectivo",
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                text = "${order.customerName} · ${order.itemsSummary()}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (order.isContract) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "No cobres efectivo a esta empresa.",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        Text(
                            text = "Cobro en mano: $0 · La empresa descuenta el agua entregada y suma +${formatCop(order.contractDeliveryFee)} de domicilio a tu cuenta.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }
                Button(
                    onClick = { onConfirm(order.totalAmount) },
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("confirm_delivery_button"),
                ) {
                    Text("Confirmar entrega · Domicilio +${formatCop(order.contractDeliveryFee)}")
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Payments,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = if (order.hasVariableAccessories) {
                                "Este pedido incluye accesorios de precio variable. Verifica o ajusta el valor final cobrado al cliente."
                            } else {
                                "Pago recibido en efectivo contra entrega."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                OutlinedTextField(
                    value = finalTotalText,
                    onValueChange = { finalTotalText = it.filter(Char::isDigit).take(8) },
                    label = { Text("Total final cobrado (COP)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("deliver_final_total_input"),
                )
                Button(
                    onClick = {
                        val finalAmount = finalTotalText.toLongOrNull() ?: suggestedTotal
                        onConfirm(finalAmount)
                    },
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("confirm_delivery_button"),
                ) {
                    Text("Confirmar entrega · ${formatCop(finalTotalText.toLongOrNull() ?: suggestedTotal)}")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ManualOrderSheet(
    companyPricing: CompanyPricing,
    accessoryPricing: DriverAccessoryPricing,
    contractCompanies: List<ContractCompany>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        customerName: String,
        address: String,
        phone: String,
        notes: String,
        markDeliveredNow: Boolean,
        quantities: OrderQuantities,
        customTotalOverride: Long?,
    ) -> Unit,
    onSaveContract: (
        company: ContractCompany,
        notes: String,
        markDeliveredNow: Boolean,
        quantities: OrderQuantities,
    ) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var isContractMode by remember { mutableStateOf(false) }
    var selectedCompany by remember(contractCompanies) {
        mutableStateOf(contractCompanies.firstOrNull())
    }
    var quantities by remember { mutableStateOf(OrderQuantities(botellonQty = 1)) }
    var customerName by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var customTotalText by remember { mutableStateOf("") }
    var markDeliveredNow by remember { mutableStateOf(true) }

    val totalItems = quantities.totalItems
    val computedTotal = companyPricing.calculateTotal(quantities, accessoryPricing)
    val customOverride = customTotalText.toLongOrNull()
    val effectiveTotal = customOverride ?: computedTotal
    val contractFee = selectedCompany?.deliveryFee ?: 0L

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(text = "Registrar venta o entrega", style = MaterialTheme.typography.headlineSmall)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !isContractMode,
                    onClick = { isContractMode = false },
                    label = { Text("Particular (efectivo)") },
                    modifier = Modifier.testTag("manual_mode_cash"),
                )
                FilterChip(
                    selected = isContractMode,
                    onClick = {
                        isContractMode = true
                        if (selectedCompany == null) selectedCompany = contractCompanies.firstOrNull()
                    },
                    label = { Text("Empresa con contrato") },
                    modifier = Modifier.testTag("manual_mode_contract"),
                )
            }

            if (isContractMode) {
                if (contractCompanies.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "No hay empresas con contrato activas todavía. Pide al Jefe que agregue una en su pestaña «Contratos».",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                } else {
                    Text(
                        text = "Selecciona la empresa con contrato",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    contractCompanies.forEach { company ->
                        val picked = selectedCompany?.id == company.id
                        Surface(
                            onClick = { selectedCompany = company },
                            shape = RoundedCornerShape(14.dp),
                            color = if (picked) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            border = BorderStroke(
                                width = if (picked) 2.dp else 1.dp,
                                color = if (picked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("pick_contract_${company.id}"),
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = company.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = buildString {
                                        if (company.address.isNotBlank()) append("${company.address} · ")
                                        append("Domicilio +${formatCop(company.deliveryFee)}")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    selectedCompany?.let { company ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "Cobro en mano: $0 · Agua descontada de tu cuenta · Domicilio a tu favor: +${formatCop(company.deliveryFee)}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }
                }
            } else {
                Text(
                    text = "Ventas directas en efectivo. Los accesorios usan tus precios configurados en «Ganancias».",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            val productsToShow = if (isContractMode) {
                listOf(
                    WaterProduct.BOTELLON,
                    WaterProduct.PACA_24,
                    WaterProduct.BOLSA_6L,
                    WaterProduct.HIELO_3KG,
                )
            } else {
                WaterProduct.entries
            }

            productsToShow.forEach { product ->
                val qty = quantities.qtyOf(product)
                val unitPrice = if (isContractMode) {
                    if (product == WaterProduct.BOTELLON) {
                        selectedCompany?.botellonContractPrice ?: companyPricing.officeBotellonPrice
                    } else {
                        companyPricing.officePriceOf(product)
                    }
                } else {
                    companyPricing.priceOf(product, accessoryPricing)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (!isContractMode && product.variablePrice) "${product.title} *" else product.title,
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = if (isContractMode) {
                                "Contrato (ref. ${formatCop(unitPrice)})"
                            } else {
                                formatCop(unitPrice)
                            },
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

            if (!isContractMode) {
                OutlinedTextField(
                    value = customTotalText,
                    onValueChange = { customTotalText = it.filter(Char::isDigit).take(8) },
                    label = { Text("Ajustar total final COP (opcional)") },
                    placeholder = { Text("Calculado: ${formatCop(computedTotal)}") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = customerName,
                    onValueChange = { if (it.length <= 80) customerName = it },
                    label = { Text("Cliente (opcional)") },
                    placeholder = { Text("Cliente directo") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { if (it.length <= 160) address = it },
                    label = { Text("Dirección o referencia (opcional)") },
                    placeholder = { Text("Venta directa") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { if (it.length <= 24) phone = it },
                    label = { Text("Teléfono (opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { if (it.length <= 200) notes = it },
                label = { Text("Notas (opcional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Ya fue entregado", style = MaterialTheme.typography.titleSmall)
                    Text(
                        if (isContractMode) {
                            "Descuenta el agua y suma el domicilio a tu cuenta hoy"
                        } else {
                            "Suma de inmediato a tus ventas en efectivo del día"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = markDeliveredNow, onCheckedChange = { markDeliveredNow = it })
            }

            val canSave = if (isContractMode) {
                totalItems > 0 && selectedCompany != null && !isBusy
            } else {
                totalItems > 0 && !isBusy
            }

            Button(
                onClick = {
                    if (isContractMode) {
                        val company = selectedCompany ?: return@Button
                        onSaveContract(company, notes, markDeliveredNow, quantities)
                    } else {
                        onSave(
                            customerName,
                            address,
                            phone,
                            notes,
                            markDeliveredNow,
                            quantities,
                            customOverride,
                        )
                    }
                },
                enabled = canSave,
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_manual_order_button"),
            ) {
                Text(
                    when {
                        totalItems <= 0 -> "Selecciona un producto"
                        isContractMode && selectedCompany == null -> "Elige una empresa"
                        isContractMode -> "Guardar contrato · Domicilio +${formatCop(contractFee)}"
                        else -> "Guardar · ${formatCop(effectiveTotal)}"
                    },
                    fontWeight = FontWeight.Bold,
                )
            }
            TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text("Cancelar")
            }
        }
    }
}
