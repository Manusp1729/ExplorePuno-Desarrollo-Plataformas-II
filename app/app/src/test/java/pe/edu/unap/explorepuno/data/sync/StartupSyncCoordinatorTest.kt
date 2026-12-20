package pe.edu.unap.explorepuno.data.sync

import pe.edu.unap.explorepuno.core.testing.FakeSettingsRepository
import pe.edu.unap.explorepuno.core.testing.FakeSyncRepository
import pe.edu.unap.explorepuno.core.testing.syncState
import pe.edu.unap.explorepuno.domain.model.CacheStatus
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
