package pe.edu.unap.explorepuno.data.category.remote

import com.google.gson.annotations.SerializedName

data class CategoryListDto(@SerializedName("datos") val data: List<CategoryDto>?)

data class CategoryDto(
    @SerializedName("id") val id: Int?,
    @SerializedName("nombre") val name: String?,
    @SerializedName("slug") val slug: String?,
    @SerializedName("tipo") val type: String?,
    @SerializedName("descripcion") val description: String?,
)
