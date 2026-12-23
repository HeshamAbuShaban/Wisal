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
import ps.wisal.app.core.model.PendingKind
import ps.wisal.app.core.model.Place
import ps.wisal.app.core.model.PlaceCategory
import ps.wisal.app.core.model.PlaceDraft
import ps.wisal.app.core.model.ReviewDraft
import ps.wisal.app.core.model.Services
import ps.wisal.app.core.model.StatusValue
import ps.wisal.app.core.model.User
import ps.wisal.app.core.network.ApiClient
import ps.wisal.app.core.network.ApiException
import ps.wisal.app.core.storage.SessionHandle

/** Offline queues for place suggestions and place reports. */
class RemotePendingQueueTest {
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

    private fun isSuggestionPost(request: Request): Boolean =
        request.method == "POST" && request.url.encodedPath.endsWith("/places")

    private fun isReportPost(request: Request): Boolean =
        request.method == "POST" && request.url.encodedPath.endsWith("/reports")

    private val draft = PlaceDraft(
        name = "مكتبة الأمل",
        category = PlaceCategory.LIBRARY,
        area = "الرمال",
        landmark = "قرب السوق",
        details = "طابق أول",
        services = Services(internet = true, electricity = true),
    )

    @Test
    fun `network failure queues the place suggestion and returns Queued`() = runTest {
        val cache = InMemoryPlaceCache()
        val repository = RemoteWisalRepository(
            api = api { throw IOException("offline") },
            sessionStore = FakeTokenStore(),
            cache = cache,
        )

        val result = repository.suggestPlace(draft).getOrThrow()

        assertEquals(SuggestionResult.Queued, result)
        val queued = cache.pendingPlaceSuggestions(FakeTokenStore.OWNER_A)
        assertEquals(1, queued.size)
        assertEquals(FakeTokenStore.OWNER_A, queued[0].ownerUserId)
        assertEquals("مكتبة الأمل", queued[0].draft.name)
        assertEquals(PlaceCategory.LIBRARY, queued[0].draft.category)
        assertEquals("الرمال", queued[0].draft.area)
        assertEquals("قرب السوق", queued[0].draft.landmark)
        assertEquals("طابق أول", queued[0].draft.details)
        assertTrue(queued[0].draft.services.internet)
        assertTrue(queued[0].draft.services.electricity)
    }

    @Test
    fun `suggestion without a signed-in account fails and is not queued`() = runTest {
        val cache = InMemoryPlaceCache()
        val repository = RemoteWisalRepository(
            api = api { throw IOException("offline") },
            sessionStore = FakeTokenStore(userId = null),
            cache = cache,
        )

        val result = repository.suggestPlace(draft)

        val error = result.exceptionOrNull()
        assertTrue(error is ApiException)
        assertEquals(StatusQueuePolicy.NETWORK_ERROR_CODE, (error as ApiException).code)
        assertTrue(cache.pendingPlaceSuggestions(FakeTokenStore.OWNER_A).isEmpty())
    }

    @Test
    fun `flush sends the queued suggestion once with its full payload`() = runTest {
        val cache = InMemoryPlaceCache()
        var online = false
        var posts = 0
        var sentBody = ""
        val repository = RemoteWisalRepository(
            api = api { request ->
                if (!online) throw IOException("offline")
                if (isSuggestionPost(request)) {
                    posts++
                    sentBody = request.bodyText()
                    json(request, 200, """{"success":true,"data":{}}""")
                } else {
                    throw IOException("unexpected request: ${request.url}")
                }
            },
            sessionStore = FakeTokenStore(),
            cache = cache,
        )
        repository.suggestPlace(draft).getOrThrow()
        assertEquals(1, cache.pendingPlaceSuggestions(FakeTokenStore.OWNER_A).size)

        online = true
        val summary = repository.flushPendingSuggestions().getOrThrow()

        assertEquals(1, summary.sent)
        assertEquals(0, summary.remaining)
        assertEquals(1, posts)
        assertTrue(sentBody, "\"name\":\"مكتبة الأمل\"" in sentBody)
        assertTrue(sentBody, "\"category\":\"library\"" in sentBody)
        assertTrue(sentBody, "\"area\":\"الرمال\"" in sentBody)
        assertTrue(sentBody, "\"landmark\":\"قرب السوق\"" in sentBody)
        assertTrue(sentBody, "\"internet\":true" in sentBody)
        assertTrue(cache.pendingPlaceSuggestions(FakeTokenStore.OWNER_A).isEmpty())

        val second = repository.flushPendingSuggestions().getOrThrow()
        assertEquals(0, second.sent)
        assertEquals("a repeat flush must not send again", 1, posts)
    }

    @Test
    fun `permanent rejection drops the queued suggestion and keeps the next one`() = runTest {
        val cache = InMemoryPlaceCache()
        var online = false
        var posts = 0
        val repository = RemoteWisalRepository(
            api = api { request ->
                if (!online) throw IOException("offline")
                posts++
                if (posts == 1) {
                    json(request, 422, errorBody("VALIDATION", "مرفوض"))
                } else {
                    json(request, 200, """{"success":true,"data":{}}""")
                }
            },
            sessionStore = FakeTokenStore(),
            cache = cache,
        )
        repository.suggestPlace(draft).getOrThrow()
        repository.suggestPlace(draft.copy(name = "مكتبة ثانية")).getOrThrow()

        online = true
        val summary = repository.flushPendingSuggestions().getOrThrow()

        assertEquals(1, summary.sent)
        assertEquals(1, summary.dropped)
        assertEquals(0, summary.remaining)
        assertEquals(2, posts)
    }

    @Test
    fun `offline report is queued and flush posts the place target once`() = runTest {
        val cache = InMemoryPlaceCache()
        var online = false
        var posts = 0
        var sentBody = ""
        val repository = RemoteWisalRepository(
            api = api { request ->
                if (!online) throw IOException("offline")
                if (isReportPost(request)) {
                    posts++
                    sentBody = request.bodyText()
                    json(request, 200, """{"success":true,"data":{}}""")
                } else {
                    throw IOException("unexpected request: ${request.url}")
                }
            },
            sessionStore = FakeTokenStore(),
            cache = cache,
        )

        val result = repository.reportPlace("place-1", "المكان أغلق").getOrThrow()
        assertEquals(ReportSubmitResult.Queued, result)
        assertEquals(1, cache.pendingReports(FakeTokenStore.OWNER_A).size)

        online = true
        val summary = repository.flushPendingReports().getOrThrow()

        assertEquals(1, summary.sent)
        assertEquals(0, summary.remaining)
        assertEquals(1, posts)
        assertTrue(sentBody, "\"targetType\":\"place\"" in sentBody)
        assertTrue(sentBody, "\"targetId\":\"place-1\"" in sentBody)
        assertTrue(sentBody, "\"reasonType\":\"inaccurate\"" in sentBody)
        assertTrue(sentBody, "\"details\":\"المكان أغلق\"" in sentBody)
        assertTrue(cache.pendingReports(FakeTokenStore.OWNER_A).isEmpty())
    }

    @Test
    fun `queued items are private to their owner and listed oldest first`() = runTest {
        val cache = InMemoryPlaceCache()
        cache.savePlaces(
            listOf(
                Place(
                    id = "place-1",
                    name = "مكتبة النور",
                    category = PlaceCategory.LIBRARY,
                    area = "الرمال",
                ),
            ),
        )
        val store = FakeTokenStore()
        val repository = RemoteWisalRepository(
            api = api { throw IOException("offline") },
            sessionStore = store,
            cache = cache,
        )

        repository.submitStatus(
            "place-1",
            StatusValue.AVAILABLE,
            StatusValue.UNAVAILABLE,
            seats = 2,
            note = null,
        ).getOrThrow()
        repository.submitReview(
            "place-1",
            ReviewDraft(rating = 4, internetSpeed = 4, quietness = 4, electricityReliability = 4),
        ).getOrThrow()
        repository.suggestPlace(draft).getOrThrow()
        repository.reportPlace("place-1", "المكان أغلق").getOrThrow()

        val items = repository.pendingQueueItems()
        assertEquals(4, items.size)
        assertEquals(
            setOf(PendingKind.STATUS, PendingKind.REVIEW, PendingKind.PLACE, PendingKind.REPORT),
            items.map { it.kind }.toSet(),
        )
        assertEquals("مكتبة النور", items.first { it.kind == PendingKind.STATUS }.title)
        assertEquals("مكتبة الأمل", items.first { it.kind == PendingKind.PLACE }.title)

        store.signInAs(FakeTokenStore.OWNER_B)
        assertTrue("B must not see A's pending items", repository.pendingQueueItems().isEmpty())
        assertEquals(0, repository.flushPendingSuggestions().getOrThrow().sent)
        assertEquals(0, repository.flushPendingReports().getOrThrow().sent)
        assertEquals(1, cache.pendingPlaceSuggestions(FakeTokenStore.OWNER_A).size)
        assertEquals(1, cache.pendingReports(FakeTokenStore.OWNER_A).size)

        store.signInAs(FakeTokenStore.OWNER_A)
        assertEquals(4, repository.pendingQueueItems().size)
    }
}
