package pe.edu.unap.explorepuno.data.remote.dto

import com.google.gson.annotations.SerializedName
import retrofit2.http.PATCH

// Forma exacta del JSON de itinerarios (I3). Los repositorios los convierten a modelos de domain.

data class TripListDto(@SerializedName("datos") val data: List<TripDto>?)

data class TripDto(
    @SerializedName("id") val id: Int?,
    @SerializedName("nombre") val name: String?,
    @SerializedName("fecha") val date: String?,
    @SerializedName("notas") val notes: String?,
    @SerializedName("totalParadas") val stopCount: Int?,
    @SerializedName("paradas") val stops: List<StopDto>?,
)

data class StopDto(
    @SerializedName("id") val id: Int?,
    @SerializedName("orden") val order: Int?,
    @SerializedName("nota") val note: String?,
    @SerializedName("visitado") val visited: Boolean?,
    @SerializedName("publicado") val published: Boolean?,
    @SerializedName("lugar") val place: PlaceDto?,
)

/** Gson omite los null: en PATCH solo viaja lo que cambia. */
data class TripBody(
    @SerializedName("nombre") val name: String? = null,
    @SerializedName("fecha") val date: String? = null,
    @SerializedName("notas") val notes: String? = null,
)

data class StopBody(@SerializedName("lugarId") val placeId: Int)

data class OrderBody(@SerializedName("paradas") val stopIds: List<Int>)

data class StopUpdateBody(@SerializedName("visitado") val visited: Boolean)
