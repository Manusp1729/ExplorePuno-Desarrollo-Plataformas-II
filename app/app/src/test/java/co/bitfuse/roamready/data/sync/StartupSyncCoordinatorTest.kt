package co.bitfuse.roamready.data.sync

import co.bitfuse.roamready.core.testing.FakeSettingsRepository
import co.bitfuse.roamready.core.testing.FakeSyncRepository
import co.bitfuse.roamready.core.testing.syncState
import co.bitfuse.roamready.domain.model.CacheStatus
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class StartupSyncCoordinatorTest {
    @Test
    fun `stale online cache syncs when auto sync is enabled`() = runTest {
        val settings = FakeSettingsRepository()
        val sync = FakeSyncRepository().apply {
            state.value = syncState(cacheStatus = CacheStatus.STALE)
        }

        StartupSyncCoordinator(settings, sync).syncIfNeeded()

        assertEquals(1, sync.syncCalls)
    }

    @Test
    fun `disabled auto sync leaves stale cache untouched`() = runTest {
        val settings = FakeSettingsRepository().apply { setAutoSync(false) }
        val sync = FakeSyncRepository().apply {
            state.value = syncState(cacheStatus = CacheStatus.STALE)
        }

        StartupSyncCoordinator(settings, sync).syncIfNeeded()

        assertEquals(0, sync.syncCalls)
    }
}
