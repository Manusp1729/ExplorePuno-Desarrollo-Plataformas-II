package pe.edu.unap.explorepuno.domain.model

/** Modelos del panel de administración (módulo 8, RF-14). */

data class AdminUser(
    val id: Int,
    val name: String,
    val email: String,
    val role: Role,
    val isActive: Boolean,
)

data class AdminReview(
    val id: Int,
    val placeName: String,
    val author: String,
    val rating: Int,
    val comment: String,
    val isHidden: Boolean,
    val moderationReason: String?,
)

/** Qué reseñas ve el administrador en la pestaña de moderación. */
enum class ReviewFilter(val label: String, val apiValue: String?) {
    ALL("Todas", null),
    VISIBLE("Visibles", "VISIBLE"),
    HIDDEN("Ocultas", "OCULTA"),
}

/** Solicitud de un responsable que espera revisión, con el lugar y quién la pidió. */
data class PendingChangeRequest(
    val request: ChangeRequest,
    val placeName: String,
    val requester: String,
) {
    val id: Int get() = request.id
}

enum class PlaceStatus(val label: String) {
    BORRADOR("Borrador"),
    PUBLICADO("Publicado"),
    OCULTO("Oculto");

    companion object {
        fun from(value: String?): PlaceStatus? = entries.firstOrNull { it.name == value }
    }
}

data class AdminPlace(
    val id: Int,
    val name: String,
    val type: PlaceType,
    val categoryName: String,
    val status: PlaceStatus,
    val isDemo: Boolean,
)

data class AdminCategory(
    val id: Int,
    val name: String,
    val type: PlaceType,
    val isActive: Boolean,
)

/** Mismas reglas que el servidor, para avisar antes de enviar. */
object AdminValidation {
    const val MIN_REASON = 5
    const val MAX_REASON = 300

    fun reason(value: String): String? {
        val text = value.trim()
        return when {
            text.length < MIN_REASON -> "Escribe el motivo (al menos $MIN_REASON caracteres)"
            text.length > MAX_REASON -> "El motivo no puede pasar de $MAX_REASON caracteres"
            else -> null
        }
    }

    fun categoryName(value: String): String? {
        val text = value.trim()
        return when {
            text.length < 2 -> "El nombre debe tener al menos 2 caracteres"
            text.length > 60 -> "Máximo 60 caracteres"
            else -> null
        }
    }
}
