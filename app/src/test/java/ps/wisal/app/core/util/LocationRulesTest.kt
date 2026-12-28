package ps.wisal.app.core.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ps.wisal.app.core.model.GazaArea
import ps.wisal.app.core.model.Place
import ps.wisal.app.core.model.PlaceCategory

class LocationRulesTest {
    private fun place(id: String, name: String, latitude: Double?, longitude: Double?): Place =
        Place(
            id = id,
            name = name,
            category = PlaceCategory.LIBRARY,
            area = "الرمال",
            latitude = latitude,
            longitude = longitude,
        )

    @Test
    fun `gaza bounds include the strip and reject points outside`() {
        assertTrue(LocationRules.isInsideGaza(GeoPoint(31.515, 34.448)))
        assertFalse(LocationRules.isInsideGaza(GeoPoint(32.08, 34.78)))
        assertFalse(LocationRules.isInsideGaza(GeoPoint(31.0, 34.0)))
    }

    @Test
    fun `clamp brings an outside point to the nearest edge`() {
        val clamped = LocationRules.clampToGaza(GeoPoint(32.2, 33.9))
        assertEquals(LocationRules.GAZA_NORTH, clamped.latitude, 0.0001)
        assertEquals(LocationRules.GAZA_WEST, clamped.longitude, 0.0001)
        val inside = GeoPoint(31.5, 34.45)
        assertEquals(inside, LocationRules.clampToGaza(inside))
    }

    @Test
    fun `distance uses meters and matches a known offset`() {
        val a = GeoPoint(31.5000, 34.4500)
        val b = GeoPoint(31.5009, 34.4500) // about 100 m north
        val distance = LocationRules.distanceMeters(a, b)
        assertTrue("distance was $distance", distance in 95.0..105.0)
        assertEquals(0.0, LocationRules.distanceMeters(a, a), 0.001)
    }

    @Test
    fun `nearest placed within 100 meters is flagged and sorted`() {
        val point = GeoPoint(31.5000, 34.4500)
        val inside = place("a", "مكتبة النور", 31.5005, 34.4500) // about 55 m
        val closer = place("b", "مقهى قريب", 31.5001, 34.4500) // about 11 m
        val far = place("c", "مكان بعيد", 31.5100, 34.4500) // about 1.1 km
        val noCoords = place("d", "بلا إحداثيات", null, null)

        val near = LocationRules.placesNear(point, listOf(far, inside, closer, noCoords))
        assertEquals(listOf("b", "a"), near.map { it.place.id })

        val nearest = LocationRules.nearestPlace(point, listOf(far, inside))
        assertNotNull(nearest)
        assertEquals("a", nearest!!.place.id)
        assertNull(LocationRules.nearestPlace(point, listOf(far)))
    }

    @Test
    fun `nearby message and coordinates read in arabic`() {
        val nearby = NearbyPlace(place("a", "مكتبة النور", 31.5004, 34.4500), 44.6)
        assertTrue(LocationRules.nearbyMessage(nearby).contains("45 م"))
        assertTrue(LocationRules.nearbyMessage(nearby).contains("مكتبة النور"))
        assertEquals("أقل من متر", LocationRules.distanceText(0.4))
        assertEquals("45 م", LocationRules.distanceText(44.6))
        assertEquals("1.2 كم", LocationRules.distanceText(1210.0))
        assertEquals("\u206631.5150، 34.4480\u2069", LocationRules.formatCoordinates(GeoPoint(31.515, 34.448)))
    }

    @Test
    fun `picker opens on the saved point else the area center else gaza center`() {
        val area = GazaArea("الرمال", 31.515, 34.448)
        assertEquals(GeoPoint(31.52, 34.44), LocationRules.defaultPickerPoint(31.52, 34.44, area))
        assertEquals(
            GeoPoint(31.515, 34.448),
            LocationRules.defaultPickerPoint(null, null, area),
        )
        assertEquals(LocationRules.gazaCenter, LocationRules.defaultPickerPoint(null, null, null))
    }

    @Test
    fun `circle ring is closed and about 100 meters from the center`() {
        val center = GeoPoint(31.5, 34.45)
        val ring = LocationRules.circleRing(center)
        assertTrue(ring.size >= 9)
        assertEquals(ring.first(), ring.last())
        for ((lng, lat) in ring) {
            val distance = LocationRules.distanceMeters(center, GeoPoint(lat, lng))
            assertTrue("ring point was $distance m away", distance in 85.0..115.0)
        }
    }

    @Test
    fun `area suggestion fires only when another area is clearly closer`() {
        val areas = listOf(
            GazaArea("الرمال", 31.515, 34.448),
            GazaArea("النصر", 31.520, 34.440),
            GazaArea("خان يونس", 31.340, 34.300),
        )
        // In Khan Yunis while the user chose الرمال.
        val far = LocationRules.suggestArea(GeoPoint(31.342, 34.302), "الرمال", areas)
        assertNotNull(far)
        assertEquals("خان يونس", far!!.suggestedArea)

        // Near الرمال: no nag, even if a neighbouring centre is a bit closer.
        assertNull(LocationRules.suggestArea(GeoPoint(31.517, 34.445), "الرمال", areas))
        assertNull(LocationRules.suggestArea(GeoPoint(31.519, 34.441), "الرمال", areas))

        // Choose the matching area: nothing to suggest.
        assertNull(LocationRules.suggestArea(GeoPoint(31.342, 34.302), "خان يونس", areas))
        // Outside Gaza: handled by the bounds message instead.
        assertNull(LocationRules.suggestArea(GeoPoint(32.08, 34.78), "الرمال", areas))
        // Unknown chosen area: stay quiet.
        assertNull(LocationRules.suggestArea(GeoPoint(31.342, 34.302), "غير معروفة", areas))
    }

    @Test
    fun `invalid coordinates are never used`() {
        assertFalse(GeoPoint(Double.NaN, 34.45).isValid)
        assertFalse(GeoPoint(31.5, 200.0).isValid)
        assertEquals(Double.MAX_VALUE, LocationRules.distanceMeters(GeoPoint(31.5, 34.45), GeoPoint(31.5, 999.0)), 0.0)
    }
}
