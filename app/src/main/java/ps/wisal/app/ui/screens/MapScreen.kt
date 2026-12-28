package ps.wisal.app.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.delay
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.offline.OfflineManager
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.FeatureCollection
import ps.wisal.app.core.model.Place
import ps.wisal.app.core.util.GeoPoint
import ps.wisal.app.core.util.LocationRules
import ps.wisal.app.core.util.placesCountText
import ps.wisal.app.core.util.relativeTimeAr
import ps.wisal.app.ui.WisalUiState
import ps.wisal.app.ui.components.CompactPlaceCard
import ps.wisal.app.ui.components.InfoBanner
import ps.wisal.app.ui.components.ScreenHeader
import ps.wisal.app.ui.components.WisalSecondaryButton
import ps.wisal.app.ui.components.softCardBorder
import ps.wisal.app.ui.components.softCardShadow
import ps.wisal.app.ui.map.GazaRegions
import ps.wisal.app.ui.map.WisalMapData
import ps.wisal.app.ui.theme.Spacing

private const val STYLE_LOAD_TIMEOUT_MS = 12_000L

// The map is used for Gaza only. Cap MapLibre's ambient tile cache so browsing
// the map cannot grow the app's data on the phone without a limit. 16 MB holds
// the Gaza tiles at the app's zoom range and is trimmed when new tiles arrive.
private const val MAP_AMBIENT_CACHE_BYTES = 16L * 1024 * 1024
private val ambientCacheLimitApplied = AtomicBoolean(false)

internal fun applyAmbientCacheLimit(context: Context) {
    if (!ambientCacheLimitApplied.compareAndSet(false, true)) return
    runCatching {
        OfflineManager.getInstance(context).setMaximumAmbientCacheSize(
            MAP_AMBIENT_CACHE_BYTES,
            object : OfflineManager.FileSourceCallback {
                override fun onSuccess() = Unit
                override fun onError(message: String) = Unit
            },
        )
    }
}

@Composable
fun MapScreen(
    state: WisalUiState,
    onOpenPlace: (String) -> Unit,
) {
    val context = LocalContext.current
    val darkTheme = isSystemInDarkTheme()
    val places = state.places.filter { it.hasCoordinates }
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var detailed by rememberSaveable { mutableStateOf(false) }
    var regionsVisible by rememberSaveable { mutableStateOf(true) }
    var selectedRegionId by rememberSaveable { mutableStateOf<String?>(null) }
    var mapFailed by remember { mutableStateOf(false) }
    var retryToken by remember { mutableStateOf(0) }
    val selectedRegion = GazaRegions.region(selectedRegionId)

    LaunchedEffect(regionsVisible) {
        if (!regionsVisible) selectedRegionId = null
    }

    LaunchedEffect(places) {
        if (selectedId != null && places.none { it.id == selectedId }) {
            selectedId = null
        }
    }
    val selected = places.firstOrNull { it.id == selectedId }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = "الخريطة",
            subtitle = "أماكن وِصال على خريطة مفتوحة المصدر",
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = Spacing.screenHorizontal),
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = softCardShadow(),
                border = softCardBorder(),
            ) {
                if (mapFailed) {
                    SchematicGazaMap(
                        places = places,
                        selectedId = selectedId,
                        onSelect = { selectedId = it },
                    )
                } else {
                    key(retryToken) {
                        OpenSourceMap(
                            places = places,
                            selectedId = selectedId,
                            detailed = detailed,
                            regionsVisible = regionsVisible,
                            selectedRegionId = selectedRegionId,
                            onSelect = { selectedId = it },
                            onRegionSelected = { selectedRegionId = it },
                            onLoadFailed = { mapFailed = true },
                        )
                    }
                }
            }

            if (!mapFailed) {
                Text(
                    text = placesCountText(places.size),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(14.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.92f))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
                // OpenFreeMap has no detailed dark style; hide the toggle in dark
                // instead of showing a chip that changes nothing.
                if (!darkTheme) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(14.dp)
                            .clickable(role = Role.Button) { detailed = !detailed },
                        shape = RoundedCornerShape(10.dp),
                        color = if (detailed) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                        },
                    ) {
                        Text(
                            text = if (detailed) "خريطة مبسطة" else "تفاصيل الخريطة",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (detailed) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = if (darkTheme) 14.dp else 46.dp, end = 14.dp)
                        .clickable(role = Role.Button) { regionsVisible = !regionsVisible },
                    shape = RoundedCornerShape(10.dp),
                    color = if (regionsVisible) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                    },
                ) {
                    Text(
                        text = if (regionsVisible && selectedRegion != null) {
                            "محافظة ${selectedRegion.name}"
                        } else {
                            "المحافظات"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (regionsVisible) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
                MapAttribution(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp),
                )
            }
        }

        AnimatedVisibility(
            visible = mapFailed,
            enter = fadeIn(tween(200)) + expandVertically(tween(200)),
            exit = fadeOut(tween(150)) + shrinkVertically(tween(200)),
        ) {
            InfoBanner(
                title = "تعذّر تحميل الخريطة",
                message = if (state.offline) {
                    "أنت غير متصل بالإنترنت. نعرض الآن خريطة تخطيطية مبسطة، والأماكن ما زالت متاحة في قائمة الأماكن."
                } else {
                    "قد يكون الاتصال بطيئاً الآن. نعرض الآن خريطة تخطيطية مبسطة، ويمكنك إعادة المحاولة."
                },
                icon = Icons.Filled.Warning,
                actionLabel = "إعادة المحاولة",
                onAction = {
                    mapFailed = false
                    retryToken += 1
                },
                modifier = Modifier.padding(
                    start = Spacing.screenHorizontal,
                    end = Spacing.screenHorizontal,
                    top = 8.dp,
                ),
            )
        }

        AnimatedContent(
            targetState = selected,
            transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
            label = "map-selection",
        ) { place ->
            if (place == null) {
                Text(
                    text = "اضغط على علامة في الخريطة لعرض بطاقة المكان.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(
                        start = Spacing.screenHorizontal + 4.dp,
                        end = Spacing.screenHorizontal + 4.dp,
                        top = 8.dp,
                        bottom = 12.dp,
                    ),
                )
            } else {
                Column(
                    modifier = Modifier.padding(
                        start = Spacing.screenHorizontal,
                        end = Spacing.screenHorizontal,
                        top = 8.dp,
                        bottom = 8.dp,
                    ),
                ) {
                    CompactPlaceCard(place = place)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = { onOpenPlace(place.id) },
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Text("عرض التفاصيل")
                        }
                        WisalSecondaryButton(
                            onClick = { openDirections(context, place) },
                            enabled = place.hasCoordinates,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocationOn,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(5.dp))
                            Text("الاتجاهات")
                        }
                    }
                    Text(
                        text = "آخر تحديث ${relativeTimeAr(place.liveStatus.reportedAt)} · الحالة مجتمعية وقد تتغير",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
        }
    }
}

private fun openDirections(context: Context, place: Place) {
    val lat = place.latitude ?: return
    val lng = place.longitude ?: return
    val label = Uri.encode(place.name)
    val geoIntent = Intent(
        Intent.ACTION_VIEW,
        Uri.parse("geo:$lat,$lng?q=$lat,$lng($label)"),
    )
    if (runCatching { context.startActivity(geoIntent) }.isSuccess) return
    // No maps app installed: fall back to OpenStreetMap in the browser (no API key).
    val webIntent = Intent(
        Intent.ACTION_VIEW,
        Uri.parse("https://www.openstreetmap.org/?mlat=$lat&mlon=$lng#map=17/$lat/$lng"),
    )
    runCatching { context.startActivity(webIntent) }
}

@Composable
internal fun MapAttribution(modifier: Modifier = Modifier) {
    val uriHandler = LocalUriHandler.current
    Text(
        text = WisalMapData.ATTRIBUTION_TEXT,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.92f))
            .clickable(role = Role.Button) {
                runCatching { uriHandler.openUri(WisalMapData.ATTRIBUTION_URL) }
            }
            .padding(horizontal = 8.dp, vertical = 5.dp),
    )
}

@Composable
private fun OpenSourceMap(
    places: List<Place>,
    selectedId: String?,
    detailed: Boolean,
    regionsVisible: Boolean,
    selectedRegionId: String?,
    onSelect: (String) -> Unit,
    onRegionSelected: (String?) -> Unit,
    onLoadFailed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val darkTheme = isSystemInDarkTheme()

    val latestPlaces = rememberUpdatedState(places)
    val latestSelected = rememberUpdatedState(selectedId)
    val latestOnSelect = rememberUpdatedState(onSelect)
    val latestOnLoadFailed = rememberUpdatedState(onLoadFailed)
    val latestRegionsVisible = rememberUpdatedState(regionsVisible)
    val latestSelectedRegion = rememberUpdatedState(selectedRegionId)
    val latestOnRegionSelected = rememberUpdatedState(onRegionSelected)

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
    var outsideTarget by remember { mutableStateOf<GeoPoint?>(null) }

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
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.removeOnDidFailLoadingMapListener(failListener)
            mapView.onDestroy()
        }
    }

    LaunchedEffect(mapReady, darkTheme, detailed) {
        val map = mapInstance ?: return@LaunchedEffect
        if (destroyed.get()) return@LaunchedEffect
        val requestId = styleRequest.incrementAndGet()
        var loaded = false
        styleReady = false
        styleInstance = null
        map.setStyle(Style.Builder().fromUri(WisalMapData.styleUrl(darkTheme, detailed))) { style ->
            if (destroyed.get() || styleRequest.get() != requestId) return@setStyle
            loaded = true
            installMapLayers(
                style = style,
                places = latestPlaces.value,
                selectedId = latestSelected.value,
                regionsVisible = latestRegionsVisible.value,
                selectedRegionId = latestSelectedRegion.value,
                dark = darkTheme,
            )
            styleInstance = style
            styleReady = true
        }
        // A hung network request otherwise leaves the loading state forever.
        delay(STYLE_LOAD_TIMEOUT_MS)
        if (!loaded && !destroyed.get() && styleRequest.get() == requestId) {
            latestOnLoadFailed.value()
        }
    }

    // When the camera settles outside Gaza (in the small allowed margin), tell
    // the user and ease back to the nearest point inside the strip.
    LaunchedEffect(outsideTarget) {
        val point = outsideTarget ?: return@LaunchedEffect
        delay(700)
        val clamped = LocationRules.clampToGaza(point)
        runCatching {
            mapInstance?.animateCamera(
                CameraUpdateFactory.newLatLng(LatLng(clamped.latitude, clamped.longitude)),
                500,
            )
        }
        outsideTarget = null
    }

    LaunchedEffect(styleReady, places) {
        if (!styleReady) return@LaunchedEffect
        val style = styleInstance ?: return@LaunchedEffect
        style.getSourceAs<GeoJsonSource>(WisalMapData.SOURCE_ID)
            ?.setGeoJson(WisalMapData.featureCollection(places))
    }

    LaunchedEffect(styleReady, selectedId) {
        if (!styleReady) return@LaunchedEffect
        val style = styleInstance ?: return@LaunchedEffect
        applyMapSelection(style, selectedId)
    }

    LaunchedEffect(styleReady, regionsVisible, selectedRegionId) {
        if (!styleReady) return@LaunchedEffect
        val style = styleInstance ?: return@LaunchedEffect
        val visibility = if (regionsVisible) Property.VISIBLE else Property.NONE
        style.getLayer(GazaRegions.LAYER_FILL)?.setProperties(PropertyFactory.visibility(visibility))
        style.getLayer(GazaRegions.LAYER_LINE)?.setProperties(PropertyFactory.visibility(visibility))
        style.getLayerAs<FillLayer>(GazaRegions.LAYER_SELECTED)?.apply {
            setProperties(PropertyFactory.visibility(visibility))
            setFilter(regionFilter(regionsVisible, selectedRegionId))
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        AndroidView(
            factory = {
                mapView.contentDescription =
                    "خريطة أماكن وِصال في قطاع غزة. اسحب بإصبعين للتحريك، وقرّب بإصبعين للتكبير."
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
                    map.setMinZoomPreference(WisalMapData.MIN_ZOOM)
                    map.setMaxZoomPreference(WisalMapData.MAX_ZOOM)
                    val margin = LocationRules.PAN_MARGIN_DEGREES
                    map.setLatLngBoundsForCameraTarget(
                        LatLngBounds.from(
                            WisalMapData.GAZA_BOUNDS_NORTH + margin,
                            WisalMapData.GAZA_BOUNDS_EAST + margin,
                            WisalMapData.GAZA_BOUNDS_SOUTH - margin,
                            WisalMapData.GAZA_BOUNDS_WEST - margin,
                        ),
                    )
                    map.cameraPosition = CameraPosition.Builder()
                        .target(LatLng(WisalMapData.GAZA_CENTER_LAT, WisalMapData.GAZA_CENTER_LON))
                        .zoom(WisalMapData.GAZA_ZOOM)
                        .build()
                    map.addOnCameraIdleListener {
                        val target = map.cameraPosition.target ?: return@addOnCameraIdleListener
                        val point = GeoPoint(target.latitude, target.longitude)
                        outsideTarget = if (LocationRules.isInsideGaza(point)) null else point
                    }
                    map.addOnMapClickListener { latLng ->
                        val screenPoint = map.projection.toScreenLocation(latLng)
                        val feature = map.queryRenderedFeatures(
                            screenPoint,
                            WisalMapData.LAYER_BASE,
                            WisalMapData.LAYER_SELECTED,
                        ).firstOrNull { WisalMapData.placeIdFromFeature(it) != null }
                        val placeId = WisalMapData.placeIdFromFeature(feature)
                        if (placeId == null) {
                            if (latestRegionsVisible.value) {
                                val regionId = map
                                    .queryRenderedFeatures(screenPoint, GazaRegions.LAYER_FILL)
                                    .firstOrNull()
                                    ?.getStringProperty(GazaRegions.PROPERTY_ID)
                                if (regionId != null) {
                                    latestOnRegionSelected.value(
                                        if (latestSelectedRegion.value == regionId) null else regionId,
                                    )
                                    return@addOnMapClickListener true
                                }
                            }
                            latestOnRegionSelected.value(null)
                            false
                        } else {
                            latestPlaces.value.firstOrNull { it.id == placeId }?.let { place ->
                                val latitude = place.latitude
                                val longitude = place.longitude
                                if (latitude != null && longitude != null) {
                                    map.animateCamera(
                                        CameraUpdateFactory.newLatLng(LatLng(latitude, longitude)),
                                        350,
                                    )
                                }
                            }
                            latestOnSelect.value(placeId)
                            true
                        }
                    }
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
        AnimatedVisibility(
            visible = outsideTarget != null,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(150)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 14.dp)
                .padding(bottom = 66.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Text(
                    text = "نطاق الخريطة: قطاع غزة فقط — نعيد التمركز",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }
    }
}

private fun regionFilter(regionsVisible: Boolean, selectedRegionId: String?): Expression =
    if (regionsVisible && selectedRegionId != null) {
        Expression.eq(Expression.get(GazaRegions.PROPERTY_ID), selectedRegionId)
    } else {
        Expression.eq(Expression.get(GazaRegions.PROPERTY_ID), "")
    }

private fun installRegionLayers(
    style: Style,
    regionsVisible: Boolean,
    selectedRegionId: String?,
    dark: Boolean,
) {
    val regions = runCatching { FeatureCollection.fromJson(GazaRegions.geojson) }.getOrNull() ?: return
    style.addSource(GeoJsonSource(GazaRegions.SOURCE_ID, regions))
    val fill = Expression.get(GazaRegions.PROPERTY_FILL)
    val visibility = if (regionsVisible) Property.VISIBLE else Property.NONE

    val fillLayer = FillLayer(GazaRegions.LAYER_FILL, GazaRegions.SOURCE_ID).withProperties(
        PropertyFactory.fillColor(fill),
        PropertyFactory.fillOpacity(if (dark) 0.20f else 0.12f),
        PropertyFactory.fillOutlineColor(fill),
        PropertyFactory.visibility(visibility),
    )
    val lineLayer = LineLayer(GazaRegions.LAYER_LINE, GazaRegions.SOURCE_ID).withProperties(
        PropertyFactory.lineColor(fill),
        PropertyFactory.lineOpacity(if (dark) 0.55f else 0.42f),
        PropertyFactory.lineWidth(1.2f),
        PropertyFactory.visibility(visibility),
    )
    val selectedLayer = FillLayer(GazaRegions.LAYER_SELECTED, GazaRegions.SOURCE_ID).withProperties(
        PropertyFactory.fillColor(fill),
        PropertyFactory.fillOpacity(if (dark) 0.42f else 0.30f),
        PropertyFactory.visibility(visibility),
    ).withFilter(regionFilter(regionsVisible, selectedRegionId))

    style.addLayer(fillLayer)
    style.addLayer(lineLayer)
    style.addLayer(selectedLayer)
}

private fun installMapLayers(
    style: Style,
    places: List<Place>,
    selectedId: String?,
    regionsVisible: Boolean,
    selectedRegionId: String?,
    dark: Boolean,
) {
    installRegionLayers(style, regionsVisible, selectedRegionId, dark)
    style.addSource(GeoJsonSource(WisalMapData.SOURCE_ID, WisalMapData.featureCollection(places)))

    val noSelection = Expression.eq(Expression.get(WisalMapData.PROPERTY_ID), "")
    val selectedFilter = selectedId?.let { id ->
        Expression.eq(Expression.get(WisalMapData.PROPERTY_ID), id)
    } ?: noSelection
    val tint = Expression.get(WisalMapData.PROPERTY_TINT)

    val haloLayer = CircleLayer(WisalMapData.LAYER_HALO, WisalMapData.SOURCE_ID).withProperties(
        PropertyFactory.circleColor(tint),
        PropertyFactory.circleOpacity(0.22f),
        PropertyFactory.circleRadius(17f),
        PropertyFactory.circleStrokeWidth(0f),
    ).withFilter(selectedFilter)

    val baseLayer = CircleLayer(WisalMapData.LAYER_BASE, WisalMapData.SOURCE_ID).withProperties(
        PropertyFactory.circleColor(tint),
        PropertyFactory.circleRadius(7.5f),
        PropertyFactory.circleStrokeColor("#FFFFFF"),
        PropertyFactory.circleStrokeWidth(2f),
        PropertyFactory.circleOpacity(0.95f),
    )

    val selectedLayer = CircleLayer(WisalMapData.LAYER_SELECTED, WisalMapData.SOURCE_ID).withProperties(
        PropertyFactory.circleColor(tint),
        PropertyFactory.circleRadius(10.5f),
        PropertyFactory.circleStrokeColor("#FFFFFF"),
        PropertyFactory.circleStrokeWidth(3f),
    ).withFilter(selectedFilter)

    style.addLayer(haloLayer)
    style.addLayer(baseLayer)
    style.addLayer(selectedLayer)
}

private fun applyMapSelection(style: Style, selectedId: String?) {
    val filter = if (selectedId == null) {
        Expression.eq(Expression.get(WisalMapData.PROPERTY_ID), "")
    } else {
        Expression.eq(Expression.get(WisalMapData.PROPERTY_ID), selectedId)
    }
    style.getLayerAs<CircleLayer>(WisalMapData.LAYER_HALO)?.setFilter(filter)
    style.getLayerAs<CircleLayer>(WisalMapData.LAYER_SELECTED)?.setFilter(filter)
}
