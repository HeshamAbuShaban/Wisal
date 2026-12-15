package ps.wisal.app.core.storage.cache

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase

/**
 * Flat snapshot of a [ps.wisal.app.core.model.Place] for the local cache.
 * Denormalised on purpose: the cache only needs to rebuild the domain model,
 * never to be queried in joins.
 */
@Entity(tableName = "places")
data class PlaceEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val area: String,
    val landmark: String?,
    val details: String?,
    val latitude: Double?,
    val longitude: Double?,
    val distanceMeters: Int?,
    val internet: Boolean,
    val electricity: Boolean,
    val charging: Boolean,
    val workspace: Boolean,
    val statusElectricity: String,
    val statusInternet: String,
    val availableSeats: Int?,
    val reportedAtMillis: Long?,
    val isStale: Boolean,
    val confirmations: Int,
    val hasConflict: Boolean,
    val ratingAverage: Double,
    val ratingCount: Int,
    val primaryPhoto: String?,
    val disclaimer: String?,
    val isFavorite: Boolean,
    val cachedAtMillis: Long,
)

@Entity(tableName = "contributions")
data class ContributionEntity(
    @PrimaryKey val id: String,
    val type: String,
    val title: String,
    val subtitle: String?,
    val status: String?,
    val createdAtMillis: Long?,
)

@Dao
interface PlaceDao {
    @Query("SELECT * FROM places ORDER BY (distanceMeters IS NULL), distanceMeters ASC")
    suspend fun all(): List<PlaceEntity>

    @Query("SELECT * FROM places WHERE isFavorite = 1 ORDER BY (distanceMeters IS NULL), distanceMeters ASC")
    suspend fun favorites(): List<PlaceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(places: List<PlaceEntity>)

    @Query("UPDATE places SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: String, favorite: Boolean)

    @Query("DELETE FROM places")
    suspend fun clear()
}

@Dao
interface ContributionDao {
    @Query("SELECT * FROM contributions ORDER BY createdAtMillis DESC")
    suspend fun all(): List<ContributionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(contributions: List<ContributionEntity>)

    @Query("DELETE FROM contributions")
    suspend fun clear()
}

@Database(
    entities = [PlaceEntity::class, ContributionEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class WisalDatabase : RoomDatabase() {
    abstract fun placeDao(): PlaceDao
    abstract fun contributionDao(): ContributionDao

    companion object {
        const val NAME = "wisal-cache.db"
    }
}
