package pe.edu.unap.explorepuno.domain.usecase.sync

import pe.edu.unap.explorepuno.core.testing.FakeSyncRepository
import pe.edu.unap.explorepuno.domain.model.CacheStatus
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class SyncUseCasesTest {
    @Test
    fun `cache calculation exposes all freshness windows`() {
        val calculate = CalculateCacheStatusUseCase()
        assertEquals(CacheStatus.EMPTY, calculate(null, 5_000L, 1_000L, false))
        assertEquals(CacheStatus.FRESH, calculate(4_500L, 5_000L, 1_000L, true))
        assertEquals(CacheStatus.STALE, calculate(3_500L, 5_000L, 1_000L, true))
        assertEquals(CacheStatus.EXPIRED, calculate(2_000L, 5_000L, 1_000L, true))
    }

    @Test
    fun `sync and clear cache delegate to repository`() = runTest {
        val repository = FakeSyncRepository()
        SyncAllUseCase(repository)()
        ClearCacheUseCase(repository)()

        assertEquals(1, repository.syncCalls)
        assertEquals(1, repository.clearCalls)
    }
}
