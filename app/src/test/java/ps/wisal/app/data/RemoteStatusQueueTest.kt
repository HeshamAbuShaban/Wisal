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
import ps.wisal.app.core.model.StatusValue
import ps.wisal.app.core.model.User
import ps.wisal.app.core.network.ApiClient
import ps.wisal.app.core.network.ApiException
import ps.wisal.app.core.network.SessionExpiredException
import ps.wisal.app.core.storage.SessionHandle

class RemoteStatusQueueTest {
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

    private fun Request.bodyText(): String {
        val body = this.body ?: return ""
        val sink = okio.Buffer()
        body.writeTo(sink)
        return sink.readUtf8()
    }

    private fun isStatusReport(request: Request): Boolean =
        request.method == "POST" && request.url.encodedPath.endsWith("/status-reports")

    @Test
    fun `network failure queues the status report and returns Queued`() = runTest {
        val cache = InMemoryPlaceCache()
        val repository = RemoteWisalRepository(
            api = api { throw IOException("offline") },
            sessionStore = FakeTokenStore(),
            cache = cache,
        )

        val result = repository.submitStatus(
            id = "place-1",
            electricity = StatusValue.AVAILABLE,
            internet = StatusValue.UNAVAILABLE,
            seats = 3,
            note = "الإنترنت انقطع",
        ).getOrThrow()

        assertEquals(StatusSubmitResult.Queued, result)
        val queued = cache.pendingStatusReports()
        assertEquals(1, queued.size)
        assertEquals("place-1", queued[0].placeId)
        assertEquals(StatusValue.AVAILABLE, queued[0].electricity)
        assertEquals(StatusValue.UNAVAILABLE, queued[0].internet)
        assertEquals(3, queued[0].seats)
        assertEquals("الإنترنت انقطع", queued[0].note)
        assertEquals(mapOf("place-1" to 1), repository.pendingStatusCounts())
    }

    @Test
    fun `validation answer from the server fails and is not queued`() = runTest {
        val cache = InMemoryPlaceCache()
        val repository = RemoteWisalRepository(
            api = api { request ->
                json(
                    request,
                    400,
                    """{"success":false,"error":{"code":"VALIDATION","message":"بيانات غير صالحة"}}""",
                )
            },
            sessionStore = FakeTokenStore(),
            cache = cache,
        )

        val result = repository.submitStatus(
            id = "place-1",
            electricity = StatusValue.AVAILABLE,
            internet = StatusValue.AVAILABLE,
            seats = null,
            note = null,
        )

        assertTrue(result.isFailure)
        assertEquals("VALIDATION", (result.exceptionOrNull() as ApiException).code)
        assertTrue(cache.pendingStatusReports().isEmpty())
    }

    @Test
    fun `expired session fails and is never queued`() = runTest {
        val cache = InMemoryPlaceCache()
        val repository = RemoteWisalRepository(
            api = api { request ->
                json(
                    request,
                    401,
                    """{"success":false,"error":{"code":"UNAUTHORIZED","message":"expired"}}""",
                )
            },
            sessionStore = FakeTokenStore(),
            cache = cache,
        )

        val result = repository.submitStatus(
            id = "place-1",
            electricity = StatusValue.AVAILABLE,
            internet = StatusValue.AVAILABLE,
            seats = null,
            note = null,
        )

        assertTrue(result.exceptionOrNull() is SessionExpiredException)
        assertTrue(cache.pendingStatusReports().isEmpty())
    }

    @Test
    fun `flush sends a queued report once, deletes it, and a repeat flush sends nothing`() = runTest {
        val cache = InMemoryPlaceCache()
        var online = false
        var statusPosts = 0
        var sentBody = ""
        val repository = RemoteWisalRepository(
            api = api { request ->
                if (!online) throw IOException("offline")
                if (isStatusReport(request)) {
                    statusPosts++
                    sentBody = request.bodyText()
                    json(request, 200, """{"success":true,"data":{}}""")
                } else {
                    throw IOException("unexpected request: ${request.url}")
                }
            },
            sessionStore = FakeTokenStore(),
            cache = cache,
        )

        repository.submitStatus(
            id = "place-1",
            electricity = StatusValue.AVAILABLE,
            internet = StatusValue.UNAVAILABLE,
            seats = 2,
            note = "هادئ",
        ).getOrThrow()
        assertEquals(1, cache.pendingStatusReports().size)

        online = true
        val first = repository.flushPendingStatusReports().getOrThrow()
        assertEquals(1, first.sent)
        assertEquals(0, first.remaining)
        assertEquals(1, statusPosts)
        assertTrue(cache.pendingStatusReports().isEmpty())
        assertTrue(repository.pendingStatusCounts().isEmpty())
        assertTrue(sentBody, "\"electricity\":\"available\"" in sentBody)
        assertTrue(sentBody, "\"internet\":\"unavailable\"" in sentBody)
        assertTrue(sentBody, "\"availableSeats\":2" in sentBody)
        assertTrue(sentBody, "\"note\":\"هادئ\"" in sentBody)

        val second = repository.flushPendingStatusReports().getOrThrow()
        assertEquals(0, second.sent)
        assertEquals(0, second.remaining)
        assertEquals("a repeat flush must not send again", 1, statusPosts)
    }

    @Test
    fun `flush sends queued reports oldest first`() = runTest {
        val cache = InMemoryPlaceCache()
        var online = false
        val paths = mutableListOf<String>()
        val repository = RemoteWisalRepository(
            api = api { request ->
                if (!online) throw IOException("offline")
                if (isStatusReport(request)) {
                    paths += request.url.encodedPath
                    json(request, 200, """{"success":true,"data":{}}""")
                } else {
                    throw IOException("unexpected request: ${request.url}")
                }
            },
            sessionStore = FakeTokenStore(),
            cache = cache,
        )

        repository.submitStatus("place-1", StatusValue.AVAILABLE, StatusValue.AVAILABLE, null, null).getOrThrow()
        repository.submitStatus("place-2", StatusValue.UNAVAILABLE, StatusValue.UNAVAILABLE, null, null).getOrThrow()

        online = true
        val summary = repository.flushPendingStatusReports().getOrThrow()

        assertEquals(2, summary.sent)
        assertEquals(
            listOf(
                "/api/v1/places/place-1/status-reports",
                "/api/v1/places/place-2/status-reports",
            ),
            paths,
        )
    }

    @Test
    fun `flush keeps every report when the network is still down`() = runTest {
        val cache = InMemoryPlaceCache()
        val repository = RemoteWisalRepository(
            api = api { throw IOException("offline") },
            sessionStore = FakeTokenStore(),
            cache = cache,
        )
        repository.submitStatus("place-1", StatusValue.AVAILABLE, StatusValue.AVAILABLE, null, null).getOrThrow()
        repository.submitStatus("place-2", StatusValue.AVAILABLE, StatusValue.AVAILABLE, null, null).getOrThrow()

        val summary = repository.flushPendingStatusReports().getOrThrow()

        assertEquals(0, summary.sent)
        assertEquals(2, summary.remaining)
        assertEquals(2, cache.pendingStatusReports().size)
    }

    @Test
    fun `flush stops on an expired session and keeps the report`() = runTest {
        val cache = InMemoryPlaceCache()
        var offline = true
        val repository = RemoteWisalRepository(
            api = api { request ->
                if (offline) throw IOException("offline")
                json(
                    request,
                    401,
                    """{"success":false,"error":{"code":"UNAUTHORIZED","message":"expired"}}""",
                )
            },
            sessionStore = FakeTokenStore(),
            cache = cache,
        )
        repository.submitStatus("place-1", StatusValue.AVAILABLE, StatusValue.AVAILABLE, null, null).getOrThrow()

        offline = false
        val result = repository.flushPendingStatusReports()

        assertTrue(result.exceptionOrNull() is SessionExpiredException)
        assertEquals(1, cache.pendingStatusReports().size)
    }

    @Test
    fun `only a network error may enter the queue`() {
        assertTrue(StatusQueuePolicy.shouldQueue(ApiException("NETWORK_ERROR", "offline")))
        assertFalse(StatusQueuePolicy.shouldQueue(SessionExpiredException()))
        assertFalse(StatusQueuePolicy.shouldQueue(ApiException("VALIDATION", "bad", 422)))
        assertFalse(StatusQueuePolicy.shouldQueue(ApiException("HTTP_500", "server", 500)))
        assertFalse(StatusQueuePolicy.shouldQueue(null))
    }
}
