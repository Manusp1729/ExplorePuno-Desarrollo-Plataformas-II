package pe.edu.unap.explorepuno.feature.resenas

import java.time.Instant
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

/** Fecha de las reseñas (I4), con la hora de Puno. */
class ReviewDateTest {
    private val zone = ZoneId.of("America/Lima")
    private val now = Instant.parse("2026-12-22T20:00:00Z")

    private fun text(createdAt: String) = reviewDateText(Instant.parse(createdAt), now, zone)

    @Test
    fun `cuenta dias del calendario y no bloques de 24 horas`() {
        assertEquals("Hoy", text("2026-12-22T13:00:00Z"))
        // 23:30 del día 21 en Puno: ya es 22 en UTC, pero para quien lee fue ayer.
        assertEquals("Ayer", text("2026-12-22T04:30:00Z"))
        assertEquals("Hace 6 días", text("2026-12-16T15:00:00Z"))
    }

    @Test
    fun `desde una semana muestra la fecha completa`() {
        assertEquals("15 de diciembre de 2026", text("2026-12-15T15:00:00Z"))
    }

    @Test
    fun `si el reloj del telefono esta atrasado no salen dias negativos`() {
        assertEquals("Hoy", text("2026-12-24T15:00:00Z"))
    }
}
