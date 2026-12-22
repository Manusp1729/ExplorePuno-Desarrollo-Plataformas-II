package pe.edu.unap.explorepuno.feature.itinerarios

import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import pe.edu.unap.explorepuno.domain.model.Geo
import pe.edu.unap.explorepuno.domain.model.Trip
import pe.edu.unap.explorepuno.domain.model.TripStop
import pe.edu.unap.explorepuno.domain.model.geoPointOrNull

// Reglas de la agenda y del recorrido, sin Compose para poder probarlas solas.

private val SPANISH = Locale.forLanguageTag("es-PE")
private val LONG_DATE = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM 'de' yyyy", SPANISH)
private val SHORT_DATE = DateTimeFormatter.ofPattern("EEE d MMM yyyy", SPANISH)
private val MONTH = DateTimeFormatter.ofPattern("MMMM yyyy", SPANISH)
private val WEEKDAY = DateTimeFormatter.ofPattern("EEE", SPANISH)

/** "Sábado 16 de enero de 2027". */
fun LocalDate.toSpanishText(): String = format(LONG_DATE).capitalized()

/** "Sáb 16 ene 2027": para listas donde la fecha completa no entra. */
fun LocalDate.toShortSpanishText(): String = format(SHORT_DATE).replace(".", "").capitalized()

/** "Sáb". */
fun LocalDate.weekdayText(): String = format(WEEKDAY).replace(".", "").capitalized()

/** "Enero 2027". */
fun YearMonth.toSpanishText(): String = format(MONTH).capitalized()

private fun String.capitalized() = replaceFirstChar { it.uppercase(SPANISH) }

/** Cuánto falta para la visita, dicho como lo diría una persona. */
fun relativeDay(date: LocalDate, today: LocalDate): String {
    val days = ChronoUnit.DAYS.between(today, date)
    return when {
        days == 0L -> "Hoy"
        days == 1L -> "Mañana"
        days == -1L -> "Ayer"
        days > 1 -> "En $days días"
        else -> "Hace ${-days} días"
    }
}

data class AgendaMonth(val month: YearMonth, val trips: List<Trip>)

/** Los próximos van por mes, del más cercano al más lejano; los anteriores, del más reciente al más antiguo. */
data class Agenda(val upcoming: List<AgendaMonth>, val past: List<Trip>) {
    val next: Trip? get() = upcoming.firstOrNull()?.trips?.firstOrNull()
}

fun agendaOf(trips: List<Trip>, today: LocalDate): Agenda {
    val (past, upcoming) = trips.partition { it.date.isBefore(today) }
    return Agenda(
        upcoming = upcoming
            .sortedWith(compareBy(Trip::date, Trip::id))
            .groupBy { YearMonth.from(it.date) }
            .map { (month, monthTrips) -> AgendaMonth(month, monthTrips) },
        past = past.sortedWith(compareByDescending(Trip::date).thenByDescending(Trip::id)),
    )
}

/** "3 lugares · 1 visitado", o qué hacer si todavía no tiene ninguno. */
fun stopsSummary(trip: Trip): String {
    if (trip.stopCount == 0) return "Sin lugares todavía"
    val places = if (trip.stopCount == 1) "1 lugar" else "${trip.stopCount} lugares"
    return when (trip.visitedCount) {
        0 -> places
        trip.stopCount -> "$places · recorrido completo"
        1 -> "$places · 1 visitado"
        else -> "$places · ${trip.visitedCount} visitados"
    }
}

/** Metros en línea recta entre dos paradas; null si a alguna le faltan coordenadas. */
fun distanceBetween(from: TripStop, to: TripStop): Double? {
    val start = from.place.geoPointOrNull() ?: return null
    val end = to.place.geoPointOrNull() ?: return null
    return Geo.distanceMeters(start, end)
}
