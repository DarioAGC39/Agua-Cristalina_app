package com.example.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.ContractCompany
import com.example.data.UiState
import com.example.data.formatCop

@Composable
fun AdminContractsScreen(
    contractsState: UiState<List<ContractCompany>>,
    isBusy: Boolean,
    onSaveContract: (
        existingId: String?,
        name: String,
        address: String,
        phone: String,
        notes: String,
        deliveryFee: Long,
        botellonContractPrice: Long,
        active: Boolean,
        onDone: () -> Unit,
    ) -> Unit,
    onDeleteContract: (ContractCompany) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showCreateSheet by remember { mutableStateOf(false) }
    var editingCompany by remember { mutableStateOf<ContractCompany?>(null) }
    var companyToDelete by remember { mutableStateOf<ContractCompany?>(null) }

    val list = (contractsState as? UiState.Success)?.data.orEmpty()

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(
                    text = "Empresas con contrato",
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text(
                    text = "Como Jefe, aquí creas las empresas con contrato y fijas sus precios y el valor del domicilio. El sistema descuenta el agua al domiciliario y le suma el domicilio pactado.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            when (contractsState) {
                is UiState.Loading -> item {
                    Box(modifier = Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> item {
                    EmptyStateCard(
                        icon = Icons.Outlined.Business,
                        title = "Error al cargar",
                        subtitle = contractsState.message,
                    )
                }
                is UiState.Success -> {
                    if (list.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Outlined.Business,
                                title = "Sin empresas con contrato",
                                subtitle = "Registra aquí oficinas, colegios o empresas con convenio para que los domiciliarios reporten sus entregas.",
                                actionLabel = "Agregar empresa",
                                onAction = { showCreateSheet = true },
                            )
                        }
                    } else {
                        items(list, key = { it.id }) { company ->
                            ContractCompanyCard(
                                company = company,
                                onToggleActive = { active ->
                                    onSaveContract(
                                        company.id,
                                        company.name,
                                        company.address,
                                        company.phone,
                                        company.notes,
                                        company.deliveryFee,
                                        company.botellonContractPrice,
                                        active,
                                    ) {}
                                },
                                onEdit = { editingCompany = company },
                                onDelete = { companyToDelete = company },
                            )
                        }
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { showCreateSheet = true },
            icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
            text = { Text("Nueva empresa") },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_contract_company_fab"),
        )
    }

    if (showCreateSheet || editingCompany != null) {
        val current = editingCompany
        AddEditContractSheet(
            existing = current,
            isBusy = isBusy,
            onDismiss = {
                showCreateSheet = false
                editingCompany = null
            },
            onSave = { name, address, phone, notes, fee, botellonPrice, active ->
                onSaveContract(
                    current?.id,
                    name,
                    address,
                    phone,
                    notes,
                    fee,
                    botellonPrice,
                    active,
                ) {
                    showCreateSheet = false
                    editingCompany = null
                }
            },
        )
    }

    companyToDelete?.let { company ->
        AlertDialog(
            onDismissRequest = { companyToDelete = null },
            title = { Text("Eliminar empresa con contrato") },
            text = { Text("¿Eliminar ${company.name}? Las entregas históricas permanecerán en los reportes.") },
            confirmButton = {
                Button(onClick = {
                    onDeleteContract(company)
                    companyToDelete = null
                }) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { companyToDelete = null }) { Text("Cancelar") }
            },
        )
    }
}

@Composable
private fun ContractCompanyCard(
    company: ContractCompany,
    onToggleActive: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (company.active) MaterialTheme.colorScheme.outlineVariant else MaterialTheme.colorScheme.error.copy(alpha = 0.45f),
        ),
        modifier = Modifier.fillMaxWidth().testTag("contract_company_card_${company.id}"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(company.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (company.address.isNotBlank()) {
                        Text(company.address, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (company.phone.isNotBlank()) {
                        Text("Tel: ${company.phone}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
                Switch(checked = company.active, onCheckedChange = onToggleActive)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.tertiaryContainer) {
                    Text(
                        text = "Domicilio dom.: +${formatCop(company.deliveryFee)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.primaryContainer) {
                    Text(
                        text = "Botellón: ${formatCop(company.botellonContractPrice)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onEdit,
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Editar")
                }
                OutlinedButton(
                    onClick = onDelete,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Eliminar")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddEditContractSheet(
    existing: ContractCompany?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        address: String,
        phone: String,
        notes: String,
        deliveryFee: Long,
        botellonContractPrice: Long,
        active: Boolean,
    ) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var address by remember { mutableStateOf(existing?.address.orEmpty()) }
    var phone by remember { mutableStateOf(existing?.phone.orEmpty()) }
    var notes by remember { mutableStateOf(existing?.notes.orEmpty()) }
    var feeText by remember { mutableStateOf((existing?.deliveryFee ?: 2000L).toString()) }
    var priceText by remember { mutableStateOf((existing?.botellonContractPrice ?: 5000L).toString()) }
    var active by remember { mutableStateOf(existing?.active ?: true) }
    var error by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = if (existing == null) "Nueva empresa con contrato" else "Editar empresa",
                style = MaterialTheme.typography.headlineSmall,
            )
            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= 100) name = it; error = null },
                label = { Text("Nombre de la empresa *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("contract_name_input"),
            )
            OutlinedTextField(
                value = address,
                onValueChange = { if (it.length <= 160) address = it },
                label = { Text("Dirección de entrega") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { if (it.length <= 24) phone = it },
                label = { Text("Teléfono / contacto") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = feeText,
                onValueChange = { feeText = it.filter(Char::isDigit).take(7) },
                label = { Text("Valor domicilio pagado al domiciliario (COP)") },
                supportingText = { Text("Se le suma a la ganancia del domiciliario por cada entrega.") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("contract_fee_input"),
            )
            OutlinedTextField(
                value = priceText,
                onValueChange = { priceText = it.filter(Char::isDigit).take(7) },
                label = { Text("Precio del botellón para el contrato (COP)") },
                supportingText = { Text("Se contabiliza en el reporte del Jefe (no lo paga el domiciliario).") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("contract_price_input"),
            )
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
                Text("Contrato activo", style = MaterialTheme.typography.titleSmall)
                Switch(checked = active, onCheckedChange = { active = it })
            }
            if (error != null) {
                Text(error.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            Button(
                onClick = {
                    val cleanName = name.trim()
                    if (cleanName.length < 2) {
                        error = "Ingresa el nombre de la empresa."
                        return@Button
                    }
                    onSave(
                        cleanName,
                        address.trim(),
                        phone.trim(),
                        notes.trim(),
                        feeText.toLongOrNull() ?: 0L,
                        priceText.toLongOrNull() ?: 5000L,
                        active,
                    )
                },
                enabled = !isBusy,
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_contract_button"),
            ) {
                Text(if (existing == null) "Guardar empresa" else "Guardar cambios", fontWeight = FontWeight.Bold)
            }
            TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text("Cancelar")
            }
        }
    }
}
