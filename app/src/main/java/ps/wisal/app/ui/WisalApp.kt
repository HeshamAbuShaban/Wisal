package ps.wisal.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ps.wisal.app.ui.components.BrandLockup
import ps.wisal.app.ui.components.FilterSheet
import ps.wisal.app.ui.components.PaperBackground
import ps.wisal.app.ui.navigation.MainTab
import ps.wisal.app.ui.navigation.Screen
import ps.wisal.app.ui.screens.AboutScreen
import ps.wisal.app.ui.screens.AuthScreen
import ps.wisal.app.ui.screens.ContributeScreen
import ps.wisal.app.ui.screens.DetailScreen
import ps.wisal.app.ui.screens.FavoritesScreen
import ps.wisal.app.ui.screens.HomeScreen
import ps.wisal.app.ui.screens.MapScreen
import ps.wisal.app.ui.screens.ProfileScreen

@Composable
fun WisalApp(viewModel: WisalViewModel = viewModel()) {
    val state by viewModel.ui.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showFilters by remember { mutableStateOf(false) }

    state.lastMessage?.let { message ->
        LaunchedEffect(message) {
            snackbarHostState.showSnackbar(message)
            viewModel.consumeMessage()
        }
    }

    BackHandler(enabled = state.canGoBack) {
        viewModel.back()
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    shape = RoundedCornerShape(16.dp),
                    containerColor = MaterialTheme.colorScheme.inverseSurface,
                    contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                    actionColor = MaterialTheme.colorScheme.inversePrimary,
                    actionOnNewLine = false,
                )
            }
        },
        bottomBar = {
            if (state.showBottomBar) {
                WisalBottomBar(
                    current = state.currentTab,
                    onSelect = viewModel::navigateTab,
                )
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background),
        ) {
            when {
                !state.bootstrapped -> SplashScreen()
                !state.isLoggedIn -> {
                    AuthScreen(
                        state = state,
                        onLogin = viewModel::login,
                        onRegister = viewModel::register,
                        onDemoLogin = viewModel::demoLogin,
                        onSwitchToReal = viewModel::switchToRealMode,
                        onSwitchToDemo = viewModel::switchToDemoMode,
                        onClearError = viewModel::clearError,
                    )
                }

                else -> when (val screen = state.screen) {
                    Screen.Home -> HomeScreen(
                        state = state,
                        onOpenPlace = viewModel::openPlace,
                        onToggleFavorite = viewModel::toggleFavorite,
                        onQueryChange = viewModel::onQueryChange,
                        onFilterClick = { showFilters = true },
                        onQuickClear = viewModel::clearFilters,
                        onAvailableNow = viewModel::onAvailableNowToggle,
                        onServiceToggle = viewModel::onServiceToggle,
                        onRefresh = viewModel::refresh,
                        onLoadMore = viewModel::loadMorePlaces,
                        onContribute = viewModel::openContribute,
                        onDismissCachedBanner = viewModel::dismissCachedBanner,
                    )

                    Screen.Map -> MapScreen(
                        state = state,
                        onOpenPlace = viewModel::openPlace,
                    )

                    Screen.Favorites -> FavoritesScreen(
                        state = state,
                        onOpenPlace = viewModel::openPlace,
                        onToggleFavorite = viewModel::toggleFavorite,
                        onExplore = { viewModel.navigateTab(MainTab.HOME) },
                        onContribute = viewModel::openContribute,
                        onRefresh = viewModel::refreshFavorites,
                    )

                    Screen.Profile -> ProfileScreen(
                        state = state,
                        onRefresh = viewModel::refresh,
                        onContribute = viewModel::openContribute,
                        onOpenAbout = viewModel::openAbout,
                        onDemoModeChange = viewModel::setDemoMode,
                        onLogout = viewModel::logout,
                    )

                    Screen.Contribute -> ContributeScreen(
                        state = state,
                        onBack = viewModel::back,
                        onDraftChange = viewModel::onPlaceDraftChange,
                        onClearDraft = viewModel::clearPlaceDraft,
                        onSubmit = viewModel::suggestPlace,
                    )

                    Screen.About -> AboutScreen(onBack = viewModel::back)

                    is Screen.Detail -> DetailScreen(
                        state = state,
                        onBack = viewModel::back,
                        onRetry = viewModel::retry,
                        onToggleFavorite = viewModel::toggleFavorite,
                        onConfirmStatus = viewModel::confirmStatus,
                        onSubmitStatus = viewModel::submitStatus,
                        onSubmitReview = viewModel::submitReview,
                        onUpdateReview = viewModel::updateReview,
                        onDeleteReview = viewModel::deleteReview,
                        onReportPlace = viewModel::reportPlace,
                        onDismissCachedBanner = viewModel::dismissCachedBanner,
                    )

                    Screen.Auth -> Unit
                }
            }
        }
    }

    if (showFilters) {
        FilterSheet(
            filters = state.filters,
            areas = state.areas,
            onDismiss = { showFilters = false },
            onClear = viewModel::clearFilters,
            onAreaChange = viewModel::onAreaChange,
            onCategoryChange = viewModel::onCategoryChange,
            onServiceToggle = viewModel::onServiceToggle,
            onAvailableNowToggle = viewModel::onAvailableNowToggle,
        )
    }
}

@Composable
private fun WisalBottomBar(
    current: MainTab?,
    onSelect: (MainTab) -> Unit,
) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
    ) {
        MainTab.entries.forEach { tab ->
            NavigationBarItem(
                selected = current == tab,
                onClick = { onSelect(tab) },
                icon = {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        modifier = Modifier.size(22.dp),
                    )
                },
                label = {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall,
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )
        }
    }
}

private val MainTab.icon: ImageVector
    get() = when (this) {
        MainTab.HOME -> Icons.Filled.Home
        MainTab.MAP -> Icons.Filled.LocationOn
        MainTab.FAVORITES -> Icons.Filled.Favorite
        MainTab.PROFILE -> Icons.Filled.Person
    }

@Composable
private fun SplashScreen() {
    PaperBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.weight(1f))
            BrandLockup(centered = true)
            Spacer(Modifier.height(26.dp))
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                strokeWidth = 2.dp,
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = "نسخة التدريب الميداني",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
