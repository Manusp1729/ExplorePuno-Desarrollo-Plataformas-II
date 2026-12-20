package pe.edu.unap.explorepuno.data.city.remote

data class CityDto(
    val id: String,
    val name: String,
    val country: String,
    val description: String,
    val imageUrl: String,
    val travelTips: List<String>,
)
