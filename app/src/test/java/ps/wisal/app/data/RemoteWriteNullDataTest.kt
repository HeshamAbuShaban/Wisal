package ps.wisal.app.data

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
import ps.wisal.app.core.model.PlaceCategory
import ps.wisal.app.core.model.PlaceDraft
import ps.wisal.app.core.model.User
import ps.wisal.app.core.network.ApiClient
import ps.wisal.app.core.network.dto.ReviewRequest
import ps.wisal.app.core.network.dto.StatusReportRequest
import ps.wisal.app.core.network.toRequest
import ps.wisal.app.core.storage.SessionHandle

/**
 * Some write endpoints can answer 200 with `data: null`. That is a success,
 * not an empty response error; the client must accept it and count the write
 * as done.
 */
class RemoteWriteNullDataTest {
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

    private fun nullDataApi(): ApiClient = ApiClient(
        baseUrl = "https://example.invalid/api/v1/",
        sessionStore = FakeTokenStore(),
        client = OkHttpClient.Builder().addInterceptor { chain ->
            val request = chain.request()
            Response.Builder()
                .request(request)
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .body("""{"success":true,"data":null}""".toResponseBody("application/json".toMediaType()))
                .build()
        }.build(),
    )

    @Test
    fun `favorite toggle accepts a null data payload`() = runTest {
        val repository = RemoteWisalRepository(
            api = nullDataApi(),
            sessionStore = FakeTokenStore(),
            cache = InMemoryPlaceCache(),
        )

        assertEquals(true, repository.setFavorite("p1", true).getOrThrow())
        assertEquals(false, repository.setFavorite("p1", false).getOrThrow())
    }

    @Test
    fun `status report, confirm, review and suggest accept a null data payload`() = runTest {
        val api = nullDataApi()
        val request = StatusReportRequest(electricity = "available", internet = "available")

        assertNull(api.statusReport("p1", request))
        assertNull(api.confirmStatus("p1"))
        assertNull(
            api.addReview(
                id = "p1",
                request = ReviewRequest(
                    rating = 4,
                    internetSpeed = 4,
                    quietness = 4,
                    electricityReliability = 4,
                ),
            ),
        )
        assertNull(
            api.suggestPlace(
                PlaceDraft(
                    name = "مكتبة تجريبية",
                    category = PlaceCategory.LIBRARY,
                    area = "غزة",
                ).toRequest(),
            ),
        )
    }

    @Test
    fun `an empty response to a read is still an error`() = runTest {
        val repository = RemoteWisalRepository(
            api = nullDataApi(),
            sessionStore = FakeTokenStore(),
            cache = InMemoryPlaceCache(),
        )

        assertTrue(repository.contributions().isFailure)
    }
}
