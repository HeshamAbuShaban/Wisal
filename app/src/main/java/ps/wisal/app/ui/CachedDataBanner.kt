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

/**
 * Calm note for real mode when the device has no network and the screen still
 * shows the last loaded data, so the cached-data banner does not repeat it.
 */
object OfflineNotice {
    const val TITLE = "لا يوجد اتصال الآن"
    const val MESSAGE = "تعرض آخر بيانات محفوظة على هذا الجهاز. تعود التحديثات تلقائياً عند عودة الاتصال."

    fun shouldShow(state: WisalUiState, cachedBannerShown: Boolean): Boolean =
        state.offline && !cachedBannerShown
}
