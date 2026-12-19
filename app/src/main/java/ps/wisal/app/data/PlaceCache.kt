package ps.wisal.app.data

import java.time.Instant
import ps.wisal.app.core.model.Contribution
import ps.wisal.app.core.model.PendingStatusReport
import ps.wisal.app.core.model.Place
import ps.wisal.app.core.storage.cache.WisalDatabase
import ps.wisal.app.core.storage.cache.toContribution
import ps.wisal.app.core.storage.cache.toDomain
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

    suspend fun pendingStatusReports(ownerUserId: String): List<PendingStatusReport>
    suspend fun pendingStatusCounts(ownerUserId: String): Map<String, Int>
    suspend fun addPendingStatusReport(report: PendingStatusReport)
    suspend fun removePendingStatusReport(id: Long)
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
}

/** Backs unit tests and any host without a writable Room database. */
class InMemoryPlaceCache : PlaceCache {
    private val storedPlaces = LinkedHashMap<String, Place>()
    private val storedContributions = LinkedHashMap<String, Contribution>()
    private val storedPending = LinkedHashMap<Long, PendingStatusReport>()
    private var nextPendingId = 1L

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

    override suspend fun pendingStatusReports(ownerUserId: String): List<PendingStatusReport> =
        if (ownerUserId.isBlank()) {
            emptyList()
        } else {
            storedPending.values
                .filter { it.ownerUserId == ownerUserId }
                .sortedWith(
                    compareBy<PendingStatusReport> { it.createdAtMillis }.thenBy { it.id },
                )
        }

    override suspend fun pendingStatusCounts(ownerUserId: String): Map<String, Int> =
        if (ownerUserId.isBlank()) {
            emptyMap()
        } else {
            storedPending.values
                .filter { it.ownerUserId == ownerUserId }
                .groupingBy { it.placeId }
                .eachCount()
        }

    override suspend fun addPendingStatusReport(report: PendingStatusReport) {
        val id = if (report.id > 0) report.id else nextPendingId++
        storedPending[id] = report.copy(id = id)
    }

    override suspend fun removePendingStatusReport(id: Long) {
        storedPending.remove(id)
    }
}
