package ps.wisal.app.data

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ps.wisal.app.core.model.ReviewDraft

class DemoReviewTest {
    private val draft = ReviewDraft(
        rating = 5,
        internetSpeed = 4,
        quietness = 3,
        electricityReliability = 2,
        comment = "تجربة جيدة",
    )

    @Test
    fun `demo review is stored in the cache and survives a restart`() = runTest {
        val cache = InMemoryPlaceCache()
        DemoWisalRepository(cache).submitReview("demo-1", draft).getOrThrow()

        val restarted = DemoWisalRepository(cache)
        val mine = restarted.reviews("demo-1").getOrThrow()
            .firstOrNull { it.comment == "تجربة جيدة" }

        assertEquals("demo-user", mine?.authorId)
        assertEquals(5, mine?.rating)
        assertEquals(4, mine?.internetSpeed)
        assertEquals(3, mine?.quietness)
        assertEquals(2, mine?.electricityReliability)
    }

    @Test
    fun `demo user can edit their own review and the average follows`() = runTest {
        val repository = DemoWisalRepository()
        val afterAdd = (repository.submitReview("demo-1", draft).getOrThrow() as ReviewSubmitResult.Sent).place
        val mine = repository.reviews("demo-1").getOrThrow().first { it.authorId == "demo-user" }

        val updated = repository.updateReview(
            placeId = "demo-1",
            reviewId = mine.id,
            review = draft.copy(rating = 1, comment = "تعديل"),
        ).getOrThrow()

        val edited = repository.reviews("demo-1").getOrThrow().first { it.id == mine.id }
        assertEquals(1, edited.rating)
        assertEquals("تعديل", edited.comment)
        assertEquals(afterAdd.rating.count, updated.rating.count)
        assertTrue(updated.rating.average < afterAdd.rating.average)
    }

    @Test
    fun `demo user can delete their own review and the count drops`() = runTest {
        val repository = DemoWisalRepository()
        val afterAdd = (repository.submitReview("demo-2", draft).getOrThrow() as ReviewSubmitResult.Sent).place
        val mine = repository.reviews("demo-2").getOrThrow().first { it.authorId == "demo-user" }

        val updated = repository.deleteReview("demo-2", mine.id).getOrThrow()

        assertEquals(afterAdd.rating.count - 1, updated.rating.count)
        assertNull(repository.reviews("demo-2").getOrThrow().firstOrNull { it.id == mine.id })
    }

    @Test
    fun `demo user cannot edit or delete a review written by someone else`() = runTest {
        val repository = DemoWisalRepository()
        val other = repository.reviews("demo-1").getOrThrow().first { it.authorId != "demo-user" }

        val edit = repository.updateReview("demo-1", other.id, draft.copy(rating = 1))
        val delete = repository.deleteReview("demo-1", other.id)

        assertTrue(edit.isFailure)
        assertTrue(delete.isFailure)
        assertEquals(other.rating, repository.reviews("demo-1").getOrThrow().first { it.id == other.id }.rating)
    }

    @Test
    fun `demo status history reflects the current place status`() = runTest {
        val repository = DemoWisalRepository()

        val history = repository.statusHistory("demo-1").getOrThrow()

        assertEquals(1, history.size)
        val entry = history.single()
        val place = repository.getPlace("demo-1").getOrThrow()
        assertEquals(place.liveStatus.electricity, entry.electricity)
        assertEquals(place.liveStatus.internet, entry.internet)
        assertEquals(place.liveStatus.reportedAt, entry.reportedAt)
    }
}
