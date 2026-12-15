package ps.wisal.app.ui

/**
 * Pure rule for the «بيانات محفوظة» banner. The banner belongs to real mode
 * only: demo data is local by design, so it is never "saved data".
 */
object CachedDataBanner {
    const val TITLE = "بيانات محفوظة"
    const val MESSAGE = "تعذّر الاتصال بالخادم. هذه بيانات محفوظة من آخر اتصال وقد تكون قديمة، تحقق قبل أن تتحرك."

    fun shouldShow(demoMode: Boolean, fromCache: Boolean, dismissed: Boolean): Boolean =
        !demoMode && fromCache && !dismissed

    fun forPlaces(state: WisalUiState): Boolean =
        shouldShow(state.demoMode, state.placesFromCache, state.cachedBannerDismissed)

    fun forDetail(state: WisalUiState): Boolean =
        shouldShow(state.demoMode, state.placeDetailFromCache, state.cachedBannerDismissed)
}
