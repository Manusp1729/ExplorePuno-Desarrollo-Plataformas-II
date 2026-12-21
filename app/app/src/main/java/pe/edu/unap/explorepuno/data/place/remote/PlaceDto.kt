package pe.edu.unap.explorepuno.data.place.remote

data class PlaceDto(
    val id: String,
    val cityId: String,
    val name: String,
    val description: String,
    val category: String,
    val imageUrl: String,
    val rating: Double,
)
