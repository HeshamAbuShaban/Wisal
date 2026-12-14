package ps.wisal.app.core.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ps.wisal.app.core.model.PlaceCategory
import ps.wisal.app.core.model.StatusValue
import ps.wisal.app.core.network.dto.AddressDto
import ps.wisal.app.core.network.dto.LiveStatusDto
import ps.wisal.app.core.network.dto.LocationDto
import ps.wisal.app.core.network.dto.PlaceDto
import ps.wisal.app.core.network.dto.ServicesDto

class MappersTest {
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
}
