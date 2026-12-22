package pe.edu.unap.explorepuno.feature.resenas

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

private val FULL_DATE = DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", Locale.forLanguageTag("es"))

/** «Hoy», «Ayer», «Hace 3 días» y, desde una semana, la fecha completa. Cuenta días del calendario del teléfono. */
fun reviewDateText(createdAt: Instant, now: Instant = Instant.now(), zone: ZoneId = ZoneId.systemDefault()): String {
    val date = createdAt.atZone(zone).toLocalDate()
    val days = ChronoUnit.DAYS.between(date, now.atZone(zone).toLocalDate())
    return when {
        days <= 0 -> "Hoy"
        days == 1L -> "Ayer"
        days < 7 -> "Hace $days días"
        else -> date.format(FULL_DATE)
    }
}
