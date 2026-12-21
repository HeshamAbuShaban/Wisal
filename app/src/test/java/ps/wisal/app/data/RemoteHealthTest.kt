package ps.wisal.app.data

import java.io.IOException
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ps.wisal.app.core.model.User
import ps.wisal.app.core.network.ApiClient
import ps.wisal.app.core.storage.SessionHandle

/**
 * A degraded server answers /health with HTTP 503 and a payload that still
 * says {status:"degraded", database:"disconnected"}. That is a database
 * outage, not an unreachable server, and the app must keep the difference.
 */
class RemoteHealthTest {
    private class FakeTokenStore : SessionHandle {
        override var accessToken: String? = null
        override var refreshToken: String? = null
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

    @Test
    fun `a 503 health payload is kept as a degraded database state`() = runTest {
        val api = ApiClient(
            baseUrl = "https://example.invalid/api/v1/",
            sessionStore = FakeTokenStore(),
            client = OkHttpClient.Builder().addInterceptor { chain ->
                val request = chain.request()
                Response.Builder()
                    .request(request)
                    .protocol(Protocol.HTTP_1_1)
                    .code(503)
                    .message("Service Unavailable")
                    .body(
                        """{"success":true,"data":{"status":"degraded","database":"disconnected"}}"""
                            .toResponseBody("application/json".toMediaType()),
                    )
                    .build()
            }.build(),
        )
        val repository = RemoteWisalRepository(api, FakeTokenStore())

        val health = repository.health().getOrThrow()

        assertEquals("degraded", health.status)
        assertEquals("disconnected", health.database)
        assertFalse(health.isHealthy)
        assertFalse(health.isUnreachable)
        assertEquals("وضع محدود", health.label)
    }

    @Test
    fun `a health call without a network fails and is not reported as a database outage`() = runTest {
        val api = ApiClient(
            baseUrl = "https://example.invalid/api/v1/",
            sessionStore = FakeTokenStore(),
            client = OkHttpClient.Builder().addInterceptor { _ ->
                throw IOException("offline")
            }.build(),
        )
        val repository = RemoteWisalRepository(api, FakeTokenStore())

        val result = repository.health()

        assertTrue(result.isFailure)
    }
}
