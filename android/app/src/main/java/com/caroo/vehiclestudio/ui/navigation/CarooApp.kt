package com.caroo.vehiclestudio.ui.navigation

import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Garage
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.caroo.vehiclestudio.data.repository.StudioRepository
import com.caroo.vehiclestudio.ui.screens.auth.AuthScreen
import com.caroo.vehiclestudio.ui.screens.capture.CaptureHudScreen
import com.caroo.vehiclestudio.ui.screens.customizer.CustomizerWebViewScreen
import com.caroo.vehiclestudio.ui.screens.garage.GarageScreen
import com.caroo.vehiclestudio.ui.screens.garage.GarageTab
import com.caroo.vehiclestudio.ui.screens.profile.ProfileSettingsSheet
import com.caroo.vehiclestudio.ui.screens.showroom.ShowroomScreen
import com.caroo.vehiclestudio.ui.screens.updater.ForcedUpdateModal
import com.caroo.vehiclestudio.ui.screens.updater.UpdateViewModel
import com.caroo.vehiclestudio.ui.theme.AccentPrimary
import com.caroo.vehiclestudio.ui.theme.BorderSubtle
import com.caroo.vehiclestudio.ui.theme.CanvasBg
import com.caroo.vehiclestudio.ui.theme.JetBrainsMonoFamily
import com.caroo.vehiclestudio.ui.theme.SurfaceCard
import com.caroo.vehiclestudio.ui.theme.TextMuted
import com.caroo.vehiclestudio.ui.theme.TextPrimary

private sealed interface AppDestination {
    data object Auth : AppDestination
    data class Home(val tab: HomeTab = HomeTab.SHOWROOM, val garageTab: GarageTab = GarageTab.SAVED_BUILDS) : AppDestination
    data object Capture : AppDestination
    data class Customizer(
        val vehicleId: String,
        val sourceType: String,
        val buildId: String? = null
    ) : AppDestination
}

private enum class HomeTab { SHOWROOM, GARAGE }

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
                            val next = AppDestination.Home(HomeTab.SHOWROOM)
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
                    Scaffold(
                        containerColor = CanvasBg,
                        topBar = {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(CanvasBg)
                                    .statusBarsPadding()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Caroo Studio",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = if (dest.tab == HomeTab.SHOWROOM) "DARK STUDIO HUD" else "GARAGE & SCANS",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 9.sp,
                                        color = AccentPrimary
                                    )
                                }

                                // Top-right Profile Avatar
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(SurfaceCard)
                                        .clickable { showProfileSheet = true },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = SurfaceCard,
                                        border = BorderStroke(1.dp, BorderSubtle),
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = user.displayName.take(1).uppercase(),
                                                style = MaterialTheme.typography.titleSmall,
                                                color = AccentPrimary,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        },
                        bottomBar = {
                            ThreeSlotBottomBar(
                                activeTab = dest.tab,
                                onSelectTab = { tab ->
                                    val next = AppDestination.Home(tab)
                                    lastHome = next
                                    destination = next
                                },
                                onLaunchScan = { destination = AppDestination.Capture }
                            )
                        }
                    ) { innerPadding ->
                        if (dest.tab == HomeTab.SHOWROOM) {
                            ShowroomScreen(
                                vehicles = stockVehicles,
                                contentPadding = innerPadding,
                                onSelectVehicle = { vehicle ->
                                    destination = AppDestination.Customizer(
                                        vehicleId = vehicle.id,
                                        sourceType = "stock"
                                    )
                                }
                            )
                        } else {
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

                    if (showProfileSheet) {
                        ProfileSettingsSheet(
                            user = user,
                            customizerBaseUrl = customizerBaseUrl,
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
private fun ThreeSlotBottomBar(
    activeTab: HomeTab,
    onSelectTab: (HomeTab) -> Unit,
    onLaunchScan: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding(),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            color = SurfaceCard,
            border = BorderStroke(1.dp, BorderSubtle),
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomTabSlot(
                    label = "Showroom",
                    icon = Icons.Rounded.DirectionsCar,
                    selected = activeTab == HomeTab.SHOWROOM,
                    onClick = { onSelectTab(HomeTab.SHOWROOM) },
                    modifier = Modifier.weight(1f)
                )

                // Spacer reserved for elevated center Scan 360° FAB
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(top = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Scan 360°",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        color = AccentPrimary
                    )
                }

                BottomTabSlot(
                    label = "My Garage",
                    icon = Icons.Rounded.Garage,
                    selected = activeTab == HomeTab.GARAGE,
                    onClick = { onSelectTab(HomeTab.GARAGE) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Elevated Center Scan 360° FAB
        FloatingActionButton(
            onClick = onLaunchScan,
            shape = CircleShape,
            containerColor = AccentPrimary,
            contentColor = TextPrimary,
            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 8.dp),
            modifier = Modifier
                .offset(y = (-24).dp)
                .size(58.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.CameraAlt,
                contentDescription = "Scan 360°",
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

@Composable
private fun BottomTabSlot(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) AccentPrimary else TextMuted,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) TextPrimary else TextMuted
        )
    }
}
