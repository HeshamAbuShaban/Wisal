package ps.wisal.app.core.storage.cache

import java.time.Instant
import ps.wisal.app.core.model.Contribution
import ps.wisal.app.core.model.ContributionType
import ps.wisal.app.core.model.LiveStatus
import ps.wisal.app.core.model.Place
import ps.wisal.app.core.model.PlaceCategory
import ps.wisal.app.core.model.Rating
import ps.wisal.app.core.model.Review
import ps.wisal.app.core.model.Services
import ps.wisal.app.core.model.PendingPlaceSuggestion
import ps.wisal.app.core.model.PendingReport
import ps.wisal.app.core.model.PendingReview
import ps.wisal.app.core.model.PendingStatusReport
import ps.wisal.app.core.model.PlaceDraft
import ps.wisal.app.core.model.StatusValue

/**
 * Mapping between domain models and cache rows.
 *
 * Enums are stored by their stable API value, never by ordinal or label, so
 * added enum entries and Arabic copy edits cannot corrupt existing rows.
 * Missing or unknown values fall back to the same defaults the DTO mappers
 * use, which keeps a corrupted cache from crashing the app.
 */
fun Place.toEntity(origin: String, cachedAt: Instant = Instant.now()): PlaceEntity = PlaceEntity(
    id = id,
    name = name,
    category = category.apiValue,
    area = area,
    landmark = landmark,
    details = details,
    latitude = latitude,
    longitude = longitude,
    distanceMeters = distanceMeters,
    internet = services.internet,
    electricity = services.electricity,
    charging = services.charging,
    workspace = services.workspace,
    statusElectricity = liveStatus.electricity.apiValue,
    statusInternet = liveStatus.internet.apiValue,
    availableSeats = liveStatus.availableSeats,
    reportedAtMillis = liveStatus.reportedAt?.toEpochMilli(),
    isStale = liveStatus.isStale,
    confirmations = liveStatus.confirmations,
    hasConflict = liveStatus.hasConflict,
    ratingAverage = rating.average,
    ratingCount = rating.count,
    primaryPhoto = primaryPhoto,
    disclaimer = disclaimer,
    isFavorite = isFavorite,
    isUnavailable = isUnavailable,
    cachedAtMillis = cachedAt.toEpochMilli(),
    origin = origin,
)

fun PlaceEntity.toPlace(): Place = Place(
    id = id,
    name = name,
    category = PlaceCategory.fromApi(category),
    area = area,
    landmark = landmark,
    details = details,
    latitude = latitude,
    longitude = longitude,
    distanceMeters = distanceMeters,
    services = Services(
        internet = internet,
        electricity = electricity,
        charging = charging,
        workspace = workspace,
    ),
    liveStatus = LiveStatus(
        electricity = StatusValue.fromApi(statusElectricity),
        internet = StatusValue.fromApi(statusInternet),
        availableSeats = availableSeats,
        reportedAt = reportedAtMillis?.let { runCatching { Instant.ofEpochMilli(it) }.getOrNull() },
        isStale = isStale,
        confirmations = confirmations,
        hasConflict = hasConflict,
    ),
    rating = Rating(average = ratingAverage, count = ratingCount),
    primaryPhoto = primaryPhoto,
    disclaimer = disclaimer,
    isFavorite = isFavorite,
    isUnavailable = isUnavailable,
)

fun Review.toEntity(placeId: String, origin: String): ReviewEntity = ReviewEntity(
    id = id,
    placeId = placeId,
    authorName = authorName,
    authorId = authorId,
    rating = rating,
    comment = comment,
    createdAtMillis = createdAt?.toEpochMilli(),
    internetSpeed = internetSpeed,
    quietness = quietness,
    electricityReliability = electricityReliability,
    origin = origin,
)

fun ReviewEntity.toReview(): Review = Review(
    id = id,
    authorName = authorName,
    authorId = authorId,
    rating = rating,
    comment = comment,
    createdAt = createdAtMillis?.let { runCatching { Instant.ofEpochMilli(it) }.getOrNull() },
    internetSpeed = internetSpeed,
    quietness = quietness,
    electricityReliability = electricityReliability,
)

fun PendingStatusReportEntity.toDomain(): PendingStatusReport = PendingStatusReport(
    id = id,
    ownerUserId = ownerUserId,
    placeId = placeId,
    electricity = StatusValue.fromApi(electricity),
    internet = StatusValue.fromApi(internet),
    seats = seats,
    note = note,
    createdAtMillis = createdAt,
)

fun PendingStatusReport.toEntity(): PendingStatusReportEntity = PendingStatusReportEntity(
    id = id,
    ownerUserId = ownerUserId,
    placeId = placeId,
    electricity = electricity.apiValue,
    internet = internet.apiValue,
    seats = seats,
    note = note,
    createdAt = createdAtMillis,
)

fun PendingReviewEntity.toDomain(): PendingReview = PendingReview(
    id = id,
    ownerUserId = ownerUserId,
    placeId = placeId,
    rating = rating,
    internetSpeed = internetSpeed,
    quietness = quietness,
    electricityReliability = electricityReliability,
    comment = comment,
    createdAtMillis = createdAt,
)

fun PendingReview.toEntity(): PendingReviewEntity = PendingReviewEntity(
    id = id,
    ownerUserId = ownerUserId,
    placeId = placeId,
    rating = rating,
    internetSpeed = internetSpeed,
    quietness = quietness,
    electricityReliability = electricityReliability,
    comment = comment,
    createdAt = createdAtMillis,
)

fun PendingPlaceSuggestionEntity.toDomain(): PendingPlaceSuggestion = PendingPlaceSuggestion(
    id = id,
    ownerUserId = ownerUserId,
    draft = PlaceDraft(
        name = name,
        category = PlaceCategory.fromApi(category),
        area = area,
        landmark = landmark,
        details = details,
        services = Services(
            internet = internet,
            electricity = electricity,
            charging = charging,
            workspace = workspace,
        ),
        latitude = latitude,
        longitude = longitude,
    ),
    createdAtMillis = createdAt,
)

fun PendingPlaceSuggestion.toEntity(): PendingPlaceSuggestionEntity =
    PendingPlaceSuggestionEntity(
        id = id,
        ownerUserId = ownerUserId,
        name = draft.name,
        category = draft.category.apiValue,
        area = draft.area,
        landmark = draft.landmark,
        details = draft.details,
        internet = draft.services.internet,
        electricity = draft.services.electricity,
        charging = draft.services.charging,
        workspace = draft.services.workspace,
        latitude = draft.latitude,
        longitude = draft.longitude,
        createdAt = createdAtMillis,
    )

fun PendingReportEntity.toDomain(): PendingReport = PendingReport(
    id = id,
    ownerUserId = ownerUserId,
    placeId = placeId,
    details = details,
    createdAtMillis = createdAt,
)

fun PendingReport.toEntity(): PendingReportEntity = PendingReportEntity(
    id = id,
    ownerUserId = ownerUserId,
    placeId = placeId,
    details = details,
    createdAt = createdAtMillis,
)

fun Contribution.toEntity(origin: String): ContributionEntity = ContributionEntity(
    id = id,
    type = type.name,
    title = title,
    subtitle = subtitle,
    status = status,
    createdAtMillis = createdAt?.toEpochMilli(),
    origin = origin,
)

fun ContributionEntity.toContribution(): Contribution = Contribution(
    id = id,
    type = runCatching { ContributionType.valueOf(type) }.getOrDefault(ContributionType.PLACE),
    title = title,
    subtitle = subtitle,
    status = status,
    createdAt = createdAtMillis?.let { runCatching { Instant.ofEpochMilli(it) }.getOrNull() },
)
