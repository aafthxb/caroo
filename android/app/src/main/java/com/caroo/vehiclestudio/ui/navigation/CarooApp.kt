package com.caroo.vehiclestudio.ui.navigation

import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import androidx.lifecycle.viewmodel.compose.viewModel
import com.caroo.vehiclestudio.data.repository.StudioRepository
import com.caroo.vehiclestudio.ui.screens.auth.AuthScreen
import com.caroo.vehiclestudio.ui.screens.capture.CaptureHudScreen
import com.caroo.vehiclestudio.ui.screens.customizer.CustomizerWebViewScreen
import com.caroo.vehiclestudio.ui.screens.garage.GarageScreen
import com.caroo.vehiclestudio.ui.screens.garage.GarageTab
import com.caroo.vehiclestudio.ui.screens.profile.ProfileSettingsSheet
import com.caroo.vehiclestudio.ui.screens.showroom.ExploreScreen
import com.caroo.vehiclestudio.ui.screens.showroom.HomeScreen
import com.caroo.vehiclestudio.ui.screens.showroom.ScanTabScreen
import com.caroo.vehiclestudio.ui.screens.updater.ForcedUpdateModal
import com.caroo.vehiclestudio.ui.screens.updater.UpdateViewModel
import com.caroo.vehiclestudio.ui.theme.CanvasBg
import com.caroo.vehiclestudio.ui.theme.OnAccent
import com.caroo.vehiclestudio.ui.theme.OnSurface
import com.caroo.vehiclestudio.ui.theme.OnSurfaceMuted
import com.caroo.vehiclestudio.ui.theme.Outline
import com.caroo.vehiclestudio.ui.theme.OutlineVariant
import com.caroo.vehiclestudio.ui.theme.Primary
import com.caroo.vehiclestudio.ui.theme.SpaceGroteskFamily
import com.caroo.vehiclestudio.ui.theme.SurfaceContainer
import com.caroo.vehiclestudio.ui.theme.SurfaceContainerLow

private sealed interface AppDestination {
    data object Auth : AppDestination
    data class Home(
        val tab: HomeTab = HomeTab.HOME,
        val garageTab: GarageTab = GarageTab.SAVED_BUILDS,
        val exploreStyle: String = "all"
    ) : AppDestination
    data object Capture : AppDestination
    data class Customizer(
        val vehicleId: String,
        val sourceType: String,
        val buildId: String? = null
    ) : AppDestination
}

private enum class HomeTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Rounded.Home),
    EXPLORE("Explore", Icons.Rounded.Explore),
    SCAN("Scan", Icons.Rounded.ViewInAr),
    GARAGE("Garage", Icons.Rounded.DirectionsCar)
}

private fun getInitials(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return when {
        parts.isEmpty() -> "C"
        parts.size == 1 -> parts[0].take(1).uppercase()
        else -> "${parts.first().first()}${parts.last().first()}".uppercase()
    }
}

@Composable
fun CarooApp(
    repository: StudioRepository,
    updateViewModel: UpdateViewModel = viewModel()
) {
    val updaterState by updateViewModel.uiState.collectAsState()
    val hasPendingUpdate = updaterState.pendingUpdate != null && !updaterState.isUpdateModalVisible
    val isUpdateModalVisible = updaterState.isUpdateModalVisible && updaterState.pendingUpdate != null

    val stockVehicles by repository.stockVehicles.collectAsState()
    val savedBuilds by repository.savedBuilds.collectAsState()
    val myScans by repository.myScans.collectAsState()
    val user by repository.user.collectAsState()
    val customizerBaseUrl by repository.customizerBaseUrl.collectAsState()
    val authToken by repository.authToken.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current

    var destination by remember { mutableStateOf<AppDestination>(AppDestination.Auth) }
    var lastHome by remember { mutableStateOf(AppDestination.Home()) }
    var showProfileSheet by remember { mutableStateOf(false) }

    LaunchedEffect(isUpdateModalVisible) {
        if (isUpdateModalVisible) {
            showProfileSheet = false
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (isUpdateModalVisible && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        Modifier.blur(12.dp)
                    } else {
                        Modifier
                    }
                )
        ) {
            when (val dest = destination) {
                is AppDestination.Auth -> {
                    AuthScreen(
                        onAuthenticated = { email, displayName ->
                            repository.signInMock(email, displayName)
                            val next = AppDestination.Home(HomeTab.HOME)
                            lastHome = next
                            destination = next
                        }
                    )
                }

                is AppDestination.Capture -> {
                    CaptureHudScreen(
                        onClose = { destination = lastHome },
                        onSubmitScan = { vehicleType, make, model, bodyStyle, confidence ->
                            repository.addProcessingScan(vehicleType, make, model, bodyStyle, confidence)
                            val garageDest = AppDestination.Home(HomeTab.GARAGE, GarageTab.MY_SCANS)
                            lastHome = garageDest
                            destination = garageDest
                        }
                    )
                }

                is AppDestination.Customizer -> {
                    CustomizerWebViewScreen(
                        baseUrl = customizerBaseUrl,
                        vehicleId = dest.vehicleId,
                        sourceType = dest.sourceType,
                        buildId = dest.buildId,
                        authToken = authToken,
                        userId = user.id,
                        onBuildSaved = { json -> repository.upsertSavedBuildFromJson(json) },
                        onAuthExpired = { destination = AppDestination.Auth },
                        onCheckForUpdates = {
                            updateViewModel.checkForUpdatesManual { message ->
                                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                            }
                        },
                        onExit = { destination = lastHome }
                    )
                }

                is AppDestination.Home -> {
                    val userInitials = remember(user.displayName) { getInitials(user.displayName) }

                    BackHandler(enabled = dest.tab != HomeTab.HOME && !showProfileSheet) {
                        val homeDest = AppDestination.Home(HomeTab.HOME)
                        lastHome = homeDest
                        destination = homeDest
                    }

                    Scaffold(
                        containerColor = CanvasBg,
                        topBar = {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(CanvasBg)
                                    .statusBarsPadding()
                                    .padding(horizontal = 20.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "CAROO",
                                    fontFamily = SpaceGroteskFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 16.sp,
                                    letterSpacing = 1.8.sp,
                                    color = OnSurface,
                                    modifier = Modifier.clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        val homeDest = AppDestination.Home(HomeTab.HOME)
                                        lastHome = homeDest
                                        destination = homeDest
                                        showProfileSheet = false
                                    }
                                )

                                Surface(
                                    shape = CircleShape,
                                    color = if (showProfileSheet) Primary else SurfaceContainer,
                                    border = BorderStroke(
                                        1.dp,
                                        if (showProfileSheet) Primary else OutlineVariant
                                    ),
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .clickable { showProfileSheet = !showProfileSheet }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = userInitials,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = if (showProfileSheet) OnAccent else OnSurface
                                        )
                                    }
                                }
                            }
                        },
                        bottomBar = {
                            FourSlotSlidingBottomBar(
                                activeTab = dest.tab,
                                onSelectTab = { tab ->
                                    val next = AppDestination.Home(tab = tab)
                                    lastHome = next
                                    destination = next
                                }
                            )
                        }
                    ) { innerPadding ->
                        AnimatedContent(
                            targetState = dest.tab,
                            transitionSpec = {
                                fadeIn(tween(120)) togetherWith fadeOut(tween(90))
                            },
                            label = "home_tab_transition"
                        ) { tab ->
                            when (tab) {
                                HomeTab.HOME -> {
                                    HomeScreen(
                                        vehicles = stockVehicles,
                                        savedBuilds = savedBuilds,
                                        myScans = myScans,
                                        contentPadding = innerPadding,
                                        onContinueBuild = { build ->
                                            destination = AppDestination.Customizer(
                                                vehicleId = build.vehicleId,
                                                sourceType = build.sourceType,
                                                buildId = build.id
                                            )
                                        },
                                        onSelectVehicle = { vehicle ->
                                            destination = AppDestination.Customizer(
                                                vehicleId = vehicle.id,
                                                sourceType = "stock"
                                            )
                                        },
                                        onOpenScanTab = {
                                            val next = AppDestination.Home(HomeTab.SCAN)
                                            lastHome = next
                                            destination = next
                                        },
                                        onSelectStyle = { styleId ->
                                            val next = AppDestination.Home(
                                                tab = HomeTab.EXPLORE,
                                                exploreStyle = styleId
                                            )
                                            lastHome = next
                                            destination = next
                                        }
                                    )
                                }

                                HomeTab.EXPLORE -> {
                                    ExploreScreen(
                                        vehicles = stockVehicles,
                                        initialStyle = dest.exploreStyle,
                                        contentPadding = innerPadding,
                                        onSelectVehicle = { vehicle ->
                                            destination = AppDestination.Customizer(
                                                vehicleId = vehicle.id,
                                                sourceType = "stock"
                                            )
                                        }
                                    )
                                }

                                HomeTab.SCAN -> {
                                    ScanTabScreen(
                                        vehicles = stockVehicles,
                                        myScans = myScans,
                                        contentPadding = innerPadding,
                                        onLaunchCameraScan = { destination = AppDestination.Capture },
                                        onOpenScan = { scan ->
                                            destination = AppDestination.Customizer(
                                                vehicleId = scan.id,
                                                sourceType = "scan"
                                            )
                                        }
                                    )
                                }

                                HomeTab.GARAGE -> {
                                    GarageScreen(
                                        savedBuilds = savedBuilds,
                                        myScans = myScans,
                                        initialTab = dest.garageTab,
                                        contentPadding = innerPadding,
                                        onOpenBuild = { build ->
                                            destination = AppDestination.Customizer(
                                                vehicleId = build.vehicleId,
                                                sourceType = build.sourceType,
                                                buildId = build.id
                                            )
                                        },
                                        onOpenScan = { scan ->
                                            destination = AppDestination.Customizer(
                                                vehicleId = scan.id,
                                                sourceType = "scan"
                                            )
                                        },
                                        onOpenFallbackStock = { stockId ->
                                            destination = AppDestination.Customizer(
                                                vehicleId = stockId,
                                                sourceType = "stock"
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }

                    if (showProfileSheet) {
                        val usedGarageSlots = remember(savedBuilds, myScans) {
                            val coveredScanIds = savedBuilds
                                .filter { it.sourceType == "scan" }
                                .map { it.vehicleId }
                                .toSet()
                            savedBuilds.size + myScans.count {
                                it.status == "completed" && it.id !in coveredScanIds
                            }
                        }

                        ProfileSettingsSheet(
                            user = user,
                            customizerBaseUrl = customizerBaseUrl,
                            previousTabLabel = dest.tab.label,
                            savedBuildsCount = savedBuilds.size,
                            myScansCount = myScans.size,
                            usedGarageSlots = usedGarageSlots,
                            onOpenGarageBuilds = {
                                showProfileSheet = false
                                val next = AppDestination.Home(
                                    tab = HomeTab.GARAGE,
                                    garageTab = GarageTab.SAVED_BUILDS
                                )
                                lastHome = next
                                destination = next
                            },
                            onOpenGarageScans = {
                                showProfileSheet = false
                                val next = AppDestination.Home(
                                    tab = HomeTab.GARAGE,
                                    garageTab = GarageTab.MY_SCANS
                                )
                                lastHome = next
                                destination = next
                            },
                            onCheckForUpdates = {
                                showProfileSheet = false
                                updateViewModel.checkForUpdatesManual { message ->
                                    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                                }
                            },
                            onSaveBaseUrl = {
                                if (hasPendingUpdate) {
                                    updateViewModel.triggerPendingUpdateModal()
                                } else {
                                    repository.updateCustomizerBaseUrl(it)
                                }
                            },
                            onPreviewUpdateGate = { updateViewModel.openUpdateGatePreview() },
                            onSignOut = {
                                if (hasPendingUpdate) {
                                    updateViewModel.triggerPendingUpdateModal()
                                } else {
                                    destination = AppDestination.Auth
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
private fun FourSlotSlidingBottomBar(
    activeTab: HomeTab,
    onSelectTab: (HomeTab) -> Unit
) {
    val tabs = HomeTab.entries
    val selectedIndex = tabs.indexOf(activeTab).coerceAtLeast(0)
    val density = LocalDensity.current

    val circleSize = 44.dp
    val circleTopY = (-16).dp
    val iconTopPadding = 12.dp
    val iconBoxSize = 24.dp

    val circleSizePx = with(density) { circleSize.toPx() }
    val circleTopYPx = with(density) { circleTopY.toPx() }
    val circleCenterYPx = circleTopYPx + circleSizePx / 2f
    val iconUnshiftedCenterYPx = with(density) { (iconTopPadding + iconBoxSize / 2f).toPx() }
    val iconLiftPx = circleCenterYPx - iconUnshiftedCenterYPx

    var barWidthPx by remember { mutableIntStateOf(0) }
    val animatedIndex by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = spring(
            stiffness = 420f,
            dampingRatio = 0.78f
        ),
        label = "nav_indicator_index"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(SurfaceContainerLow.copy(alpha = 0.96f))
            .navigationBarsPadding()
    ) {
        HorizontalDivider(thickness = 1.dp, color = OutlineVariant)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 20.dp)
                .onSizeChanged { barWidthPx = it.width }
        ) {
            // Sliding elevated white active circle
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        val tabWidthPx = if (barWidthPx > 0) {
                            barWidthPx.toFloat() / tabs.size
                        } else {
                            0f
                        }
                        alpha = if (barWidthPx > 0) 1f else 0f
                        translationX = tabWidthPx * animatedIndex + (tabWidthPx - circleSizePx) / 2f
                        translationY = circleTopYPx
                    }
                    .size(circleSize)
                    .clip(CircleShape)
                    .background(Primary)
                    .border(4.dp, CanvasBg, CircleShape)
            )

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.Top
            ) {
                tabs.forEachIndexed { index, tab ->
                    val selected = tab == activeTab

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onSelectTab(tab) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = iconTopPadding)
                                .size(iconBoxSize)
                                .graphicsLayer {
                                    val progress = (1f - abs(animatedIndex - index)).coerceIn(0f, 1f)
                                    translationY = iconLiftPx * progress
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = if (selected) OnAccent else OnSurfaceMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (selected) OnSurface else OnSurfaceMuted
                        )
                    }
                }
            }
        }
    }
}
