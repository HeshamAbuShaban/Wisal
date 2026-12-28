package ps.wisal.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point
import org.maplibre.geojson.Polygon
import ps.wisal.app.core.location.DeviceLocation
import ps.wisal.app.core.model.GazaArea
import ps.wisal.app.core.model.Place
import ps.wisal.app.core.util.AreaSuggestion
import ps.wisal.app.core.util.GeoPoint
import ps.wisal.app.core.util.LocationRules
import ps.wisal.app.core.util.NearbyPlace
import ps.wisal.app.ui.components.WisalSecondaryButton
import ps.wisal.app.ui.components.softCardBorder
import ps.wisal.app.ui.components.softCardShadow
import ps.wisal.app.ui.map.WisalMapData

private const val PICKER_STYLE_TIMEOUT_MS = 12_000L
private const val PICKER_SOURCE_PLACES = "wisal-picker-places"
private const val PICKER_LAYER_PLACES = "wisal-picker-places-dots"
private const val PICKER_SOURCE_RADIUS = "wisal-picker-radius"
private const val PICKER_LAYER_RADIUS_FILL = "wisal-picker-radius-fill"
private const val PICKER_LAYER_RADIUS_LINE = "wisal-picker-radius-line"
private const val PICKER_INITIAL_ZOOM = 15.0
private const val PICKER_MIN_ZOOM = 8.5
private const val PICKER_MAX_ZOOM = 18.0

/**
 * Full-screen location picker in the style of ride-hailing apps: the pin stays
 * in the middle while the map moves under it. A 100 m ring shows the duplicate
 * check radius, approved places appear as quiet dots, and the user can jump to
 * their current location or confirm the point.
 */
@Composable
fun LocationPickerDialog(
    initial: GeoPoint,
    areaName: String,
    areas: List<GazaArea>,
    places: List<Place>,
    onDismiss: () -> Unit,
    onConfirm: (GeoPoint, String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val controller = remember { PickerMapController() }
    var selected by remember { mutableStateOf(initial) }
    var chosenArea by remember { mutableStateOf(areaName) }
    var mapFailed by remember { mutableStateOf(false) }
    var retryToken by remember { mutableStateOf(0) }
    var locating by remember { mutableStateOf(false) }
    var locationNotice by remember { mutableStateOf<String?>(null) }
    var edgeHint by remember { mutableStateOf(false) }

    val areaCenter = remember(chosenArea, areas) { LocationRules.areaCenter(areas.firstOrNull { it.name == chosenArea }) }
    val inside = LocationRules.isInsideGaza(selected)
    val nearPlaces = remember(selected, places) { LocationRules.placesNear(selected, places) }
    val areaSuggestion = remember(selected, chosenArea, areas) {
        LocationRules.suggestArea(selected, chosenArea, areas)
    }

    // Dragging past the strip is allowed a short distance, then the camera
    // eases back to the nearest inside point and says why.
    LaunchedEffect(selected, mapFailed) {
        if (!inside) {
            edgeHint = true
            delay(900)
            val clamped = LocationRules.clampToGaza(selected)
            if (mapFailed || controller.map == null) {
                selected = clamped
            } else {
                controller.moveTo(clamped)
            }
        } else {
            edgeHint = false
        }
    }

    val applyCurrentLocation: () -> Unit = {
        scope.launch {
            locating = true
            locationNotice = null
            val location = DeviceLocation.current(context)
            locating = false
            if (location == null) {
                locationNotice = "تعذّر تحديد موقعك الآن. يمكنك تحريك الخريطة يدوياً."
            } else {
                val point = GeoPoint(location.latitude, location.longitude)
                if (!LocationRules.isInsideGaza(point)) {
                    locationNotice = "موقعك الحالي خارج قطاع غزة. اختر موقعاً داخل القطاع."
                } else if (mapFailed || controller.map == null) {
                    selected = point
                } else {
                    controller.moveTo(point, zoom = 16.5)
                }
            }
        }
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        val granted = result.values.any { it } || DeviceLocation.hasPermission(context)
        if (granted) {
            applyCurrentLocation()
        } else {
            locationNotice = "لم يُسمح بالوصول إلى الموقع. يمكنك تحريك الخريطة يدوياً."
        }
    }
    val requestLocation: () -> Unit = {
        if (DeviceLocation.hasPermission(context)) {
            applyCurrentLocation()
        } else {
            permissionLauncher.launch(DeviceLocation.permissions)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        ) {
            if (mapFailed) {
                LocationFallback(
                    areaName = chosenArea,
                    areaCenter = areaCenter,
                    locating = locating,
                    onUseAreaCenter = { selected = areaCenter },
                    onLocate = requestLocation,
                    onRetry = {
                        mapFailed = false
                        retryToken += 1
                    },
                )
            } else {
                key(retryToken) {
                    PickerMap(
                        initial = initial,
                        selected = selected,
                        places = places,
                        controller = controller,
                        onMove = { selected = it },
                        onLoadFailed = { mapFailed = true },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                PickerPinOverlay(modifier = Modifier.fillMaxSize())
                MapAttribution(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(top = 96.dp, end = 14.dp),
                )
            }

            PickerTopBar(
                onClose = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, top = 10.dp),
            )

            AnimatedVisibility(
                visible = edgeHint && !mapFailed,
                enter = fadeIn(tween(150)),
                exit = fadeOut(tween(150)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(start = 28.dp, end = 28.dp, top = 104.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Text(
                        text = "نطاق الخريطة هو قطاع غزة. نعيدك إلى أقرب نقطة داخله.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    )
                }
            }

            PickerBottomCard(
                selected = selected,
                inside = inside,
                areaName = chosenArea,
                areaSuggestion = areaSuggestion,
                nearest = nearPlaces.firstOrNull(),
                nearbyCount = nearPlaces.size,
                locating = locating,
                notice = locationNotice,
                onLocate = requestLocation,
                onSwitchArea = { area ->
                    chosenArea = area
                    locationNotice = null
                },
                onConfirm = { onConfirm(selected, chosenArea) },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
            )
        }
    }
}

private class PickerMapController {
    var map: MapLibreMap? = null

    fun moveTo(point: GeoPoint, zoom: Double? = null) {
        val map = map ?: return
        val update = if (zoom != null) {
            CameraUpdateFactory.newLatLngZoom(LatLng(point.latitude, point.longitude), zoom)
        } else {
            CameraUpdateFactory.newLatLng(LatLng(point.latitude, point.longitude))
        }
        runCatching { map.animateCamera(update, 500) }
    }
}

@Composable
private fun PickerTopBar(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dark = isSystemInDarkTheme()
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = if (dark) 0.dp else 3.dp,
        border = softCardBorder(),
    ) {
        Row(
            modifier = Modifier.padding(start = 8.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onClose,
                modifier = Modifier.size(44.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "إغلاق",
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
            Spacer(Modifier.width(6.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "حدد موقع المكان",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "حرّك الخريطة حتى يقع طرف الدبوس على المكان الصحيح",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** The fixed center pin; its tip sits exactly on the middle of the map. */
@Composable
private fun PickerPinOverlay(modifier: Modifier = Modifier) {
    val pinColor = MaterialTheme.colorScheme.primary
    val innerColor = MaterialTheme.colorScheme.onPrimary
    val accentColor = MaterialTheme.colorScheme.secondary
    val shadowColor = MaterialTheme.colorScheme.onSurface
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val px = 1.dp.toPx()

        // Soft shadow where the pin touches the map.
        drawOval(
            color = shadowColor.copy(alpha = 0.16f),
            topLeft = Offset(cx - 9 * px, cy - 3 * px),
            size = Size(18 * px, 7 * px),
        )
        val bodyRadius = 15 * px
        val bodyCenter = Offset(cx, cy - 33 * px)
        val tail = Path().apply {
            moveTo(cx - 9.5f * px, cy - 24 * px)
            lineTo(cx + 9.5f * px, cy - 24 * px)
            lineTo(cx, cy)
            close()
        }
        drawPath(path = tail, color = pinColor)
        drawCircle(color = pinColor, radius = bodyRadius, center = bodyCenter)
        drawCircle(color = innerColor, radius = 6.5f * px, center = bodyCenter)
        drawCircle(color = accentColor, radius = 2.8f * px, center = bodyCenter)
    }
}

@Composable
private fun PickerBottomCard(
    selected: GeoPoint,
    inside: Boolean,
    areaName: String,
    areaSuggestion: AreaSuggestion?,
    nearest: NearbyPlace?,
    nearbyCount: Int,
    locating: Boolean,
    notice: String?,
    onLocate: () -> Unit,
    onSwitchArea: (String) -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dark = isSystemInDarkTheme()
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = if (dark) 0.dp else 6.dp,
        border = softCardBorder(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (inside) "الموقع المختار" else "خارج نطاق غزة",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (inside) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error,
                    )
                    Spacer(Modifier.height(2.dp))
                    val line = buildString {
                        if (areaName.isNotBlank()) {
                            append(areaName)
                            append(" · ")
                        }
                        append(LocationRules.formatCoordinates(selected))
                    }
                    Text(
                        text = line,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (areaSuggestion != null) {
                AreaMismatchNotice(
                    chosenArea = areaName,
                    suggestion = areaSuggestion,
                    onSwitchArea = { onSwitchArea(areaSuggestion.suggestedArea) },
                )
            }

            if (nearest != null) {
                NearbyNotice(nearest = nearest, total = nearbyCount)
            }

            if (!inside) {
                Text(
                    text = "اختر نقطة داخل قطاع غزة لتأكيد الموقع.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                )
            } else if (areaSuggestion != null) {
                Text(
                    text = "الموقع ليس داخل $areaName. اعتمد منطقة ${areaSuggestion.suggestedArea} أو حرّك الدبوس داخل $areaName.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            notice?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                WisalSecondaryButton(
                    onClick = onLocate,
                    enabled = !locating,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    if (locating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text("موقعي الحالي")
                    }
                }
                Button(
                    onClick = onConfirm,
                    enabled = inside && areaSuggestion == null,
                    modifier = Modifier
                        .weight(1.15f)
                        .height(48.dp),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Text("تأكيد الموقع")
                }
            }
        }
    }
}

@Composable
private fun AreaMismatchNotice(
    chosenArea: String,
    suggestion: AreaSuggestion,
    onSwitchArea: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer,
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 8.dp, top = 9.dp, bottom = 4.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                imageVector = Icons.Filled.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.size(17.dp),
            )
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "الموقع أقرب إلى ${suggestion.suggestedArea}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                )
                Spacer(Modifier.height(1.dp))
                Text(
                    text = "اخترت $chosenArea، لكن الدبوس يبعد ${LocationRules.distanceText(suggestion.distanceToChosen)} عن مركزها و${LocationRules.distanceText(suggestion.distanceToSuggested)} عن ${suggestion.suggestedArea}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                )
                TextButton(
                    onClick = onSwitchArea,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                ) {
                    Text(
                        text = "اعتماد منطقة ${suggestion.suggestedArea}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                }
            }
        }
    }
}

@Composable
private fun NearbyNotice(
    nearest: NearbyPlace,
    total: Int,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                imageVector = Icons.Filled.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(17.dp),
            )
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "قريب جداً من مكان منشور",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                Spacer(Modifier.height(1.dp))
                val extra = if (total > 1) " و${total - 1} ${if (total - 1 == 1) "مكان آخر" else "أماكن أخرى"}" else ""
                Text(
                    text = "${LocationRules.nearbyMessage(nearest)}$extra. قد يكون المكان نفسه؛ تحقق قبل التأكيد.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
        }
    }
}

@Composable
private fun LocationFallback(
    areaName: String,
    areaCenter: GeoPoint,
    locating: Boolean,
    onUseAreaCenter: () -> Unit,
    onLocate: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(start = 28.dp, end = 28.dp, top = 116.dp, bottom = 260.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.LocationOn,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(30.dp),
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = "تعذّر تحميل الخريطة",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "قد لا يوجد اتصال الآن. استخدم موقعك الحالي، أو اعتمد مركز ${areaName.ifBlank { "المنطقة" }} (${LocationRules.formatCoordinates(areaCenter)}) كموقع تقريبي.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = onLocate,
            enabled = !locating,
            shape = RoundedCornerShape(16.dp),
        ) {
            if (locating) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.LocationOn,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp),
                )
                Spacer(Modifier.width(5.dp))
                Text("موقعي الحالي")
            }
        }
        Spacer(Modifier.height(8.dp))
        WisalSecondaryButton(
            onClick = onUseAreaCenter,
            shape = RoundedCornerShape(16.dp),
        ) {
            Text("استخدام مركز المنطقة")
        }
        Spacer(Modifier.height(2.dp))
        TextButton(onClick = onRetry) {
            Text("إعادة المحاولة")
        }
    }
}

@Composable
private fun PickerMap(
    initial: GeoPoint,
    selected: GeoPoint,
    places: List<Place>,
    controller: PickerMapController,
    onMove: (GeoPoint) -> Unit,
    onLoadFailed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val darkTheme = isSystemInDarkTheme()

    val latestSelected = rememberUpdatedState(selected)
    val latestPlaces = rememberUpdatedState(places)
    val latestOnMove = rememberUpdatedState(onMove)
    val latestOnLoadFailed = rememberUpdatedState(onLoadFailed)

    val placeDotHex = hexColor(MaterialTheme.colorScheme.primary)
    val radiusHex = hexColor(MaterialTheme.colorScheme.secondary)

    val mapView = remember {
        MapLibre.getInstance(context.applicationContext)
        applyAmbientCacheLimit(context.applicationContext)
        MapView(context).apply { onCreate(null) }
    }
    val destroyed = remember { AtomicBoolean(false) }
    val styleRequest = remember { AtomicInteger(0) }

    var mapReady by remember { mutableStateOf(false) }
    var styleReady by remember { mutableStateOf(false) }
    var mapInstance by remember { mutableStateOf<MapLibreMap?>(null) }
    var styleInstance by remember { mutableStateOf<Style?>(null) }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                else -> Unit
            }
        }
        val failListener = MapView.OnDidFailLoadingMapListener {
            if (!destroyed.get()) latestOnLoadFailed.value()
        }
        mapView.addOnDidFailLoadingMapListener(failListener)
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            destroyed.set(true)
            controller.map = null
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.removeOnDidFailLoadingMapListener(failListener)
            mapView.onDestroy()
        }
    }

    LaunchedEffect(mapReady, darkTheme, placeDotHex, radiusHex) {
        val map = mapInstance ?: return@LaunchedEffect
        if (destroyed.get()) return@LaunchedEffect
        val requestId = styleRequest.incrementAndGet()
        var loaded = false
        styleReady = false
        styleInstance = null
        map.setStyle(Style.Builder().fromUri(WisalMapData.styleUrl(darkTheme))) { style ->
            if (destroyed.get() || styleRequest.get() != requestId) return@setStyle
            loaded = true
            installPickerLayers(
                style = style,
                places = latestPlaces.value,
                ringCenter = latestSelected.value,
                placeDotHex = placeDotHex,
                radiusHex = radiusHex,
            )
            styleInstance = style
            styleReady = true
        }
        delay(PICKER_STYLE_TIMEOUT_MS)
        if (!loaded && !destroyed.get() && styleRequest.get() == requestId) {
            latestOnLoadFailed.value()
        }
    }

    LaunchedEffect(styleReady, selected) {
        if (!styleReady) return@LaunchedEffect
        val source = styleInstance?.getSourceAs<GeoJsonSource>(PICKER_SOURCE_RADIUS) ?: return@LaunchedEffect
        source.setGeoJson(ringCollection(selected))
    }

    Box(modifier = modifier.fillMaxSize()) {
        AndroidView(
            factory = {
                mapView.contentDescription =
                    "خريطة تحديد موقع المكان. اسحب بإصبعين للتحريك حتى يقع طرف الدبوس على المكان."
                mapView.getMapAsync { map ->
                    if (destroyed.get()) return@getMapAsync
                    map.uiSettings.apply {
                        setCompassEnabled(false)
                        setRotateGesturesEnabled(false)
                        setTiltGesturesEnabled(false)
                        // Our own chip shows the required OpenFreeMap/OSM attribution;
                        // the MapLibre logo watermark stays hidden.
                        setAttributionEnabled(false)
                        setLogoEnabled(WisalMapData.SHOW_MAPLIBRE_LOGO)
                    }
                    map.setMinZoomPreference(PICKER_MIN_ZOOM)
                    map.setMaxZoomPreference(PICKER_MAX_ZOOM)
                    val margin = LocationRules.PAN_MARGIN_DEGREES
                    map.setLatLngBoundsForCameraTarget(
                        LatLngBounds.from(
                            LocationRules.GAZA_NORTH + margin,
                            LocationRules.GAZA_EAST + margin,
                            LocationRules.GAZA_SOUTH - margin,
                            LocationRules.GAZA_WEST - margin,
                        ),
                    )
                    map.cameraPosition = CameraPosition.Builder()
                        .target(LatLng(initial.latitude, initial.longitude))
                        .zoom(PICKER_INITIAL_ZOOM)
                        .build()
                    map.addOnCameraIdleListener {
                        val target = map.cameraPosition.target ?: return@addOnCameraIdleListener
                        latestOnMove.value(GeoPoint(target.latitude, target.longitude))
                    }
                    controller.map = map
                    mapInstance = map
                    mapReady = true
                }
                mapView
            },
            modifier = Modifier.fillMaxSize(),
        )
        if (!styleReady) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "جارٍ تحميل الخريطة…",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

private fun hexColor(color: Color): String =
    String.format(Locale.US, "#%06X", color.toArgb() and 0xFFFFFF)

private fun ringCollection(center: GeoPoint): FeatureCollection {
    val ring = LocationRules.circleRing(center).map { (lng, lat) -> Point.fromLngLat(lng, lat) }
    val polygon = Polygon.fromLngLats(listOf(ring))
    return FeatureCollection.fromFeatures(listOf(Feature.fromGeometry(polygon)))
}

private fun placesCollection(places: List<Place>): FeatureCollection {
    val features = places.mapNotNull { place ->
        val latitude = place.latitude ?: return@mapNotNull null
        val longitude = place.longitude ?: return@mapNotNull null
        Feature.fromGeometry(Point.fromLngLat(longitude, latitude))
    }
    return FeatureCollection.fromFeatures(features)
}

private fun installPickerLayers(
    style: Style,
    places: List<Place>,
    ringCenter: GeoPoint,
    placeDotHex: String,
    radiusHex: String,
) {
    style.addSource(GeoJsonSource(PICKER_SOURCE_RADIUS, ringCollection(ringCenter)))
    style.addSource(GeoJsonSource(PICKER_SOURCE_PLACES, placesCollection(places)))

    val fillLayer = FillLayer(PICKER_LAYER_RADIUS_FILL, PICKER_SOURCE_RADIUS).withProperties(
        PropertyFactory.fillColor(radiusHex),
        PropertyFactory.fillOpacity(0.10f),
    )
    val lineLayer = LineLayer(PICKER_LAYER_RADIUS_LINE, PICKER_SOURCE_RADIUS).withProperties(
        PropertyFactory.lineColor(radiusHex),
        PropertyFactory.lineOpacity(0.65f),
        PropertyFactory.lineWidth(1.5f),
    )
    val placesLayer = CircleLayer(PICKER_LAYER_PLACES, PICKER_SOURCE_PLACES).withProperties(
        PropertyFactory.circleColor(placeDotHex),
        PropertyFactory.circleRadius(5.0f),
        PropertyFactory.circleStrokeColor("#FFFFFF"),
        PropertyFactory.circleStrokeWidth(1.5f),
        PropertyFactory.circleOpacity(0.88f),
    )
    style.addLayer(fillLayer)
    style.addLayer(lineLayer)
    style.addLayer(placesLayer)
}
