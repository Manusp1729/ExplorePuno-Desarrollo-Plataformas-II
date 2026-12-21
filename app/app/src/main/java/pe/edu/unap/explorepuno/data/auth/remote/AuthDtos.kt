package pe.edu.unap.explorepuno.data.auth.remote

import com.google.gson.annotations.SerializedName

// Cuerpos y respuestas de las rutas auth/* (backend/docs/openapi.yaml).
// Los campos de respuesta son anulables: si el servidor manda algo incompleto, el mapper lo
// detecta y la app muestra "respuesta inválida" en vez de cerrarse (CA-09).

data class RegisterRequest(
    @SerializedName("nombre") val name: String,
    @SerializedName("correo") val email: String,
    @SerializedName("clave") val password: String,
)

data class LoginRequest(
    @SerializedName("correo") val email: String,
    @SerializedName("clave") val password: String,
)

data class UpdateProfileRequest(@SerializedName("nombre") val name: String)

data class ChangePasswordRequest(
    @SerializedName("claveActual") val currentPassword: String,
    @SerializedName("claveNueva") val newPassword: String,
)

data class UserDto(
    @SerializedName("id") val id: Int?,
    @SerializedName("nombre") val name: String?,
    @SerializedName("correo") val email: String?,
    @SerializedName("rol") val role: String?,
    @SerializedName("activo") val active: Boolean?,
    @SerializedName("debeCambiarClave") val mustChangePassword: Boolean?,
)

data class SessionDto(
    @SerializedName("token") val token: String?,
    @SerializedName("expiraEn") val expiresAt: String?,
    @SerializedName("usuario") val user: UserDto?,
)

data class MessageDto(@SerializedName("mensaje") val message: String?)
