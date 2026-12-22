package pe.edu.unap.explorepuno.feature.administracion

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role as SemanticsRole
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pe.edu.unap.explorepuno.domain.model.AdminUser
import pe.edu.unap.explorepuno.domain.model.Role
import pe.edu.unap.explorepuno.core.designsystem.component.FormTextField
// Pestaña Usuarios: buscar cuentas, cambiar rol y activar o desactivar.
@Composable
internal fun UsersTab(viewModel: AdminUsersViewModel = hiltViewModel()) {
    val items by viewModel.items.collectAsStateWithLifecycle()
    val busyId by viewModel.busyId.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val roleFor by viewModel.roleFor.collectAsStateWithLifecycle()
    val confirmReset by viewModel.confirmReset.collectAsStateWithLifecycle()
    val temporary by viewModel.temporaryPassword.collectAsStateWithLifecycle()

    TabBody(viewModel) {
        FormTextField(
            value = query,
            onValueChange = viewModel::onQueryChange,
            label = "Buscar por nombre o correo",
            error = null,
            testTag = "admin_buscar_usuario",
            imeAction = ImeAction.Search,
            onImeAction = viewModel::load,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        AdminList(items, viewModel::load) { user ->
            UserRow(
                user = user,
                busy = busyId == user.id,
                onRole = { viewModel.openRole(user) },
                onToggleActive = { viewModel.toggleActive(user) },
                onTemporaryPassword = { viewModel.askTemporaryPassword(user) },
            )
        }
    }

    roleFor?.let { user ->
        RoleDialog(user = user, onPick = viewModel::changeRole, onDismiss = viewModel::dismissRole)
    }
    confirmReset?.let { user ->
        AlertDialog(
            onDismissRequest = viewModel::dismissReset,
            title = { Text("¿Generar clave temporal?") },
            text = {
                Text(
                    "${user.name} deberá entrar con la clave temporal y cambiarla. Su clave actual deja de " +
                        "servir y se cierran sus sesiones abiertas.",
                )
            },
            confirmButton = {
                TextButton(onClick = viewModel::generateTemporaryPassword, modifier = Modifier.testTag("admin_confirmar_clave")) {
                    Text("Generar")
                }
            },
            dismissButton = { TextButton(onClick = viewModel::dismissReset) { Text("Cancelar") } },
        )
    }
    temporary?.let { (user, password) ->
        AlertDialog(
            onDismissRequest = viewModel::dismissTemporaryPassword,
            title = { Text("Clave temporal de ${user.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Entrégasela por un medio seguro. No se volverá a mostrar.")
                    Text(
                        password,
                        style = MaterialTheme.typography.headlineSmall,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.testTag("admin_clave_temporal"),
                    )
                }
            },
            confirmButton = { TextButton(onClick = viewModel::dismissTemporaryPassword) { Text("Listo") } },
        )
    }
}

@Composable
private fun UserRow(
    user: AdminUser,
    busy: Boolean,
    onRole: () -> Unit,
    onToggleActive: () -> Unit,
    onTemporaryPassword: () -> Unit,
) {
    AdminCard(testTag = "admin_usuario_${user.id}") {
        Text(user.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(user.email, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            "${user.role.label} · ${if (user.isActive) "Activa" else "Desactivada"}",
            style = MaterialTheme.typography.bodyMedium,
            color = if (user.isActive) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onRole, enabled = !busy) { Text("Cambiar rol") }
            OutlinedButton(onClick = onToggleActive, enabled = !busy) { Text(if (user.isActive) "Desactivar" else "Activar") }
            OutlinedButton(onClick = onTemporaryPassword, enabled = !busy) { Text("Clave temporal") }
        }
    }
}

@Composable
private fun RoleDialog(user: AdminUser, onPick: (Role) -> Unit, onDismiss: () -> Unit) {
    var choice by rememberSaveable(user.id) { mutableIntStateOf(user.role.ordinal) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rol de ${user.name}") },
        text = {
            Column {
                Role.entries.forEach { role ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .selectable(
                                selected = choice == role.ordinal,
                                onClick = { choice = role.ordinal },
                                role = SemanticsRole.RadioButton,
                            )
                            .testTag("admin_rol_${role.name.lowercase()}"),
                    ) {
                        RadioButton(selected = choice == role.ordinal, onClick = null)
                        Text(role.label, modifier = Modifier.padding(start = 8.dp))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onPick(Role.entries[choice]) }, modifier = Modifier.testTag("admin_guardar_rol")) {
                Text("Guardar")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

// ---------------------------------------------------------------- Reseñas
