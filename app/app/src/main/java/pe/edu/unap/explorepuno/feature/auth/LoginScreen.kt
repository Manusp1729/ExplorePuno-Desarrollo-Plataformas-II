package pe.edu.unap.explorepuno.feature.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pe.edu.unap.explorepuno.R
import pe.edu.unap.explorepuno.core.designsystem.component.AndeanBand
import pe.edu.unap.explorepuno.core.designsystem.theme.Ink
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
            .imePadding(),
    ) {
        LoginHero()
        AndeanBand()
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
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
}

/** Portada: el lago Titicaca al amanecer. El cielo es claro en los dos temas, por eso el texto va en Ink. */
@Composable
private fun LoginHero() {
    Box(modifier = Modifier.fillMaxWidth().height(340.dp)) {
        Image(
            painter = painterResource(R.drawable.img_puno_portada),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            alignment = Alignment.BottomCenter,
        )
        Column(
            modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "ExplorePuno",
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = Ink,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = "Descubre el lago, sus islas y su gente",
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = Ink,
            )
        }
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
