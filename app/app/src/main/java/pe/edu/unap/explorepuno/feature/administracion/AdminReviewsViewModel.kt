package pe.edu.unap.explorepuno.feature.administracion

import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import pe.edu.unap.explorepuno.domain.model.AdminReview
import pe.edu.unap.explorepuno.domain.model.AdminValidation
import pe.edu.unap.explorepuno.domain.model.ReviewFilter
import pe.edu.unap.explorepuno.domain.repository.AdminRepository
@HiltViewModel
class AdminReviewsViewModel @Inject constructor(private val repo: AdminRepository) : AdminTabViewModel<AdminReview>() {
    override val emptyTitle = "Sin reseñas"
    override val emptyMessage = "No hay reseñas con este filtro."

    private val _filter = MutableStateFlow(ReviewFilter.ALL)
    val filter: StateFlow<ReviewFilter> = _filter.asStateFlow()

    private val _dialog = MutableStateFlow<ReasonDialog?>(null)
    val dialog: StateFlow<ReasonDialog?> = _dialog.asStateFlow()

    init {
        load()
    }

    override suspend fun fetch() = repo.reviews(_filter.value)

    fun setFilter(value: ReviewFilter) {
        if (value == _filter.value) return
        _filter.value = value
        load()
    }

    fun askHide(review: AdminReview) {
        _dialog.value = ReasonDialog(review.id, "Ocultar la reseña de ${review.author}")
    }

    fun onReasonChange(value: String) {
        _dialog.update { it?.copy(reason = value, error = null) }
    }

    fun dismissDialog() {
        _dialog.value = null
    }

    fun confirmHide() {
        val dialog = _dialog.value ?: return
        AdminValidation.reason(dialog.reason)?.let { error ->
            _dialog.value = dialog.copy(error = error)
            return
        }
        _dialog.value = null
        act(dialog.targetId, "Reseña oculta. El autor verá el motivo.") {
            repo.moderateReview(dialog.targetId, hide = true, reason = dialog.reason)
        }
    }

    fun show(review: AdminReview) {
        act(review.id, "La reseña vuelve a ser visible.") { repo.moderateReview(review.id, hide = false) }
    }
}

// ---------------------------------------------------------------- Solicitudes de responsables
