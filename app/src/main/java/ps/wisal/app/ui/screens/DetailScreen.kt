package ps.wisal.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ps.wisal.app.core.model.Place
import ps.wisal.app.core.model.Review
import ps.wisal.app.core.model.ReviewDraft
import ps.wisal.app.core.model.Service
import ps.wisal.app.core.model.StatusValue
import ps.wisal.app.core.util.confirmationText
import ps.wisal.app.core.util.relativeTimeAr
import ps.wisal.app.core.util.ratingCountText
import ps.wisal.app.core.util.seatsText
import ps.wisal.app.ui.CachedDataBanner
import ps.wisal.app.ui.PendingStatusNotice
import ps.wisal.app.ui.WisalUiState
import ps.wisal.app.ui.components.ErrorCard
import ps.wisal.app.ui.components.FavoriteButton
import ps.wisal.app.ui.components.InfoBanner
import ps.wisal.app.ui.components.InfoRow
import ps.wisal.app.ui.components.PlaceArtwork
import ps.wisal.app.ui.components.RatingStars
import ps.wisal.app.ui.components.RatingSummary
import ps.wisal.app.ui.components.ScreenHeader
import ps.wisal.app.ui.components.SeatsTile
import ps.wisal.app.ui.components.ServiceStatusTile
import ps.wisal.app.ui.components.StatusPill
import ps.wisal.app.ui.components.WisalDivider
import ps.wisal.app.ui.theme.Spacing
import ps.wisal.app.ui.theme.statusColor

@Composable
fun DetailScreen(
    state: WisalUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onConfirmStatus: () -> Unit,
    onSubmitStatus: (StatusValue, StatusValue, Int?, String?) -> Unit,
    onSubmitReview: (ReviewDraft) -> Unit,
    onDismissCachedBanner: () -> Unit,
) {
    val place = state.selectedPlace
    var showStatusSheet by remember { mutableStateOf(false) }
    var showReviewSheet by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = place?.name?.take(28) ?: "تفاصيل المكان",
            subtitle = place?.category?.label,
            onBack = onBack,
            actions = {
                if (place != null) {
                    FavoriteButton(
                        isFavorite = place.isFavorite,
                        onClick = { onToggleFavorite(place.id) },
                    )
                }
            },
        )

        when {
            place == null && state.detailLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            place == null -> {
                Column(modifier = Modifier.padding(Spacing.screenHorizontal)) {
                    ErrorCard(
                        message = state.error ?: "تعذّر تحميل المكان.",
                        onRetry = onRetry,
                    )
                }
            }

            else -> {
                DetailContent(
                    state = state,
                    place = place,
                    pendingCount = state.pendingStatusByPlace[place.id] ?: 0,
                    onRetry = onRetry,
                    onConfirmStatus = onConfirmStatus,
                    onOpenStatusSheet = { showStatusSheet = true },
                    onOpenReviewSheet = { showReviewSheet = true },
                    onToggleFavorite = { onToggleFavorite(place.id) },
                    onDismissCachedBanner = onDismissCachedBanner,
                )

                if (showStatusSheet) {
                    StatusSheet(
                        place = place,
                        submitting = state.submitting,
                        onDismiss = { showStatusSheet = false },
                        onSubmit = { electricity, internet, seats, note ->
                            showStatusSheet = false
                            onSubmitStatus(electricity, internet, seats, note)
                        },
                    )
                }

                if (showReviewSheet) {
                    ReviewSheet(
                        submitting = state.submitting,
                        onDismiss = { showReviewSheet = false },
                        onSubmit = { review ->
                            showReviewSheet = false
                            onSubmitReview(review)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailContent(
    state: WisalUiState,
    place: Place,
    pendingCount: Int,
    onRetry: () -> Unit,
    onConfirmStatus: () -> Unit,
    onOpenStatusSheet: () -> Unit,
    onOpenReviewSheet: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDismissCachedBanner: () -> Unit,
) {
    val stale = place.liveStatus.isEffectivelyStale()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = Spacing.xxl),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        if (CachedDataBanner.forDetail(state)) {
            item {
                InfoBanner(
                    title = CachedDataBanner.TITLE,
                    message = CachedDataBanner.MESSAGE,
                    actionLabel = "إعادة المحاولة",
                    onAction = onRetry,
                    onDismiss = onDismissCachedBanner,
                    modifier = Modifier.padding(
                        start = Spacing.screenHorizontal,
                        end = Spacing.screenHorizontal,
                        top = Spacing.md,
                    ),
                )
            }
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.screenHorizontal),
            ) {
                PlaceArtwork(
                    place = place,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                )
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                ) {
                    Text(
                        text = place.category.label,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        item {
            Column(modifier = Modifier.padding(horizontal = Spacing.screenHorizontal)) {
                Text(
                    text = place.name,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = place.locationLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RatingSummary(
                        average = place.rating.average,
                        count = place.rating.count,
                    )
                    Spacer(Modifier.width(12.dp))
                    if (place.distanceLabel != null) {
                        Text(
                            text = "على بعد ${place.distanceLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    OutlinedButton(
                        onClick = onToggleFavorite,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    ) {
                        Icon(
                            imageVector = if (place.isFavorite) {
                                Icons.Filled.Favorite
                            } else {
                                Icons.Filled.FavoriteBorder
                            },
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                            tint = if (place.isFavorite) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (place.isFavorite) "محفوظ" else "احفظ",
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            }
        }

        item {
            LiveStatusCard(
                place = place,
                stale = stale,
                submitting = state.submitting,
                pendingCount = pendingCount,
                onConfirmStatus = onConfirmStatus,
                onOpenStatusSheet = onOpenStatusSheet,
            )
        }

        if (state.error != null) {
            item {
                ErrorCard(
                    message = state.error,
                    modifier = Modifier.padding(horizontal = Spacing.screenHorizontal),
                    onRetry = onRetry,
                )
            }
        }

        item {
            Column(modifier = Modifier.padding(horizontal = Spacing.screenHorizontal)) {
                Text(
                    text = "الخدمات",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(Service.entries) { service ->
                        ServiceChip(
                            service = service,
                            available = place.services.has(service),
                        )
                    }
                }
            }
        }

        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.screenHorizontal),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                    InfoRow(
                        icon = Icons.Filled.LocationOn,
                        title = place.area,
                        subtitle = listOfNotNull(
                            place.landmark,
                            place.details,
                        ).joinToString(" · ").ifBlank { "لا توجد تفاصيل إضافية" },
                    )
                    WisalDivider()
                    InfoRow(
                        icon = Icons.Filled.Info,
                        title = "ملاحظة عن البيانات",
                        subtitle = place.disclaimer ?: DEFAULT_DISCLAIMER,
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.screenHorizontal),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "تقييمات الزوار",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = ratingCountText(place.rating.count),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(onClick = onOpenReviewSheet) {
                    Text("أضف تقييماً")
                }
            }
        }

        if (state.reviews.isEmpty()) {
            item {
                Text(
                    text = "لا توجد تقييمات بعد. كن أول من يشارك تجربته.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = Spacing.screenHorizontal),
                )
            }
        } else {
            items(state.reviews, key = { it.id }) { review ->
                ReviewCard(
                    review = review,
                    modifier = Modifier.padding(horizontal = Spacing.screenHorizontal),
                )
            }
        }

        item {
            InfoBanner(
                title = "تذكير",
                message = "لا تعتمد على الحالة وحدها في قرار عاجل؛ الظروف تتغير بسرعة. شارك تحديثك لمساعدة غيرك.",
                icon = Icons.Filled.Info,
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = Spacing.screenHorizontal),
            )
        }
    }
}

private const val DEFAULT_DISCLAIMER =
    "بيانات الحالة مجتمعية وإرشادية وقد تتغير، ولا تمثل ضماناً لتوفر الخدمة."

@Composable
private fun LiveStatusCard(
    place: Place,
    stale: Boolean,
    submitting: Boolean,
    pendingCount: Int,
    onConfirmStatus: () -> Unit,
    onOpenStatusSheet: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.screenHorizontal),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "الحالة الآن",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = "آخر تحديث ${relativeTimeAr(place.liveStatus.reportedAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                val pendingBadge = PendingStatusNotice.badge(pendingCount)
                if (pendingBadge != null) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Text(
                            text = pendingBadge,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                }
                if (stale) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.errorContainer,
                    ) {
                        Text(
                            text = "تحتاج تحديثاً",
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ServiceStatusTile(
                    service = Service.ELECTRICITY,
                    value = place.liveStatus.electricity,
                    stale = stale,
                    modifier = Modifier.weight(1f),
                )
                ServiceStatusTile(
                    service = Service.INTERNET,
                    value = place.liveStatus.internet,
                    stale = stale,
                    modifier = Modifier.weight(1f),
                )
                SeatsTile(
                    seats = place.liveStatus.availableSeats,
                    stale = stale,
                    modifier = Modifier.weight(1f),
                )
            }

            if (place.liveStatus.hasConflict) {
                Spacer(Modifier.height(10.dp))
                InfoBanner(
                    title = "تحديثات متعارضة",
                    message = "وصلت تقارير مختلفة عن هذا المكان. تحقق قبل الاعتماد عليه.",
                    icon = Icons.Filled.Warning,
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                )
            }

            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                    tint = statusColor(StatusValue.AVAILABLE, stale = false).copy(alpha = 0.7f),
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "${confirmationText(place.liveStatus.confirmations)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.weight(1f))
                StatusPill(
                    label = if (stale) "بيانات قديمة" else "بيانات حديثة",
                    value = if (stale) StatusValue.UNKNOWN else StatusValue.AVAILABLE,
                    stale = false,
                )
            }

            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onConfirmStatus,
                    enabled = !submitting,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    if (submitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("أؤكد الحالة")
                    }
                }
                OutlinedButton(
                    onClick = onOpenStatusSheet,
                    enabled = !submitting,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text("حدّث الحالة")
                }
            }
        }
    }
}

@Composable
private fun ServiceChip(service: Service, available: Boolean) {
    val container = if (available) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    }
    val content = if (available) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
    }
    Surface(
        shape = CircleShape,
        color = container,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (available) Icons.Filled.Check else Icons.Filled.Info,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = content,
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = service.label,
                style = MaterialTheme.typography.labelMedium,
                color = content,
            )
        }
    }
}

@Composable
private fun ReviewCard(
    review: Review,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(
                            MaterialTheme.colorScheme.primaryContainer,
                            CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = review.authorName.trim().firstOrNull()?.toString() ?: "و",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                Spacer(Modifier.width(9.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = review.authorName,
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Text(
                        text = relativeTimeAr(review.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                RatingStars(rating = review.rating.toDouble())
            }
            if (!review.comment.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = review.comment,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun StatusSheet(
    place: Place,
    submitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (StatusValue, StatusValue, Int?, String?) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var electricity by remember { mutableStateOf(place.liveStatus.electricity) }
    var internet by remember { mutableStateOf(place.liveStatus.internet) }
    var seats by remember {
        mutableStateOf(place.liveStatus.availableSeats?.toString().orEmpty())
    }
    var note by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = "تحديث حالة المكان",
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                text = "شارك ما تراه الآن. سينشر التحديث بعد المراجعة أو فوراً حسب إعدادات المنصة.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            StatusSelector(
                title = "الكهرباء",
                selected = electricity,
                onSelect = { electricity = it },
            )
            StatusSelector(
                title = "الإنترنت",
                selected = internet,
                onSelect = { internet = it },
            )

            OutlinedTextField(
                value = seats,
                onValueChange = { value -> seats = value.filter(Char::isDigit).take(3) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("عدد المقاعد المتاحة (اختياري)") },
                supportingText = { seatsText(seats.toIntOrNull()) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
            )

            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(280) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("ملاحظة (اختياري)") },
                placeholder = { Text("مثلاً: الإنترنت ضعيف في الطابق الثاني") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
            )

            Button(
                onClick = {
                    onSubmit(
                        electricity,
                        internet,
                        seats.toIntOrNull(),
                        note.takeIf { it.isNotBlank() },
                    )
                },
                enabled = !submitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
            ) {
                Text("إرسال التحديث")
            }
            Text(
                text = "لا ترسل معلومات شخصية في الملاحظة.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StatusSelector(
    title: String,
    selected: StatusValue,
    onSelect: (StatusValue) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatusValue.entries.forEach { value ->
                FilterChip(
                    selected = selected == value,
                    onClick = { onSelect(value) },
                    label = {
                        Text(
                            text = value.label,
                            style = MaterialTheme.typography.labelMedium,
                        )
                    },
                    shape = CircleShape,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReviewSheet(
    submitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (ReviewDraft) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var rating by remember { mutableStateOf(5) }
    var internetSpeed by remember { mutableStateOf(5) }
    var quietness by remember { mutableStateOf(5) }
    var electricityReliability by remember { mutableStateOf(5) }
    var comment by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "أضف تقييمك",
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                text = "كيف كانت تجربتك في هذا المكان؟",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            ReviewScoreRow(
                label = "التقييم العام",
                value = rating,
                onChange = { rating = it },
                emphasized = true,
            )
            Text(
                text = "قيّم كل جانب على حدة:",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            ReviewScoreRow(
                label = "سرعة الإنترنت",
                value = internetSpeed,
                onChange = { internetSpeed = it },
            )
            ReviewScoreRow(
                label = "الهدوء",
                value = quietness,
                onChange = { quietness = it },
            )
            ReviewScoreRow(
                label = "استقرار الكهرباء",
                value = electricityReliability,
                onChange = { electricityReliability = it },
            )

            OutlinedTextField(
                value = comment,
                onValueChange = { comment = it.take(280) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("تعليق (اختياري)") },
                placeholder = { Text("ما الذي أعجبك أو لم يعجبك؟") },
                minLines = 3,
                maxLines = 5,
                shape = RoundedCornerShape(14.dp),
            )

            Button(
                onClick = {
                    onSubmit(
                        ReviewDraft(
                            rating = rating,
                            internetSpeed = internetSpeed,
                            quietness = quietness,
                            electricityReliability = electricityReliability,
                            comment = comment.takeIf { it.isNotBlank() },
                        ),
                    )
                },
                enabled = !submitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
            ) {
                Text("نشر التقييم")
            }
        }
    }
}

@Composable
private fun ReviewScoreRow(
    label: String,
    value: Int,
    onChange: (Int) -> Unit,
    emphasized: Boolean = false,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = if (emphasized) {
                MaterialTheme.typography.titleSmall
            } else {
                MaterialTheme.typography.labelLarge
            },
            color = MaterialTheme.colorScheme.onSurface,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = if (emphasized) Arrangement.Center else Arrangement.Start,
        ) {
            repeat(5) { index ->
                val score = index + 1
                IconButton(
                    onClick = { onChange(score) },
                    modifier = if (emphasized) Modifier else Modifier.size(40.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = "$label: $score من 5",
                        modifier = Modifier.size(if (emphasized) 34.dp else 26.dp),
                        tint = if (score <= value) {
                            Color(0xFFD99A2B)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)
                        },
                    )
                }
            }
        }
    }
}
