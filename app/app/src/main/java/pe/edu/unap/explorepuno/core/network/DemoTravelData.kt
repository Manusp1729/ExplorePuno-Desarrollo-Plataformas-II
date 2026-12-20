package pe.edu.unap.explorepuno.core.network

import pe.edu.unap.explorepuno.data.city.remote.CityDto
import pe.edu.unap.explorepuno.data.place.remote.PlaceDto

object DemoTravelData {
    val cities = listOf(
        CityDto(
            id = "lisbon",
            name = "Lisbon",
            country = "Portugal",
            description = "Sunlit hills, tiled facades, and Atlantic flavors meet in Portugal's capital.",
            imageUrl = "https://images.unsplash.com/photo-1555881400-74d7acaacd8b",
            travelTips = listOf("Wear shoes with good grip", "Carry a reusable transit card", "Book popular restaurants ahead"),
        ),
        CityDto(
            id = "kyoto",
            name = "Kyoto",
            country = "Japan",
            description = "Temple gardens, traditional lanes, and seasonal cuisine reward slow exploration.",
            imageUrl = "https://images.unsplash.com/photo-1493976040374-85c8e12f0c0e",
            travelTips = listOf("Start temple visits early", "Respect quiet residential lanes", "Keep cash for smaller shops"),
        ),
        CityDto(
            id = "cape-town",
            name = "Cape Town",
            country = "South Africa",
            description = "A dramatic coastal city framed by Table Mountain and rich cultural history.",
            imageUrl = "https://images.unsplash.com/photo-1580060839134-75a5edca2e99",
            travelTips = listOf("Check mountain weather first", "Use registered transport after dark", "Reserve summer activities early"),
        ),
    )

    val places = listOf(
        PlaceDto("belem-tower", "lisbon", "Belém Tower", "A riverside symbol of Portugal's Age of Discovery.", "LANDMARK", "https://images.unsplash.com/photo-1555881400-69a2384ed2e6", 4.6),
        PlaceDto("gulbenkian", "lisbon", "Gulbenkian Museum", "An intimate collection spanning ancient and modern art.", "MUSEUM", "https://images.unsplash.com/photo-1564399579883-451a5d44ec08", 4.7),
        PlaceDto("time-out-market", "lisbon", "Time Out Market", "A lively hall gathering many of the city's favorite kitchens.", "FOOD", "https://images.unsplash.com/photo-1552566626-52f8b828add9", 4.4),
        PlaceDto("fushimi-inari", "kyoto", "Fushimi Inari", "Thousands of vermilion gates climb a wooded mountainside.", "LANDMARK", "https://images.unsplash.com/photo-1478436127897-769e1b3f0f36", 4.8),
        PlaceDto("railway-museum", "kyoto", "Kyoto Railway Museum", "Hands-on railway history with beautifully restored trains.", "MUSEUM", "https://images.unsplash.com/photo-1542051841857-5f90071e7989", 4.6),
        PlaceDto("nishiki-market", "kyoto", "Nishiki Market", "A narrow market lane filled with Kyoto specialties.", "FOOD", "https://images.unsplash.com/photo-1554797589-7241bb691973", 4.3),
        PlaceDto("table-mountain", "cape-town", "Table Mountain", "Sweeping city and ocean views from a flat-topped landmark.", "NATURE", "https://images.unsplash.com/photo-1580060839134-75a5edca2e99", 4.9),
        PlaceDto("zeitz-mocaa", "cape-town", "Zeitz MOCAA", "Contemporary African art in a transformed grain silo.", "MUSEUM", "https://images.unsplash.com/photo-1561214115-f2f134cc4912", 4.6),
        PlaceDto("bo-kaap", "cape-town", "Bo-Kaap", "Colorful streets and living Cape Malay heritage.", "CULTURE", "https://images.unsplash.com/photo-1577948000111-9c970dfe3743", 4.5),
    )
}
