package com.caroo.vehiclestudio

import com.caroo.vehiclestudio.data.studio.CameraAnglePreset
import com.caroo.vehiclestudio.data.studio.OfflineReferenceStudioAssetRepository
import com.caroo.vehiclestudio.data.studio.PaintFinish
import com.caroo.vehiclestudio.data.studio.StudioAssetSource
import com.caroo.vehiclestudio.data.studio.StudioCatalogOptions
import com.caroo.vehiclestudio.data.studio.StudioHistoryController
import com.caroo.vehiclestudio.data.studio.VehicleRenderState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Studio3DOfflineTest {

    @Test
    fun offlineRepositoryAlwaysReturnsReferenceImagePreview() {
        val repo = OfflineReferenceStudioAssetRepository()
        val stockIds = listOf(
            "stock_coupe_gt3rs" to "gt3_rs",
            "stock_coupe_r8" to "audi_r8",
            "stock_sedan_taycan" to "taycan_gt",
            "stock_hatch_civic" to "civic_type_r",
            "stock_suv_urus" to "urus_performante",
            "stock_coupe_amggt" to "amg_gt_63",
            "stock_coupe_m4csl" to "m4_csl",
            "stock_suv_defender" to "defender_v8",
            "unknown_vehicle_id" to ""
        )

        stockIds.forEach { (id, previewKey) ->
            val asset = repo.resolveAsset(
                vehicleId = id,
                sourceType = "stock",
                displayName = "Test $id",
                bodyStyle = "coupe",
                previewKey = previewKey
            )
            assertTrue("Expected ReferenceImagePreview for $id", asset is StudioAssetSource.ReferenceImagePreview)
            val preview = asset as StudioAssetSource.ReferenceImagePreview
            assertTrue("Primary image resource must be non-zero for $id", preview.primaryImageRes != 0)
            assertTrue("Wireframe resource must be non-zero for $id", preview.wireframeImageRes != 0)
            assertTrue("Angle gallery must not be empty for $id", preview.angleImages.isNotEmpty())
        }
    }

    @Test
    fun historyControllerTracksPaintFinishPartsUndoRedo() {
        val controller = StudioHistoryController(VehicleRenderState())
        assertFalse(controller.canUndo)
        assertFalse(controller.canRedo)

        controller.applyEdit { it.copy(paintName = "Racing Red", paintHex = "#B92B27") }
        controller.applyEdit { it.copy(finish = PaintFinish.MATTE) }
        controller.applyEdit { it.copy(wheelId = StudioCatalogOptions.wheels[1].id) }
        controller.applyEdit { it.copy(caliperId = StudioCatalogOptions.calipers[1].id) }
        controller.applyEdit { it.copy(bodyKitId = StudioCatalogOptions.bodyKits[2].id) }
        controller.applyEdit { it.copy(glassTintId = StudioCatalogOptions.glassTints[3].id) }

        assertEquals("Racing Red", controller.current.paintName)
        assertEquals(PaintFinish.MATTE, controller.current.finish)
        assertEquals(StudioCatalogOptions.wheels[1].id, controller.current.wheelId)
        assertEquals(StudioCatalogOptions.calipers[1].id, controller.current.caliperId)
        assertEquals(StudioCatalogOptions.bodyKits[2].id, controller.current.bodyKitId)
        assertEquals(StudioCatalogOptions.glassTints[3].id, controller.current.glassTintId)
        assertTrue(controller.canUndo)
        assertFalse(controller.canRedo)

        // Undo 5 edits back to Racing Red / Metallic
        repeat(5) { controller.undo() }
        assertEquals("Racing Red", controller.current.paintName)
        assertEquals(PaintFinish.METALLIC, controller.current.finish)
        assertTrue(controller.canUndo)
        assertTrue(controller.canRedo)

        // Redo 1 edit back to Matte
        controller.redo()
        assertEquals(PaintFinish.MATTE, controller.current.finish)

        // Applying a new edit clears redo branch
        controller.applyEdit { it.copy(paintName = "Deep Navy", paintHex = "#1D2E48") }
        assertFalse(controller.canRedo)
        assertEquals("Deep Navy", controller.current.paintName)
    }

    @Test
    fun viewportControlsDoNotPolluteUndoHistoryAndPreserveAcrossUndo() {
        val controller = StudioHistoryController(VehicleRenderState())
        controller.applyEdit { it.copy(paintName = "Arctic Silver", paintHex = "#8F96A0") }
        assertEquals(CameraAnglePreset.PROFILE, controller.current.cameraPreset)

        controller.cycleCamera()
        controller.toggleLighting()
        controller.toggleWireframe()
        assertEquals(CameraAnglePreset.THREE_QUARTER, controller.current.cameraPreset)
        assertFalse(controller.current.studioLightingOn)
        assertTrue(controller.current.wireframeEnabled)

        // Undo should revert paint while keeping current viewport toggles intact
        controller.undo()
        assertEquals("Chalk Grey", controller.current.paintName)
        assertEquals(CameraAnglePreset.THREE_QUARTER, controller.current.cameraPreset)
        assertFalse(controller.current.studioLightingOn)
        assertTrue(controller.current.wireframeEnabled)

        controller.resetCamera()
        assertEquals(CameraAnglePreset.PROFILE, controller.current.cameraPreset)
    }

    @Test
    fun toSavedBuildSerializesOfflineState() {
        val controller = StudioHistoryController(VehicleRenderState())
        controller.applyEdit {
            it.copy(
                paintName = "Forest Green",
                paintHex = "#1F3A2E",
                finish = PaintFinish.SATIN,
                wheelId = "mesh_track_20",
                bodyKitId = "carbon_splitter",
                glassTintId = "privacy_dark"
            )
        }
        val saved = controller.toSavedBuild(
            buildId = "build_test",
            vehicleId = "stock_coupe_gt3rs",
            sourceType = "stock",
            vehicleName = "911 GT3 RS",
            previewKey = "gt3_rs"
        )
        assertEquals("#1F3A2E", saved.primarySwatch)
        assertEquals("satin", saved.primaryFinish)
        assertEquals("6 Zones / Satin", saved.specSummary)
        assertEquals("mesh_track_20", saved.activeParts["wheels"])
        assertEquals("carbon_splitter", saved.activeParts["body_kit"])
        assertEquals("privacy_dark", saved.activeParts["glass"])
        assertEquals("gt3_rs", saved.previewKey)
    }
}
