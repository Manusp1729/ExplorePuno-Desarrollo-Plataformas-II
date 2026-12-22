package pe.edu.unap.explorepuno.data.remote.api

import pe.edu.unap.explorepuno.data.remote.dto.CategoryListDto
import retrofit2.http.GET
import retrofit2.http.Query

/** Categorías públicas para los filtros de Explorar (backend/src/routes/categorias.js). */
interface CategoryApi {
    @GET("categorias")
    suspend fun getCategories(@Query("tipo") type: String? = null): CategoryListDto
}
