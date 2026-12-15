package ps.wisal.app.core.storage

import android.content.Context
import com.google.gson.Gson
import ps.wisal.app.core.model.User

/**
 * The token surface [ps.wisal.app.core.network.ApiClient] needs. Keeping it an
 * interface lets network tests run on the JVM with an in-memory fake instead of
 * SharedPreferences.
 */
interface TokenStore {
    val accessToken: String?
    val refreshToken: String?
    fun saveTokens(accessToken: String, refreshToken: String?)
}

/**
 * Small, synchronous session store. Tokens are kept in private SharedPreferences
 * for the starter. Before a production release, move them to
 * EncryptedSharedPreferences or a Keystore-backed DataStore.
 */
class SessionStore(
    context: Context,
    private val gson: Gson = Gson(),
) : TokenStore {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override val accessToken: String?
        get() = prefs.getString(KEY_ACCESS_TOKEN, null)

    override val refreshToken: String?
        get() = prefs.getString(KEY_REFRESH_TOKEN, null)

    val hasSession: Boolean
        get() = !accessToken.isNullOrBlank()

    fun currentUser(): User? =
        prefs.getString(KEY_USER, null)?.let { raw ->
            runCatching { gson.fromJson(raw, User::class.java) }.getOrNull()
        }

    fun save(user: User, accessToken: String, refreshToken: String?) {
        prefs.edit()
            .putString(KEY_ACCESS_TOKEN, accessToken)
            .putString(KEY_REFRESH_TOKEN, refreshToken)
            .putString(KEY_USER, gson.toJson(user))
            .apply()
    }

    override fun saveTokens(accessToken: String, refreshToken: String?) {
        prefs.edit()
            .putString(KEY_ACCESS_TOKEN, accessToken)
            .putString(KEY_REFRESH_TOKEN, refreshToken)
            .apply()
    }

    fun saveUser(user: User) {
        prefs.edit().putString(KEY_USER, gson.toJson(user)).apply()
    }

    fun clear() {
        prefs.edit().clear().apply()
    }

    private companion object {
        const val PREFS_NAME = "wisal_session"
        const val KEY_ACCESS_TOKEN = "access_token"
        const val KEY_REFRESH_TOKEN = "refresh_token"
        const val KEY_USER = "user"
    }
}
