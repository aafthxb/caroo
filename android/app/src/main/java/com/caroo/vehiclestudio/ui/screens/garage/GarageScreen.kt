package com.caroo.vehiclestudio.ui.screens.garage

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.caroo.vehiclestudio.data.model.SavedBuild
import com.caroo.vehiclestudio.data.model.ScannedVehicle
import com.caroo.vehiclestudio.data.model.bodyStyleLabel
import com.caroo.vehiclestudio.ui.components.CarooStudioImage
import com.caroo.vehiclestudio.ui.components.VehicleImageResolver
import com.caroo.vehiclestudio.ui.components.carooSharedBounds
import com.caroo.vehiclestudio.ui.components.carooSharedElement
import com.caroo.vehiclestudio.ui.theme.CarooMotion
import com.caroo.vehiclestudio.ui.theme.CarooSpacing
import com.caroo.vehiclestudio.ui.theme.CarooTheme
import com.caroo.vehiclestudio.ui.theme.OnPrimary
import com.caroo.vehiclestudio.ui.theme.OnSecondaryContainer
import com.caroo.vehiclestudio.ui.theme.OnSurface
import com.caroo.vehiclestudio.ui.theme.OnSurfaceVariant
import com.caroo.vehiclestudio.ui.theme.Outline
import com.caroo.vehiclestudio.ui.theme.Primary
import com.caroo.vehiclestudio.ui.theme.SecondaryContainer
import com.caroo.vehiclestudio.ui.theme.Surface as ObsidianSurface
import com.caroo.vehiclestudio.ui.theme.SurfaceContainerHigh
import com.caroo.vehiclestudio.ui.theme.SurfaceContainerLow
import com.caroo.vehiclestudio.ui.theme.tabularNums

private const val MAX_GARAGE_SLOTS = 12

enum class GarageTab { SAVED_BUILDS, MY_SCANS }

@Composable
fun GarageScreen(
    savedBuilds: List<SavedBuild>,
    myScans: List<ScannedVehicle>,
    initialTab: GarageTab = GarageTab.SAVED_BUILDS,
    contentPadding: PaddingValues,
    onOpenBuild: (SavedBuild, sharedKey: String) -> Unit,
    onOpenScan: (ScannedVehicle, sharedKey: String) -> Unit,
    onOpenFallbackStock: (stockId: String, sharedKey: String) -> Unit
) {
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianSurface),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + CarooSpacing.sm,
            bottom = contentPadding.calculateBottomPadding() + CarooSpacing.dockClear,
            start = CarooSpacing.xl,
            end = CarooSpacing.xl
        ),
        verticalArrangement = Arrangement.spacedBy(CarooSpacing.lg)
    ) {
        item(key = "garage_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = "Garage",
                    style = MaterialTheme.typography.headlineLarge,
                    color = OnSurface
                )
                Text(
                    text = "${savedBuilds.size.coerceAtMost(MAX_GARAGE_SLOTS)} of $MAX_GARAGE_SLOTS slots",
                    style = MaterialTheme.typography.bodySmall.tabularNums(),
                    color = OnSurfaceVariant
                )
            }
        }

        // Material 3 Segmented Pill Switcher
        item(key = "garage_tab_switcher") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(SurfaceContainerHigh)
                    .padding(CarooSpacing.xs),
                horizontalArrangement = Arrangement.spacedBy(CarooSpacing.xs)
            ) {
                listOf(
                    GarageTab.SAVED_BUILDS to "Saved Builds (${savedBuilds.size})",
                    GarageTab.MY_SCANS to "My Scans (${myScans.size})"
                ).forEach { (tab, label) ->
                    val selected = tab == activeTab
                    val bg by animateColorAsState(
                        targetValue = if (selected) SecondaryContainer else Color.Transparent,
                        animationSpec = CarooMotion.ColorStateTween,
                        label = "garage_tab_bg"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(bg)
                            .clickable { activeTab = tab }
                            .padding(vertical = CarooSpacing.sm),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.tabularNums(),
                            color = if (selected) OnSecondaryContainer else OnSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        when (activeTab) {
            GarageTab.SAVED_BUILDS -> {
                if (savedBuilds.isEmpty()) {
                    item(key = "garage_empty_builds") {
                        EmptyGarageCard(
                            title = "No saved builds yet",
                            subtitle = "Open any model from Home or Explore to save a custom configuration."
                        )
                    }
                } else {
                    items(
                        items = savedBuilds,
                        key = { it.id },
                        contentType = { "saved_build" }
                    ) { build ->
                        val sharedKey = "garage-build-${build.id}"
                        SavedBuildCard(
                            build = build,
                            sharedKey = sharedKey,
                            onClick = { onOpenBuild(build, sharedKey) }
                        )
                    }
                }
            }

            GarageTab.MY_SCANS -> {
                if (myScans.isEmpty()) {
                    item(key = "garage_empty_scans") {
                        EmptyGarageCard(
                            title = "No 360° scans yet",
                            subtitle = "Use the Scan tab to capture your vehicle inside the studio guide."
                        )
                    }
                } else {
                    item(key = "garage_scans_list") {
                        Surface(
                            color = SurfaceContainerLow,
                            shape = RoundedCornerShape(16.dp),
                            tonalElevation = 0.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                myScans.forEachIndexed { idx, scan ->
                                    val sharedKey = "garage-scan-${scan.id}"
                                    GarageScanRow(
                                        scan = scan,
                                        sharedKey = sharedKey,
                                        onOpenScan = { onOpenScan(scan, sharedKey) },
                                        onOpenFallback = {
                                            val stockId = scan.fallbackStockId ?: "stock_hatch_swift_2024"
                                            onOpenFallbackStock(stockId, sharedKey)
                                        }
                                    )
                                    if (idx < myScans.lastIndex) {
                                        HorizontalDivider(thickness = 1.dp, color = Outline)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyGarageCard(title: String, subtitle: String) {
    Surface(
        color = SurfaceContainerLow,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(CarooSpacing.xxl),
            verticalArrangement = Arrangement.spacedBy(CarooSpacing.xs)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = OnSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = OnSurfaceVariant
            )
        }
    }
}

@Composable
private fun SavedBuildCard(
    build: SavedBuild,
    sharedKey: String,
    onClick: () -> Unit
) {
    val cardShape = RoundedCornerShape(16.dp)
    val thumbShape = RoundedCornerShape(12.dp)
    val imageRes = remember(build.vehicleId, build.previewKey) {
        VehicleImageResolver.resolvePrimaryImage(build.vehicleId, "coupe", build.previewKey)
    }
    val finishLabel = build.primaryFinish.replaceFirstChar { it.uppercase() }
    val detailText = build.specSummary?.takeIf { it.isNotBlank() }
        ?: "${build.activeParts.size} parts / $finishLabel"

    Surface(
        color = SurfaceContainerLow,
        shape = cardShape,
        tonalElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .carooSharedBounds(key = "vehicle-container-$sharedKey", clipShape = cardShape)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(CarooSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CarooSpacing.md)
        ) {
            Box(
                modifier = Modifier
                    .size(width = 88.dp, height = 60.dp)
                    .clip(thumbShape)
                    .background(SurfaceContainerHigh)
            ) {
                CarooStudioImage(
                    resId = imageRes,
                    contentDescription = build.buildName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .carooSharedElement(key = "vehicle-image-$sharedKey", clipShape = thumbShape)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(CarooSpacing.xs)
            ) {
                Text(
                    text = build.buildName,
                    style = MaterialTheme.typography.titleMedium,
                    color = OnSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.carooSharedBounds(key = "vehicle-title-$sharedKey")
                )
                Text(
                    text = detailText,
                    style = MaterialTheme.typography.bodySmall.tabularNums(),
                    color = OnSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "Open build",
                tint = OnSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun GarageScanRow(
    scan: ScannedVehicle,
    sharedKey: String,
    onOpenScan: () -> Unit,
    onOpenFallback: () -> Unit
) {
    val isReady = scan.status == "completed"
    val isProcessing = scan.status == "processing"
    val isFailed = scan.status == "failed"
    val thumbRes = remember(scan.id, scan.bodyStyle, scan.previewKey) {
        VehicleImageResolver.resolvePrimaryImage(scan.id, scan.bodyStyle, scan.previewKey)
    }
    val subtitle = scan.pointSummary?.takeIf { it.isNotBlank() }
        ?: scan.errorMessage?.takeIf { isFailed }
        ?: scan.statusLabel
        ?: bodyStyleLabel(scan.bodyStyle)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = isReady, onClick = onOpenScan)
            .padding(CarooSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(CarooSpacing.md)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CarooSpacing.md),
                modifier = Modifier
                    .weight(1f)
                    .padding(end = CarooSpacing.sm)
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 56.dp, height = 40.dp)
                        .carooSharedBounds(
                            key = "vehicle-container-$sharedKey",
                            clipShape = RoundedCornerShape(12.dp)
                        )
                        .background(SurfaceContainerHigh)
                ) {
                    CarooStudioImage(
                        resId = thumbRes,
                        contentDescription = scan.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .carooSharedElement(key = "vehicle-image-$sharedKey")
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = scan.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = OnSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.carooSharedBounds(key = "vehicle-title-$sharedKey")
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.tabularNums(),
                        color = OnSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            when {
                isProcessing -> {
                    val pct = (scan.progressPercent ?: 68).coerceIn(0, 100)
                    Text(
                        text = "Reconstructing $pct%",
                        style = MaterialTheme.typography.labelSmall.tabularNums(),
                        color = Primary
                    )
                }
                isReady -> Text(
                    text = "Ready",
                    style = MaterialTheme.typography.labelSmall,
                    color = OnSurface
                )
                else -> Text(
                    text = "Failed",
                    style = MaterialTheme.typography.labelSmall,
                    color = OnSurfaceVariant
                )
            }
        }

        if (isProcessing) {
            LinearProgressIndicator(
                progress = { ((scan.progressPercent ?: 68) / 100f).coerceIn(0f, 1f) },
                color = Primary,
                trackColor = SecondaryContainer,
                gapSize = 0.dp,
                drawStopIndicator = {},
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
            )
        }

        if (isFailed) {
            Button(
                onClick = onOpenFallback,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Primary,
                    contentColor = OnPrimary
                ),
                contentPadding = PaddingValues(
                    horizontal = CarooSpacing.xl,
                    vertical = CarooSpacing.sm
                )
            ) {
                Text(
                    text = "Open Stock Model",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Preview(name = "Garage Saved Builds", widthDp = 390, heightDp = 844)
@Composable
fun GarageScreenPreview() {
    CarooTheme {
        GarageScreen(
            savedBuilds = listOf(
                SavedBuild("build_swift_hybrid_2024", "2024 Suzuki Swift Hybrid Plus", "stock_hatch_swift_2024", "stock", "car", "#1D2E48", "metallic", specSummary = "3D Ready / Metallic", previewKey = "swift_hybrid_plus"),
                SavedBuild("build_taycan_gt", "Taycan Turbo GT", "stock_sedan_taycan", "stock", "car", "#C8CCD0", "satin", specSummary = "1,019 HP / Satin", previewKey = "taycan_gt"),
                SavedBuild("build_defender_v8", "Defender 110 V8", "stock_suv_defender", "stock", "car", "#1D2E48", "matte", specSummary = "6 Zones / Matte", previewKey = "defender_v8"),
                SavedBuild("build_m4_csl", "BMW M4 CSL", "stock_coupe_m4csl", "stock", "car", "#17191E", "gloss", specSummary = "543 HP / Gloss", previewKey = "m4_csl")
            ),
            myScans = emptyList(),
            contentPadding = PaddingValues(top = 12.dp, bottom = 20.dp),
            onOpenBuild = { _, _ -> },
            onOpenScan = { _, _ -> },
            onOpenFallbackStock = { _, _ -> }
        )
    }
}
