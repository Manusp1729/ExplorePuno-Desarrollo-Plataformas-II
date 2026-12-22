package pe.edu.unap.explorepuno.feature.itinerarios

import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import pe.edu.unap.explorepuno.core.testing.tripStop
import pe.edu.unap.explorepuno.domain.model.Trip

/** Reglas de la agenda (I3, RF-07): orden, meses y textos. */
class TripAgendaTest {
    private val today = LocalDate.of(2027, 1, 10)

    private fun trip(id: Int, date: LocalDate, stops: Int = 0, visited: Int = 0) =
        Trip(id, "Viaje $id", date, null, stops, visitedCount = visited)

    @Test
    fun `los proximos van por mes y los anteriores del mas reciente al mas antiguo`() {
        val agenda = agendaOf(
            listOf(
                trip(1, today.minusDays(30)),
                trip(2, LocalDate.of(2027, 2, 3)),
                trip(3, today),
                trip(4, today.minusDays(1)),
                trip(5, LocalDate.of(2027, 1, 20)),
            ),
            today,
        )
        assertEquals(listOf(YearMonth.of(2027, 1) to listOf(3, 5), YearMonth.of(2027, 2) to listOf(2)), agenda.upcoming.map { m -> m.month to m.trips.map { it.id } })
        assertEquals(listOf(4, 1), agenda.past.map { it.id })
        assertEquals(3, agenda.next?.id)
        assertNull(agendaOf(emptyList(), today).next)
    }

    @Test
    fun `las fechas se dicen en espanol y en relacion con hoy`() {
        assertEquals("Sábado 16 de enero de 2027", LocalDate.of(2027, 1, 16).toSpanishText())
        assertEquals("Sáb 16 ene 2027", LocalDate.of(2027, 1, 16).toShortSpanishText())
        assertEquals("Enero 2027", YearMonth.of(2027, 1).toSpanishText())
        assertEquals(
            listOf("Hoy", "Mañana", "En 6 días", "Ayer", "Hace 3 días"),
            listOf(0L, 1, 6, -1, -3).map { relativeDay(today.plusDays(it), today) },
        )
    }

    @Test
    fun `el resumen cuenta lugares y visitados sin errores de plural`() {
        assertEquals("Sin lugares todavía", stopsSummary(trip(1, today)))
        assertEquals("1 lugar", stopsSummary(trip(1, today, stops = 1)))
        assertEquals("3 lugares · 1 visitado", stopsSummary(trip(1, today, stops = 3, visited = 1)))
        assertEquals("4 lugares · 2 visitados", stopsSummary(trip(1, today, stops = 4, visited = 2)))
        assertEquals("3 lugares · recorrido completo", stopsSummary(trip(1, today, stops = 3, visited = 3)))
    }

    @Test
    fun `la distancia entre paradas necesita las dos coordenadas`() {
        val stop = tripStop(1, 1)
        val from = stop.copy(place = stop.place.copy(latitude = -15.8406, longitude = -70.0279))
        val to = stop.copy(place = stop.place.copy(latitude = -15.8189, longitude = -69.9689))
        assertEquals(6_760.0, distanceBetween(from, to)!!, 100.0)
        assertNull(distanceBetween(from, stop.copy(place = stop.place.copy(latitude = null))))
    }
}
