package com.caroo.vehiclestudio.ui.screens.showroom

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.caroo.vehiclestudio.data.model.MockGarage
import com.caroo.vehiclestudio.data.model.SavedBuild
import com.caroo.vehiclestudio.data.model.StockVehicle
import com.caroo.vehiclestudio.data.model.bodyStyleLabel
import com.caroo.vehiclestudio.ui.theme.MonoSpecTextStyle
import com.caroo.vehiclestudio.ui.theme.OnPrimary
import com.caroo.vehiclestudio.ui.theme.OnSurface
import com.caroo.vehiclestudio.ui.theme.OnSurfaceMuted
import com.caroo.vehiclestudio.ui.theme.OnSurfaceVariant
import com.caroo.vehiclestudio.ui.theme.Outline
import com.caroo.vehiclestudio.ui.theme.OutlineVariant
import com.caroo.vehiclestudio.ui.theme.Primary
import com.caroo.vehiclestudio.ui.theme.Surface as ObsidianSurface
import com.caroo.vehiclestudio.ui.theme.SurfaceContainer
import com.caroo.vehiclestudio.ui.theme.SurfaceContainerHigh
import com.caroo.vehiclestudio.ui.theme.parseHexColor
import kotlinx.serialization.json.Json

private enum class ShowroomTab(val label: String) {
    HOME("HOME"),
    EXPLORE("EXPLORE")
}

private val CarBodyStyles = listOf(
    "hatchback" to "Hatchback",
    "sedan" to "Sedan",
    "suv" to "SUV",
    "coupe" to "Coupe"
)

private data class GarageCarouselEntry(
    val id: String,
    val title: String,
    val spec: String,
    val bodyStyle: String,
    val primaryColor: Color,
    val accentColor: Color,
    val build: SavedBuild?,
    val vehicle: StockVehicle?
)

@Composable
fun ShowroomScreen(
    vehicles: List<StockVehicle>,
    contentPadding: PaddingValues,
    onSelectVehicle: (StockVehicle) -> Unit,
    savedBuilds: List<SavedBuild> = emptyList(),
    onLaunchScan: () -> Unit = {},
    onSelectBuild: ((SavedBuild) -> Unit)? = null
) {
    val context = LocalContext.current

    val carVehicles = remember(vehicles) {
        vehicles.filter { it.vehicleType == "car" }
    }

    val carBuilds = remember(savedBuilds, context) {
        if (savedBuilds.isNotEmpty()) {
            savedBuilds.filter { it.vehicleType == "car" }
                .sortedByDescending { it.updatedAt }
        } else {
            runCatching {
                val parser = Json {
                    ignoreUnknownKeys = true
                    isLenient = true
                    coerceInputValues = true
                }
                val raw = context.assets.open("mocks/mock-garage.json")
                    .bufferedReader()
                    .use { it.readText() }
                parser.decodeFromString<MockGarage>(raw)
                    .savedBuilds
                    .filter { it.vehicleType == "car" }
                    .sortedByDescending { it.updatedAt }
            }.getOrDefault(emptyList())
        }
    }

    val garageEntries = remember(carBuilds, carVehicles) {
        if (carBuilds.isNotEmpty()) {
            carBuilds.map { build ->
                val matchedVehicle = carVehicles.find { it.id == build.vehicleId }
                    ?: carVehicles.firstOrNull()
                val zoneCount = if (build.sourceType == "scan") {
                    1
                } else {
                    matchedVehicle?.editableZones?.size ?: build.zonePaints.size.coerceAtLeast(1)
                }
                val primaryHex = build.zonePaints["body_main"]?.hex
                    ?: build.zonePaints["unified_body"]?.hex
                    ?: build.primarySwatch
                val accentHex = build.zonePaints["roof"]?.hex
                    ?: matchedVehicle?.defaultPaints?.get("roof")?.hex
                    ?: "#171A20"
                val zoneWord = if (zoneCount == 1) "ZONE" else "ZONES"
                GarageCarouselEntry(
                    id = build.id,
                    title = build.buildName,
                    spec = "${build.primaryFinish.uppercase()} · $zoneCount $zoneWord",
                    bodyStyle = matchedVehicle?.bodyStyle ?: "hatchback",
                    primaryColor = parseHexColor(primaryHex, OnSurfaceVariant),
                    accentColor = parseHexColor(accentHex, SurfaceContainerHigh),
                    build = build,
                    vehicle = matchedVehicle
                )
            }
        } else {
            carVehicles.take(3).map { car ->
                val primaryHex = car.defaultPaints["body_main"]?.hex ?: "#919093"
                val accentHex = car.defaultPaints["roof"]?.hex ?: "#171A20"
                GarageCarouselEntry(
                    id = car.id,
                    title = car.displayName,
                    spec = "${bodyStyleLabel(car.bodyStyle).uppercase()} · ${car.editableZones.size} ZONES",
                    bodyStyle = car.bodyStyle,
                    primaryColor = parseHexColor(primaryHex, OnSurfaceVariant),
                    accentColor = parseHexColor(accentHex, SurfaceContainerHigh),
                    build = null,
                    vehicle = car
                )
            }
        }
    }

    val openGarageEntry: (GarageCarouselEntry) -> Unit = { entry ->
        when {
            entry.build != null && onSelectBuild != null -> onSelectBuild(entry.build)
            entry.vehicle != null -> onSelectVehicle(entry.vehicle)
            carVehicles.isNotEmpty() -> onSelectVehicle(carVehicles.first())
        }
    }

    var activeTab by remember { mutableStateOf(ShowroomTab.HOME) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedBrand by remember { mutableStateOf("all") }
    var selectedStyle by remember { mutableStateOf("all") }

    val brands = remember(carVehicles) {
        listOf("all") + carVehicles.map { it.make }.distinct()
    }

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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianSurface)
            .padding(top = contentPadding.calculateTopPadding())
    ) {
        // Minimal monochrome HOME | EXPLORE underline tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            ShowroomTab.entries.forEach { tab ->
                val selected = activeTab == tab
                Column(
                    modifier = Modifier
                        .clickable { activeTab = tab }
                        .padding(top = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) OnSurface else OnSurfaceVariant,
                        modifier = Modifier.padding(bottom = 10.dp)
                    )
                    Box(
                        modifier = Modifier
                            .width(52.dp)
                            .height(2.dp)
                            .background(if (selected) Primary else Color.Transparent)
                    )
                }
            }
        }
        HorizontalDivider(thickness = 1.dp, color = OutlineVariant)

        if (activeTab == ShowroomTab.HOME) {
            HomeTabContent(
                heroEntry = garageEntries.firstOrNull(),
                garageEntries = garageEntries,
                carVehicles = carVehicles,
                bottomPadding = contentPadding.calculateBottomPadding(),
                onContinueBuild = { entry -> openGarageEntry(entry) },
                onLaunchScan = onLaunchScan,
                onSelectGarageEntry = openGarageEntry,
                onSelectStyle = { styleId ->
                    selectedStyle = styleId
                    selectedBrand = "all"
                    searchQuery = ""
                    activeTab = ShowroomTab.EXPLORE
                }
            )
        } else {
            ExploreTabContent(
                searchQuery = searchQuery,
                onSearchChange = { searchQuery = it },
                brands = brands,
                selectedBrand = selectedBrand,
                onSelectBrand = { selectedBrand = it },
                selectedStyle = selectedStyle,
                onSelectStyle = { selectedStyle = it },
                filteredCars = filteredCars,
                bottomPadding = contentPadding.calculateBottomPadding(),
                onResetFilters = {
                    searchQuery = ""
                    selectedBrand = "all"
                    selectedStyle = "all"
                },
                onSelectVehicle = onSelectVehicle
            )
        }
    }
}

@Composable
private fun HomeTabContent(
    heroEntry: GarageCarouselEntry?,
    garageEntries: List<GarageCarouselEntry>,
    carVehicles: List<StockVehicle>,
    bottomPadding: androidx.compose.ui.unit.Dp,
    onContinueBuild: (GarageCarouselEntry) -> Unit,
    onLaunchScan: () -> Unit,
    onSelectGarageEntry: (GarageCarouselEntry) -> Unit,
    onSelectStyle: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 20.dp, bottom = bottomPadding + 24.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        // 1. Hero Card: Active Build
        if (heroEntry != null) {
            item {
                Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                    HeroBuildCard(
                        entry = heroEntry,
                        onContinue = { onContinueBuild(heroEntry) }
                    )
                }
            }
        }

        // 2. Quick Scan Strip
        item {
            Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                QuickScanStrip(onClick = onLaunchScan)
            }
        }

        // 3. Horizontal Your Garage Carousel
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
                        text = "${garageEntries.size} ${if (garageEntries.size == 1) "BUILD" else "BUILDS"}",
                        style = MonoSpecTextStyle,
                        color = OnSurfaceVariant
                    )
                }

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(garageEntries, key = { it.id }) { entry ->
                        GarageCarouselCard(
                            entry = entry,
                            onClick = { onSelectGarageEntry(entry) }
                        )
                    }
                }
            }
        }

        // 4. 2x2 Browse Styles Grid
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

                val rows = CarBodyStyles.chunked(2)
                rows.forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        pair.forEach { (styleId, styleLabel) ->
                            val sampleCar = carVehicles.find { it.bodyStyle == styleId }
                                ?: carVehicles.firstOrNull()
                            val primaryColor = parseHexColor(
                                sampleCar?.defaultPaints?.get("body_main")?.hex ?: "#919093",
                                OnSurfaceVariant
                            )
                            val accentColor = parseHexColor(
                                sampleCar?.defaultPaints?.get("roof")?.hex ?: "#171A20",
                                SurfaceContainerHigh
                            )
                            BrowseStyleTile(
                                label = styleLabel,
                                bodyStyle = styleId,
                                primaryColor = primaryColor,
                                accentColor = accentColor,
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
    entry: GarageCarouselEntry,
    onContinue: () -> Unit
) {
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
            CarStudioSilhouette(
                bodyStyle = entry.bodyStyle,
                primaryColor = entry.primaryColor,
                accentColor = entry.accentColor,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 20.dp)
                    .fillMaxWidth(0.86f)
                    .aspectRatio(2.2f)
            )

            // Monochrome bottom scrim
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Transparent,
                                0.48f to ObsidianSurface.copy(alpha = 0.72f),
                                1.0f to ObsidianSurface
                            )
                        )
                    )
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
                        text = if (entry.build != null) "LAST EDITED · ${entry.spec}" else entry.spec,
                        style = MonoSpecTextStyle,
                        color = OnSurfaceVariant
                    )
                    Text(
                        text = entry.title,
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
    entry: GarageCarouselEntry,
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
                CarStudioSilhouette(
                    bodyStyle = entry.bodyStyle,
                    primaryColor = entry.primaryColor,
                    accentColor = entry.accentColor,
                    modifier = Modifier
                        .fillMaxWidth(0.84f)
                        .aspectRatio(2.2f)
                )
            }
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = entry.spec,
                    style = MonoSpecTextStyle,
                    color = OnSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = entry.title,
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
    primaryColor: Color,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = SurfaceContainer,
        border = BorderStroke(1.dp, OutlineVariant),
        modifier = modifier
            .aspectRatio(16f / 9f)
            .clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            CarStudioSilhouette(
                bodyStyle = bodyStyle,
                primaryColor = primaryColor,
                accentColor = accentColor,
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth(0.82f)
                    .aspectRatio(2.2f)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Transparent,
                                0.5f to ObsidianSurface.copy(alpha = 0.45f),
                                1.0f to ObsidianSurface
                            )
                        )
                    )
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
private fun ExploreTabContent(
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    brands: List<String>,
    selectedBrand: String,
    onSelectBrand: (String) -> Unit,
    selectedStyle: String,
    onSelectStyle: (String) -> Unit,
    filteredCars: List<StockVehicle>,
    bottomPadding: androidx.compose.ui.unit.Dp,
    onResetFilters: () -> Unit,
    onSelectVehicle: (StockVehicle) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = 16.dp,
            bottom = bottomPadding + 24.dp,
            start = 20.dp,
            end = 20.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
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

        // Monochrome Search Input
        item {
            Surface(
                shape = RoundedCornerShape(6.dp),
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
                        modifier = Modifier.size(18.dp)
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
                            onValueChange = onSearchChange,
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
                                .clickable { onSearchChange("") }
                        )
                    }
                }
            }
        }

        // Brand Filter Chips
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "BRAND",
                    style = MonoSpecTextStyle,
                    color = OnSurfaceMuted
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(brands) { brand ->
                        val active = selectedBrand == brand
                        FilterChipRect(
                            label = if (brand == "all") "All" else brand,
                            active = active,
                            onClick = { onSelectBrand(brand) }
                        )
                    }
                }
            }
        }

        // Body Style Filter Chips
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "BODY STYLE",
                    style = MonoSpecTextStyle,
                    color = OnSurfaceMuted
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("all" to "All") + CarBodyStyles) { (styleId, label) ->
                        FilterChipRect(
                            label = label,
                            active = selectedStyle == styleId,
                            onClick = { onSelectStyle(styleId) }
                        )
                    }
                }
            }
        }

        // Results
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
                            .padding(vertical = 36.dp, horizontal = 20.dp),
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
                            modifier = Modifier.clickable(onClick = onResetFilters)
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
            items(filteredCars, key = { it.id }) { car ->
                ExploreCarCard(car = car, onClick = { onSelectVehicle(car) })
            }
        }
    }
}

@Composable
private fun FilterChipRect(
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = if (active) Primary else SurfaceContainer,
        border = BorderStroke(1.dp, if (active) Primary else OutlineVariant),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
            color = if (active) OnPrimary else OnSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun ExploreCarCard(
    car: StockVehicle,
    onClick: () -> Unit
) {
    val primaryHex = car.defaultPaints["body_main"]?.hex ?: "#919093"
    val primaryColor = parseHexColor(primaryHex, OnSurfaceVariant)
    val accentHex = car.defaultPaints["roof"]?.hex ?: "#171A20"
    val accentColor = parseHexColor(accentHex, SurfaceContainerHigh)

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = SurfaceContainer,
        border = BorderStroke(1.dp, OutlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
                    .background(ObsidianSurface),
                contentAlignment = Alignment.Center
            ) {
                CarStudioSilhouette(
                    bodyStyle = car.bodyStyle,
                    primaryColor = primaryColor,
                    accentColor = accentColor,
                    modifier = Modifier
                        .fillMaxWidth(0.76f)
                        .height(82.dp)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = car.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = OnSurface
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            car.defaultPaints.values.take(4).forEach { zp ->
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(parseHexColor(zp.hex, OnSurfaceVariant))
                                        .border(1.dp, Outline, CircleShape)
                                )
                            }
                        }
                        Text(
                            text = "${bodyStyleLabel(car.bodyStyle).uppercase()} · ${car.editableZones.size} ZONES",
                            style = MonoSpecTextStyle,
                            color = OnSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = SurfaceContainerHigh,
                    border = BorderStroke(1.dp, OutlineVariant),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowForward,
                            contentDescription = "Customize",
                            tint = OnSurface,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CarStudioSilhouette(
    bodyStyle: String,
    primaryColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        val (cabinStartX, cabinTopStartX, cabinTopEndX, cabinTopY, roofLineEndX) = when (bodyStyle) {
            "suv" -> CabinMetrics(0.24f, 0.34f, 0.78f, 0.14f, 0.85f)
            "coupe" -> CabinMetrics(0.32f, 0.44f, 0.68f, 0.24f, 0.82f)
            "hatchback" -> CabinMetrics(0.26f, 0.36f, 0.74f, 0.18f, 0.84f)
            else -> CabinMetrics(0.28f, 0.40f, 0.70f, 0.20f, 0.82f)
        }

        val body = Path().apply {
            moveTo(w * 0.08f, h * 0.74f)
            lineTo(w * 0.10f, h * 0.50f)
            lineTo(w * cabinStartX, h * 0.43f)
            lineTo(w * cabinTopStartX, h * cabinTopY)
            lineTo(w * cabinTopEndX, h * cabinTopY)
            lineTo(w * roofLineEndX, h * 0.47f)
            lineTo(w * 0.93f, h * 0.54f)
            lineTo(w * 0.92f, h * 0.74f)
            close()
        }
        drawPath(body, color = primaryColor)
        drawPath(body, color = Color.White.copy(alpha = 0.18f), style = Stroke(width = 2f))

        val glass = Path().apply {
            moveTo(w * (cabinStartX + 0.03f), h * 0.43f)
            lineTo(w * (cabinTopStartX + 0.02f), h * (cabinTopY + 0.06f))
            lineTo(w * (cabinTopEndX - 0.02f), h * (cabinTopY + 0.06f))
            lineTo(w * (roofLineEndX - 0.04f), h * 0.43f)
            close()
        }
        drawPath(glass, color = accentColor.copy(alpha = 0.88f))

        listOf(0.25f, 0.75f).forEach { cx ->
            drawCircle(
                color = ObsidianSurface,
                radius = h * 0.18f,
                center = Offset(w * cx, h * 0.74f)
            )
            drawCircle(
                color = OnSurfaceVariant,
                radius = h * 0.11f,
                center = Offset(w * cx, h * 0.74f),
                style = Stroke(width = 3.5f)
            )
        }
    }
}

private data class CabinMetrics(
    val cabinStartX: Float,
    val cabinTopStartX: Float,
    val cabinTopEndX: Float,
    val cabinTopY: Float,
    val roofLineEndX: Float
)
