package ps.wisal.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ps.wisal.app.core.model.Place
import ps.wisal.app.core.model.REVIEW_COMMENT_MAX_LENGTH
import ps.wisal.app.core.model.REVIEW_SUGGESTIONS
import ps.wisal.app.core.model.Review
import ps.wisal.app.core.model.ReviewDraft
import ps.wisal.app.core.model.STATUS_NOTE_MAX_LENGTH
import ps.wisal.app.core.model.Service
import ps.wisal.app.core.model.StatusHistoryEntry
import ps.wisal.app.core.model.StatusValue
import ps.wisal.app.core.model.toggleReviewSuggestion
import ps.wisal.app.core.util.confirmationText
import ps.wisal.app.core.util.relativeTimeAr
import ps.wisal.app.core.util.ratingCountText
import ps.wisal.app.core.util.seatsText
import ps.wisal.app.ui.CachedDataBanner
import ps.wisal.app.ui.PendingReviewNotice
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
import ps.wisal.app.ui.components.ServiceIcon
import ps.wisal.app.ui.components.ServiceStatusTile
import ps.wisal.app.ui.components.StatusPill
import ps.wisal.app.ui.components.WisalDivider
import ps.wisal.app.ui.theme.Spacing
import ps.wisal.app.ui.theme.StatusTone
import ps.wisal.app.ui.theme.serviceStatusValueLabel
import ps.wisal.app.ui.theme.statusToneColor
import ps.wisal.app.ui.theme.statusToneFor

@Composable
fun DetailScreen(
    state: WisalUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onConfirmStatus: () -> Unit,
    onSubmitStatus: (StatusValue, StatusValue, Int?, String?) -> Unit,
    onSubmitReview: (ReviewDraft) -> Unit,
    onUpdateReview: (String, ReviewDraft) -> Unit,
    onDeleteReview: (String) -> Unit,
    onReportPlace: (String?) -> Unit,
    onDismissCachedBanner: () -> Unit,
) {
    val place = state.selectedPlace
    val myReview = state.reviews.firstOrNull { review ->
        val ownerId = state.session?.id
        review.authorId != null && ownerId != null && review.authorId == ownerId
    }
    var showStatusSheet by remember { mutableStateOf(false) }
    var showReviewSheet by remember { mutableStateOf(false) }
    var editingReview by remember { mutableStateOf<Review?>(null) }
    var reviewToDelete by remember { mutableStateOf<Review?>(null) }
    var showReportSheet by remember { mutableStateOf(false) }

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
                    pendingReviewCount = state.pendingReviewByPlace[place.id] ?: 0,
                    myReview = myReview,
                    onRetry = onRetry,
                    onConfirmStatus = onConfirmStatus,
                    onOpenStatusSheet = { showStatusSheet = true },
                    onOpenReviewSheet = { showReviewSheet = true },
                    onEditReview = { review -> editingReview = review },
                    onDeleteReview = { review -> reviewToDelete = review },
                    onOpenReport = { showReportSheet = true },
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
                        place = place,
                        submitting = state.submitting,
                        onDismiss = { showReviewSheet = false },
                        onSubmit = { review ->
                            showReviewSheet = false
                            onSubmitReview(review)
                        },
                    )
                }

                editingReview?.let { review ->
                    ReviewSheet(
                        place = place,
                        submitting = state.submitting,
                        initial = review,
                        onDismiss = { editingReview = null },
                        onSubmit = { draft ->
                            editingReview = null
                            onUpdateReview(review.id, draft)
                        },
                    )
                }

                reviewToDelete?.let { review ->
                    AlertDialog(
                        onDismissRequest = { reviewToDelete = null },
                        title = { Text("حذف التقييم") },
                        text = { Text("سيُحذف تقييمك لهذا المكان نهائياً. هل تريد المتابعة؟") },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    reviewToDelete = null
                                    onDeleteReview(review.id)
                                },
                            ) {
                                Text(
                                    text = "حذف",
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { reviewToDelete = null }) {
                                Text("إلغاء")
                            }
                        },
                    )
                }

                if (showReportSheet) {
                    ReportSheet(
                        place = place,
                        submitting = state.submitting,
                        onDismiss = { showReportSheet = false },
                        onSubmit = { details ->
                            showReportSheet = false
                            onReportPlace(details)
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
    pendingReviewCount: Int,
    myReview: Review?,
    onRetry: () -> Unit,
    onConfirmStatus: () -> Unit,
    onOpenStatusSheet: () -> Unit,
    onOpenReviewSheet: () -> Unit,
    onEditReview: (Review) -> Unit,
    onDeleteReview: (Review) -> Unit,
    onOpenReport: () -> Unit,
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
                // The favorite button is measured first and the rating takes
                // the remaining width, so large font scales cannot squeeze the
                // short "احفظ" label into a broken two-line pill.
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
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
                    }
                    Spacer(Modifier.width(8.dp))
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
                            maxLines = 1,
                            softWrap = false,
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

        if (state.statusHistory.isNotEmpty()) {
            item {
                StatusHistoryCard(
                    entries = state.statusHistory.take(6),
                    modifier = Modifier.padding(horizontal = Spacing.screenHorizontal),
                )
            }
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
                    text = "الخدمات المتوفرة",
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
                PendingReviewNotice.badge(pendingReviewCount)?.let { badge ->
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Text(
                            text = badge,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                }
                TextButton(onClick = onOpenReviewSheet) {
                    Text(if (myReview != null) "عدّل تقييمك" else "أضف تقييماً")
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
                val isMine = review.authorId != null && review.authorId == state.session?.id
                ReviewCard(
                    review = review,
                    isMine = isMine,
                    onEdit = if (isMine) ({ onEditReview(review) }) else null,
                    onDelete = if (isMine) ({ onDeleteReview(review) }) else null,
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

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.screenHorizontal),
                horizontalArrangement = Arrangement.Center,
            ) {
                TextButton(onClick = onOpenReport) {
                    Text(
                        text = "الإبلاغ عن معلومات غير دقيقة",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusHistoryCard(
    entries: List<StatusHistoryEntry>,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "سجل تحديثات الحالة",
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "آخر ما أبلغ به المجتمع عن هذا المكان",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            entries.forEach { entry ->
                Spacer(Modifier.height(10.dp))
                WisalDivider()
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.Top) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = relativeTimeAr(entry.reportedAt),
                                style = MaterialTheme.typography.labelLarge,
                            )
                            if (entry.isConfirmation) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                ) {
                                    Text(
                                        text = "تأكيد",
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                            }
                            if (entry.isExpired) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                ) {
                                    Text(
                                        text = "منتهي",
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = listOfNotNull(
                                "كهرباء: ${entry.electricity.label}",
                                "إنترنت: ${entry.internet.label}",
                                entry.availableSeats?.let { seatsText(it) },
                            ).joinToString(" · ")
                                .replace("كهرباء: غير معروف", "كهرباء: غير معروف"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (!entry.note.isNullOrBlank()) {
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = entry.note,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        entry.reporterName?.let { name ->
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "بواسطة $name",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReportSheet(
    place: Place,
    submitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (String?) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var details by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "الإبلاغ عن المكان",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "إغلاق",
                    )
                }
            }
            Text(
                text = "${place.name} · ${place.category.label}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "أبلغ إذا كانت المعلومات غير دقيقة أو المكان مغلق أو تغيّر. يراجع الفريق البلاغ قبل أي إجراء.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = details,
                onValueChange = { details = it.take(300) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("ماذا حدث؟ (اختياري)") },
                placeholder = { Text("مثلاً: المكان أغلق أبوابه هذا الأسبوع") },
                supportingText = {
                    Text(
                        text = "${details.length}/300",
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.End,
                    )
                },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
            )
            Button(
                onClick = { onSubmit(details.takeIf { it.isNotBlank() }) },
                enabled = !submitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
            ) {
                if (submitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Text("إرسال البلاغ")
                }
            }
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
                        text = "الحالة الحالية (تحديث مجتمعي)",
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
                    StatusPill(
                        label = "تحتاج تحديثاً",
                        value = StatusValue.UNKNOWN,
                        tone = StatusTone.AMBER,
                    )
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
                    tint = statusToneColor(StatusTone.GREEN).copy(alpha = 0.75f),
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
                    tone = if (stale) StatusTone.AMBER else StatusTone.GREEN,
                )
            }

            Spacer(Modifier.height(14.dp))
            Button(
                onClick = onOpenStatusSheet,
                enabled = !submitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text("الإبلاغ عن الحالة")
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = onConfirmStatus,
                enabled = !submitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp),
                shape = RoundedCornerShape(14.dp),
            ) {
                if (submitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("أؤكد أن الحالة كما هي")
                }
            }
        }
    }
}

@Composable
private fun ServiceChip(service: Service, available: Boolean) {
    val color = if (available) {
        statusToneColor(statusToneFor(service, StatusValue.AVAILABLE))
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
    }
    Surface(
        shape = CircleShape,
        color = if (available) color.copy(alpha = 0.11f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(
            width = 1.dp,
            color = if (available) color.copy(alpha = 0.26f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ServiceIcon(
                service = service,
                tint = color,
                modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = if (available) service.label else "${service.label} · غير متوفر",
                style = MaterialTheme.typography.labelMedium,
                color = color,
            )
        }
    }
}

private data class ReviewScoreTagData(
    val label: String,
    val score: Int,
    val tone: StatusTone,
    val service: Service?,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReviewCard(
    review: Review,
    isMine: Boolean = false,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val scoreTags = listOfNotNull(
        review.internetSpeed?.let {
            ReviewScoreTagData("إنترنت", it, StatusTone.BLUE, Service.INTERNET)
        },
        review.electricityReliability?.let {
            ReviewScoreTagData("كهرباء", it, StatusTone.AMBER, Service.ELECTRICITY)
        },
        review.quietness?.let {
            ReviewScoreTagData("هدوء", it, StatusTone.GREEN, null)
        },
    )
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
            if (scoreTags.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    scoreTags.forEach { tag ->
                        ReviewScoreTag(tag)
                    }
                }
            }
            if (isMine && (onEdit != null || onDelete != null)) {
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "تقييمك",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                    )
                    if (onEdit != null) {
                        TextButton(onClick = onEdit) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(Modifier.width(3.dp))
                            Text("تعديل", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    if (onDelete != null) {
                        TextButton(onClick = onDelete) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.error,
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = "حذف",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReviewScoreTag(tag: ReviewScoreTagData) {
    val color = statusToneColor(tag.tone)
    Surface(
        shape = CircleShape,
        color = color.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.24f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (tag.service != null) {
                ServiceIcon(
                    service = tag.service,
                    tint = color,
                    modifier = Modifier.size(12.dp),
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(12.dp),
                )
            }
            Spacer(Modifier.width(4.dp))
            Text(
                text = "${tag.label} ${tag.score}/5",
                style = MaterialTheme.typography.labelSmall,
                color = color,
            )
        }
    }
}

private const val SEATS_PRESET_FULL = 0
private const val SEATS_PRESET_LIMITED = 2
private const val SEATS_PRESET_PLENTY = 8
private const val SEATS_MAX = 99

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
        mutableStateOf(place.liveStatus.availableSeats?.coerceIn(0, SEATS_MAX))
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "الإبلاغ عن حالة المكان",
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Text(
                        text = "${place.name} · ${place.category.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "إغلاق",
                    )
                }
            }
            Text(
                text = "شارك ما تراه الآن. الحالة مجتمعية وقد تتغير، وتحديثك يساعد غيرك قبل التوجه.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            StatusChoiceSelector(
                title = "الكهرباء",
                service = Service.ELECTRICITY,
                selected = electricity,
                onSelect = { electricity = it },
            )
            StatusChoiceSelector(
                title = "الإنترنت",
                service = Service.INTERNET,
                selected = internet,
                onSelect = { internet = it },
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "المقاعد المتاحة (اختياري)",
                    style = MaterialTheme.typography.titleSmall,
                )
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedButton(
                            onClick = { seats = ((seats ?: 1) - 1).coerceAtLeast(0) },
                            enabled = seats != null && seats!! > 0,
                            modifier = Modifier.size(44.dp),
                            shape = CircleShape,
                            contentPadding = PaddingValues(0.dp),
                        ) {
                            Text("−", style = MaterialTheme.typography.titleLarge)
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            val seatCount = seats
                            Text(
                                text = when (seatCount) {
                                    null -> "غير محدد"
                                    else -> seatsText(seatCount)
                                },
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = when (seatCount) {
                                    null -> "اضغط + لإضافة عدد"
                                    in 0..0 -> "ممتلئ"
                                    in 1..3 -> "محدود"
                                    else -> "شاغر"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        OutlinedButton(
                            onClick = { seats = ((seats ?: 0) + 1).coerceAtMost(SEATS_MAX) },
                            enabled = seats == null || seats!! < SEATS_MAX,
                            modifier = Modifier.size(44.dp),
                            shape = CircleShape,
                            contentPadding = PaddingValues(0.dp),
                        ) {
                            Text("+", style = MaterialTheme.typography.titleLarge)
                        }
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SeatsPresetChip("شاغر", SEATS_PRESET_PLENTY, seats, onSelect = { seats = it })
                    SeatsPresetChip("محدود", SEATS_PRESET_LIMITED, seats, onSelect = { seats = it })
                    SeatsPresetChip("ممتلئ", SEATS_PRESET_FULL, seats, onSelect = { seats = it })
                    if (seats != null) {
                        TextButton(onClick = { seats = null }) {
                            Text("مسح", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(STATUS_NOTE_MAX_LENGTH) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("ملاحظة إضافية (اختياري)") },
                placeholder = { Text("مثلاً: المولد يعمل والمقاعد قليلة") },
                supportingText = {
                    Text(
                        text = "${note.length}/$STATUS_NOTE_MAX_LENGTH",
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.End,
                    )
                },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
            )

            Button(
                onClick = {
                    onSubmit(
                        electricity,
                        internet,
                        seats,
                        note.takeIf { it.isNotBlank() },
                    )
                },
                enabled = !submitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
            ) {
                if (submitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(Modifier.width(7.dp))
                    Text("إرسال التحديث")
                }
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

@Composable
private fun SeatsPresetChip(
    label: String,
    preset: Int,
    selected: Int?,
    onSelect: (Int) -> Unit,
) {
    val active = selected == preset
    Surface(
        onClick = { onSelect(preset) },
        shape = CircleShape,
        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelMedium,
            color = if (active) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
}

@Composable
private fun StatusChoiceSelector(
    title: String,
    service: Service,
    selected: StatusValue,
    onSelect: (StatusValue) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = title, style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatusValue.entries.forEach { value ->
                val color = statusToneColor(statusToneFor(service, value))
                val active = selected == value
                Surface(
                    onClick = { onSelect(value) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    color = if (active) {
                        color.copy(alpha = 0.16f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    border = BorderStroke(
                        width = if (active) 1.5.dp else 1.dp,
                        color = if (active) {
                            color.copy(alpha = 0.7f)
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                    ),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        ServiceIcon(
                            service = service,
                            tint = if (active) color else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = serviceStatusValueLabel(service, value),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) color else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                        Box(
                            modifier = Modifier.size(13.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (active) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = "محدد",
                                    tint = color,
                                    modifier = Modifier.size(13.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ReviewSheet(
    place: Place,
    submitting: Boolean,
    initial: Review? = null,
    onDismiss: () -> Unit,
    onSubmit: (ReviewDraft) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var rating by remember { mutableStateOf(initial?.rating?.coerceIn(1, 5) ?: 5) }
    var internetSpeed by remember { mutableStateOf(initial?.internetSpeed?.coerceIn(1, 5) ?: 5) }
    var quietness by remember { mutableStateOf(initial?.quietness?.coerceIn(1, 5) ?: 5) }
    var electricityReliability by remember {
        mutableStateOf(initial?.electricityReliability?.coerceIn(1, 5) ?: 5)
    }
    var comment by remember { mutableStateOf(initial?.comment.orEmpty()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (initial == null) "إضافة التقييم" else "تعديل التقييم",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "إغلاق",
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PlaceArtwork(place = place, modifier = Modifier.size(56.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = place.name,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = place.locationLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(2.dp))
                        RatingSummary(
                            average = place.rating.average,
                            count = place.rating.count,
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ReviewScoreRow(
                        label = "التقييم العام للمكان",
                        value = rating,
                        onChange = { rating = it },
                        emphasized = true,
                    )
                    WisalDivider()
                    Text(
                        text = "تقييم الخدمات",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    ReviewScoreRow(
                        label = "جودة وسرعة الإنترنت",
                        value = internetSpeed,
                        onChange = { internetSpeed = it },
                    )
                    ReviewScoreRow(
                        label = "استقرار الكهرباء",
                        value = electricityReliability,
                        onChange = { electricityReliability = it },
                    )
                    ReviewScoreRow(
                        label = "الهدوء وملاءمة العمل والدراسة",
                        value = quietness,
                        onChange = { quietness = it },
                    )
                }
            }

            OutlinedTextField(
                value = comment,
                onValueChange = { comment = it.take(REVIEW_COMMENT_MAX_LENGTH) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("ملاحظتك وتجربتك في المكان (اختياري)") },
                placeholder = {
                    Text("شارك تجربتك: حالة الكهرباء والإنترنت، مدى الهدوء، ونصائحك للزوار…")
                },
                supportingText = {
                    Text(
                        text = "${comment.length}/$REVIEW_COMMENT_MAX_LENGTH",
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.End,
                    )
                },
                minLines = 3,
                maxLines = 5,
                shape = RoundedCornerShape(14.dp),
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                REVIEW_SUGGESTIONS.forEach { suggestion ->
                    val selected = comment.contains(suggestion)
                    Surface(
                        onClick = {
                            comment = toggleReviewSuggestion(comment, suggestion)
                        },
                        shape = CircleShape,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            1.dp,
                            if (selected) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                        ),
                    ) {
                        Text(
                            text = suggestion,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }
            }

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
                if (submitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(if (initial == null) "إرسال التقييم" else "حفظ التعديل")
                }
            }
        }
    }
}

private fun reviewRatingWord(rating: Int): String = when (rating) {
    1 -> "سيئ"
    2 -> "ضعيف"
    3 -> "مقبول"
    4 -> "جيد جداً"
    else -> "ممتاز"
}

@Composable
private fun ReviewScoreRow(
    label: String,
    value: Int,
    onChange: (Int) -> Unit,
    emphasized: Boolean = false,
) {
    val starColor = Color(0xFFD99A2B)
    val emptyColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.22f)
    if (emphasized) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Row(horizontalArrangement = Arrangement.Center) {
                repeat(5) { index ->
                    val score = index + 1
                    IconButton(
                        onClick = { onChange(score) },
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = "$label: $score من 5",
                            modifier = Modifier.size(32.dp),
                            tint = if (score <= value) starColor else emptyColor,
                        )
                    }
                }
            }
            Text(
                text = "${reviewRatingWord(value)} · $value/5",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            Row {
                repeat(5) { index ->
                    val score = index + 1
                    IconButton(
                        onClick = { onChange(score) },
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = "$label: $score من 5",
                            modifier = Modifier.size(22.dp),
                            tint = if (score <= value) starColor else emptyColor,
                        )
                    }
                }
            }
        }
    }
}
