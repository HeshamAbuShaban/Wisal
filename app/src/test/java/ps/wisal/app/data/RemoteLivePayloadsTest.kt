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
import ps.wisal.app.core.model.ReviewDraft
import ps.wisal.app.core.model.StatusValue
import ps.wisal.app.core.model.User
import ps.wisal.app.core.network.ApiClient
import ps.wisal.app.core.storage.SessionHandle

/**
 * Response shapes that the live API returns for reviews, favorites, status
 * history, constants and the write endpoints for edit/delete/report. Each
 * fixture follows a response observed on https://wisal.midad.xyz on 2026-12-21.
 */
class RemoteLivePayloadsTest {
    private class FakeTokenStore : SessionHandle {
        override var accessToken: String? = "access"
        override var refreshToken: String? = "refresh"
        private var user: User? = User(id = "user-1", displayName = "مستخدم تجريبي")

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

    private fun json(request: Request, body: String, code: Int = 200): Response = Response.Builder()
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

    @Test
    fun `review list reads the author object returned by the live API`() = runTest {
        val repository = RemoteWisalRepository(
            api = api { request ->
                json(
                    request,
                    """
                    {"success":true,"data":{"ratingSummary":{"average":5,"count":1},"items":[
                      {"id":"r1","placeId":"p1","rating":5,"internetSpeed":4,"quietness":4,
                       "electricityReliability":5,"comment":null,
                       "author":{"id":"u9","displayName":"Wisal QA Test"},
                       "createdAt":"2026-12-21T20:19:43.138Z"}
                    ]}}
                    """.trimIndent(),
                )
            },
            sessionStore = FakeTokenStore(),
        )

        val review = repository.reviews("p1").getOrThrow().single()

        assertEquals("Wisal QA Test", review.authorName)
        assertEquals("u9", review.authorId)
        assertEquals(5, review.rating)
        assertEquals(4, review.internetSpeed)
        assertEquals(5, review.electricityReliability)
    }

    @Test
    fun `review mapper falls back to the user object and then to the generic name`() = runTest {
        val repository = RemoteWisalRepository(
            api = api { request ->
                json(
                    request,
                    """
                    {"success":true,"data":{"items":[
                      {"id":"r1","rating":4,"user":{"id":"u1","displayName":"أحمد"}},
                      {"id":"r2","rating":3,"user":null}
                    ]}}
                    """.trimIndent(),
                )
            },
            sessionStore = FakeTokenStore(),
        )

        val reviews = repository.reviews("p1").getOrThrow()

        assertEquals("أحمد", reviews[0].authorName)
        assertEquals("u1", reviews[0].authorId)
        assertEquals("مستخدم وِصال", reviews[1].authorName)
        assertEquals(null, reviews[1].authorId)
    }

    @Test
    fun `favorites map the unavailable flag from the favorite item`() = runTest {
        val repository = RemoteWisalRepository(
            api = api { request ->
                json(
                    request,
                    """
                    {"success":true,"data":{"items":[
                      {"favoriteId":"f1","isUnavailable":true,"place":{"id":"p1","name":"مكان مخفي"}},
                      {"favoriteId":"f2","isUnavailable":false,"place":{"id":"p2","name":"مكان منشور"}}
                    ]}}
                    """.trimIndent(),
                )
            },
            sessionStore = FakeTokenStore(),
        )

        val favorites = repository.favorites().getOrThrow().associateBy { it.id }

        assertTrue(favorites.getValue("p1").isUnavailable)
        assertFalse(favorites.getValue("p2").isUnavailable)
    }

    @Test
    fun `status history maps reporter, confirmation and expiry from the live payload`() = runTest {
        val repository = RemoteWisalRepository(
            api = api { request ->
                json(
                    request,
                    """
                    {"success":true,"data":{"items":[
                      {"id":"s1","electricity":"available","internet":"available","availableSeats":null,
                       "note":null,"isConfirmation":true,"reportedAt":"2026-12-21T21:27:32.516Z",
                       "isExpired":false,"reporter":{"id":"u1","displayName":"سلوى - طالبة جامعية"}},
                      {"id":"s2","electricity":"unavailable","internet":"unknown","availableSeats":16,
                       "note":"تحديث ميداني حديث","isConfirmation":false,
                       "reportedAt":"2026-12-13T10:00:03.856Z","isExpired":true,
                       "reporter":{"id":"u2","displayName":"أحمد - مطور مستقل"}}
                    ]}}
                    """.trimIndent(),
                )
            },
            sessionStore = FakeTokenStore(),
        )

        val history = repository.statusHistory("p1").getOrThrow()

        assertEquals(2, history.size)
        val first = history[0]
        assertTrue(first.isConfirmation)
        assertFalse(first.isExpired)
        assertEquals(StatusValue.AVAILABLE, first.electricity)
        assertEquals("سلوى - طالبة جامعية", first.reporterName)
        assertEquals("2026-12-21T21:27:32.516Z", first.reportedAt.toString())

        val second = history[1]
        assertFalse(second.isConfirmation)
        assertTrue(second.isExpired)
        assertEquals(StatusValue.UNAVAILABLE, second.electricity)
        assertEquals(StatusValue.UNKNOWN, second.internet)
        assertEquals(16, second.availableSeats)
        assertEquals("تحديث ميداني حديث", second.note)
    }

    @Test
    fun `constants provide server areas with local coordinates and a default for new areas`() = runTest {
        val repository = RemoteWisalRepository(
            api = api { request ->
                json(
                    request,
                    """
                    {"success":true,"data":{"gazaAreas":["الرمال","منطقة جديدة"],"categories":["cafe"]}}
                    """.trimIndent(),
                )
            },
            sessionStore = FakeTokenStore(),
        )

        val areas = repository.refreshAreas().getOrThrow()

        assertEquals(listOf("الرمال", "منطقة جديدة"), areas.map { it.name })
        assertEquals(DemoData.area("الرمال"), areas[0])
        assertEquals(31.50, areas[1].latitude, 0.0001)
        assertEquals(34.45, areas[1].longitude, 0.0001)
    }

    @Test
    fun `empty constants fall back to the local area list`() = runTest {
        val repository = RemoteWisalRepository(
            api = api { request -> json(request, """{"success":true,"data":{}}""") },
            sessionStore = FakeTokenStore(),
        )

        assertEquals(DemoData.gazaAreas, repository.refreshAreas().getOrThrow())
    }

    @Test
    fun `editing a review sends a PATCH to the review id with every score`() = runTest {
        var method = ""
        var path = ""
        var sentBody = ""
        val repository = RemoteWisalRepository(
            api = api { request ->
                when {
                    request.method == "PATCH" -> {
                        method = request.method
                        path = request.url.encodedPath
                        sentBody = request.bodyText()
                        json(request, """{"success":true,"data":{"review":{"id":"r1","rating":3}}}""")
                    }
                    request.url.encodedPath.endsWith("/places/p1") -> json(
                        request,
                        """{"success":true,"data":{"place":{"id":"p1","name":"مكان","rating":{"average":4,"count":2}}}}""",
                    )
                    else -> throw AssertionError("unexpected request: ${request.method} ${request.url}")
                }
            },
            sessionStore = FakeTokenStore(),
        )

        val updated = repository.updateReview(
            placeId = "p1",
            reviewId = "r1",
            review = ReviewDraft(
                rating = 3,
                internetSpeed = 2,
                quietness = 5,
                electricityReliability = 4,
                comment = "تعديل",
            ),
        ).getOrThrow()

        assertEquals("PATCH", method)
        assertEquals("/api/v1/reviews/r1", path)
        assertTrue(sentBody, "\"rating\":3" in sentBody)
        assertTrue(sentBody, "\"internetSpeed\":2" in sentBody)
        assertTrue(sentBody, "\"quietness\":5" in sentBody)
        assertTrue(sentBody, "\"electricityReliability\":4" in sentBody)
        assertTrue(sentBody, "\"comment\":\"تعديل\"" in sentBody)
        assertEquals(4.0, updated.rating.average, 0.001)
    }

    @Test
    fun `editing a review rejects invalid scores before any network call`() = runTest {
        var calls = 0
        val repository = RemoteWisalRepository(
            api = api { request ->
                calls++
                json(request, """{"success":true,"data":{}}""")
            },
            sessionStore = FakeTokenStore(),
        )

        val result = repository.updateReview(
            placeId = "p1",
            reviewId = "r1",
            review = ReviewDraft(rating = 0, internetSpeed = 4, quietness = 4, electricityReliability = 4),
        )

        assertTrue(result.isFailure)
        assertEquals(0, calls)
    }

    @Test
    fun `deleting a review sends a DELETE to the review id and refreshes the place`() = runTest {
        var method = ""
        var path = ""
        val repository = RemoteWisalRepository(
            api = api { request ->
                when {
                    request.method == "DELETE" -> {
                        method = request.method
                        path = request.url.encodedPath
                        json(request, """{"success":true,"data":{"deleted":true}}""")
                    }
                    request.url.encodedPath.endsWith("/places/p1") -> json(
                        request,
                        """{"success":true,"data":{"place":{"id":"p1","name":"مكان","rating":{"average":4.5,"count":1}}}}""",
                    )
                    else -> throw AssertionError("unexpected request: ${request.method} ${request.url}")
                }
            },
            sessionStore = FakeTokenStore(),
        )

        val updated = repository.deleteReview("p1", "r1").getOrThrow()

        assertEquals("DELETE", method)
        assertEquals("/api/v1/reviews/r1", path)
        assertEquals(1, updated.rating.count)
    }

    @Test
    fun `reporting a place posts the documented report payload`() = runTest {
        var path = ""
        var sentBody = ""
        val repository = RemoteWisalRepository(
            api = api { request ->
                path = request.url.encodedPath
                sentBody = request.bodyText()
                json(request, """{"success":true,"data":{"report":{"id":"rep1","status":"pending"}}}""")
            },
            sessionStore = FakeTokenStore(),
        )

        repository.reportPlace("p1", "المكان أغلق").getOrThrow()

        assertEquals("/api/v1/reports", path)
        assertTrue(sentBody, "\"targetType\":\"place\"" in sentBody)
        assertTrue(sentBody, "\"targetId\":\"p1\"" in sentBody)
        assertTrue(sentBody, "\"reasonType\":\"inaccurate\"" in sentBody)
        assertTrue(sentBody, "\"details\":\"المكان أغلق\"" in sentBody)
    }
}
