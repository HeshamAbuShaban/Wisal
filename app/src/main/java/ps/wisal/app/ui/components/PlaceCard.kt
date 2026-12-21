package ps.wisal.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import ps.wisal.app.core.model.Place
import ps.wisal.app.core.model.Service
import ps.wisal.app.core.model.StatusValue
import ps.wisal.app.core.util.relativeTimeAr
import ps.wisal.app.core.util.seatsText
import ps.wisal.app.ui.theme.Spacing
import ps.wisal.app.ui.theme.statusColor

@Composable
fun PlaceArtwork(
    place: Place,
    modifier: Modifier = Modifier,
) {
    val tint = Color(place.category.tint)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        tint.copy(alpha = 0.92f),
                        tint.copy(alpha = 0.66f),
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.78f),
                    ),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = Color.White.copy(alpha = 0.08f),
                radius = size.minDimension * 0.46f,
                center = Offset(size.width * 0.82f, size.height * 0.16f),
            )
            val stroke = size.minDimension * 0.055f
            repeat(3) { index ->
                val inset = size.minDimension * (0.16f + index * 0.13f)
                drawArc(
                    color = Color.White.copy(alpha = 0.10f),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(inset, size.height * 0.52f),
                    size = Size(size.width - inset * 2f, size.height * 0.6f),
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
            drawLine(
                color = Color.White.copy(alpha = 0.10f),
                start = Offset(0f, size.height * 0.88f),
                end = Offset(size.width, size.height * 0.88f),
                strokeWidth = stroke,
            )
        }
        Text(
            text = place.category.shortLabel,
            style = MaterialTheme.typography.headlineMedium,
            color = Color.White.copy(alpha = 0.92f),
            fontWeight = FontWeight.Bold,
        )

        if (!place.primaryPhoto.isNullOrBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(place.primaryPhoto)
                    .crossfade(true)
                    .build(),
                contentDescription = place.name,
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
fun PlaceCard(
    place: Place,
    onClick: () -> Unit,
    onFavoriteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val stale = place.liveStatus.isEffectivelyStale()
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("place-card")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f),
        ),
        shadowElevation = 0.dp,
    ) {
        Row(modifier = Modifier.padding(12.dp)) {
            PlaceArtwork(
                place = place,
                modifier = Modifier.size(88.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = place.category.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    if (place.isUnavailable) {
                        Spacer(Modifier.width(6.dp))
                        Surface(
                            shape = androidx.compose.foundation.shape.CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                        ) {
                            Text(
                                text = "لم يعد متاحاً",
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    if (!place.distanceLabel.isNullOrBlank()) {
                        Text(
                            text = place.distanceLabel.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    IconButton(
                        onClick = onFavoriteClick,
                        modifier = Modifier.size(34.dp),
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
                Text(
                    text = place.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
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
                Spacer(Modifier.height(7.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StatusPill(
                        label = servicePillLabel(Service.ELECTRICITY, place.liveStatus.electricity, stale),
                        value = place.liveStatus.electricity,
                        stale = stale,
                        service = Service.ELECTRICITY,
                    )
                    StatusPill(
                        label = servicePillLabel(Service.INTERNET, place.liveStatus.internet, stale),
                        value = place.liveStatus.internet,
                        stale = stale,
                        service = Service.INTERNET,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    NeutralPill(text = seatsText(place.liveStatus.availableSeats))
                    Spacer(Modifier.width(7.dp))
                    RatingSummary(
                        average = place.rating.average,
                        count = place.rating.count,
                    )
                }
                if (stale) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "آخر تحديث ${relativeTimeAr(place.liveStatus.reportedAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
fun CompactPlaceCard(
    place: Place,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val stale = place.liveStatus.isEffectivelyStale()
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PlaceArtwork(place = place, modifier = Modifier.size(56.dp))
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = place.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = place.locationLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    StatusPill(
                        label = servicePillLabel(Service.ELECTRICITY, place.liveStatus.electricity, stale),
                        value = place.liveStatus.electricity,
                        stale = stale,
                        service = Service.ELECTRICITY,
                    )
                    StatusPill(
                        label = servicePillLabel(Service.INTERNET, place.liveStatus.internet, stale),
                        value = place.liveStatus.internet,
                        stale = stale,
                        service = Service.INTERNET,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = "عرض",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

fun servicePillLabel(
    service: Service,
    value: StatusValue,
    stale: Boolean,
): String {
    val name = when (service) {
        Service.ELECTRICITY -> "كهرباء"
        Service.INTERNET -> "إنترنت"
        Service.CHARGING -> "شحن"
        Service.WORKSPACE -> "مساحة"
    }
    if (stale) return "$name قديم"
    return when (value) {
        StatusValue.AVAILABLE -> name
        StatusValue.UNAVAILABLE -> "بلا $name"
        StatusValue.UNKNOWN -> "$name؟"
    }
}
