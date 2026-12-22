package pe.edu.unap.explorepuno.domain.model

data class AppSettings(
    val darkModeEnabled: Boolean = false,
    val dynamicColorEnabled: Boolean = false,
    val autoSyncEnabled: Boolean = true,
    val cacheExpirationMillis: Long = CachePolicy.DEFAULT_EXPIRATION_MILLIS,
    val isFirstLaunch: Boolean = true,
)
