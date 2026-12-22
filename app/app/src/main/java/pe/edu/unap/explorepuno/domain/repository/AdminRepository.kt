package pe.edu.unap.explorepuno.domain.repository

import pe.edu.unap.explorepuno.domain.model.AdminCategory
import pe.edu.unap.explorepuno.domain.model.AdminPlace
import pe.edu.unap.explorepuno.domain.model.AdminReview
import pe.edu.unap.explorepuno.domain.model.AdminUser
import pe.edu.unap.explorepuno.domain.model.PendingChangeRequest
import pe.edu.unap.explorepuno.domain.model.PlaceStatus
import pe.edu.unap.explorepuno.domain.model.PlaceType
import pe.edu.unap.explorepuno.domain.model.ReviewFilter
import pe.edu.unap.explorepuno.domain.model.Role

/**
 * Operaciones del administrador (módulo 8, RF-14). La app solo muestra el panel a quien tiene
 * rol ADMIN, pero el permiso real lo decide el servidor en cada llamada (CA-08).
 */
interface AdminRepository {
    suspend fun users(query: String?): Result<List<AdminUser>>
    suspend fun updateUser(id: Int, role: Role? = null, active: Boolean? = null): Result<Unit>

    /** Recuperación de cuenta: devuelve la clave temporal, que se muestra una sola vez. */
    suspend fun temporaryPassword(id: Int): Result<String>

    suspend fun reviews(filter: ReviewFilter): Result<List<AdminReview>>
    suspend fun moderateReview(id: Int, hide: Boolean, reason: String? = null): Result<Unit>

    suspend fun pendingRequests(): Result<List<PendingChangeRequest>>
    suspend fun reviewRequest(id: Int, approve: Boolean, reason: String? = null): Result<Unit>

    suspend fun places(): Result<List<AdminPlace>>
    suspend fun setPlaceStatus(id: Int, status: PlaceStatus): Result<Unit>

    suspend fun categories(): Result<List<AdminCategory>>
    suspend fun createCategory(name: String, type: PlaceType): Result<AdminCategory>
    suspend fun setCategoryActive(id: Int, active: Boolean): Result<Unit>
}
