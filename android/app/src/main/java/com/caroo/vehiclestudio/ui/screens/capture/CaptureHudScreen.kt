package com.caroo.vehiclestudio.ui.screens.capture

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.caroo.vehiclestudio.ui.theme.AccentPrimary
import com.caroo.vehiclestudio.ui.theme.AccentTrack
import com.caroo.vehiclestudio.ui.theme.BorderSubtle
import com.caroo.vehiclestudio.ui.theme.CanvasBg
import com.caroo.vehiclestudio.ui.theme.JetBrainsMonoFamily
import com.caroo.vehiclestudio.ui.theme.OnAccent
import com.caroo.vehiclestudio.ui.theme.SurfaceGlass
import com.caroo.vehiclestudio.ui.theme.SurfaceGlassFallback
import com.caroo.vehiclestudio.ui.theme.TextMuted
import com.caroo.vehiclestudio.ui.theme.TextPrimary
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import dev.chrisbanes.haze.hazeChild
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private const val MAX_CAPTURE_SECONDS = 45

@Composable
fun CaptureHudScreen(
    onClose: () -> Unit,
    onSubmitScan: (vehicleType: String, make: String, model: String, bodyStyle: String, confidence: Double) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val hazeState = remember { HazeState() }
    val glassBg = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) SurfaceGlass else SurfaceGlassFallback

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    var vehicleType by remember { mutableStateOf("car") }
    var isRecording by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var showReviewSheet by remember { mutableStateOf(false) }
    var lastDurationSec by remember { mutableStateOf(45) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            lastDurationSec = 48
            showReviewSheet = true
        }
    }

    // 45s radial progress timer while recording
    LaunchedEffect(isRecording) {
        if (!isRecording) return@LaunchedEffect
        progress = 0f
        val stepMs = 100L
        val totalMs = MAX_CAPTURE_SECONDS * 1000L
        var elapsed = 0L
        while (isRecording && elapsed < totalMs) {
            delay(stepMs)
            elapsed += stepMs
            progress = (elapsed.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
            lastDurationSec = (elapsed / 1000L).toInt().coerceAtLeast(1)
        }
        if (isRecording && elapsed >= totalMs) {
            isRecording = false
            showReviewSheet = true
        }
    }

    val guidanceBanner = when {
        isRecording && progress < 0.35f -> "Move slowly around the front fender • Keep steady"
        isRecording && progress < 0.7f -> "Continue past the rear quarter • Avoid glare"
        isRecording -> "Closing 360° loop • Almost done"
        else -> "Center your ${vehicleType} inside the outline & walk 360° (45–60s)"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasBg)
    ) {
        // CameraX Preview or Dark Studio Viewfinder Fallback
        Box(
            modifier = Modifier
                .fillMaxSize()
                .haze(state = hazeState)
        ) {
            if (hasCameraPermission) {
                AndroidView(
                    factory = { ctx ->
                        val previewView = PreviewView(ctx).apply {
                            scaleType = PreviewView.ScaleType.FILL_CENTER
                        }
                        val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                        cameraProviderFuture.addListener({
                            runCatching {
                                val provider = cameraProviderFuture.get()
                                val preview = Preview.Builder().build().also {
                                    it.surfaceProvider = previewView.surfaceProvider
                                }
                                provider.unbindAll()
                                provider.bindToLifecycle(
                                    lifecycleOwner,
                                    CameraSelector.DEFAULT_BACK_CAMERA,
                                    preview
                                )
                            }
                        }, ContextCompat.getMainExecutor(ctx))
                        previewView
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                // Studio wireframe camera fallback for emulators / denied permission
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(Color(0xFF151C28), CanvasBg),
                                radius = 900f
                            )
                        )
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val step = 64f
                        var x = 0f
                        while (x < size.width) {
                            drawLine(
                                color = BorderSubtle.copy(alpha = 0.4f),
                                start = Offset(x, 0f),
                                end = Offset(x, size.height),
                                strokeWidth = 1f
                            )
                            x += step
                        }
                        var y = 0f
                        while (y < size.height) {
                            drawLine(
                                color = BorderSubtle.copy(alpha = 0.4f),
                                start = Offset(0f, y),
                                end = Offset(size.width, y),
                                strokeWidth = 1f
                            )
                            y += step
                        }
                    }
                    Text(
                        text = "SIMULATED VIEWFINDER • GRANT CAMERA FOR LIVE FEED",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        color = TextMuted,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(top = 240.dp)
                    )
                }
            }

            // Translucent Vehicle Silhouette Guide Overlay
            CaptureSilhouetteGuide(
                vehicleType = vehicleType,
                isRecording = isRecording,
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth(0.84f)
                    .height(210.dp)
            )
        }

        // Top Floating Glass Bar + Single-line Guidance Banner
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Close
                Surface(
                    shape = CircleShape,
                    color = glassBg,
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .hazeChild(state = hazeState)
                        .clickable(onClick = onClose)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close capture", tint = TextPrimary)
                    }
                }

                // Car | Bike Toggle
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(glassBg)
                        .border(1.dp, BorderSubtle, CircleShape)
                        .hazeChild(state = hazeState)
                        .padding(3.dp)
                ) {
                    listOf(
                        Triple("car", "Car", Icons.Rounded.DirectionsCar),
                        Triple("bike", "Bike", Icons.Rounded.TwoWheeler)
                    ).forEach { (type, label, icon) ->
                        val active = vehicleType == type
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (active) AccentPrimary else Color.Transparent)
                                .clickable(enabled = !isRecording) { vehicleType = type }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (active) OnAccent else TextMuted,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (active) OnAccent else TextMuted
                            )
                        }
                    }
                }

                // Gallery Upload button
                Surface(
                    shape = CircleShape,
                    color = glassBg,
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier
                        .clip(CircleShape)
                        .hazeChild(state = hazeState)
                        .clickable {
                            galleryLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.PhotoLibrary,
                            contentDescription = "Gallery Upload",
                            tint = TextPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Gallery",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                    }
                }
            }

            // Single-line Guidance Banner
            Surface(
                shape = CircleShape,
                color = glassBg,
                border = BorderStroke(1.dp, if (isRecording) AccentPrimary.copy(alpha = 0.6f) else BorderSubtle),
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .hazeChild(state = hazeState)
            ) {
                Text(
                    text = guidanceBanner,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }

        // Bottom Shutter with 45–60s Radial Progress Ring
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (isRecording) {
                    val elapsed = (progress * MAX_CAPTURE_SECONDS).roundToInt()
                    "REC • ${elapsed}s / ${MAX_CAPTURE_SECONDS}s  (TAP TO FINISH)"
                } else {
                    "TAP SHUTTER TO START 360° SCAN"
                },
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.sp,
                color = if (isRecording) AccentTrack else TextMuted
            )

            Spacer(modifier = Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .size(88.dp)
                    .clip(CircleShape)
                    .clickable {
                        if (!isRecording) {
                            isRecording = true
                        } else {
                            isRecording = false
                            showReviewSheet = true
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        color = BorderSubtle,
                        style = Stroke(width = 6.dp.toPx())
                    )
                    if (isRecording || progress > 0f) {
                        drawArc(
                            color = AccentPrimary,
                            startAngle = -90f,
                            sweepAngle = 360f * progress,
                            useCenter = false,
                            style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round),
                            topLeft = Offset(3.dp.toPx(), 3.dp.toPx()),
                            size = Size(size.width - 6.dp.toPx(), size.height - 6.dp.toPx())
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(if (isRecording) 34.dp else 64.dp)
                        .clip(if (isRecording) RoundedCornerShape(10.dp) else CircleShape)
                        .background(if (isRecording) AccentTrack else TextPrimary)
                )
            }
        }
    }

    if (showReviewSheet) {
        PreScanReviewSheet(
            vehicleType = vehicleType,
            captureSeconds = lastDurationSec,
            onStartReconstruction = { make, model, bodyStyle, confidence ->
                showReviewSheet = false
                onSubmitScan(vehicleType, make, model, bodyStyle, confidence)
            },
            onRetake = {
                showReviewSheet = false
                progress = 0f
                isRecording = false
            }
        )
    }
}

@Composable
private fun CaptureSilhouetteGuide(
    vehicleType: String,
    isRecording: Boolean,
    modifier: Modifier = Modifier
) {
    val strokeColor = if (isRecording) AccentPrimary.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.55f)
    val dash = PathEffect.dashPathEffect(floatArrayOf(18f, 14f), 0f)

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        if (vehicleType == "car") {
            val outline = Path().apply {
                moveTo(w * 0.08f, h * 0.72f)
                lineTo(w * 0.12f, h * 0.48f)
                lineTo(w * 0.28f, h * 0.42f)
                lineTo(w * 0.40f, h * 0.20f)
                lineTo(w * 0.74f, h * 0.20f)
                lineTo(w * 0.86f, h * 0.48f)
                lineTo(w * 0.92f, h * 0.58f)
                lineTo(w * 0.90f, h * 0.72f)
                close()
            }
            drawPath(
                path = outline,
                color = strokeColor,
                style = Stroke(width = 3.dp.toPx(), pathEffect = dash)
            )
            listOf(0.25f, 0.75f).forEach { cx ->
                drawCircle(
                    color = strokeColor,
                    radius = h * 0.14f,
                    center = Offset(w * cx, h * 0.72f),
                    style = Stroke(width = 2.dp.toPx(), pathEffect = dash)
                )
            }
        } else {
            listOf(0.26f, 0.74f).forEach { cx ->
                drawCircle(
                    color = strokeColor,
                    radius = h * 0.20f,
                    center = Offset(w * cx, h * 0.66f),
                    style = Stroke(width = 3.dp.toPx(), pathEffect = dash)
                )
            }
            val frame = Path().apply {
                moveTo(w * 0.26f, h * 0.66f)
                lineTo(w * 0.40f, h * 0.30f)
                lineTo(w * 0.62f, h * 0.30f)
                lineTo(w * 0.74f, h * 0.66f)
            }
            drawPath(
                path = frame,
                color = strokeColor,
                style = Stroke(width = 3.dp.toPx(), pathEffect = dash)
            )
        }
    }
}
