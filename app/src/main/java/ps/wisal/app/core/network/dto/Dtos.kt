package ps.wisal.app.core.network.dto

data class ApiEnvelope<T>(
    val success: Boolean = false,
    val data: T? = null,
    val error: ApiErrorDto? = null,
    val meta: MetaDto? = null,
)

data class ApiErrorDto(
    val code: String? = null,
    val message: String? = null,
    val details: Any? = null,
)

data class MetaDto(
    val timestamp: String? = null,
    val message: String? = null,
    val unreadCount: Int? = null,
)

data class TokensDto(
    val tokenType: String? = null,
    val accessToken: String? = null,
    val refreshToken: String? = null,
    val expiresIn: String? = null,
    val refreshExpiresAt: String? = null,
)

data class UserDto(
    val id: String? = null,
    val displayName: String? = null,
    val email: String? = null,
    val phone: String? = null,
    val role: String? = null,
    val status: String? = null,
    val reputationScore: Int? = null,
    val avatar: String? = null,
    val avatarUrl: String? = null,
)

data class AuthDataDto(
    val user: UserDto? = null,
    val tokens: TokensDto? = null,
)

data class StatsDto(
    val placesAdded: Int? = null,
    val statusReportsCount: Int? = null,
    val reviewsCount: Int? = null,
    val favoritesCount: Int? = null,
)

data class MeDataDto(
    val user: UserDto? = null,
    val stats: StatsDto? = null,
)

data class LocationDto(
    val type: String? = null,
    val coordinates: List<Double>? = null,
)

data class AddressDto(
    val area: String? = null,
    val landmark: String? = null,
    val details: String? = null,
)

data class ServicesDto(
    val internet: Boolean? = null,
    val electricity: Boolean? = null,
    val charging: Boolean? = null,
    val workspace: Boolean? = null,
)

data class LiveStatusDto(
    val electricity: String? = null,
    val internet: String? = null,
    val availableSeats: Int? = null,
    val reportedAt: String? = null,
    val isStale: Boolean? = null,
    val confirmations: Int? = null,
    val hasConflict: Boolean? = null,
)

data class RatingDto(
    val average: Double? = null,
    val count: Int? = null,
)

data class PlaceDto(
    val id: String? = null,
    val name: String? = null,
    val slug: String? = null,
    val category: String? = null,
    val location: LocationDto? = null,
    val distanceMeters: Int? = null,
    val address: AddressDto? = null,
    val services: ServicesDto? = null,
    val liveStatus: LiveStatusDto? = null,
    val rating: RatingDto? = null,
    val primaryPhoto: String? = null,
    val disclaimer: String? = null,
    val moderationStatus: String? = null,
    val rejectionReason: String? = null,
    val createdAt: String? = null,
)

data class PaginationDto(
    val limit: Int? = null,
    val hasMore: Boolean? = null,
    val nextCursor: String? = null,
)

data class PlacesPageDto(
    val items: List<PlaceDto>? = null,
    val pagination: PaginationDto? = null,
)

data class PlaceDataDto(
    val place: PlaceDto? = null,
)

data class FavoriteItemDto(
    val favoriteId: String? = null,
    val savedAt: String? = null,
    val isUnavailable: Boolean? = null,
    val place: PlaceDto? = null,
)

data class FavoritesPageDto(
    val items: List<FavoriteItemDto>? = null,
    val pagination: PaginationDto? = null,
)

data class FavoriteDataDto(
    val placeId: String? = null,
    val isFavorite: Boolean? = null,
    val alreadyExisted: Boolean? = null,
)

data class UserSummaryDto(
    val id: String? = null,
    val displayName: String? = null,
    val avatar: String? = null,
)

data class ReviewDto(
    val id: String? = null,
    val placeId: String? = null,
    val user: UserSummaryDto? = null,
    /** The live API returns the writer under `author`; `user` is kept as a fallback. */
    val author: UserSummaryDto? = null,
    val rating: Int? = null,
    val comment: String? = null,
    val createdAt: String? = null,
    val updatedAt: String? = null,
    val internetSpeed: Int? = null,
    val quietness: Int? = null,
    val electricityReliability: Int? = null,
    val moderationStatus: String? = null,
    val place: PlaceSummaryDto? = null,
)

data class ReviewsPageDto(
    val ratingSummary: RatingDto? = null,
    val items: List<ReviewDto>? = null,
    val pagination: PaginationDto? = null,
)

data class ReviewDataDto(
    val review: ReviewDto? = null,
    val ratingSummary: RatingDto? = null,
)

data class PlaceSummaryDto(
    val id: String? = null,
    val name: String? = null,
)

data class StatusReportDto(
    val id: String? = null,
    val placeId: String? = null,
    val place: PlaceSummaryDto? = null,
    val electricity: String? = null,
    val internet: String? = null,
    val availableSeats: Int? = null,
    val note: String? = null,
    val createdAt: String? = null,
    val status: String? = null,
    val moderationStatus: String? = null,
    val rejectionReason: String? = null,
    val user: UserSummaryDto? = null,
    // Fields of the public status history (`GET places/{id}/status-reports`).
    val reportedAt: String? = null,
    val validUntil: String? = null,
    val isConfirmation: Boolean? = null,
    val isExpired: Boolean? = null,
    val reporter: UserSummaryDto? = null,
)

data class StatusReportsPageDto(
    val items: List<StatusReportDto>? = null,
    val pagination: PaginationDto? = null,
)

data class StatusReportDataDto(
    val report: StatusReportDto? = null,
    val liveStatus: LiveStatusDto? = null,
)

data class ContributionsDataDto(
    val places: List<PlaceDto>? = null,
    val statusReports: List<StatusReportDto>? = null,
    val reviews: List<ReviewDto>? = null,
)

data class HealthDataDto(
    val status: String? = null,
    val database: String? = null,
    val uptimeSeconds: Long? = null,
    val version: String? = null,
)

data class ConstantsDataDto(
    val categories: List<String>? = null,
    val services: List<String>? = null,
    val liveStatusValues: List<String>? = null,
    val gazaAreas: List<String>? = null,
)

data class LoginRequest(
    val identifier: String,
    val password: String,
    val deviceInfo: String,
)

data class RegisterRequest(
    val displayName: String,
    val email: String,
    val phone: String,
    val password: String,
    val deviceInfo: String,
)

data class RefreshRequest(
    val refreshToken: String,
)

data class LogoutRequest(
    val refreshToken: String,
    val allDevices: Boolean = false,
)

data class LogoutDataDto(
    val loggedOut: Boolean? = null,
)

data class StatusReportRequest(
    val electricity: String,
    val internet: String,
    val availableSeats: Int? = null,
    val note: String? = null,
)

data class ReviewRequest(
    val rating: Int,
    val internetSpeed: Int? = null,
    val quietness: Int? = null,
    val electricityReliability: Int? = null,
    val comment: String? = null,
)

data class ContactDto(
    val phone: String? = null,
    val website: String? = null,
)

data class SuggestPlaceRequest(
    val name: String,
    val description: String? = null,
    val category: String,
    val location: LocationDto,
    val address: AddressDto,
    val services: ServicesDto,
    val contact: ContactDto? = null,
)

data class SuggestedPlaceDto(
    val id: String? = null,
    val name: String? = null,
    val moderationStatus: String? = null,
)

data class SuggestPlaceDataDto(
    val place: SuggestedPlaceDto? = null,
)

data class UpdateReviewRequest(
    val rating: Int,
    val internetSpeed: Int? = null,
    val quietness: Int? = null,
    val electricityReliability: Int? = null,
    val comment: String? = null,
)

data class ReviewDeleteDataDto(
    val deleted: Boolean? = null,
    val ratingSummary: RatingDto? = null,
)

data class ReportRequest(
    val targetType: String,
    val targetId: String,
    val reasonType: String,
    val details: String? = null,
)

data class ReportDto(
    val id: String? = null,
    val status: String? = null,
)

data class ReportDataDto(
    val report: ReportDto? = null,
)
