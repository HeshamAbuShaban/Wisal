package ps.wisal.app.core

import android.content.Context
import ps.wisal.app.BuildConfig
import ps.wisal.app.core.network.ApiClient
import ps.wisal.app.core.storage.SessionStore
import ps.wisal.app.core.storage.SettingsStore
import ps.wisal.app.data.DemoWisalRepository
import ps.wisal.app.data.RemoteWisalRepository
import ps.wisal.app.data.WisalRepository

class AppContainer(context: Context) {
    val sessionStore = SessionStore(context)
    val settingsStore = SettingsStore(context)

    private val apiClient = ApiClient(
        baseUrl = BuildConfig.WISAL_API_BASE_URL,
        sessionStore = sessionStore,
    )

    val demoRepository: WisalRepository = DemoWisalRepository()
    val remoteRepository: WisalRepository = RemoteWisalRepository(apiClient, sessionStore)

    fun repository(demoMode: Boolean): WisalRepository =
        if (demoMode) demoRepository else remoteRepository
}
