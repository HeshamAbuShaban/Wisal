package ps.wisal.app.core.util

import java.util.Locale
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import ps.wisal.app.core.model.GazaArea
import ps.wisal.app.core.model.Place

/** A latitude/longitude pair used by the location picker and the map. */
data class GeoPoint(
    val latitude: Double,
    val longitude: Double,
) {
    val isValid: Boolean
        get() = latitude.isFinite() && longitude.isFinite() &&
            latitude in -90.0..90.0 && longitude in -180.0..180.0
}

/** An existing approved place close to a candidate point. */
data class NearbyPlace(
    val place: Place,
    val distanceMeters: Double,
)

/** A clear mismatch between the picked point and the chosen area. */
data class AreaSuggestion(
    val suggestedArea: String,
    val distanceToSuggested: Double,
    val distanceToChosen: Double,
)

/**
 * Pure rules for choosing a precise place location. The supported area is the
 * Gaza Strip; the same 100 m radius the server uses for duplicate detection is
 * shown to the user before they submit.
 */
object LocationRules {
    const val GAZA_NORTH = 31.63
    const val GAZA_EAST = 34.62
    const val GAZA_SOUTH = 31.18
    const val GAZA_WEST = 34.16
    const val GAZA_CENTER_LAT = 31.41
    const val GAZA_CENTER_LONG = 34.37

    /**
     * Extra room the camera may drift outside the supported area before it
     * eases back. It keeps the edge soft instead of a hard wall.
     */
    const val PAN_MARGIN_DEGREES = 0.10

    /** Same radius the server uses to flag a nearby duplicate suggestion. */
    const val DUPLICATE_RADIUS_METERS = 100.0

    /** A point this close to the chosen area center stays in that area. */
    const val AREA_NEAR_RADIUS_METERS = 2500.0

    /** Another area must be clearly closer before a switch is suggested. */
    const val AREA_SWITCH_MARGIN_METERS = 500.0

    val gazaCenter: GeoPoint = GeoPoint(GAZA_CENTER_LAT, GAZA_CENTER_LONG)

    fun isInsideGaza(point: GeoPoint): Boolean =
        point.isValid &&
            point.latitude in GAZA_SOUTH..GAZA_NORTH &&
            point.longitude in GAZA_WEST..GAZA_EAST

    fun clampToGaza(point: GeoPoint): GeoPoint = GeoPoint(
        latitude = point.latitude.coerceIn(GAZA_SOUTH, GAZA_NORTH),
        longitude = point.longitude.coerceIn(GAZA_WEST, GAZA_EAST),
    )

    /** Center point of a named area, falling back to the middle of Gaza. */
    fun areaCenter(area: GazaArea?): GeoPoint {
        if (area == null) return gazaCenter
        val point = GeoPoint(area.latitude, area.longitude)
        return if (point.isValid) clampToGaza(point) else gazaCenter
    }

    /** Where the picker opens: the saved point, else the area center. */
    fun defaultPickerPoint(latitude: Double?, longitude: Double?, area: GazaArea?): GeoPoint {
        val picked = if (latitude != null && longitude != null) GeoPoint(latitude, longitude) else null
        return when {
            picked != null && picked.isValid -> clampToGaza(picked)
            else -> areaCenter(area)
        }
    }

    /** Great-circle distance in meters. */
    fun distanceMeters(a: GeoPoint, b: GeoPoint): Double {
        if (!a.isValid || !b.isValid) return Double.MAX_VALUE
        val lat1 = Math.toRadians(a.latitude)
        val lat2 = Math.toRadians(b.latitude)
        val dLat = lat2 - lat1
        val dLon = Math.toRadians(b.longitude - a.longitude)
        val h = sin(dLat / 2).pow(2) + cos(lat1) * cos(lat2) * sin(dLon / 2).pow(2)
        return 2 * 6_371_000.0 * asin(min(1.0, sqrt(h)))
    }

    /** Approved places within [radiusMeters] of a candidate point, nearest first. */
    fun placesNear(
        point: GeoPoint,
        places: List<Place>,
        radiusMeters: Double = DUPLICATE_RADIUS_METERS,
    ): List<NearbyPlace> =
        places.mapNotNull { place ->
            val latitude = place.latitude ?: return@mapNotNull null
            val longitude = place.longitude ?: return@mapNotNull null
            val distance = distanceMeters(point, GeoPoint(latitude, longitude))
            if (distance <= radiusMeters) NearbyPlace(place, distance) else null
        }.sortedBy { it.distanceMeters }

    fun nearestPlace(
        point: GeoPoint,
        places: List<Place>,
        radiusMeters: Double = DUPLICATE_RADIUS_METERS,
    ): NearbyPlace? = placesNear(point, places, radiusMeters).firstOrNull()

    /**
     * Returns a suggestion when the point is far from the chosen area center and
     * clearly closer to another area. Small moves between neighbouring areas do
     * not trigger it, and the chosen area stays the user's unless they accept.
     */
    fun suggestArea(
        point: GeoPoint,
        chosenAreaName: String,
        areas: List<GazaArea>,
    ): AreaSuggestion? {
        if (!isInsideGaza(point)) return null
        val chosen = areas.firstOrNull { it.name == chosenAreaName } ?: return null
        val chosenPoint = GeoPoint(chosen.latitude, chosen.longitude)
        if (!chosenPoint.isValid) return null
        val chosenDistance = distanceMeters(point, chosenPoint)
        if (chosenDistance <= AREA_NEAR_RADIUS_METERS) return null
        val nearest = areas
            .filter { it.name.isNotBlank() && it.name != chosenAreaName }
            .map { it to GeoPoint(it.latitude, it.longitude) }
            .filter { (_, center) -> center.isValid }
            .map { (area, center) -> area to distanceMeters(point, center) }
            .minByOrNull { (_, distance) -> distance }
            ?: return null
        return if (nearest.second < chosenDistance - AREA_SWITCH_MARGIN_METERS) {
            AreaSuggestion(nearest.first.name, nearest.second, chosenDistance)
        } else {
            null
        }
    }

    fun distanceText(meters: Double): String = when {
        meters < 1.0 -> "أقل من متر"
        meters < 1000.0 -> "${max(1, meters.roundToInt())} م"
        else -> String.format(Locale.US, "%.1f كم", meters / 1000.0)
    }

    fun nearbyMessage(nearby: NearbyPlace): String =
        "يبعد ${distanceText(nearby.distanceMeters)} عن «${nearby.place.name.ifBlank { "مكان قريب" }}»"

    /**
     * Latitude then longitude, wrapped in an LTR isolate so the pair does not
     * flip order inside the Arabic layout.
     */
    fun formatCoordinates(point: GeoPoint): String =
        String.format(Locale.US, "\u2066%.4f، %.4f\u2069", point.latitude, point.longitude)

    /**
     * A closed ring around [center] as [longitude, latitude] pairs. Drawn on
     * the picker map to show the 100 m duplicate-check radius.
     */
    fun circleRing(
        center: GeoPoint,
        radiusMeters: Double = DUPLICATE_RADIUS_METERS,
        segments: Int = 48,
    ): List<Pair<Double, Double>> {
        val count = max(8, segments)
        val latDelta = radiusMeters / 111_320.0
        val lngDelta = radiusMeters / (111_320.0 * cos(Math.toRadians(center.latitude)).coerceAtLeast(0.2))
        return (0..count).map { index ->
            val angle = 2 * Math.PI * index / count
            (center.longitude + lngDelta * cos(angle)) to (center.latitude + latDelta * sin(angle))
        }
    }
}
