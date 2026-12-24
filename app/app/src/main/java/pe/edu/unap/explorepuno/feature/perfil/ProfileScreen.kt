package pe.edu.unap.explorepuno.feature.perfil

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import pe.edu.unap.explorepuno.R
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role as SemanticsRole
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pe.edu.unap.explorepuno.core.designsystem.component.LoadingState
import pe.edu.unap.explorepuno.domain.model.Role
import pe.edu.unap.explorepuno.domain.model.SessionState
import pe.edu.unap.explorepuno.domain.model.User
import pe.edu.unap.explorepuno.core.designsystem.component.FormErrorBanner
import pe.edu.unap.explorepuno.core.designsystem.component.FormTextField
import pe.edu.unap.explorepuno.core.designsystem.component.PasswordField
import kotlinx.coroutines.delay

@Composable
fun ProfileRoute(
    onOpenLogin: () -> Unit,
    onOpenRegister: () -> Unit,
    onOpenMyBusinesses: () -> Unit,
    onOpenAdmin: () -> Unit,
    onLoggedOut: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel(),
    themeViewModel: AppThemeViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val settings by themeViewModel.settings.collectAsStateWithLifecycle()
    val user = (uiState.session as? SessionState.SignedIn)?.user

    // Después de una clave temporal el servidor pide cambiarla: se abre el diálogo solo.
    LaunchedEffect(user?.mustChangePassword) {
        if (user?.mustChangePassword == true && uiState.changePassword == null) viewModel.openChangePassword()
    }
    LaunchedEffect(uiState.message) {
        if (uiState.message != null) {
            delay(3_000)
            viewModel.clearMessage()
        }
    }

    ProfileScreen(
        uiState = uiState,
        onOpenLogin = onOpenLogin,
        onOpenRegister = onOpenRegister,
        onOpenMyBusinesses = onOpenMyBusinesses,
        onOpenAdmin = onOpenAdmin,
        darkMode = settings.darkModeEnabled,
        onDarkModeChange = themeViewModel::setDarkMode,
        dynamicColor = settings.dynamicColorEnabled,
        onDynamicColorChange = themeViewModel::setDynamicColor,
        onEditName = viewModel::openEditName,
        onChangePassword = viewModel::openChangePassword,
        onLogout = {
            viewModel.logout()
            onLoggedOut()
        },
    )

    uiState.editName?.let { edit ->
        EditNameDialog(
            state = edit,
            onNameChange = viewModel::onNameChange,
            onSave = viewModel::saveName,
            onDismiss = viewModel::dismissEditName,
        )
    }
    uiState.changePassword?.let { change ->
        ChangePasswordDialog(
            state = change,
            forced = user?.mustChangePassword == true,
            onCurrentChange = viewModel::onCurrentPasswordChange,
            onNewChange = viewModel::onNewPasswordChange,
            onConfirmationChange = viewModel::onConfirmationChange,
            onSave = viewModel::savePassword,
            onDismiss = viewModel::dismissChangePassword,
        )
    }
}

@Composable
fun ProfileScreen(
    uiState: ProfileUiState,
    onOpenLogin: () -> Unit,
    onOpenRegister: () -> Unit,
    onOpenMyBusinesses: () -> Unit,
    onOpenAdmin: () -> Unit,
    darkMode: Boolean,
    onDarkModeChange: (Boolean) -> Unit,
    dynamicColor: Boolean,
    onDynamicColorChange: (Boolean) -> Unit,
    onEditName: () -> Unit,
    onChangePassword: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        when (val session = uiState.session) {
            SessionState.Loading -> LoadingState(message = "Cargando tu perfil…")
            SessionState.Guest -> GuestProfile(onOpenLogin = onOpenLogin, onOpenRegister = onOpenRegister)
            is SessionState.SignedIn -> SignedInProfile(
                user = session.user,
                isLoggingOut = uiState.isLoggingOut,
                onEditName = onEditName,
                onChangePassword = onChangePassword,
                onOpenMyBusinesses = onOpenMyBusinesses,
                onOpenAdmin = onOpenAdmin,
                onLogout = onLogout,
            )
        }
        uiState.message?.let { message ->
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("perfil_mensaje")
                    .semantics { liveRegion = LiveRegionMode.Polite },
            ) { Text(message, modifier = Modifier.padding(12.dp)) }
        }
        HorizontalDivider()
        Text("Apariencia", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        SettingSwitchRow(label = "Modo oscuro", checked = darkMode, onChange = onDarkModeChange, testTag = "perfil_modo_oscuro")
        // Los colores del fondo de pantalla solo existen desde Android 12; antes siempre se ven los de Puno.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            SettingSwitchRow(
                label = "Colores del teléfono",
                description = "Usa los colores de tu fondo de pantalla en lugar de los de Puno",
                checked = dynamicColor,
                onChange = onDynamicColorChange,
                testTag = "perfil_color_dinamico",
            )
        }
    }
}

@Composable
private fun GuestProfile(onOpenLogin: () -> Unit, onOpenRegister: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Estás como visitante", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(
                "Puedes explorar lugares, buscar y ver el mapa. Inicia sesión para guardar favoritos, " +
                    "armar itinerarios y publicar reseñas.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = onOpenLogin,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("perfil_iniciar_sesion"),
            ) { Text("Iniciar sesión") }
            OutlinedButton(
                onClick = onOpenRegister,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("perfil_crear_cuenta"),
            ) { Text("Crear cuenta") }
        }
    }
}

@Composable
private fun SignedInProfile(
    user: User,
    isLoggingOut: Boolean,
    onEditName: () -> Unit,
    onChangePassword: () -> Unit,
    onOpenMyBusinesses: () -> Unit,
    onOpenAdmin: () -> Unit,
    onLogout: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary) {
                    Icon(
                        painter = painterResource(R.drawable.ic_nav_perfil),
                        contentDescription = null,
                        modifier = Modifier.size(52.dp).padding(12.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        user.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.testTag("perfil_nombre"),
                    )
                    Text(user.role.label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
            }
            Text(user.email, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    if (user.mustChangePassword) {
        FormErrorBanner("Entraste con una clave temporal. Cámbiala para seguir usando tu cuenta.")
    }
    ProfileAction("Editar nombre", onEditName, "perfil_editar_nombre")
    ProfileAction("Cambiar contraseña", onChangePassword, "perfil_cambiar_clave")
    if (user.role == Role.RESPONSABLE) {
        ProfileAction("Mis negocios", onOpenMyBusinesses, "perfil_mis_negocios")
    }
    // Solo se muestra al administrador; igual el servidor responde 403 a cualquier otro rol (CA-08).
    if (user.role == Role.ADMIN) {
        ProfileAction("Administración", onOpenAdmin, "perfil_administracion")
    }
    OutlinedButton(
        onClick = onLogout,
        enabled = !isLoggingOut,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("perfil_cerrar_sesion"),
    ) { Text(if (isLoggingOut) "Cerrando sesión…" else "Cerrar sesión") }
}

/** Preferencia local (DataStore): no necesita sesión. */
@Composable
private fun SettingSwitchRow(
    label: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    testTag: String,
    description: String? = null,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(value = checked, onValueChange = onChange, role = SemanticsRole.Switch)
            .padding(horizontal = 12.dp)
            .testTag(testTag),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label)
            description?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun ProfileAction(label: String, onClick: () -> Unit, testTag: String) {
    TextButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag(testTag),
    ) { Text(label, modifier = Modifier.fillMaxWidth()) }
}

@Composable
private fun EditNameDialog(
    state: EditNameState,
    onNameChange: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = { if (!state.isSaving) onDismiss() },
        title = { Text("Editar nombre") },
        text = {
            FormTextField(
                value = state.name,
                onValueChange = onNameChange,
                label = "Nombre",
                error = state.error,
                testTag = "perfil_campo_nombre",
                imeAction = ImeAction.Done,
                onImeAction = onSave,
                enabled = !state.isSaving,
            )
        },
        confirmButton = {
            TextButton(onClick = onSave, enabled = !state.isSaving, modifier = Modifier.testTag("perfil_guardar_nombre")) {
                Text(if (state.isSaving) "Guardando…" else "Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !state.isSaving) { Text("Cancelar") }
        },
    )
}

@Composable
private fun ChangePasswordDialog(
    state: ChangePasswordState,
    forced: Boolean,
    onCurrentChange: (String) -> Unit,
    onNewChange: (String) -> Unit,
    onConfirmationChange: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = { if (!state.isSaving) onDismiss() },
        title = { Text("Cambiar contraseña") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PasswordField(
                    value = state.current,
                    onValueChange = onCurrentChange,
                    label = if (forced) "Clave temporal" else "Contraseña actual",
                    error = state.currentError,
                    testTag = "perfil_clave_actual",
                    imeAction = ImeAction.Next,
                    enabled = !state.isSaving,
                )
                PasswordField(
                    value = state.new,
                    onValueChange = onNewChange,
                    label = "Contraseña nueva",
                    error = state.newError,
                    testTag = "perfil_clave_nueva",
                    imeAction = ImeAction.Next,
                    enabled = !state.isSaving,
                )
                PasswordField(
                    value = state.confirmation,
                    onValueChange = onConfirmationChange,
                    label = "Repite la contraseña nueva",
                    error = state.confirmationError,
                    testTag = "perfil_clave_confirmacion",
                    onImeAction = onSave,
                    enabled = !state.isSaving,
                )
                state.error?.let { FormErrorBanner(it) }
            }
        },
        confirmButton = {
            TextButton(onClick = onSave, enabled = !state.isSaving, modifier = Modifier.testTag("perfil_guardar_clave")) {
                Text(if (state.isSaving) "Guardando…" else "Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !state.isSaving) { Text(if (forced) "Después" else "Cancelar") }
        },
    )
}
