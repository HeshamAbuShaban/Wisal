package ps.wisal.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test
import ps.wisal.app.core.model.GazaArea
import ps.wisal.app.core.model.User
import ps.wisal.app.ui.navigation.Screen

class SessionExpiryTest {
    private val user = User(id = "u1", displayName = "هشام")
    private val areas = listOf(GazaArea(name = "الرمال", latitude = 31.5, longitude = 34.4))
    private val loggedIn = WisalUiState(
        bootstrapped = true,
        demoMode = false,
        session = user,
        screen = Screen.Detail("p1"),
        backStack = listOf(Screen.Home),
    )

    @Test
    fun `expired session clears the session and returns to Auth with the message`() {
        var clearCount = 0

        val next = SessionExpiry.apply(loggedIn, areas, clearSession = { clearCount++ })

        assertEquals(1, clearCount)
        assertNull(next.session)
        assertEquals(Screen.Auth, next.screen)
        assertEquals("انتهت صلاحية الجلسة. سجّل الدخول من جديد.", next.lastMessage)
        assertEquals(areas, next.areas)
        assertEquals(false, next.demoMode)
        assertEquals(true, next.bootstrapped)
        assertEquals(emptyList<Screen>(), next.backStack)
    }

    @Test
    fun `repeated failure after logout is a no-op and does not show the message again`() {
        var clearCount = 0
        val first = SessionExpiry.apply(loggedIn, areas, clearSession = { clearCount++ })

        // First failure already logged the user out; the next one sees null session.
        val second = SessionExpiry.apply(first, areas, clearSession = { clearCount++ })

        assertSame(first, second)
        assertEquals(1, clearCount)
        assertEquals(SessionExpiry.MESSAGE, first.lastMessage)
        assertEquals(emptyList<Screen>(), first.backStack)
    }

    @Test
    fun `demo mode never expires because it has no tokens`() {
        val demo = loggedIn.copy(demoMode = true)
        var clearCount = 0

        val next = SessionExpiry.apply(demo, areas, clearSession = { clearCount++ })

        assertSame(demo, next)
        assertEquals(0, clearCount)
        assertEquals(user, next.session)
    }

    @Test
    fun `logged-out state never expires`() {
        val loggedOut = WisalUiState(
            bootstrapped = true,
            demoMode = false,
            session = null,
            screen = Screen.Auth,
        )
        var clearCount = 0

        val next = SessionExpiry.apply(loggedOut, areas, clearSession = { clearCount++ })

        assertSame(loggedOut, next)
        assertEquals(0, clearCount)
    }
}
