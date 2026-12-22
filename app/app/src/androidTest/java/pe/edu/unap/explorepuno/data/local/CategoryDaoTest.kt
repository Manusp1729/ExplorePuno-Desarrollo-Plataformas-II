package pe.edu.unap.explorepuno.data.local

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import pe.edu.unap.explorepuno.data.local.dao.CategoryDao
import pe.edu.unap.explorepuno.data.local.entity.CategoryEntity

/** Caché de categorías en Room (la base real del teléfono, en memoria para la prueba). */
@RunWith(AndroidJUnit4::class)
class CategoryDaoTest {
    private lateinit var db: ExplorePunoDatabase
    private lateinit var dao: CategoryDao

    @Before
    fun abrir() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), ExplorePunoDatabase::class.java).build()
        dao = db.categoryDao()
    }

    @After
    fun cerrar() = db.close()

    private fun categoria(id: Int, nombre: String, tipo: String) =
        CategoryEntity(id = id, name = nombre, slug = nombre.lowercase(), type = tipo, description = null, cachedAt = 1L)

    @Test
    fun guardaYOrdenaPorTipoYNombre() = runTest {
        dao.upsertAll(listOf(categoria(2, "Museos", "ATRACTIVO"), categoria(1, "Arqueologia", "ATRACTIVO"), categoria(3, "Hospedaje", "NEGOCIO")))

        assertEquals(listOf("Arqueologia", "Museos", "Hospedaje"), dao.observeCategories().first().map { it.name })
    }

    @Test
    fun actualizarReemplazaPorIdYBorrarVaciaLaCache() = runTest {
        dao.upsertAll(listOf(categoria(1, "Arqueologia", "ATRACTIVO")))
        dao.upsertAll(listOf(categoria(1, "Arqueología", "ATRACTIVO")))

        val guardadas = dao.observeCategories().first()
        assertEquals(1, guardadas.size)
        assertEquals("Arqueología", guardadas.single().name)

        dao.deleteAll()
        assertTrue(dao.observeCategories().first().isEmpty())
    }
}
