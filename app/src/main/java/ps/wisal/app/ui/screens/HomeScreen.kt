package ps.wisal.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ps.wisal.app.core.model.Place
import ps.wisal.app.core.model.Service
import ps.wisal.app.core.model.StatusValue
import ps.wisal.app.core.util.placesCountText
import ps.wisal.app.core.util.relativeTimeAr
import ps.wisal.app.core.util.seatsText
import ps.wisal.app.ui.CachedDataBanner
import ps.wisal.app.ui.PlacePaging
import ps.wisal.app.ui.WisalUiState
import ps.wisal.app.ui.components.DemoBadge
import ps.wisal.app.ui.components.EmptyState
import ps.wisal.app.ui.components.ErrorCard
import ps.wisal.app.ui.components.InfoBanner
import ps.wisal.app.ui.components.NeutralPill
import ps.wisal.app.ui.components.PlaceArtwork
import ps.wisal.app.ui.components.QuickFilterRow
import ps.wisal.app.ui.components.RatingSummary
import ps.wisal.app.ui.components.SearchField
import ps.wisal.app.ui.components.SectionHeader
import ps.wisal.app.ui.components.SkeletonCard
import ps.wisal.app.ui.components.StatusPill
import ps.wisal.app.ui.components.WisalLogo
import ps.wisal.app.ui.components.servicePillLabel
import ps.wisal.app.ui.home.HomeStatusSummary
import ps.wisal.app.ui.home.summarizeHomeStatus
import ps.wisal.app.ui.theme.Spacing
import ps.wisal.app.ui.theme.statusColor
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
                SectionHeader(
                    title = if (state.filters.query.isBlank()) "أماكن قريبة منك" else "نتائج البحث",
                    subtitle = if (places.isEmpty()) {
                        null
                    } else {
                        "${placesCountText(places.size)} في قطاع غزة"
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
private fun HomeHeader(
    displayName: String,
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
        WisalLogo(logoSize = 40.dp)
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
                    Spacer(Modifier.width(Spacing.xs))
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
    val container = if (dark) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.primary
    }
    val content = if (dark) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onPrimary
    }
    val gradientEnd = if (dark) Color(0xFF073A32) else Color(0xFF094B40)
    val accent = if (dark) Color(0xFF9EE3D2) else Color(0xFFA7E3D4)
    val staleColor = Color(0xFFFFD28A)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = container,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(container, gradientEnd))),
        ) {
            Column(modifier = Modifier.padding(Spacing.lg)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "قبل ما تتحرك،",
                        style = MaterialTheme.typography.labelMedium,
                        color = content.copy(alpha = 0.86f),
                        modifier = Modifier.weight(1f),
                    )
                    when {
                        demoMode -> FreshnessNote(
                            filled = false,
                            markColor = content.copy(alpha = 0.72f),
                            text = "بيانات تجريبية محلية",
                            textColor = content.copy(alpha = 0.86f),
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
                            freshTextColor = content.copy(alpha = 0.86f),
                            staleTextColor = staleColor,
                            freshMarkColor = accent,
                        )

                        else -> FreshnessStamp(
                            reportedAt = summary.latestReport,
                            stale = true,
                            freshTextColor = content.copy(alpha = 0.86f),
                            staleTextColor = staleColor,
                            freshMarkColor = accent,
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text(
                    text = "اعرف وين الكهرباء والإنترنت",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 22.sp,
                        lineHeight = 31.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = content,
                )

                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (loading && empty) "—" else summary.availableNowCount.toString(),
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = 40.sp,
                            lineHeight = 44.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = content,
                    )
                    Spacer(Modifier.width(Spacing.sm))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                loading && empty -> "جارٍ تحميل تقارير الأماكن"
                                empty -> "لا توجد أماكن محمّلة لعرض حالتها"
                                else -> "أماكن تتوفر فيها الكهرباء أو الإنترنت حسب تقارير حديثة"
                            },
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 14.sp,
                                lineHeight = 21.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = content.copy(alpha = 0.94f),
                        )
                        if (!empty) {
                            Spacer(Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                FreshnessMeter(
                                    fresh = summary.freshCount,
                                    total = summary.loadedCount,
                                    trackColor = Color.White.copy(alpha = 0.22f),
                                    fillColor = accent,
                                    modifier = Modifier
                                        .width(60.dp)
                                        .height(6.dp),
                                )
                                Spacer(Modifier.width(Spacing.xs))
                                Text(
                                    text = "${summary.freshCount} من ${summary.loadedCount} بتقارير حديثة",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = content.copy(alpha = 0.84f),
                                )
                            }
                        }
                    }
                }

                if (!empty) {
                    Spacer(Modifier.height(Spacing.md))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(Color.White.copy(alpha = 0.20f)),
                    )
                    Spacer(Modifier.height(Spacing.sm))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        HeroMetric(
                            label = "الكهرباء",
                            value = placesCountText(summary.electricityAvailableCount),
                            active = summary.electricityAvailableCount > 0,
                            contentColor = content,
                            accent = accent,
                            activeAccent = Color(0xFFFFD28A),
                            modifier = Modifier.weight(1f),
                        )
                        HeroDivider(Color.White.copy(alpha = 0.22f))
                        HeroMetric(
                            label = "الإنترنت",
                            value = placesCountText(summary.internetAvailableCount),
                            active = summary.internetAvailableCount > 0,
                            contentColor = content,
                            accent = accent,
                            activeAccent = Color(0xFFA8D5F5),
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = Spacing.sm),
                        )
                        HeroDivider(Color.White.copy(alpha = 0.22f))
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
private fun HeroDivider(color: Color) {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(32.dp)
            .background(color),
    )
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
                color = contentColor.copy(alpha = 0.84f),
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

@OptIn(ExperimentalLayoutApi::class)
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
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f),
        ),
    ) {
        Column(modifier = Modifier.padding(Spacing.sm)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = place.category.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.weight(1f))
                FreshnessStamp(
                    reportedAt = place.liveStatus.reportedAt,
                    stale = stale,
                )
                Spacer(Modifier.width(2.dp))
                IconButton(
                    onClick = onFavoriteClick,
                    modifier = Modifier.size(36.dp),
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
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Row(verticalAlignment = Alignment.Top) {
                PlaceArtwork(
                    place = place,
                    modifier = Modifier.size(76.dp),
                )
                Spacer(Modifier.width(Spacing.sm))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = place.name,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 17.sp,
                            lineHeight = 24.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(1.dp))
                    Text(
                        text = place.locationLabel,
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Spacer(Modifier.height(7.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
                    ) {
                        StatusPill(
                            label = servicePillLabel(
                                Service.ELECTRICITY,
                                place.liveStatus.electricity,
                                stale,
                            ),
                            value = place.liveStatus.electricity,
                            stale = stale,
                            service = Service.ELECTRICITY,
                        )
                        StatusPill(
                            label = servicePillLabel(
                                Service.INTERNET,
                                place.liveStatus.internet,
                                stale,
                            ),
                            value = place.liveStatus.internet,
                            stale = stale,
                            service = Service.INTERNET,
                        )
                    }

                    Spacer(Modifier.height(7.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        NeutralPill(text = seatsText(place.liveStatus.availableSeats))
                        Spacer(Modifier.width(7.dp))
                        RatingSummary(
                            average = place.rating.average,
                            count = place.rating.count,
                        )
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
private fun HomeContributeCard(
    onContribute: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.18f),
        ),
    ) {
        Row(
            modifier = Modifier.padding(Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(
                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f),
                        CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                )
            }
            Spacer(Modifier.width(Spacing.sm))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "تعرف مكاناً غير موجود؟",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                Text(
                    text = "اقترحه وسيراجعه فريق وِصال قبل النشر.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.82f),
                )
            }
            Spacer(Modifier.width(Spacing.xs))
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
