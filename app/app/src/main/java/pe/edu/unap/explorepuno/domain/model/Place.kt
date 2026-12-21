package pe.edu.unap.explorepuno.domain.model

data class Place(
    val id: String,
    val cityId: String,
    val name: String,
    val description: String,
    val category: PlaceCategory,
    val imageUrl: String,
    val rating: Double,
    val isSaved: Boolean,
)

enum class PlaceCategory(val label: String) {
    LANDMARK("Monumento"),
    MUSEUM("Museo"),
    FOOD("Gastronomía"),
    NATURE("Naturaleza"),
    SHOPPING("Compras"),
    CULTURE("Cultura"),
}
