package ps.wisal.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ps.wisal.app.core.model.Place
import ps.wisal.app.core.model.Service
import ps.wisal.app.core.model.StatusValue
import ps.wisal.app.core.util.relativeTimeAr
import ps.wisal.app.core.util.placesCountText
import ps.wisal.app.ui.CachedDataBanner
import ps.wisal.app.ui.PlacePaging
import ps.wisal.app.ui.WisalUiState
import ps.wisal.app.ui.components.DemoBadge
import ps.wisal.app.ui.components.InfoBanner
import ps.wisal.app.ui.components.EmptyState
import ps.wisal.app.ui.components.ErrorCard
import ps.wisal.app.ui.components.PlaceCard
import ps.wisal.app.ui.components.QuickFilterRow
import ps.wisal.app.ui.components.SearchField
import ps.wisal.app.ui.components.SectionHeader
import ps.wisal.app.ui.components.SkeletonCard
import ps.wisal.app.ui.components.WisalLogo
import ps.wisal.app.ui.theme.Spacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: WisalUiState,
    onOpenPlace: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onQueryChange: (String) -> Unit,
    onFilterClick: () -> Unit,
    onQuickClear: () -> Unit,
    onAvailableNow: () -> Unit,
    onServiceToggle: (Service) -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onContribute: () -> Unit,
    onDismissCachedBanner: () -> Unit,
) {
    val places = state.places
    val availableNow = remember(places) {
        places.count { place ->
            val live = place.liveStatus
            !live.isEffectivelyStale() &&
                (live.electricity == StatusValue.AVAILABLE || live.internet == StatusValue.AVAILABLE)
        }
    }
    val nearCount = remember(places) {
        places.count { (it.distanceMeters ?: Int.MAX_VALUE) <= 2_000 }
    }
    val freshCount = remember(places) {
        places.count { !it.liveStatus.isEffectivelyStale() }
    }

    val listState = rememberLazyListState()
    val canLoadMore = PlacePaging.canLoadMore(
        demoMode = state.demoMode,
        hasMore = state.placesHasMore,
        nextCursor = state.placesNextCursor,
        loading = state.loading,
        loadingMore = state.loadingMore,
    )

    LaunchedEffect(listState, canLoadMore) {
        if (!canLoadMore) return@LaunchedEffect
        snapshotFlow {
            val info = listState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: -1
            last >= 0 && last >= info.totalItemsCount - 3
        }.collect { nearEnd ->
            if (nearEnd) onLoadMore()
        }
    }

    PullToRefreshBox(
        isRefreshing = state.refreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize(),
    ) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = Spacing.xxl),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        item {
            HomeHeader(
                displayName = state.session?.displayName ?: "ضيف وِصال",
                demoMode = state.demoMode,
                onRefresh = onRefresh,
                onContribute = onContribute,
            )
        }

        if (CachedDataBanner.forPlaces(state)) {
            item {
                InfoBanner(
                    title = CachedDataBanner.TITLE,
                    message = CachedDataBanner.MESSAGE,
                    actionLabel = "إعادة المحاولة",
                    onAction = onRefresh,
                    onDismiss = onDismissCachedBanner,
                    modifier = Modifier.padding(horizontal = Spacing.screenHorizontal),
                )
            }
        }

        item {
            HomeHero(
                availableNow = availableNow,
                nearCount = nearCount,
                freshCount = freshCount,
                freshest = freshestUpdate(places),
                loading = state.loading && places.isEmpty(),
            )
        }

        item {
            SearchField(
                value = state.filters.query,
                onValueChange = onQueryChange,
                onFilterClick = onFilterClick,
                activeFilterCount = state.activeFilterCount,
            )
        }

        item {
            QuickFilterRow(
                filters = state.filters,
                onClear = onQuickClear,
                onAvailableNow = onAvailableNow,
                onServiceToggle = onServiceToggle,
            )
        }

        item {
            SectionHeader(
                title = if (state.filters.query.isBlank()) "أماكن قريبة منك" else "نتائج البحث",
                subtitle = if (places.isEmpty()) null else "${placesCountText(places.size)} في غزة",
                modifier = Modifier.padding(horizontal = Spacing.screenHorizontal),
            )
        }

        when {
            state.loading && places.isEmpty() -> {
                items(3) {
                    SkeletonCard(
                        modifier = Modifier.padding(horizontal = Spacing.screenHorizontal),
                    )
                }
            }

            state.error != null && places.isEmpty() -> {
                item {
                    ErrorCard(
                        message = state.error,
                        modifier = Modifier.padding(horizontal = Spacing.screenHorizontal),
                        onRetry = onRefresh,
                    )
                }
            }

            places.isEmpty() -> {
                item {
                    EmptyState(
                        title = "لا نتائج مطابقة",
                        body = "جرّب كلمة أخرى أو خفّف عوامل التصفية. يمكنك أيضاً اقتراح مكان جديد.",
                        actionLabel = "اقترح مكاناً",
                        onAction = onContribute,
                    )
                }
            }

            else -> {
                items(places, key = { it.id }) { place ->
                    PlaceCard(
                        place = place,
                        onClick = { onOpenPlace(place.id) },
                        onFavoriteClick = { onToggleFavorite(place.id) },
                        modifier = Modifier.padding(horizontal = Spacing.screenHorizontal),
                    )
                }
            }
        }

        if (!state.demoMode && places.isNotEmpty() && (state.loadingMore || canLoadMore)) {
            item {
                LoadMoreFooter(
                    loading = state.loadingMore,
                    onLoadMore = onLoadMore,
                )
            }
        }

        item {
            ContributeCard(onContribute = onContribute)
        }

        item {
            Text(
                text = "بيانات الحالة مجتمعية وقد تتغير. تحقق قبل أن تتحرك.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = Spacing.screenHorizontal),
            )
        }
    }
    }
}

@Composable
private fun LoadMoreFooter(
    loading: Boolean,
    onLoadMore: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.screenHorizontal, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                strokeWidth = 2.dp,
            )
        } else {
            TextButton(onClick = onLoadMore) {
                Text("تحميل المزيد")
            }
        }
    }
}

@Composable
private fun HomeHeader(
    displayName: String,
    demoMode: Boolean,
    onRefresh: () -> Unit,
    onContribute: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = Spacing.screenHorizontal,
                end = Spacing.screenHorizontal,
                top = Spacing.md,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        WisalLogo(logoSize = 42.dp)
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "وِصال",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                )
                if (demoMode) {
                    Spacer(Modifier.width(8.dp))
                    DemoBadge()
                }
            }
            Text(
                text = "أهلاً، $displayName",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = onContribute) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = "اقترح مكاناً",
                tint = MaterialTheme.colorScheme.primary,
            )
        }
        IconButton(onClick = onRefresh) {
            Icon(
                imageVector = Icons.Filled.Refresh,
                contentDescription = "تحديث",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun HomeHero(
    availableNow: Int,
    nearCount: Int,
    freshCount: Int,
    freshest: String,
    loading: Boolean,
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val dark = isSystemInDarkTheme()
    val heroContainer = if (dark) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.primary
    }
    val heroContent = if (dark) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onPrimary
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.screenHorizontal),
        shape = RoundedCornerShape(28.dp),
        color = heroContainer,
    ) {
        Box {
            Canvas(modifier = Modifier.matchParentSize()) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.07f),
                    radius = size.minDimension * 0.62f,
                    center = Offset(size.width * 0.06f, size.height * 0.04f),
                )
                drawArc(
                    color = secondary.copy(alpha = 0.55f),
                    startAngle = 155f,
                    sweepAngle = 130f,
                    useCenter = false,
                    topLeft = Offset(size.width * 0.62f, size.height * 0.06f),
                    size = Size(size.width * 0.42f, size.width * 0.42f),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.85f),
                    radius = 4.dp.toPx(),
                    center = Offset(size.width * 0.86f, size.height * 0.26f),
                )
            }

            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "قبل ما تتحرك،",
                    style = MaterialTheme.typography.labelMedium,
                    color = heroContent.copy(alpha = 0.72f),
                )
                Text(
                    text = "اعرف وين الكهرباء والإنترنت",
                    style = MaterialTheme.typography.headlineSmall,
                    color = heroContent,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "آخر تحديث مجتمعي: $freshest",
                    style = MaterialTheme.typography.bodySmall,
                    color = heroContent.copy(alpha = 0.78f),
                )
                Spacer(Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HeroMetric(
                        value = if (loading) "—" else availableNow.toString(),
                        label = "متاح الآن",
                        contentColor = heroContent,
                        modifier = Modifier.weight(1f),
                    )
                    HeroMetric(
                        value = if (loading) "—" else nearCount.toString(),
                        label = "قريب منك",
                        contentColor = heroContent,
                        modifier = Modifier.weight(1f),
                    )
                    HeroMetric(
                        value = if (loading) "—" else freshCount.toString(),
                        label = "تحديثات حديثة",
                        contentColor = heroContent,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroMetric(
    value: String,
    label: String,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = contentColor,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor.copy(alpha = 0.76f),
            )
        }
    }
}

@Composable
private fun ContributeCard(onContribute: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.screenHorizontal),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.18f),
        ),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "تعرف مكاناً غير موجود؟",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                Text(
                    text = "اقترحه وسيراجعه فريق وِصال قبل النشر.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.78f),
                )
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = onContribute,
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            ) {
                Text("اقترح", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

private fun freshestUpdate(places: List<Place>): String {
    val latest = places
        .mapNotNull { it.liveStatus.reportedAt }
        .maxOrNull()
    return if (latest == null) "لا يوجد تحديث بعد" else relativeTimeAr(latest)
}
