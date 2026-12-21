package pe.edu.unap.explorepuno.core.common.time

import javax.inject.Inject

class RelativeTimeFormatter @Inject constructor(
    private val clock: Clock,
) {
    fun format(timestamp: Long?): String {
        if (timestamp == null) return "Nunca"
        val ageMillis = (clock.currentTimeMillis() - timestamp).coerceAtLeast(0L)
        val minutes = ageMillis / MINUTE_MILLIS
        val hours = ageMillis / HOUR_MILLIS
        val days = ageMillis / DAY_MILLIS
        return when {
            minutes < 1 -> "Justo ahora"
            minutes < 60 -> "Hace $minutes min"
            hours < 24 -> "Hace $hours h"
            days == 1L -> "Ayer"
            days < 7 -> "Hace $days días"
            else -> "Hace ${days / 7} sem"
        }
    }

    private companion object {
        const val MINUTE_MILLIS = 60_000L
        const val HOUR_MILLIS = 60L * MINUTE_MILLIS
        const val DAY_MILLIS = 24L * HOUR_MILLIS
    }
}
