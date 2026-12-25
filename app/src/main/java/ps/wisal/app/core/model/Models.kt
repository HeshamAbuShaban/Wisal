package ps.wisal.app.core.model

import java.time.Duration
import java.time.Instant
import java.util.Locale

enum class PlaceCategory(
    val apiValue: String,
    val label: String,
    val shortLabel: String,
    val tint: Long,
) {
    CAFE("cafe", "مقهى", "م", 0xFFB5622C),
    COWORKING("coworking", "مساحة عمل", "ع", 0xFF0D5C4F),
    COMMUNITY_CENTER("community_center", "مركز مجتمعي", "ج", 0xFF2F628C),
    LIBRARY("library", "مكتبة", "ك", 0xFF6B5A8E),
    MOSQUE("mosque", "مسجد", "د", 0xFF2F6B4F),
    SCHOOL("school", "مدرسة", "س", 0xFF9A6A1C),
    UNIVERSITY("university", "جامعة", "ج", 0xFF3D5A80),
    TRAINING_CENTER("training_center", "مركز تدريب", "ت", 0xFF8A4B5C),
    OTHER("other", "أخرى", "أ", 0xFF5F6B66);

    companion object {
        fun fromApi(value: String?): PlaceCategory =
            entries.firstOrNull { it.apiValue.equals(value, ignoreCase = true) } ?: OTHER
    }
}

enum class Service(val apiKey: String, val label: String) {
    INTERNET("internet", "إنترنت"),
    ELECTRICITY("electricity", "كهرباء"),
    CHARGING("charging", "شحن"),
    WORKSPACE("workspace", "مساحة عمل");

    companion object {
        fun fromApi(value: String?): Service? =
            entries.firstOrNull { it.apiKey.equals(value, ignoreCase = true) }
    }
}

enum class StatusValue(val apiValue: String, val label: String) {
    AVAILABLE("available", "متوفر"),
    UNAVAILABLE("unavailable", "غير متوفر"),
    UNKNOWN("unknown", "غير معروف");

    companion object {
        fun fromApi(value: String?): StatusValue =
            entries.firstOrNull { it.apiValue.equals(value, ignoreCase = true) } ?: UNKNOWN
    }
}

data class Services(
    val internet: Boolean = false,
    val electricity: Boolean = false,
    val charging: Boolean = false,
    val workspace: Boolean = false,
) {
    fun has(service: Service): Boolean = when (service) {
        Service.INTERNET -> internet
        Service.ELECTRICITY -> electricity
        Service.CHARGING -> charging
        Service.WORKSPACE -> workspace
    }

    val enabled: List<Service>
        get() = Service.entries.filter(::has)
}

data class LiveStatus(
    val electricity: StatusValue = StatusValue.UNKNOWN,
    val internet: StatusValue = StatusValue.UNKNOWN,
    val availableSeats: Int? = null,
    val reportedAt: Instant? = null,
    val isStale: Boolean = true,
    val confirmations: Int = 0,
    val hasConflict: Boolean = false,
) {
    fun isEffectivelyStale(
        now: Instant = Instant.now(),
        maxAge: Duration = Duration.ofMinutes(90),
    ): Boolean {
        if (isStale) return true
        val reported = reportedAt ?: return true
        return Duration.between(reported, now) > maxAge
    }
}

data class Rating(
    val average: Double = 0.0,
    val count: Int = 0,
) {
    val hasRatings: Boolean get() = count > 0
}

data class Place(
    val id: String,
    val name: String,
    val category: PlaceCategory,
    val area: String,
    val landmark: String? = null,
    val details: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val distanceMeters: Int? = null,
    val services: Services = Services(),
    val liveStatus: LiveStatus = LiveStatus(),
    val rating: Rating = Rating(),
    val primaryPhoto: String? = null,
    val isFavorite: Boolean = false,
    val isUnavailable: Boolean = false,
    val disclaimer: String? = null,
) {
    val hasCoordinates: Boolean
        get() = latitude != null && longitude != null

    val locationLabel: String
        get() = listOfNotNull(area.takeIf { it.isNotBlank() }, landmark?.takeIf { it.isNotBlank() })
            .joinToString(" · ")

    val distanceLabel: String?
        get() = when (val meters = distanceMeters) {
            null -> null
            in 0..999 -> "$meters م"
            else -> String.format(Locale.US, "%.1f كم", meters / 1000.0)
        }

    fun withFavorite(value: Boolean): Place = copy(isFavorite = value)

    fun withLiveStatus(value: LiveStatus): Place = copy(liveStatus = value)
}

data class Review(
    val id: String,
    val authorName: String,
    val authorId: String? = null,
    val rating: Int,
    val comment: String? = null,
    val createdAt: Instant? = null,
    val internetSpeed: Int? = null,
    val quietness: Int? = null,
    val electricityReliability: Int? = null,
)

/**
 * One entry of a place's public status history as returned by
 * `GET places/{id}/status-reports`. [isConfirmation] marks a one-tap
 * confirmation of the previous status; [isExpired] marks a report whose
 * validity window has passed.
 */
data class StatusHistoryEntry(
    val id: String,
    val electricity: StatusValue = StatusValue.UNKNOWN,
    val internet: StatusValue = StatusValue.UNKNOWN,
    val availableSeats: Int? = null,
    val note: String? = null,
    val reportedAt: Instant? = null,
    val isConfirmation: Boolean = false,
    val isExpired: Boolean = false,
    val reporterName: String? = null,
)

data class UserStats(
    val placesAdded: Int = 0,
    val statusReportsCount: Int = 0,
    val reviewsCount: Int = 0,
    val favoritesCount: Int = 0,
)

data class User(
    val id: String,
    val displayName: String,
    val role: String = "user",
    val email: String? = null,
    val phone: String? = null,
    val reputationScore: Int = 0,
    val avatarUrl: String? = null,
    val stats: UserStats = UserStats(),
) {
    val roleLabel: String
        get() = when (role.lowercase(Locale.US)) {
            "admin" -> "مدير"
            "moderator" -> "مشرف"
            "demo" -> "ضيف تجريبي"
            else -> "مستخدم"
        }

    val initial: String
        get() = displayName.trim().firstOrNull()?.toString() ?: "و"
}

enum class ContributionType(val label: String) {
    PLACE("مكان مقترح"),
    STATUS("تحديث حالة"),
    REVIEW("تقييم"),
}

data class Contribution(
    val id: String,
    val type: ContributionType,
    val title: String,
    val subtitle: String? = null,
    val status: String? = null,
    val createdAt: Instant? = null,
)

/** Moderation state of a contribution, as shown in «حسابي». */
enum class ContributionStatus(val label: String) {
    PENDING("قيد المراجعة"),
    APPROVED("منشور"),
    REJECTED("مرفوض"),
    HIDDEN("مخفي"),
}

/**
 * Maps the moderation string the server returns (places use `moderationStatus`,
 * status reports use `status`, admins can set `hidden`) to one of four states.
 * The live API leaves the field out for some rows, so the type decides the
 * honest default: a place with no state is still under review; a status report
 * or a review goes live the moment it is accepted. Returns null only for a
 * value the client does not recognise.
 */
fun contributionStatusOf(type: ContributionType, raw: String?): ContributionStatus? {
    val value = raw?.trim()?.lowercase().orEmpty()
    if (value.isEmpty()) {
        return when (type) {
            ContributionType.PLACE -> ContributionStatus.PENDING
            ContributionType.STATUS, ContributionType.REVIEW -> ContributionStatus.APPROVED
        }
    }
    return when (value) {
        "pending", "pending_review", "pendingreview", "in_review", "under_review", "review", "awaiting_review", "queued" ->
            ContributionStatus.PENDING
        "approved", "published", "active", "visible", "live", "ok" ->
            ContributionStatus.APPROVED
        "rejected", "refused", "declined", "denied" ->
            ContributionStatus.REJECTED
        "hidden", "removed", "deleted", "blocked" ->
            ContributionStatus.HIDDEN
        else -> null
    }
}

data class Health(
    val status: String,
    val database: String,
    val version: String = "",
) {
    val isHealthy: Boolean
        get() = status == "ok" && database == "connected"

    /** True when the app could not reach the server at all, as opposed to a
     *  server that answered in a degraded state. */
    val isUnreachable: Boolean
        get() = status == "unreachable"

    val label: String
        get() = when {
            isHealthy -> "متصل"
            isUnreachable -> "تعذّر الاتصال"
            else -> "وضع محدود"
        }
}

data class GazaArea(
    val name: String,
    val latitude: Double,
    val longitude: Double,
)

data class PlaceDraft(
    val name: String,
    val category: PlaceCategory,
    val area: String,
    val landmark: String? = null,
    val details: String? = null,
    val services: Services = Services(),
    val latitude: Double? = null,
    val longitude: Double? = null,
)

/**
 * A review a user wrote that could not be sent because the network was
 * unavailable. Owner-scoped like the status queue: it is only sent while the
 * account that wrote it is signed in.
 */
data class PendingReview(
    val id: Long = 0,
    val ownerUserId: String,
    val placeId: String,
    val rating: Int,
    val internetSpeed: Int,
    val quietness: Int,
    val electricityReliability: Int,
    val comment: String?,
    val createdAtMillis: Long,
)

data class PlaceFilters(
    val query: String = "",
    val category: PlaceCategory? = null,
    val area: String? = null,
    val services: Set<Service> = emptySet(),
    val availableNow: Boolean = false,
) {
    val activeCount: Int
        get() = listOfNotNull(category, area).size +
            services.size +
            if (availableNow) 1 else 0

    val isEmpty: Boolean
        get() = query.isBlank() &&
            category == null &&
            area == null &&
            services.isEmpty() &&
            !availableNow
}

fun normalizeArabic(text: String): String {
    val diacritics = Regex("[\\u064B-\\u065F\\u0670\\u06D6-\\u06ED]")
    return text.trim()
        .replace(diacritics, "")
        .replace('أ', 'ا')
        .replace('إ', 'ا')
        .replace('آ', 'ا')
        .replace('ة', 'ه')
        .replace('ى', 'ي')
        .replace('ؤ', 'و')
        .replace('ئ', 'ي')
        .lowercase(Locale.forLanguageTag("ar"))
}

fun Place.matchesQuery(query: String): Boolean {
    val needle = normalizeArabic(query)
    if (needle.isBlank()) return true
    val haystack = listOfNotNull(
        name,
        area,
        landmark,
        details,
        category.label,
    ).joinToString(" ") { normalizeArabic(it) }
    return haystack.contains(needle)
}

fun List<Place>.applyFilters(
    filters: PlaceFilters,
    now: Instant = Instant.now(),
): List<Place> {
    return asSequence()
        .filter { it.matchesQuery(filters.query) }
        .filter { filters.category == null || it.category == filters.category }
        .filter { filters.area == null || it.area == filters.area }
        .filter { place -> filters.services.all { place.services.has(it) } }
        .filter { place ->
            if (!filters.availableNow) return@filter true
            if (place.liveStatus.isEffectivelyStale(now)) return@filter false

            val relevant = if (filters.services.isEmpty()) {
                listOf(Service.ELECTRICITY, Service.INTERNET)
            } else {
                filters.services.toList()
            }
            relevant.all { service ->
                when (service) {
                    Service.INTERNET -> place.liveStatus.internet == StatusValue.AVAILABLE
                    Service.ELECTRICITY -> place.liveStatus.electricity == StatusValue.AVAILABLE
                    Service.CHARGING -> place.services.charging
                    Service.WORKSPACE -> place.services.workspace
                }
            }
        }
        .toList()
}
