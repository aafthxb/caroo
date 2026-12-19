package com.caroo.vehiclestudio.ui.screens.capture

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.caroo.vehiclestudio.ui.theme.CarooSpacing
import com.caroo.vehiclestudio.ui.theme.CycloramaLitCenter
import com.caroo.vehiclestudio.ui.theme.ErrorColor
import com.caroo.vehiclestudio.ui.theme.OnPrimary
import com.caroo.vehiclestudio.ui.theme.OnSurface
import com.caroo.vehiclestudio.ui.theme.OnSurfaceVariant
import com.caroo.vehiclestudio.ui.theme.Outline
import com.caroo.vehiclestudio.ui.theme.Primary
import com.caroo.vehiclestudio.ui.theme.Surface as ObsidianSurface
import com.caroo.vehiclestudio.ui.theme.SurfaceContainerHigh
import com.caroo.vehiclestudio.ui.theme.tabularNums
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
    val pillBg = SurfaceContainerHigh.copy(alpha = 0.92f)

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
    var lastDurationSec by remember { mutableIntStateOf(45) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            lastDurationSec = 48
            showReviewSheet = true
        }
    }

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
        isRecording && progress < 0.35f -> "Move slowly around the front fender"
        isRecording && progress < 0.7f -> "Continue past the rear quarter"
        isRecording -> "Closing 360° loop"
        else -> "Center your $vehicleType inside the guide and walk 360°"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianSurface)
    ) {
        // CameraX Preview or Dark Studio Viewfinder Fallback
        Box(modifier = Modifier.fillMaxSize()) {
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
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(CycloramaLitCenter, ObsidianSurface),
                                radius = 900f
                            )
                        )
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val step = 64f
                        var x = 0f
                        while (x < size.width) {
                            drawLine(
                                color = Outline.copy(alpha = 0.4f),
                                start = Offset(x, 0f),
                                end = Offset(x, size.height),
                                strokeWidth = 1f
                            )
                            x += step
                        }
                        var y = 0f
                        while (y < size.height) {
                            drawLine(
                                color = Outline.copy(alpha = 0.4f),
                                start = Offset(0f, y),
                                end = Offset(size.width, y),
                                strokeWidth = 1f
                            )
                            y += step
                        }
                    }
                    Text(
                        text = "Simulated viewfinder — grant camera for live feed",
                        style = MaterialTheme.typography.bodySmall,
                        color = OnSurfaceVariant,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(top = 240.dp)
                    )
                }
            }

            CaptureSilhouetteGuide(
                vehicleType = vehicleType,
                isRecording = isRecording,
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth(0.84f)
                    .height(210.dp)
            )
        }

        // Top Floating Tonal Controls (no blur / no haze)
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = CarooSpacing.lg, vertical = CarooSpacing.md),
            verticalArrangement = Arrangement.spacedBy(CarooSpacing.md)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(pillBg)
                        .clickable(onClick = onClose),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close capture",
                        tint = OnSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(pillBg)
                        .padding(CarooSpacing.xs),
                    horizontalArrangement = Arrangement.spacedBy(CarooSpacing.xs)
                ) {
                    listOf(
                        Triple("car", "Car", Icons.Rounded.DirectionsCar),
                        Triple("bike", "Bike", Icons.Rounded.TwoWheeler)
                    ).forEach { (type, label, icon) ->
                        val active = vehicleType == type
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (active) Primary else Color.Transparent)
                                .clickable(enabled = !isRecording) { vehicleType = type }
                                .padding(horizontal = CarooSpacing.md, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(CarooSpacing.xs)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (active) OnPrimary else OnSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) OnPrimary else OnSurfaceVariant
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(pillBg)
                        .clickable {
                            galleryLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        }
                        .padding(horizontal = CarooSpacing.md, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = "Gallery Upload",
                        tint = OnSurface,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Gallery",
                        style = MaterialTheme.typography.labelSmall,
                        color = OnSurface
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = pillBg,
                tonalElevation = 0.dp,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text(
                    text = guidanceBanner,
                    style = MaterialTheme.typography.bodySmall,
                    color = OnSurface,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = CarooSpacing.lg, vertical = CarooSpacing.sm)
                )
            }
        }

        // Bottom Shutter with Radial Progress Ring
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (isRecording) {
                    val elapsed = (progress * MAX_CAPTURE_SECONDS).roundToInt()
                    "Recording ${elapsed}s / ${MAX_CAPTURE_SECONDS}s"
                } else {
                    "Tap shutter to start 360° scan"
                },
                style = MaterialTheme.typography.labelSmall.tabularNums(),
                color = if (isRecording) Primary else OnSurfaceVariant
            )

            Spacer(modifier = Modifier.height(CarooSpacing.lg))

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
                        color = Outline,
                        style = Stroke(width = 6.dp.toPx())
                    )
                    if (isRecording || progress > 0f) {
                        drawArc(
                            color = Primary,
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
                        .background(if (isRecording) ErrorColor else OnSurface)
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
    val strokeColor = if (isRecording) Primary.copy(alpha = 0.85f) else OnSurface.copy(alpha = 0.55f)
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
