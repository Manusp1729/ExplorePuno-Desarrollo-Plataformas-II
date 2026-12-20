package pe.edu.unap.explorepuno.core.session

import android.content.Context
import androidx.core.content.edit
import com.google.gson.Gson
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** Lo que se guarda de una sesión. Todo junto va cifrado. */
data class StoredSession(
    val token: String,
    val expiresAt: String?,
    val userId: Int,
    val name: String,
    val email: String,
    val role: String,
    val mustChangePassword: Boolean,
)

interface SessionStorage {
    fun read(): StoredSession?
    fun write(session: StoredSession)
    fun clear()
}

/**
 * Guarda la sesión cifrada con [TokenCipher] en un archivo de preferencias propio, fuera de
 * DataStore (paso 1.12): DataStore sigue solo para preferencias comunes como el tema.
 * El archivo está excluido de las copias de seguridad (res/xml/backup_rules.xml).
 */
@Singleton
class EncryptedSessionStorage @Inject constructor(
    @param:ApplicationContext context: Context,
    private val cipher: TokenCipher,
) : SessionStorage {
    private val preferences = context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()

    override fun read(): StoredSession? {
        val encrypted = preferences.getString(KEY_SESSION, null) ?: return null
        val json = cipher.decrypt(encrypted)
        val session = json?.let { runCatching { gson.fromJson(it, StoredSession::class.java) }.getOrNull() }
        // Gson puede dejar en null campos que Kotlin cree no nulos si el JSON está incompleto.
        @Suppress("SENSELESS_COMPARISON")
        val valid = session != null && session.token != null && session.role != null
        if (!valid) clear()
        return if (valid) session else null
    }

    override fun write(session: StoredSession) {
        preferences.edit { putString(KEY_SESSION, cipher.encrypt(gson.toJson(session))) }
    }

    override fun clear() {
        preferences.edit { remove(KEY_SESSION) }
    }

    private companion object {
        const val FILE_NAME = "explorepuno_sesion"
        const val KEY_SESSION = "sesion_cifrada"
    }
}
