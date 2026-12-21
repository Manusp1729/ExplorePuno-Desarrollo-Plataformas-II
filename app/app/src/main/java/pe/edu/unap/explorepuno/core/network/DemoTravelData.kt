package pe.edu.unap.explorepuno.core.network

import pe.edu.unap.explorepuno.data.city.remote.CityDto
import pe.edu.unap.explorepuno.data.place.remote.PlaceDto

object DemoTravelData {
    val cities = listOf(
        CityDto(
            id = "lisbon",
            name = "Lisbon",
            country = "Portugal",
            description = "Colinas soleadas, fachadas de azulejos y sabores del Atlántico en la capital de Portugal.",
            imageUrl = "https://images.unsplash.com/photo-1555881400-74d7acaacd8b",
            travelTips = listOf("Usa zapatos con buen agarre", "Lleva una tarjeta recargable de transporte", "Reserva con tiempo los restaurantes populares"),
        ),
        CityDto(
            id = "kyoto",
            name = "Kyoto",
            country = "Japón",
            description = "Jardines de templos, callejones tradicionales y cocina de temporada para recorrer sin prisa.",
            imageUrl = "https://images.unsplash.com/photo-1493976040374-85c8e12f0c0e",
            travelTips = listOf("Visita los templos temprano", "Respeta la calma de las calles residenciales", "Lleva efectivo para las tiendas pequeñas"),
        ),
        CityDto(
            id = "cape-town",
            name = "Cape Town",
            country = "Sudáfrica",
            description = "Una ciudad costera rodeada por la Montaña de la Mesa y con mucha historia cultural.",
            imageUrl = "https://images.unsplash.com/photo-1580060839134-75a5edca2e99",
            travelTips = listOf("Revisa el clima de la montaña antes de subir", "De noche usa transporte registrado", "Reserva con tiempo las actividades de verano"),
        ),
    )

    val places = listOf(
        PlaceDto("belem-tower", "lisbon", "Belém Tower", "Símbolo a orillas del río de la era de los descubrimientos de Portugal.", "LANDMARK", "https://images.unsplash.com/photo-1555881400-69a2384ed2e6", 4.6),
        PlaceDto("gulbenkian", "lisbon", "Gulbenkian Museum", "Una colección íntima de arte antiguo y moderno.", "MUSEUM", "https://images.unsplash.com/photo-1564399579883-451a5d44ec08", 4.7),
        PlaceDto("time-out-market", "lisbon", "Time Out Market", "Un mercado animado que reúne muchas de las cocinas favoritas de la ciudad.", "FOOD", "https://images.unsplash.com/photo-1552566626-52f8b828add9", 4.4),
        PlaceDto("fushimi-inari", "kyoto", "Fushimi Inari", "Miles de puertas bermellón suben por una ladera boscosa.", "LANDMARK", "https://images.unsplash.com/photo-1478436127897-769e1b3f0f36", 4.8),
        PlaceDto("railway-museum", "kyoto", "Kyoto Railway Museum", "Historia del ferrocarril con trenes muy bien restaurados.", "MUSEUM", "https://images.unsplash.com/photo-1542051841857-5f90071e7989", 4.6),
        PlaceDto("nishiki-market", "kyoto", "Nishiki Market", "Un callejón de mercado lleno de especialidades de Kioto.", "FOOD", "https://images.unsplash.com/photo-1554797589-7241bb691973", 4.3),
        PlaceDto("table-mountain", "cape-town", "Table Mountain", "Vistas amplias de la ciudad y el océano desde una montaña de cima plana.", "NATURE", "https://images.unsplash.com/photo-1580060839134-75a5edca2e99", 4.9),
        PlaceDto("zeitz-mocaa", "cape-town", "Zeitz MOCAA", "Arte africano contemporáneo en un antiguo silo de granos.", "MUSEUM", "https://images.unsplash.com/photo-1561214115-f2f134cc4912", 4.6),
        PlaceDto("bo-kaap", "cape-town", "Bo-Kaap", "Calles de colores y la herencia viva de la cultura malaya del Cabo.", "CULTURE", "https://images.unsplash.com/photo-1577948000111-9c970dfe3743", 4.5),
    )
}
