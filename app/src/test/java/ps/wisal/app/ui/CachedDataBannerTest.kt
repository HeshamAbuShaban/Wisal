package ps.wisal.app.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CachedDataBannerTest {
    @Test
    fun `real mode shows the banner when places came from cache`() {
        val state = WisalUiState(
            bootstrapped = true,
            demoMode = false,
            placesFromCache = true,
        )
        assertTrue(CachedDataBanner.forPlaces(state))
    }

    @Test
    fun `fresh network answer hides the banner`() {
        val state = WisalUiState(
            bootstrapped = true,
            demoMode = false,
            placesFromCache = false,
        )
        assertFalse(CachedDataBanner.forPlaces(state))
    }

    @Test
    fun `dismissed banner stays hidden`() {
        val state = WisalUiState(
            bootstrapped = true,
            demoMode = false,
            placesFromCache = true,
            cachedBannerDismissed = true,
        )
        assertFalse(CachedDataBanner.forPlaces(state))
        assertFalse(CachedDataBanner.forDetail(state.copy(placeDetailFromCache = true)))
    }

    @Test
    fun `demo mode never shows the banner`() {
        val state = WisalUiState(
            bootstrapped = true,
            demoMode = true,
            placesFromCache = true,
            placeDetailFromCache = true,
        )
        assertFalse(CachedDataBanner.forPlaces(state))
        assertFalse(CachedDataBanner.forDetail(state))
    }

    @Test
    fun `detail banner follows the same rule`() {
        val cachedDetail = WisalUiState(
            bootstrapped = true,
            demoMode = false,
            placeDetailFromCache = true,
        )
        assertTrue(CachedDataBanner.forDetail(cachedDetail))
        assertFalse(CachedDataBanner.forDetail(cachedDetail.copy(placeDetailFromCache = false)))
    }
}
