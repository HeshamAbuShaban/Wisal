package ps.wisal.app.ui

import ps.wisal.app.core.model.GazaArea
import ps.wisal.app.ui.navigation.Screen

/**
 * Pure state transition for an expired session. Kept outside the ViewModel so it
 * can be unit-tested on the JVM without an Android runtime.
 */
object SessionExpiry {
    const val MESSAGE = "انتهت صلاحية الجلسة. سجّل الدخول من جديد."

    /**
     * Demo mode never has tokens, and a state that is already logged out is
     * ignored so repeated failures cannot loop or re-show the message.
     */
    fun shouldExpire(state: WisalUiState): Boolean =
        !state.demoMode && state.session != null

    fun apply(
        state: WisalUiState,
        areas: List<GazaArea>,
        clearSession: () -> Unit,
    ): WisalUiState {
        if (!shouldExpire(state)) return state
        clearSession()
        return WisalUiState(
            bootstrapped = true,
            demoMode = false,
            areas = areas,
            screen = Screen.Auth,
            lastMessage = MESSAGE,
        )
    }
}
