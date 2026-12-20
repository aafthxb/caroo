package com.caroo.vehiclestudio

import com.caroo.vehiclestudio.R
import com.caroo.vehiclestudio.data.model.SavedBuild
import com.caroo.vehiclestudio.data.model.StockVehicle
import com.caroo.vehiclestudio.data.studio.CameraAnglePreset
import com.caroo.vehiclestudio.data.studio.LocalGlbStudioAssetRepository
import com.caroo.vehiclestudio.data.studio.OfflineReferenceStudioAssetRepository
import com.caroo.vehiclestudio.data.studio.PaintFinish
import com.caroo.vehiclestudio.data.studio.StudioAssetSource
import com.caroo.vehiclestudio.data.studio.StudioCatalogOptions
import com.caroo.vehiclestudio.data.studio.StudioHistoryController
import com.caroo.vehiclestudio.data.studio.VehicleRenderState
import com.caroo.vehiclestudio.data.studio.formatRgbToHex
import com.caroo.vehiclestudio.data.studio.parseHexToRgb
import com.caroo.vehiclestudio.ui.components.VehicleImageResolver
import com.caroo.vehiclestudio.ui.screens.showroom.buildSpotlightVehicles
import com.caroo.vehiclestudio.ui.screens.studio.MaterialParamKind
import com.caroo.vehiclestudio.ui.screens.studio.MaterialParameterSink
import com.caroo.vehiclestudio.ui.screens.studio.VehicleMaterialSlot
import com.caroo.vehiclestudio.ui.screens.studio.applySlotParams
import com.caroo.vehiclestudio.ui.screens.studio.buildStudioMaterialPlan
import com.caroo.vehiclestudio.ui.screens.studio.classifyMaterialSlot
import com.caroo.vehiclestudio.ui.screens.studio.hexToLinearRgba
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Studio3DOfflineTest {

    @Test
    fun offlineRepositoryAlwaysReturnsReferenceImagePreview() {
        val repo = OfflineReferenceStudioAssetRepository()
        val stockIds = listOf(
            "stock_hatch_swift_2024" to "swift_hybrid_plus",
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
            vehicleId = "stock_hatch_swift_2024",
            sourceType = "stock",
            vehicleName = "2024 Suzuki Swift Hybrid Plus",
            previewKey = "swift_hybrid_plus"
        )
        assertEquals("#1F3A2E", saved.primarySwatch)
        assertEquals("satin", saved.primaryFinish)
        assertEquals("6 Zones / Satin", saved.specSummary)
        assertEquals("mesh_track_20", saved.activeParts["wheels"])
        assertEquals("carbon_splitter", saved.activeParts["body_kit"])
        assertEquals("privacy_dark", saved.activeParts["glass"])
        assertEquals("swift_hybrid_plus", saved.previewKey)
    }

    @Test
    fun localGlbRepositoryResolvesSwiftAndFallsBackForOthers() {
        val repo = LocalGlbStudioAssetRepository()

        val swiftAsset = repo.resolveAsset(
            vehicleId = LocalGlbStudioAssetRepository.SWIFT_VEHICLE_ID,
            sourceType = "stock",
            displayName = "2024 Suzuki Swift Hybrid Plus",
            bodyStyle = "hatchback",
            previewKey = "swift_hybrid_plus"
        )
        assertTrue(
            "Expected LocalAssetGlb for ${LocalGlbStudioAssetRepository.SWIFT_VEHICLE_ID}",
            swiftAsset is StudioAssetSource.LocalAssetGlb
        )
        assertTrue(repo.supportsLive3D(LocalGlbStudioAssetRepository.SWIFT_VEHICLE_ID))
        assertFalse(repo.supportsLive3D("stock_coupe_r8"))

        val localGlb = swiftAsset as StudioAssetSource.LocalAssetGlb
        assertEquals(
            "models/2024_suzuki_swift_hybrid_plus.glb",
            localGlb.assetPath
        )
        assertEquals("Ddiaz Design (CC BY-NC-SA)", localGlb.creatorAttribution)
        assertFalse(localGlb.capabilities.hasCaliperSlot)
        assertTrue(localGlb.capabilities.singleMeshWheels)
        assertTrue(localGlb.capabilities.trimOnlyAccents)
        assertTrue(localGlb.fallbackPreview.primaryImageRes != 0)
        assertTrue(localGlb.fallbackPreview.wireframeImageRes != 0)

        val otherIds = listOf(
            "stock_coupe_r8" to "audi_r8",
            "stock_sedan_taycan" to "taycan_gt",
            "stock_hatch_civic" to "civic_type_r",
            "stock_suv_urus" to "urus_performante",
            "stock_coupe_amggt" to "amg_gt_63",
            "stock_coupe_m4csl" to "m4_csl",
            "stock_suv_defender" to "defender_v8",
            "unknown_vehicle_id" to ""
        )
        otherIds.forEach { (id, previewKey) ->
            val asset = repo.resolveAsset(
                vehicleId = id,
                sourceType = "stock",
                displayName = "Test $id",
                bodyStyle = "coupe",
                previewKey = previewKey
            )
            assertTrue(
                "Expected ReferenceImagePreview fallback for $id",
                asset is StudioAssetSource.ReferenceImagePreview
            )
        }
    }

    @Test
    fun materialSlotClassificationMapsVerifiedSwiftMaterialsAndExcludesUntouched() {
        val expectedMapped = mapOf(
            "Exterior" to VehicleMaterialSlot.PRIMARY_BODY,
            "exterior-roof" to VehicleMaterialSlot.ROOF,
            "Exterior.003" to VehicleMaterialSlot.SECONDARY_ACCENT_TRIM,
            "chrome" to VehicleMaterialSlot.WHEEL_PRIMARY,
            "dark-chrome" to VehicleMaterialSlot.WHEEL_SECONDARY,
            "Glass" to VehicleMaterialSlot.GLASS_CABIN
        )
        expectedMapped.forEach { (materialName, slot) ->
            assertEquals("Expected $materialName -> $slot", slot, classifyMaterialSlot(materialName))
        }

        val untouched = listOf(
            "Exterior.004",
            "Glass.002",
            "Red_Emis",
            "lights-beam",
            "Plate",
            "rubber",
            "Interior",
            "interior-accent",
            "interior-accent2",
            "mirrored-glass",
            "Lpas_Light",
            "inGlass",
            "Chrome_Light",
            "Reflection",
            "Ext_Plaastic",
            "chrome-blue",
            "black-metal",
            "exterior",
            "glass"
        )
        untouched.forEach { materialName ->
            assertNull("Expected $materialName to remain untouched", classifyMaterialSlot(materialName))
        }
    }

    @Test
    fun finishPresetsProduceDistinctPbrParametersAcrossAllFinishes() {
        val profiles = PaintFinish.entries.associateWith { finish ->
            buildStudioMaterialPlan(
                VehicleRenderState(paintHex = "#B92B27", finish = finish)
            ).slots.getValue(VehicleMaterialSlot.PRIMARY_BODY)
        }

        assertEquals(4, profiles.size)
        val distinctProfiles = profiles.values.toSet()
        assertEquals("Expected each finish preset to have distinct PBR params", 4, distinctProfiles.size)

        val gloss = profiles.getValue(PaintFinish.GLOSS)
        val metallic = profiles.getValue(PaintFinish.METALLIC)
        val satin = profiles.getValue(PaintFinish.SATIN)
        val matte = profiles.getValue(PaintFinish.MATTE)

        assertTrue(gloss.roughnessFactor!! < metallic.roughnessFactor!!)
        assertTrue(metallic.roughnessFactor!! < satin.roughnessFactor!!)
        assertTrue(satin.roughnessFactor!! < matte.roughnessFactor!!)

        assertTrue(metallic.metallicFactor!! > satin.metallicFactor!!)
        assertTrue(satin.metallicFactor!! > gloss.metallicFactor!!)
        assertTrue(gloss.metallicFactor!! > matte.metallicFactor!!)

        assertTrue(gloss.specularFactor!! > metallic.specularFactor!!)
        assertTrue(metallic.specularFactor!! > satin.specularFactor!!)
        assertTrue(satin.specularFactor!! > matte.specularFactor!!)
    }

    @Test
    fun twoToneRoofTogglesRoofMaterialAndTracksUndoRedo() {
        val controller = StudioHistoryController(
            VehicleRenderState(paintName = "Racing Red", paintHex = "#B92B27", finish = PaintFinish.GLOSS)
        )

        val initialPlan = buildStudioMaterialPlan(controller.current)
        assertEquals(
            initialPlan.slots.getValue(VehicleMaterialSlot.PRIMARY_BODY),
            initialPlan.slots.getValue(VehicleMaterialSlot.ROOF)
        )

        controller.applyEdit { it.copy(twoToneRoof = true) }
        val twoTonePlan = buildStudioMaterialPlan(controller.current)
        assertEquals(
            hexToLinearRgba("#B92B27", 1f),
            twoTonePlan.slots.getValue(VehicleMaterialSlot.PRIMARY_BODY).baseColorFactor
        )
        assertEquals(
            hexToLinearRgba("#14171D", 1f),
            twoTonePlan.slots.getValue(VehicleMaterialSlot.ROOF).baseColorFactor
        )
        assertNotEquals(
            twoTonePlan.slots.getValue(VehicleMaterialSlot.PRIMARY_BODY),
            twoTonePlan.slots.getValue(VehicleMaterialSlot.ROOF)
        )

        val savedTwoTone = controller.toSavedBuild(
            buildId = "b_roof",
            vehicleId = "stock_hatch_swift_2024",
            sourceType = "stock",
            vehicleName = "2024 Suzuki Swift Hybrid Plus",
            previewKey = "swift_hybrid_plus"
        )
        assertTrue(savedTwoTone.zonePaints.containsKey("roof"))

        controller.undo()
        assertFalse(controller.current.twoToneRoof)
        val undonePlan = buildStudioMaterialPlan(controller.current)
        assertEquals(
            undonePlan.slots.getValue(VehicleMaterialSlot.PRIMARY_BODY),
            undonePlan.slots.getValue(VehicleMaterialSlot.ROOF)
        )

        controller.redo()
        assertTrue(controller.current.twoToneRoof)
        assertEquals(twoTonePlan, buildStudioMaterialPlan(controller.current))
    }

    @Test
    fun glassCabinTintDarkensCleanlyWithoutTouchingHeadlightGlass() {
        var prevCabinAlpha = -1f
        var prevTransmission = 2f
        var prevSpecular = 2f

        val orderedTints = listOf("clear_oem", "light_smoke", "medium_tint", "privacy_dark")
        val plans = orderedTints.associateWith { tintId ->
            assertTrue(StudioCatalogOptions.glassTints.any { it.id == tintId })
            val plan = buildStudioMaterialPlan(VehicleRenderState(glassTintId = tintId))
            assertEquals(6, plan.slots.size)

            val params = plan.slots.getValue(VehicleMaterialSlot.GLASS_CABIN)
            val color = params.baseColorFactor
            assertNotNull("Expected baseColorFactor on GLASS_CABIN", color)
            assertNotNull("Expected roughnessFactor on GLASS_CABIN", params.roughnessFactor)
            assertNotNull("Expected specularFactor on GLASS_CABIN", params.specularFactor)
            assertNotNull("Expected transmissionFactor on GLASS_CABIN", params.transmissionFactor)
            assertNull("metallicFactor must remain null on GLASS_CABIN", params.metallicFactor)
            assertNull("clearCoatFactor must remain null on GLASS_CABIN", params.clearCoatFactor)
            assertNull("clearCoatRoughnessFactor must remain null on GLASS_CABIN", params.clearCoatRoughnessFactor)
            assertNull("reflectance must remain null on GLASS_CABIN", params.reflectance)

            // Cut milky softbox glare while staying glossy
            assertTrue(
                "Glass roughness must stay within 0.06..0.12 (was ${params.roughnessFactor})",
                params.roughnessFactor!! in 0.06f..0.12f
            )
            assertTrue("Glass alpha must stay translucent (< 1f)", color!!.a < 1f)
            assertTrue("Glass alpha must be positive", color.a > 0f)
            assertTrue("Cabin tint alpha must increase monotonically", color.a > prevCabinAlpha)
            assertTrue("Transmission factor must decrease monotonically", params.transmissionFactor!! < prevTransmission)
            assertTrue("Specular factor must decrease monotonically", params.specularFactor!! < prevSpecular)
            prevCabinAlpha = color.a
            prevTransmission = params.transmissionFactor!!
            prevSpecular = params.specularFactor!!
            params
        }

        // Verify 5% limo tint reaches near-black RGB, high alpha, and very low transmission
        val limo = plans.getValue("privacy_dark")
        assertTrue(limo.baseColorFactor!!.r in 0.005f..0.02f)
        assertTrue(limo.baseColorFactor!!.g in 0.005f..0.02f)
        assertTrue(limo.baseColorFactor!!.b in 0.005f..0.02f)
        assertTrue("Limo alpha must be 0.78..0.94 (was ${limo.baseColorFactor!!.a})", limo.baseColorFactor!!.a in 0.78f..0.94f)
        assertTrue("Limo transmission must be 0.0..0.12 (was ${limo.transmissionFactor})", limo.transmissionFactor!! in 0.0f..0.12f)
        assertEquals(5, StudioCatalogOptions.glassTints.first { it.id == "privacy_dark" }.vltPercent)
    }

    @Test
    fun glassTintLabelsExposeIntuitiveTintPercentagesWhilePreservingVlt() {
        val tints = StudioCatalogOptions.glassTints
        assertEquals(listOf(80, 50, 35, 5), tints.map { it.vltPercent })
        assertEquals(listOf(20, 50, 65, 95), tints.map { it.tintPercent })
    }

    @Test
    fun swiftCoverImageResolvesToRenderedSwiftDrawable() {
        val resolved = VehicleImageResolver.resolvePrimaryImage(
            vehicleId = LocalGlbStudioAssetRepository.SWIFT_VEHICLE_ID,
            bodyStyle = "hatchback",
            previewKey = "swift_hybrid_plus"
        )
        assertEquals(R.drawable.car_swift_hybrid_plus, resolved)
        assertNotEquals(R.drawable.car_hatch_white, resolved)
    }

    @Test
    fun applySlotParamsSafelyChecksParameterExistenceAndType() {
        class FakeSink(private val schema: Map<String, MaterialParamKind>) : MaterialParameterSink {
            val floatWrites = mutableMapOf<String, Float>()
            val float3Writes = mutableMapOf<String, Triple<Float, Float, Float>>()
            val float4Writes = mutableMapOf<String, FloatArray>()
            val invalidWrites = mutableListOf<String>()

            override fun parameterKind(name: String): MaterialParamKind? = schema[name]

            override fun setFloat(name: String, value: Float) {
                if (schema[name] != MaterialParamKind.FLOAT) invalidWrites.add("float:$name")
                floatWrites[name] = value
            }

            override fun setFloat3(name: String, x: Float, y: Float, z: Float) {
                if (schema[name] != MaterialParamKind.FLOAT3) invalidWrites.add("float3:$name")
                float3Writes[name] = Triple(x, y, z)
            }

            override fun setFloat4(name: String, x: Float, y: Float, z: Float, w: Float) {
                if (schema[name] != MaterialParamKind.FLOAT4) invalidWrites.add("float4:$name")
                float4Writes[name] = floatArrayOf(x, y, z, w)
            }
        }

        val bodyPlan = buildStudioMaterialPlan(
            VehicleRenderState(paintHex = "#1D2E48", finish = PaintFinish.GLOSS)
        ).slots.getValue(VehicleMaterialSlot.PRIMARY_BODY)
        val glassPlan = buildStudioMaterialPlan(
            VehicleRenderState(glassTintId = "medium_tint")
        ).slots.getValue(VehicleMaterialSlot.GLASS_CABIN)

        // base_lit_opaque: no specular/clearcoat/reflectance
        val baseLitOpaque = FakeSink(
            mapOf(
                "baseColorFactor" to MaterialParamKind.FLOAT4,
                "metallicFactor" to MaterialParamKind.FLOAT,
                "roughnessFactor" to MaterialParamKind.FLOAT
            )
        )
        applySlotParams(baseLitOpaque, bodyPlan)
        assertTrue(baseLitOpaque.invalidWrites.isEmpty())
        assertEquals(setOf("metallicFactor", "roughnessFactor"), baseLitOpaque.floatWrites.keys)
        assertTrue(baseLitOpaque.float4Writes.containsKey("baseColorFactor"))

        // specular_ubershader: supports specularFactor, no clearCoatFactor
        val specularUbershader = FakeSink(
            mapOf(
                "baseColorFactor" to MaterialParamKind.FLOAT4,
                "metallicFactor" to MaterialParamKind.FLOAT,
                "roughnessFactor" to MaterialParamKind.FLOAT,
                "specularFactor" to MaterialParamKind.FLOAT
            )
        )
        applySlotParams(specularUbershader, bodyPlan)
        assertTrue(specularUbershader.invalidWrites.isEmpty())
        assertEquals(
            setOf("metallicFactor", "roughnessFactor", "specularFactor"),
            specularUbershader.floatWrites.keys
        )

        // transmission_ubershader: glass tint updates baseColorFactor, roughnessFactor, specularFactor, transmissionFactor
        val transmissionUbershader = FakeSink(
            mapOf(
                "baseColorFactor" to MaterialParamKind.FLOAT4,
                "transmissionFactor" to MaterialParamKind.FLOAT,
                "roughnessFactor" to MaterialParamKind.FLOAT,
                "specularFactor" to MaterialParamKind.FLOAT
            )
        )
        applySlotParams(transmissionUbershader, glassPlan)
        assertTrue(transmissionUbershader.invalidWrites.isEmpty())
        assertEquals(
            setOf("roughnessFactor", "specularFactor", "transmissionFactor"),
            transmissionUbershader.floatWrites.keys
        )
        assertEquals(
            glassPlan.transmissionFactor!!,
            transmissionUbershader.floatWrites.getValue("transmissionFactor"),
            0.0001f
        )
        assertEquals(
            glassPlan.baseColorFactor!!.a,
            transmissionUbershader.float4Writes.getValue("baseColorFactor")[3],
            0.0001f
        )

        // Shader missing transmissionFactor & specularFactor: safely skipped without invalid writes
        val noTransmissionShader = FakeSink(
            mapOf(
                "baseColorFactor" to MaterialParamKind.FLOAT4,
                "roughnessFactor" to MaterialParamKind.FLOAT
            )
        )
        applySlotParams(noTransmissionShader, glassPlan)
        assertTrue(noTransmissionShader.invalidWrites.isEmpty())
        assertEquals(setOf("roughnessFactor"), noTransmissionShader.floatWrites.keys)

        // Mismatched types: never write float3/float4 into wrong parameter type
        val mismatched = FakeSink(
            mapOf(
                "baseColorFactor" to MaterialParamKind.FLOAT,
                "baseColor" to MaterialParamKind.FLOAT3,
                "roughnessFactor" to MaterialParamKind.FLOAT4,
                "metallicFactor" to MaterialParamKind.FLOAT3
            )
        )
        applySlotParams(mismatched, bodyPlan)
        assertTrue(mismatched.invalidWrites.isEmpty())
        assertTrue(mismatched.floatWrites.isEmpty())
        assertTrue(mismatched.float4Writes.isEmpty())
        assertTrue(mismatched.float3Writes.containsKey("baseColor"))
    }

    @Test
    fun wheelFinishAndTrimAccentsRespondWithoutCaliperBinding() {
        val wheelPlans = StudioCatalogOptions.wheelFinishes.map { wheel ->
            buildStudioMaterialPlan(VehicleRenderState(wheelId = wheel.id)).let { plan ->
                plan.slots.getValue(VehicleMaterialSlot.WHEEL_PRIMARY) to
                    plan.slots.getValue(VehicleMaterialSlot.WHEEL_SECONDARY)
            }
        }
        assertEquals(StudioCatalogOptions.wheelFinishes.size, wheelPlans.toSet().size)

        val trimPlans = StudioCatalogOptions.trimAccents.map { trim ->
            buildStudioMaterialPlan(VehicleRenderState(bodyKitId = trim.id))
                .slots.getValue(VehicleMaterialSlot.SECONDARY_ACCENT_TRIM)
        }
        assertEquals(StudioCatalogOptions.trimAccents.size, trimPlans.toSet().size)

        // Changing caliperId must not mutate any Swift material slot (Exterior.004 is mirror indicators)
        val caliperPlans = StudioCatalogOptions.calipers.map { caliper ->
            buildStudioMaterialPlan(VehicleRenderState(caliperId = caliper.id))
        }
        assertEquals(1, caliperPlans.toSet().size)
    }

    @Test
    fun customRgbHexConversionAndUndoRedoWorks() {
        assertEquals("#0A7BFF", formatRgbToHex(10, 123, 255))
        assertEquals("#00FF00", formatRgbToHex(-10, 300, 0))
        assertEquals(Triple(10, 123, 255), parseHexToRgb("#0A7BFF"))
        assertEquals(Triple(10, 123, 255), parseHexToRgb("0a7bff"))
        assertNull(parseHexToRgb("#12345"))
        assertNull(parseHexToRgb("#GGGGGG"))

        val customSwatch = StudioCatalogOptions.swatchByHex("#34A853")
        assertEquals("#34A853", customSwatch.hex)
        assertEquals("Custom #34A853", customSwatch.name)

        val controller = StudioHistoryController(VehicleRenderState(paintName = "Chalk Grey", paintHex = "#C8CCD0"))
        val customHex = formatRgbToHex(52, 168, 83)
        controller.applyEdit { it.copy(paintName = "Custom $customHex", paintHex = customHex) }
        assertEquals(customHex, controller.current.paintHex)
        assertEquals(
            hexToLinearRgba(customHex, 1f),
            buildStudioMaterialPlan(controller.current)
                .slots.getValue(VehicleMaterialSlot.PRIMARY_BODY).baseColorFactor
        )

        controller.undo()
        assertEquals("#C8CCD0", controller.current.paintHex)

        controller.redo()
        assertEquals(customHex, controller.current.paintHex)
    }

    @Test
    fun spotlightCarouselPlacesSwiftFirstWithBadgesAndAttribution() {
        val vehicles = listOf(
            StockVehicle("stock_coupe_r8", "Audi R8 V10", "car", "coupe", "Audi", "R8 V10", "audi_r8", "", "", 602, "audi_r8"),
            StockVehicle("stock_hatch_swift_2024", "2024 Suzuki Swift Hybrid Plus", "car", "hatchback", "Suzuki", "Swift Hybrid Plus", "swift_hybrid_plus", "", "", 82, "swift_hybrid_plus"),
            StockVehicle("stock_sedan_taycan", "Taycan Turbo GT", "car", "sedan", "Porsche", "Taycan Turbo GT", "taycan_gt", "", "", 1019, "taycan_gt"),
            StockVehicle("stock_suv_urus", "Urus Performante", "car", "suv", "Lamborghini", "Urus Performante", "urus_performante", "", "", 657, "urus_performante")
        )
        val builds = listOf(
            SavedBuild("build_swift_hybrid_2024", "2024 Suzuki Swift Hybrid Plus", "stock_hatch_swift_2024", "stock", "car", "#1D2E48", "metallic", previewKey = "swift_hybrid_plus")
        )

        val spotlight = buildSpotlightVehicles(
            vehicles = vehicles,
            savedBuilds = builds,
            isLive3DVehicle = { it == LocalGlbStudioAssetRepository.SWIFT_VEHICLE_ID }
        )

        assertEquals(3, spotlight.size)
        assertEquals("stock_hatch_swift_2024", spotlight[0].vehicleId)
        assertEquals("2024 Suzuki Swift Hybrid Plus", spotlight[0].title)
        assertTrue(spotlight[0].is3DReady)
        assertEquals("Ddiaz Design (CC BY-NC-SA)", spotlight[0].attribution)
        assertNotNull(spotlight[0].build)

        assertFalse(spotlight[1].is3DReady)
        assertNull(spotlight[1].attribution)
        assertFalse(spotlight[2].is3DReady)
        assertNull(spotlight[2].attribution)
    }
}
