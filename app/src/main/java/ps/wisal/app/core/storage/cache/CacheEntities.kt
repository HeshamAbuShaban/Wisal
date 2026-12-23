package ps.wisal.app.core.storage.cache

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Flat snapshot of a [ps.wisal.app.core.model.Place] for the local cache.
 * Denormalised on purpose: the cache only needs to rebuild the domain model,
 * never to be queried in joins.
 */
@Entity(tableName = "places", primaryKeys = ["id", "origin"])
data class PlaceEntity(
    val id: String,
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
    /** Flag from the favorites list: the place was hidden or removed from the public list. */
    val isUnavailable: Boolean,
    val cachedAtMillis: Long,
    /** "demo" or "real": the two modes never share cached rows. */
    val origin: String,
)

@Entity(tableName = "contributions", primaryKeys = ["id", "origin"])
data class ContributionEntity(
    val id: String,
    val type: String,
    val title: String,
    val subtitle: String?,
    val status: String?,
    val createdAtMillis: Long?,
    /** "demo" or "real": the two modes never share cached rows. */
    val origin: String,
)

@Dao
interface PlaceDao {
    @Query(
        "SELECT * FROM places WHERE origin = :origin " +
            "ORDER BY (distanceMeters IS NULL), distanceMeters ASC",
    )
    suspend fun all(origin: String): List<PlaceEntity>

    @Query(
        "SELECT * FROM places WHERE origin = :origin AND isFavorite = 1 " +
            "ORDER BY (distanceMeters IS NULL), distanceMeters ASC",
    )
    suspend fun favorites(origin: String): List<PlaceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(places: List<PlaceEntity>)

    @Query("UPDATE places SET isFavorite = :favorite WHERE id = :id AND origin = :origin")
    suspend fun setFavorite(id: String, favorite: Boolean, origin: String)

    @Query("DELETE FROM places WHERE origin = :origin")
    suspend fun clear(origin: String)
}

/**
 * A status report saved while the network was unavailable. Sent in order on
 * the next flush and deleted only after the server accepts it or rejects it
 * permanently. [ownerUserId] ties the row to the account that wrote it; rows
 * are only ever read, counted and sent for the signed-in account.
 */
@Entity(tableName = "pending_status_reports")
data class PendingStatusReportEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ownerUserId: String,
    val placeId: String,
    val electricity: String,
    val internet: String,
    val seats: Int?,
    val note: String?,
    val createdAt: Long,
)

/** Projection for counting queued reports per place for one account. */
data class PendingPlaceCount(
    val placeId: String,
    val count: Int,
)

@Dao
interface PendingStatusReportDao {
    @Query(
        "SELECT * FROM pending_status_reports WHERE ownerUserId = :ownerUserId " +
            "ORDER BY createdAt ASC, id ASC",
    )
    suspend fun all(ownerUserId: String): List<PendingStatusReportEntity>

    @Query(
        "SELECT placeId, COUNT(*) AS count FROM pending_status_reports " +
            "WHERE ownerUserId = :ownerUserId GROUP BY placeId",
    )
    suspend fun counts(ownerUserId: String): List<PendingPlaceCount>

    @Insert
    suspend fun insert(report: PendingStatusReportEntity): Long

    @Query("DELETE FROM pending_status_reports WHERE id = :id")
    suspend fun delete(id: Long)
}

/**
 * Flat snapshot of one review for the local (demo) cache, scoped per origin.
 * Mirrors [PlaceEntity]: the cache only rebuilds domain models.
 */
@Entity(tableName = "reviews", primaryKeys = ["id", "origin"])
data class ReviewEntity(
    val id: String,
    val placeId: String,
    val authorName: String,
    val authorId: String?,
    val rating: Int,
    val comment: String?,
    val createdAtMillis: Long?,
    val internetSpeed: Int?,
    val quietness: Int?,
    val electricityReliability: Int?,
    val origin: String,
)

@Dao
interface ReviewDao {
    @Query(
        "SELECT * FROM reviews WHERE placeId = :placeId AND origin = :origin " +
            "ORDER BY (createdAtMillis IS NULL), createdAtMillis DESC",
    )
    suspend fun forPlace(placeId: String, origin: String): List<ReviewEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(reviews: List<ReviewEntity>)

    @Query("DELETE FROM reviews WHERE placeId = :placeId AND origin = :origin")
    suspend fun deleteForPlace(placeId: String, origin: String)

    @Query("DELETE FROM reviews WHERE id = :id AND origin = :origin")
    suspend fun delete(id: String, origin: String)
}

/**
 * A review written while the network was unavailable. Same owner scoping as
 * the status queue: it is only read, counted and sent for the account that
 * wrote it, and it is deleted only after the server accepts it or rejects it
 * for good.
 */
@Entity(tableName = "pending_reviews")
data class PendingReviewEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ownerUserId: String,
    val placeId: String,
    val rating: Int,
    val internetSpeed: Int,
    val quietness: Int,
    val electricityReliability: Int,
    val comment: String?,
    val createdAt: Long,
)

/** Projection for counting queued reviews per place for one account. */
data class PendingReviewCount(
    val placeId: String,
    val count: Int,
)

@Dao
interface PendingReviewDao {
    @Query(
        "SELECT * FROM pending_reviews WHERE ownerUserId = :ownerUserId " +
            "ORDER BY createdAt ASC, id ASC",
    )
    suspend fun all(ownerUserId: String): List<PendingReviewEntity>

    @Query(
        "SELECT placeId, COUNT(*) AS count FROM pending_reviews " +
            "WHERE ownerUserId = :ownerUserId GROUP BY placeId",
    )
    suspend fun counts(ownerUserId: String): List<PendingReviewCount>

    @Insert
    suspend fun insert(review: PendingReviewEntity): Long

    @Query("DELETE FROM pending_reviews WHERE id = :id")
    suspend fun delete(id: Long)
}

/** A suggested place saved while the network was unavailable. */
@Entity(tableName = "pending_place_suggestions")
data class PendingPlaceSuggestionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ownerUserId: String,
    val name: String,
    val category: String,
    val area: String,
    val landmark: String?,
    val details: String?,
    val internet: Boolean,
    val electricity: Boolean,
    val charging: Boolean,
    val workspace: Boolean,
    val latitude: Double?,
    val longitude: Double?,
    val createdAt: Long,
)

@Dao
interface PendingPlaceSuggestionDao {
    @Query(
        "SELECT * FROM pending_place_suggestions WHERE ownerUserId = :ownerUserId " +
            "ORDER BY createdAt ASC, id ASC",
    )
    suspend fun all(ownerUserId: String): List<PendingPlaceSuggestionEntity>

    @Insert
    suspend fun insert(suggestion: PendingPlaceSuggestionEntity): Long

    @Query("DELETE FROM pending_place_suggestions WHERE id = :id")
    suspend fun delete(id: Long)
}

/** A place report saved while the network was unavailable. */
@Entity(tableName = "pending_reports")
data class PendingReportEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ownerUserId: String,
    val placeId: String,
    val details: String?,
    val createdAt: Long,
)

@Dao
interface PendingReportDao {
    @Query(
        "SELECT * FROM pending_reports WHERE ownerUserId = :ownerUserId " +
            "ORDER BY createdAt ASC, id ASC",
    )
    suspend fun all(ownerUserId: String): List<PendingReportEntity>

    @Insert
    suspend fun insert(report: PendingReportEntity): Long

    @Query("DELETE FROM pending_reports WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface ContributionDao {
    @Query("SELECT * FROM contributions WHERE origin = :origin ORDER BY createdAtMillis DESC")
    suspend fun all(origin: String): List<ContributionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(contributions: List<ContributionEntity>)

    @Query("DELETE FROM contributions WHERE origin = :origin")
    suspend fun clear(origin: String)
}

@Database(
    entities = [
        PlaceEntity::class,
        ContributionEntity::class,
        PendingStatusReportEntity::class,
        PendingReviewEntity::class,
        ReviewEntity::class,
        PendingPlaceSuggestionEntity::class,
        PendingReportEntity::class,
    ],
    version = 6,
    exportSchema = false,
)
abstract class WisalDatabase : RoomDatabase() {
    abstract fun placeDao(): PlaceDao
    abstract fun contributionDao(): ContributionDao
    abstract fun pendingStatusReportDao(): PendingStatusReportDao
    abstract fun pendingReviewDao(): PendingReviewDao
    abstract fun pendingPlaceSuggestionDao(): PendingPlaceSuggestionDao
    abstract fun pendingReportDao(): PendingReportDao
    abstract fun reviewDao(): ReviewDao

    companion object {
        const val NAME = "wisal-cache.db"

        /**
         * Adds only the queue table; existing cached places, favorites and
         * contributions are kept. Destructive fallback is never allowed.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `pending_status_reports` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`placeId` TEXT NOT NULL, " +
                        "`electricity` TEXT NOT NULL, " +
                        "`internet` TEXT NOT NULL, " +
                        "`seats` INTEGER, " +
                        "`note` TEXT, " +
                        "`createdAt` INTEGER NOT NULL)",
                )
            }
        }

        /**
         * Adds the account that owns each queued report. Rows written before
         * ownership existed cannot be attributed to any account, so they are
         * deleted here: the queue was never released with real data, and
         * sending an unattributed report as the next user to sign in would mix
         * accounts. Everything else in the cache is kept; destructive fallback
         * is not allowed.
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `pending_status_reports` " +
                        "ADD COLUMN `ownerUserId` TEXT NOT NULL DEFAULT ''",
                )
                db.execSQL("DELETE FROM `pending_status_reports` WHERE `ownerUserId` = ''")
            }
        }

        /**
         * Scopes cached places and contributions to their mode ("demo" or
         * "real") so switching modes can never show demo rows as real data.
         * Rows written before the mode existed are dropped here instead of
         * being attributed to the wrong side; the cache refills from the server
         * or the demo seed. The pending-report queue and its owner are kept.
         */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS `places`")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `places` (" +
                        "`id` TEXT NOT NULL, `name` TEXT NOT NULL, `category` TEXT NOT NULL, " +
                        "`area` TEXT NOT NULL, `landmark` TEXT, `details` TEXT, " +
                        "`latitude` REAL, `longitude` REAL, `distanceMeters` INTEGER, " +
                        "`internet` INTEGER NOT NULL, `electricity` INTEGER NOT NULL, " +
                        "`charging` INTEGER NOT NULL, `workspace` INTEGER NOT NULL, " +
                        "`statusElectricity` TEXT NOT NULL, `statusInternet` TEXT NOT NULL, " +
                        "`availableSeats` INTEGER, `reportedAtMillis` INTEGER, " +
                        "`isStale` INTEGER NOT NULL, `confirmations` INTEGER NOT NULL, " +
                        "`hasConflict` INTEGER NOT NULL, `ratingAverage` REAL NOT NULL, " +
                        "`ratingCount` INTEGER NOT NULL, `primaryPhoto` TEXT, " +
                        "`disclaimer` TEXT, `isFavorite` INTEGER NOT NULL, " +
                        "`cachedAtMillis` INTEGER NOT NULL, `origin` TEXT NOT NULL, " +
                        "PRIMARY KEY(`id`, `origin`))",
                )
                db.execSQL("DROP TABLE IF EXISTS `contributions`")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `contributions` (" +
                        "`id` TEXT NOT NULL, `type` TEXT NOT NULL, `title` TEXT NOT NULL, " +
                        "`subtitle` TEXT, `status` TEXT, `createdAtMillis` INTEGER, " +
                        "`origin` TEXT NOT NULL, PRIMARY KEY(`id`, `origin`))",
                )
            }
        }

        /**
         * Adds the offline place-suggestion and report queues. Existing
         * places, favorites, contributions, reviews and the status/review
         * queues are kept; destructive fallback is not allowed.
         */
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `pending_place_suggestions` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`ownerUserId` TEXT NOT NULL, `name` TEXT NOT NULL, " +
                        "`category` TEXT NOT NULL, `area` TEXT NOT NULL, " +
                        "`landmark` TEXT, `details` TEXT, " +
                        "`internet` INTEGER NOT NULL, `electricity` INTEGER NOT NULL, " +
                        "`charging` INTEGER NOT NULL, `workspace` INTEGER NOT NULL, " +
                        "`latitude` REAL, `longitude` REAL, " +
                        "`createdAt` INTEGER NOT NULL)",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `pending_reports` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`ownerUserId` TEXT NOT NULL, `placeId` TEXT NOT NULL, " +
                        "`details` TEXT, `createdAt` INTEGER NOT NULL)",
                )
            }
        }

        /**
         * Adds the cached favorite-availability flag and the offline review
         * queue. Existing places, favorites, contributions and queued status
         * reports are kept; destructive fallback is not allowed.
         */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `places` " +
                        "ADD COLUMN `isUnavailable` INTEGER NOT NULL DEFAULT 0",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `pending_reviews` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`ownerUserId` TEXT NOT NULL, `placeId` TEXT NOT NULL, " +
                        "`rating` INTEGER NOT NULL, `internetSpeed` INTEGER NOT NULL, " +
                        "`quietness` INTEGER NOT NULL, " +
                        "`electricityReliability` INTEGER NOT NULL, `comment` TEXT, " +
                        "`createdAt` INTEGER NOT NULL)",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `reviews` (" +
                        "`id` TEXT NOT NULL, `placeId` TEXT NOT NULL, " +
                        "`authorName` TEXT NOT NULL, `authorId` TEXT, " +
                        "`rating` INTEGER NOT NULL, `comment` TEXT, " +
                        "`createdAtMillis` INTEGER, `internetSpeed` INTEGER, " +
                        "`quietness` INTEGER, `electricityReliability` INTEGER, " +
                        "`origin` TEXT NOT NULL, PRIMARY KEY(`id`, `origin`))",
                )
            }
        }
    }
}
