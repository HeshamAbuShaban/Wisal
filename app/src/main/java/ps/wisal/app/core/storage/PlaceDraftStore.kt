package ps.wisal.app.core.storage

import android.content.Context
import com.google.gson.Gson
import ps.wisal.app.core.model.PlaceDraft

/**
 * Keeps one in-progress place suggestion per account on the device, so the
 * answers the user typed survive leaving the screen, process death and a
 * restart. The draft is cleared only after the suggestion is sent or queued.
 */
class PlaceDraftStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()

    fun load(ownerUserId: String): PlaceDraft? {
        if (ownerUserId.isBlank()) return null
        val raw = prefs.getString(key(ownerUserId), null) ?: return null
        return runCatching { gson.fromJson(raw, PlaceDraft::class.java) }.getOrNull()
    }

    fun save(ownerUserId: String, draft: PlaceDraft) {
        if (ownerUserId.isBlank()) return
        prefs.edit().putString(key(ownerUserId), gson.toJson(draft)).apply()
    }

    fun clear(ownerUserId: String) {
        if (ownerUserId.isBlank()) return
        prefs.edit().remove(key(ownerUserId)).apply()
    }

    private fun key(ownerUserId: String): String = "place_$ownerUserId"

    private companion object {
        const val PREFS_NAME = "wisal_drafts"
    }
}
