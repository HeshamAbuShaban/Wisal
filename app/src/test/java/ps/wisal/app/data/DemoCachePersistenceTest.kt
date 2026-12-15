package ps.wisal.app.data

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ps.wisal.app.core.model.PlaceDraft
import ps.wisal.app.core.model.PlaceCategory

/**
 * A second repository instance over the same cache stands in for an app restart:
 * the process died, but the cache did not.
 */
class DemoCachePersistenceTest {
    @Test
    fun `favorite added before restart is still there after it`() = runTest {
        val cache = InMemoryPlaceCache()
        val before = DemoWisalRepository(cache)

        before.setFavorite("demo-1", true).getOrThrow()

        val after = DemoWisalRepository(cache)
        assertTrue(after.favorites().getOrThrow().any { it.id == "demo-1" })
        assertTrue(after.getPlace("demo-1").getOrThrow().isFavorite)
    }

    @Test
    fun `removing every favorite does not reseed the demo favorites`() = runTest {
        val cache = InMemoryPlaceCache()
        DemoWisalRepository(cache).favorites().getOrThrow()

        val after = DemoWisalRepository(cache)
        after.setFavorite("demo-2", false).getOrThrow()
        after.setFavorite("demo-5", false).getOrThrow()

        val restarted = DemoWisalRepository(cache)
        assertTrue(restarted.favorites().getOrThrow().isEmpty())
        assertFalse(restarted.getPlace("demo-2").getOrThrow().isFavorite)
    }

    @Test
    fun `contribution survives a restart`() = runTest {
        val cache = InMemoryPlaceCache()
        DemoWisalRepository(cache).suggestPlace(
            PlaceDraft(
                name = "مكتبة القرارة",
                category = PlaceCategory.LIBRARY,
                area = "القرارة",
            ),
        ).getOrThrow()

        val contributions = DemoWisalRepository(cache).contributions().getOrThrow()

        assertTrue(contributions.any { it.title == "مكتبة القرارة" && it.status == "pending" })
    }

    @Test
    fun `status report survives a restart`() = runTest {
        val cache = InMemoryPlaceCache()
        DemoWisalRepository(cache).confirmStatus("demo-3").getOrThrow()
        val before = DemoWisalRepository(cache).getPlace("demo-3").getOrThrow()

        val restarted = DemoWisalRepository(cache)
        val after = restarted.getPlace("demo-3").getOrThrow()

        assertEquals(before.liveStatus.confirmations, after.liveStatus.confirmations)
        assertFalse(after.liveStatus.isStale)
    }
}
