package ps.wisal.app.data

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
import ps.wisal.app.core.model.User
import ps.wisal.app.core.network.ApiClient
import ps.wisal.app.core.storage.SessionHandle

/**
 * The live API wraps each saved place in a favorite item:
 * {favoriteId, savedAt, isUnavailable, place:{...}}. Earlier the client read
 * the wrapper as if it were a place, so favorites showed "مكان بدون اسم".
 */
class RemoteFavoritesTest {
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

    private fun api(handler: (Request) -> Response): ApiClient = ApiClient(
        baseUrl = "https://example.invalid/api/v1/",
        sessionStore = FakeTokenStore(),
        client = OkHttpClient.Builder().addInterceptor { chain -> handler(chain.request()) }.build(),
    )

    private fun json(request: Request, body: String): Response = Response.Builder()
        .request(request)
        .protocol(Protocol.HTTP_1_1)
        .code(200)
        .message("OK")
        .body(body.toResponseBody("application/json".toMediaType()))
        .build()

    private val favoritesOk = """
        {"success":true,"data":{"items":[
          {"favoriteId":"f1","savedAt":"2026-12-21T19:49:20.765Z","isUnavailable":false,
           "place":{"id":"p1","name":"واحة خان يونس للعمل الحر","category":"coworking",
                    "address":{"area":"خان يونس","landmark":"وسط البلد"},
                    "location":{"type":"Point","coordinates":[34.3035,31.3462]},
                    "rating":{"average":5,"count":1}}}
        ],"pagination":{"limit":20,"hasMore":false,"nextCursor":null}}}
    """.trimIndent()

    @Test
    fun `favorites list reads the place nested inside each favorite item`() = runTest {
        val repository = RemoteWisalRepository(
            api = api { request -> json(request, favoritesOk) },
            sessionStore = FakeTokenStore(),
        )

        val favorites = repository.favorites().getOrThrow()

        assertEquals(1, favorites.size)
        val place = favorites.single()
        assertEquals("p1", place.id)
        assertEquals("واحة خان يونس للعمل الحر", place.name)
        assertEquals("خان يونس", place.area)
        assertTrue(place.isFavorite)
    }

    @Test
    fun `favorite items without a place are skipped`() = runTest {
        val repository = RemoteWisalRepository(
            api = api { request ->
                json(
                    request,
                    """{"success":true,"data":{"items":[{"favoriteId":"f1","isUnavailable":true}]}}""",
                )
            },
            sessionStore = FakeTokenStore(),
        )

        assertTrue(repository.favorites().getOrThrow().isEmpty())
    }

    @Test
    fun `saved favorites mark matching places in the list as favorite`() = runTest {
        val repository = RemoteWisalRepository(
            api = api { request ->
                when {
                    request.url.encodedPath.endsWith("/users/me/favorites") -> json(request, favoritesOk)
                    request.url.encodedPath.endsWith("/places") -> json(
                        request,
                        """
                        {"success":true,"data":{"items":[
                          {"id":"p1","name":"واحة خان يونس للعمل الحر"},
                          {"id":"p2","name":"مكتبة أخرى"}
                        ],"pagination":{"limit":20,"hasMore":false,"nextCursor":null}}}
                        """.trimIndent(),
                    )
                    else -> throw AssertionError("unexpected request: ${request.url}")
                }
            },
            sessionStore = FakeTokenStore(),
        )

        val places = repository.loadPlaces(PlaceFilters()).getOrThrow().items.associateBy { it.id }

        assertTrue(places.getValue("p1").isFavorite)
        assertFalse(places.getValue("p2").isFavorite)
    }
}
