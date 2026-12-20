package pe.edu.unap.explorepuno.core.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "places",
    indices = [Index("cityId"), Index("category")],
)
data class PlaceEntity(
    @PrimaryKey val id: String,
    val cityId: String,
    val name: String,
    val description: String,
    val category: String,
    val imageUrl: String,
    val rating: Double,
    val lastUpdated: Long,
)
