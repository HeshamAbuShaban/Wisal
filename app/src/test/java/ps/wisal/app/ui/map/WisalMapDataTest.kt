package ps.wisal.app.ui.map

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.maplibre.geojson.Point
import ps.wisal.app.core.model.Place
import ps.wisal.app.core.model.PlaceCategory

class WisalMapDataTest {
    private fun place(
        id: String,
        latitude: Double? = 31.515,
        longitude: Double? = 34.448,
        category: PlaceCategory = PlaceCategory.LIBRARY,
    ) = Place(
        id = id,
        name = "مكان $id",
        category = category,
        area = "الرمال",
        latitude = latitude,
        longitude = longitude,
    )

    @Test
    fun `features keep only places with coordinates`() {
        val collection = WisalMapData.featureCollection(
            listOf(
                place("with-coords"),
                place("no-lat", latitude = null),
                place("no-lon", longitude = null),
            ),
        )

        val features = collection.features().orEmpty()
        assertEquals(1, features.size)
        assertEquals("with-coords", WisalMapData.placeIdFromFeature(features.first()))
    }

    @Test
    fun `feature carries id name category tint and lng lat point`() {
        val source = place("p1", category = PlaceCategory.CAFE)
        val feature = WisalMapData.featureCollection(listOf(source)).features().orEmpty().first()

        assertEquals("p1", feature.getStringProperty(WisalMapData.PROPERTY_ID))
        assertEquals(source.name, feature.getStringProperty(WisalMapData.PROPERTY_NAME))
        assertEquals("cafe", feature.getStringProperty(WisalMapData.PROPERTY_CATEGORY))
        assertEquals(WisalMapData.tintHex(source), feature.getStringProperty(WisalMapData.PROPERTY_TINT))
        assertEquals("#B5622C", WisalMapData.tintHex(source))

        val point = feature.geometry() as Point
        assertEquals(34.448, point.longitude(), 1e-6)
        assertEquals(31.515, point.latitude(), 1e-6)
    }

    @Test
    fun `style switches with dark theme and uses keyless openfreemap`() {
        assertEquals(WisalMapData.STYLE_LIGHT_URL, WisalMapData.styleUrl(dark = false))
        assertEquals(WisalMapData.STYLE_DARK_URL, WisalMapData.styleUrl(dark = true))
        assertEquals(WisalMapData.STYLE_DETAIL_LIGHT_URL, WisalMapData.styleUrl(dark = false, detailed = true))
        assertEquals(WisalMapData.STYLE_DETAIL_DARK_URL, WisalMapData.styleUrl(dark = true, detailed = true))
        assertTrue(WisalMapData.STYLE_DETAIL_LIGHT_URL.startsWith("https://tiles.openfreemap.org/"))
        assertTrue(WisalMapData.STYLE_DETAIL_LIGHT_URL != WisalMapData.STYLE_LIGHT_URL)
        assertTrue(WisalMapData.STYLE_LIGHT_URL.startsWith("https://tiles.openfreemap.org/"))
        assertTrue(WisalMapData.STYLE_DARK_URL.startsWith("https://tiles.openfreemap.org/"))
        assertTrue(WisalMapData.ATTRIBUTION_TEXT.contains("OpenStreetMap"))
        assertTrue(WisalMapData.ATTRIBUTION_TEXT.contains("OpenMapTiles"))
        assertTrue(WisalMapData.ATTRIBUTION_TEXT.contains("OpenFreeMap"))
        assertEquals("https://www.openstreetmap.org/copyright", WisalMapData.ATTRIBUTION_URL)
    }

    @Test
    fun `initial camera and zoom bounds fit the gaza strip`() {
        assertTrue(WisalMapData.GAZA_CENTER_LAT in 31.22..31.60)
        assertTrue(WisalMapData.GAZA_CENTER_LON in 34.20..34.57)
        assertTrue(WisalMapData.MIN_ZOOM <= WisalMapData.GAZA_ZOOM)
        assertTrue(WisalMapData.GAZA_ZOOM < WisalMapData.MAX_ZOOM)
        assertTrue(WisalMapData.GAZA_CENTER_LAT in WisalMapData.GAZA_BOUNDS_SOUTH..WisalMapData.GAZA_BOUNDS_NORTH)
        assertTrue(WisalMapData.GAZA_CENTER_LON in WisalMapData.GAZA_BOUNDS_WEST..WisalMapData.GAZA_BOUNDS_EAST)
        assertTrue(WisalMapData.GAZA_BOUNDS_SOUTH < WisalMapData.GAZA_BOUNDS_NORTH)
        assertTrue(WisalMapData.GAZA_BOUNDS_WEST < WisalMapData.GAZA_BOUNDS_EAST)
    }

    @Test
    fun `maplibre logo watermark is hidden in favour of the attribution chip`() {
        assertEquals(false, WisalMapData.SHOW_MAPLIBRE_LOGO)
    }

    @Test
    fun `missing feature has no place id`() {
        assertNull(WisalMapData.placeIdFromFeature(null))
    }
}
