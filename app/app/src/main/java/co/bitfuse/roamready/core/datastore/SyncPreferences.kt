package co.bitfuse.roamready.core.datastore

data class SyncPreferences(
    val lastSuccessfulSync: Long? = null,
    val lastFailedSync: Long? = null,
)
