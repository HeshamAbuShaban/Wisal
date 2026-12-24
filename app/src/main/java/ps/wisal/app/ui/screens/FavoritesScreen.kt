package ps.wisal.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ps.wisal.app.core.model.PlaceCategory
import ps.wisal.app.core.util.placesCountText
import ps.wisal.app.ui.WisalUiState
import ps.wisal.app.ui.components.CategoryFilterRow
import ps.wisal.app.ui.components.EmptyState
import ps.wisal.app.ui.OfflineNotice
import ps.wisal.app.ui.components.InfoBanner
import ps.wisal.app.ui.components.PlaceCard
import ps.wisal.app.ui.components.ScreenHeader
import ps.wisal.app.ui.components.SkeletonCard
import ps.wisal.app.ui.theme.Spacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(
    state: WisalUiState,
    onOpenPlace: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onExplore: () -> Unit,
    onContribute: () -> Unit,
    onRefresh: () -> Unit,
) {
    var selectedCategory by remember { mutableStateOf<PlaceCategory?>(null) }
    val filteredFavorites = state.favorites.filter { place ->
        selectedCategory == null || place.category == selectedCategory
    }

    PullToRefreshBox(
        isRefreshing = state.refreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize(),
    ) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = Spacing.xxl),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        item {
            ScreenHeader(
                title = "الأماكن المفضلة",
                subtitle = if (state.favorites.isEmpty()) {
                    "الأماكن التي حفظتها ستظهر هنا"
                } else {
                    placesCountText(state.favorites.size)
                },
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "تحديث المفضلة",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
            )
        }

        when {
            state.favoritesLoading && state.favorites.isEmpty() -> {
                items(2) {
                    SkeletonCard(
                        modifier = Modifier.padding(horizontal = Spacing.screenHorizontal),
                    )
                }
            }

            state.favorites.isEmpty() -> {
                item {
                    EmptyState(
                        title = "لا مفضلة بعد",
                        body = "اضغط على القلب في أي مكان لحفظه هنا والرجوع إليه بسرعة، حتى لو تغيّرت حالته.",
                        actionLabel = "استكشف الأماكن",
                        onAction = onExplore,
                    )
                }
                item {
                    Column(modifier = Modifier.padding(horizontal = Spacing.screenHorizontal)) {
                        Text(
                            text = "تعرف مكاناً يستحق الإضافة؟",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        TextButton(onClick = onContribute) {
                            Text("اقترح مكاناً جديداً")
                        }
                    }
                }
            }

            else -> {
                if (OfflineNotice.shouldShow(state, cachedBannerShown = false)) {
                    item(key = "offline-notice") {
                        InfoBanner(
                            title = OfflineNotice.TITLE,
                            message = OfflineNotice.MESSAGE,
                            modifier = Modifier.padding(horizontal = Spacing.screenHorizontal),
                        )
                    }
                }
                if (state.favorites.any { it.isUnavailable }) {
                    item {
                        InfoBanner(
                            title = "أماكن لم تعد متاحة",
                            message = "بعض الأماكن المحفوظة لم تعد منشورة على وِصال. تبقى في مفضلتك للرجوع إليها.",
                            modifier = Modifier.padding(horizontal = Spacing.screenHorizontal),
                        )
                    }
                }
                item {
                    CategoryFilterRow(
                        selected = selectedCategory,
                        onSelect = { selectedCategory = it },
                        modifier = Modifier.padding(top = Spacing.xxs),
                    )
                }
                if (filteredFavorites.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier.padding(horizontal = Spacing.screenHorizontal),
                        ) {
                            Text(
                                text = "لا أماكن محفوظة في هذا التصنيف.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            TextButton(onClick = { selectedCategory = null }) {
                                Text("عرض كل المفضلة")
                            }
                        }
                    }
                } else {
                    items(filteredFavorites, key = { it.id }) { place ->
                        PlaceCard(
                            place = place,
                            onClick = { onOpenPlace(place.id) },
                            onFavoriteClick = { onToggleFavorite(place.id) },
                            modifier = Modifier
                                .padding(horizontal = Spacing.screenHorizontal)
                                .animateItem(),
                        )
                    }
                }
                item {
                    Text(
                        text = if (state.demoMode) {
                            "في الوضع التجريبي تُحفظ المفضلة على هذا الجهاز فقط."
                        } else {
                            "المفضلة تُخزَّن في حسابك على منصة وِصال."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = Spacing.screenHorizontal, vertical = 8.dp),
                    )
                }
            }
        }
    }
    }
}
