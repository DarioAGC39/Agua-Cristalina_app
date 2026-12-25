package com.example.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.DeliveryDining
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CompanyPricing
import com.example.data.OrderQuantities
import com.example.data.OrderStatus
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.WaterOrder
import com.example.data.WaterProduct
import com.example.data.formatCop
import com.example.data.formatDayLabel
import com.example.data.formatTimeShort
import com.example.util.AguaNotificationHelper
import com.example.util.dialCustomer
import com.example.util.fetchBestLastKnownLocation
import com.example.util.hasLocationPermission
import com.example.util.openWhatsAppDriver
import com.example.util.shareOrderReceipt

@Composable
fun ClientOrderScreen(
    profile: UserProfile?,
    googleName: String,
    pricing: CompanyPricing,
    isBusy: Boolean,
    onPlaceOrder: (
        customerName: String,
        address: String,
        phone: String,
        notes: String,
        customerLat: Double?,
        customerLng: Double?,
        quantities: OrderQuantities,
        onSuccess: () -> Unit,
    ) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var quantities by remember { mutableStateOf(OrderQuantities()) }
    var showCheckout by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !AguaNotificationHelper.canPostNotifications(context)
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val totalItems = quantities.totalItems
    val totalAmount = pricing.calculateTotal(quantities)
    val fixedProducts = remember { WaterProduct.entries.filter { !it.variablePrice } }
    val accessoryProducts = remember { WaterProduct.entries.filter { it.variablePrice } }
    val goodWish = remember { AguaNotificationHelper.clientGoodWishOfMoment() }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = if (totalItems > 0) 110.dp else 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                ClientHeroCard(
                    name = (profile?.displayName?.ifBlank { googleName } ?: googleName).substringBefore(' '),
                )
            }
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FavoriteBorder,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = goodWish,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
            item {
                Text(
                    text = "Productos con precio oficial",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            items(fixedProducts, key = { it.name }) { product ->
                ProductOrderCard(
                    product = product,
                    price = pricing.priceOf(product),
                    quantity = quantities.qtyOf(product),
                    onIncrement = { quantities = quantities.withQty(product, quantities.qtyOf(product) + 1) },
                    onDecrement = { quantities = quantities.withQty(product, quantities.qtyOf(product) - 1) },
                )
            }
            item {
                Column(modifier = Modifier.padding(top = 8.dp)) {
                    Text(
                        text = "Envases nuevos y accesorios",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Valor referencial. El domiciliario confirma el precio final al entregar.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(accessoryProducts, key = { it.name }) { product ->
                ProductOrderCard(
                    product = product,
                    price = pricing.priceOf(product),
                    quantity = quantities.qtyOf(product),
                    onIncrement = { quantities = quantities.withQty(product, quantities.qtyOf(product) + 1) },
                    onDecrement = { quantities = quantities.withQty(product, quantities.qtyOf(product) - 1) },
                )
            }
        }

        AnimatedVisibility(
            visible = totalItems > 0,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.primary,
                tonalElevation = 6.dp,
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(
                            text = if (quantities.hasVariableAccessories) {
                                "$totalItems prod. · Total aprox."
                            } else {
                                "$totalItems producto${if (totalItems > 1) "s" else ""}"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                        )
                        Text(
                            text = formatCop(totalAmount),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                    Button(
                        onClick = { showCheckout = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = MaterialTheme.colorScheme.primary,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("open_checkout_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ShoppingBag,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Pedir ahora", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showCheckout) {
        CheckoutBottomSheet(
            initialName = profile?.displayName?.ifBlank { googleName } ?: googleName,
            initialPhone = profile?.phone.orEmpty(),
            initialAddress = profile?.defaultAddress.orEmpty(),
            totalItems = totalItems,
            totalAmount = totalAmount,
            hasVariableAccessories = quantities.hasVariableAccessories,
            isBusy = isBusy,
            onDismiss = { showCheckout = false },
            onConfirm = { name, address, phone, notes, lat, lng ->
                onPlaceOrder(
                    name,
                    address,
                    phone,
                    notes,
                    lat,
                    lng,
                    quantities,
                ) {
                    quantities = OrderQuantities()
                    showCheckout = false
                }
            },
        )
    }
}

@Composable
private fun ClientHeroCard(name: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 7.2f)
            .clip(RoundedCornerShape(24.dp)),
    ) {
        BundledImage(
            resId = R.drawable.img_hero_agua_1798156606383,
            contentDescription = "Agua Cristalina a domicilio",
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xCC062847),
                            Color(0x66062847),
                            Color.Transparent,
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            Text(
                text = "Hola, $name",
                style = MaterialTheme.typography.labelLarge,
                color = Color.White.copy(alpha = 0.88f),
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "Agua fresca\nen tu puerta",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
            )
            Spacer(Modifier.height(6.dp))
            Surface(
                color = Color.White.copy(alpha = 0.22f),
                shape = RoundedCornerShape(50),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeliveryDining,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Pago en efectivo al recibir",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                    )
                }
            }
        }
    }
}

@Composable
private fun ProductOrderCard(
    product: WaterProduct,
    price: Long,
    quantity: Int,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (quantity > 0) 1.5.dp else 1.dp,
            color = if (quantity > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow),
            ) {
                ProductThumbnail(
                    product = product,
                    modifier = Modifier.fillMaxSize(),
                )
                if (product.badge != null) {
                    Surface(
                        color = if (product.variablePrice) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(bottomEnd = 10.dp),
                        modifier = Modifier.align(Alignment.TopStart),
                    ) {
                        Text(
                            text = product.badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = product.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${product.unitLabel} · ${product.description}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        if (product.variablePrice) {
                            Text(
                                text = "Ref.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = formatCop(price),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    QuantityStepper(
                        quantity = quantity,
                        onDecrement = onDecrement,
                        onIncrement = onIncrement,
                        decrementTag = "dec_${product.name.lowercase()}",
                        incrementTag = "inc_${product.name.lowercase()}",
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CheckoutBottomSheet(
    initialName: String,
    initialPhone: String,
    initialAddress: String,
    totalItems: Int,
    totalAmount: Long,
    hasVariableAccessories: Boolean,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (
        name: String,
        address: String,
        phone: String,
        notes: String,
        lat: Double?,
        lng: Double?,
    ) -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf(initialName) }
    var address by remember { mutableStateOf(initialAddress) }
    var phone by remember { mutableStateOf(initialPhone) }
    var notes by remember { mutableStateOf("") }
    var attachedCoords by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    var gpsStatusMessage by remember { mutableStateOf<String?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            val loc = fetchBestLastKnownLocation(context)
            if (loc != null) {
                attachedCoords = loc
                gpsStatusMessage = "Ubicación GPS exacta adjunta para la ruta del domiciliario."
            } else {
                gpsStatusMessage = "No se obtuvo GPS reciente; igual usaremos tu dirección escrita."
            }
        } else {
            gpsStatusMessage = "Permiso omitido. El domiciliario navegará usando tu dirección."
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Confirmar pedido",
                style = MaterialTheme.typography.headlineSmall,
            )
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "$totalItems producto${if (totalItems > 1) "s" else ""}",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = formatCop(totalAmount),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    if (hasVariableAccessories) {
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Incluye accesorios con precio fijado por el domiciliario; se confirmará al entregar.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= 80) name = it },
                label = { Text("¿Quién recibe?") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("checkout_name_input"),
            )
            OutlinedTextField(
                value = address,
                onValueChange = {
                    if (it.length <= 160) address = it
                    validationError = null
                },
                label = { Text("Dirección de entrega *") },
                placeholder = { Text("Ej: Calle 45 # 12-30, Apto 302") },
                isError = validationError != null,
                supportingText = validationError?.let { msg -> { Text(msg) } },
                modifier = Modifier.fillMaxWidth().testTag("checkout_address_input"),
            )
            OutlinedButton(
                onClick = {
                    if (hasLocationPermission(context)) {
                        val loc = fetchBestLastKnownLocation(context)
                        if (loc != null) {
                            attachedCoords = loc
                            gpsStatusMessage = "Ubicación GPS exacta adjunta para la ruta del domiciliario."
                        } else {
                            gpsStatusMessage = "Activa el GPS del teléfono o usa tu dirección escrita."
                        }
                    } else {
                        locationPermissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION,
                            )
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("attach_gps_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.MyLocation,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    if (attachedCoords != null) "Ubicación GPS adjunta (actualizar)" else "Adjuntar mi ubicación GPS (opcional)"
                )
            }
            if (gpsStatusMessage != null) {
                Text(
                    text = gpsStatusMessage.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (attachedCoords != null) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            OutlinedTextField(
                value = phone,
                onValueChange = { if (it.length <= 24) phone = it },
                label = { Text("Teléfono / WhatsApp (opcional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = notes,
                onValueChange = { if (it.length <= 200) notes = it },
                label = { Text("Notas / referencias para llegar (opcional)") },
                modifier = Modifier.fillMaxWidth(),
            )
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
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Efectivo contra entrega",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Pagas al recibir tu pedido y podrás compartir tu comprobante.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = {
                    if (address.trim().length < 3) {
                        validationError = "Ingresa una dirección válida (mín. 3 caracteres)."
                    } else {
                        onConfirm(
                            name,
                            address,
                            phone,
                            notes,
                            attachedCoords?.first,
                            attachedCoords?.second,
                        )
                    }
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("confirm_order_button"),
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text("Enviar pedido · ${formatCop(totalAmount)}", fontWeight = FontWeight.Bold)
                }
            }
            TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text("Volver")
            }
        }
    }
}

@Composable
fun ClientOrdersHistoryScreen(
    ordersState: UiState<List<WaterOrder>>,
    onCancelOrder: (String) -> Unit,
    onGoToOrder: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = "Mis pedidos",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = "Sigue el estado de tus entregas en tiempo real",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        when (ordersState) {
            is UiState.Loading -> item {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(48.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> item {
                EmptyStateCard(
                    icon = Icons.Outlined.ReceiptLong,
                    title = "No pudimos cargar tus pedidos",
                    subtitle = ordersState.message,
                )
            }
            is UiState.Success -> {
                if (ordersState.data.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.ShoppingBag,
                            title = "Aún no tienes pedidos",
                            subtitle = "Pide tu botellón, paca o hielo y aparecerá aquí al instante.",
                            actionLabel = "Hacer mi primer pedido",
                            onAction = onGoToOrder,
                        )
                    }
                } else {
                    items(ordersState.data, key = { it.id }) { order ->
                        ClientOrderHistoryCard(
                            order = order,
                            onCancel = { onCancelOrder(order.id) },
                            onShareReceipt = { shareOrderReceipt(context, order) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ClientOrderHistoryCard(
    order: WaterOrder,
    onCancel: () -> Unit,
    onShareReceipt: () -> Unit,
) {
    val context = LocalContext.current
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
                Text(
                    text = "${formatDayLabel(order.dayKey)} · ${formatTimeShort(order.createdAt)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                StatusPill(order.parsedStatus)
            }
            Text(
                text = order.itemsSummary(),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = order.deliveryAddress,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (order.driverName.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.DeliveryDining,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (order.parsedStatus == OrderStatus.EN_ROUTE) {
                                        "Tu pedido va en camino con:"
                                    } else {
                                        "Entregado por:"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = order.driverName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                if (order.driverPhone.isNotBlank()) {
                                    Text(
                                        text = "Cel / WhatsApp: ${order.driverPhone}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                        if (order.driverPhone.isNotBlank()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { dialCustomer(context, order.driverPhone) },
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("call_driver_${order.id}"),
                                ) {
                                    Icon(Icons.Outlined.Phone, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Llamar")
                                }
                                OutlinedButton(
                                    onClick = { openWhatsAppDriver(context, order) },
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("whatsapp_driver_${order.id}"),
                                ) {
                                    Icon(Icons.Outlined.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("WhatsApp")
                                }
                            }
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Efectivo · ${formatCop(order.totalAmount)}",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                when (order.parsedStatus) {
                    OrderStatus.PENDING -> OutlinedButton(
                        onClick = onCancel,
                        modifier = Modifier.height(48.dp).testTag("cancel_order_${order.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Cancel,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Cancelar")
                    }
                    OrderStatus.DELIVERED -> OutlinedButton(
                        onClick = onShareReceipt,
                        modifier = Modifier.height(48.dp).testTag("share_receipt_${order.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Comprobante")
                    }
                    else -> Unit
                }
            }
        }
    }
}
