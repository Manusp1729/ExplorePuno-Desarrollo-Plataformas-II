package pe.edu.unap.explorepuno.domain.usecase.sync

import pe.edu.unap.explorepuno.domain.model.CachePolicy
import pe.edu.unap.explorepuno.domain.model.CacheStatus
import javax.inject.Inject

class CalculateCacheStatusUseCase @Inject constructor() {
    operator fun invoke(
        lastUpdated: Long?,
        now: Long,
        expirationMillis: Long,
        hasData: Boolean,
    ): CacheStatus = CachePolicy(expirationMillis).statusFor(lastUpdated, now, hasData)
}
