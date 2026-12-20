package co.bitfuse.roamready.domain.usecase.sync

import co.bitfuse.roamready.domain.model.CachePolicy
import co.bitfuse.roamready.domain.model.CacheStatus
import javax.inject.Inject

class CalculateCacheStatusUseCase @Inject constructor() {
    operator fun invoke(
        lastUpdated: Long?,
        now: Long,
        expirationMillis: Long,
        hasData: Boolean,
    ): CacheStatus = CachePolicy(expirationMillis).statusFor(lastUpdated, now, hasData)
}
