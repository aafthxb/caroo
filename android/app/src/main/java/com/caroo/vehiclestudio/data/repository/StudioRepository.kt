package com.caroo.vehiclestudio.data.repository

import android.content.Context
import com.caroo.vehiclestudio.BuildConfig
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
import java.util.UUID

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
            id = "usr_demo_001",
            displayName = "Aafthab Rahman",
            email = "demo@vehiclestudio.app"
        )
    )
    val user: StateFlow<GarageUser> = _user.asStateFlow()

    private val _myScans = MutableStateFlow<List<ScannedVehicle>>(emptyList())
    val myScans: StateFlow<List<ScannedVehicle>> = _myScans.asStateFlow()

    private val _savedBuilds = MutableStateFlow<List<SavedBuild>>(emptyList())
    val savedBuilds: StateFlow<List<SavedBuild>> = _savedBuilds.asStateFlow()

    private val _customizerBaseUrl = MutableStateFlow(BuildConfig.DEFAULT_CUSTOMIZER_URL)
    val customizerBaseUrl: StateFlow<String> = _customizerBaseUrl.asStateFlow()

    private val _authToken = MutableStateFlow("mock_supabase_jwt_${UUID.randomUUID().toString().take(8)}")
    val authToken: StateFlow<String> = _authToken.asStateFlow()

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

    fun updateCustomizerBaseUrl(url: String) {
        _customizerBaseUrl.value = url.trim().trimEnd('/')
    }

    fun upsertSavedBuildFromJson(buildJson: String): SavedBuild? {
        return runCatching {
            val build = json.decodeFromString<SavedBuild>(buildJson)
            val current = _savedBuilds.value.toMutableList()
            val existingIdx = current.indexOfFirst { it.id == build.id }
            if (existingIdx >= 0) {
                current[existingIdx] = build
            } else {
                current.add(0, build)
            }
            _savedBuilds.value = current
            build
        }.getOrNull()
    }

    fun addProcessingScan(
        vehicleType: String,
        make: String,
        model: String,
        bodyStyle: String,
        confidence: Double
    ): ScannedVehicle {
        val newScan = ScannedVehicle(
            id = "scan_veh_${System.currentTimeMillis()}",
            name = "$make $model (360° Scan)",
            vehicleType = vehicleType,
            bodyStyle = bodyStyle,
            detectedMake = make,
            detectedModel = model,
            modelTag = model.lowercase().replace(' ', '_'),
            confidence = confidence,
            status = "processing",
            progressPercent = 18,
            statusLabel = "Checking Keyframes...",
            qualityTier = null,
            glbUrl = null,
            createdAt = Instant.now().toString()
        )
        _myScans.value = listOf(newScan) + _myScans.value
        return newScan
    }

    fun signInMock(email: String, displayName: String? = null) {
        val cleanEmail = email.trim().ifEmpty { "demo@vehiclestudio.app" }
        _user.value = _user.value.copy(
            email = cleanEmail,
            displayName = displayName?.takeIf { it.isNotBlank() } ?: _user.value.displayName
        )
        _authToken.value = "mock_supabase_jwt_${UUID.randomUUID().toString().take(8)}"
    }
}
