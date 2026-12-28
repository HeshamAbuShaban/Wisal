package ps.wisal.app.ui.map

import java.util.Locale
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point
import ps.wisal.app.core.model.Place
import ps.wisal.app.core.util.LocationRules

/**
 * Pure map data for the open-source MapLibre map: style URLs, layer ids and
 * GeoJSON built from the places already loaded by the app.
 *
 * Tiles come from OpenFreeMap (no API key); data is © OpenStreetMap contributors
 * (ODbL). Attribution must stay visible on the map.
 */
object WisalMapData {
    const val STYLE_LIGHT_URL = "https://tiles.openfreemap.org/styles/positron"
    const val STYLE_DARK_URL = "https://tiles.openfreemap.org/styles/dark"
    // Optional richer base map (buildings, roads, key places). Not the default.
    const val STYLE_DETAIL_LIGHT_URL = "https://tiles.openfreemap.org/styles/liberty"
    const val STYLE_DETAIL_DARK_URL = "https://tiles.openfreemap.org/styles/dark"
    const val ATTRIBUTION_URL = "https://www.openstreetmap.org/copyright"
    // Required by OpenFreeMap/OpenMapTiles/OpenStreetMap; shown as two lines on the map.
    const val ATTRIBUTION_TEXT =
        "\u2066OpenFreeMap © OpenMapTiles\u2069\n\u2066Data from OpenStreetMap\u2069"

    // Hide MapLibre's logo watermark; our own chip shows the required
    // OpenFreeMap/OpenStreetMap attribution.
    const val SHOW_MAPLIBRE_LOGO = false

    const val SOURCE_ID = "wisal-places"
    const val LAYER_HALO = "wisal-places-halo"
    const val LAYER_BASE = "wisal-places-dots"
    const val LAYER_SELECTED = "wisal-places-selected"

    const val PROPERTY_ID = "id"
    const val PROPERTY_NAME = "name"
    const val PROPERTY_CATEGORY = "category"
    const val PROPERTY_TINT = "tint"

    // Initial camera framing the Gaza Strip (same rough bounds as the old schematic map).
    const val GAZA_CENTER_LAT = LocationRules.GAZA_CENTER_LAT
    const val GAZA_CENTER_LON = LocationRules.GAZA_CENTER_LONG
    const val GAZA_ZOOM = 9.7
    const val MIN_ZOOM = 8.0
    const val MAX_ZOOM = 16.0

    // Camera target bounds: the Gaza Strip plus a small margin. Panning stays
    // on Gaza, which also keeps the ambient tile cache limited to this area.
    const val GAZA_BOUNDS_NORTH = LocationRules.GAZA_NORTH
    const val GAZA_BOUNDS_EAST = LocationRules.GAZA_EAST
    const val GAZA_BOUNDS_SOUTH = LocationRules.GAZA_SOUTH
    const val GAZA_BOUNDS_WEST = LocationRules.GAZA_WEST

    fun styleUrl(dark: Boolean, detailed: Boolean = false): String =
        if (detailed) {
            if (dark) STYLE_DETAIL_DARK_URL else STYLE_DETAIL_LIGHT_URL
        } else {
            if (dark) STYLE_DARK_URL else STYLE_LIGHT_URL
        }

    fun tintHex(place: Place): String =
        String.format(Locale.US, "#%06X", place.category.tint and 0xFFFFFF)

    fun featureCollection(places: List<Place>): FeatureCollection {
        val features = places.mapNotNull { place ->
            val latitude = place.latitude ?: return@mapNotNull null
            val longitude = place.longitude ?: return@mapNotNull null
            Feature.fromGeometry(Point.fromLngLat(longitude, latitude)).apply {
                addStringProperty(PROPERTY_ID, place.id)
                addStringProperty(PROPERTY_NAME, place.name)
                addStringProperty(PROPERTY_CATEGORY, place.category.apiValue)
                addStringProperty(PROPERTY_TINT, tintHex(place))
            }
        }
        return FeatureCollection.fromFeatures(features)
    }

    fun placeIdFromFeature(feature: Feature?): String? =
        feature?.getStringProperty(PROPERTY_ID)?.takeIf { it.isNotBlank() }
}
