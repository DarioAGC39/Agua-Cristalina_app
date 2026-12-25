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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeliveryDining
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PriceChange
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.TwoWheeler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AuthorizedDriver
import com.example.data.CompanyPricing
import com.example.data.OrderStatus
import com.example.data.UiState
import com.example.data.WaterOrder
import com.example.data.WaterProduct
import com.example.data.formatCop
import com.example.data.formatDayLabel
import com.example.data.formatTimeShort
import com.example.util.shareOrderReceipt

@Composable
fun AdminDriversScreen(
    driversState: UiState<List<AuthorizedDriver>>,
    isBusy: Boolean,
    onSaveDriver: (
        email: String,
        displayName: String,
        phone: String,
        vehicle: String,
        username: String,
        initialPassword: String,
        motoRentalCost: Long,
        active: Boolean,
        exists: Boolean,
        onDone: () -> Unit,
    ) -> Unit,
    onToggleActive: (AuthorizedDriver, Boolean) -> Unit,
    onDeleteDriver: (AuthorizedDriver) -> Unit,
    modifier: Modifier = Modifier,
) {
    var editingDriver by remember { mutableStateOf<AuthorizedDriver?>(null) }
    var showCreateSheet by remember { mutableStateOf(false) }
    var driverToDelete by remember { mutableStateOf<AuthorizedDriver?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf(DriverAccountFilter.ALL) }

    val list = (driversState as? UiState.Success)?.data.orEmpty()
    val activeCount = list.count { it.active }
    val inactiveCount = list.count { !it.active }
    val filteredList = remember(list, searchQuery, statusFilter) {
        val q = searchQuery.trim().lowercase()
        list.filter { driver ->
            val matchesStatus = when (statusFilter) {
                DriverAccountFilter.ALL -> true
                DriverAccountFilter.ACTIVE -> driver.active
                DriverAccountFilter.INACTIVE -> !driver.active
            }
            val matchesSearch = q.isBlank() ||
                driver.displayName.lowercase().contains(q) ||
                driver.username.lowercase().contains(q) ||
                driver.email.lowercase().contains(q) ||
                driver.phone.lowercase().contains(q)
            matchesStatus && matchesSearch
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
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
                                    MaterialTheme.colorScheme.secondary,
                                )
                            )
                        ),
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AdminPanelSettings,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Domiciliarios · Gestión de Jefe",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                            )
                            Text(
                                text = "$activeCount activo${if (activeCount == 1) "" else "s"} · $inactiveCount desactivado${if (inactiveCount == 1) "" else "s"} · ${list.size} total",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.9f),
                            )
                        }
                    }
                }
            }
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Buscar por nombre, usuario o correo...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Limpiar búsqueda")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("admin_driver_search_input"),
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DriverAccountFilter.entries.forEach { filter ->
                        val count = when (filter) {
                            DriverAccountFilter.ALL -> list.size
                            DriverAccountFilter.ACTIVE -> activeCount
                            DriverAccountFilter.INACTIVE -> inactiveCount
                        }
                        FilterChip(
                            selected = statusFilter == filter,
                            onClick = { statusFilter = filter },
                            label = { Text("${filter.label} ($count)") },
                            modifier = Modifier.testTag("admin_driver_filter_${filter.name.lowercase()}"),
                        )
                    }
                }
            }

            when (driversState) {
                is UiState.Loading -> item {
                    Box(modifier = Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> item {
                    EmptyStateCard(
                        icon = Icons.Outlined.DeliveryDining,
                        title = "Error al cargar",
                        subtitle = driversState.message,
                    )
                }
                is UiState.Success -> {
                    if (list.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Outlined.TwoWheeler,
                                title = "Aún no hay domiciliarios",
                                subtitle = "Crea la cuenta del primer domiciliario para poder administrarla aquí.",
                                actionLabel = "Crear domiciliario",
                                onAction = { showCreateSheet = true },
                            )
                        }
                    } else if (filteredList.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Outlined.Search,
                                title = "Sin resultados",
                                subtitle = "No hay domiciliarios que coincidan con el filtro actual.",
                                actionLabel = "Mostrar todos",
                                onAction = {
                                    searchQuery = ""
                                    statusFilter = DriverAccountFilter.ALL
                                },
                            )
                        }
                    } else {
                        items(filteredList, key = { it.email }) { driver ->
                            AuthorizedDriverCard(
                                driver = driver,
                                onToggleActive = { onToggleActive(driver, it) },
                                onEdit = { editingDriver = driver },
                                onDelete = { driverToDelete = driver },
                            )
                        }
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { showCreateSheet = true },
            icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
            text = { Text("Nuevo domiciliario") },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_driver_fab"),
        )
    }

    if (showCreateSheet || editingDriver != null) {
        val current = editingDriver
        AddEditDriverSheet(
            existing = current,
            isBusy = isBusy,
            onDismiss = {
                showCreateSheet = false
                editingDriver = null
            },
            onSave = { email, name, phone, vehicle, username, initialPassword, motoRentalCost, active ->
                onSaveDriver(email, name, phone, vehicle, username, initialPassword, motoRentalCost, active, current != null) {
                    showCreateSheet = false
                    editingDriver = null
                }
            },
        )
    }

    driverToDelete?.let { driver ->
        AlertDialog(
            onDismissRequest = { driverToDelete = null },
            title = { Text("Eliminar domiciliario") },
            text = {
                Text("¿Quitar el acceso de ${driver.displayName} (${driver.email})? Ya no podrá tomar pedidos ni usar el modo Domiciliario.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteDriver(driver)
                        driverToDelete = null
                    },
                ) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { driverToDelete = null }) {
                    Text("Cancelar")
                }
            },
        )
    }
}

private enum class DriverAccountFilter(val label: String) {
    ALL("Todos"),
    ACTIVE("Activos"),
    INACTIVE("Desactivados"),
}

@Composable
private fun AuthorizedDriverCard(
    driver: AuthorizedDriver,
    onToggleActive: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (driver.active) MaterialTheme.colorScheme.outlineVariant else MaterialTheme.colorScheme.error.copy(alpha = 0.45f),
        ),
        modifier = Modifier.fillMaxWidth().testTag("driver_admin_card_${driver.email}"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = driver.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    if (driver.username.isNotBlank()) {
                        Text(
                            text = "Usuario: @${driver.username}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                    Text(
                        text = driver.email,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    val meta = listOfNotNull(
                        driver.phone.takeIf { it.isNotBlank() }?.let { "Tel: $it" },
                        driver.vehicle.takeIf { it.isNotBlank() },
                    ).joinToString(" · ")
                    if (meta.isNotBlank()) {
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Switch(
                    checked = driver.active,
                    onCheckedChange = onToggleActive,
                    modifier = Modifier.testTag("driver_switch_${driver.email}"),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (driver.active) {
                        MaterialTheme.colorScheme.tertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.errorContainer
                    },
                ) {
                    Text(
                        text = if (driver.active) "Activo" else "Desactivado",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (driver.active) {
                            MaterialTheme.colorScheme.onTertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.onErrorContainer
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                if (driver.mustChangePassword) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Text(
                            text = "Clave temporal",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                } else if (driver.needsProfileCompletion) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = "Falta perfil",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
                if (driver.motoRentalCost > 0L) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                    ) {
                        Text(
                            text = "Moto: ${formatCop(driver.motoRentalCost)}/día",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onEdit,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("edit_driver_${driver.email}"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Modificar", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = { onToggleActive(!driver.active) },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = if (driver.active) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.tertiary
                        },
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("toggle_driver_${driver.email}"),
                ) {
                    Icon(
                        imageVector = if (driver.active) Icons.Outlined.Block else Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (driver.active) "Desactivar" else "Activar",
                        maxLines = 1,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
                OutlinedButton(
                    onClick = onDelete,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("delete_driver_${driver.email}"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Eliminar", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddEditDriverSheet(
    existing: AuthorizedDriver?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        email: String,
        name: String,
        phone: String,
        vehicle: String,
        username: String,
        initialPassword: String,
        motoRentalCost: Long,
        active: Boolean,
    ) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var email by remember { mutableStateOf(existing?.email.orEmpty()) }
    var name by remember { mutableStateOf(existing?.displayName.orEmpty()) }
    var username by remember { mutableStateOf(existing?.username.orEmpty()) }
    var initialPassword by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf(existing?.phone.orEmpty()) }
    var vehicle by remember { mutableStateOf(existing?.vehicle.orEmpty()) }
    var motoRentalText by remember {
        mutableStateOf(
            if (existing != null && existing.motoRentalCost > 0L) existing.motoRentalCost.toString() else ""
        )
    }
    var active by remember { mutableStateOf(existing?.active ?: true) }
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
            Text(
                text = if (existing == null) "Crear cuenta de domiciliario" else "Editar domiciliario",
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                text = "Asigna usuario y contraseña temporal. En su primer ingreso deberá cambiar la contraseña y completar su nombre completo y WhatsApp.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = name,
                onValueChange = {
                    if (it.length <= 80) name = it
                    error = null
                },
                label = { Text("Nombre completo *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("driver_name_input"),
            )
            OutlinedTextField(
                value = email,
                onValueChange = {
                    if (it.length <= 160) email = it.trim()
                    error = null
                },
                label = { Text("Correo Google autorizado *") },
                placeholder = { Text("ejemplo@gmail.com") },
                enabled = existing == null,
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("driver_email_input"),
            )
            OutlinedTextField(
                value = username,
                onValueChange = {
                    if (it.length <= 32) username = it.trim().lowercase()
                    error = null
                },
                label = { Text("Usuario *") },
                placeholder = { Text("Ej: carlos.ruta") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("driver_username_input"),
            )
            OutlinedTextField(
                value = initialPassword,
                onValueChange = {
                    if (it.length <= 64) initialPassword = it
                    error = null
                },
                label = {
                    Text(
                        if (existing == null) {
                            "Contraseña temporal * (mín. 6)"
                        } else {
                            "Nueva contraseña temporal (opcional)"
                        }
                    )
                },
                placeholder = { Text("El domiciliario la cambiará al entrar") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("driver_password_input"),
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { if (it.length <= 24) phone = it },
                label = { Text("Teléfono / WhatsApp (opcional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = vehicle,
                onValueChange = { if (it.length <= 60) vehicle = it },
                label = { Text("Moto / Vehículo / Placa (opcional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = motoRentalText,
                onValueChange = { motoRentalText = it.filter(Char::isDigit).take(7) },
                label = { Text("Alquiler diario de moto (COP)") },
                placeholder = { Text("Ej: 15000 (0 si usa moto propia)") },
                supportingText = {
                    Text("Queda fijo en las cuentas del domiciliario. Solo el administrador puede cambiarlo.")
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("driver_moto_rental_input"),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Acceso habilitado", style = MaterialTheme.typography.titleSmall)
                Switch(checked = active, onCheckedChange = { active = it })
            }
            if (error != null) {
                Text(
                    text = error.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Button(
                onClick = {
                    val cleanEmail = email.trim().lowercase()
                    val cleanName = name.trim()
                    val cleanUser = username.trim().lowercase()
                    val cleanPass = initialPassword.trim()
                    val parsedRental = motoRentalText.toLongOrNull() ?: 0L
                    when {
                        cleanName.isBlank() -> error = "Ingresa el nombre del domiciliario."
                        !cleanEmail.contains("@") || cleanEmail.length < 5 ->
                            error = "Ingresa un correo Google válido."
                        cleanUser.length < 3 -> error = "Ingresa un usuario de al menos 3 caracteres."
                        existing == null && cleanPass.length < 6 ->
                            error = "Asigna una contraseña temporal de al menos 6 caracteres."
                        existing != null && cleanPass.isNotEmpty() && cleanPass.length < 6 ->
                            error = "La nueva contraseña debe tener al menos 6 caracteres."
                        parsedRental !in 0L..5_000_000L ->
                            error = "El alquiler debe estar entre $0 y $5.000.000."
                        else -> onSave(cleanEmail, cleanName, phone.trim(), vehicle.trim(), cleanUser, cleanPass, parsedRental, active)
                    }
                },
                enabled = !isBusy,
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_driver_button"),
            ) {
                Text(if (existing == null) "Crear cuenta y autorizar" else "Guardar cambios")
            }
            TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text("Cancelar")
            }
        }
    }
}

@Composable
fun AdminPricingScreen(
    current: CompanyPricing,
    isBusy: Boolean,
    onSavePricing: (CompanyPricing) -> Unit,
    modifier: Modifier = Modifier,
) {
    var bCost by remember(current.updatedAt, current.botellonCost) { mutableStateOf(current.botellonCost.toString()) }
    var bPrice by remember(current.updatedAt, current.botellonPrice) { mutableStateOf(current.botellonPrice.toString()) }
    var pCost by remember(current.updatedAt, current.paca24Cost) { mutableStateOf(current.paca24Cost.toString()) }
    var pPrice by remember(current.updatedAt, current.paca24Price) { mutableStateOf(current.paca24Price.toString()) }
    var boCost by remember(current.updatedAt, current.bolsa6lCost) { mutableStateOf(current.bolsa6lCost.toString()) }
    var boPrice by remember(current.updatedAt, current.bolsa6lPrice) { mutableStateOf(current.bolsa6lPrice.toString()) }
    var hCost by remember(current.updatedAt, current.hielo3kgCost) { mutableStateOf(current.hielo3kgCost.toString()) }
    var hPrice by remember(current.updatedAt, current.hielo3kgPrice) { mutableStateOf(current.hielo3kgPrice.toString()) }

    var bnCost by remember(current.updatedAt, current.botellonNuevoCost) { mutableStateOf(current.botellonNuevoCost.toString()) }
    var bnRef by remember(current.updatedAt, current.botellonNuevoRefPrice) { mutableStateOf(current.botellonNuevoRefPrice.toString()) }
    var vCost by remember(current.updatedAt, current.valvulaCost) { mutableStateOf(current.valvulaCost.toString()) }
    var vRef by remember(current.updatedAt, current.valvulaRefPrice) { mutableStateOf(current.valvulaRefPrice.toString()) }
    var baseCost by remember(current.updatedAt, current.baseCost) { mutableStateOf(current.baseCost.toString()) }
    var baseRef by remember(current.updatedAt, current.baseRefPrice) { mutableStateOf(current.baseRefPrice.toString()) }

    var offBotellon by remember(current.updatedAt, current.officeBotellonPrice) { mutableStateOf(current.officeBotellonPrice.toString()) }
    var offPaca24 by remember(current.updatedAt, current.officePaca24Price) { mutableStateOf(current.officePaca24Price.toString()) }
    var offBolsa6l by remember(current.updatedAt, current.officeBolsa6lPrice) { mutableStateOf(current.officeBolsa6lPrice.toString()) }
    var offHielo3kg by remember(current.updatedAt, current.officeHielo3kgPrice) { mutableStateOf(current.officeHielo3kgPrice.toString()) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.PriceChange,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Precios oficiales",
                    style = MaterialTheme.typography.headlineMedium,
                )
            }
            Text(
                text = "Los cambios se aplican al instante para clientes y domiciliarios.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Productos con precio fijo",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    PricePairFields(WaterProduct.BOTELLON.title, bCost, { bCost = it }, bPrice, { bPrice = it })
                    PricePairFields(WaterProduct.PACA_24.title, pCost, { pCost = it }, pPrice, { pPrice = it })
                    PricePairFields(WaterProduct.BOLSA_6L.title, boCost, { boCost = it }, boPrice, { boPrice = it })
                    PricePairFields(WaterProduct.HIELO_3KG.title, hCost, { hCost = it }, hPrice, { hPrice = it })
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
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Accesorios (referencia)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Cada domiciliario fija su propio precio final al cliente para estos productos.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    PricePairFields(WaterProduct.BOTELLON_NUEVO.title, bnCost, { bnCost = it }, bnRef, { bnRef = it })
                    PricePairFields(WaterProduct.VALVULA.title, vCost, { vCost = it }, vRef, { vRef = it })
                    PricePairFields(WaterProduct.BASE_BOTELLON.title, baseCost, { baseCost = it }, baseRef, { baseRef = it })
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Precios de oficina (mostrador)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Precios para clientes que compran directamente en la oficina. Puedes cambiarlos cada año.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = offBotellon,
                            onValueChange = { offBotellon = it.filter(Char::isDigit).take(7) },
                            label = { Text("Botellón 20 L") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = offHielo3kg,
                            onValueChange = { offHielo3kg = it.filter(Char::isDigit).take(7) },
                            label = { Text("Hielo 3 kg") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = offBolsa6l,
                            onValueChange = { offBolsa6l = it.filter(Char::isDigit).take(7) },
                            label = { Text("Bolsa 6 L") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = offPaca24,
                            onValueChange = { offPaca24 = it.filter(Char::isDigit).take(7) },
                            label = { Text("Paca x24") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        item {
            Button(
                onClick = {
                    onSavePricing(
                        current.copy(
                            botellonCost = bCost.toLongOrNull() ?: current.botellonCost,
                            botellonPrice = bPrice.toLongOrNull() ?: current.botellonPrice,
                            paca24Cost = pCost.toLongOrNull() ?: current.paca24Cost,
                            paca24Price = pPrice.toLongOrNull() ?: current.paca24Price,
                            bolsa6lCost = boCost.toLongOrNull() ?: current.bolsa6lCost,
                            bolsa6lPrice = boPrice.toLongOrNull() ?: current.bolsa6lPrice,
                            hielo3kgCost = hCost.toLongOrNull() ?: current.hielo3kgCost,
                            hielo3kgPrice = hPrice.toLongOrNull() ?: current.hielo3kgPrice,
                            botellonNuevoCost = bnCost.toLongOrNull() ?: current.botellonNuevoCost,
                            botellonNuevoRefPrice = bnRef.toLongOrNull() ?: current.botellonNuevoRefPrice,
                            valvulaCost = vCost.toLongOrNull() ?: current.valvulaCost,
                            valvulaRefPrice = vRef.toLongOrNull() ?: current.valvulaRefPrice,
                            baseCost = baseCost.toLongOrNull() ?: current.baseCost,
                            baseRefPrice = baseRef.toLongOrNull() ?: current.baseRefPrice,
                            officeBotellonPrice = offBotellon.toLongOrNull() ?: current.officeBotellonPrice,
                            officePaca24Price = offPaca24.toLongOrNull() ?: current.officePaca24Price,
                            officeBolsa6lPrice = offBolsa6l.toLongOrNull() ?: current.officeBolsa6lPrice,
                            officeHielo3kgPrice = offHielo3kg.toLongOrNull() ?: current.officeHielo3kgPrice,
                        )
                    )
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_company_pricing_button"),
            ) {
                Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Guardar precios oficiales", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun AdminOrdersOverviewScreen(
    ordersState: UiState<List<WaterOrder>>,
    dayKey: String,
    onPrevDay: () -> Unit,
    onNextDay: () -> Unit,
    onSelectToday: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val orders = (ordersState as? UiState.Success)?.data.orEmpty()
    val pendingCount = orders.count { it.parsedStatus == OrderStatus.PENDING }
    val enRouteCount = orders.count { it.parsedStatus == OrderStatus.EN_ROUTE }
    val deliveredOrders = orders.filter { it.parsedStatus == OrderStatus.DELIVERED }
    val totalCashSales = deliveredOrders.sumOf { it.totalAmount }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = "Pedidos de la empresa",
                style = MaterialTheme.typography.headlineMedium,
            )
            Spacer(Modifier.height(10.dp))
            DaySelectorBar(
                dayKey = dayKey,
                onPrevDay = onPrevDay,
                onNextDay = onNextDay,
                onSelectToday = onSelectToday,
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AdminStatChip("Pendientes", pendingCount.toString(), MaterialTheme.colorScheme.secondaryContainer, Modifier.weight(1f))
                AdminStatChip("En ruta", enRouteCount.toString(), MaterialTheme.colorScheme.primaryContainer, Modifier.weight(1f))
                AdminStatChip("Entregados", deliveredOrders.size.toString(), MaterialTheme.colorScheme.tertiaryContainer, Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Total cobrado en efectivo", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = formatCop(totalCashSales),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.tertiary,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        when (ordersState) {
            is UiState.Loading -> item {
                Box(modifier = Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> item {
                EmptyStateCard(
                    icon = Icons.Outlined.ReceiptLong,
                    title = "No se pudieron cargar los pedidos",
                    subtitle = ordersState.message,
                )
            }
            is UiState.Success -> {
                if (orders.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.ReceiptLong,
                            title = "Aún no hay pedidos",
                            subtitle = "Cuando los clientes o domiciliarios registren movimientos aparecerán aquí.",
                        )
                    }
                } else {
                    items(orders, key = { it.id }) { order ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "${order.customerName} · ${formatDayLabel(order.dayKey)} ${formatTimeShort(order.createdAt)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    StatusPill(order.parsedStatus)
                                }
                                Text(
                                    text = order.itemsSummary(),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = order.deliveryAddress + if (order.driverName.isNotBlank()) " · Dom: ${order.driverName}" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Efectivo · ${formatCop(order.totalAmount)}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    if (order.parsedStatus == OrderStatus.DELIVERED) {
                                        TextButton(onClick = { shareOrderReceipt(context, order) }) {
                                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Recibo")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminStatChip(
    label: String,
    value: String,
    bgColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall)
        }
    }
}
