package pe.edu.unap.explorepuno.core.network

import pe.edu.unap.explorepuno.core.session.SessionManager
import javax.inject.Inject
import javax.inject.Singleton
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Agrega `Authorization: Bearer <token>` a cada solicitud cuando hay sesión.
 * Si el servidor responde 401 a una solicitud que llevaba el token (venció, se cerró o la cuenta
 * se desactivó), la sesión local se borra y la app vuelve al modo visitante.
 */
@Singleton
class AuthInterceptor @Inject constructor(
    private val sessionManager: SessionManager,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val token = sessionManager.currentToken()
        val request = if (token != null && chain.request().header(AUTHORIZATION) == null) {
            chain.request().newBuilder().header(AUTHORIZATION, "Bearer $token").build()
        } else {
            chain.request()
        }
        val response = chain.proceed(request)
        if (response.code == 401 && token != null) {
            sessionManager.onSessionExpired(token)
        }
        return response
    }

    private companion object {
        const val AUTHORIZATION = "Authorization"
    }
}
