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
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import ps.wisal.app.core.model.Place
import ps.wisal.app.core.model.Service
import ps.wisal.app.core.model.StatusValue
import ps.wisal.app.core.util.placesCountText
import ps.wisal.app.core.util.relativeTimeAr
import ps.wisal.app.core.util.seatsText
import ps.wisal.app.ui.CachedDataBanner
import ps.wisal.app.ui.OfflineNotice
import ps.wisal.app.ui.PlacePaging
import ps.wisal.app.ui.WisalUiState
import ps.wisal.app.ui.components.DemoBadge
import ps.wisal.app.ui.components.EmptyState
import ps.wisal.app.ui.components.ErrorCard
import ps.wisal.app.ui.components.InfoBanner
import ps.wisal.app.ui.components.QuickFilterRow
import ps.wisal.app.ui.components.RatingSummary
import ps.wisal.app.ui.components.SearchField
import ps.wisal.app.ui.components.ServiceIcon
import ps.wisal.app.ui.components.SkeletonCard
import ps.wisal.app.ui.components.softCardShadow
import ps.wisal.app.ui.components.WisalLogo
import ps.wisal.app.ui.components.servicePillLabel
import ps.wisal.app.ui.home.HomeStatusSummary
import ps.wisal.app.ui.home.summarizeHomeStatus
import ps.wisal.app.ui.theme.Spacing
import ps.wisal.app.ui.theme.statusColor
import ps.wisal.app.ui.theme.statusToneColor
import ps.wisal.app.ui.theme.statusToneFor
import java.time.Instant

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
    val now = remember(places) { Instant.now() }
    val summary = remember(places, now) { summarizeHomeStatus(places, now) }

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
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            item {
                HomeHeader(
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

            if (OfflineNotice.shouldShow(state, CachedDataBanner.forPlaces(state))) {
                item(key = "offline-notice") {
                    InfoBanner(
                        title = OfflineNotice.TITLE,
                        message = OfflineNotice.MESSAGE,
                        modifier = Modifier.padding(horizontal = Spacing.screenHorizontal),
                    )
                }
            }

            item {
                HomeStatusBoard(
                    summary = summary,
                    loading = state.loading && places.isEmpty(),
                    demoMode = state.demoMode,
                    modifier = Modifier.padding(horizontal = Spacing.screenHorizontal),
                )
            }

            item {
                SearchField(
                    value = state.filters.query,
                    onValueChange = onQueryChange,
                    onFilterClick = onFilterClick,
                    activeFilterCount = state.activeFilterCount,
                    modifier = Modifier.padding(top = Spacing.xxs),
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
                HomeListHeader(
                    title = if (state.filters.query.isBlank()) "أماكن قريبة منك" else "نتائج البحث",
                    subtitle = when {
                        places.isEmpty() -> null
                        state.filters.query.isBlank() && state.activeFilterCount == 0 -> "في قطاع غزة"
                        else -> "${placesCountText(places.size)} في قطاع غزة"
                    },
                    modifier = Modifier
                        .padding(horizontal = Spacing.screenHorizontal)
                        .padding(top = Spacing.xs),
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
                            onRetry = onRefresh,
                            modifier = Modifier.padding(horizontal = Spacing.screenHorizontal),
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
                        HomePlaceCard(
                            place = place,
                            now = now,
                            onClick = { onOpenPlace(place.id) },
                            onFavoriteClick = { onToggleFavorite(place.id) },
                            modifier = Modifier
                                .padding(horizontal = Spacing.screenHorizontal)
                                .animateItem(),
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
                HomeContributeCard(
                    onContribute = onContribute,
                    modifier = Modifier
                        .padding(horizontal = Spacing.screenHorizontal)
                        .padding(top = Spacing.xs),
                )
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
private fun HomeListHeader(
    title: String,
    subtitle: String?,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 18.sp,
                lineHeight = 26.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = MaterialTheme.colorScheme.onBackground,
        )
        if (subtitle != null) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun HomeHeader(
    demoMode: Boolean,
    onRefresh: () -> Unit,
    onContribute: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.screenHorizontal)
            .padding(top = Spacing.sm, bottom = Spacing.xxs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        WisalLogo(logoSize = 36.dp)
        Spacer(Modifier.width(Spacing.xs))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "وِصال",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
                if (demoMode) {
                    Spacer(Modifier.width(Spacing.xs))
                    DemoBadge()
                }
            }
            Text(
                text = "مساحات العمل والخدمات في غزة",
                style = MaterialTheme.typography.bodySmall,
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
                contentDescription = "تحديث الأماكن",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun HomeStatusBoard(
    summary: HomeStatusSummary,
    loading: Boolean,
    demoMode: Boolean,
    modifier: Modifier = Modifier,
) {
    val empty = summary.loadedCount == 0
    val dark = isSystemInDarkTheme()
    val panel = if (dark) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.primary
    }
    val content = if (dark) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onPrimary
    }
    val accent = if (dark) Color(0xFF9EE3D2) else Color(0xFFA7E3D4)
    val staleColor = Color(0xFFFFD28A)
    val hairline = content.copy(alpha = 0.18f)
    // Two close steps of the same teal, so the panel has depth without a
    // decorative gradient; the arc is the brand mark at low opacity.
    val panelBrush = if (dark) {
        Brush.verticalGradient(listOf(Color(0xFF12594D), panel))
    } else {
        Brush.verticalGradient(listOf(panel, Color(0xFF0A4E43)))
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = panel,
    ) {
        Box(modifier = Modifier.background(panelBrush)) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val stroke = size.height * 0.11f
                drawArc(
                    color = content.copy(alpha = 0.055f),
                    startAngle = 30f,
                    sweepAngle = 290f,
                    useCenter = false,
                    topLeft = Offset(size.width * 0.58f, -size.height * 0.28f),
                    size = Size(size.height * 1.15f, size.height * 1.15f),
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
            Column(modifier = Modifier.padding(Spacing.lg)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.weight(1f))
                when {
                    demoMode -> FreshnessNote(
                        filled = false,
                        markColor = content.copy(alpha = 0.70f),
                        text = "بيانات تجريبية",
                        textColor = content.copy(alpha = 0.82f),
                    )

                    loading && empty -> FreshnessNote(
                        filled = false,
                        markColor = content.copy(alpha = 0.55f),
                        text = "جارٍ التحديث",
                        textColor = content.copy(alpha = 0.80f),
                    )

                    empty -> FreshnessNote(
                        filled = false,
                        markColor = content.copy(alpha = 0.55f),
                        text = "لا أماكن للعرض",
                        textColor = content.copy(alpha = 0.80f),
                    )

                    summary.freshCount > 0 -> FreshnessStamp(
                        reportedAt = summary.latestFreshReport,
                        stale = false,
                        freshPrefix = "آخر تحديث",
                        freshTextColor = content.copy(alpha = 0.82f),
                        staleTextColor = staleColor,
                        freshMarkColor = accent,
                    )

                    else -> FreshnessStamp(
                        reportedAt = summary.latestReport,
                        stale = true,
                        freshTextColor = content.copy(alpha = 0.82f),
                        staleTextColor = staleColor,
                        freshMarkColor = accent,
                    )
                }
            }

            Spacer(Modifier.height(Spacing.sm))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (loading && empty) "—" else summary.availableNowCount.toString(),
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontSize = 42.sp,
                        lineHeight = 46.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = content,
                )
                if (!loading && !empty) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "أماكن",
                        style = MaterialTheme.typography.labelLarge,
                        color = content.copy(alpha = 0.86f),
                    )
                }
                Spacer(Modifier.width(Spacing.sm))
                Text(
                    text = when {
                        loading && empty -> "جارٍ تحميل تقارير الأماكن"
                        empty -> "لا توجد أماكن محمّلة لعرض حالتها"
                        else -> "فيها كهرباء أو إنترنت"
                    },
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                    ),
                    color = content.copy(alpha = 0.92f),
                    modifier = Modifier.weight(1f),
                )
            }

            if (!empty) {
                Spacer(Modifier.height(Spacing.sm))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FreshnessMeter(
                        fresh = summary.freshCount,
                        total = summary.loadedCount,
                        trackColor = content.copy(alpha = 0.20f),
                        fillColor = accent,
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp),
                    )
                    Spacer(Modifier.width(Spacing.sm))
                    Text(
                        text = "${summary.freshCount} من ${summary.loadedCount} بتقارير حديثة",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = content.copy(alpha = 0.82f),
                    )
                }
            }

            if (!empty) {
                Spacer(Modifier.height(Spacing.md))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(hairline),
                )
                Spacer(Modifier.height(Spacing.sm))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    HeroMetric(
                        label = "الكهرباء",
                        value = summary.electricityAvailableCount.toString(),
                        active = summary.electricityAvailableCount > 0,
                        contentColor = content,
                        accent = accent,
                        activeAccent = Color(0xFFFFD28A),
                        modifier = Modifier.weight(1f),
                    )
                    HeroMetric(
                        label = "الإنترنت",
                        value = summary.internetAvailableCount.toString(),
                        active = summary.internetAvailableCount > 0,
                        contentColor = content,
                        accent = accent,
                        activeAccent = Color(0xFFA8D5F5),
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = Spacing.sm),
                    )
                    HeroMetric(
                        label = "مقاعد",
                        value = if (summary.hasSeatsInfo) {
                            seatsText(summary.reportedSeats)
                        } else {
                            "غير معروفة"
                        },
                        active = summary.hasSeatsInfo && summary.reportedSeats > 0,
                        contentColor = content,
                        accent = accent,
                        activeAccent = Color(0xFFFFD28A),
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = Spacing.sm),
                    )
                }
            }
            }
        }
    }
}

@Composable
private fun HeroMetric(
    label: String,
    value: String,
    active: Boolean,
    contentColor: Color,
    accent: Color,
    modifier: Modifier = Modifier,
    activeAccent: Color = accent,
) {
    val dotColor = if (active) activeAccent else contentColor.copy(alpha = 0.35f)
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(dotColor, CircleShape),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor.copy(alpha = 0.82f),
                maxLines = 1,
            )
        }
        Spacer(Modifier.height(Spacing.xxs))
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 14.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Medium,
                fontFeatureSettings = "tnum",
            ),
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun FreshnessStamp(
    reportedAt: Instant?,
    stale: Boolean,
    modifier: Modifier = Modifier,
    freshPrefix: String = "محدّث",
    freshTextColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    staleTextColor: Color = statusColor(StatusValue.UNKNOWN),
    freshMarkColor: Color = MaterialTheme.colorScheme.primary,
) {
    val text: String
    val textColor: Color
    val markColor: Color
    val filled: Boolean
    when {
        reportedAt == null -> {
            text = "لا يوجد تحديث بعد"
            textColor = staleTextColor
            markColor = staleTextColor
            filled = false
        }

        stale -> {
            text = "يحتاج تحديثاً · ${relativeTimeAr(reportedAt)}"
            textColor = staleTextColor
            markColor = staleTextColor
            filled = false
        }

        else -> {
            text = "$freshPrefix ${relativeTimeAr(reportedAt)}"
            textColor = freshTextColor
            markColor = freshMarkColor
            filled = true
        }
    }
    FreshnessNote(
        filled = filled,
        markColor = markColor,
        text = text,
        textColor = textColor,
        modifier = modifier,
    )
}

@Composable
private fun FreshnessNote(
    filled: Boolean,
    markColor: Color,
    text: String,
    textColor: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FreshnessMark(
            filled = filled,
            color = markColor,
            modifier = Modifier.size(8.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun FreshnessMark(
    filled: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        if (filled) {
            drawCircle(color = color, radius = size.minDimension / 2f)
        } else {
            val stroke = 1.25.dp.toPx()
            drawCircle(
                color = color,
                radius = (size.minDimension - stroke) / 2f,
                style = Stroke(width = stroke),
            )
        }
    }
}

@Composable
private fun FreshnessMeter(
    fresh: Int,
    total: Int,
    trackColor: Color,
    fillColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val radius = CornerRadius(size.height / 2f, size.height / 2f)
        if (total in 1..12) {
            val gap = 4.dp.toPx()
            val segment = (size.width - gap * (total - 1)) / total
            for (index in 0 until total) {
                val right = size.width - index * (segment + gap)
                drawRoundRect(
                    color = if (index < fresh) fillColor else trackColor,
                    topLeft = Offset(right - segment, 0f),
                    size = Size(segment, size.height),
                    cornerRadius = radius,
                )
            }
        } else {
            drawRoundRect(color = trackColor, cornerRadius = radius)
            if (total > 0 && fresh > 0) {
                val fraction = (fresh.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                val fillWidth = (size.width * fraction).coerceAtLeast(size.height)
                drawRoundRect(
                    color = fillColor,
                    topLeft = Offset(size.width - fillWidth, 0f),
                    size = Size(fillWidth, size.height),
                    cornerRadius = radius,
                )
            }
        }
    }
}

@Composable
private fun HomePlaceCard(
    place: Place,
    now: Instant,
    onClick: () -> Unit,
    onFavoriteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val stale = place.liveStatus.isEffectivelyStale(now)

    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .testTag("place-card"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = softCardShadow(),
        border = null,
    ) {
        Column(modifier = Modifier.padding(Spacing.md)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = place.category.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                if (place.isUnavailable) {
                    Spacer(Modifier.width(Spacing.xs))
                    Text(
                        text = "لم يعد متاحاً",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
                Spacer(Modifier.weight(1f))
                FreshnessStamp(
                    reportedAt = place.liveStatus.reportedAt,
                    stale = stale,
                )
                Spacer(Modifier.width(Spacing.xxs))
                IconButton(
                    onClick = onFavoriteClick,
                    modifier = Modifier.size(44.dp),
                ) {
                    Icon(
                        imageVector = if (place.isFavorite) {
                            Icons.Filled.Favorite
                        } else {
                            Icons.Filled.FavoriteBorder
                        },
                        contentDescription = if (place.isFavorite) {
                            "إزالة من المفضلة"
                        } else {
                            "إضافة إلى المفضلة"
                        },
                        tint = if (place.isFavorite) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(19.dp),
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                HomeArtwork(
                    place = place,
                    modifier = Modifier.size(80.dp),
                )
                Spacer(Modifier.width(Spacing.sm))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = place.name,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 16.sp,
                            lineHeight = 24.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = place.locationLabel,
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Spacer(Modifier.height(Spacing.sm))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        HomeServiceStatus(
                            service = Service.ELECTRICITY,
                            value = place.liveStatus.electricity,
                            stale = stale,
                        )
                        HomeServiceStatus(
                            service = Service.INTERNET,
                            value = place.liveStatus.internet,
                            stale = stale,
                        )
                    }

                    Spacer(Modifier.height(Spacing.xs))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RatingSummary(
                            average = place.rating.average,
                            count = place.rating.count,
                        )
                        val seats = place.liveStatus.availableSeats
                        if (seats != null) {
                            Text(
                                text = "·",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp),
                            )
                            Text(
                                text = seatsText(seats),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        val distance = place.distanceLabel
                        if (!distance.isNullOrBlank()) {
                            Spacer(Modifier.weight(1f))
                            Text(
                                text = distance,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFeatureSettings = "tnum",
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeServiceStatus(
    service: Service,
    value: StatusValue,
    stale: Boolean,
) {
    val color = statusToneColor(statusToneFor(service, value, stale))
    Row(verticalAlignment = Alignment.CenterVertically) {
        ServiceIcon(
            service = service,
            tint = color,
            modifier = Modifier.size(14.dp),
        )
        Spacer(Modifier.width(Spacing.xxs))
        Text(
            text = servicePillLabel(service, value, stale),
            style = MaterialTheme.typography.labelMedium,
            color = color,
            maxLines = 1,
        )
    }
}

@Composable
private fun HomeArtwork(
    place: Place,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color(place.category.tint)),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = size.minDimension * 0.12f
            val inset = size.minDimension * 0.16f + stroke / 2f
            drawArc(
                color = Color.White.copy(alpha = 0.16f),
                startAngle = 35f,
                sweepAngle = 285f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = Size(size.width - inset * 2f, size.height - inset * 2f),
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
        }
        Text(
            text = place.category.shortLabel,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.SemiBold,
            ),
            color = Color.White,
        )
        if (!place.primaryPhoto.isNullOrBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(place.primaryPhoto)
                    .crossfade(true)
                    .build(),
                contentDescription = place.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun HomeContributeCard(
    onContribute: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
    ) {
        Row(
            modifier = Modifier.padding(Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(Spacing.sm))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "تعرف مكاناً غير موجود؟",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                Text(
                    text = "اقترحه وسيراجعه فريق وِصال قبل النشر.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.82f),
                )
            }
            Spacer(Modifier.width(Spacing.xs))
            TextButton(onClick = onContribute) {
                Text("اقترح", style = MaterialTheme.typography.labelMedium)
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
            .padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.xxs),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(Spacing.xl),
                strokeWidth = 2.dp,
            )
        } else {
            TextButton(onClick = onLoadMore) {
                Text("تحميل المزيد")
            }
        }
    }
}
