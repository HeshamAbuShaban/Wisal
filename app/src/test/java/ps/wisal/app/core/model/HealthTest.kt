package ps.wisal.app.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HealthTest {
    @Test
    fun `healthy server is labelled connected`() {
        val health = Health(status = "ok", database = "connected")
        assertTrue(health.isHealthy)
        assertFalse(health.isUnreachable)
        assertEquals("متصل", health.label)
    }

    @Test
    fun `degraded server with a disconnected database is labelled limited`() {
        val health = Health(status = "degraded", database = "disconnected")
        assertFalse(health.isHealthy)
        assertFalse(health.isUnreachable)
        assertEquals("وضع محدود", health.label)
    }

    @Test
    fun `unreachable server is labelled as a connection failure`() {
        val health = Health(status = "unreachable", database = "unknown")
        assertFalse(health.isHealthy)
        assertTrue(health.isUnreachable)
        assertEquals("تعذّر الاتصال", health.label)
    }
}
