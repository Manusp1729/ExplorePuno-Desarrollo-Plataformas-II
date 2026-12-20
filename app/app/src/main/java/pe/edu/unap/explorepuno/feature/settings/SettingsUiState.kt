package pe.edu.unap.explorepuno.feature.settings

data class SettingsUiState(
    val darkModeEnabled: Boolean = false,
    val dynamicColorEnabled: Boolean = true,
    val autoSyncEnabled: Boolean = true,
    val cacheExpirationMillis: Long = CacheExpirationOption.ONE_DAY.millis,
    val isWorking: Boolean = false,
    val showResetDialog: Boolean = false,
    val errorMessage: String? = null,
)

enum class CacheExpirationOption(val label: String, val millis: Long) {
    SIX_HOURS("6 hours", 6L * 60L * 60L * 1_000L),
    ONE_DAY("24 hours", 24L * 60L * 60L * 1_000L),
    SEVEN_DAYS("7 days", 7L * 24L * 60L * 60L * 1_000L),
}

sealed interface SettingsEffect {
    data class ShowSnackbar(val message: String) : SettingsEffect
}
