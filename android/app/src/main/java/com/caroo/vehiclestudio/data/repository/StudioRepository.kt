package com.caroo.vehiclestudio.data.repository

import android.content.Context
import com.caroo.vehiclestudio.data.model.GarageUser
import com.caroo.vehiclestudio.data.model.MockGarage
import com.caroo.vehiclestudio.data.model.PartsCatalog
import com.caroo.vehiclestudio.data.model.SavedBuild
import com.caroo.vehiclestudio.data.model.ScannedVehicle
import com.caroo.vehiclestudio.data.model.StockCatalog
import com.caroo.vehiclestudio.data.model.StockVehicle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json
import java.time.Instant

class StudioRepository(context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    private val _stockVehicles = MutableStateFlow<List<StockVehicle>>(emptyList())
    val stockVehicles: StateFlow<List<StockVehicle>> = _stockVehicles.asStateFlow()

    private val _partsCatalog = MutableStateFlow(PartsCatalog(version = "1.0"))
    val partsCatalog: StateFlow<PartsCatalog> = _partsCatalog.asStateFlow()

    private val _user = MutableStateFlow(
        GarageUser(
            id = "usr_alexei_001",
            displayName = "Alexei Kovalenko",
            email = "alexei@caroo.studio"
        )
    )
    val user: StateFlow<GarageUser> = _user.asStateFlow()

    private val _myScans = MutableStateFlow<List<ScannedVehicle>>(emptyList())
    val myScans: StateFlow<List<ScannedVehicle>> = _myScans.asStateFlow()

    private val _savedBuilds = MutableStateFlow<List<SavedBuild>>(emptyList())
    val savedBuilds: StateFlow<List<SavedBuild>> = _savedBuilds.asStateFlow()

    // Local UI preferences (offline-first, zero server dependency)
    private val _studioLightingEnabled = MutableStateFlow(true)
    val studioLightingEnabled: StateFlow<Boolean> = _studioLightingEnabled.asStateFlow()

    private val _useMetricUnits = MutableStateFlow(true)
    val useMetricUnits: StateFlow<Boolean> = _useMetricUnits.asStateFlow()

    private val _wireframeOverlayDefault = MutableStateFlow(false)
    val wireframeOverlayDefault: StateFlow<Boolean> = _wireframeOverlayDefault.asStateFlow()

    init {
        loadBundledMocks(context.applicationContext)
    }

    private fun loadBundledMocks(appContext: Context) {
        runCatching {
            val stockRaw = appContext.assets.open("mocks/stock-catalog.json").bufferedReader().use { it.readText() }
            val catalog = json.decodeFromString<StockCatalog>(stockRaw)
            _stockVehicles.value = catalog.vehicles
        }

        runCatching {
            val partsRaw = appContext.assets.open("mocks/parts-catalog.json").bufferedReader().use { it.readText() }
            _partsCatalog.value = json.decodeFromString<PartsCatalog>(partsRaw)
        }

        runCatching {
            val garageRaw = appContext.assets.open("mocks/mock-garage.json").bufferedReader().use { it.readText() }
            val garage = json.decodeFromString<MockGarage>(garageRaw)
            _user.value = garage.user
            _myScans.value = garage.myScans
            _savedBuilds.value = garage.savedBuilds
        }
    }

    fun setStudioLightingEnabled(enabled: Boolean) {
        _studioLightingEnabled.value = enabled
    }

    fun setUseMetricUnits(metric: Boolean) {
        _useMetricUnits.value = metric
    }

    fun setWireframeOverlayDefault(enabled: Boolean) {
        _wireframeOverlayDefault.value = enabled
    }

    /** Persists a customized build purely in local offline state. */
    fun saveBuildOffline(build: SavedBuild): SavedBuild {
        val current = _savedBuilds.value.toMutableList()
        val existingIdx = current.indexOfFirst { it.id == build.id }
        if (existingIdx >= 0) {
            current[existingIdx] = build
        } else {
            current.add(0, build)
        }
        _savedBuilds.value = current
        return build
    }

    fun addProcessingScan(
        vehicleType: String,
        make: String,
        model: String,
        bodyStyle: String,
        confidence: Double
    ): ScannedVehicle {
        val newScan = ScannedVehicle(
            id = "scan_${System.currentTimeMillis()}",
            name = "$make $model",
            vehicleType = vehicleType,
            bodyStyle = bodyStyle,
            detectedMake = make,
            detectedModel = model,
            modelTag = model.lowercase().replace(' ', '_'),
            confidence = confidence,
            status = "processing",
            progressPercent = 24,
            statusLabel = "Cloud mesh",
            pointSummary = "Cloud mesh",
            previewKey = when (bodyStyle.lowercase()) {
                "hatchback" -> "civic_type_r"
                "sedan" -> "taycan_gt"
                "suv" -> "defender_v8"
                else -> "gt3_rs"
            },
            glbUrl = null,
            createdAt = Instant.now().toString()
        )
        _myScans.value = listOf(newScan) + _myScans.value
        return newScan
    }

    fun signInMock(email: String, displayName: String? = null) {
        val cleanEmail = email.trim().ifEmpty { "alexei@caroo.studio" }
        _user.value = _user.value.copy(
            email = cleanEmail,
            displayName = displayName?.takeIf { it.isNotBlank() } ?: _user.value.displayName
        )
    }
}
