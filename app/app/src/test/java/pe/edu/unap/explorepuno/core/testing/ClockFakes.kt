package pe.edu.unap.explorepuno.core.testing

import pe.edu.unap.explorepuno.core.common.time.Clock

/** Reloj fijo para que las pruebas con fechas den siempre el mismo resultado. */
class FakeClock(var now: Long = 10_000L) : Clock {
    override fun currentTimeMillis(): Long = now
}
