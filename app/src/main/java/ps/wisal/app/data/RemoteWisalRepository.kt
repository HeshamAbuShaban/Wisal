package ps.wisal.app.data

import java.io.IOException
import java.time.Instant
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import ps.wisal.app.core.model.Contribution
import ps.wisal.app.core.model.PendingKind
import ps.wisal.app.core.model.PendingPlaceSuggestion
import ps.wisal.app.core.model.PendingQueueItem
import ps.wisal.app.core.model.PendingReport
import ps.wisal.app.core.model.PendingReview
import ps.wisal.app.core.model.PendingStatusReport
import ps.wisal.app.core.model.GazaArea
import ps.wisal.app.core.model.Health
import ps.wisal.app.core.model.Place
import ps.wisal.app.core.model.PlaceDraft
import ps.wisal.app.core.model.PlaceFilters
import ps.wisal.app.core.model.Review
import ps.wisal.app.core.model.ReviewDraft
import ps.wisal.app.core.model.RegisterRules
import ps.wisal.app.core.model.StatusHistoryEntry
import ps.wisal.app.core.model.ReviewRules
import ps.wisal.app.core.model.StatusValue
import ps.wisal.app.core.model.User
import ps.wisal.app.core.model.applyFilters
import ps.wisal.app.core.network.ApiClient
import ps.wisal.app.core.network.ApiException
import ps.wisal.app.core.network.SessionExpiredException
import ps.wisal.app.core.network.dto.AuthDataDto
import ps.wisal.app.core.network.dto.ReportRequest
import ps.wisal.app.core.network.dto.ReviewRequest
import ps.wisal.app.core.network.dto.StatusReportRequest
import ps.wisal.app.core.network.dto.UpdateReviewRequest
import ps.wisal.app.core.network.toContribution
import ps.wisal.app.core.network.toDomain
import ps.wisal.app.core.network.toHistoryEntry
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
    private val reviewFlushMutex = Mutex()
    private val suggestionFlushMutex = Mutex()
    private val reportFlushMutex = Mutex()

    @Volatile
    override var lastPlacesFromCache: Boolean = false
        private set

    @Volatile
    override var lastPlaceFromCache: Boolean = false
        private set

    override suspend fun refreshAreas(): Result<List<GazaArea>> = runApi {
        val constants = api.constants()
        val names = constants.gazaAreas.orEmpty()
            .mapNotNull { it?.trim() }
            .filter { it.isNotBlank() }
        if (names.isEmpty()) {
            DemoData.gazaAreas
        } else {
            names.map { name ->
                DemoData.area(name) ?: GazaArea(
                    name = name,
                    latitude = DEFAULT_GAZA_LAT,
                    longitude = DEFAULT_GAZA_LNG,
                )
            }
        }
    }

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
            val places = page.items.orEmpty()
                .mapNotNull { item ->
                    item.place?.let { place ->
                        place.toDomain(isFavorite = true, isUnavailable = item.isUnavailable == true)
                    }
                }
            favoriteIds.clear()
            places.mapNotNullTo(favoriteIds) { it.id }
            favoritesLoaded = true
            places.sortedBy { it.distanceMeters ?: Int.MAX_VALUE }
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

    override suspend fun submitReview(id: String, review: ReviewDraft): Result<ReviewSubmitResult> {
        val send = runApi {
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
        }
        if (send.isFailure) {
            val error = send.exceptionOrNull()
            val owner = currentOwnerId()
            if (error != null && owner != null && StatusQueuePolicy.shouldQueue(error)) {
                cache.addPendingReview(
                    PendingReview(
                        ownerUserId = owner,
                        placeId = id,
                        rating = review.rating,
                        internetSpeed = review.internetSpeed,
                        quietness = review.quietness,
                        electricityReliability = review.electricityReliability,
                        comment = review.comment?.takeIf { it.isNotBlank() },
                        createdAtMillis = System.currentTimeMillis(),
                    ),
                )
                return Result.success(ReviewSubmitResult.Queued)
            }
            return Result.failure(
                error ?: ApiException("UNKNOWN", "تعذّر إرسال التقييم."),
            )
        }
        val fetched = runApi { fetchPlace(id) }
        if (fetched.isSuccess) {
            return Result.success(ReviewSubmitResult.Sent(fetched.getOrThrow()))
        }
        // The server already accepted the review: never queue it again.
        val cached = cache.places().firstOrNull { it.id == id }
            ?: return Result.failure(
                fetched.exceptionOrNull()
                    ?: ApiException("UNKNOWN", "تعذّر تحديث بيانات المكان."),
            )
        return Result.success(ReviewSubmitResult.Sent(cached))
    }

    override suspend fun updateReview(
        placeId: String,
        reviewId: String,
        review: ReviewDraft,
    ): Result<Place> = runApi {
        ReviewRules.firstError(review)?.let { message ->
            throw ApiException("VALIDATION", message)
        }
        api.updateReview(
            reviewId = reviewId,
            request = UpdateReviewRequest(
                rating = review.rating,
                internetSpeed = review.internetSpeed,
                quietness = review.quietness,
                electricityReliability = review.electricityReliability,
                comment = review.comment?.takeIf { it.isNotBlank() },
            ),
        )
        fetchPlace(placeId)
    }

    override suspend fun deleteReview(placeId: String, reviewId: String): Result<Place> = runApi {
        api.deleteReview(reviewId)
        fetchPlace(placeId)
    }

    override suspend fun pendingReviewCounts(): Map<String, Int> {
        val owner = currentOwnerId() ?: return emptyMap()
        return cache.pendingReviewCounts(owner)
    }

    override suspend fun flushPendingReviews(): Result<ReviewFlushSummary> =
        reviewFlushMutex.withLock {
            val owner = currentOwnerId()
                ?: return@withLock Result.success(ReviewFlushSummary(sent = 0, remaining = 0))
            val queued = cache.pendingReviews(owner)
            var sent = 0
            var dropped = 0
            for (review in queued) {
                if (currentOwnerId() != owner) break
                if (review.ownerUserId.isBlank() || review.ownerUserId != owner) continue
                val result = runApi {
                    api.addReview(
                        id = review.placeId,
                        request = ReviewRequest(
                            rating = review.rating,
                            internetSpeed = review.internetSpeed,
                            quietness = review.quietness,
                            electricityReliability = review.electricityReliability,
                            comment = review.comment?.takeIf { it.isNotBlank() },
                        ),
                    )
                }
                if (result.isSuccess) {
                    cache.removePendingReview(review.id)
                    sent++
                    continue
                }
                when (StatusQueuePolicy.flushAction(result.exceptionOrNull())) {
                    StatusFlushAction.SESSION_EXPIRED ->
                        return@withLock Result.failure(
                            result.exceptionOrNull() ?: SessionExpiredException(),
                        )
                    StatusFlushAction.KEEP_AND_STOP -> break
                    StatusFlushAction.DROP_AND_CONTINUE -> {
                        cache.removePendingReview(review.id)
                        dropped++
                    }
                }
            }
            val remaining = cache.pendingReviewCounts(owner).values.sum()
            Result.success(
                ReviewFlushSummary(sent = sent, remaining = remaining, dropped = dropped),
            )
        }

    override suspend fun statusHistory(id: String): Result<List<StatusHistoryEntry>> = runApi {
        api.statusHistory(id).items.orEmpty().map { it.toHistoryEntry() }
    }

    override suspend fun reportPlace(
        placeId: String,
        details: String?,
    ): Result<ReportSubmitResult> {
        val cleanDetails = details?.trim()?.takeIf { it.isNotBlank() }
        val send = runApi {
            api.submitReport(
                ReportRequest(
                    targetType = "place",
                    targetId = placeId,
                    reasonType = "inaccurate",
                    details = cleanDetails,
                ),
            )
        }
        if (send.isSuccess) return Result.success(ReportSubmitResult.Sent)

        val error = send.exceptionOrNull()
        val owner = currentOwnerId()
        if (error != null && owner != null && StatusQueuePolicy.shouldQueue(error)) {
            cache.addPendingReport(
                PendingReport(
                    ownerUserId = owner,
                    placeId = placeId,
                    details = cleanDetails,
                    createdAtMillis = System.currentTimeMillis(),
                ),
            )
            return Result.success(ReportSubmitResult.Queued)
        }
        return Result.failure(
            error ?: ApiException("UNKNOWN", "تعذّر إرسال البلاغ."),
        )
    }

    override suspend fun flushPendingReports(): Result<PendingFlushSummary> =
        reportFlushMutex.withLock {
            val owner = currentOwnerId()
                ?: return@withLock Result.success(PendingFlushSummary(sent = 0, remaining = 0))
            val queued = cache.pendingReports(owner)
            var sent = 0
            var dropped = 0
            for (report in queued) {
                if (currentOwnerId() != owner) break
                if (report.ownerUserId.isBlank() || report.ownerUserId != owner) continue
                val result = runApi {
                    api.submitReport(
                        ReportRequest(
                            targetType = "place",
                            targetId = report.placeId,
                            reasonType = "inaccurate",
                            details = report.details?.takeIf { it.isNotBlank() },
                        ),
                    )
                }
                if (result.isSuccess) {
                    cache.removePendingReport(report.id)
                    sent++
                    continue
                }
                when (StatusQueuePolicy.flushAction(result.exceptionOrNull())) {
                    StatusFlushAction.SESSION_EXPIRED ->
                        return@withLock Result.failure(
                            result.exceptionOrNull() ?: SessionExpiredException(),
                        )
                    StatusFlushAction.KEEP_AND_STOP -> break
                    StatusFlushAction.DROP_AND_CONTINUE -> {
                        cache.removePendingReport(report.id)
                        dropped++
                    }
                }
            }
            val remaining = cache.pendingReports(owner).size
            Result.success(
                PendingFlushSummary(sent = sent, remaining = remaining, dropped = dropped),
            )
        }

    override suspend fun contributions(): Result<List<Contribution>> {
        val result = runApi {
            val data = api.contributions()
            val names = buildMap {
                cache.places().forEach { put(it.id, it.name) }
                data.places.orEmpty().forEach { place ->
                    place.id?.let { id -> place.name?.let { name -> put(id, name) } }
                }
            }
            buildList {
                data.places.orEmpty().forEach { add(it.toContribution()) }
                data.statusReports.orEmpty().forEach { add(it.toContribution()) }
                data.reviews.orEmpty().forEach { review ->
                    add(review.toContribution(review.placeId?.let(names::get)))
                }
            }.sortedByDescending { it.createdAt ?: Instant.EPOCH }
        }
        result.getOrNull()?.let { fresh ->
            cache.replaceContributions(fresh)
            return Result.success(fresh)
        }
        val error = result.exceptionOrNull()
        if (error is SessionExpiredException) return Result.failure(error)
        val cached = cache.contributions()
        return if (cached.isNotEmpty()) {
            Result.success(cached.sortedByDescending { it.createdAt ?: Instant.EPOCH })
        } else {
            Result.failure(error ?: ApiException("UNKNOWN", "تعذّر تحميل المساهمات."))
        }
    }

    override suspend fun suggestPlace(draft: PlaceDraft): Result<SuggestionResult> {
        if (draft.name.isBlank() || draft.area.isBlank()) {
            return Result.failure(
                ApiException("VALIDATION", "اسم المكان والمنطقة مطلوبان."),
            )
        }
        val send = runApi { api.suggestPlace(draft.toRequest()) }
        if (send.isSuccess) return Result.success(SuggestionResult.Sent)

        val error = send.exceptionOrNull()
        val owner = currentOwnerId()
        if (error != null && owner != null && StatusQueuePolicy.shouldQueue(error)) {
            cache.addPendingPlaceSuggestion(
                PendingPlaceSuggestion(
                    ownerUserId = owner,
                    draft = draft.copy(
                        name = draft.name.trim(),
                        area = draft.area.trim(),
                        landmark = draft.landmark?.trim()?.takeIf { it.isNotBlank() },
                        details = draft.details?.trim()?.takeIf { it.isNotBlank() },
                    ),
                    createdAtMillis = System.currentTimeMillis(),
                ),
            )
            return Result.success(SuggestionResult.Queued)
        }
        return Result.failure(
            error ?: ApiException("UNKNOWN", "تعذّر إرسال اقتراح المكان."),
        )
    }

    override suspend fun flushPendingSuggestions(): Result<PendingFlushSummary> =
        suggestionFlushMutex.withLock {
            val owner = currentOwnerId()
                ?: return@withLock Result.success(PendingFlushSummary(sent = 0, remaining = 0))
            val queued = cache.pendingPlaceSuggestions(owner)
            var sent = 0
            var dropped = 0
            for (suggestion in queued) {
                if (currentOwnerId() != owner) break
                if (suggestion.ownerUserId.isBlank() || suggestion.ownerUserId != owner) continue
                val result = runApi { api.suggestPlace(suggestion.draft.toRequest()) }
                if (result.isSuccess) {
                    cache.removePendingPlaceSuggestion(suggestion.id)
                    sent++
                    continue
                }
                when (StatusQueuePolicy.flushAction(result.exceptionOrNull())) {
                    StatusFlushAction.SESSION_EXPIRED ->
                        return@withLock Result.failure(
                            result.exceptionOrNull() ?: SessionExpiredException(),
                        )
                    StatusFlushAction.KEEP_AND_STOP -> break
                    StatusFlushAction.DROP_AND_CONTINUE -> {
                        cache.removePendingPlaceSuggestion(suggestion.id)
                        dropped++
                    }
                }
            }
            val remaining = cache.pendingPlaceSuggestions(owner).size
            Result.success(
                PendingFlushSummary(sent = sent, remaining = remaining, dropped = dropped),
            )
        }

    override suspend fun pendingQueueItems(): List<PendingQueueItem> {
        val owner = currentOwnerId() ?: return emptyList()
        val placeNames = cache.places().associate { it.id to it.name }
        return buildList {
            cache.pendingStatusReports(owner).forEach { report ->
                add(
                    PendingQueueItem(
                        id = "status-${report.id}",
                        kind = PendingKind.STATUS,
                        title = placeNames[report.placeId] ?: "مكان",
                        subtitle = "كهرباء: ${report.electricity.label} · إنترنت: ${report.internet.label}",
                        createdAtMillis = report.createdAtMillis,
                    ),
                )
            }
            cache.pendingReviews(owner).forEach { review ->
                add(
                    PendingQueueItem(
                        id = "review-${review.id}",
                        kind = PendingKind.REVIEW,
                        title = placeNames[review.placeId] ?: "مكان",
                        subtitle = "تقييم ${review.rating} من 5",
                        createdAtMillis = review.createdAtMillis,
                    ),
                )
            }
            cache.pendingPlaceSuggestions(owner).forEach { suggestion ->
                add(
                    PendingQueueItem(
                        id = "place-${suggestion.id}",
                        kind = PendingKind.PLACE,
                        title = suggestion.draft.name,
                        subtitle = "${suggestion.draft.area} · ${suggestion.draft.category.label}",
                        createdAtMillis = suggestion.createdAtMillis,
                    ),
                )
            }
            cache.pendingReports(owner).forEach { report ->
                add(
                    PendingQueueItem(
                        id = "report-${report.id}",
                        kind = PendingKind.REPORT,
                        title = placeNames[report.placeId] ?: "بلاغ عن مكان",
                        subtitle = report.details ?: "معلومات غير دقيقة",
                        createdAtMillis = report.createdAtMillis,
                    ),
                )
            }
        }.sortedWith(compareBy<PendingQueueItem> { it.createdAtMillis }.thenBy { it.id })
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

    private companion object {
        const val DEFAULT_GAZA_LAT = 31.50
        const val DEFAULT_GAZA_LNG = 34.45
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
