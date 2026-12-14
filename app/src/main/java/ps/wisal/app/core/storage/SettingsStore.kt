package ps.wisal.app.core.storage

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import ps.wisal.app.BuildConfig

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _demoMode = MutableStateFlow(
        if (prefs.contains(KEY_DEMO_MODE)) {
            prefs.getBoolean(KEY_DEMO_MODE, true)
        } else {
            BuildConfig.WISAL_DEMO_MODE
        },
    )
    val demoMode: StateFlow<Boolean> = _demoMode.asStateFlow()

    fun setDemoMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DEMO_MODE, enabled).apply()
        _demoMode.value = enabled
    }

    private companion object {
        const val PREFS_NAME = "wisal_settings"
        const val KEY_DEMO_MODE = "demo_mode"
    }
}
