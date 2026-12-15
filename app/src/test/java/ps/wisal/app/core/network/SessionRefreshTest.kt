package ps.wisal.app.core.network

import java.io.IOException
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ps.wisal.app.core.storage.TokenStore

/**
 * Exercises the refresh path against a fake OkHttp interceptor. No request ever
 * leaves the JVM.
 */
class SessionRefreshTest {
    private class FakeTokenStore(
        override var accessToken: String? = "old-access",
        override var refreshToken: String? = "refresh-1",
    ) : TokenStore {
        var saveCount = 0
            private set

        override fun saveTokens(accessToken: String, refreshToken: String?) {
            this.accessToken = accessToken
            this.refreshToken = refreshToken
            saveCount++
        }
    }

    private fun jsonResponse(request: Request, code: Int, body: String): Response =
        Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message(if (code in 200..299) "OK" else "Error")
            .body(body.toResponseBody("application/json".toMediaType()))
            .build()

    private fun client(handler: (Request) -> Response): OkHttpClient =
        OkHttpClient.Builder().addInterceptor { chain -> handler(chain.request()) }.build()

    private fun api(store: TokenStore, handler: (Request) -> Response): ApiClient =
        ApiClient(
            baseUrl = "https://example.invalid/api/v1/",
            sessionStore = store,
            client = client(handler),
        )

    private val unauthorized = """{"success":false,"error":{"code":"UNAUTHORIZED","message":"expired"}}"""
    private val refreshBody = """{"success":true,"data":{"tokens":{"accessToken":"new-access","refreshToken":"refresh-2"}}}"""

    @Test
    fun `401 on refresh throws SessionExpiredException`() = runTest {
        val store = FakeTokenStore()
        val api = api(store) { request ->
            if (request.url.encodedPath.endsWith("/auth/refresh")) {
                jsonResponse(request, 401, unauthorized)
            } else {
                jsonResponse(request, 401, unauthorized)
            }
        }

        val error = runCatching { api.me() }.exceptionOrNull()

        assertTrue("expected SessionExpiredException, got $error", error is SessionExpiredException)
        assertEquals("SESSION_EXPIRED", (error as ApiException).code)
        assertEquals("انتهت صلاحية الجلسة. سجّل الدخول من جديد.", error.message)
        assertEquals(0, store.saveCount)
    }

    @Test
    fun `network error during refresh throws SessionExpiredException`() = runTest {
        val store = FakeTokenStore()
        val api = api(store) { request ->
            if (request.url.encodedPath.endsWith("/auth/refresh")) {
                throw IOException("offline")
            } else {
                jsonResponse(request, 401, unauthorized)
            }
        }

        val error = runCatching { api.me() }.exceptionOrNull()

        assertTrue("expected SessionExpiredException, got $error", error is SessionExpiredException)
    }

    @Test
    fun `unparseable refresh response throws SessionExpiredException`() = runTest {
        val store = FakeTokenStore()
        val api = api(store) { request ->
            if (request.url.encodedPath.endsWith("/auth/refresh")) {
                jsonResponse(request, 200, "not json at all")
            } else {
                jsonResponse(request, 401, unauthorized)
            }
        }

        val error = runCatching { api.me() }.exceptionOrNull()

        assertTrue("expected SessionExpiredException, got $error", error is SessionExpiredException)
        assertEquals(0, store.saveCount)
    }

    @Test
    fun `missing refresh token throws SessionExpiredException without calling refresh`() = runTest {
        val store = FakeTokenStore(refreshToken = null)
        var refreshCalls = 0
        val api = api(store) { request ->
            if (request.url.encodedPath.endsWith("/auth/refresh")) {
                refreshCalls++
                jsonResponse(request, 200, refreshBody)
            } else {
                jsonResponse(request, 401, unauthorized)
            }
        }

        val error = runCatching { api.me() }.exceptionOrNull()

        assertTrue("expected SessionExpiredException, got $error", error is SessionExpiredException)
        assertEquals(0, refreshCalls)
    }

    @Test
    fun `successful refresh saves tokens and retries the original request`() = runTest {
        val store = FakeTokenStore()
        val seenAuthHeaders = mutableListOf<String?>()
        val api = api(store) { request ->
            when {
                request.url.encodedPath.endsWith("/auth/refresh") ->
                    jsonResponse(request, 200, refreshBody)
                seenAuthHeaders.isEmpty() -> {
                    seenAuthHeaders += request.header("Authorization")
                    jsonResponse(request, 401, unauthorized)
                }
                else -> {
                    seenAuthHeaders += request.header("Authorization")
                    jsonResponse(request, 200, """{"success":true,"data":{"user":{"id":"u1","displayName":"هشام"}}}""")
                }
            }
        }

        val me = api.me()

        assertNotNull(me.user)
        assertEquals(1, store.saveCount)
        assertEquals("new-access", store.accessToken)
        assertEquals("refresh-2", store.refreshToken)
        assertEquals("Bearer old-access", seenAuthHeaders.first())
        assertEquals("Bearer new-access", seenAuthHeaders.last())
    }

    @Test
    fun `retry still 401 after a successful refresh throws SessionExpiredException`() = runTest {
        val store = FakeTokenStore()
        val api = api(store) { request ->
            if (request.url.encodedPath.endsWith("/auth/refresh")) {
                jsonResponse(request, 200, refreshBody)
            } else {
                jsonResponse(request, 401, unauthorized)
            }
        }

        val error = runCatching { api.me() }.exceptionOrNull()

        assertTrue("expected SessionExpiredException, got $error", error is SessionExpiredException)
        assertEquals("new-access", store.accessToken)
    }
}
