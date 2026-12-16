package ps.wisal.app.data

import java.io.IOException
import java.time.Instant
import kotlinx.coroutines.CancellationException
import ps.wisal.app.core.model.Contribution
import ps.wisal.app.core.model.GazaArea
import ps.wisal.app.core.model.Health
import ps.wisal.app.core.model.Place
import ps.wisal.app.core.model.PlaceDraft
import ps.wisal.app.core.model.PlaceFilters
import ps.wisal.app.core.model.Review
import ps.wisal.app.core.model.ReviewDraft
import ps.wisal.app.core.model.ReviewRules
import ps.wisal.app.core.model.StatusValue
import ps.wisal.app.core.model.User
import ps.wisal.app.core.model.applyFilters
import ps.wisal.app.core.network.ApiClient
import ps.wisal.app.core.network.ApiException
import ps.wisal.app.core.network.SessionExpiredException
import ps.wisal.app.core.network.dto.ReviewRequest
import ps.wisal.app.core.network.dto.StatusReportRequest
import ps.wisal.app.core.network.toContribution
import ps.wisal.app.core.network.toDomain
import ps.wisal.app.core.network.toRequest
import ps.wisal.app.core.storage.SessionHandle

class RemoteWisalRepository(
    private val api: ApiClient,
    private val sessionStore: SessionHandle,
    private val cache: PlaceCache = InMemoryPlaceCache(),
) : WisalRepository {
    override val areas: List<GazaArea> = DemoData.gazaAreas

    private val favoriteIds = mutableSetOf<String>()
    private var favoritesLoaded = false

    @Volatile
    override var lastPlacesFromCache: Boolean = false
        private set

    @Volatile
    override var lastPlaceFromCache: Boolean = false
        private set

    override suspend fun health(): Result<Health> = runApi {
        val data = api.health()
        Health(
            status = data.status ?: "unknown",
            database = data.database ?: "unknown",
            version = data.version.orEmpty(),
        )
    }

    override suspend fun login(identifier: String, password: String): Result<User> = runApi {
        if (identifier.isBlank() || password.isBlank()) {
            throw ApiException("VALIDATION", "أدخل البريد أو رقم الهاتف وكلمة المرور.")
        }

        val auth = api.login(identifier, password)
        val userDto = auth.user ?: throw ApiException("BAD_RESPONSE", "لم تصل بيانات الحساب.")
        val tokens = auth.tokens ?: throw ApiException("BAD_RESPONSE", "لم تصل رموز الجلسة.")
        val accessToken = tokens.accessToken
            ?: throw ApiException("BAD_RESPONSE", "لم يصل رمز الوصول.")

        sessionStore.save(
            user = userDto.toDomain(),
            accessToken = accessToken,
            refreshToken = tokens.refreshToken,
        )
        favoritesLoaded = false
        ensureFavorites()

        val me = runCatching { api.me() }.getOrNull()
        val user = (me?.user ?: userDto).toDomain(me?.stats)
        sessionStore.saveUser(user)
        user
    }

    override suspend fun demoLogin(): Result<User> = Result.failure(
        ApiException("DEMO_UNAVAILABLE", "الوضع التجريبي غير مفعّل حالياً."),
    )

    override suspend fun profile(): Result<User> = runApi {
        val me = api.me()
        val userDto = me.user ?: throw ApiException("BAD_RESPONSE", "لم تصل بيانات الحساب.")
        val user = userDto.toDomain(me.stats)
        sessionStore.saveUser(user)
        user
    }

    override suspend fun logout(): Result<Unit> {
        runCatching { api.logout() }
        sessionStore.clear()
        favoriteIds.clear()
        favoritesLoaded = false
        return Result.success(Unit)
    }

    override suspend fun loadPlaces(
        filters: PlaceFilters,
        cursor: String?,
    ): Result<PlacePage> {
        lastPlacesFromCache = false
        val remote = runApi {
            ensureFavorites()
            val page = api.places(
                query = filters.query,
                category = filters.category?.apiValue,
                area = filters.area,
                service = filters.services.firstOrNull()?.apiKey,
                availableNow = filters.availableNow,
                cursor = cursor,
            )
            val result = page.items.orEmpty()
                .map { dto -> dto.toDomain(isFavorite = dto.id?.let { it in favoriteIds } == true) }
                .applyFilters(filters)
                .sortedWith(
                    compareBy<Place> { it.distanceMeters ?: Int.MAX_VALUE }
                        .thenByDescending { it.rating.average },
                )
            cache.savePlaces(result)
            val pagination = page.pagination
            PlacePage(
                items = result,
                hasMore = pagination?.hasMore == true,
                nextCursor = pagination?.nextCursor,
            )
        }
        if (remote.isSuccess) return remote

        val cached = cache.places()
            .applyFilters(filters)
            .sortedWith(
                compareBy<Place> { it.distanceMeters ?: Int.MAX_VALUE }
                    .thenByDescending { it.rating.average },
            )
        val decision = CacheFallback.decide(
            error = remote.exceptionOrNull(),
            cached = cached,
            firstPage = cursor == null,
        )
        return when (decision) {
            CacheFallback.Decision.CACHE -> {
                lastPlacesFromCache = true
                Result.success(PlacePage(items = cached, hasMore = false, nextCursor = null))
            }
            else -> remote
        }
    }

    override suspend fun getPlace(id: String): Result<Place> {
        lastPlaceFromCache = false
        val remote = runApi {
            ensureFavorites()
            fetchPlace(id)
        }
        if (remote.isSuccess) return remote

        val cached = cache.places().firstOrNull { it.id == id }
        val fallback = CacheFallback.decide(remote.exceptionOrNull(), listOfNotNull(cached))
        return if (fallback == CacheFallback.Decision.CACHE && cached != null) {
            lastPlaceFromCache = true
            Result.success(cached)
        } else {
            remote
        }
    }

    override suspend fun favorites(): Result<List<Place>> {
        val remote = runApi {
            val page = api.favorites()
            favoriteIds.clear()
            page.items.orEmpty().mapNotNullTo(favoriteIds) { it.id }
            favoritesLoaded = true
            page.items.orEmpty()
                .map { it.toDomain(isFavorite = true) }
                .sortedBy { it.distanceMeters ?: Int.MAX_VALUE }
        }

        // Favorites are the user's own list, not a community report, so serving
        // the last saved copy offline claims no freshness. Places and statuses are
        // deliberately NOT served from cache here: showing a cached status as
        // current would be the dishonest move the app exists to avoid.
        if (remote.isSuccess) {
            cache.saveFavorites(remote.getOrThrow())
            return remote
        }
        // An expired session is not a network problem: let it reach the ViewModel
        // so the user is sent back to Auth instead of silently seeing old data.
        if (remote.exceptionOrNull() is SessionExpiredException) return remote
        val cached = cache.favorites().sortedBy { it.distanceMeters ?: Int.MAX_VALUE }
        return if (cached.isEmpty()) remote else Result.success(cached)
    }

    override suspend fun setFavorite(id: String, favorite: Boolean): Result<Boolean> = runApi {
        val result = if (favorite) api.addFavorite(id) else api.removeFavorite(id)
        val isFavorite = result.isFavorite ?: favorite
        if (isFavorite) favoriteIds.add(id) else favoriteIds.remove(id)
        cache.setFavorite(id, isFavorite)
        isFavorite
    }

    override suspend fun confirmStatus(id: String): Result<Place> = runApi {
        api.confirmStatus(id)
        fetchPlace(id)
    }

    override suspend fun submitStatus(
        id: String,
        electricity: StatusValue,
        internet: StatusValue,
        seats: Int?,
        note: String?,
    ): Result<Place> = runApi {
        api.statusReport(
            id = id,
            request = StatusReportRequest(
                electricity = electricity.apiValue,
                internet = internet.apiValue,
                availableSeats = seats,
                note = note?.takeIf { it.isNotBlank() },
            ),
        )
        fetchPlace(id)
    }

    override suspend fun reviews(id: String): Result<List<Review>> = runApi {
        api.reviews(id).items.orEmpty().map { it.toDomain() }
    }

    override suspend fun submitReview(id: String, review: ReviewDraft): Result<Place> = runApi {
        ReviewRules.firstError(review)?.let { message ->
            throw ApiException("VALIDATION", message)
        }
        api.addReview(
            id = id,
            request = ReviewRequest(
                rating = review.rating,
                internetSpeed = review.internetSpeed,
                quietness = review.quietness,
                electricityReliability = review.electricityReliability,
                comment = review.comment?.takeIf { it.isNotBlank() },
            ),
        )
        fetchPlace(id)
    }

    override suspend fun contributions(): Result<List<Contribution>> = runApi {
        val data = api.contributions()
        buildList {
            data.places.orEmpty().forEach { add(it.toContribution()) }
            data.statusReports.orEmpty().forEach { add(it.toContribution()) }
        }.sortedByDescending { it.createdAt ?: Instant.EPOCH }
    }

    override suspend fun suggestPlace(draft: PlaceDraft): Result<String> = runApi {
        if (draft.name.isBlank() || draft.area.isBlank()) {
            throw ApiException("VALIDATION", "اسم المكان والمنطقة مطلوبان.")
        }
        api.suggestPlace(draft.toRequest())
        "تم استلام اقتراح المكان وإرساله للمراجعة."
    }

    private suspend fun fetchPlace(id: String): Place {
        val dto = api.place(id).place
            ?: throw ApiException("NOT_FOUND", "المكان غير موجود.")
        return dto.toDomain(isFavorite = dto.id?.let { it in favoriteIds } == true)
    }

    private suspend fun ensureFavorites() {
        if (favoritesLoaded) return
        val page = runCatching { api.favorites() }.getOrNull() ?: return
        favoriteIds.clear()
        page.items.orEmpty().mapNotNullTo(favoriteIds) { it.id }
        favoritesLoaded = true
    }

    private suspend fun <T> runApi(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        Result.failure(error.asApiException())
    }

    private fun Throwable.asApiException(): ApiException = when (this) {
        is ApiException -> this
        is IOException -> ApiException(
            code = "NETWORK_ERROR",
            message = "تعذّر الاتصال بالخادم. تحقق من الشبكة وحاول مجدداً.",
        )
        else -> ApiException(
            code = "UNKNOWN",
            message = message ?: "حدث خطأ غير متوقع.",
        )
    }
}
