package pe.edu.unap.explorepuno.data.repository

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import pe.edu.unap.explorepuno.core.common.dispatcher.IoDispatcher
import pe.edu.unap.explorepuno.data.remote.api.AdminApi
import pe.edu.unap.explorepuno.data.remote.dto.AdminCategoryDto
import pe.edu.unap.explorepuno.data.remote.dto.AdminPlaceDto
import pe.edu.unap.explorepuno.data.remote.dto.AdminReviewDto
import pe.edu.unap.explorepuno.data.remote.dto.AdminUserDto
import pe.edu.unap.explorepuno.core.network.ApiException
import pe.edu.unap.explorepuno.data.remote.dto.CategoryChangeBody
import pe.edu.unap.explorepuno.data.remote.dto.ModerationBody
import pe.edu.unap.explorepuno.data.remote.dto.NewCategoryBody
import pe.edu.unap.explorepuno.data.remote.dto.PlaceStatusBody
import pe.edu.unap.explorepuno.data.remote.dto.RequestDecisionBody
import pe.edu.unap.explorepuno.data.remote.dto.UserChangeBody
import pe.edu.unap.explorepuno.core.network.apiCall
import pe.edu.unap.explorepuno.data.mapper.toDomainOrNull
import pe.edu.unap.explorepuno.domain.model.AdminCategory
import pe.edu.unap.explorepuno.domain.model.AdminPlace
import pe.edu.unap.explorepuno.domain.model.AdminReview
import pe.edu.unap.explorepuno.domain.model.AdminUser
import pe.edu.unap.explorepuno.domain.model.PendingChangeRequest
import pe.edu.unap.explorepuno.domain.model.PlaceStatus
import pe.edu.unap.explorepuno.domain.model.PlaceType
import pe.edu.unap.explorepuno.domain.model.ReviewFilter
import pe.edu.unap.explorepuno.domain.model.Role
import pe.edu.unap.explorepuno.domain.repository.AdminRepository
import retrofit2.HttpException
import retrofit2.Response

@Singleton
class AdminRepositoryImpl @Inject constructor(
    private val api: AdminApi,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : AdminRepository {

    override suspend fun users(query: String?) = io {
        api.users(query?.trim()?.takeIf { it.isNotEmpty() }).data.orEmpty().mapNotNull { it.toDomainOrNull() }
    }

    override suspend fun updateUser(id: Int, role: Role?, active: Boolean?) = io {
        api.updateUser(id, UserChangeBody(role = role?.name, active = active)).orThrow()
    }

    override suspend fun temporaryPassword(id: Int) = io {
        api.temporaryPassword(id).password?.takeIf { it.isNotBlank() } ?: throw ApiException.InvalidResponse()
    }

    override suspend fun reviews(filter: ReviewFilter) = io {
        api.reviews(filter.apiValue).data.orEmpty().mapNotNull { it.toDomainOrNull() }
    }

    override suspend fun moderateReview(id: Int, hide: Boolean, reason: String?) = io {
        val body = if (hide) ModerationBody("OCULTA", reason?.trim()) else ModerationBody("VISIBLE")
        api.moderateReview(id, body).orThrow()
    }

    override suspend fun pendingRequests() = io {
        api.requests().data.orEmpty().mapNotNull { dto ->
            // Mismo mapeo que Mis negocios, para que los campos se lean igual en las dos pantallas.
            val request = dto.toDomainOrNull() ?: return@mapNotNull null
            PendingChangeRequest(request, dto.placeName.orEmpty(), dto.requesterName ?: "Responsable")
        }
    }

    override suspend fun reviewRequest(id: Int, approve: Boolean, reason: String?) = io {
        val body = if (approve) RequestDecisionBody("APROBAR") else RequestDecisionBody("RECHAZAR", reason?.trim())
        api.reviewRequest(id, body).orThrow()
    }

    override suspend fun places() = io {
        api.places().data.orEmpty().mapNotNull { it.toDomainOrNull() }
    }

    override suspend fun setPlaceStatus(id: Int, status: PlaceStatus) = io {
        api.updatePlace(id, PlaceStatusBody(status.name)).orThrow()
    }

    override suspend fun categories() = io {
        api.categories().data.orEmpty().mapNotNull { it.toDomainOrNull() }
    }

    override suspend fun createCategory(name: String, type: PlaceType) = io {
        api.createCategory(NewCategoryBody(name.trim(), type.name)).toDomainOrNull() ?: throw ApiException.InvalidResponse()
    }

    override suspend fun setCategoryActive(id: Int, active: Boolean) = io {
        api.updateCategory(id, CategoryChangeBody(active)).orThrow()
    }

    private suspend fun <T> io(block: suspend () -> T): Result<T> = withContext(ioDispatcher) { apiCall(block) }
}

private fun Response<Unit>.orThrow() {
    if (!isSuccessful) throw HttpException(this)
}

private fun AdminUserDto.toDomainOrNull(): AdminUser? {
    val id = id ?: return null
    return AdminUser(id, name.orEmpty(), email.orEmpty(), Role.from(role), active ?: true)
}

private fun AdminReviewDto.toDomainOrNull(): AdminReview? {
    val id = id ?: return null
    return AdminReview(
        id = id,
        placeName = placeName.orEmpty(),
        author = author?.takeIf { it.isNotBlank() } ?: "Anónimo",
        rating = rating ?: 0,
        comment = comment.orEmpty(),
        isHidden = status == "OCULTA",
        moderationReason = moderationReason?.takeIf { it.isNotBlank() },
    )
}

private fun AdminPlaceDto.toDomainOrNull(): AdminPlace? {
    val id = id ?: return null
    val type = PlaceType.from(type) ?: return null
    val status = PlaceStatus.from(status) ?: return null
    return AdminPlace(id, name.orEmpty(), type, category?.name.orEmpty(), status, isDemo ?: false)
}

private fun AdminCategoryDto.toDomainOrNull(): AdminCategory? {
    val id = id ?: return null
    val type = PlaceType.from(type) ?: return null
    return AdminCategory(id, name.orEmpty(), type, active ?: true)
}
