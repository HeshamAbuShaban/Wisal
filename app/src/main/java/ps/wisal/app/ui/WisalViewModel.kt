package ps.wisal.app.ui

import android.app.Application
import android.net.ConnectivityManager
import android.net.Network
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
import ps.wisal.app.core.model.PlaceCategory
import ps.wisal.app.core.model.PlaceDraft
import ps.wisal.app.core.model.PlaceFilters
import ps.wisal.app.core.model.ReviewDraft
import ps.wisal.app.core.model.Service
import ps.wisal.app.core.model.StatusHistoryEntry
import ps.wisal.app.core.model.StatusValue
import ps.wisal.app.core.model.User
import ps.wisal.app.core.model.UserStats
import ps.wisal.app.core.network.ApiException
import ps.wisal.app.core.network.SessionExpiredException
import ps.wisal.app.data.ReportSubmitResult
import ps.wisal.app.data.ReviewSubmitResult
import ps.wisal.app.data.StatusSubmitResult
import ps.wisal.app.data.SuggestionResult
import ps.wisal.app.data.WisalRepository
import ps.wisal.app.ui.navigation.MainTab
import ps.wisal.app.ui.navigation.Screen

class WisalViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as WisalApplication).container
    private val settings = container.settingsStore
    private val sessionStore = container.sessionStore
    private val draftStore = container.draftStore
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
    private var flushJob: Job? = null
    private var placesGeneration = 0

    private val connectivityManager =
        application.getSystemService(ConnectivityManager::class.java)
    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            // The connection came back: show it and send anything queued while offline.
            _ui.update { it.copy(online = true) }
            viewModelScope.launch { flushPending() }
        }

        override fun onLost(network: Network) {
            _ui.update { it.copy(online = false) }
        }
    }

    private fun isOnlineNow(): Boolean = runCatching {
        connectivityManager?.activeNetwork != null
    }.getOrDefault(true)

    init {
        bootstrap()
        runCatching { connectivityManager?.registerDefaultNetworkCallback(networkCallback) }
    }

    override fun onCleared() {
        runCatching { connectivityManager?.unregisterNetworkCallback(networkCallback) }
        super.onCleared()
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

    fun register(displayName: String, email: String, phone: String, password: String) {
        if (_ui.value.submitting) return
        viewModelScope.launch {
            _ui.update { it.copy(submitting = true, error = null) }
            repository.register(displayName, email, phone, password)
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
        resetPaging()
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
        resetPaging()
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
        _ui.update { it.copy(refreshing = true) }
        refreshAll(showLoading = true)
        flushPending()
    }

    fun refreshFavorites() {
        if (_ui.value.session == null) return
        _ui.update { it.copy(refreshing = true) }
        loadFavorites(clearRefreshing = true)
    }

    fun retry() {
        val screen = _ui.value.screen
        if (screen is Screen.Detail) {
            loadDetail(screen.placeId)
            loadPlaces()
        } else {
            refreshAll(showLoading = true)
        }
        flushPending()
    }

    fun onQueryChange(query: String) {
        _ui.update { it.copy(filters = it.filters.copy(query = query)) }
        resetPaging()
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
                loadPending()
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
                statusHistory = emptyList(),
                error = null,
            )
        }
        loadDetail(placeId)
    }

    fun openContribute() {
        val current = _ui.value.screen
        val owner = _ui.value.session?.id.orEmpty()
        val defaultArea = _ui.value.areas.firstOrNull()?.name.orEmpty()
        val saved = draftStore.load(owner)
        val initial = (saved ?: PlaceDraft(
            name = "",
            category = PlaceCategory.COWORKING,
            area = defaultArea,
        )).let { if (it.area.isBlank()) it.copy(area = defaultArea) else it }
        _ui.update {
            it.copy(
                screen = Screen.Contribute,
                backStack = it.backStack + current,
                placeDraft = initial,
                error = null,
            )
        }
    }

    /** Saves every change to the device draft, so leaving the screen loses nothing. */
    fun onPlaceDraftChange(draft: PlaceDraft) {
        _ui.update { it.copy(placeDraft = draft) }
        val owner = _ui.value.session?.id?.takeIf { it.isNotBlank() } ?: return
        draftStore.save(owner, draft)
    }

    /** Removes the saved suggestion draft from the device. */
    fun clearPlaceDraft() {
        _ui.update { it.copy(placeDraft = null) }
        val owner = _ui.value.session?.id?.takeIf { it.isNotBlank() } ?: return
        draftStore.clear(owner)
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
        if (previous == Screen.Profile) {
            loadContributions()
            loadProfile()
            loadFavorites()
            loadPending()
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
                    loadStatusHistory(placeId)
                    loadProfile()
                    loadContributions()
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
                .onSuccess { result ->
                    when (result) {
                        is StatusSubmitResult.Sent -> {
                            updatePlaceEverywhere(result.place)
                            _ui.update {
                                it.copy(
                                    submitting = false,
                                    lastMessage = "تم حفظ تحديث الحالة.",
                                )
                            }
                            loadStatusHistory(placeId)
                            loadProfile()
                            loadContributions()
                        }
                        // The report is only stored locally: the place keeps
                        // its old status until the server accepts the report.
                        StatusSubmitResult.Queued -> {
                            _ui.update {
                                it.copy(
                                    submitting = false,
                                    error = null,
                                    lastMessage = PendingStatusNotice.QUEUED_MESSAGE,
                                )
                            }
                            refreshPendingCounts()
                        }
                    }
                }
                .onFailure { error ->
                    if (expireIfNeeded(error)) return@onFailure
                    _ui.update {
                        it.copy(submitting = false, error = error.userMessage())
                    }
                }
        }
    }

    fun submitReview(review: ReviewDraft) {
        val placeId = _ui.value.selectedPlace?.id ?: return
        if (_ui.value.submitting) return
        viewModelScope.launch {
            _ui.update { it.copy(submitting = true, error = null) }
            repository.submitReview(placeId, review)
                .onSuccess { result ->
                    when (result) {
                        is ReviewSubmitResult.Sent -> {
                            updatePlaceEverywhere(result.place)
                            _ui.update {
                                it.copy(
                                    submitting = false,
                                    lastMessage = "تم إضافة تقييمك.",
                                )
                            }
                            loadReviews(placeId)
                            loadProfile()
                            loadContributions()
                        }
                        // Stored locally only: the place rating and review list
                        // stay as they are until the server accepts the review.
                        ReviewSubmitResult.Queued -> {
                            _ui.update {
                                it.copy(
                                    submitting = false,
                                    error = null,
                                    lastMessage = PendingReviewNotice.QUEUED_MESSAGE,
                                )
                            }
                            refreshPendingCounts()
                        }
                    }
                }
                .onFailure { error ->
                    if (expireIfNeeded(error)) return@onFailure
                    _ui.update {
                        it.copy(submitting = false, error = error.userMessage())
                    }
                }
        }
    }

    fun updateReview(reviewId: String, review: ReviewDraft) {
        val placeId = _ui.value.selectedPlace?.id ?: return
        if (_ui.value.submitting) return
        viewModelScope.launch {
            _ui.update { it.copy(submitting = true, error = null) }
            repository.updateReview(placeId, reviewId, review)
                .onSuccess { updated ->
                    updatePlaceEverywhere(updated)
                    _ui.update {
                        it.copy(
                            submitting = false,
                            lastMessage = "تم تحديث تقييمك.",
                        )
                    }
                    loadReviews(placeId)
                    loadContributions()
                }
                .onFailure { error ->
                    if (expireIfNeeded(error)) return@onFailure
                    _ui.update {
                        it.copy(submitting = false, error = error.userMessage())
                    }
                }
        }
    }

    fun deleteReview(reviewId: String) {
        val placeId = _ui.value.selectedPlace?.id ?: return
        if (_ui.value.submitting) return
        viewModelScope.launch {
            _ui.update { it.copy(submitting = true, error = null) }
            repository.deleteReview(placeId, reviewId)
                .onSuccess { updated ->
                    updatePlaceEverywhere(updated)
                    _ui.update {
                        it.copy(
                            submitting = false,
                            lastMessage = "تم حذف تقييمك.",
                        )
                    }
                    loadReviews(placeId)
                    loadProfile()
                    loadContributions()
                }
                .onFailure { error ->
                    if (expireIfNeeded(error)) return@onFailure
                    _ui.update {
                        it.copy(submitting = false, error = error.userMessage())
                    }
                }
        }
    }

    fun reportPlace(details: String?) {
        val placeId = _ui.value.selectedPlace?.id ?: return
        if (_ui.value.submitting) return
        viewModelScope.launch {
            _ui.update { it.copy(submitting = true, error = null) }
            repository.reportPlace(placeId, details)
                .onSuccess { result ->
                    _ui.update {
                        it.copy(
                            submitting = false,
                            lastMessage = when (result) {
                                ReportSubmitResult.Sent -> PendingQueueNotice.REPORT_SENT
                                ReportSubmitResult.Queued -> PendingQueueNotice.REPORT_QUEUED
                            },
                        )
                    }
                    if (result == ReportSubmitResult.Queued) refreshPendingCounts()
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
                .onSuccess { result ->
                    clearPlaceDraft()
                    _ui.update {
                        it.copy(
                            submitting = false,
                            lastMessage = when (result) {
                                SuggestionResult.Sent -> PendingQueueNotice.SUGGEST_SENT
                                SuggestionResult.Queued -> PendingQueueNotice.SUGGEST_QUEUED
                            },
                        )
                    }
                    back()
                    loadContributions()
                    loadProfile()
                    refreshPendingCounts()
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
            flushPending()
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
        flushPending()
    }

    /**
     * Sends queued status reports and queued reviews once. Skipped in demo
     * mode, without a session, or while another flush is still running; the
     * repository mutexes also refuse to send the same item twice at once.
     */
    private fun flushPending() {
        val state = _ui.value
        if (state.demoMode || state.session == null) return
        if (flushJob?.isActive == true) return
        flushJob = viewModelScope.launch {
            var expired = false
            var sent = 0
            var droppedMessage: String? = null
            repository.flushPendingStatusReports()
                .onSuccess { summary ->
                    sent += summary.sent
                    if (summary.dropped > 0) {
                        droppedMessage = PendingStatusNotice.FLUSH_FAILED_MESSAGE
                    }
                }
                .onFailure { error ->
                    expired = expireIfNeeded(error)
                }
            if (!expired) {
                repository.flushPendingReviews()
                    .onSuccess { summary ->
                        sent += summary.sent
                        if (summary.dropped > 0) {
                            droppedMessage = droppedMessage ?: PendingReviewNotice.FLUSH_FAILED_MESSAGE
                        }
                    }
                    .onFailure { error ->
                        expired = expireIfNeeded(error)
                    }
            }
            if (!expired) {
                repository.flushPendingSuggestions()
                    .onSuccess { summary ->
                        sent += summary.sent
                        if (summary.dropped > 0) {
                            droppedMessage = droppedMessage ?: PendingQueueNotice.FLUSH_FAILED_MESSAGE
                        }
                    }
                    .onFailure { error ->
                        expired = expireIfNeeded(error)
                    }
            }
            if (!expired) {
                repository.flushPendingReports()
                    .onSuccess { summary ->
                        sent += summary.sent
                        if (summary.dropped > 0) {
                            droppedMessage = droppedMessage ?: PendingQueueNotice.FLUSH_FAILED_MESSAGE
                        }
                    }
                    .onFailure { error ->
                        expired = expireIfNeeded(error)
                    }
            }
            if (droppedMessage != null && !expired) {
                _ui.update { it.copy(lastMessage = droppedMessage) }
            }
            if (!expired && _ui.value.session != null) {
                refreshPendingCounts()
                // Server data changed after a queued item was accepted: refresh
                // the open detail and the account totals so the screen agrees.
                if (sent > 0) {
                    val screen = _ui.value.screen
                    if (screen is Screen.Detail) loadDetail(screen.placeId)
                    loadContributions()
                    loadProfile()
                }
            }
        }
    }

    private suspend fun refreshPendingCounts() {
        val statusCounts = try {
            repository.pendingStatusCounts()
        } catch (error: kotlinx.coroutines.CancellationException) {
            throw error
        } catch (_: Exception) {
            emptyMap()
        }
        val reviewCounts = try {
            repository.pendingReviewCounts()
        } catch (error: kotlinx.coroutines.CancellationException) {
            throw error
        } catch (_: Exception) {
            emptyMap()
        }
        val pendingItems = try {
            repository.pendingQueueItems()
        } catch (error: kotlinx.coroutines.CancellationException) {
            throw error
        } catch (_: Exception) {
            emptyList()
        }
        _ui.update {
            it.copy(
                pendingStatusByPlace = statusCounts,
                pendingReviewByPlace = reviewCounts,
                pendingItems = pendingItems,
            )
        }
    }

    private fun loadPending() {
        if (_ui.value.session == null) return
        viewModelScope.launch { refreshPendingCounts() }
    }

    private fun refreshAll(showLoading: Boolean = false) {
        _ui.update { it.copy(online = isOnlineNow()) }
        loadPlaces(showLoading)
        loadFavorites()
        loadContributions()
        loadProfile()
        loadPending()
        loadAreas()
        checkHealth()
    }

    /** Loads filter areas from the server in real mode; demo keeps its local list. */
    private fun loadAreas() {
        if (_ui.value.demoMode) return
        viewModelScope.launch {
            repository.refreshAreas()
                .onSuccess { areas ->
                    if (areas.isNotEmpty()) {
                        _ui.update { it.copy(areas = areas) }
                    }
                }
        }
    }

    /**
     * Loads the first page for the current filters. Cancels any list job in
     * flight and drops any late answer through [placesGeneration], so a
     * refresh or filter change can never mix with an older "load more".
     */
    private fun loadPlaces(showLoading: Boolean = false) {
        if (_ui.value.session == null) return
        loadJob?.cancel()
        placesGeneration++
        val generation = placesGeneration
        val filters = _ui.value.filters
        _ui.update {
            it.copy(
                loading = true,
                loadingMore = false,
                placesNextCursor = null,
                placesHasMore = false,
                placesFromCache = false,
                error = if (showLoading) null else it.error,
            )
        }
        loadJob = viewModelScope.launch {
            repository.loadPlaces(filters)
                .onSuccess { page ->
                    if (generation != placesGeneration) return@onSuccess
                    val fromCache = repository.lastPlacesFromCache
                    val paging = PlacePaging.fresh(page.items, page.hasMore, page.nextCursor)
                    _ui.update { current ->
                        val selected = current.selectedPlace?.let { previous ->
                            paging.places.firstOrNull { it.id == previous.id } ?: previous
                        }
                        current.copy(
                            places = paging.places,
                            placesNextCursor = paging.nextCursor,
                            placesHasMore = paging.hasMore,
                            selectedPlace = selected,
                            loading = false,
                            loadingMore = false,
                            refreshing = false,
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
                    if (generation != placesGeneration) return@onFailure
                    if (expireIfNeeded(error)) return@onFailure
                    _ui.update {
                        it.copy(
                            loading = false,
                            loadingMore = false,
                            refreshing = false,
                            placesNextCursor = null,
                            placesHasMore = false,
                            placesFromCache = false,
                            error = error.userMessage(),
                        )
                    }
                }
        }
    }

    /**
     * Appends the next page when the list is scrolled near its end. Refused
     * while loading, while another page is in flight, in demo mode, or when
     * the server said there is no more.
     */
    fun loadMorePlaces() {
        val state = _ui.value
        if (state.session == null) return
        val cursor = state.placesNextCursor
        val allowed = PlacePaging.canLoadMore(
            demoMode = state.demoMode,
            hasMore = state.placesHasMore,
            nextCursor = cursor,
            loading = state.loading,
            loadingMore = state.loadingMore,
        )
        if (!allowed || cursor == null) return
        val generation = placesGeneration
        val filters = state.filters
        _ui.update { it.copy(loadingMore = true, error = null) }
        loadJob = viewModelScope.launch {
            repository.loadPlaces(filters, cursor)
                .onSuccess { page ->
                    if (generation != placesGeneration) return@onSuccess
                    _ui.update { current ->
                        val paging = PlacePaging.append(
                            current = PagingState(
                                places = current.places,
                                nextCursor = current.placesNextCursor,
                                hasMore = current.placesHasMore,
                            ),
                            incoming = page.items,
                            hasMore = page.hasMore,
                            nextCursor = page.nextCursor,
                        )
                        current.copy(
                            places = paging.places,
                            placesNextCursor = paging.nextCursor,
                            placesHasMore = paging.hasMore,
                            loadingMore = false,
                            error = null,
                        )
                    }
                }
                .onFailure { error ->
                    if (generation != placesGeneration) return@onFailure
                    if (expireIfNeeded(error)) return@onFailure
                    _ui.update {
                        it.copy(
                            loadingMore = false,
                            lastMessage = error.userMessage(),
                        )
                    }
                }
        }
    }

    /** Drops accumulated pages and cancels any list request in flight. */
    private fun resetPaging() {
        placesGeneration++
        loadJob?.cancel()
        _ui.update {
            it.copy(
                placesNextCursor = null,
                placesHasMore = false,
                loadingMore = false,
            )
        }
    }

    private fun loadFavorites(clearRefreshing: Boolean = false) {
        if (_ui.value.session == null) return
        viewModelScope.launch {
            _ui.update { it.copy(favoritesLoading = true) }
            repository.favorites()
                .onSuccess { favorites ->
                    _ui.update {
                        it.copy(
                            favorites = favorites,
                            favoritesLoading = false,
                            refreshing = if (clearRefreshing) false else it.refreshing,
                        )
                    }
                }
                .onFailure { error ->
                    if (expireIfNeeded(error)) return@onFailure
                    _ui.update {
                        it.copy(
                            favoritesLoading = false,
                            refreshing = if (clearRefreshing) false else it.refreshing,
                        )
                    }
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
            loadStatusHistory(placeId)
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

    private fun loadStatusHistory(placeId: String) {
        viewModelScope.launch {
            repository.statusHistory(placeId)
                .onSuccess { entries: List<StatusHistoryEntry> ->
                    if (_ui.value.selectedPlace?.id == placeId) {
                        _ui.update { it.copy(statusHistory = entries) }
                    }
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
