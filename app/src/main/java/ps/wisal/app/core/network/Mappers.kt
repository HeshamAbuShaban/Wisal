package ps.wisal.app.core.network

import ps.wisal.app.core.model.Contribution
import ps.wisal.app.core.model.ContributionType
import ps.wisal.app.core.model.LiveStatus
import ps.wisal.app.core.model.Place
import ps.wisal.app.core.model.PlaceCategory
import ps.wisal.app.core.model.PlaceDraft
import ps.wisal.app.core.model.Rating
import ps.wisal.app.core.model.Review
import ps.wisal.app.core.model.Services
import ps.wisal.app.core.model.StatusHistoryEntry
import ps.wisal.app.core.model.StatusValue
import ps.wisal.app.core.model.User
import ps.wisal.app.core.model.UserStats
import ps.wisal.app.core.network.dto.AddressDto
import ps.wisal.app.core.network.dto.LiveStatusDto
import ps.wisal.app.core.network.dto.LocationDto
import ps.wisal.app.core.network.dto.PlaceDto
import ps.wisal.app.core.network.dto.RatingDto
import ps.wisal.app.core.network.dto.ReviewDto
import ps.wisal.app.core.network.dto.ServicesDto
import ps.wisal.app.core.network.dto.StatsDto
import ps.wisal.app.core.network.dto.StatusReportDto
import ps.wisal.app.core.network.dto.SuggestPlaceRequest
import ps.wisal.app.core.network.dto.UserDto
import java.time.Instant

private const val DEFAULT_DISCLAIMER =
    "بيانات الحالة مجتمعية وإرشادية وقد تتغير، ولا تمثل ضماناً لتوفر الخدمة."

fun parseInstantOrNull(value: String?): Instant? =
    value?.takeIf { it.isNotBlank() }?.let { runCatching { Instant.parse(it) }.getOrNull() }

fun PlaceDto.toDomain(
    isFavorite: Boolean = false,
    isUnavailable: Boolean = false,
): Place {
    val coordinates = location?.coordinates
    val longitude = coordinates?.getOrNull(0)
    val latitude = coordinates?.getOrNull(1)

    return Place(
        id = id.orEmpty(),
        name = name?.takeIf { it.isNotBlank() } ?: "مكان بدون اسم",
        category = PlaceCategory.fromApi(category),
        area = address?.area?.takeIf { it.isNotBlank() } ?: "غزة",
        landmark = address?.landmark?.takeIf { it.isNotBlank() },
        details = address?.details?.takeIf { it.isNotBlank() },
        latitude = latitude,
        longitude = longitude,
        distanceMeters = distanceMeters,
        services = services?.toDomain() ?: Services(),
        liveStatus = liveStatus?.toDomain() ?: LiveStatus(),
        rating = rating?.toDomain() ?: Rating(),
        primaryPhoto = primaryPhoto?.takeIf { it.isNotBlank() },
        isFavorite = isFavorite,
        isUnavailable = isUnavailable,
        disclaimer = disclaimer?.takeIf { it.isNotBlank() } ?: DEFAULT_DISCLAIMER,
    )
}

fun LiveStatusDto.toDomain(): LiveStatus = LiveStatus(
    electricity = StatusValue.fromApi(electricity),
    internet = StatusValue.fromApi(internet),
    availableSeats = availableSeats,
    reportedAt = parseInstantOrNull(reportedAt),
    isStale = isStale ?: true,
    confirmations = confirmations ?: 0,
    hasConflict = hasConflict ?: false,
)

fun ServicesDto.toDomain(): Services = Services(
    internet = internet == true,
    electricity = electricity == true,
    charging = charging == true,
    workspace = workspace == true,
)

fun RatingDto.toDomain(): Rating = Rating(
    average = average ?: 0.0,
    count = count ?: 0,
)

fun StatsDto.toDomain(): UserStats = UserStats(
    placesAdded = placesAdded ?: 0,
    statusReportsCount = statusReportsCount ?: 0,
    reviewsCount = reviewsCount ?: 0,
    favoritesCount = favoritesCount ?: 0,
)

fun UserDto.toDomain(stats: StatsDto? = null): User = User(
    id = id.orEmpty(),
    displayName = displayName?.takeIf { it.isNotBlank() } ?: "مستخدم وِصال",
    role = role ?: "user",
    email = email?.takeIf { it.isNotBlank() },
    phone = phone?.takeIf { it.isNotBlank() },
    reputationScore = reputationScore ?: 0,
    avatarUrl = (avatarUrl ?: avatar)?.takeIf { it.isNotBlank() },
    stats = stats?.toDomain() ?: UserStats(),
)

fun ReviewDto.toDomain(): Review {
    val writer = author ?: user
    return Review(
        id = id.orEmpty(),
        authorName = writer?.displayName?.takeIf { it.isNotBlank() } ?: "مستخدم وِصال",
        authorId = writer?.id?.takeIf { it.isNotBlank() },
        rating = rating ?: 0,
        comment = comment?.takeIf { it.isNotBlank() },
        createdAt = parseInstantOrNull(createdAt),
        internetSpeed = internetSpeed,
        quietness = quietness,
        electricityReliability = electricityReliability,
    )
}

fun StatusReportDto.toHistoryEntry(): StatusHistoryEntry {
    val writer = reporter ?: user
    return StatusHistoryEntry(
        id = id.orEmpty(),
        electricity = StatusValue.fromApi(electricity),
        internet = StatusValue.fromApi(internet),
        availableSeats = availableSeats,
        note = note?.takeIf { it.isNotBlank() },
        reportedAt = parseInstantOrNull(reportedAt) ?: parseInstantOrNull(createdAt),
        isConfirmation = isConfirmation == true,
        isExpired = isExpired == true,
        reporterName = writer?.displayName?.takeIf { it.isNotBlank() },
    )
}

fun StatusReportDto.toContribution(): Contribution {
    val electricityLabel = StatusValue.fromApi(electricity).label
    val internetLabel = StatusValue.fromApi(internet).label
    val reason = rejectionReason?.takeIf { it.isNotBlank() }
    return Contribution(
        id = id.orEmpty(),
        type = ContributionType.STATUS,
        title = place?.name?.takeIf { it.isNotBlank() }
            ?: note?.take(60)?.takeIf { it.isNotBlank() }
            ?: "تحديث حالة مكان",
        subtitle = listOfNotNull(
            "كهرباء: $electricityLabel · إنترنت: $internetLabel",
            reason?.let { "سبب الرفض: $it" },
        ).joinToString(" · "),
        status = moderationStatus?.takeIf { it.isNotBlank() } ?: status,
        createdAt = parseInstantOrNull(createdAt),
    )
}

fun PlaceDto.toContribution(): Contribution = Contribution(
    id = id.orEmpty(),
    type = ContributionType.PLACE,
    title = name?.takeIf { it.isNotBlank() } ?: "مكان مقترح",
    subtitle = listOfNotNull(
        address?.area?.takeIf { it.isNotBlank() },
        PlaceCategory.fromApi(category).label,
        rejectionReason?.takeIf { it.isNotBlank() }?.let { "سبب الرفض: $it" },
    ).joinToString(" · "),
    status = moderationStatus,
    createdAt = parseInstantOrNull(createdAt),
)

fun ReviewDto.toContribution(placeName: String? = null): Contribution = Contribution(
    id = id.orEmpty(),
    type = ContributionType.REVIEW,
    title = place?.name?.takeIf { it.isNotBlank() }
        ?: placeName?.takeIf { it.isNotBlank() }
        ?: "تقييم مكان",
    subtitle = listOfNotNull(
        rating?.let { "تقييم $it من 5" },
        comment?.trim()?.takeIf { it.isNotBlank() }?.take(60),
    ).joinToString(" · ").takeIf { it.isNotBlank() },
    status = moderationStatus,
    createdAt = parseInstantOrNull(createdAt),
)

fun PlaceDraft.toRequest(): SuggestPlaceRequest = SuggestPlaceRequest(
    name = name,
    description = details,
    category = category.apiValue,
    location = LocationDto(
        type = "Point",
        coordinates = listOf(longitude ?: 34.45, latitude ?: 31.50),
    ),
    address = AddressDto(
        area = area,
        landmark = landmark,
        details = details,
    ),
    services = ServicesDto(
        internet = services.internet,
        electricity = services.electricity,
        charging = services.charging,
        workspace = services.workspace,
    ),
)
