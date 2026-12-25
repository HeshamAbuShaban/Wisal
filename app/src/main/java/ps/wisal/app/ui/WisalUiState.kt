package ps.wisal.app.ui

import ps.wisal.app.core.model.Contribution
import ps.wisal.app.core.model.GazaArea
import ps.wisal.app.core.model.Health
import ps.wisal.app.core.model.PendingQueueItem
import ps.wisal.app.core.model.Place
import ps.wisal.app.core.model.PlaceDraft
import ps.wisal.app.core.model.PlaceFilters
import ps.wisal.app.core.model.Review
import ps.wisal.app.core.model.StatusHistoryEntry
import ps.wisal.app.core.model.User
import ps.wisal.app.core.model.UserStats
import ps.wisal.app.ui.navigation.MainTab
import ps.wisal.app.ui.navigation.Screen
import ps.wisal.app.ui.navigation.tab

data class WisalUiState(
    val bootstrapped: Boolean = false,
    val demoMode: Boolean = false,
    val areas: List<GazaArea> = emptyList(),
    val session: User? = null,
    val screen: Screen = Screen.Auth,
    val backStack: List<Screen> = emptyList(),
    val places: List<Place> = emptyList(),
    val placesNextCursor: String? = null,
    val placesHasMore: Boolean = false,
    val loadingMore: Boolean = false,
    val refreshing: Boolean = false,
    val favorites: List<Place> = emptyList(),
    val selectedPlace: Place? = null,
    val reviews: List<Review> = emptyList(),
    val statusHistory: List<StatusHistoryEntry> = emptyList(),
    val filters: PlaceFilters = PlaceFilters(),
    val loading: Boolean = false,
    val detailLoading: Boolean = false,
    val placesFromCache: Boolean = false,
    val placeDetailFromCache: Boolean = false,
    val cachedBannerDismissed: Boolean = false,
    val pendingStatusByPlace: Map<String, Int> = emptyMap(),
    val pendingReviewByPlace: Map<String, Int> = emptyMap(),
    val pendingItems: List<PendingQueueItem> = emptyList(),
    /** The in-progress place suggestion, restored from the device draft. */
    val placeDraft: PlaceDraft? = null,
    val favoritesLoading: Boolean = false,
    val profileLoading: Boolean = false,
    val submitting: Boolean = false,
    /** Device connectivity; demo mode never needs the network. */
    val online: Boolean = true,
    val error: String? = null,
    val health: Health? = null,
    val contributions: List<Contribution> = emptyList(),
    val stats: UserStats = UserStats(),
    val lastMessage: String? = null,
) {
    val isLoggedIn: Boolean
        get() = session != null

    val currentTab: MainTab?
        get() = screen.tab()

    val canGoBack: Boolean
        get() = backStack.isNotEmpty()

    val showBottomBar: Boolean
        get() = isLoggedIn && currentTab != null

    val activeFilterCount: Int
        get() = filters.activeCount

    /** True only in real mode when the device has no network. */
    val offline: Boolean
        get() = !demoMode && !online
}
