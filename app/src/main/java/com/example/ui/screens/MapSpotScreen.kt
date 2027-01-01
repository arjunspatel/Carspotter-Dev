package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.disk.DiskCache
import coil.memory.MemoryCache
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.model.CarSpot
import com.example.model.RadarSighting
import com.example.model.RarityTier
import com.example.ui.CarSpotterViewModel
import com.example.ui.TabDestination
import com.example.ui.components.CarSpotImage
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CobaltAccent
import com.example.ui.theme.CobaltSoft
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.HairlineStrong
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MistSurface
import com.example.ui.theme.OutfitDisplayFont
import com.example.ui.theme.PorcelainSurface
import com.example.ui.theme.PureWhite
import com.example.util.LocationHelper
import com.example.util.SpotCoordinates
import kotlinx.coroutines.delay
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import java.io.File
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sinh
import kotlin.math.tan

private enum class SightingScopeFilter(val label: String) {
    ALL("All Sightings"),
    YOURS("Yours"),
    OTHERS("Others")
}

private enum class StreetMapLayer(val label: String) {
    STREETS("Streets"),
    SATELLITE("Satellite")
}

private const val DEFAULT_LAT = 34.0522
private const val DEFAULT_LNG = -118.2437
private const val TILE_BASE_DP = 256.0
private const val MIN_MAP_ZOOM = 3.0
private const val MAX_MAP_ZOOM = 18.0

@Composable
fun MapSpotScreen(
    viewModel: CarSpotterViewModel
) {
    val context = LocalContext.current
    val allSightings by viewModel.radarSightings.collectAsStateWithLifecycle()
    val userLocation by viewModel.currentUserLocation.collectAsStateWithLifecycle()

    var isStreetMapMode by remember { mutableStateOf(true) }
    var streetLayer by remember { mutableStateOf(StreetMapLayer.STREETS) }
    var scopeFilter by remember { mutableStateOf(SightingScopeFilter.ALL) }
    var selectedTierFilter by remember { mutableStateOf<RarityTier?>(null) }
    var selectedSightingId by remember { mutableStateOf<String?>(null) }
    var pendingCenterOnMe by remember { mutableStateOf(false) }
    var isBufferingMapTiles by remember { mutableStateOf(false) }

    var hasLocationPermission by remember {
        mutableStateOf(LocationHelper.hasLocationPermission(context))
    }

    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    var showPermissionBanner by remember {
        mutableStateOf(!hasLocationPermission || !hasNotificationPermission)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val fine = perms[Manifest.permission.ACCESS_FINE_LOCATION] ?: false
        val coarse = perms[Manifest.permission.ACCESS_COARSE_LOCATION] ?: false
        val locGranted = fine || coarse || LocationHelper.hasLocationPermission(context)
        val notifGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms[Manifest.permission.POST_NOTIFICATIONS] ?: hasNotificationPermission
        } else {
            true
        }
        hasLocationPermission = locGranted
        hasNotificationPermission = notifGranted
        if (locGranted) {
            viewModel.refreshUserLocation()
        }
        if (locGranted && notifGranted) {
            showPermissionBanner = false
        }
    }

    LaunchedEffect(Unit) {
        if (hasLocationPermission) {
            viewModel.refreshUserLocation()
        }
    }

    val filteredSightings = remember(allSightings, scopeFilter, selectedTierFilter) {
        allSightings.filter { sighting ->
            val matchesScope = when (scopeFilter) {
                SightingScopeFilter.ALL -> true
                SightingScopeFilter.YOURS -> sighting.isOwnSpot
                SightingScopeFilter.OTHERS -> !sighting.isOwnSpot
            }
            val matchesTier = selectedTierFilter == null || sighting.carSpot.rarityTier == selectedTierFilter
            matchesScope && matchesTier
        }
    }

    val mappedSightings = remember(filteredSightings) {
        filteredSightings.filter { hasValidCoordinates(it.carSpot) }
    }

    val selectedSighting = remember(allSightings, filteredSightings, selectedSightingId) {
        selectedSightingId?.let { id ->
            filteredSightings.firstOrNull { it.carSpot.id == id }
                ?: allSightings.firstOrNull { it.carSpot.id == id }
        }
    }

    // Camera viewport state for the interactive Slippy-Tile Map
    var centerLat by remember { mutableDoubleStateOf(DEFAULT_LAT) }
    var centerLng by remember { mutableDoubleStateOf(DEFAULT_LNG) }
    var zoomLevel by remember { mutableDoubleStateOf(12.0) }
    var hasInitializedCamera by remember { mutableStateOf(false) }

    LaunchedEffect(userLocation, mappedSightings.size) {
        if (!hasInitializedCamera) {
            when {
                userLocation != null -> {
                    centerLat = userLocation!!.latitude
                    centerLng = userLocation!!.longitude
                    zoomLevel = 12.5
                    hasInitializedCamera = true
                }
                mappedSightings.isNotEmpty() -> {
                    val latest = mappedSightings.first().carSpot
                    centerLat = latest.latitude
                    centerLng = latest.longitude
                    zoomLevel = 12.0
                    hasInitializedCamera = true
                }
            }
        }
    }

    val focusCameraOn: (Double, Double, Double) -> Unit = { lat, lng, zoom ->
        centerLat = lat.coerceIn(-85.0, 85.0)
        centerLng = normalizeLongitude(lng)
        zoomLevel = zoom.coerceIn(MIN_MAP_ZOOM, MAX_MAP_ZOOM)
        hasInitializedCamera = true
    }

    val fitAllSightings: () -> Unit = {
        val points = buildList {
            userLocation?.let { add(it.latitude to it.longitude) }
            mappedSightings.forEach { add(it.carSpot.latitude to it.carSpot.longitude) }
        }
        if (points.isNotEmpty()) {
            val minLat = points.minOf { it.first }
            val maxLat = points.maxOf { it.first }
            val minLng = points.minOf { it.second }
            val maxLng = points.maxOf { it.second }
            centerLat = (minLat + maxLat) / 2.0
            centerLng = (minLng + maxLng) / 2.0
            val span = maxOf(abs(maxLat - minLat), abs(maxLng - minLng))
            zoomLevel = when {
                span < 0.015 -> 13.5
                span < 0.06 -> 12.0
                span < 0.25 -> 10.5
                span < 1.2 -> 8.5
                span < 6.0 -> 6.0
                else -> 4.0
            }
            hasInitializedCamera = true
        }
    }

    LaunchedEffect(userLocation, pendingCenterOnMe) {
        val loc = userLocation
        if (pendingCenterOnMe && loc != null) {
            focusCameraOn(loc.latitude, loc.longitude, maxOf(zoomLevel, 13.5))
            pendingCenterOnMe = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PureWhite)
            .testTag("map_spot_screen")
    ) {
        if (isStreetMapMode) {
            InteractiveStreetTileMap(
                sightings = mappedSightings,
                userLocation = userLocation,
                selectedSighting = selectedSighting,
                streetLayer = streetLayer,
                centerLat = centerLat,
                centerLng = centerLng,
                zoomLevel = zoomLevel,
                onCameraMoved = { newLat, newLng, newZoom ->
                    centerLat = newLat
                    centerLng = newLng
                    zoomLevel = newZoom
                    hasInitializedCamera = true
                },
                onBufferingChanged = { isBufferingMapTiles = it },
                onSightingSelected = { sighting ->
                    selectedSightingId = sighting.carSpot.id
                    if (hasValidCoordinates(sighting.carSpot)) {
                        focusCameraOn(
                            sighting.carSpot.latitude,
                            sighting.carSpot.longitude,
                            maxOf(zoomLevel, 13.0)
                        )
                    }
                }
            )
        } else {
            isBufferingMapTiles = false
            TacticalRadarMapCanvas(
                sightings = mappedSightings,
                userLocation = userLocation,
                selectedSighting = selectedSighting,
                onSightingClick = { sighting ->
                    selectedSightingId = sighting.carSpot.id
                }
            )
        }

        // Top Floating Header, Permission Prompt, Scope & Tier Filters
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            val ownCount = filteredSightings.count { it.isOwnSpot }
            val otherCount = filteredSightings.size - ownCount

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(CardSurface.copy(alpha = 0.97f))
                    .border(1.dp, HairlineBorder, RoundedCornerShape(8.dp))
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(CobaltSoft)
                            .border(1.dp, CobaltAccent.copy(alpha = 0.25f), RoundedCornerShape(6.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isStreetMapMode) Icons.Default.Map else Icons.Default.Radar,
                            contentDescription = null,
                            tint = CobaltAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (isStreetMapMode) "SPOTTER MAP" else "LIVE RADAR",
                            color = CobaltAccent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.0.sp
                        )
                        Text(
                            text = "${mappedSightings.size} Pins • $ownCount Yours • $otherCount Others",
                            fontFamily = OutfitDisplayFont,
                            color = InkPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.2).sp,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Button(
                    onClick = { isStreetMapMode = !isStreetMapMode },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CobaltAccent,
                        contentColor = PureWhite
                    ),
                    shape = RoundedCornerShape(6.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("toggle_map_view_mode")
                ) {
                    Icon(
                        imageVector = if (isStreetMapMode) Icons.Default.Radar else Icons.Default.Map,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (isStreetMapMode) "Radar" else "Map",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (showPermissionBanner) {
                Spacer(modifier = Modifier.height(6.dp))
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("notification_permission_banner"),
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(containerColor = CardSurface.copy(alpha = 0.98f)),
                    border = BorderStroke(1.dp, HairlineBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(CobaltSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Notifications,
                                    contentDescription = null,
                                    tint = CobaltAccent,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Enable Live GPS & Spotter Radar",
                                    fontFamily = OutfitDisplayFont,
                                    color = InkPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Pin sightings accurately & see nearby spots",
                                    color = InkMuted,
                                    fontSize = 10.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Button(
                            onClick = {
                                val perms = mutableListOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    perms.add(Manifest.permission.POST_NOTIFICATIONS)
                                }
                                permissionLauncher.launch(perms.toTypedArray())
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CobaltAccent,
                                contentColor = PureWhite
                            ),
                            shape = RoundedCornerShape(6.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("Enable", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Scope filter row (All Sightings / Yours / Others)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SightingScopeFilter.entries.forEach { scope ->
                    val isSelected = scopeFilter == scope
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isSelected) CobaltAccent else CardSurface.copy(alpha = 0.96f))
                            .border(
                                1.dp,
                                if (isSelected) CobaltAccent else HairlineBorder,
                                RoundedCornerShape(6.dp)
                            )
                            .clickable { scopeFilter = scope }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("map_scope_${scope.name.lowercase()}")
                    ) {
                        Text(
                            text = scope.label,
                            color = if (isSelected) PureWhite else InkPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Rarity filter pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val isAll = selectedTierFilter == null
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (isAll) InkPrimary else CardSurface.copy(alpha = 0.96f))
                        .border(1.dp, if (isAll) InkPrimary else HairlineBorder, RoundedCornerShape(6.dp))
                        .clickable { selectedTierFilter = null }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("map_filter_all")
                ) {
                    Text(
                        text = "All Tiers",
                        color = if (isAll) PureWhite else InkSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                RarityTier.entries.forEach { tier ->
                    val isSelected = selectedTierFilter == tier
                    val tierColor = Color(tier.colorHex)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isSelected) tierColor else CardSurface.copy(alpha = 0.96f))
                            .border(1.dp, if (isSelected) tierColor else HairlineBorder, RoundedCornerShape(6.dp))
                            .clickable { selectedTierFilter = tier }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("map_filter_${tier.name}")
                    ) {
                        Text(
                            text = tier.label,
                            color = if (isSelected) PureWhite else tierColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            if (isStreetMapMode && isBufferingMapTiles) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(CardSurface.copy(alpha = 0.96f))
                        .border(1.dp, HairlineBorder, RoundedCornerShape(6.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        color = CobaltAccent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Syncing map tiles...",
                        color = InkMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // Right-side Street Map Controls (Zoom +, -, Center on GPS, Fit All)
        if (isStreetMapMode) {
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 12.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(CardSurface.copy(alpha = 0.97f))
                    .border(1.dp, HairlineBorder, RoundedCornerShape(8.dp)),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                IconButton(
                    onClick = { zoomLevel = (zoomLevel + 1.0).coerceIn(MIN_MAP_ZOOM, MAX_MAP_ZOOM) },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("map_zoom_in")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Zoom in",
                        tint = InkPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                HorizontalDivider(modifier = Modifier.width(32.dp), thickness = 1.dp, color = HairlineBorder)
                IconButton(
                    onClick = { zoomLevel = (zoomLevel - 1.0).coerceIn(MIN_MAP_ZOOM, MAX_MAP_ZOOM) },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("map_zoom_out")
                ) {
                    Icon(
                        imageVector = Icons.Default.Remove,
                        contentDescription = "Zoom out",
                        tint = InkPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                HorizontalDivider(modifier = Modifier.width(32.dp), thickness = 1.dp, color = HairlineBorder)
                IconButton(
                    onClick = {
                        viewModel.refreshUserLocation()
                        val loc = userLocation
                        if (loc != null) {
                            focusCameraOn(loc.latitude, loc.longitude, maxOf(zoomLevel, 13.5))
                        } else {
                            pendingCenterOnMe = true
                            if (!hasLocationPermission) {
                                permissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("map_center_me")
                ) {
                    Icon(
                        imageVector = Icons.Default.MyLocation,
                        contentDescription = "Center on my location",
                        tint = if (userLocation != null) CobaltAccent else InkSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                HorizontalDivider(modifier = Modifier.width(32.dp), thickness = 1.dp, color = HairlineBorder)
                IconButton(
                    onClick = {
                        streetLayer = if (streetLayer == StreetMapLayer.STREETS) {
                            StreetMapLayer.SATELLITE
                        } else {
                            StreetMapLayer.STREETS
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("map_toggle_layer")
                ) {
                    Icon(
                        imageVector = Icons.Default.Layers,
                        contentDescription = "Switch map layer (${streetLayer.label})",
                        tint = if (streetLayer == StreetMapLayer.SATELLITE) CobaltAccent else InkPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                if (mappedSightings.isNotEmpty()) {
                    HorizontalDivider(modifier = Modifier.width(32.dp), thickness = 1.dp, color = HairlineBorder)
                    IconButton(
                        onClick = fitAllSightings,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("map_fit_all")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CenterFocusStrong,
                            contentDescription = "Fit all sightings",
                            tint = InkPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Bottom Dock: Recent Sightings Quick-Jump Strip + Selected Pin Preview Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (filteredSightings.isEmpty()) {
                val hasActiveFilters = scopeFilter != SightingScopeFilter.ALL || selectedTierFilter != null
                EmptyRadarNotice(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    scopeFilter = scopeFilter,
                    hasActiveFilters = hasActiveFilters,
                    onResetFilters = {
                        scopeFilter = SightingScopeFilter.ALL
                        selectedTierFilter = null
                    },
                    onSpotCar = { viewModel.setTab(TabDestination.SPOT) }
                )
            } else {
                RecentSightingsStrip(
                    sightings = filteredSightings.take(25),
                    userLocation = userLocation,
                    selectedId = selectedSightingId,
                    onChipClick = { sighting ->
                        selectedSightingId = sighting.carSpot.id
                        if (hasValidCoordinates(sighting.carSpot)) {
                            focusCameraOn(
                                sighting.carSpot.latitude,
                                sighting.carSpot.longitude,
                                maxOf(zoomLevel, 13.5)
                            )
                        }
                    }
                )
            }

            AnimatedVisibility(
                visible = selectedSighting != null,
                modifier = Modifier.padding(horizontal = 14.dp),
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it })
            ) {
                val sighting = selectedSighting
                if (sighting != null) {
                    SelectedSightingPreviewCard(
                        sighting = sighting,
                        userLocation = userLocation,
                        onInspect = { viewModel.inspectSighting(sighting) },
                        onOpenGoogleMaps = {
                            val spot = sighting.carSpot
                            val queryLabel = Uri.encode("${spot.make} ${spot.model} (${sighting.spotterName})")
                            val geoIntent = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("geo:${spot.latitude},${spot.longitude}?q=${spot.latitude},${spot.longitude}($queryLabel)")
                            )
                            val fallbackIntent = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://www.google.com/maps/search/?api=1&query=${spot.latitude},${spot.longitude}")
                            )
                            runCatching { context.startActivity(geoIntent) }
                                .onFailure { runCatching { context.startActivity(fallbackIntent) } }
                        },
                        onClose = { selectedSightingId = null }
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyRadarNotice(
    modifier: Modifier = Modifier,
    scopeFilter: SightingScopeFilter,
    hasActiveFilters: Boolean,
    onResetFilters: () -> Unit,
    onSpotCar: () -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurface.copy(alpha = 0.98f)),
        border = BorderStroke(1.dp, HairlineBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(PorcelainSurface)
                    .border(1.dp, HairlineBorder, RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.DirectionsCar,
                    contentDescription = null,
                    tint = InkSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when (scopeFilter) {
                        SightingScopeFilter.ALL -> "No Live Sightings on Radar"
                        SightingScopeFilter.YOURS -> "No Personal Sightings Match"
                        SightingScopeFilter.OTHERS -> "No Other Spotters Nearby"
                    },
                    fontFamily = OutfitDisplayFont,
                    color = InkPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Snap a car or reset filters to view radar pins.",
                    color = InkMuted,
                    fontSize = 11.sp
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = if (hasActiveFilters) onResetFilters else onSpotCar,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CobaltAccent,
                    contentColor = PureWhite
                ),
                shape = RoundedCornerShape(6.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = if (hasActiveFilters) "Reset" else "Spot Car",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun RecentSightingsStrip(
    sightings: List<RadarSighting>,
    userLocation: SpotCoordinates?,
    selectedId: String?,
    onChipClick: (RadarSighting) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("radar_recent_sightings_strip")
    ) {
        items(sightings, key = { it.carSpot.id }) { sighting ->
            val spot = sighting.carSpot
            val isSelected = spot.id == selectedId
            val tierColor = Color(spot.rarityTier.colorHex)
            val distText = if (userLocation != null && hasValidCoordinates(spot)) {
                val mi = LocationHelper.distanceMiles(
                    userLocation.latitude,
                    userLocation.longitude,
                    spot.latitude,
                    spot.longitude
                )
                " • ${formatDistanceMiles(mi)}"
            } else {
                ""
            }

            Card(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onChipClick(sighting) }
                    .testTag("radar_strip_item_${spot.id}"),
                shape = RoundedCornerShape(8.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isSelected) CobaltAccent else CardSurface.copy(alpha = 0.97f)
                ),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isSelected) CobaltAccent else HairlineBorder
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) PureWhite else tierColor)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "${spot.make} ${spot.model}",
                            fontFamily = OutfitDisplayFont,
                            color = if (isSelected) PureWhite else InkPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = "${if (sighting.isOwnSpot) "You" else sighting.spotterHandle} • ${formatSightingAgo(spot.timestamp)}$distText",
                            color = if (isSelected) PureWhite.copy(alpha = 0.85f) else InkMuted,
                            fontSize = 10.sp,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectedSightingPreviewCard(
    sighting: RadarSighting,
    userLocation: SpotCoordinates?,
    onInspect: () -> Unit,
    onOpenGoogleMaps: () -> Unit,
    onClose: () -> Unit
) {
    val spot = sighting.carSpot
    val tierColor = Color(spot.rarityTier.colorHex)
    val hasCoords = hasValidCoordinates(spot)
    val distanceLabel = if (userLocation != null && hasCoords) {
        val mi = LocationHelper.distanceMiles(
            userLocation.latitude,
            userLocation.longitude,
            spot.latitude,
            spot.longitude
        )
        " • ${formatDistanceMiles(mi)} away"
    } else {
        ""
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("map_pin_preview_card"),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurface),
        border = BorderStroke(1.dp, HairlineBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(PorcelainSurface)
                        .border(1.dp, HairlineBorder, RoundedCornerShape(6.dp))
                ) {
                    CarSpotImage(
                        car = spot,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(PorcelainSurface)
                                .border(1.dp, HairlineBorder, RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = spot.rarityTier.label.uppercase(),
                                color = tierColor,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (sighting.isOwnSpot) CobaltSoft else MistSurface)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (sighting.isOwnSpot) "YOUR SPOT" else sighting.spotterName.uppercase(),
                                color = if (sighting.isOwnSpot) CobaltAccent else InkSecondary,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                        Text(
                            text = formatSightingAgo(spot.timestamp),
                            color = InkMuted,
                            fontSize = 10.sp,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "${spot.year} ${spot.make} ${spot.model}",
                        fontFamily = OutfitDisplayFont,
                        color = InkPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = "${spot.horsepower} HP • ${spot.topSpeedMph} MPH • +${spot.pointsAwarded} pts",
                        color = InkSecondary,
                        fontSize = 11.sp,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        maxLines = 1
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = CobaltAccent,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = "${spot.locationName}$distanceLabel",
                            color = CobaltAccent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close preview",
                        tint = InkMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onInspect,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CobaltAccent,
                        contentColor = PureWhite
                    ),
                    shape = RoundedCornerShape(6.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("map_inspect_button")
                ) {
                    Text("Inspect Specs", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }

                if (hasCoords) {
                    OutlinedButton(
                        onClick = onOpenGoogleMaps,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, HairlineBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = CardSurface,
                            contentColor = InkPrimary
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("map_open_google_maps_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            tint = CobaltAccent,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Google Maps", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

private object MapTileLoader {
    @Volatile
    private var instance: ImageLoader? = null

    fun get(context: android.content.Context): ImageLoader {
        return instance ?: synchronized(this) {
            instance ?: buildLoader(context.applicationContext).also { instance = it }
        }
    }

    private fun buildLoader(appContext: android.content.Context): ImageLoader {
        val dispatcher = Dispatcher().apply {
            maxRequests = 32
            maxRequestsPerHost = 12
        }
        val okHttpClient = OkHttpClient.Builder()
            .dispatcher(dispatcher)
            .connectionPool(ConnectionPool(10, 5, TimeUnit.MINUTES))
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .build()

        return ImageLoader.Builder(appContext)
            .okHttpClient(okHttpClient)
            .memoryCache {
                MemoryCache.Builder(appContext)
                    .maxSizePercent(0.28)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(File(appContext.cacheDir, "map_tiles_cache"))
                    .maxSizeBytes(150L * 1024L * 1024L)
                    .build()
            }
            .respectCacheHeaders(false)
            .crossfade(false)
            .build()
    }
}

private fun buildTileUrl(
    streetLayer: StreetMapLayer,
    zoom: Int,
    wrappedTx: Int,
    ty: Int,
    useOsmFallback: Boolean
): String {
    if (useOsmFallback && streetLayer == StreetMapLayer.STREETS) {
        return "https://tile.openstreetmap.org/$zoom/$wrappedTx/$ty.png"
    }
    return when (streetLayer) {
        StreetMapLayer.STREETS ->
            "https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/$zoom/$ty/$wrappedTx"
        StreetMapLayer.SATELLITE ->
            "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/$zoom/$ty/$wrappedTx"
    }
}

/**
 * Pure Jetpack Compose interactive Slippy-Tile street & satellite map powered by Esri World Street Map
 * (with OpenStreetMap automatic fallback), multi-zoom parent tile pyramid, pan overdraw buffer,
 * and proactive adjacent-zoom prefetching so zooming and panning never leave blank white gaps.
 */
@Composable
private fun InteractiveStreetTileMap(
    sightings: List<RadarSighting>,
    userLocation: SpotCoordinates?,
    selectedSighting: RadarSighting?,
    streetLayer: StreetMapLayer,
    centerLat: Double,
    centerLng: Double,
    zoomLevel: Double,
    onCameraMoved: (Double, Double, Double) -> Unit,
    onBufferingChanged: (Boolean) -> Unit,
    onSightingSelected: (RadarSighting) -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val tileImageLoader = remember(context) { MapTileLoader.get(context) }
    val activeLoadingTiles = remember { mutableStateMapOf<String, Boolean>() }

    LaunchedEffect(activeLoadingTiles.size) {
        onBufferingChanged(activeLoadingTiles.isNotEmpty())
    }

    val minZoomInt = MIN_MAP_ZOOM.toInt()
    val maxZoomInt = MAX_MAP_ZOOM.toInt()
    val tileZoom = floor(zoomLevel).toInt().coerceIn(minZoomInt, maxZoomInt)
    val scaleFactor = 2.0.pow(zoomLevel - tileZoom)
    val renderedTileDp = TILE_BASE_DP * scaleFactor

    val currentLat by androidx.compose.runtime.rememberUpdatedState(centerLat)
    val currentLng by androidx.compose.runtime.rememberUpdatedState(centerLng)
    val currentZoom by androidx.compose.runtime.rememberUpdatedState(zoomLevel)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds()
            .background(PureWhite)
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val nextZoom = if (zoom != 1f) {
                        (currentZoom + (ln(zoom.toDouble()) / ln(2.0))).coerceIn(MIN_MAP_ZOOM, MAX_MAP_ZOOM)
                    } else {
                        currentZoom
                    }
                    val activeTileZoom = floor(nextZoom).toInt().coerceIn(minZoomInt, maxZoomInt)
                    val activeTileDp = TILE_BASE_DP * 2.0.pow(nextZoom - activeTileZoom)
                    val activeN = (1 shl activeTileZoom).toDouble()
                    val (cx, cy) = latLngToTileCoords(currentLat, currentLng, activeTileZoom)
                    val panXdp = pan.x / density.density
                    val panYdp = pan.y / density.density
                    val newX = cx - (panXdp / activeTileDp)
                    val newY = (cy - (panYdp / activeTileDp)).coerceIn(0.05, activeN - 0.05)
                    val (newLat, newLng) = tileCoordsToLatLng(newX, newY, activeTileZoom)
                    onCameraMoved(newLat, normalizeLongitude(newLng), nextZoom)
                }
            }
            .testTag("interactive_street_tile_map")
    ) {
        val viewportW = maxWidth
        val viewportH = maxHeight
        val (centerTileX, centerTileY) = latLngToTileCoords(centerLat, centerLng, tileZoom)

        // Proactive background pre-buffering for pan margin + next zoom-in + zoom-out levels
        val anchorTileX = floor(centerTileX).toInt()
        val anchorTileY = floor(centerTileY).toInt()
        LaunchedEffect(streetLayer, tileZoom, anchorTileX, anchorTileY, viewportW, viewportH) {
            delay(50L)
            val snapLat = currentLat
            val snapLng = currentLng
            val snapZoom = currentZoom

            fun enqueueTilesForZoom(z: Int, extraRing: Int) {
                if (z !in minZoomInt..maxZoomInt) return
                val zn = 1 shl z
                val zScaleDp = TILE_BASE_DP * 2.0.pow(snapZoom - z)
                val zHalfW = (viewportW.value / 2.0) / zScaleDp
                val zHalfH = (viewportH.value / 2.0) / zScaleDp
                val (zcx, zcy) = latLngToTileCoords(snapLat, snapLng, z)
                val zMinTx = floor(zcx - zHalfW).toInt() - extraRing
                val zMaxTx = ceil(zcx + zHalfW).toInt() + extraRing
                val zMinTy = (floor(zcy - zHalfH).toInt() - extraRing).coerceIn(0, zn - 1)
                val zMaxTy = (ceil(zcy + zHalfH).toInt() + extraRing).coerceIn(0, zn - 1)
                for (tx in zMinTx..zMaxTx) {
                    val wtx = ((tx % zn) + zn) % zn
                    for (ty in zMinTy..zMaxTy) {
                        val url = buildTileUrl(streetLayer, z, wtx, ty, useOsmFallback = false)
                        val req = ImageRequest.Builder(context)
                            .data(url)
                            .memoryCacheKey(url)
                            .diskCacheKey(url)
                            .memoryCachePolicy(CachePolicy.ENABLED)
                            .diskCachePolicy(CachePolicy.ENABLED)
                            .addHeader("User-Agent", "AutoSpotter/1.0 (Android)")
                            .build()
                        tileImageLoader.enqueue(req)
                    }
                }
            }

            // Keep 2-tile pan ring around current zoom
            enqueueTilesForZoom(tileZoom, extraRing = 2)
            // Pre-buffer next zoom-in level around viewport center so zooming in is instant
            enqueueTilesForZoom(tileZoom + 1, extraRing = 0)
            // Pre-buffer parent zoom-out levels for smooth fallback
            enqueueTilesForZoom(tileZoom - 1, extraRing = 1)
            enqueueTilesForZoom(tileZoom - 2, extraRing = 0)
        }

        // Architectural #FFFFFF canvas grid under street tiles for instant visual continuity while offline
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = 48.dp.toPx()
            var x = step
            while (x < size.width) {
                drawLine(
                    color = HairlineBorder.copy(alpha = 0.5f),
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = 1.dp.toPx()
                )
                x += step
            }
            var y = step
            while (y < size.height) {
                drawLine(
                    color = HairlineBorder.copy(alpha = 0.5f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
                y += step
            }
        }

        // Multi-Zoom Tile Pyramid: render cached grandparent (z-2) & parent (z-1) tiles underneath target (z)
        // so zooming in/out or panning never exposes blank white slots while HD tiles download.
        val renderZoomLayers = remember(tileZoom) {
            listOf(tileZoom - 2, tileZoom - 1, tileZoom)
                .filter { it in minZoomInt..maxZoomInt }
                .distinct()
                .sorted()
        }

        renderZoomLayers.forEach { layerZoom ->
            val isTargetLayer = layerZoom == tileZoom
            val layerN = 1 shl layerZoom
            val layerTileDp = TILE_BASE_DP * 2.0.pow(zoomLevel - layerZoom)
            val (layerCx, layerCy) = latLngToTileCoords(centerLat, centerLng, layerZoom)

            val halfTilesW = (viewportW.value / 2.0) / layerTileDp
            val halfTilesH = (viewportH.value / 2.0) / layerTileDp
            val visMinTx = floor(layerCx - halfTilesW).toInt()
            val visMaxTx = ceil(layerCx + halfTilesW).toInt()
            val visMinTy = floor(layerCy - halfTilesH).toInt().coerceIn(0, layerN - 1)
            val visMaxTy = ceil(layerCy + halfTilesH).toInt().coerceIn(0, layerN - 1)

            val bufferMargin = if (isTargetLayer) 1 else 0
            val minTx = visMinTx - bufferMargin
            val maxTx = visMaxTx + bufferMargin
            val minTy = (visMinTy - bufferMargin).coerceIn(0, layerN - 1)
            val maxTy = (visMaxTy + bufferMargin).coerceIn(0, layerN - 1)

            for (tx in minTx..maxTx) {
                val wrappedTx = ((tx % layerN) + layerN) % layerN
                for (ty in minTy..maxTy) {
                    val screenX = viewportW / 2 + ((tx - layerCx) * layerTileDp).dp
                    val screenY = viewportH / 2 + ((ty - layerCy) * layerTileDp).dp
                    val tileKey = "${streetLayer.name}/$layerZoom/$wrappedTx/$ty"
                    val isVisibleTargetTile = isTargetLayer &&
                        tx in visMinTx..visMaxTx &&
                        ty in visMinTy..visMaxTy

                    key(tileKey) {
                        var useOsmFallback by remember { mutableStateOf(false) }
                        val tileUrl = buildTileUrl(streetLayer, layerZoom, wrappedTx, ty, useOsmFallback)
                        val request = remember(tileUrl) {
                            ImageRequest.Builder(context)
                                .data(tileUrl)
                                .memoryCacheKey(tileUrl)
                                .diskCacheKey(tileUrl)
                                .memoryCachePolicy(CachePolicy.ENABLED)
                                .diskCachePolicy(CachePolicy.ENABLED)
                                .addHeader("User-Agent", "AutoSpotter/1.0 (Android)")
                                .crossfade(false)
                                .build()
                        }

                        if (isVisibleTargetTile) {
                            DisposableEffect(tileKey) {
                                onDispose {
                                    activeLoadingTiles.remove(tileKey)
                                }
                            }
                        }

                        AsyncImage(
                            model = request,
                            imageLoader = tileImageLoader,
                            contentDescription = null,
                            contentScale = ContentScale.FillBounds,
                            onLoading = {
                                if (isVisibleTargetTile) {
                                    activeLoadingTiles[tileKey] = true
                                }
                            },
                            onSuccess = {
                                activeLoadingTiles.remove(tileKey)
                            },
                            onError = {
                                activeLoadingTiles.remove(tileKey)
                                if (!useOsmFallback && streetLayer == StreetMapLayer.STREETS) {
                                    useOsmFallback = true
                                }
                            },
                            modifier = Modifier
                                .offset(x = screenX, y = screenY)
                                .size((layerTileDp + 1.0).dp)
                        )
                    }
                }
            }
        }

        // Current User Live GPS Beacon
        if (userLocation != null) {
            val (ux, uy) = latLngToTileCoords(userLocation.latitude, userLocation.longitude, tileZoom)
            val userScreenX = viewportW / 2 + ((ux - centerTileX) * renderedTileDp).dp
            val userScreenY = viewportH / 2 + ((uy - centerTileY) * renderedTileDp).dp
            if (userScreenX in (-40).dp..(viewportW + 40.dp) &&
                userScreenY in (-40).dp..(viewportH + 40.dp)
            ) {
                Box(
                    modifier = Modifier
                        .offset(x = userScreenX - 18.dp, y = userScreenY - 18.dp)
                        .size(36.dp)
                        .testTag("map_user_gps_beacon"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(CobaltAccent.copy(alpha = 0.18f))
                    )
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(CobaltAccent)
                            .border(2.5.dp, PureWhite, CircleShape)
                    )
                }
            }
        }

        // Sightings pins (draw non-selected first, selected on top)
        val orderedSightings = sightings.sortedBy { it.carSpot.id == selectedSighting?.carSpot?.id }
        val clusterCounters = HashMap<String, Int>()

        orderedSightings.forEach { sighting ->
            val spot = sighting.carSpot
            val bucketKey = "${(spot.latitude * 10_000).toInt()}_${(spot.longitude * 10_000).toInt()}"
            val overlapIndex = clusterCounters.getOrDefault(bucketKey, 0)
            clusterCounters[bucketKey] = overlapIndex + 1

            val (px, py) = latLngToTileCoords(spot.latitude, spot.longitude, tileZoom)
            val jitterAngle = overlapIndex * 1.1
            val jitterRadiusDp = if (overlapIndex == 0) 0.0 else 14.0
            val pinX = viewportW / 2 + ((px - centerTileX) * renderedTileDp + cos(jitterAngle) * jitterRadiusDp).dp
            val pinY = viewportH / 2 + ((py - centerTileY) * renderedTileDp + sin(jitterAngle) * jitterRadiusDp).dp

            if (pinX in (-48).dp..(viewportW + 48.dp) && pinY in (-48).dp..(viewportH + 48.dp)) {
                val isSelected = selectedSighting?.carSpot?.id == spot.id
                val tierColor = Color(spot.rarityTier.colorHex)
                val pinSize = if (isSelected) 44.dp else 36.dp

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .offset(x = pinX - pinSize / 2, y = pinY - pinSize / 2)
                        .clickable { onSightingSelected(sighting) }
                        .testTag("map_pin_${spot.id}")
                ) {
                    Box(
                        modifier = Modifier
                            .size(pinSize)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isSelected -> InkPrimary
                                    sighting.isOwnSpot -> tierColor
                                    else -> PureWhite
                                }
                            )
                            .border(
                                width = if (sighting.isOwnSpot) 2.5.dp else 2.5.dp,
                                color = if (sighting.isOwnSpot) PureWhite else tierColor,
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (sighting.isOwnSpot) Icons.Default.DirectionsCar else Icons.Default.Person,
                            contentDescription = "${spot.make} ${spot.model} by ${sighting.spotterName}",
                            tint = if (isSelected || sighting.isOwnSpot) PureWhite else tierColor,
                            modifier = Modifier.size(if (isSelected) 20.dp else 16.dp)
                        )
                    }
                    if (isSelected || zoomLevel >= 13.5) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(PureWhite.copy(alpha = 0.94f))
                                .border(1.dp, HairlineBorder, RoundedCornerShape(6.dp))
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = spot.model,
                                color = InkPrimary,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * True Haversine Geographic Radar plotting sightings around the user's real GPS position
 * (or most recent sighting center) at actual compass bearings and log-scaled mile rings.
 */
@Composable
private fun TacticalRadarMapCanvas(
    sightings: List<RadarSighting>,
    userLocation: SpotCoordinates?,
    selectedSighting: RadarSighting?,
    onSightingClick: (RadarSighting) -> Unit
) {
    val refLat = userLocation?.latitude ?: sightings.firstOrNull()?.carSpot?.latitude ?: DEFAULT_LAT
    val refLng = userLocation?.longitude ?: sightings.firstOrNull()?.carSpot?.longitude ?: DEFAULT_LNG

    val sweepTransition = rememberInfiniteTransition(label = "radar_sweep")
    val sweepAngleDeg by sweepTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sweep_angle"
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(PureWhite)
            .testTag("tactical_radar_canvas")
    ) {
        val radarMaxRadiusDp = minOf(maxWidth, maxHeight) * 0.42f

        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxRadius = minOf(size.width, size.height) * 0.42f

            // Animated sweep line (flat muted accent)
            val sweepRad = Math.toRadians((sweepAngleDeg - 90f).toDouble())
            drawLine(
                color = CobaltAccent.copy(alpha = 0.3f),
                start = center,
                end = Offset(
                    x = center.x + (cos(sweepRad) * maxRadius).toFloat(),
                    y = center.y + (sin(sweepRad) * maxRadius).toFloat()
                ),
                strokeWidth = 2.dp.toPx()
            )

            // Concentric distance rings
            val ringCount = 3
            for (i in 1..ringCount) {
                val radius = (maxRadius / ringCount) * i
                drawCircle(
                    color = if (i == ringCount) HairlineStrong else HairlineBorder,
                    radius = radius,
                    center = center,
                    style = Stroke(width = 1.2.dp.toPx())
                )
            }

            // Crosshairs
            drawLine(
                color = HairlineBorder,
                start = Offset(center.x, center.y - maxRadius),
                end = Offset(center.x, center.y + maxRadius),
                strokeWidth = 1.dp.toPx()
            )
            drawLine(
                color = HairlineBorder,
                start = Offset(center.x - maxRadius, center.y),
                end = Offset(center.x + maxRadius, center.y),
                strokeWidth = 1.dp.toPx()
            )

            // Center User GPS pulse
            drawCircle(
                color = CobaltAccent.copy(alpha = 0.16f),
                radius = 18.dp.toPx(),
                center = center
            )
            drawCircle(
                color = CobaltAccent,
                radius = 6.dp.toPx(),
                center = center
            )
        }

        // Compass & ring labels
        Text(
            text = "N",
            color = InkMuted,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = -radarMaxRadiusDp - 10.dp)
        )
        Text(
            text = "5 mi",
            color = InkMuted,
            fontSize = 9.sp,
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = -(radarMaxRadiusDp * 0.34f) + 6.dp)
        )
        Text(
            text = "25 mi",
            color = InkMuted,
            fontSize = 9.sp,
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = -(radarMaxRadiusDp * 0.67f) + 6.dp)
        )
        Text(
            text = "100+ mi",
            color = InkMuted,
            fontSize = 9.sp,
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = -radarMaxRadiusDp + 8.dp)
        )

        // Sightings positioned using true compass bearing + scaled Haversine distance
        val ordered = sightings.sortedBy { it.carSpot.id == selectedSighting?.carSpot?.id }
        ordered.forEachIndexed { index, sighting ->
            val spot = sighting.carSpot
            val distMiles = LocationHelper.distanceMiles(refLat, refLng, spot.latitude, spot.longitude)
            val normalizedR = if (distMiles < 0.05) {
                // Distinct inner ring offsets for sightings right next to center
                0.14f + (index % 4) * 0.03f
            } else {
                (ln(1.0 + distMiles) / ln(1.0 + 150.0)).toFloat().coerceIn(0.18f, 0.94f)
            }
            val bearing = if (distMiles < 0.05) {
                (index * 65.0) * (PI / 180.0)
            } else {
                LocationHelper.bearingRadians(refLat, refLng, spot.latitude, spot.longitude)
            }

            // bearingRadians: 0 = North (up = negative Y), PI/2 = East (right = positive X)
            val offsetX = (sin(bearing) * radarMaxRadiusDp.value * normalizedR).dp
            val offsetY = (-cos(bearing) * radarMaxRadiusDp.value * normalizedR).dp

            val isSelected = selectedSighting?.carSpot?.id == spot.id
            val tierColor = Color(spot.rarityTier.colorHex)

            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(x = offsetX, y = offsetY)
                    .size(if (isSelected) 40.dp else 32.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            isSelected -> InkPrimary
                            sighting.isOwnSpot -> tierColor
                            else -> PureWhite
                        }
                    )
                    .border(
                        width = 2.dp,
                        color = if (sighting.isOwnSpot) PureWhite else tierColor,
                        shape = CircleShape
                    )
                    .clickable { onSightingClick(sighting) }
                    .testTag("radar_spot_${spot.id}"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (sighting.isOwnSpot) Icons.Default.DirectionsCar else Icons.Default.Person,
                    contentDescription = "${spot.make} ${spot.model}",
                    tint = if (isSelected || sighting.isOwnSpot) PureWhite else tierColor,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

private fun hasValidCoordinates(spot: CarSpot): Boolean {
    return (spot.latitude != 0.0 || spot.longitude != 0.0) &&
        spot.latitude in -90.0..90.0 &&
        spot.longitude in -180.0..180.0
}

private fun latLngToTileCoords(lat: Double, lng: Double, zoom: Int): Pair<Double, Double> {
    val clampedLat = lat.coerceIn(-85.05112878, 85.05112878)
    val latRad = Math.toRadians(clampedLat)
    val n = (1 shl zoom).toDouble()
    val x = ((lng + 180.0) / 360.0) * n
    val y = (1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0 * n
    return x to y
}

private fun tileCoordsToLatLng(x: Double, y: Double, zoom: Int): Pair<Double, Double> {
    val n = (1 shl zoom).toDouble()
    val lng = (x / n) * 360.0 - 180.0
    val latRad = atan(sinh(PI * (1.0 - 2.0 * y / n)))
    val lat = Math.toDegrees(latRad).coerceIn(-85.0, 85.0)
    return lat to lng
}

private fun normalizeLongitude(lng: Double): Double {
    var result = (lng + 180.0) % 360.0
    if (result < 0.0) result += 360.0
    return result - 180.0
}

private fun formatDistanceMiles(miles: Double): String {
    return when {
        miles < 0.2 -> "Nearby"
        miles < 10.0 -> String.format(Locale.US, "%.1f mi", miles)
        else -> String.format(Locale.US, "%.0f mi", miles)
    }
}

private fun formatSightingAgo(timestampMs: Long): String {
    if (timestampMs <= 0L) return "Recent"
    val diff = (System.currentTimeMillis() - timestampMs).coerceAtLeast(0L)
    val minutes = TimeUnit.MILLISECONDS.toMinutes(diff)
    val hours = TimeUnit.MILLISECONDS.toHours(diff)
    val days = TimeUnit.MILLISECONDS.toDays(diff)
    return when {
        minutes < 1 -> "Just now"
        minutes < 60 -> "${minutes}m ago"
        hours < 24 -> "${hours}h ago"
        days < 7 -> "${days}d ago"
        else -> "${days / 7}w ago"
    }
}
