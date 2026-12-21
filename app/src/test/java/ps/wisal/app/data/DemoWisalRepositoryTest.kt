package ps.wisal.app.data

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ps.wisal.app.core.model.ContributionType
import ps.wisal.app.core.model.PlaceFilters
import ps.wisal.app.core.model.ReviewDraft
import ps.wisal.app.core.model.StatusValue

class DemoWisalRepositoryTest {
    @Test
    fun `search returns the matching demo place`() = runTest {
        val repository = DemoWisalRepository()

        val page = repository.loadPlaces(PlaceFilters(query = "دار الكلمه"))
            .getOrThrow()

        assertEquals(listOf("demo-2"), page.items.map { it.id })
    }

    @Test
    fun `demo list is complete in one page with no cursor`() = runTest {
        val page = DemoWisalRepository().loadPlaces(PlaceFilters()).getOrThrow()

        assertEquals(DemoData.places().size, page.items.size)
        assertTrue(!page.hasMore)
        assertEquals(null, page.nextCursor)
    }

    @Test
    fun `favorites can be added and removed in demo mode`() = runTest {
        val repository = DemoWisalRepository()
        val initial = repository.favorites().getOrThrow().map { it.id }.toSet()
        assertEquals(setOf("demo-2", "demo-5"), initial)

        repository.setFavorite("demo-1", true).getOrThrow()
        assertTrue(repository.favorites().getOrThrow().any { it.id == "demo-1" })
        assertTrue(repository.getPlace("demo-1").getOrThrow().isFavorite)

        repository.setFavorite("demo-1", false).getOrThrow()
        assertTrue(repository.favorites().getOrThrow().none { it.id == "demo-1" })
    }

    @Test
    fun `status update changes live status and records a contribution`() = runTest {
        val repository = DemoWisalRepository()

        val result = repository.submitStatus(
            id = "demo-3",
            electricity = StatusValue.AVAILABLE,
            internet = StatusValue.UNAVAILABLE,
            seats = 4,
            note = "الإنترنت انقطع للتو",
        ).getOrThrow()
        assertTrue("demo mode must never queue a report", result is StatusSubmitResult.Sent)
        val updated = (result as StatusSubmitResult.Sent).place

        assertEquals(StatusValue.AVAILABLE, updated.liveStatus.electricity)
        assertEquals(StatusValue.UNAVAILABLE, updated.liveStatus.internet)
        assertEquals(4, updated.liveStatus.availableSeats)
        assertTrue(!updated.liveStatus.isStale)

        val contributions = repository.contributions().getOrThrow()
        assertEquals(ContributionType.STATUS, contributions.first().type)
        assertEquals("مقهى سُفرة", contributions.first().title)
        assertTrue(repository.pendingStatusCounts().isEmpty())
    }

    @Test
    fun `review updates rating count and appears in reviews`() = runTest {
        val repository = DemoWisalRepository()
        val before = repository.getPlace("demo-1").getOrThrow()

        val result = repository.submitReview(
            "demo-1",
            ReviewDraft(
                rating = 5,
                internetSpeed = 4,
                quietness = 2,
                electricityReliability = 3,
                comment = "تجربة ممتازة",
            ),
        ).getOrThrow()
        assertTrue(result is ReviewSubmitResult.Sent)
        val updated = (result as ReviewSubmitResult.Sent).place

        assertEquals(before.rating.count + 1, updated.rating.count)
        val review = repository.reviews("demo-1").getOrThrow().first()
        assertEquals("تجربة ممتازة", review.comment)
        assertEquals(5, review.rating)
        assertEquals(4, review.internetSpeed)
        assertEquals(2, review.quietness)
        assertEquals(3, review.electricityReliability)
    }

    @Test
    fun `review with an out-of-range sub-score is rejected`() = runTest {
        val repository = DemoWisalRepository()

        val result = repository.submitReview(
            "demo-1",
            ReviewDraft(
                rating = 4,
                internetSpeed = 4,
                quietness = 0,
                electricityReliability = 4,
            ),
        )

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()?.message?.contains("الهدوء") == true)
    }

    @Test
    fun `suggested place is queued for review`() = runTest {
        val repository = DemoWisalRepository()

        repository.suggestPlace(
            ps.wisal.app.core.model.PlaceDraft(
                name = "مكتبة اختبار",
                category = ps.wisal.app.core.model.PlaceCategory.LIBRARY,
                area = "الرمال",
            ),
        ).getOrThrow()

        val contributions = repository.contributions().getOrThrow()
        assertEquals(ContributionType.PLACE, contributions.first().type)
        assertEquals("pending", contributions.first().status)
    }
}
