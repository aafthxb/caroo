package com.caroo.vehiclestudio.ui.screens.showroom

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.caroo.vehiclestudio.data.model.SavedBuild
import com.caroo.vehiclestudio.data.model.ScannedVehicle
import com.caroo.vehiclestudio.data.model.StockVehicle
import com.caroo.vehiclestudio.data.model.bodyStyleLabel
import com.caroo.vehiclestudio.data.studio.LocalGlbStudioAssetRepository
import com.caroo.vehiclestudio.ui.components.CarooStudioImage
import com.caroo.vehiclestudio.ui.components.VehicleImageResolver
import com.caroo.vehiclestudio.ui.components.carooSharedBounds
import com.caroo.vehiclestudio.ui.components.carooSharedElement
import com.caroo.vehiclestudio.ui.components.rememberSingleFlightGuard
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
import com.caroo.vehiclestudio.ui.theme.SurfaceContainerHighest
import com.caroo.vehiclestudio.ui.theme.SurfaceContainerLow
import com.caroo.vehiclestudio.ui.theme.tabularNums
import java.text.NumberFormat
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max

private const val MAX_GARAGE_SLOTS = 12
private val SpotlightCardHeight = 352.dp
private val SpotlightImageHeight = 188.dp

private data class StyleTileSpec(
    val id: String,
    val label: String,
    val displayCount: Int
)

private val BrowseStyleSpecs = listOf(
    StyleTileSpec("hatchback", "Hatchback", 14),
    StyleTileSpec("sedan", "Sedan", 22),
    StyleTileSpec("suv", "SUV", 19),
    StyleTileSpec("coupe", "Coupe", 31)
)
private val BrowseStyleRows = BrowseStyleSpecs.chunked(2)

private val ExploreFilterCategories = listOf(
    "all" to "All",
    "hatchback" to "Hatchback",
    "sedan" to "Sedan",
    "suv" to "SUV",
    "coupe" to "Coupe"
)

private data class HomeGarageCardModel(
    val id: String,
    val vehicleId: String,
    val title: String,
    val subtitle: String,
    val specLabel: String,
    val bodyStyle: String,
    val previewKey: String,
    val imageRes: Int,
    val build: SavedBuild?,
    val vehicle: StockVehicle?
)

private fun formatEditedAge(iso: String): String {
    return try {
        val edited = Instant.parse(iso)
        val hours = max(1L, Duration.between(edited, Instant.now()).toHours())
        when {
            hours < 24 -> "Last edited ${hours}h ago"
            hours < 24 * 30 -> "Last edited ${hours / 24}d ago"
            else -> "Edited ${
                DateTimeFormatter.ofPattern("MMM d", Locale.US)
                    .withZone(ZoneOffset.UTC)
                    .format(edited)
            }"
        }
    } catch (_: Exception) {
        "Last edited 2h ago"
    }
}

private fun formatHp(hp: Int?): String {
    return if (hp != null && hp > 0) {
        "${NumberFormat.getNumberInstance(Locale.US).format(hp)} HP"
    } else {
        "Studio Spec"
    }
}

internal data class SpotlightCardModel(
    val id: String,
    val vehicleId: String,
    val title: String,
    val subtitle: String,
    val specLabel: String,
    val attribution: String?,
    val is3DReady: Boolean,
    val bodyStyle: String,
    val previewKey: String,
    val build: SavedBuild?,
    val vehicle: StockVehicle?
)

internal fun buildSpotlightVehicles(
    vehicles: List<StockVehicle>,
    savedBuilds: List<SavedBuild>,
    isLive3DVehicle: (String) -> Boolean
): List<SpotlightCardModel> {
    val carStock = vehicles.filter { it.vehicleType == "car" }
    val stockById = carStock.associateBy { it.id }
    val buildByVehicleId = savedBuilds.associateBy { it.vehicleId }

    val priorityIds = listOf(
        LocalGlbStudioAssetRepository.SWIFT_VEHICLE_ID,
        "stock_sedan_taycan",
        "stock_coupe_r8"
    )
    val ordered = buildList {
        priorityIds.forEach { id ->
            stockById[id]?.let { add(it) }
        }
        carStock.forEach { car ->
            if (size < 3 && none { it.id == car.id }) {
                add(car)
            }
        }
    }.take(3)

    return ordered.map { car ->
        val existingBuild = buildByVehicleId[car.id]
        val is3DReady = isLive3DVehicle(car.id)
        val finish = (existingBuild?.primaryFinish ?: car.defaultPaints["body_main"]?.finish ?: "gloss")
            .replaceFirstChar { it.uppercase() }
        val attribution = if (car.id == LocalGlbStudioAssetRepository.SWIFT_VEHICLE_ID) {
            LocalGlbStudioAssetRepository.SWIFT_CREATOR_ATTRIBUTION
        } else {
            null
        }
        val subtitle = when {
            is3DReady && existingBuild != null -> "Interactive 3D Studio · ${formatEditedAge(existingBuild.updatedAt)}"
            is3DReady -> "Interactive 3D Studio"
            existingBuild != null -> "Studio Preview · ${formatEditedAge(existingBuild.updatedAt)}"
            else -> "${car.make} · ${bodyStyleLabel(car.bodyStyle)} Preview"
        }
        val spec = if (is3DReady) {
            "Live PBR / $finish"
        } else {
            "${formatHp(car.horsepower)} / $finish"
        }
        SpotlightCardModel(
            id = existingBuild?.id ?: car.id,
            vehicleId = car.id,
            title = car.displayName,
            subtitle = subtitle,
            specLabel = spec,
            attribution = attribution,
            is3DReady = is3DReady,
            bodyStyle = car.bodyStyle,
            previewKey = car.previewKey,
            build = existingBuild,
            vehicle = car
        )
    }
}

@Composable
fun HomeScreen(
    vehicles: List<StockVehicle>,
    savedBuilds: List<SavedBuild>,
    myScans: List<ScannedVehicle>,
    contentPadding: PaddingValues,
    onContinueBuild: (SavedBuild, sharedKey: String) -> Unit,
    onSelectVehicle: (StockVehicle, sharedKey: String) -> Unit,
    onOpenScanTab: () -> Unit,
    onSelectStyle: (String) -> Unit,
    isLive3DVehicle: (String) -> Boolean = { false }
) {
    val carStock = remember(vehicles) { vehicles.filter { it.vehicleType == "car" } }
    val stockById = remember(carStock) { carStock.associateBy { it.id } }

    val spotlightItems = remember(vehicles, savedBuilds, isLive3DVehicle) {
        buildSpotlightVehicles(
            vehicles = vehicles,
            savedBuilds = savedBuilds,
            isLive3DVehicle = isLive3DVehicle
        )
    }

    val garageCards = remember(savedBuilds, stockById, carStock) {
        val fromBuilds = savedBuilds.map { build ->
            val stock = stockById[build.vehicleId]
            val bodyStyle = stock?.bodyStyle ?: "coupe"
            val key = build.previewKey.ifBlank { stock?.previewKey.orEmpty() }
            val spec = build.specSummary?.takeIf { it.isNotBlank() }
                ?: if (stock?.horsepower != null) {
                    "${formatHp(stock.horsepower)} / ${build.primaryFinish.replaceFirstChar { it.uppercase() }}"
                } else {
                    "6 Zones / ${build.primaryFinish.replaceFirstChar { it.uppercase() }}"
                }
            HomeGarageCardModel(
                id = build.id,
                vehicleId = build.vehicleId,
                title = build.buildName,
                subtitle = formatEditedAge(build.updatedAt),
                specLabel = spec,
                bodyStyle = bodyStyle,
                previewKey = key,
                imageRes = VehicleImageResolver.resolvePrimaryImage(build.vehicleId, bodyStyle, key),
                build = build,
                vehicle = stock
            )
        }
        if (fromBuilds.isNotEmpty()) {
            fromBuilds
        } else {
            carStock.map { car ->
                HomeGarageCardModel(
                    id = car.id,
                    vehicleId = car.id,
                    title = car.displayName,
                    subtitle = "Ready for studio",
                    specLabel = "${car.editableZones.size} Zones / ${
                        car.defaultPaints["body_main"]?.finish?.replaceFirstChar { it.uppercase() } ?: "Gloss"
                    }",
                    bodyStyle = car.bodyStyle,
                    previewKey = car.previewKey,
                    imageRes = VehicleImageResolver.resolvePrimaryImage(car.id, car.bodyStyle, car.previewKey),
                    build = null,
                    vehicle = car
                )
            }
        }
    }

    val carouselItems = garageCards
    val usedSlots = remember(savedBuilds, myScans) {
        savedBuilds.size.coerceAtLeast(if (myScans.isNotEmpty()) 1 else 0)
            .coerceAtMost(MAX_GARAGE_SLOTS)
    }

    val openCard: (HomeGarageCardModel, String) -> Unit = { item, sharedKey ->
        when {
            item.build != null -> onContinueBuild(item.build, sharedKey)
            item.vehicle != null -> onSelectVehicle(item.vehicle, sharedKey)
            carStock.isNotEmpty() -> onSelectVehicle(carStock.first(), sharedKey)
        }
    }

    val openSpotlight: (SpotlightCardModel, String) -> Unit = { item, sharedKey ->
        when {
            item.build != null -> onContinueBuild(item.build, sharedKey)
            item.vehicle != null -> onSelectVehicle(item.vehicle, sharedKey)
            carStock.isNotEmpty() -> onSelectVehicle(carStock.first(), sharedKey)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianSurface),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + CarooSpacing.sm,
            bottom = contentPadding.calculateBottomPadding() + CarooSpacing.dockClear
        ),
        verticalArrangement = Arrangement.spacedBy(CarooSpacing.xxl)
    ) {
        // Spotlight Horizontal Pager Carousel (2–3 vehicles)
        if (spotlightItems.isNotEmpty()) {
            item(key = "spotlight_section") {
                val pagerState = rememberPagerState(pageCount = { spotlightItems.size })
                val currentPage by remember(pagerState) {
                    derivedStateOf { pagerState.currentPage }
                }
                Column(verticalArrangement = Arrangement.spacedBy(CarooSpacing.md)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = CarooSpacing.xl),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = "Spotlight",
                            style = MaterialTheme.typography.headlineMedium,
                            color = OnSurface
                        )
                        Text(
                            text = "${currentPage + 1} / ${spotlightItems.size}",
                            style = MaterialTheme.typography.bodySmall.tabularNums(),
                            color = OnSurfaceVariant
                        )
                    }

                    HorizontalPager(
                        state = pagerState,
                        key = { page -> spotlightItems[page].id },
                        contentPadding = PaddingValues(horizontal = CarooSpacing.xl),
                        pageSpacing = CarooSpacing.md,
                        verticalAlignment = Alignment.Top,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(SpotlightCardHeight)
                            .clipToBounds()
                    ) { page ->
                        val item = spotlightItems[page]
                        val sharedKey = "spotlight-${item.id}"
                        val imageRes = remember(item.vehicleId, item.bodyStyle, item.previewKey) {
                            VehicleImageResolver.resolvePrimaryImage(
                                vehicleId = item.vehicleId,
                                bodyStyle = item.bodyStyle,
                                previewKey = item.previewKey
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(SpotlightCardHeight)
                                .clipToBounds()
                                .graphicsLayer {
                                    val pageOffset = abs(pagerState.getOffsetDistanceInPages(page)).coerceIn(0f, 1f)
                                    val scale = 1f - 0.03f * pageOffset
                                    scaleX = scale
                                    scaleY = scale
                                    alpha = 1f - 0.14f * pageOffset
                                    clip = true
                                }
                        ) {
                            SpotlightVehicleCard(
                                item = item,
                                imageRes = imageRes,
                                sharedKey = sharedKey,
                                onOpen = { openSpotlight(item, sharedKey) }
                            )
                        }
                    }

                    if (spotlightItems.size > 1) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(spotlightItems.size) { index ->
                                val active = index == currentPage
                                val dotWidth by animateDpAsState(
                                    targetValue = if (active) 20.dp else 6.dp,
                                    animationSpec = CarooMotion.SheetSnapSpring,
                                    label = "spotlight_dot_width"
                                )
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 3.dp)
                                        .height(6.dp)
                                        .width(dotWidth)
                                        .clip(CircleShape)
                                        .background(if (active) Primary else SurfaceContainerHighest)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Tonal Action Strip: Scan Your Car in 360°
        item(key = "quick_scan_strip") {
            Box(modifier = Modifier.padding(horizontal = CarooSpacing.xl)) {
                QuickScanStrip(onClick = onOpenScanTab)
            }
        }

        // Your Garage Horizontal Carousel
        if (carouselItems.isNotEmpty()) {
            item(key = "your_garage_section") {
                Column(verticalArrangement = Arrangement.spacedBy(CarooSpacing.md)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = CarooSpacing.xl),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = "Your Garage",
                            style = MaterialTheme.typography.headlineMedium,
                            color = OnSurface
                        )
                        Text(
                            text = "$usedSlots of $MAX_GARAGE_SLOTS slots",
                            style = MaterialTheme.typography.bodySmall.tabularNums(),
                            color = OnSurfaceVariant
                        )
                    }

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = CarooSpacing.xl),
                        horizontalArrangement = Arrangement.spacedBy(CarooSpacing.md)
                    ) {
                        items(
                            items = carouselItems,
                            key = { it.id },
                            contentType = { "garage_card" }
                        ) { item ->
                            val sharedKey = "home-garage-${item.id}"
                            GarageCarouselCard(
                                item = item,
                                sharedKey = sharedKey,
                                onClick = { openCard(item, sharedKey) }
                            )
                        }
                    }
                }
            }
        }

        // 2x2 Browse Styles Grid
        item(key = "browse_styles_section") {
            Column(
                modifier = Modifier.padding(horizontal = CarooSpacing.xl),
                verticalArrangement = Arrangement.spacedBy(CarooSpacing.md)
            ) {
                Text(
                    text = "Browse Styles",
                    style = MaterialTheme.typography.headlineMedium,
                    color = OnSurface
                )

                BrowseStyleRows.forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(CarooSpacing.md)
                    ) {
                        pair.forEach { spec ->
                            BrowseStyleTile(
                                label = spec.label,
                                count = spec.displayCount,
                                imageRes = VehicleImageResolver.resolveStyleTileImage(spec.id),
                                onClick = { onSelectStyle(spec.id) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpotlightVehicleCard(
    item: SpotlightCardModel,
    imageRes: Int,
    sharedKey: String,
    onOpen: () -> Unit
) {
    val cardShape = RoundedCornerShape(20.dp)
    Surface(
        color = SurfaceContainerLow,
        shape = cardShape,
        tonalElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(SpotlightCardHeight)
            .clip(cardShape)
            .carooSharedBounds(key = "vehicle-container-$sharedKey", clipShape = cardShape)
            .clickable(onClick = onOpen)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(SpotlightImageHeight)
                    .clipToBounds()
                    .background(SurfaceContainerHigh)
            ) {
                CarooStudioImage(
                    resId = imageRes,
                    contentDescription = "${item.title} spotlight cover",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .carooSharedElement(key = "vehicle-image-$sharedKey")
                )

                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(CarooSpacing.md)
                        .clip(CircleShape)
                        .background(
                            if (item.is3DReady) Primary else ObsidianSurface.copy(alpha = 0.84f)
                        )
                        .padding(horizontal = CarooSpacing.md, vertical = CarooSpacing.xs),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (item.is3DReady) {
                        Icon(
                            imageVector = Icons.Rounded.ViewInAr,
                            contentDescription = null,
                            tint = OnPrimary,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Text(
                        text = if (item.is3DReady) "3D Ready" else "Preview",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (item.is3DReady) OnPrimary else OnSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(CarooSpacing.lg),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(CarooSpacing.xs)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = OnSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.carooSharedBounds(key = "vehicle-title-$sharedKey")
                    )
                    Text(
                        text = item.subtitle,
                        style = MaterialTheme.typography.bodySmall.tabularNums(),
                        color = OnSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (!item.attribution.isNullOrBlank()) "3D Model: ${item.attribution}" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = OnSurfaceVariant.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.specLabel,
                        style = MaterialTheme.typography.bodySmall.tabularNums(),
                        color = OnSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = CarooSpacing.md)
                    )
                    val openGuard = rememberSingleFlightGuard()
                    Button(
                        onClick = { openGuard.run(onOpen) },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (item.is3DReady) Primary else SecondaryContainer,
                            contentColor = if (item.is3DReady) OnPrimary else OnSecondaryContainer
                        ),
                        contentPadding = PaddingValues(
                            horizontal = CarooSpacing.xl,
                            vertical = CarooSpacing.md
                        )
                    ) {
                        Text(
                            text = if (item.is3DReady) "Open 3D Studio" else "Open Preview",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickScanStrip(onClick: () -> Unit) {
    Surface(
        color = SurfaceContainerLow,
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(CarooSpacing.lg),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CarooSpacing.md),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(SecondaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoCamera,
                        contentDescription = null,
                        tint = OnSecondaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = "Scan Your Car in 360°",
                    style = MaterialTheme.typography.titleMedium,
                    color = OnSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = OnSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun GarageCarouselCard(
    item: HomeGarageCardModel,
    sharedKey: String,
    onClick: () -> Unit
) {
    val cardShape = RoundedCornerShape(16.dp)
    Surface(
        color = SurfaceContainerLow,
        shape = cardShape,
        tonalElevation = 0.dp,
        modifier = Modifier
            .width(192.dp)
            .carooSharedBounds(key = "vehicle-container-$sharedKey", clipShape = cardShape)
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
                    .background(SurfaceContainerHigh)
            ) {
                CarooStudioImage(
                    resId = item.imageRes,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .carooSharedElement(key = "vehicle-image-$sharedKey")
                )
            }
            Column(
                modifier = Modifier.padding(CarooSpacing.md),
                verticalArrangement = Arrangement.spacedBy(CarooSpacing.xs)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = OnSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.carooSharedBounds(key = "vehicle-title-$sharedKey")
                )
                Text(
                    text = item.specLabel,
                    style = MaterialTheme.typography.bodySmall.tabularNums(),
                    color = OnSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun BrowseStyleTile(
    label: String,
    count: Int,
    imageRes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = SurfaceContainerLow,
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 0.dp,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(96.dp)
                    .background(SurfaceContainerHigh)
            ) {
                CarooStudioImage(
                    resId = imageRes,
                    contentDescription = label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(CarooSpacing.md),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleMedium,
                    color = OnSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.bodySmall.tabularNums(),
                    color = OnSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun ExploreScreen(
    vehicles: List<StockVehicle>,
    initialStyle: String = "all",
    contentPadding: PaddingValues,
    onSelectVehicle: (StockVehicle, sharedKey: String) -> Unit
) {
    val showcaseVehicles = remember(vehicles) {
        val cars = vehicles.filter { it.vehicleType == "car" }
        val catalogIds = listOf(
            LocalGlbStudioAssetRepository.SWIFT_VEHICLE_ID,
            "stock_coupe_r8",
            "stock_sedan_taycan",
            "stock_hatch_civic",
            "stock_suv_urus",
            "stock_coupe_amggt",
            "stock_coupe_m4csl"
        )
        val matched = catalogIds.mapNotNull { id -> cars.firstOrNull { it.id == id } }
        val extras = cars.filter { it.id !in catalogIds && it.id != "stock_suv_defender" }
        if (matched.isNotEmpty()) matched + extras else cars
    }

    var searchQuery by remember { mutableStateOf("") }
    var selectedStyle by remember(initialStyle) { mutableStateOf(initialStyle) }

    val filteredCars = remember(showcaseVehicles, searchQuery, selectedStyle) {
        val q = searchQuery.trim().lowercase()
        showcaseVehicles.filter { car ->
            val styleOk = selectedStyle == "all" || car.bodyStyle.equals(selectedStyle, ignoreCase = true)
            val queryOk = q.isEmpty() ||
                car.displayName.lowercase().contains(q) ||
                car.make.lowercase().contains(q) ||
                car.model.lowercase().contains(q) ||
                bodyStyleLabel(car.bodyStyle).lowercase().contains(q)
            styleOk && queryOk
        }
    }
    val filteredCarRows = remember(filteredCars) { filteredCars.chunked(2) }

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
        // Material 3 Tonal Pill SearchBar
        item(key = "explore_search_bar") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(SurfaceContainerHigh)
                    .padding(horizontal = CarooSpacing.lg, vertical = CarooSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CarooSpacing.md)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = OnSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = "Search cars, brands, styles",
                            style = MaterialTheme.typography.bodyMedium,
                            color = OnSurfaceVariant
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = OnSurface),
                        cursorBrush = SolidColor(Primary),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear search",
                        tint = OnSurfaceVariant,
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .clickable { searchQuery = "" }
                    )
                }
            }
        }

        // Horizontal Scrollable Pill FilterChips
        item(key = "explore_filter_chips") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(CarooSpacing.sm)
            ) {
                ExploreFilterCategories.forEach { (id, label) ->
                    val selected = selectedStyle == id
                    val bg by animateColorAsState(
                        targetValue = if (selected) SecondaryContainer else SurfaceContainerLow,
                        animationSpec = CarooMotion.ColorStateTween,
                        label = "explore_chip_bg"
                    )
                    val fg by animateColorAsState(
                        targetValue = if (selected) OnSecondaryContainer else OnSurfaceVariant,
                        animationSpec = CarooMotion.ColorStateTween,
                        label = "explore_chip_fg"
                    )
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(bg)
                            .clickable { selectedStyle = id }
                            .padding(horizontal = CarooSpacing.lg, vertical = CarooSpacing.sm)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = fg,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Header
        item(key = "explore_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = "Explore",
                    style = MaterialTheme.typography.headlineMedium,
                    color = OnSurface
                )
                Text(
                    text = "${filteredCars.size} ${if (filteredCars.size == 1) "model" else "models"}",
                    style = MaterialTheme.typography.bodySmall.tabularNums(),
                    color = OnSurfaceVariant
                )
            }
        }

        // 2-Column Tonal Vehicle Grid (16dp radius)
        if (filteredCars.isEmpty()) {
            item(key = "explore_empty") {
                Surface(
                    color = SurfaceContainerLow,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(CarooSpacing.xxl),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(CarooSpacing.xs)
                    ) {
                        Text(
                            text = "No matching models",
                            style = MaterialTheme.typography.titleMedium,
                            color = OnSurface
                        )
                        Text(
                            text = "Try clearing your search or choosing another body style.",
                            style = MaterialTheme.typography.bodySmall,
                            color = OnSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(
                items = filteredCarRows,
                key = { row -> row.joinToString("-") { it.id } },
                contentType = { "explore_row" }
            ) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(CarooSpacing.md)
                ) {
                    pair.forEach { car ->
                        val sharedKey = "explore-${car.id}"
                        ExploreGridCarCard(
                            car = car,
                            sharedKey = sharedKey,
                            onClick = { onSelectVehicle(car, sharedKey) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun ExploreGridCarCard(
    car: StockVehicle,
    sharedKey: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cardShape = RoundedCornerShape(16.dp)
    val styleShort = when (car.bodyStyle.lowercase()) {
        "hatchback" -> "Hatch"
        else -> bodyStyleLabel(car.bodyStyle)
    }
    val imageRes = remember(car.id, car.bodyStyle, car.previewKey) {
        VehicleImageResolver.resolvePrimaryImage(car.id, car.bodyStyle, car.previewKey)
    }

    Surface(
        color = SurfaceContainerLow,
        shape = cardShape,
        tonalElevation = 0.dp,
        modifier = modifier
            .carooSharedBounds(key = "vehicle-container-$sharedKey", clipShape = cardShape)
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
                    .background(SurfaceContainerHigh)
            ) {
                CarooStudioImage(
                    resId = imageRes,
                    contentDescription = car.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .carooSharedElement(key = "vehicle-image-$sharedKey")
                )
            }
            Column(
                modifier = Modifier.padding(CarooSpacing.md),
                verticalArrangement = Arrangement.spacedBy(CarooSpacing.xs)
            ) {
                Text(
                    text = car.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = OnSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.carooSharedBounds(key = "vehicle-title-$sharedKey")
                )
                Text(
                    text = "$styleShort / ${formatHp(car.horsepower)}",
                    style = MaterialTheme.typography.bodySmall.tabularNums(),
                    color = OnSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun ScanTabScreen(
    myScans: List<ScannedVehicle>,
    contentPadding: PaddingValues,
    onLaunchCameraScan: () -> Unit,
    onOpenScan: (ScannedVehicle, sharedKey: String) -> Unit
) {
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
        verticalArrangement = Arrangement.spacedBy(CarooSpacing.xxl)
    ) {
        // Material 3 360° Scan Launcher Card (20dp radius)
        item(key = "scan_launcher_card") {
            Surface(
                color = SurfaceContainerLow,
                shape = RoundedCornerShape(20.dp),
                tonalElevation = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(CarooSpacing.xl),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(CarooSpacing.lg)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(176.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(SurfaceContainerHigh)
                    ) {
                        CarooStudioImage(
                            resId = VehicleImageResolver.wireframeMeshRes,
                            contentDescription = "3D wireframe vehicle silhouette",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(CarooSpacing.xs)
                    ) {
                        Text(
                            text = "360° Vehicle Scan",
                            style = MaterialTheme.typography.headlineLarge,
                            color = OnSurface,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Walk around your vehicle to capture a 6-zone studio mesh with accurate reflections.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = OnSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }

                    Button(
                        onClick = onLaunchCameraScan,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Primary,
                            contentColor = OnPrimary
                        ),
                        contentPadding = PaddingValues(
                            horizontal = CarooSpacing.xl,
                            vertical = CarooSpacing.md
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ViewInAr,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(CarooSpacing.sm))
                        Text(
                            text = "Start 360° Scan",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        // Recent Scans inside Single Tonal Container
        if (myScans.isNotEmpty()) {
            item(key = "recent_scans_section") {
                Column(verticalArrangement = Arrangement.spacedBy(CarooSpacing.md)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = "Recent Scans",
                            style = MaterialTheme.typography.headlineMedium,
                            color = OnSurface
                        )
                        Text(
                            text = "${myScans.size} ${if (myScans.size == 1) "capture" else "captures"}",
                            style = MaterialTheme.typography.bodySmall.tabularNums(),
                            color = OnSurfaceVariant
                        )
                    }

                    Surface(
                        color = SurfaceContainerLow,
                        shape = RoundedCornerShape(16.dp),
                        tonalElevation = 0.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            myScans.forEachIndexed { idx, scan ->
                                val sharedKey = "scan-recent-${scan.id}"
                                val isReady = scan.status == "completed"
                                val isProcessing = scan.status == "processing"
                                val thumbRes = remember(scan.id, scan.bodyStyle, scan.previewKey) {
                                    VehicleImageResolver.resolvePrimaryImage(
                                        scan.id,
                                        scan.bodyStyle,
                                        scan.previewKey
                                    )
                                }
                                val subtitle = scan.pointSummary?.takeIf { it.isNotBlank() }
                                    ?: scan.statusLabel
                                    ?: bodyStyleLabel(scan.bodyStyle)

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = isReady) { onOpenScan(scan, sharedKey) }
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
                                                    modifier = Modifier.carooSharedBounds(
                                                        key = "vehicle-title-$sharedKey"
                                                    )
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

                                        if (isProcessing) {
                                            val pct = (scan.progressPercent ?: 68).coerceIn(0, 100)
                                            Text(
                                                text = "Reconstructing $pct%",
                                                style = MaterialTheme.typography.labelSmall.tabularNums(),
                                                color = Primary
                                            )
                                        } else {
                                            Text(
                                                text = if (isReady) "Ready" else "Review",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isReady) OnSurface else OnSurfaceVariant
                                            )
                                        }
                                    }

                                    if (isProcessing) {
                                        val progress = ((scan.progressPercent ?: 68) / 100f).coerceIn(0f, 1f)
                                        LinearProgressIndicator(
                                            progress = { progress },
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
                                }

                                if (idx < myScans.lastIndex) {
                                    HorizontalDivider(
                                        thickness = 1.dp,
                                        color = Outline
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- Previews ---

private val PreviewVehicles = listOf(
    StockVehicle("stock_hatch_swift_2024", "2024 Suzuki Swift Hybrid Plus", "car", "hatchback", "Suzuki", "Swift Hybrid Plus", "swift_hybrid_plus", "", "", 82, "swift_hybrid_plus"),
    StockVehicle("stock_coupe_r8", "Audi R8 V10", "car", "coupe", "Audi", "R8 V10", "audi_r8", "", "", 602, "audi_r8"),
    StockVehicle("stock_sedan_taycan", "Taycan Turbo GT", "car", "sedan", "Porsche", "Taycan Turbo GT", "taycan_gt", "", "", 1019, "taycan_gt"),
    StockVehicle("stock_hatch_civic", "Civic Type R", "car", "hatchback", "Honda", "Civic Type R", "civic_type_r", "", "", 315, "civic_type_r"),
    StockVehicle("stock_suv_urus", "Urus Performante", "car", "suv", "Lamborghini", "Urus Performante", "urus_performante", "", "", 657, "urus_performante"),
    StockVehicle("stock_coupe_amggt", "AMG GT 63", "car", "coupe", "Mercedes-AMG", "AMG GT 63", "amg_gt_63", "", "", 577, "amg_gt_63"),
    StockVehicle("stock_coupe_m4csl", "BMW M4 CSL", "car", "coupe", "BMW", "M4 CSL", "m4_csl", "", "", 543, "m4_csl"),
    StockVehicle("stock_suv_defender", "Defender 110 V8", "car", "suv", "Land Rover", "Defender 110 V8", "defender_v8", "", "", 518, "defender_v8")
)

private val PreviewBuilds = listOf(
    SavedBuild("build_swift_hybrid_2024", "2024 Suzuki Swift Hybrid Plus", "stock_hatch_swift_2024", "stock", "car", "#1D2E48", "metallic", specSummary = "3D Ready / Metallic", previewKey = "swift_hybrid_plus"),
    SavedBuild("build_taycan_gt", "Taycan Turbo GT", "stock_sedan_taycan", "stock", "car", "#C8CCD0", "satin", specSummary = "1,019 HP / Satin", previewKey = "taycan_gt"),
    SavedBuild("build_defender_v8", "Defender 110 V8", "stock_suv_defender", "stock", "car", "#1D2E48", "matte", specSummary = "6 Zones / Matte", previewKey = "defender_v8"),
    SavedBuild("build_m4_csl", "BMW M4 CSL", "stock_coupe_m4csl", "stock", "car", "#17191E", "gloss", specSummary = "543 HP / Gloss", previewKey = "m4_csl")
)

private val PreviewScans = listOf(
    ScannedVehicle("scan_gt3_rs", "911 GT3 RS", "car", "coupe", "Porsche", "911 GT3 RS", "gt3_rs", 0.96, "completed", pointSummary = "6 zones / 1.8M pts", previewKey = "gt3_rs"),
    ScannedVehicle("scan_m4_csl", "BMW M4 CSL", "car", "coupe", "BMW", "M4 CSL", "m4_csl", 0.91, "processing", progressPercent = 68, statusLabel = "Cloud mesh", pointSummary = "Cloud mesh", previewKey = "m4_csl"),
    ScannedVehicle("scan_taycan_gt", "Taycan Turbo GT", "car", "sedan", "Porsche", "Taycan Turbo GT", "taycan_gt", 0.94, "completed", pointSummary = "6 zones / 1.5M pts", previewKey = "taycan_gt")
)

@Preview(name = "Home Showroom", widthDp = 390, heightDp = 844)
@Composable
fun HomeScreenPreview() {
    CarooTheme {
        HomeScreen(
            vehicles = PreviewVehicles,
            savedBuilds = PreviewBuilds,
            myScans = PreviewScans,
            contentPadding = PaddingValues(top = 12.dp, bottom = 20.dp),
            onContinueBuild = { _, _ -> },
            onSelectVehicle = { _, _ -> },
            onOpenScanTab = {},
            onSelectStyle = {},
            isLive3DVehicle = { it == LocalGlbStudioAssetRepository.SWIFT_VEHICLE_ID }
        )
    }
}

@Preview(name = "Explore Catalog", widthDp = 390, heightDp = 844)
@Composable
fun ExploreScreenPreview() {
    CarooTheme {
        ExploreScreen(
            vehicles = PreviewVehicles,
            contentPadding = PaddingValues(top = 12.dp, bottom = 20.dp),
            onSelectVehicle = { _, _ -> }
        )
    }
}

@Preview(name = "Scan 360", widthDp = 390, heightDp = 844)
@Composable
fun ScanTabScreenPreview() {
    CarooTheme {
        ScanTabScreen(
            myScans = PreviewScans,
            contentPadding = PaddingValues(top = 12.dp, bottom = 20.dp),
            onLaunchCameraScan = {},
            onOpenScan = { _, _ -> }
        )
    }
}
