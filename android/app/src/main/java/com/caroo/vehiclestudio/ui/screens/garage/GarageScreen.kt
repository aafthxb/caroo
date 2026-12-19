package com.caroo.vehiclestudio.ui.screens.garage

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.caroo.vehiclestudio.data.model.SavedBuild
import com.caroo.vehiclestudio.data.model.ScannedVehicle
import com.caroo.vehiclestudio.data.model.bodyStyleLabel
import com.caroo.vehiclestudio.ui.theme.AccentPrimary
import com.caroo.vehiclestudio.ui.theme.BorderSubtle
import com.caroo.vehiclestudio.ui.theme.CanvasBg
import com.caroo.vehiclestudio.ui.theme.JetBrainsMonoFamily
import com.caroo.vehiclestudio.ui.theme.OnAccent
import com.caroo.vehiclestudio.ui.theme.StatusError
import com.caroo.vehiclestudio.ui.theme.StatusReady
import com.caroo.vehiclestudio.ui.theme.StatusWarn
import com.caroo.vehiclestudio.ui.theme.SurfaceCard
import com.caroo.vehiclestudio.ui.theme.TextMuted
import com.caroo.vehiclestudio.ui.theme.TextPrimary
import com.caroo.vehiclestudio.ui.theme.parseHexColor
import kotlin.math.roundToInt

enum class GarageTab { SAVED_BUILDS, MY_SCANS }

@Composable
fun GarageScreen(
    savedBuilds: List<SavedBuild>,
    myScans: List<ScannedVehicle>,
    initialTab: GarageTab = GarageTab.SAVED_BUILDS,
    contentPadding: PaddingValues,
    onOpenBuild: (SavedBuild) -> Unit,
    onOpenScan: (ScannedVehicle) -> Unit,
    onOpenFallbackStock: (stockId: String) -> Unit
) {
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasBg),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp,
            start = 16.dp,
            end = 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text(
                    text = "My Garage",
                    style = MaterialTheme.typography.headlineLarge,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Manage saved builds and monitor your 360° vehicle reconstructions.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted
                )
            }
        }

        // Saved Builds | My Scans segmented toggle
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(SurfaceCard)
                    .border(1.dp, BorderSubtle, RoundedCornerShape(12.dp))
                    .padding(4.dp)
            ) {
                listOf(
                    GarageTab.SAVED_BUILDS to "Saved Builds (${savedBuilds.size})",
                    GarageTab.MY_SCANS to "My Scans (${myScans.size})"
                ).forEach { (tab, label) ->
                    val selected = activeTab == tab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (selected) AccentPrimary else Color.Transparent)
                            .clickable { activeTab = tab }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            fontSize = 13.sp,
                            color = if (selected) OnAccent else TextMuted
                        )
                    }
                }
            }
        }

        if (activeTab == GarageTab.SAVED_BUILDS) {
            items(savedBuilds, key = { it.id }) { build ->
                SavedBuildCard(build = build, onClick = { onOpenBuild(build) })
            }
        } else {
            items(myScans, key = { it.id }) { scan ->
                ScanStateCard(
                    scan = scan,
                    onOpenScan = { onOpenScan(scan) },
                    onOpenFallback = {
                        scan.fallbackStockId?.let(onOpenFallbackStock)
                    }
                )
            }
        }
    }
}

@Composable
private fun SavedBuildCard(
    build: SavedBuild,
    onClick: () -> Unit
) {
    val swatchColor = parseHexColor(build.primarySwatch)
    val isScan = build.sourceType == "scan"

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Paint swatch badge
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(swatchColor)
                    .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (isScan) StatusReady.copy(alpha = 0.14f) else AccentPrimary.copy(alpha = 0.14f),
                        border = BorderStroke(
                            1.dp,
                            if (isScan) StatusReady.copy(alpha = 0.4f) else AccentPrimary.copy(alpha = 0.4f)
                        )
                    ) {
                        Text(
                            text = if (isScan) "360° SCAN" else "STOCK",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 9.sp,
                            color = if (isScan) StatusReady else AccentPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = build.vehicleType.uppercase(),
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        color = TextMuted
                    )
                }

                Spacer(modifier = Modifier.height(5.dp))

                Text(
                    text = build.buildName,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "${build.primarySwatch.uppercase()} • ${build.primaryFinish.uppercase()}",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        color = TextMuted
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Layers,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "${build.activeParts.size} PARTS",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.sp,
                            color = TextMuted
                        )
                    }
                }
            }

            Icon(
                imageVector = Icons.Rounded.ArrowForward,
                contentDescription = "Open build",
                tint = TextMuted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun ScanStateCard(
    scan: ScannedVehicle,
    onOpenScan: () -> Unit,
    onOpenFallback: () -> Unit
) {
    val confidencePct = (scan.confidence * 100).roundToInt()

    when {
        // State 2: Processing (with animated dark shimmer + progress bar)
        scan.status == "processing" -> {
            val transition = rememberInfiniteTransition(label = "scan_shimmer")
            val shimmerX by transition.animateFloat(
                initialValue = -300f,
                targetValue = 900f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 1600, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "shimmerX"
            )
            val shimmerBrush = Brush.linearGradient(
                colors = listOf(
                    SurfaceCard,
                    BorderSubtle.copy(alpha = 0.7f),
                    SurfaceCard
                ),
                start = Offset(shimmerX, 0f),
                end = Offset(shimmerX + 260f, 180f)
            )
            val pct = scan.progressPercent ?: 64

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SurfaceCard,
                border = BorderStroke(1.dp, StatusWarn.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(shimmerBrush)
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = StatusWarn.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, StatusWarn.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.Sync,
                                    contentDescription = null,
                                    tint = StatusWarn,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "RECONSTRUCTING • $pct%",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 10.sp,
                                    color = StatusWarn
                                )
                            }
                        }

                        Text(
                            text = "$confidencePct% MATCH",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.sp,
                            color = TextMuted
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = scan.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = scan.statusLabel ?: "Reconstructing 3D Mesh...",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    LinearProgressIndicator(
                        progress = { (pct / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape),
                        color = StatusWarn,
                        trackColor = BorderSubtle
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "CHECKING",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 9.sp,
                            color = StatusReady
                        )
                        Text(
                            text = "RECONSTRUCTING",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 9.sp,
                            color = StatusWarn
                        )
                        Text(
                            text = "READY",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 9.sp,
                            color = TextMuted
                        )
                    }
                }
            }
        }

        // State 4: Failed (crimson warning + Customize Matching Stock Model fallback)
        scan.status == "failed" -> {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SurfaceCard,
                border = BorderStroke(1.dp, StatusError.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = StatusError.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, StatusError.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = StatusError,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "FAILED",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 10.sp,
                                    color = StatusError
                                )
                            }
                        }

                        Text(
                            text = "$confidencePct% MATCH",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.sp,
                            color = TextMuted
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = scan.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = scan.errorMessage ?: "Scan quality too low for 3D mesh reconstruction.",
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusError
                    )

                    if (!scan.fallbackStockId.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = onOpenFallback,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AccentPrimary,
                                contentColor = OnAccent
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Build,
                                contentDescription = null,
                                tint = OnAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Customize Matching Stock Model",
                                style = MaterialTheme.typography.labelLarge,
                                fontSize = 13.sp,
                                color = OnAccent
                            )
                        }
                    }
                }
            }
        }

        // States 1 & 3: Completed (Clean Scan emerald vs Partial Glare amber)
        else -> {
            val isPartial = scan.qualityTier == "tier_3_partial"
            val badgeColor = if (isPartial) StatusWarn else StatusReady
            val badgeIcon = if (isPartial) Icons.Rounded.WarningAmber else Icons.Rounded.CheckCircle

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SurfaceCard,
                border = BorderStroke(1.dp, if (isPartial) StatusWarn.copy(alpha = 0.45f) else BorderSubtle),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenScan)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = badgeColor.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    badgeIcon,
                                    contentDescription = null,
                                    tint = badgeColor,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = (scan.qualityBadge ?: "Clean Scan").uppercase(),
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 10.sp,
                                    color = badgeColor
                                )
                            }
                        }

                        Text(
                            text = "$confidencePct% MATCH",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.sp,
                            color = TextMuted
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = scan.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "${scan.detectedMake} ${scan.detectedModel} • ${bodyStyleLabel(scan.bodyStyle).uppercase()}",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                color = TextMuted
                            )
                        }

                        Surface(
                            shape = CircleShape,
                            color = AccentPrimary,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.ArrowForward,
                                    contentDescription = "Open scan customizer",
                                    tint = TextPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
