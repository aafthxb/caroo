package com.caroo.vehiclestudio.ui.screens.studio

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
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
import com.caroo.vehiclestudio.R
import com.caroo.vehiclestudio.data.model.SavedBuild
import com.caroo.vehiclestudio.data.studio.PaintFinish
import com.caroo.vehiclestudio.data.studio.PaintSwatchOption
import com.caroo.vehiclestudio.data.studio.StudioAssetSource
import com.caroo.vehiclestudio.data.studio.StudioCatalogOptions
import com.caroo.vehiclestudio.data.studio.StudioCategoryTab
import com.caroo.vehiclestudio.data.studio.StudioHistoryController
import com.caroo.vehiclestudio.data.studio.VehicleRenderState
import com.caroo.vehiclestudio.ui.components.CarooStudioImage
import com.caroo.vehiclestudio.ui.components.carooSharedBounds
import com.caroo.vehiclestudio.ui.components.carooSharedElement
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
    var showCustomSwatches by remember { mutableStateOf(false) }
    var isSheetExpanded by remember { mutableStateOf(false) }
    var savedFeedbackActive by remember { mutableStateOf(false) }
    var dragPanPx by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(savedFeedbackActive) {
        if (savedFeedbackActive) {
            delay(1400L)
            savedFeedbackActive = false
        }
    }

    val effectiveBuildId = remember(buildId, vehicleId) {
        buildId ?: "build_${vehicleId}_${sourceType}"
    }
    val vehicleName = when (assetSource) {
        is StudioAssetSource.ReferenceImagePreview -> assetSource.vehicleName
        is StudioAssetSource.RemoteGlbModel -> assetSource.modelId
    }

    val triggerSave: () -> Unit = {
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

    val selectedWheel = remember(renderState.wheelId) {
        StudioCatalogOptions.wheels.firstOrNull { it.id == renderState.wheelId }
            ?: StudioCatalogOptions.wheels.first()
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
    val stageShape = RoundedCornerShape(20.dp)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianSurface)
    ) {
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
                onClick = onExit,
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

        // Interactive Cyclorama Viewport (~60%)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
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
        ) {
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
                                val tintAlpha = (selectedGlass.overlayAlpha * 0.55f)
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
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, ObsidianSurface.copy(alpha = 0.85f))
                                )
                            )
                    )
                }

                // Quiet plain-text stage readout below photo frame (no floating pills or dots)
                Text(
                    text = "${renderState.cameraPreset.label} / ${renderState.paintName} ${renderState.finish.label} / ${selectedWheel.name}",
                    style = MaterialTheme.typography.bodySmall.tabularNums(),
                    color = OnSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }

            // Minimal Right-Side Vertical Tonal Rail
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = CarooSpacing.lg),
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
                    icon = Icons.Rounded.ViewInAr,
                    contentDescription = "Toggle wireframe mesh view",
                    containerColor = if (renderState.wireframeEnabled) SecondaryContainer else SurfaceContainerHigh,
                    iconTint = if (renderState.wireframeEnabled) OnSecondaryContainer else OnSurfaceVariant,
                    onClick = { renderState = controller.toggleWireframe() }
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

        // Customization Bottom Sheet Dock (28dp top radius, #181B21 tonal surface)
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
                                text = tab.label,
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
                                showCustomSwatches = showCustomSwatches,
                                onToggleCustomSwatches = { showCustomSwatches = !showCustomSwatches },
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
                                onSelectWheel = { wheelId ->
                                    renderState = controller.applyEdit { it.copy(wheelId = wheelId) }
                                    historyVersion += 1
                                }
                            )

                            StudioCategoryTab.CALIPERS -> CalipersTabPanel(
                                activeCaliper = selectedCaliper,
                                onSelectCaliper = { caliperId ->
                                    renderState = controller.applyEdit { it.copy(caliperId = caliperId) }
                                    historyVersion += 1
                                }
                            )

                            StudioCategoryTab.BODY_KIT -> BodyKitTabPanel(
                                activeKitId = renderState.bodyKitId,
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

@Composable
private fun PaintTabPanel(
    state: VehicleRenderState,
    showCustomSwatches: Boolean,
    onToggleCustomSwatches: () -> Unit,
    onSelectSwatch: (PaintSwatchOption) -> Unit,
    onSelectFinish: (PaintFinish) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(CarooSpacing.md)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Exterior Paint",
                style = MaterialTheme.typography.labelSmall,
                color = OnSurfaceVariant
            )
            Text(
                text = state.paintName,
                style = MaterialTheme.typography.labelSmall,
                color = OnSurface
            )
        }

        // 44dp Circular Paint Swatches + Custom (+) Toggle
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
                    .clip(CircleShape)
                    .background(if (showCustomSwatches) SecondaryContainer else SurfaceContainerHigh)
                    .clickable(onClick = onToggleCustomSwatches),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Custom colors",
                    tint = if (showCustomSwatches) OnSecondaryContainer else OnSurface,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        AnimatedVisibility(visible = showCustomSwatches) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = CarooSpacing.xs),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StudioCatalogOptions.customMixSwatches.forEach { swatch ->
                    PaintSwatchCircle(
                        hex = swatch.hex,
                        selected = swatch.hex.equals(state.paintHex, ignoreCase = true),
                        contentDescription = swatch.name,
                        onClick = { onSelectSwatch(swatch) }
                    )
                }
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
    Column(verticalArrangement = Arrangement.spacedBy(CarooSpacing.sm)) {
        PaintFinish.entries.chunked(2).forEach { pair ->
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
    onSelectWheel: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(CarooSpacing.sm)) {
        StudioCatalogOptions.wheels.chunked(2).forEach { pair ->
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
    onSelectCaliper: (String) -> Unit
) {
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
    onSelectKit: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(CarooSpacing.sm)) {
        StudioCatalogOptions.bodyKits.chunked(2).forEach { pair ->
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
                text = "${activeGlass.name} / ${activeGlass.vltPercent}% VLT",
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
                        text = "${tint.vltPercent}%",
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
            .alpha(if (enabled) 1f else 0.4f)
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

@Preview(name = "3D Studio", widthDp = 390, heightDp = 844)
@Composable
fun Studio3DScreenPreview() {
    CarooTheme {
        Studio3DScreen(
            vehicleId = "stock_coupe_gt3rs",
            sourceType = "stock",
            buildId = "build_gt3_rs",
            previewKey = "gt3_rs",
            sharedKey = "preview-gt3",
            assetSource = StudioAssetSource.ReferenceImagePreview(
                primaryImageRes = R.drawable.car_gt3_rs_side,
                angleImages = listOf(R.drawable.car_gt3_rs_side, R.drawable.car_coupe_dark),
                wireframeImageRes = R.drawable.scan_wireframe_mesh,
                vehicleName = "911 GT3 RS",
                bodyStyle = "coupe",
                sourceLabel = "Offline Studio Preview"
            ),
            initialRenderState = VehicleRenderState(),
            onSaveBuild = {},
            onExit = {}
        )
    }
}
