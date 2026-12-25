package ps.wisal.app.data

import java.time.Instant
import ps.wisal.app.core.model.Contribution
import ps.wisal.app.core.model.PendingPlaceSuggestion
import ps.wisal.app.core.model.PendingReport
import ps.wisal.app.core.model.PendingReview
import ps.wisal.app.core.model.PendingStatusReport
import ps.wisal.app.core.model.Place
import ps.wisal.app.core.model.Review
import ps.wisal.app.core.storage.cache.WisalDatabase
import ps.wisal.app.core.storage.cache.toContribution
import ps.wisal.app.core.storage.cache.toDomain
import ps.wisal.app.core.storage.cache.toEntity
import ps.wisal.app.core.storage.cache.toPlace
import ps.wisal.app.core.storage.cache.toReview

/** Cache scope for the offline demo world. */
const val ORIGIN_DEMO = "demo"

/** Cache scope for data from the real server. */
const val ORIGIN_REAL = "real"

/**
 * Local-first storage for the pieces of state that must survive process death:
 * the last known places, the user's favorites and their contributions.
 *
 * Each instance is scoped to one origin ("demo" or "real"), so the demo world
 * and the server data never share or overwrite each other's rows.
 *
 * The repository layer owns this interface so the UI never sees Room types,
 * and so tests can swap [InMemoryPlaceCache] in without an emulator.
 */
interface PlaceCache {
    suspend fun places(): List<Place>
    suspend fun savePlaces(places: List<Place>)

    suspend fun favorites(): List<Place>
    suspend fun saveFavorites(places: List<Place>)
    suspend fun setFavorite(id: String, favorite: Boolean)

    suspend fun contributions(): List<Contribution>
    suspend fun addContribution(contribution: Contribution)
    suspend fun replaceContributions(contributions: List<Contribution>)

    suspend fun pendingStatusReports(ownerUserId: String): List<PendingStatusReport>
    suspend fun pendingStatusCounts(ownerUserId: String): Map<String, Int>
    suspend fun addPendingStatusReport(report: PendingStatusReport)
    suspend fun removePendingStatusReport(id: Long)

    suspend fun reviews(placeId: String): List<Review>
    suspend fun saveReviews(placeId: String, reviews: List<Review>)
    suspend fun addReview(placeId: String, review: Review)
    suspend fun deleteReview(placeId: String, reviewId: String)

    suspend fun pendingReviews(ownerUserId: String): List<PendingReview>
    suspend fun pendingReviewCounts(ownerUserId: String): Map<String, Int>
    suspend fun addPendingReview(review: PendingReview)
    suspend fun removePendingReview(id: Long)

    suspend fun pendingPlaceSuggestions(ownerUserId: String): List<PendingPlaceSuggestion>
    suspend fun addPendingPlaceSuggestion(suggestion: PendingPlaceSuggestion)
    suspend fun removePendingPlaceSuggestion(id: Long)

    suspend fun pendingReports(ownerUserId: String): List<PendingReport>
    suspend fun addPendingReport(report: PendingReport)
    suspend fun removePendingReport(id: Long)
}

class RoomPlaceCache(
    private val database: WisalDatabase,
    private val origin: String,
) : PlaceCache {
    override suspend fun places(): List<Place> =
        database.placeDao().all(origin).map { it.toPlace() }

    override suspend fun savePlaces(places: List<Place>) {
        val now = Instant.now()
        database.placeDao().upsert(places.map { it.toEntity(origin, now) })
    }

    override suspend fun favorites(): List<Place> =
        database.placeDao().favorites(origin).map { it.toPlace() }

    override suspend fun saveFavorites(places: List<Place>) {
        val now = Instant.now()
        database.placeDao().upsert(places.map { it.toEntity(origin, now).copy(isFavorite = true) })
    }

    override suspend fun setFavorite(id: String, favorite: Boolean) {
        database.placeDao().setFavorite(id, favorite, origin)
    }

    override suspend fun contributions(): List<Contribution> =
        database.contributionDao().all(origin).map { it.toContribution() }

    override suspend fun addContribution(contribution: Contribution) {
        database.contributionDao().upsert(listOf(contribution.toEntity(origin)))
    }

    override suspend fun replaceContributions(contributions: List<Contribution>) {
        database.contributionDao().clear(origin)
        database.contributionDao().upsert(contributions.map { it.toEntity(origin) })
    }

    override suspend fun pendingStatusReports(ownerUserId: String): List<PendingStatusReport> =
        if (ownerUserId.isBlank()) {
            emptyList()
        } else {
            database.pendingStatusReportDao().all(ownerUserId).map { it.toDomain() }
        }

    override suspend fun pendingStatusCounts(ownerUserId: String): Map<String, Int> =
        if (ownerUserId.isBlank()) {
            emptyMap()
        } else {
            database.pendingStatusReportDao().counts(ownerUserId)
                .associate { it.placeId to it.count }
        }

    override suspend fun addPendingStatusReport(report: PendingStatusReport) {
        database.pendingStatusReportDao().insert(report.toEntity())
    }

    override suspend fun removePendingStatusReport(id: Long) {
        database.pendingStatusReportDao().delete(id)
    }

    override suspend fun reviews(placeId: String): List<Review> =
        database.reviewDao().forPlace(placeId, origin).map { it.toReview() }

    override suspend fun saveReviews(placeId: String, reviews: List<Review>) {
        database.reviewDao().deleteForPlace(placeId, origin)
        database.reviewDao().upsert(reviews.map { it.toEntity(placeId, origin) })
    }

    override suspend fun addReview(placeId: String, review: Review) {
        database.reviewDao().upsert(listOf(review.toEntity(placeId, origin)))
    }

    override suspend fun deleteReview(placeId: String, reviewId: String) {
        database.reviewDao().delete(reviewId, origin)
    }

    override suspend fun pendingReviews(ownerUserId: String): List<PendingReview> =
        if (ownerUserId.isBlank()) {
            emptyList()
        } else {
            database.pendingReviewDao().all(ownerUserId).map { it.toDomain() }
        }

    override suspend fun pendingReviewCounts(ownerUserId: String): Map<String, Int> =
        if (ownerUserId.isBlank()) {
            emptyMap()
        } else {
            database.pendingReviewDao().counts(ownerUserId)
                .associate { it.placeId to it.count }
        }

    override suspend fun addPendingReview(review: PendingReview) {
        database.pendingReviewDao().insert(review.toEntity())
    }

    override suspend fun removePendingReview(id: Long) {
        database.pendingReviewDao().delete(id)
    }

    override suspend fun pendingPlaceSuggestions(ownerUserId: String): List<PendingPlaceSuggestion> =
        if (ownerUserId.isBlank()) {
            emptyList()
        } else {
            database.pendingPlaceSuggestionDao().all(ownerUserId).map { it.toDomain() }
        }

    override suspend fun addPendingPlaceSuggestion(suggestion: PendingPlaceSuggestion) {
        database.pendingPlaceSuggestionDao().insert(suggestion.toEntity())
    }

    override suspend fun removePendingPlaceSuggestion(id: Long) {
        database.pendingPlaceSuggestionDao().delete(id)
    }

    override suspend fun pendingReports(ownerUserId: String): List<PendingReport> =
        if (ownerUserId.isBlank()) {
            emptyList()
        } else {
            database.pendingReportDao().all(ownerUserId).map { it.toDomain() }
        }

    override suspend fun addPendingReport(report: PendingReport) {
        database.pendingReportDao().insert(report.toEntity())
    }

    override suspend fun removePendingReport(id: Long) {
        database.pendingReportDao().delete(id)
    }
}

/**
 * Backs unit tests and any host without a writable Room database.
 * Two instances over the same [SharedStore] with different origins behave like
 * two scoped Room caches over one database.
 */
class InMemoryPlaceCache private constructor(
    private val origin: String,
    private val store: SharedStore,
) : PlaceCache {
    constructor(origin: String = ORIGIN_REAL) : this(origin, SharedStore())

    fun scoped(newOrigin: String): InMemoryPlaceCache = InMemoryPlaceCache(newOrigin, store)

    override suspend fun places(): List<Place> =
        store.places.filterValues { it.second == origin }.values.map { it.first }

    override suspend fun savePlaces(places: List<Place>) {
        places.forEach { store.places[it.id] = it to origin }
    }

    override suspend fun favorites(): List<Place> =
        store.places.filterValues { it.second == origin }.values
            .map { it.first }
            .filter { it.isFavorite }

    override suspend fun saveFavorites(places: List<Place>) {
        places.forEach { store.places[it.id] = it.withFavorite(true) to origin }
    }

    override suspend fun setFavorite(id: String, favorite: Boolean) {
        val entry = store.places[id] ?: return
        if (entry.second != origin) return
        store.places[id] = entry.first.withFavorite(favorite) to origin
    }

    override suspend fun contributions(): List<Contribution> =
        store.contributions.filterValues { it.second == origin }.values
            .map { it.first }
            .sortedByDescending { it.createdAt ?: Instant.EPOCH }

    override suspend fun addContribution(contribution: Contribution) {
        store.contributions[contribution.id] = contribution to origin
    }

    override suspend fun replaceContributions(contributions: List<Contribution>) {
        store.contributions.entries.removeAll { it.value.second == origin }
        contributions.forEach { store.contributions[it.id] = it to origin }
    }

    override suspend fun pendingStatusReports(ownerUserId: String): List<PendingStatusReport> =
        if (ownerUserId.isBlank()) {
            emptyList()
        } else {
            store.pending.values
                .filter { it.ownerUserId == ownerUserId }
                .sortedWith(
                    compareBy<PendingStatusReport> { it.createdAtMillis }.thenBy { it.id },
                )
        }

    override suspend fun pendingStatusCounts(ownerUserId: String): Map<String, Int> =
        if (ownerUserId.isBlank()) {
            emptyMap()
        } else {
            store.pending.values
                .filter { it.ownerUserId == ownerUserId }
                .groupingBy { it.placeId }
                .eachCount()
        }

    override suspend fun addPendingStatusReport(report: PendingStatusReport) {
        val id = if (report.id > 0) report.id else store.nextPendingId++
        store.pending[id] = report.copy(id = id)
    }

    override suspend fun removePendingStatusReport(id: Long) {
        store.pending.remove(id)
    }

    override suspend fun reviews(placeId: String): List<Review> =
        store.reviews.values
            .filter { it.placeId == placeId && it.origin == origin }
            .sortedByDescending { it.review.createdAt ?: Instant.EPOCH }
            .map { it.review }

    override suspend fun saveReviews(placeId: String, reviews: List<Review>) {
        store.reviews.values.removeAll { it.placeId == placeId && it.origin == origin }
        reviews.forEach { store.reviews[it.id] = StoredReview(placeId, it, origin) }
    }

    override suspend fun addReview(placeId: String, review: Review) {
        store.reviews[review.id] = StoredReview(placeId, review, origin)
    }

    override suspend fun deleteReview(placeId: String, reviewId: String) {
        val entry = store.reviews[reviewId] ?: return
        if (entry.origin == origin && entry.placeId == placeId) store.reviews.remove(reviewId)
    }

    override suspend fun pendingReviews(ownerUserId: String): List<PendingReview> =
        if (ownerUserId.isBlank()) {
            emptyList()
        } else {
            store.pendingReviews.values
                .filter { it.ownerUserId == ownerUserId }
                .sortedWith(
                    compareBy<PendingReview> { it.createdAtMillis }.thenBy { it.id },
                )
        }

    override suspend fun pendingReviewCounts(ownerUserId: String): Map<String, Int> =
        if (ownerUserId.isBlank()) {
            emptyMap()
        } else {
            store.pendingReviews.values
                .filter { it.ownerUserId == ownerUserId }
                .groupingBy { it.placeId }
                .eachCount()
        }

    override suspend fun addPendingReview(review: PendingReview) {
        val id = if (review.id > 0) review.id else store.nextPendingReviewId++
        store.pendingReviews[id] = review.copy(id = id)
    }

    override suspend fun removePendingReview(id: Long) {
        store.pendingReviews.remove(id)
    }

    override suspend fun pendingPlaceSuggestions(ownerUserId: String): List<PendingPlaceSuggestion> =
        if (ownerUserId.isBlank()) {
            emptyList()
        } else {
            store.pendingPlaces.values
                .filter { it.ownerUserId == ownerUserId }
                .sortedWith(
                    compareBy<PendingPlaceSuggestion> { it.createdAtMillis }.thenBy { it.id },
                )
        }

    override suspend fun addPendingPlaceSuggestion(suggestion: PendingPlaceSuggestion) {
        val id = if (suggestion.id > 0) suggestion.id else store.nextPendingPlaceId++
        store.pendingPlaces[id] = suggestion.copy(id = id)
    }

    override suspend fun removePendingPlaceSuggestion(id: Long) {
        store.pendingPlaces.remove(id)
    }

    override suspend fun pendingReports(ownerUserId: String): List<PendingReport> =
        if (ownerUserId.isBlank()) {
            emptyList()
        } else {
            store.pendingReports.values
                .filter { it.ownerUserId == ownerUserId }
                .sortedWith(
                    compareBy<PendingReport> { it.createdAtMillis }.thenBy { it.id },
                )
        }

    override suspend fun addPendingReport(report: PendingReport) {
        val id = if (report.id > 0) report.id else store.nextPendingReportId++
        store.pendingReports[id] = report.copy(id = id)
    }

    override suspend fun removePendingReport(id: Long) {
        store.pendingReports.remove(id)
    }

    private data class StoredReview(
        val placeId: String,
        val review: Review,
        val origin: String,
    )

    private class SharedStore {
        val places = LinkedHashMap<String, Pair<Place, String>>()
        val contributions = LinkedHashMap<String, Pair<Contribution, String>>()
        val reviews = LinkedHashMap<String, StoredReview>()
        val pending = LinkedHashMap<Long, PendingStatusReport>()
        val pendingReviews = LinkedHashMap<Long, PendingReview>()
        val pendingPlaces = LinkedHashMap<Long, PendingPlaceSuggestion>()
        val pendingReports = LinkedHashMap<Long, PendingReport>()
        var nextPendingId = 1L
        var nextPendingReviewId = 1L
        var nextPendingPlaceId = 1L
        var nextPendingReportId = 1L
    }
}
