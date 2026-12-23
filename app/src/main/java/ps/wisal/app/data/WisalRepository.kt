package ps.wisal.app.data

import ps.wisal.app.core.model.Contribution
import ps.wisal.app.core.model.GazaArea
import ps.wisal.app.core.model.Health
import ps.wisal.app.core.model.PendingQueueItem
import ps.wisal.app.core.model.Place
import ps.wisal.app.core.model.PlaceDraft
import ps.wisal.app.core.model.PlaceFilters
import ps.wisal.app.core.model.Review
import ps.wisal.app.core.model.ReviewDraft
import ps.wisal.app.core.model.StatusHistoryEntry
import ps.wisal.app.core.model.StatusValue
import ps.wisal.app.core.model.User

interface WisalRepository {
    val areas: List<GazaArea>

    /**
     * Areas from `GET meta/constants` in real mode, so filter lists come from
     * the server instead of being guessed. Demo mode returns its local list.
     */
    suspend fun refreshAreas(): Result<List<GazaArea>> = Result.success(areas)

    suspend fun health(): Result<Health>
    suspend fun login(identifier: String, password: String): Result<User>
    suspend fun register(
        displayName: String,
        email: String,
        phone: String,
        password: String,
    ): Result<User>
    suspend fun demoLogin(): Result<User>
    suspend fun profile(): Result<User>
    suspend fun logout(): Result<Unit>

    suspend fun loadPlaces(
        filters: PlaceFilters,
        cursor: String? = null,
    ): Result<PlacePage>
    suspend fun getPlace(id: String): Result<Place>

    /**
     * True when the latest [loadPlaces] answer was served from the local cache
     * after a network failure. Demo and uncached answers keep it false.
     */
    val lastPlacesFromCache: Boolean get() = false

    /** True when the latest [getPlace] answer came from the local cache. */
    val lastPlaceFromCache: Boolean get() = false
    suspend fun favorites(): Result<List<Place>>
    suspend fun setFavorite(id: String, favorite: Boolean): Result<Boolean>

    suspend fun confirmStatus(id: String): Result<Place>
    suspend fun submitStatus(
        id: String,
        electricity: StatusValue,
        internet: StatusValue,
        seats: Int?,
        note: String?,
    ): Result<StatusSubmitResult>

    /** Number of unsent status reports per place id for the signed-in account. */
    suspend fun pendingStatusCounts(): Map<String, Int> = emptyMap()

    /**
     * Sends the signed-in account's queued status reports in arrival order and
     * deletes each one the server accepts. The server's permanent answers
     * (400/403/404/422) delete the report and continue; an expired session, a
     * network failure, 429 or 5xx stop the pass and keep the report.
     */
    suspend fun flushPendingStatusReports(): Result<StatusFlushSummary> =
        Result.success(StatusFlushSummary(sent = 0, remaining = 0))

    suspend fun reviews(id: String): Result<List<Review>>

    /** Sends a new review, or queues it when the network is down. */
    suspend fun submitReview(id: String, review: ReviewDraft): Result<ReviewSubmitResult>

    /** Edits a review the signed-in user wrote. */
    suspend fun updateReview(placeId: String, reviewId: String, review: ReviewDraft): Result<Place>

    /** Deletes a review the signed-in user wrote. */
    suspend fun deleteReview(placeId: String, reviewId: String): Result<Place>

    /** Public status history of a place, newest first. */
    suspend fun statusHistory(id: String): Result<List<StatusHistoryEntry>> = Result.success(emptyList())

    /** Number of unsent reviews per place id for the signed-in account. */
    suspend fun pendingReviewCounts(): Map<String, Int> = emptyMap()

    /** Sends the signed-in account's queued reviews, same rules as the status queue. */
    suspend fun flushPendingReviews(): Result<ReviewFlushSummary> =
        Result.success(ReviewFlushSummary(sent = 0, remaining = 0))

    /** Reports a place's content for moderation, or queues it when offline. */
    suspend fun reportPlace(placeId: String, details: String?): Result<ReportSubmitResult>

    /** Sends queued place reports for the signed-in account, same rules as the status queue. */
    suspend fun flushPendingReports(): Result<PendingFlushSummary> =
        Result.success(PendingFlushSummary(sent = 0, remaining = 0))

    suspend fun contributions(): Result<List<Contribution>>

    /** Suggests a place for moderation, or queues it when offline. */
    suspend fun suggestPlace(draft: PlaceDraft): Result<SuggestionResult>

    /** Sends queued place suggestions for the signed-in account, same rules as the status queue. */
    suspend fun flushPendingSuggestions(): Result<PendingFlushSummary> =
        Result.success(PendingFlushSummary(sent = 0, remaining = 0))

    /** Everything waiting to be sent for the signed-in account, oldest first. */
    suspend fun pendingQueueItems(): List<PendingQueueItem> = emptyList()
}
