package pe.edu.unap.explorepuno.core.database.entity

import androidx.room.Entity
import androidx.room.Index

/** A local snapshot makes itinerary entries independent from evictable remote cache rows. */
@Entity(
    tableName = "itinerary_places",
    primaryKeys = ["itineraryId", "placeId"],
    indices = [Index("itineraryId"), Index("placeId")],
)
data class ItineraryPlaceEntity(
    val itineraryId: String,
    val placeId: String,
    val cityId: String,
    val name: String,
    val description: String,
    val category: String,
    val imageUrl: String,
    val rating: Double,
    val position: Int,
    val isVisited: Boolean,
    val addedAt: Long,
)
