package pe.edu.unap.explorepuno.feature.autenticacion

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pe.edu.unap.explorepuno.domain.model.User

/** P-01 Login: correo, contraseña, ingresar, seguir como visitante e ir a registro. */
@Composable
fun LoginRoute(
    onSignedIn: (User) -> Unit,
    onContinueAsGuest: () -> Unit,
    onOpenRegister: () -> Unit,
    viewModel: LoginViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(uiState.signedInUser) {
        uiState.signedInUser?.let { user ->
            onSignedIn(user)
            viewModel.onNavigated()
        }
    }
    LoginScreen(
        uiState = uiState,
        onEmailChange = viewModel::onEmailChange,
        onPasswordChange = viewModel::onPasswordChange,
        onSubmit = viewModel::submit,
        onContinueAsGuest = onContinueAsGuest,
        onOpenRegister = onOpenRegister,
    )
}

@Composable
fun LoginScreen(
    uiState: LoginUiState,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onContinueAsGuest: () -> Unit,
    onOpenRegister: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "ExplorePuno",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = "Atractivos, negocios, mapa e itinerarios de Puno en un solo lugar.",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FormTextField(
            value = uiState.email,
            onValueChange = onEmailChange,
            label = "Correo",
            error = uiState.emailError,
            testTag = "login_correo",
            keyboardType = KeyboardType.Email,
            enabled = !uiState.isLoading,
        )
        PasswordField(
            value = uiState.password,
            onValueChange = onPasswordChange,
            label = "Contraseña",
            error = uiState.passwordError,
            testTag = "login_clave",
            imeAction = ImeAction.Done,
            onImeAction = onSubmit,
            enabled = !uiState.isLoading,
        )
        uiState.error?.let { FormErrorBanner(it) }
        Button(
            onClick = onSubmit,
            enabled = !uiState.isLoading,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("login_ingresar"),
        ) {
            if (uiState.isLoading) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            } else {
                Text("Ingresar")
            }
        }
        OutlinedButton(
            onClick = onContinueAsGuest,
            enabled = !uiState.isLoading,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("login_visitante"),
        ) { Text("Seguir como visitante") }
        TextButton(
            onClick = onOpenRegister,
            enabled = !uiState.isLoading,
            modifier = Modifier.heightIn(min = 48.dp).testTag("login_ir_registro"),
        ) { Text("¿No tienes cuenta? Crear una cuenta") }
    }
}

/** Mensaje de error del formulario; el lector de pantalla lo anuncia al aparecer. */
@Composable
fun FormErrorBanner(message: String, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
            .fillMaxWidth()
            .testTag("form_error")
            .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Text(message, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
    }
}
