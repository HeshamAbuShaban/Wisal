package ps.wisal.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.hypot
import ps.wisal.app.core.model.Place
import ps.wisal.app.core.util.placesCountText
import ps.wisal.app.core.util.relativeTimeAr
import ps.wisal.app.ui.WisalUiState
import ps.wisal.app.ui.components.CompactPlaceCard
import ps.wisal.app.ui.components.InfoBanner
import ps.wisal.app.ui.components.ScreenHeader
import ps.wisal.app.ui.theme.Spacing

private const val MIN_LON = 34.20
private const val MAX_LON = 34.57
private const val MIN_LAT = 31.22
private const val MAX_LAT = 31.60

@Composable
fun MapScreen(
    state: WisalUiState,
    onOpenPlace: (String) -> Unit,
) {
    val places = state.places.filter { it.hasCoordinates }
    var selectedId by remember(places) {
        mutableStateOf(places.firstOrNull()?.id)
    }
    val selected = places.firstOrNull { it.id == selectedId }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = "الخريطة",
            subtitle = "توزيع تقريبي للأماكن في قطاع غزة",
        )

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = Spacing.screenHorizontal),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            GazaMap(
                places = places,
                selectedId = selectedId,
                onSelect = { selectedId = it },
                onOpenPlace = onOpenPlace,
            )
        }

        if (selected != null) {
            Spacer(Modifier.height(8.dp))
            CompactPlaceCard(
                place = selected,
                onClick = { onOpenPlace(selected.id) },
                modifier = Modifier.padding(horizontal = Spacing.screenHorizontal),
            )
            Text(
                text = "آخر تحديث ${relativeTimeAr(selected.liveStatus.reportedAt)} · اضغط البطاقة للتفاصيل",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(
                    start = Spacing.screenHorizontal + 4.dp,
                    end = Spacing.screenHorizontal + 4.dp,
                    top = 4.dp,
                ),
            )
            Spacer(Modifier.height(8.dp))
        }

        InfoBanner(
            title = "خريطة تخطيطية",
            message = "التوزيع تقريبي فقط، وليس خريطة ملاحة أو تتبعاً مباشراً.",
            icon = Icons.Filled.LocationOn,
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(
                start = Spacing.screenHorizontal,
                end = Spacing.screenHorizontal,
                top = 4.dp,
                bottom = Spacing.md,
            ),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GazaMap(
    places: List<Place>,
    selectedId: String?,
    onSelect: (String) -> Unit,
    onOpenPlace: (String) -> Unit,
) {
    val landColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    val seaColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
    val coast = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
    val grid = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)

    var openCluster by remember { mutableStateOf<MapCluster?>(null) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val mapPadding = 18.dp
        val mapWidth = maxWidth - mapPadding * 2
        val mapHeight = maxHeight - mapPadding * 2

        val clusters = remember(places, mapWidth, mapHeight) {
            clusterPlaces(places, mapPadding, mapWidth, mapHeight)
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val pad = mapPadding.toPx()
            val width = size.width - pad * 2
            val height = size.height - pad * 2

            drawRect(
                color = seaColor,
                topLeft = Offset(pad, pad),
                size = Size(width, height),
            )

            for (step in 1..4) {
                val x = pad + width * step / 5f
                drawLine(
                    color = grid,
                    start = Offset(x, pad),
                    end = Offset(x, pad + height),
                    strokeWidth = 1f,
                )
                val y = pad + height * step / 5f
                drawLine(
                    color = grid,
                    start = Offset(pad, y),
                    end = Offset(pad + width, y),
                    strokeWidth = 1f,
                )
            }

            val land = Path().apply {
                moveTo(pad + width * 0.20f, pad)
                lineTo(pad + width * 0.92f, pad)
                lineTo(pad + width * 0.92f, pad + height)
                lineTo(pad + width * 0.32f, pad + height)
                cubicTo(
                    pad + width * 0.20f,
                    pad + height * 0.78f,
                    pad + width * 0.22f,
                    pad + height * 0.55f,
                    pad + width * 0.16f,
                    pad + height * 0.38f,
                )
                cubicTo(
                    pad + width * 0.12f,
                    pad + height * 0.24f,
                    pad + width * 0.24f,
                    pad + height * 0.12f,
                    pad + width * 0.20f,
                    pad,
                )
                close()
            }
            drawPath(path = land, color = landColor)

            val coastPath = Path().apply {
                moveTo(pad + width * 0.20f, pad)
                cubicTo(
                    pad + width * 0.24f,
                    pad + height * 0.12f,
                    pad + width * 0.12f,
                    pad + height * 0.24f,
                    pad + width * 0.16f,
                    pad + height * 0.38f,
                )
                cubicTo(
                    pad + width * 0.22f,
                    pad + height * 0.55f,
                    pad + width * 0.20f,
                    pad + height * 0.78f,
                    pad + width * 0.32f,
                    pad + height,
                )
            }
            drawPath(
                path = coastPath,
                color = coast,
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
            )

            val seaCenter = Offset(pad + width * 0.08f, pad + height * 0.5f)
            drawContext.canvas.nativeCanvas.apply {
                val paint = android.graphics.Paint().apply {
                    color = android.graphics.Color.argb(90, 47, 98, 140)
                    textSize = 11.sp.toPx()
                    isAntiAlias = true
                }
                save()
                rotate(-90f, seaCenter.x, seaCenter.y)
                drawText("البحر المتوسط", seaCenter.x - 42.sp.toPx() / 2f, seaCenter.y, paint)
                restore()
            }
        }

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(modifier = Modifier.fillMaxSize()) {
                clusters
                    .sortedBy { cluster -> cluster.places.any { it.id == selectedId } }
                    .forEach { cluster ->
                        val single = cluster.places.singleOrNull()
                        val isSelected = cluster.places.any { it.id == selectedId }
                        val bubbleSize = when {
                            single == null -> 38.dp
                            isSelected -> 38.dp
                            else -> 28.dp
                        }
                        val tint = single?.category?.tint?.let { Color(it) }
                            ?: MaterialTheme.colorScheme.primary

                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .absoluteOffset(
                                        x = cluster.x - bubbleSize / 2 - 7.dp,
                                        y = cluster.y - bubbleSize / 2 - 7.dp,
                                    )
                                    .size(bubbleSize + 14.dp)
                                    .clip(CircleShape)
                                    .background(tint.copy(alpha = 0.18f)),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .absoluteOffset(
                                    x = cluster.x - bubbleSize / 2,
                                    y = cluster.y - bubbleSize / 2,
                                )
                                .size(bubbleSize)
                                .clip(CircleShape)
                                .background(tint)
                                .clickable {
                                    if (single != null) {
                                        onSelect(single.id)
                                    } else {
                                        openCluster = cluster
                                    }
                                }
                                .semantics {
                                    contentDescription = if (single != null) {
                                        "مكان: ${single.name}"
                                    } else {
                                        "${cluster.places.size} أماكن متقاربة، اعرض القائمة"
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = single?.category?.shortLabel
                                    ?: cluster.places.size.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                            )
                        }
                    }
            }
        }

        Text(
            text = placesCountText(places.size),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(16.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f))
                .padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }

    val cluster = openCluster
    if (cluster != null) {
        ModalBottomSheet(
            onDismissRequest = { openCluster = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.screenHorizontal)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "أماكن متقاربة",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "${placesCountText(cluster.places.size)} في نطاق صغير. اختر مكاناً لعرض حالته.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(4.dp))
                cluster.places.forEach { place ->
                    CompactPlaceCard(
                        place = place,
                        onClick = {
                            onSelect(place.id)
                            openCluster = null
                        },
                    )
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

private data class MapCluster(
    val places: List<Place>,
    val x: Dp,
    val y: Dp,
)

private fun clusterPlaces(
    places: List<Place>,
    mapPadding: Dp,
    mapWidth: Dp,
    mapHeight: Dp,
): List<MapCluster> {
    val clusters = mutableListOf<MapCluster>()
    places.forEach { place ->
        val latitude = place.latitude ?: return@forEach
        val longitude = place.longitude ?: return@forEach
        val fx = ((longitude - MIN_LON) / (MAX_LON - MIN_LON)).toFloat().coerceIn(0.08f, 0.92f)
        val fy = (1f - ((latitude - MIN_LAT) / (MAX_LAT - MIN_LAT)).toFloat()).coerceIn(0.06f, 0.90f)
        val x = mapPadding + mapWidth * fx
        val y = mapPadding + mapHeight * fy

        val nearIndex = clusters.indexOfFirst { cluster ->
            hypot(
                (x - cluster.x).value.toDouble(),
                (y - cluster.y).value.toDouble(),
            ) < 34.0
        }
        if (nearIndex >= 0) {
            val existing = clusters[nearIndex]
            val total = existing.places.size + 1
            clusters[nearIndex] = existing.copy(
                places = existing.places + place,
                x = (existing.x * existing.places.size + x) / total,
                y = (existing.y * existing.places.size + y) / total,
            )
        } else {
            clusters += MapCluster(listOf(place), x, y)
        }
    }
    return clusters
}
