package ps.wisal.app.ui.map

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.MultiPolygon

class GazaRegionsTest {
    private val features = FeatureCollection.fromJson(GazaRegions.geojson).features().orEmpty()

    @Test
    fun `data has the five gaza governorates with matching metadata`() {
        assertEquals(5, GazaRegions.regions.size)
        assertEquals(5, features.size)
        assertEquals(
            setOf("north-gaza", "gaza", "deir-al-balah", "khan-younis", "rafah"),
            GazaRegions.regions.map { it.id }.toSet(),
        )
        assertEquals(5, features.mapNotNull { it.getStringProperty(GazaRegions.PROPERTY_ID) }.toSet().size)
        features.forEach { feature ->
            val id = feature.getStringProperty(GazaRegions.PROPERTY_ID)
            val region = GazaRegions.region(id)
            assertNotNull("missing region for $id", region)
            assertEquals(region!!.name, feature.getStringProperty(GazaRegions.PROPERTY_NAME))
            assertEquals(region.fillHex, feature.getStringProperty(GazaRegions.PROPERTY_FILL))
            assertTrue("all ids distinct", id != null)
        }
        assertEquals("رفح", GazaRegions.region("rafah")?.name)
        assertEquals(null, GazaRegions.region(null))
    }

    @Test
    fun `polygons are valid multipolygons inside the gaza bounds`() {
        features.forEach { feature ->
            val geometry = feature.geometry()
            assertTrue("expected MultiPolygon", geometry is MultiPolygon)
            val polygons = (geometry as MultiPolygon).coordinates().orEmpty()
            assertTrue("expected at least one polygon", polygons.isNotEmpty())
            polygons.forEach { polygon ->
                val ring = polygon.firstOrNull()
                assertNotNull(ring)
                assertTrue("ring needs at least 4 positions", (ring?.size ?: 0) >= 4)
                ring.orEmpty().forEach { point ->
                    assertTrue(
                        "longitude ${point.longitude()} outside Gaza",
                        point.longitude() in (WisalMapData.GAZA_BOUNDS_WEST - 0.05)..(WisalMapData.GAZA_BOUNDS_EAST + 0.05),
                    )
                    assertTrue(
                        "latitude ${point.latitude()} outside Gaza",
                        point.latitude() in (WisalMapData.GAZA_BOUNDS_SOUTH - 0.05)..(WisalMapData.GAZA_BOUNDS_NORTH + 0.05),
                    )
                }
            }
        }
    }
}
