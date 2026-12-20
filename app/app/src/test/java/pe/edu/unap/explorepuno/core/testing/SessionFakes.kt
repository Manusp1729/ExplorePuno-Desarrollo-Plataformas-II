package pe.edu.unap.explorepuno.core.testing

import pe.edu.unap.explorepuno.core.session.SessionStorage
import pe.edu.unap.explorepuno.core.session.StoredSession

/** Guarda la sesión en memoria (en el dispositivo va cifrada con el Android Keystore). */
class InMemorySessionStorage(var stored: StoredSession? = null) : SessionStorage {
    override fun read(): StoredSession? = stored
    override fun write(session: StoredSession) {
        stored = session
    }
    override fun clear() {
        stored = null
    }
}
