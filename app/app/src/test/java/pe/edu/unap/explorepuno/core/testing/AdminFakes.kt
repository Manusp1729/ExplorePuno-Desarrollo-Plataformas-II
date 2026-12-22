package pe.edu.unap.explorepuno.core.testing

import pe.edu.unap.explorepuno.core.network.ApiException
import pe.edu.unap.explorepuno.domain.model.AdminCategory
import pe.edu.unap.explorepuno.domain.model.AdminPlace
import pe.edu.unap.explorepuno.domain.model.AdminReview
import pe.edu.unap.explorepuno.domain.model.AdminUser
import pe.edu.unap.explorepuno.domain.model.ChangeRequest
import pe.edu.unap.explorepuno.domain.model.ChangeRequestStatus
import pe.edu.unap.explorepuno.domain.model.PendingChangeRequest
import pe.edu.unap.explorepuno.domain.model.PlaceStatus
import pe.edu.unap.explorepuno.domain.model.PlaceType
import pe.edu.unap.explorepuno.domain.model.ReviewFilter
import pe.edu.unap.explorepuno.domain.model.Role
import pe.edu.unap.explorepuno.domain.repository.AdminRepository

/** Datos de administración en memoria; aplica los cambios como el servidor para ver la lista releída. */
class FakeAdminRepository : AdminRepository {
    val users = mutableListOf(
        AdminUser(1, "Admin", "admin@explorepuno.pe", Role.ADMIN, true),
        AdminUser(2, "Turista", "turista@explorepuno.pe", Role.USUARIO, true),
    )
    val reviews = mutableListOf(
        AdminReview(10, "Sillustani", "Turista", 5, "Muy bonito", isHidden = false, moderationReason = null),
        AdminReview(11, "Uros", "Otra", 1, "spam", isHidden = true, moderationReason = "Publicidad"),
    )
    val requests = mutableListOf(
        PendingChangeRequest(
            ChangeRequest(20, mapOf("Horario" to "8 a 18"), ChangeRequestStatus.PENDIENTE, rejectionReason = null, createdAt = null),
            placeName = "Café Bahía",
            requester = "Responsable",
        ),
    )
    val places = mutableListOf(
        AdminPlace(30, "Sillustani", PlaceType.ATRACTIVO, "Arqueología", PlaceStatus.PUBLICADO, isDemo = true),
        AdminPlace(31, "Borrador", PlaceType.NEGOCIO, "Restaurantes", PlaceStatus.BORRADOR, isDemo = false),
    )
    val categories = mutableListOf(AdminCategory(40, "Arqueología", PlaceType.ATRACTIVO, isActive = true))

    var failNext: ApiException? = null
    var lastReviewFilter: ReviewFilter? = null
    val calls = mutableListOf<String>()

    private fun <T> result(block: () -> T): Result<T> {
        failNext?.let { failNext = null; return Result.failure(it) }
        return runCatching(block)
    }

    override suspend fun users(query: String?) = result {
        users.filter { query.isNullOrBlank() || it.name.contains(query, true) || it.email.contains(query, true) }
    }

    override suspend fun updateUser(id: Int, role: Role?, active: Boolean?) = result {
        calls += "usuario $id rol=$role activo=$active"
        val i = users.indexOfFirst { it.id == id }
        users[i] = users[i].copy(role = role ?: users[i].role, isActive = active ?: users[i].isActive)
    }

    override suspend fun temporaryPassword(id: Int) = result {
        calls += "clave $id"
        "Tmp-1234-abcd"
    }

    override suspend fun reviews(filter: ReviewFilter) = result {
        lastReviewFilter = filter
        reviews.filter {
            when (filter) {
                ReviewFilter.ALL -> true
                ReviewFilter.VISIBLE -> !it.isHidden
                ReviewFilter.HIDDEN -> it.isHidden
            }
        }
    }

    override suspend fun moderateReview(id: Int, hide: Boolean, reason: String?) = result {
        calls += "resena $id ocultar=$hide motivo=$reason"
        val i = reviews.indexOfFirst { it.id == id }
        reviews[i] = reviews[i].copy(isHidden = hide, moderationReason = if (hide) reason else null)
    }

    override suspend fun pendingRequests() = result { requests.toList() }

    override suspend fun reviewRequest(id: Int, approve: Boolean, reason: String?) = result {
        calls += "solicitud $id aprobar=$approve motivo=$reason"
        requests.removeAll { it.id == id }
        Unit
    }

    override suspend fun places() = result { places.toList() }

    override suspend fun setPlaceStatus(id: Int, status: PlaceStatus) = result {
        calls += "lugar $id $status"
        val i = places.indexOfFirst { it.id == id }
        places[i] = places[i].copy(status = status)
    }

    override suspend fun categories() = result { categories.toList() }

    override suspend fun createCategory(name: String, type: PlaceType) = result {
        AdminCategory(41, name, type, isActive = true).also { categories += it }
    }

    override suspend fun setCategoryActive(id: Int, active: Boolean) = result {
        val i = categories.indexOfFirst { it.id == id }
        categories[i] = categories[i].copy(isActive = active)
    }
}
