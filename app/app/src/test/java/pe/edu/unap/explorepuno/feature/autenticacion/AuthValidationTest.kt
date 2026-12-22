package pe.edu.unap.explorepuno.feature.autenticacion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AuthValidationTest {
    @Test
    fun `correo valido o invalido`() {
        assertNull(AuthValidation.email(" turista@explorepuno.pe "))
        assertEquals("Ingresa tu correo", AuthValidation.email("  "))
        assertEquals("El correo no tiene un formato válido", AuthValidation.email("turista@"))
    }

    @Test
    fun `contraseña nueva con las mismas reglas que el servidor`() {
        assertNull(AuthValidation.newPassword("Titicaca2026"))
        assertEquals("La contraseña debe tener al menos 8 caracteres", AuthValidation.newPassword("abc1"))
        assertEquals("La contraseña debe tener al menos un número", AuthValidation.newPassword("solotexto"))
        assertEquals("La contraseña debe tener al menos una letra", AuthValidation.newPassword("12345678"))
        assertEquals("La contraseña no puede pasar de 72 caracteres", AuthValidation.newPassword("a1".repeat(37)))
    }

    @Test
    fun `nombre y confirmacion`() {
        assertNull(AuthValidation.name("Lucía"))
        assertEquals("El nombre debe tener al menos 2 caracteres", AuthValidation.name(" L "))
        assertEquals("Las contraseñas no coinciden", AuthValidation.confirmation("Uno12345", "Dos12345"))
        assertNull(AuthValidation.confirmation("Uno12345", "Uno12345"))
    }
}
