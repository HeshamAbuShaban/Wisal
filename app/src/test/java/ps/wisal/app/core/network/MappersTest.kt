package ps.wisal.app.core.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ps.wisal.app.core.model.PlaceCategory
import ps.wisal.app.core.model.PlaceDraft
import ps.wisal.app.core.model.StatusValue
import ps.wisal.app.core.network.dto.AddressDto
import ps.wisal.app.core.network.dto.LiveStatusDto
import ps.wisal.app.core.network.dto.LocationDto
import ps.wisal.app.core.network.dto.PlaceDto
import ps.wisal.app.core.network.dto.PlaceSummaryDto
import ps.wisal.app.core.network.dto.ReviewDto
import ps.wisal.app.core.network.dto.StatusReportDto
import ps.wisal.app.core.network.dto.ServicesDto

class MappersTest {
    @Test
    fun `suggest place request keeps the chosen coordinates`() {
        val draft = PlaceDraft(
            name = "مكتبة",
            category = PlaceCategory.LIBRARY,
            area = "الزيتون",
            latitude = 31.5012,
            longitude = 34.4567,
        )
        val request = draft.toRequest()
        assertEquals(listOf(34.4567, 31.5012), request.location.coordinates)
        assertEquals("الزيتون", request.address.area)
    }

    @Test
    fun `suggest place request falls back to gaza centre without a point`() {
        val draft = PlaceDraft(
            name = "مكتبة",
            category = PlaceCategory.LIBRARY,
            area = "الرمال",
        )
        val request = draft.toRequest()
        assertEquals(listOf(34.45, 31.50), request.location.coordinates)
    }

    @Test
    fun `place mapper reads longitude then latitude`() {
        val place = PlaceDto(
            id = "p1",
            name = "مكتبة",
            category = "library",
            location = LocationDto(
                type = "Point",
                coordinates = listOf(34.45, 31.50),
            ),
            address = AddressDto(area = "الرمال", landmark = "قرب السرايا"),
        ).toDomain()

        assertEquals("p1", place.id)
        assertEquals(PlaceCategory.LIBRARY, place.category)
        assertEquals(34.45, place.longitude!!, 0.0001)
        assertEquals(31.50, place.latitude!!, 0.0001)
        assertEquals("الرمال · قرب السرايا", place.locationLabel)
        assertTrue(place.disclaimer!!.isNotBlank())
    }

    @Test
    fun `place mapper tolerates incomplete payloads`() {
        val place = PlaceDto(id = null, name = null, category = null).toDomain()

        assertEquals("", place.id)
        assertEquals("مكان بدون اسم", place.name)
        assertEquals(PlaceCategory.OTHER, place.category)
        assertEquals("غزة", place.area)
        assertNull(place.latitude)
        assertTrue(!place.hasCoordinates)
    }

    @Test
    fun `live status mapper falls back to unknown and stale`() {
        val status = LiveStatusDto().toDomain()

        assertEquals(StatusValue.UNKNOWN, status.electricity)
        assertEquals(StatusValue.UNKNOWN, status.internet)
        assertTrue(status.isStale)
        assertNull(status.reportedAt)
    }

    @Test
    fun `services mapper treats null as unavailable`() {
        val services = ServicesDto(internet = true, electricity = null).toDomain()

        assertTrue(services.internet)
        assertTrue(!services.electricity)
        assertTrue(!services.charging)
    }

    @Test
    fun `invalid timestamp does not crash mapping`() {
        val status = LiveStatusDto(reportedAt = "not-a-date").toDomain()
        assertNull(status.reportedAt)
    }

    @Test
    fun `review contribution maps title from place and keeps moderation`() {
        val item = ReviewDto(
            id = "r1",
            placeId = "p1",
            rating = 4,
            comment = "هادئ",
            moderationStatus = "hidden",
            place = PlaceSummaryDto(id = "p1", name = "مكتبة دار الكلمة"),
        ).toContribution()

        assertEquals("مكتبة دار الكلمة", item.title)
        assertEquals("hidden", item.status)
        assertTrue(item.subtitle.orEmpty().contains("4"))
    }

    @Test
    fun `review contribution falls back to cached place name`() {
        val item = ReviewDto(id = "r2", placeId = "p9", rating = 5, comment = null)
            .toContribution("مكتبة الجامعة")

        assertEquals("مكتبة الجامعة", item.title)
    }

    @Test
    fun `status and place contributions keep rejection reason in subtitle`() {
        val report = StatusReportDto(
            id = "s1",
            place = PlaceSummaryDto(name = "مكان"),
            electricity = "available",
            internet = "unavailable",
            moderationStatus = "rejected",
            rejectionReason = "خبر قديم",
        ).toContribution()
        val place = PlaceDto(
            id = "p1",
            name = "مكان مقترح",
            category = "library",
            moderationStatus = "rejected",
            rejectionReason = "مكرر",
        ).toContribution()

        assertEquals("rejected", report.status)
        assertTrue(report.subtitle.orEmpty().contains("سبب الرفض: خبر قديم"))
        assertTrue(place.subtitle.orEmpty().contains("سبب الرفض: مكرر"))
    }
}
