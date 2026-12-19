package com.caroo.vehiclestudio.ui.navigation

import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.caroo.vehiclestudio.data.repository.StudioRepository
import com.caroo.vehiclestudio.data.studio.OfflineReferenceStudioAssetRepository
import com.caroo.vehiclestudio.data.studio.PaintFinish
import com.caroo.vehiclestudio.data.studio.StudioAssetRepository
import com.caroo.vehiclestudio.data.studio.StudioCatalogOptions
import com.caroo.vehiclestudio.data.studio.VehicleRenderState
import com.caroo.vehiclestudio.ui.components.LocalNavAnimatedVisibilityScope
import com.caroo.vehiclestudio.ui.components.LocalSharedTransitionScope
import com.caroo.vehiclestudio.ui.components.carooRenderInSharedOverlay
import com.caroo.vehiclestudio.ui.screens.auth.AuthScreen
import com.caroo.vehiclestudio.ui.screens.capture.CaptureHudScreen
import com.caroo.vehiclestudio.ui.screens.garage.GarageScreen
import com.caroo.vehiclestudio.ui.screens.garage.GarageTab
import com.caroo.vehiclestudio.ui.screens.profile.ProfileSettingsSheet
import com.caroo.vehiclestudio.ui.screens.showroom.ExploreScreen
import com.caroo.vehiclestudio.ui.screens.showroom.HomeScreen
import com.caroo.vehiclestudio.ui.screens.showroom.ScanTabScreen
import com.caroo.vehiclestudio.ui.screens.studio.Studio3DScreen
import com.caroo.vehiclestudio.ui.screens.updater.ForcedUpdateModal
import com.caroo.vehiclestudio.ui.screens.updater.UpdateViewModel
import com.caroo.vehiclestudio.ui.theme.CarooMotion
import com.caroo.vehiclestudio.ui.theme.CarooSpacing
import com.caroo.vehiclestudio.ui.theme.OnPrimary
import com.caroo.vehiclestudio.ui.theme.OnSecondaryContainer
import com.caroo.vehiclestudio.ui.theme.OnSurface
import com.caroo.vehiclestudio.ui.theme.OnSurfaceVariant
import com.caroo.vehiclestudio.ui.theme.Primary
import com.caroo.vehiclestudio.ui.theme.SecondaryContainer
import com.caroo.vehiclestudio.ui.theme.Surface as ObsidianSurface
import com.caroo.vehiclestudio.ui.theme.SurfaceContainerLow
import com.caroo.vehiclestudio.ui.theme.SurfaceContainerMid
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable
import kotlin.math.abs

@Serializable
private data object MainShellRoute

@Serializable
private data class Studio3DRoute(
    val vehicleId: String,
    val sourceType: String,
    val buildId: String? = null,
    val sharedKey: String
)

@Serializable
private data object CaptureRoute

@Serializable
private data object AuthRoute

private enum class HomeTab(
    val label: String,
    val unselectedIcon: ImageVector,
    val selectedIcon: ImageVector
) {
    HOME("Home", Icons.Outlined.Home, Icons.Rounded.Home),
    EXPLORE("Explore", Icons.Outlined.Explore, Icons.Rounded.Explore),
    SCAN("Scan", Icons.Outlined.ViewInAr, Icons.Rounded.ViewInAr),
    GARAGE("Garage", Icons.Outlined.DirectionsCar, Icons.Rounded.DirectionsCar)
}

private fun getInitials(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return when {
        parts.isEmpty() -> "AK"
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> "${parts.first().first()}${parts.last().first()}".uppercase()
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun CarooApp(
    repository: StudioRepository,
    updateViewModel: UpdateViewModel = viewModel()
) {
    val assetRepository: StudioAssetRepository = remember {
        OfflineReferenceStudioAssetRepository()
    }
    val navController = rememberNavController()
    val context = LocalContext.current

    val updaterState by updateViewModel.uiState.collectAsState()
    val hasPendingUpdate = updaterState.pendingUpdate != null && !updaterState.isUpdateModalVisible
    val isUpdateModalVisible = updaterState.isUpdateModalVisible && updaterState.pendingUpdate != null

    val stockVehicles by repository.stockVehicles.collectAsState()
    val savedBuilds by repository.savedBuilds.collectAsState()
    val myScans by repository.myScans.collectAsState()
    val user by repository.user.collectAsState()
    val studioLightingEnabled by repository.studioLightingEnabled.collectAsState()
    val useMetricUnits by repository.useMetricUnits.collectAsState()
    val wireframeOverlayDefault by repository.wireframeOverlayDefault.collectAsState()

    var activeTab by remember { mutableStateOf(HomeTab.HOME) }
    var exploreStyle by remember { mutableStateOf("all") }
    var garageTab by remember { mutableStateOf(GarageTab.SAVED_BUILDS) }
    var showProfileSheet by remember { mutableStateOf(false) }

    // Defer non-critical update check until after first frame renders
    LaunchedEffect(Unit) {
        withFrameNanos { }
        delay(350L)
        updateViewModel.checkForUpdatesOnLaunchIfNeeded()
    }

    LaunchedEffect(isUpdateModalVisible) {
        if (isUpdateModalVisible) {
            showProfileSheet = false
        }
    }

    val openStudio: (vehicleId: String, sourceType: String, buildId: String?, sharedKey: String) -> Unit =
        { vehicleId, sourceType, buildId, sharedKey ->
            navController.navigate(
                Studio3DRoute(
                    vehicleId = vehicleId,
                    sourceType = sourceType,
                    buildId = buildId,
                    sharedKey = sharedKey
                )
            )
        }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianSurface)
                .then(
                    if (isUpdateModalVisible && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        Modifier.blur(10.dp)
                    } else {
                        Modifier
                    }
                )
        ) {
            SharedTransitionLayout {
                CompositionLocalProvider(
                    LocalSharedTransitionScope provides this@SharedTransitionLayout
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = MainShellRoute,
                        enterTransition = { CarooMotion.NavFadeEnter },
                        exitTransition = { CarooMotion.NavFadeExit },
                        popEnterTransition = { CarooMotion.NavFadeEnter },
                        popExitTransition = { CarooMotion.NavFadeExit }
                    ) {
                        composable<MainShellRoute> {
                            CompositionLocalProvider(
                                LocalNavAnimatedVisibilityScope provides this@composable
                            ) {
                                val userInitials = remember(user.displayName) {
                                    getInitials(user.displayName)
                                }

                                BackHandler(enabled = activeTab != HomeTab.HOME && !showProfileSheet) {
                                    activeTab = HomeTab.HOME
                                }

                                Scaffold(
                                    containerColor = ObsidianSurface,
                                    topBar = {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(ObsidianSurface)
                                                .statusBarsPadding()
                                                .padding(
                                                    horizontal = CarooSpacing.xl,
                                                    vertical = CarooSpacing.md
                                                ),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "CAROO",
                                                style = MaterialTheme.typography.headlineMedium,
                                                color = OnSurface,
                                                modifier = Modifier.clickable(
                                                    interactionSource = remember { MutableInteractionSource() },
                                                    indication = null
                                                ) {
                                                    activeTab = HomeTab.HOME
                                                    showProfileSheet = false
                                                }
                                            )

                                            Box(
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .clip(CircleShape)
                                                    .background(if (showProfileSheet) Primary else SurfaceContainerLow)
                                                    .clickable { showProfileSheet = !showProfileSheet },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = userInitials,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (showProfileSheet) OnPrimary else OnSurface
                                                )
                                            }
                                        }
                                    },
                                    bottomBar = {
                                        CarooBottomNavigationBar(
                                            activeTab = activeTab,
                                            onSelectTab = { selected ->
                                                if (selected == HomeTab.EXPLORE && activeTab != HomeTab.EXPLORE) {
                                                    exploreStyle = "all"
                                                }
                                                activeTab = selected
                                            },
                                            modifier = Modifier
                                                .carooRenderInSharedOverlay(zIndexInOverlay = 1f)
                                                .then(
                                                    with(this@composable) {
                                                        Modifier.animateEnterExit(
                                                            enter = fadeIn(tween(180)) + slideInVertically { it },
                                                            exit = fadeOut(tween(140)) + slideOutVertically { it }
                                                        )
                                                    }
                                                )
                                        )
                                    }
                                ) { innerPadding ->
                                    AnimatedContent(
                                        targetState = activeTab,
                                        transitionSpec = {
                                            fadeIn(tween(160)) togetherWith fadeOut(tween(120))
                                        },
                                        label = "home_tab_switcher"
                                    ) { tab ->
                                        when (tab) {
                                            HomeTab.HOME -> HomeScreen(
                                                vehicles = stockVehicles,
                                                savedBuilds = savedBuilds,
                                                myScans = myScans,
                                                contentPadding = innerPadding,
                                                onContinueBuild = { build, sharedKey ->
                                                    openStudio(build.vehicleId, build.sourceType, build.id, sharedKey)
                                                },
                                                onSelectVehicle = { vehicle, sharedKey ->
                                                    openStudio(vehicle.id, "stock", null, sharedKey)
                                                },
                                                onOpenScanTab = { activeTab = HomeTab.SCAN },
                                                onSelectStyle = { styleId ->
                                                    exploreStyle = styleId
                                                    activeTab = HomeTab.EXPLORE
                                                }
                                            )

                                            HomeTab.EXPLORE -> ExploreScreen(
                                                vehicles = stockVehicles,
                                                initialStyle = exploreStyle,
                                                contentPadding = innerPadding,
                                                onSelectVehicle = { vehicle, sharedKey ->
                                                    openStudio(vehicle.id, "stock", null, sharedKey)
                                                }
                                            )

                                            HomeTab.SCAN -> ScanTabScreen(
                                                myScans = myScans,
                                                contentPadding = innerPadding,
                                                onLaunchCameraScan = { navController.navigate(CaptureRoute) },
                                                onOpenScan = { scan, sharedKey ->
                                                    openStudio(scan.id, "scan", null, sharedKey)
                                                }
                                            )

                                            HomeTab.GARAGE -> GarageScreen(
                                                savedBuilds = savedBuilds,
                                                myScans = myScans,
                                                initialTab = garageTab,
                                                contentPadding = innerPadding,
                                                onOpenBuild = { build, sharedKey ->
                                                    openStudio(build.vehicleId, build.sourceType, build.id, sharedKey)
                                                },
                                                onOpenScan = { scan, sharedKey ->
                                                    openStudio(scan.id, "scan", null, sharedKey)
                                                },
                                                onOpenFallbackStock = { stockId, sharedKey ->
                                                    openStudio(stockId, "stock", null, sharedKey)
                                                }
                                            )
                                        }
                                    }
                                }

                                if (showProfileSheet) {
                                    ProfileSettingsSheet(
                                        user = user,
                                        savedBuildsCount = savedBuilds.size,
                                        myScansCount = myScans.size,
                                        usedGarageSlots = savedBuilds.size,
                                        studioLightingEnabled = studioLightingEnabled,
                                        useMetricUnits = useMetricUnits,
                                        wireframeOverlayEnabled = wireframeOverlayDefault,
                                        onToggleStudioLighting = repository::setStudioLightingEnabled,
                                        onSelectMetricUnits = repository::setUseMetricUnits,
                                        onToggleWireframeOverlay = repository::setWireframeOverlayDefault,
                                        onOpenGarageBuilds = {
                                            showProfileSheet = false
                                            garageTab = GarageTab.SAVED_BUILDS
                                            activeTab = HomeTab.GARAGE
                                        },
                                        onOpenGarageScans = {
                                            showProfileSheet = false
                                            garageTab = GarageTab.MY_SCANS
                                            activeTab = HomeTab.GARAGE
                                        },
                                        onCheckForUpdates = {
                                            showProfileSheet = false
                                            updateViewModel.checkForUpdatesManual { message ->
                                                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        onPreviewUpdateGate = {
                                            showProfileSheet = false
                                            updateViewModel.openUpdateGatePreview()
                                        },
                                        onSignOut = {
                                            showProfileSheet = false
                                            if (hasPendingUpdate) {
                                                updateViewModel.triggerPendingUpdateModal()
                                            } else {
                                                navController.navigate(AuthRoute)
                                            }
                                        },
                                        onDismiss = {
                                            showProfileSheet = false
                                            if (hasPendingUpdate) {
                                                updateViewModel.triggerPendingUpdateModal()
                                            }
                                        }
                                    )
                                }
                            }
                        }

                        composable<Studio3DRoute> { backStackEntry ->
                            val route = backStackEntry.toRoute<Studio3DRoute>()
                            val existingBuild = remember(route.buildId, savedBuilds) {
                                route.buildId?.let { id -> savedBuilds.firstOrNull { it.id == id } }
                            }
                            val stockVehicle = remember(route.vehicleId, stockVehicles) {
                                stockVehicles.firstOrNull { it.id == route.vehicleId }
                            }
                            val scannedVehicle = remember(route.vehicleId, myScans) {
                                myScans.firstOrNull { it.id == route.vehicleId }
                            }
                            val displayName = existingBuild?.buildName
                                ?: stockVehicle?.displayName
                                ?: scannedVehicle?.name
                                ?: "911 GT3 RS"
                            val bodyStyle = stockVehicle?.bodyStyle
                                ?: scannedVehicle?.bodyStyle
                                ?: "coupe"
                            val previewKey = existingBuild?.previewKey?.ifBlank { null }
                                ?: stockVehicle?.previewKey?.ifBlank { null }
                                ?: scannedVehicle?.previewKey?.ifBlank { null }
                                ?: "gt3_rs"

                            val assetSource = remember(route.vehicleId, route.sourceType, displayName, bodyStyle, previewKey) {
                                assetRepository.resolveAsset(
                                    vehicleId = route.vehicleId,
                                    sourceType = route.sourceType,
                                    displayName = displayName,
                                    bodyStyle = bodyStyle,
                                    previewKey = previewKey
                                )
                            }

                            val initialRenderState = remember(
                                route.buildId,
                                route.vehicleId,
                                studioLightingEnabled,
                                wireframeOverlayDefault
                            ) {
                                val baseHex = existingBuild?.primarySwatch
                                    ?: stockVehicle?.defaultPaints?.get("body_main")?.hex
                                val swatch = StudioCatalogOptions.swatchByHex(baseHex)
                                val finish = PaintFinish.fromId(
                                    existingBuild?.primaryFinish
                                        ?: stockVehicle?.defaultPaints?.get("body_main")?.finish
                                )
                                VehicleRenderState(
                                    paintName = swatch.name,
                                    paintHex = swatch.hex,
                                    finish = finish,
                                    wheelId = existingBuild?.activeParts?.get("wheels")
                                        ?: StudioCatalogOptions.wheels.first().id,
                                    bodyKitId = existingBuild?.activeParts?.get("body_kit")
                                        ?: existingBuild?.activeKitId
                                        ?: StudioCatalogOptions.bodyKits.first().id,
                                    glassTintId = existingBuild?.activeParts?.get("glass")
                                        ?: StudioCatalogOptions.glassTints[1].id,
                                    studioLightingOn = studioLightingEnabled,
                                    wireframeEnabled = wireframeOverlayDefault
                                )
                            }

                            CompositionLocalProvider(
                                LocalNavAnimatedVisibilityScope provides this@composable
                            ) {
                                Studio3DScreen(
                                    vehicleId = route.vehicleId,
                                    sourceType = route.sourceType,
                                    buildId = route.buildId,
                                    previewKey = previewKey,
                                    sharedKey = route.sharedKey,
                                    assetSource = assetSource,
                                    initialRenderState = initialRenderState,
                                    onSaveBuild = { saved -> repository.saveBuildOffline(saved) },
                                    onExit = {
                                        if (navController.previousBackStackEntry != null) {
                                            navController.popBackStack()
                                        }
                                    }
                                )
                            }
                        }

                        composable<CaptureRoute> {
                            CompositionLocalProvider(
                                LocalNavAnimatedVisibilityScope provides this@composable
                            ) {
                                CaptureHudScreen(
                                    onClose = {
                                        if (navController.previousBackStackEntry != null) {
                                            navController.popBackStack()
                                        }
                                    },
                                    onSubmitScan = { vehicleType, make, model, bodyStyle, confidence ->
                                        repository.addProcessingScan(
                                            vehicleType = vehicleType,
                                            make = make,
                                            model = model,
                                            bodyStyle = bodyStyle,
                                            confidence = confidence
                                        )
                                        garageTab = GarageTab.MY_SCANS
                                        activeTab = HomeTab.GARAGE
                                        if (navController.previousBackStackEntry != null) {
                                            navController.popBackStack()
                                        }
                                    }
                                )
                            }
                        }

                        composable<AuthRoute> {
                            CompositionLocalProvider(
                                LocalNavAnimatedVisibilityScope provides this@composable
                            ) {
                                AuthScreen(
                                    onAuthenticated = { email, displayName ->
                                        repository.signInMock(email, displayName)
                                        activeTab = HomeTab.HOME
                                        navController.navigate(MainShellRoute) {
                                            popUpTo<AuthRoute> { inclusive = true }
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Intercept first user interaction (touch or back) when a newer release is pending
        if (hasPendingUpdate) {
            BackHandler(enabled = true) {
                updateViewModel.triggerPendingUpdateModal()
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            updateViewModel.triggerPendingUpdateModal()
                        }
                    }
            )
        }

        if (isUpdateModalVisible) {
            ForcedUpdateModal(
                uiState = updaterState,
                onStartDownload = updateViewModel::startDownload,
                onRetryInstall = updateViewModel::retryInstall,
                onExitPreview = updateViewModel::dismissManualPreview
            )
        }
    }
}

@Composable
private fun CarooBottomNavigationBar(
    activeTab: HomeTab,
    onSelectTab: (HomeTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val tabs = HomeTab.entries
    val selectedIndex = tabs.indexOf(activeTab).coerceAtLeast(0)
    val density = LocalDensity.current

    val pillWidth = 64.dp
    val pillHeight = 32.dp
    val pillTopOffset = 16.dp
    val pillWidthPx = with(density) { pillWidth.toPx() }
    val pillTopPx = with(density) { pillTopOffset.toPx() }

    var barWidthPx by remember { mutableIntStateOf(0) }
    val animatedIndex by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = CarooMotion.NavPillSpring,
        label = "nav_pill_index"
    )

    // Zero top border / zero divider, full-height 80dp grounded Material 3 bar
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(SurfaceContainerMid)
            .navigationBarsPadding()
            .height(CarooSpacing.navBarHeight)
            .padding(horizontal = CarooSpacing.sm)
            .onSizeChanged { barWidthPx = it.width }
    ) {
        // Spring-animated #2B394A active pill with subtle horizontal stretch in flight
        Box(
            modifier = Modifier
                .graphicsLayer {
                    val slotWidthPx = if (barWidthPx > 0) barWidthPx.toFloat() / tabs.size else 0f
                    alpha = if (barWidthPx > 0) 1f else 0f
                    val distance = abs(animatedIndex - selectedIndex)
                    val stretch = 1f + (distance.coerceIn(0f, 1f) * 0.14f)
                    scaleX = stretch
                    scaleY = 1f - ((stretch - 1f) * 0.25f)
                    translationX = slotWidthPx * animatedIndex + (slotWidthPx - pillWidthPx) / 2f
                    translationY = pillTopPx
                }
                .size(width = pillWidth, height = pillHeight)
                .clip(CircleShape)
                .background(SecondaryContainer)
        )

        Row(modifier = Modifier.fillMaxSize()) {
            tabs.forEach { tab ->
                val selected = tab == activeTab
                val iconTint by animateColorAsState(
                    targetValue = if (selected) OnSecondaryContainer else OnSurfaceVariant,
                    animationSpec = CarooMotion.ColorStateTween,
                    label = "nav_icon_tint"
                )
                val labelColor by animateColorAsState(
                    targetValue = if (selected) OnSurface else OnSurfaceVariant,
                    animationSpec = CarooMotion.ColorStateTween,
                    label = "nav_label_color"
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelectTab(tab) }
                        .padding(top = pillTopOffset),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Top
                ) {
                    Box(
                        modifier = Modifier.size(width = pillWidth, height = pillHeight),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = tab.label,
                            tint = iconTint,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(CarooSpacing.xs))
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = labelColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
