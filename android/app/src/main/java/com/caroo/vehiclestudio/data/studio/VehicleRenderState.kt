package com.caroo.vehiclestudio.data.studio

import com.caroo.vehiclestudio.data.model.SavedBuild
import com.caroo.vehiclestudio.data.model.ZonePaint
import java.time.Instant

enum class StudioCategoryTab(val label: String) {
    PAINT("Paint"),
    FINISH("Finish"),
    WHEELS("Wheels"),
    CALIPERS("Calipers"),
    BODY_KIT("Body Kit"),
    GLASS("Glass")
}

enum class PaintFinish(val id: String, val label: String) {
    GLOSS("gloss", "Gloss"),
    METALLIC("metallic", "Metallic"),
    SATIN("satin", "Satin"),
    MATTE("matte", "Matte");

    companion object {
        fun fromId(id: String?): PaintFinish =
            entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) } ?: METALLIC
    }
}

enum class CameraAnglePreset(
    val label: String,
    val scale: Float,
    val panFractionX: Float
) {
    PROFILE("Profile", 1.00f, 0.00f),
    THREE_QUARTER("3/4 Front", 1.07f, -0.02f),
    REAR_QUARTER("3/4 Rear", 1.05f, 0.03f),
    DETAIL("Detail", 1.18f, 0.00f);

    fun next(): CameraAnglePreset {
        val list = entries
        return list[(ordinal + 1) % list.size]
    }
}

data class PaintSwatchOption(
    val id: String,
    val name: String,
    val hex: String
)

data class WheelOption(
    val id: String,
    val name: String,
    val spec: String
)

data class CaliperOption(
    val id: String,
    val name: String,
    val hex: String
)

data class BodyKitOption(
    val id: String,
    val name: String,
    val spec: String
)

data class GlassTintOption(
    val id: String,
    val name: String,
    val vltPercent: Int,
    val overlayAlpha: Float
) {
    val tintPercent: Int get() = 100 - vltPercent
}

data class StudioModelCapabilities(
    val hasCaliperSlot: Boolean = true,
    val singleMeshWheels: Boolean = false,
    val trimOnlyAccents: Boolean = false,
    val creatorAttribution: String? = null
) {
    companion object {
        val PREVIEW_DEFAULT = StudioModelCapabilities()
        val SWIFT_LOCAL_GLB = StudioModelCapabilities(
            hasCaliperSlot = false,
            singleMeshWheels = true,
            trimOnlyAccents = true,
            creatorAttribution = "Ddiaz Design (CC BY-NC-SA)"
        )
    }
}

fun formatRgbToHex(r: Int, g: Int, b: Int): String = String.format(
    java.util.Locale.US,
    "#%02X%02X%02X",
    r.coerceIn(0, 255),
    g.coerceIn(0, 255),
    b.coerceIn(0, 255)
)

fun parseHexToRgb(hex: String): Triple<Int, Int, Int>? {
    val cleaned = hex.trim().removePrefix("#")
    if (cleaned.length != 6) return null
    val parsed = cleaned.toIntOrNull(16) ?: return null
    return Triple(
        (parsed shr 16) and 0xFF,
        (parsed shr 8) and 0xFF,
        parsed and 0xFF
    )
}

object StudioCatalogOptions {
    val primarySwatches: List<PaintSwatchOption> = listOf(
        PaintSwatchOption("obsidian", "Obsidian Black", "#17191E"),
        PaintSwatchOption("chalk", "Chalk Grey", "#C8CCD0"),
        PaintSwatchOption("arctic", "Arctic Silver", "#8F96A0"),
        PaintSwatchOption("racing_red", "Racing Red", "#B92B27"),
        PaintSwatchOption("deep_navy", "Deep Navy", "#1D2E48"),
        PaintSwatchOption("forest_green", "Forest Green", "#1F3A2E")
    )

    val customMixSwatches: List<PaintSwatchOption> = listOf(
        PaintSwatchOption("titanium_ice", "Ice Titanium", "#D4E4F7"),
        PaintSwatchOption("slate_bronze", "Slate Bronze", "#6B5E53"),
        PaintSwatchOption("storm_blue", "Storm Blue", "#2B394A"),
        PaintSwatchOption("burnt_copper", "Burnt Copper", "#8C4A2F"),
        PaintSwatchOption("graphite", "Graphite", "#3A3F47"),
        PaintSwatchOption("ivory_pearl", "Ivory Pearl", "#E6E4DF")
    )

    val wheels: List<WheelOption> = listOf(
        WheelOption("forged_centerlock", "Forged Centerlock", "20 in / Satin Black"),
        WheelOption("mesh_track_20", "Mesh Track", "20 in / Brushed Grey"),
        WheelOption("five_spoke_matte", "5-Spoke Monoblock", "21 in / Matte Slate"),
        WheelOption("aero_blade_21", "Aero Blade", "21 in / Dark Alloy")
    )

    val wheelFinishes: List<WheelOption> = listOf(
        WheelOption("mesh_track_20", "Chrome", "Mirror polished alloy"),
        WheelOption("five_spoke_matte", "Gunmetal", "Brushed titanium grey"),
        WheelOption("forged_centerlock", "Satin Black", "Low-sheen stealth finish"),
        WheelOption("aero_blade_21", "Bronze", "Warm satin motorsport bronze")
    )

    val calipers: List<CaliperOption> = listOf(
        CaliperOption("speed_yellow", "Speed Yellow", "#D4A017"),
        CaliperOption("guards_red", "Track Red", "#B92B27"),
        CaliperOption("titanium_silver", "Titanium", "#B4BCC6"),
        CaliperOption("stealth_black", "Stealth Black", "#1F232A")
    )

    val bodyKits: List<BodyKitOption> = listOf(
        BodyKitOption("oem_factory", "Factory Spec", "Clean silhouette"),
        BodyKitOption("aero_wing_rs", "Aero Wing Pack", "High-downforce rear wing"),
        BodyKitOption("carbon_splitter", "Front Splitter", "Lower lip + side blades"),
        BodyKitOption("touring_trim", "Touring Pack", "Subtle ducktail + skirts")
    )

    val trimAccents: List<BodyKitOption> = listOf(
        BodyKitOption("oem_factory", "OEM Gloss", "Factory gloss black molding"),
        BodyKitOption("carbon_splitter", "Matte Trim", "Low-sheen matte charcoal"),
        BodyKitOption("aero_wing_rs", "Blacked-Out", "Deep satin stealth black"),
        BodyKitOption("touring_trim", "Body Match", "Matches exterior body paint")
    )

    val glassTints: List<GlassTintOption> = listOf(
        GlassTintOption("clear_oem", "Clear OEM", 80, 0.00f),
        GlassTintOption("light_smoke", "Light Smoke", 50, 0.08f),
        GlassTintOption("medium_tint", "Studio Tint", 35, 0.16f),
        GlassTintOption("privacy_dark", "Limo Dark", 5, 0.26f)
    )

    fun swatchByHex(hex: String?): PaintSwatchOption {
        if (hex.isNullOrBlank()) return primarySwatches[1]
        val normalized = hex.trim().uppercase()
        val withHash = if (normalized.startsWith("#")) normalized else "#$normalized"
        val match = (primarySwatches + customMixSwatches)
            .firstOrNull { it.hex.equals(withHash, ignoreCase = true) }
        if (match != null) return match
        val rgb = parseHexToRgb(withHash) ?: return primarySwatches[1]
        val canonical = formatRgbToHex(rgb.first, rgb.second, rgb.third)
        return PaintSwatchOption(
            id = "custom_${canonical.removePrefix("#")}",
            name = "Custom $canonical",
            hex = canonical
        )
    }

    fun wheelOptionFor(wheelId: String, singleMeshWheels: Boolean): WheelOption {
        val list = if (singleMeshWheels) wheelFinishes else wheels
        return list.firstOrNull { it.id == wheelId } ?: list.first()
    }

    fun bodyOrTrimOptionFor(kitId: String, trimOnlyAccents: Boolean): BodyKitOption {
        val list = if (trimOnlyAccents) trimAccents else bodyKits
        return list.firstOrNull { it.id == kitId } ?: list.first()
    }
}

data class VehicleRenderState(
    val paintName: String = "Chalk Grey",
    val paintHex: String = "#C8CCD0",
    val finish: PaintFinish = PaintFinish.METALLIC,
    val twoToneRoof: Boolean = false,
    val wheelId: String = StudioCatalogOptions.wheels.first().id,
    val caliperId: String = StudioCatalogOptions.calipers.first().id,
    val bodyKitId: String = StudioCatalogOptions.bodyKits.first().id,
    val glassTintId: String = StudioCatalogOptions.glassTints[1].id,
    val cameraPreset: CameraAnglePreset = CameraAnglePreset.PROFILE,
    val studioLightingOn: Boolean = true,
    val wireframeEnabled: Boolean = false
)

/**
 * Pure Kotlin state & Undo/Redo history controller for the offline 3D Studio.
 * Only customization edits are pushed to the undo/redo stack; viewport controls
 * (lighting, wireframe, camera angle) update live without polluting edit history.
 */
class StudioHistoryController(initialState: VehicleRenderState) {
    private val _history = mutableListOf(initialState)
    val history: List<VehicleRenderState> get() = _history.toList()

    var index: Int = 0
        private set

    var current: VehicleRenderState = initialState
        private set

    val canUndo: Boolean get() = index > 0
    val canRedo: Boolean get() = index < _history.lastIndex

    fun applyEdit(transform: (VehicleRenderState) -> VehicleRenderState): VehicleRenderState {
        val next = transform(current)
        if (next == current) return current
        while (_history.lastIndex > index) {
            _history.removeAt(_history.lastIndex)
        }
        _history.add(next)
        index = _history.lastIndex
        current = next
        return current
    }

    fun undo(): VehicleRenderState {
        if (!canUndo) return current
        val prevViewport = current
        index -= 1
        current = _history[index].copy(
            cameraPreset = prevViewport.cameraPreset,
            studioLightingOn = prevViewport.studioLightingOn,
            wireframeEnabled = prevViewport.wireframeEnabled
        )
        return current
    }

    fun redo(): VehicleRenderState {
        if (!canRedo) return current
        val prevViewport = current
        index += 1
        current = _history[index].copy(
            cameraPreset = prevViewport.cameraPreset,
            studioLightingOn = prevViewport.studioLightingOn,
            wireframeEnabled = prevViewport.wireframeEnabled
        )
        return current
    }

    fun cycleCamera(): VehicleRenderState {
        current = current.copy(cameraPreset = current.cameraPreset.next())
        return current
    }

    fun resetCamera(): VehicleRenderState {
        current = current.copy(cameraPreset = CameraAnglePreset.PROFILE)
        return current
    }

    fun toggleLighting(): VehicleRenderState {
        current = current.copy(studioLightingOn = !current.studioLightingOn)
        return current
    }

    fun toggleWireframe(): VehicleRenderState {
        current = current.copy(wireframeEnabled = !current.wireframeEnabled)
        return current
    }

    fun toSavedBuild(
        buildId: String,
        vehicleId: String,
        sourceType: String,
        vehicleName: String,
        previewKey: String
    ): SavedBuild {
        val caliper = StudioCatalogOptions.calipers.firstOrNull { it.id == current.caliperId }
            ?: StudioCatalogOptions.calipers.first()
        return SavedBuild(
            id = buildId,
            buildName = vehicleName,
            vehicleId = vehicleId,
            sourceType = sourceType,
            vehicleType = "car",
            primarySwatch = current.paintHex,
            primaryFinish = current.finish.id,
            activeKitId = current.bodyKitId,
            zonePaints = buildMap {
                put("body_main", ZonePaint(hex = current.paintHex, finish = current.finish.id))
                put("brake_calipers", ZonePaint(hex = caliper.hex, finish = "gloss"))
                if (current.twoToneRoof) {
                    put("roof", ZonePaint(hex = "#14171D", finish = PaintFinish.GLOSS.id))
                }
            },
            activeParts = mapOf(
                "wheels" to current.wheelId,
                "body_kit" to current.bodyKitId,
                "glass" to current.glassTintId
            ),
            specSummary = "6 Zones / ${current.finish.label}",
            previewKey = previewKey,
            updatedAt = Instant.now().toString()
        )
    }
}
