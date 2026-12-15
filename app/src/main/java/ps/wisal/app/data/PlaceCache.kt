package ps.wisal.app.data

import java.time.Instant
import ps.wisal.app.core.model.Contribution
import ps.wisal.app.core.model.Place
import ps.wisal.app.core.storage.cache.WisalDatabase
import ps.wisal.app.core.storage.cache.toContribution
import ps.wisal.app.core.storage.cache.toEntity
import ps.wisal.app.core.storage.cache.toPlace

/**
 * Local-first storage for the pieces of state that must survive process death:
 * the last known places, the user's favorites and their contributions.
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
}

class RoomPlaceCache(private val database: WisalDatabase) : PlaceCache {
    override suspend fun places(): List<Place> =
        database.placeDao().all().map { it.toPlace() }

    override suspend fun savePlaces(places: List<Place>) {
        val now = Instant.now()
        database.placeDao().upsert(places.map { it.toEntity(now) })
    }

    override suspend fun favorites(): List<Place> =
        database.placeDao().favorites().map { it.toPlace() }

    override suspend fun saveFavorites(places: List<Place>) {
        val now = Instant.now()
        database.placeDao().upsert(places.map { it.toEntity(now).copy(isFavorite = true) })
    }

    override suspend fun setFavorite(id: String, favorite: Boolean) {
        database.placeDao().setFavorite(id, favorite)
    }

    override suspend fun contributions(): List<Contribution> =
        database.contributionDao().all().map { it.toContribution() }

    override suspend fun addContribution(contribution: Contribution) {
        database.contributionDao().upsert(listOf(contribution.toEntity()))
    }
}

/** Backs unit tests and any host without a writable Room database. */
class InMemoryPlaceCache : PlaceCache {
    private val storedPlaces = LinkedHashMap<String, Place>()
    private val storedContributions = LinkedHashMap<String, Contribution>()

    override suspend fun places(): List<Place> = storedPlaces.values.toList()

    override suspend fun savePlaces(places: List<Place>) {
        places.forEach { storedPlaces[it.id] = it }
    }

    override suspend fun favorites(): List<Place> =
        storedPlaces.values.filter { it.isFavorite }

    override suspend fun saveFavorites(places: List<Place>) {
        places.forEach { storedPlaces[it.id] = it.withFavorite(true) }
    }

    override suspend fun setFavorite(id: String, favorite: Boolean) {
        storedPlaces[id]?.let { storedPlaces[id] = it.withFavorite(favorite) }
    }

    override suspend fun contributions(): List<Contribution> =
        storedContributions.values.sortedByDescending { it.createdAt ?: Instant.EPOCH }

    override suspend fun addContribution(contribution: Contribution) {
        storedContributions[contribution.id] = contribution
    }
}
