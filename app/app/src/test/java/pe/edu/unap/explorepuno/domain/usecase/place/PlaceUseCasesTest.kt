package pe.edu.unap.explorepuno.domain.usecase.place

import pe.edu.unap.explorepuno.core.testing.FakeSavedPlaceRepository
import pe.edu.unap.explorepuno.core.testing.cachedPlace
import pe.edu.unap.explorepuno.domain.model.PlaceCategory
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class PlaceUseCasesTest {
    private val places = listOf(
        cachedPlace(),
        cachedPlace(id = "market", name = "Nishiki Market", category = PlaceCategory.FOOD),
    )

    @Test
    fun `search matches place name description and category`() {
        val search = SearchPlacesUseCase()
        assertEquals(listOf("market"), search(places, "nishiki").map { it.id })
        assertEquals(listOf("market"), search(places, "food").map { it.id })
    }

    @Test
    fun `filter returns only selected category`() {
        val filtered = FilterPlacesUseCase()(places, PlaceCategory.LANDMARK)
        assertEquals(listOf("belem-tower"), filtered.map { it.id })
    }

    @Test
    fun `save and unsave delegate to local repository`() = runTest {
        val repository = FakeSavedPlaceRepository()
        SavePlaceUseCase(repository)("belem-tower")
        UnsavePlaceUseCase(repository)("belem-tower")

        assertEquals(listOf("belem-tower"), repository.savedIds)
        assertEquals(listOf("belem-tower"), repository.unsavedIds)
    }
}
