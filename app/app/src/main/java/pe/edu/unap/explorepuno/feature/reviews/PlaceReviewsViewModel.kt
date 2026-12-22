package pe.edu.unap.explorepuno.feature.reviews

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pe.edu.unap.explorepuno.core.network.ApiException
import pe.edu.unap.explorepuno.core.ui.UiState
import pe.edu.unap.explorepuno.domain.model.PlaceReviews
import pe.edu.unap.explorepuno.domain.model.ReportReason
import pe.edu.unap.explorepuno.domain.model.SessionState
import pe.edu.unap.explorepuno.domain.repository.AuthRepository
import pe.edu.unap.explorepuno.domain.repository.CommunityRepository

/** Formulario de la reseña propia: estrellas de 1 a 5 y comentario. */
data class ReviewForm(
    val editingId: Int? = null,
    val rating: Int = 0,
    val comment: String = "",
    val ratingError: String? = null,
    val commentError: String? = null,
    val error: String? = null,
    val isSending: Boolean = false,
) {
    /** Mismas reglas que el servidor (RNF-09): se avisa antes de enviar. */
    fun validated(): ReviewForm = copy(
        ratingError = if (rating !in 1..5) "Elige de 1 a 5 estrellas" else null,
        commentError = when {
            comment.trim().length < 5 -> "El comentario debe tener al menos 5 caracteres"
            comment.trim().length > 1000 -> "El comentario no puede pasar de 1000 caracteres"
            else -> null
        },
    )

    val isValid: Boolean get() = ratingError == null && commentError == null
}

/** Formulario para reportar una reseña ajena al administrador. */
data class ReportForm(
    val reviewId: Int,
    val author: String,
    val reason: ReportReason? = null,
    val detail: String = "",
    val reasonError: String? = null,
    val detailError: String? = null,
    val error: String? = null,
    val isSending: Boolean = false,
) {
    /** Mismas reglas que el servidor (RNF-09): «Otro motivo» necesita explicación. */
    fun validated(): ReportForm = copy(
        reasonError = if (reason == null) "Elige un motivo" else null,
        detailError = when {
            reason == ReportReason.OTHER && detail.trim().length < 5 -> "Explica el motivo (al menos 5 caracteres)"
            detail.trim().length > MAX_DETAIL -> "El detalle no puede pasar de $MAX_DETAIL caracteres"
            else -> null
        },
    )

    val isValid: Boolean get() = reasonError == null && detailError == null

    companion object {
        const val MAX_DETAIL = 300
    }
}

data class PlaceReviewsUiState(
    val isSignedIn: Boolean = false,
    val reviews: UiState<PlaceReviews> = UiState.Loading,
    val isLoadingMore: Boolean = false,
    val form: ReviewForm? = null,
    val report: ReportForm? = null,
    val confirmDelete: Boolean = false,
    val message: String? = null,
    val actionError: String? = null,
)

/** Reseñas en la ficha del lugar (I4, RF-10, RF-11, CA-06). */
@HiltViewModel
class PlaceReviewsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val community: CommunityRepository,
    auth: AuthRepository,
) : ViewModel() {
    private val placeId: Int? = savedStateHandle.get<String>(PLACE_ID_ARG)?.toIntOrNull()

    private val _uiState = MutableStateFlow(PlaceReviewsUiState())
    val uiState: StateFlow<PlaceReviewsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            auth.session.collect { session ->
                val signedIn = session is SessionState.SignedIn
                if (signedIn != _uiState.value.isSignedIn || _uiState.value.reviews is UiState.Loading) {
                    _uiState.update { it.copy(isSignedIn = signedIn) }
                    // Con sesión cambia "miResena": se vuelve a pedir la primera página.
                    load()
                }
            }
        }
    }

    private val current: PlaceReviews? get() = (_uiState.value.reviews as? UiState.Success)?.data

    fun load() {
        val id = placeId ?: return
        viewModelScope.launch {
            val result = community.reviews(id, page = 1)
            _uiState.update { state ->
                state.copy(
                    reviews = result.fold(
                        onSuccess = { UiState.Success(it) },
                        onFailure = { UiState.Error(it.message ?: "No se pudieron cargar las reseñas.") },
                    ),
                )
            }
        }
    }

    fun loadMore() {
        val id = placeId ?: return
        val loaded = current ?: return
        if (!loaded.hasMore || _uiState.value.isLoadingMore) return
        _uiState.update { it.copy(isLoadingMore = true, actionError = null) }
        viewModelScope.launch {
            community.reviews(id, loaded.page + 1).fold(
                onSuccess = { next ->
                    _uiState.update {
                        it.copy(isLoadingMore = false, reviews = UiState.Success(next.copy(reviews = loaded.reviews + next.reviews)))
                    }
                },
                onFailure = { error -> _uiState.update { it.copy(isLoadingMore = false, actionError = error.message) } },
            )
        }
    }

    /** Abre el formulario; si ya hay reseña propia, viene llena para editarla. */
    fun openForm() {
        val mine = current?.mine
        _uiState.update {
            it.copy(form = ReviewForm(editingId = mine?.id, rating = mine?.rating ?: 0, comment = mine?.comment.orEmpty()), message = null)
        }
    }

    fun dismissForm() = _uiState.update { it.copy(form = null) }
    fun onRating(value: Int) = _uiState.update { s -> s.copy(form = s.form?.copy(rating = value, ratingError = null, error = null)) }
    fun onComment(value: String) = _uiState.update { s -> s.copy(form = s.form?.copy(comment = value, commentError = null, error = null)) }
    fun clearMessage() = _uiState.update { it.copy(message = null, actionError = null) }

    fun submit() {
        val id = placeId ?: return
        val form = _uiState.value.form?.validated() ?: return
        if (!form.isValid || form.isSending) {
            _uiState.update { it.copy(form = form) }
            return
        }
        _uiState.update { it.copy(form = form.copy(isSending = true, error = null)) }
        viewModelScope.launch {
            val result = if (form.editingId == null) {
                community.createReview(id, form.rating, form.comment)
            } else {
                community.updateReview(form.editingId, form.rating, form.comment)
            }
            result.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(form = null, message = if (form.editingId == null) "Gracias, tu reseña ya se publicó." else "Reseña actualizada.")
                    }
                    load()
                },
                onFailure = { error ->
                    val fields = (error as? ApiException.Http)?.fieldErrors.orEmpty()
                    _uiState.update { s ->
                        s.copy(
                            form = s.form?.copy(
                                isSending = false,
                                ratingError = fields["calificacion"],
                                commentError = fields["comentario"],
                                error = error.message ?: "No se pudo guardar la reseña.",
                            ),
                        )
                    }
                    // Si ya existía (409), se recarga para que aparezca "Editar mi reseña".
                    if ((error as? ApiException.Http)?.status == 409) load()
                },
            )
        }
    }

    fun askDelete() = _uiState.update { it.copy(confirmDelete = true) }
    fun dismissDelete() = _uiState.update { it.copy(confirmDelete = false) }

    fun delete() {
        val mine = current?.mine ?: return
        _uiState.update { it.copy(confirmDelete = false, actionError = null) }
        viewModelScope.launch {
            community.deleteReview(mine.id).fold(
                onSuccess = {
                    _uiState.update { it.copy(message = "Tu reseña se borró.") }
                    load()
                },
                onFailure = { error -> _uiState.update { it.copy(actionError = error.message ?: "No se pudo borrar.") } },
            )
        }
    }

    fun openReport(reviewId: Int) {
        val review = current?.reviews?.firstOrNull { it.id == reviewId } ?: return
        if (review.isOwn || review.isReported || !_uiState.value.isSignedIn) return
        _uiState.update { it.copy(report = ReportForm(reviewId, review.author), message = null, actionError = null) }
    }

    fun dismissReport() = _uiState.update { it.copy(report = null) }
    fun onReportReason(value: ReportReason) =
        _uiState.update { s -> s.copy(report = s.report?.copy(reason = value, reasonError = null, detailError = null, error = null)) }
    fun onReportDetail(value: String) = _uiState.update { s -> s.copy(report = s.report?.copy(detail = value, detailError = null, error = null)) }

    fun submitReport() {
        val report = _uiState.value.report?.validated() ?: return
        val reason = report.reason
        if (reason == null || !report.isValid || report.isSending) {
            _uiState.update { it.copy(report = report) }
            return
        }
        _uiState.update { it.copy(report = report.copy(isSending = true, error = null)) }
        viewModelScope.launch {
            community.reportReview(report.reviewId, reason, report.detail).fold(
                onSuccess = { closeReport(report.reviewId, "Gracias. El administrador revisará la reseña.") },
                onFailure = { error ->
                    val http = error as? ApiException.Http
                    if (http?.status == 409) {
                        // Ya la había reportado, quizá desde otro teléfono: no hay nada que corregir.
                        closeReport(report.reviewId, http.message)
                    } else {
                        _uiState.update { s ->
                            s.copy(
                                report = s.report?.copy(
                                    isSending = false,
                                    reasonError = http?.fieldErrors?.get("motivo"),
                                    detailError = http?.fieldErrors?.get("detalle"),
                                    error = error.message ?: "No se pudo enviar el reporte.",
                                ),
                            )
                        }
                    }
                },
            )
        }
    }

    /** Se marca en la lista ya cargada, sin volver a pedirla, para no perder las páginas abiertas. */
    private fun closeReport(reviewId: Int, message: String?) = _uiState.update { state ->
        val loaded = (state.reviews as? UiState.Success)?.data
        state.copy(
            report = null,
            message = message,
            reviews = if (loaded == null) {
                state.reviews
            } else {
                UiState.Success(loaded.copy(reviews = loaded.reviews.map { if (it.id == reviewId) it.copy(isReported = true) else it }))
            },
        )
    }

    companion object {
        const val PLACE_ID_ARG = "placeId"
    }
}
