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
import ps.wisal.app.core.model.PendingStatusReport
import ps.wisal.app.core.model.StatusValue
import ps.wisal.app.core.model.User
import ps.wisal.app.core.network.ApiClient
import ps.wisal.app.core.network.ApiException
import ps.wisal.app.core.network.SessionExpiredException
import ps.wisal.app.core.storage.SessionHandle

class RemoteStatusQueueTest {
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
        val queued = cache.pendingStatusReports(FakeTokenStore.OWNER_A)
        assertEquals(1, queued.size)
        assertEquals(FakeTokenStore.OWNER_A, queued[0].ownerUserId)
        assertEquals("place-1", queued[0].placeId)
        assertEquals(StatusValue.AVAILABLE, queued[0].electricity)
        assertEquals(StatusValue.UNAVAILABLE, queued[0].internet)
        assertEquals(3, queued[0].seats)
        assertEquals("الإنترنت انقطع", queued[0].note)
        assertEquals(mapOf("place-1" to 1), repository.pendingStatusCounts())
    }

    @Test
    fun `network failure without a signed-in user fails as before and is not queued`() = runTest {
        val cache = InMemoryPlaceCache()
        val repository = RemoteWisalRepository(
            api = api { throw IOException("offline") },
            sessionStore = FakeTokenStore(userId = null),
            cache = cache,
        )

        val result = repository.submitStatus(
            id = "place-1",
            electricity = StatusValue.AVAILABLE,
            internet = StatusValue.AVAILABLE,
            seats = null,
            note = null,
        )

        val error = result.exceptionOrNull()
        assertTrue(error is ApiException)
        assertEquals(StatusQueuePolicy.NETWORK_ERROR_CODE, (error as ApiException).code)
        assertTrue(cache.pendingStatusReports(FakeTokenStore.OWNER_A).isEmpty())
        assertTrue(cache.pendingStatusReports("").isEmpty())
        assertTrue(repository.pendingStatusCounts().isEmpty())
    }

    @Test
    fun `validation answer from the server fails and is not queued`() = runTest {
        val cache = InMemoryPlaceCache()
        val repository = RemoteWisalRepository(
            api = api { request -> json(request, 400, errorBody("VALIDATION", "بيانات غير صالحة")) },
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
        assertTrue(cache.pendingStatusReports(FakeTokenStore.OWNER_A).isEmpty())
    }

    @Test
    fun `expired session fails and is never queued`() = runTest {
        val cache = InMemoryPlaceCache()
        val repository = RemoteWisalRepository(
            api = api { request -> json(request, 401, errorBody("UNAUTHORIZED", "expired")) },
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
        assertTrue(cache.pendingStatusReports(FakeTokenStore.OWNER_A).isEmpty())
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
        assertEquals(1, cache.pendingStatusReports(FakeTokenStore.OWNER_A).size)

        online = true
        val first = repository.flushPendingStatusReports().getOrThrow()
        assertEquals(1, first.sent)
        assertEquals(0, first.remaining)
        assertEquals(1, statusPosts)
        assertTrue(cache.pendingStatusReports(FakeTokenStore.OWNER_A).isEmpty())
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
        assertEquals(2, cache.pendingStatusReports(FakeTokenStore.OWNER_A).size)
    }

    @Test
    fun `flush stops on an expired session and keeps the report`() = runTest {
        val cache = InMemoryPlaceCache()
        var offline = true
        val repository = RemoteWisalRepository(
            api = api { request ->
                if (offline) throw IOException("offline")
                json(request, 401, errorBody("UNAUTHORIZED", "expired"))
            },
            sessionStore = FakeTokenStore(),
            cache = cache,
        )
        repository.submitStatus("place-1", StatusValue.AVAILABLE, StatusValue.AVAILABLE, null, null).getOrThrow()

        offline = false
        val result = repository.flushPendingStatusReports()

        assertTrue(result.exceptionOrNull() is SessionExpiredException)
        assertEquals(1, cache.pendingStatusReports(FakeTokenStore.OWNER_A).size)
    }

    @Test
    fun `report written by user A is not sent after user B signs in on the same device`() = runTest {
        val cache = InMemoryPlaceCache()
        val store = FakeTokenStore()
        var online = false
        val paths = mutableListOf<String>()
        val repository = RemoteWisalRepository(
            api = api { request ->
                if (!online) throw IOException("offline")
                paths += request.url.encodedPath
                json(request, 200, """{"success":true,"data":{}}""")
            },
            sessionStore = store,
            cache = cache,
        )

        repository.submitStatus("place-1", StatusValue.AVAILABLE, StatusValue.AVAILABLE, null, null).getOrThrow()
        assertEquals(1, cache.pendingStatusReports(FakeTokenStore.OWNER_A).size)

        store.signInAs(FakeTokenStore.OWNER_B)
        online = true

        assertTrue("B must not see A's counts", repository.pendingStatusCounts().isEmpty())
        val summary = repository.flushPendingStatusReports().getOrThrow()
        assertEquals(0, summary.sent)
        assertEquals(0, summary.remaining)
        assertTrue("B must not send A's report", paths.isEmpty())
        assertEquals(1, cache.pendingStatusReports(FakeTokenStore.OWNER_A).size)
        assertTrue(cache.pendingStatusReports(FakeTokenStore.OWNER_B).isEmpty())

        store.signInAs(FakeTokenStore.OWNER_A)
        val backAsA = repository.flushPendingStatusReports().getOrThrow()
        assertEquals(1, backAsA.sent)
        assertEquals(listOf("/api/v1/places/place-1/status-reports"), paths)
    }

    @Test
    fun `pending counts are filtered per account`() = runTest {
        val cache = InMemoryPlaceCache()
        val store = FakeTokenStore()
        val repository = RemoteWisalRepository(
            api = api { throw IOException("offline") },
            sessionStore = store,
            cache = cache,
        )

        repository.submitStatus("place-1", StatusValue.AVAILABLE, StatusValue.AVAILABLE, null, null).getOrThrow()
        repository.submitStatus("place-1", StatusValue.AVAILABLE, StatusValue.AVAILABLE, null, null).getOrThrow()
        store.signInAs(FakeTokenStore.OWNER_B)
        repository.submitStatus("place-2", StatusValue.AVAILABLE, StatusValue.AVAILABLE, null, null).getOrThrow()

        assertEquals(mapOf("place-2" to 1), repository.pendingStatusCounts())
        store.signInAs(FakeTokenStore.OWNER_A)
        assertEquals(mapOf("place-1" to 2), repository.pendingStatusCounts())
    }

    @Test
    fun `queued row with an empty owner is never sent`() = runTest {
        val cache = InMemoryPlaceCache()
        var posts = 0
        val repository = RemoteWisalRepository(
            api = api { request ->
                if (isStatusReport(request)) posts++
                json(request, 200, """{"success":true,"data":{}}""")
            },
            sessionStore = FakeTokenStore(),
            cache = cache,
        )
        cache.addPendingStatusReport(
            PendingStatusReport(
                ownerUserId = "",
                placeId = "place-1",
                electricity = StatusValue.AVAILABLE,
                internet = StatusValue.AVAILABLE,
                seats = null,
                note = null,
                createdAtMillis = 1L,
            ),
        )

        val summary = repository.flushPendingStatusReports().getOrThrow()

        assertEquals(0, summary.sent)
        assertEquals(0, summary.remaining)
        assertEquals(0, posts)
        // The cache never exposes unattributed rows, so no account can see or
        // send them even though the row itself stays untouched.
        assertTrue(cache.pendingStatusReports("").isEmpty())
        assertTrue(cache.pendingStatusReports(FakeTokenStore.OWNER_A).isEmpty())
        assertTrue(cache.pendingStatusCounts("").isEmpty())
        assertTrue(repository.pendingStatusCounts().isEmpty())
    }

    @Test
    fun `4xx rejection deletes that report and continues with the next`() = runTest {
        val cache = InMemoryPlaceCache()
        var online = false
        var posts = 0
        val repository = RemoteWisalRepository(
            api = api { request ->
                if (!online) throw IOException("offline")
                posts++
                if (request.url.encodedPath.contains("place-1")) {
                    json(request, 422, errorBody("VALIDATION", "بيانات مرفوضة"))
                } else {
                    json(request, 200, """{"success":true,"data":{}}""")
                }
            },
            sessionStore = FakeTokenStore(),
            cache = cache,
        )
        repository.submitStatus("place-1", StatusValue.AVAILABLE, StatusValue.AVAILABLE, null, null).getOrThrow()
        repository.submitStatus("place-2", StatusValue.AVAILABLE, StatusValue.AVAILABLE, null, null).getOrThrow()

        online = true
        val summary = repository.flushPendingStatusReports().getOrThrow()

        assertEquals(1, summary.sent)
        assertEquals(1, summary.dropped)
        assertEquals(0, summary.remaining)
        assertEquals(2, posts)
        assertTrue(cache.pendingStatusReports(FakeTokenStore.OWNER_A).isEmpty())
    }

    @Test
    fun `404 rejection also drops the report and continues`() = runTest {
        val cache = InMemoryPlaceCache()
        var online = false
        val repository = RemoteWisalRepository(
            api = api { request ->
                if (!online) throw IOException("offline")
                if (request.url.encodedPath.contains("place-1")) {
                    json(request, 404, errorBody("NOT_FOUND", "المكان غير موجود"))
                } else {
                    json(request, 200, """{"success":true,"data":{}}""")
                }
            },
            sessionStore = FakeTokenStore(),
            cache = cache,
        )
        repository.submitStatus("place-1", StatusValue.AVAILABLE, StatusValue.AVAILABLE, null, null).getOrThrow()
        repository.submitStatus("place-2", StatusValue.AVAILABLE, StatusValue.AVAILABLE, null, null).getOrThrow()

        online = true
        val summary = repository.flushPendingStatusReports().getOrThrow()

        assertEquals(1, summary.sent)
        assertEquals(1, summary.dropped)
        assertEquals(0, summary.remaining)
    }

    @Test
    fun `5xx answer keeps the report and stops the pass`() = runTest {
        val cache = InMemoryPlaceCache()
        var online = false
        var posts = 0
        val repository = RemoteWisalRepository(
            api = api { request ->
                if (!online) throw IOException("offline")
                posts++
                json(request, 500, errorBody("INTERNAL", "خطأ في الخادم"))
            },
            sessionStore = FakeTokenStore(),
            cache = cache,
        )
        repository.submitStatus("place-1", StatusValue.AVAILABLE, StatusValue.AVAILABLE, null, null).getOrThrow()
        repository.submitStatus("place-2", StatusValue.AVAILABLE, StatusValue.AVAILABLE, null, null).getOrThrow()

        online = true
        val summary = repository.flushPendingStatusReports().getOrThrow()

        assertEquals(0, summary.sent)
        assertEquals(0, summary.dropped)
        assertEquals(2, summary.remaining)
        assertEquals("the pass must stop on the first 5xx", 1, posts)
        assertEquals(2, cache.pendingStatusReports(FakeTokenStore.OWNER_A).size)
    }

    @Test
    fun `429 answer keeps the report and stops the pass`() = runTest {
        val cache = InMemoryPlaceCache()
        var online = false
        var posts = 0
        val repository = RemoteWisalRepository(
            api = api { request ->
                if (!online) throw IOException("offline")
                posts++
                json(request, 429, errorBody("RATE_LIMITED", "طلبات كثيرة"))
            },
            sessionStore = FakeTokenStore(),
            cache = cache,
        )
        repository.submitStatus("place-1", StatusValue.AVAILABLE, StatusValue.AVAILABLE, null, null).getOrThrow()
        repository.submitStatus("place-2", StatusValue.AVAILABLE, StatusValue.AVAILABLE, null, null).getOrThrow()

        online = true
        val summary = repository.flushPendingStatusReports().getOrThrow()

        assertEquals(0, summary.sent)
        assertEquals(0, summary.dropped)
        assertEquals(2, summary.remaining)
        assertEquals(1, posts)
    }

    @Test
    fun `flush stops when the account changes in the middle of the pass`() = runTest {
        val cache = InMemoryPlaceCache()
        val store = FakeTokenStore()
        var online = false
        val paths = mutableListOf<String>()
        val repository = RemoteWisalRepository(
            api = api { request ->
                if (!online) throw IOException("offline")
                paths += request.url.encodedPath
                if (paths.size == 1) store.signInAs(FakeTokenStore.OWNER_B)
                json(request, 200, """{"success":true,"data":{}}""")
            },
            sessionStore = store,
            cache = cache,
        )
        repository.submitStatus("place-1", StatusValue.AVAILABLE, StatusValue.AVAILABLE, null, null).getOrThrow()
        repository.submitStatus("place-2", StatusValue.AVAILABLE, StatusValue.AVAILABLE, null, null).getOrThrow()

        online = true
        val summary = repository.flushPendingStatusReports().getOrThrow()

        assertEquals(1, summary.sent)
        assertEquals("A's second report must not be sent after B signed in", 1, paths.size)
        assertEquals(1, cache.pendingStatusReports(FakeTokenStore.OWNER_A).size)
    }

    @Test
    fun `only a network error may enter the queue`() {
        assertTrue(StatusQueuePolicy.shouldQueue(ApiException("NETWORK_ERROR", "offline")))
        assertFalse(StatusQueuePolicy.shouldQueue(SessionExpiredException()))
        assertFalse(StatusQueuePolicy.shouldQueue(ApiException("VALIDATION", "bad", 422)))
        assertFalse(StatusQueuePolicy.shouldQueue(ApiException("HTTP_500", "server", 500)))
        assertFalse(StatusQueuePolicy.shouldQueue(null))
    }

    @Test
    fun `flush policy separates permanent rejections from temporary failures`() {
        assertEquals(
            StatusFlushAction.DROP_AND_CONTINUE,
            StatusQueuePolicy.flushAction(ApiException("VALIDATION", "bad", 400)),
        )
        assertEquals(
            StatusFlushAction.DROP_AND_CONTINUE,
            StatusQueuePolicy.flushAction(ApiException("FORBIDDEN", "no", 403)),
        )
        assertEquals(
            StatusFlushAction.DROP_AND_CONTINUE,
            StatusQueuePolicy.flushAction(ApiException("NOT_FOUND", "gone", 404)),
        )
        assertEquals(
            StatusFlushAction.DROP_AND_CONTINUE,
            StatusQueuePolicy.flushAction(ApiException("VALIDATION", "bad", 422)),
        )
        assertEquals(
            StatusFlushAction.KEEP_AND_STOP,
            StatusQueuePolicy.flushAction(ApiException("RATE_LIMITED", "slow", 429)),
        )
        assertEquals(
            StatusFlushAction.KEEP_AND_STOP,
            StatusQueuePolicy.flushAction(ApiException("HTTP_500", "down", 500)),
        )
        assertEquals(
            StatusFlushAction.KEEP_AND_STOP,
            StatusQueuePolicy.flushAction(ApiException("NETWORK_ERROR", "offline")),
        )
        assertEquals(
            StatusFlushAction.SESSION_EXPIRED,
            StatusQueuePolicy.flushAction(SessionExpiredException()),
        )
    }
}
