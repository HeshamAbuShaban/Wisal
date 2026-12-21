package ps.wisal.app.core.network

import android.os.Build
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.JsonParser
import com.google.gson.reflect.TypeToken
import java.io.IOException
import java.lang.reflect.Type
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import ps.wisal.app.BuildConfig
import ps.wisal.app.core.network.dto.ApiEnvelope
import ps.wisal.app.core.network.dto.AuthDataDto
import ps.wisal.app.core.network.dto.ConstantsDataDto
import ps.wisal.app.core.network.dto.ContributionsDataDto
import ps.wisal.app.core.network.dto.FavoriteDataDto
import ps.wisal.app.core.network.dto.FavoritesPageDto
import ps.wisal.app.core.network.dto.HealthDataDto
import ps.wisal.app.core.network.dto.LoginRequest
import ps.wisal.app.core.network.dto.LogoutDataDto
import ps.wisal.app.core.network.dto.LogoutRequest
import ps.wisal.app.core.network.dto.MeDataDto
import ps.wisal.app.core.network.dto.PlaceDataDto
import ps.wisal.app.core.network.dto.PlacesPageDto
import ps.wisal.app.core.network.dto.RefreshRequest
import ps.wisal.app.core.network.dto.RegisterRequest
import ps.wisal.app.core.network.dto.ReportDataDto
import ps.wisal.app.core.network.dto.ReportRequest
import ps.wisal.app.core.network.dto.ReviewDataDto
import ps.wisal.app.core.network.dto.ReviewDeleteDataDto
import ps.wisal.app.core.network.dto.ReviewRequest
import ps.wisal.app.core.network.dto.ReviewsPageDto
import ps.wisal.app.core.network.dto.StatusReportDataDto
import ps.wisal.app.core.network.dto.StatusReportRequest
import ps.wisal.app.core.network.dto.StatusReportsPageDto
import ps.wisal.app.core.network.dto.SuggestPlaceDataDto
import ps.wisal.app.core.network.dto.SuggestPlaceRequest
import ps.wisal.app.core.network.dto.UpdateReviewRequest
import ps.wisal.app.core.storage.TokenStore

open class ApiException(
    val code: String,
    override val message: String,
    val httpStatus: Int? = null,
) : Exception(message)

/**
 * The session can no longer be repaired: the refresh token was rejected, the
 * refresh call failed, or its answer could not be read. The UI must clear the
 * session and send the user back to Auth.
 */
class SessionExpiredException : ApiException(
    code = "SESSION_EXPIRED",
    message = "انتهت صلاحية الجلسة. سجّل الدخول من جديد.",
    httpStatus = 401,
)

class ApiClient(
    baseUrl: String,
    private val sessionStore: TokenStore,
    private val gson: Gson = GsonBuilder().create(),
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .build(),
) {
    private val baseUrl = baseUrl.trimEnd('/') + "/"
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val refreshLock = Any()

    suspend fun health(): HealthDataDto = withContext(Dispatchers.IO) {
        val response = perform(buildRequest("GET", "health", null, auth = false))
        if (response.code in 200..299) {
            parse(response, HealthDataDto::class.java) ?: throw emptyData(response.code)
        } else {
            // A degraded server answers 503 with a health payload
            // {status:"degraded", database:"disconnected"}. Keep that payload
            // so the UI can tell a database outage from an unreachable server.
            val envelope = runCatching {
                @Suppress("UNCHECKED_CAST")
                gson.fromJson(
                    response.body,
                    envelopeType(HealthDataDto::class.java),
                ) as? ApiEnvelope<HealthDataDto>
            }.getOrNull()
            val data = envelope?.data
            if (envelope?.success == true && data != null) data else throw parseError(response)
        }
    }

    suspend fun constants(): ConstantsDataDto =
        publicGet("meta/constants", ConstantsDataDto::class.java)

    suspend fun login(identifier: String, password: String): AuthDataDto =
        publicPost(
            path = "auth/login",
            body = LoginRequest(
                identifier = identifier.trim(),
                password = password,
                deviceInfo = deviceInfo(),
            ),
            type = AuthDataDto::class.java,
        )

    suspend fun register(
        displayName: String,
        email: String,
        phone: String,
        password: String,
    ): AuthDataDto =
        publicPost(
            path = "auth/register",
            body = RegisterRequest(
                displayName = displayName.trim(),
                email = email.trim(),
                phone = phone.trim(),
                password = password,
                deviceInfo = deviceInfo(),
            ),
            type = AuthDataDto::class.java,
        )

    suspend fun logout(): Boolean {
        val refreshToken = sessionStore.refreshToken ?: return true
        return runCatching {
            publicPostOrNull<LogoutDataDto>(
                path = "auth/logout",
                body = LogoutRequest(refreshToken = refreshToken),
                type = LogoutDataDto::class.java,
            )?.loggedOut ?: true
        }.getOrDefault(true)
    }

    suspend fun me(): MeDataDto =
        authGet("users/me", MeDataDto::class.java)

    suspend fun places(
        query: String? = null,
        category: String? = null,
        area: String? = null,
        service: String? = null,
        availableNow: Boolean = false,
        limit: Int = 20,
        cursor: String? = null,
    ): PlacesPageDto {
        val params = mutableMapOf<String, String?>(
            "limit" to limit.toString(),
        )
        query?.takeIf { it.isNotBlank() }?.let { params["q"] = it }
        category?.takeIf { it.isNotBlank() }?.let { params["category"] = it }
        area?.takeIf { it.isNotBlank() }?.let { params["area"] = it }
        service?.takeIf { it.isNotBlank() }?.let { params["service"] = it }
        if (availableNow) params["status"] = "available"
        cursor?.takeIf { it.isNotBlank() }?.let { params["cursor"] = it }
        return publicGet("places", PlacesPageDto::class.java, params)
    }

    suspend fun place(id: String): PlaceDataDto =
        publicGet("places/$id", PlaceDataDto::class.java)

    suspend fun favorites(): FavoritesPageDto =
        authGet(
            path = "users/me/favorites",
            type = FavoritesPageDto::class.java,
            query = mapOf("limit" to "50"),
        )

    suspend fun addFavorite(id: String): FavoriteDataDto? =
        authRequestOrNull("PUT", "places/$id/favorite", null, FavoriteDataDto::class.java)

    suspend fun removeFavorite(id: String): FavoriteDataDto? =
        authRequestOrNull("DELETE", "places/$id/favorite", null, FavoriteDataDto::class.java)

    suspend fun contributions(): ContributionsDataDto =
        authGet("users/me/contributions", ContributionsDataDto::class.java)

    // Write calls below accept `data: null` on success: the server may answer
    // 200 with no payload, and that must count as done, not as an error.
    suspend fun statusReport(id: String, request: StatusReportRequest): StatusReportDataDto? =
        authPostOrNull("places/$id/status-reports", request, StatusReportDataDto::class.java)

    suspend fun confirmStatus(id: String): StatusReportDataDto? =
        authPostOrNull(
            path = "places/$id/status-reports/confirm",
            body = emptyMap<String, Any>(),
            type = StatusReportDataDto::class.java,
        )

    suspend fun reviews(id: String, limit: Int = 20): ReviewsPageDto =
        publicGet(
            path = "places/$id/reviews",
            type = ReviewsPageDto::class.java,
            query = mapOf("limit" to limit.toString()),
        )

    suspend fun addReview(id: String, request: ReviewRequest): ReviewDataDto? =
        authPostOrNull("places/$id/reviews", request, ReviewDataDto::class.java)

    suspend fun updateReview(reviewId: String, request: UpdateReviewRequest): ReviewDataDto? =
        authRequestOrNull("PATCH", "reviews/$reviewId", request, ReviewDataDto::class.java)

    suspend fun deleteReview(reviewId: String): ReviewDeleteDataDto? =
        authRequestOrNull("DELETE", "reviews/$reviewId", null, ReviewDeleteDataDto::class.java)

    suspend fun statusHistory(id: String, limit: Int = 10): StatusReportsPageDto =
        publicGet(
            path = "places/$id/status-reports",
            type = StatusReportsPageDto::class.java,
            query = mapOf("limit" to limit.toString()),
        )

    suspend fun submitReport(request: ReportRequest): ReportDataDto? =
        authPostOrNull("reports", request, ReportDataDto::class.java)

    suspend fun suggestPlace(request: SuggestPlaceRequest): SuggestPlaceDataDto? =
        authPostOrNull("places", request, SuggestPlaceDataDto::class.java)

    private suspend fun <T> publicGet(
        path: String,
        type: Type,
        query: Map<String, String?> = emptyMap(),
    ): T = withContext(Dispatchers.IO) {
        val response = perform(buildRequest("GET", path, null, auth = false, query = query))
        parse(response, type) ?: throw emptyData(response.code)
    }

    private suspend fun <T> publicPost(path: String, body: Any?, type: Type): T =
        withContext(Dispatchers.IO) {
            val response = perform(buildRequest("POST", path, body, auth = false))
            parse(response, type) ?: throw emptyData(response.code)
        }

    private suspend fun <T> publicPostOrNull(path: String, body: Any?, type: Type): T? =
        withContext(Dispatchers.IO) {
            parse(perform(buildRequest("POST", path, body, auth = false)), type, allowNullData = true)
        }

    private suspend fun <T> authGet(
        path: String,
        type: Type,
        query: Map<String, String?> = emptyMap(),
    ): T = executeWithAuth({ buildRequest("GET", path, null, auth = true, query = query) }, type)
        ?: throw emptyData(200)

    private suspend fun <T> authPost(path: String, body: Any?, type: Type): T =
        executeWithAuth({ buildRequest("POST", path, body, auth = true) }, type) ?: throw emptyData(200)

    private suspend fun <T> authPostOrNull(path: String, body: Any?, type: Type): T? =
        executeWithAuth({ buildRequest("POST", path, body, auth = true) }, type, allowNullData = true)

    private suspend fun <T> authRequestOrNull(
        method: String,
        path: String,
        body: Any?,
        type: Type,
    ): T? = executeWithAuth({ buildRequest(method, path, body, auth = true) }, type, allowNullData = true)

    private suspend fun <T> executeWithAuth(
        builder: () -> Request,
        type: Type,
        allowNullData: Boolean = false,
    ): T? =
        withContext(Dispatchers.IO) {
            var response = perform(builder())
            if (response.code == 401) {
                if (!refreshTokensBlocking()) throw SessionExpiredException()
                response = perform(builder())
                if (response.code == 401) throw SessionExpiredException()
            }
            parse(response, type, allowNullData)
        }

    /**
     * Refreshes the session. Any failure (missing refresh token, network error,
     * non-2xx answer, unparseable body, missing access token) returns false so
     * the caller can surface [SessionExpiredException] instead of a generic error.
     */
    private fun refreshTokensBlocking(): Boolean = synchronized(refreshLock) {
        runCatching { refreshTokensLocked() }.getOrDefault(false)
    }

    private fun refreshTokensLocked(): Boolean {
        val refreshToken = sessionStore.refreshToken ?: return false
        val response = perform(
            buildRequest(
                method = "POST",
                path = "auth/refresh",
                body = RefreshRequest(refreshToken),
                auth = false,
            ),
        )
        if (response.code !in 200..299) return false

        val envelope = runCatching {
            @Suppress("UNCHECKED_CAST")
            gson.fromJson(
                response.body,
                envelopeType(AuthDataDto::class.java),
            ) as? ApiEnvelope<AuthDataDto>
        }.getOrNull() ?: return false

        val tokens = envelope.data?.tokens ?: return false
        val accessToken = tokens.accessToken ?: return false
        sessionStore.saveTokens(accessToken, tokens.refreshToken ?: refreshToken)
        return true
    }

    private fun buildRequest(
        method: String,
        path: String,
        body: Any?,
        auth: Boolean,
        query: Map<String, String?> = emptyMap(),
    ): Request {
        val builder = Request.Builder()
            .url(url(path, query))
            .header("Accept", "application/json")

        if (auth) {
            sessionStore.accessToken?.takeIf { it.isNotBlank() }?.let {
                builder.header("Authorization", "Bearer $it")
            }
        }

        val requestBody = body?.let { gson.toJson(it).toRequestBody(jsonMediaType) }
        when (method) {
            "GET" -> builder.get()
            "DELETE" -> builder.delete()
            "PUT" -> builder.put(requestBody ?: "{}".toRequestBody(jsonMediaType))
            "PATCH" -> builder.patch(requestBody ?: "{}".toRequestBody(jsonMediaType))
            "POST" -> builder.post(requestBody ?: "{}".toRequestBody(jsonMediaType))
            else -> error("Unsupported HTTP method: $method")
        }
        return builder.build()
    }

    private fun url(path: String, query: Map<String, String?>): HttpUrl {
        val builder = (baseUrl + path.trimStart('/')).toHttpUrl().newBuilder()
        query.forEach { (key, value) ->
            if (!value.isNullOrBlank()) builder.addQueryParameter(key, value)
        }
        return builder.build()
    }

    private fun perform(request: Request): RawResponse {
        return try {
            client.newCall(request).execute().use { response ->
                RawResponse(response.code, response.body?.string().orEmpty())
            }
        } catch (error: IOException) {
            throw ApiException(
                code = "NETWORK_ERROR",
                message = "تعذّر الاتصال بالخادم. تحقق من الشبكة وحاول مجدداً.",
            )
        }
    }

    private fun <T> parse(response: RawResponse, type: Type, allowNullData: Boolean = false): T? {
        if (response.code !in 200..299) throw parseError(response)

        val envelope = runCatching {
            @Suppress("UNCHECKED_CAST")
            gson.fromJson(response.body, envelopeType(type)) as? ApiEnvelope<T>
        }.getOrNull() ?: throw ApiException(
            code = "BAD_RESPONSE",
            message = "وصل رد غير متوقع من الخادم.",
            httpStatus = response.code,
        )

        if (!envelope.success) {
            throw ApiException(
                code = envelope.error?.code ?: "REQUEST_FAILED",
                message = envelope.error?.message ?: "تعذّر إكمال الطلب.",
                httpStatus = response.code,
            )
        }

        if (envelope.data == null && !allowNullData) throw emptyData(response.code)
        return envelope.data
    }

    private fun emptyData(httpStatus: Int): ApiException = ApiException(
        code = "EMPTY_RESPONSE",
        message = "لم تصل بيانات من الخادم.",
        httpStatus = httpStatus,
    )

    private fun parseError(response: RawResponse): ApiException {
        val fallback = when (response.code) {
            401 -> "انتهت الجلسة. سجّل الدخول من جديد."
            403 -> "لا تملك صلاحية لهذا الإجراء."
            404 -> "العنصر المطلوب غير موجود."
            429 -> "طلبات كثيرة في وقت قصير. انتظر قليلاً."
            in 500..599 -> "الخادم غير متاح حالياً. جرّب لاحقاً."
            else -> "تعذّر إكمال الطلب."
        }

        return runCatching {
            val root = JsonParser.parseString(response.body)
            if (!root.isJsonObject) {
                return@runCatching ApiException("HTTP_${response.code}", fallback, response.code)
            }
            val error = root.asJsonObject.getAsJsonObject("error")
            val code = error?.get("code")?.takeIf { it.isJsonPrimitive }?.asString
                ?: "HTTP_${response.code}"
            val message = error?.get("message")?.takeIf { it.isJsonPrimitive }?.asString
                ?: fallback
            ApiException(code, message, response.code)
        }.getOrElse {
            ApiException("HTTP_${response.code}", fallback, response.code)
        }
    }

    private fun envelopeType(payloadType: Type): Type =
        TypeToken.getParameterized(ApiEnvelope::class.java, payloadType).type

    private fun deviceInfo(): String {
        val manufacturer = (Build.MANUFACTURER ?: "Android")
            .replaceFirstChar { it.titlecase() }
        val model = Build.MODEL ?: "Device"
        val release = Build.VERSION.RELEASE ?: ""
        return "$manufacturer $model · Android $release · Wisal ${BuildConfig.VERSION_NAME}"
    }

    private data class RawResponse(
        val code: Int,
        val body: String,
    )
}
