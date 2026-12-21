package pe.edu.unap.explorepuno.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class CachePolicyTest {
    private val policy = CachePolicy(expirationMillis = 1_000L)

    @Test
    fun `empty cache has empty status`() {
        assertEquals(CacheStatus.EMPTY, policy.statusFor(null, now = 5_000L))
        assertEquals(CacheStatus.EMPTY, policy.statusFor(4_500L, now = 5_000L, hasData = false))
    }

    @Test
    fun `age maps to fresh stale and expired windows`() {
        assertEquals(CacheStatus.FRESH, policy.statusFor(4_000L, now = 5_000L))
        assertEquals(CacheStatus.STALE, policy.statusFor(3_500L, now = 5_000L))
        assertEquals(CacheStatus.EXPIRED, policy.statusFor(2_999L, now = 5_000L))
    }

    @Test
    fun `future timestamps are treated as fresh`() {
        assertEquals(CacheStatus.FRESH, policy.statusFor(6_000L, now = 5_000L))
    }

    @Test
    fun `expiration must be positive`() {
        assertThrows(IllegalArgumentException::class.java) { CachePolicy(0) }
    }
}
