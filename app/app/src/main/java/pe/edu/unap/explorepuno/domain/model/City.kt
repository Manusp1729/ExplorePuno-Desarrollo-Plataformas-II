package pe.edu.unap.explorepuno.domain.model

data class City(
    val id: String,
    val name: String,
    val country: String,
    val description: String,
    val imageUrl: String,
    val travelTips: List<String>,
    val lastUpdated: Long,
    val cacheStatus: CacheStatus,
)
