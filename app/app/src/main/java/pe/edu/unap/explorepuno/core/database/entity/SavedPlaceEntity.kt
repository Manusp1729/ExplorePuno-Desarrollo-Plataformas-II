package pe.edu.unap.explorepuno.core.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** A denormalized snapshot keeps user-saved content available after normal cache eviction. */
@Entity(
    tableName = "saved_places",
    indices = [Index("cityId")],
)
data class SavedPlaceEntity(
    @PrimaryKey val placeId: String,
    val cityId: String,
    val name: String,
    val description: String,
    val category: String,
    val imageUrl: String,
    val rating: Double,
    val savedAt: Long,
)
