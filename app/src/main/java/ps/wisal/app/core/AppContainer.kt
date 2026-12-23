package ps.wisal.app.core

import android.content.Context
import androidx.room.Room
import ps.wisal.app.BuildConfig
import ps.wisal.app.core.network.ApiClient
import ps.wisal.app.core.storage.PlaceDraftStore
import ps.wisal.app.core.storage.SessionStore
import ps.wisal.app.core.storage.SettingsStore
import ps.wisal.app.core.storage.cache.WisalDatabase
import ps.wisal.app.data.DemoWisalRepository
import ps.wisal.app.data.ORIGIN_DEMO
import ps.wisal.app.data.ORIGIN_REAL
import ps.wisal.app.data.RemoteWisalRepository
import ps.wisal.app.data.RoomPlaceCache
import ps.wisal.app.data.WisalRepository

class AppContainer(context: Context) {
    val sessionStore = SessionStore(context)
    val settingsStore = SettingsStore(context)
    val draftStore = PlaceDraftStore(context)

    private val database: WisalDatabase = Room.databaseBuilder(
        context.applicationContext,
        WisalDatabase::class.java,
        WisalDatabase.NAME,
    )
        .addMigrations(
            WisalDatabase.MIGRATION_1_2,
            WisalDatabase.MIGRATION_2_3,
            WisalDatabase.MIGRATION_3_4,
            WisalDatabase.MIGRATION_4_5,
            WisalDatabase.MIGRATION_5_6,
        )
        .build()

    private val apiClient = ApiClient(
        baseUrl = BuildConfig.WISAL_API_BASE_URL,
        sessionStore = sessionStore,
    )

    // Each mode gets its own cache scope over the same database file, so
    // switching between demo and the server can never mix their rows.
    val demoRepository: WisalRepository =
        DemoWisalRepository(RoomPlaceCache(database, ORIGIN_DEMO))
    val remoteRepository: WisalRepository = RemoteWisalRepository(
        apiClient,
        sessionStore,
        RoomPlaceCache(database, ORIGIN_REAL),
    )

    fun repository(demoMode: Boolean): WisalRepository =
        if (demoMode) demoRepository else remoteRepository
}
