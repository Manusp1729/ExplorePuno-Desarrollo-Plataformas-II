package pe.edu.unap.explorepuno.domain.model

enum class CategoryType { ATRACTIVO, NEGOCIO }

data class Category(
    val id: Int,
    val name: String,
    val slug: String,
    val type: CategoryType,
    val description: String?,
)
