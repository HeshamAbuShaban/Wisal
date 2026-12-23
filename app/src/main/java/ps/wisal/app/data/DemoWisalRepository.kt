package ps.wisal.app.data

import java.time.Instant
import kotlinx.coroutines.delay
import ps.wisal.app.core.model.Contribution
import ps.wisal.app.core.model.ContributionType
import ps.wisal.app.core.model.GazaArea
import ps.wisal.app.core.model.Health
import ps.wisal.app.core.model.Place
import ps.wisal.app.core.model.PlaceDraft
import ps.wisal.app.core.model.PlaceFilters
import ps.wisal.app.core.model.Review
import ps.wisal.app.core.model.ReviewDraft
import ps.wisal.app.core.model.ReviewRules
import ps.wisal.app.core.model.StatusHistoryEntry
import ps.wisal.app.core.model.StatusValue
import ps.wisal.app.core.model.User
import ps.wisal.app.core.model.UserStats
import ps.wisal.app.core.model.applyFilters
import ps.wisal.app.core.network.ApiException

/**
 * Offline repository. Demo data is seeded into the [PlaceCache] the first time
 * the repository is used, so favorites, status reports, reviews and suggested
 * places survive process death instead of resetting with the process.
 */
class DemoWisalRepository(
    private val cache: PlaceCache = InMemoryPlaceCache(),
) : WisalRepository {
    override val areas: List<GazaArea> = DemoData.gazaAreas

    private var localSequence = 0
    private var reviewSequence = 100
    private var seeded = false

    override suspend fun health(): Result<Health> {
        delay(120)
        return Result.success(Health(status = "ok", database = "connected", version = "demo"))
    }

    override suspend fun login(identifier: String, password: String): Result<User> {
        if (identifier.isBlank() || password.isBlank()) {
            return Result.failure(IllegalArgumentException("أدخل البريد أو رقم الهاتف وكلمة المرور."))
        }
        return demoLogin()
    }

    override suspend fun register(
        displayName: String,
        email: String,
        phone: String,
        password: String,
    ): Result<User> = Result.failure(
        ApiException("DEMO_UNAVAILABLE", "التسجيل متاح في وضع الاتصال بالخادم فقط."),
    )

    override suspend fun demoLogin(): Result<User> {
        delay(250)
        return Result.success(demoUser())
    }

    override suspend fun profile(): Result<User> {
        delay(150)
        return Result.success(demoUser())
    }

    override suspend fun logout(): Result<Unit> {
        delay(100)
        return Result.success(Unit)
    }

    override suspend fun loadPlaces(
        filters: PlaceFilters,
        cursor: String?,
    ): Result<PlacePage> {
        delay(220)
        val result = cachedPlaces()
            .applyFilters(filters)
            .sortedWith(
                compareBy<Place> { it.distanceMeters ?: Int.MAX_VALUE }
                    .thenByDescending { it.rating.average },
            )
        // Demo data is a fixed local list: every place is returned in one page.
        return Result.success(PlacePage(items = result, hasMore = false, nextCursor = null))
    }

    override suspend fun getPlace(id: String): Result<Place> {
        delay(180)
        val place = cachedPlaces().firstOrNull { it.id == id }
            ?: return Result.failure(NoSuchElementException("المكان غير موجود."))
        return Result.success(place)
    }

    override suspend fun favorites(): Result<List<Place>> {
        delay(180)
        ensureSeeded()
        return Result.success(cache.favorites().sortedBy { it.distanceMeters ?: Int.MAX_VALUE })
    }

    override suspend fun setFavorite(id: String, favorite: Boolean): Result<Boolean> {
        delay(120)
        ensureSeeded()
        val known = cache.places().any { it.id == id }
        if (!known) return Result.failure(NoSuchElementException("المكان غير موجود."))
        cache.setFavorite(id, favorite)
        return Result.success(favorite)
    }

    override suspend fun confirmStatus(id: String): Result<Place> {
        delay(300)
        val updated = updatePlace(id) { place ->
            place.withLiveStatus(
                place.liveStatus.copy(
                    reportedAt = Instant.now(),
                    isStale = false,
                    confirmations = place.liveStatus.confirmations + 1,
                ),
            )
        } ?: return Result.failure(NoSuchElementException("المكان غير موجود."))

        addContribution(
            type = ContributionType.STATUS,
            title = updated.name,
            subtitle = "تأكيد الحالة الحالية",
        )
        return Result.success(updated)
    }

    /**
     * Demo mode never queues: there is no server to accept a report later,
     * and a local report is applied immediately inside the demo world.
     */
    override suspend fun submitStatus(
        id: String,
        electricity: StatusValue,
        internet: StatusValue,
        seats: Int?,
        note: String?,
    ): Result<StatusSubmitResult> {
        delay(320)
        val updated = updatePlace(id) { place ->
            place.withLiveStatus(
                place.liveStatus.copy(
                    electricity = electricity,
                    internet = internet,
                    availableSeats = seats,
                    reportedAt = Instant.now(),
                    isStale = false,
                    confirmations = 1,
                ),
            )
        } ?: return Result.failure(NoSuchElementException("المكان غير موجود."))

        addContribution(
            type = ContributionType.STATUS,
            title = updated.name,
            subtitle = "كهرباء: ${electricity.label} · إنترنت: ${internet.label}",
        )
        return Result.success(StatusSubmitResult.Sent(updated))
    }

    override suspend fun reviews(id: String): Result<List<Review>> {
        delay(150)
        cachedPlaces()
        return Result.success(cache.reviews(id))
    }

    override suspend fun submitReview(id: String, draft: ReviewDraft): Result<ReviewSubmitResult> {
        ReviewRules.firstError(draft)?.let { message ->
            return Result.failure(IllegalArgumentException(message))
        }
        delay(300)

        val current = cachedPlaces().firstOrNull { it.id == id }
            ?: return Result.failure(NoSuchElementException("المكان غير موجود."))

        val newCount = current.rating.count + 1
        val newAverage = ((current.rating.average * current.rating.count) + draft.rating) / newCount
        val review = Review(
            id = "local-review-${++reviewSequence}",
            authorName = DemoData.user.displayName,
            authorId = DemoData.user.id,
            rating = draft.rating,
            comment = draft.comment?.takeIf { it.isNotBlank() },
            createdAt = Instant.now(),
            internetSpeed = draft.internetSpeed,
            quietness = draft.quietness,
            electricityReliability = draft.electricityReliability,
        )
        cache.addReview(id, review)

        val updated = updatePlace(id) { place ->
            place.copy(rating = place.rating.copy(average = newAverage, count = newCount))
        } ?: current

        addContribution(
            type = ContributionType.REVIEW,
            title = updated.name,
            subtitle = "تقييم ${draft.rating} نجوم",
        )
        return Result.success(ReviewSubmitResult.Sent(updated))
    }

    override suspend fun updateReview(
        placeId: String,
        reviewId: String,
        review: ReviewDraft,
    ): Result<Place> {
        ReviewRules.firstError(review)?.let { message ->
            return Result.failure(IllegalArgumentException(message))
        }
        delay(200)
        val current = cachedPlaces().firstOrNull { it.id == placeId }
            ?: return Result.failure(NoSuchElementException("المكان غير موجود."))
        val existing = cache.reviews(placeId).firstOrNull { it.id == reviewId }
            ?: return Result.failure(NoSuchElementException("التقييم غير موجود."))
        if (existing.authorId != DemoData.user.id) {
            return Result.failure(IllegalStateException("يمكنك تعديل تقييمك فقط."))
        }
        val updatedReview = existing.copy(
            rating = review.rating,
            comment = review.comment?.takeIf { it.isNotBlank() },
            internetSpeed = review.internetSpeed,
            quietness = review.quietness,
            electricityReliability = review.electricityReliability,
        )
        cache.addReview(placeId, updatedReview)
        val count = current.rating.count.coerceAtLeast(1)
        val newAverage = ((current.rating.average * count) - existing.rating + review.rating) / count
        val updated = updatePlace(placeId) { place ->
            place.copy(rating = place.rating.copy(average = newAverage))
        } ?: current
        return Result.success(updated)
    }

    override suspend fun deleteReview(placeId: String, reviewId: String): Result<Place> {
        delay(200)
        val current = cachedPlaces().firstOrNull { it.id == placeId }
            ?: return Result.failure(NoSuchElementException("المكان غير موجود."))
        val existing = cache.reviews(placeId).firstOrNull { it.id == reviewId }
            ?: return Result.failure(NoSuchElementException("التقييم غير موجود."))
        if (existing.authorId != DemoData.user.id) {
            return Result.failure(IllegalStateException("يمكنك حذف تقييمك فقط."))
        }
        cache.deleteReview(placeId, reviewId)
        val newCount = (current.rating.count - 1).coerceAtLeast(0)
        val newAverage = if (newCount == 0) {
            0.0
        } else {
            val total = current.rating.average * current.rating.count - existing.rating
            (total / newCount).coerceAtLeast(0.0)
        }
        val updated = updatePlace(placeId) { place ->
            place.copy(rating = place.rating.copy(average = newAverage, count = newCount))
        } ?: current
        return Result.success(updated)
    }

    override suspend fun statusHistory(id: String): Result<List<StatusHistoryEntry>> {
        delay(120)
        val place = cachedPlaces().firstOrNull { it.id == id }
            ?: return Result.failure(NoSuchElementException("المكان غير موجود."))
        val status = place.liveStatus
        val reportedAt = status.reportedAt
            ?: return Result.success(emptyList())
        val entry = StatusHistoryEntry(
            id = "demo-status-${place.id}",
            electricity = status.electricity,
            internet = status.internet,
            availableSeats = status.availableSeats,
            reportedAt = reportedAt,
            isConfirmation = false,
            isExpired = status.isEffectivelyStale(),
            reporterName = "تحديث مجتمعي",
        )
        return Result.success(listOf(entry))
    }

    override suspend fun reportPlace(placeId: String, details: String?): Result<ReportSubmitResult> {
        delay(150)
        if (placeId.isBlank()) return Result.failure(IllegalArgumentException("المكان غير موجود."))
        return Result.success(ReportSubmitResult.Sent)
    }

    override suspend fun contributions(): Result<List<Contribution>> {
        delay(150)
        ensureSeeded()
        return Result.success(cache.contributions())
    }

    override suspend fun suggestPlace(draft: PlaceDraft): Result<SuggestionResult> {
        if (draft.name.isBlank() || draft.area.isBlank()) {
            return Result.failure(IllegalArgumentException("اسم المكان والمنطقة مطلوبان."))
        }
        delay(350)
        addContribution(
            type = ContributionType.PLACE,
            title = draft.name.trim(),
            subtitle = "${draft.area} · ${draft.category.label}",
            status = "pending",
        )
        return Result.success(SuggestionResult.Sent)
    }

    private suspend fun demoUser(): User {
        ensureSeeded()
        val items = cache.contributions()
        val myReviews = DemoData.places().sumOf { place ->
            cache.reviews(place.id).count { it.authorId == DemoData.user.id }
        }
        return DemoData.user.copy(
            stats = UserStats(
                placesAdded = items.count { it.type == ContributionType.PLACE },
                statusReportsCount = items.count { it.type == ContributionType.STATUS },
                reviewsCount = myReviews,
                favoritesCount = cache.favorites().size,
            ),
        )
    }

    private suspend fun cachedPlaces(): List<Place> {
        ensureSeeded()
        return cache.places()
    }

    /**
     * Seeds the cache once per process. The guard is the presence of places, not
     * of favorites: a user who removed every favorite must not get the demo
     * favorites back on the next launch.
     */
    private suspend fun ensureSeeded() {
        if (seeded) return
        seeded = true
        if (cache.places().isEmpty()) {
            cache.savePlaces(DemoData.places())
            cache.saveFavorites(DemoData.places().filter { it.id in DemoData.favoriteIds })
            DemoData.contributions().forEach { cache.addContribution(it) }
        }
        seedDemoReviews()
    }

    /** Seeds the demo reviews once; a later upgrade with an empty review table is filled too. */
    private suspend fun seedDemoReviews() {
        val seededReviews = DemoData.reviews()
        val alreadyHasAny = seededReviews.keys.any { cache.reviews(it).isNotEmpty() }
        if (alreadyHasAny) return
        seededReviews.forEach { (placeId, items) ->
            cache.saveReviews(placeId, items)
        }
    }

    private suspend fun updatePlace(id: String, transform: (Place) -> Place): Place? {
        ensureSeeded()
        val current = cache.places().firstOrNull { it.id == id } ?: return null
        val updated = transform(current)
        cache.savePlaces(listOf(updated))
        return updated
    }

    private suspend fun addContribution(
        type: ContributionType,
        title: String,
        subtitle: String?,
        status: String = "approved",
    ) {
        ensureSeeded()
        val contribution = Contribution(
            id = "local-${Instant.now().toEpochMilli()}-${++localSequence}",
            type = type,
            title = title,
            subtitle = subtitle,
            status = status,
            createdAt = Instant.now(),
        )
        cache.addContribution(contribution)
    }
}
