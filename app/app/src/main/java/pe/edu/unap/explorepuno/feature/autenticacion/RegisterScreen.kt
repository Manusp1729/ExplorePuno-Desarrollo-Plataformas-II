package pe.edu.unap.explorepuno.feature.autenticacion

import pe.edu.unap.explorepuno.core.designsystem.component.FormErrorBanner
import pe.edu.unap.explorepuno.core.designsystem.component.FormTextField
import pe.edu.unap.explorepuno.core.designsystem.component.PasswordField
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pe.edu.unap.explorepuno.R
import pe.edu.unap.explorepuno.core.designsystem.component.AndeanBand
import pe.edu.unap.explorepuno.core.designsystem.component.PlaceArtwork
import pe.edu.unap.explorepuno.domain.model.User

/** P-02 Registro: nombre, correo, contraseña y sus mensajes de validación. */
@Composable
fun RegisterRoute(
    onRegistered: (User) -> Unit,
    onOpenLogin: () -> Unit,
    viewModel: RegisterViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(uiState.registeredUser) {
        uiState.registeredUser?.let { user ->
            onRegistered(user)
            viewModel.onNavigated()
        }
    }
    RegisterScreen(
        uiState = uiState,
        onNameChange = viewModel::onNameChange,
        onEmailChange = viewModel::onEmailChange,
        onPasswordChange = viewModel::onPasswordChange,
        onConfirmationChange = viewModel::onConfirmationChange,
        onSubmit = viewModel::submit,
        onOpenLogin = onOpenLogin,
    )
}

@Composable
fun RegisterScreen(
    uiState: RegisterUiState,
    onNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onConfirmationChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onOpenLogin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState()),
    ) {
        PlaceArtwork(categorySlug = "naturaleza-y-lago", modifier = Modifier.fillMaxWidth().height(130.dp))
        AndeanBand()
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "Guarda tus lugares favoritos, organiza tu viaje y comparte reseñas.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FormTextField(
                value = uiState.name,
                onValueChange = onNameChange,
                label = "Nombre",
                iconRes = R.drawable.ic_nav_perfil,
                error = uiState.nameError,
                testTag = "registro_nombre",
                enabled = !uiState.isLoading,
            )
            FormTextField(
                value = uiState.email,
                onValueChange = onEmailChange,
                label = "Correo",
                iconRes = R.drawable.ic_correo,
                error = uiState.emailError,
                testTag = "registro_correo",
                keyboardType = KeyboardType.Email,
                enabled = !uiState.isLoading,
            )
            PasswordField(
                value = uiState.password,
                onValueChange = onPasswordChange,
                label = "Contraseña",
                iconRes = R.drawable.ic_clave,
                error = uiState.passwordError,
                testTag = "registro_clave",
                imeAction = ImeAction.Next,
                enabled = !uiState.isLoading,
            )
            if (uiState.passwordError == null) {
                Text(
                    "De 8 a 72 caracteres, con una letra y un número como mínimo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            PasswordField(
                value = uiState.confirmation,
                onValueChange = onConfirmationChange,
                label = "Repite la contraseña",
                iconRes = R.drawable.ic_clave,
                error = uiState.confirmationError,
                testTag = "registro_confirmacion",
                onImeAction = onSubmit,
                enabled = !uiState.isLoading,
            )
            uiState.error?.let { FormErrorBanner(it) }
            Button(
                onClick = onSubmit,
                enabled = !uiState.isLoading,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("registro_crear"),
            ) {
                if (uiState.isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Text("Crear cuenta")
                }
            }
            TextButton(
                onClick = onOpenLogin,
                enabled = !uiState.isLoading,
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text("¿Ya tienes cuenta? Inicia sesión") }
        }
    }
}
