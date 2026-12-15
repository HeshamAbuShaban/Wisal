package ps.wisal.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ps.wisal.app.WisalApplication
import ps.wisal.app.core.model.Health
import ps.wisal.app.core.model.Place
import ps.wisal.app.core.model.PlaceDraft
import ps.wisal.app.core.model.PlaceFilters
import ps.wisal.app.core.model.Service
import ps.wisal.app.core.model.StatusValue
import ps.wisal.app.core.model.User
import ps.wisal.app.core.model.UserStats
import ps.wisal.app.core.network.ApiException
import ps.wisal.app.core.network.SessionExpiredException
import ps.wisal.app.data.WisalRepository
import ps.wisal.app.ui.navigation.MainTab
import ps.wisal.app.ui.navigation.Screen

class WisalViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as WisalApplication).container
    private val settings = container.settingsStore
    private val sessionStore = container.sessionStore
    private val repository: WisalRepository
        get() = container.repository(_ui.value.demoMode)

    private val _ui = MutableStateFlow(
        WisalUiState(
            demoMode = settings.demoMode.value,
            areas = container.repository(settings.demoMode.value).areas,
        ),
    )
    val ui: StateFlow<WisalUiState> = _ui.asStateFlow()

    private var searchJob: Job? = null
    private var loadJob: Job? = null

    init {
        bootstrap()
    }

    fun login(identifier: String, password: String) {
        if (_ui.value.submitting) return
        viewModelScope.launch {
            _ui.update { it.copy(submitting = true, error = null) }
            repository.login(identifier, password)
                .onSuccess(::onAuthenticated)
                .onFailure(::showError)
            _ui.update { it.copy(submitting = false) }
        }
    }

    fun demoLogin() {
        if (_ui.value.submitting) return
        viewModelScope.launch {
            _ui.update { it.copy(submitting = true, error = null) }
            repository.demoLogin()
                .onSuccess { user ->
                    settings.setDemoMode(true)
                    _ui.update {
                        it.copy(
                            demoMode = true,
                            session = user,
                            screen = Screen.Home,
                            backStack = emptyList(),
                            stats = user.stats,
                            error = null,
                        )
                    }
                    refreshAll()
                }
                .onFailure(::showError)
            _ui.update { it.copy(submitting = false) }
        }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logout()
            sessionStore.clear()
            val demoMode = _ui.value.demoMode
            _ui.value = WisalUiState(
                bootstrapped = true,
                demoMode = demoMode,
                areas = container.repository(demoMode).areas,
                screen = Screen.Auth,
                lastMessage = "تم تسجيل الخروج.",
            )
        }
    }

    fun setDemoMode(enabled: Boolean) {
        if (_ui.value.demoMode == enabled) return
        settings.setDemoMode(enabled)
        sessionStore.clear()
        _ui.value = WisalUiState(
            bootstrapped = true,
            demoMode = enabled,
            areas = container.repository(enabled).areas,
            screen = Screen.Auth,
            lastMessage = if (enabled) {
                "تم تفعيل الوضع التجريبي. ادخل للتجربة."
            } else {
                "تم تفعيل الاتصال بالخادم. سجّل الدخول بحساب وِصال."
            },
        )
        if (!enabled) checkHealth()
    }

    fun switchToRealMode() = setDemoMode(false)

    fun switchToDemoMode() = setDemoMode(true)

    fun refresh() {
        refreshAll(showLoading = true)
    }

    fun retry() {
        val screen = _ui.value.screen
        if (screen is Screen.Detail) {
            loadDetail(screen.placeId)
            loadPlaces()
        } else {
            refreshAll(showLoading = true)
        }
    }

    fun onQueryChange(query: String) {
        _ui.update { it.copy(filters = it.filters.copy(query = query)) }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(280)
            loadPlaces()
        }
    }

    fun onCategoryChange(category: ps.wisal.app.core.model.PlaceCategory?) {
        _ui.update { state ->
            state.copy(
                filters = state.filters.copy(
                    category = if (state.filters.category == category) null else category,
                ),
            )
        }
        loadPlaces()
    }

    fun onAreaChange(area: String?) {
        _ui.update { state ->
            state.copy(
                filters = state.filters.copy(
                    area = if (state.filters.area == area) null else area,
                ),
            )
        }
        loadPlaces()
    }

    fun onServiceToggle(service: Service) {
        _ui.update { state ->
            val services = if (service in state.filters.services) {
                state.filters.services - service
            } else {
                state.filters.services + service
            }
            state.copy(filters = state.filters.copy(services = services))
        }
        loadPlaces()
    }

    fun onAvailableNowToggle() {
        _ui.update { state ->
            state.copy(
                filters = state.filters.copy(availableNow = !state.filters.availableNow),
            )
        }
        loadPlaces()
    }

    fun clearFilters() {
        _ui.update { it.copy(filters = PlaceFilters()) }
        loadPlaces()
    }

    fun navigateTab(tab: MainTab) {
        val screen = when (tab) {
            MainTab.HOME -> Screen.Home
            MainTab.MAP -> Screen.Map
            MainTab.FAVORITES -> Screen.Favorites
            MainTab.PROFILE -> Screen.Profile
        }
        _ui.update {
            it.copy(
                screen = screen,
                backStack = emptyList(),
                error = null,
            )
        }
        when (tab) {
            MainTab.HOME, MainTab.MAP -> loadPlaces()
            MainTab.FAVORITES -> loadFavorites()
            MainTab.PROFILE -> {
                loadFavorites()
                loadContributions()
                loadProfile()
            }
        }
    }

    fun openPlace(placeId: String) {
        val current = _ui.value
        _ui.update {
            it.copy(
                screen = Screen.Detail(placeId),
                backStack = it.backStack + current.screen,
                selectedPlace = it.places.firstOrNull { place -> place.id == placeId }
                    ?: it.favorites.firstOrNull { place -> place.id == placeId },
                reviews = emptyList(),
                error = null,
            )
        }
        loadDetail(placeId)
    }

    fun openContribute() {
        val current = _ui.value.screen
        _ui.update {
            it.copy(
                screen = Screen.Contribute,
                backStack = it.backStack + current,
                error = null,
            )
        }
    }

    fun openAbout() {
        val current = _ui.value.screen
        _ui.update {
            it.copy(
                screen = Screen.About,
                backStack = it.backStack + current,
                error = null,
            )
        }
    }

    fun back() {
        val state = _ui.value
        if (state.backStack.isEmpty()) {
            if (state.screen !is Screen.Home && state.isLoggedIn) {
                _ui.update { it.copy(screen = Screen.Home, error = null) }
            }
            return
        }
        val previous = state.backStack.last()
        _ui.update {
            it.copy(
                screen = previous,
                backStack = it.backStack.dropLast(1),
                error = null,
            )
        }
    }

    fun toggleFavorite(placeId: String) {
        val state = _ui.value
        val place = state.selectedPlace?.takeIf { it.id == placeId }
            ?: state.places.firstOrNull { it.id == placeId }
            ?: state.favorites.firstOrNull { it.id == placeId }
            ?: return
        val target = !place.isFavorite

        _ui.update { current ->
            current.copy(
                places = current.places.map {
                    if (it.id == placeId) it.withFavorite(target) else it
                },
                favorites = if (target) {
                    listOf(place.withFavorite(true)) +
                        current.favorites.filterNot { it.id == placeId }
                } else {
                    current.favorites.filterNot { it.id == placeId }
                },
                selectedPlace = current.selectedPlace?.let {
                    if (it.id == placeId) it.withFavorite(target) else it
                },
            )
        }

        viewModelScope.launch {
            repository.setFavorite(placeId, target)
                .onSuccess {
                    loadProfile()
                }
                .onFailure { error ->
                    if (expireIfNeeded(error)) return@onFailure
                    _ui.update { current ->
                        current.copy(
                            places = current.places.map {
                                if (it.id == placeId) it.withFavorite(!target) else it
                            },
                            favorites = if (!target) {
                                listOf(place.withFavorite(false)) +
                                    current.favorites.filterNot { it.id == placeId }
                            } else {
                                current.favorites.filterNot { it.id == placeId }
                            },
                            selectedPlace = current.selectedPlace?.let {
                                if (it.id == placeId) it.withFavorite(!target) else it
                            },
                            error = error.userMessage(),
                        )
                    }
                }
        }
    }

    fun confirmStatus() {
        val placeId = _ui.value.selectedPlace?.id ?: return
        if (_ui.value.submitting) return
        viewModelScope.launch {
            _ui.update { it.copy(submitting = true, error = null) }
            repository.confirmStatus(placeId)
                .onSuccess { updated ->
                    updatePlaceEverywhere(updated)
                    _ui.update {
                        it.copy(
                            submitting = false,
                            lastMessage = "شكراً، تم تأكيد الحالة.",
                        )
                    }
                    loadProfile()
                }
                .onFailure { error ->
                    if (expireIfNeeded(error)) return@onFailure
                    _ui.update {
                        it.copy(submitting = false, error = error.userMessage())
                    }
                }
        }
    }

    fun submitStatus(
        electricity: StatusValue,
        internet: StatusValue,
        seats: Int?,
        note: String?,
    ) {
        val placeId = _ui.value.selectedPlace?.id ?: return
        if (_ui.value.submitting) return
        viewModelScope.launch {
            _ui.update { it.copy(submitting = true, error = null) }
            repository.submitStatus(placeId, electricity, internet, seats, note)
                .onSuccess { updated ->
                    updatePlaceEverywhere(updated)
                    _ui.update {
                        it.copy(
                            submitting = false,
                            lastMessage = "تم حفظ تحديث الحالة.",
                        )
                    }
                    loadProfile()
                }
                .onFailure { error ->
                    if (expireIfNeeded(error)) return@onFailure
                    _ui.update {
                        it.copy(submitting = false, error = error.userMessage())
                    }
                }
        }
    }

    fun submitReview(rating: Int, comment: String?) {
        val placeId = _ui.value.selectedPlace?.id ?: return
        if (_ui.value.submitting) return
        viewModelScope.launch {
            _ui.update { it.copy(submitting = true, error = null) }
            repository.submitReview(placeId, rating, comment)
                .onSuccess { updated ->
                    updatePlaceEverywhere(updated)
                    _ui.update {
                        it.copy(
                            submitting = false,
                            lastMessage = "تم إضافة تقييمك.",
                        )
                    }
                    loadReviews(placeId)
                    loadProfile()
                }
                .onFailure { error ->
                    if (expireIfNeeded(error)) return@onFailure
                    _ui.update {
                        it.copy(submitting = false, error = error.userMessage())
                    }
                }
        }
    }

    fun suggestPlace(draft: PlaceDraft) {
        if (_ui.value.submitting) return
        viewModelScope.launch {
            _ui.update { it.copy(submitting = true, error = null) }
            repository.suggestPlace(draft)
                .onSuccess { message ->
                    _ui.update {
                        it.copy(
                            submitting = false,
                            lastMessage = message,
                        )
                    }
                    back()
                    loadContributions()
                    loadProfile()
                }
                .onFailure { error ->
                    if (expireIfNeeded(error)) return@onFailure
                    _ui.update {
                        it.copy(submitting = false, error = error.userMessage())
                    }
                }
        }
    }

    fun consumeMessage() {
        _ui.update { it.copy(lastMessage = null) }
    }

    fun dismissCachedBanner() {
        _ui.update { it.copy(cachedBannerDismissed = true) }
    }

    fun clearError() {
        _ui.update { it.copy(error = null) }
    }

    private fun bootstrap() {
        val demoMode = settings.demoMode.value
        if (demoMode) {
            _ui.update {
                it.copy(
                    bootstrapped = true,
                    demoMode = true,
                    screen = Screen.Auth,
                )
            }
            return
        }

        val savedUser = sessionStore.currentUser()
        if (savedUser != null && sessionStore.hasSession) {
            _ui.update {
                it.copy(
                    bootstrapped = true,
                    demoMode = false,
                    session = savedUser,
                    stats = savedUser.stats,
                    screen = Screen.Home,
                )
            }
            refreshAll(showLoading = true)
        } else {
            _ui.update {
                it.copy(
                    bootstrapped = true,
                    demoMode = false,
                    screen = Screen.Auth,
                )
            }
            checkHealth()
        }
    }

    private fun onAuthenticated(user: User) {
        _ui.update {
            it.copy(
                session = user,
                screen = Screen.Home,
                backStack = emptyList(),
                stats = user.stats,
                error = null,
            )
        }
        refreshAll(showLoading = true)
    }

    private fun refreshAll(showLoading: Boolean = false) {
        loadPlaces(showLoading)
        loadFavorites()
        loadContributions()
        loadProfile()
        checkHealth()
    }

    private fun loadPlaces(showLoading: Boolean = false) {
        if (_ui.value.session == null) return
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _ui.update {
                it.copy(
                    loading = true,
                    error = if (showLoading) null else it.error,
                )
            }
            repository.loadPlaces(_ui.value.filters)
                .onSuccess { places ->
                    val fromCache = repository.lastPlacesFromCache
                    _ui.update { current ->
                        val selected = current.selectedPlace?.let { previous ->
                            places.firstOrNull { it.id == previous.id } ?: previous
                        }
                        current.copy(
                            places = places,
                            selectedPlace = selected,
                            loading = false,
                            error = null,
                            placesFromCache = fromCache,
                            cachedBannerDismissed = if (fromCache) {
                                current.cachedBannerDismissed
                            } else {
                                false
                            },
                        )
                    }
                }
                .onFailure { error ->
                    if (expireIfNeeded(error)) return@onFailure
                    _ui.update {
                        it.copy(
                            loading = false,
                            placesFromCache = false,
                            error = error.userMessage(),
                        )
                    }
                }
        }
    }

    private fun loadFavorites() {
        if (_ui.value.session == null) return
        viewModelScope.launch {
            _ui.update { it.copy(favoritesLoading = true) }
            repository.favorites()
                .onSuccess { favorites ->
                    _ui.update {
                        it.copy(
                            favorites = favorites,
                            favoritesLoading = false,
                        )
                    }
                }
                .onFailure { error ->
                    if (expireIfNeeded(error)) return@onFailure
                    _ui.update { it.copy(favoritesLoading = false) }
                }
        }
    }

    private fun loadContributions() {
        if (_ui.value.session == null) return
        viewModelScope.launch {
            repository.contributions()
                .onSuccess { contributions ->
                    _ui.update { it.copy(contributions = contributions) }
                }
                .onFailure { error ->
                    expireIfNeeded(error)
                }
        }
    }

    private fun loadProfile() {
        if (_ui.value.session == null) return
        viewModelScope.launch {
            _ui.update { it.copy(profileLoading = true) }
            repository.profile()
                .onSuccess { user ->
                    _ui.update {
                        it.copy(
                            session = user,
                            stats = user.stats,
                            profileLoading = false,
                        )
                    }
                }
                .onFailure { error ->
                    if (expireIfNeeded(error)) return@onFailure
                    _ui.update { it.copy(profileLoading = false) }
                }
        }
    }

    private fun loadDetail(placeId: String) {
        viewModelScope.launch {
            _ui.update { it.copy(detailLoading = true, error = null) }
            repository.getPlace(placeId)
                .onSuccess { place ->
                    val fromCache = repository.lastPlaceFromCache
                    _ui.update {
                        it.copy(
                            selectedPlace = place,
                            detailLoading = false,
                            placeDetailFromCache = fromCache,
                            cachedBannerDismissed = if (fromCache) {
                                it.cachedBannerDismissed
                            } else {
                                false
                            },
                        )
                    }
                }
                .onFailure { error ->
                    if (expireIfNeeded(error)) return@onFailure
                    _ui.update {
                        it.copy(
                            detailLoading = false,
                            placeDetailFromCache = false,
                            error = error.userMessage(),
                        )
                    }
                }
            loadReviews(placeId)
        }
    }

    private fun loadReviews(placeId: String) {
        viewModelScope.launch {
            repository.reviews(placeId)
                .onSuccess { reviews ->
                    _ui.update { it.copy(reviews = reviews) }
                }
                .onFailure { error ->
                    expireIfNeeded(error)
                }
        }
    }

    private fun checkHealth() {
        if (_ui.value.demoMode) {
            _ui.update { it.copy(health = null) }
            return
        }
        viewModelScope.launch {
            repository.health()
                .onSuccess { health: Health ->
                    _ui.update { it.copy(health = health) }
                }
                .onFailure {
                    _ui.update {
                        it.copy(
                            health = Health(
                                status = "unreachable",
                                database = "unknown",
                            ),
                        )
                    }
                }
        }
    }

    private fun updatePlaceEverywhere(updated: Place) {
        _ui.update { current ->
            current.copy(
                selectedPlace = if (current.selectedPlace?.id == updated.id) {
                    updated
                } else {
                    current.selectedPlace
                },
                places = current.places.map {
                    if (it.id == updated.id) updated else it
                },
                favorites = if (updated.isFavorite) {
                    current.favorites.map {
                        if (it.id == updated.id) updated else it
                    }
                } else {
                    current.favorites.filterNot { it.id == updated.id }
                },
            )
        }
    }

    private fun showError(error: Throwable) {
        if (expireIfNeeded(error)) return
        _ui.update {
            it.copy(
                submitting = false,
                loading = false,
                error = error.userMessage(),
            )
        }
    }

    /**
     * Handles [SessionExpiredException] once: clears tokens and user, returns to
     * Auth and shows the Arabic message through `lastMessage`. Any later failure
     * sees a logged-out state and does nothing.
     */
    private fun expireIfNeeded(error: Throwable): Boolean {
        if (error !is SessionExpiredException) return false
        val current = _ui.value
        val next = SessionExpiry.apply(
            state = current,
            areas = container.repository(current.demoMode).areas,
            clearSession = sessionStore::clear,
        )
        if (next !== current) _ui.value = next
        return true
    }

    private fun Throwable.userMessage(): String = when (this) {
        is ApiException -> message
        else -> message?.takeIf { it.isNotBlank() } ?: "حدث خطأ غير متوقع."
    }
}
