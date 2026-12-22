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

/** The session surface the repositories need; fakeable on the JVM. */
interface SessionHandle : TokenStore {
    val hasSession: Boolean
    fun currentUser(): User?
    fun save(user: User, accessToken: String, refreshToken: String?)
    fun saveUser(user: User)
    fun clear()
}

/**
 * Small, synchronous session store. Tokens and the cached user profile are
 * encrypted with an Android Keystore key before they are written to private
 * SharedPreferences ([AndroidKeyStoreCipher]). Plain values from older
 * installs are read once and re-encrypted on the next save.
 */
class SessionStore(
    context: Context,
    private val gson: Gson = Gson(),
    private val cipher: SecretCipher = AndroidKeyStoreCipher(),
) : SessionHandle {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override val accessToken: String?
        get() = readSecret(KEY_ACCESS_TOKEN)

    override val refreshToken: String?
        get() = readSecret(KEY_REFRESH_TOKEN)

    override val hasSession: Boolean
        get() = !accessToken.isNullOrBlank()

    override fun currentUser(): User? =
        readSecret(KEY_USER)?.let { raw ->
            runCatching { gson.fromJson(raw, User::class.java) }.getOrNull()
        }

    override fun save(user: User, accessToken: String, refreshToken: String?) {
        prefs.edit()
            .putSecret(KEY_ACCESS_TOKEN, accessToken)
            .putSecret(KEY_REFRESH_TOKEN, refreshToken)
            .putSecret(KEY_USER, gson.toJson(user))
            .apply()
    }

    override fun saveTokens(accessToken: String, refreshToken: String?) {
        prefs.edit()
            .putSecret(KEY_ACCESS_TOKEN, accessToken)
            .putSecret(KEY_REFRESH_TOKEN, refreshToken)
            .apply()
    }

    override fun saveUser(user: User) {
        prefs.edit().putSecret(KEY_USER, gson.toJson(user)).apply()
    }

    override fun clear() {
        prefs.edit().clear().apply()
    }

    private fun readSecret(key: String): String? {
        val raw = prefs.getString(key, null) ?: return null
        return cipher.decrypt(raw)
    }

    private fun android.content.SharedPreferences.Editor.putSecret(
        key: String,
        value: String?,
    ): android.content.SharedPreferences.Editor {
        if (value == null) return remove(key)
        // If the Keystore cannot encrypt on a broken device, keep the session
        // usable instead of failing login; the next save retries encryption.
        val stored = runCatching { cipher.encrypt(value) }.getOrDefault(value)
        return putString(key, stored)
    }

    private companion object {
        const val PREFS_NAME = "wisal_session"
        const val KEY_ACCESS_TOKEN = "access_token"
        const val KEY_REFRESH_TOKEN = "refresh_token"
        const val KEY_USER = "user"
    }
}
