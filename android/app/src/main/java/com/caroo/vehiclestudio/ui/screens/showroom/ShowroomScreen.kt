package com.caroo.vehiclestudio.ui.screens.showroom

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.caroo.vehiclestudio.data.model.SavedBuild
import com.caroo.vehiclestudio.data.model.ScannedVehicle
import com.caroo.vehiclestudio.data.model.StockVehicle
import com.caroo.vehiclestudio.data.model.ZonePaint
import com.caroo.vehiclestudio.data.model.bodyStyleLabel
import com.caroo.vehiclestudio.ui.components.VehicleArt
import com.caroo.vehiclestudio.ui.theme.JetBrainsMonoFamily
import com.caroo.vehiclestudio.ui.theme.MonoSpecTextStyle
import com.caroo.vehiclestudio.ui.theme.OnAccent
import com.caroo.vehiclestudio.ui.theme.OnPrimary
import com.caroo.vehiclestudio.ui.theme.OnSurface
import com.caroo.vehiclestudio.ui.theme.OnSurfaceMuted
import com.caroo.vehiclestudio.ui.theme.OnSurfaceVariant
import com.caroo.vehiclestudio.ui.theme.Outline
import com.caroo.vehiclestudio.ui.theme.OutlineVariant
import com.caroo.vehiclestudio.ui.theme.Primary
import com.caroo.vehiclestudio.ui.theme.StatusError
import com.caroo.vehiclestudio.ui.theme.StatusReady
import com.caroo.vehiclestudio.ui.theme.StatusWarn
import com.caroo.vehiclestudio.ui.theme.Surface as ObsidianSurface
import com.caroo.vehiclestudio.ui.theme.SurfaceContainer
import com.caroo.vehiclestudio.ui.theme.SurfaceContainerHigh
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

private val CarBodyStyles = listOf(
    "hatchback" to "Hatchback",
    "sedan" to "Sedan",
    "suv" to "SUV",
    "coupe" to "Coupe"
)

private data class GarageCarouselItem(
    val id: String,
    val title: String,
    val spec: String,
    val eyebrow: String,
    val bodyStyle: String,
    val paints: Map<String, ZonePaint>,
    val build: SavedBuild?,
    val scan: ScannedVehicle?,
    val vehicle: StockVehicle?
)

private fun formatEditedAge(iso: String): String {
    return try {
        val edited = Instant.parse(iso)
        val hours = max(1L, Duration.between(edited, Instant.now()).toHours())
        when {
            hours < 24 -> "${hours}H AGO"
            hours < 24 * 30 -> "${hours / 24}D AGO"
            else -> DateTimeFormatter.ofPattern("MMM d", Locale.US)
                .withZone(ZoneOffset.UTC)
                .format(edited)
                .uppercase(Locale.US)
        }
    } catch (_: Exception) {
        "RECENT"
    }
}

private fun resolveCarPaints(
    basePaints: Map<String, ZonePaint>,
    overrides: Map<String, ZonePaint>?
): Map<String, ZonePaint> {
    if (overrides.isNullOrEmpty()) return basePaints
    val merged = basePaints.toMutableMap()
    merged.putAll(overrides)
    if (overrides.containsKey("unified_body") && !overrides.containsKey("body_main")) {
        merged["body_main"] = overrides.getValue("unified_body")
    }
    return merged
}

@Composable
fun HomeScreen(
    vehicles: List<StockVehicle>,
    savedBuilds: List<SavedBuild>,
    myScans: List<ScannedVehicle>,
    contentPadding: PaddingValues,
    onContinueBuild: (SavedBuild) -> Unit,
    onSelectVehicle: (StockVehicle) -> Unit,
    onOpenScanTab: () -> Unit,
    onSelectStyle: (String) -> Unit
) {
    val carStock = remember(vehicles) {
        vehicles.filter { it.vehicleType == "car" }
    }
    val carBuilds = remember(savedBuilds) {
        savedBuilds.filter { it.vehicleType == "car" }
            .sortedByDescending { it.updatedAt }
    }
    val carScans = remember(myScans) {
        myScans.filter { it.vehicleType == "car" }
    }

    val garageItems = remember(carBuilds, carScans, carStock) {
        val coveredScanIds = mutableSetOf<String>()
        val items = mutableListOf<GarageCarouselItem>()

        carBuilds.forEach { build ->
            if (build.sourceType == "scan") {
                coveredScanIds.add(build.vehicleId)
            }
            val stockMatch = if (build.sourceType == "stock") {
                carStock.find { it.id == build.vehicleId }
            } else null
            val scanMatch = if (build.sourceType == "scan") {
                carScans.find { it.id == build.vehicleId }
            } else null
            val fallbackStock = stockMatch
                ?: carStock.find { it.modelTag == scanMatch?.modelTag }
                ?: carStock.firstOrNull()
            val bodyStyle = scanMatch?.bodyStyle ?: fallbackStock?.bodyStyle ?: "hatchback"
            val zoneCount = if (build.sourceType == "scan") {
                1
            } else {
                stockMatch?.editableZones?.size ?: build.zonePaints.size.coerceAtLeast(1)
            }
            val zoneWord = if (zoneCount == 1) "ZONE" else "ZONES"
            items += GarageCarouselItem(
                id = build.id,
                title = build.buildName,
                spec = "${build.primaryFinish.uppercase()} · $zoneCount $zoneWord",
                eyebrow = "LAST EDITED · ${formatEditedAge(build.updatedAt)}",
                bodyStyle = bodyStyle,
                paints = resolveCarPaints(fallbackStock?.defaultPaints.orEmpty(), build.zonePaints),
                build = build,
                scan = scanMatch,
                vehicle = fallbackStock
            )
        }

        carScans.forEach { scan ->
            if (scan.status == "completed" && scan.id !in coveredScanIds) {
                val matched = carStock.find {
                    it.modelTag == scan.modelTag || it.bodyStyle == scan.bodyStyle
                }
                items += GarageCarouselItem(
                    id = scan.id,
                    title = scan.name,
                    spec = "${bodyStyleLabel(scan.bodyStyle).uppercase()} · 360° SCAN",
                    eyebrow = "${bodyStyleLabel(scan.bodyStyle).uppercase()} · 360° SCAN",
                    bodyStyle = scan.bodyStyle,
                    paints = matched?.defaultPaints ?: mapOf(
                        "body_main" to ZonePaint(hex = "#919093", finish = "metallic")
                    ),
                    build = null,
                    scan = scan,
                    vehicle = matched
                )
            }
        }

        items
    }

    val heroItem = remember(garageItems, carStock) {
        garageItems.firstOrNull() ?: carStock.firstOrNull()?.let { firstCar ->
            GarageCarouselItem(
                id = firstCar.id,
                title = firstCar.displayName,
                spec = "${bodyStyleLabel(firstCar.bodyStyle).uppercase()} · ${firstCar.editableZones.size} ZONES",
                eyebrow = "${bodyStyleLabel(firstCar.bodyStyle).uppercase()} · ${firstCar.editableZones.size} ZONES",
                bodyStyle = firstCar.bodyStyle,
                paints = firstCar.defaultPaints,
                build = null,
                scan = null,
                vehicle = firstCar
            )
        }
    }

    val homeGarageItems = remember(garageItems, heroItem) {
        if (heroItem == null) garageItems else garageItems.filter { it.id != heroItem.id }
    }

    val openItem: (GarageCarouselItem) -> Unit = { item ->
        when {
            item.build != null -> onContinueBuild(item.build)
            item.vehicle != null -> onSelectVehicle(item.vehicle)
            carStock.isNotEmpty() -> onSelectVehicle(carStock.first())
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianSurface),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 28.dp
        ),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        if (heroItem != null) {
            item {
                Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                    HeroBuildCard(
                        item = heroItem,
                        onContinue = { openItem(heroItem) }
                    )
                }
            }
        }

        item {
            Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                QuickScanStrip(onClick = onOpenScanTab)
            }
        }

        if (homeGarageItems.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Your Garage",
                            style = MaterialTheme.typography.titleMedium,
                            color = OnSurface
                        )
                        Text(
                            text = "${homeGarageItems.size} ${if (homeGarageItems.size == 1) "BUILD" else "BUILDS"}",
                            style = MonoSpecTextStyle,
                            color = OnSurfaceVariant
                        )
                    }

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(homeGarageItems, key = { it.id }) { item ->
                            GarageCarouselCard(
                                item = item,
                                onClick = { openItem(item) }
                            )
                        }
                    }
                }
            }
        }

        item {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Browse Styles",
                    style = MaterialTheme.typography.titleMedium,
                    color = OnSurface
                )

                CarBodyStyles.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        pair.forEach { (styleId, styleLabel) ->
                            val sampleCar = carStock.find { it.bodyStyle == styleId }
                                ?: carStock.firstOrNull()
                            BrowseStyleTile(
                                label = styleLabel,
                                bodyStyle = styleId,
                                paints = sampleCar?.defaultPaints.orEmpty(),
                                onClick = { onSelectStyle(styleId) },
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
private fun HeroBuildCard(
    item: GarageCarouselItem,
    onContinue: () -> Unit
) {
    val overlayBrush = remember {
        Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to Color.Transparent,
                0.45f to ObsidianSurface.copy(alpha = 0.78f),
                1.0f to ObsidianSurface
            )
        )
    }

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = SurfaceContainer,
        border = BorderStroke(1.dp, OutlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(4f / 3f)
            .clickable(onClick = onContinue)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            VehicleArt(
                bodyStyle = item.bodyStyle,
                paints = item.paints,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 18.dp)
                    .fillMaxWidth(0.90f)
                    .aspectRatio(2.4f)
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(overlayBrush)
            )

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = item.eyebrow,
                        style = MonoSpecTextStyle,
                        color = OnSurfaceVariant
                    )
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.headlineLarge,
                        color = OnSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Primary,
                    modifier = Modifier.clickable(onClick = onContinue)
                ) {
                    Text(
                        text = "Continue Build",
                        style = MaterialTheme.typography.labelLarge,
                        color = OnPrimary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickScanStrip(onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = SurfaceContainer,
        border = BorderStroke(1.dp, OutlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = SurfaceContainerHigh,
                    border = BorderStroke(1.dp, OutlineVariant),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoCamera,
                            contentDescription = null,
                            tint = OnSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Text(
                    text = "Scan Your Car in 360°",
                    style = MaterialTheme.typography.titleMedium,
                    color = OnSurface
                )
            }
            Icon(
                imageVector = Icons.Rounded.ArrowForward,
                contentDescription = null,
                tint = OnSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun GarageCarouselCard(
    item: GarageCarouselItem,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = SurfaceContainer,
        border = BorderStroke(1.dp, OutlineVariant),
        modifier = Modifier
            .width(240.dp)
            .clickable(onClick = onClick)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(ObsidianSurface),
                contentAlignment = Alignment.Center
            ) {
                VehicleArt(
                    bodyStyle = item.bodyStyle,
                    paints = item.paints,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp)
                )
            }
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = item.spec,
                    style = MonoSpecTextStyle,
                    color = OnSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = OnSurface,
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
    bodyStyle: String,
    paints: Map<String, ZonePaint>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val overlayBrush = remember {
        Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to Color.Transparent,
                0.5f to ObsidianSurface.copy(alpha = 0.45f),
                1.0f to ObsidianSurface
            )
        )
    }

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = SurfaceContainer,
        border = BorderStroke(1.dp, OutlineVariant),
        modifier = modifier
            .aspectRatio(16f / 9f)
            .clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            VehicleArt(
                bodyStyle = bodyStyle,
                paints = paints,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(overlayBrush)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = OnSurface,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp)
            )
        }
    }
}

@Composable
fun ExploreScreen(
    vehicles: List<StockVehicle>,
    initialStyle: String = "all",
    contentPadding: PaddingValues,
    onSelectVehicle: (StockVehicle) -> Unit
) {
    val carVehicles = remember(vehicles) {
        vehicles.filter { it.vehicleType == "car" }
    }
    val brands = remember(carVehicles) {
        listOf("all") + carVehicles.map { it.make }.distinct()
    }

    var searchQuery by remember { mutableStateOf("") }
    var selectedBrand by remember { mutableStateOf("all") }
    var selectedStyle by remember(initialStyle) { mutableStateOf(initialStyle) }

    val filteredCars = remember(carVehicles, searchQuery, selectedBrand, selectedStyle) {
        val q = searchQuery.trim().lowercase()
        carVehicles.filter { car ->
            val brandOk = selectedBrand == "all" || car.make == selectedBrand
            val styleOk = selectedStyle == "all" || car.bodyStyle == selectedStyle
            val queryOk = q.isEmpty() ||
                car.displayName.lowercase().contains(q) ||
                car.make.lowercase().contains(q) ||
                car.model.lowercase().contains(q) ||
                bodyStyleLabel(car.bodyStyle).lowercase().contains(q)
            brandOk && styleOk && queryOk
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianSurface),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 28.dp,
            start = 20.dp,
            end = 20.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Explore Cars",
                    style = MaterialTheme.typography.headlineLarge,
                    color = OnSurface
                )
                Text(
                    text = "${filteredCars.size} ${if (filteredCars.size == 1) "MODEL" else "MODELS"}",
                    style = MonoSpecTextStyle,
                    color = OnSurfaceVariant
                )
            }
        }

        // Search input + Body-style underline tabs + Brand pills
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = SurfaceContainer,
                    border = BorderStroke(1.dp, OutlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = OnSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Search cars, brands, styles...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = OnSurfaceMuted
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
                                    .size(16.dp)
                                    .clickable { searchQuery = "" }
                            )
                        }
                    }
                }

                // Body-style underline tabs: All, Hatchback, Sedan, SUV, Coupe
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        (listOf("all" to "All") + CarBodyStyles).forEach { (styleId, label) ->
                            val active = selectedStyle == styleId
                            val textColor by animateColorAsState(
                                targetValue = if (active) OnSurface else OnSurfaceMuted,
                                animationSpec = tween(120),
                                label = "style_tab_color"
                            )
                            Column(
                                modifier = Modifier
                                    .clickable { selectedStyle = styleId }
                                    .padding(horizontal = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = textColor,
                                    modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
                                )
                                Box(
                                    modifier = Modifier
                                        .width(36.dp)
                                        .height(2.dp)
                                        .clip(CircleShape)
                                        .background(if (active) Primary else Color.Transparent)
                                )
                            }
                        }
                    }
                    HorizontalDivider(thickness = 1.dp, color = OutlineVariant)
                }

                // Brand Ghost Strip: All, Maruti Suzuki, Honda, Hyundai, Toyota
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(brands, key = { it }) { brand ->
                        val active = selectedBrand == brand
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (active) SurfaceContainerHigh else Color.Transparent,
                            border = BorderStroke(1.dp, if (active) Outline else Color.Transparent),
                            modifier = Modifier.clickable { selectedBrand = brand }
                        ) {
                            Text(
                                text = if (brand == "all") "All" else brand,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) OnSurface else OnSurfaceMuted,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }

        // 2-Column Vehicle Card Grid
        if (filteredCars.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = SurfaceContainer,
                    border = BorderStroke(1.dp, OutlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp, horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "No cars match the current filters.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = OnSurfaceVariant
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Primary,
                            modifier = Modifier.clickable {
                                searchQuery = ""
                                selectedBrand = "all"
                                selectedStyle = "all"
                            }
                        ) {
                            Text(
                                text = "Reset filters",
                                style = MaterialTheme.typography.labelLarge,
                                color = OnPrimary,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        } else {
            items(filteredCars.chunked(2), key = { pair -> pair.first().id }) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { car ->
                        ExploreGridCarCard(
                            car = car,
                            onClick = { onSelectVehicle(car) },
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
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spec = "${bodyStyleLabel(car.bodyStyle).uppercase()} · ${car.editableZones.size} ZONES"
    val spotlightBrush = remember {
        Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.07f), Color.Transparent),
            radius = 260f
        )
    }

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = SurfaceContainer,
        border = BorderStroke(1.dp, OutlineVariant),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
                    .background(ObsidianSurface),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(spotlightBrush)
                )
                VehicleArt(
                    bodyStyle = car.bodyStyle,
                    paints = car.defaultPaints,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp)
                )
            }

            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = car.displayName,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = OnSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = spec,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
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
    vehicles: List<StockVehicle>,
    myScans: List<ScannedVehicle>,
    contentPadding: PaddingValues,
    onLaunchCameraScan: () -> Unit,
    onOpenScan: (ScannedVehicle) -> Unit
) {
    val carStock = remember(vehicles) { vehicles.filter { it.vehicleType == "car" } }
    val carScans = remember(myScans) { myScans.filter { it.vehicleType == "car" } }
    val scanCardBottomFade = remember {
        Brush.verticalGradient(
            colors = listOf(Color.Transparent, SurfaceContainer)
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianSurface),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 28.dp,
            start = 20.dp,
            end = 20.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Scan 360°",
                style = MaterialTheme.typography.headlineLarge,
                color = OnSurface
            )
        }

        item {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = SurfaceContainer,
                border = BorderStroke(1.dp, OutlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = SurfaceContainerHigh,
                        border = BorderStroke(1.dp, OutlineVariant),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.ViewInAr,
                                contentDescription = null,
                                tint = OnSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Text(
                        text = "Capture your car in 360°",
                        style = MaterialTheme.typography.titleMedium,
                        color = OnSurface
                    )

                    Text(
                        text = "Walk around your vehicle with the live camera HUD to capture a 360° scan, or open a completed car scan below.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = OnSurfaceVariant
                    )

                    Button(
                        onClick = onLaunchCameraScan,
                        shape = RoundedCornerShape(6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Primary,
                            contentColor = OnAccent
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoCamera,
                            contentDescription = null,
                            tint = OnAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Start 360° Camera Scan",
                            style = MaterialTheme.typography.labelLarge,
                            color = OnAccent
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "CAR SCANS · ${carScans.size}",
                style = MonoSpecTextStyle,
                color = OnSurfaceMuted
            )
        }

        items(carScans, key = { it.id }) { scan ->
            val matched = carStock.find {
                it.modelTag == scan.modelTag || it.bodyStyle == scan.bodyStyle
            }
            val paints = matched?.defaultPaints ?: mapOf(
                "body_main" to ZonePaint(hex = "#919093", finish = "metallic")
            )
            val (dotColor, statusText) = when {
                scan.status == "processing" -> StatusWarn to "RECONSTRUCTING ${scan.progressPercent ?: 0}%"
                scan.status == "failed" -> StatusError to "FAILED"
                scan.qualityTier == "tier_3_partial" -> StatusWarn to "PARTIAL SCAN"
                else -> StatusReady to "CLEAN SCAN"
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = SurfaceContainer,
                border = BorderStroke(1.dp, OutlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (scan.status == "completed") {
                            Modifier.clickable { onOpenScan(scan) }
                        } else {
                            Modifier
                        }
                    )
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .background(ObsidianSurface)
                    ) {
                        VehicleArt(
                            bodyStyle = scan.bodyStyle,
                            paints = paints,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .fillMaxWidth(0.84f)
                                .aspectRatio(2.2f)
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(48.dp)
                                .background(scanCardBottomFade)
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = ObsidianSurface.copy(alpha = 0.9f),
                            border = BorderStroke(1.dp, OutlineVariant),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(dotColor)
                                )
                                Text(
                                    text = statusText,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 10.sp,
                                    color = OnSurface
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = scan.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = OnSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${scan.detectedMake.uppercase()} ${scan.detectedModel.uppercase()} · ${(scan.confidence * 100).roundToInt()}% MATCH",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.sp,
                                color = OnSurfaceVariant
                            )
                        }

                        if (scan.status == "completed") {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = SurfaceContainerHigh,
                                border = BorderStroke(1.dp, OutlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Open",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = OnSurface
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.ArrowForward,
                                        contentDescription = null,
                                        tint = OnSurface,
                                        modifier = Modifier.size(14.dp)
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
