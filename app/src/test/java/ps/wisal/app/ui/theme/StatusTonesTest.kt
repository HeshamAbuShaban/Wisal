package ps.wisal.app.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Test
import ps.wisal.app.core.model.Service
import ps.wisal.app.core.model.StatusValue

class StatusTonesTest {
    @Test
    fun `available services use their Figma semantic tone`() {
        assertEquals(StatusTone.AMBER, statusToneFor(Service.ELECTRICITY, StatusValue.AVAILABLE))
        assertEquals(StatusTone.BLUE, statusToneFor(Service.INTERNET, StatusValue.AVAILABLE))
        assertEquals(StatusTone.GREEN, statusToneFor(Service.WORKSPACE, StatusValue.AVAILABLE))
        assertEquals(StatusTone.GREEN, statusToneFor(Service.CHARGING, StatusValue.AVAILABLE))
        assertEquals(StatusTone.GREEN, statusToneFor(null, StatusValue.AVAILABLE))
    }

    @Test
    fun `unavailable is red and unknown is neutral for every service`() {
        val services = listOf<Service?>(null) + Service.entries
        services.forEach { service ->
            assertEquals(service?.name, StatusTone.RED, statusToneFor(service, StatusValue.UNAVAILABLE))
            assertEquals(service?.name, StatusTone.NEUTRAL, statusToneFor(service, StatusValue.UNKNOWN))
        }
    }

    @Test
    fun `stale reports always use the amber tone`() {
        Service.entries.forEach { service ->
            StatusValue.entries.forEach { value ->
                assertEquals(
                    "${service.name}/$value",
                    StatusTone.AMBER,
                    statusToneFor(service, value, stale = true),
                )
            }
        }
    }

    @Test
    fun `seat tones separate unknown full and limited`() {
        assertEquals(StatusTone.NEUTRAL, seatsTone(null))
        assertEquals(StatusTone.RED, seatsTone(0))
        assertEquals(StatusTone.AMBER, seatsTone(2))
        assertEquals(StatusTone.AMBER, seatsTone(20))
        assertEquals(StatusTone.AMBER, seatsTone(null, stale = true))
        assertEquals(StatusTone.AMBER, seatsTone(0, stale = true))
    }

    @Test
    fun `service value labels agree in gender with the Arabic noun`() {
        assertEquals("متوفرة", serviceStatusValueLabel(Service.ELECTRICITY, StatusValue.AVAILABLE))
        assertEquals("غير متوفرة", serviceStatusValueLabel(Service.ELECTRICITY, StatusValue.UNAVAILABLE))
        assertEquals("غير معروفة", serviceStatusValueLabel(Service.ELECTRICITY, StatusValue.UNKNOWN))
        assertEquals("متوفر", serviceStatusValueLabel(Service.INTERNET, StatusValue.AVAILABLE))
        assertEquals("غير متوفر", serviceStatusValueLabel(Service.INTERNET, StatusValue.UNAVAILABLE))
        assertEquals("غير معروف", serviceStatusValueLabel(Service.INTERNET, StatusValue.UNKNOWN))
    }
}
