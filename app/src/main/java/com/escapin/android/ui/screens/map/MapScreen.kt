package com.escapin.android.ui.screens.map

import androidx.compose.runtime.saveable.rememberSaveable
import com.escapin.android.data.pin.PinDraft
import com.escapin.android.ui.screens.pin.components.AddPinSheet
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.escapin.android.R
import com.escapin.android.data.map.MapItem
import com.escapin.android.data.map.MapPin
import com.escapin.android.data.map.PinType
import com.escapin.android.data.map.clusterPins
import com.escapin.android.data.map.rememberUserLocation
import com.escapin.android.ui.components.AppChip
import com.escapin.android.ui.components.AppChipVariant
import com.escapin.android.ui.components.AppFab
import com.escapin.android.ui.components.AppNavBar
import com.escapin.android.ui.components.AppNavItem
import com.escapin.android.ui.screens.map.components.MapClusterMarker
import com.escapin.android.ui.screens.map.components.MapControl
import com.escapin.android.ui.screens.map.components.MapPinMarker
import com.escapin.android.ui.screens.map.components.MapSearchBar
import com.escapin.android.ui.screens.map.components.MapSearchResults
import com.escapin.android.ui.screens.map.components.PinPreviewCard
import com.escapin.android.ui.screens.map.components.UserLocationDot
import com.escapin.android.ui.screens.map.components.pinColor
import com.escapin.android.ui.theme.Sizes
import com.escapin.android.ui.theme.Spacing
import kotlin.math.floor
import kotlin.math.max
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.maplibre.compose.camera.CameraFit
import org.maplibre.compose.camera.CameraPosition
import org.maplibre.compose.camera.CameraUpdate
import org.maplibre.compose.expressions.dsl.asNumber
import org.maplibre.compose.expressions.dsl.const
import org.maplibre.compose.expressions.dsl.feature
import org.maplibre.compose.interaction.ClickResult
import org.maplibre.compose.interaction.MapInteractions
import org.maplibre.compose.layers.Anchor
import org.maplibre.compose.layers.FillExtrusionLayer
import org.maplibre.compose.map.MaplibreMap
import org.maplibre.compose.map.rememberMapState
import org.maplibre.compose.overlay.ExpandingAttributionButton
import org.maplibre.compose.sources.VectorTileSource
import org.maplibre.compose.sources.getBaseSource
import org.maplibre.compose.style.BaseStyle
import org.maplibre.compose.util.DpPadding
import org.maplibre.spatialk.geojson.BoundingBox
import org.maplibre.spatialk.geojson.Position

private const val MAP_STYLE_ASSET = "map_style.json" // Map style asset path
private const val DEFAULT_LATITUDE = 50.0 // Default view latitude (Europe)
private const val DEFAULT_LONGITUDE = 10.0 // Default view longitude (Europe)
private const val DEFAULT_ZOOM = 3.5 // Default view zoom level
private const val START_ZOOM = 14.0 // Zoom when starting on the user location
private const val START_LOCATION_WAIT_MS = 3_000L // Max wait for the user location at startup
private const val START_PINS_WAIT_MS = 5_000L // Max wait for the pins at startup
private const val START_MAX_SPAN_DEG = 10.0 // Max spread of own pins to frame them at startup
private const val PITCH_3D = 55.0 // Camera tilt angle in 3D mode
private const val ZOOM_3D_MIN = 16.0 // Minimum zoom when enabling 3D mode
private const val ZOOM_LOCATE_MIN = 16.0 // Minimum zoom when centering on user location
private const val NORTH_TOLERANCE_DEG = 0.5 // Bearing tolerance before showing north button
private const val SAME_SPOT_DEG = 0.0005 // Threshold for nearly identical pin coordinates
private const val SAME_SPOT_ZOOM = 17.5 // Zoom target when pins share the same spot
private const val LOCATE_TIMEOUT_MS = 10_000L // Timeout waiting for initial user location
private val Building3DColor = Color(0xFFEBD3BC) // Extruded building fill color

/**
 * Main map screen
 */
@Composable
fun MapScreen(
    modifier: Modifier = Modifier,
    pins: List<MapPin> = emptyList(),
    onAddPin: (PinDraft) -> Unit = {},
    onPinOpen: (MapPin) -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current

    var showAddSheet by rememberSaveable { mutableStateOf(false) }
    var savedCamera by rememberSaveable { mutableStateOf<DoubleArray?>(null) }
    val restored = remember { savedCamera }
    var query by remember { mutableStateOf("") }
    var activeFilters by rememberSaveable { mutableStateOf(PinType.entries.toSet()) }
    var selectedPinId by rememberSaveable { mutableStateOf<String?>(null) }
    var likedIds by rememberSaveable(pins) { mutableStateOf(pins.filter { it.liked }.map { it.id }.toSet()) }
    var cardHeight by remember { mutableStateOf(0.dp) }
    var is3d by rememberSaveable { mutableStateOf(false) }
    var pendingLocate by remember { mutableStateOf(false) }

    val styleJson = remember {
        context.assets.open(MAP_STYLE_ASSET).bufferedReader().use { it.readText() }
    }

    val mapState = rememberMapState(
        baseStyle = BaseStyle.Json(styleJson),
        initialCameraPosition = CameraPosition(
            center = Position(
                longitude = restored?.get(0) ?: DEFAULT_LONGITUDE,
                latitude = restored?.get(1) ?: DEFAULT_LATITUDE,
            ),
            zoom = restored?.get(2) ?: DEFAULT_ZOOM,
            bearing = restored?.get(3) ?: 0.0,
            pitch = restored?.get(4) ?: 0.0,
        ),
    ) {
        // Extruded buildings sit below labels and stay hidden until 3D mode is enabled
        getBaseSource<VectorTileSource>(id = "openmaptiles")?.let { tiles ->
            Anchor.Below({ it.type == "symbol" }) {
                FillExtrusionLayer(
                    id = "buildings-3d",
                    source = tiles,
                    sourceLayer = "building",
                    minZoom = 14f,
                    visible = is3d,
                    color = const(Building3DColor),
                    opacity = const(0.95f),
                    height = feature["render_height"].asNumber(const(0f)),
                    base = feature["render_min_height"].asNumber(const(0f)),
                )
            }
        }
    }

    val userLocation = rememberUserLocation(
        onPermissionResult = { granted ->
            if (!granted) {
                pendingLocate = false
                Toast.makeText(context, R.string.map_location_denied, Toast.LENGTH_SHORT).show()
            }
        },
    )

    LaunchedEffect(mapState) {
        snapshotFlow { mapState.cameraPosition }.collect {
            savedCamera = doubleArrayOf(it.center.longitude, it.center.latitude, it.zoom, it.bearing, it.pitch)
        }
    }

    val isSearching = query.isNotBlank()
    val searchResults = if (isSearching) pins.filter { it.matches(query) } else emptyList()
    val visiblePins = pins.filter { it.type in activeFilters }
    val selectedPin = visiblePins.firstOrNull { it.id == selectedPinId }

    // Round zoom to quarter steps so clusters do not rebuild on every animation frame
    val clusterZoom by remember {
        derivedStateOf { floor(mapState.cameraPosition.zoom * 4) / 4 }
    }
    val mapItems = remember(visiblePins, clusterZoom, selectedPinId) {
        clusterPins(visiblePins, clusterZoom, keepSeparate = selectedPinId)
    }

    val isRotated by remember {
        derivedStateOf {
            val bearing = ((mapState.cameraPosition.bearing % 360.0) + 360.0) % 360.0
            bearing > NORTH_TOLERANCE_DEG && bearing < 360.0 - NORTH_TOLERANCE_DEG
        }
    }

    var lastSelectedPin by remember { mutableStateOf<MapPin?>(null) }
    if (selectedPin != null) lastSelectedPin = selectedPin

    fun openPinFromSearch(pin: MapPin) {
        focusManager.clearFocus()
        activeFilters = activeFilters + pin.type
        selectedPinId = pin.id
        query = ""
        scope.launch {
            mapState.animateCamera(
                CameraUpdate(center = Position(longitude = pin.longitude, latitude = pin.latitude)),
            )
        }
    }

    fun selectPin(pin: MapPin) {
        focusManager.clearFocus()
        selectedPinId = pin.id
        scope.launch {
            mapState.animateCamera(
                CameraUpdate(center = Position(longitude = pin.longitude, latitude = pin.latitude)),
            )
        }
    }

    fun resetNorth() {
        scope.launch { mapState.animateCamera(CameraUpdate(bearing = 0.0)) }
    }

    // Frame the camera on these pins, or zoom straight in when they share a spot
    suspend fun frameOnPins(targets: List<MapPin>) {
        val west = targets.minOf { it.longitude }
        val east = targets.maxOf { it.longitude }
        val south = targets.minOf { it.latitude }
        val north = targets.maxOf { it.latitude }
        if (east - west < SAME_SPOT_DEG && north - south < SAME_SPOT_DEG) {
            mapState.animateCamera(
                CameraUpdate(
                    center = Position(longitude = (west + east) / 2, latitude = (south + north) / 2),
                    zoom = SAME_SPOT_ZOOM,
                ),
            )
        } else {
            mapState.animateCameraToBounds(
                boundingBox = BoundingBox(west = west, south = south, east = east, north = north),
                fit = CameraFit(
                    bearing = mapState.cameraPosition.bearing,
                    pitch = mapState.cameraPosition.pitch,
                    fitPadding = DpPadding(left = 64.dp, top = 160.dp, right = 88.dp, bottom = 96.dp),
                ),
            )
        }
    }

    fun openCluster(cluster: MapItem.Cluster) {
        focusManager.clearFocus()
        scope.launch { frameOnPins(cluster.pins) }
    }

    fun toggle3d() {
        is3d = !is3d
        scope.launch {
            mapState.animateCamera(
                if (is3d) {
                    CameraUpdate(
                        pitch = PITCH_3D,
                        zoom = max(mapState.cameraPosition.zoom, ZOOM_3D_MIN),
                    )
                } else {
                    CameraUpdate(pitch = 0.0)
                },
            )
        }
    }

    fun fitAllPins() {
        if (visiblePins.isEmpty()) return
        focusManager.clearFocus()
        scope.launch { frameOnPins(visiblePins) }
    }

    fun locate() {
        focusManager.clearFocus()
        pendingLocate = true
        if (!userLocation.hasPermission) userLocation.requestPermission()
    }

    LaunchedEffect(pendingLocate, userLocation.position) {
        val position = userLocation.position
        if (pendingLocate && position != null) {
            pendingLocate = false
            mapState.animateCamera(
                CameraUpdate(center = position, zoom = max(mapState.cameraPosition.zoom, ZOOM_LOCATE_MIN)),
            )
        }
    }

    LaunchedEffect(pendingLocate, userLocation.hasPermission) {
        if (pendingLocate && userLocation.hasPermission && userLocation.position == null) {
            delay(LOCATE_TIMEOUT_MS.milliseconds)
            if (pendingLocate && userLocation.position == null) {
                pendingLocate = false
                Toast.makeText(context, R.string.map_location_unavailable, Toast.LENGTH_LONG).show()
            }
        }
    }

    val currentPins by rememberUpdatedState(pins) // Pins arrive after the first frame

    // Start on the user location if already accessible, otherwise on own pins (no permission prompt)
    LaunchedEffect(Unit) {
        if (restored != null) return@LaunchedEffect
        val startCenter = mapState.cameraPosition.center
        val position = if (userLocation.hasPermission) {
            withTimeoutOrNull(START_LOCATION_WAIT_MS.milliseconds) {
                snapshotFlow { userLocation.position }.filterNotNull().first()
            }
        } else {
            null
        }
        // Do not override a map the user already moved while waiting
        if (mapState.cameraPosition.center != startCenter) return@LaunchedEffect

        if (position != null) {
            mapState.animateCamera(CameraUpdate(center = position, zoom = START_ZOOM))
            return@LaunchedEffect
        }
        val mine = withTimeoutOrNull(START_PINS_WAIT_MS.milliseconds) {
            snapshotFlow { currentPins.filter { it.type == PinType.Mine } }.first { it.isNotEmpty() }
        } ?: return@LaunchedEffect
        if (mapState.cameraPosition.center != startCenter) return@LaunchedEffect
        val lonSpan = mine.maxOf { it.longitude } - mine.minOf { it.longitude }
        val latSpan = mine.maxOf { it.latitude } - mine.minOf { it.latitude }
        if (lonSpan < START_MAX_SPAN_DEG && latSpan < START_MAX_SPAN_DEG) frameOnPins(mine)
    }

    BackHandler(enabled = isSearching || selectedPin != null) {
        if (isSearching) {
            query = ""
            focusManager.clearFocus()
        } else {
            selectedPinId = null
        }
    }

    // Keep rotation enabled by gesture while locking pitch to the 3D button
    val interactions = remember {
        MapInteractions {
            camera {
                rotate { enabled = true }
                pitch { enabled = false }
            }
            callbacks {
                click {
                    onUnhandled {
                        focusManager.clearFocus()
                        selectedPinId = null
                        ClickResult.Pass
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        val center = mapState.cameraPosition.center
        AddPinSheet(
            here = center.latitude to center.longitude,
            me = userLocation.position?.let { it.latitude to it.longitude },
            onDismiss = { showAddSheet = false },
            onDraft = {
                showAddSheet = false
                onAddPin(it)
            },
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            MaplibreMap(
                modifier = Modifier.fillMaxSize(),
                state = mapState,
                viewportInsets = PaddingValues(
                    bottom = if (selectedPin != null) cardHeight + Spacing.m else 0.dp,
                ),
                interactions = interactions,
                overlay = {
                    userLocation.position?.let { position ->
                        UserLocationDot(modifier = Modifier.placedAt(position, Alignment.Center))
                    }

                    mapItems.filterIsInstance<MapItem.Cluster>().forEach { cluster ->
                        MapClusterMarker(
                            count = cluster.count,
                            type = cluster.commonType,
                            description = pluralStringResource(
                                R.plurals.map_cluster_pins,
                                cluster.count,
                                cluster.count,
                            ),
                            onClick = { openCluster(cluster) },
                            modifier = Modifier.placedAt(
                                Position(longitude = cluster.longitude, latitude = cluster.latitude),
                                Alignment.Center,
                            ),
                        )
                    }

                    // Draw selected pin last so it stays above neighboring pins
                    mapItems.filterIsInstance<MapItem.Single>()
                        .map { it.pin }
                        .sortedBy { it.id == selectedPinId }
                        .forEach { pin ->
                            MapPinMarker(
                                type = pin.type,
                                description = pin.title,
                                selected = pin.id == selectedPinId,
                                onClick = { selectPin(pin) },
                                modifier = Modifier.placedAt(
                                    Position(longitude = pin.longitude, latitude = pin.latitude),
                                    Alignment.BottomCenter,
                                ),
                            )
                        }

                    // Keep OSM attribution in bottom-start clear of right-side controls
                    ExpandingAttributionButton(
                        modifier = Modifier.align(Alignment.BottomStart).padding(8.dp),
                        contentAlignment = Alignment.BottomStart,
                    )
                },
            )

            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                    )
                    .padding(horizontal = Spacing.screen)
                    .padding(top = Spacing.s),
                verticalArrangement = Arrangement.spacedBy(Spacing.s),
            ) {
                MapSearchBar(
                    query = query,
                    onQueryChange = { query = it },
                    onSearch = {
                        searchResults.firstOrNull()?.let(::openPinFromSearch) ?: focusManager.clearFocus()
                    },
                )
                if (isSearching) {
                    MapSearchResults(
                        results = searchResults,
                        onPinClick = ::openPinFromSearch,
                    )
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                        PinType.entries.forEach { type ->
                            AppChip(
                                text = stringResource(type.filterLabelRes()),
                                variant = AppChipVariant.Filter,
                                selected = type in activeFilters,
                                onClick = {
                                    activeFilters = if (type in activeFilters) {
                                        activeFilters - type
                                    } else {
                                        activeFilters + type
                                    }
                                },
                                dotColor = type.pinColor(),
                            )
                        }
                    }
                }
            }

            // Full width keeps the control column aligned to the end edge
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.screen)
                    .padding(bottom = Spacing.m),
                verticalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                Column(
                    modifier = Modifier.align(Alignment.End),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Spacing.s),
                ) {
                    AnimatedVisibility(
                        visible = isRotated,
                        enter = fadeIn() + scaleIn(),
                        exit = fadeOut() + scaleOut(),
                    ) {
                        MapControl(
                            contentDescription = stringResource(R.string.map_control_north),
                            onClick = ::resetNorth,
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_compass),
                                contentDescription = null,
                                modifier = Modifier
                                    .size(Sizes.iconL)
                                    .graphicsLayer {
                                        rotationZ = -mapState.cameraPosition.bearing.toFloat()
                                    },
                            )
                        }
                    }
                    MapControl(
                        contentDescription = stringResource(
                            if (is3d) R.string.map_control_3d_off else R.string.map_control_3d_on,
                        ),
                        onClick = ::toggle3d,
                        selected = is3d,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_3d),
                            contentDescription = null,
                            modifier = Modifier.size(Sizes.iconL),
                        )
                    }
                    MapControl(
                        contentDescription = stringResource(R.string.map_control_fit),
                        onClick = ::fitAllPins,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_fit_pins),
                            contentDescription = null,
                            modifier = Modifier.size(Sizes.iconL),
                        )
                    }
                    MapControl(
                        contentDescription = stringResource(R.string.map_control_locate),
                        onClick = ::locate,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_locate),
                            contentDescription = null,
                            modifier = Modifier.size(Sizes.iconL),
                        )
                    }
                    Spacer(Modifier.height(Spacing.xs))
                    AppFab(
                        icon = painterResource(R.drawable.ic_add),
                        contentDescription = stringResource(R.string.map_add_pin),
                        onClick = { showAddSheet = true },
                    )
                }
                AnimatedVisibility(
                    visible = selectedPin != null,
                    enter = slideInVertically { it } + fadeIn(),
                    exit = slideOutVertically { it } + fadeOut(),
                ) {
                    lastSelectedPin?.let { pin ->
                        PinPreviewCard(
                            pin = pin,
                            liked = pin.id in likedIds,
                            onLikeClick = {
                                likedIds = if (pin.id in likedIds) likedIds - pin.id else likedIds + pin.id
                            },
                            onClick = { onPinOpen(pin) },
                            modifier = Modifier.onSizeChanged {
                                cardHeight = with(density) { it.height.toDp() }
                            },
                        )
                    }
                }
            }
        }

        AppNavBar(
            items = listOf(
                AppNavItem(stringResource(R.string.nav_map), R.drawable.ic_nav_map),
                AppNavItem(stringResource(R.string.nav_souvenirs), R.drawable.ic_nav_souvenirs),
                AppNavItem(stringResource(R.string.nav_friends), R.drawable.ic_nav_friends),
                AppNavItem(stringResource(R.string.nav_profile), R.drawable.ic_nav_profile),
            ),
            selectedIndex = 0,
            onSelect = { /* TODO navigation */ },
        )
    }
}

private fun MapPin.matches(query: String): Boolean {
    val q = query.trim()
    return title.contains(q, ignoreCase = true) ||
            place.contains(q, ignoreCase = true) ||
            authorName.contains(q, ignoreCase = true)
}

private fun PinType.filterLabelRes(): Int = when (this) {
    PinType.Mine -> R.string.map_filter_mine
    PinType.Friends -> R.string.map_filter_friends
    PinType.Custom -> R.string.map_filter_custom
}