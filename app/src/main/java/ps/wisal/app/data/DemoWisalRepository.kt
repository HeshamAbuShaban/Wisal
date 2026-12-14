package ps.wisal.app.data

import java.time.Instant
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import ps.wisal.app.core.model.Contribution
import ps.wisal.app.core.model.ContributionType
import ps.wisal.app.core.model.GazaArea
import ps.wisal.app.core.model.Health
import ps.wisal.app.core.model.Place
import ps.wisal.app.core.model.PlaceDraft
import ps.wisal.app.core.model.PlaceFilters
import ps.wisal.app.core.model.Review
import ps.wisal.app.core.model.StatusValue
import ps.wisal.app.core.model.User
import ps.wisal.app.core.model.UserStats
import ps.wisal.app.core.model.applyFilters

class DemoWisalRepository : WisalRepository {
    override val areas: List<GazaArea> = DemoData.gazaAreas

    private val places = MutableStateFlow(DemoData.places())
    private val favoriteIds = MutableStateFlow(DemoData.favoriteIds)
    private val contributions = MutableStateFlow(DemoData.contributions())
    private val reviewMap = DemoData.reviews()
        .mapValues { (_, items) -> items.toMutableList() }
        .toMutableMap()
    private var localSequence = 0
    private var reviewSequence = 100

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

    override suspend fun loadPlaces(filters: PlaceFilters): Result<List<Place>> {
        delay(220)
        val result = places.value
            .map { it.withFavorite(it.id in favoriteIds.value) }
            .applyFilters(filters)
            .sortedWith(
                compareBy<Place> { it.distanceMeters ?: Int.MAX_VALUE }
                    .thenByDescending { it.rating.average },
            )
        return Result.success(result)
    }

    override suspend fun getPlace(id: String): Result<Place> {
        delay(180)
        val place = places.value.firstOrNull { it.id == id }
            ?: return Result.failure(NoSuchElementException("المكان غير موجود."))
        return Result.success(place.withFavorite(place.id in favoriteIds.value))
    }

    override suspend fun favorites(): Result<List<Place>> {
        delay(180)
        val result = places.value
            .filter { it.id in favoriteIds.value }
            .map { it.withFavorite(true) }
            .sortedBy { it.distanceMeters ?: Int.MAX_VALUE }
        return Result.success(result)
    }

    override suspend fun setFavorite(id: String, favorite: Boolean): Result<Boolean> {
        delay(120)
        favoriteIds.update { current ->
            if (favorite) current + id else current - id
        }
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
        return Result.success(updated.withFavorite(updated.id in favoriteIds.value))
    }

    override suspend fun submitStatus(
        id: String,
        electricity: StatusValue,
        internet: StatusValue,
        seats: Int?,
        note: String?,
    ): Result<Place> {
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
        return Result.success(updated.withFavorite(updated.id in favoriteIds.value))
    }

    override suspend fun reviews(id: String): Result<List<Review>> {
        delay(150)
        return Result.success(reviewMap[id].orEmpty().toList())
    }

    override suspend fun submitReview(id: String, rating: Int, comment: String?): Result<Place> {
        if (rating !in 1..5) {
            return Result.failure(IllegalArgumentException("اختر تقييماً من 1 إلى 5."))
        }
        delay(300)

        val current = places.value.firstOrNull { it.id == id }
            ?: return Result.failure(NoSuchElementException("المكان غير موجود."))

        val newCount = current.rating.count + 1
        val newAverage = ((current.rating.average * current.rating.count) + rating) / newCount
        val review = Review(
            id = "local-review-${++reviewSequence}",
            authorName = DemoData.user.displayName,
            rating = rating,
            comment = comment?.takeIf { it.isNotBlank() },
            createdAt = Instant.now(),
        )
        reviewMap.getOrPut(id) { mutableListOf() }.add(0, review)

        val updated = updatePlace(id) { place ->
            place.copy(rating = place.rating.copy(average = newAverage, count = newCount))
        } ?: current

        addContribution(
            type = ContributionType.REVIEW,
            title = updated.name,
            subtitle = "تقييم $rating نجوم",
        )
        return Result.success(updated.withFavorite(updated.id in favoriteIds.value))
    }

    override suspend fun contributions(): Result<List<Contribution>> {
        delay(150)
        return Result.success(
            contributions.value.sortedByDescending { it.createdAt ?: Instant.EPOCH },
        )
    }

    override suspend fun suggestPlace(draft: PlaceDraft): Result<String> {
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
        return Result.success("تم استلام اقتراح المكان وإرساله للمراجعة.")
    }

    private fun demoUser(): User {
        val items = contributions.value
        val myReviews = reviewMap.values.sumOf { list ->
            list.count { it.authorName == DemoData.user.displayName }
        }
        return DemoData.user.copy(
            stats = UserStats(
                placesAdded = items.count { it.type == ContributionType.PLACE },
                statusReportsCount = items.count { it.type == ContributionType.STATUS },
                reviewsCount = myReviews,
                favoritesCount = favoriteIds.value.size,
            ),
        )
    }

    private fun updatePlace(id: String, transform: (Place) -> Place): Place? {
        var updated: Place? = null
        places.update { current ->
            current.map { place ->
                if (place.id == id) transform(place).also { updated = it } else place
            }
        }
        return updated
    }

    private fun addContribution(
        type: ContributionType,
        title: String,
        subtitle: String?,
        status: String = "approved",
    ) {
        val contribution = Contribution(
            id = "local-${++localSequence}",
            type = type,
            title = title,
            subtitle = subtitle,
            status = status,
            createdAt = Instant.now(),
        )
        contributions.update { listOf(contribution) + it }
    }
}
