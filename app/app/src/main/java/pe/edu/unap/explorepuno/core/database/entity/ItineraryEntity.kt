package pe.edu.unap.explorepuno.core.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "itineraries",
    indices = [Index("cityId")],
)
data class ItineraryEntity(
    @PrimaryKey val id: String,
    val title: String,
    val cityId: String,
    val createdAt: Long,
)
