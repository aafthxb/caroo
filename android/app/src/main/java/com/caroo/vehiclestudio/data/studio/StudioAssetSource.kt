package com.caroo.vehiclestudio.data.studio

import androidx.annotation.DrawableRes
import com.caroo.vehiclestudio.BuildConfig
import com.caroo.vehiclestudio.ui.components.VehicleImageResolver

/**
 * Decouples 3D Studio rendering from any specific backend or runtime engine.
 * - [ReferenceImagePreview] powers the current offline-first phase with staged drawable renders.
 * - [RemoteGlbModel] defines a clean future seam for SceneView / Filament `.glb` caching without
 *   wiring any network call into the studio open path today.
 */
sealed interface StudioAssetSource {
    data class ReferenceImagePreview(
        @DrawableRes val primaryImageRes: Int,
        @DrawableRes val angleImages: List<Int>,
        @DrawableRes val wireframeImageRes: Int,
        val vehicleName: String,
        val bodyStyle: String,
        val sourceLabel: String
    ) : StudioAssetSource

    data class LocalAssetGlb(
        val assetPath: String,
        val fallbackPreview: ReferenceImagePreview,
        val capabilities: StudioModelCapabilities = StudioModelCapabilities.SWIFT_LOCAL_GLB,
        val creatorAttribution: String? = capabilities.creatorAttribution
    ) : StudioAssetSource

    data class RemoteGlbModel(
        val modelId: String,
        val remoteUrl: String,
        val cachedLocalPath: String? = null,
        val sha256: String? = null
    ) : StudioAssetSource
}

interface StudioAssetRepository {
    fun resolveAsset(
        vehicleId: String,
        sourceType: String,
        displayName: String,
        bodyStyle: String,
        previewKey: String = ""
    ): StudioAssetSource

    fun supportsLive3D(vehicleId: String): Boolean = false
}

/**
 * Future-phase caching contract for remote `.glb` assets (SceneView / Filament).
 * Deliberately unwired from the current offline studio open path.
 */
interface RemoteGlbCacheSeam {
    suspend fun lookupCachedModel(modelId: String): StudioAssetSource.RemoteGlbModel?
    suspend fun fetchAndCache(remote: StudioAssetSource.RemoteGlbModel): Result<StudioAssetSource.RemoteGlbModel>
}

class OfflineReferenceStudioAssetRepository : StudioAssetRepository {
    override fun resolveAsset(
        vehicleId: String,
        sourceType: String,
        displayName: String,
        bodyStyle: String,
        previewKey: String
    ): StudioAssetSource {
        val primary = VehicleImageResolver.resolvePrimaryImage(
            vehicleId = vehicleId,
            bodyStyle = bodyStyle,
            previewKey = previewKey
        )
        val angles = VehicleImageResolver.resolveAngleGallery(
            vehicleId = vehicleId,
            bodyStyle = bodyStyle,
            previewKey = previewKey
        )
        val sourceLabel = when (sourceType.lowercase()) {
            "scan" -> "Offline Scan Preview"
            else -> "Offline Studio Preview"
        }
        return StudioAssetSource.ReferenceImagePreview(
            primaryImageRes = primary,
            angleImages = angles,
            wireframeImageRes = VehicleImageResolver.wireframeMeshRes,
            vehicleName = displayName,
            bodyStyle = bodyStyle,
            sourceLabel = sourceLabel
        )
    }
}

class LocalGlbStudioAssetRepository(
    private val fallbackRepository: OfflineReferenceStudioAssetRepository = OfflineReferenceStudioAssetRepository(),
    private val localGlbAssetByVehicleId: Map<String, String> = if (BuildConfig.DEBUG) {
        DEFAULT_LOCAL_GLB_ASSETS
    } else {
        emptyMap()
    }
) : StudioAssetRepository {

    override fun resolveAsset(
        vehicleId: String,
        sourceType: String,
        displayName: String,
        bodyStyle: String,
        previewKey: String
    ): StudioAssetSource {
        val fallback = fallbackRepository.resolveAsset(
            vehicleId = vehicleId,
            sourceType = sourceType,
            displayName = displayName,
            bodyStyle = bodyStyle,
            previewKey = previewKey
        ) as StudioAssetSource.ReferenceImagePreview

        val glbPath = localGlbAssetByVehicleId[vehicleId]
        return if (!glbPath.isNullOrBlank()) {
            StudioAssetSource.LocalAssetGlb(
                assetPath = glbPath,
                fallbackPreview = fallback,
                capabilities = StudioModelCapabilities.SWIFT_LOCAL_GLB,
                creatorAttribution = SWIFT_CREATOR_ATTRIBUTION
            )
        } else {
            fallback
        }
    }

    override fun supportsLive3D(vehicleId: String): Boolean =
        !localGlbAssetByVehicleId[vehicleId].isNullOrBlank()

    companion object {
        const val SWIFT_VEHICLE_ID = "stock_hatch_swift_2024"
        const val SWIFT_GLB_ASSET_PATH = "models/2024_suzuki_swift_hybrid_plus.glb"
        const val SWIFT_CREATOR_ATTRIBUTION = "Ddiaz Design (CC BY-NC-SA)"

        val DEFAULT_LOCAL_GLB_ASSETS: Map<String, String> = mapOf(
            SWIFT_VEHICLE_ID to SWIFT_GLB_ASSET_PATH
        )
    }
}
