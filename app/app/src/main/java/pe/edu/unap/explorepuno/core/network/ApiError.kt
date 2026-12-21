package pe.edu.unap.explorepuno.core.network

import com.google.gson.Gson
import com.google.gson.JsonParseException
import com.google.gson.annotations.SerializedName
import com.google.gson.stream.MalformedJsonException
import java.io.EOFException
import java.io.IOException
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException

/** Cuerpo de error común del backend: { "error": { "codigo", "mensaje", "detalles" } }. */
data class ErrorBodyDto(@SerializedName("error") val error: ErrorDto?)

data class ErrorDto(
    @SerializedName("codigo") val codigo: String?,
    @SerializedName("mensaje") val mensaje: String?,
    @SerializedName("detalles") val detalles: List<FieldErrorDto>?,
)

data class FieldErrorDto(
    @SerializedName("campo") val campo: String?,
    @SerializedName("mensaje") val mensaje: String?,
)

/**
 * Todo fallo al hablar con el backend termina en una de estas excepciones, con un mensaje en
 * español listo para mostrar. Así ninguna pantalla se cierra por un error de red (RNF-06, CA-09).
 */
sealed class ApiException(message: String) : Exception(message) {
    /** El servidor respondió con un error (400, 401, 403, 404, 409, 500...). */
    class Http(
        val status: Int,
        val codigo: String,
        message: String,
        /** Mensaje por campo, por ejemplo "correo" → "El correo no tiene un formato válido". */
        val fieldErrors: Map<String, String> = emptyMap(),
    ) : ApiException(message)

    /** Sin red, servidor apagado o tiempo de espera agotado. */
    class Network : ApiException("No se pudo conectar con el servidor. Revisa tu conexión e inténtalo de nuevo.")

    /** El servidor respondió algo que la app no entiende. */
    class InvalidResponse : ApiException("El servidor respondió algo inesperado. Inténtalo más tarde.")
}

private val gson = Gson()

/** Convierte cualquier excepción de Retrofit, OkHttp o Gson en [ApiException]. */
fun Throwable.toApiException(): ApiException = when (this) {
    is ApiException -> this
    is HttpException -> parseHttpError(this)
    // Gson avisa del JSON mal formado con MalformedJsonException o EOFException, que son IOException:
    // se revisan antes para no confundir una respuesta inválida con falta de red.
    is MalformedJsonException, is EOFException, is JsonParseException -> ApiException.InvalidResponse()
    is IOException -> ApiException.Network()
    // Cualquier otra sorpresa: nunca se cierra la app.
    else -> ApiException.InvalidResponse()
}

private fun parseHttpError(error: HttpException): ApiException.Http {
    val status = error.code()
    val body = runCatching {
        error.response()?.errorBody()?.string()?.let { gson.fromJson(it, ErrorBodyDto::class.java) }
    }.getOrNull()?.error
    val fieldErrors = body?.detalles.orEmpty()
        .mapNotNull { detalle ->
            val campo = detalle.campo ?: return@mapNotNull null
            val mensaje = detalle.mensaje ?: return@mapNotNull null
            campo to mensaje
        }
        .toMap()
    return ApiException.Http(
        status = status,
        codigo = body?.codigo ?: "HTTP_$status",
        message = body?.mensaje ?: defaultMessage(status),
        fieldErrors = fieldErrors,
    )
}

private fun defaultMessage(status: Int): String = when (status) {
    401 -> "Tu sesión venció. Inicia sesión de nuevo."
    403 -> "No tienes permiso para esta acción."
    404 -> "No se encontró lo que buscabas."
    in 500..599 -> "El servidor tuvo un problema. Inténtalo más tarde."
    else -> "No se pudo completar la solicitud."
}

/**
 * Ejecuta una llamada a la API y devuelve [Result]: éxito, o falla con una [ApiException].
 * Uso en un repositorio: `apiCall { api.login(body) }.map { it.toDomain() }`.
 */
suspend fun <T> apiCall(block: suspend () -> T): Result<T> = try {
    Result.success(block())
} catch (cancel: CancellationException) {
    throw cancel
} catch (error: Throwable) {
    Result.failure(error.toApiException())
}
