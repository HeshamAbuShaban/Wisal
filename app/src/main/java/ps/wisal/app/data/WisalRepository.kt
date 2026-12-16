package ps.wisal.app.data

import ps.wisal.app.core.model.Contribution
import ps.wisal.app.core.model.GazaArea
import ps.wisal.app.core.model.Health
import ps.wisal.app.core.model.Place
import ps.wisal.app.core.model.PlaceDraft
import ps.wisal.app.core.model.PlaceFilters
import ps.wisal.app.core.model.Review
import ps.wisal.app.core.model.ReviewDraft
import ps.wisal.app.core.model.StatusValue
import ps.wisal.app.core.model.User

interface WisalRepository {
    val areas: List<GazaArea>

    suspend fun health(): Result<Health>
    suspend fun login(identifier: String, password: String): Result<User>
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
    ): Result<Place>

    suspend fun reviews(id: String): Result<List<Review>>
    suspend fun submitReview(id: String, review: ReviewDraft): Result<Place>

    suspend fun contributions(): Result<List<Contribution>>
    suspend fun suggestPlace(draft: PlaceDraft): Result<String>
}
