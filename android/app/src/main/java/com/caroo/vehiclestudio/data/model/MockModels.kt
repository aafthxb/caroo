package com.caroo.vehiclestudio.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ZonePaint(
    val hex: String,
    val finish: String
)

@Serializable
data class StockVehicle(
    val id: String,
    @SerialName("display_name") val displayName: String,
    @SerialName("vehicle_type") val vehicleType: String,
    @SerialName("body_style") val bodyStyle: String,
    val make: String,
    val model: String,
    @SerialName("model_tag") val modelTag: String,
    @SerialName("glb_url") val glbUrl: String,
    @SerialName("thumbnail_url") val thumbnailUrl: String,
    val horsepower: Int? = null,
    @SerialName("preview_key") val previewKey: String = "",
    @SerialName("editable_zones") val editableZones: List<String> = emptyList(),
    @SerialName("default_paints") val defaultPaints: Map<String, ZonePaint> = emptyMap(),
    @SerialName("mount_anchors") val mountAnchors: Map<String, List<Double>> = emptyMap()
)

@Serializable
data class StockCatalog(
    val version: String,
    val vehicles: List<StockVehicle> = emptyList()
)

@Serializable
data class CuratedSwatch(
    val name: String,
    val hex: String
)

@Serializable
data class PartAnchor(
    val pos: List<Double> = emptyList(),
    val scale: Double = 1.0
)

@Serializable
data class VehiclePart(
    val id: String,
    @SerialName("slot_type") val slotType: String,
    @SerialName("display_name") val displayName: String,
    @SerialName("vehicle_type") val vehicleType: String,
    @SerialName("compatible_model_tags") val compatibleModelTags: List<String> = emptyList(),
    @SerialName("compatible_body_styles") val compatibleBodyStyles: List<String> = emptyList(),
    @SerialName("glb_url") val glbUrl: String,
    @SerialName("default_anchor") val defaultAnchor: PartAnchor = PartAnchor()
)

@Serializable
data class KitPreset(
    val id: String,
    @SerialName("display_name") val displayName: String,
    @SerialName("vehicle_type") val vehicleType: String,
    @SerialName("compatible_body_styles") val compatibleBodyStyles: List<String> = emptyList(),
    val summary: String,
    @SerialName("zone_paints") val zonePaints: Map<String, ZonePaint> = emptyMap(),
    @SerialName("active_parts") val activeParts: Map<String, String> = emptyMap()
)

@Serializable
data class PartsCatalog(
    val version: String,
    @SerialName("curated_swatches") val curatedSwatches: List<CuratedSwatch> = emptyList(),
    val parts: List<VehiclePart> = emptyList(),
    @SerialName("kit_presets") val kitPresets: List<KitPreset> = emptyList()
)

@Serializable
data class GarageUser(
    val id: String,
    @SerialName("display_name") val displayName: String,
    val email: String,
    @SerialName("avatar_url") val avatarUrl: String = ""
)

@Serializable
data class ScannedVehicle(
    val id: String,
    val name: String,
    @SerialName("vehicle_type") val vehicleType: String,
    @SerialName("body_style") val bodyStyle: String,
    @SerialName("detected_make") val detectedMake: String,
    @SerialName("detected_model") val detectedModel: String,
    @SerialName("model_tag") val modelTag: String,
    val confidence: Double,
    val status: String, // "completed" | "processing" | "failed"
    @SerialName("progress_percent") val progressPercent: Int? = null,
    @SerialName("status_label") val statusLabel: String? = null,
    @SerialName("quality_tier") val qualityTier: String? = null,
    @SerialName("quality_badge") val qualityBadge: String? = null,
    @SerialName("error_message") val errorMessage: String? = null,
    @SerialName("fallback_stock_id") val fallbackStockId: String? = null,
    @SerialName("glb_url") val glbUrl: String? = null,
    @SerialName("thumbnail_url") val thumbnailUrl: String = "",
    @SerialName("point_summary") val pointSummary: String? = null,
    @SerialName("preview_key") val previewKey: String = "",
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class AnchorOverride(
    val x: Double = 0.0,
    val y: Double = 0.0,
    val z: Double = 0.0,
    val scale: Double = 1.0
)

@Serializable
data class SavedBuild(
    val id: String,
    @SerialName("build_name") val buildName: String,
    @SerialName("vehicle_id") val vehicleId: String,
    @SerialName("source_type") val sourceType: String, // "stock" | "scan"
    @SerialName("vehicle_type") val vehicleType: String,
    @SerialName("primary_swatch") val primarySwatch: String,
    @SerialName("primary_finish") val primaryFinish: String,
    @SerialName("active_kit_id") val activeKitId: String? = null,
    @SerialName("zone_paints") val zonePaints: Map<String, ZonePaint> = emptyMap(),
    @SerialName("active_parts") val activeParts: Map<String, String> = emptyMap(),
    @SerialName("anchor_overrides") val anchorOverrides: Map<String, AnchorOverride>? = null,
    @SerialName("thumbnail_url") val thumbnailUrl: String = "",
    @SerialName("spec_summary") val specSummary: String? = null,
    @SerialName("preview_key") val previewKey: String = "",
    @SerialName("updated_at") val updatedAt: String = ""
)

@Serializable
data class MockGarage(
    val user: GarageUser,
    @SerialName("my_scans") val myScans: List<ScannedVehicle> = emptyList(),
    @SerialName("saved_builds") val savedBuilds: List<SavedBuild> = emptyList()
)

fun bodyStyleLabel(bodyStyle: String): String = when (bodyStyle) {
    "hatchback" -> "Hatchback"
    "sedan" -> "Sedan"
    "suv" -> "SUV"
    "coupe" -> "Coupe"
    "street_bike" -> "Street"
    "sport_bike" -> "Sport"
    "cruiser" -> "Cruiser"
    else -> bodyStyle.replace('_', ' ').replaceFirstChar { it.uppercase() }
}
