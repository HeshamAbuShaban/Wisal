package ps.wisal.app.data

import java.io.IOException
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ps.wisal.app.core.model.PlaceFilters
import ps.wisal.app.core.network.ApiClient
import ps.wisal.app.core.network.SessionExpiredException
import ps.wisal.app.core.model.User
import ps.wisal.app.core.storage.SessionHandle

class RemoteCacheFallbackTest {
    private class FakeTokenStore(
        override var accessToken: String? = "access",
        override var refreshToken: String? = "refresh",
    ) : SessionHandle {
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

    private fun api(handler: (Request) -> Response): ApiClient = ApiClient(
        baseUrl = "https://example.invalid/api/v1/",
        sessionStore = FakeTokenStore(),
        client = OkHttpClient.Builder().addInterceptor { chain -> handler(chain.request()) }.build(),
    )

    private fun unauthorized(request: Request): Response = Response.Builder()
        .request(request)
        .protocol(Protocol.HTTP_1_1)
        .code(401)
        .message("Unauthorized")
        .body("""{"success":false,"error":{"code":"UNAUTHORIZED","message":"expired"}}"""
            .toResponseBody("application/json".toMediaType()))
        .build()

    @Test
    fun `network failure serves saved places and marks them as cached`() = runTest {
        val cache = InMemoryPlaceCache()
        cache.savePlaces(DemoData.places())
        val repository = RemoteWisalRepository(
            api = api { throw IOException("offline") },
            sessionStore = FakeTokenStore(),
            cache = cache,
        )

        val page = repository.loadPlaces(PlaceFilters()).getOrThrow()

        assertEquals(DemoData.places().size, page.items.size)
        assertFalse(page.hasMore)
        assertEquals(null, page.nextCursor)
        assertTrue(repository.lastPlacesFromCache)
    }

    @Test
    fun `network failure without saved places returns the error`() = runTest {
        val repository = RemoteWisalRepository(
            api = api { throw IOException("offline") },
            sessionStore = FakeTokenStore(),
            cache = InMemoryPlaceCache(),
        )

        val result = repository.loadPlaces(PlaceFilters())

        assertTrue(result.isFailure)
        assertFalse(repository.lastPlacesFromCache)
    }

    @Test
    fun `expired session on an authenticated call is not hidden by saved data`() = runTest {
        val cache = InMemoryPlaceCache()
        cache.savePlaces(DemoData.places())
        val repository = RemoteWisalRepository(
            api = api { request -> unauthorized(request) },
            sessionStore = FakeTokenStore(),
            cache = cache,
        )

        val error = repository.favorites().exceptionOrNull()

        assertTrue("expected SessionExpiredException, got $error", error is SessionExpiredException)
        assertFalse(repository.lastPlacesFromCache)
    }

    @Test
    fun `detail falls back to saved place on network failure`() = runTest {
        val cache = InMemoryPlaceCache()
        val first = DemoData.places().first()
        cache.savePlaces(listOf(first))
        val repository = RemoteWisalRepository(
            api = api { throw IOException("offline") },
            sessionStore = FakeTokenStore(),
            cache = cache,
        )

        val place = repository.getPlace(first.id).getOrThrow()

        assertEquals(first.id, place.id)
        assertTrue(repository.lastPlaceFromCache)
    }
}
