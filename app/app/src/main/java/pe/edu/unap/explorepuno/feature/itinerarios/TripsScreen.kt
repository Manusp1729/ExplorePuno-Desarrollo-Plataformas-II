package pe.edu.unap.explorepuno.feature.itinerarios

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.LocalDate
import pe.edu.unap.explorepuno.R
import pe.edu.unap.explorepuno.core.designsystem.component.UiStateContent
import pe.edu.unap.explorepuno.core.designsystem.travel.TextileBand
import pe.edu.unap.explorepuno.core.designsystem.travel.TravelMessage
import pe.edu.unap.explorepuno.core.designsystem.travel.TravelTheme
import pe.edu.unap.explorepuno.core.ui.UiState
import pe.edu.unap.explorepuno.domain.model.Trip

/** Pestaña Itinerarios (I3, boceto P-08): agenda por fecha. */
@Composable
fun TripsRoute(
    onOpenTrip: (Int) -> Unit,
    onOpenLogin: () -> Unit,
    viewModel: TripsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose { }
    }
    TravelTheme {
        TripsScreen(
            uiState = uiState,
            today = viewModel.today(),
            onOpenTrip = onOpenTrip,
            onOpenLogin = onOpenLogin,
            onRetry = viewModel::load,
            onCreate = viewModel::openCreate,
        )
        uiState.form?.let { form ->
            TripFormSheet(
                title = "Nuevo itinerario",
                form = form,
                onNameChange = viewModel::onNameChange,
                onDateChange = viewModel::onDateChange,
                onNotesChange = viewModel::onNotesChange,
                onConfirm = { viewModel.create(onOpenTrip) },
                onDismiss = viewModel::dismissForm,
            )
        }
    }
}

@Composable
fun TripsScreen(
    uiState: TripsUiState,
    today: LocalDate,
    onOpenTrip: (Int) -> Unit,
    onOpenLogin: () -> Unit,
    onRetry: () -> Unit,
    onCreate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        val trips = uiState.trips
        when {
            !uiState.isSignedIn -> CenteredMessage {
                TravelMessage(
                    icon = R.drawable.ic_viaje_agenda,
                    title = "Arma tu viaje por Puno",
                    message = "Elige lugares, ponles fecha y marca los que ya visitaste. Tus itinerarios se guardan en tu cuenta.",
                    actionLabel = "Iniciar sesión",
                    onAction = onOpenLogin,
                )
            }
            trips is UiState.Empty -> CenteredMessage {
                TravelMessage(
                    icon = R.drawable.ic_viaje_ruta,
                    title = trips.title,
                    message = trips.message,
                    actionLabel = "Crear itinerario",
                    onAction = onCreate,
                )
            }
            trips is UiState.Error -> CenteredMessage {
                TravelMessage(
                    icon = R.drawable.ic_viaje_sin_conexion,
                    title = "No pudimos abrir tu agenda",
                    message = trips.message,
                    actionLabel = "Reintentar",
                    onAction = onRetry,
                )
            }
            else -> UiStateContent(state = trips, onRetry = onRetry, loadingMessage = "Cargando tus itinerarios…") { list ->
                AgendaList(agenda = agendaOf(list, today), today = today, onOpenTrip = onOpenTrip, onCreate = onCreate)
            }
        }
    }
}

@Composable
private fun CenteredMessage(content: @Composable () -> Unit) {
    Box(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()), contentAlignment = Alignment.Center) { content() }
}

@Composable
private fun AgendaList(agenda: Agenda, today: LocalDate, onOpenTrip: (Int) -> Unit, onCreate: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("itinerarios_lista"),
            // Abajo queda sitio para que el botón no tape el último itinerario.
            contentPadding = PaddingValues(start = 12.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            agenda.upcoming.forEach { month ->
                item(key = "mes_${month.month}") { SectionTitle(month.month.toSpanishText()) }
                items(month.trips, key = { it.id }) { trip ->
                    AgendaRow(
                        trip = trip,
                        today = today,
                        featured = trip.id == agenda.next?.id,
                        onOpen = { onOpenTrip(trip.id) },
                        modifier = Modifier.animateItem(),
                    )
                }
            }
            if (agenda.past.isNotEmpty()) {
                item(key = "anteriores") { SectionTitle("Anteriores") }
                items(agenda.past, key = { it.id }) { trip ->
                    AgendaRow(trip = trip, today = today, featured = false, onOpen = { onOpenTrip(trip.id) }, modifier = Modifier.animateItem())
                }
            }
        }
        ExtendedFloatingActionButton(
            onClick = onCreate,
            icon = { Icon(painterResource(R.drawable.ic_viaje_agregar), contentDescription = null) },
            text = { Text("Nuevo itinerario") },
            shape = CircleShape,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp).testTag("itinerario_nuevo"),
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier.padding(start = 4.dp, top = 12.dp).semantics { heading() },
    )
}

/** Una fecha de la agenda: el día a la izquierda y el itinerario a la derecha. El próximo lleva su foto en grande. */
@Composable
private fun AgendaRow(trip: Trip, today: LocalDate, featured: Boolean, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val isPast = trip.date.isBefore(today)
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        DayColumn(date = trip.date, isPast = isPast)
        Card(
            onClick = onOpen,
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            elevation = CardDefaults.cardElevation(defaultElevation = if (featured) 3.dp else 1.dp),
            modifier = Modifier.weight(1f).testTag("itinerario_${trip.id}"),
        ) {
            if (featured) {
                TripCover(trip, modifier = Modifier.fillMaxWidth().height(148.dp))
                TextileBand(modifier = Modifier.fillMaxWidth(), height = 8.dp)
                TripSummary(trip = trip, today = today, modifier = Modifier.fillMaxWidth().padding(16.dp))
            } else {
                Row(modifier = Modifier.height(IntrinsicSize.Min).heightIn(min = 92.dp)) {
                    TripSummary(trip = trip, today = today, modifier = Modifier.weight(1f).padding(14.dp))
                    TripCover(trip, modifier = Modifier.width(92.dp).fillMaxHeight())
                }
            }
        }
    }
}

@Composable
private fun DayColumn(date: LocalDate, isPast: Boolean) {
    val color = if (isPast) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.secondary
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(52.dp)
            .padding(top = 6.dp)
            // El lector de pantalla dice la fecha completa en lugar de "Sáb", "16".
            .clearAndSetSemantics { contentDescription = date.toSpanishText() },
    ) {
        Text(date.weekdayText(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(date.dayOfMonth.toString(), style = MaterialTheme.typography.headlineMedium, color = color)
        // Los próximos ya están bajo el título de su mes; los anteriores vienen mezclados.
        if (isPast) {
            Text(date.toShortSpanishText().split(" ")[2], style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun TripSummary(trip: Trip, today: LocalDate, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            relativeDay(trip.date, today),
            style = MaterialTheme.typography.labelLarge,
            color = if (trip.date.isBefore(today)) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
        )
        Text(trip.name, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(stopsSummary(trip), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        trip.notes?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
