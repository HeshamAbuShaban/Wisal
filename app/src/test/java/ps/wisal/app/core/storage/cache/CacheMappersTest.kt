package ps.wisal.app.core.storage.cache

import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ps.wisal.app.core.model.Contribution
import ps.wisal.app.core.model.ContributionType
import ps.wisal.app.core.model.LiveStatus
import ps.wisal.app.core.model.Place
import ps.wisal.app.core.model.PlaceCategory
import ps.wisal.app.core.model.Rating
import ps.wisal.app.core.model.Services
import ps.wisal.app.core.model.StatusValue

class CacheMappersTest {
    private val reportedAt = Instant.parse("2026-12-15T09:30:00Z")

    private val fullPlace = Place(
        id = "place-1",
        name = "مكتبة الرمال",
        category = PlaceCategory.LIBRARY,
        area = "الرمال",
        landmark = "مقابل الصيدلية",
        details = "طابق ثانٍ، هادئ",
        latitude = 31.53,
        longitude = 34.44,
        distanceMeters = 850,
        services = Services(internet = true, electricity = true, charging = false, workspace = true),
        liveStatus = LiveStatus(
            electricity = StatusValue.AVAILABLE,
            internet = StatusValue.UNAVAILABLE,
            availableSeats = 7,
            reportedAt = reportedAt,
            isStale = false,
            confirmations = 3,
            hasConflict = true,
        ),
        rating = Rating(average = 4.4, count = 12),
        primaryPhoto = "https://example.test/p.jpg",
        isFavorite = true,
        disclaimer = "بيانات مجتمعية",
    )

    @Test
    fun `place survives a cache round trip`() {
        val restored = fullPlace.toEntity("real", reportedAt).toPlace()

        assertEquals(fullPlace, restored)
    }

    @Test
    fun `nullable place fields stay null`() {
        val sparse = Place(
            id = "place-2",
            name = "مقهى",
            category = PlaceCategory.OTHER,
            area = "",
        )

        val restored = sparse.toEntity("real").toPlace()

        assertNull(restored.landmark)
        assertNull(restored.details)
        assertNull(restored.latitude)
        assertNull(restored.longitude)
        assertNull(restored.distanceMeters)
        assertNull(restored.primaryPhoto)
        assertNull(restored.liveStatus.reportedAt)
        assertNull(restored.liveStatus.availableSeats)
        assertEquals(PlaceCategory.OTHER, restored.category)
        assertEquals(StatusValue.UNKNOWN, restored.liveStatus.electricity)
        assertTrue(restored.liveStatus.isStale)
    }

    @Test
    fun `unknown enum values fall back instead of throwing`() {
        val corrupted = fullPlace.toEntity("real", reportedAt).copy(
            category = "not_a_category",
            statusElectricity = "gone",
        )

        val restored = corrupted.toPlace()

        assertEquals(PlaceCategory.OTHER, restored.category)
        assertEquals(StatusValue.UNKNOWN, restored.liveStatus.electricity)
    }

    @Test
    fun `contribution survives a cache round trip`() {
        val contribution = Contribution(
            id = "local-1",
            type = ContributionType.STATUS,
            title = "مقهى سُفرة",
            subtitle = "كهرباء: متوفر",
            status = "approved",
            createdAt = reportedAt,
        )

        assertEquals(contribution, contribution.toEntity("real").toContribution())
    }

    @Test
    fun `favorite availability flag survives a cache round trip`() {
        val restored = fullPlace.copy(isUnavailable = true).toEntity("real", reportedAt).toPlace()

        assertTrue(restored.isUnavailable)
    }

    @Test
    fun `review survives a cache round trip`() {
        val review = ps.wisal.app.core.model.Review(
            id = "review-1",
            authorName = "ضيف وِصال",
            authorId = "demo-user",
            rating = 4,
            comment = "هادئ",
            createdAt = reportedAt,
            internetSpeed = 3,
            quietness = 5,
            electricityReliability = 4,
        )

        assertEquals(review, review.toEntity("demo-1", "demo").toReview())
    }

    @Test
    fun `contribution with unknown type and no timestamp is restored safely`() {
        val restored = Contribution(
            id = "local-2",
            type = ContributionType.PLACE,
            title = "مكان",
            createdAt = null,
        ).toEntity("real").copy(type = "legacy_type").toContribution()

        assertEquals(ContributionType.PLACE, restored.type)
        assertNull(restored.createdAt)
    }
}
