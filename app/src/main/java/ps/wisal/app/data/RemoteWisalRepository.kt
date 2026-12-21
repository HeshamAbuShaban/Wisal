package ps.wisal.app.data

import java.io.IOException
import java.time.Instant
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import ps.wisal.app.core.model.Contribution
import ps.wisal.app.core.model.PendingStatusReport
import ps.wisal.app.core.model.GazaArea
import ps.wisal.app.core.model.Health
import ps.wisal.app.core.model.Place
import ps.wisal.app.core.model.PlaceDraft
import ps.wisal.app.core.model.PlaceFilters
import ps.wisal.app.core.model.Review
import ps.wisal.app.core.model.ReviewDraft
import ps.wisal.app.core.model.RegisterRules
import ps.wisal.app.core.model.ReviewRules
import ps.wisal.app.core.model.StatusValue
import ps.wisal.app.core.model.User
import ps.wisal.app.core.model.applyFilters
import ps.wisal.app.core.network.ApiClient
import ps.wisal.app.core.network.ApiException
import ps.wisal.app.core.network.SessionExpiredException
import ps.wisal.app.core.network.dto.AuthDataDto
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

    /** Serialises flushes so the same report is never sent twice at once. */
    private val flushMutex = Mutex()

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

        completeAuthentication(api.login(identifier, password))
    }

    override suspend fun register(
        displayName: String,
        email: String,
        phone: String,
        password: String,
    ): Result<User> = runApi {
        RegisterRules.firstError(displayName, email, phone, password)?.let { message ->
            throw ApiException("VALIDATION", message)
        }

        completeAuthentication(api.register(displayName, email, phone, password))
    }

    private suspend fun completeAuthentication(auth: AuthDataDto): User {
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
        return user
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
            val places = page.items.orEmpty().mapNotNull { it.place }
            favoriteIds.clear()
            places.mapNotNullTo(favoriteIds) { it.id }
            favoritesLoaded = true
            places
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
        val isFavorite = result?.isFavorite ?: favorite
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
    ): Result<StatusSubmitResult> {
        val send = runApi {
            api.statusReport(
                id = id,
                request = StatusReportRequest(
                    electricity = electricity.apiValue,
                    internet = internet.apiValue,
                    availableSeats = seats,
                    note = note?.takeIf { it.isNotBlank() },
                ),
            )
        }
        if (send.isFailure) {
            val error = send.exceptionOrNull()
            val owner = currentOwnerId()
            // Without a real signed-in account the report is never queued:
            // it could not be attributed, and would be sent as whoever signs
            // in next. The original failure is returned instead.
            if (error != null && owner != null && StatusQueuePolicy.shouldQueue(error)) {
                cache.addPendingStatusReport(
                    PendingStatusReport(
                        ownerUserId = owner,
                        placeId = id,
                        electricity = electricity,
                        internet = internet,
                        seats = seats,
                        note = note?.takeIf { it.isNotBlank() },
                        createdAtMillis = System.currentTimeMillis(),
                    ),
                )
                return Result.success(StatusSubmitResult.Queued)
            }
            return Result.failure(
                error ?: ApiException("UNKNOWN", "تعذّر إرسال تقرير الحالة."),
            )
        }
        val fetched = runApi { fetchPlace(id) }
        if (fetched.isSuccess) {
            return Result.success(StatusSubmitResult.Sent(fetched.getOrThrow()))
        }
        // The server already accepted the report: a failure to refresh the
        // place must never queue it again and cause a duplicate send.
        val cached = cache.places().firstOrNull { it.id == id }
            ?: return Result.failure(
                fetched.exceptionOrNull()
                    ?: ApiException("UNKNOWN", "تعذّر تحديث بيانات المكان."),
            )
        return Result.success(StatusSubmitResult.Sent(cached))
    }

    override suspend fun pendingStatusCounts(): Map<String, Int> {
        val owner = currentOwnerId() ?: return emptyMap()
        return cache.pendingStatusCounts(owner)
    }

    override suspend fun flushPendingStatusReports(): Result<StatusFlushSummary> =
        flushMutex.withLock {
            val owner = currentOwnerId()
                ?: return@withLock Result.success(StatusFlushSummary(sent = 0, remaining = 0))
            val queued = cache.pendingStatusReports(owner)
            var sent = 0
            var dropped = 0
            for (report in queued) {
                // Stop if the account changed or signed out since the last row:
                // a report is only ever sent for the account that wrote it.
                if (currentOwnerId() != owner) break
                if (report.ownerUserId.isBlank() || report.ownerUserId != owner) continue
                val result = runApi {
                    api.statusReport(
                        id = report.placeId,
                        request = StatusReportRequest(
                            electricity = report.electricity.apiValue,
                            internet = report.internet.apiValue,
                            availableSeats = report.seats,
                            note = report.note?.takeIf { it.isNotBlank() },
                        ),
                    )
                }
                if (result.isSuccess) {
                    cache.removePendingStatusReport(report.id)
                    sent++
                    continue
                }
                when (StatusQueuePolicy.flushAction(result.exceptionOrNull())) {
                    StatusFlushAction.SESSION_EXPIRED ->
                        return@withLock Result.failure(
                            result.exceptionOrNull() ?: SessionExpiredException(),
                        )
                    // Network down, 429 or 5xx: the next report would fail the
                    // same way, so keep everything and stop this pass.
                    StatusFlushAction.KEEP_AND_STOP -> break
                    // The server rejected this report for good (400/403/404/
                    // 422): drop it so it cannot block the queue forever, and
                    // let the ViewModel tell the user once.
                    StatusFlushAction.DROP_AND_CONTINUE -> {
                        cache.removePendingStatusReport(report.id)
                        dropped++
                    }
                }
            }
            val remaining = cache.pendingStatusCounts(owner).values.sum()
            Result.success(
                StatusFlushSummary(sent = sent, remaining = remaining, dropped = dropped),
            )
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

    /** Id of the signed-in account, or null when nobody (or no id) is signed in. */
    private fun currentOwnerId(): String? =
        sessionStore.currentUser()?.id?.takeIf { it.isNotBlank() }

    private suspend fun fetchPlace(id: String): Place {
        val dto = api.place(id).place
            ?: throw ApiException("NOT_FOUND", "المكان غير موجود.")
        return dto.toDomain(isFavorite = dto.id?.let { it in favoriteIds } == true)
    }

    private suspend fun ensureFavorites() {
        if (favoritesLoaded) return
        val page = runCatching { api.favorites() }.getOrNull() ?: return
        favoriteIds.clear()
        page.items.orEmpty().mapNotNull { it.place }.mapNotNullTo(favoriteIds) { it.id }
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
