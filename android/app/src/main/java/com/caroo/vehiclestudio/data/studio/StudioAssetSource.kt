package com.caroo.vehiclestudio.data.studio

import androidx.annotation.DrawableRes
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
