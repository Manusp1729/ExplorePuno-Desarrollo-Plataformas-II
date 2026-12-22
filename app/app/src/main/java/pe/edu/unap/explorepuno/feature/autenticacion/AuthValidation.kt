package pe.edu.unap.explorepuno.feature.autenticacion

/**
 * Las mismas reglas que valida el servidor (backend/src/utils/esquemas.js), para avisar antes de
 * enviar. El servidor vuelve a validar siempre (RNF-09).
 */
object AuthValidation {
    private val emailRegex = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
    private val letterRegex = Regex("[A-Za-zÁÉÍÓÚÑáéíóúñ]")
    private val digitRegex = Regex("\\d")

    fun email(value: String): String? {
        val email = value.trim()
        return when {
            email.isEmpty() -> "Ingresa tu correo"
            !emailRegex.matches(email) -> "El correo no tiene un formato válido"
            email.length > 255 -> "El correo es demasiado largo"
            else -> null
        }
    }

    fun name(value: String): String? {
        val name = value.trim()
        return when {
            name.isEmpty() -> "Ingresa tu nombre"
            name.length < 2 -> "El nombre debe tener al menos 2 caracteres"
            name.length > 100 -> "El nombre no puede pasar de 100 caracteres"
            else -> null
        }
    }

    /** Para el login solo se exige que no esté vacía. */
    fun passwordPresent(value: String): String? = if (value.isEmpty()) "Ingresa tu contraseña" else null

    /** Para registrar o cambiar la contraseña. */
    fun newPassword(value: String): String? = when {
        value.length < 8 -> "La contraseña debe tener al menos 8 caracteres"
        value.length > 72 -> "La contraseña no puede pasar de 72 caracteres"
        !letterRegex.containsMatchIn(value) -> "La contraseña debe tener al menos una letra"
        !digitRegex.containsMatchIn(value) -> "La contraseña debe tener al menos un número"
        else -> null
    }

    fun confirmation(password: String, confirmation: String): String? =
        if (password != confirmation) "Las contraseñas no coinciden" else null
}

/** Nombres de campo del servidor → campos del formulario. */
internal fun Map<String, String>.forField(vararg names: String): String? =
    names.firstNotNullOfOrNull { this[it] }
