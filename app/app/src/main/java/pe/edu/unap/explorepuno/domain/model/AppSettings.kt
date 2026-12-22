package pe.edu.unap.explorepuno.domain.model

/** Preferencias de la app guardadas en DataStore (solo en el teléfono, no en el servidor). */
data class AppSettings(
    val darkModeEnabled: Boolean = false,
    val dynamicColorEnabled: Boolean = false,
)
