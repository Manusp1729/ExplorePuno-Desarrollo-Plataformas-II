package co.bitfuse.roamready.domain.model

data class AppSettings(
    val darkModeEnabled: Boolean = false,
    val dynamicColorEnabled: Boolean = true,
    val autoSyncEnabled: Boolean = true,
    val cacheExpirationMillis: Long = CachePolicy.DEFAULT_EXPIRATION_MILLIS,
    val isFirstLaunch: Boolean = true,
)
