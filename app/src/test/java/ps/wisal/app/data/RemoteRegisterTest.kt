package ps.wisal.app.data

import com.google.gson.JsonParser
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ps.wisal.app.core.model.User
import ps.wisal.app.core.network.ApiClient
import ps.wisal.app.core.network.ApiException
import ps.wisal.app.core.storage.SessionHandle

/**
 * Exercises POST auth/register against a fake OkHttp interceptor and a fake
 * session store. No request leaves the JVM.
 */
class RemoteRegisterTest {
    private class FakeSession : SessionHandle {
        override var accessToken: String? = null
        override var refreshToken: String? = null
        override var hasSession: Boolean = false
            private set
        private var user: User? = null
        var saveCount = 0
            private set

        override fun currentUser(): User? = user

        override fun save(user: User, accessToken: String, refreshToken: String?) {
            this.user = user
            this.accessToken = accessToken
            this.refreshToken = refreshToken
            hasSession = accessToken.isNotBlank()
            saveCount++
        }

        override fun saveUser(user: User) {
            this.user = user
        }

        override fun clear() {
            accessToken = null
            refreshToken = null
            hasSession = false
            user = null
        }

        override fun saveTokens(accessToken: String, refreshToken: String?) {
            this.accessToken = accessToken
            this.refreshToken = refreshToken
            hasSession = accessToken.isNotBlank()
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

    private fun api(handler: (Request) -> Response): ApiClient =
        ApiClient(
            baseUrl = "https://example.invalid/api/v1/",
            sessionStore = FakeSession(),
            client = OkHttpClient.Builder().addInterceptor { chain -> handler(chain.request()) }.build(),
        )

    private fun Request.bodyText(): String {
        val body = this.body ?: return ""
        val sink = okio.Buffer()
        body.writeTo(sink)
        return sink.readUtf8()
    }

    private val registerOk = """
        {"success":true,"data":{
          "user":{"id":"u1","displayName":"أحمد محمد","email":"ahmed@example.com",
                  "phone":"+970591234567","role":"user","status":"active","reputationScore":0},
          "tokens":{"tokenType":"Bearer","accessToken":"access-1","expiresIn":"15m",
                    "refreshToken":"refresh-1","refreshExpiresAt":"2027-01-12T10:00:00.000Z"}
        }}
    """.trimIndent()

    private val meOk = """
        {"success":true,"data":{
          "user":{"id":"u1","displayName":"أحمد محمد","email":"ahmed@example.com",
                  "phone":"+970591234567","role":"user","status":"active","reputationScore":2},
          "stats":{"placesAdded":0,"statusReportsCount":0,"reviewsCount":0,"favoritesCount":0}
        }}
    """.trimIndent()

    @Test
    fun `registration posts auth-register with fields and saves tokens and user`() = runTest {
        val store = FakeSession()
        var registerPath: String? = null
        var registerMethod: String? = null
        var registerAuthHeader: String? = null
        var registerBody: String? = null
        val api = ApiClient(
            baseUrl = "https://example.invalid/api/v1/",
            sessionStore = store,
            client = OkHttpClient.Builder().addInterceptor { chain ->
                val request = chain.request()
                when {
                    request.url.encodedPath.endsWith("/auth/register") -> {
                        registerPath = request.url.encodedPath
                        registerMethod = request.method
                        registerAuthHeader = request.header("Authorization")
                        registerBody = request.bodyText()
                        jsonResponse(request, 200, registerOk)
                    }
                    request.url.encodedPath.endsWith("/users/me/favorites") ->
                        jsonResponse(request, 200, """{"success":true,"data":{"items":[]}}""")
                    request.url.encodedPath.endsWith("/users/me") ->
                        jsonResponse(request, 200, meOk)
                    else -> throw AssertionError("unexpected request: ${request.url}")
                }
            }.build(),
        )
        val repository = RemoteWisalRepository(api = api, sessionStore = store)

        val user = repository.register(
            displayName = "  أحمد محمد  ",
            email = " ahmed@example.com ",
            phone = " +970591234567 ",
            password = "StrongPassword123",
        ).getOrThrow()

        assertEquals("/api/v1/auth/register", registerPath)
        assertEquals("POST", registerMethod)
        assertNull(registerAuthHeader)

        val body = JsonParser.parseString(registerBody).asJsonObject
        assertEquals("أحمد محمد", body.get("displayName").asString)
        assertEquals("ahmed@example.com", body.get("email").asString)
        assertEquals("+970591234567", body.get("phone").asString)
        assertEquals("StrongPassword123", body.get("password").asString)
        assertTrue(body.get("deviceInfo").asString.isNotBlank())

        assertEquals("access-1", store.accessToken)
        assertEquals("refresh-1", store.refreshToken)
        assertTrue(store.hasSession)
        assertTrue(store.saveCount >= 1)
        assertEquals("u1", store.currentUser()?.id)
        assertEquals("u1", user.id)
        assertEquals("أحمد محمد", user.displayName)
        assertEquals("ahmed@example.com", user.email)
        assertEquals("+970591234567", user.phone)
        assertEquals(2, user.reputationScore)
    }

    @Test
    fun `registration validation failure calls no endpoint and saves no session`() = runTest {
        val store = FakeSession()
        var requests = 0
        val api = api { request ->
            requests++
            jsonResponse(request, 200, registerOk)
        }
        val repository = RemoteWisalRepository(api = api, sessionStore = store)

        val result = repository.register(
            displayName = "   ",
            email = "ahmed@example.com",
            phone = "+970591234567",
            password = "StrongPassword123",
        )

        assertTrue(result.isFailure)
        val error = result.exceptionOrNull() as ApiException
        assertEquals("VALIDATION", error.code)
        assertEquals("أدخل الاسم الكامل.", error.message)
        assertEquals(0, requests)
        assertNull(store.accessToken)
        assertNull(store.currentUser())
    }

    @Test
    fun `registration server error surface message and leaves session empty`() = runTest {
        val store = FakeSession()
        val api = api { request ->
            jsonResponse(
                request,
                409,
                """{"success":false,"error":{"code":"EMAIL_TAKEN","message":"البريد مستخدم بالفعل."}}""",
            )
        }
        val repository = RemoteWisalRepository(api = api, sessionStore = store)

        val result = repository.register(
            displayName = "أحمد محمد",
            email = "ahmed@example.com",
            phone = "+970591234567",
            password = "StrongPassword123",
        )

        assertTrue(result.isFailure)
        val error = result.exceptionOrNull() as ApiException
        assertEquals("EMAIL_TAKEN", error.code)
        assertEquals("البريد مستخدم بالفعل.", error.message)
        assertNull(store.accessToken)
        assertNull(store.currentUser())
    }

    @Test
    fun `registration without tokens fails instead of saving a session`() = runTest {
        val store = FakeSession()
        val api = api { request ->
            jsonResponse(
                request,
                200,
                """{"success":true,"data":{"user":{"id":"u1","displayName":"أحمد"}}}""",
            )
        }
        val repository = RemoteWisalRepository(api = api, sessionStore = store)

        val result = repository.register(
            displayName = "أحمد محمد",
            email = "ahmed@example.com",
            phone = "+970591234567",
            password = "StrongPassword123",
        )

        assertTrue(result.isFailure)
        assertEquals("BAD_RESPONSE", (result.exceptionOrNull() as ApiException).code)
        assertNull(store.accessToken)
        assertNull(store.currentUser())
    }
}
