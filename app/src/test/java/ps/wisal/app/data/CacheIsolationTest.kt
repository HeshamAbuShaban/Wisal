package ps.wisal.app.data

import java.io.IOException
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import org.junit.Assert.assertTrue
import org.junit.Test
import ps.wisal.app.core.model.PlaceFilters
import ps.wisal.app.core.model.User
import ps.wisal.app.core.network.ApiClient
import ps.wisal.app.core.storage.SessionHandle

/**
 * Demo rows and real rows live in one database file. Each mode gets its own
 * cache scope, so switching modes can never show demo places or favorites as
 * if they came from the server, and the real offline fallback never serves
 * demo data.
 */
class CacheIsolationTest {
    private class FakeTokenStore : SessionHandle {
        override var accessToken: String? = "access"
        override var refreshToken: String? = "refresh"
        private var user: User? = null

        override val hasSession: Boolean
            get() = !accessToken.isNullOrBlank()

        override fun currentUser(): User? = user

        override fun save(user: User, accessToken: String, refreshToken: String?) {
            this.user = user
            saveTokens(accessToken, refreshToken)
        }

        override fun saveUser(user: User) {
            this.user = user
        }

        override fun clear() {
            accessToken = null
            refreshToken = null
            user = null
        }

        override fun saveTokens(accessToken: String, refreshToken: String?) {
            this.accessToken = accessToken
            this.refreshToken = refreshToken
        }
    }

    @Test
    fun `demo rows are invisible to the real cache scope`() = runTest {
        val demoCache = InMemoryPlaceCache(ORIGIN_DEMO)
        val realCache = demoCache.scoped(ORIGIN_REAL)
        val demo = DemoWisalRepository(demoCache)

        val demoPlaces = demo.loadPlaces(PlaceFilters(), cursor = null).getOrThrow().items
        assertTrue(demoPlaces.isNotEmpty())
        assertTrue(demo.favorites().getOrThrow().isNotEmpty())

        assertTrue(realCache.places().isEmpty())
        assertTrue(realCache.favorites().isEmpty())
        assertTrue(realCache.contributions().isEmpty())
    }

    @Test
    fun `real repositories never fall back to demo rows when offline`() = runTest {
        val demoCache = InMemoryPlaceCache(ORIGIN_DEMO)
        val realCache = demoCache.scoped(ORIGIN_REAL)
        val demo = DemoWisalRepository(demoCache)
        demo.loadPlaces(PlaceFilters(), cursor = null).getOrThrow()

        val offlineApi = ApiClient(
            baseUrl = "https://example.invalid/api/v1/",
            sessionStore = FakeTokenStore(),
            client = OkHttpClient.Builder().addInterceptor { _ -> throw IOException("offline") }.build(),
        )
        val remote = RemoteWisalRepository(offlineApi, FakeTokenStore(), realCache)

        assertTrue(remote.loadPlaces(PlaceFilters(), cursor = null).isFailure)
        assertTrue(remote.favorites().isFailure)

        // The demo world is untouched by the failed real calls.
        assertTrue(demo.loadPlaces(PlaceFilters(), cursor = null).getOrThrow().items.isNotEmpty())
        assertTrue(demo.favorites().getOrThrow().isNotEmpty())
    }
}
