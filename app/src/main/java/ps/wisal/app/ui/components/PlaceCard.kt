package ps.wisal.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import ps.wisal.app.core.model.Place
import ps.wisal.app.core.model.Service
import ps.wisal.app.core.model.StatusValue
import ps.wisal.app.core.util.relativeTimeAr
import ps.wisal.app.core.util.seatsText
import ps.wisal.app.ui.theme.StatusTone
import ps.wisal.app.ui.theme.statusToneColor
import ps.wisal.app.ui.theme.statusToneFor

/**
 * Flat category tile with the Wisal arc motif and the category letter. The
 * same motif as the Home cards, so a place looks the same in every list.
 */
@Composable
fun PlaceArtwork(
    place: Place,
    modifier: Modifier = Modifier,
) {
    val tint = Color(place.category.tint)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(tint),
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
            style = MaterialTheme.typography.headlineMedium,
            color = Color.White.copy(alpha = 0.95f),
            fontWeight = FontWeight.SemiBold,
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
fun PlaceCard(
    place: Place,
    onClick: () -> Unit,
    onFavoriteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val stale = place.liveStatus.isEffectivelyStale()
    val dark = isSystemInDarkTheme()
    val freshnessColor = statusToneColor(if (stale) StatusTone.AMBER else StatusTone.GREEN)
    val muted = MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("place-card")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = if (dark) 0.dp else 1.dp,
        border = if (dark) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
        } else {
            null
        },
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (place.isUnavailable) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Text(
                            text = "لم يعد متاحاً",
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                } else {
                    Text(
                        text = place.category.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Spacer(Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(freshnessColor),
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = if (stale) {
                        "آخر تحديث ${relativeTimeAr(place.liveStatus.reportedAt)}"
                    } else {
                        "محدّث ${relativeTimeAr(place.liveStatus.reportedAt)}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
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
                            muted
                        },
                        modifier = Modifier.size(19.dp),
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                PlaceArtwork(
                    place = place,
                    modifier = Modifier.size(84.dp),
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = place.name,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = place.locationLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.size(6.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ServiceStatusText(
                            service = Service.ELECTRICITY,
                            value = place.liveStatus.electricity,
                            stale = stale,
                        )
                        ServiceStatusText(
                            service = Service.INTERNET,
                            value = place.liveStatus.internet,
                            stale = stale,
                        )
                    }
                    Spacer(Modifier.size(6.dp))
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
                                color = muted,
                                modifier = Modifier.padding(horizontal = 6.dp),
                            )
                            Text(
                                text = seatsText(seats),
                                style = MaterialTheme.typography.labelSmall,
                                color = muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (!place.distanceLabel.isNullOrBlank()) {
                            Spacer(Modifier.weight(1f))
                            Text(
                                text = place.distanceLabel.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                color = muted,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CompactPlaceCard(
    place: Place,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val stale = place.liveStatus.isEffectivelyStale()
    val dark = isSystemInDarkTheme()
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = if (dark) 0.dp else 1.dp,
        border = if (dark) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
        } else {
            null
        },
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PlaceArtwork(place = place, modifier = Modifier.size(56.dp))
            Spacer(Modifier.width(12.dp))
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
                Spacer(Modifier.size(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ServiceStatusText(
                        service = Service.ELECTRICITY,
                        value = place.liveStatus.electricity,
                        stale = stale,
                    )
                    ServiceStatusText(
                        service = Service.INTERNET,
                        value = place.liveStatus.internet,
                        stale = stale,
                    )
                }
            }
            if (onClick != null) {
                Spacer(Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun ServiceStatusText(
    service: Service,
    value: StatusValue,
    stale: Boolean,
) {
    val color = statusToneColor(statusToneFor(service, value, stale))
    Row(verticalAlignment = Alignment.CenterVertically) {
        ServiceIcon(
            service = service,
            tint = color,
            modifier = Modifier.size(13.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = servicePillLabel(service, value, stale),
            style = MaterialTheme.typography.labelSmall,
            color = color,
        )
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
