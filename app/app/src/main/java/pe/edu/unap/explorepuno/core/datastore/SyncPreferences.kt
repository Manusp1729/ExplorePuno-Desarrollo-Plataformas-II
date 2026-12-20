package pe.edu.unap.explorepuno.core.datastore

data class SyncPreferences(
    val lastSuccessfulSync: Long? = null,
    val lastFailedSync: Long? = null,
)
