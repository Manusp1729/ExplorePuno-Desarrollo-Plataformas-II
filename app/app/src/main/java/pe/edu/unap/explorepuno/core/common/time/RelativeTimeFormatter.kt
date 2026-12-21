package pe.edu.unap.explorepuno.core.common.time

import javax.inject.Inject

class RelativeTimeFormatter @Inject constructor(
    private val clock: Clock,
) {
    fun format(timestamp: Long?): String {
        if (timestamp == null) return "Never"
        val ageMillis = (clock.currentTimeMillis() - timestamp).coerceAtLeast(0L)
        val minutes = ageMillis / MINUTE_MILLIS
        val hours = ageMillis / HOUR_MILLIS
        val days = ageMillis / DAY_MILLIS
        return when {
            minutes < 1 -> "Just now"
            minutes < 60 -> "$minutes min ago"
            hours < 24 -> "$hours hr ago"
            days == 1L -> "Yesterday"
            days < 7 -> "$days days ago"
            else -> "${days / 7} wk ago"
        }
    }

    private companion object {
        const val MINUTE_MILLIS = 60_000L
        const val HOUR_MILLIS = 60L * MINUTE_MILLIS
        const val DAY_MILLIS = 24L * HOUR_MILLIS
    }
}
