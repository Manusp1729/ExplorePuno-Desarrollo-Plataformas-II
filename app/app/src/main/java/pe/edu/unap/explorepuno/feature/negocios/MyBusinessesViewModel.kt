package pe.edu.unap.explorepuno.feature.negocios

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
import pe.edu.unap.explorepuno.domain.model.Business
import pe.edu.unap.explorepuno.domain.model.ChangeRequestDraft
import pe.edu.unap.explorepuno.domain.repository.CatalogRepository

/** Formulario de "Pedir un cambio". Empieza con lo que hoy muestra la ficha. */
data class ChangeRequestForm(
    val businessId: Int,
    val businessName: String,
    val phone: String,
    val schedule: String,
    val website: String,
    val description: String,
    private val original: ChangeRequestDraft,
    val isSending: Boolean = false,
    /** Mensajes por campo de la API: "telefono", "horario", "sitioWeb", "descripcion". */
    val fieldErrors: Map<String, String> = emptyMap(),
    val error: String? = null,
) {
    /** Solo viaja lo que cambió. Dejar un campo vacío no lo borra: lo deja como está. */
    fun toDraft(): ChangeRequestDraft = ChangeRequestDraft(
        phone = phone.changedFrom(original.phone),
        schedule = schedule.changedFrom(original.schedule),
        website = website.changedFrom(original.website),
        description = description.changedFrom(original.description),
    )

    private fun String.changedFrom(current: String?): String? =
        trim().takeIf { it.isNotEmpty() && it != current?.trim() }
}

data class MyBusinessesUiState(
    val businesses: UiState<List<Business>> = UiState.Loading,
    val form: ChangeRequestForm? = null,
    /** Aviso corto después de enviar, por ejemplo "Solicitud enviada". */
    val message: String? = null,
)

/** Mis negocios (I2, RF-13, boceto P-06). Solo lo ve el RESPONSABLE; el servidor lo vuelve a comprobar. */
@HiltViewModel
class MyBusinessesViewModel @Inject constructor(
    private val catalog: CatalogRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(MyBusinessesUiState())
    val uiState: StateFlow<MyBusinessesUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        _uiState.update { it.copy(businesses = UiState.Loading) }
        viewModelScope.launch {
            val result = catalog.getMyBusinesses().fold(
                onSuccess = { list ->
                    if (list.isEmpty()) {
                        UiState.Empty(
                            "Sin negocios asignados",
                            "Cuando el administrador te asigne un negocio, aparecerá aquí.",
                        )
                    } else {
                        UiState.Success(list)
                    }
                },
                onFailure = { UiState.Error(it.message ?: "No se pudieron cargar tus negocios.") },
            )
            _uiState.update { it.copy(businesses = result) }
        }
    }

    fun openForm(business: Business) {
        val detail = business.detail
        val original = ChangeRequestDraft(
            phone = detail.phone,
            schedule = detail.schedule,
            website = detail.website,
            description = detail.description,
        )
        _uiState.update {
            it.copy(
                message = null,
                form = ChangeRequestForm(
                    businessId = detail.summary.id,
                    businessName = detail.summary.name,
                    phone = detail.phone.orEmpty(),
                    schedule = detail.schedule.orEmpty(),
                    website = detail.website.orEmpty(),
                    description = detail.description,
                    original = original,
                ),
            )
        }
    }

    fun dismissForm() = _uiState.update { it.copy(form = null) }

    fun onPhoneChange(value: String) = updateForm("telefono") { it.copy(phone = value) }
    fun onScheduleChange(value: String) = updateForm("horario") { it.copy(schedule = value) }
    fun onWebsiteChange(value: String) = updateForm("sitioWeb") { it.copy(website = value) }
    fun onDescriptionChange(value: String) = updateForm("descripcion") { it.copy(description = value) }

    fun send() {
        val form = _uiState.value.form ?: return
        if (form.isSending) return
        val draft = form.toDraft()
        if (draft.isEmpty) {
            _uiState.update { it.copy(form = form.copy(error = "No cambiaste ningún dato.")) }
            return
        }
        val description = draft.description
        if (description != null && description.length < MIN_DESCRIPTION) {
            _uiState.update {
                it.copy(form = form.copy(fieldErrors = mapOf("descripcion" to "La descripción debe tener al menos $MIN_DESCRIPTION caracteres")))
            }
            return
        }
        _uiState.update { it.copy(form = form.copy(isSending = true, error = null, fieldErrors = emptyMap())) }
        viewModelScope.launch {
            catalog.sendChangeRequest(form.businessId, draft).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(form = null, message = "Solicitud enviada. El administrador la revisará antes de publicarla.")
                    }
                    load()
                },
                onFailure = { error ->
                    val fieldErrors = (error as? ApiException.Http)?.fieldErrors.orEmpty()
                    _uiState.update { state ->
                        state.copy(
                            form = state.form?.copy(
                                isSending = false,
                                fieldErrors = fieldErrors,
                                error = error.message ?: "No se pudo enviar la solicitud.",
                            ),
                        )
                    }
                },
            )
        }
    }

    fun clearMessage() = _uiState.update { it.copy(message = null) }

    private fun updateForm(field: String, transform: (ChangeRequestForm) -> ChangeRequestForm) = _uiState.update { state ->
        val form = state.form ?: return@update state
        state.copy(form = transform(form).copy(fieldErrors = form.fieldErrors - field, error = null))
    }

    companion object {
        const val MIN_DESCRIPTION = 20
    }
}
