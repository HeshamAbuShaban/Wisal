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
import org.junit.Assert.assertTrue
import org.junit.Test
import ps.wisal.app.core.model.ReviewDraft
import ps.wisal.app.core.model.User
import ps.wisal.app.core.network.ApiClient
import ps.wisal.app.core.network.ApiException
import ps.wisal.app.core.network.SessionExpiredException
import ps.wisal.app.core.storage.SessionHandle

/** Offline queue for reviews: same owner scoping and flush rules as status reports. */
class RemoteReviewQueueTest {
    private class FakeTokenStore(userId: String? = OWNER_A) : SessionHandle {
        override var accessToken: String? = "access"
        override var refreshToken: String? = "refresh"
        private var user: User? = userId?.let { User(id = it, displayName = "مستخدم") }

        override val hasSession: Boolean
            get() = !accessToken.isNullOrBlank()

        override fun currentUser(): User? = user

        fun signInAs(id: String?) {
            user = id?.let { User(id = it, displayName = "مستخدم") }
        }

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

        companion object {
            const val OWNER_A = "user-a"
            const val OWNER_B = "user-b"
        }
    }

    private fun json(request: Request, code: Int, body: String): Response = Response.Builder()
        .request(request)
        .protocol(Protocol.HTTP_1_1)
        .code(code)
        .message(if (code in 200..299) "OK" else "Error")
        .body(body.toResponseBody("application/json".toMediaType()))
        .build()

    private fun api(handler: (Request) -> Response): ApiClient = ApiClient(
        baseUrl = "https://example.invalid/api/v1/",
        sessionStore = FakeTokenStore(),
        client = OkHttpClient.Builder().addInterceptor { chain -> handler(chain.request()) }.build(),
    )

    private fun errorBody(code: String, message: String): String =
        """{"success":false,"error":{"code":"$code","message":"$message"}}"""

    private fun Request.bodyText(): String {
        val body = this.body ?: return ""
        val sink = okio.Buffer()
        body.writeTo(sink)
        return sink.readUtf8()
    }

    private fun isReviewPost(request: Request): Boolean =
        request.method == "POST" && request.url.encodedPath.endsWith("/reviews")

    private val draft = ReviewDraft(
        rating = 4,
        internetSpeed = 3,
        quietness = 5,
        electricityReliability = 2,
        comment = "هادئ",
    )

    @Test
    fun `network failure queues the review and returns Queued`() = runTest {
        val cache = InMemoryPlaceCache()
        val repository = RemoteWisalRepository(
            api = api { throw IOException("offline") },
            sessionStore = FakeTokenStore(),
            cache = cache,
        )

        val result = repository.submitReview("place-1", draft).getOrThrow()

        assertEquals(ReviewSubmitResult.Queued, result)
        val queued = cache.pendingReviews(FakeTokenStore.OWNER_A)
        assertEquals(1, queued.size)
        assertEquals("place-1", queued[0].placeId)
        assertEquals(4, queued[0].rating)
        assertEquals(3, queued[0].internetSpeed)
        assertEquals(5, queued[0].quietness)
        assertEquals(2, queued[0].electricityReliability)
        assertEquals("هادئ", queued[0].comment)
        assertEquals(mapOf("place-1" to 1), repository.pendingReviewCounts())
    }

    @Test
    fun `network failure without a signed-in user is not queued`() = runTest {
        val cache = InMemoryPlaceCache()
        val repository = RemoteWisalRepository(
            api = api { throw IOException("offline") },
            sessionStore = FakeTokenStore(userId = null),
            cache = cache,
        )

        val result = repository.submitReview("place-1", draft)

        val error = result.exceptionOrNull()
        assertTrue(error is ApiException)
        assertEquals(StatusQueuePolicy.NETWORK_ERROR_CODE, (error as ApiException).code)
        assertTrue(cache.pendingReviews(FakeTokenStore.OWNER_A).isEmpty())
    }

    @Test
    fun `invalid draft and server validation answer are not queued`() = runTest {
        val cache = InMemoryPlaceCache()
        val offlineRepository = RemoteWisalRepository(
            api = api { throw IOException("offline") },
            sessionStore = FakeTokenStore(),
            cache = cache,
        )

        val invalid = offlineRepository.submitReview(
            "place-1",
            ReviewDraft(rating = 4, internetSpeed = 0, quietness = 4, electricityReliability = 4),
        )
        assertTrue(invalid.isFailure)
        assertTrue(invalid.exceptionOrNull()?.message?.contains("الإنترنت") == true)
        assertTrue(cache.pendingReviews(FakeTokenStore.OWNER_A).isEmpty())

        val rejecting = RemoteWisalRepository(
            api = api { request -> json(request, 400, errorBody("VALIDATION", "غير صالح")) },
            sessionStore = FakeTokenStore(),
            cache = cache,
        )
        val rejected = rejecting.submitReview("place-1", draft)
        assertTrue(rejected.isFailure)
        assertTrue(cache.pendingReviews(FakeTokenStore.OWNER_A).isEmpty())
    }

    @Test
    fun `expired session is never queued`() = runTest {
        val cache = InMemoryPlaceCache()
        val repository = RemoteWisalRepository(
            api = api { request -> json(request, 401, errorBody("UNAUTHORIZED", "expired")) },
            sessionStore = FakeTokenStore(),
            cache = cache,
        )

        val result = repository.submitReview("place-1", draft)

        assertTrue(result.exceptionOrNull() is SessionExpiredException)
        assertTrue(cache.pendingReviews(FakeTokenStore.OWNER_A).isEmpty())
    }

    @Test
    fun `flush sends queued reviews oldest first once and reports the score fields`() = runTest {
        val cache = InMemoryPlaceCache()
        var online = false
        val paths = mutableListOf<String>()
        val bodies = mutableListOf<String>()
        val repository = RemoteWisalRepository(
            api = api { request ->
                if (!online) throw IOException("offline")
                if (isReviewPost(request)) {
                    paths += request.url.encodedPath
                    bodies += request.bodyText()
                    json(request, 200, """{"success":true,"data":{"review":{"id":"r1"}}}""")
                } else {
                    throw IOException("unexpected request: ${request.url}")
                }
            },
            sessionStore = FakeTokenStore(),
            cache = cache,
        )

        repository.submitReview("place-1", draft).getOrThrow()
        repository.submitReview("place-2", draft.copy(rating = 5)).getOrThrow()
        assertEquals(2, cache.pendingReviews(FakeTokenStore.OWNER_A).size)

        online = true
        val summary = repository.flushPendingReviews().getOrThrow()

        assertEquals(2, summary.sent)
        assertEquals(0, summary.remaining)
        assertEquals(
            listOf(
                "/api/v1/places/place-1/reviews",
                "/api/v1/places/place-2/reviews",
            ),
            paths,
        )
        assertTrue(bodies[0], "\"rating\":4" in bodies[0])
        assertTrue(bodies[0], "\"internetSpeed\":3" in bodies[0])
        assertTrue(bodies[0], "\"quietness\":5" in bodies[0])
        assertTrue(bodies[0], "\"electricityReliability\":2" in bodies[0])
        assertTrue(bodies[0], "\"comment\":\"هادئ\"" in bodies[0])
        assertTrue(bodies[1], "\"rating\":5" in bodies[1])
        assertTrue(cache.pendingReviews(FakeTokenStore.OWNER_A).isEmpty())

        val second = repository.flushPendingReviews().getOrThrow()
        assertEquals(0, second.sent)
        assertEquals(2, paths.size)
    }

    @Test
    fun `409 conflict drops the queued review and continues with the next`() = runTest {
        val cache = InMemoryPlaceCache()
        var online = false
        val repository = RemoteWisalRepository(
            api = api { request ->
                if (!online) throw IOException("offline")
                if (request.url.encodedPath.contains("place-1")) {
                    json(request, 409, errorBody("CONFLICT", "يوجد تقييم سابق"))
                } else {
                    json(request, 200, """{"success":true,"data":{"review":{"id":"r2"}}}""")
                }
            },
            sessionStore = FakeTokenStore(),
            cache = cache,
        )
        repository.submitReview("place-1", draft).getOrThrow()
        repository.submitReview("place-2", draft).getOrThrow()

        online = true
        val summary = repository.flushPendingReviews().getOrThrow()

        assertEquals(1, summary.sent)
        assertEquals(1, summary.dropped)
        assertEquals(0, summary.remaining)
        assertTrue(cache.pendingReviews(FakeTokenStore.OWNER_A).isEmpty())
    }

    @Test
    fun `temporary 5xx keeps the queued review and stops the pass`() = runTest {
        val cache = InMemoryPlaceCache()
        var online = false
        var posts = 0
        val repository = RemoteWisalRepository(
            api = api { request ->
                if (!online) throw IOException("offline")
                posts++
                json(request, 503, errorBody("UNAVAILABLE", "الخادم غير متاح"))
            },
            sessionStore = FakeTokenStore(),
            cache = cache,
        )
        repository.submitReview("place-1", draft).getOrThrow()
        repository.submitReview("place-2", draft).getOrThrow()

        online = true
        val summary = repository.flushPendingReviews().getOrThrow()

        assertEquals(0, summary.sent)
        assertEquals(2, summary.remaining)
        assertEquals(1, posts)
    }

    @Test
    fun `review written by user A is not sent after user B signs in`() = runTest {
        val cache = InMemoryPlaceCache()
        val store = FakeTokenStore()
        var online = false
        val paths = mutableListOf<String>()
        val repository = RemoteWisalRepository(
            api = api { request ->
                if (!online) throw IOException("offline")
                paths += request.url.encodedPath
                json(request, 200, """{"success":true,"data":{"review":{"id":"r1"}}}""")
            },
            sessionStore = store,
            cache = cache,
        )
        repository.submitReview("place-1", draft).getOrThrow()

        store.signInAs(FakeTokenStore.OWNER_B)
        online = true

        assertTrue(repository.pendingReviewCounts().isEmpty())
        val summary = repository.flushPendingReviews().getOrThrow()
        assertEquals(0, summary.sent)
        assertTrue(paths.isEmpty())
        assertEquals(1, cache.pendingReviews(FakeTokenStore.OWNER_A).size)

        store.signInAs(FakeTokenStore.OWNER_A)
        assertEquals(1, repository.flushPendingReviews().getOrThrow().sent)
        assertEquals(listOf("/api/v1/places/place-1/reviews"), paths)
    }
}
