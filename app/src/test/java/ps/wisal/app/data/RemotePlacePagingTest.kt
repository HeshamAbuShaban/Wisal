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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ps.wisal.app.core.model.PlaceFilters
import ps.wisal.app.core.model.User
import ps.wisal.app.core.network.ApiClient
import ps.wisal.app.core.storage.SessionHandle

class RemotePlacePagingTest {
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

    private val requestedUrls = mutableListOf<String>()

    private fun api(handler: (Request) -> Response): ApiClient = ApiClient(
        baseUrl = "https://example.invalid/api/v1/",
        sessionStore = FakeTokenStore(),
        client = OkHttpClient.Builder().addInterceptor { chain ->
            requestedUrls += chain.request().url.toString()
            handler(chain.request())
        }.build(),
    )

    private fun json(request: Request, body: String): Response = Response.Builder()
        .request(request)
        .protocol(Protocol.HTTP_1_1)
        .code(200)
        .message("OK")
        .body(body.toResponseBody("application/json".toMediaType()))
        .build()

    private fun page(request: Request, ids: List<String>, hasMore: Boolean, nextCursor: String?): Response {
        val items = ids.joinToString(",") { id ->
            """{"id":"$id","name":"مكان $id"}"""
        }
        val cursorPart = nextCursor?.let { ""","nextCursor":"$it"""" } ?: ""
        return json(
            request,
            """{"success":true,"data":{"items":[$items],"pagination":{"limit":20,"hasMore":$hasMore$cursorPart}}}""",
        )
    }

    @Test
    fun `first page passes no cursor and keeps the server next cursor`() = runTest {
        val repository = RemoteWisalRepository(
            api = api { request -> page(request, listOf("p1", "p2"), hasMore = true, nextCursor = "cursor-2") },
            sessionStore = FakeTokenStore(),
        )

        val result = repository.loadPlaces(PlaceFilters()).getOrThrow()

        assertEquals(listOf("p1", "p2"), result.items.map { it.id })
        assertTrue(result.hasMore)
        assertEquals("cursor-2", result.nextCursor)
        assertTrue(requestedUrls.any { "limit=20" in it && "cursor=" !in it })
    }

    @Test
    fun `next page sends the cursor and marks the list complete at the end`() = runTest {
        val repository = RemoteWisalRepository(
            api = api { request ->
                if (request.url.queryParameter("cursor") == null) {
                    page(request, listOf("p1"), hasMore = true, nextCursor = "cursor-2")
                } else {
                    page(request, listOf("p2"), hasMore = false, nextCursor = null)
                }
            },
            sessionStore = FakeTokenStore(),
        )

        val first = repository.loadPlaces(PlaceFilters()).getOrThrow()
        val second = repository.loadPlaces(PlaceFilters(), first.nextCursor).getOrThrow()

        assertTrue(requestedUrls.any { "cursor=cursor-2" in it })
        assertEquals(listOf("p2"), second.items.map { it.id })
        assertFalse(second.hasMore)
        assertNull(second.nextCursor)
    }

    @Test
    fun `load more failure is not replaced by the saved list`() = runTest {
        val cache = InMemoryPlaceCache()
        cache.savePlaces(DemoData.places())
        val repository = RemoteWisalRepository(
            api = api { throw IOException("offline") },
            sessionStore = FakeTokenStore(),
            cache = cache,
        )

        val result = repository.loadPlaces(PlaceFilters(), cursor = "cursor-2")

        assertTrue(result.isFailure)
        assertFalse(repository.lastPlacesFromCache)
    }

    @Test
    fun `first page failure still falls back to the saved list as a complete page`() = runTest {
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
        assertNull(page.nextCursor)
        assertTrue(repository.lastPlacesFromCache)
    }
}
