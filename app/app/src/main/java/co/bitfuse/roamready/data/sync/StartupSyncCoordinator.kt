package co.bitfuse.roamready.data.sync

import co.bitfuse.roamready.domain.model.CacheStatus
import co.bitfuse.roamready.domain.repository.SettingsRepository
import co.bitfuse.roamready.domain.repository.SyncRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first

/** Applies the user's auto-sync policy once at startup without bypassing the Room cache. */
@Singleton
class StartupSyncCoordinator @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val syncRepository: SyncRepository,
) {
    suspend fun syncIfNeeded() {
        if (!settingsRepository.observeSettings().first().autoSyncEnabled) return
        val syncState = syncRepository.observeSyncState().first()
        if (syncState.isOnline && syncState.cacheStatus != CacheStatus.FRESH) {
            syncRepository.syncAll()
        }
    }
}
