package pe.edu.unap.explorepuno.domain.model

data class CachePolicy(
    val expirationMillis: Long = DEFAULT_EXPIRATION_MILLIS,
) {
    init {
        require(expirationMillis > 0) { "Cache expiration must be positive" }
    }

    fun statusFor(
        lastUpdated: Long?,
        now: Long,
        hasData: Boolean = true,
    ): CacheStatus {
        if (!hasData || lastUpdated == null) return CacheStatus.EMPTY
        val age = (now - lastUpdated).coerceAtLeast(0L)
        return when {
            age <= expirationMillis -> CacheStatus.FRESH
            age <= expirationMillis.saturatingDouble() -> CacheStatus.STALE
            else -> CacheStatus.EXPIRED
        }
    }

    private fun Long.saturatingDouble(): Long =
        if (this > Long.MAX_VALUE / 2) Long.MAX_VALUE else this * 2

    companion object {
        const val DEFAULT_EXPIRATION_MILLIS = 24L * 60L * 60L * 1_000L
    }
}
