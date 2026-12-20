package com.caroo.vehiclestudio.ui.screens.studio

import android.util.Log
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.caroo.vehiclestudio.BuildConfig
import com.caroo.vehiclestudio.data.studio.CameraAnglePreset
import com.caroo.vehiclestudio.data.studio.PaintFinish
import com.caroo.vehiclestudio.data.studio.StudioCatalogOptions
import com.caroo.vehiclestudio.data.studio.VehicleRenderState
import com.caroo.vehiclestudio.ui.theme.Surface as ObsidianSurface
import com.google.android.filament.Engine
import com.google.android.filament.IndirectLight
import com.google.android.filament.Material
import com.google.android.filament.MaterialInstance
import com.google.android.filament.Texture
import com.google.android.filament.gltfio.FilamentInstance
import com.google.android.filament.utils.Manipulator
import dev.romainguy.kotlin.math.Float3
import dev.romainguy.kotlin.math.Mat4
import dev.romainguy.kotlin.math.lookAt as mathLookAt
import io.github.sceneview.Scene
import io.github.sceneview.environment.Environment
import io.github.sceneview.gesture.CameraGestureDetector
import io.github.sceneview.loaders.EnvironmentLoader
import io.github.sceneview.math.Direction
import io.github.sceneview.math.Position
import io.github.sceneview.math.Size
import io.github.sceneview.node.ModelNode
import io.github.sceneview.node.PlaneNode
import io.github.sceneview.rememberCameraNode
import io.github.sceneview.rememberCollisionSystem
import io.github.sceneview.rememberEngine
import io.github.sceneview.rememberEnvironmentLoader
import io.github.sceneview.rememberMainLightNode
import io.github.sceneview.rememberMaterialLoader
import io.github.sceneview.rememberModelLoader
import io.github.sceneview.rememberNodes
import io.github.sceneview.rememberRenderer
import io.github.sceneview.rememberScene
import io.github.sceneview.rememberView
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

private const val TAG = "Caroo3D"

private const val STUDIO_IBL_LIT_INTENSITY = 38_000f
private const val STUDIO_IBL_DIM_INTENSITY = 14_000f
private const val STUDIO_KEY_LIT_INTENSITY = 95_000f
private const val STUDIO_KEY_DIM_INTENSITY = 38_000f

private const val MODEL_SCALE_TO_UNITS = 2.4f
private const val MIN_CAMERA_DISTANCE = 1.65f
private const val MAX_CAMERA_DISTANCE = 7.5f
private const val DEFAULT_ORBIT_SPEED = 0.005f
private const val DEFAULT_ZOOM_SPEED = 0.05f
private const val SCROLL_ZOOM_SENSITIVITY = 0.1f

private enum class GlbLoadState {
    LOADING,
    READY,
    FAILED
}

private class StudioEnvironmentRig(
    val environment: Environment,
    val indirectLight: IndirectLight,
    val ownedTextures: List<Texture>
)

internal enum class VehicleMaterialSlot(val materialName: String) {
    PRIMARY_BODY("Exterior"),
    ROOF("exterior-roof"),
    SECONDARY_ACCENT_TRIM("Exterior.003"),
    WHEEL_PRIMARY("chrome"),
    WHEEL_SECONDARY("dark-chrome"),
    GLASS_CABIN("Glass")
}

internal fun classifyMaterialSlot(materialName: String): VehicleMaterialSlot? = when (materialName) {
    "Exterior" -> VehicleMaterialSlot.PRIMARY_BODY
    "exterior-roof" -> VehicleMaterialSlot.ROOF
    "Exterior.003" -> VehicleMaterialSlot.SECONDARY_ACCENT_TRIM
    "chrome" -> VehicleMaterialSlot.WHEEL_PRIMARY
    "dark-chrome" -> VehicleMaterialSlot.WHEEL_SECONDARY
    "Glass" -> VehicleMaterialSlot.GLASS_CABIN
    else -> null
}

internal data class LinearRgba(
    val r: Float,
    val g: Float,
    val b: Float,
    val a: Float = 1f
)

/**
 * Converts a hex color string to **un-premultiplied** linear RGBA suitable for glTF
 * `baseColorFactor`. Do NOT use Filament's `Colors.toLinear(RgbaType.SRGB, ...)` for
 * `baseColorFactor` because it premultiplies RGB by alpha and would double-darken blended glass.
 */
internal fun hexToLinearRgba(hex: String, alpha: Float = 1f): LinearRgba {
    val cleaned = hex.trim().removePrefix("#")
    val rgbHex = when (cleaned.length) {
        6 -> cleaned
        8 -> cleaned.substring(2, 8)
        else -> "C8CCD0"
    }
    val parsed = rgbHex.toLongOrNull(16) ?: 0xC8CCD0L
    val rSrgb = ((parsed shr 16) and 0xFFL) / 255f
    val gSrgb = ((parsed shr 8) and 0xFFL) / 255f
    val bSrgb = (parsed and 0xFFL) / 255f
    return LinearRgba(
        r = srgbChannelToLinear(rSrgb),
        g = srgbChannelToLinear(gSrgb),
        b = srgbChannelToLinear(bSrgb),
        a = alpha.coerceIn(0f, 1f)
    )
}

internal data class MaterialSlotParams(
    val baseColorFactor: LinearRgba? = null,
    val metallicFactor: Float? = null,
    val roughnessFactor: Float? = null,
    val specularFactor: Float? = null,
    val clearCoatFactor: Float? = null,
    val clearCoatRoughnessFactor: Float? = null,
    val reflectance: Float? = null,
    val transmissionFactor: Float? = null
)

internal data class StudioMaterialPlan(
    val slots: Map<VehicleMaterialSlot, MaterialSlotParams>
)

internal data class FinishPbrProfile(
    val metallicFactor: Float,
    val roughnessFactor: Float,
    val specularFactor: Float,
    val clearCoatFactor: Float,
    val clearCoatRoughnessFactor: Float,
    val reflectance: Float
)

internal fun finishPbrProfile(finish: PaintFinish): FinishPbrProfile = when (finish) {
    PaintFinish.GLOSS -> FinishPbrProfile(
        metallicFactor = 0.08f,
        roughnessFactor = 0.06f,
        specularFactor = 0.92f,
        clearCoatFactor = 1.0f,
        clearCoatRoughnessFactor = 0.04f,
        reflectance = 0.65f
    )
    PaintFinish.METALLIC -> FinishPbrProfile(
        metallicFactor = 0.72f,
        roughnessFactor = 0.20f,
        specularFactor = 0.78f,
        clearCoatFactor = 0.85f,
        clearCoatRoughnessFactor = 0.08f,
        reflectance = 0.60f
    )
    PaintFinish.SATIN -> FinishPbrProfile(
        metallicFactor = 0.35f,
        roughnessFactor = 0.42f,
        specularFactor = 0.42f,
        clearCoatFactor = 0.25f,
        clearCoatRoughnessFactor = 0.35f,
        reflectance = 0.45f
    )
    PaintFinish.MATTE -> FinishPbrProfile(
        metallicFactor = 0.04f,
        roughnessFactor = 0.82f,
        specularFactor = 0.14f,
        clearCoatFactor = 0.0f,
        clearCoatRoughnessFactor = 0.85f,
        reflectance = 0.20f
    )
}

internal fun buildStudioMaterialPlan(renderState: VehicleRenderState): StudioMaterialPlan {
    val bodyProfile = finishPbrProfile(renderState.finish)
    val primaryBody = MaterialSlotParams(
        baseColorFactor = hexToLinearRgba(renderState.paintHex, 1f),
        metallicFactor = bodyProfile.metallicFactor,
        roughnessFactor = bodyProfile.roughnessFactor,
        specularFactor = bodyProfile.specularFactor,
        clearCoatFactor = bodyProfile.clearCoatFactor,
        clearCoatRoughnessFactor = bodyProfile.clearCoatRoughnessFactor,
        reflectance = bodyProfile.reflectance
    )

    val roof = if (renderState.twoToneRoof) {
        MaterialSlotParams(
            baseColorFactor = hexToLinearRgba("#14171D", 1f),
            metallicFactor = 0.12f,
            roughnessFactor = 0.06f,
            specularFactor = 0.90f,
            clearCoatFactor = 1.0f,
            clearCoatRoughnessFactor = 0.04f,
            reflectance = 0.65f
        )
    } else {
        primaryBody
    }

    val secondaryAccentTrim = when (renderState.bodyKitId) {
        "carbon_splitter" -> MaterialSlotParams(
            baseColorFactor = hexToLinearRgba("#242830", 1f),
            metallicFactor = 0.06f,
            roughnessFactor = 0.78f,
            specularFactor = 0.16f,
            clearCoatFactor = 0.0f
        )
        "aero_wing_rs" -> MaterialSlotParams(
            baseColorFactor = hexToLinearRgba("#0B0D10", 1f),
            metallicFactor = 0.10f,
            roughnessFactor = 0.34f,
            specularFactor = 0.36f,
            clearCoatFactor = 0.15f
        )
        "touring_trim" -> primaryBody
        else -> MaterialSlotParams(
            baseColorFactor = hexToLinearRgba("#14171D", 1f),
            metallicFactor = 0.15f,
            roughnessFactor = 0.09f,
            specularFactor = 0.85f,
            clearCoatFactor = 0.90f,
            clearCoatRoughnessFactor = 0.06f
        )
    }

    val (wheelPrimary, wheelSecondary) = when (renderState.wheelId) {
        "mesh_track_20" -> MaterialSlotParams(
            baseColorFactor = hexToLinearRgba("#E4E8EE", 1f),
            metallicFactor = 0.98f,
            roughnessFactor = 0.06f,
            specularFactor = 0.95f
        ) to MaterialSlotParams(
            baseColorFactor = hexToLinearRgba("#68707A", 1f),
            metallicFactor = 0.88f,
            roughnessFactor = 0.18f,
            specularFactor = 0.78f
        )
        "five_spoke_matte" -> MaterialSlotParams(
            baseColorFactor = hexToLinearRgba("#69717C", 1f),
            metallicFactor = 0.86f,
            roughnessFactor = 0.26f,
            specularFactor = 0.68f
        ) to MaterialSlotParams(
            baseColorFactor = hexToLinearRgba("#30363F", 1f),
            metallicFactor = 0.78f,
            roughnessFactor = 0.38f,
            specularFactor = 0.48f
        )
        "aero_blade_21" -> MaterialSlotParams(
            baseColorFactor = hexToLinearRgba("#9C7A54", 1f),
            metallicFactor = 0.88f,
            roughnessFactor = 0.24f,
            specularFactor = 0.74f
        ) to MaterialSlotParams(
            baseColorFactor = hexToLinearRgba("#4E3B28", 1f),
            metallicFactor = 0.80f,
            roughnessFactor = 0.36f,
            specularFactor = 0.52f
        )
        else -> MaterialSlotParams(
            baseColorFactor = hexToLinearRgba("#20242B", 1f),
            metallicFactor = 0.74f,
            roughnessFactor = 0.38f,
            specularFactor = 0.46f
        ) to MaterialSlotParams(
            baseColorFactor = hexToLinearRgba("#12151A", 1f),
            metallicFactor = 0.64f,
            roughnessFactor = 0.52f,
            specularFactor = 0.32f
        )
    }

    // Cabin window tint on `Glass` only (`Glass.002` headlight lenses remain untouched).
    val glassVltPercent = StudioCatalogOptions.glassTints
        .firstOrNull { it.id == renderState.glassTintId }
        ?.vltPercent
        ?: 50
    val glassCabin = computeGlassTintParams(glassVltPercent)

    return StudioMaterialPlan(
        slots = mapOf(
            VehicleMaterialSlot.PRIMARY_BODY to primaryBody,
            VehicleMaterialSlot.ROOF to roof,
            VehicleMaterialSlot.SECONDARY_ACCENT_TRIM to secondaryAccentTrim,
            VehicleMaterialSlot.WHEEL_PRIMARY to wheelPrimary,
            VehicleMaterialSlot.WHEEL_SECONDARY to wheelSecondary,
            VehicleMaterialSlot.GLASS_CABIN to glassCabin
        )
    )
}

/**
 * Non-linear window tint curve mapping VLT (80% clear down to 5% limo) onto `Glass` only.
 * Raises roughness slightly (0.06–0.12) to suppress milky softbox glare while driving dark
 * tints toward near-black baseColorFactor, high alpha, and low transmissionFactor.
 */
internal fun computeGlassTintParams(vltPercent: Int): MaterialSlotParams {
    val clampedVlt = vltPercent.coerceIn(5, 80)
    val t = ((80f - clampedVlt) / 75f).coerceIn(0f, 1f)
    val inv = 1f - t
    val rgbCurve = inv.pow(1.4f)
    val alpha = (0.14f + 0.78f * t.pow(1.15f)).coerceIn(0.14f, 0.94f)
    val transmission = (0.90f * inv.pow(1.55f) + 0.02f).coerceIn(0.02f, 0.92f)
    val roughness = (0.06f + 0.06f * t).coerceIn(0.06f, 0.12f)
    val specular = (0.62f - 0.40f * t).coerceIn(0.22f, 0.62f)
    return MaterialSlotParams(
        baseColorFactor = LinearRgba(
            r = 0.005f + 0.025f * rgbCurve,
            g = 0.006f + 0.030f * rgbCurve,
            b = 0.008f + 0.036f * rgbCurve,
            a = alpha
        ),
        roughnessFactor = roughness,
        specularFactor = specular,
        transmissionFactor = transmission
    )
}

internal enum class MaterialParamKind {
    FLOAT,
    FLOAT3,
    FLOAT4
}

internal interface MaterialParameterSink {
    fun parameterKind(name: String): MaterialParamKind?
    fun setFloat(name: String, value: Float)
    fun setFloat3(name: String, x: Float, y: Float, z: Float)
    fun setFloat4(name: String, x: Float, y: Float, z: Float, w: Float)
}

internal fun applySlotParams(sink: MaterialParameterSink, params: MaterialSlotParams) {
    params.baseColorFactor?.let { rgba ->
        val factorKind = sink.parameterKind("baseColorFactor")
        when (factorKind) {
            MaterialParamKind.FLOAT4 -> sink.setFloat4("baseColorFactor", rgba.r, rgba.g, rgba.b, rgba.a)
            MaterialParamKind.FLOAT3 -> sink.setFloat3("baseColorFactor", rgba.r, rgba.g, rgba.b)
            else -> when (sink.parameterKind("baseColor")) {
                MaterialParamKind.FLOAT4 -> sink.setFloat4("baseColor", rgba.r, rgba.g, rgba.b, rgba.a)
                MaterialParamKind.FLOAT3 -> sink.setFloat3("baseColor", rgba.r, rgba.g, rgba.b)
                else -> Unit
            }
        }
    }

    params.metallicFactor?.let { value ->
        if (sink.parameterKind("metallicFactor") == MaterialParamKind.FLOAT) {
            sink.setFloat("metallicFactor", value)
        }
    }
    params.roughnessFactor?.let { value ->
        if (sink.parameterKind("roughnessFactor") == MaterialParamKind.FLOAT) {
            sink.setFloat("roughnessFactor", value)
        }
    }
    params.specularFactor?.let { value ->
        if (sink.parameterKind("specularFactor") == MaterialParamKind.FLOAT) {
            sink.setFloat("specularFactor", value)
        }
    }
    params.clearCoatFactor?.let { value ->
        if (sink.parameterKind("clearCoatFactor") == MaterialParamKind.FLOAT) {
            sink.setFloat("clearCoatFactor", value)
        }
    }
    params.clearCoatRoughnessFactor?.let { value ->
        if (sink.parameterKind("clearCoatRoughnessFactor") == MaterialParamKind.FLOAT) {
            sink.setFloat("clearCoatRoughnessFactor", value)
        }
    }
    params.reflectance?.let { value ->
        if (sink.parameterKind("reflectance") == MaterialParamKind.FLOAT) {
            sink.setFloat("reflectance", value)
        }
    }
    params.transmissionFactor?.let { value ->
        if (sink.parameterKind("transmissionFactor") == MaterialParamKind.FLOAT) {
            sink.setFloat("transmissionFactor", value)
        }
    }
}

private class FilamentMaterialParameterSink(
    private val instance: MaterialInstance
) : MaterialParameterSink {
    private val cachedKinds: Map<String, MaterialParamKind> = runCatching {
        buildMap {
            instance.material.parameters.forEach { param ->
                if (param.count != 1) return@forEach
                val kind = when (param.type) {
                    Material.Parameter.Type.FLOAT -> MaterialParamKind.FLOAT
                    Material.Parameter.Type.FLOAT3 -> MaterialParamKind.FLOAT3
                    Material.Parameter.Type.FLOAT4 -> MaterialParamKind.FLOAT4
                    else -> null
                }
                if (kind != null) {
                    put(param.name, kind)
                }
            }
        }
    }.getOrDefault(emptyMap())

    override fun parameterKind(name: String): MaterialParamKind? {
        val kind = cachedKinds[name] ?: return null
        val exists = runCatching { instance.material.hasParameter(name) }.getOrDefault(false)
        return if (exists) kind else null
    }

    override fun setFloat(name: String, value: Float) {
        runCatching { instance.setParameter(name, value) }
            .onFailure { err ->
                Log.w(TAG, "Failed to set float parameter '$name' on '${instance.name}'", err)
            }
    }

    override fun setFloat3(name: String, x: Float, y: Float, z: Float) {
        runCatching { instance.setParameter(name, x, y, z) }
            .onFailure { err ->
                Log.w(TAG, "Failed to set float3 parameter '$name' on '${instance.name}'", err)
            }
    }

    override fun setFloat4(name: String, x: Float, y: Float, z: Float, w: Float) {
        runCatching { instance.setParameter(name, x, y, z, w) }
            .onFailure { err ->
                Log.w(TAG, "Failed to set float4 parameter '$name' on '${instance.name}'", err)
            }
    }
}

private class StudioMaterialBindings(
    val slotSinks: Map<VehicleMaterialSlot, List<FilamentMaterialParameterSink>>,
    val untouchedCount: Int
) {
    var lastAppliedPlan: StudioMaterialPlan? = null
}

private fun bindStudioMaterials(modelInstance: FilamentInstance): StudioMaterialBindings {
    val grouped = mutableMapOf<VehicleMaterialSlot, MutableList<FilamentMaterialParameterSink>>()
    var untouchedCount = 0
    modelInstance.materialInstances.forEach { mi ->
        val slot = classifyMaterialSlot(mi.name)
        if (slot != null) {
            grouped.getOrPut(slot) { mutableListOf() }.add(FilamentMaterialParameterSink(mi))
        } else {
            untouchedCount += 1
        }
    }
    return StudioMaterialBindings(
        slotSinks = grouped,
        untouchedCount = untouchedCount
    )
}

private fun applyStudioMaterialPlan(
    bindings: StudioMaterialBindings,
    plan: StudioMaterialPlan
) {
    plan.slots.forEach { (slot, params) ->
        bindings.slotSinks[slot]?.forEach { sink ->
            applySlotParams(sink, params)
        }
    }
    bindings.lastAppliedPlan = plan
}

@Composable
fun Caroo3DViewport(
    assetPath: String,
    renderState: VehicleRenderState,
    cameraResetTrigger: Int,
    backgroundColor: Color = ObsidianSurface,
    isExiting: Boolean = false,
    onReadyChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
    loadingContent: (@Composable () -> Unit)? = null,
    fallback: @Composable () -> Unit
) {
    val studioLightingOn = renderState.studioLightingOn
    val cameraPreset = renderState.cameraPreset
    val materialPlan = remember(
        renderState.paintHex,
        renderState.finish,
        renderState.twoToneRoof,
        renderState.wheelId,
        renderState.bodyKitId,
        renderState.glassTintId
    ) {
        buildStudioMaterialPlan(renderState)
    }
    val latestMaterialPlan by rememberUpdatedState(materialPlan)

    var loadState by remember(assetPath) { mutableStateOf(GlbLoadState.LOADING) }
    val currentOnReadyChanged by rememberUpdatedState(onReadyChanged)
    LaunchedEffect(loadState) {
        currentOnReadyChanged(loadState != GlbLoadState.LOADING)
    }
    var materialBindings by remember(assetPath) { mutableStateOf<StudioMaterialBindings?>(null) }
    var ownedFloorTexture by remember { mutableStateOf<Texture?>(null) }

    val engine = rememberEngine()
    val modelLoader = rememberModelLoader(engine)
    val materialLoader = rememberMaterialLoader(engine)
    val environmentLoader = rememberEnvironmentLoader(engine)
    val view = rememberView(engine)
    val renderer = rememberRenderer(engine)
    val scene = rememberScene(engine)
    val collisionSystem = rememberCollisionSystem(view)
    val childNodes = rememberNodes {}

    val studioRig = remember(engine, environmentLoader) {
        createStudioEnvironmentRig(
            engine = engine,
            environmentLoader = environmentLoader,
            lit = studioLightingOn
        )
    }

    DisposableEffect(engine, scene, studioRig) {
        onDispose {
            runCatching { scene.indirectLight = null }
            runCatching { scene.skybox = null }
            runCatching { engine.destroyIndirectLight(studioRig.indirectLight) }
            studioRig.ownedTextures.distinct().forEach { tex ->
                runCatching { engine.destroyTexture(tex) }
            }
            ownedFloorTexture?.let { tex ->
                runCatching { engine.destroyTexture(tex) }
                ownedFloorTexture = null
            }
        }
    }

    val mainLightNode = rememberMainLightNode(engine) {
        intensity = if (studioLightingOn) STUDIO_KEY_LIT_INTENSITY else STUDIO_KEY_DIM_INTENSITY
        lightDirection = Direction(x = -0.35f, y = -0.82f, z = -0.45f)
        isShadowCaster = true
    }

    // Offset target slightly below origin so the vehicle floats cleanly above the bottom sheet dock
    val targetPosition = remember { Position(x = 0f, y = -0.22f, z = 0f) }

    val cameraNode = rememberCameraNode(engine) {
        position = orbitPositionForPreset(cameraPreset)
        lookAt(targetPosition)
    }

    // Keep the manipulator identity stable so outer Compose recompositions never rebind Scene gestures
    val cameraManipulator = remember {
        BoundedOrbitCameraManipulator(
            orbitHomePosition = orbitPositionForPreset(cameraPreset),
            targetPosition = targetPosition,
            minDistance = MIN_CAMERA_DISTANCE,
            maxDistance = MAX_CAMERA_DISTANCE
        )
    }

    var isInitialCameraApplied by remember { mutableStateOf(false) }
    LaunchedEffect(cameraPreset, cameraResetTrigger) {
        if (!isInitialCameraApplied) {
            isInitialCameraApplied = true
            return@LaunchedEffect
        }
        val home = orbitPositionForPreset(cameraPreset)
        cameraManipulator.resetTo(
            orbitHomePosition = home,
            targetPosition = targetPosition
        )
        cameraNode.position = home
        cameraNode.lookAt(targetPosition)
    }

    LaunchedEffect(studioLightingOn, studioRig, mainLightNode) {
        studioRig.indirectLight.intensity = if (studioLightingOn) {
            STUDIO_IBL_LIT_INTENSITY
        } else {
            STUDIO_IBL_DIM_INTENSITY
        }
        mainLightNode.intensity = if (studioLightingOn) {
            STUDIO_KEY_LIT_INTENSITY
        } else {
            STUDIO_KEY_DIM_INTENSITY
        }
    }

    LaunchedEffect(materialBindings, materialPlan) {
        val bindings = materialBindings ?: return@LaunchedEffect
        if (bindings.lastAppliedPlan != materialPlan) {
            applyStudioMaterialPlan(bindings, materialPlan)
        }
    }

    LaunchedEffect(assetPath, modelLoader) {
        loadState = GlbLoadState.LOADING
        materialBindings = null
        childNodes.clear()
        try {
            if (BuildConfig.DEBUG) {
                Log.i(TAG, "Loading GLB asset: $assetPath")
            }
            val modelInstance = modelLoader.loadModelInstance(assetPath)
            if (modelInstance == null) {
                Log.e(TAG, "Failed to load GLB asset (null FilamentInstance): $assetPath")
                loadState = GlbLoadState.FAILED
                return@LaunchedEffect
            }

            if (BuildConfig.DEBUG) {
                logModelSlotInventory(
                    assetPath = assetPath,
                    engine = engine,
                    modelInstance = modelInstance
                )
            }

            val bindings = bindStudioMaterials(modelInstance)
            applyStudioMaterialPlan(bindings, latestMaterialPlan)
            materialBindings = bindings

            if (BuildConfig.DEBUG) {
                val boundSummary = bindings.slotSinks.entries
                    .joinToString(", ") { (slot, list) -> "${slot.materialName}=${list.size}" }
                Log.i(
                    TAG,
                    "Bound studio materials: [$boundSummary] untouched=${bindings.untouchedCount}"
                )
            }

            val modelNode = ModelNode(
                modelInstance = modelInstance,
                autoAnimate = false,
                scaleToUnits = MODEL_SCALE_TO_UNITS,
                centerOrigin = Position(x = 0f, y = 0f, z = 0f)
            ).apply {
                isShadowCaster = true
                isShadowReceiver = true
            }

            // Grounded studio floor disc + soft contact shadow directly beneath the vehicle tires
            val box = modelInstance.asset.boundingBox
            val centerX = modelNode.position.x + box.center[0] * modelNode.scale.x
            val centerZ = modelNode.position.z + box.center[2] * modelNode.scale.z
            val minY = modelNode.position.y + (box.center[1] - box.halfExtent[1]) * modelNode.scale.y
            val carWidth = (box.halfExtent[0] * 2f * modelNode.scale.x).coerceAtLeast(0.6f)
            val carLength = (box.halfExtent[2] * 2f * modelNode.scale.z).coerceAtLeast(1.2f)
            val discDiameter = maxOf(carWidth, carLength) * 2.15f

            ownedFloorTexture?.let { oldTex ->
                runCatching { engine.destroyTexture(oldTex) }
                ownedFloorTexture = null
            }
            val floorTexture = createStudioFloorTexture(
                engine = engine,
                footprintRatioX = (carWidth / discDiameter).coerceIn(0.18f, 0.90f),
                footprintRatioZ = (carLength / discDiameter).coerceIn(0.25f, 0.90f)
            )
            ownedFloorTexture = floorTexture

            val floorMaterial = materialLoader.createTextureInstance(
                texture = floorTexture,
                isOpaque = false,
                metallic = 0.0f,
                roughness = 0.92f,
                reflectance = 0.12f
            )
            val floorNode = PlaneNode(
                engine = engine,
                // Horizontal XZ plane in SceneView uses x and z (y = 0)
                size = Size(x = discDiameter, y = 0.0f, z = discDiameter),
                normal = Direction(x = 0f, y = 1f, z = 0f),
                materialInstance = floorMaterial
            ).apply {
                position = Position(x = centerX, y = minY - 0.004f, z = centerZ)
                isShadowCaster = false
                isShadowReceiver = true
            }

            childNodes.add(floorNode)
            childNodes.add(modelNode)
            withFrameNanos { }
            loadState = GlbLoadState.READY
            if (BuildConfig.DEBUG) {
                Log.i(TAG, "GLB viewport ready: $assetPath")
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Log.e(TAG, "Error loading GLB asset: $assetPath", t)
            materialBindings = null
            childNodes.clear()
            loadState = GlbLoadState.FAILED
        }
    }

    Box(modifier = modifier) {
        if (loadState != GlbLoadState.FAILED && !isExiting) {
            Scene(
                modifier = Modifier.fillMaxSize(),
                engine = engine,
                modelLoader = modelLoader,
                materialLoader = materialLoader,
                environmentLoader = environmentLoader,
                view = view,
                isOpaque = false,
                renderer = renderer,
                scene = scene,
                environment = studioRig.environment,
                mainLightNode = mainLightNode,
                cameraNode = cameraNode,
                childNodes = childNodes,
                collisionSystem = collisionSystem,
                cameraManipulator = cameraManipulator,
                onViewUpdated = {
                    if (width > 0 && height > 0) {
                        cameraManipulator.setViewport(width, height)
                    }
                }
            )
        }

        AnimatedVisibility(
            visible = loadState == GlbLoadState.LOADING && !isExiting,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(320)),
            modifier = Modifier.fillMaxSize()
        ) {
            if (loadingContent != null) {
                loadingContent()
            } else {
                fallback()
            }
        }

        AnimatedVisibility(
            visible = loadState == GlbLoadState.FAILED && !isExiting,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(220)),
            modifier = Modifier.fillMaxSize()
        ) {
            fallback()
        }
    }
}

private class BoundedOrbitCameraManipulator(
    orbitHomePosition: Position,
    targetPosition: Position,
    private val minDistance: Float,
    private val maxDistance: Float
) : CameraGestureDetector.CameraManipulator {

    private var viewportWidth = 0
    private var viewportHeight = 0

    // Reusable scratch arrays to avoid per-frame allocations during gestures
    private val eye = FloatArray(3)
    private val target = FloatArray(3)
    private val up = FloatArray(3)

    private var manipulator: Manipulator = buildManipulator(orbitHomePosition, targetPosition)

    private fun buildManipulator(
        orbitHomePosition: Position,
        targetPosition: Position
    ): Manipulator {
        return Manipulator.Builder()
            .targetPosition(targetPosition.x, targetPosition.y, targetPosition.z)
            .orbitHomePosition(orbitHomePosition.x, orbitHomePosition.y, orbitHomePosition.z)
            .orbitSpeed(DEFAULT_ORBIT_SPEED, DEFAULT_ORBIT_SPEED)
            .zoomSpeed(DEFAULT_ZOOM_SPEED)
            .apply {
                if (viewportWidth > 0 && viewportHeight > 0) {
                    viewport(viewportWidth, viewportHeight)
                }
            }
            .build(Manipulator.Mode.ORBIT)
    }

    fun resetTo(orbitHomePosition: Position, targetPosition: Position) {
        manipulator = buildManipulator(orbitHomePosition, targetPosition)
    }

    override fun setViewport(width: Int, height: Int) {
        if (width <= 0 || height <= 0) return
        if (width == viewportWidth && height == viewportHeight) return
        viewportWidth = width
        viewportHeight = height
        manipulator.setViewport(width, height)
    }

    override fun getTransform(): Mat4 {
        manipulator.getLookAt(eye, target, up)
        return mathLookAt(
            eye = Float3(eye[0], eye[1], eye[2]),
            target = Float3(target[0], target[1], target[2]),
            up = Float3(up[0], up[1], up[2])
        )
    }

    override fun grabBegin(x: Int, y: Int, strafe: Boolean) {
        manipulator.grabBegin(x, y, strafe)
    }

    override fun grabUpdate(x: Int, y: Int) {
        manipulator.grabUpdate(x, y)
    }

    override fun grabEnd() {
        manipulator.grabEnd()
    }

    override fun scrollBegin(x: Int, y: Int, separation: Float) {
        // No-op: handled continuously in scrollUpdate
    }

    override fun scrollUpdate(x: Int, y: Int, prevSeparation: Float, currSeparation: Float) {
        val beforeDist = currentDistanceFromTarget()
        val previousBookmark = manipulator.currentBookmark
        val scrollDelta = (prevSeparation - currSeparation) * SCROLL_ZOOM_SENSITIVITY
        manipulator.scroll(x, y, scrollDelta)
        val afterDist = currentDistanceFromTarget()
        val zoomingInPastMin = afterDist < beforeDist && afterDist < minDistance
        val zoomingOutPastMax = afterDist > beforeDist && afterDist > maxDistance
        if (zoomingInPastMin || zoomingOutPastMax) {
            manipulator.jumpToBookmark(previousBookmark)
        }
    }

    override fun scrollEnd() {
        // No-op
    }

    override fun update(deltaTime: Float) {
        manipulator.update(deltaTime)
    }

    private fun currentDistanceFromTarget(): Float {
        manipulator.getLookAt(eye, target, up)
        val dx = eye[0] - target[0]
        val dy = eye[1] - target[1]
        val dz = eye[2] - target[2]
        return sqrt(dx * dx + dy * dy + dz * dz)
    }
}

private fun orbitPositionForPreset(preset: CameraAnglePreset): Position = when (preset) {
    CameraAnglePreset.PROFILE -> Position(x = 0.0f, y = 0.55f, z = 4.1f)
    CameraAnglePreset.THREE_QUARTER -> Position(x = 2.5f, y = 0.9f, z = 3.0f)
    CameraAnglePreset.REAR_QUARTER -> Position(x = -2.4f, y = 0.9f, z = -3.0f)
    CameraAnglePreset.DETAIL -> Position(x = 1.45f, y = 0.55f, z = 1.65f)
}

private fun srgbChannelToLinear(channel: Float): Float {
    val c = channel.coerceIn(0f, 1f)
    return if (c <= 0.04045f) {
        c / 12.92f
    } else {
        ((c + 0.055f) / 1.055f).pow(2.4f)
    }
}

/**
 * Generates a neutral dark-studio softbox equirectangular panorama in memory (no external HDR/KTX
 * asset required) and feeds it through Filament's native `equirectangularToCubemap` ->
 * `specularFilter` pipeline so all required mipmap levels and internal usage flags are allocated
 * cleanly for metallic paint, chrome, and glass reflections on the `#0F1115`-`#181B21` stage.
 */
private fun createStudioEnvironmentRig(
    engine: Engine,
    environmentLoader: EnvironmentLoader,
    lit: Boolean
): StudioEnvironmentRig {
    val ownedTextures = mutableListOf<Texture>()

    val reflectionsTexture: Texture? = runCatching {
        val width = 256
        val height = 128
        val equirectTexture = Texture.Builder()
            .width(width)
            .height(height)
            .levels(9)
            .format(Texture.InternalFormat.RGBA16F)
            .sampler(Texture.Sampler.SAMPLER_2D)
            .usage(Texture.Usage.DEFAULT or Texture.Usage.COLOR_ATTACHMENT)
            .build(engine)
        ownedTextures.add(equirectTexture)

        val buffer = ByteBuffer
            .allocateDirect(width * height * 4 * 4) // RGBA float32
            .order(ByteOrder.nativeOrder())
        val floats = buffer.asFloatBuffer()
        val pi = PI.toFloat()
        for (y in 0 until height) {
            val v = (y + 0.5f) / height
            val theta = v * pi // 0 = zenith (+Y), PI = nadir (-Y)
            val sinTheta = sin(theta)
            val dy = cos(theta)
            for (x in 0 until width) {
                val u = (x + 0.5f) / width
                val phi = (u - 0.5f) * 2f * pi
                val dx = sinTheta * sin(phi)
                val dz = sinTheta * cos(phi)
                val rgb = sampleStudioEnvironment(dx, dy, dz)
                floats.put(rgb[0])
                floats.put(rgb[1])
                floats.put(rgb[2])
                floats.put(1.0f)
            }
        }
        buffer.rewind()
        equirectTexture.setImage(
            engine,
            0,
            Texture.PixelBufferDescriptor(
                buffer,
                Texture.Format.RGBA,
                Texture.Type.FLOAT
            )
        )
        equirectTexture.generateMipmaps(engine)

        val cubemap = environmentLoader.iblPrefilter.equirectangularToCubemap(equirectTexture)
        ownedTextures.add(cubemap)

        val prefiltered = environmentLoader.iblPrefilter.specularFilter(cubemap)
        ownedTextures.add(prefiltered)
        prefiltered
    }.onFailure { err ->
        Log.w(TAG, "Procedural IBL prefilter failed; falling back to SH irradiance only", err)
    }.getOrNull()

    // 3-band spherical harmonics irradiance matching neutral overhead softbox + dark floor
    val shBands = floatArrayOf(
        // L00 (ambient base)
        0.34f, 0.35f, 0.37f,
        // L1-1 (y: bright top, dark floor)
        0.24f, 0.24f, 0.25f,
        // L10 (z)
        0.04f, 0.04f, 0.045f,
        // L11 (x)
        0.03f, 0.03f, 0.035f,
        // L2-2, L2-1, L20, L21, L22
        0.0f, 0.0f, 0.0f,
        0.02f, 0.02f, 0.02f,
        0.06f, 0.06f, 0.065f,
        0.01f, 0.01f, 0.01f,
        0.01f, 0.01f, 0.01f
    )

    val indirectLightBuilder = IndirectLight.Builder()
        .irradiance(3, shBands)
        .intensity(if (lit) STUDIO_IBL_LIT_INTENSITY else STUDIO_IBL_DIM_INTENSITY)
    if (reflectionsTexture != null) {
        indirectLightBuilder.reflections(reflectionsTexture)
    }
    val indirectLight = indirectLightBuilder.build(engine)

    return StudioEnvironmentRig(
        environment = Environment(indirectLight = indirectLight, skybox = null),
        indirectLight = indirectLight,
        ownedTextures = ownedTextures
    )
}

private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
    val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

/**
 * Generates a premultiplied-alpha SRGB8_A8 texture containing a feathered dark studio floor disc
 * and a soft elliptical contact shadow matching the vehicle's bounding-box footprint.
 */
private fun createStudioFloorTexture(
    engine: Engine,
    footprintRatioX: Float,
    footprintRatioZ: Float
): Texture {
    val size = 256
    val texture = Texture.Builder()
        .width(size)
        .height(size)
        .levels(1)
        .format(Texture.InternalFormat.SRGB8_A8)
        .sampler(Texture.Sampler.SAMPLER_2D)
        .usage(Texture.Usage.DEFAULT)
        .build(engine)

    val buffer = ByteBuffer.allocateDirect(size * size * 4)
    // `u`/`v` span [-1, 1] (radius 1.0), so `footprintRatio` equals the car's half-size in UV space
    val shadowScaleX = (footprintRatioX * 1.18f).coerceAtLeast(0.10f)
    val shadowScaleZ = (footprintRatioZ * 1.10f).coerceAtLeast(0.12f)

    for (py in 0 until size) {
        val v = ((py + 0.5f) / size) * 2f - 1f
        for (px in 0 until size) {
            val u = ((px + 0.5f) / size) * 2f - 1f
            val r = sqrt(u * u + v * v)

            // Subtle feathered cool-slate studio floor disc (#1E2530 -> transparent edge)
            val discMask = 1f - smoothstep(0.42f, 0.96f, r)
            val discA = discMask * 0.48f

            // Tight elliptical contact shadow beneath chassis & tires (#030406)
            val ex = u / shadowScaleX
            val ez = v / shadowScaleZ
            val e = sqrt(ex * ex + ez * ez)
            val shadowMask = 1f - smoothstep(0.75f, 1.22f, e)
            val shadowA = shadowMask * 0.90f

            // Alpha-composite shadow over disc, premultiplied by final alpha for Filament
            val outA = (shadowA + discA * (1f - shadowA)).coerceIn(0f, 1f)
            val pmR = (3f * shadowA + 30f * discA * (1f - shadowA)).coerceIn(0f, 255f)
            val pmG = (4f * shadowA + 37f * discA * (1f - shadowA)).coerceIn(0f, 255f)
            val pmB = (6f * shadowA + 48f * discA * (1f - shadowA)).coerceIn(0f, 255f)

            buffer.put(pmR.toInt().toByte())
            buffer.put(pmG.toInt().toByte())
            buffer.put(pmB.toInt().toByte())
            buffer.put((outA * 255f).toInt().coerceIn(0, 255).toByte())
        }
    }
    buffer.rewind()
    texture.setImage(
        engine,
        0,
        Texture.PixelBufferDescriptor(
            buffer,
            Texture.Format.RGBA,
            Texture.Type.UBYTE
        )
    )
    return texture
}

private fun sampleStudioEnvironment(dx: Float, dy: Float, dz: Float): FloatArray {
    // Overhead main softbox rectangle
    if (dy > 0.70f && abs(dx) < 0.65f && abs(dz) < 0.35f) {
        return floatArrayOf(2.15f, 2.18f, 2.25f)
    }
    if (dy > 0.62f) {
        return floatArrayOf(0.20f, 0.21f, 0.24f)
    }
    // Side horizontal fill strips for clean automotive flank reflections
    if (abs(dx) > abs(dz) && dy in 0.14f..0.42f) {
        return floatArrayOf(1.50f, 1.54f, 1.62f)
    }
    // Front key softbox panel
    if (dz >= abs(dx) && dy in 0.18f..0.50f && abs(dx) < 0.55f) {
        return floatArrayOf(1.85f, 1.86f, 1.92f)
    }
    // Cool rear rim strip
    if (-dz >= abs(dx) && dy in 0.18f..0.38f && abs(dx) < 0.65f) {
        return floatArrayOf(1.25f, 1.32f, 1.45f)
    }
    return when {
        dy > 0.45f -> floatArrayOf(0.32f, 0.34f, 0.38f)
        dy > 0f -> floatArrayOf(0.11f, 0.12f, 0.15f)
        else -> floatArrayOf(0.04f, 0.044f, 0.052f)
    }
}

private fun logModelSlotInventory(
    assetPath: String,
    engine: Engine,
    modelInstance: FilamentInstance
) {
    val asset = modelInstance.asset
    val entities = asset.entities
    val materialInstances = modelInstance.materialInstances
    val rm = engine.renderableManager

    var renderableCount = 0
    entities.forEach { entity ->
        if (rm.hasComponent(entity)) renderableCount += 1
    }

    Log.i(
        TAG,
        "Model loaded: path=$assetPath entities=${entities.size} renderables=$renderableCount materials=${materialInstances.size}"
    )

    materialInstances.forEachIndexed { index, mi ->
        val shaderName = runCatching { mi.material.name }.getOrDefault("<unknown>")
        Log.i(TAG, "Material[$index]: name=\"${mi.name}\" shader=\"$shaderName\"")
    }

    entities.forEach { entity ->
        val name = asset.getName(entity)
        if (rm.hasComponent(entity)) {
            val ri = rm.getInstance(entity)
            val primitiveCount = rm.getPrimitiveCount(ri)
            val primitiveMaterials = (0 until primitiveCount).map { p ->
                runCatching { rm.getMaterialInstanceAt(ri, p).name }.getOrDefault("<unknown>")
            }
            Log.i(
                TAG,
                "MeshNode[entity=$entity] name=\"${name.orEmpty()}\" primitives=$primitiveCount materials=$primitiveMaterials"
            )
        } else if (!name.isNullOrBlank()) {
            Log.i(TAG, "TransformNode[entity=$entity] name=\"$name\"")
        }
    }
}
