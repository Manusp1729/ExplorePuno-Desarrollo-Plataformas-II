package pe.edu.unap.explorepuno.feature.administracion

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role as SemanticsRole
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import pe.edu.unap.explorepuno.core.designsystem.component.UiStateContent
import pe.edu.unap.explorepuno.core.ui.UiState
import pe.edu.unap.explorepuno.domain.model.AdminCategory
import pe.edu.unap.explorepuno.domain.model.AdminPlace
import pe.edu.unap.explorepuno.domain.model.AdminReview
import pe.edu.unap.explorepuno.domain.model.AdminUser
import pe.edu.unap.explorepuno.domain.model.PendingChangeRequest
import pe.edu.unap.explorepuno.domain.model.PlaceStatus
import pe.edu.unap.explorepuno.domain.model.PlaceType
import pe.edu.unap.explorepuno.domain.model.ReviewFilter
import pe.edu.unap.explorepuno.domain.model.Role
import pe.edu.unap.explorepuno.feature.autenticacion.FormErrorBanner
import pe.edu.unap.explorepuno.feature.autenticacion.FormTextField

private enum class AdminTab(val label: String) {
    USERS("Usuarios"),
    REVIEWS("Reseñas"),
    REQUESTS("Solicitudes"),
    CATALOG("Catálogo"),
}

/** Panel de administración (módulo 8, RF-14). Se llega desde Perfil solo con rol ADMIN. */
@Composable
fun AdminRoute() {
    var selected by rememberSaveable { mutableIntStateOf(0) }
    Column(modifier = Modifier.fillMaxSize()) {
        PrimaryScrollableTabRow(selectedTabIndex = selected, edgePadding = 8.dp) {
            AdminTab.entries.forEachIndexed { index, tab ->
                Tab(
                    selected = selected == index,
                    onClick = { selected = index },
                    text = { Text(tab.label) },
                    modifier = Modifier.testTag("admin_pestana_${tab.name.lowercase()}"),
                )
            }
        }
        when (AdminTab.entries[selected]) {
            AdminTab.USERS -> UsersTab()
            AdminTab.REVIEWS -> ReviewsTab()
            AdminTab.REQUESTS -> RequestsTab()
            AdminTab.CATALOG -> CatalogTab()
        }
    }
}

// ---------------------------------------------------------------- Usuarios

@Composable
private fun UsersTab(viewModel: AdminUsersViewModel = hiltViewModel()) {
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

@Composable
private fun ReviewsTab(viewModel: AdminReviewsViewModel = hiltViewModel()) {
    val items by viewModel.items.collectAsStateWithLifecycle()
    val busyId by viewModel.busyId.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val dialog by viewModel.dialog.collectAsStateWithLifecycle()

    TabBody(viewModel) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(horizontal = 16.dp)) {
            ReviewFilter.entries.forEach { option ->
                FilterChip(
                    selected = filter == option,
                    onClick = { viewModel.setFilter(option) },
                    label = { Text(option.label) },
                    modifier = Modifier.testTag("admin_filtro_${option.name.lowercase()}"),
                )
            }
        }
        AdminList(items, viewModel::load) { review ->
            ReviewRow(
                review = review,
                busy = busyId == review.id,
                onHide = { viewModel.askHide(review) },
                onShow = { viewModel.show(review) },
            )
        }
    }

    dialog?.let {
        ReasonDialogView(
            dialog = it,
            label = "Motivo (lo verá el autor)",
            confirmLabel = "Ocultar",
            onReasonChange = viewModel::onReasonChange,
            onConfirm = viewModel::confirmHide,
            onDismiss = viewModel::dismissDialog,
        )
    }
}

@Composable
private fun ReviewRow(review: AdminReview, busy: Boolean, onHide: () -> Unit, onShow: () -> Unit) {
    AdminCard(testTag = "admin_resena_${review.id}") {
        Text(review.placeName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text("${"★".repeat(review.rating)}${"☆".repeat(5 - review.rating.coerceIn(0, 5))} · ${review.author}")
        if (review.comment.isNotBlank()) Text(review.comment)
        if (review.isHidden) {
            Text(
                "Oculta: ${review.moderationReason ?: "sin motivo"}",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
            )
            OutlinedButton(onClick = onShow, enabled = !busy) { Text("Volver a mostrar") }
        } else {
            OutlinedButton(onClick = onHide, enabled = !busy) { Text("Ocultar") }
        }
    }
}

// ---------------------------------------------------------------- Solicitudes

@Composable
private fun RequestsTab(viewModel: AdminRequestsViewModel = hiltViewModel()) {
    val items by viewModel.items.collectAsStateWithLifecycle()
    val busyId by viewModel.busyId.collectAsStateWithLifecycle()
    val dialog by viewModel.dialog.collectAsStateWithLifecycle()

    TabBody(viewModel) {
        AdminList(items, viewModel::load) { request ->
            RequestRow(
                request = request,
                busy = busyId == request.id,
                onApprove = { viewModel.approve(request) },
                onReject = { viewModel.askReject(request) },
            )
        }
    }

    dialog?.let {
        ReasonDialogView(
            dialog = it,
            label = "Motivo del rechazo",
            confirmLabel = "Rechazar",
            onReasonChange = viewModel::onReasonChange,
            onConfirm = viewModel::confirmReject,
            onDismiss = viewModel::dismissDialog,
        )
    }
}

@Composable
private fun RequestRow(request: PendingChangeRequest, busy: Boolean, onApprove: () -> Unit, onReject: () -> Unit) {
    AdminCard(testTag = "admin_solicitud_${request.id}") {
        Text(request.placeName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text("Propuesto por ${request.requester}", color = MaterialTheme.colorScheme.onSurfaceVariant)
        request.request.changes.forEach { (field, value) ->
            Text("• $field: $value", style = MaterialTheme.typography.bodyMedium)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onApprove, enabled = !busy, modifier = Modifier.testTag("admin_aprobar_${request.id}")) {
                Text("Aprobar")
            }
            OutlinedButton(onClick = onReject, enabled = !busy) { Text("Rechazar") }
        }
    }
}

// ---------------------------------------------------------------- Catálogo

@Composable
private fun CatalogTab(viewModel: AdminCatalogViewModel = hiltViewModel()) {
    val places by viewModel.items.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val busyId by viewModel.busyId.collectAsStateWithLifecycle()
    val form by viewModel.form.collectAsStateWithLifecycle()

    TabBody(viewModel) {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SectionTitle("Categorías", Modifier.weight(1f))
                    TextButton(onClick = viewModel::openForm, modifier = Modifier.testTag("admin_nueva_categoria")) {
                        Text("Nueva")
                    }
                }
            }
            when (val state = categories) {
                is UiState.Success -> items(state.data, key = { "c${it.id}" }) { category ->
                    CategoryRow(category, busy = busyId == -category.id, onToggle = { viewModel.toggleCategory(category) })
                }
                else -> item { UiStateContent(state, onRetry = viewModel::loadCategories) {} }
            }
            item { SectionTitle("Lugares", Modifier.padding(top = 8.dp)) }
            when (val state = places) {
                is UiState.Success -> items(state.data, key = { "l${it.id}" }) { place ->
                    PlaceRow(place, busy = busyId == place.id, onToggle = { viewModel.togglePublished(place) })
                }
                else -> item { UiStateContent(state, onRetry = viewModel::load) {} }
            }
        }
    }

    form?.let { current ->
        AlertDialog(
            onDismissRequest = viewModel::dismissForm,
            title = { Text("Nueva categoría") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FormTextField(
                        value = current.name,
                        onValueChange = viewModel::onNameChange,
                        label = "Nombre",
                        error = null,
                        testTag = "admin_nombre_categoria",
                        imeAction = ImeAction.Done,
                        onImeAction = viewModel::createCategory,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PlaceType.entries.forEach { type ->
                            FilterChip(
                                selected = current.type == type,
                                onClick = { viewModel.onTypeChange(type) },
                                label = { Text(type.label) },
                            )
                        }
                    }
                    current.error?.let { FormErrorBanner(it) }
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::createCategory, modifier = Modifier.testTag("admin_crear_categoria")) {
                    Text("Crear")
                }
            },
            dismissButton = { TextButton(onClick = viewModel::dismissForm) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun CategoryRow(category: AdminCategory, busy: Boolean, onToggle: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_categoria_${category.id}"),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(category.name)
            Text(category.type.label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = category.isActive, onCheckedChange = { onToggle() }, enabled = !busy)
    }
}

@Composable
private fun PlaceRow(place: AdminPlace, busy: Boolean, onToggle: () -> Unit) {
    AdminCard(testTag = "admin_lugar_${place.id}") {
        Text(place.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(
            "${place.type.label} · ${place.categoryName}${if (place.isDemo) " · demo" else ""}",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                place.status.label,
                fontWeight = FontWeight.Bold,
                color = if (place.status == PlaceStatus.PUBLICADO) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                modifier = Modifier.weight(1f),
            )
            OutlinedButton(onClick = onToggle, enabled = !busy) {
                Text(if (place.status == PlaceStatus.PUBLICADO) "Ocultar" else "Publicar")
            }
        }
    }
}

// ---------------------------------------------------------------- Piezas comunes

/** Aviso de la última acción arriba de la pestaña; se borra solo a los 3 segundos. */
@Composable
private fun TabBody(viewModel: AdminTabViewModel<*>, content: @Composable () -> Unit) {
    val message by viewModel.message.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.refresh() }
    LaunchedEffect(message) {
        if (message != null) {
            delay(3_000)
            viewModel.clearMessage()
        }
    }
    Column(modifier = Modifier.fillMaxSize().padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        message?.let {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .testTag("admin_mensaje")
                    .semantics { liveRegion = LiveRegionMode.Polite },
            ) { Text(it, modifier = Modifier.padding(12.dp)) }
        }
        content()
    }
}

@Composable
private fun <T> AdminList(state: UiState<List<T>>, onRetry: () -> Unit, row: @Composable (T) -> Unit) {
    UiStateContent(state = state, onRetry = onRetry, emptyActionLabel = "Actualizar", onEmptyAction = onRetry) { list ->
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(list) { row(it) }
        }
    }
}

@Composable
private fun AdminCard(testTag: String, content: @Composable () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().testTag(testTag)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { content() }
    }
}

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = modifier)
}

@Composable
private fun ReasonDialogView(
    dialog: ReasonDialog,
    label: String,
    confirmLabel: String,
    onReasonChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(dialog.title) },
        text = {
            OutlinedTextField(
                value = dialog.reason,
                onValueChange = onReasonChange,
                label = { Text(label) },
                isError = dialog.error != null,
                supportingText = dialog.error?.let { { Text(it) } },
                minLines = 2,
                modifier = Modifier.fillMaxWidth().testTag("admin_motivo"),
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm, modifier = Modifier.testTag("admin_confirmar_motivo")) { Text(confirmLabel) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
