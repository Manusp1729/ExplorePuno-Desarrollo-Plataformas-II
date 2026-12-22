package pe.edu.unap.explorepuno.feature.administracion

import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import pe.edu.unap.explorepuno.domain.model.AdminValidation
import pe.edu.unap.explorepuno.domain.model.PendingChangeRequest
import pe.edu.unap.explorepuno.domain.repository.AdminRepository
@HiltViewModel
class AdminRequestsViewModel @Inject constructor(private val repo: AdminRepository) : AdminTabViewModel<PendingChangeRequest>() {
    override val emptyTitle = "Sin solicitudes pendientes"
    override val emptyMessage = "Cuando un responsable proponga un cambio a su negocio aparecerá aquí."

    private val _dialog = MutableStateFlow<ReasonDialog?>(null)
    val dialog: StateFlow<ReasonDialog?> = _dialog.asStateFlow()

    init {
        load()
    }

    override suspend fun fetch() = repo.pendingRequests()

    fun approve(request: PendingChangeRequest) {
        act(request.id, "Cambios aplicados a ${request.placeName}.") { repo.reviewRequest(request.id, approve = true) }
    }

    fun askReject(request: PendingChangeRequest) {
        _dialog.value = ReasonDialog(request.id, "Rechazar la solicitud de ${request.placeName}")
    }

    fun onReasonChange(value: String) {
        _dialog.update { it?.copy(reason = value, error = null) }
    }

    fun dismissDialog() {
        _dialog.value = null
    }

    fun confirmReject() {
        val dialog = _dialog.value ?: return
        AdminValidation.reason(dialog.reason)?.let { error ->
            _dialog.value = dialog.copy(error = error)
            return
        }
        _dialog.value = null
        act(dialog.targetId, "Solicitud rechazada. El responsable verá el motivo.") {
            repo.reviewRequest(dialog.targetId, approve = false, reason = dialog.reason)
        }
    }
}

// ---------------------------------------------------------------- Catálogo y categorías
