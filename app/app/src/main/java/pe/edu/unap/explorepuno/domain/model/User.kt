package pe.edu.unap.explorepuno.domain.model

/** Roles que verifica el servidor en cada solicitud (guía §5). */
enum class Role(val label: String) {
    USUARIO("Usuario registrado"),
    RESPONSABLE("Responsable de negocio"),
    ADMIN("Administrador");

    companion object {
        fun from(value: String?): Role = entries.firstOrNull { it.name == value } ?: USUARIO
    }
}

data class User(
    val id: Int,
    val name: String,
    val email: String,
    val role: Role,
    val mustChangePassword: Boolean,
)

/** Estado de la sesión en la app. */
sealed interface SessionState {
    /** Todavía se está leyendo la sesión guardada. */
    data object Loading : SessionState

    /** Sin sesión: puede explorar, pero no publicar (guía §5). */
    data object Guest : SessionState

    data class SignedIn(val user: User) : SessionState
}
