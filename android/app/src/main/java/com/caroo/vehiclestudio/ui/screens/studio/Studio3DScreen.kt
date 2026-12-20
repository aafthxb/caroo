package com.caroo.vehiclestudio.ui.screens.studio

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription as semanticsContentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected as semanticsSelected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.caroo.vehiclestudio.R
import com.caroo.vehiclestudio.data.model.SavedBuild
import com.caroo.vehiclestudio.data.studio.PaintFinish
import com.caroo.vehiclestudio.data.studio.PaintSwatchOption
import com.caroo.vehiclestudio.data.studio.StudioAssetSource
import com.caroo.vehiclestudio.data.studio.StudioCatalogOptions
import com.caroo.vehiclestudio.data.studio.StudioCategoryTab
import com.caroo.vehiclestudio.data.studio.StudioHistoryController
import com.caroo.vehiclestudio.data.studio.StudioModelCapabilities
import com.caroo.vehiclestudio.data.studio.VehicleRenderState
import com.caroo.vehiclestudio.data.studio.formatRgbToHex
import com.caroo.vehiclestudio.data.studio.parseHexToRgb
import com.caroo.vehiclestudio.ui.components.CarooStudioImage
import com.caroo.vehiclestudio.ui.components.carooSharedBounds
import com.caroo.vehiclestudio.ui.components.carooSharedElement
import com.caroo.vehiclestudio.ui.components.rememberSingleFlightGuard
import com.caroo.vehiclestudio.ui.theme.CarooMotion
import com.caroo.vehiclestudio.ui.theme.CarooSpacing
import com.caroo.vehiclestudio.ui.theme.CarooTheme
import com.caroo.vehiclestudio.ui.theme.CycloramaDimCenter
import com.caroo.vehiclestudio.ui.theme.CycloramaLitCenter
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
import com.caroo.vehiclestudio.ui.theme.parseHexColor
import com.caroo.vehiclestudio.ui.theme.tabularNums
import kotlin.math.abs
import kotlinx.coroutines.delay

@Composable
fun Studio3DScreen(
    vehicleId: String,
    sourceType: String,
    buildId: String?,
    previewKey: String,
    sharedKey: String,
    assetSource: StudioAssetSource,
    initialRenderState: VehicleRenderState,
    onSaveBuild: (SavedBuild) -> Unit,
    onExit: () -> Unit
) {
    val controller = remember(vehicleId, buildId) {
        StudioHistoryController(initialRenderState)
    }
    var renderState by remember(vehicleId, buildId) { mutableStateOf(controller.current) }
    var historyVersion by remember(vehicleId, buildId) { mutableIntStateOf(0) }
    var activeTab by remember { mutableStateOf(StudioCategoryTab.PAINT) }
    var showCustomColorDialog by remember { mutableStateOf(false) }
    var isSheetExpanded by remember { mutableStateOf(false) }
    var savedFeedbackActive by remember { mutableStateOf(false) }
    var dragPanPx by remember { mutableFloatStateOf(0f) }
    var cameraResetTrigger by remember(vehicleId, buildId) { mutableIntStateOf(0) }
    var isExiting by remember { mutableStateOf(false) }
    var unmountSceneForExit by remember { mutableStateOf(false) }

    val saveGuard = rememberSingleFlightGuard(cooldownMs = 600L)
    val exitGuard = rememberSingleFlightGuard(cooldownMs = 600L)

    val requestExit: () -> Unit = {
        exitGuard.run {
            isExiting = true
        }
    }

    BackHandler(enabled = !isExiting && !showCustomColorDialog) {
        requestExit()
    }

    LaunchedEffect(isExiting) {
        if (isExiting) {
            delay(CarooMotion.StudioExitCoverMs.toLong())
            unmountSceneForExit = true
            onExit()
        }
    }

    LaunchedEffect(savedFeedbackActive) {
        if (savedFeedbackActive) {
            delay(1400L)
            savedFeedbackActive = false
        }
    }

    val effectiveBuildId = remember(buildId, vehicleId) {
        buildId ?: "build_${vehicleId}_${sourceType}"
    }
    val vehicleName = remember(assetSource) {
        when (assetSource) {
            is StudioAssetSource.ReferenceImagePreview -> assetSource.vehicleName
            is StudioAssetSource.LocalAssetGlb -> assetSource.fallbackPreview.vehicleName
            is StudioAssetSource.RemoteGlbModel -> assetSource.modelId
        }
    }
    val showingLive3D = assetSource is StudioAssetSource.LocalAssetGlb && !renderState.wireframeEnabled
    val localAssetPath = (assetSource as? StudioAssetSource.LocalAssetGlb)?.assetPath
    var isModelReady by remember(showingLive3D, localAssetPath) {
        mutableStateOf(!showingLive3D)
    }

    val triggerSave: () -> Unit = {
        saveGuard.run {
            val saved = controller.toSavedBuild(
                buildId = effectiveBuildId,
                vehicleId = vehicleId,
                sourceType = sourceType,
                vehicleName = vehicleName,
                previewKey = previewKey
            )
            onSaveBuild(saved)
            savedFeedbackActive = true
        }
    }

    val cycloramaCenterColor by animateColorAsState(
        targetValue = if (renderState.studioLightingOn) CycloramaLitCenter else CycloramaDimCenter,
        animationSpec = CarooMotion.ColorStateTween,
        label = "cyclorama_lighting"
    )
    val sheetContentHeight by animateDpAsState(
        targetValue = if (isSheetExpanded) 236.dp else 136.dp,
        animationSpec = CarooMotion.SheetSnapSpring,
        label = "studio_sheet_height"
    )

    val canUndo = remember(historyVersion) { controller.canUndo }
    val canRedo = remember(historyVersion) { controller.canRedo }

    val localGlbSource = assetSource as? StudioAssetSource.LocalAssetGlb
    val modelCapabilities = localGlbSource?.capabilities ?: StudioModelCapabilities.PREVIEW_DEFAULT
    val creatorAttribution = localGlbSource?.creatorAttribution

    val selectedWheel = remember(renderState.wheelId, modelCapabilities.singleMeshWheels) {
        StudioCatalogOptions.wheelOptionFor(renderState.wheelId, modelCapabilities.singleMeshWheels)
    }
    val selectedCaliper = remember(renderState.caliperId) {
        StudioCatalogOptions.calipers.firstOrNull { it.id == renderState.caliperId }
            ?: StudioCatalogOptions.calipers.first()
    }
    val selectedGlass = remember(renderState.glassTintId) {
        StudioCatalogOptions.glassTints.firstOrNull { it.id == renderState.glassTintId }
            ?: StudioCatalogOptions.glassTints[1]
    }
    val selectedPaintColor = remember(renderState.paintHex) { parseHexColor(renderState.paintHex) }
    val stageShape = remember { RoundedCornerShape(20.dp) }
    val stageTopScrimBrush = remember {
        Brush.verticalGradient(
            0.0f to ObsidianSurface.copy(alpha = 0.52f),
            0.22f to Color.Transparent,
            0.70f to Color.Transparent,
            1.0f to ObsidianSurface.copy(alpha = 0.62f)
        )
    }
    val stageFloorVignetteBrush = remember {
        Brush.verticalGradient(
            colors = listOf(Color.Transparent, ObsidianSurface.copy(alpha = 0.85f))
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianSurface)
    ) {
        // Full-bleed studio backdrop image behind the transparent 3D viewport
        Image(
            painter = painterResource(id = R.drawable.studio_backdrop),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        // Subtle vertical scrim so floating top bar and bottom sheet remain crisp and legible
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(stageTopScrimBrush)
        )

        // Full-bleed live 3D viewport behind the floating header, rail, and bottom sheet
        if (showingLive3D && localGlbSource != null) {
            Caroo3DViewport(
                assetPath = localGlbSource.assetPath,
                renderState = renderState,
                cameraResetTrigger = cameraResetTrigger,
                backgroundColor = Color.Transparent,
                isExiting = unmountSceneForExit,
                onReadyChanged = { ready -> isModelReady = ready },
                modifier = Modifier.fillMaxSize(),
                loadingContent = {
                    Studio3DLoadingSkeleton(vehicleName = vehicleName)
                }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ObsidianSurface)
                        .padding(start = CarooSpacing.lg, end = 64.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 10f)
                            .clip(stageShape)
                            .background(SurfaceContainerLow)
                    ) {
                        ReferenceImagePreviewContent(
                            assetSource = localGlbSource.fallbackPreview,
                            vehicleName = vehicleName,
                            sharedKey = sharedKey,
                            stageShape = stageShape,
                            renderState = renderState,
                            selectedPaintColor = selectedPaintColor,
                            selectedGlassOverlayAlpha = selectedGlass.overlayAlpha,
                            dragPanPx = dragPanPx
                        )
                    }
                }
            }
        }

        Column(modifier = Modifier.fillMaxSize()) {
            // Minimal Floating Top Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = CarooSpacing.lg, vertical = CarooSpacing.md)
            ) {
                StudioRoundIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    containerColor = SurfaceContainerHigh,
                    iconTint = OnSurface,
                    onClick = requestExit,
                    modifier = Modifier.align(Alignment.CenterStart)
                )

                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 96.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = vehicleName,
                        style = MaterialTheme.typography.headlineMedium,
                        color = OnSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.carooSharedBounds(key = "vehicle-title-$sharedKey")
                    )
                    Text(
                        text = "Studio",
                        style = MaterialTheme.typography.bodySmall,
                        color = OnSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }

                Row(
                    modifier = Modifier.align(Alignment.CenterEnd),
                    horizontalArrangement = Arrangement.spacedBy(CarooSpacing.sm)
                ) {
                    StudioRoundIconButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = "Reset camera",
                        containerColor = SurfaceContainerHigh,
                        iconTint = OnSurfaceVariant,
                        onClick = {
                            dragPanPx = 0f
                            cameraResetTrigger += 1
                            renderState = controller.resetCamera()
                        }
                    )
                    StudioRoundIconButton(
                        icon = Icons.Rounded.Bookmark,
                        contentDescription = "Save build",
                        containerColor = Primary,
                        iconTint = OnPrimary,
                        onClick = triggerSave
                    )
                }
            }

            // Open interactive stage area (passthrough to full-bleed Caroo3DViewport when live 3D is active)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .then(
                        if (!showingLive3D) {
                            Modifier
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(cycloramaCenterColor, ObsidianSurface),
                                        radius = 780f
                                    )
                                )
                                .pointerInput(Unit) {
                                    detectHorizontalDragGestures(
                                        onDragEnd = { dragPanPx = 0f },
                                        onDragCancel = { dragPanPx = 0f },
                                        onHorizontalDrag = { _, dragAmount ->
                                            dragPanPx = (dragPanPx + dragAmount * 0.45f).coerceIn(-64f, 64f)
                                        }
                                    )
                                }
                        } else {
                            Modifier
                        }
                    )
            ) {
                if (!showingLive3D) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .fillMaxWidth()
                            .padding(start = CarooSpacing.lg, end = 64.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(CarooSpacing.md)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 10f)
                                .carooSharedBounds(
                                    key = "vehicle-container-$sharedKey",
                                    clipShape = stageShape
                                )
                                .background(SurfaceContainerLow)
                        ) {
                            when (assetSource) {
                                is StudioAssetSource.ReferenceImagePreview -> {
                                    ReferenceImagePreviewContent(
                                        assetSource = assetSource,
                                        vehicleName = vehicleName,
                                        sharedKey = sharedKey,
                                        stageShape = stageShape,
                                        renderState = renderState,
                                        selectedPaintColor = selectedPaintColor,
                                        selectedGlassOverlayAlpha = selectedGlass.overlayAlpha,
                                        dragPanPx = dragPanPx
                                    )
                                }

                                is StudioAssetSource.LocalAssetGlb -> {
                                    ReferenceImagePreviewContent(
                                        assetSource = assetSource.fallbackPreview,
                                        vehicleName = vehicleName,
                                        sharedKey = sharedKey,
                                        stageShape = stageShape,
                                        renderState = renderState,
                                        selectedPaintColor = selectedPaintColor,
                                        selectedGlassOverlayAlpha = selectedGlass.overlayAlpha,
                                        dragPanPx = dragPanPx
                                    )
                                }

                                is StudioAssetSource.RemoteGlbModel -> {
                                    // Future SceneView / Filament integration seam (not wired in offline phase)
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "3D Model Seam Ready",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = OnSurfaceVariant
                                        )
                                    }
                                }
                            }

                            // Bottom studio floor vignette
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .background(stageFloorVignetteBrush)
                            )
                        }

                        // Quiet plain-text stage readout below photo frame
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "${renderState.cameraPreset.label} / ${renderState.paintName} ${renderState.finish.label} / ${selectedWheel.name}",
                                style = MaterialTheme.typography.bodySmall.tabularNums(),
                                color = OnSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                            if (!creatorAttribution.isNullOrBlank()) {
                                Text(
                                    text = "3D Model: $creatorAttribution",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OnSurfaceVariant.copy(alpha = 0.72f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    // Quiet plain-text stage readout + creator credit floating cleanly above the bottom sheet
                    androidx.compose.animation.AnimatedVisibility(
                        visible = isModelReady,
                        enter = fadeIn(tween(320)) + slideInVertically(
                            animationSpec = tween(320),
                            initialOffsetY = { it / 3 }
                        ),
                        exit = fadeOut(tween(180)),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = CarooSpacing.xl, vertical = CarooSpacing.md)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "${renderState.cameraPreset.label} / ${renderState.paintName} ${renderState.finish.label} / ${selectedWheel.name}",
                                style = MaterialTheme.typography.bodySmall.tabularNums(),
                                color = OnSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                            if (!creatorAttribution.isNullOrBlank()) {
                                Text(
                                    text = "3D Model: $creatorAttribution",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OnSurfaceVariant.copy(alpha = 0.72f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                // Minimal Right-Side Vertical Tonal Rail
                androidx.compose.animation.AnimatedVisibility(
                    visible = !showingLive3D || isModelReady,
                    enter = fadeIn(tween(320)) + slideInVertically(
                        animationSpec = tween(320),
                        initialOffsetY = { it / 4 }
                    ),
                    exit = fadeOut(tween(180)),
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = CarooSpacing.lg)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(CarooSpacing.sm)
                    ) {
                        StudioRoundIconButton(
                            icon = Icons.Rounded.LightMode,
                            contentDescription = "Toggle studio lighting",
                            containerColor = if (renderState.studioLightingOn) SecondaryContainer else SurfaceContainerHigh,
                            iconTint = if (renderState.studioLightingOn) OnSecondaryContainer else OnSurfaceVariant,
                            onClick = { renderState = controller.toggleLighting() }
                        )
                        StudioRoundIconButton(
                            icon = Icons.Rounded.Cameraswitch,
                            contentDescription = "Cycle camera angle",
                            containerColor = SurfaceContainerHigh,
                            iconTint = OnSurfaceVariant,
                            onClick = {
                                dragPanPx = 0f
                                renderState = controller.cycleCamera()
                            }
                        )
                    }
                }
            }

            // Customization Bottom Sheet Dock (28dp top radius, #181B21 tonal surface)
        AnimatedVisibility(
            visible = !showingLive3D || isModelReady,
            enter = fadeIn(tween(320)) + slideInVertically(
                animationSpec = tween(320),
                initialOffsetY = { it / 6 }
            ),
            exit = fadeOut(tween(180)) + slideOutVertically(
                animationSpec = tween(180),
                targetOffsetY = { it / 6 }
            )
        ) {
        Surface(
            color = SurfaceContainerLow,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            tonalElevation = 0.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = CarooSpacing.lg)
                    .padding(top = CarooSpacing.md, bottom = CarooSpacing.xl),
                verticalArrangement = Arrangement.spacedBy(CarooSpacing.lg)
            ) {
                // Centered drag handle (tap or drag vertically to expand/collapse)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { isSheetExpanded = !isSheetExpanded }
                        .pointerInput(Unit) {
                            detectVerticalDragGestures { _, dragAmount ->
                                if (dragAmount < -18f) isSheetExpanded = true
                                if (dragAmount > 18f) isSheetExpanded = false
                            }
                        }
                        .padding(vertical = CarooSpacing.xs),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(36.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(SurfaceContainerHighest)
                    )
                }

                // Horizontal Scrollable Pill Category Tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(CarooSpacing.sm)
                ) {
                    StudioCategoryTab.entries.forEach { tab ->
                        val selected = tab == activeTab
                        val tabLabel = when {
                            tab == StudioCategoryTab.WHEELS && modelCapabilities.singleMeshWheels -> "Wheel Finish"
                            tab == StudioCategoryTab.BODY_KIT && modelCapabilities.trimOnlyAccents -> "Trim"
                            else -> tab.label
                        }
                        val bg by animateColorAsState(
                            targetValue = if (selected) SecondaryContainer else SurfaceContainerHigh,
                            animationSpec = CarooMotion.ColorStateTween,
                            label = "studio_tab_bg"
                        )
                        val fg by animateColorAsState(
                            targetValue = if (selected) OnSecondaryContainer else OnSurfaceVariant,
                            animationSpec = CarooMotion.ColorStateTween,
                            label = "studio_tab_fg"
                        )
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(bg)
                                .clickable { activeTab = tab }
                                .padding(horizontal = CarooSpacing.lg, vertical = CarooSpacing.sm)
                        ) {
                            Text(
                                text = tabLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = fg,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Active Category Panel
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(sheetContentHeight)
                        .verticalScroll(rememberScrollState())
                ) {
                    AnimatedContent(
                        targetState = activeTab,
                        transitionSpec = {
                            fadeIn(tween(150)) togetherWith fadeOut(tween(120))
                        },
                        label = "studio_category_panel"
                    ) { tab ->
                        when (tab) {
                            StudioCategoryTab.PAINT -> PaintTabPanel(
                                state = renderState,
                                onOpenCustomColorPicker = { showCustomColorDialog = true },
                                onSelectSwatch = { swatch ->
                                    renderState = controller.applyEdit {
                                        it.copy(paintName = swatch.name, paintHex = swatch.hex)
                                    }
                                    historyVersion += 1
                                },
                                onSelectFinish = { finish ->
                                    renderState = controller.applyEdit {
                                        it.copy(finish = finish)
                                    }
                                    historyVersion += 1
                                },
                                onToggleTwoToneRoof = {
                                    renderState = controller.applyEdit {
                                        it.copy(twoToneRoof = !it.twoToneRoof)
                                    }
                                    historyVersion += 1
                                }
                            )

                            StudioCategoryTab.FINISH -> FinishTabPanel(
                                activeFinish = renderState.finish,
                                onSelectFinish = { finish ->
                                    renderState = controller.applyEdit { it.copy(finish = finish) }
                                    historyVersion += 1
                                }
                            )

                            StudioCategoryTab.WHEELS -> WheelsTabPanel(
                                activeWheelId = renderState.wheelId,
                                singleMeshWheels = modelCapabilities.singleMeshWheels,
                                onSelectWheel = { wheelId ->
                                    renderState = controller.applyEdit { it.copy(wheelId = wheelId) }
                                    historyVersion += 1
                                }
                            )

                            StudioCategoryTab.CALIPERS -> CalipersTabPanel(
                                activeCaliper = selectedCaliper,
                                available = modelCapabilities.hasCaliperSlot,
                                onSelectCaliper = { caliperId ->
                                    renderState = controller.applyEdit { it.copy(caliperId = caliperId) }
                                    historyVersion += 1
                                }
                            )

                            StudioCategoryTab.BODY_KIT -> BodyKitTabPanel(
                                activeKitId = renderState.bodyKitId,
                                trimOnlyAccents = modelCapabilities.trimOnlyAccents,
                                onSelectKit = { kitId ->
                                    renderState = controller.applyEdit { it.copy(bodyKitId = kitId) }
                                    historyVersion += 1
                                }
                            )

                            StudioCategoryTab.GLASS -> GlassTabPanel(
                                activeGlass = selectedGlass,
                                onSelectGlass = { glassId ->
                                    renderState = controller.applyEdit { it.copy(glassTintId = glassId) }
                                    historyVersion += 1
                                }
                            )
                        }
                    }
                }

                // Bottom Action Bar: Undo / Redo + Save Build
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(CarooSpacing.sm)) {
                        StudioRoundIconButton(
                            icon = Icons.AutoMirrored.Rounded.Undo,
                            contentDescription = "Undo change",
                            containerColor = SurfaceContainerHigh,
                            iconTint = OnSurfaceVariant,
                            enabled = canUndo,
                            onClick = {
                                renderState = controller.undo()
                                historyVersion += 1
                            }
                        )
                        StudioRoundIconButton(
                            icon = Icons.AutoMirrored.Rounded.Redo,
                            contentDescription = "Redo change",
                            containerColor = SurfaceContainerHigh,
                            iconTint = OnSurfaceVariant,
                            enabled = canRedo,
                            onClick = {
                                renderState = controller.redo()
                                historyVersion += 1
                            }
                        )
                    }

                    Button(
                        onClick = triggerSave,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Primary,
                            contentColor = OnPrimary
                        ),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(
                            horizontal = CarooSpacing.xxl,
                            vertical = CarooSpacing.md
                        )
                    ) {
                        Text(
                            text = if (savedFeedbackActive) "Saved" else "Save Build",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
        }
        }

        // Coordinated exit fade cover so the 3D SurfaceView never clips or freezes while popping.
        AnimatedVisibility(
            visible = isExiting,
            enter = fadeIn(tween(CarooMotion.StudioExitCoverMs)),
            exit = fadeOut(tween(120)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianSurface)
            )
        }

        if (showCustomColorDialog) {
            CustomRgbColorPickerDialog(
                initialHex = renderState.paintHex,
                onDismiss = { showCustomColorDialog = false },
                onApply = { hex ->
                    renderState = controller.applyEdit {
                        val preset = (StudioCatalogOptions.primarySwatches + StudioCatalogOptions.customMixSwatches)
                            .firstOrNull { opt -> opt.hex.equals(hex, ignoreCase = true) }
                        it.copy(
                            paintName = preset?.name ?: "Custom $hex",
                            paintHex = hex
                        )
                    }
                    historyVersion += 1
                    showCustomColorDialog = false
                }
            )
        }
    }
}

@Composable
private fun Studio3DLoadingSkeleton(
    vehicleName: String,
    modifier: Modifier = Modifier
) {
    val pulseTransition = rememberInfiniteTransition(label = "studio_skeleton_pulse")
    val pulseAlphaState = pulseTransition.animateFloat(
        initialValue = 0.28f,
        targetValue = 0.72f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "skeleton_alpha"
    )
    val shimmerXState = pulseTransition.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "skeleton_shimmer"
    )
    val carPath = remember { Path() }
    val windowPath = remember { Path() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = CarooSpacing.xl)
            .padding(bottom = 180.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(CarooSpacing.lg)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .padding(horizontal = CarooSpacing.lg),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val pulseAlpha = pulseAlphaState.value
                    val shimmerX = shimmerXState.value
                    val w = size.width
                    val h = size.height
                    val baseY = h * 0.72f
                    val wheelRadius = h * 0.135f
                    val frontWheelX = w * 0.27f
                    val rearWheelX = w * 0.73f
                    val strokePx = 2.dp.toPx()

                    carPath.reset()
                    // Sleek hatchback/coupe side-profile silhouette
                    carPath.moveTo(w * 0.11f, baseY)
                    carPath.lineTo(w * 0.10f, h * 0.57f)
                    carPath.quadraticTo(w * 0.12f, h * 0.48f, w * 0.28f, h * 0.45f)
                    carPath.lineTo(w * 0.44f, h * 0.29f)
                    carPath.quadraticTo(w * 0.53f, h * 0.25f, w * 0.67f, h * 0.27f)
                    carPath.quadraticTo(w * 0.78f, h * 0.29f, w * 0.85f, h * 0.44f)
                    carPath.quadraticTo(w * 0.90f, h * 0.50f, w * 0.89f, h * 0.65f)
                    carPath.lineTo(w * 0.86f, baseY)
                    carPath.close()

                    val fillBrush = Brush.linearGradient(
                        colorStops = arrayOf(
                            0.0f to OnSurface.copy(alpha = 0.08f * pulseAlpha),
                            (shimmerX - 0.18f).coerceIn(0f, 1f) to OnSurface.copy(alpha = 0.10f * pulseAlpha),
                            shimmerX.coerceIn(0f, 1f) to OnSurface.copy(alpha = 0.28f * pulseAlpha),
                            (shimmerX + 0.18f).coerceIn(0f, 1f) to OnSurface.copy(alpha = 0.10f * pulseAlpha),
                            1.0f to OnSurface.copy(alpha = 0.08f * pulseAlpha)
                        ),
                        start = Offset.Zero,
                        end = Offset(w, h)
                    )

                    // Soft floor reflection shadow under the silhouette
                    drawOval(
                        color = ObsidianSurface.copy(alpha = 0.55f * pulseAlpha + 0.2f),
                        topLeft = Offset(w * 0.10f, baseY + wheelRadius * 0.55f),
                        size = Size(w * 0.80f, h * 0.09f)
                    )

                    // Car body silhouette fill + crisp outline
                    val strokeStyle = Stroke(width = strokePx)
                    drawPath(path = carPath, brush = fillBrush)
                    drawPath(
                        path = carPath,
                        color = OnSurface.copy(alpha = 0.22f * pulseAlpha + 0.08f),
                        style = strokeStyle
                    )

                    // Cabin window greenhouse hint
                    windowPath.reset()
                    windowPath.moveTo(w * 0.34f, h * 0.44f)
                    windowPath.lineTo(w * 0.47f, h * 0.33f)
                    windowPath.quadraticTo(w * 0.55f, h * 0.30f, w * 0.67f, h * 0.32f)
                    windowPath.lineTo(w * 0.77f, h * 0.44f)
                    windowPath.close()
                    drawPath(
                        path = windowPath,
                        color = ObsidianSurface.copy(alpha = 0.42f)
                    )

                    // Front & rear wheels (no list allocation per frame)
                    val tireColor = ObsidianSurface.copy(alpha = 0.82f)
                    val rimColor = OnSurface.copy(alpha = 0.18f * pulseAlpha + 0.08f)
                    val hubColor = OnSurface.copy(alpha = 0.12f * pulseAlpha)
                    val frontCenter = Offset(frontWheelX, baseY)
                    val rearCenter = Offset(rearWheelX, baseY)
                    drawCircle(color = tireColor, radius = wheelRadius * 1.12f, center = frontCenter)
                    drawCircle(color = rimColor, radius = wheelRadius * 0.78f, center = frontCenter, style = strokeStyle)
                    drawCircle(color = hubColor, radius = wheelRadius * 0.32f, center = frontCenter)
                    drawCircle(color = tireColor, radius = wheelRadius * 1.12f, center = rearCenter)
                    drawCircle(color = rimColor, radius = wheelRadius * 0.78f, center = rearCenter, style = strokeStyle)
                    drawCircle(color = hubColor, radius = wheelRadius * 0.32f, center = rearCenter)
                }
            }

            // Quiet pulsing skeleton caption pills (alpha deferred to draw phase)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(CarooSpacing.xs)
            ) {
                Text(
                    text = "Preparing 3D Studio",
                    style = MaterialTheme.typography.labelLarge,
                    color = OnSurface,
                    modifier = Modifier.graphicsLayer {
                        alpha = 0.65f + 0.25f * pulseAlphaState.value
                    }
                )
                Text(
                    text = vehicleName,
                    style = MaterialTheme.typography.bodySmall,
                    color = OnSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.graphicsLayer {
                        alpha = 0.60f + 0.20f * pulseAlphaState.value
                    }
                )
            }
        }
    }
}

@Composable
private fun ReferenceImagePreviewContent(
    assetSource: StudioAssetSource.ReferenceImagePreview,
    vehicleName: String,
    sharedKey: String,
    stageShape: RoundedCornerShape,
    renderState: VehicleRenderState,
    selectedPaintColor: Color,
    selectedGlassOverlayAlpha: Float,
    dragPanPx: Float
) {
    val animatedScale by animateFloatAsState(
        targetValue = renderState.cameraPreset.scale,
        animationSpec = CarooMotion.CameraSpring,
        label = "studio_camera_scale"
    )
    val animatedPanFraction by animateFloatAsState(
        targetValue = renderState.cameraPreset.panFractionX,
        animationSpec = CarooMotion.CameraSpring,
        label = "studio_camera_pan"
    )
    val animatedDragPan by animateFloatAsState(
        targetValue = dragPanPx,
        animationSpec = CarooMotion.CameraSpring,
        label = "studio_drag_pan"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Crossfade(
            targetState = renderState.wireframeEnabled,
            animationSpec = tween(durationMillis = 220),
            label = "studio_wireframe_crossfade",
            modifier = Modifier.fillMaxSize()
        ) { wireframe ->
            val resId = if (wireframe) {
                assetSource.wireframeImageRes
            } else {
                assetSource.primaryImageRes
            }
            CarooStudioImage(
                resId = resId,
                contentDescription = if (wireframe) {
                    "$vehicleName wireframe mesh preview"
                } else {
                    "$vehicleName studio preview in ${renderState.paintName}"
                },
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (!wireframe) {
                            Modifier.carooSharedElement(
                                key = "vehicle-image-$sharedKey",
                                clipShape = stageShape
                            )
                        } else {
                            Modifier
                        }
                    )
                    .graphicsLayer {
                        scaleX = animatedScale
                        scaleY = animatedScale
                        translationX = animatedPanFraction * size.width + animatedDragPan
                    }
            )
        }

        // Subtle ambient finish / glass / paint mood wash (keeps car crisp, zero pills)
        if (!renderState.wireframeEnabled) {
            val finishHighlightAlpha = when (renderState.finish) {
                PaintFinish.GLOSS -> 0.14f
                PaintFinish.METALLIC -> 0.10f
                PaintFinish.SATIN -> 0.06f
                PaintFinish.MATTE -> 0.02f
            }
            val tintAlpha = (selectedGlassOverlayAlpha * 0.55f)
                .coerceIn(0f, 0.14f)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                selectedPaintColor.copy(alpha = finishHighlightAlpha),
                                Color.Transparent,
                                ObsidianSurface.copy(
                                    alpha = if (renderState.studioLightingOn) 0.35f + tintAlpha else 0.55f + tintAlpha
                                )
                            )
                        )
                    )
            )
        }
    }
}

@Composable
private fun PaintTabPanel(
    state: VehicleRenderState,
    onOpenCustomColorPicker: () -> Unit,
    onSelectSwatch: (PaintSwatchOption) -> Unit,
    onSelectFinish: (PaintFinish) -> Unit,
    onToggleTwoToneRoof: () -> Unit
) {
    val isCustomSelected = remember(state.paintHex) {
        StudioCatalogOptions.primarySwatches.none { it.hex.equals(state.paintHex, ignoreCase = true) }
    }
    val activePaintColor = remember(state.paintHex) { parseHexColor(state.paintHex) }

    Column(verticalArrangement = Arrangement.spacedBy(CarooSpacing.md)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(CarooSpacing.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Exterior Paint",
                    style = MaterialTheme.typography.labelSmall,
                    color = OnSurfaceVariant
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (state.twoToneRoof) SecondaryContainer else SurfaceContainerHigh)
                        .clickable(onClick = onToggleTwoToneRoof)
                        .padding(horizontal = CarooSpacing.sm, vertical = 2.dp)
                ) {
                    Text(
                        text = "Two-Tone Roof",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (state.twoToneRoof) OnSecondaryContainer else OnSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
            Text(
                text = state.paintName,
                style = MaterialTheme.typography.labelSmall,
                color = OnSurface
            )
        }

        // 44dp Circular Paint Swatches + Custom RGB Picker (+) Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StudioCatalogOptions.primarySwatches.forEach { swatch ->
                PaintSwatchCircle(
                    hex = swatch.hex,
                    selected = swatch.hex.equals(state.paintHex, ignoreCase = true),
                    contentDescription = swatch.name,
                    onClick = { onSelectSwatch(swatch) }
                )
            }
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .then(
                        if (isCustomSelected) {
                            Modifier
                                .border(width = 2.dp, color = Primary, shape = CircleShape)
                                .padding(3.dp)
                        } else {
                            Modifier
                        }
                    )
                    .clip(CircleShape)
                    .background(if (isCustomSelected) activePaintColor else SurfaceContainerHigh)
                    .clickable(onClick = onOpenCustomColorPicker),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Custom RGB color picker",
                    tint = if (isCustomSelected) {
                        if (activePaintColor.luminance() > 0.45f) ObsidianSurface else OnSurface
                    } else {
                        OnSurface
                    },
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // 4-Segment Material 3 Finish Pill Switcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .background(SurfaceContainerHigh)
                .padding(CarooSpacing.xs),
            horizontalArrangement = Arrangement.spacedBy(CarooSpacing.xs)
        ) {
            PaintFinish.entries.forEach { finish ->
                val active = finish == state.finish
                val bg by animateColorAsState(
                    targetValue = if (active) SecondaryContainer else Color.Transparent,
                    animationSpec = CarooMotion.ColorStateTween,
                    label = "finish_seg_bg"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(bg)
                        .clickable { onSelectFinish(finish) }
                        .padding(vertical = CarooSpacing.sm),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = finish.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (active) OnSecondaryContainer else OnSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun FinishTabPanel(
    activeFinish: PaintFinish,
    onSelectFinish: (PaintFinish) -> Unit
) {
    val descriptions = remember {
        mapOf(
            PaintFinish.GLOSS to "Mirror clear-coat depth",
            PaintFinish.METALLIC to "Fine flake light scatter",
            PaintFinish.SATIN to "Velvet low-sheen luster",
            PaintFinish.MATTE to "Flat architectural finish"
        )
    }
    val finishRows = remember { PaintFinish.entries.chunked(2) }
    Column(verticalArrangement = Arrangement.spacedBy(CarooSpacing.sm)) {
        finishRows.forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CarooSpacing.sm)
            ) {
                pair.forEach { finish ->
                    val selected = finish == activeFinish
                    Surface(
                        color = if (selected) SecondaryContainer else SurfaceContainerHigh,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelectFinish(finish) }
                    ) {
                        Column(
                            modifier = Modifier.padding(CarooSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(CarooSpacing.xs)
                        ) {
                            Text(
                                text = finish.label,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (selected) OnSecondaryContainer else OnSurface
                            )
                            Text(
                                text = descriptions[finish].orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (selected) OnSecondaryContainer.copy(alpha = 0.8f) else OnSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WheelsTabPanel(
    activeWheelId: String,
    singleMeshWheels: Boolean,
    onSelectWheel: (String) -> Unit
) {
    val options = remember(singleMeshWheels) {
        if (singleMeshWheels) StudioCatalogOptions.wheelFinishes else StudioCatalogOptions.wheels
    }
    val optionRows = remember(options) { options.chunked(2) }
    Column(verticalArrangement = Arrangement.spacedBy(CarooSpacing.sm)) {
        if (singleMeshWheels) {
            Text(
                text = "Wheel Finish",
                style = MaterialTheme.typography.labelSmall,
                color = OnSurfaceVariant
            )
        }
        optionRows.forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CarooSpacing.sm)
            ) {
                pair.forEach { wheel ->
                    val selected = wheel.id == activeWheelId
                    Surface(
                        color = if (selected) SecondaryContainer else SurfaceContainerHigh,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelectWheel(wheel.id) }
                    ) {
                        Column(
                            modifier = Modifier.padding(CarooSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(CarooSpacing.xs)
                        ) {
                            Text(
                                text = wheel.name,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) OnSecondaryContainer else OnSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = wheel.spec,
                                style = MaterialTheme.typography.bodySmall.tabularNums(),
                                color = if (selected) OnSecondaryContainer.copy(alpha = 0.8f) else OnSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalipersTabPanel(
    activeCaliper: com.caroo.vehiclestudio.data.studio.CaliperOption,
    available: Boolean,
    onSelectCaliper: (String) -> Unit
) {
    if (!available) {
        Surface(
            color = SurfaceContainerHigh,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(CarooSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(CarooSpacing.xs)
            ) {
                Text(
                    text = "Not available on this model",
                    style = MaterialTheme.typography.titleMedium,
                    color = OnSurface
                )
                Text(
                    text = "This 3D model does not include a separate brake caliper mesh.",
                    style = MaterialTheme.typography.bodySmall,
                    color = OnSurfaceVariant
                )
            }
        }
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(CarooSpacing.md)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Brake Calipers",
                style = MaterialTheme.typography.labelSmall,
                color = OnSurfaceVariant
            )
            Text(
                text = activeCaliper.name,
                style = MaterialTheme.typography.labelSmall,
                color = OnSurface
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(CarooSpacing.lg),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StudioCatalogOptions.calipers.forEach { caliper ->
                PaintSwatchCircle(
                    hex = caliper.hex,
                    selected = caliper.id == activeCaliper.id,
                    contentDescription = caliper.name,
                    onClick = { onSelectCaliper(caliper.id) }
                )
            }
        }
    }
}

@Composable
private fun BodyKitTabPanel(
    activeKitId: String,
    trimOnlyAccents: Boolean,
    onSelectKit: (String) -> Unit
) {
    val options = remember(trimOnlyAccents) {
        if (trimOnlyAccents) StudioCatalogOptions.trimAccents else StudioCatalogOptions.bodyKits
    }
    val optionRows = remember(options) { options.chunked(2) }
    Column(verticalArrangement = Arrangement.spacedBy(CarooSpacing.sm)) {
        if (trimOnlyAccents) {
            Text(
                text = "Trim / Accents",
                style = MaterialTheme.typography.labelSmall,
                color = OnSurfaceVariant
            )
        }
        optionRows.forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CarooSpacing.sm)
            ) {
                pair.forEach { kit ->
                    val selected = kit.id == activeKitId
                    Surface(
                        color = if (selected) SecondaryContainer else SurfaceContainerHigh,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelectKit(kit.id) }
                    ) {
                        Column(
                            modifier = Modifier.padding(CarooSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(CarooSpacing.xs)
                        ) {
                            Text(
                                text = kit.name,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) OnSecondaryContainer else OnSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = kit.spec,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (selected) OnSecondaryContainer.copy(alpha = 0.8f) else OnSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassTabPanel(
    activeGlass: com.caroo.vehiclestudio.data.studio.GlassTintOption,
    onSelectGlass: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(CarooSpacing.md)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Glass Tint",
                style = MaterialTheme.typography.labelSmall,
                color = OnSurfaceVariant
            )
            Text(
                text = "${activeGlass.name} / ${activeGlass.tintPercent}% Tint",
                style = MaterialTheme.typography.labelSmall.tabularNums(),
                color = OnSurface
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .background(SurfaceContainerHigh)
                .padding(CarooSpacing.xs),
            horizontalArrangement = Arrangement.spacedBy(CarooSpacing.xs)
        ) {
            StudioCatalogOptions.glassTints.forEach { tint ->
                val active = tint.id == activeGlass.id
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(if (active) SecondaryContainer else Color.Transparent)
                        .clickable { onSelectGlass(tint.id) }
                        .padding(vertical = CarooSpacing.sm),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${tint.tintPercent}%",
                        style = MaterialTheme.typography.labelSmall.tabularNums(),
                        color = if (active) OnSecondaryContainer else OnSurfaceVariant,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun PaintSwatchCircle(
    hex: String,
    selected: Boolean,
    contentDescription: String,
    onClick: () -> Unit
) {
    val swatchColor = remember(hex) { parseHexColor(hex) }
    val needsContrastBorder = remember(swatchColor) {
        abs(swatchColor.luminance() - SurfaceContainerLow.luminance()) < 0.06f
    }
    val ringModifier = if (selected) {
        Modifier
            .border(width = 2.dp, color = Primary, shape = CircleShape)
            .padding(3.dp)
    } else {
        Modifier.padding(3.dp)
    }
    val innerBorderModifier = if (needsContrastBorder) {
        Modifier.border(width = 1.dp, color = Outline, shape = CircleShape)
    } else {
        Modifier
    }
    Box(
        modifier = Modifier
            .size(44.dp)
            .semantics {
                semanticsContentDescription = contentDescription
                role = Role.RadioButton
                semanticsSelected = selected
            }
            .clip(CircleShape)
            .then(ringModifier)
            .clip(CircleShape)
            .background(swatchColor)
            .then(innerBorderModifier)
            .clickable(onClick = onClick)
    )
}

@Composable
private fun StudioRoundIconButton(
    icon: ImageVector,
    contentDescription: String,
    containerColor: Color,
    iconTint: Color,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(40.dp)
            .graphicsLayer { alpha = if (enabled) 1f else 0.4f }
            .clip(CircleShape)
            .background(containerColor)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun CustomRgbColorPickerDialog(
    initialHex: String,
    onDismiss: () -> Unit,
    onApply: (String) -> Unit
) {
    val initialRgb = remember(initialHex) {
        parseHexToRgb(initialHex) ?: Triple(200, 204, 208)
    }
    var red by remember(initialHex) { mutableIntStateOf(initialRgb.first) }
    var green by remember(initialHex) { mutableIntStateOf(initialRgb.second) }
    var blue by remember(initialHex) { mutableIntStateOf(initialRgb.third) }
    var hexInput by remember(initialHex) { mutableStateOf(formatRgbToHex(red, green, blue)) }

    val previewColor = remember(red, green, blue) { Color(red = red, green = green, blue = blue) }
    val canonicalHex = remember(red, green, blue) { formatRgbToHex(red, green, blue) }
    val isHexValid = remember(hexInput) { parseHexToRgb(hexInput) != null }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = SurfaceContainerLow,
            shape = RoundedCornerShape(24.dp),
            tonalElevation = 0.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(CarooSpacing.xl),
                verticalArrangement = Arrangement.spacedBy(CarooSpacing.lg)
            ) {
                Text(
                    text = "Custom Paint Color",
                    style = MaterialTheme.typography.titleLarge,
                    color = OnSurface
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(CarooSpacing.lg),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(previewColor)
                            .border(1.dp, Outline, RoundedCornerShape(14.dp))
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(CarooSpacing.xs)
                    ) {
                        Text(
                            text = "Hex (#RRGGBB)",
                            style = MaterialTheme.typography.labelSmall,
                            color = OnSurfaceVariant
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(SurfaceContainerHigh)
                                .border(
                                    width = 1.dp,
                                    color = if (isHexValid) Outline else Color(0xFFE57373),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .padding(horizontal = CarooSpacing.md, vertical = CarooSpacing.sm)
                        ) {
                            BasicTextField(
                                value = hexInput,
                                onValueChange = { raw ->
                                    val filtered = raw.uppercase().filter { it == '#' || it in '0'..'9' || it in 'A'..'F' }.take(7)
                                    hexInput = filtered
                                    parseHexToRgb(filtered)?.let { (r, g, b) ->
                                        red = r
                                        green = g
                                        blue = b
                                    }
                                },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.tabularNums().copy(color = OnSurface),
                                cursorBrush = SolidColor(Primary),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(CarooSpacing.sm)) {
                    RgbChannelSlider(
                        label = "R",
                        value = red,
                        accentColor = Color(0xFFE05A5A),
                        onValueChange = {
                            red = it
                            hexInput = formatRgbToHex(it, green, blue)
                        }
                    )
                    RgbChannelSlider(
                        label = "G",
                        value = green,
                        accentColor = Color(0xFF56B87A),
                        onValueChange = {
                            green = it
                            hexInput = formatRgbToHex(red, it, blue)
                        }
                    )
                    RgbChannelSlider(
                        label = "B",
                        value = blue,
                        accentColor = Color(0xFF5A9AE0),
                        onValueChange = {
                            blue = it
                            hexInput = formatRgbToHex(red, green, it)
                        }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(
                            text = "Cancel",
                            style = MaterialTheme.typography.labelLarge,
                            color = OnSurfaceVariant
                        )
                    }
                    Button(
                        onClick = { onApply(canonicalHex) },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Primary,
                            contentColor = OnPrimary
                        ),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(
                            horizontal = CarooSpacing.xl,
                            vertical = CarooSpacing.sm
                        )
                    ) {
                        Text(
                            text = "Apply",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RgbChannelSlider(
    label: String,
    value: Int,
    accentColor: Color,
    onValueChange: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CarooSpacing.sm)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = OnSurfaceVariant,
            modifier = Modifier.width(16.dp)
        )
        Slider(
            value = value.toFloat(),
            onValueChange = { onValueChange(it.toInt().coerceIn(0, 255)) },
            valueRange = 0f..255f,
            colors = SliderDefaults.colors(
                thumbColor = accentColor,
                activeTrackColor = accentColor,
                inactiveTrackColor = SurfaceContainerHigh
            ),
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.bodySmall.tabularNums(),
            color = OnSurface,
            textAlign = TextAlign.End,
            modifier = Modifier.width(28.dp)
        )
    }
}

@Preview(name = "3D Studio", widthDp = 390, heightDp = 844)
@Composable
fun Studio3DScreenPreview() {
    CarooTheme {
        Studio3DScreen(
            vehicleId = "stock_hatch_swift_2024",
            sourceType = "stock",
            buildId = "build_swift_hybrid_2024",
            previewKey = "swift_hybrid_plus",
            sharedKey = "preview-swift",
            assetSource = StudioAssetSource.ReferenceImagePreview(
                primaryImageRes = R.drawable.car_swift_hybrid_plus,
                angleImages = listOf(R.drawable.car_swift_hybrid_plus, R.drawable.style_hatchback),
                wireframeImageRes = R.drawable.scan_wireframe_mesh,
                vehicleName = "2024 Suzuki Swift Hybrid Plus",
                bodyStyle = "hatchback",
                sourceLabel = "Offline Studio Preview"
            ),
            initialRenderState = VehicleRenderState(),
            onSaveBuild = {},
            onExit = {}
        )
    }
}
