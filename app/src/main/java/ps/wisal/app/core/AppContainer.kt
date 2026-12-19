package ps.wisal.app.core

import android.content.Context
import androidx.room.Room
import ps.wisal.app.BuildConfig
import ps.wisal.app.core.network.ApiClient
import ps.wisal.app.core.storage.SessionStore
import ps.wisal.app.core.storage.SettingsStore
import ps.wisal.app.core.storage.cache.WisalDatabase
import ps.wisal.app.data.DemoWisalRepository
import ps.wisal.app.data.RemoteWisalRepository
import ps.wisal.app.data.RoomPlaceCache
import ps.wisal.app.data.WisalRepository

class AppContainer(context: Context) {
    val sessionStore = SessionStore(context)
    val settingsStore = SettingsStore(context)

    private val database: WisalDatabase = Room.databaseBuilder(
        context.applicationContext,
        WisalDatabase::class.java,
        WisalDatabase.NAME,
    )
        .addMigrations(WisalDatabase.MIGRATION_1_2, WisalDatabase.MIGRATION_2_3)
        .build()

    private val cache = RoomPlaceCache(database)

    private val apiClient = ApiClient(
        baseUrl = BuildConfig.WISAL_API_BASE_URL,
        sessionStore = sessionStore,
    )

    val demoRepository: WisalRepository = DemoWisalRepository(cache)
    val remoteRepository: WisalRepository = RemoteWisalRepository(apiClient, sessionStore, cache)

    fun repository(demoMode: Boolean): WisalRepository =
        if (demoMode) demoRepository else remoteRepository
}
