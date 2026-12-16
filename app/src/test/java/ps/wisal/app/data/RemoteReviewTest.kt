package ps.wisal.app.data

import kotlinx.coroutines.test.runTest
import java.io.IOException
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
import ps.wisal.app.core.storage.SessionHandle

class RemoteReviewTest {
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

    private fun response(request: Request, body: String): Response = Response.Builder()
        .request(request)
        .protocol(Protocol.HTTP_1_1)
        .code(200)
        .message("OK")
        .body(body.toResponseBody("application/json".toMediaType()))
        .build()

    @Test
    fun `review request sends each sub-score separately`() = runTest {
        var sentBody = ""
        val api = ApiClient(
            baseUrl = "https://example.invalid/api/v1/",
            sessionStore = FakeTokenStore(),
            client = OkHttpClient.Builder().addInterceptor { chain ->
                val request = chain.request()
                if (request.method == "POST" && request.url.encodedPath.endsWith("/reviews")) {
                    sentBody = request.body?.let { body ->
                        val sink = okio.Buffer()
                        body.writeTo(sink)
                        sink.readUtf8()
                    }.orEmpty()
                    response(
                        request,
                        """{"success":true,"data":{"review":{"id":"r1","rating":4}}}""",
                    )
                } else {
                    throw IOException("no place fetch in this test")
                }
            }.build(),
        )
        val repository = RemoteWisalRepository(api = api, sessionStore = FakeTokenStore())

        // The follow-up place fetch needs no fake data: any failure is fine here,
        // we only care that the review POST was sent with the split scores.
        val result = repository.submitReview(
            id = "place-1",
            review = ReviewDraft(
                rating = 4,
                internetSpeed = 2,
                quietness = 5,
                electricityReliability = 1,
                comment = "هادئ",
            ),
        )

        assertTrue(result.isFailure)
        assertTrue("body was: $sentBody", "\"rating\":4" in sentBody)
        assertTrue("body was: $sentBody", "\"internetSpeed\":2" in sentBody)
        assertTrue("body was: $sentBody", "\"quietness\":5" in sentBody)
        assertTrue("body was: $sentBody", "\"electricityReliability\":1" in sentBody)
        assertTrue("body was: $sentBody", "\"comment\":\"هادئ\"" in sentBody)
    }

    @Test
    fun `invalid review is rejected before any network call`() = runTest {
        var calls = 0
        val api = ApiClient(
            baseUrl = "https://example.invalid/api/v1/",
            sessionStore = FakeTokenStore(),
            client = OkHttpClient.Builder().addInterceptor { chain ->
                calls++
                response(chain.request(), "{}")
            }.build(),
        )
        val repository = RemoteWisalRepository(api = api, sessionStore = FakeTokenStore())

        val result = repository.submitReview(
            id = "place-1",
            review = ReviewDraft(
                rating = 4,
                internetSpeed = 4,
                quietness = 0,
                electricityReliability = 4,
            ),
        )

        assertTrue(result.isFailure)
        assertEquals(0, calls)
    }
}
