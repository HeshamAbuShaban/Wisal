package ps.wisal.app.data

import org.junit.Assert.assertEquals
import org.junit.Test
import ps.wisal.app.core.model.Place
import ps.wisal.app.core.network.ApiException
import ps.wisal.app.core.network.SessionExpiredException

class CacheFallbackTest {
    private val cached = listOf(DemoData.places().first())

    @Test
    fun `success serves the network answer`() {
        assertEquals(
            CacheFallback.Decision.NETWORK,
            CacheFallback.decide(error = null, cached = cached),
        )
    }

    @Test
    fun `read failure with saved places serves the cache`() {
        val error = ApiException("NETWORK_ERROR", "تعذّر الاتصال بالخادم.")
        assertEquals(CacheFallback.Decision.CACHE, CacheFallback.decide(error, cached))
    }

    @Test
    fun `read failure without saved places fails`() {
        val error = ApiException("NETWORK_ERROR", "تعذّر الاتصال بالخادم.")
        assertEquals(CacheFallback.Decision.FAIL, CacheFallback.decide(error, emptyList<Place>()))
    }

    @Test
    fun `later page failure is not replaced by the whole saved list`() {
        val error = ApiException("NETWORK_ERROR", "تعذّر الاتصال بالخادم.")
        assertEquals(
            CacheFallback.Decision.FAIL,
            CacheFallback.decide(error, cached, firstPage = false),
        )
    }

    @Test
    fun `expired session never serves saved places`() {
        assertEquals(
            CacheFallback.Decision.FAIL,
            CacheFallback.decide(SessionExpiredException(), cached),
        )
    }
}
