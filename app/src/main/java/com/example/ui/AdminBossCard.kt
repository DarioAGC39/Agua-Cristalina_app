package com.example.ui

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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.unit.dp
import com.example.data.AuthorizedBoss
import com.example.data.UiState

@Composable
fun BossAccountsCard(
    bosses: List<AuthorizedBoss>,
    onAddBoss: () -> Unit,
    onToggleBoss: (AuthorizedBoss, Boolean) -> Unit,
    onDeleteBoss: (AuthorizedBoss) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Outlined.WorkspacePremium,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Cuentas de Jefe",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Ven ventas de oficina, domiciliarios, estadísticas y reportes PDF/Excel.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                TextButton(
                    onClick = onAddBoss,
                    modifier = Modifier.height(48.dp).testTag("add_boss_button"),
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(2.dp))
                    Text("Autorizar")
                }
            }
            if (bosses.isEmpty()) {
                Text(
                    text = "Aún no hay otro correo de Jefe autorizado. (Puedes entrar al modo Jefe desde el botón superior).",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                bosses.forEach { boss ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(boss.displayName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(boss.email, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                            Switch(
                                checked = boss.active,
                                onCheckedChange = { onToggleBoss(boss, it) },
                            )
                            IconButton(onClick = { onDeleteBoss(boss) }) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Quitar acceso de Jefe",
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddBossSheet(
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (email: String, displayName: String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Autorizar cuenta de Jefe", style = MaterialTheme.typography.headlineSmall)
            Text(
                "El dueño o Jefe podrá iniciar sesión con este correo de Google y consultar todo el tablero financiero, estadísticas y reportes PDF/Excel.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= 80) name = it; error = null },
                label = { Text("Nombre del Jefe *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("boss_name_input"),
            )
            OutlinedTextField(
                value = email,
                onValueChange = { if (it.length <= 160) email = it.trim(); error = null },
                label = { Text("Correo Google *") },
                placeholder = { Text("jefe@gmail.com") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("boss_email_input"),
            )
            if (error != null) {
                Text(error.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            Button(
                onClick = {
                    val cleanEmail = email.trim().lowercase()
                    when {
                        name.trim().length < 2 -> error = "Ingresa el nombre del Jefe."
                        !cleanEmail.contains("@") || cleanEmail.length < 5 -> error = "Ingresa un correo Google válido."
                        else -> onSave(cleanEmail, name.trim())
                    }
                },
                enabled = !isBusy,
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_boss_button"),
            ) {
                Text("Autorizar Jefe", fontWeight = FontWeight.Bold)
            }
            TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text("Cancelar")
            }
        }
    }
}

@Composable
fun AdminBossesScreen(
    bossesState: UiState<List<AuthorizedBoss>>,
    isBusy: Boolean,
    onSaveBoss: (email: String, displayName: String, active: Boolean, exists: Boolean, onDone: () -> Unit) -> Unit,
    onDeleteBoss: (AuthorizedBoss) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showBossSheet by remember { mutableStateOf(false) }
    val bossList = (bossesState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Cuentas de Jefe",
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text(
                    text = "El Jefe crea y administra las cuentas de domiciliarios, los contratos de empresas con sus precios y consulta todos los reportes del negocio.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item {
            BossAccountsCard(
                bosses = bossList,
                onAddBoss = { showBossSheet = true },
                onToggleBoss = { boss, active ->
                    onSaveBoss(boss.email, boss.displayName, active, true) {}
                },
                onDeleteBoss = onDeleteBoss,
            )
        }
    }

    if (showBossSheet) {
        AddBossSheet(
            isBusy = isBusy,
            onDismiss = { showBossSheet = false },
            onSave = { email, name ->
                onSaveBoss(email, name, true, false) { showBossSheet = false }
            },
        )
    }
}
