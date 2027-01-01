package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import android.util.Log
import com.example.BuildConfig
import android.util.Size
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay
import com.example.model.SpotEconomyConfig
import com.example.ui.CarSpotterViewModel
import com.example.ui.components.SpotAnalysisSkeletonCard
import com.example.ui.components.TactilePrimaryButton
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CobaltAccent
import com.example.ui.theme.CobaltAccentDark
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.OutfitDisplayFont
import com.example.ui.theme.PorcelainSurface
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RacingRed
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

private const val TAG = "CameraCaptureScreen"

@Composable
fun CameraCaptureScreen(
    viewModel: CarSpotterViewModel
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val isAnalyzing by viewModel.isAnalyzing.collectAsStateWithLifecycle()
    val scanningText by viewModel.scanningStepText.collectAsStateWithLifecycle()
    val userWallet by viewModel.userWallet.collectAsStateWithLifecycle()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    var cameraSelector by remember { mutableStateOf(CameraSelector.DEFAULT_BACK_CAMERA) }
    var imageCapture: ImageCapture? by remember { mutableStateOf(null) }
    var activeCamera: Camera? by remember { mutableStateOf(null) }
    var isTorchEnabled by remember { mutableStateOf(false) }
    var showControlsModal by remember { mutableStateOf(false) }

    val imageProcessingExecutor = remember { Executors.newSingleThreadExecutor() }
    DisposableEffect(Unit) {
        onDispose {
            imageProcessingExecutor.shutdown()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val camGranted = perms[Manifest.permission.CAMERA]
            ?: (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
        hasCameraPermission = camGranted
        val locGranted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (locGranted) {
            viewModel.refreshUserLocation()
        }
        if (!camGranted) {
            Toast.makeText(context, "Camera permission needed for live vehicle capture", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            withFrameNanos { }
            delay(350L)
            if (!hasCameraPermission && lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                permissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.CAMERA,
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PureWhite)
            .testTag("camera_capture_screen")
    ) {
        if (hasCameraPermission) {
            val previewView = remember {
                PreviewView(context).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                }
            }

            DisposableEffect(previewView, cameraSelector, lifecycleOwner) {
                var isDisposed = false
                var boundProvider: ProcessCameraProvider? = null
                var boundPreview: Preview? = null
                var boundCapture: ImageCapture? = null

                val bindRunnable = Runnable {
                    if (isDisposed || !lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                        return@Runnable
                    }
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                    cameraProviderFuture.addListener({
                        if (isDisposed || !lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                            return@addListener
                        }
                        try {
                            val cameraProvider = cameraProviderFuture.get()
                            boundProvider = cameraProvider

                            val preview = Preview.Builder().build().also {
                                it.setSurfaceProvider(previewView.surfaceProvider)
                            }
                            boundPreview = preview

                            val resolutionSelector = ResolutionSelector.Builder()
                                .setResolutionStrategy(
                                    ResolutionStrategy(
                                        Size(1280, 960),
                                        ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                                    )
                                )
                                .build()

                            val capture = ImageCapture.Builder()
                                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                                .setResolutionSelector(resolutionSelector)
                                .build()
                            boundCapture = capture
                            imageCapture = capture

                            val targetSelector = when {
                                cameraProvider.hasCamera(cameraSelector) -> cameraSelector
                                cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) -> CameraSelector.DEFAULT_BACK_CAMERA
                                cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) -> CameraSelector.DEFAULT_FRONT_CAMERA
                                else -> cameraSelector
                            }

                            cameraProvider.unbindAll()
                            activeCamera = cameraProvider.bindToLifecycle(
                                lifecycleOwner,
                                targetSelector,
                                preview,
                                capture
                            )
                            if (BuildConfig.DEBUG) {
                                Log.d(TAG, "CameraX successfully bound to PreviewView with lens: $targetSelector")
                            }
                        } catch (exc: Exception) {
                            Log.e(TAG, "Camera use case binding failed", exc)
                        }
                    }, ContextCompat.getMainExecutor(context))
                }

                // Defer camera HAL binding until after PreviewView lays out so initial SurfaceSyncGroup completes promptly
                previewView.post(bindRunnable)

                onDispose {
                    isDisposed = true
                    previewView.removeCallbacks(bindRunnable)
                    val provider = boundProvider
                    val previewToUnbind = boundPreview
                    val captureToUnbind = boundCapture
                    if (provider != null) {
                        try {
                            when {
                                previewToUnbind != null && captureToUnbind != null ->
                                    provider.unbind(previewToUnbind, captureToUnbind)
                                previewToUnbind != null -> provider.unbind(previewToUnbind)
                                captureToUnbind != null -> provider.unbind(captureToUnbind)
                            }
                        } catch (e: Exception) {
                            Log.w(TAG, "Camera unbind warning: ${e.message}")
                        }
                    }
                    imageCapture = null
                    activeCamera = null
                    isTorchEnabled = false
                }
            }

            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { previewView }
            )
        } else {
            // Crisp Camera Permission Card (max-w-md, p-6, single primary CTA)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(PureWhite)
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                    modifier = Modifier
                        .widthIn(max = 448.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(CardSurface)
                        .border(1.dp, HairlineBorder, RoundedCornerShape(8.dp))
                        .padding(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CameraAlt,
                        contentDescription = null,
                        tint = CobaltAccent,
                        modifier = Modifier.size(30.dp)
                    )
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Camera Access Required",
                            fontFamily = OutfitDisplayFont,
                            color = InkPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.4).sp
                        )
                        Text(
                            text = "Enable camera access to identify real cars in your surroundings.",
                            color = InkMuted,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                    TactilePrimaryButton(
                        onClick = {
                            permissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.CAMERA,
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Grant Camera Permission", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                }
            }
        }

        // Clean White Reticle Viewfinder Overlay
        if (hasCameraPermission) {
            CameraViewfinderHUD(isAnalyzing = isAnalyzing)
        }

        // Minimal Top HUD: ONLY single key stat top-left + single Menu/Controls icon top-right (16.dp edge padding)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(CardSurface.copy(alpha = 0.96f))
                    .border(
                        1.dp,
                        if (userWallet.remainingSnapsToday == 0) RacingRed.copy(alpha = 0.55f) else HairlineBorder,
                        RoundedCornerShape(6.dp)
                    )
                    .clickable { viewModel.openPassShop() }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("camera_open_shop_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Stars,
                    contentDescription = null,
                    tint = if (userWallet.remainingSnapsToday == 0) RacingRed else CobaltAccent,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "${userWallet.remainingSnapsToday}/${userWallet.totalDailyLimit} Snaps • ${userWallet.coinBalance} Coins",
                    color = if (userWallet.remainingSnapsToday == 0) RacingRed else InkPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }

            IconButton(
                onClick = { showControlsModal = true },
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(CardSurface.copy(alpha = 0.96f))
                    .border(1.dp, HairlineBorder, RoundedCornerShape(6.dp))
                    .testTag("camera_menu_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Tune,
                    contentDescription = "Camera controls and settings",
                    tint = InkPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Content-shaped Skeleton Loader during Vehicle Analysis
        if (isAnalyzing) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(PureWhite.copy(alpha = 0.78f)),
                contentAlignment = Alignment.Center
            ) {
                SpotAnalysisSkeletonCard(
                    statusLabel = scanningText,
                    modifier = Modifier
                        .widthIn(max = 448.dp)
                        .fillMaxWidth(0.88f)
                        .padding(16.dp)
                )
            }
        }

        // Bottom Capture Dock (16.dp edge padding, zero floating hint clutter)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (userWallet.remainingSnapsToday <= 0) {
                Card(
                    modifier = Modifier
                        .widthIn(max = 448.dp)
                        .fillMaxWidth()
                        .testTag("daily_limit_reached_dock"),
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(containerColor = CardSurface.copy(alpha = 0.98f)),
                    border = androidx.compose.foundation.BorderStroke(1.dp, HairlineBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Daily Snap Limit Reached",
                            fontFamily = OutfitDisplayFont,
                            color = RacingRed,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Unlock extra snaps with earned Spot Coins or check back tomorrow.",
                            color = InkMuted,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                        val singleBooster = SpotEconomyConfig.snapBoosterPacks.first()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (userWallet.coinBalance >= singleBooster.coinCost) {
                                TextButton(
                                    onClick = { viewModel.buySnapBoosterWithCoins(singleBooster) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("quick_refill_snap_button")
                                ) {
                                    Text(
                                        "+1 Snap (${singleBooster.coinCost} Coins)",
                                        color = InkPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        style = TextStyle(fontFeatureSettings = "tnum")
                                    )
                                }
                            }
                            TactilePrimaryButton(
                                onClick = { viewModel.openPassShop() },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dock_open_pass_shop_button")
                            ) {
                                Text("Snaps & Coins", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            ShutterButton(
                onClick = {
                    if (viewModel.beginCapture()) {
                        captureRealTimeImage(
                            context = context,
                            imageCapture = imageCapture,
                            processingExecutor = imageProcessingExecutor,
                            onCaptured = { filePath, bitmap ->
                                viewModel.snapCar(photoUri = filePath, bitmap = bitmap)
                            },
                            onError = { errMsg ->
                                viewModel.snapCar(photoUri = null, bitmap = null, captureError = errMsg)
                            }
                        )
                    }
                },
                isAnalyzing = isAnalyzing
            )
        }
    }

    if (showControlsModal) {
        CameraControlsModal(
            isTorchEnabled = isTorchEnabled,
            isFrontCamera = cameraSelector == CameraSelector.DEFAULT_FRONT_CAMERA,
            remainingSnapsToday = userWallet.remainingSnapsToday,
            totalDailyLimit = userWallet.totalDailyLimit,
            coinBalance = userWallet.coinBalance,
            onToggleTorch = {
                val next = !isTorchEnabled
                isTorchEnabled = next
                activeCamera?.cameraControl?.enableTorch(next)
            },
            onSwitchCamera = {
                cameraSelector = if (cameraSelector == CameraSelector.DEFAULT_BACK_CAMERA) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }
            },
            onOpenWallet = {
                showControlsModal = false
                viewModel.openPassShop()
            },
            onDismiss = { showControlsModal = false }
        )
    }
}

@Composable
private fun CameraControlsModal(
    isTorchEnabled: Boolean,
    isFrontCamera: Boolean,
    remainingSnapsToday: Int,
    totalDailyLimit: Int,
    coinBalance: Int,
    onToggleTorch: () -> Unit,
    onSwitchCamera: () -> Unit,
    onOpenWallet: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 448.dp)
                .fillMaxWidth(0.92f)
                .clip(RoundedCornerShape(8.dp))
                .border(1.dp, HairlineBorder, RoundedCornerShape(8.dp))
                .testTag("camera_controls_modal"),
            color = CardSurface,
            shadowElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "SPOTTER CONTROLS",
                            color = CobaltAccent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.9.sp
                        )
                        Text(
                            text = "Camera & Scan Menu",
                            fontFamily = OutfitDisplayFont,
                            color = InkPrimary,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.4).sp
                        )
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("close_camera_controls_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close controls",
                            tint = InkSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                HorizontalDivider(thickness = 1.dp, color = HairlineBorder)

                // Secondary ghost controls for hardware options
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        onClick = onToggleTorch,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("torch_toggle_button")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = if (isTorchEnabled) Icons.Default.FlashOn else Icons.Default.FlashOff,
                                    contentDescription = null,
                                    tint = if (isTorchEnabled) RacingRed else InkPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Camera Flash / Torch",
                                    color = InkPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Text(
                                text = if (isTorchEnabled) "ON" else "OFF",
                                color = if (isTorchEnabled) RacingRed else InkMuted,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    TextButton(
                        onClick = onSwitchCamera,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("camera_switch_button")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Cameraswitch,
                                    contentDescription = null,
                                    tint = InkPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Switch Camera Lens",
                                    color = InkPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Text(
                                text = if (isFrontCamera) "Front" else "Rear",
                                color = InkMuted,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                HorizontalDivider(thickness = 1.dp, color = HairlineBorder)

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "HOW SPOTTING WORKS",
                        color = InkMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                    Text(
                        text = "Center a real vehicle inside the brackets and press Capture. AI anti-cheat verifies live photography and awards 10–100 Spot Coins based on rarity. Failed shots never consume a daily snap.",
                        color = InkSecondary,
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    )
                }

                TactilePrimaryButton(
                    onClick = onOpenWallet,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Stars,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Snaps & Coins ($remainingSnapsToday/$totalDailyLimit • $coinBalance Coins)",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }
            }
        }
    }
}

@Composable
fun ShutterButton(
    onClick: () -> Unit,
    isAnalyzing: Boolean
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val lipHeight by animateDpAsState(
        targetValue = if (isAnalyzing || isPressed) 0.dp else 4.dp,
        label = "shutter_lip"
    )
    val pressOffset by animateDpAsState(
        targetValue = if (!isAnalyzing && isPressed) 4.dp else 0.dp,
        label = "shutter_press"
    )

    Box(
        modifier = Modifier
            .padding(top = pressOffset)
            .size(width = 76.dp, height = 76.dp)
            .clip(CircleShape)
            .background(CobaltAccentDark)
            .padding(bottom = lipHeight)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = !isAnalyzing,
                role = Role.Button,
                onClick = onClick
            )
            .testTag("shutter_button"),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(if (isAnalyzing) InkMuted else CobaltAccent)
                .border(3.dp, PureWhite, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.CameraAlt,
                contentDescription = "Snap Car",
                tint = PureWhite,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

@Composable
fun CameraViewfinderHUD(isAnalyzing: Boolean) {
    val infiniteTransition = rememberInfiniteTransition(label = "scan_line")
    val scanY by infiniteTransition.animateFloat(
        initialValue = 0.2f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scan_y"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height

        val boxWidth = width * 0.84f
        val boxHeight = height * 0.44f
        val left = (width - boxWidth) / 2f
        val top = (height - boxHeight) / 2f - 24f
        val right = left + boxWidth
        val bottom = top + boxHeight
        val cornerLen = 36f
        val bracketColor = if (isAnalyzing) CobaltAccent else PureWhite.copy(alpha = 0.92f)

        drawLine(bracketColor, Offset(left, top), Offset(left + cornerLen, top), strokeWidth = 5f)
        drawLine(bracketColor, Offset(left, top), Offset(left, top + cornerLen), strokeWidth = 5f)

        drawLine(bracketColor, Offset(right, top), Offset(right - cornerLen, top), strokeWidth = 5f)
        drawLine(bracketColor, Offset(right, top), Offset(right, top + cornerLen), strokeWidth = 5f)

        drawLine(bracketColor, Offset(left, bottom), Offset(left + cornerLen, bottom), strokeWidth = 5f)
        drawLine(bracketColor, Offset(left, bottom), Offset(left, bottom - cornerLen), strokeWidth = 5f)

        drawLine(bracketColor, Offset(right, bottom), Offset(right - cornerLen, bottom), strokeWidth = 5f)
        drawLine(bracketColor, Offset(right, bottom), Offset(right, bottom - cornerLen), strokeWidth = 5f)

        val cx = width / 2f
        val cy = top + boxHeight / 2f
        val reticleLen = 14f
        drawCircle(
            color = bracketColor.copy(alpha = 0.5f),
            radius = 28f,
            center = Offset(cx, cy),
            style = Stroke(width = 2f)
        )
        drawLine(bracketColor, Offset(cx - reticleLen, cy), Offset(cx + reticleLen, cy), strokeWidth = 2f)
        drawLine(bracketColor, Offset(cx, cy - reticleLen), Offset(cx, cy + reticleLen), strokeWidth = 2f)

        if (isAnalyzing) {
            val laserY = top + (boxHeight * scanY)
            drawLine(
                color = CobaltAccent,
                start = Offset(left, laserY),
                end = Offset(right, laserY),
                strokeWidth = 3f
            )
        }
    }
}

private fun captureRealTimeImage(
    context: Context,
    imageCapture: ImageCapture?,
    processingExecutor: ExecutorService,
    onCaptured: (filePath: String, bitmap: Bitmap) -> Unit,
    onError: (String) -> Unit
) {
    if (imageCapture == null) {
        Log.e(TAG, "ImageCapture is not initialized yet")
        onError("Camera is still warming up. Please tap again in a moment.")
        return
    }

    val mainExecutor = ContextCompat.getMainExecutor(context)

    imageCapture.takePicture(
        processingExecutor,
        object : ImageCapture.OnImageCapturedCallback() {
            override fun onCaptureSuccess(imageProxy: ImageProxy) {
                try {
                    val rotationDegrees = imageProxy.imageInfo.rotationDegrees
                    val rawBitmap = imageProxy.toBitmap()
                    imageProxy.close()

                    val rotatedBitmap = if (rotationDegrees != 0) {
                        val matrix = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
                        Bitmap.createBitmap(rawBitmap, 0, 0, rawBitmap.width, rawBitmap.height, matrix, true)
                    } else {
                        rawBitmap
                    }

                    val maxDim = 1080
                    val scale = minOf(maxDim.toFloat() / rotatedBitmap.width, maxDim.toFloat() / rotatedBitmap.height, 1.0f)
                    val finalBitmap = if (scale < 1.0f) {
                        Bitmap.createScaledBitmap(
                            rotatedBitmap,
                            (rotatedBitmap.width * scale).toInt().coerceAtLeast(1),
                            (rotatedBitmap.height * scale).toInt().coerceAtLeast(1),
                            true
                        )
                    } else {
                        rotatedBitmap
                    }

                    val photoFile = File(context.filesDir, "carspot_${System.currentTimeMillis()}.jpg")
                    FileOutputStream(photoFile).use { out ->
                        finalBitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
                    }

                    if (BuildConfig.DEBUG) {
                        Log.d(TAG, "Processed image saved: ${photoFile.absolutePath}, ${finalBitmap.width}x${finalBitmap.height}")
                    }
                    mainExecutor.execute {
                        onCaptured(photoFile.absolutePath, finalBitmap)
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error processing captured image: ${e.message}", e)
                    mainExecutor.execute {
                        onError("Failed to process captured image: ${e.message}")
                    }
                }
            }

            override fun onError(exception: ImageCaptureException) {
                Log.e(TAG, "Camera capture failed: ${exception.message}", exception)
                mainExecutor.execute {
                    onError("Camera capture failed: ${exception.message}")
                }
            }
        }
    )
}
